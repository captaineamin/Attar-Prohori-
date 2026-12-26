package com.attarprohori.shared

/**
 * Target app group attached to a recurring focus/sleep block schedule.
 */
enum class ScheduleAppGroup(
    val code: String,
    val title: String,
    val targetPackages: Set<String>
) {
    SOCIAL_MEDIA(
        code = "SOCIAL_MEDIA",
        title = "Social Media Block",
        targetPackages = setOf(
            "com.instagram.android",
            "com.facebook.katana",
            "com.facebook.lite",
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill",
            "com.twitter.android",
            "com.snapchat.android",
            "com.reddit.frontpage"
        )
    ),
    SHORT_VIDEO(
        code = "SHORT_VIDEO",
        title = "Shorts, Reels & TikTok",
        targetPackages = setOf(
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill",
            "com.instagram.android"
        )
    ),
    GAMING(
        code = "GAMING",
        title = "Gaming & Streaming",
        targetPackages = setOf(
            "com.pubg.imobile",
            "com.tencent.ig",
            "com.dts.freefireth",
            "com.supercell.clashofclans",
            "com.roblox.client",
            "tv.twitch.android.app"
        )
    ),
    ALL_DISTRACTIONS(
        code = "ALL_DISTRACTIONS",
        title = "All Distracting Apps",
        targetPackages = setOf(
            "com.instagram.android",
            "com.facebook.katana",
            "com.facebook.lite",
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill",
            "com.twitter.android",
            "com.snapchat.android",
            "com.reddit.frontpage",
            "com.google.android.youtube",
            "com.pubg.imobile",
            "com.tencent.ig",
            "com.dts.freefireth",
            "com.roblox.client"
        )
    );

    companion object {
        fun fromCode(raw: String?): ScheduleAppGroup {
            return entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) }
                ?: SOCIAL_MEDIA
        }
    }
}

/**
 * Named recurring block schedule (e.g. "Deep Sleep", 10:00 PM -> 6:00 AM, Sun..Sat)
 * shared across Android, iOS, Windows, macOS, and Linux.
 *
 * `daysOfWeek`: 0 = Sunday, 1 = Monday, ..., 6 = Saturday.
 */
data class RecurringBlockSchedule(
    val id: String,
    val name: String,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val daysOfWeek: Set<Int> = setOf(0, 1, 2, 3, 4, 5, 6),
    val appGroup: ScheduleAppGroup = ScheduleAppGroup.SOCIAL_MEDIA,
    val enabled: Boolean = true
) {
    /** Duration in minutes handling overnight wrap-around (e.g. 22:00 -> 06:00 = 480 min). */
    val durationMinutes: Int
        get() {
            val s = startMinuteOfDay.coerceIn(0, 1439)
            val e = endMinuteOfDay.coerceIn(0, 1439)
            return if (e >= s) e - s else (1440 - s) + e
        }

    val isValidDuration: Boolean
        get() = durationMinutes >= MIN_DURATION_MINUTES && daysOfWeek.isNotEmpty()

    val isOvernight: Boolean
        get() = endMinuteOfDay < startMinuteOfDay

    val daysSummary: String
        get() = when {
            daysOfWeek.size == 7 -> "Daily"
            daysOfWeek == setOf(1, 2, 3, 4, 5) -> "Weekdays"
            daysOfWeek == setOf(0, 6) -> "Weekends"
            daysOfWeek.isEmpty() -> "No days"
            else -> "${daysOfWeek.size} days/week"
        }

    fun isActiveAt(dayOfWeekZeroSun: Int, minuteOfDay: Int): Boolean {
        if (!enabled || !isValidDuration) return false
        val day = dayOfWeekZeroSun.coerceIn(0, 6)
        val min = minuteOfDay.coerceIn(0, 1439)
        return if (!isOvernight) {
            day in daysOfWeek && min in startMinuteOfDay until endMinuteOfDay
        } else {
            val prevDay = (day + 6) % 7
            (day in daysOfWeek && min >= startMinuteOfDay) ||
                (prevDay in daysOfWeek && min < endMinuteOfDay)
        }
    }

    fun blocksPackage(packageName: String): Boolean {
        return packageName in appGroup.targetPackages
    }

    companion object {
        const val MIN_DURATION_MINUTES = 15

        fun defaultDeepSleep(): RecurringBlockSchedule = RecurringBlockSchedule(
            id = "sched_deep_sleep",
            name = "Deep Sleep",
            startMinuteOfDay = 22 * 60, // 10:00 PM
            endMinuteOfDay = 6 * 60,    // 6:00 AM
            daysOfWeek = setOf(0, 1, 2, 3, 4, 5, 6),
            appGroup = ScheduleAppGroup.SOCIAL_MEDIA,
            enabled = false
        )

        fun formatTime12h(minuteOfDay: Int): String {
            val safe = minuteOfDay.coerceIn(0, 1439)
            val hour24 = safe / 60
            val minute = safe % 60
            val suffix = if (hour24 >= 12) "PM" else "AM"
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            val minStr = if (minute < 10) "0$minute" else "$minute"
            return "$hour12:$minStr $suffix"
        }
    }
}
