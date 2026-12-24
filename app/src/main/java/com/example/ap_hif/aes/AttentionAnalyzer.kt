package com.example.ap_hif.aes

import com.example.ap_hif.core.HifTelemetryInput
import com.example.ap_hif.core.clamp

/**
 * Normalizes raw device usage signals into the four 0..100 risk indices (U, S, F, D)
 * required by EnergyModel. Handles missing permissions gracefully by reducing confidence.
 */
object AttentionAnalyzer {
    private const val CONTINUOUS_USAGE_REF_MIN = 45.0
    private const val SWITCHES_10M_REF = 10.0
    private const val UNLOCKS_10M_REF = 6.0
    private const val INTERRUPTIONS_REF = 5.0
    private const val NO_BREAK_REF_MIN = 60.0
    private const val SCROLL_LOOP_REF = 8.0
    private const val REPEAT_LAUNCH_5M_REF = 5.0
    private const val NOTIFICATIONS_10M_REF = 12.0

    fun extractFactors(input: HifTelemetryInput): AttentionFactorVector {
        val dailyLimit = input.dailyScreenLimitMinutes.coerceAtLeast(60).toDouble()
        val continuousRatio = clamp((input.continuousSessionMinutes.coerceAtLeast(0) / CONTINUOUS_USAGE_REF_MIN) * 100.0)
        val dailyRatio = clamp((input.todayScreenMinutes.coerceAtLeast(0) / dailyLimit) * 100.0)
        val u = clamp(0.65 * continuousRatio + 0.35 * dailyRatio)

        val switchRatio = clamp((input.appSwitchesLast10Min.coerceAtLeast(0) / SWITCHES_10M_REF) * 100.0)
        val unlockRatio = clamp((input.unlocksLast10Min.coerceAtLeast(0) / UNLOCKS_10M_REF) * 100.0)
        val s = clamp(0.60 * switchRatio + 0.40 * unlockRatio)

        val interruptionPenalty = clamp((input.focusInterruptionsLastSession.coerceAtLeast(0) / INTERRUPTIONS_REF) * 100.0)
        val focusTarget = input.focusTargetMinutesToday.coerceAtLeast(15).toDouble()
        val focusStreakQuality = clamp((input.focusStreakMinutesToday.coerceAtLeast(0) / focusTarget) * 100.0)
        val noBreakFatigue = clamp((input.minutesSinceLastBreak.coerceAtLeast(0) / NO_BREAK_REF_MIN) * 100.0)
        val f = clamp(0.55 * interruptionPenalty + 0.30 * (100.0 - focusStreakQuality) + 0.15 * noBreakFatigue)

        val scrollLoopScore = clamp((input.scrollingLoopEventsLast10Min.coerceAtLeast(0) / SCROLL_LOOP_REF) * 100.0)
        val repeatLaunchScore = clamp((input.repeatedSameAppLaunches5Min.coerceAtLeast(0) / REPEAT_LAUNCH_5M_REF) * 100.0)
        val notificationScore = clamp((input.notificationsLast10Min.coerceAtLeast(0) / NOTIFICATIONS_10M_REF) * 100.0)
        val d = clamp(0.50 * scrollLoopScore + 0.30 * repeatLaunchScore + 0.20 * notificationScore)

        val confidencePenalty = input.missingSensorCount.coerceIn(0, 3) * 0.18
        val selfReportBoost = if (input.selfReportedFocusRating in 1..5) 0.08 else 0.0
        val confidence = clamp(0.92 - confidencePenalty + selfReportBoost, 0.25, 1.0)

        return AttentionFactorVector(
            continuousUsageLoadU = u,
            appSwitchingVolatilityS = s,
            focusConsistencyDeficitF = f,
            distractionScrollDensityD = d,
            breakDurationMinutes = input.recentBreakDurationMinutes.coerceAtLeast(0),
            selfReportedFocusRating = input.selfReportedFocusRating,
            confidence = confidence
        )
    }
}
