package com.example.intelligence

/**
 * HIKMATIX — APIC v1.0 (Attar Prohori Intelligence Core)
 *
 * Pure-Kotlin, 100% offline, privacy-first modular intelligence contracts.
 * Zero Android framework imports so all algorithms and formulas are strictly
 * verifiable via local JVM unit tests.
 */

const val APIC_VERSION = "1.0.0"

/**
 * Four-tier Adaptive Control Regulation (ACR) escalation ladder.
 * Never blocks emergency calling, never locks the entire device, and applies
 * hysteresis to avoid rapid flapping between levels.
 */
enum class ApicControlLevel(
    val level: Int,
    val code: String,
    val labelEn: String,
    val labelBn: String,
    val descriptionEn: String,
    val descriptionBn: String,
    val pauseSeconds: Int
) {
    NORMAL(
        level = 0,
        code = "NORMAL",
        labelEn = "Normal",
        labelBn = "স্বাভাবিক",
        descriptionEn = "No unnecessary interruptions. Intentional smartphone usage.",
        descriptionBn = "কোনো অপ্রয়োজনীয় বাধা নেই। স্বাভাবিক ব্যবহার।",
        pauseSeconds = 0
    ),
    GENTLE(
        level = 1,
        code = "GENTLE",
        labelEn = "Gentle",
        labelBn = "হালকা সতর্কতা",
        descriptionEn = "Subtle behavioral awareness and optional recommendations.",
        descriptionBn = "মৃদু সচেতনতামূলক বার্তা ও ঐচ্ছিক পরামর্শ।",
        pauseSeconds = 0
    ),
    MODERATE(
        level = 2,
        code = "MODERATE",
        labelEn = "Moderate",
        labelBn = "মাঝারি নিয়ন্ত্রণ",
        descriptionEn = "Mindful pause friction, focus reminders, and usage-limit warnings.",
        descriptionBn = "ক্ষুদ্র বিরতি, ফোকাস রিমাইন্ডার ও সীমা সতর্কতা।",
        pauseSeconds = 12
    ),
    STRICT(
        level = 3,
        code = "STRICT",
        labelEn = "Strict",
        labelBn = "কঠোর সুরক্ষা",
        descriptionEn = "Configured app restrictions, Study/Focus Protection & reset cooldown.",
        descriptionBn = "নির্ধারিত অ্যাপ সীমাবদ্ধতা ও ফোকাস সুরক্ষা।",
        pauseSeconds = 20
    );

    val shouldTriggerFriction: Boolean
        get() = level >= 2

    companion object {
        fun fromLevel(level: Int): ApicControlLevel =
            entries.firstOrNull { it.level == level } ?: NORMAL

        fun fromCode(code: String?): ApicControlLevel =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: NORMAL
    }
}

enum class ApicEngineId(val code: String, val title: String) {
    DGE("DGE", "Digital Guardian Engine"),
    HTE("HTE", "Habit Transformation Engine"),
    OCI("OCI", "Offline Cognitive Intelligence")
}

enum class ApicAlgorithmCode(
    val code: String,
    val engine: ApicEngineId,
    val fullName: String,
    val purposeShort: String
) {
    // Engine A: Digital Guardian Engine (DGE)
    HBA("HBA", ApicEngineId.DGE, "Human Behavior Analysis", "Unlocks, launches, duration & personal baseline"),
    PUA("PUA", ApicEngineId.DGE, "Predictive Usage Algorithm", "High-risk window forecast & preventive nudges"),
    ACR("ACR", ApicEngineId.DGE, "Adaptive Control Regulation", "Hysteresis-stabilized Level 0–3 regulation"),
    RPA("RPA", ApicEngineId.DGE, "Repetitive Pattern Analysis", "Same-app loops, ping-pong & checking cycles"),
    IEM("IEM", ApicEngineId.DGE, "Intelligent Enforcement Mechanism", "Least-restrictive safe action selection"),

    // Engine B: Habit Transformation Engine (HTE)
    DCI("DCI", ApicEngineId.HTE, "Digital Compulsion Index", "0–100 non-medical behavioral indicator"),
    FDI("FDI", ApicEngineId.HTE, "Focus Drift Intelligence", "Interruptions & switching during focus"),
    ULI("ULI", ApicEngineId.HTE, "Unnecessary Launch Identification", "Context-aware short-launch scoring"),
    BRI("BRI", ApicEngineId.HTE, "Break Recovery Intelligence", "Practical break & fatigue recovery prompts"),
    HAI("HAI", ApicEngineId.HTE, "Habit Adaptation Intelligence", "EWMA baseline learning & improvement trend"),
    SRI("SRI", ApicEngineId.HTE, "Self-Regulation Intelligence", "Rewards resisted impulses & lowers friction"),
    RRI("RRI", ApicEngineId.HTE, "Recovery & Relapse Intelligence", "Non-punitive setback recovery plans"),

    // Engine C: Offline Cognitive Intelligence (OCI)
    NFI("NFI", ApicEngineId.OCI, "Notification Fatigue Intelligence", "Burst rate & repetitive alert distraction"),
    FPI("FPI", ApicEngineId.OCI, "Focus Protection Intelligence", "Guards active focus windows & clean restore"),
    EAI("EAI", ApicEngineId.OCI, "Emergency-Aware Intelligence", "Unconditional safety & essential app access")
}

