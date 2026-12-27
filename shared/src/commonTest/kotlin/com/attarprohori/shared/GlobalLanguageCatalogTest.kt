package com.attarprohori.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GlobalLanguageCatalogTest {

    @Test
    fun catalogHasExactly15UniqueLanguagesWith8Phase1And7Phase2() {
        val all = GlobalLanguageCatalog.ALL_LANGUAGES
        assertEquals(15, all.size)
        assertEquals(15, all.map { it.code }.toSet().size)
        assertEquals(8, GlobalLanguageCatalog.phase1Languages().size)
        assertEquals(7, GlobalLanguageCatalog.phase2Languages().size)

        val expectedCodes = setOf(
            "en", "ar", "bn", "ur", "id", "ms", "tr", "fr",
            "fa", "hi", "ru", "de", "es", "sw", "ha"
        )
        assertEquals(expectedCodes, all.map { it.code }.toSet())
    }

    @Test
    fun rtlFlagsMatchExactlyArabicUrduAndPersian() {
        assertEquals(setOf("ar", "ur", "fa"), GlobalLanguageCatalog.RTL_CODES)
        assertTrue(GlobalLanguageCatalog.isRtl("ar"))
        assertTrue(GlobalLanguageCatalog.isRtl("ur-PK"))
        assertTrue(GlobalLanguageCatalog.isRtl("FA_IR"))
        assertFalse(GlobalLanguageCatalog.isRtl("en"))
        assertFalse(GlobalLanguageCatalog.isRtl("bn"))
        assertFalse(GlobalLanguageCatalog.isRtl("hi"))
        assertFalse(GlobalLanguageCatalog.isRtl("ha"))
    }

    @Test
    fun normalizeAndFallbackHandleUnknownOrRegionalCodes() {
        assertEquals("en", GlobalLanguageCatalog.normalizeCode(null))
        assertEquals("en", GlobalLanguageCatalog.normalizeCode(""))
        assertEquals("en", GlobalLanguageCatalog.normalizeCode("xx-ZZ"))
        assertEquals("bn", GlobalLanguageCatalog.normalizeCode("bn-BD"))
        assertEquals("fr", GlobalLanguageCatalog.normalizeCode("FR_CA"))
        assertEquals("en", GlobalLanguageCatalog.resolveLanguage("invalid").code)
    }

    @Test
    fun digitLocalizationConvertsIndicBengaliArabicAndPersianNumerals() {
        assertEquals("১২৩৪৫", GlobalLanguageCatalog.localizeDigits("12345", "bn"))
        assertEquals("١٢٣", GlobalLanguageCatalog.localizeDigits("123", "ar"))
        assertEquals("۴۵۶", GlobalLanguageCatalog.localizeDigits("456", "fa"))
        assertEquals("789", GlobalLanguageCatalog.localizeDigits("789", "en"))
        assertEquals("789", GlobalLanguageCatalog.localizeDigits("789", "de"))
    }

    @Test
    fun searchMatchesNativeNameEnglishNameCodeAndRegion() {
        assertTrue(GlobalLanguageCatalog.search("bangladesh").any { it.code == "bn" })
        assertTrue(GlobalLanguageCatalog.search("한국").isEmpty())
        assertTrue(GlobalLanguageCatalog.search("nigeria").any { it.code == "ha" })
        assertTrue(GlobalLanguageCatalog.search("العربية").any { it.code == "ar" })
        assertTrue(GlobalLanguageCatalog.search("tr").any { it.code == "tr" })
        assertEquals(15, GlobalLanguageCatalog.search("   ").size)
    }
}
