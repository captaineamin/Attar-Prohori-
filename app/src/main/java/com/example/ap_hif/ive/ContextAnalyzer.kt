package com.example.ap_hif.ive

import com.example.ap_hif.core.AppContextCategory
import com.example.ap_hif.core.HifIntentCategory

/**
 * Evaluates compatibility M in [0.0, 1.0] between a user's declared intent
 * and the observable app context category.
 */
object ContextAnalyzer {

    fun classifyPackageHeuristic(packageName: String): AppContextCategory {
        val pkg = packageName.lowercase()
        return when {
            pkg.isBlank() -> AppContextCategory.UNKNOWN
            pkg.contains("dialer") || pkg.contains("telecom") || pkg.contains("emergency") ||
                pkg.contains("settings") || pkg.contains("systemui") -> AppContextCategory.EMERGENCY_SYSTEM
            pkg.contains("youtube") || pkg.contains("tiktok") || pkg.contains("instagram") ||
                pkg.contains("facebook") || pkg.contains("snapchat") || pkg.contains("reddit") ||
                pkg.contains("twitter") || pkg.contains("musically") -> AppContextCategory.ENTERTAINMENT_SOCIAL
            pkg.contains("quran") || pkg.contains("prayer") || pkg.contains("muslim") ||
                pkg.contains("islam") || pkg.contains("athan") -> AppContextCategory.SPIRITUAL
            pkg.contains("khan") || pkg.contains("coursera") || pkg.contains("udemy") ||
                pkg.contains("duolingo") || pkg.contains("classroom") || pkg.contains("study") ||
                pkg.contains("pdf") || pkg.contains("kindle") -> AppContextCategory.EDUCATION
            pkg.contains("docs") || pkg.contains("office") || pkg.contains("notion") ||
                pkg.contains("drive") || pkg.contains("calendar") || pkg.contains("gmail") ||
                pkg.contains("slack") || pkg.contains("zoom") -> AppContextCategory.PRODUCTIVITY
            pkg.contains("whatsapp") || pkg.contains("telegram") || pkg.contains("calculator") ||
                pkg.contains("maps") || pkg.contains("bank") || pkg.contains("camera") -> AppContextCategory.UTILITY_COMMUNICATION
            else -> AppContextCategory.UNKNOWN
        }
    }

    fun compatibilityScore(
        intent: HifIntentCategory,
        appCategory: AppContextCategory,
        isEmergencyOrCall: Boolean
    ): Double {
        if (isEmergencyOrCall || appCategory == AppContextCategory.EMERGENCY_SYSTEM) return 1.0
        return when (intent) {
            HifIntentCategory.STUDY -> when (appCategory) {
                AppContextCategory.EDUCATION -> 1.00
                AppContextCategory.PRODUCTIVITY, AppContextCategory.UTILITY_COMMUNICATION -> 0.85
                AppContextCategory.SPIRITUAL -> 0.80
                AppContextCategory.UNKNOWN -> 0.65
                AppContextCategory.ENTERTAINMENT_SOCIAL -> 0.15
                AppContextCategory.EMERGENCY_SYSTEM -> 1.00
            }
            HifIntentCategory.DEEP_WORK -> when (appCategory) {
                AppContextCategory.PRODUCTIVITY -> 1.00
                AppContextCategory.EDUCATION, AppContextCategory.UTILITY_COMMUNICATION -> 0.80
                AppContextCategory.SPIRITUAL -> 0.70
                AppContextCategory.UNKNOWN -> 0.60
                AppContextCategory.ENTERTAINMENT_SOCIAL -> 0.15
                AppContextCategory.EMERGENCY_SYSTEM -> 1.00
            }
            HifIntentCategory.PRAYER_REFLECTION -> when (appCategory) {
                AppContextCategory.SPIRITUAL -> 1.00
                AppContextCategory.UTILITY_COMMUNICATION -> 0.70
                AppContextCategory.EDUCATION -> 0.65
                AppContextCategory.PRODUCTIVITY -> 0.50
                AppContextCategory.UNKNOWN -> 0.55
                AppContextCategory.ENTERTAINMENT_SOCIAL -> 0.10
                AppContextCategory.EMERGENCY_SYSTEM -> 1.00
            }
            HifIntentCategory.QUICK_UTILITY -> when (appCategory) {
                AppContextCategory.UTILITY_COMMUNICATION, AppContextCategory.PRODUCTIVITY -> 1.00
                AppContextCategory.EDUCATION, AppContextCategory.SPIRITUAL -> 0.85
                AppContextCategory.UNKNOWN -> 0.75
                AppContextCategory.ENTERTAINMENT_SOCIAL -> 0.45
                AppContextCategory.EMERGENCY_SYSTEM -> 1.00
            }
            HifIntentCategory.PLANNED_BREAK -> when (appCategory) {
                AppContextCategory.ENTERTAINMENT_SOCIAL -> 0.90
                else -> 1.00
            }
        }
    }
}
