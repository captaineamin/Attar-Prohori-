package com.example.engine

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Smart Impulse Control (SIC) — Pure-Kotlin Offline Behavioral Self-Control Engine.
 *
 * Designed as an empowering, offline-first alternative to simplistic binary app blockers.
 * Corrects common prototype flaws:
 *   1. Eliminates double-counting (e.g., overlapping 5m & 10m unlock step-thresholds) via
 *      smooth exponentially decayed continuous signals normalized cleanly to 0..100.
 *   2. Adds real App Category Weighting so essential tools (Dialer, Maps, Alarms, Settings,
 *      Education/Quran) NEVER trigger false-positive impulse lockouts.
 *   3. Distinguishes Unprompted Compulsive Checks (no new notification in last 90s) from
 *      legitimate notification-driven opens.
 *   4. Measures Continuous Mindless Session Duration (15m+ continuous distracting app use)
 *      and Same-App Opening Loops (opening/closing the same distracting app repeatedly).
 *   5. Implements the 5 core behavioral upgrades:
 *      - Intent Detection (Level 3+ purpose confirmation)
 *      - Habit Learning (24-hour local vulnerability profile)
 *      - Smart Cooldown Escalation (1m -> 2m -> 5m -> 10m capped, resets with calm recovery)
 *      - Self-Control Score (0..100 daily willpower index rewarding resisted impulses)
 *      - Gradual Recovery (sustained rest decays risk AND steps down cooldown escalation)
 */
object MindfulLoopGuardEngine {

    // Non-overlapping normalized weights (sum = 1.00f)
    const val WEIGHT_UNLOCK_FREQUENCY = 0.22f
    const val WEIGHT_APP_OPEN_LOOP = 0.18f
    const val WEIGHT_APP_SWITCHING = 0.15f
    const val WEIGHT_CONTINUOUS_USAGE = 0.18f
    const val WEIGHT_NO_NOTIF_CHECK = 0.17f
    const val WEIGHT_SCROLL_INTERACTION = 0.10f

    const val PICKUP_WINDOW_MS = 10L * 60_000L
    const val PICKUP_HOURLY_WINDOW_MS = 60L * 60_000L
    const val SWITCH_WINDOW_MS = 10L * 60_000L
    const val SAME_APP_LOOP_WINDOW_MS = 5L * 60_000L
    const val TAP_WINDOW_MS = 30_000L
    const val GHOST_WINDOW_MS = 30L * 60_000L
    const val GHOST_SESSION_THRESHOLD_MS = 15_000L
    const val RAPID_SWITCH_THRESHOLD_MS = 30_000L
    const val NOTIFICATION_GRACE_MS = 90_000L
    const val REST_DECAY_WINDOW_MS = 12L * 60_000L
    const val ESCALATION_RECOVERY_MS = 45L * 60_000L

    private const val UNLOCK_TAU_MS = 4.5 * 60_000.0
    private const val LOOP_TAU_MS = 2.8 * 60_000.0
    private const val SWITCH_TAU_MS = 4.0 * 60_000.0
    private const val TAP_TAU_MS = 14_000.0
    private const val NO_NOTIF_TAU_MS = 14.0 * 60_000.0

    val SMART_COOLDOWN_LADDER_MINUTES = listOf(1, 2, 5, 10)

    enum class Sensitivity(
        val code: String,
        val labelEn: String,
        val labelBn: String,
        val multiplier: Float
    ) {
        GENTLE("GENTLE", "Gentle", "নরম", 0.80f),
        BALANCED("BALANCED", "Balanced", "সুষম", 1.00f),
        STRICT("STRICT", "Strict", "কঠোর", 1.25f);

        companion object {
            fun fromCode(code: String?): Sensitivity =
                entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: BALANCED
        }
    }

    enum class AppCategory(val weight: Float, val isDistracting: Boolean, val labelBn: String) {
        EXEMPT_ESSENTIAL(0.0f, false, "প্রয়োজনীয় / জরুরি"),
        PRODUCTIVE(0.25f, false, "কাজ ও পড়াশোনা"),
        GENERAL(0.65f, false, "সাধারণ অ্যাপ"),
        BROWSER(0.90f, true, "ব্রাউজার"),
        SOCIAL_OR_VIDEO(1.15f, true, "সোশ্যাল ও ভিডিও")
    }

