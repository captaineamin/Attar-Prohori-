package com.example.ap_hif.core

/**
 * Attar Prohori Human Intelligence Framework (AP-HIF)
 * Shared offline-first contracts, safe mathematical helpers, and transparency notices.
 *
 * Pure Kotlin — zero Android framework imports so all formulas remain
 * strictly verifiable with fast JVM unit tests.
 */
const val AP_HIF_VERSION = "0.1.0-research"

const val AP_HIF_NON_MEDICAL_DISCLAIMER_EN =
    "Experimental behavioral estimate only — not a medical or brain-energy measurement."
const val AP_HIF_NON_MEDICAL_DISCLAIMER_BN =
    "এটি প্রাথমিক পরীক্ষামূলক আচরণগত সূচক — কোনো চিকিৎসাগত বা মস্তিষ্কের শক্তির পরিমাপ নয়।"

const val AP_HIF_INTENT_DISCLAIMER_EN =
    "Combines your declared intent with observable app patterns; never reads your mind."
const val AP_HIF_PROBABILISTIC_DISCLAIMER_EN =
    "Probabilistic habit simulation — estimates possible ranges, not a guaranteed future."
const val AP_HIF_PROBABILISTIC_DISCLAIMER_BN =
    "এটি সম্ভাব্য (Probabilistic) Simulation — ভবিষ্যৎ নিশ্চিতভাবে বলে দেওয়ার প্রযুক্তি নয়।"

internal fun clamp(value: Double, min: Double = 0.0, max: Double = 100.0): Double =
    when {
        value.isNaN() -> min
        value < min -> min
        value > max -> max
        else -> value
    }

internal fun clampFloat(value: Float, min: Float = 0f, max: Float = 100f): Float =
    when {
        value.isNaN() -> min
        value < min -> min
        value > max -> max
        else -> value
    }

enum class AttentionEnergyState(
    val code: String,
    val labelEn: String,
    val labelBn: String,
    val summaryEn: String,
    val summaryBn: String
) {
    FOCUS_READY(
        code = "FOCUS_READY",
        labelEn = "Focus Ready",
        labelBn = "ফোকাসের জন্য প্রস্তুত",
        summaryEn = "Conditions look favorable for a deep study or work block.",
        summaryBn = "গভীর পড়াশোনা বা গুরুত্বপূর্ণ কাজের জন্য এখন অনুকূল সময়।"
    ),
    ATTENTION_STABLE(
        code = "ATTENTION_STABLE",
        labelEn = "Attention Stable",
        labelBn = "মনোযোগ স্থিতিশীল",
        summaryEn = "Usage rhythm is steady with manageable switching load.",
        summaryBn = "ব্যবহারের ধারা স্থিতিশীল ও নিয়ন্ত্রণযোগ্য অবস্থায় রয়েছে।"
    ),
    ATTENTION_DECLINING(
        code = "ATTENTION_DECLINING",
        labelEn = "Attention Declining",
        labelBn = "মনোযোগ কমছে",
        summaryEn = "Rising switches or continuous use suggest trimming distractions.",
        summaryBn = "একটানা ব্যবহার বা অ্যাপ পরিবর্তন বাড়ায় অপ্রয়োজনীয় ডিস্ট্র্যাকশন কমান।"
    ),
    RECOVERY_RECOMMENDED(
        code = "RECOVERY_RECOMMENDED",
        labelEn = "Recovery Recommended",
        labelBn = "বিরতি ও পুনরুদ্ধার প্রয়োজন",
        summaryEn = "Consider a short screen-free reset before starting another task.",
        summaryBn = "পরবর্তী কাজের আগে ৫–১৫ মিনিটের স্ক্রিন-মুক্ত বিরতি নেওয়ার পরামর্শ।"
    )
}

enum class HifIntentCategory(
    val code: String,
    val labelEn: String,
    val labelBn: String,
    val defaultMinutes: Int
) {
    STUDY("STUDY", "Study & Learning", "পড়াশোনা ও শিক্ষা", 45),
    DEEP_WORK("DEEP_WORK", "Deep Work", "গভীর কাজ", 50),
    PRAYER_REFLECTION("PRAYER_REFLECTION", "Prayer & Reflection", "নামাজ ও আত্মশুদ্ধি", 25),
    QUICK_UTILITY("QUICK_UTILITY", "Quick Utility", "জরুরি/ছোট কাজ", 10),
    PLANNED_BREAK("PLANNED_BREAK", "Planned Break", "নির্ধারিত বিরতি", 15)
}

