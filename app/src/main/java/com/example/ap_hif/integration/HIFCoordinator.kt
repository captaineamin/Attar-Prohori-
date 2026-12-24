package com.example.ap_hif.integration

import com.example.ap_hif.aes.AesEvaluationResult
import com.example.ap_hif.aes.AttentionAnalyzer
import com.example.ap_hif.aes.EnergyModel
import com.example.ap_hif.aes.RecoveryEngine
import com.example.ap_hif.core.AP_HIF_INTENT_DISCLAIMER_EN
import com.example.ap_hif.core.AP_HIF_NON_MEDICAL_DISCLAIMER_BN
import com.example.ap_hif.core.AP_HIF_NON_MEDICAL_DISCLAIMER_EN
import com.example.ap_hif.core.AP_HIF_VERSION
import com.example.ap_hif.core.AttentionEnergyState
import com.example.ap_hif.core.HifCalibrationWeights
import com.example.ap_hif.core.HifFeedbackEvent
import com.example.ap_hif.core.HifIntentCategory
import com.example.ap_hif.core.HifTelemetryInput
import com.example.ap_hif.core.IntentVerificationState
import com.example.ap_hif.fcx.FcxBaselineHabit
import com.example.ap_hif.fcx.FcxScenarioConfig
import com.example.ap_hif.fcx.FcxSimulationReport
import com.example.ap_hif.fcx.ScenarioEngine
import com.example.ap_hif.ive.ActiveIntentSession
import com.example.ap_hif.ive.DriftDetector
import com.example.ap_hif.ive.IntentManager
import com.example.ap_hif.ive.IveEvaluationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class HifRecommendedAction(
    val code: String,
    val labelEn: String,
    val labelBn: String
) {
    ALLOW_FLOW("ALLOW_FLOW", "Stay in Flow", "স্বাভাবিক ধারা বজায় রাখুন"),
    START_FOCUS("START_FOCUS", "Start Focus Block", "ফোকাস সেশন শুরু করুন"),
    TAKE_RECOVERY_BREAK("TAKE_RECOVERY_BREAK", "Take Recovery Break", "বিরতি ও পুনরুদ্ধার নিন"),
    CHECK_INTENT("CHECK_INTENT", "Pause & Verify Intent", "উদ্দেশ্য যাচাই করুন"),
    DECLARE_INTENT("DECLARE_INTENT", "Declare Purpose First", "আগে উদ্দেশ্য নির্ধারণ করুন"),
    EMERGENCY_BYPASS("EMERGENCY_BYPASS", "Emergency Safe Access", "জরুরি নিরাপদ প্রবেশাধিকার")
}

data class HifCoordinatorSnapshot(
    val version: String = AP_HIF_VERSION,
    val evaluatedAtMillis: Long,
    val aes: AesEvaluationResult,
    val ive: IveEvaluationResult,
    val fcx: FcxSimulationReport,
    val adaptiveAction: HifRecommendedAction,
    val integratedReasonEn: String,
    val integratedReasonBn: String,
    val feedbackCount: Int,
    val falseAlarmCount: Int,
    val overrideCount: Int,
    val weights: HifCalibrationWeights,
    val nonMedicalDisclaimerEn: String = AP_HIF_NON_MEDICAL_DISCLAIMER_EN,
    val nonMedicalDisclaimerBn: String = AP_HIF_NON_MEDICAL_DISCLAIMER_BN,
    val intentDisclaimerEn: String = AP_HIF_INTENT_DISCLAIMER_EN
)

/**
 * Pure-Kotlin closed-loop orchestrator connecting:
 *   AES (Attention) + IVE (Intent) + APIC v1.0 signal
 *     -> AP-HIF Intelligence Core
 *     -> FCX (Future Simulation)
 *     -> Adaptive Recommendation
 *     -> User Feedback / Override Loop
 *
 * Thread-safe, offline-only, bounded memory.
 */
