package com.example

import com.example.intelligence.ApicAlgorithmCode
import com.example.intelligence.ApicControlLevel
import com.example.intelligence.ApicDecisionEngine
import com.example.intelligence.ApicInterventionOutcome
import com.example.intelligence.ApicPersonalBaseline
import com.example.intelligence.ApicRecommendedAction
import com.example.intelligence.ApicThresholds
import com.example.intelligence.ApicTelemetryInput
import com.example.intelligence.DigitalGuardianEngine
import com.example.intelligence.HabitTransformationEngine
import com.example.intelligence.OfflineCognitiveEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ApicIntelligenceCoreTest {

    private val fixedUtc = TimeZone.getTimeZone("UTC")
    private val baseNow = Calendar.getInstance(fixedUtc).apply {
        set(2026, Calendar.DECEMBER, 19, 14, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test
    fun allFifteenAlgorithmsReturnedAndBounded() {
        val out = ApicDecisionEngine.evaluate(
            input = ApicTelemetryInput(
                nowMillis = baseNow,
                packageName = "com.instagram.android",
                unlocksLast10Min = 6,
                unlocksLastHour = 20,
                sameAppLaunchesLast5Min = 4,
                rapidSwitchesLast10Min = 9,
                pingPongLoopsLast5Min = 2,
                continuousSessionMinutes = 25,
                unpromptedChecksLast30Min = 5,
                ghostChecksLast30Min = 3,
                notificationsLast10Min = 12,
                repeatedSameSenderAlerts10m = 4,
                todayScreenMinutes = 210,
                personalDailyLimitMinutes = 180
            ),
            timeZone = fixedUtc
        )
        assertEquals(15, out.algorithmStatuses.size)
        val returnedCodes = out.algorithmStatuses.map { it.algo }.toSet()
        assertEquals(ApicAlgorithmCode.entries.toSet(), returnedCodes)
        out.algorithmStatuses.forEach { st ->
            assertTrue("${st.algo.code} score out of range: ${st.score}", st.score in 0..100)
            assertTrue("${st.algo.code} confidence out of range", st.confidence in 0f..1f)
        }
        assertTrue(out.mathScores.digitalCompulsionIndex in 0..100)
        assertTrue(out.mathScores.adaptiveRiskScore in 0..100)
        assertTrue(out.reasonEn.isNotBlank())
        assertTrue(out.reasonBn.isNotBlank())
    }

    @Test
    fun emergencyAwareIntelligenceNeverBlocksEssentialApps() {
        val essentialPackages = listOf(
            "com.google.android.dialer",
            "com.android.server.telecom",
            "com.google.android.apps.maps",
            "com.google.android.deskclock",
            "com.android.settings"
        )
        essentialPackages.forEach { pkg ->
            val out = ApicDecisionEngine.evaluate(
                input = ApicTelemetryInput(
                    nowMillis = baseNow,
                    packageName = pkg,
                    userConfiguredStrictAllowed = true,
                    unlocksLast10Min = 20,
                    sameAppLaunchesLast5Min = 10,
                    continuousSessionMinutes = 60,
                    ghostChecksLast30Min = 10
                ),
                timeZone = fixedUtc
            )
            assertTrue("Expected EAI override for $pkg", out.emergencyOverrideActive)
            assertEquals(ApicControlLevel.NORMAL, out.controlLevel)
            assertEquals(ApicRecommendedAction.EMERGENCY_ALLOW, out.recommendedAction)
            assertEquals("EAI", out.primarySignalCode)
        }
    }

    @Test
    fun hbaSmoothSaturationAndDeviationWork() {
        val calm = DigitalGuardianEngine.analyzeBehavior(
            ApicTelemetryInput(nowMillis = baseNow, unlocksLast10Min = 0, continuousSessionMinutes = 2)
        )
        val intense = DigitalGuardianEngine.analyzeBehavior(
            ApicTelemetryInput(
                nowMillis = baseNow,
                unlocksLast10Min = 10,
                unlocksLastHour = 40,
                rapidSwitchesLast10Min = 12,
                continuousSessionMinutes = 40,
                todayScreenMinutes = 300,
                personalDailyLimitMinutes = 180
            )
        )
        assertTrue(calm.unlockFrequencyScore < 5f)
        assertTrue(intense.unlockFrequencyScore > 90f)
        assertTrue(intense.sessionDurationScore > 90f)
        assertTrue(intense.behavioralDeviationScore > calm.behavioralDeviationScore)
    }

    @Test
    fun hysteresisPreventsRapidLevelFlapping() {
        val thresholds = ApicThresholds(
            gentleEnter = 25,
            moderateEnter = 50,
            strictEnter = 75,
            hysteresisBand = 6
        )
        // Adjusted risk = 47 is below moderateEnter(50) but >= (50 - 6 = 44), so MODERATE holds
        val held = DigitalGuardianEngine.regulateLevel(
            rawCompositeRisk = 47f,
            confidence = 1.0f,
            sriReliefFactor = 1.0f,
            puaFactor = 1.0f,
            input = ApicTelemetryInput(
                nowMillis = baseNow,
                previousLevel = ApicControlLevel.MODERATE
            ),
            thresholds = thresholds
        )
        assertTrue(held.hysteresisHeld)
        assertEquals(ApicControlLevel.MODERATE, held.nextLevel)

        // Dropping clearly below band (40 < 44) steps down cleanly
        val steppedDown = DigitalGuardianEngine.regulateLevel(
            rawCompositeRisk = 40f,
            confidence = 1.0f,
            sriReliefFactor = 1.0f,
            puaFactor = 1.0f,
            input = ApicTelemetryInput(
                nowMillis = baseNow,
                previousLevel = ApicControlLevel.MODERATE
            ),
            thresholds = thresholds
        )
        assertFalse(steppedDown.hysteresisHeld)
        assertEquals(ApicControlLevel.GENTLE, steppedDown.nextLevel)
    }

    @Test
    fun strictLevelRequiresExplicitPermissionOrActiveRule() {
        val withoutRule = DigitalGuardianEngine.regulateLevel(
            rawCompositeRisk = 92f,
            confidence = 1.0f,
            sriReliefFactor = 1.0f,
            puaFactor = 1.0f,
            input = ApicTelemetryInput(
                nowMillis = baseNow,
                userConfiguredStrictAllowed = false,
                focusSessionActive = false,
                studyLockActive = false,
                nightCurfewActive = false
            )
        )
        assertEquals(ApicControlLevel.MODERATE, withoutRule.nextLevel)

        val withRule = DigitalGuardianEngine.regulateLevel(
            rawCompositeRisk = 92f,
            confidence = 1.0f,
            sriReliefFactor = 1.0f,
            puaFactor = 1.0f,
            input = ApicTelemetryInput(
                nowMillis = baseNow,
                userConfiguredStrictAllowed = true
            )
        )
        assertEquals(ApicControlLevel.STRICT, withRule.nextLevel)
    }

    @Test
    fun puaPredictsPeakHourFromLocalHistogram() {
        val hist = MutableList(24) { 1 }
        hist[14] = 20
        val res = DigitalGuardianEngine.predictUsageRisk(
            input = ApicTelemetryInput(
                nowMillis = baseNow, // hour 14 UTC
                baseline = ApicPersonalBaseline(hourlyRiskHistogram = hist)
            ),
            timeZone = fixedUtc
        )
        assertEquals(14, res.peakHourOfDay)
        assertTrue(res.isHighRiskWindowNow)
        assertTrue(res.currentHourRiskFactor > 1.05f)
    }

    @Test
    fun rpaDetectsLoopsWithoutExceeding100() {
        val rpa = DigitalGuardianEngine.analyzeRepetitivePatterns(
            ApicTelemetryInput(
                nowMillis = baseNow,
                sameAppLaunchesLast5Min = 6,
                rapidSwitchesLast10Min = 15,
                pingPongLoopsLast5Min = 5,
                unpromptedChecksLast30Min = 8,
                ghostChecksLast30Min = 7
            )
        )
        assertTrue(rpa.repetitiveUsageScore in 80f..100f)
        assertEquals("Same-app reopening loop", rpa.dominantPattern)
    }

    @Test
    fun uliRespectsWorkIntentAndNotifications() {
        val workOpen = HabitTransformationEngine.estimateUnnecessaryLaunchProbability(
            ApicTelemetryInput(nowMillis = baseNow, userDeclaredWorkIntent = true),
            isDistractingCategory = true
        )
        val notifOpen = HabitTransformationEngine.estimateUnnecessaryLaunchProbability(
            ApicTelemetryInput(nowMillis = baseNow, notificationArrivedRecently = true, lastLaunchDurationSeconds = 12),
            isDistractingCategory = true
        )
        val habitOpen = HabitTransformationEngine.estimateUnnecessaryLaunchProbability(
            ApicTelemetryInput(
                nowMillis = baseNow,
                notificationArrivedRecently = false,
                lastLaunchDurationSeconds = 10,
                sameAppLaunchesLast5Min = 4
            ),
            isDistractingCategory = true
        )
        assertTrue(workOpen < 0.1f)
        assertTrue(notifOpen < habitOpen)
        assertTrue(habitOpen > 0.7f)
    }

    @Test
    fun sriRewardsResistanceAndImprovesEffectivenessScore() {
        val highResistance = HabitTransformationEngine.evaluateSelfRegulation(
            ApicTelemetryInput(
                nowMillis = baseNow,
                triggeredInterventionsToday = 5,
                resistedInterventionsToday = 5,
                recentOutcomes = listOf(
                    ApicInterventionOutcome(complied = true, returnedWithin60s = false, riskBefore = 70, riskAfter = 35),
                    ApicInterventionOutcome(complied = true, returnedWithin60s = false, riskBefore = 65, riskAfter = 40)
                )
            )
        )
        assertEquals(0.85f, highResistance.reliefMultiplier, 0.001f)
        assertTrue(highResistance.effectivenessScore >= 85f)
    }

    @Test
    fun briAndRriProvidePracticalNonPunitiveGuidance() {
        val bri = HabitTransformationEngine.evaluateBreakRecovery(
            ApicTelemetryInput(nowMillis = baseNow, continuousSessionMinutes = 50)
        )
        assertTrue(bri.shouldBreak)
        assertEquals(5, bri.suggestedBreakMinutes)

        val rri = HabitTransformationEngine.evaluateRecoveryPlan(
            currentDci = 72,
            baseline = ApicPersonalBaseline(ewmaDciScore = 30f),
            input = ApicTelemetryInput(nowMillis = baseNow, todayScreenMinutes = 250, personalDailyLimitMinutes = 180)
        )
        assertTrue(rri.setbackDetected)
        assertEquals("HIGH", rri.severity)
        assertTrue(rri.actionEn.contains("No guilt"))
    }

    @Test
    fun nfiAndFpiEvaluateAlertFatigueAndFocusProtection() {
        val nfi = OfflineCognitiveEngine.analyzeNotificationFatigue(
            ApicTelemetryInput(nowMillis = baseNow, notificationsLast10Min = 15, repeatedSameSenderAlerts10m = 5)
        )
        assertTrue(nfi.shouldSuggestBatching)
        assertTrue(nfi.fatigueScore >= 75f)

        val fpi = OfflineCognitiveEngine.evaluateFocusProtection(
            ApicTelemetryInput(nowMillis = baseNow, studyLockActive = true)
        )
        assertTrue(fpi.protectedModeActive)
        assertTrue(fpi.restoreRequiredWhenEnded)
        assertEquals("Study Lock", fpi.activeContextLabel)
    }

    @Test
    fun exponentialDecayAndBaselineUpdateAreStable() {
        val half = DigitalGuardianEngine.exponentialDecay(60_000L, 60_000L)
        assertEquals(0.5f, half, 0.01f)

        val updated = HabitTransformationEngine.updateBaseline(
            baseline = ApicPersonalBaseline(ewmaDciScore = 30f, observationCount = 10),
            input = ApicTelemetryInput(nowMillis = baseNow, unlocksLast10Min = 5, todayScreenMinutes = 200),
            currentDci = 50,
            timeZone = fixedUtc
        )
        assertEquals(11, updated.observationCount)
        assertTrue(updated.ewmaDciScore in 30f..35f)
    }

    @Test
    fun missingSignalsLowerConfidenceGracefully() {
        val full = DigitalGuardianEngine.analyzeBehavior(
            ApicTelemetryInput(
                nowMillis = baseNow,
                baseline = ApicPersonalBaseline(observationCount = 20),
                missingSignalCount = 0
            )
        )
        val degraded = DigitalGuardianEngine.analyzeBehavior(
            ApicTelemetryInput(
                nowMillis = baseNow,
                baseline = ApicPersonalBaseline(observationCount = 20),
                missingSignalCount = 3
            )
        )
        assertTrue(degraded.confidence < full.confidence)
        assertTrue(degraded.confidence >= 0.2f)
    }
}
