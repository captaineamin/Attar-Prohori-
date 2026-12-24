package com.example

import android.app.Notification
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.SoundscapeEngine
import com.example.audio.SoundscapePreset
import com.example.data.local.BatchedNotificationEntity
import com.example.data.local.ExamCountdownEntity
import com.example.data.local.GuardSettingsState
import com.example.data.local.HikmatixDatabase
import com.example.data.local.MathPracticeRecordEntity
import com.example.data.local.ProtectionEventEntity
import com.example.protection.FocusNotificationFilter
import com.example.protection.GuardPermissionsStatus
import com.example.protection.PrivateDnsHelper
import com.example.reports.MilestoneEngine
import com.example.reports.WeeklyReportManager
import com.example.ui.screens.ActivationGuideScreen
import com.example.ui.screens.WeeklyReportScreen
import com.example.ui.theme.HikmatixGuardTheme
import com.example.widget.AttarFocusWidgetProvider
import kotlinx.coroutines.flow.first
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V30FeaturesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `private dns helper validates adguard family hostnames accurately`() {
        assertEquals("family.adguard-dns.com", PrivateDnsHelper.ADGUARD_FAMILY_HOSTNAME)
        assertTrue(PrivateDnsHelper.isKnownFamilyHostname("family.adguard-dns.com"))
        assertTrue(PrivateDnsHelper.isKnownFamilyHostname("  FAMILY.ADGUARD-DNS.COM "))
        assertTrue(PrivateDnsHelper.isKnownFamilyHostname("dns-family.adguard.com"))
        assertFalse(PrivateDnsHelper.isKnownFamilyHostname("one.one.one.one"))
        assertFalse(PrivateDnsHelper.isKnownFamilyHostname(""))
    }

    @Test
    fun `focus notification filter batches social and games while exempting calls sms and alarms`() {
        val now = 1_700_000_000_000L
        val activeFocusSettings = GuardSettingsState(
            focusSessionEndMillis = now + 15 * 60_000L,
            focusSessionLabel = "Deep Study"
        )
        val idleSettings = GuardSettingsState()

        // Exempt categories & packages must never be batched even during Focus Session
        assertFalse(
            FocusNotificationFilter.shouldBatchNotification(
                packageName = "com.google.android.dialer",
                category = Notification.CATEGORY_CALL,
                isOngoing = false,
                isClearable = true,
                settings = activeFocusSettings,
                nowMillis = now
            )
        )
        assertFalse(
            FocusNotificationFilter.shouldBatchNotification(
                packageName = "com.google.android.apps.messaging",
                category = Notification.CATEGORY_MESSAGE,
                isOngoing = false,
                isClearable = true,
                settings = activeFocusSettings,
                nowMillis = now
            )
        )
        assertFalse(
            FocusNotificationFilter.shouldBatchNotification(
                packageName = "com.google.android.deskclock",
                category = Notification.CATEGORY_ALARM,
                isOngoing = false,
                isClearable = true,
                settings = activeFocusSettings,
                nowMillis = now
            )
        )
        assertFalse(
            FocusNotificationFilter.shouldBatchNotification(
                packageName = "com.aistudio.hikmatixguard.hxqmpv",
                category = Notification.CATEGORY_STATUS,
                isOngoing = false,
                isClearable = true,
                settings = activeFocusSettings,
                nowMillis = now
            )
        )

        // Social, video & games are batched silently during active Focus / Study / Curfew
        assertTrue(
            FocusNotificationFilter.shouldBatchNotification(
                packageName = "com.instagram.android",
                category = Notification.CATEGORY_SOCIAL,
                isOngoing = false,
                isClearable = true,
                settings = activeFocusSettings,
                nowMillis = now
            )
        )
        assertTrue(
            FocusNotificationFilter.shouldBatchNotification(
                packageName = "com.google.android.youtube",
                category = Notification.CATEGORY_SOCIAL,
                isOngoing = false,
                isClearable = true,
                settings = activeFocusSettings,
                nowMillis = now
            )
        )
        assertEquals("VIDEO", FocusNotificationFilter.classifyCategory("com.google.android.youtube", null))
        assertEquals("GAME", FocusNotificationFilter.classifyCategory("com.tencent.ig.game", null))

        // Idle state must NOT batch notifications
        assertFalse(
            FocusNotificationFilter.shouldBatchNotification(
                packageName = "com.instagram.android",
                category = Notification.CATEGORY_SOCIAL,
                isOngoing = false,
                isClearable = true,
                settings = idleSettings,
                nowMillis = now
            )
        )
    }

    @Test
    fun `milestone engine computes 7 30 90 365 badges and weekly summary`() {
        val badgesAt35 = MilestoneEngine.computeMilestones(35)
        assertEquals(4, badgesAt35.size)
        assertTrue(badgesAt35[0].unlocked)  // 7d Iron Will
        assertTrue(badgesAt35[1].unlocked)  // 30d Emerald Guardian
        assertFalse(badgesAt35[2].unlocked) // 90d Golden Discipline
        assertFalse(badgesAt35[3].unlocked) // 365d Steadfast Master

        val now = System.currentTimeMillis()
        val summary = MilestoneEngine.buildWeeklySummary(
            settings = GuardSettingsState(cleanStreakDays = 14, todayStudySeconds = 3600),
            events = listOf(
                ProtectionEventEntity(
                    packageName = "com.android.chrome",
                    appName = "Chrome",
                    matchedTerm = "test",
                    ayahRef = "An-Nur 24:30",
                    timestampMillis = now - 60_000L
                )
            ),
            mathRecords = listOf(
                MathPracticeRecordEntity(
                    topic = "Arithmetic",
                    difficulty = "MEDIUM",
                    totalQuestions = 5,
                    correctCount = 5,
                    durationSeconds = 40,
                    timestampMillis = now - 60_000L
                )
            ),
            batchedNotifications = listOf(
                BatchedNotificationEntity(
                    packageName = "com.instagram.android",
                    appName = "Instagram",
                    title = "New Reel",
                    textPreview = "Check this out",
                    category = "SOCIAL",
                    receivedAtMillis = now - 30_000L,
                    sessionLabel = "Study Lock"
                )
            ),
            exams = listOf(
                ExamCountdownEntity(
                    title = "HSC Physics Paper 1",
                    subject = "Physics",
                    examDateMillis = now + 10 * 86_400_000L
                )
            ),
            nowMillis = now
        )

        assertEquals(14, summary.cleanStreakDays)
        assertEquals(60, summary.totalStudyMinutesThisWeek)
        assertEquals(1, summary.blocksPreventedThisWeek)
        assertEquals(1, summary.batchedAlertsHeldThisWeek)
        assertEquals(5, summary.mathQuestionsSolvedThisWeek)
        assertEquals("HSC Physics Paper 1", summary.upcomingExamTitle)
        assertTrue(summary.estimatedHoursReclaimed > 1.0f)
    }

    @Test
    fun `weekly report manager exports valid pdf and png files via cache dir`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val summary = MilestoneEngine.buildWeeklySummary(
            settings = GuardSettingsState(cleanStreakDays = 7, todayStudySeconds = 1800),
            events = emptyList(),
            mathRecords = emptyList(),
            batchedNotifications = emptyList(),
            exams = emptyList()
        )
        val pdfFile = WeeklyReportManager.exportReportPdf(context, summary)
        val pngFile = WeeklyReportManager.exportReportPng(context, summary)
        assertTrue(pdfFile.exists() && pdfFile.length() > 100)
        assertTrue(pngFile.exists() && pngFile.length() > 100)
    }

    @Test
    fun `soundscape engine generates non zero offline dsp buffers for all presets`() {
        val presets = listOf(
            SoundscapePreset.RAIN,
            SoundscapePreset.BROWN_NOISE,
            SoundscapePreset.WHITE_NOISE,
            SoundscapePreset.ALPHA_HUM
        )
        for (preset in presets) {
            val samples = SoundscapeEngine.generateSamples(preset, count = 512, volume = 0.6f)
            assertEquals(512, samples.size)
            assertTrue("Expected audible PCM samples for $preset", samples.any { it.toInt() != 0 })
        }
        val silence = SoundscapeEngine.generateSamples(SoundscapePreset.NONE, count = 256)
        assertTrue(silence.all { it.toInt() == 0 })
    }

    @Test
    fun `room v5 exam countdown and batched notification daos insert query and delete`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, HikmatixDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val examDao = db.examCountdownDao()
            val examId = examDao.upsertExam(
                ExamCountdownEntity(
                    title = "Medical Admission Test",
                    subject = "Biology",
                    examDateMillis = System.currentTimeMillis() + 5 * 86_400_000L
                )
            ).toInt()
            val exams = examDao.observeAllExams().first()
            assertEquals(1, exams.size)
            assertEquals("Medical Admission Test", exams.first().title)
            examDao.deleteExamById(examId)
            assertTrue(examDao.observeAllExams().first().isEmpty())

            val notifDao = db.batchedNotificationDao()
            notifDao.insertBatched(
                BatchedNotificationEntity(
                    packageName = "com.zhiliaoapp.musically",
                    appName = "TikTok",
                    title = "Trending video",
                    textPreview = "Watch now",
                    category = "VIDEO",
                    sessionLabel = "Study Lock"
                )
            )
            val batched = notifDao.observeRecentBatched().first()
            assertEquals(1, batched.size)
            notifDao.clearAllBatched()
            assertTrue(notifDao.observeRecentBatched().first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `attar focus widget provider builds remote views cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val views = AttarFocusWidgetProvider.buildRemoteViews(
            context,
            GuardSettingsState(
                cleanStreakDays = 12,
                todayStudySeconds = 1800,
                studyDailyTargetMinutes = 60,
                protectionEnabled = true
            )
        )
        assertNotNull(views)
    }

    @Test
    fun `activation guide screen renders private dns card and finishes setup`() {
        var guideFinished = false
        composeRule.setContent {
            HikmatixGuardTheme {
                ActivationGuideScreen(
                    permissions = GuardPermissionsStatus(privateDnsVerified = true),
                    isFirstTimeFlow = true,
                    onRefreshPermissions = {},
                    onFinishSetup = { guideFinished = true },
                    onSkipSetup = {}
                )
            }
        }
        composeRule.onNodeWithTag("guide_step_private_dns").assertIsDisplayed()
        composeRule.onNodeWithTag("guide_finish_button").performScrollTo().performClick()
        assertTrue(guideFinished)
    }

    @Test
    fun `weekly report screen displays export actions and streak milestones`() {
        composeRule.setContent {
            HikmatixGuardTheme {
                WeeklyReportScreen(
                    settings = GuardSettingsState(cleanStreakDays = 10, todayStudySeconds = 2400),
                    protectionEvents = emptyList(),
                    mathRecords = emptyList(),
                    batchedNotifications = emptyList(),
                    exams = emptyList(),
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithTag("export_weekly_pdf_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("export_weekly_png_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("milestone_card_7").performScrollTo().assertIsDisplayed()
    }
}
