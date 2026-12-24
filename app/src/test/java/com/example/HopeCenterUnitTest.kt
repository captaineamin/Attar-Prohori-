package com.example

import com.example.data.remote.MotivationDoc
import com.example.hope.ComebackChallengeState
import com.example.hope.EmotionalMood
import com.example.hope.FeelingsJournalEntry
import com.example.hope.HopeCatalog
import com.example.hope.HopeJsonCodec
import com.example.hope.SmallWinItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HopeCenterUnitTest {

    @Test
    fun `schedule date range enforces startAtMillis and endAtMillis`() {
        val now = 1_700_000_000_000L
        val scheduledFuture = MotivationDoc(
            id = "m1",
            title = "Future Campaign",
            message = "Starts tomorrow",
            startAtMillis = now + 60_000L,
            endAtMillis = now + 120_000L,
            active = true
        )
        assertFalse(scheduledFuture.isWithinSchedule(now))
        assertEquals("SCHEDULED", scheduledFuture.scheduleStatusLabel(now))

        val liveNow = scheduledFuture.copy(
            startAtMillis = now - 60_000L,
            endAtMillis = now + 60_000L
        )
        assertTrue(liveNow.isWithinSchedule(now))
        assertEquals("LIVE", liveNow.scheduleStatusLabel(now))

        val expired = scheduledFuture.copy(
            startAtMillis = now - 120_000L,
            endAtMillis = now - 1_000L
        )
        assertFalse(expired.isWithinSchedule(now))
        assertEquals("EXPIRED", expired.scheduleStatusLabel(now))
    }

    @Test
    fun `daily time window supports same day and overnight wrap around`() {
        val sameDay = MotivationDoc(
            id = "m_day",
            title = "Study Evening",
            message = "Focus from 6pm to 9pm",
            dailyStartMinute = 18 * 60,
            dailyEndMinute = 21 * 60,
            activeDaysMask = 127
        )
        assertTrue(sameDay.isWithinSchedule(1_000L, minuteOfDay = 19 * 60, calendarDayOfWeek = Calendar.MONDAY))
        assertFalse(sameDay.isWithinSchedule(1_000L, minuteOfDay = 14 * 60, calendarDayOfWeek = Calendar.MONDAY))

        val overnight = MotivationDoc(
            id = "m_night",
            title = "Late Calm Reminder",
            message = "Rest peacefully",
            dailyStartMinute = 22 * 60,
            dailyEndMinute = 6 * 60,
            activeDaysMask = 127
        )
        assertTrue(overnight.isWithinSchedule(1_000L, minuteOfDay = 23 * 60 + 30, calendarDayOfWeek = Calendar.FRIDAY))
        assertTrue(overnight.isWithinSchedule(1_000L, minuteOfDay = 2 * 60, calendarDayOfWeek = Calendar.SATURDAY))
        assertFalse(overnight.isWithinSchedule(1_000L, minuteOfDay = 12 * 60, calendarDayOfWeek = Calendar.SATURDAY))
    }

    @Test
    fun `targeting enforces country language religion userId trigger and daily cap`() {
        val doc = MotivationDoc(
            id = "m_target",
            title = "Exam Strength",
            message = "Keep going",
            targetReligion = "MUSLIM",
            targetCountry = "BD",
            targetLanguage = "bn",
            targetUserId = "uid_special",
            triggerType = "FOCUS_CANCEL",
            maxDisplaysPerDay = 2,
            active = true
        )
        assertTrue(
            doc.isEligibleNow(
                nowMillis = 1_000L,
                userReligionCode = "ISLAM",
                userCountryCode = "BD",
                userLanguage = "bn",
                userId = "uid_special",
                activeTrigger = "FOCUS_CANCEL",
                displayedTodayCount = 1
            )
        )
        // Over daily display cap
        assertFalse(
            doc.isEligibleNow(
                nowMillis = 1_000L,
                userReligionCode = "ISLAM",
                userCountryCode = "BD",
                userLanguage = "bn",
                userId = "uid_special",
                activeTrigger = "FOCUS_CANCEL",
                displayedTodayCount = 2
            )
        )
        // Wrong country
        assertFalse(
            doc.isEligibleNow(
                nowMillis = 1_000L,
                userReligionCode = "ISLAM",
                userCountryCode = "US",
                userLanguage = "bn",
                userId = "uid_special",
                activeTrigger = "FOCUS_CANCEL",
                displayedTodayCount = 0
            )
        )
        // Wrong UID
        assertFalse(
            doc.isEligibleNow(
                nowMillis = 1_000L,
                userReligionCode = "ISLAM",
                userCountryCode = "BD",
                userLanguage = "bn",
                userId = "other_user",
                activeTrigger = "FOCUS_CANCEL",
                displayedTodayCount = 0
            )
        )
    }

    @Test
    fun `hope models mood mapping comeback progress and json codecs round trip`() {
        assertEquals("LONELINESS", EmotionalMood.fromCode("LONELY").matchedCategory)
        assertTrue(HopeCatalog.emergencyHelplines.isNotEmpty())
        assertEquals(0.5f, ComebackChallengeState(totalDays = 10, startedAtMillis = 1L, completedDayIndices = setOf(1, 2, 3, 4, 5)).progressFraction, 0.01f)

        val entries = listOf(FeelingsJournalEntry("j1", "SAD", "Heavy day", 1234L))
        val encodedJ = HopeJsonCodec.encodeJournal(entries)
        assertEquals("Heavy day", HopeJsonCodec.decodeJournal(encodedJ).first().note)

        val wins = listOf(SmallWinItem("w1", "Drank water", "2026-12-22", true))
        assertEquals("Drank water", HopeJsonCodec.decodeSmallWins(HopeJsonCodec.encodeSmallWins(wins)).first().title)
    }
}