    /**
     * Exact 4-level Smart Impulse Control (SIC) escalation ladder (0..100).
     */
    enum class InterventionTier(
        val level: Int,
        val code: String,
        val labelEn: String,
        val labelBn: String,
        val pauseSeconds: Int,
        val grantBypassMinutes: Int
    ) {
        CALM(1, "NORMAL", "Normal Mode", "স্বাভাবিক", 0, 0),
        AWARENESS(2, "WARNING", "Awareness Mode", "সতর্কতা", 0, 0),
        FRICTION(3, "HIGH_RISK", "Mindful Pause", "ক্ষুদ্র বিরতি", 12, 5),
        COOLDOWN(4, "CRITICAL", "Impulse Protection", "ইমপালস সুরক্ষা", 20, 2);

        val shouldShowOverlay: Boolean
            get() = level >= 3
    }

    enum class UserIntention(
        val code: String,
        val labelBn: String,
        val labelEn: String,
        val allowSession: Boolean,
        val bonusMinutes: Int
    ) {
        WORK_STUDY("WORK", "কাজ বা পড়াশোনা", "Work / Study", true, 10),
        ESSENTIAL_COMM("COMM", "জরুরি কল বা মেসেজ", "Urgent Call / Message", true, 5),
        MINDLESS_HABIT("HABIT", "অভ্যাসবশত / একঘেয়েমি", "Habit / Boredom", false, 0)
    }

    data class AppSwitchEvent(
        val timestampMillis: Long,
        val packageKey: String
    )

    data class BehaviorWindow(
        val pickupTimestamps: List<Long> = emptyList(),
        val ghostCheckTimestamps: List<Long> = emptyList(),
        val noNotifCheckTimestamps: List<Long> = emptyList(),
        val appSwitches: List<AppSwitchEvent> = emptyList(),
        val tapTimestamps: List<Long> = emptyList(),
        val scrollTimestamps: List<Long> = emptyList(),
        val lastScreenOffMillis: Long = 0L,
        val currentSessionStartMillis: Long = 0L,
        val activeDistractingApp: String = "",
        val activeDistractingSinceMillis: Long = 0L,
        val lastNotificationReceivedMillis: Long = 0L,
        val lastTriggerTimestampMillis: Long = 0L,
        val escalationLevel: Int = 0
    )

    data class Evaluation(
        val riskScore: Int,
        val rawScore: Float,
        val pickupScore: Float,
        val appOpenLoopScore: Float,
        val switchScore: Float,
        val continuousUsageScore: Float,
        val noNotifCheckScore: Float,
        val tapBurstScore: Float,
        val ghostCheckScore: Float,
        val circadianMultiplier: Float,
        val habitLearnedBoost: Float,
        val restDecayFactor: Float,
        val categoryWeightApplied: Float,
        val tier: InterventionTier,
        val pickupsLast5Min: Int,
        val pickupsLast10Min: Int,
        val pickupsLastHour: Int,
        val ghostChecksLast30Min: Int,
        val noNotifChecksLast30Min: Int,
        val maxSameAppOpens5Min: Int,
        val pingPongLoopsLast5Min: Int,
        val rapidSwitchesLast5Min: Int,
        val continuousDistractingMinutes: Int,
        val tapsLast30Sec: Int,
        val scrollsLast30Sec: Int,
        val suggestedCooldownMinutes: Int,
        val escalationLevel: Int,
        val insightBn: String,
        val insightEn: String,
        val dominantTriggerBn: String
    )

    data class HabitInsight(
        val peakHourOfDay: Int,
        val peakHourCount: Int,
        val totalSamples: Int,
        val hourlyDistribution: List<Int>,
        val labelBn: String
    )

