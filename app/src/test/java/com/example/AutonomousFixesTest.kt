package com.example

import android.app.usage.UsageEvents
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.alarm.AlarmScheduler
import com.example.alarm.WakeUpQrEngine
import com.example.alarm.WakeUpSessionGuard
import com.example.data.local.AppReligion
import com.example.data.local.BlockedAppEntity
import com.example.data.local.GuardPreferences
import com.example.data.local.GuardRepository
import com.example.data.local.GuardSettingsState
import com.example.data.local.HikmatixDatabase
import com.example.data.local.MathAlarmEntity
import com.example.engine.AdultFilterEngine
import com.example.protection.GuardPermissionsStatus
import com.example.protection.UsageStatsHelper
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProtectionScreen
import com.example.ui.theme.HikmatixGuardTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AutonomousFixesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `wake up session guard blocks stale restarts during cooldown and clears cleanly on new trigger`() {
        WakeUpSessionGuard.clearDismissalForNewTrigger()
        assertFalse(WakeUpSessionGuard.isRecentlyDismissed(alarmId = 7, nowElapsedMs = 10_000L))

        WakeUpSessionGuard.markVerifiedDismissed(alarmId = 7, nowElapsedMs = 10_000L)
        assertTrue(WakeUpSessionGuard.isRecentlyDismissed(alarmId = 7, nowElapsedMs = 15_000L))
        assertTrue(WakeUpSessionGuard.isRecentlyDismissed(alarmId = null, nowElapsedMs = 20_000L))
        assertFalse(WakeUpSessionGuard.isRecentlyDismissed(alarmId = 8, nowElapsedMs = 15_000L))
        assertFalse(
            WakeUpSessionGuard.isRecentlyDismissed(
                alarmId = 7,
                nowElapsedMs = 10_000L + WakeUpSessionGuard.DISMISS_COOLDOWN_MS + 1L
            )
        )

        WakeUpSessionGuard.clearDismissalForNewTrigger()
        assertFalse(WakeUpSessionGuard.isRecentlyDismissed(alarmId = 7, nowElapsedMs = 15_000L))
    }

    @Test
    fun `alarm scheduler minDelayMillis prevents rescheduling inside the same trigger minute`() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.JUNE)
            set(Calendar.DAY_OF_MONTH, 15)
            set(Calendar.HOUR_OF_DAY, 6)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val alarm = MathAlarmEntity(id = 1, hour = 6, minute = 30, repeatDaysMask = 127)
        // Trigger fired at 06:29:50 (10s early jitter); without minDelay it would schedule 06:30:00 (10s later!)
        val jitterNow = cal.timeInMillis - 10_000L
        val withoutFloor = AlarmScheduler.computeNextTriggerMillis(alarm, nowMillis = jitterNow, minDelayMillis = 0L)
        assertEquals(cal.timeInMillis, withoutFloor)

        val withFloor = AlarmScheduler.computeNextTriggerMillis(alarm, nowMillis = jitterNow, minDelayMillis = 65_000L)
        assertTrue("Expected next day trigger > 23 hours later, was ${withFloor - jitterNow}", withFloor - jitterNow > 23L * 3_600_000L)
    }

    @Test
    fun `wake up qr engine decodes rotated monochrome yuv frames`() {
        val size = 180
        val bmp = WakeUpQrEngine.generateQrBitmap(
            payload = WakeUpQrEngine.UNIVERSAL_QR_PAYLOAD,
            sizePx = size
        )
        // Rotate bitmap pixels 90 deg clockwise into Y plane buffer so decodeYuvFrame exercises rotateCounterClockwise fallback
        val yBytes = ByteArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val pixel = bmp.getPixel(x, y)
                val lum = if ((pixel and 0xFF) < 128) 16 else 235
                val rx = size - 1 - y
                val ry = x
                yBytes[ry * size + rx] = lum.toByte()
            }
        }
        val decoded = WakeUpQrEngine.decodeYuvFrame(yBytes, size, size)
        assertNotNull("Expected ZXing YUV decoder to decode rotated QR frame", decoded)
        assertEquals(WakeUpQrEngine.UNIVERSAL_QR_PAYLOAD, decoded)
    }

    @Test
    fun `all adult websites toggle disables builtin adult matching while preserving custom domains and keywords`() {
        // Built-in adult domains/keywords active when includeBuiltinAdult = true
        assertTrue(AdultFilterEngine.isPornDomain("m.pornhub.com", includeBuiltinAdult = true))
        assertTrue(AdultFilterEngine.isPornDomainFast("xvideos.com", normalizedCustomDomains = emptySet(), includeBuiltinAdult = true))
        val builtinEval = AdultFilterEngine.evaluate(
            rawText = "pornhub.com",
            customDomains = emptyList(),
            customKeywords = emptyList(),
            includeBuiltinAdult = true
        )
        assertTrue(builtinEval.isBlocked)

        // When All Adult Websites toggle is OFF, built-in adult match stops, but custom rules stay enforced
        assertFalse(AdultFilterEngine.isPornDomain("m.pornhub.com", includeBuiltinAdult = false))
        assertFalse(AdultFilterEngine.isPornDomainFast("xvideos.com", normalizedCustomDomains = emptySet(), includeBuiltinAdult = false))
        assertTrue(AdultFilterEngine.isPornDomainFast("sub.blocked.org", normalizedCustomDomains = setOf("blocked.org"), includeBuiltinAdult = false))

        val evalBuiltinOffClean = AdultFilterEngine.evaluate(
            rawText = "pornhub.com",
            customDomains = listOf("blocked.org"),
            customKeywords = listOf("spoiler"),
            includeBuiltinAdult = false
        )
        assertFalse(evalBuiltinOffClean.isBlocked)

        val evalBuiltinOffCustom = AdultFilterEngine.evaluate(
            rawText = "https://sub.blocked.org/feed",
            customDomains = listOf("blocked.org"),
            customKeywords = listOf("spoiler"),
            includeBuiltinAdult = false
        )
        assertTrue(evalBuiltinOffCustom.isBlocked)
        assertEquals(AdultFilterEngine.MatchCategory.CUSTOM_DOMAIN, evalBuiltinOffCustom.category)
    }

    @Test
    fun `block all adult websites preference persists and locks under strict mode`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GuardPreferences(context)
        prefs.resetLockStateForTesting()
        try {
            assertTrue(prefs.getSnapshot().blockAllAdultWebsites)
            prefs.setBlockAllAdultWebsites(false)
            assertFalse(prefs.getSnapshot().blockAllAdultWebsites)

            prefs.activateStrictMode(
                days = 7,
                blockUninstall = true,
                blockSplitScreen = true,
                blockFloatingWindow = true,
                lockPrivateDns = true
            )
            assertTrue(prefs.getSnapshot().blockAllAdultWebsites)
            assertTrue(prefs.getSnapshot().isStrictModeActive())

            // Cannot be turned off once Strict Mode is active
            prefs.setBlockAllAdultWebsites(false)
            assertTrue(prefs.getSnapshot().blockAllAdultWebsites)
        } finally {
            prefs.resetLockStateForTesting()
        }
    }

    @Test
    @Suppress("DEPRECATION")
    fun `usage stats aggregator closes previous foreground app on switch and bounds unclosed tail`() {
        val start = 1_750_000_000_000L
        val minute = 60_000L
        val end = start + 120 * minute // 2h window
        val events = sequenceOf(
            // Chrome opens at t+0 (no pause event before YouTube!)
            UsageStatsHelper.RawUsageEvent("com.android.chrome", UsageEvents.Event.ACTIVITY_RESUMED, start),
            // YouTube opens at t+10m -> must implicitly close Chrome at 10m
            UsageStatsHelper.RawUsageEvent("com.google.android.youtube", UsageEvents.Event.ACTIVITY_RESUMED, start + 10 * minute),
            // YouTube pauses at t+35m -> 25m
            UsageStatsHelper.RawUsageEvent("com.google.android.youtube", UsageEvents.Event.ACTIVITY_PAUSED, start + 35 * minute),
            // Own app resumes at t+40m and Instagram resumes at t+45m without explicit stop -> capped at 15m tail
            UsageStatsHelper.RawUsageEvent("com.example", UsageEvents.Event.ACTIVITY_RESUMED, start + 40 * minute),
            UsageStatsHelper.RawUsageEvent("com.instagram.android", UsageEvents.Event.ACTIVITY_RESUMED, start + 45 * minute)
        )

        val acc = UsageStatsHelper.aggregateWindowUsageEvents(
            events = events,
            ownPackageName = "com.example",
            start = start,
            end = end
        )
        assertEquals(10 * minute, acc.durationsMs["com.android.chrome"])
        assertEquals(25 * minute, acc.durationsMs["com.google.android.youtube"])
        // Unclosed tail capped to 15 minutes instead of remaining 75 minutes
        assertEquals(15 * minute, acc.durationsMs["com.instagram.android"])
        assertFalse(acc.durationsMs.containsKey("com.example"))

        // Querying only Chrome must still stop counting when YouTube opened at t+10m
        val chromeOnly = UsageStatsHelper.aggregateWindowUsageEvents(
            events = events,
            ownPackageName = "com.example",
            start = start,
            end = end,
            onlyPackage = "com.android.chrome"
        )
        assertEquals(10 * minute, chromeOnly.durationsMs["com.android.chrome"])

        // Weekly aggregator produces same bounded non-overlapping totals
        val dayStarts = longArrayOf(start - 86_400_000L, start)
        val weekly = UsageStatsHelper.aggregateWeeklyUsageEvents(
            events = events,
            ownPackageName = "com.example",
            dayStarts = dayStarts,
            now = end
        )
        assertEquals(0L, weekly[0])
        assertEquals((10 + 25 + 15) * minute, weekly[1])
    }

    @Test
    fun `startFocusSession clears stale focus blocks while preserving permanent rules`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, HikmatixDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = GuardRepository(db, GuardPreferences(context))
            // Seed an always-blocked rule + a previous focus-blocked rule
            repo.upsertBlockedApp(
                BlockedAppEntity(
                    packageName = "com.zhiliaoapp.musically",
                    appName = "TikTok",
                    isAlwaysBlocked = true,
                    focusBlockActive = true
                )
            )
            repo.upsertBlockedApp(
                BlockedAppEntity(
                    packageName = "com.instagram.android",
                    appName = "Instagram",
                    isAlwaysBlocked = false,
                    focusBlockActive = true
                )
            )

            // Start a fresh focus session targeting only YouTube
            repo.startFocusSession(
                durationMinutes = 30,
                label = "Physics Exam",
                selectedPackages = listOf("com.google.android.youtube" to "YouTube")
            )

            val allRules = repo.getAllBlockedRules().associateBy { it.packageName }
            // Stale focus-only Instagram row must be pruned
            assertFalse(allRules.containsKey("com.instagram.android"))
            // Permanent TikTok rule kept, with focusBlockActive cleared
            val tiktok = allRules.getValue("com.zhiliaoapp.musically")
            assertTrue(tiktok.isAlwaysBlocked)
            assertFalse(tiktok.focusBlockActive)
            // New target YouTube has focusBlockActive = true
            assertTrue(allRules.getValue("com.google.android.youtube").focusBlockActive)
        } finally {
            db.close()
        }
    }

    @Test
    fun `recordStudyProgress logs full session duration without inflating daily study seconds`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GuardPreferences(context)
        val before = prefs.getSnapshot()

        prefs.recordStudyProgress(
            durationSeconds = 0,
            subject = "Organic Chemistry",
            source = "HSC Study Group",
            appendLog = true,
            logDurationSeconds = 120
        )

        val after = prefs.getSnapshot()
        assertEquals(before.todayStudySeconds, after.todayStudySeconds)
        assertEquals(before.totalStudySecondsAllTime, after.totalStudySecondsAllTime)
        assertTrue(after.studyLogs.isNotEmpty())
        assertEquals(120, after.studyLogs.first().durationSeconds)
        assertEquals("Organic Chemistry", after.studyLogs.first().subject)
    }

    @Test
    fun `protection hub embeds all adult websites and app block while home screen removes standalone app block card`() {
        composeRule.setContent {
            HikmatixGuardTheme {
                ProtectionScreen(
                    settings = GuardSettingsState(blockAllAdultWebsites = true, protectionEnabled = true),
                    ayahs = emptyList(),
                    activeFiveHourLocks = emptyList(),
                    recentEvents = emptyList(),
                    customFilterRules = emptyList(),
                    permissions = GuardPermissionsStatus(
                        accessibilityEnabled = true,
                        usageStatsGranted = true,
                        overlayGranted = true,
                        deviceAdminEnabled = true,
                        exactAlarmGranted = true
                    ),
                    onToggleProtection = {},
                    onToggleVisualDetection = {},
                    onToggleBlur = {},
                    onToggleAntiTamper = {},
                    onToggleCustomFiveHourLock = {},
                    onAddCustomFilterRule = { _, _ -> },
                    onToggleCustomFilterRule = { _, _ -> },
                    onDeleteCustomFilterRule = {},
                    onRefreshPermissions = {},
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithTag("protection_hub_all_adult_websites_switch").assertIsDisplayed()
        composeRule.onNodeWithText("All Adult Websites").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("protection_hub_app_block"))
        composeRule.onNodeWithTag("protection_hub_app_block").assertIsDisplayed()
    }

    @Test
    fun `home screen displays v4 modules and removes motivation and top right protection badge`() {
        composeRule.setContent {
            HikmatixGuardTheme {
                HomeScreen(
                    settings = GuardSettingsState(
                        isPremium = true,
                        onboardingCompleted = true,
                        religion = AppReligion.ISLAM.name
                    ),
                    alarms = emptyList(),
                    activeFiveHourLocks = emptyList(),
                    blockedApps = emptyList(),
                    protectionEvents = emptyList(),
                    userDisplayName = "Student",
                    userEmail = "student@example.com",
                    isAdmin = false,
                    isProOrAdmin = true,
                    onOpenAlarm = {},
                    onOpenProtection = {},
                    onOpenAppBlock = {},
                    onOpenFocusMode = {},
                    onOpenPrayerSilence = {},
                    onOpenStudyLock = {},
                    onOpenSoldier = {},
                    onOpenNightCurfew = {},
                    onOpenYouTubeStudy = {},
                    onOpenUsageReport = {},
                    onOpenSchedule = {},
                    onOpenSettings = {},
                    onOpenAdminPanel = {},
                    onSignOut = {},
                    onOpenUpgradePro = {},
                    onDismissNotice = {}
                )
            }
        }
        composeRule.onNodeWithTag("module_card_protection").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("module_card_focus_mode").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("module_card_prayer_silence").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("module_card_app_block").performScrollTo().assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("module_card_motivation").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("home_protection_badge").fetchSemanticsNodes().isEmpty())
    }
}
