package com.example.hope

import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

enum class EmotionalMood(
    val code: String,
    val labelEn: String,
    val labelBn: String,
    val emoji: String,
    val matchedCategory: String,
    val encouragementEn: String,
    val encouragementBn: String
) {
    SAD(
        code = "SAD",
        labelEn = "Feeling Down",
        labelBn = "মন খারাপ",
        emoji = "🌧️",
        matchedCategory = "HOPE",
        encouragementEn = "It is okay to have heavy days. Take one gentle breath — brighter chapters begin quietly.",
        encouragementBn = "মন খারাপ হওয়া স্বাভাবিক। একটু ধীরে শ্বাস নাও — কঠিন সময়ের পরেই নতুন আলো আসে।"
    ),
    DISCOURAGED(
        code = "DISCOURAGED",
        labelEn = "Frustrated / Hopeless",
        labelBn = "হতাশ লাগছে",
        emoji = "😔",
        matchedCategory = "FAILURE_RECOVERY",
        encouragementEn = "One setback does not erase your potential. Shrink the goal today to one tiny step.",
        encouragementBn = "একটা ব্যর্থতা তোমার সম্ভাবনাকে শেষ করে না। আজকের লক্ষ্যটা শুধু একটা ছোট পদক্ষেপে নামিয়ে আনো।"
    ),
    LONELY(
        code = "LONELY",
        labelEn = "Feeling Lonely",
        labelBn = "একাকিত্ব লাগছে",
        emoji = "🌙",
        matchedCategory = "LONELINESS",
        encouragementEn = "You are not alone in this struggle. Reach out to someone trusted or read gentle reminders here.",
        encouragementBn = "তুমি একা নও। কাছের বিশ্বস্ত কারও সাথে কথা বলো অথবা এখানকার সহানুভূতিশীল বার্তাগুলো পড়ো।"
    ),
    LOW_CONFIDENCE(
        code = "LOW_CONFIDENCE",
        labelEn = "Low Confidence",
        labelBn = "আত্মবিশ্বাস কম",
        emoji = "🥀",
        matchedCategory = "CONFIDENCE",
        encouragementEn = "Confidence grows after action, not before it. Finish one 5-minute win right now.",
        encouragementBn = "কাজ শুরু করলে আত্মবিশ্বাস তৈরি হয়। এখনই ৫ মিনিটের একটি ছোট কাজ শেষ করো।"
    ),
    STRESSED(
        code = "STRESSED",
        labelEn = "Going Through Problems",
        labelBn = "সমস্যার মধ্যে আছি",
        emoji = "🌊",
        matchedCategory = "STRESS_RELIEF",
        encouragementEn = "You don't have to solve everything tonight. Calm the mind first, then tackle one piece.",
        encouragementBn = "সব সমস্যার সমাধান আজই করতে হবে না। আগে মনকে শান্ত করো, তারপর একটি করে সমাধান ভাবো।"
    ),
    FRESH_START(
        code = "FRESH_START",
        labelEn = "Want a Fresh Start",
        labelBn = "নতুন করে শুরু করতে চাই",
        emoji = "🌱",
        matchedCategory = "DISCIPLINE",
        encouragementEn = "Today is a clean page. Start the 7-Day Comeback Challenge and rebuild your rhythm.",
        encouragementBn = "আজকের দিনটি একটি নতুন পাতা। ৭ দিনের কামব্যাক চ্যালেঞ্জ শুরু করে আবার এগিয়ে চলো।"
    ),
    NEED_MOTIVATION(
        code = "NEED_MOTIVATION",
        labelEn = "Need Motivation",
        labelBn = "অনুপ্রেরণা প্রয়োজন",
        emoji = "✨",
        matchedCategory = "STUDY",
        encouragementEn = "Small consistent efforts compound into extraordinary outcomes. Begin your next focused block.",
        encouragementBn = "ছোট ছোট নিয়মিত চেষ্টাই বড় সাফল্য গড়ে তোলে। এখনই পরের ফোকাস সেশন শুরু করো।"
    );

    companion object {
        fun fromCode(code: String?): EmotionalMood =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: NEED_MOTIVATION
    }
}