enum class AppContextCategory(
    val code: String,
    val labelEn: String
) {
    EDUCATION("EDUCATION", "Education / Study"),
    PRODUCTIVITY("PRODUCTIVITY", "Productivity / Work"),
    UTILITY_COMMUNICATION("UTILITY_COMMUNICATION", "Utility / Communication"),
    SPIRITUAL("SPIRITUAL", "Prayer / Spiritual"),
    ENTERTAINMENT_SOCIAL("ENTERTAINMENT_SOCIAL", "Social / Short Video"),
    EMERGENCY_SYSTEM("EMERGENCY_SYSTEM", "Emergency / System"),
    UNKNOWN("UNKNOWN", "General / Unknown")
}

enum class IntentVerificationState(
    val code: String,
    val labelEn: String,
    val labelBn: String
) {
    UNDECLARED("UNDECLARED", "No Active Intent", "কোনো উদ্দেশ্য ঘোষিত নেই"),
    DECLARED("DECLARED", "Intent Active", "উদ্দেশ্য ঘোষিত"),
    ALIGNED("ALIGNED", "Aligned", "লক্ষ্যের সাথে সামঞ্জস্যপূর্ণ"),
    DRIFT_WARNING("DRIFT_WARNING", "Drift Warning", "মনোযোগ সরে যাওয়ার ইঙ্গিত"),
    GENTLE_INTERVENTION("GENTLE_INTERVENTION", "Gentle Pause Suggested", "মৃদু বিরতি ও যাচাই"),
    USER_OVERRIDE("USER_OVERRIDE", "User Override Active", "ইউজার ওভাররাইড চালু"),
    COMPLETED("COMPLETED", "Intent Completed", "উদ্দেশ্য সম্পন্ন")
}

data class HifTelemetryInput(
    val nowMillis: Long,
    val continuousSessionMinutes: Int = 0,
    val todayScreenMinutes: Int = 0,
    val dailyScreenLimitMinutes: Int = 240,
    val appSwitchesLast10Min: Int = 0,
    val unlocksLast10Min: Int = 0,
    val focusInterruptionsLastSession: Int = 0,
    val focusStreakMinutesToday: Int = 0,
    val focusTargetMinutesToday: Int = 60,
    val minutesSinceLastBreak: Int = 0,
    val recentBreakDurationMinutes: Int = 0,
    val scrollingLoopEventsLast10Min: Int = 0,
    val repeatedSameAppLaunches5Min: Int = 0,
    val notificationsLast10Min: Int = 0,
    val selfReportedFocusRating: Int? = null, // optional 1..5
    val activePackageName: String = "",
    val activeAppCategory: AppContextCategory = AppContextCategory.UNKNOWN,
    val isEmergencyOrCall: Boolean = false,
    val missingSensorCount: Int = 0,
    val apicControlLevelCode: String = "NORMAL",
    val apicCompulsionIndex: Int = 0
)

data class HifFeedbackEvent(
    val timestampMillis: Long,
    val engine: String, // "AES", "IVE", "FCX"
    val feedbackType: String, // "HELPFUL", "FALSE_ALARM", "OVERRIDE", "COMPLETED"
    val note: String = ""
)

data class HifCalibrationWeights(
    val weightU: Double = 0.35,
    val weightS: Double = 0.25,
    val weightF: Double = 0.20,
    val weightD: Double = 0.20
) {
    /**
     * Ensures weights stay strictly positive, bounded, and normalized to sum = 1.0.
     */
    fun normalized(): HifCalibrationWeights {
        val u = clamp(weightU, 0.15, 0.50)
        val s = clamp(weightS, 0.10, 0.40)
        val f = clamp(weightF, 0.10, 0.40)
        val d = clamp(weightD, 0.10, 0.40)
        val sum = u + s + f + d
        return HifCalibrationWeights(
            weightU = u / sum,
            weightS = s / sum,
            weightF = f / sum,
            weightD = d / sum
        )
    }
}
