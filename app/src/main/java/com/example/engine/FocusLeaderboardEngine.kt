package com.example.engine

import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Difficulty scaling levels for the Zero-Cost client-side Focus Leaderboard.
 * Admin/Campus policies can remotely tune difficulty without extra Firestore reads/writes.
 */
enum class LeaderboardDifficulty(
    val code: String,
    val label: String,
    val multiplier: Float
) {
    EASY("EASY", "Easy", 0.72f),
    BALANCED("BALANCED", "Balanced", 1.0f),
    COMPETITIVE("COMPETITIVE", "Competitive", 1.25f),
    ELITE("ELITE", "Elite", 1.50f);

    companion object {
        fun fromCode(raw: String?): LeaderboardDifficulty {
            return entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: BALANCED
        }
    }
}

/**
 * Result of validating elapsed focus duration against the device monotonic clock
 * (`SystemClock.elapsedRealtime()`) to block system-clock forward cheating.
 */
data class FocusAntiCheatResult(
    val acceptedMinutes: Int,
    val cheatedDetected: Boolean,
    val reason: String
)

data class FocusLeaderboardEntry(
    val rank: Int,
    val codename: String,
    val focusMinutes: Int,
    val isCurrentUser: Boolean,
    val isVirtual: Boolean,
    val badge: String
)

data class FocusLeaderboardSnapshot(
    val entries: List<FocusLeaderboardEntry>,
    val userRank: Int,
    val userCodename: String,
    val userMinutes: Int,
    val dailyTargetMinutes: Int,
    val challengeTitle: String,
    val difficulty: LeaderboardDifficulty,
    val dynamicScaled: Boolean,
    val isCampusPrivateBoard: Boolean
)

/**
 * Zero-Cost Client-Side Focus Leaderboard & Monotonic Anti-Cheat Engine.
 *
 * Guarantees:
 * - Zero real user PII leakage (auto-masked deterministic codenames like `Seeker_409`).
 * - Near-zero server cost (runs locally via seeded deterministic progression; Spark Plan safe).
 * - Anti-Leak & Dynamic Scaling: if a real user beats the top virtual score, the user legitimately
 *   claims Rank #1 and virtual rivals scale smoothly so ordering stays balanced and natural.
 * - Anti-Cheat: validates focus duration strictly with monotonic `elapsedRealtime()` delta.
 */
object FocusLeaderboardEngine {

    /** Allowed drift between wall-clock delta and monotonic-clock delta (2 minutes). */
    const val CLOCK_DRIFT_TOLERANCE_MS = 120_000L

    private val CODENAME_PREFIXES = listOf(
        "Seeker",
        "Student",
        "Scholar",
        "Hafiz",
        "Focus",
        "Guard",
        "Reader",
        "Learner",
        "Noor",
        "Sabr"
    )

    private val DEFAULT_VIRTUAL_POOL = listOf(
        "Student_409",
        "Seeker_BD",
        "Scholar_118",
        "Focus_274",
        "Reader_562",
        "Guard_731",
        "Noor_305",
        "Learner_846",
        "Sabr_619",
        "Scholar_920",
        "Seeker_514",
        "Student_687"
    )

    fun currentDayKey(nowWallMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowWallMillis }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    /**
     * Generates a privacy-safe deterministic masked codename without exposing email or real name.
     */
    fun generateMaskedCodename(seedSource: String): String {
        val clean = seedSource.trim().ifBlank { "attar_prohori_local" }
        var hash = 1125899907L
        for (ch in clean) {
            hash = hash * 31L + ch.code.toLong()
        }
        val positive = abs(hash)
        val prefix = CODENAME_PREFIXES[(positive % CODENAME_PREFIXES.size).toInt()]
        val suffix = ((positive / 17L) % 900L + 100L).toInt()
        return "${prefix}_$suffix"
    }

