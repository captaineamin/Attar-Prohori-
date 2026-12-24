package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.hope.ComebackChallengeState
import com.example.hope.FeelingsJournalEntry
import com.example.hope.FutureSelfLetter
import com.example.hope.HopeJsonCodec
import com.example.hope.HopeUserPreferences
import com.example.hope.SmallWinItem
import com.example.hope.TrustedSupportContact
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val Context.hopeDataStore by preferencesDataStore(name = "attar_hope_center_prefs")

class HopeLocalStore(private val context: Context) {

    private object Keys {
        val SAVED_IDS = stringSetPreferencesKey("hope_saved_ids")
        val LISTEN_LATER_IDS = stringSetPreferencesKey("hope_listen_later_ids")
        val DAILY_DISPLAY_COUNTS_JSON = stringPreferencesKey("hope_daily_display_counts")
        val LAST_CHECK_IN_MILLIS = longPreferencesKey("hope_last_check_in_millis")
        val LAST_CHECK_IN_MOOD = stringPreferencesKey("hope_last_check_in_mood")
        val LAST_ACTIVE_DATE = stringPreferencesKey("hope_last_active_date")
        val CALM_SESSIONS = intPreferencesKey("hope_calm_sessions")
        val AUTO_DOWNLOAD = booleanPreferencesKey("hope_auto_download")
        val CHECK_IN_ENABLED = booleanPreferencesKey("hope_check_in_enabled")
        val DISPLAY_MODE = stringPreferencesKey("hope_display_mode")
        val FOCUS_CANCEL_COUNT_TODAY = intPreferencesKey("hope_focus_cancel_today")
        val FOCUS_CANCEL_DATE = stringPreferencesKey("hope_focus_cancel_date")
        val LAST_STUDY_END_MILLIS = longPreferencesKey("hope_last_study_end")
        val LAST_SCROLL_FATIGUE_MILLIS = longPreferencesKey("hope_last_scroll_fatigue")
        val JOURNAL_JSON = stringPreferencesKey("hope_journal_json")
        val SMALL_WINS_JSON = stringPreferencesKey("hope_small_wins_json")
        val FUTURE_LETTERS_JSON = stringPreferencesKey("hope_future_letters_json")
        val TRUSTED_CONTACTS_JSON = stringPreferencesKey("hope_trusted_contacts_json")
        val CHALLENGE_DAYS = intPreferencesKey("hope_challenge_days")
        val CHALLENGE_STARTED = longPreferencesKey("hope_challenge_started")
        val CHALLENGE_DONE_SET = stringSetPreferencesKey("hope_challenge_done_set")
        val CHALLENGE_TITLE = stringPreferencesKey("hope_challenge_title")
    }

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    val stateFlow: Flow<HopeUserPreferences> = context.hopeDataStore.data.map { p ->
        val today = todayKey()
        val cancelDate = p[Keys.FOCUS_CANCEL_DATE] ?: today
        HopeUserPreferences(
            savedMotivationIds = p[Keys.SAVED_IDS] ?: emptySet(),
            listenLaterIds = p[Keys.LISTEN_LATER_IDS] ?: emptySet(),
            dailyDisplayCounts = HopeJsonCodec.decodeDisplayCounts(p[Keys.DAILY_DISPLAY_COUNTS_JSON])
                .filterKeys { it.startsWith("$today|") },
            lastCheckInMillis = p[Keys.LAST_CHECK_IN_MILLIS] ?: 0L,
            lastCheckInMood = p[Keys.LAST_CHECK_IN_MOOD] ?: "",
            lastActiveDateKey = p[Keys.LAST_ACTIVE_DATE] ?: "",
            calmSessionsCompleted = p[Keys.CALM_SESSIONS] ?: 0,
            autoDownloadEnabled = p[Keys.AUTO_DOWNLOAD] ?: true,
            emotionalCheckInEnabled = p[Keys.CHECK_IN_ENABLED] ?: true,
            interventionDisplayMode = p[Keys.DISPLAY_MODE] ?: "FULLSCREEN",
            focusCancelCountToday = if (cancelDate == today) p[Keys.FOCUS_CANCEL_COUNT_TODAY] ?: 0 else 0,
            lastStudyEndMillis = p[Keys.LAST_STUDY_END_MILLIS] ?: 0L,
            lastScrollFatigueMillis = p[Keys.LAST_SCROLL_FATIGUE_MILLIS] ?: 0L,
            journalEntries = HopeJsonCodec.decodeJournal(p[Keys.JOURNAL_JSON]),
            smallWins = HopeJsonCodec.decodeSmallWins(p[Keys.SMALL_WINS_JSON]),
            futureSelfLetters = HopeJsonCodec.decodeFutureLetters(p[Keys.FUTURE_LETTERS_JSON]),
            trustedContacts = HopeJsonCodec.decodeContacts(p[Keys.TRUSTED_CONTACTS_JSON]),
            comebackChallenge = ComebackChallengeState(
                totalDays = p[Keys.CHALLENGE_DAYS] ?: 7,
                startedAtMillis = p[Keys.CHALLENGE_STARTED] ?: 0L,
                completedDayIndices = (p[Keys.CHALLENGE_DONE_SET] ?: emptySet())
                    .mapNotNull { it.toIntOrNull() }
                    .toSet(),
                goalTitle = p[Keys.CHALLENGE_TITLE] ?: "Rebuild Daily Focus"
            )
        )
    }

