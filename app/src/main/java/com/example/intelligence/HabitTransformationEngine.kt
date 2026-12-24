package com.example.intelligence

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.roundToInt
import kotlin.math.tanh

/**
 * ENGINE B: HABIT TRANSFORMATION ENGINE (HTE)
 *
 * Implements:
 *   6.  DCI — Digital Compulsion Index (0..100, non-medical behavioral indicator)
 *   7.  FDI — Focus Drift Intelligence
 *   8.  ULI — Unnecessary Launch Identification (context-aware, never assumes all short opens are bad)
 *   9.  BRI — Break Recovery Intelligence
 *   10. HAI — Habit Adaptation Intelligence (EWMA baseline learning)
 *   11. SRI — Self-Regulation Intelligence (gradual friction relief rewarding resistance)
 *   12. RRI — Recovery & Relapse Intelligence (non-punitive setback recovery)
 */
object HabitTransformationEngine {

    // Orthogonalized DCI weights (sum = 1.00f) to prevent double counting correlated inputs
    const val DCI_W_FREQUENCY = 0.25f
    const val DCI_W_REPETITION = 0.28f
    const val DCI_W_DURATION = 0.25f
    const val DCI_W_LIMIT_OVERRUN = 0.22f

    data class BreakRecommendation(
        val shouldBreak: Boolean,
        val suggestedBreakMinutes: Int,
        val reasonEn: String,
        val reasonBn: String
    )

    data class RecoveryPlan(
        val setbackDetected: Boolean,
        val severity: String,
        val actionEn: String,
        val actionBn: String
    )

    data class SriResult(
        val effectivenessScore: Float,
        val resistanceRatio: Float,
        val reliefMultiplier: Float
    )

    /**
     * 6. DCI — Digital Compulsion Index (0..100)
     * Explicitly a behavioral self-reflection index — NOT a medical or clinical diagnosis.
     */
    fun computeDigitalCompulsionIndex(
        unlockFrequencyScore: Float,
        repetitiveUsageScore: Float,
        sessionDurationScore: Float,
        todayScreenMinutes: Int,
        personalDailyLimitMinutes: Int
    ): Int {
        val overrunScore = if (personalDailyLimitMinutes > 0) {
            val ratio = (todayScreenMinutes.toFloat() / personalDailyLimitMinutes.toFloat()).coerceIn(0f, 1.6f)
            ((ratio - 0.5f).coerceAtLeast(0f) / 1.1f * 100f).coerceIn(0f, 100f)
        } else {
            0f
        }
        val dci = (
            unlockFrequencyScore * DCI_W_FREQUENCY +
                repetitiveUsageScore * DCI_W_REPETITION +
                sessionDurationScore * DCI_W_DURATION +
                overrunScore * DCI_W_LIMIT_OVERRUN
            ).roundToInt().coerceIn(0, 100)
        return dci
    }

    /**
     * 7. FDI — Focus Drift Intelligence
     * Quantifies interruptions & unnecessary switching during active focus/study sessions.
     */
    fun computeFocusInterruptionScore(input: ApicTelemetryInput): Float {
        if (!input.focusSessionActive && !input.studyLockActive) {
            // Outside explicit focus, drift only tracks extreme switch churn
            return (tanh((input.rapidSwitchesLast10Min / 14.0)) * 45.0).toFloat().coerceIn(0f, 100f)
        }
        val intScore = (tanh((input.focusInterruptionsLastSession / 4.0)) * 100.0).toFloat()
        val switchScore = (tanh((input.rapidSwitchesLast10Min / 6.0)) * 100.0).toFloat()
        return (intScore * 0.65f + switchScore * 0.35f).coerceIn(0f, 100f)
    }

    /**
     * 8. ULI — Unnecessary Launch Identification
     * Returns probability [0.0..1.0] that the most recent app launch was habitual rather
     * than intentional. Never assumes every short launch is unnecessary (e.g., quick alarm
     * check, replying to an urgent notification, or declared work intent drops probability).
     */
    fun estimateUnnecessaryLaunchProbability(
        input: ApicTelemetryInput,
        isDistractingCategory: Boolean
    ): Float {
        if (input.isEmergencyOrSystemCall || input.userDeclaredWorkIntent) return 0.05f
        var prob = if (isDistractingCategory) 0.38f else 0.12f
        if (!input.notificationArrivedRecently) prob += 0.22f else prob -= 0.16f
        if (input.lastLaunchDurationSeconds in 1..20 && !input.notificationArrivedRecently) prob += 0.18f
        if (input.sameAppLaunchesLast5Min >= 3) prob += 0.20f
        if (input.focusSessionActive || input.studyLockActive) prob += 0.14f
        if (input.isLateNight && isDistractingCategory) prob += 0.10f
        return prob.coerceIn(0.02f, 0.96f)
    }