    /**
     * Validates a finished or cancelled focus session using the monotonic clock.
     * Prevents users from changing phone date/time forward to farm fake focus hours.
     */
    fun validateMonotonicFocusElapsed(
        startWallMillis: Long,
        startElapsedMillis: Long,
        endWallMillis: Long,
        endElapsedMillis: Long,
        plannedDurationMinutes: Int
    ): FocusAntiCheatResult {
        val maxCreditedMinutes = plannedDurationMinutes.coerceIn(1, 480)

        // Missing monotonic anchor (e.g., session started before upgrade or device reboot reset)
        if (startElapsedMillis <= 0L || endElapsedMillis <= 0L) {
            return FocusAntiCheatResult(
                acceptedMinutes = 0,
                cheatedDetected = startWallMillis > 0L && (endWallMillis - startWallMillis) > CLOCK_DRIFT_TOLERANCE_MS,
                reason = "Monotonic clock anchor missing (device restarted or clock changed)."
            )
        }

        val monoElapsedMs = endElapsedMillis - startElapsedMillis
        val wallElapsedMs = if (startWallMillis > 0L) endWallMillis - startWallMillis else monoElapsedMs

        if (monoElapsedMs < 0L) {
            return FocusAntiCheatResult(
                acceptedMinutes = 0,
                cheatedDetected = true,
                reason = "Clock rollback or reboot detected — tampered focus time rejected."
            )
        }

        val driftMs = abs(wallElapsedMs - monoElapsedMs)
        val monoMinutes = (monoElapsedMs / 60_000L).toInt().coerceIn(0, maxCreditedMinutes)

        return if (driftMs > CLOCK_DRIFT_TOLERANCE_MS && wallElapsedMs > monoElapsedMs) {
            FocusAntiCheatResult(
                acceptedMinutes = monoMinutes,
                cheatedDetected = true,
                reason = "System clock jump detected. Only verified monotonic time (${monoMinutes}m) was counted."
            )
        } else {
            FocusAntiCheatResult(
                acceptedMinutes = monoMinutes,
                cheatedDetected = false,
                reason = "Verified by monotonic stopwatch clock."
            )
        }
    }

