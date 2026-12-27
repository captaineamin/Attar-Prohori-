package com.example

import com.attarprohori.shared.GlobalLanguageCatalog
import com.example.i18n.LocalizationEngine
import com.example.ui.Strings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalLanguagePacksTest {

    @Test
    fun all15LanguagePacksResolveWithZeroBlankFieldsAndSoldierBrand() {
        val codes = GlobalLanguageCatalog.ALL_LANGUAGES.map { it.code }
        assertEquals(15, codes.size)

        for (code in codes) {
            val pack = LocalizationEngine.resolveStrings(code)
            assertEquals("App name must stay SOLDIER for $code", "SOLDIER", pack.appName)
            assertTrue("tagline blank for $code", pack.tagline.isNotBlank())
            assertTrue("navHome blank for $code", pack.navHome.isNotBlank())
            assertTrue("navUsage blank for $code", pack.navUsage.isNotBlank())
            assertTrue("navSchedule blank for $code", pack.navSchedule.isNotBlank())
            assertTrue("navSettings blank for $code", pack.navSettings.isNotBlank())
            assertTrue("introPhase1 blank for $code", pack.introPhase1.isNotBlank())
            assertTrue("introPhase2 blank for $code", pack.introPhase2.isNotBlank())
            assertTrue("introPhase3 blank for $code", pack.introPhase3.isNotBlank())
            assertTrue("skip blank for $code", pack.skip.isNotBlank())
            assertTrue("languagePickerTitle blank for $code", pack.languagePickerTitle.isNotBlank())
            assertTrue("offlinePackReady blank for $code", pack.offlinePackReady.isNotBlank())
            assertTrue("save blank for $code", pack.save.isNotBlank())
            assertTrue("cancel blank for $code", pack.cancel.isNotBlank())
        }
    }

    @Test
    fun rtlDetectionAndLegacyStringsPickRespectNormalizedCode() {
        assertTrue(LocalizationEngine.isRtl("ar"))
        assertTrue(LocalizationEngine.isRtl("ur"))
        assertTrue(LocalizationEngine.isRtl("fa"))
        assertFalse(LocalizationEngine.isRtl("en"))
        assertFalse(LocalizationEngine.isRtl("bn"))
        assertEquals("বাংলা", Strings.pick("bn-BD", "English", "বাংলা"))
        assertEquals("English", Strings.pick("en-US", "English", "বাংলা"))
        assertEquals("English", Strings.pick("fr", "English", "বাংলা"))
    }

    @Test
    fun localeFormattingProducesNonBlankOutputAcrossAll15Languages() {
        val sampleMillis = 1_760_000_000_000L
        for (spec in GlobalLanguageCatalog.ALL_LANGUAGES) {
            val numberText = LocalizationEngine.formatNumber(1234, spec.code)
            val timeText = LocalizationEngine.formatTime(5, 30, spec.code)
            val dateText = LocalizationEngine.formatDate(sampleMillis, spec.code)
            assertTrue("number blank for ${spec.code}", numberText.isNotBlank())
            assertTrue("time blank for ${spec.code}", timeText.isNotBlank())
            assertTrue("date blank for ${spec.code}", dateText.isNotBlank())
        }
        assertTrue(LocalizationEngine.formatNumber(42, "bn").contains("৪২"))
        assertTrue(LocalizationEngine.formatNumber(42, "ar").contains("٤٢"))
        assertTrue(LocalizationEngine.formatNumber(42, "fa").contains("۴۲"))
    }
}
