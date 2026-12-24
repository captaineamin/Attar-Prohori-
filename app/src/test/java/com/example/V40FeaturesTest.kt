package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.audio.SoundscapeEngine
import com.example.audio.SoundscapePreset
import com.example.audio.SoundscapeUiState
import com.example.data.local.AppReligion
import com.example.data.local.GuardPreferences
import com.example.data.local.GuardSettingsState
import com.example.engine.AdultFilterEngine
import com.example.engine.FeatureLockKeys
import com.example.engine.StrictLockPolicyEngine
import com.example.engine.YouTubeChannelSearchService
import com.example.protection.GuardPermissionsStatus
import com.example.soldier.PrayerMadhab
import com.example.soldier.PrayerSilenceScheduler
import com.example.soldier.PrayerTimeEngine
import com.example.soldier.PrayerWaqt
import com.example.soldier.SilenceTransitionType
import com.example.ui.screens.FocusSanctuaryScreen
import com.example.ui.screens.PrayerSilenceScreen
import com.example.ui.theme.HikmatixGuardTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V40FeaturesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `strict lock policy engine clamps days, serializes maps, and blocks early unlock`() {
        val now = 1_760_000_000_000L

        val minStrict = StrictLockPolicyEngine.computeStrictModeUnlockMillis(days = 0, nowMillis = now)
        assertEquals(now + 86_400_000L, minStrict)

        val maxStrict = StrictLockPolicyEngine.computeStrictModeUnlockMillis(days = 999, nowMillis = now)
        assertEquals(now + 365L * 86_400_000L, maxStrict)

        val twoHoursUnlock = StrictLockPolicyEngine.computeUnlockAtMillis(120, nowMillis = now)
        assertTrue(StrictLockPolicyEngine.isLocked(twoHoursUnlock, now))
        assertFalse(StrictLockPolicyEngine.isLocked(twoHoursUnlock, twoHoursUnlock + 1L))
        assertEquals("2h left", StrictLockPolicyEngine.formatRemainingShort(twoHoursUnlock, now))

        val locks = mapOf(
            FeatureLockKeys.YOUTUBE_STUDY to twoHoursUnlock,
            FeatureLockKeys.NIGHT_CURFEW to now - 5_000L
        )
        assertFalse(
            StrictLockPolicyEngine.canModifyFeature(
                featureKey = FeatureLockKeys.YOUTUBE_STUDY,
                strictModeUnlockAtMillis = 0L,
                featureLocks = locks,
                nowMillis = now
            )
        )
        assertTrue(
            StrictLockPolicyEngine.canModifyFeature(
                featureKey = FeatureLockKeys.NIGHT_CURFEW,
                strictModeUnlockAtMillis = 0L,
                featureLocks = locks,
                nowMillis = now
            )
        )
        assertFalse(
            StrictLockPolicyEngine.canModifyFeature(
                featureKey = FeatureLockKeys.NIGHT_CURFEW,
                strictModeUnlockAtMillis = minStrict,
                featureLocks = locks,
                nowMillis = now
            )
        )

        val encodedLocks = StrictLockPolicyEngine.serializeFeatureLockMap(locks, now)
        val decodedLocks = StrictLockPolicyEngine.parseFeatureLockMap(encodedLocks)
        assertEquals(twoHoursUnlock, decodedLocks[FeatureLockKeys.YOUTUBE_STUDY])
        assertFalse(decodedLocks.containsKey(FeatureLockKeys.NIGHT_CURFEW))

        val offsets = mapOf(PrayerWaqt.FAJR.name to -5, PrayerWaqt.DHUHR.name to 10)
        val decodedOffsets = StrictLockPolicyEngine.parseIntMap(StrictLockPolicyEngine.serializeIntMap(offsets))
        assertEquals(-5, decodedOffsets[PrayerWaqt.FAJR.name])
        assertEquals(10, decodedOffsets[PrayerWaqt.DHUHR.name])
    }

    @Test
    fun `guard preferences strict mode and time locks prevent early disable or shortening`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GuardPreferences(context)
        prefs.resetLockStateForTesting()
        try {
            prefs.setReelsPlatformEnabled(FeatureLockKeys.REELS_INSTAGRAM, true)
            prefs.lockFeatureForDuration(FeatureLockKeys.REELS_INSTAGRAM, durationMinutes = 1440)
            assertTrue(prefs.getSnapshot().isFeatureTimeLocked(FeatureLockKeys.REELS_INSTAGRAM))

            // Trying to disable IG Reels while Time-Locked must be rejected
            prefs.setReelsPlatformEnabled(FeatureLockKeys.REELS_INSTAGRAM, false)
            assertTrue(prefs.getSnapshot().reelsBlockInstagram)

            // Activate 14-day Strict Mode
            prefs.activateStrictMode(
                days = 14,
                blockUninstall = true,
                blockSplitScreen = true,
                blockFloatingWindow = true,
                lockPrivateDns = true
            )
            val strictSnap = prefs.getSnapshot()
            assertTrue(strictSnap.isStrictModeActive())
            assertTrue(strictSnap.isStrictUninstallLocked())
            assertTrue(strictSnap.isStrictSplitScreenLocked())
            assertTrue(strictSnap.isStrictFloatingWindowLocked())
            assertTrue(strictSnap.isStrictPrivateDnsLocked())
            assertTrue(strictSnap.effectiveProtectionEnabled)

            // Strict Mode cannot be shortened from 14 days to 1 day
            val originalUnlock = strictSnap.strictModeUnlockAtMillis
            prefs.activateStrictMode(
                days = 1,
                blockUninstall = false,
                blockSplitScreen = false,
                blockFloatingWindow = false,
                lockPrivateDns = false
            )
            assertEquals(originalUnlock, prefs.getSnapshot().strictModeUnlockAtMillis)
        } finally {
            prefs.resetLockStateForTesting()
        }
    }

    @Test
    fun `adult filter allowlist mode permits allowed hosts and subdomains while blocking unlisted domains`() {
        val allowed = setOf("khanacademy.org", "wikipedia.org")

        assertFalse(AdultFilterEngine.evaluateWebsiteAllowlist("https://www.khanacademy.org/math", allowed).isBlocked)
        assertFalse(AdultFilterEngine.evaluateWebsiteAllowlist("en.wikipedia.org/wiki/Calculus", allowed).isBlocked)
        assertFalse(AdultFilterEngine.evaluateWebsiteAllowlist("chrome://settings", allowed).isBlocked)
        assertFalse(AdultFilterEngine.evaluateWebsiteAllowlist("Search or type web address", allowed).isBlocked)

        val blockedSocial = AdultFilterEngine.evaluateWebsiteAllowlist("https://www.instagram.com/explore", allowed)
        assertTrue(blockedSocial.isBlocked)
        assertEquals(AdultFilterEngine.MatchCategory.CUSTOM_DOMAIN, blockedSocial.category)

        val blockedEmptyAllowlist = AdultFilterEngine.evaluateWebsiteAllowlist("example.com", emptySet())
        assertTrue(blockedEmptyAllowlist.isBlocked)
    }

    @Test
    fun `reels blocker enforces independent per platform toggles`() {
        val ig = AdultFilterEngine.evaluateReelsNodes(
            packageName = "com.instagram.android",
            viewIds = listOf("com.instagram.android:id/clips_viewer_view_pager"),
            texts = listOf("Watch Reels"),
            blockInstagram = false,
            blockFacebook = true,
            blockYoutubeShorts = false,
            blockTikTok = true
        )
        assertFalse(ig.isBlocked)

        val fb = AdultFilterEngine.evaluateReelsNodes(
            packageName = "com.facebook.katana",
            viewIds = listOf("com.facebook.katana:id/fb_reels_viewer_root"),
            texts = listOf("Reels"),
            blockInstagram = false,
            blockFacebook = true,
            blockYoutubeShorts = false,
            blockTikTok = true
        )
        assertTrue(fb.isBlocked)
        assertEquals("Facebook Reels", fb.platformName)

        val yt = AdultFilterEngine.evaluateReelsNodes(
            packageName = "com.google.android.youtube",
            viewIds = listOf("com.google.android.youtube:id/reel_recycler"),
            texts = listOf("Shorts"),
            blockInstagram = false,
            blockFacebook = true,
            blockYoutubeShorts = false,
            blockTikTok = true
        )
        assertFalse(yt.isBlocked)
    }

    @Test
    fun `prayer silence scheduler resolves waqt offsets and computes enter and exit transitions`() {
        val schedule = PrayerTimeEngine.calculateAnnualScheduleOffline(
            year = 2026,
            city = "Dhaka",
            country = "Bangladesh",
            countryCode = "BD",
            latitude = 23.8103,
            longitude = 90.4125,
            timezoneId = "Asia/Dhaka",
            methodId = 1,
            madhab = PrayerMadhab.HANAFI
        )
        val settings = GuardSettingsState(
            prayerSilenceEnabled = true,
            prayerSilenceDurationMin = 20,
            prayerSilenceStartOffsets = mapOf(PrayerWaqt.DHUHR.name to 5),
            prayerSilenceWaqtDurations = mapOf(PrayerWaqt.DHUHR.name to 25)
        )
        val cal = Calendar.getInstance(schedule.resolveTimeZone()).apply {
            set(2026, Calendar.JUNE, 15, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val windows = PrayerSilenceScheduler.resolveWaqtSilenceWindowsForDate(cal, schedule, settings)
        assertEquals(5, windows.size)

        val dhuhr = windows.first { it.waqt == PrayerWaqt.DHUHR }
        assertEquals(5, dhuhr.startOffsetMinutes)
        assertEquals(25, dhuhr.durationMinutes)
        assertEquals(25L * 60_000L, dhuhr.silenceEndMillis - dhuhr.silenceStartMillis)

        // 10 minutes before Dhuhr silence -> next transition is ENTER_SILENT
        val before = PrayerSilenceScheduler.computeNextTransition(
            nowMillis = dhuhr.silenceStartMillis - 10 * 60_000L,
            schedule = schedule,
            settings = settings
        )
        assertNotNull(before)
        assertEquals(SilenceTransitionType.ENTER_SILENT, before!!.type)
        assertEquals(PrayerWaqt.DHUHR, before.waqt)
        assertFalse(before.isCurrentlyInSilentWindow)
        assertEquals(dhuhr.silenceStartMillis, before.triggerAtMillis)

        // 5 minutes inside Dhuhr silence -> next transition is EXIT_SILENT
        val inside = PrayerSilenceScheduler.computeNextTransition(
            nowMillis = dhuhr.silenceStartMillis + 5 * 60_000L,
            schedule = schedule,
            settings = settings
        )
        assertNotNull(inside)
        assertEquals(SilenceTransitionType.EXIT_SILENT, inside!!.type)
        assertEquals(PrayerWaqt.DHUHR, inside.waqt)
        assertTrue(inside.isCurrentlyInSilentWindow)
        assertEquals(dhuhr.silenceEndMillis, inside.triggerAtMillis)

        // Disabled globally -> null
        assertNull(
            PrayerSilenceScheduler.computeNextTransition(
                nowMillis = dhuhr.silenceStartMillis,
                schedule = schedule,
                settings = settings.copy(prayerSilenceEnabled = false)
            )
        )
    }

    @Test
    fun `youtube channel search service filters offline academic catalog and parses live renderer html`() {
        val mathMatches = YouTubeChannelSearchService.filterOfflineCatalog("calculus")
        assertTrue(mathMatches.any { it.title.contains("Professor Leonard", ignoreCase = true) })

        val bdMatches = YouTubeChannelSearchService.filterOfflineCatalog("10 minute")
        assertTrue(bdMatches.any { it.title.contains("10 Minute School", ignoreCase = true) })

        val sampleHtml = """
            {"channelRenderer":{"channelId":"UC123","title":{"simpleText":"MIT OpenCourseWare"},"navigationEndpoint":{"browseEndpoint":{"canonicalBaseUrl":"/@mitocw"}}}}
            {"channelRenderer":{"channelId":"UC456","title":{"simpleText":"Physics Wallah"},"navigationEndpoint":{"browseEndpoint":{"canonicalBaseUrl":"/@PhysicsWallah"}}}}
        """.trimIndent()
        val parsed = YouTubeChannelSearchService.parseYouTubeHtmlChannels(sampleHtml)
        assertEquals(2, parsed.size)
        assertEquals("MIT OpenCourseWare", parsed[0].title)
        assertEquals("@mitocw", parsed[0].handleOrToken)
        assertEquals("Physics Wallah", parsed[1].title)
        assertFalse(parsed[0].isOfflineFallback)
    }

    @Test
    fun `soundscape engine generates non zero audio for sacred serenity preset`() {
        val samples = SoundscapeEngine.generateSamples(SoundscapePreset.SACRED_SERENITY, count = 512, volume = 0.7f)
        assertEquals(512, samples.size)
        assertTrue(samples.any { it.toInt() != 0 })
    }

    @Test
    fun `focus sanctuary renders desk timer and toggles stay in app lock`() {
        var lockState = false
        composeRule.setContent {
            HikmatixGuardTheme {
                FocusSanctuaryScreen(
                    settings = GuardSettingsState(focusLockEnabled = false),
                    onStartFocusSession = { _, _, _, _ -> },
                    onStopFocusSession = {},
                    onSaveCustomImagePath = {},
                    onSaveCustomAudio = { _, _ -> },
                    onSaveCustomNote = {},
                    onToggleFocusLock = { lockState = it },
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithTag("focus_timer_dial").assertIsDisplayed()
        composeRule.onNodeWithTag("focus_lock_switch").performScrollTo().performClick()
        assertTrue(lockState)
    }

    @Test
    fun `main activity start route allowlist rejects admin and unknown routes`() {
        assertEquals(
            com.example.ui.Routes.FOCUS_MODE,
            MainActivity.sanitizeStartRoute(com.example.ui.Routes.FOCUS_MODE)
        )
        assertEquals(
            com.example.ui.Routes.STUDY_LOCK,
            MainActivity.sanitizeStartRoute("  ${com.example.ui.Routes.STUDY_LOCK}  ")
        )
        assertNull(MainActivity.sanitizeStartRoute(com.example.ui.Routes.ADMIN_PANEL))
        assertNull(MainActivity.sanitizeStartRoute(com.example.ui.Routes.HOME))
        assertNull(MainActivity.sanitizeStartRoute("unknown_route"))
        assertNull(MainActivity.sanitizeStartRoute(null))
        assertNull(MainActivity.sanitizeStartRoute(""))
    }

    @Test
    fun `prayer silence screen toggles master switch when notification policy is granted`() {
        var toggledState = false
        composeRule.setContent {
            HikmatixGuardTheme {
                PrayerSilenceScreen(
                    settings = GuardSettingsState(
                        religion = AppReligion.ISLAM.name,
                        prayerSilenceEnabled = false
                    ),
                    schedule = null,
                    permissions = GuardPermissionsStatus(notificationPolicyGranted = true),
                    onTogglePrayerSilence = { toggledState = it },
                    onToggleWaqtSilence = { _, _ -> },
                    onSetGlobalDuration = {},
                    onUpdateWaqtOffsets = { _, _, _ -> },
                    onSelectMadhab = {},
                    onSelectMethod = {},
                    onSelectWorldCity = {},
                    onSaveCustomCity = { _, _, _ -> },
                    onAutoDetectLocation = {},
                    onSyncFullYear = {},
                    onLockFeatureDuration = { _, _ -> },
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithTag("prayer_silence_master_switch").performScrollTo().performClick()
        assertTrue(toggledState)
    }
}