enum class ApicRecommendedAction(val code: String, val labelEn: String, val labelBn: String) {
    ALLOW("ALLOW", "Allow Normally", "স্বাভাবিকভাবে চলতে দিন"),
    EMERGENCY_ALLOW("EMERGENCY_ALLOW", "Emergency Bypass", "জরুরি প্রবেশাধিকার"),
    AWARENESS_NUDGE("AWARENESS_NUDGE", "Gentle Awareness Nudge", "মৃদু সচেতনতা বার্তা"),
    SUGGEST_BREAK("SUGGEST_BREAK", "Take a Recovery Break", "সংক্ষিপ্ত বিরতি নিন"),
    MINDFUL_PAUSE("MINDFUL_PAUSE", "Mindful Pause Friction", "ক্ষুদ্র বিরতি ও উদ্দেশ্য যাচাই"),
    START_FOCUS("START_FOCUS", "Activate Focus Protection", "ফোকাস সুরক্ষা চালু করুন"),
    APPLY_RESTRICTION("APPLY_RESTRICTION", "Enforce Configured Restriction", "নির্ধারিত সীমাবদ্ধতা প্রয়োগ করুন"),
    ENABLE_BATCHING("ENABLE_BATCHING", "Batch Distracting Alerts", "নোটিফিকেশন ব্যাচ করুন")
}

/**
 * Configurable thresholds validated safely so arbitrary uncalibrated constants
 * never cause runaway locking or flapping.
 */
data class ApicThresholds(
    val gentleEnter: Int = 25,
    val moderateEnter: Int = 50,
    val strictEnter: Int = 75,
    val hysteresisBand: Int = 6,
    val maxContinuousMinutesRef: Float = 25f,
    val unlockPer10mRef: Float = 5.0f,
    val repeatLaunchPer5mRef: Float = 4.0f,
    val rapidSwitchesPer10mRef: Float = 8.0f,
    val notificationsPer10mRef: Float = 10.0f,
    val breakRecommendMinutes: Int = 40,
    val minObservationsForHighConfidence: Int = 10
) {
    fun sanitized(): ApicThresholds {
        val g = gentleEnter.coerceIn(15, 40)
        val m = moderateEnter.coerceIn(g + 12, 70)
        val s = strictEnter.coerceIn(m + 12, 92)
        val h = hysteresisBand.coerceIn(2, 12)
        return copy(
            gentleEnter = g,
            moderateEnter = m,
            strictEnter = s,
            hysteresisBand = h,
            maxContinuousMinutesRef = maxContinuousMinutesRef.coerceIn(10f, 120f),
            unlockPer10mRef = unlockPer10mRef.coerceIn(2f, 20f),
            repeatLaunchPer5mRef = repeatLaunchPer5mRef.coerceIn(2f, 15f),
            rapidSwitchesPer10mRef = rapidSwitchesPer10mRef.coerceIn(3f, 30f),
            notificationsPer10mRef = notificationsPer10mRef.coerceIn(3f, 40f),
            breakRecommendMinutes = breakRecommendMinutes.coerceIn(15, 120),
            minObservationsForHighConfidence = minObservationsForHighConfidence.coerceIn(3, 100)
        )
    }
}

/**
 * Persistent personal EWMA baseline model stored locally only (never uploaded).
 */
data class ApicPersonalBaseline(
    val ewmaUnlockRate10m: Float = 2.0f,
    val ewmaDailyScreenMinutes: Float = 180f,
    val ewmaDciScore: Float = 32f,
    val ewmaSwitchesPer10m: Float = 3.0f,
    val observationCount: Int = 0,
    val bestStreakDays: Int = 0,
    val currentCleanDays: Int = 0,
    val lastUpdatedMillis: Long = 0L,
    val hourlyRiskHistogram: List<Int> = List(24) { 0 }
)

