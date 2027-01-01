package com.example.intelligence

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.tanh

/**
 * ENGINE A: DIGITAL GUARDIAN ENGINE (DGE)
 *
 * Implements:
 *   1. HBA — Human Behavior Analysis
 *   2. PUA — Predictive Usage Algorithm
 *   3. ACR — Adaptive Control Regulation (with hysteresis)
 *   4. RPA — Repetitive Pattern Analysis
 *   5. IEM — Intelligent Enforcement Mechanism
 *
 * Zero cloud dependency, zero double-counting, bounded O(1) computation.
 */
object DigitalGuardianEngine {

    data class HbaResult(
        val unlockFrequencyScore: Float,
        val sessionDurationScore: Float,
        val behavioralDeviationScore: Float,
        val confidence: Float,
        val summary: String
    )

    data class PuaResult(
        val peakHourOfDay: Int,
        val currentHourRiskFactor: Float,
        val isHighRiskWindowNow: Boolean,
        val preventiveReminderEn: String,
        val preventiveReminderBn: String
    )

    data class RpaResult(
        val repetitiveUsageScore: Float,
        val loopIntensity: Float,
        val checkingIntensity: Float,
        val dominantPattern: String
    )

    data class AcrResult(
        val nextLevel: ApicControlLevel,
        val hysteresisHeld: Boolean,
        val adaptiveRiskScore: Int
    )

    /**
     * 1. HBA — Human Behavior Analysis
     * Uses smooth saturating tanh curves against user-configurable reference scales
     * and compares current velocity against the personal EWMA baseline.
     */
    fun analyzeBehavior(
        input: ApicTelemetryInput,
        thresholds: ApicThresholds = ApicThresholds()
    ): HbaResult {
        val t = thresholds.sanitized()

        // Smooth saturating Unlock Frequency Score (avoids binary step jumps)
        val combinedUnlockRate = input.unlocksLast10Min.toFloat() * 0.78f +
            (input.unlocksLastHour.toFloat() / 6f) * 0.22f
        val unlockScore = (tanh((combinedUnlockRate / t.unlockPer10mRef).toDouble()) * 100.0)
            .toFloat()
            .coerceIn(0f, 100f)

        // Session Duration Score combining continuous session & daily limit utilization
        val contRatio = input.continuousSessionMinutes.toFloat() / t.maxContinuousMinutesRef
        val dailyRatio = if (input.personalDailyLimitMinutes > 0) {
            input.todayScreenMinutes.toFloat() / input.personalDailyLimitMinutes.toFloat()
        } else {
            0f
        }
        val sessionScore = (
            (contRatio.coerceIn(0f, 1.5f) / 1.5f) * 65f +
                (dailyRatio.coerceIn(0f, 1.5f) / 1.5f) * 35f
            ).coerceIn(0f, 100f)

        // Behavioral Deviation Score (positive deviation above personal baseline only)
        val baselineUnlock = input.baseline.ewmaUnlockRate10m.coerceAtLeast(0.8f)
        val baselineSwitch = input.baseline.ewmaSwitchesPer10m.coerceAtLeast(1.0f)
        val unlockZ = ((input.unlocksLast10Min - baselineUnlock) / baselineUnlock).coerceAtLeast(0f)
        val switchZ = ((input.rapidSwitchesLast10Min - baselineSwitch) / baselineSwitch).coerceAtLeast(0f)
        val deviationScore = (tanh((0.55 * unlockZ + 0.45 * switchZ) / 1.6) * 100.0)
            .toFloat()
            .coerceIn(0f, 100f)

        // Observation confidence accounts for cold start & missing permissions/signals
        val obsFactor = (input.baseline.observationCount.toFloat() / t.minObservationsForHighConfidence.toFloat())
            .coerceIn(0.25f, 1.0f)
        val missingPenalty = (1.0f - (input.missingSignalCount.coerceIn(0, 6) * 0.10f)).coerceIn(0.4f, 1.0f)
        val confidence = (obsFactor * missingPenalty).coerceIn(0.20f, 1.0f)

        val summary = when {
            deviationScore >= 60f -> "Well above personal baseline (+${deviationScore.roundToInt()}%)"
            unlockScore >= 55f -> "Frequent unlock velocity (${input.unlocksLast10Min}/10m)"
            sessionScore >= 60f -> "Extended active session (${input.continuousSessionMinutes}m)"
            else -> "Within normal personal baseline"
        }

        return HbaResult(
            unlockFrequencyScore = unlockScore,
            sessionDurationScore = sessionScore,
            behavioralDeviationScore = deviationScore,
            confidence = confidence,
            summary = summary
        )
    }

