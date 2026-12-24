package com.example

import com.example.data.remote.MotivationDoc
import com.example.soldier.PrayerTimeEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class V51UpdatesUnitTest {

    @Test
    fun motivationReligionTargeting_matchesAllMuslimAndNonMuslim() {
        val allDoc = MotivationDoc(id = "1", title = "T", message = "Hello all", targetReligion = "ALL")
        assertTrue(allDoc.matchesUserReligion("ISLAM"))
        assertTrue(allDoc.matchesUserReligion("HINDUISM"))
        assertTrue(allDoc.matchesUserReligion("CHRISTIANITY"))
        assertTrue(allDoc.matchesUserReligion("OTHER"))

        val muslimDoc = MotivationDoc(id = "2", title = "T", message = "Salam", targetReligion = "MUSLIM")
        assertTrue(muslimDoc.matchesUserReligion("ISLAM"))
        assertTrue(muslimDoc.matchesUserReligion("islam"))
        assertFalse(muslimDoc.matchesUserReligion("HINDUISM"))
        assertFalse(muslimDoc.matchesUserReligion("CHRISTIANITY"))

        val nonMuslimDoc = MotivationDoc(id = "3", title = "T", message = "Peace", targetReligion = "NON_MUSLIM")
        assertFalse(nonMuslimDoc.matchesUserReligion("ISLAM"))
        assertTrue(nonMuslimDoc.matchesUserReligion("HINDUISM"))
        assertTrue(nonMuslimDoc.matchesUserReligion("BUDDHISM"))
        assertTrue(nonMuslimDoc.matchesUserReligion("OTHER"))
    }

    @Test
    fun soldierCustomTimer_locksUntilEndMillis() {
        val now = 1_700_000_000_000L
        val active = PrayerTimeEngine.evaluateCustomSoldierLock(
            nowMillis = now,
            timerEndMillis = now + 30 * 60_000L,
            timerLabel = "Deep Study",
            scheduleEnabled = false,
            scheduleStartMinute = 21 * 60,
            scheduleEndMinute = 23 * 60,
            activeDays = setOf("1", "2", "3", "4", "5", "6", "7")
        )
        assertTrue(active.isLocked)
        assertEquals("TIMER", active.source)
        assertEquals("Deep Study", active.label)
        assertEquals(now + 30 * 60_000L, active.unlockAtMillis)

        val expired = PrayerTimeEngine.evaluateCustomSoldierLock(
            nowMillis = now,
            timerEndMillis = now - 1_000L,
            timerLabel = "Deep Study",
            scheduleEnabled = false,
            scheduleStartMinute = 21 * 60,
            scheduleEndMinute = 23 * 60,
            activeDays = setOf("1", "2", "3", "4", "5", "6", "7")
        )
        assertFalse(expired.isLocked)
        assertEquals("NONE", expired.source)
    }

    @Test
    fun soldierCustomSchedule_supportsSameDayOvernightAndWeekdayFilter() {
        val tz = TimeZone.getTimeZone("UTC")
        // Wednesday 2026-12-23 at 22:30 UTC (Calendar.DAY_OF_WEEK == 4)
        val lateWed = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 23, 22, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val wedDow = lateWed.get(Calendar.DAY_OF_WEEK).toString()

        // Overnight window 22:00 -> 05:30 active on Wednesday
        val overnightHit = PrayerTimeEngine.evaluateCustomSoldierLock(
            nowMillis = lateWed.timeInMillis,
            timerEndMillis = 0L,
            timerLabel = "",
            scheduleEnabled = true,
            scheduleStartMinute = 22 * 60,
            scheduleEndMinute = 5 * 60 + 30,
            activeDays = setOf(wedDow),
            timeZone = tz
        )
        assertTrue(overnightHit.isLocked)
        assertEquals("SCHEDULE", overnightHit.source)

        // Same overnight window checked early Thursday 04:00 UTC (previous day Wed active!)
        val earlyThu = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 24, 4, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val overnightEarlyHit = PrayerTimeEngine.evaluateCustomSoldierLock(
            nowMillis = earlyThu.timeInMillis,
            timerEndMillis = 0L,
            timerLabel = "",
            scheduleEnabled = true,
            scheduleStartMinute = 22 * 60,
            scheduleEndMinute = 5 * 60 + 30,
            activeDays = setOf(wedDow),
            timeZone = tz
        )
        assertTrue(overnightEarlyHit.isLocked)

        // Disabled on Wednesday -> unlocked
        val wrongDay = PrayerTimeEngine.evaluateCustomSoldierLock(
            nowMillis = lateWed.timeInMillis,
            timerEndMillis = 0L,
            timerLabel = "",
            scheduleEnabled = true,
            scheduleStartMinute = 22 * 60,
            scheduleEndMinute = 5 * 60 + 30,
            activeDays = setOf("1"), // Sunday only
            timeZone = tz
        )
        assertFalse(wrongDay.isLocked)

        // Same-day window 14:00 -> 16:00 at 15:00
        val midWed = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 23, 15, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val sameDayHit = PrayerTimeEngine.evaluateCustomSoldierLock(
            nowMillis = midWed.timeInMillis,
            timerEndMillis = 0L,
            timerLabel = "",
            scheduleEnabled = true,
            scheduleStartMinute = 14 * 60,
            scheduleEndMinute = 16 * 60,
            activeDays = setOf(wedDow),
            timeZone = tz
        )
        assertTrue(sameDayHit.isLocked)
        assertEquals("SCHEDULE", sameDayHit.source)
    }
}
