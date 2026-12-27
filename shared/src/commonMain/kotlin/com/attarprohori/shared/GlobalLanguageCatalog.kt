package com.attarprohori.shared

enum class LanguagePhase(val label: String) {
    PHASE_1_LAUNCH("Phase 1"),
    PHASE_2_EXPANSION("Phase 2")
}

enum class ScriptFamily(val fontLabel: String) {
    LATIN("Outfit / Plus Jakarta Sans"),
    ARABIC("System Arabic / Nastaliq Fallback"),
    BENGALI("System Bengali Sans"),
    DEVANAGARI("System Devanagari Sans"),
    CYRILLIC("System Cyrillic Sans")
}

data class AppLanguageSpec(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val regionSummary: String,
    val phase: LanguagePhase,
    val isRtl: Boolean,
    val script: ScriptFamily,
    val usesLocalizedDigits: Boolean,
    val offlinePackReady: Boolean = true,
    val reviewStatus: String = "Core pack ready • Native review recommended"
)

/**
 * Single source of truth for SOLDIER's Global 15-Language Architecture.
 * Shared across Android, iOS, and Desktop KMP targets with zero network dependency.
 */
object GlobalLanguageCatalog {

    val ALL_LANGUAGES: List<AppLanguageSpec> = listOf(
        // Phase 1: 8 core launch languages
        AppLanguageSpec(
            code = "en",
            nativeName = "English",
            englishName = "English",
            regionSummary = "USA, UK, Canada, Australia",
            phase = LanguagePhase.PHASE_1_LAUNCH,
            isRtl = false,
            script = ScriptFamily.LATIN,
            usesLocalizedDigits = false,
            reviewStatus = "Verified baseline"
        ),
        AppLanguageSpec(
            code = "ar",
            nativeName = "العربية",
            englishName = "Arabic",
            regionSummary = "Saudi Arabia, UAE, Qatar, Middle East",
            phase = LanguagePhase.PHASE_1_LAUNCH,
            isRtl = true,
            script = ScriptFamily.ARABIC,
            usesLocalizedDigits = true
        ),
        AppLanguageSpec(
            code = "bn",
            nativeName = "বাংলা",
            englishName = "Bengali",
            regionSummary = "Bangladesh, India",
            phase = LanguagePhase.PHASE_1_LAUNCH,
            isRtl = false,
            script = ScriptFamily.BENGALI,
            usesLocalizedDigits = true
        ),
        AppLanguageSpec(
            code = "ur",
            nativeName = "اردو",
            englishName = "Urdu",
            regionSummary = "Pakistan",
            phase = LanguagePhase.PHASE_1_LAUNCH,
            isRtl = true,
            script = ScriptFamily.ARABIC,
            usesLocalizedDigits = false
        ),
        AppLanguageSpec(
            code = "id",
            nativeName = "Bahasa Indonesia",
            englishName = "Indonesian",
            regionSummary = "Indonesia",
            phase = LanguagePhase.PHASE_1_LAUNCH,
            isRtl = false,
            script = ScriptFamily.LATIN,
            usesLocalizedDigits = false
        ),
        AppLanguageSpec(
            code = "ms",
            nativeName = "Bahasa Melayu",
            englishName = "Malay",
            regionSummary = "Malaysia, Brunei",
            phase = LanguagePhase.PHASE_1_LAUNCH,
            isRtl = false,
            script = ScriptFamily.LATIN,
            usesLocalizedDigits = false
        ),
        AppLanguageSpec(
            code = "tr",
            nativeName = "Türkçe",
            englishName = "Turkish",
            regionSummary = "Turkey",
            phase = LanguagePhase.PHASE_1_LAUNCH,
            isRtl = false,
            script = ScriptFamily.LATIN,
            usesLocalizedDigits = false
        ),
        AppLanguageSpec(
            code = "fr",
            nativeName = "Français",
            englishName = "French",
            regionSummary = "France, Africa, Europe",
            phase = LanguagePhase.PHASE_1_LAUNCH,
            isRtl = false,
            script = ScriptFamily.LATIN,
            usesLocalizedDigits = false
        ),
        // Phase 2: 7 international expansion languages
        AppLanguageSpec(
            code = "fa",
            nativeName = "فارسی",
            englishName = "Persian",
            regionSummary = "Iran, Afghanistan",
            phase = LanguagePhase.PHASE_2_EXPANSION,
            isRtl = true,
            script = ScriptFamily.ARABIC,
            usesLocalizedDigits = true
        ),
        AppLanguageSpec(
            code = "hi",
            nativeName = "हिन्दी",
            englishName = "Hindi",
            regionSummary = "India",
            phase = LanguagePhase.PHASE_2_EXPANSION,
            isRtl = false,
            script = ScriptFamily.DEVANAGARI,
            usesLocalizedDigits = false
        ),
        AppLanguageSpec(
            code = "ru",
            nativeName = "Русский",
            englishName = "Russian",
            regionSummary = "Central Asia, Russia",
            phase = LanguagePhase.PHASE_2_EXPANSION,
            isRtl = false,
            script = ScriptFamily.CYRILLIC,
            usesLocalizedDigits = false
        ),
        AppLanguageSpec(
            code = "de",
            nativeName = "Deutsch",
            englishName = "German",
            regionSummary = "Germany, Austria",
            phase = LanguagePhase.PHASE_2_EXPANSION,
            isRtl = false,
            script = ScriptFamily.LATIN,
            usesLocalizedDigits = false
        ),
        AppLanguageSpec(
            code = "es",
            nativeName = "Español",
            englishName = "Spanish",
            regionSummary = "Spain, USA, Latin America",
            phase = LanguagePhase.PHASE_2_EXPANSION,
            isRtl = false,
            script = ScriptFamily.LATIN,
            usesLocalizedDigits = false
        ),
        AppLanguageSpec(
            code = "sw",
            nativeName = "Kiswahili",
            englishName = "Swahili",
            regionSummary = "East Africa",
            phase = LanguagePhase.PHASE_2_EXPANSION,
            isRtl = false,
            script = ScriptFamily.LATIN,
            usesLocalizedDigits = false
        ),
        AppLanguageSpec(
            code = "ha",
            nativeName = "Hausa",
            englishName = "Hausa",
            regionSummary = "Nigeria, West Africa",
            phase = LanguagePhase.PHASE_2_EXPANSION,
            isRtl = false,
            script = ScriptFamily.LATIN,
            usesLocalizedDigits = false
        )
    )

