package com.example.protection

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import com.example.data.local.AppUsageLogEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val icon: Drawable? = null
)

data class AppDailyUsageSummary(
    val packageName: String,
    val appName: String,
    val durationMinutes: Int,
    val launchCount: Int
)

object UsageStatsHelper {

    private val appNameCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun getInstalledLaunchableApps(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        val seen = HashSet<String>()
        val result = mutableListOf<InstalledAppInfo>()
        for (info in resolveInfos) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == context.packageName || !seen.add(pkg)) continue
            val label = info.loadLabel(pm).toString().ifBlank { pkg }
            appNameCache[pkg] = label
            val icon = runCatching { info.loadIcon(pm) }.getOrNull()
            result.add(InstalledAppInfo(packageName = pkg, appName = label, icon = icon))
        }
        return result.sortedBy { it.appName.lowercase() }
    }

    fun resolveAppName(context: Context, packageName: String): String {
        appNameCache[packageName]?.let { return it }
        val resolved = try {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        } catch (_: Exception) {
            packageName.substringAfterLast(".")
                .replaceFirstChar { it.uppercase() }
        }
        appNameCache[packageName] = resolved
        return resolved
    }

    fun getTodayDateKey(nowMillis: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))
    }

    fun getTodayStartMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun getUsageForDay(context: Context, dayOffset: Int = 0): List<AppDailyUsageSummary> {
        if (!PermissionHelper.isUsageStatsGranted(context)) return emptyList()
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return emptyList()

        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, -dayOffset)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val end = if (dayOffset == 0) now else (start + 86_400_000L).coerceAtMost(now)
        if (end <= start) return emptyList()

        val acc = computeWindowUsage(context, usm, start, end)
        if (acc.durationsMs.isNotEmpty() || acc.launches.isNotEmpty()) {
            return acc.durationsMs.keys.union(acc.launches.keys)
                .map { pkg ->
                    val mins = (acc.durationsMs[pkg]?.div(60_000L) ?: 0L).toInt()
                    val launches = acc.launches[pkg] ?: if (mins > 0) 1 else 0
                    AppDailyUsageSummary(
                        packageName = pkg,
                        appName = resolveAppName(context, pkg),
                        durationMinutes = mins,
                        launchCount = launches
                    )
                }
                .filter { it.durationMinutes > 0 || it.launchCount > 0 }
                .sortedByDescending { it.durationMinutes }
        }

        // Fallback when OS prunes older raw events beyond retention window
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
            .orEmpty()
            .filter { it.totalTimeInForeground > 0 }
        val merged = LinkedHashMap<String, Long>()
        for (s in stats) {
            val pkg = s.packageName ?: continue
            if (pkg == context.packageName) continue
            merged[pkg] = (merged[pkg] ?: 0L) + s.totalTimeInForeground
        }
        return merged.entries
            .map { (pkg, totalMs) ->
                val mins = (totalMs / 60_000L).toInt()
                AppDailyUsageSummary(
                    packageName = pkg,
                    appName = resolveAppName(context, pkg),
                    durationMinutes = mins,
                    launchCount = if (mins > 0) 1 else 0
                )
            }
            .filter { it.durationMinutes > 0 }
            .sortedByDescending { it.durationMinutes }
    }

    fun getWeeklyUsageBreakdown(context: Context): List<Pair<String, Int>> {
        val dayFmt = SimpleDateFormat("EEE", Locale.US)
        val now = System.currentTimeMillis()
        val dayStarts = LongArray(7)
        val dayLabels = Array(7) { "" }
        for (i in 0 until 7) {
            val offset = 6 - i
            val cal = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, -offset)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            dayStarts[i] = cal.timeInMillis
            dayLabels[i] = dayFmt.format(cal.time)
        }
        if (!PermissionHelper.isUsageStatsGranted(context)) {
            return dayLabels.map { it to 0 }
        }
        val usm = context.getSystemService(UsageStatsManager::class.java)
            ?: return dayLabels.map { it to 0 }

        val weekStart = dayStarts[0]
        val events = usm.queryEvents(weekStart, now)
        val dayMsTotals = aggregateWeeklyUsageEvents(
            events = events.toRawSequence(),
            ownPackageName = context.packageName,
            dayStarts = dayStarts,
            now = now
        )

        return (0 until 7).map { idx ->
            val eventMins = (dayMsTotals[idx] / 60_000L).toInt()
            val resolvedMins = if (eventMins > 0 || idx == 6) {
                eventMins
            } else {
                // Fallback for older pruned days where UsageStats summary is still retained
                val bStart = dayStarts[idx]
                val bEnd = dayStarts[idx + 1]
                val statsTotal = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, bStart, bEnd)
                    .orEmpty()
                    .filter { it.packageName != context.packageName && it.firstTimeStamp >= bStart - 3_600_000L }
                    .sumOf { it.totalTimeInForeground }
                (statsTotal / 60_000L).toInt().coerceAtMost(24 * 60)
            }
            dayLabels[idx] to resolvedMins
        }
    }

    fun getTodayMinutesForPackage(context: Context, packageName: String): Int {
        if (!PermissionHelper.isUsageStatsGranted(context)) return 0
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return 0
        val start = getTodayStartMillis()
        val end = System.currentTimeMillis()
        val acc = computeWindowUsage(context, usm, start, end, onlyPackage = packageName)
        val eventMs = acc.durationsMs[packageName] ?: 0L
        return (eventMs / 60_000L).toInt()
    }

    private const val EVENT_SCREEN_NON_INTERACTIVE = 16
    private const val EVENT_KEYGUARD_SHOWN = 17
    private const val EVENT_DEVICE_SHUTDOWN = 26
    private const val MAX_UNCLOSED_TAIL_MS = 15L * 60_000L

    internal data class RawUsageEvent(
        val packageName: String,
        val eventType: Int,
        val timeStamp: Long
    )

    internal data class WindowUsageAccumulator(
        val durationsMs: Map<String, Long>,
        val launches: Map<String, Int>
    )

    private fun UsageEvents?.toRawSequence(): Sequence<RawUsageEvent> = sequence {
        val raw = this@toRawSequence ?: return@sequence
        val event = UsageEvents.Event()
        while (raw.hasNextEvent()) {
            raw.getNextEvent(event)
            val pkg = event.packageName ?: ""
            yield(
                RawUsageEvent(
                    packageName = pkg,
                    eventType = event.eventType,
                    timeStamp = event.timeStamp
                )
            )
        }
    }

    private fun isForegroundStart(eventType: Int): Boolean {
        @Suppress("DEPRECATION")
        return eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
            eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
    }

    private fun isForegroundEnd(eventType: Int): Boolean {
        @Suppress("DEPRECATION")
        return eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
            eventType == UsageEvents.Event.MOVE_TO_BACKGROUND ||
            eventType == UsageEvents.Event.ACTIVITY_STOPPED
    }

    private fun isSessionBreakEvent(eventType: Int): Boolean {
        return eventType == EVENT_SCREEN_NON_INTERACTIVE ||
            eventType == EVENT_KEYGUARD_SHOWN ||
            eventType == EVENT_DEVICE_SHUTDOWN
    }

    internal fun aggregateWindowUsageEvents(
        events: Sequence<RawUsageEvent>,
        ownPackageName: String,
        start: Long,
        end: Long,
        onlyPackage: String? = null
    ): WindowUsageAccumulator {
        val durations = HashMap<String, Long>()
        val launches = HashMap<String, Int>()
        if (end <= start) return WindowUsageAccumulator(durations, launches)

        var currentPkg: String? = null
        var currentStart = 0L

        fun closeCurrent(untilMs: Long) {
            val pkg = currentPkg ?: return
            val clampedEnd = untilMs.coerceIn(start, end)
            val clampedStart = currentStart.coerceAtLeast(start)
            if (clampedEnd > clampedStart && pkg != ownPackageName && (onlyPackage == null || pkg == onlyPackage)) {
                durations[pkg] = (durations[pkg] ?: 0L) + (clampedEnd - clampedStart)
            }
            currentPkg = null
            currentStart = 0L
        }

        for (ev in events) {
            val ts = ev.timeStamp.coerceIn(start, end)
            when {
                isSessionBreakEvent(ev.eventType) -> closeCurrent(ts)
                isForegroundStart(ev.eventType) && ev.packageName.isNotEmpty() -> {
                    if (currentPkg != null && currentPkg != ev.packageName) {
                        closeCurrent(ts)
                    }
                    if (currentPkg != ev.packageName) {
                        currentPkg = ev.packageName
                        currentStart = ts
                        if (ev.packageName != ownPackageName && (onlyPackage == null || ev.packageName == onlyPackage)) {
                            launches[ev.packageName] = (launches[ev.packageName] ?: 0) + 1
                        }
                    }
                }
                isForegroundEnd(ev.eventType) && ev.packageName.isNotEmpty() -> {
                    if (currentPkg == ev.packageName) {
                        closeCurrent(ts)
                    }
                }
            }
        }

        if (currentPkg != null) {
            closeCurrent(minOf(end, currentStart + MAX_UNCLOSED_TAIL_MS))
        }
        return WindowUsageAccumulator(durations, launches)
    }

    internal fun aggregateWeeklyUsageEvents(
        events: Sequence<RawUsageEvent>,
        ownPackageName: String,
        dayStarts: LongArray,
        now: Long
    ): LongArray {
        val dayMsTotals = LongArray(dayStarts.size)
        if (dayStarts.isEmpty()) return dayMsTotals
        val weekStart = dayStarts[0]
        if (now <= weekStart) return dayMsTotals

        var currentPkg: String? = null
        var currentStart = 0L

        fun addInterval(fromMs: Long, toMs: Long) {
            val clampedStart = fromMs.coerceAtLeast(weekStart)
            val clampedEnd = toMs.coerceAtMost(now)
            if (clampedEnd <= clampedStart) return
            for (idx in dayStarts.indices) {
                val bucketStart = dayStarts[idx]
                val bucketEnd = if (idx < dayStarts.lastIndex) dayStarts[idx + 1] else now
                val overlapStart = maxOf(clampedStart, bucketStart)
                val overlapEnd = minOf(clampedEnd, bucketEnd)
                if (overlapEnd > overlapStart) {
                    dayMsTotals[idx] += (overlapEnd - overlapStart)
                }
            }
        }

        fun closeCurrent(untilMs: Long) {
            val pkg = currentPkg ?: return
            if (pkg != ownPackageName) {
                addInterval(currentStart, untilMs)
            }
            currentPkg = null
            currentStart = 0L
        }

        for (ev in events) {
            val ts = ev.timeStamp.coerceIn(weekStart, now)
            when {
                isSessionBreakEvent(ev.eventType) -> closeCurrent(ts)
                isForegroundStart(ev.eventType) && ev.packageName.isNotEmpty() -> {
                    if (currentPkg != null && currentPkg != ev.packageName) {
                        closeCurrent(ts)
                    }
                    if (currentPkg != ev.packageName) {
                        currentPkg = ev.packageName
                        currentStart = ts
                    }
                }
                isForegroundEnd(ev.eventType) && ev.packageName.isNotEmpty() -> {
                    if (currentPkg == ev.packageName) {
                        closeCurrent(ts)
                    }
                }
            }
        }

        if (currentPkg != null) {
            closeCurrent(minOf(now, currentStart + MAX_UNCLOSED_TAIL_MS))
        }
        return dayMsTotals
    }

    private fun computeWindowUsage(
        context: Context,
        usm: UsageStatsManager,
        start: Long,
        end: Long,
        onlyPackage: String? = null
    ): WindowUsageAccumulator {
        val events = usm.queryEvents(start, end)
        return aggregateWindowUsageEvents(
            events = events.toRawSequence(),
            ownPackageName = context.packageName,
            start = start,
            end = end,
            onlyPackage = onlyPackage
        )
    }

    fun toRoomLogs(dateKey: String, summaries: List<AppDailyUsageSummary>): List<AppUsageLogEntity> {
        return summaries.map {
            AppUsageLogEntity(
                dateKey = dateKey,
                packageName = it.packageName,
                appName = it.appName,
                durationMinutes = it.durationMinutes,
                launchCount = it.launchCount
            )
        }
    }
}