    suspend fun toggleSaved(motivationId: String) {
        if (motivationId.isBlank()) return
        context.hopeDataStore.edit { p ->
            val current = (p[Keys.SAVED_IDS] ?: emptySet()).toMutableSet()
            if (!current.add(motivationId)) current.remove(motivationId)
            p[Keys.SAVED_IDS] = current
        }
    }

    suspend fun toggleListenLater(motivationId: String) {
        if (motivationId.isBlank()) return
        context.hopeDataStore.edit { p ->
            val current = (p[Keys.LISTEN_LATER_IDS] ?: emptySet()).toMutableSet()
            if (!current.add(motivationId)) current.remove(motivationId)
            p[Keys.LISTEN_LATER_IDS] = current
        }
    }

    suspend fun recordMotivationDisplayedToday(motivationId: String) {
        if (motivationId.isBlank()) return
        val today = todayKey()
        val key = "$today|$motivationId"
        context.hopeDataStore.edit { p ->
            val map = HopeJsonCodec.decodeDisplayCounts(p[Keys.DAILY_DISPLAY_COUNTS_JSON])
                .filterKeys { it.startsWith("$today|") }
                .toMutableMap()
            map[key] = (map[key] ?: 0) + 1
            p[Keys.DAILY_DISPLAY_COUNTS_JSON] = HopeJsonCodec.encodeDisplayCounts(map)
        }
    }

    suspend fun recordEmotionalCheckIn(moodCode: String) {
        context.hopeDataStore.edit { p ->
            p[Keys.LAST_CHECK_IN_MILLIS] = System.currentTimeMillis()
            p[Keys.LAST_CHECK_IN_MOOD] = moodCode
        }
    }

    suspend fun touchActiveDay() {
        val today = todayKey()
        context.hopeDataStore.edit { p -> p[Keys.LAST_ACTIVE_DATE] = today }
    }

    suspend fun incrementCalmSessions() {
        context.hopeDataStore.edit { p ->
            p[Keys.CALM_SESSIONS] = (p[Keys.CALM_SESSIONS] ?: 0) + 1
        }
    }

    suspend fun setAutoDownload(enabled: Boolean) {
        context.hopeDataStore.edit { p -> p[Keys.AUTO_DOWNLOAD] = enabled }
    }

    suspend fun setCheckInEnabled(enabled: Boolean) {
        context.hopeDataStore.edit { p -> p[Keys.CHECK_IN_ENABLED] = enabled }
    }

    suspend fun setDisplayMode(mode: String) {
        val safe = if (mode in setOf("FULLSCREEN", "FLOATING", "OFF")) mode else "FULLSCREEN"
        context.hopeDataStore.edit { p -> p[Keys.DISPLAY_MODE] = safe }
    }

    suspend fun recordFocusCancelledEarly() {
        val today = todayKey()
        context.hopeDataStore.edit { p ->
            val prevDate = p[Keys.FOCUS_CANCEL_DATE] ?: today
            val nextCount = if (prevDate == today) (p[Keys.FOCUS_CANCEL_COUNT_TODAY] ?: 0) + 1 else 1
            p[Keys.FOCUS_CANCEL_DATE] = today
            p[Keys.FOCUS_CANCEL_COUNT_TODAY] = nextCount
        }
    }

    suspend fun recordStudyLockEnded() {
        context.hopeDataStore.edit { p -> p[Keys.LAST_STUDY_END_MILLIS] = System.currentTimeMillis() }
    }

    suspend fun addJournalEntry(moodCode: String, note: String) {
        val clean = note.trim()
        if (clean.isEmpty()) return
        context.hopeDataStore.edit { p ->
            val list = HopeJsonCodec.decodeJournal(p[Keys.JOURNAL_JSON]).toMutableList()
            list.add(0, FeelingsJournalEntry("j_${UUID.randomUUID().toString().take(8)}", moodCode, clean, System.currentTimeMillis()))
            p[Keys.JOURNAL_JSON] = HopeJsonCodec.encodeJournal(list)
        }
    }

