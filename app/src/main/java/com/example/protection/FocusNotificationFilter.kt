package com.example.protection

import android.app.Notification
import com.example.data.local.GuardSettingsState
import com.example.engine.AdultFilterEngine
import java.util.Calendar

object FocusNotificationFilter {

    private val exemptDialerAndSmsPackages: Set<String> = setOf(
        "com.android.dialer",
        "com.google.android.dialer",
        "com.samsung.android.dialer",
        "com.miui.dialer",
        "com.android.incallui",
        "com.android.server.telecom",
        "com.android.contacts",
        "com.google.android.contacts",
        "com.samsung.android.app.contacts",
        "com.miui.contacts",
        "com.google.android.apps.messaging",
        "com.android.mms",
        "com.samsung.android.messaging"
    )

    private val exemptSystemPackages: Set<String> = setOf(
        "android",
        "com.android.systemui",
        "com.android.phone",
        "com.android.providers.downloads",
        "com.google.android.deskclock",
        "com.android.deskclock",
        "com.sec.android.app.clockpackage"
    )

    private val videoPackages: Set<String> = setOf(
        "com.google.android.youtube",
        "com.google.android.apps.youtube.kids",
        "app.revanced.android.youtube",
        "com.vanced.android.youtube",
        "com.zhiliaoapp.musically",
        "com.zhiliaoapp.musically.go",
        "com.ss.android.ugc.trill",
        "video.like",
        "com.kwai.video",
        "tv.twitch.android.app",
        "com.netflix.mediaclient"
    )

    fun isFocusModeBatchingActive(
        settings: GuardSettingsState,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (settings.focusSessionEndMillis > nowMillis) return true

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        if (settings.nightCurfewEnabled &&
            AdultFilterEngine.isWithinNightCurfewWindow(
                nowMinuteOfDay = nowMin,
                startMinute = settings.nightCurfewStartMinute,
                endMinute = settings.nightCurfewEndMinute
            )
        ) {
            return true
        }

        if (settings.studyLockEnabled) {
            val targetSec = settings.studyDailyTargetMinutes.coerceAtLeast(5) * 60
            val goalCompleted = settings.todayStudySeconds >= targetSec
            if (!goalCompleted && isStudyWindowActive(settings, nowMin)) {
                return true
            }
        }
        return false
    }

    private fun isStudyWindowActive(settings: GuardSettingsState, minuteOfDay: Int): Boolean {
        if (settings.studyScheduleAllDay) return true
        val start = settings.studyWindowStartMinute.coerceIn(0, 1439)
        val end = settings.studyWindowEndMinute.coerceIn(0, 1439)
        return when {
            start == end -> true
            start < end -> minuteOfDay in start until end
            else -> minuteOfDay >= start || minuteOfDay < end
        }
    }

    fun activeSessionLabel(
        settings: GuardSettingsState,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        if (settings.focusSessionEndMillis > nowMillis) {
            return settings.focusSessionLabel.ifBlank { "Focus Session" }
        }
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        if (settings.nightCurfewEnabled &&
            AdultFilterEngine.isWithinNightCurfewWindow(
                nowMinuteOfDay = nowMin,
                startMinute = settings.nightCurfewStartMinute,
                endMinute = settings.nightCurfewEndMinute
            )
        ) {
            return "Night Curfew"
        }
        return "Study Lock"
    }

    fun isExemptCommunicationOrSystem(
        packageName: String,
        category: String?,
        isOngoing: Boolean,
        isClearable: Boolean,
        settings: GuardSettingsState,
        ownPackageName: String = "com.aistudio.hikmatixguard.hxqmpv"
    ): Boolean {
        if (packageName.isBlank()) return true
        if (packageName == ownPackageName || packageName.startsWith("com.aistudio.hikmatixguard")) return true
        if (isOngoing || !isClearable) return true

        if (category == Notification.CATEGORY_CALL ||
            category == Notification.CATEGORY_MESSAGE ||
            category == Notification.CATEGORY_ALARM ||
            category == Notification.CATEGORY_SYSTEM
        ) {
            return true
        }

        val lower = packageName.lowercase()
        if (packageName in exemptDialerAndSmsPackages || packageName in exemptSystemPackages) {
            return true
        }
        if (lower.contains("dialer") ||
            lower.contains("telecom") ||
            lower.contains("incallui") ||
            lower.contains("contacts") ||
            lower.contains("messaging") ||
            lower.contains(".mms") ||
            lower.contains("deskclock") ||
            lower.contains("alarm")
        ) {
            return true
        }
        if (packageName in settings.allowedCommPackages) {
            return true
        }
        return false
    }

    fun shouldBatchNotification(
        packageName: String,
        category: String?,
        isOngoing: Boolean,
        isClearable: Boolean,
        settings: GuardSettingsState,
        nowMillis: Long = System.currentTimeMillis(),
        ownPackageName: String = "com.aistudio.hikmatixguard.hxqmpv"
    ): Boolean {
        if (!isFocusModeBatchingActive(settings, nowMillis)) return false
        if (isExemptCommunicationOrSystem(
                packageName = packageName,
                category = category,
                isOngoing = isOngoing,
                isClearable = isClearable,
                settings = settings,
                ownPackageName = ownPackageName
            )
        ) {
            return false
        }
        return true
    }

    fun classifyCategory(packageName: String, category: String?): String {
        val lower = packageName.lowercase()
        return when {
            packageName in videoPackages || lower.contains("youtube") || lower.contains("musically") || lower.contains("tiktok") -> "VIDEO"
            AdultFilterEngine.isSocialOrYouTubeApp(packageName) || category == Notification.CATEGORY_SOCIAL -> "SOCIAL"
            lower.contains("game") || lower.contains("pubg") || lower.contains("freefire") ||
                lower.contains("supercell") || lower.contains("roblox") || lower.contains("minecraft") -> "GAME"
            else -> "OTHER"
        }
    }
}