/**
 * Outcome feedback for Intervention Effectiveness Score tracking.
 */
data class ApicInterventionOutcome(
    val interventionId: Long = 0L,
    val triggeredAtMillis: Long = 0L,
    val level: ApicControlLevel = ApicControlLevel.GENTLE,
    val complied: Boolean = false,
    val returnedWithin60s: Boolean = false,
    val riskBefore: Int = 0,
    val riskAfter: Int = 0
)

/**
 * Normalized telemetry snapshot passed into the APIC unified decision engine.
 */
data class ApicTelemetryInput(
    val nowMillis: Long,
    val packageName: String = "",
    val ownPackageName: String = "",
    val isEmergencyOrSystemCall: Boolean = false,
    val userConfiguredStrictAllowed: Boolean = false,
    val focusSessionActive: Boolean = false,
    val studyLockActive: Boolean = false,
    val prayerWindowActive: Boolean = false,
    val nightCurfewActive: Boolean = false,
    val focusSessionMinutesElapsed: Int = 0,
    val focusInterruptionsLastSession: Int = 0,
    val todayScreenMinutes: Int = 0,
    val personalDailyLimitMinutes: Int = 240,
    val unlocksLast10Min: Int = 0,
    val unlocksLastHour: Int = 0,
    val sameAppLaunchesLast5Min: Int = 0,
    val rapidSwitchesLast10Min: Int = 0,
    val pingPongLoopsLast5Min: Int = 0,
    val continuousSessionMinutes: Int = 0,
    val unpromptedChecksLast30Min: Int = 0,
    val ghostChecksLast30Min: Int = 0,
    val lastLaunchDurationSeconds: Int = 0,
    val notificationArrivedRecently: Boolean = false,
    val notificationsLast10Min: Int = 0,
    val repeatedSameSenderAlerts10m: Int = 0,
    val userDeclaredWorkIntent: Boolean = false,
    val triggeredInterventionsToday: Int = 0,
    val resistedInterventionsToday: Int = 0,
    val recentOutcomes: List<ApicInterventionOutcome> = emptyList(),
    val previousLevel: ApicControlLevel = ApicControlLevel.NORMAL,
    val previousLevelEnteredAtMillis: Long = 0L,
    val baseline: ApicPersonalBaseline = ApicPersonalBaseline(),
    val sensitivityMultiplier: Float = 1.0f,
    val isLateNight: Boolean = false,
    val missingSignalCount: Int = 0
)

/**
 * Mathematical output of all 9 required APIC formulas (each normalized 0..100).
 */
data class ApicMathScores(
    val unlockFrequencyScore: Float,          // 1. Unlock Frequency Score
    val repetitiveUsageScore: Float,          // 2. Repetitive Usage Score
    val sessionDurationScore: Float,          // 3. Session Duration Score
    val behavioralDeviationScore: Float,      // 4. Behavioral Deviation Score
    val focusInterruptionScore: Float,        // 5. Focus Interruption Score
    val digitalCompulsionIndex: Int,          // 6. Digital Compulsion Index (0..100)
    val adaptiveRiskScore: Int,               // 7. Adaptive Risk Score (0..100)
    val interventionEffectivenessScore: Float,// 8. Intervention Effectiveness Score (0..100)
    val habitImprovementScore: Float          // 9. Habit Improvement Score (0..100)
)

data class ApicAlgorithmStatus(
    val algo: ApicAlgorithmCode,
    val score: Int,
    val statusLabel: String,
    val detail: String,
    val confidence: Float
)

data class ApicDecisionOutput(
    val version: String = APIC_VERSION,
    val evaluatedAtMillis: Long,
    val controlLevel: ApicControlLevel,
    val previousLevel: ApicControlLevel,
    val hysteresisHeld: Boolean,
    val confidence: Float,
    val emergencyOverrideActive: Boolean,
    val recommendedAction: ApicRecommendedAction,
    val primarySignalCode: String,
    val reasonEn: String,
    val reasonBn: String,
    val breakRecommended: Boolean,
    val recoveryPlanEn: String,
    val recoveryPlanBn: String,
    val peakRiskHourOfDay: Int,
    val unnecessaryLaunchProbability: Float,
    val notificationFatigueScore: Float,
    val mathScores: ApicMathScores,
    val updatedBaseline: ApicPersonalBaseline,
    val algorithmStatuses: List<ApicAlgorithmStatus>
)