    fun classifyAppCategory(packageName: String, ownPackageName: String = ""): AppCategory {
        if (packageName.isBlank() || isAlwaysExemptPackage(packageName, ownPackageName)) {
            return AppCategory.EXEMPT_ESSENTIAL
        }
        val lower = packageName.lowercase()
        return when {
            AdultFilterEngine.isSocialOrYouTubeApp(lower) ||
                listOf("tiktok", "reels", "shorts", "netflix", "twitch", "snapchat", "reddit", "x.com", "twitter", "discord", "pinterest", "pubg", "freefire", "game")
                    .any { it in lower } -> AppCategory.SOCIAL_OR_VIDEO
            AdultFilterEngine.isBrowserPackage(lower) -> AppCategory.BROWSER
            listOf("docs", "sheets", "slides", "classroom", "duolingo", "khan", "notion", "obsidian", "calendar", "notes", "calculator", "quran", "hadith", "kindle", "pdf", "office", "zoom", "meet", "teams", "slack")
                .any { it in lower } -> AppCategory.PRODUCTIVE
            else -> AppCategory.GENERAL
        }
    }

    /**
     * Prunes stale timestamps outside the algorithm's active rolling windows to guarantee
     * strictly bounded O(1) memory footprint over months of uptime.
     */
    fun pruneWindow(window: BehaviorWindow, nowMillis: Long): BehaviorWindow {
        val pickupCutoff = nowMillis - PICKUP_HOURLY_WINDOW_MS
        val ghostCutoff = nowMillis - GHOST_WINDOW_MS
        val switchCutoff = nowMillis - SWITCH_WINDOW_MS
        val tapCutoff = nowMillis - TAP_WINDOW_MS
        val decayedEscalation = if (window.lastTriggerTimestampMillis > 0L &&
            nowMillis - window.lastTriggerTimestampMillis >= ESCALATION_RECOVERY_MS
        ) {
            (window.escalationLevel - 1).coerceAtLeast(0)
        } else {
            window.escalationLevel.coerceIn(0, SMART_COOLDOWN_LADDER_MINUTES.lastIndex)
        }
        return window.copy(
            pickupTimestamps = window.pickupTimestamps.filter { it in pickupCutoff..nowMillis }.takeLast(120),
            ghostCheckTimestamps = window.ghostCheckTimestamps.filter { it in ghostCutoff..nowMillis }.takeLast(60),
            noNotifCheckTimestamps = window.noNotifCheckTimestamps.filter { it in ghostCutoff..nowMillis }.takeLast(60),
            appSwitches = window.appSwitches.filter { it.timestampMillis in switchCutoff..nowMillis }.takeLast(80),
            tapTimestamps = window.tapTimestamps.filter { it in tapCutoff..nowMillis }.takeLast(80),
            scrollTimestamps = window.scrollTimestamps.filter { it in tapCutoff..nowMillis }.takeLast(80),
            escalationLevel = decayedEscalation
        )
    }

    /**
     * Records a screen unlock / wake pickup event.
     * Automatically tags unprompted checks when NO notification arrived in the last 90 seconds.
     */
    fun recordPickup(window: BehaviorWindow, nowMillis: Long): Pair<BehaviorWindow, Boolean> {
        val pruned = pruneWindow(window, nowMillis)
        val last = pruned.pickupTimestamps.lastOrNull()
        if (last != null && nowMillis - last < 2_500L) {
            return pruned to false
        }
        val unpromptedCheck = pruned.lastNotificationReceivedMillis == 0L ||
            (nowMillis - pruned.lastNotificationReceivedMillis > NOTIFICATION_GRACE_MS)
        val updatedNoNotif = if (unpromptedCheck) {
            (pruned.noNotifCheckTimestamps + nowMillis).takeLast(60)
        } else {
            pruned.noNotifCheckTimestamps
        }
        return pruned.copy(
            pickupTimestamps = (pruned.pickupTimestamps + nowMillis).takeLast(120),
            noNotifCheckTimestamps = updatedNoNotif,
            currentSessionStartMillis = nowMillis
        ) to unpromptedCheck
    }

    fun recordNotificationReceived(window: BehaviorWindow, nowMillis: Long): BehaviorWindow {
        return window.copy(lastNotificationReceivedMillis = nowMillis)
    }

