package com.example

import com.example.audio.SoundscapeEngine
import com.example.audio.SoundscapePreset
import com.example.data.local.AppUsageLogEntity
import com.example.data.local.BatchedNotificationEntity
import com.example.data.local.GuardSettingsState
import com.example.data.local.MathPracticeRecordEntity
import com.example.data.local.ProtectionEventEntity
import com.example.data.local.StudyLogEntry
import com.example.engine.AdultFilterEngine
import com.example.engine.FeatureLockKeys
import com.example.engine.StrictLockPolicyEngine
import com.example.engine.YouTubeChannelSearchService
import com.example.reports.ProductivityAnalyticsEngine
import com.example.soldier.PrayerMadhab
import com.example.soldier.PrayerSilenceScheduler
import com.example.soldier.PrayerTimeEngine
import com.example.soldier.PrayerWaqt
import com.example.soldier.SilenceTransitionType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class V40EngineUnitTest {

    @Test
    fun strictLockPolicyClampsDaysAndPreventsEarlyModification() {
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
    }

    @Test
    fun adultFilterAllowlistModePermitsAllowedHostsAndBlocksOthers() {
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
    fun reelsBlockerRespectsIndependentPerPlatformToggles() {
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
    fun prayerSilenceSchedulerResolvesWaqtOffsetsAndTransitions() {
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
        assertTrue(dhuhr.waqtStartMillis > 0L)
        assertTrue(dhuhr.waqtEndMillis > dhuhr.waqtStartMillis)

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

        assertNull(
            PrayerSilenceScheduler.computeNextTransition(
                nowMillis = dhuhr.silenceStartMillis,
                schedule = schedule,
                settings = settings.copy(prayerSilenceEnabled = false)
            )
        )
    }

    @Test
    fun youtubeSearchServiceFiltersCatalogAndParsesRendererHtml() {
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
    fun soundscapeEngineGeneratesNonZeroSamplesForSacredSerenity() {
        val samples = SoundscapeEngine.generateSamples(SoundscapePreset.SACRED_SERENITY, count = 512, volume = 0.7f)
        assertEquals(512, samples.size)
        assertTrue(samples.any { it.toInt() != 0 })
    }

    @Test
    fun calmReflectionShieldUsesTwentySecondWaitAndExplicitShieldMode() {
        assertEquals(20, com.example.protection.GuardOverlayManager.MANDATORY_WAIT_SECONDS)
        assertEquals("explicit_shield", com.example.protection.GuardLockActivity.MODE_EXPLICIT_SHIELD)
    }

    @Test
    fun thirtyDayProductivityEngineAggregatesDailyStudyMathShieldsAndFocusStreaks() {
        val now = 1_765_000_000_000L
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayKey = fmt.format(Date(now))
        val yesterdayKey = fmt.format(Date(now - 86_400_000L))
        val tenDaysAgoMs = now - 10L * 86_400_000L
        val tenDaysAgoKey = fmt.format(Date(tenDaysAgoMs))

        val settings = GuardSettingsState(
            cleanStreakDays = 4,
            studyDailyTargetMinutes = 60,
            todayStudyDateKey = todayKey,
            todayStudySeconds = 3600,
            studyLogs = listOf(
                StudyLogEntry(1L, yesterdayKey, now - 86_400_000L, 1800, "Physics", "StudyLock"),
                StudyLogEntry(2L, tenDaysAgoKey, tenDaysAgoMs, 2400, "Math", "StudyLock")
            )
        )
        val events = listOf(
            ProtectionEventEntity(1, "com.android.chrome", "Chrome", "Short-Video Guard", "17:32", now),
            ProtectionEventEntity(2, "com.instagram.android", "Instagram", "Short-Video Guard", "24:30", now - 86_400_000L)
        )
        val math = listOf(
            MathPracticeRecordEntity(1, "Algebra", "MEDIUM", 5, 5, 45, false, now)
        )
        val batched = listOf(
            BatchedNotificationEntity(1, "com.whatsapp", "WhatsApp", "Msg", "Hi", "Social", now)
        )
        val usage = listOf(
            AppUsageLogEntity(1, todayKey, "com.google.android.youtube", "YouTube", 25, 4),
            AppUsageLogEntity(2, yesterdayKey, "com.google.android.youtube", "YouTube", 40, 6)
        )

        val summary = ProductivityAnalyticsEngine.buildThirtyDayDashboard(
            settings = settings,
            events = events,
            mathRecords = math,
            batchedNotifications = batched,
            usageLogs = usage,
            nowMillis = now
        )

        assertEquals(30, summary.days.size)
        assertEquals(todayKey, summary.days.last().dateKey)
        assertEquals(60, summary.days.last().studyMinutes)
        assertEquals(5, summary.days.last().mathSolvedCount)
        assertEquals(1, summary.days.last().blocksPrevented)
        assertEquals(25, summary.days.last().screenTimeMinutes)
        assertTrue(summary.days.last().focusStreakActive)
        assertTrue(summary.days.last().productivityScore >= 90)
        assertEquals(5, summary.activeFocusDaysCount)
        assertEquals(4, summary.currentStreakDays)
        assertEquals(130, summary.totalStudyMinutes30d)
        assertEquals(2, summary.totalBlocksPrevented30d)
        assertEquals(5, summary.totalMathSolved30d)
    }

    @Test
    fun strictModeEnforcesAllShieldEffectiveFlagsAndUnlocksAfterExpiry() {
        val futureUnlock = System.currentTimeMillis() + 7L * 86_400_000L
        val strictWithoutUninstallOpt = GuardSettingsState(
            protectionEnabled = false,
            blockAllAdultWebsites = false,
            visualDetectionEnabled = false,
            adultBlurEnabled = false,
            antiTamperEnabled = false,
            strictBlockUninstall = false,
            strictModeUnlockAtMillis = futureUnlock
        )
        assertTrue(strictWithoutUninstallOpt.isStrictModeActive())
        assertTrue(strictWithoutUninstallOpt.effectiveProtectionEnabled)
        assertTrue(strictWithoutUninstallOpt.effectiveBlockAllAdultWebsites)
        assertTrue(strictWithoutUninstallOpt.effectiveVisualDetectionEnabled)
        assertTrue(strictWithoutUninstallOpt.effectiveAdultBlurEnabled)
        assertFalse(strictWithoutUninstallOpt.effectiveAntiTamperEnabled)

        val strictWithUninstallOpt = strictWithoutUninstallOpt.copy(
            strictBlockUninstall = true
        )
        assertTrue(strictWithUninstallOpt.isStrictUninstallLocked())
        assertTrue(strictWithUninstallOpt.effectiveAntiTamperEnabled)

        val expiredStrict = strictWithUninstallOpt.copy(
            strictModeUnlockAtMillis = System.currentTimeMillis() - 60_000L
        )
        assertFalse(expiredStrict.isStrictModeActive())
        assertFalse(expiredStrict.isStrictUninstallLocked())
        assertFalse(expiredStrict.effectiveProtectionEnabled)
        assertFalse(expiredStrict.effectiveBlockAllAdultWebsites)
        assertFalse(expiredStrict.effectiveVisualDetectionEnabled)
        assertFalse(expiredStrict.effectiveAdultBlurEnabled)
        assertFalse(expiredStrict.effectiveAntiTamperEnabled)
    }
}
