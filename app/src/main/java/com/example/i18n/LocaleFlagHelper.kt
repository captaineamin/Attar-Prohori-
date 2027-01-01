package com.example.i18n

/**
 * Pure-Kotlin Unicode flag emoji helpers for country & language pickers.
 * Zero drawable bloat, works offline across Android API 24–37+.
 */
object LocaleFlagHelper {

    fun countryCodeToFlagEmoji(isoAlpha2: String): String {
        val code = isoAlpha2.trim().uppercase()
        if (code.length != 2 || code.any { it !in 'A'..'Z' }) return "🌍"
        val first = 0x1F1E6 + (code[0] - 'A')
        val second = 0x1F1E6 + (code[1] - 'A')
        return buildString {
            appendCodePoint(first)
            appendCodePoint(second)
        }
    }

    private val languageFlags = mapOf(
        "en" to "🇺🇸",
        "ar" to "🇸🇦",
        "bn" to "🇧🇩",
        "ur" to "🇵🇰",
        "id" to "🇮🇩",
        "ms" to "🇲🇾",
        "tr" to "🇹🇷",
        "fr" to "🇫🇷",
        "fa" to "🇮🇷",
        "hi" to "🇮🇳",
        "ru" to "🇷🇺",
        "de" to "🇩🇪",
        "es" to "🇪🇸",
        "sw" to "🇰🇪",
        "ha" to "🇳🇬"
    )

    fun languageCodeToFlagEmoji(code: String): String {
        val normalized = code.trim().lowercase().substringBefore('-').substringBefore('_')
        return languageFlags[normalized] ?: "🌐"
    }
}