    /**
     * Records a screen-off transition and detects a ghost-check (<15s empty check).
     */
    fun recordScreenOff(window: BehaviorWindow, nowMillis: Long): Pair<BehaviorWindow, Boolean> {
        val pruned = pruneWindow(window, nowMillis)
        val start = pruned.currentSessionStartMillis
        val isGhost = start in 1L..nowMillis && (nowMillis - start) in 1_000L..GHOST_SESSION_THRESHOLD_MS
        val updatedGhosts = if (isGhost) {
            (pruned.ghostCheckTimestamps + nowMillis).takeLast(60)
        } else {
            pruned.ghostCheckTimestamps
        }
        return pruned.copy(
            ghostCheckTimestamps = updatedGhosts,
            lastScreenOffMillis = nowMillis,
            currentSessionStartMillis = 0L,
            activeDistractingApp = "",
            activeDistractingSinceMillis = 0L
        ) to isGhost
    }

    /**
     * Records a foreground app transition for app-opening loop & rapid switching detection,
     * and tracks continuous mindless distracting session duration.
     */
    fun recordAppSwitch(
        window: BehaviorWindow,
        packageKey: String,
        nowMillis: Long,
        ownPackageName: String = ""
    ): BehaviorWindow {
        if (packageKey.isBlank()) return pruneWindow(window, nowMillis)
        val pruned = pruneWindow(window, nowMillis)
        val category = classifyAppCategory(packageKey, ownPackageName)
        val last = pruned.appSwitches.lastOrNull()
        val updatedSwitches = if (last != null && last.packageKey == packageKey && nowMillis - last.timestampMillis < 4_000L) {
            pruned.appSwitches
        } else {
            (pruned.appSwitches + AppSwitchEvent(nowMillis, packageKey)).takeLast(80)
        }
        val (nextDistApp, nextDistSince) = when {
            category.isDistracting && pruned.activeDistractingApp == packageKey && pruned.activeDistractingSinceMillis > 0L ->
                packageKey to pruned.activeDistractingSinceMillis
            category.isDistracting ->
                packageKey to nowMillis
            category == AppCategory.EXEMPT_ESSENTIAL && pruned.activeDistractingApp.isNotBlank() && pruned.activeDistractingSinceMillis > 0L ->
                // Ignore transient keyboard, notification shade, or system UI glances so continuous usage tracking stays accurate
                pruned.activeDistractingApp to pruned.activeDistractingSinceMillis
            else ->
                "" to 0L
        }
        return pruned.copy(
            appSwitches = updatedSwitches,
            activeDistractingApp = nextDistApp,
            activeDistractingSinceMillis = nextDistSince
        )
    }

    /**
     * Optional privacy-safe interaction timestamp (zero text/coordinates inspected).
     */
    fun recordInteraction(window: BehaviorWindow, isScroll: Boolean, nowMillis: Long): BehaviorWindow {
        val pruned = pruneWindow(window, nowMillis)
        return if (isScroll) {
            pruned.copy(scrollTimestamps = (pruned.scrollTimestamps + nowMillis).takeLast(80))
        } else {
            pruned.copy(tapTimestamps = (pruned.tapTimestamps + nowMillis).takeLast(80))
        }
    }

    fun recordInterventionTriggered(window: BehaviorWindow, nowMillis: Long): BehaviorWindow {
        val pruned = pruneWindow(window, nowMillis)
        val nextLevel = if (pruned.lastTriggerTimestampMillis > 0L &&
            nowMillis - pruned.lastTriggerTimestampMillis <= ESCALATION_RECOVERY_MS
        ) {
            (pruned.escalationLevel + 1).coerceAtMost(SMART_COOLDOWN_LADDER_MINUTES.lastIndex)
        } else {
            0
        }
        return pruned.copy(
            lastTriggerTimestampMillis = nowMillis,
            escalationLevel = nextLevel
        )
    }

    fun computeSmartCooldownMinutes(baseCooldownMinutes: Int, escalationLevel: Int): Int {
        val safeIdx = escalationLevel.coerceIn(0, SMART_COOLDOWN_LADDER_MINUTES.lastIndex)
        val ladderVal = SMART_COOLDOWN_LADDER_MINUTES[safeIdx]
        return maxOf(baseCooldownMinutes.coerceIn(1, 10), ladderVal).coerceAtMost(10)
    }