object HIFCoordinator {
    private val lock = Any()
    private var weights = HifCalibrationWeights()
    private var previousAesScore: Double? = null
    private var previousAesState: AttentionEnergyState? = null
    private var activeIntent: ActiveIntentSession? = null
    private var scenarioConfig = FcxScenarioConfig()
    private var offIntentMinutesAccumulator: Double = 0.0
    private var selfReportedFocus: Int? = null
    private val feedbackLog = ArrayDeque<HifFeedbackEvent>()
    private var lastTelemetry = HifTelemetryInput(nowMillis = System.currentTimeMillis())

    private val _snapshotFlow = MutableStateFlow(evaluateInternal(lastTelemetry))
    val snapshotFlow: StateFlow<HifCoordinatorSnapshot> = _snapshotFlow.asStateFlow()

    fun restoreState(
        savedIntent: ActiveIntentSession?,
        savedSelfReport: Int?,
        savedWeights: HifCalibrationWeights?,
        savedScenario: FcxScenarioConfig?,
        savedFeedback: List<HifFeedbackEvent>
    ) {
        synchronized(lock) {
            activeIntent = savedIntent
            selfReportedFocus = savedSelfReport?.coerceIn(1, 5)
            if (savedWeights != null) weights = savedWeights.normalized()
            if (savedScenario != null) scenarioConfig = savedScenario
            feedbackLog.clear()
            savedFeedback.takeLast(60).forEach { feedbackLog.addLast(it) }
            _snapshotFlow.value = evaluateInternal(lastTelemetry.copy(selfReportedFocusRating = selfReportedFocus))
        }
    }

    fun evaluate(input: HifTelemetryInput): HifCoordinatorSnapshot {
        synchronized(lock) {
            val enriched = input.copy(
                selfReportedFocusRating = input.selfReportedFocusRating ?: selfReportedFocus
            )
            lastTelemetry = enriched
            val out = evaluateInternal(enriched)
            _snapshotFlow.value = out
            return out
        }
    }

    fun declareIntent(
        category: HifIntentCategory,
        purposeNote: String,
        durationMinutes: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): HifCoordinatorSnapshot {
        synchronized(lock) {
            activeIntent = IntentManager.declareIntent(category, purposeNote, durationMinutes, nowMillis)
            offIntentMinutesAccumulator = 0.0
            val out = evaluateInternal(lastTelemetry.copy(nowMillis = nowMillis))
            _snapshotFlow.value = out
            return out
        }
    }

    fun overrideIntent(
        cooldownMinutes: Int = IntentManager.DEFAULT_OVERRIDE_COOLDOWN_MINUTES,
        nowMillis: Long = System.currentTimeMillis()
    ): HifCoordinatorSnapshot {
        synchronized(lock) {
            activeIntent = IntentManager.applyUserOverride(activeIntent, cooldownMinutes, nowMillis)
            recordFeedbackLocked(
                HifFeedbackEvent(
                    timestampMillis = nowMillis,
                    engine = "IVE",
                    feedbackType = "OVERRIDE",
                    note = "User override ($cooldownMinutes min)"
                )
            )
            val out = evaluateInternal(lastTelemetry.copy(nowMillis = nowMillis))
            _snapshotFlow.value = out
            return out
        }
    }

    fun completeIntent(nowMillis: Long = System.currentTimeMillis()): HifCoordinatorSnapshot {
        synchronized(lock) {
            activeIntent = IntentManager.markCompleted(activeIntent)
            recordFeedbackLocked(
                HifFeedbackEvent(
                    timestampMillis = nowMillis,
                    engine = "IVE",
                    feedbackType = "COMPLETED",
                    note = "User completed declared intent"
                )
            )
            val out = evaluateInternal(lastTelemetry.copy(nowMillis = nowMillis))
            _snapshotFlow.value = out
            return out
        }
    }

    fun clearIntent(nowMillis: Long = System.currentTimeMillis()): HifCoordinatorSnapshot {
        synchronized(lock) {
            activeIntent = null
            offIntentMinutesAccumulator = 0.0
            val out = evaluateInternal(lastTelemetry.copy(nowMillis = nowMillis))
            _snapshotFlow.value = out
            return out
        }
    }