    /**
     * 9. BRI — Break Recovery Intelligence
     * Recommends proportional restorative breaks for prolonged sessions.
     */
    fun evaluateBreakRecovery(
        input: ApicTelemetryInput,
        thresholds: ApicThresholds = ApicThresholds()
    ): BreakRecommendation {
        val t = thresholds.sanitized()
        val activeFocusOrScreen = maxOf(input.continuousSessionMinutes, input.focusSessionMinutesElapsed)
        return when {
            activeFocusOrScreen >= t.breakRecommendMinutes + 35 -> BreakRecommendation(
                shouldBreak = true,
                suggestedBreakMinutes = 10,
                reasonEn = "Extended ${activeFocusOrScreen}m session. Take a 10-min screen-free walk or eye rest.",
                reasonBn = "টানা ${activeFocusOrScreen} মিনিট চলছে। ১০ মিনিট স্ক্রিন থেকে দূরে গিয়ে চোখ ও মনের বিশ্রাম নিন।"
            )
            activeFocusOrScreen >= t.breakRecommendMinutes -> BreakRecommendation(
                shouldBreak = true,
                suggestedBreakMinutes = 5,
                reasonEn = "${activeFocusOrScreen}m continuous session. A 5-min stretch & 20-20-20 eye break refreshes focus.",
                reasonBn = "${activeFocusOrScreen} মিনিট হয়ে গেছে। ৫ মিনিটের সংক্ষিপ্ত বিরতি ও চোখের বিশ্রাম নিন।"
            )
            else -> BreakRecommendation(
                shouldBreak = false,
                suggestedBreakMinutes = 0,
                reasonEn = "Energy pace looks sustainable. Next rest suggested after ${t.breakRecommendMinutes}m.",
                reasonBn = "ব্যবহারের গতি স্বাভাবিক আছে। ${t.breakRecommendMinutes} মিনিট পর বিরতির পরামর্শ দেওয়া হবে।"
            )
        }
    }

    /**
     * 10. HAI — Habit Adaptation Intelligence
     * Computes Habit Improvement Score (0..100, 50 = neutral vs personal baseline)
     * and smoothly updates the local EWMA baseline.
     */
    fun computeHabitImprovementScore(
        currentDci: Int,
        baseline: ApicPersonalBaseline,
        resistanceRatio: Float
    ): Float {
        val dciGain = (baseline.ewmaDciScore - currentDci.toFloat()).coerceIn(-40f, 40f)
        val raw = 50f + dciGain * 0.9f + (resistanceRatio - 0.5f) * 28f
        return raw.coerceIn(0f, 100f)
    }

    fun updateBaseline(
        baseline: ApicPersonalBaseline,
        input: ApicTelemetryInput,
        currentDci: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): ApicPersonalBaseline {
        // Gentle EWMA learning rate prevents a single unusual day from distorting the baseline
        val alpha = if (baseline.observationCount < 5) 0.25f else 0.08f
        val nextUnlock = baseline.ewmaUnlockRate10m * (1f - alpha) + input.unlocksLast10Min * alpha
        val nextSwitch = baseline.ewmaSwitchesPer10m * (1f - alpha) + input.rapidSwitchesLast10Min * alpha
        val nextDaily = if (input.todayScreenMinutes > 0) {
            baseline.ewmaDailyScreenMinutes * (1f - alpha) + input.todayScreenMinutes * alpha
        } else {
            baseline.ewmaDailyScreenMinutes
        }
        val nextDci = baseline.ewmaDciScore * (1f - alpha) + currentDci * alpha

        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = input.nowMillis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val nextHist = List(24) { idx ->
            val prev = baseline.hourlyRiskHistogram.getOrNull(idx)?.coerceAtLeast(0) ?: 0
            if (idx == hour && currentDci >= 45) (prev + 1).coerceAtMost(999) else prev
        }

        return baseline.copy(
            ewmaUnlockRate10m = nextUnlock.coerceIn(0.5f, 25f),
            ewmaDailyScreenMinutes = nextDaily.coerceIn(15f, 720f),
            ewmaDciScore = nextDci.coerceIn(5f, 95f),
            ewmaSwitchesPer10m = nextSwitch.coerceIn(0.5f, 30f),
            observationCount = (baseline.observationCount + 1).coerceAtMost(100_000),
            lastUpdatedMillis = input.nowMillis,
            hourlyRiskHistogram = nextHist
        )
    }