    fun computeSelfControlScore(
        triggeredImpulses: Int,
        resistedImpulses: Int,
        ghostChecks: Int
    ): Int {
        if (triggeredImpulses <= 0 && ghostChecks <= 0) return 96
        val safeResisted = resistedImpulses.coerceIn(0, maxOf(triggeredImpulses, resistedImpulses))
        val resistanceRatio = if (triggeredImpulses > 0) {
            safeResisted.toFloat() / triggeredImpulses.toFloat()
        } else {
            1.0f
        }
        val ghostPenalty = (ghostChecks * 3).coerceAtMost(35)
        val base = (65f + 35f * resistanceRatio).roundToInt() - ghostPenalty
        return base.coerceIn(10, 100)
    }

    fun analyzeHabitProfile(hourlyCounts: List<Int>): HabitInsight {
        val normalized = List(24) { idx -> hourlyCounts.getOrNull(idx)?.coerceAtLeast(0) ?: 0 }
        val total = normalized.sum()
        if (total < 3) {
            return HabitInsight(
                peakHourOfDay = -1,
                peakHourCount = 0,
                totalSamples = total,
                hourlyDistribution = normalized,
                labelBn = "ডেটা জমা হচ্ছে (ন্যূনতম ৩টি ইভেন্ট দরকার)"
            )
        }
        val peakHour = normalized.indices.maxByOrNull { normalized[it] } ?: 0
        val peakCount = normalized[peakHour]
        val endHour = (peakHour + 1) % 24
        return HabitInsight(
            peakHourOfDay = peakHour,
            peakHourCount = peakCount,
            totalSamples = total,
            hourlyDistribution = normalized,
            labelBn = "সবচেয়ে ঝুঁকিপূর্ণ সময়: %02d:00–%02d:00 (%d বার)".format(peakHour, endHour, peakCount)
        )
    }

