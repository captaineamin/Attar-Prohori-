package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.GuardPreferences
import com.example.engine.FocusLeaderboardEngine
import com.example.engine.LeaderboardDifficulty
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
class FocusLeaderboardEngineTest {

    @Test
    fun antiCheat_rejectsSystemClockForwardJump_andCreditsOnlyMonotonicTime() {
        val result = FocusLeaderboardEngine.validateMonotonicFocusElapsed(
            startWallMillis = 1_000_000L,
            startElapsedMillis = 10_000L,
            endWallMillis = 1_000_000L + 120 * 60_000L, // user jumped clock +2 hours
            endElapsedMillis = 10_000L + 10 * 60_000L,    // only 10 real minutes elapsed
            plannedDurationMinutes = 120
        )
        assertTrue(result.cheatedDetected)
        assertEquals(10, result.acceptedMinutes)
    }

    @Test
    fun antiCheat_rejectsClockRollbackAndCapsValidSession() {
        val rollback = FocusLeaderboardEngine.validateMonotonicFocusElapsed(
            startWallMillis = 5_000_000L,
            startElapsedMillis = 500_000L,
            endWallMillis = 5_000_000L + 30 * 60_000L,
            endElapsedMillis = 200_000L, // negative delta
            plannedDurationMinutes = 30
        )
        assertTrue(rollback.cheatedDetected)
        assertEquals(0, rollback.acceptedMinutes)

        val valid = FocusLeaderboardEngine.validateMonotonicFocusElapsed(
            startWallMillis = 1_000_000L,
            startElapsedMillis = 100_000L,
            endWallMillis = 1_000_000L + 45 * 60_000L,
            endElapsedMillis = 100_000L + 45 * 60_000L,
            plannedDurationMinutes = 25
        )
        assertFalse(valid.cheatedDetected)
        assertEquals(25, valid.acceptedMinutes)
    }

    @Test
    fun maskedCodename_isDeterministicAndHidesPersonalEmail() {
        val c1 = FocusLeaderboardEngine.generateMaskedCodename("mstrotnakhatun24ph@gmail.com")
        val c2 = FocusLeaderboardEngine.generateMaskedCodename("mstrotnakhatun24ph@gmail.com")
        assertEquals(c1, c2)
        assertFalse(c1.contains("@"))
        assertFalse(c1.contains("gmail", ignoreCase = true))
        assertTrue(c1.contains("_"))
    }

    @Test
    fun leaderboard_dynamicallyScalesAndAwardsRank1WhenUserBeatsTop10() {
        val board = FocusLeaderboardEngine.computeDailyLeaderboard(
            dayKey = "20261224",
            minuteOfDay = 12 * 60,
            userMinutes = 600, // 10 hours — exceeds default 4h daily target
            userCodename = "Seeker_409",
            dailyTargetHours = 4,
            difficulty = LeaderboardDifficulty.BALANCED,
            challengeTitle = "Ramadan Sprint",
            customNamesCsv = "Scholar_01, Student_02"
        )

        assertTrue(board.dynamicScaled)
        assertEquals(1, board.userRank)
        assertEquals("Seeker_409", board.entries.first().codename)
        assertTrue(board.entries.first().isCurrentUser)
        assertEquals(10, board.entries.size)
        assertTrue(board.entries.any { it.codename == "Scholar_01" })
        // Strictly descending or equal ranking order
        for (i in 0 until board.entries.lastIndex) {
            assertTrue(board.entries[i].focusMinutes >= board.entries[i + 1].focusMinutes)
        }
    }

    @Test
    fun leaderboard_isolatesCampusPrivateBoardAndSupportsCompactPayload() {
        val global = FocusLeaderboardEngine.computeDailyLeaderboard(
            dayKey = "20261224",
            minuteOfDay = 15 * 60,
            userMinutes = 60,
            userCodename = "Student_111"
        )
        val campus = FocusLeaderboardEngine.computeDailyLeaderboard(
            dayKey = "20261224",
            minuteOfDay = 15 * 60,
            userMinutes = 60,
            userCodename = "Student_111",
            campusBatchId = "inst_abc_cls_10a"
        )
        assertFalse(global.isCampusPrivateBoard)
        assertTrue(campus.isCampusPrivateBoard)
        val payload = FocusLeaderboardEngine.buildCompactSyncPayload("20261224", "Student_111", 60, 2)
        assertEquals("20261224", payload["d"])
        assertEquals(60, payload["m"])
    }

    @Test
    fun guardPreferences_persistsFocusMinutesPomodoroAndAntiCheatWarning() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GuardPreferences(context)
        val todayKey = FocusLeaderboardEngine.currentDayKey()

        prefs.setFocusPomodoroConfig(enabled = true, breakMinutes = 10)
        prefs.startFocusSession(
            endMillis = System.currentTimeMillis() + 25 * 60_000L,
            label = "Physics",
            lockInApp = true,
            durationMinutes = 25,
            startWallMillis = 1000L,
            startElapsedMillis = 500L
        )
        prefs.stopFocusSession(
            verifiedMinutesEarned = 25,
            dayKey = todayKey,
            antiCheatWarning = "Clock jump detected."
        )
        prefs.ensureFocusMaskedCodename("Seeker_777")

        val state = prefs.settingsFlow.first()
        assertTrue(state.focusPomodoroEnabled)
        assertEquals(10, state.focusPomodoroBreakMinutes)
        assertTrue(state.focusDailyMinutes >= 25)
        assertTrue(state.focusTotalSessions >= 1)
        assertEquals("Clock jump detected.", state.focusAntiCheatWarning)
        assertEquals("Seeker_777", state.focusMaskedCodename)

        prefs.clearFocusAntiCheatWarning()
        assertEquals("", prefs.settingsFlow.first().focusAntiCheatWarning)
    }
}
