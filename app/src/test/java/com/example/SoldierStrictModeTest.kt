package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.GuardPreferences
import com.example.soldier.PrayerTimeEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SoldierStrictModeTest {

    @Test
    fun formatCountdownMs_includesDaysForMultiDayStrictLocks() {
        assertEquals("23:59:59", PrayerTimeEngine.formatCountdownMs(86_399_000L))
        assertEquals("1d 00:00:00", PrayerTimeEngine.formatCountdownMs(86_400_000L))
        assertEquals("365d 00:00:00", PrayerTimeEngine.formatCountdownMs(365L * 86_400_000L))
    }

    @Test
    fun computeStrictUnlockAtMillis_clampsRangeAndNeverShortensActiveLock() {
        val now = 1_700_000_000_000L
        val dayMs = 86_400_000L

        // Clamps below 1 day up to 1 day
        val minLocked = PrayerTimeEngine.computeStrictUnlockAtMillis(now, 0L, 0)
        assertEquals(now + dayMs, minLocked)

        // Clamps above 365 days down to 365 days
        val maxLocked = PrayerTimeEngine.computeStrictUnlockAtMillis(now, 0L, 999)
        assertEquals(now + 365L * dayMs, maxLocked)

        // Monotonic: cannot shorten an active 30-day lock down to 7 days
        val thirtyDayEnd = now + 30L * dayMs
        val attemptedShorten = PrayerTimeEngine.computeStrictUnlockAtMillis(now, thirtyDayEnd, 7)
        assertEquals(thirtyDayEnd, attemptedShorten)

        // Can extend an active 30-day lock out to 90 days
        val extended = PrayerTimeEngine.computeStrictUnlockAtMillis(now, thirtyDayEnd, 90)
        assertEquals(now + 90L * dayMs, extended)
    }

    @Test
    fun presetDurations_coverOneDayThroughFullYear() {
        assertEquals(1, PrayerTimeEngine.SOLDIER_STRICT_PRESET_DAYS.first())
        assertEquals(365, PrayerTimeEngine.SOLDIER_STRICT_PRESET_DAYS.last())
        assertTrue(PrayerTimeEngine.SOLDIER_STRICT_PRESET_DAYS.containsAll(listOf(1, 7, 30, 90, 180, 365)))
        assertEquals("1 Day", PrayerTimeEngine.describeStrictDuration(1))
        assertEquals("30 Days • 1 Month", PrayerTimeEngine.describeStrictDuration(30))
        assertEquals("365 Days • 1 Full Year", PrayerTimeEngine.describeStrictDuration(365))
    }

    @Test
    fun guardPreferences_strictLockBlocksDisablingAndClearsLegacyModes() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GuardPreferences(context)
        prefs.resetLockStateForTesting()
        try {
            // Seed legacy removed options
            prefs.startSoldierCustomTimer(60, "Old Timer")
            prefs.updateSoldierSchedule(true, 21 * 60, 23 * 60, setOf("1", "2"))

            // Activate 30-day strict mode lock
            val unlockAt = prefs.activateSoldierStrictLock(30)
            assertTrue(unlockAt > System.currentTimeMillis() + 29L * 86_400_000L)

            val lockedState = prefs.settingsFlow.first()
            assertTrue(lockedState.isSoldierStrictLocked())
            assertTrue(lockedState.soldierEnabled)
            assertEquals(30, lockedState.soldierStrictSelectedDays)
            assertEquals(0L, lockedState.soldierCustomTimerEndMillis)
            assertFalse(lockedState.soldierScheduleEnabled)

            // Attempt to disable SOLDIER while strict lock is active -> MUST fail
            val disabled = prefs.setSoldierEnabled(false)
            assertFalse(disabled)
            assertTrue(prefs.settingsFlow.first().soldierEnabled)

            // Attempt to shorten lock to 7 days -> expiry MUST stay >= original 30-day unlock
            val shortenResult = prefs.activateSoldierStrictLock(7)
            assertEquals(unlockAt, shortenResult)

            // Extending to 365 days succeeds
            val yearUnlock = prefs.activateSoldierStrictLock(365)
            assertTrue(yearUnlock > unlockAt)
        } finally {
            prefs.resetLockStateForTesting()
        }
    }
}