    /**
     * 4. RPA — Repetitive Pattern Analysis
     * Separates same-app open loops, ping-pong A->B->A switching, and unprompted checking
     * without double-counting overlapping unlock events.
     */
    fun analyzeRepetitivePatterns(
        input: ApicTelemetryInput,
        thresholds: ApicThresholds = ApicThresholds()
    ): RpaResult {
        val t = thresholds.sanitized()
        val sameAppRatio = (input.sameAppLaunchesLast5Min.toFloat() / t.repeatLaunchPer5mRef).coerceIn(0f, 1.4f)
        val switchRatio = (input.rapidSwitchesLast10Min.toFloat() / t.rapidSwitchesPer10mRef).coerceIn(0f, 1.4f)
        val pingPongBoost = (input.pingPongLoopsLast5Min * 0.22f).coerceIn(0f, 0.55f)
        val loopIntensity = (tanh((sameAppRatio * 0.55 + switchRatio * 0.30 + pingPongBoost * 0.45)) * 100.0)
            .toFloat()
            .coerceIn(0f, 100f)

        val unpromptedScore = (tanh((input.unpromptedChecksLast30Min / 5.0)) * 100.0).toFloat()
        val ghostScore = (tanh((input.ghostChecksLast30Min / 4.0)) * 100.0).toFloat()
        val checkingIntensity = (unpromptedScore * 0.55f + ghostScore * 0.45f).coerceIn(0f, 100f)

        val combined = (loopIntensity * 0.58f + checkingIntensity * 0.42f).coerceIn(0f, 100f)
        val dominant = when {
            input.sameAppLaunchesLast5Min >= 3 -> "Same-app reopening loop"
            input.pingPongLoopsLast5Min >= 2 -> "Rapid A-B-A app ping-pong"
            input.ghostChecksLast30Min >= 2 -> "Empty ghost checking"
            input.unpromptedChecksLast30Min >= 3 -> "Unprompted no-alert checks"
            else -> "No compulsive loop"
        }

        return RpaResult(
            repetitiveUsageScore = combined,
            loopIntensity = loopIntensity,
            checkingIntensity = checkingIntensity,
            dominantPattern = dominant
        )
    }

    /**
     * 2. PUA — Predictive Usage Algorithm
     * Forecasts high-risk hours from the locally learned 24-hour histogram
     * and flags proactive reminders without cloud ML.
     */
    fun predictUsageRisk(
        input: ApicTelemetryInput,
        timeZone: TimeZone = TimeZone.getDefault()
    ): PuaResult {
        val hist = List(24) { idx -> input.baseline.hourlyRiskHistogram.getOrNull(idx)?.coerceAtLeast(0) ?: 0 }
        val total = hist.sum()
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = input.nowMillis }
        val curHour = cal.get(Calendar.HOUR_OF_DAY)

