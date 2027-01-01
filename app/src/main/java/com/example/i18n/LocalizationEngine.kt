package com.example.i18n

import android.content.Context
import androidx.compose.material3.Typography
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import com.attarprohori.shared.AppLanguageSpec
import com.attarprohori.shared.GlobalLanguageCatalog
import com.attarprohori.shared.ScriptFamily
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.HeadingFontFamily
import com.example.ui.theme.HikmatixTypography
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

val LocalAppLanguage = compositionLocalOf { "en" }
val LocalAppStrings = staticCompositionLocalOf { Phase1LanguagePacks.English }
val LocalIsAppRtl = compositionLocalOf { false }

/**
 * Synchronous SharedPreferences mirror for the selected language so cold launches
 * render the user's chosen language and RTL/LTR direction on frame 0 without flashing English.
 */
object AppLanguagePreferences {
    private const val PREFS_NAME = "soldier_language_prefs"
    private const val KEY_LANGUAGE = "language_code"

    private val _languageFlow = MutableStateFlow("en")
    val languageFlow: StateFlow<String> = _languageFlow.asStateFlow()

    fun init(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = GlobalLanguageCatalog.normalizeCode(prefs.getString(KEY_LANGUAGE, "en"))
        _languageFlow.value = saved
        return saved
    }

    fun setLanguage(context: Context, languageCode: String): String {
        val normalized = GlobalLanguageCatalog.normalizeCode(languageCode)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LANGUAGE, normalized).apply()
        _languageFlow.value = normalized
        return normalized
    }
}

/**
 * Central Android Localization Engine backed by KMP GlobalLanguageCatalog.
 */
object LocalizationEngine {

    private val allPacks: Map<String, GlobalStrings> =
        Phase1LanguagePacks.byCode + Phase2LanguagePacks.byCode

    fun resolveSpec(code: String?): AppLanguageSpec = GlobalLanguageCatalog.resolveLanguage(code)

    fun resolveStrings(code: String?): GlobalStrings {
        val normalized = GlobalLanguageCatalog.normalizeCode(code)
        return allPacks[normalized] ?: Phase1LanguagePacks.English
    }

    fun isRtl(code: String?): Boolean = GlobalLanguageCatalog.isRtl(code)

    fun localeFor(code: String?): Locale {
        return when (GlobalLanguageCatalog.normalizeCode(code)) {
            "ar" -> Locale.forLanguageTag("ar")
            "bn" -> Locale.forLanguageTag("bn-BD")
            "ur" -> Locale.forLanguageTag("ur-PK")
            "id" -> Locale.forLanguageTag("id-ID")
            "ms" -> Locale.forLanguageTag("ms-MY")
            "tr" -> Locale.forLanguageTag("tr-TR")
            "fr" -> Locale.forLanguageTag("fr-FR")
            "fa" -> Locale.forLanguageTag("fa-IR")
            "hi" -> Locale.forLanguageTag("hi-IN")
            "ru" -> Locale.forLanguageTag("ru-RU")
            "de" -> Locale.forLanguageTag("de-DE")
            "es" -> Locale.forLanguageTag("es-ES")
            "sw" -> Locale.forLanguageTag("sw-KE")
            "ha" -> Locale.forLanguageTag("ha-NG")
            else -> Locale.US
        }
    }

    /**
     * Font Manager: uses crisp bundled Outfit / Plus Jakarta Sans for Latin scripts
     * and safe system script families for Arabic/Urdu/Persian, Bengali, Devanagari,
     * and Cyrillic so all 15 scripts render cleanly with zero APK font bloat.
     */
    fun headingFontForScript(script: ScriptFamily): FontFamily = when (script) {
        ScriptFamily.LATIN -> HeadingFontFamily
        ScriptFamily.BENGALI -> BengaliFontFamily
        else -> FontFamily.SansSerif
    }

    fun bodyFontForScript(script: ScriptFamily): FontFamily = when (script) {
        ScriptFamily.LATIN -> DisplayFontFamily
        ScriptFamily.BENGALI -> BengaliFontFamily
        else -> FontFamily.SansSerif
    }

    fun typographyForLanguage(code: String?): Typography {
        val spec = resolveSpec(code)
        if (spec.script == ScriptFamily.LATIN) return HikmatixTypography
        val family = bodyFontForScript(spec.script)
        val lineScale = if (spec.script == ScriptFamily.ARABIC || spec.script == ScriptFamily.BENGALI) {
            1.14f
        } else {
            1.06f
        }
        return Typography(
            displayLarge = HikmatixTypography.displayLarge.copy(
                fontFamily = family,
                lineHeight = HikmatixTypography.displayLarge.lineHeight * lineScale
            ),
            headlineLarge = HikmatixTypography.headlineLarge.copy(
                fontFamily = family,
                lineHeight = HikmatixTypography.headlineLarge.lineHeight * lineScale
            ),
            headlineMedium = HikmatixTypography.headlineMedium.copy(
                fontFamily = family,
                lineHeight = HikmatixTypography.headlineMedium.lineHeight * lineScale
            ),
            titleLarge = HikmatixTypography.titleLarge.copy(
                fontFamily = family,
                lineHeight = HikmatixTypography.titleLarge.lineHeight * lineScale
            ),
            titleMedium = HikmatixTypography.titleMedium.copy(
                fontFamily = family,
                lineHeight = HikmatixTypography.titleMedium.lineHeight * lineScale
            ),
            titleSmall = HikmatixTypography.titleSmall.copy(
                fontFamily = family,
                lineHeight = HikmatixTypography.titleSmall.lineHeight * lineScale
            ),
            bodyLarge = HikmatixTypography.bodyLarge.copy(
                fontFamily = family,
                lineHeight = HikmatixTypography.bodyLarge.lineHeight * lineScale
            ),
            bodyMedium = HikmatixTypography.bodyMedium.copy(
                fontFamily = family,
                lineHeight = HikmatixTypography.bodyMedium.lineHeight * lineScale
            ),
            bodySmall = HikmatixTypography.bodySmall.copy(
                fontFamily = family,
                lineHeight = HikmatixTypography.bodySmall.lineHeight * lineScale
            ),
            labelLarge = HikmatixTypography.labelLarge.copy(fontFamily = family),
            labelMedium = HikmatixTypography.labelMedium.copy(fontFamily = family),
            labelSmall = HikmatixTypography.labelSmall.copy(fontFamily = family)
        )
    }

    fun formatNumber(value: Number, code: String?): String {
        val locale = localeFor(code)
        val formatted = runCatching { NumberFormat.getInstance(locale).format(value) }
            .getOrElse { value.toString() }
        return GlobalLanguageCatalog.localizeDigits(formatted, code)
    }

    fun formatTime(hour24: Int, minute: Int, code: String?): String {
        val normalizedHour = ((hour24 % 24) + 24) % 24
        val normalizedMinute = minute.coerceIn(0, 59)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, normalizedHour)
            set(Calendar.MINUTE, normalizedMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val locale = localeFor(code)
        val formatted = runCatching {
            DateFormat.getTimeInstance(DateFormat.SHORT, locale).format(cal.time)
        }.getOrElse {
            String.format(Locale.US, "%02d:%02d", normalizedHour, normalizedMinute)
        }
        return GlobalLanguageCatalog.localizeDigits(formatted, code)
    }

    fun formatDate(millis: Long, code: String?): String {
        val locale = localeFor(code)
        val formatted = runCatching {
            DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(Date(millis))
        }.getOrElse {
            DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.US).format(Date(millis))
        }
        return GlobalLanguageCatalog.localizeDigits(formatted, code)
    }
}