    suspend fun deleteJournalEntry(id: String) {
        context.hopeDataStore.edit { p ->
            val list = HopeJsonCodec.decodeJournal(p[Keys.JOURNAL_JSON]).filterNot { it.id == id }
            p[Keys.JOURNAL_JSON] = HopeJsonCodec.encodeJournal(list)
        }
    }

    suspend fun addSmallWin(title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        context.hopeDataStore.edit { p ->
            val list = HopeJsonCodec.decodeSmallWins(p[Keys.SMALL_WINS_JSON]).toMutableList()
            list.add(0, SmallWinItem("w_${UUID.randomUUID().toString().take(8)}", clean, todayKey(), true))
            p[Keys.SMALL_WINS_JSON] = HopeJsonCodec.encodeSmallWins(list)
        }
    }

    suspend fun deleteSmallWin(id: String) {
        context.hopeDataStore.edit { p ->
            val list = HopeJsonCodec.decodeSmallWins(p[Keys.SMALL_WINS_JSON]).filterNot { it.id == id }
            p[Keys.SMALL_WINS_JSON] = HopeJsonCodec.encodeSmallWins(list)
        }
    }

    suspend fun addFutureSelfLetter(title: String, message: String, targetDateMillis: Long) {
        val cleanMsg = message.trim()
        if (cleanMsg.isEmpty()) return
        context.hopeDataStore.edit { p ->
            val list = HopeJsonCodec.decodeFutureLetters(p[Keys.FUTURE_LETTERS_JSON]).toMutableList()
            list.add(
                0,
                FutureSelfLetter(
                    id = "f_${UUID.randomUUID().toString().take(8)}",
                    title = title.trim().ifBlank { "Letter to Future Me" },
                    message = cleanMsg,
                    targetDateMillis = targetDateMillis,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            p[Keys.FUTURE_LETTERS_JSON] = HopeJsonCodec.encodeFutureLetters(list)
        }
    }

    suspend fun deleteFutureSelfLetter(id: String) {
        context.hopeDataStore.edit { p ->
            val list = HopeJsonCodec.decodeFutureLetters(p[Keys.FUTURE_LETTERS_JSON]).filterNot { it.id == id }
            p[Keys.FUTURE_LETTERS_JSON] = HopeJsonCodec.encodeFutureLetters(list)
        }
    }

    suspend fun addTrustedContact(name: String, relation: String, phone: String) {
        if (name.isBlank() || phone.isBlank()) return
        context.hopeDataStore.edit { p ->
            val list = HopeJsonCodec.decodeContacts(p[Keys.TRUSTED_CONTACTS_JSON]).toMutableList()
            list.add(
                0,
                TrustedSupportContact(
                    id = "c_${UUID.randomUUID().toString().take(8)}",
                    name = name.trim(),
                    relation = relation.trim().ifBlank { "Trusted Person" },
                    phone = phone.trim()
                )
            )
            p[Keys.TRUSTED_CONTACTS_JSON] = HopeJsonCodec.encodeContacts(list)
        }
    }

    suspend fun deleteTrustedContact(id: String) {
        context.hopeDataStore.edit { p ->
            val list = HopeJsonCodec.decodeContacts(p[Keys.TRUSTED_CONTACTS_JSON]).filterNot { it.id == id }
            p[Keys.TRUSTED_CONTACTS_JSON] = HopeJsonCodec.encodeContacts(list)
        }
    }

    suspend fun startComebackChallenge(days: Int, goalTitle: String) {
        val safeDays = if (days == 30) 30 else 7
        context.hopeDataStore.edit { p ->
            p[Keys.CHALLENGE_DAYS] = safeDays
            p[Keys.CHALLENGE_STARTED] = System.currentTimeMillis()
            p[Keys.CHALLENGE_DONE_SET] = emptySet()
            p[Keys.CHALLENGE_TITLE] = goalTitle.trim().ifBlank { "$safeDays-Day Comeback" }
        }
    }

    suspend fun toggleChallengeDay(dayIndex: Int) {
        context.hopeDataStore.edit { p ->
            val set = (p[Keys.CHALLENGE_DONE_SET] ?: emptySet()).toMutableSet()
            val key = dayIndex.toString()
            if (!set.add(key)) set.remove(key)
            p[Keys.CHALLENGE_DONE_SET] = set
        }
    }

    suspend fun resetComebackChallenge() {
        context.hopeDataStore.edit { p ->
            p[Keys.CHALLENGE_STARTED] = 0L
            p[Keys.CHALLENGE_DONE_SET] = emptySet()
        }
    }
}
