package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppReligion
import com.example.data.local.CountryStudyCatalog
import com.example.data.local.GuardPreferences
import com.example.data.local.GuardSettingsState
import com.example.data.local.StudyPlanTier
import com.example.engine.AdultFilterEngine
import com.example.protection.FaithContentEngine
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V2FeaturesTest {

    @Test
    fun `religion catalog has exactly five allowed faiths without judaism and gates soldier to islam only`() {
        val names = AppReligion.entries.map { it.name }
        assertEquals(
            listOf("ISLAM", "HINDUISM", "CHRISTIANITY", "BUDDHISM", "OTHER"),
            names
        )
        assertFalse(names.any { it.contains("JUDA", ignoreCase = true) })

        for (religion in AppReligion.entries) {
            val state = GuardSettingsState(religion = religion.name, soldierEnabled = true)
            if (religion == AppReligion.ISLAM) {
                assertTrue("Expected SOLDIER allowed for ISLAM", state.isSoldierAllowedForUser)
            } else {
                assertFalse("Expected SOLDIER blocked for $religion", state.isSoldierAllowedForUser)
            }
        }
    }

    @Test
    fun `study plan contracts lock for 7 30 and 365 days and block disabling or lowering target`() = runBlocking {
        val now = 1_750_000_000_000L
        val flexible = GuardSettingsState(studyPlanTier = StudyPlanTier.NONE.name, studyPlanLockedUntilMillis = 0L)
        assertFalse(flexible.isStudyPlanLocked(now))

        val days7 = GuardSettingsState(
            studyPlanTier = StudyPlanTier.DAYS_7.name,
            studyPlanLockedUntilMillis = now + 7L * 24 * 60 * 60 * 1000
        )
        assertTrue(days7.isStudyPlanLocked(now))
        assertFalse(days7.isStudyPlanLocked(now + 8L * 24 * 60 * 60 * 1000))

        assertEquals(7, StudyPlanTier.DAYS_7.durationDays)
        assertEquals(30, StudyPlanTier.MONTHLY.durationDays)
        assertEquals(365, StudyPlanTier.YEARLY.durationDays)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GuardPreferences(context)
        val locked = prefs.lockStudyPlan(
            tier = StudyPlanTier.DAYS_7,
            targetMinutes = 90,
            allDay = true,
            windowStartMinute = 18 * 60,
            windowEndMinute = 22 * 60,
            blockAllNonComm = true
        )
        assertTrue(locked)

        // Attempt to replace contract while locked must fail
        val secondLock = prefs.lockStudyPlan(
            tier = StudyPlanTier.MONTHLY,
            targetMinutes = 30,
            allDay = true,
            windowStartMinute = 18 * 60,
            windowEndMinute = 22 * 60,
            blockAllNonComm = true
        )
        assertFalse(secondLock)

        // Attempt to turn off Study Lock or reduce target below 90m must be ignored
        prefs.updateStudyLockConfig(
            enabled = false,
            targetMinutes = 20,
            allDay = true,
            windowStartMinute = 18 * 60,
            windowEndMinute = 22 * 60,
            blockAllNonComm = true
        )
        val snapshot = prefs.getSnapshot()
        assertTrue(snapshot.studyLockEnabled)
        assertEquals(90, snapshot.studyDailyTargetMinutes)
        assertEquals(StudyPlanTier.DAYS_7, snapshot.resolvedStudyPlanTier)
        assertTrue(snapshot.isStudyPlanLocked())
    }

    @Test
    fun `night curfew handles overnight wrap around and permits only communication apps`() {
        val start = 22 * 60 + 30 // 22:30
        val end = 5 * 60 + 30    // 05:30

        assertFalse(AdultFilterEngine.isWithinNightCurfewWindow(22 * 60 + 29, start, end))
        assertTrue(AdultFilterEngine.isWithinNightCurfewWindow(22 * 60 + 30, start, end))
        assertTrue(AdultFilterEngine.isWithinNightCurfewWindow(23 * 60 + 59, start, end))
        assertTrue(AdultFilterEngine.isWithinNightCurfewWindow(0, start, end))
        assertTrue(AdultFilterEngine.isWithinNightCurfewWindow(5 * 60 + 29, start, end))
        assertFalse(AdultFilterEngine.isWithinNightCurfewWindow(5 * 60 + 30, start, end))
        assertFalse(AdultFilterEngine.isWithinNightCurfewWindow(14 * 60, start, end))

        // Core communication + keyboards + own app allowed
        assertTrue(AdultFilterEngine.isNightCurfewAllowedPackage("com.android.dialer"))
        assertTrue(AdultFilterEngine.isNightCurfewAllowedPackage("com.google.android.apps.messaging"))
        assertTrue(AdultFilterEngine.isNightCurfewAllowedPackage("com.whatsapp"))
        assertTrue(AdultFilterEngine.isNightCurfewAllowedPackage("com.google.android.inputmethod.latin"))
        assertTrue(AdultFilterEngine.isNightCurfewAllowedPackage("com.example", ownPackageName = "com.example"))

        // Social, YouTube, Browsers, Photos, Camera, Games blocked under Night Curfew
        assertFalse(AdultFilterEngine.isNightCurfewAllowedPackage("com.google.android.youtube"))
        assertFalse(AdultFilterEngine.isNightCurfewAllowedPackage("com.android.chrome"))
        assertFalse(AdultFilterEngine.isNightCurfewAllowedPackage("com.instagram.android"))
        assertFalse(AdultFilterEngine.isNightCurfewAllowedPackage("com.google.android.apps.photos"))
        assertFalse(AdultFilterEngine.isNightCurfewAllowedPackage("com.android.camera"))
        assertFalse(AdultFilterEngine.isNightCurfewAllowedPackage("com.supercell.clashofclans"))
    }

    @Test
    fun `youtube study mode blocks shorts and unapproved channels while allowing search and study channels`() {
        val allowed = setOf("khan academy", "10 minute school")

        // 1. Shorts player blocked immediately
        val shortsVerdict = AdultFilterEngine.evaluateYouTubeNodes(
            viewIds = listOf("com.google.android.youtube:id/reel_recycler"),
            texts = listOf("Trending Shorts"),
            isSearchInputActive = false,
            blockShorts = true,
            allowedChannels = allowed
        )
        assertTrue(shortsVerdict.isBlocked)

        // 2. Search bar typing allowed even without channel visible yet
        val searchVerdict = AdultFilterEngine.evaluateYouTubeNodes(
            viewIds = listOf("com.google.android.youtube:id/search_edit_text"),
            texts = listOf("calculus integration"),
            isSearchInputActive = true,
            blockShorts = true,
            allowedChannels = allowed
        )
        assertFalse(searchVerdict.isBlocked)

        // 3. Watch screen for whitelisted channel allowed
        val approvedWatch = AdultFilterEngine.evaluateYouTubeNodes(
            viewIds = listOf(
                "com.google.android.youtube:id/watch_while_time_bar_view",
                "com.google.android.youtube:id/channel_name"
            ),
            texts = listOf("Derivatives Part 1", "Khan Academy"),
            isSearchInputActive = false,
            blockShorts = true,
            allowedChannels = allowed
        )
        assertFalse(approvedWatch.isBlocked)

        // 4. Watch screen for entertainment channel blocked
        val unapprovedWatch = AdultFilterEngine.evaluateYouTubeNodes(
            viewIds = listOf(
                "com.google.android.youtube:id/watch_while_time_bar_view",
                "com.google.android.youtube:id/channel_name"
            ),
            texts = listOf("24 Hours Gaming Challenge", "RandomVloggerGaming"),
            isSearchInputActive = false,
            blockShorts = true,
            allowedChannels = allowed
        )
        assertTrue(unapprovedWatch.isBlocked)
    }

    @Test
    fun `faith content engine provides english scripture passages per faith`() {
        for (religion in AppReligion.entries) {
            val passages = FaithContentEngine.passagesFor(religion)
            assertTrue("Expected non-empty passages for $religion", passages.isNotEmpty())
            assertTrue(passages.all { it.englishText.isNotBlank() && it.reference.isNotBlank() })
        }
    }

    @Test
    fun `all countries catalog supports global iso search and open reading group suggestions`() {
        val all = CountryStudyCatalog.allWorldCountries
        assertTrue("Expected full ISO country catalog (> 200 entries)", all.size > 200)

        val japan = CountryStudyCatalog.searchCountries("Japan")
        assertTrue(japan.any { it.countryCode == "JP" && it.countryName.contains("Japan", ignoreCase = true) })

        val bd = CountryStudyCatalog.searchCountries("BD")
        assertTrue(bd.any { it.countryCode == "BD" })

        val suggested = CountryStudyCatalog.suggestedOpenGroupsFor("JP", "High School")
        assertTrue(suggested.isNotEmpty())
        assertTrue(suggested.first().name.contains("Japan", ignoreCase = true))
    }

    @Test
    fun `reels blocker blocks short video feeds while allowing normal posts and study videos`() = runBlocking {
        // IG Reels blocked
        val igReels = AdultFilterEngine.evaluateReelsNodes(
            packageName = "com.instagram.android",
            viewIds = listOf("com.instagram.android:id/clips_viewer_view_pager"),
            texts = listOf("Watch Reels")
        )
        assertTrue(igReels.isBlocked)
        assertEquals("Instagram Reels", igReels.platformName)

        // IG regular DM/feed allowed
        val igRegular = AdultFilterEngine.evaluateReelsNodes(
            packageName = "com.instagram.android",
            viewIds = listOf("com.instagram.android:id/row_feed_photo_profile_name"),
            texts = listOf("Direct Messages")
        )
        assertFalse(igRegular.isBlocked)

        // FB Reels blocked
        val fbReels = AdultFilterEngine.evaluateReelsNodes(
            packageName = "com.facebook.katana",
            viewIds = listOf("com.facebook.katana:id/fb_reels_viewer_root"),
            texts = listOf("Reels")
        )
        assertTrue(fbReels.isBlocked)

        // YT Shorts blocked vs normal YT watch allowed
        val ytShorts = AdultFilterEngine.evaluateReelsNodes(
            packageName = "com.google.android.youtube",
            viewIds = listOf("com.google.android.youtube:id/reel_recycler"),
            texts = listOf("Shorts")
        )
        assertTrue(ytShorts.isBlocked)

        val ytNormal = AdultFilterEngine.evaluateReelsNodes(
            packageName = "com.google.android.youtube",
            viewIds = listOf("com.google.android.youtube:id/watch_while_time_bar_view"),
            texts = listOf("Physics Lecture 1")
        )
        assertFalse(ytNormal.isBlocked)

        // TikTok blocked
        val tiktok = AdultFilterEngine.evaluateReelsNodes(
            packageName = "com.zhiliaoapp.musically",
            viewIds = emptyList(),
            texts = listOf("For You")
        )
        assertTrue(tiktok.isBlocked)

        // Verify preference persistence
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GuardPreferences(context)
        prefs.setReelsBlockEnabled(true)
        assertTrue(prefs.getSnapshot().reelsBlockEnabled)
        prefs.setReelsBlockEnabled(false)
        assertFalse(prefs.getSnapshot().reelsBlockEnabled)
    }
}