enum class MotivationTrigger(val code: String, val label: String) {
    ANY("ANY", "Any Time / Live"),
    SCHEDULED("SCHEDULED", "Scheduled Date/Time"),
    DAILY_OPEN("DAILY_OPEN", "Daily App Open"),
    SCROLL_FATIGUE("SCROLL_FATIGUE", "Long Scrolling Break"),
    FOCUS_CANCEL("FOCUS_CANCEL", "Focus Cancelled Early"),
    STUDY_END("STUDY_END", "Study Lock Ended"),
    INACTIVE_RETURN("INACTIVE_RETURN", "Returned After Break"),
    EMOTIONAL_LOW("EMOTIONAL_LOW", "User Selected Low Mood")
}

object HopeCatalog {
    val contentTypes = listOf(
        "QUOTE" to "Quote / Text",
        "POSTER" to "Motivation Poster",
        "AUDIO" to "Inspirational Audio",
        "VOICE" to "Voice of Hope",
        "VIDEO" to "Motivation Video",
        "EXERCISE" to "Calm / Reset Exercise"
    )

    val categories = listOf(
        "HOPE" to "Hope & Encouragement",
        "DAILY_HOPE" to "Daily Hope",
        "CONFIDENCE" to "Confidence",
        "STUDY" to "Student Motivation",
        "FAILURE_RECOVERY" to "Failure Recovery",
        "DISCIPLINE" to "Goals & Discipline",
        "PEACEFUL" to "Peaceful Audio",
        "STRESS_RELIEF" to "Stress Relief",
        "LONELINESS" to "You Are Not Alone"
    )

    val accentPresets = listOf(
        "#10B981" to "Emerald",
        "#F59E0B" to "Sunrise Gold",
        "#38BDF8" to "Calm Sky",
        "#A78BFA" to "Soft Lavender",
        "#FB7185" to "Warm Rose"
    )

    val languages = listOf(
        "ALL" to "All Languages",
        "bn" to "বাংলা (BN)",
        "en" to "English (EN)"
    )

    val countries = listOf(
        "ALL" to "All Countries",
        "BD" to "Bangladesh",
        "IN" to "India",
        "PK" to "Pakistan",
        "MY" to "Malaysia",
        "US" to "USA",
        "GB" to "UK"
    )

    data class OfflineHopeCard(
        val id: String,
        val title: String,
        val message: String,
        val source: String,
        val category: String,
        val contentType: String = "POSTER",
        val accentHex: String = "#10B981",
        val speakAloudRecommended: Boolean = true
    )

    val builtInDailyHope: List<OfflineHopeCard> = listOf(
        OfflineHopeCard(
            id = "offline_hope_1",
            title = "Start With One Quiet Step",
            message = "You do not need to see the whole staircase today. Just take the very next small step with patience and trust.",
            source = "Attar Prohori • Daily Hope",
            category = "DAILY_HOPE",
            accentHex = "#10B981"
        ),
        OfflineHopeCard(
            id = "offline_hope_2",
            title = "তোমার চেষ্টা ব্যর্থ হয়নি",
            message = "যে দিনগুলোতে মনে হয় কোনো অগ্রগতি হচ্ছে না, সে দিনগুলোতেই তোমার সহনশীলতা সবচেয়ে বেশি শক্তিশালী হচ্ছে। থেমে যেও না।",
            source = "আত্তার প্রহরী • আশা ও প্রেরণা",
            category = "FAILURE_RECOVERY",
            accentHex = "#F59E0B"
        ),
        OfflineHopeCard(
            id = "offline_hope_3",
            title = "Exams Measure Preparation, Not Worth",
            message = "A tough chapter or low score cannot define your future. Rest, review gently, and rebuild with steady daily focus.",
            source = "Student Motivation",
            category = "STUDY",
            accentHex = "#38BDF8"
        ),
        OfflineHopeCard(
            id = "offline_hope_4",
            title = "You Are Never Truly Alone",
            message = "Even on quiet nights when nobody seems awake, your life holds meaning. Reach out to someone trusted whenever you feel overwhelmed.",
            source = "You Are Not Alone",
            category = "LONELINESS",
            accentHex = "#A78BFA"
        ),
        OfflineHopeCard(
            id = "offline_hope_5",
            title = "নতুন করে শুরু করার সাহস",
            message = "গতকালের ভুল বা অলসতা আজকের দিনকে নষ্ট করতে পারে না। এখন থেকেই নতুন নিয়ম, নতুন মন ও নতুন লক্ষ্য নিয়ে শুরু করো।",
            source = "Goals & Discipline",
            category = "DISCIPLINE",
            accentHex = "#10B981"
        ),
        OfflineHopeCard(
            id = "offline_hope_6",
            title = "Confidence Follows Action",
            message = "Do five minutes of what matters even when you feel unready. Action gently silences self-doubt.",
            source = "Confidence Builder",
            category = "CONFIDENCE",
            accentHex = "#FB7185"
        )
    )