    private val byCode: Map<String, AppLanguageSpec> = ALL_LANGUAGES.associateBy { it.code }
    private val defaultSpec: AppLanguageSpec = ALL_LANGUAGES.first()

    val RTL_CODES: Set<String> = ALL_LANGUAGES.filter { it.isRtl }.map { it.code }.toSet()

    fun resolveLanguage(code: String?): AppLanguageSpec {
        val normalized = normalizeCode(code)
        return byCode[normalized] ?: defaultSpec
    }

    fun normalizeCode(code: String?): String {
        val raw = code?.trim()?.lowercase()?.replace('_', '-').orEmpty()
        if (raw.isEmpty()) return "en"
        if (raw in byCode) return raw
        val base = raw.substringBefore('-')
        return if (base in byCode) base else "en"
    }

    fun isRtl(code: String?): Boolean = resolveLanguage(code).isRtl

    fun phase1Languages(): List<AppLanguageSpec> =
        ALL_LANGUAGES.filter { it.phase == LanguagePhase.PHASE_1_LAUNCH }

    fun phase2Languages(): List<AppLanguageSpec> =
        ALL_LANGUAGES.filter { it.phase == LanguagePhase.PHASE_2_EXPANSION }

    fun search(query: String): List<AppLanguageSpec> {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return ALL_LANGUAGES
        return ALL_LANGUAGES.filter { spec ->
            spec.code.lowercase().contains(trimmed) ||
                spec.englishName.lowercase().contains(trimmed) ||
                spec.nativeName.lowercase().contains(trimmed) ||
                spec.regionSummary.lowercase().contains(trimmed)
        }
    }

    fun localizeDigits(input: String, code: String?): String {
        val spec = resolveLanguage(code)
        if (!spec.usesLocalizedDigits) return input
        val zeroBase: Char = when (spec.code) {
            "bn" -> '\u09E6' // ০..৯
            "ar" -> '\u0660' // ٠..٩
            "fa" -> '\u06F0' // ۰..۹
            else -> return input
        }
        return buildString(input.length) {
            for (ch in input) {
                if (ch in '0'..'9') {
                    append((zeroBase.code + (ch - '0')).toChar())
                } else {
                    append(ch)
                }
            }
        }
    }
}
