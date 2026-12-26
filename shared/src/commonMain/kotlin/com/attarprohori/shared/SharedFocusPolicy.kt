package com.attarprohori.shared

import kotlin.math.abs

/**
 * Pure Kotlin Multiplatform monotonic anti-cheat & privacy-safe codename policy
 * shared across Android, iOS, Windows, macOS, and Linux.
 */
object SharedFocusPolicy {

    const val CLOCK_DRIFT_TOLERANCE_MS = 120_000L

    private val CODENAME_PREFIXES = listOf(
        "Seeker", "Student", "Scholar", "Focus", "Guard", "Reader", "Learner", "Noor", "Sabr"
    )

    data class AntiCheatVerdict(
        val acceptedMinutes: Int,
        val cheatDetected: Boolean,
        val reason: String
    )

    fun maskedCodename(seedKey: String): String {
        val hash = abs(seedKey.trim().lowercase().hashCode())
        val prefix = CODENAME_PREFIXES[hash % CODENAME_PREFIXES.size]
        val suffix = 100 + (hash % 900)
        return "${prefix}_$suffix"
    }

    /**
     * Validates focus session elapsed time strictly using a monotonic stopwatch delta
     * to block system-clock forward manipulation across every platform.
     */
    fun validateSessionDuration(
        wallClockDeltaMs: Long,
        monotonicDeltaMs: Long,
        maxSessionMinutes: Int = 240
    ): AntiCheatVerdict {
        val safeMonoMs = monotonicDeltaMs.coerceAtLeast(0L)
        val monoMinutes = (safeMonoMs / 60_000L).toInt().coerceIn(0, maxSessionMinutes)
        if (wallClockDeltaMs - safeMonoMs > CLOCK_DRIFT_TOLERANCE_MS) {
            return AntiCheatVerdict(
                acceptedMinutes = monoMinutes,
                cheatDetected = true,
                reason = "System clock jump detected; credited monotonic duration only."
            )
        }
        return AntiCheatVerdict(
            acceptedMinutes = monoMinutes,
            cheatDetected = false,
            reason = "Verified by monotonic timer."
        )
    }
}