    /**
     * 11. SRI — Self-Regulation Intelligence
     * Computes Intervention Effectiveness Score (0..100) from real intervention outcomes
     * and grants slight friction relief (0.85..1.00) when self-control is improving!
     */
    fun evaluateSelfRegulation(input: ApicTelemetryInput): SriResult {
        val resistanceRatio = if (input.triggeredInterventionsToday > 0) {
            (input.resistedInterventionsToday.toFloat() / input.triggeredInterventionsToday.toFloat()).coerceIn(0f, 1f)
        } else {
            0.85f
        }

        val effectivenessScore = if (input.recentOutcomes.isEmpty()) {
            (55f + resistanceRatio * 35f).coerceIn(0f, 100f)
        } else {
            val avg = input.recentOutcomes.map { out ->
                val compliancePts = if (out.complied) 60f else 15f
                val nonReopenPts = if (!out.returnedWithin60s) 25f else 0f
                val dropPts = ((out.riskBefore - out.riskAfter).coerceIn(-10, 40) / 40f * 15f).coerceAtLeast(0f)
                (compliancePts + nonReopenPts + dropPts).coerceIn(0f, 100f)
            }.average().toFloat()
            avg.coerceIn(0f, 100f)
        }

        // Users who consistently resist impulses earn lighter interventions (encouraging independence)
        val relief = when {
            input.triggeredInterventionsToday >= 2 && resistanceRatio >= 0.80f -> 0.85f
            input.triggeredInterventionsToday >= 2 && resistanceRatio >= 0.60f -> 0.92f
            else -> 1.0f
        }

        return SriResult(
            effectivenessScore = effectivenessScore,
            resistanceRatio = resistanceRatio,
            reliefMultiplier = relief
        )
    }

    /**
     * 12. RRI — Recovery & Relapse Intelligence
     * Detects routine setbacks WITHOUT punitive shaming and recommends realistic next steps.
     */
    fun evaluateRecoveryPlan(
        currentDci: Int,
        baseline: ApicPersonalBaseline,
        input: ApicTelemetryInput
    ): RecoveryPlan {
        val spike = currentDci - baseline.ewmaDciScore
        val overDailyLimit = input.personalDailyLimitMinutes > 0 &&
            input.todayScreenMinutes > input.personalDailyLimitMinutes

        return when {
            spike >= 25f || (overDailyLimit && currentDci >= 65) -> RecoveryPlan(
                setbackDetected = true,
                severity = "HIGH",
                actionEn = "No guilt — setbacks happen. Put the phone down for 5 minutes, take 3 slow breaths, and start a fresh 15-min Focus block.",
                actionBn = "কোনো অপরাধবোধ নয়—অভ্যাস গড়তে ওঠানামা স্বাভাবিক। ৫ মিনিট ফোন রেখে ৩টি গভীর শ্বাস নিন এবং ছোট ১৫ মিনিটের ফোকাস সেশন শুরু করুন।"
            )
            spike >= 14f || input.focusInterruptionsLastSession >= 3 -> RecoveryPlan(
                setbackDetected = true,
                severity = "MODERATE",
                actionEn = "Focus drifted slightly above your usual pace. Close one distracting tab and batch notifications for the next 30 minutes.",
                actionBn = "স্বাভাবিক গতির চেয়ে একটু বেশি বিচ্যুতি হয়েছে। একটি distracting অ্যাপ বন্ধ করে ৩০ মিনিট নোটিফিকেশন ব্যাচ করুন।"
            )
            else -> RecoveryPlan(
                setbackDetected = false,
                severity = "NONE",
                actionEn = "Steady routine. Keep small intentional choices going.",
                actionBn = "আপনার রুটিন স্থিতিশীল ও সুন্দর চলছে। এভাবেই এগিয়ে যান।"
            )
        }
    }
}
