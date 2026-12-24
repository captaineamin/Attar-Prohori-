package com.example.soldier

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.HikmatixApp
import com.example.data.local.GuardSettingsState
import java.util.Calendar
import java.util.TimeZone

enum class SilenceTransitionType {
    ENTER_SILENT,
    EXIT_SILENT
}

data class PrayerSilenceWindow(
    val waqt: PrayerWaqt,
    val enabled: Boolean,
    val waqtStartLabel: String,
    val waqtEndLabel: String,
    val silenceStartMillis: Long,
    val silenceEndMillis: Long,
    val startOffsetMinutes: Int,
    val durationMinutes: Int,
    val waqtStartMillis: Long = 0L,
    val waqtEndMillis: Long = 0L
)

data class SilenceTransition(
    val type: SilenceTransitionType,
    val triggerAtMillis: Long,
    val waqt: PrayerWaqt,
    val isCurrentlyInSilentWindow: Boolean
)

object PrayerSilenceScheduler {

    private const val REQUEST_CODE_PRAYER_SILENCE = 41077
    const val EXTRA_SILENCE_ACTION = "extra_silence_action"
    const val ACTION_ENTER_SILENT = "ENTER_SILENT"
    const val ACTION_EXIT_SILENT = "EXIT_SILENT"

    fun resolveWaqtSilenceWindowsForDate(
        cal: Calendar,
        schedule: AnnualPrayerSchedule,
        settings: GuardSettingsState
    ): List<PrayerSilenceWindow> {
        val tz = schedule.resolveTimeZone()
        val dayKey = PrayerTimeEngine.formatDateKey(cal)
        val dayTimes = PrayerTimeEngine.resolveDayTimes(schedule, cal)
        val tomCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        val tomTimes = PrayerTimeEngine.resolveDayTimes(schedule, tomCal)

        val tFajr = PrayerTimeEngine.timeToEpochMillis(tz, dayKey, dayTimes.fajr)
        val tSunrise = PrayerTimeEngine.timeToEpochMillis(tz, dayKey, dayTimes.sunrise)
        val tDhuhr = PrayerTimeEngine.timeToEpochMillis(tz, dayKey, dayTimes.dhuhr)
        val tAsr = PrayerTimeEngine.timeToEpochMillis(tz, dayKey, dayTimes.asr)
        val tMaghrib = PrayerTimeEngine.timeToEpochMillis(tz, dayKey, dayTimes.maghrib)
        val tIsha = PrayerTimeEngine.timeToEpochMillis(tz, dayKey, dayTimes.isha)
        val tomFajr = PrayerTimeEngine.timeToEpochMillis(tz, tomTimes.dateKey, tomTimes.fajr)
        val tIshaEnd = PrayerTimeEngine.computeIshaEndMillis(tz, dayTimes, tIsha, tomFajr)

        data class RawWaqt(val waqt: PrayerWaqt, val startStr: String, val endStr: String, val startMs: Long, val endMs: Long)
        val raw = listOf(
            RawWaqt(PrayerWaqt.FAJR, dayTimes.fajr, dayTimes.sunrise, tFajr, tSunrise),
            RawWaqt(PrayerWaqt.DHUHR, dayTimes.dhuhr, dayTimes.asr, tDhuhr, tAsr),
            RawWaqt(PrayerWaqt.ASR, dayTimes.asr, dayTimes.maghrib, tAsr, tMaghrib),
            RawWaqt(PrayerWaqt.MAGHRIB, dayTimes.maghrib, dayTimes.isha, tMaghrib, tIsha),
            RawWaqt(PrayerWaqt.ISHA, dayTimes.isha, tomTimes.fajr, tIsha, tIshaEnd)
        )

        return raw.map { item ->
            val startOffsetMin = settings.getPrayerSilenceStartOffsetMinutes(item.waqt)
            val durationMin = settings.getPrayerSilenceDurationMinutes(item.waqt)
            val silenceStart = item.startMs + startOffsetMin * 60_000L
            val silenceEnd = (silenceStart + durationMin * 60_000L).coerceAtLeast(silenceStart + 60_000L)
            PrayerSilenceWindow(
                waqt = item.waqt,
                enabled = settings.isPrayerWaqtSilenceEnabled(item.waqt),
                waqtStartLabel = PrayerTimeEngine.format12Hour(item.startStr),
                waqtEndLabel = PrayerTimeEngine.format12Hour(item.endStr),
                silenceStartMillis = silenceStart,
                silenceEndMillis = silenceEnd,
                startOffsetMinutes = startOffsetMin,
                durationMinutes = durationMin,
                waqtStartMillis = item.startMs,
                waqtEndMillis = item.endMs
            )
        }
    }