    /**
     * Computes today's deterministic zero-cost leaderboard (Top 10 virtual + real user).
     * If [userMinutes] exceeds the top virtual score, the real user legitimately takes Rank #1
     * and virtual scores smoothly scale upward to preserve competitive realism.
     */
    fun computeDailyLeaderboard(
        dayKey: String,
        minuteOfDay: Int,
        userMinutes: Int,
        userCodename: String,
        dailyTargetHours: Int = 4,
        difficulty: LeaderboardDifficulty = LeaderboardDifficulty.BALANCED,
        challengeTitle: String = "Daily Deep Study Sprint",
        customNamesCsv: String = "",
        campusBatchId: String = ""
    ): FocusLeaderboardSnapshot {
        val safeTargetMinutes = (dailyTargetHours.coerceIn(1, 12)) * 60
        val safeUserMinutes = userMinutes.coerceIn(0, 1440)
        val safeMinuteOfDay = minuteOfDay.coerceIn(0, 1439)
        val safeCodename = userCodename.trim().ifBlank { generateMaskedCodename(dayKey) }

        // Smooth day progression curve (starts gentle at morning, ramps toward target by night).
        val dayFraction = (safeMinuteOfDay / 1440f).coerceIn(0.08f, 1.0f)
        val progressFactor = (0.14f + 0.86f * dayFraction).coerceIn(0.14f, 1.0f)

        val seedInput = "$dayKey|${difficulty.code}|$campusBatchId"
        val rng = Random(seedInput.hashCode().toLong())

        val parsedCustom = customNamesCsv
            .split(',', '\n')
            .map { it.trim().take(24) }
            .filter { it.isNotBlank() }
            .distinct()

        val virtualNames = buildList {
            addAll(parsedCustom.take(10))
            for (fallback in DEFAULT_VIRTUAL_POOL) {
                if (size >= 10) break
                if (none { it.equals(fallback, ignoreCase = true) } &&
                    !fallback.equals(safeCodename, ignoreCase = true)
                ) {
                    add(fallback)
                }
            }
        }

        // Base spread across 10 virtual students anchored to dailyTargetMinutes * difficulty.
        val baseTopMinutes = (safeTargetMinutes * difficulty.multiplier * progressFactor)
            .roundToInt()
            .coerceAtLeast(25)

        val virtualScores = virtualNames.mapIndexed { idx, name ->
            val rankDecay = 1f - (idx * 0.068f) // 1.00 down to ~0.39
            val jitter = 0.93f + (rng.nextFloat() * 0.14f)
            val mins = (baseTopMinutes * rankDecay * jitter).roundToInt().coerceAtLeast(8)
            Triple(name, mins, true)
        }.sortedByDescending { it.second }

        val maxVirtual = virtualScores.maxOfOrNull { it.second } ?: 60
        val beatTopVirtual = safeUserMinutes > maxVirtual

        // Anti-leak dynamic scaling: when the real user beats Top 10, scale virtual scores smoothly
        // right beneath the user so the user legitimately claims Rank #1 without breaking realism.
        val adjustedVirtuals = if (beatTopVirtual) {
            val ceiling = max(maxVirtual, (safeUserMinutes * 0.94f).roundToInt())
            val scaleRatio = ceiling.toFloat() / max(1, maxVirtual).toFloat()
            virtualScores.mapIndexed { idx, (name, mins, _) ->
                val scaled = (mins * scaleRatio).roundToInt()
                    .coerceAtMost((safeUserMinutes - (idx + 1) * 2).coerceAtLeast(5))
                    .coerceAtLeast(5)
                name to scaled
            }
        } else {
            virtualScores.map { it.first to it.second }
        }

        val combined = buildList {
            add(Triple(safeCodename, safeUserMinutes, false))
            adjustedVirtuals.forEach { (name, mins) ->
                add(Triple(name, mins, true))
            }
        }.sortedWith(
            compareByDescending<Triple<String, Int, Boolean>> { it.second }
                .thenBy { it.third } // real user wins ties
        )

        val rankedEntries = combined.mapIndexed { idx, (name, mins, isVirtual) ->
            val rank = idx + 1
            val badge = when (rank) {
                1 -> "Champion"
                2 -> "Pacer"
                3 -> "Rising"
                else -> if (!isVirtual) "You" else "Active"
            }
            FocusLeaderboardEntry(
                rank = rank,
                codename = name,
                focusMinutes = mins,
                isCurrentUser = !isVirtual,
                isVirtual = isVirtual,
                badge = badge
            )
        }

        val userRank = rankedEntries.firstOrNull { it.isCurrentUser }?.rank ?: rankedEntries.size

        return FocusLeaderboardSnapshot(
            entries = rankedEntries.take(10).let { topTen ->
                val userInTop = topTen.any { it.isCurrentUser }
                if (userInTop) topTen else topTen + rankedEntries.first { it.isCurrentUser }
            },
            userRank = userRank,
            userCodename = safeCodename,
            userMinutes = safeUserMinutes,
            dailyTargetMinutes = safeTargetMinutes,
            challengeTitle = challengeTitle.trim().ifBlank { "Daily Deep Study Sprint" },
            difficulty = difficulty,
            dynamicScaled = beatTopVirtual,
            isCampusPrivateBoard = campusBatchId.isNotBlank()
        )
    }

    /**
     * Compact daily sync summary (~70 bytes) suitable for once-a-day Firebase Spark Plan sync.
     */
    fun buildCompactSyncPayload(
        dayKey: String,
        codename: String,
        verifiedMinutes: Int,
        sessionsCompleted: Int
    ): Map<String, Any> = mapOf(
        "d" to dayKey.take(10),
        "c" to codename.take(24),
        "m" to verifiedMinutes.coerceIn(0, 1440),
        "s" to sessionsCompleted.coerceIn(0, 200)
    )

    fun formatMinutesCompact(totalMinutes: Int): String {
        val m = totalMinutes.coerceAtLeast(0)
        val h = m / 60
        val rem = m % 60
        return when {
            h > 0 && rem > 0 -> "${h}h ${rem}m"
            h > 0 -> "${h}h"
            else -> "${rem}m"
        }
    }
}