        if (total < 6) {
            val coldFactor = when {
                input.isLateNight || curHour in 23..23 || curHour in 0..4 -> 1.14f
                curHour in 21..22 -> 1.07f
                curHour in 6..10 -> 0.96f
                else -> 1.0f
            }
            val coldHighRisk = coldFactor >= 1.07f
            return PuaResult(
                peakHourOfDay = -1,
                currentHourRiskFactor = coldFactor,
                isHighRiskWindowNow = coldHighRisk,
                preventiveReminderEn = when {
                    curHour in 23..23 || curHour in 0..4 -> "Late-night hours often trigger scrolling. Keep wind-down gentle."
                    curHour in 21..22 -> "Evening wind-down window. Consider dimming distractions."
                    else -> "Learning your personal hourly rhythm offline."
                },
                preventiveReminderBn = when {
                    curHour in 23..23 || curHour in 0..4 -> "রাতের গভীর সময়ে স্ক্রলিংয়ের ঝুঁকি বেশি থাকে।"
                    curHour in 21..22 -> "রাতের প্রস্তুতির সময়—অপ্রয়োজনীয় স্ক্রলিং কমিয়ে রাখুন।"
                    else -> "আপনার দৈনিক অভ্যাসের প্যাটার্ন অফলাইনে শেখা হচ্ছে।"
                }
            )
        }

        val peakHour = hist.indices.maxByOrNull { hist[it] } ?: curHour
        val curShare = hist[curHour].toFloat() / total.toFloat()
        val avgShare = 1f / 24f
        val relativeLift = (curShare / avgShare).coerceIn(0.8f, 3.0f)
        val rawFactor = (1.0f + (relativeLift - 1.0f) * 0.08f).coerceIn(0.95f, 1.16f)
        val factor = if (input.isLateNight) (rawFactor * 1.06f).coerceAtMost(1.20f) else rawFactor
        val isHighRisk = curShare >= 0.14f || input.isLateNight

        val endHour = (peakHour + 1) % 24
        val remEn = if (isHighRisk) {
            "High-risk window detected (%02d:00–%02d:00 historically). Consider a brief Focus session.".format(peakHour, endHour)
        } else {
            "Calm hour. Historical peak distraction window is %02d:00–%02d:00.".format(peakHour, endHour)
        }
        val remBn = if (isHighRisk) {
            "এই সময়টা আপনার জন্য ঝুঁকিপূর্ণ (আগের রেকর্ড অনুযায়ী %02d:00–%02d:00)।".format(peakHour, endHour)
        } else {
            "এখন স্বাভাবিক সময়। আপনার ঝুঁকিপূর্ণ সময় সাধারণত %02d:00–%02d:00।".format(peakHour, endHour)
        }