    fun computeNextTransition(
        nowMillis: Long,
        schedule: AnnualPrayerSchedule,
        settings: GuardSettingsState
    ): SilenceTransition? {
        if (!settings.prayerSilenceEnabled) return null
        val tz = schedule.resolveTimeZone()

        val candidateWindows = ArrayList<PrayerSilenceWindow>(15)
        for (offset in -1..1) {
            val cal = Calendar.getInstance(tz).apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_MONTH, offset)
            }
            candidateWindows.addAll(
                resolveWaqtSilenceWindowsForDate(cal, schedule, settings).filter { it.enabled }
            )
        }

        val activeWindow = candidateWindows.firstOrNull {
            nowMillis in it.silenceStartMillis until it.silenceEndMillis
        }
        if (activeWindow != null) {
            return SilenceTransition(
                type = SilenceTransitionType.EXIT_SILENT,
                triggerAtMillis = activeWindow.silenceEndMillis,
                waqt = activeWindow.waqt,
                isCurrentlyInSilentWindow = true
            )
        }

        val upcoming = candidateWindows
            .filter { it.silenceStartMillis > nowMillis }
            .minByOrNull { it.silenceStartMillis }
            ?: return null

        return SilenceTransition(
            type = SilenceTransitionType.ENTER_SILENT,
            triggerAtMillis = upcoming.silenceStartMillis,
            waqt = upcoming.waqt,
            isCurrentlyInSilentWindow = false
        )
    }

    suspend fun scheduleNext(context: Context) {
        val app = context.applicationContext as? HikmatixApp ?: return
        val settings = app.repository.getSettingsSnapshot()
        cancelScheduled(context)

        if (!settings.prayerSilenceEnabled) {
            restorePreviousFilterIfSaved(context, app, settings.prayerSilencePreviousFilter)
            return
        }

        val schedule = resolveSchedule(context, settings)
        val now = System.currentTimeMillis()
        val next = computeNextTransition(now, schedule, settings) ?: return

        if (next.isCurrentlyInSilentWindow) {
            enterSilentMode(context, app, settings.prayerSilencePreviousFilter)
        } else {
            restorePreviousFilterIfSaved(context, app, settings.prayerSilencePreviousFilter)
        }

        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = createPendingIntent(context, next.type)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        try {
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.triggerAtMillis, pending)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.triggerAtMillis, pending)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.triggerAtMillis, pending)
        }
    }

    fun cancelScheduled(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, PrayerSilenceReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_PRAYER_SILENCE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pending)
    }

    suspend fun enterSilentMode(context: Context, app: HikmatixApp, currentSavedPrevFilter: Int) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (!nm.isNotificationPolicyAccessGranted) return
        if (currentSavedPrevFilter == -1) {
            app.repository.savePrayerSilencePreviousFilter(nm.currentInterruptionFilter)
        }
        if (nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALARMS) {
            runCatching { nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS) }
        }
    }

    suspend fun restorePreviousFilterIfSaved(
        context: Context,
        app: HikmatixApp,
        savedPrevFilter: Int
    ) {
        if (savedPrevFilter == -1) return
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm != null && nm.isNotificationPolicyAccessGranted) {
            val targetFilter = when (savedPrevFilter) {
                NotificationManager.INTERRUPTION_FILTER_ALL,
                NotificationManager.INTERRUPTION_FILTER_PRIORITY,
                NotificationManager.INTERRUPTION_FILTER_ALARMS,
                NotificationManager.INTERRUPTION_FILTER_NONE -> savedPrevFilter
                else -> NotificationManager.INTERRUPTION_FILTER_ALL
            }
            runCatching { nm.setInterruptionFilter(targetFilter) }
        }
        app.repository.savePrayerSilencePreviousFilter(-1)
    }

    fun resolveSchedule(context: Context, settings: GuardSettingsState): AnnualPrayerSchedule {
        val madhab = PrayerMadhab.fromName(settings.soldierMadhab)
        val year = PrayerTimeEngine.currentYear()
        val effMethod = PrayerTimeEngine.effectiveMethodId(settings.soldierMethodId, madhab)
        val loaded = SoldierScheduleStore.load(context)
        if (
            loaded != null &&
            loaded.year == year &&
            loaded.madhab == madhab &&
            loaded.methodId == effMethod &&
            loaded.city.equals(settings.soldierCity, ignoreCase = true)
        ) {
            return loaded
        }
        return PrayerTimeEngine.calculateAnnualScheduleOffline(
            year = year,
            city = settings.soldierCity,
            country = settings.soldierCountry,
            countryCode = settings.soldierCountryCode,
            latitude = settings.soldierLatitude,
            longitude = settings.soldierLongitude,
            timezoneId = settings.soldierTimezoneId,
            methodId = settings.soldierMethodId,
            madhab = madhab
        )
    }

    private fun createPendingIntent(context: Context, type: SilenceTransitionType): PendingIntent {
        val intent = Intent(context, PrayerSilenceReceiver::class.java).apply {
            putExtra(
                EXTRA_SILENCE_ACTION,
                if (type == SilenceTransitionType.ENTER_SILENT) ACTION_ENTER_SILENT else ACTION_EXIT_SILENT
            )
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_PRAYER_SILENCE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