    fun updateSelfReportedFocus(
        rating: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): HifCoordinatorSnapshot {
        synchronized(lock) {
            selfReportedFocus = rating.coerceIn(1, 5)
            val out = evaluateInternal(
                lastTelemetry.copy(nowMillis = nowMillis, selfReportedFocusRating = selfReportedFocus)
            )
            _snapshotFlow.value = out
            return out
        }
    }

    fun updateScenario(
        config: FcxScenarioConfig,
        nowMillis: Long = System.currentTimeMillis()
    ): HifCoordinatorSnapshot {
        synchronized(lock) {
            scenarioConfig = config
            val out = evaluateInternal(lastTelemetry.copy(nowMillis = nowMillis))
            _snapshotFlow.value = out
            return out
        }
    }

    fun recordFeedback(
        engine: String,
        feedbackType: String,
        note: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): HifCoordinatorSnapshot {
        synchronized(lock) {
            recordFeedbackLocked(HifFeedbackEvent(nowMillis, engine, feedbackType, note))
            val out = evaluateInternal(lastTelemetry.copy(nowMillis = nowMillis))
            _snapshotFlow.value = out
            return out
        }
    }

    private fun recordFeedbackLocked(event: HifFeedbackEvent) {
        feedbackLog.addLast(event)
        while (feedbackLog.size > 60) {
            feedbackLog.removeFirst()
        }
        if (event.engine == "AES" && event.feedbackType == "FALSE_ALARM") {
            weights = EnergyModel.nudgeWeightsFromFalseAlarm(weights)
        }
    }

    fun exportFeedbackSnapshot(): List<HifFeedbackEvent> = synchronized(lock) { feedbackLog.toList() }
    fun getWeightsSnapshot(): HifCalibrationWeights = synchronized(lock) { weights }
    fun getActiveIntentSnapshot(): ActiveIntentSession? = synchronized(lock) { activeIntent }
    fun getScenarioSnapshot(): FcxScenarioConfig = synchronized(lock) { scenarioConfig }
    fun getSelfReportSnapshot(): Int? = synchronized(lock) { selfReportedFocus }

    fun resetAll() {
        synchronized(lock) {
            weights = HifCalibrationWeights()
            previousAesScore = null
            previousAesState = null
            activeIntent = null
            scenarioConfig = FcxScenarioConfig()
            offIntentMinutesAccumulator = 0.0
            selfReportedFocus = null
            feedbackLog.clear()
            lastTelemetry = HifTelemetryInput(nowMillis = System.currentTimeMillis())
            _snapshotFlow.value = evaluateInternal(lastTelemetry)
        }
    }