    val emergencyHelplines: List<Pair<String, Pair<String, String>>> = listOf(
        "Bangladesh National Emergency" to ("999" to "24/7 urgent police, ambulance & fire help"),
        "Kaan Pete Roi (Emotional Support, BD)" to ("01779554391" to "Confidential listening helpline in Bangladesh"),
        "India Tele-MANAS (Mental Health)" to ("14416" to "Free 24/7 national mental health support"),
        "US & Canada Suicide & Crisis Lifeline" to ("988" to "Free, confidential 24/7 call or text"),
        "UK Samaritans" to ("116123" to "Free 24/7 emotional support line")
    )

    fun dailyHopeForToday(dayOfYear: Int): OfflineHopeCard =
        builtInDailyHope[dayOfYear.coerceAtLeast(0) % builtInDailyHope.size]

    fun formatMinutes(minuteOfDay: Int): String {
        val clamped = ((minuteOfDay % 1440) + 1440) % 1440
        val h = clamped / 60
        val m = clamped % 60
        val amPm = if (h >= 12) "PM" else "AM"
        val h12 = when (h % 12) {
            0 -> 12
            else -> h % 12
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
    }

    fun isDayActive(mask: Int, calendarDayOfWeek: Int): Boolean {
        val bit = when (calendarDayOfWeek) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
        return (mask and (1 shl bit)) != 0
    }
}

data class FeelingsJournalEntry(
    val id: String,
    val moodCode: String,
    val note: String,
    val createdAtMillis: Long
)

data class SmallWinItem(
    val id: String,
    val title: String,
    val dateKey: String,
    val completed: Boolean = true
)

data class FutureSelfLetter(
    val id: String,
    val title: String,
    val message: String,
    val targetDateMillis: Long,
    val createdAtMillis: Long
)

data class TrustedSupportContact(
    val id: String,
    val name: String,
    val relation: String,
    val phone: String
)

data class ComebackChallengeState(
    val totalDays: Int = 7, // 7 or 30
    val startedAtMillis: Long = 0L,
    val completedDayIndices: Set<Int> = emptySet(),
    val goalTitle: String = "Rebuild Daily Focus"
) {
    val isActive: Boolean get() = startedAtMillis > 0L
    val progressFraction: Float
        get() = if (totalDays <= 0) 0f else (completedDayIndices.size.toFloat() / totalDays.toFloat()).coerceIn(0f, 1f)
}

data class HopeUserPreferences(
    val savedMotivationIds: Set<String> = emptySet(),
    val listenLaterIds: Set<String> = emptySet(),
    val dailyDisplayCounts: Map<String, Int> = emptyMap(),
    val lastCheckInMillis: Long = 0L,
    val lastCheckInMood: String = "",
    val lastActiveDateKey: String = "",
    val calmSessionsCompleted: Int = 0,
    val autoDownloadEnabled: Boolean = true,
    val emotionalCheckInEnabled: Boolean = true,
    val interventionDisplayMode: String = "FULLSCREEN", // FULLSCREEN, FLOATING, OFF
    val focusCancelCountToday: Int = 0,
    val lastStudyEndMillis: Long = 0L,
    val lastScrollFatigueMillis: Long = 0L,
    val journalEntries: List<FeelingsJournalEntry> = emptyList(),
    val smallWins: List<SmallWinItem> = emptyList(),
    val futureSelfLetters: List<FutureSelfLetter> = emptyList(),
    val trustedContacts: List<TrustedSupportContact> = emptyList(),
    val comebackChallenge: ComebackChallengeState = ComebackChallengeState()
)

object HopeJsonCodec {
    fun encodeJournal(items: List<FeelingsJournalEntry>): String {
        val arr = JSONArray()
        items.take(80).forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("moodCode", e.moodCode)
                put("note", e.note)
                put("createdAtMillis", e.createdAtMillis)
            })
        }
        return arr.toString()
    }

    fun decodeJournal(raw: String?): List<FeelingsJournalEntry> = runCatching {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            FeelingsJournalEntry(
                id = o.optString("id"),
                moodCode = o.optString("moodCode", EmotionalMood.NEED_MOTIVATION.code),
                note = o.optString("note"),
                createdAtMillis = o.optLong("createdAtMillis", 0L)
            )
        }
    }.getOrDefault(emptyList())

    fun encodeSmallWins(items: List<SmallWinItem>): String {
        val arr = JSONArray()
        items.take(100).forEach { w ->
            arr.put(JSONObject().apply {
                put("id", w.id)
                put("title", w.title)
                put("dateKey", w.dateKey)
                put("completed", w.completed)
            })
        }
        return arr.toString()
    }

    fun decodeSmallWins(raw: String?): List<SmallWinItem> = runCatching {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            SmallWinItem(
                id = o.optString("id"),
                title = o.optString("title"),
                dateKey = o.optString("dateKey"),
                completed = o.optBoolean("completed", true)
            )
        }
    }.getOrDefault(emptyList())

    fun encodeFutureLetters(items: List<FutureSelfLetter>): String {
        val arr = JSONArray()
        items.take(40).forEach { l ->
            arr.put(JSONObject().apply {
                put("id", l.id)
                put("title", l.title)
                put("message", l.message)
                put("targetDateMillis", l.targetDateMillis)
                put("createdAtMillis", l.createdAtMillis)
            })
        }
        return arr.toString()
    }

    fun decodeFutureLetters(raw: String?): List<FutureSelfLetter> = runCatching {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            FutureSelfLetter(
                id = o.optString("id"),
                title = o.optString("title"),
                message = o.optString("message"),
                targetDateMillis = o.optLong("targetDateMillis", 0L),
                createdAtMillis = o.optLong("createdAtMillis", 0L)
            )
        }
    }.getOrDefault(emptyList())

    fun encodeContacts(items: List<TrustedSupportContact>): String {
        val arr = JSONArray()
        items.take(15).forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("relation", c.relation)
                put("phone", c.phone)
            })
        }
        return arr.toString()
    }

    fun decodeContacts(raw: String?): List<TrustedSupportContact> = runCatching {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            TrustedSupportContact(
                id = o.optString("id"),
                name = o.optString("name"),
                relation = o.optString("relation"),
                phone = o.optString("phone")
            )
        }
    }.getOrDefault(emptyList())

    fun encodeDisplayCounts(map: Map<String, Int>): String {
        val obj = JSONObject()
        map.entries.take(60).forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    fun decodeDisplayCounts(raw: String?): Map<String, Int> = runCatching {
        if (raw.isNullOrBlank()) return emptyMap()
        val obj = JSONObject(raw)
        val out = mutableMapOf<String, Int>()
        val it = obj.keys()
        while (it.hasNext()) {
            val k = it.next()
            out[k] = obj.optInt(k, 0)
        }
        out
    }.getOrDefault(emptyMap())
}