        return PuaResult(
            peakHourOfDay = peakHour,
            currentHourRiskFactor = factor,
            isHighRiskWindowNow = isHighRisk,
            preventiveReminderEn = remEn,
            preventiveReminderBn = remBn
        )
    }

    /**
     * 3. ACR — Adaptive Control Regulation
     * Applies smooth orthogonal risk weighting, confidence dampening,
     * self-regulation reward, and hysteresis to prevent flickering levels.
     */
    fun regulateLevel(
        rawCompositeRisk: Float,
        confidence: Float,
        sriReliefFactor: Float,
        puaFactor: Float,
        input: ApicTelemetryInput,
        thresholds: ApicThresholds = ApicThresholds()
    ): AcrResult {
        val t = thresholds.sanitized()
        // Low confidence gently damps extreme scores toward baseline rather than over-locking
        val dampedRaw = rawCompositeRisk * (0.72f + 0.28f * confidence)
        val adjusted = (dampedRaw * puaFactor * sriReliefFactor * input.sensitivityMultiplier.coerceIn(0.65f, 1.35f))
            .roundToInt()
            .coerceIn(0, 100)

        // Strict Level 3 requires either explicit user strict permission or active study/curfew/focus rule
        val allowStrict = input.userConfiguredStrictAllowed ||
            input.studyLockActive ||
            input.nightCurfewActive ||
            input.focusSessionActive

        val rawCandidate = when {
            adjusted >= t.strictEnter && allowStrict -> ApicControlLevel.STRICT
            adjusted >= t.moderateEnter -> ApicControlLevel.MODERATE
            adjusted >= t.gentleEnter -> ApicControlLevel.GENTLE
            else -> ApicControlLevel.NORMAL
        }

        // Hysteresis: stepping DOWN requires BOTH dropping below (enterThreshold - hysteresisBand)
        // AND satisfying a minimum dwell time for MODERATE/STRICT so protection never flaps.
        val prev = input.previousLevel
        val dwellElapsedMs = if (input.previousLevelEnteredAtMillis in 1L..input.nowMillis) {
            input.nowMillis - input.previousLevelEnteredAtMillis
        } else {
            Long.MAX_VALUE
        }
        val minDwellRequiredMs = if (prev.level >= 2) 45_000L else 0L
        val dwellHolding = rawCandidate.level < prev.level && dwellElapsedMs < minDwellRequiredMs
        val bandHolding = when {
            rawCandidate.level >= prev.level -> false
            prev == ApicControlLevel.STRICT && adjusted >= (t.strictEnter - t.hysteresisBand) -> true
            prev == ApicControlLevel.MODERATE && adjusted >= (t.moderateEnter - t.hysteresisBand) -> true
            prev == ApicControlLevel.GENTLE && adjusted >= (t.gentleEnter - t.hysteresisBand) -> true
            else -> false
        }
        val hysteresisHeld = bandHolding || dwellHolding

        val finalLevel = if (hysteresisHeld) prev else rawCandidate
        return AcrResult(
            nextLevel = finalLevel,
            hysteresisHeld = hysteresisHeld,
            adaptiveRiskScore = adjusted
        )
    }

    /**
     * 5. IEM — Intelligent Enforcement Mechanism
     * Selects the least restrictive effective action, honoring Emergency-Aware Intelligence.
     */
    fun selectAction(
        level: ApicControlLevel,
        emergencyBypass: Boolean,
        breakRecommended: Boolean,
        notificationFatigueScore: Float,
        userDeclaredWorkIntent: Boolean,
        input: ApicTelemetryInput
    ): ApicRecommendedAction {
        if (emergencyBypass) return ApicRecommendedAction.EMERGENCY_ALLOW
        if (userDeclaredWorkIntent && level.level <= 2 && !input.studyLockActive) {
            return ApicRecommendedAction.ALLOW
        }
        return when (level) {
            ApicControlLevel.NORMAL -> when {
                breakRecommended -> ApicRecommendedAction.SUGGEST_BREAK
                notificationFatigueScore >= 70f -> ApicRecommendedAction.ENABLE_BATCHING
                else -> ApicRecommendedAction.ALLOW
            }
            ApicControlLevel.GENTLE -> when {
                breakRecommended -> ApicRecommendedAction.SUGGEST_BREAK
                notificationFatigueScore >= 65f -> ApicRecommendedAction.ENABLE_BATCHING
                else -> ApicRecommendedAction.AWARENESS_NUDGE
            }
            ApicControlLevel.MODERATE -> when {
                input.focusSessionActive -> ApicRecommendedAction.MINDFUL_PAUSE
                input.unpromptedChecksLast30Min >= 3 -> ApicRecommendedAction.START_FOCUS
                else -> ApicRecommendedAction.MINDFUL_PAUSE
            }
            ApicControlLevel.STRICT -> ApicRecommendedAction.APPLY_RESTRICTION
        }
    }

    /**
     * Exponential time decay helper shared across APIC engines.
     */
    fun exponentialDecay(ageMillis: Long, halfLifeMillis: Long): Float {
        if (ageMillis <= 0L) return 1.0f
        if (halfLifeMillis <= 0L) return 0.0f
        val lambda = 0.69314718 / halfLifeMillis.toDouble()
        return exp(-lambda * ageMillis.toDouble()).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Safe percentage delta helper used in explainability strings.
     */
    fun percentDelta(current: Float, baseline: Float): Int {
        if (baseline <= 0.001f) return 0
        return abs(((current - baseline) / baseline) * 100f).roundToInt()
    }
}
