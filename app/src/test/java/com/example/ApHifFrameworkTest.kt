package com.example

import com.example.ap_hif.aes.AttentionAnalyzer
import com.example.ap_hif.aes.AttentionFactorVector
import com.example.ap_hif.aes.EnergyModel
import com.example.ap_hif.aes.RecoveryEngine
import com.example.ap_hif.core.AppContextCategory
import com.example.ap_hif.core.AttentionEnergyState
import com.example.ap_hif.core.HifCalibrationWeights
import com.example.ap_hif.core.HifIntentCategory
import com.example.ap_hif.core.HifTelemetryInput
import com.example.ap_hif.core.IntentVerificationState
import com.example.ap_hif.fcx.FcxBaselineHabit
import com.example.ap_hif.fcx.FcxScenarioConfig
import com.example.ap_hif.fcx.ForecastModel
import com.example.ap_hif.fcx.ScenarioEngine
import com.example.ap_hif.integration.HIFCoordinator
import com.example.ap_hif.integration.HifRecommendedAction
import com.example.ap_hif.ive.DriftDetector
import com.example.ap_hif.ive.IntentManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ApHifFrameworkTest {

    @Before
    fun setUp() {
        HIFCoordinator.resetAll()
    }

    @Test
    fun aes_coreFormulaMatchesExactWeightedModel() {
        val factors = AttentionFactorVector(
            continuousUsageLoadU = 40.0,
            appSwitchingVolatilityS = 20.0,
            focusConsistencyDeficitF = 50.0,
            distractionScrollDensityD = 10.0,
            breakDurationMinutes = 0,
            selfReportedFocusRating = null,
            confidence = 0.9
        )
        // 100 - (0.35*40 + 0.25*20 + 0.20*50 + 0.20*10) = 100 - (14 + 5 + 10 + 2) = 69.0
        val out = EnergyModel.compute(factors, previousSmoothedScore = null, weights = HifCalibrationWeights())
        assertEquals(69.0, out.rawScore, 0.001)
        assertEquals(69, out.displayScore)
    }

    @Test
    fun aes_recoveryBonusClampsAndIncreasesWithBreakTime() {
        val base = AttentionFactorVector(60.0, 60.0, 60.0, 60.0, 0, null, 0.8)
        val noBreak = EnergyModel.compute(base)
        val shortBreak = EnergyModel.compute(base.copy(breakDurationMinutes = 10))
        val longBreak = EnergyModel.compute(base.copy(breakDurationMinutes = 40))

        assertTrue(shortBreak.recoveryBonus > noBreak.recoveryBonus)
        assertTrue(longBreak.recoveryBonus > shortBreak.recoveryBonus)
        assertTrue(longBreak.smoothedScore in 0.0..100.0)
    }

    @Test
    fun aes_hysteresisPreventsStateFlappingNearThreshold() {
        val factors = AttentionFactorVector(25.0, 25.0, 25.0, 25.0, 0, null, 0.9)
        val energy = EnergyModel.compute(factors) // ~75.0
        val slightlyBelow = energy.copy(smoothedScore = 73.0, displayScore = 73)
        val held = RecoveryEngine.evaluateState(factors, slightlyBelow, previousState = AttentionEnergyState.FOCUS_READY)
        assertEquals(AttentionEnergyState.FOCUS_READY, held.state)
        assertTrue(held.hysteresisApplied)
    }

    @Test
    fun aes_missingSensorsReduceConfidenceSafely() {
        val full = AttentionAnalyzer.extractFactors(HifTelemetryInput(nowMillis = 1_000L, missingSensorCount = 0))
        val missing = AttentionAnalyzer.extractFactors(HifTelemetryInput(nowMillis = 1_000L, missingSensorCount = 3))
        assertTrue(full.confidence > missing.confidence)
        assertTrue(missing.confidence >= 0.25)
    }

    @Test
    fun ive_graceWindowThenDriftThenInstantUserOverride() {
        val start = 100_000L
        val session = IntentManager.declareIntent(
            category = HifIntentCategory.STUDY,
            purposeNote = "Physics Lecture",
            durationMinutes = 30,
            nowMillis = start
        )

        // Within 60s grace window: no gentle nudge even on entertainment app
        val inGrace = DriftDetector.evaluate(
            session = session,
            attentionEnergyScore = 30.0,
            activePackageName = "com.instagram.android",
            explicitAppCategory = AppContextCategory.ENTERTAINMENT_SOCIAL,
            isEmergencyOrCall = false,
            offIntentMinutes = 8.0,
            nowMillis = start + 20_000L
        )
        assertEquals(IntentVerificationState.DECLARED, inGrace.state)
        assertFalse(inGrace.promptGentleCheck)

        // Past grace window with sustained mismatch -> GENTLE_INTERVENTION
        val drifted = DriftDetector.evaluate(
            session = session,
            attentionEnergyScore = 30.0,
            activePackageName = "com.instagram.android",
            explicitAppCategory = AppContextCategory.ENTERTAINMENT_SOCIAL,
            isEmergencyOrCall = false,
            offIntentMinutes = 8.0,
            nowMillis = start + 120_000L
        )
        assertEquals(IntentVerificationState.GENTLE_INTERVENTION, drifted.state)
        assertTrue(drifted.promptGentleCheck)

        // Instant User Override always suppresses intervention
        val overriddenSession = IntentManager.applyUserOverride(session, cooldownMinutes = 15, nowMillis = start + 120_000L)
        val overridden = DriftDetector.evaluate(
            session = overriddenSession,
            attentionEnergyScore = 20.0,
            activePackageName = "com.instagram.android",
            explicitAppCategory = AppContextCategory.ENTERTAINMENT_SOCIAL,
            isEmergencyOrCall = false,
            offIntentMinutes = 12.0,
            nowMillis = start + 130_000L
        )
        assertEquals(IntentVerificationState.USER_OVERRIDE, overridden.state)
        assertFalse(overridden.promptGentleCheck)
    }

    @Test
    fun fcx_horizonsIncreaseMonotonicallyWithValidUncertaintyBounds() {
        val report = ScenarioEngine.runScenario(
            baseline = FcxBaselineHabit(
                dailyDistractionMinutes = 120.0,
                dailyFocusMinutes = 40.0,
                currentAttentionEnergy = 55.0,
                dataConfidence = 0.7
            ),
            config = FcxScenarioConfig(
                distractionReductionPercent = 30.0,
                dailyFocusGainMinutes = 25.0,
                annualGoalHours = 300.0
            )
        )
        assertEquals(listOf(7, 30, 90, 365), report.horizons.map { it.days })
        for (i in 1 until report.horizons.size) {
            assertTrue(report.horizons[i].reclaimedHoursMid >= report.horizons[i - 1].reclaimedHoursMid)
        }
        report.horizons.forEach { p ->
            assertTrue(p.reclaimedHoursLow <= p.reclaimedHoursMid)
            assertTrue(p.reclaimedHoursHigh >= p.reclaimedHoursMid)
            assertTrue(p.improvedPathDistractionHours <= p.currentPathDistractionHours)
        }
    }

    @Test
    fun fcx_zeroDistractionStillProducesFiniteSafeReport() {
        val points = ForecastModel.simulateHorizons(
            baseline = FcxBaselineHabit(dailyDistractionMinutes = 0.0, dailyFocusMinutes = 0.0, currentAttentionEnergy = 100.0),
            distractionReductionPercent = 50.0,
            dailyFocusGainMinutes = 15.0
        )
        assertEquals(4, points.size)
        points.forEach { p ->
            assertFalse(p.reclaimedHoursMid.isNaN())
            assertTrue(p.reclaimedHoursMid >= 0.0)
        }
    }

    @Test
    fun coordinator_emergencyBypassAndBoundedFeedbackCalibration() {
        val emergencyOut = HIFCoordinator.evaluate(
            HifTelemetryInput(
                nowMillis = 50_000L,
                isEmergencyOrCall = true,
                activeAppCategory = AppContextCategory.EMERGENCY_SYSTEM
            )
        )
        assertEquals(HifRecommendedAction.EMERGENCY_BYPASS, emergencyOut.adaptiveAction)

        repeat(20) {
            HIFCoordinator.recordFeedback("AES", "FALSE_ALARM", nowMillis = 60_000L + it)
        }
        val w = HIFCoordinator.getWeightsSnapshot()
        assertEquals(1.0, w.weightU + w.weightS + w.weightF + w.weightD, 0.0001)
        assertTrue(w.weightU in 0.12..0.55)
        assertTrue(w.weightS in 0.08..0.42)
        assertTrue(w.weightF in 0.08..0.42)
        assertTrue(w.weightD in 0.08..0.42)
    }

    @Test
    fun metrics_spearmanFlappingAndOverrideCalculationsAreExact() {
        val baseTime = 1_000_000L
        val samples = listOf(
            com.example.ap_hif.integration.HifEnergyMetricPoint(baseTime, 30, 28.0, "RECOVERY_RECOMMENDED", "RECOVERY_RECOMMENDED", 0.8, 1),
            com.example.ap_hif.integration.HifEnergyMetricPoint(baseTime + 900_000L, 50, 56.0, "ATTENTION_DECLINING", "ATTENTION_STABLE", 0.8, 2),
            com.example.ap_hif.integration.HifEnergyMetricPoint(baseTime + 1_800_000L, 65, 50.0, "ATTENTION_STABLE", "ATTENTION_DECLINING", 0.9, 4),
            com.example.ap_hif.integration.HifEnergyMetricPoint(baseTime + 3_600_000L, 82, 80.0, "FOCUS_READY", "FOCUS_READY", 0.9, 5)
        )
        val sessions = listOf(
            com.example.ap_hif.integration.HifSessionMetricPoint(completed = true, overridden = false),
            com.example.ap_hif.integration.HifSessionMetricPoint(completed = false, overridden = true),
            com.example.ap_hif.integration.HifSessionMetricPoint(completed = true, overridden = false),
            com.example.ap_hif.integration.HifSessionMetricPoint(completed = true, overridden = false)
        )
        val feedback = listOf(
            com.example.ap_hif.integration.HifFeedbackMetricPoint("HELPFUL"),
            com.example.ap_hif.integration.HifFeedbackMetricPoint("HELPFUL"),
            com.example.ap_hif.integration.HifFeedbackMetricPoint("FALSE_ALARM")
        )
        val report = com.example.ap_hif.integration.HifEvaluationMetricsEngine.compute(samples, sessions, feedback)
        assertEquals(4, report.sampleCount)
        assertEquals(1.0, report.spearmanRho!!, 0.001)
        assertEquals(25, report.overrideRatePercent)
        assertEquals(75, report.completionRatePercent)
        assertEquals(2, report.helpfulFeedbackCount)
        assertEquals(1, report.falseAlarmCount)
    }

    @Test
    fun metrics_emptyDatasetReturnsSafeDefaults() {
        val report = com.example.ap_hif.integration.HifEvaluationMetricsEngine.compute(emptyList(), emptyList(), emptyList())
        assertEquals(0, report.sampleCount)
        assertEquals(null, report.spearmanRho)
        assertEquals(0, report.overrideRatePercent)
        assertEquals(0, report.flappingReductionPercent)
    }
}
