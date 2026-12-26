package com.attarprohori.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SharedPlatformMatrixTest {

    @Test
    fun phonesIncludeAlarmSoldierAndPrayerSilence() {
        listOf(TargetPlatform.ANDROID, TargetPlatform.IOS).forEach { phone ->
            val routes = AttarProhoriPlatformCatalog.modulesFor(phone).map { it.route }.toSet()
            assertTrue("alarm" in routes, "Expected alarm on $phone")
            assertTrue("soldier" in routes, "Expected soldier on $phone")
            assertTrue("prayer_silence" in routes, "Expected prayer_silence on $phone")
            assertTrue(AttarProhoriPlatformCatalog.isModuleAllowed("alarm", phone))
            assertTrue(AttarProhoriPlatformCatalog.isModuleAllowed("soldier", phone))
            assertTrue(AttarProhoriPlatformCatalog.isModuleAllowed("prayer_silence", phone))
        }
    }

    @Test
    fun desktopsStrictlyExcludeAlarmSoldierAndPrayerSilence() {
        listOf(TargetPlatform.WINDOWS, TargetPlatform.MACOS, TargetPlatform.LINUX).forEach { desktop ->
            val routes = AttarProhoriPlatformCatalog.modulesFor(desktop).map { it.route }.toSet()
            assertFalse("alarm" in routes, "alarm must not appear on $desktop")
            assertFalse("soldier" in routes, "soldier must not appear on $desktop")
            assertFalse("prayer_silence" in routes, "prayer_silence must not appear on $desktop")
            assertFalse(AttarProhoriPlatformCatalog.isModuleAllowed("alarm", desktop))
            assertFalse(AttarProhoriPlatformCatalog.isModuleAllowed("soldier", desktop))
            assertFalse(AttarProhoriPlatformCatalog.isModuleAllowed("prayer_silence", desktop))
            // Core cross-platform features stay available on every desktop OS
            assertTrue("focus_mode" in routes)
            assertTrue("study_lock" in routes)
            assertTrue("protection" in routes)
        }
    }

    @Test
    fun catalogCountsMatch21PhoneAnd18DesktopModules() {
        assertEquals(21, AttarProhoriPlatformCatalog.modulesFor(TargetPlatform.ANDROID).size)
        assertEquals(21, AttarProhoriPlatformCatalog.modulesFor(TargetPlatform.IOS).size)
        assertEquals(18, AttarProhoriPlatformCatalog.modulesFor(TargetPlatform.WINDOWS).size)
        assertEquals(18, AttarProhoriPlatformCatalog.modulesFor(TargetPlatform.MACOS).size)
        assertEquals(18, AttarProhoriPlatformCatalog.modulesFor(TargetPlatform.LINUX).size)
    }

    @Test
    fun sharedFocusPolicyDetectsClockJumpAntiCheat() {
        val clean = SharedFocusPolicy.validateSessionDuration(
            wallClockDeltaMs = 1_500_000L,
            monotonicDeltaMs = 1_500_000L
        )
        assertFalse(clean.cheatDetected)
        assertEquals(25, clean.acceptedMinutes)

        val cheated = SharedFocusPolicy.validateSessionDuration(
            wallClockDeltaMs = 7_200_000L,
            monotonicDeltaMs = 600_000L
        )
        assertTrue(cheated.cheatDetected)
        assertEquals(10, cheated.acceptedMinutes)
    }

    @Test
    fun sharedVisualShieldScannerFiltersQueriesAndEnforcesSafeSearch() {
        assertNotNull(SharedVisualShieldScanner.scanQuery("blackout challenge video"))
        assertNotNull(SharedVisualShieldScanner.scanQuery("free porn site"))
        assertNull(SharedVisualShieldScanner.scanQuery("calculus study lecture"))
        val upgraded = SharedVisualShieldScanner.enforceSafeSearchUrl("http://google.com/search?q=science")
        assertTrue(upgraded.startsWith("https://"))
        assertTrue(upgraded.contains("safe=active"))
        val script = SharedVisualShieldScanner.buildSafeBrowserBlurScript(
            blurImages = true,
            blurVideos = true,
            hideShortFeeds = true,
            blurPx = 18,
            allowTapToReveal = false
        )
        assertTrue(script.contains("blur(18px)"))
        assertTrue(script.contains("/shorts/"))

        val mosaicScript = SharedVisualShieldScanner.buildSafeBrowserBlurScript(
            blurImages = true,
            blurVideos = true,
            hideShortFeeds = false,
            blurPx = 16,
            allowTapToReveal = true,
            mosaicPixelate = true
        )
        assertTrue(mosaicScript.contains("attar-mosaic-filter"))
        assertTrue(mosaicScript.contains("pixelated"))
    }

    @Test
    fun websiteCategoryCatalogHasFiveCategoriesAndExpandsDomains() {
        val ids = WebsiteCategoryCatalog.ALL_CATEGORIES.map { it.id }.toSet()
        assertEquals(setOf("social", "meta", "messaging", "search_engines", "news"), ids)
        val expanded = WebsiteCategoryCatalog.expandDomainsForCategories(setOf("meta", "messaging"))
        assertTrue("facebook.com" in expanded)
        assertTrue("instagram.com" in expanded)
        assertTrue("discord.com" in expanded)
        assertFalse("bbc.com" in expanded)
        assertTrue(WebsiteCategoryCatalog.expandDomainsForCategories(emptySet()).isEmpty())
    }

    @Test
    fun recurringBlockScheduleValidatesDurationAndOvernightWrap() {
        val deepSleep = RecurringBlockSchedule.defaultDeepSleep().copy(enabled = true)
        assertTrue(deepSleep.isOvernight)
        assertTrue(deepSleep.isValidDuration)
        assertEquals(480, deepSleep.durationMinutes)
        assertEquals("Daily", deepSleep.daysSummary)
        assertTrue(deepSleep.isActiveAt(dayOfWeekZeroSun = 1, minuteOfDay = 23 * 60))
        assertTrue(deepSleep.isActiveAt(dayOfWeekZeroSun = 2, minuteOfDay = 5 * 60 + 59))
        assertFalse(deepSleep.isActiveAt(dayOfWeekZeroSun = 2, minuteOfDay = 6 * 60))
        assertTrue(deepSleep.blocksPackage("com.instagram.android"))
        assertFalse(deepSleep.blocksPackage("com.android.dialer"))

        val tooShort = RecurringBlockSchedule(
            id = "short",
            name = "Short",
            startMinuteOfDay = 10 * 60,
            endMinuteOfDay = 10 * 60 + 10,
            daysOfWeek = setOf(1, 2, 3, 4, 5),
            appGroup = ScheduleAppGroup.GAMING,
            enabled = true
        )
        assertFalse(tooShort.isValidDuration)
        assertEquals("Weekdays", tooShort.daysSummary)
        assertEquals("10:00 AM", RecurringBlockSchedule.formatTime12h(10 * 60))
    }
}