    private fun evaluateInternal(input: HifTelemetryInput): HifCoordinatorSnapshot {
        val factors = AttentionAnalyzer.extractFactors(input)
        val energy = EnergyModel.compute(
            factors = factors,
            previousSmoothedScore = previousAesScore,
            weights = weights
        )
        val aes = RecoveryEngine.evaluateState(
            factors = factors,
            computation = energy,
            previousState = previousAesState
        )
        previousAesScore = energy.smoothedScore
        previousAesState = aes.state

        val ive = DriftDetector.evaluate(
            session = activeIntent,
            attentionEnergyScore = energy.smoothedScore,
            activePackageName = input.activePackageName,
            explicitAppCategory = input.activeAppCategory,
            isEmergencyOrCall = input.isEmergencyOrCall,
            offIntentMinutes = offIntentMinutesAccumulator,
            nowMillis = input.nowMillis
        )

        val estimatedDailyDistraction = if (input.todayScreenMinutes > 0) {
            val distractionFraction = (0.35 + 0.35 * (input.apicCompulsionIndex.coerceIn(0, 100) / 100.0))
                .coerceIn(0.25, 0.85)
            (input.todayScreenMinutes * distractionFraction).coerceIn(15.0, 420.0)
        } else {
            95.0 // transparent baseline when no usage logs exist yet
        }

        val estimatedDailyFocus = if (input.focusStreakMinutesToday > 0) {
            input.focusStreakMinutesToday.toDouble()
        } else {
            (input.focusTargetMinutesToday * 0.6).coerceAtLeast(25.0)
        }

        val fcx = ScenarioEngine.runScenario(
            baseline = FcxBaselineHabit(
                dailyDistractionMinutes = estimatedDailyDistraction,
                dailyFocusMinutes = estimatedDailyFocus,
                currentAttentionEnergy = energy.smoothedScore,
                dataConfidence = factors.confidence
            ),
            config = scenarioConfig
        )

        val (action, reasonEn, reasonBn) = synthesizeDecision(input, aes, ive)

        return HifCoordinatorSnapshot(
            evaluatedAtMillis = input.nowMillis,
            aes = aes,
            ive = ive,
            fcx = fcx,
            adaptiveAction = action,
            integratedReasonEn = reasonEn,
            integratedReasonBn = reasonBn,
            feedbackCount = feedbackLog.size,
            falseAlarmCount = feedbackLog.count { it.feedbackType == "FALSE_ALARM" },
            overrideCount = feedbackLog.count { it.feedbackType == "OVERRIDE" },
            weights = weights
        )
    }

    private fun synthesizeDecision(
        input: HifTelemetryInput,
        aes: AesEvaluationResult,
        ive: IveEvaluationResult
    ): Triple<HifRecommendedAction, String, String> {
        if (input.isEmergencyOrCall) {
            return Triple(
                HifRecommendedAction.EMERGENCY_BYPASS,
                "Emergency/system tool detected — AP-HIF steps aside completely.",
                "জরুরি কল বা সিস্টেম অ্যাপ — AP-HIF কোনো বাধা দেবে না।"
            )
        }
        if (ive.state == IntentVerificationState.USER_OVERRIDE) {
            return Triple(
                HifRecommendedAction.ALLOW_FLOW,
                ive.messageEn,
                ive.messageBn
            )
        }
        if (ive.promptGentleCheck) {
            return Triple(
                HifRecommendedAction.CHECK_INTENT,
                "Drift detected (${ive.driftScore}/100) while AE is ${aes.computation.displayScore}/100. Pause gently or override.",
                "উদ্দেশ্য থেকে সরে যাওয়ার স্কোর ${ive.driftScore}/১০০ এবং মনোযোগ সূচক ${aes.computation.displayScore}/১০০ — একটু যাচাই করুন বা Override করুন।"
            )
        }
        if (aes.state == AttentionEnergyState.RECOVERY_RECOMMENDED) {
            return Triple(
                HifRecommendedAction.TAKE_RECOVERY_BREAK,
                aes.recommendationEn,
                aes.recommendationBn
            )
        }
        if (ive.state == IntentVerificationState.UNDECLARED && aes.state == AttentionEnergyState.FOCUS_READY) {
            return Triple(
                HifRecommendedAction.DECLARE_INTENT,
                "Attention looks ready (${aes.computation.displayScore}/100). Declare a short goal to start strong.",
                "মনোযোগ অনুকূল (${aes.computation.displayScore}/১০০)। ছোট একটি উদ্দেশ্য ঘোষণা করে কাজ শুরু করুন।"
            )
        }
        if (aes.state == AttentionEnergyState.FOCUS_READY) {
            return Triple(
                HifRecommendedAction.START_FOCUS,
                aes.recommendationEn,
                aes.recommendationBn
            )
        }
        return Triple(
            HifRecommendedAction.ALLOW_FLOW,
            "System steady (AE ${aes.computation.displayScore}/100, APIC ${input.apicControlLevelCode}).",
            "ব্যবহার স্থিতিশীল (AE ${aes.computation.displayScore}/১০০, APIC ${input.apicControlLevelCode})।"
        )
    }
}
