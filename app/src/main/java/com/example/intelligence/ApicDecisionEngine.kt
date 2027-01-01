package com.example.intelligence

import java.util.TimeZone
import kotlin.math.roundToInt

/**
 * HIKMATIX — APIC v1.0 Unified Decision Engine
 *
 * Orchestrates Engine A (DGE), Engine B (HTE), and Engine C (OCI) in a single
 * deterministic, offline, explainable 9-step decision pipeline:
 *   1. Collect authorized signals
 *   2. Normalize measurements (0..100) & compute confidence
 *   3. Update behavioral indicators
 *   4. Calculate all 9 mathematical scores (orthogonal, zero double-counting)
 *   5. Evaluate risk & confidence
 *   6. Select least restrictive effective level (with hysteresis + EAI override)
 *   7. Generate human-readable explanation (EN + BN)
 *   8. Score intervention effectiveness from real outcomes
 *   9. Update local EWMA personal baseline
 */
object ApicDecisionEngine {

    private val distractingTokens = listOf(
        "instagram", "facebook", "tiktok", "musically", "youtube", "shorts",
        "reels", "snapchat", "reddit", "twitter", "x.com", "threads", "netflix",
        "twitch", "discord", "pinterest", "pubg", "freefire", "bgmi", "garena",
        "codm", "clash", "roblox", "minecraft", "ludo", "likee", "kwai",
        "bilibili", "sharechat", "9gag", "hotstar", "hoichoi", "chorki", "toffee", "game"
    )

    fun isLikelyDistractingPackage(packageName: String): Boolean {
        val lower = packageName.lowercase()
        return distractingTokens.any { it in lower }
    }