    fun habitLearnedMultiplier(
        nowMillis: Long,
        hourlyCounts: List<Int>,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Float {
        val insight = analyzeHabitProfile(hourlyCounts)
        if (insight.peakHourOfDay < 0 || insight.totalSamples < 8) return 1.0f
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val currentHour = cal.get(Calendar.HOUR_OF_DAY)
        val curCount = insight.hourlyDistribution.getOrElse(currentHour) { 0 }
        val share = curCount.toFloat() / insight.totalSamples.coerceAtLeast(1)
        return when {
            share >= 0.22f -> 1.12f
            share >= 0.14f -> 1.06f
            else -> 1.0f
        }
    }

    fun circadianMultiplier(
        nowMillis: Long,
        lateNightBoostEnabled: Boolean,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Float {
        if (!lateNightBoostEnabled) return 1.0f
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            23, 0, 1, 2, 3, 4 -> 1.16f
            22, 5 -> 1.08f
            else -> 1.0f
        }
    }

    fun parseHourlyHistogram(raw: String?): List<Int> {
        if (raw.isNullOrBlank()) return List(24) { 0 }
        val parts = raw.split(",")
        return List(24) { idx -> parts.getOrNull(idx)?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 0 }
    }

    fun serializeHourlyHistogram(counts: List<Int>): String {
        return List(24) { idx -> counts.getOrNull(idx)?.coerceAtLeast(0) ?: 0 }.joinToString(",")
    }

    /**
     * Core mathematical evaluation of Smart Impulse Control (SIC) behavioral risk (0..100).
     * Eliminates binary threshold double-counting and applies real rest decay, category filter,
     * circadian factor, and learned hourly habit factor.
     */
    fun evaluate(
        window: BehaviorWindow,
        nowMillis: Long,
        sensitivity: Sensitivity = Sensitivity.BALANCED,
        lateNightBoostEnabled: Boolean = true,
        hourlyHabitCounts: List<Int> = emptyList(),
        currentPackageName: String = "",
        ownPackageName: String = "",
        baseCooldownMinutes: Int = 2,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Evaluation {
        val pruned = pruneWindow(window, nowMillis)

        // 1. Unlock Frequency Score (U, 22%): smooth non-overlapping exponential intensity (10m + 60m)
        val fiveMinCutoff = nowMillis - SAME_APP_LOOP_WINDOW_MS
        val tenMinCutoff = nowMillis - PICKUP_WINDOW_MS
        val pickups5m = pruned.pickupTimestamps.count { it >= fiveMinCutoff }
        val pickups10m = pruned.pickupTimestamps.filter { it >= tenMinCutoff }
        val pickups1h = pruned.pickupTimestamps
        val unlockEnergy10m = pickups10m.sumOf { exp(-((nowMillis - it).coerceAtLeast(0L)) / UNLOCK_TAU_MS) }.toFloat()
        val pickupScore10m = ((unlockEnergy10m / 3.8f) * 100f).coerceIn(0f, 100f)
        val pickupScore1h = ((pickups1h.size / 14f) * 100f).coerceIn(0f, 100f)
        val pickupScore = (pickupScore10m * 0.72f + pickupScore1h * 0.28f).coerceIn(0f, 100f)

        // Collapse consecutive identical packages before counting transitions & A->B->A ping-pong loops
        val collapsedSwitches = mutableListOf<AppSwitchEvent>()
        for (ev in pruned.appSwitches) {
            if (collapsedSwitches.lastOrNull()?.packageKey != ev.packageKey) {
                collapsedSwitches.add(ev)
            }
        }

        // 2. Same-App Opening Loop Score (L, 18%): reopening the same app repeatedly within 5 minutes
        val recentOpens5m = collapsedSwitches.filter { it.timestampMillis >= fiveMinCutoff }
        val countsByPkg = recentOpens5m.groupingBy { it.packageKey }.eachCount()
        val maxSameAppOpens5m = countsByPkg.values.maxOrNull() ?: 0
        val loopEnergy = recentOpens5m.sumOf { ev ->
            val pkgCount = countsByPkg[ev.packageKey] ?: 0
            if (pkgCount >= 2) {
                exp(-((nowMillis - ev.timestampMillis).coerceAtLeast(0L)) / LOOP_TAU_MS) * 0.7
            } else {
                0.0
            }
        }.toFloat()
        val appOpenLoopScore = ((loopEnergy / 3.2f) * 100f).coerceIn(0f, 100f)

        // 3. Rapid App Switching Score (S, 15%): rapid switches & A->B->A ping-pong reflex loops
        var rapidSwitchCount = 0
        var pingPongLoops = 0
        var switchEnergy = 0.0
        for (i in 1 until collapsedSwitches.size) {
            val prev = collapsedSwitches[i - 1]
            val curr = collapsedSwitches[i]
            val gap = (curr.timestampMillis - prev.timestampMillis).coerceAtLeast(0L)
            if (gap <= RAPID_SWITCH_THRESHOLD_MS) {
                rapidSwitchCount++
                val age = (nowMillis - curr.timestampMillis).coerceAtLeast(0L)
                switchEnergy += exp(-age / SWITCH_TAU_MS)
            }
            if (i >= 2) {
                val twoBack = collapsedSwitches[i - 2]
                if (curr.packageKey == twoBack.packageKey && curr.packageKey != prev.packageKey) {
                    pingPongLoops++
                    val age = (nowMillis - curr.timestampMillis).coerceAtLeast(0L)
                    switchEnergy += 0.90 * exp(-age / SWITCH_TAU_MS)
                }
            }
        }
        val switchScore = ((switchEnergy.toFloat() / 4.8f) * 100f).coerceIn(0f, 100f)

        // 4. Continuous Mindless Usage Duration (D, 18%): 15m+ continuous session on distracting app
        val continuousMinutes = if (pruned.activeDistractingApp.isNotBlank() &&
            pruned.activeDistractingSinceMillis in 1L..nowMillis
        ) {
            ((nowMillis - pruned.activeDistractingSinceMillis) / 60_000L).toInt().coerceAtLeast(0)
        } else {
            0
        }
        val continuousUsageScore = ((continuousMinutes / 20f) * 100f).coerceIn(0f, 100f)

        // 5. Compulsive No-Notification Checking & Ghost Check Score (N, 17%)
        val noNotifEnergy = pruned.noNotifCheckTimestamps
            .sumOf { exp(-((nowMillis - it).coerceAtLeast(0L)) / NO_NOTIF_TAU_MS) }.toFloat()
        val ghostEnergy = pruned.ghostCheckTimestamps
            .sumOf { exp(-((nowMillis - it).coerceAtLeast(0L)) / NO_NOTIF_TAU_MS) }.toFloat()
        val noNotifCheckScore = ((noNotifEnergy / 4.0f) * 100f).coerceIn(0f, 100f)
        val ghostScore = ((ghostEnergy / 3.0f) * 100f).coerceIn(0f, 100f)
        val combinedCheckingScore = (noNotifCheckScore * 0.50f + ghostScore * 0.50f).coerceIn(0f, 100f)

        // 6. Optional Privacy-Safe Interaction Burst Score (T, 10%)
        val tapEnergy = pruned.tapTimestamps.sumOf { exp(-((nowMillis - it).coerceAtLeast(0L)) / TAP_TAU_MS) }.toFloat()
        val scrollEnergy = pruned.scrollTimestamps.sumOf { exp(-((nowMillis - it).coerceAtLeast(0L)) / TAP_TAU_MS) }.toFloat()
        val combinedBurstEnergy = tapEnergy * 1.0f + scrollEnergy * 0.75f
        val tapBurstScore = (((combinedBurstEnergy - 3.0f).coerceAtLeast(0f)) / 13.0f * 100f).coerceIn(0f, 100f)

        // Idle Return / Gradual Recovery Decay (R)
        val idleMs = if (pruned.currentSessionStartMillis == 0L && pruned.lastScreenOffMillis in 1L..nowMillis) {
            (nowMillis - pruned.lastScreenOffMillis).coerceAtLeast(0L)
        } else {
            0L
        }
        val restDecay = if (idleMs > 0L) {
            exp(-(idleMs.toDouble() / REST_DECAY_WINDOW_MS.toDouble())).toFloat().coerceIn(0.25f, 1.0f)
        } else {
            1.0f
        }

        // Category weighting avoids penalizing productive/essential apps
        val categoryWeight = if (currentPackageName.isBlank()) {
            1.0f
        } else {
            classifyAppCategory(currentPackageName, ownPackageName).weight
        }
        val circ = circadianMultiplier(nowMillis, lateNightBoostEnabled, timeZone)
        val habitBoost = habitLearnedMultiplier(nowMillis, hourlyHabitCounts, timeZone)

        val raw = (
            pickupScore * WEIGHT_UNLOCK_FREQUENCY +
                appOpenLoopScore * WEIGHT_APP_OPEN_LOOP +
                switchScore * WEIGHT_APP_SWITCHING +
                continuousUsageScore * WEIGHT_CONTINUOUS_USAGE +
                combinedCheckingScore * WEIGHT_NO_NOTIF_CHECK +
                tapBurstScore * WEIGHT_SCROLL_INTERACTION
            ).coerceIn(0f, 100f)

        val finalRisk = (raw * restDecay * circ * habitBoost * sensitivity.multiplier * categoryWeight)
            .roundToInt()
            .coerceIn(0, 100)

        val tier = when {
            finalRisk >= 75 -> InterventionTier.COOLDOWN
            finalRisk >= 50 -> InterventionTier.FRICTION
            finalRisk >= 25 -> InterventionTier.AWARENESS
            else -> InterventionTier.CALM
        }

        val dominantPair = listOf(
            pickupScore to "ঘন ঘন ফোন আনলক",
            appOpenLoopScore to "একই অ্যাপ বারবার খোলা",
            switchScore to "দ্রুত অ্যাপ পরিবর্তন",
            continuousUsageScore to "দীর্ঘ উদ্দেশ্যহীন ব্যবহার",
            combinedCheckingScore to "নোটিফিকেশন ছাড়া বারবার চেক",
            tapBurstScore to "অহেতুক স্ক্রল ও ট্যাপ"
        ).maxByOrNull { it.first }
        val dominantBn = if ((dominantPair?.first ?: 0f) < 15f) "স্বাভাবিক ব্যবহার" else (dominantPair?.second ?: "স্বাভাবিক ব্যবহার")

        val (insightBn, insightEn) = when (tier) {
            InterventionTier.CALM -> Pair(
                "মন শান্ত ও নিয়ন্ত্রিত আছে। কোনো অপ্রয়োজনীয় লুপ ধরা পড়েনি।",
                "Calm and intentional usage. No compulsive loop detected."
            )
            InterventionTier.AWARENESS -> Pair(
                "তুমি কি সত্যিই ফোন ব্যবহার করতে চাও, নাকি অভ্যাসবশত ফোন খুলেছ? ($dominantBn)",
                "Are you opening your phone intentionally, or out of habit? ($dominantBn)"
            )
            InterventionTier.FRICTION -> Pair(
                "উচ্চ ঝুঁকি ($dominantBn)। চালিয়ে যাওয়ার আগে একটু থেমে উদ্দেশ্য যাচাই করুন।",
                "High risk ($dominantBn). Pause briefly and confirm your intention."
            )
            InterventionTier.COOLDOWN -> Pair(
                "অতিরিক্ত ইমপালস লুপ! নির্বাচিত অ্যাপে সাময়িক কুল-ডাউন ও ফোকাস মোড চালু করুন।",
                "Critical impulse loop! Start a mindful cool-down reset or Focus Mode."
            )
        }

        return Evaluation(
            riskScore = finalRisk,
            rawScore = raw,
            pickupScore = pickupScore,
            appOpenLoopScore = appOpenLoopScore,
            switchScore = switchScore,
            continuousUsageScore = continuousUsageScore,
            noNotifCheckScore = combinedCheckingScore,
            tapBurstScore = tapBurstScore,
            ghostCheckScore = ghostScore,
            circadianMultiplier = circ,
            habitLearnedBoost = habitBoost,
            restDecayFactor = restDecay,
            categoryWeightApplied = categoryWeight,
            tier = tier,
            pickupsLast5Min = pickups5m,
            pickupsLast10Min = pickups10m.size,
            pickupsLastHour = pickups1h.size,
            ghostChecksLast30Min = pruned.ghostCheckTimestamps.size,
            noNotifChecksLast30Min = pruned.noNotifCheckTimestamps.size,
            maxSameAppOpens5Min = maxSameAppOpens5m,
            pingPongLoopsLast5Min = pingPongLoops,
            rapidSwitchesLast5Min = rapidSwitchCount,
            continuousDistractingMinutes = continuousMinutes,
            tapsLast30Sec = pruned.tapTimestamps.size,
            scrollsLast30Sec = pruned.scrollTimestamps.size,
            suggestedCooldownMinutes = computeSmartCooldownMinutes(baseCooldownMinutes, pruned.escalationLevel),
            escalationLevel = pruned.escalationLevel,
            insightBn = insightBn,
            insightEn = insightEn,
            dominantTriggerBn = dominantBn
        )
    }

    /**
     * Packages that are ALWAYS exempt from Smart Impulse Control pauses (emergency & system safety).
     */
    fun isAlwaysExemptPackage(packageName: String, ownPackageName: String): Boolean {
        if (packageName.isBlank() || packageName == ownPackageName) return true
        val lower = packageName.lowercase()
        return lower.contains("dialer") ||
            lower.contains("telecom") ||
            lower.contains("incallui") ||
            lower.contains("emergency") ||
            lower.contains("contacts") ||
            lower.contains("clock") ||
            lower.contains("alarm") ||
            lower.contains("maps") ||
            lower.contains("camera") ||
            lower.contains("messaging") ||
            lower.contains("mms") ||
            lower == "com.android.settings" ||
            lower == "com.android.systemui" ||
            lower.contains("inputmethod") ||
            lower.contains("keyboard") ||
            lower.contains("honeyboard") ||
            lower.contains("gboard")
    }

    fun formatRemainingCooldown(remainingMs: Long): String {
        val totalSec = ((remainingMs.coerceAtLeast(0L) + 999L) / 1000L).toInt()
        val min = totalSec / 60
        val sec = totalSec % 60
        return "%d:%02d".format(min, sec)
    }
}