    fun evaluate(
        input: ApicTelemetryInput,
        thresholds: ApicThresholds = ApicThresholds(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): ApicDecisionOutput {
        val safeThresholds = thresholds.sanitized()

        // Step 1 & OCI-15 (EAI): Emergency-Aware safety check runs FIRST
        val eai = OfflineCognitiveEngine.evaluateEmergencySafety(input)
        val nfi = OfflineCognitiveEngine.analyzeNotificationFatigue(input, safeThresholds)
        val fpi = OfflineCognitiveEngine.evaluateFocusProtection(input)

        // Step 2 & DGE: Behavior Analysis, Repetitive Patterns & Prediction
        val hba = DigitalGuardianEngine.analyzeBehavior(input, safeThresholds)
        val rpa = DigitalGuardianEngine.analyzeRepetitivePatterns(input, safeThresholds)
        val pua = DigitalGuardianEngine.predictUsageRisk(input, timeZone)

        // Step 3 & HTE: Compulsion, Focus Drift, Launch Intent, Break, Self-Regulation & Recovery
        val dci = HabitTransformationEngine.computeDigitalCompulsionIndex(
            unlockFrequencyScore = hba.unlockFrequencyScore,
            repetitiveUsageScore = rpa.repetitiveUsageScore,
            sessionDurationScore = hba.sessionDurationScore,
            todayScreenMinutes = input.todayScreenMinutes,
            personalDailyLimitMinutes = input.personalDailyLimitMinutes
        )
        val fdi = HabitTransformationEngine.computeFocusInterruptionScore(input)
        val isDistracting = isLikelyDistractingPackage(input.packageName)
        val uliProb = HabitTransformationEngine.estimateUnnecessaryLaunchProbability(input, isDistracting)
        val bri = HabitTransformationEngine.evaluateBreakRecovery(input, safeThresholds)
        val sri = HabitTransformationEngine.evaluateSelfRegulation(input)
        val rri = HabitTransformationEngine.evaluateRecoveryPlan(dci, input.baseline, input)
        val haiScore = HabitTransformationEngine.computeHabitImprovementScore(
            currentDci = dci,
            baseline = input.baseline,
            resistanceRatio = sri.resistanceRatio
        )

        // Step 4: Non-overlapping composite risk (orthogonal blend; sum = 1.00f)
        val rawCompositeRisk = (
            dci * 0.44f +
                hba.behavioralDeviationScore * 0.16f +
                fdi * 0.16f +
                nfi.fatigueScore * 0.12f +
                (uliProb * 100f) * 0.12f
            ).coerceIn(0f, 100f)

        // Step 5 & 6: Hysteresis-stabilized Adaptive Control Regulation
        val acr = if (eai.isEmergencyOrEssential) {
            DigitalGuardianEngine.AcrResult(
                nextLevel = ApicControlLevel.NORMAL,
                hysteresisHeld = false,
                adaptiveRiskScore = 0
            )
        } else {
            DigitalGuardianEngine.regulateLevel(
                rawCompositeRisk = rawCompositeRisk,
                confidence = hba.confidence,
                sriReliefFactor = sri.reliefMultiplier,
                puaFactor = pua.currentHourRiskFactor,
                input = input,
                thresholds = safeThresholds
            )
        }

        val action = DigitalGuardianEngine.selectAction(
            level = acr.nextLevel,
            emergencyBypass = eai.isEmergencyOrEssential,
            breakRecommended = bri.shouldBreak,
            notificationFatigueScore = nfi.fatigueScore,
            userDeclaredWorkIntent = input.userDeclaredWorkIntent,
            input = input
        )

        // Step 7: Explainable decision reason & primary driver
        val driverPairs = listOf(
            "RPA" to rpa.repetitiveUsageScore,
            "HBA_UNLOCK" to hba.unlockFrequencyScore,
            "HBA_DURATION" to hba.sessionDurationScore,
            "FDI" to fdi,
            "NFI" to nfi.fatigueScore,
            "ULI" to (uliProb * 100f)
        )
        val primaryDriver = driverPairs.maxByOrNull { it.second }?.first ?: "HBA"

        val (reasonEn, reasonBn) = buildExplanation(
            level = acr.nextLevel,
            primaryDriver = primaryDriver,
            eai = eai,
            rpa = rpa,
            hba = hba,
            nfi = nfi,
            bri = bri,
            fpi = fpi,
            hysteresisHeld = acr.hysteresisHeld
        )

        // Step 8 & 9: Local personal baseline update (never touches network)
        val updatedBaseline = if (eai.isEmergencyOrEssential) {
            input.baseline
        } else {
            HabitTransformationEngine.updateBaseline(input.baseline, input, dci, timeZone)
        }

        val mathScores = ApicMathScores(
            unlockFrequencyScore = hba.unlockFrequencyScore,
            repetitiveUsageScore = rpa.repetitiveUsageScore,
            sessionDurationScore = hba.sessionDurationScore,
            behavioralDeviationScore = hba.behavioralDeviationScore,
            focusInterruptionScore = fdi,
            digitalCompulsionIndex = dci,
            adaptiveRiskScore = acr.adaptiveRiskScore,
            interventionEffectivenessScore = sri.effectivenessScore,
            habitImprovementScore = haiScore
        )

        val statuses = listOf(
            status(ApicAlgorithmCode.HBA, hba.unlockFrequencyScore.roundToInt(), hba.summary, hba.confidence),
            status(ApicAlgorithmCode.PUA, ((pua.currentHourRiskFactor - 0.90f) / 0.30f * 100f).roundToInt(), pua.preventiveReminderEn, hba.confidence),
            status(ApicAlgorithmCode.ACR, acr.adaptiveRiskScore, "Level ${acr.nextLevel.level} (${acr.nextLevel.labelEn})${if (acr.hysteresisHeld) " • Stabilized" else ""}", hba.confidence),
            status(ApicAlgorithmCode.RPA, rpa.repetitiveUsageScore.roundToInt(), rpa.dominantPattern, hba.confidence),
            status(ApicAlgorithmCode.IEM, acr.nextLevel.level * 33, action.labelEn, hba.confidence),
            status(ApicAlgorithmCode.DCI, dci, "Non-medical behavioral index", hba.confidence),
            status(ApicAlgorithmCode.FDI, fdi.roundToInt(), "${input.focusInterruptionsLastSession} focus interruption(s)", hba.confidence),
            status(ApicAlgorithmCode.ULI, (uliProb * 100f).roundToInt(), "${(uliProb * 100f).roundToInt()}% habitual launch likelihood", hba.confidence),
            status(ApicAlgorithmCode.BRI, if (bri.shouldBreak) 80 else 20, bri.reasonEn, 0.9f),
            status(ApicAlgorithmCode.HAI, haiScore.roundToInt(), "vs EWMA baseline (${updatedBaseline.observationCount} obs)", hba.confidence),
            status(ApicAlgorithmCode.SRI, sri.effectivenessScore.roundToInt(), "Resistance ${(sri.resistanceRatio * 100).roundToInt()}% • Relief ${sri.reliefMultiplier}x", hba.confidence),
            status(ApicAlgorithmCode.RRI, if (rri.setbackDetected) 70 else 15, rri.severity + if (rri.setbackDetected) " setback recovery ready" else " steady routine", hba.confidence),
            status(ApicAlgorithmCode.NFI, nfi.fatigueScore.roundToInt(), nfi.summary, 0.9f),
            status(ApicAlgorithmCode.FPI, if (fpi.protectedModeActive) 100 else 0, fpi.activeContextLabel, 1.0f),
            status(ApicAlgorithmCode.EAI, if (eai.isEmergencyOrEssential) 100 else 0, eai.reason, 1.0f)
        )

        return ApicDecisionOutput(
            evaluatedAtMillis = input.nowMillis,
            controlLevel = acr.nextLevel,
            previousLevel = input.previousLevel,
            hysteresisHeld = acr.hysteresisHeld,
            confidence = hba.confidence,
            emergencyOverrideActive = eai.isEmergencyOrEssential,
            recommendedAction = action,
            primarySignalCode = if (eai.isEmergencyOrEssential) "EAI" else primaryDriver,
            reasonEn = reasonEn,
            reasonBn = reasonBn,
            breakRecommended = bri.shouldBreak,
            recoveryPlanEn = rri.actionEn,
            recoveryPlanBn = rri.actionBn,
            peakRiskHourOfDay = pua.peakHourOfDay,
            unnecessaryLaunchProbability = uliProb,
            notificationFatigueScore = nfi.fatigueScore,
            mathScores = mathScores,
            updatedBaseline = updatedBaseline,
            algorithmStatuses = statuses
        )
    }

    private fun status(
        algo: ApicAlgorithmCode,
        score: Int,
        detail: String,
        confidence: Float
    ): ApicAlgorithmStatus {
        val clamped = score.coerceIn(0, 100)
        val label = when {
            algo == ApicAlgorithmCode.EAI -> if (clamped > 0) "PROTECTED" else "STANDBY"
            algo == ApicAlgorithmCode.FPI -> if (clamped > 0) "ACTIVE" else "READY"
            algo == ApicAlgorithmCode.HAI || algo == ApicAlgorithmCode.SRI ->
                if (clamped >= 70) "STRONG" else if (clamped >= 45) "GROWING" else "LOW"
            clamped >= 75 -> "HIGH"
            clamped >= 50 -> "ELEVATED"
            clamped >= 25 -> "WATCH"
            else -> "CALM"
        }
        return ApicAlgorithmStatus(
            algo = algo,
            score = clamped,
            statusLabel = label,
            detail = detail,
            confidence = confidence.coerceIn(0f, 1f)
        )
    }

    private fun buildExplanation(
        level: ApicControlLevel,
        primaryDriver: String,
        eai: OfflineCognitiveEngine.EaiResult,
        rpa: DigitalGuardianEngine.RpaResult,
        hba: DigitalGuardianEngine.HbaResult,
        nfi: OfflineCognitiveEngine.NfiResult,
        bri: HabitTransformationEngine.BreakRecommendation,
        fpi: OfflineCognitiveEngine.FpiResult,
        hysteresisHeld: Boolean
    ): Pair<String, String> {
        if (eai.isEmergencyOrEssential) {
            return "Emergency-Aware Safety Bypass active: ${eai.reason}." to
                "জরুরি ও প্রয়োজনীয় অ্যাপের সুরক্ষার কারণে কোনো বাধা দেওয়া হচ্ছে না।"
        }
        val driverEn = when (primaryDriver) {
            "RPA" -> rpa.dominantPattern
            "HBA_UNLOCK" -> "Frequent screen unlocks"
            "HBA_DURATION" -> "Extended continuous session"
            "FDI" -> "Focus interruptions during ${fpi.activeContextLabel}"
            "NFI" -> nfi.summary
            "ULI" -> "High likelihood of habitual launch"
            else -> hba.summary
        }
        val driverBn = when (primaryDriver) {
            "RPA" -> "একই অ্যাপ বারবার খোলা বা চেকিং লুপ"
            "HBA_UNLOCK" -> "ঘন ঘন ফোন আনলক"
            "HBA_DURATION" -> "দীর্ঘ সময় ধরে টানা ব্যবহার"
            "FDI" -> "ফোকাস চলাকালীন বারবার বিচ্যুতি"
            "NFI" -> "অতিরিক্ত নোটিফিকেশনের চাপ"
            "ULI" -> "অভ্যাসবশত অ্যাপ খোলার প্রবণতা"
            else -> "স্বাভাবিক আচরণগত বিশ্লেষণ"
        }
        val stableNote = if (hysteresisHeld) " (hysteresis stabilized)" else ""
        return when (level) {
            ApicControlLevel.NORMAL ->
                (if (bri.shouldBreak) bri.reasonEn else "Balanced usage — $driverEn.$stableNote") to
                    (if (bri.shouldBreak) bri.reasonBn else "ব্যবহার স্বাভাবিক ও নিয়ন্ত্রিত আছে।")
            ApicControlLevel.GENTLE ->
                "Gentle awareness nudge triggered by $driverEn.$stableNote" to
                    "মৃদু সতর্কতা: $driverBn শনাক্ত হয়েছে।"
            ApicControlLevel.MODERATE ->
                "Mindful Pause recommended due to $driverEn.$stableNote" to
                    "মাঝারি নিয়ন্ত্রণ: $driverBn কমাতে ক্ষুদ্র বিরতির পরামর্শ।"
            ApicControlLevel.STRICT ->
                "Strict protection applied (configured rule) due to $driverEn.$stableNote" to
                    "কঠোর সুরক্ষা সক্রিয়: $driverBn রোধে নির্ধারিত সীমাবদ্ধতা চালু।"
        }
    }
}
