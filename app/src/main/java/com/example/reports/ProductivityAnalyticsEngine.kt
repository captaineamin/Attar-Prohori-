package com.example.reports

import com.example.data.local.AppUsageLogEntity
import com.example.data.local.BatchedNotificationEntity
import com.example.data.local.GuardSettingsState
import com.example.data.local.MathPracticeRecordEntity
import com.example.data.local.ProtectionEventEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DailyProductivityPoint(
    val dayIndex: Int,
    val dateKey: String,
    val shortDateLabel: String,
    val dayNumberLabel: String,
    val studyMinutes: Int,
    val mathSolvedCount: Int,
    val blocksPrevented: Int,
    val alertsBatched: Int,
    val screenTimeMinutes: Int,
    val productivityScore: Int,
    val focusStreakActive: Boolean,
    val streakDayNumber: Int
)

data class ThirtyDayAnalyticsSummary(
    val days: List<DailyProductivityPoint>,
    val activeFocusDaysCount: Int,
    val currentStreakDays: Int,
    val bestStreakInWindow: Int,
    val totalStudyMinutes30d: Int,
    val totalBlocksPrevented30d: Int,
    val totalMathSolved30d: Int,
    val totalAlertsBatched30d: Int,
    val averageProductivityScore: Int,
    val peakDay: DailyProductivityPoint?
)

object ProductivityAnalyticsEngine {

    const val WINDOW_DAYS = 30

    fun buildThirtyDayDashboard(
        settings: GuardSettingsState,
        events: List<ProtectionEventEntity>,
        mathRecords: List<MathPracticeRecordEntity>,
        batchedNotifications: List<BatchedNotificationEntity>,
        usageLogs: List<AppUsageLogEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): ThirtyDayAnalyticsSummary {
        val dateKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val shortDateFmt = SimpleDateFormat("MMM d", Locale.US)
        val dayNumFmt = SimpleDateFormat("d", Locale.US)

        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val orderedDateKeys = ArrayList<String>(WINDOW_DAYS)
        val shortDateMap = HashMap<String, String>(WINDOW_DAYS)
        val dayNumberMap = HashMap<String, String>(WINDOW_DAYS)

        for (offset in (WINDOW_DAYS - 1) downTo 0) {
            val dayCal = (cal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            val d = dayCal.time
            val key = dateKeyFmt.format(d)
            orderedDateKeys.add(key)
            shortDateMap[key] = shortDateFmt.format(d)
            dayNumberMap[key] = dayNumFmt.format(d)
        }
        val todayKey = orderedDateKeys.last()

        val studySecByDay = HashMap<String, Int>()
        for (entry in settings.studyLogs) {
            val k = entry.dateKey
            if (k in shortDateMap) {
                studySecByDay[k] = (studySecByDay[k] ?: 0) + entry.durationSeconds.coerceAtLeast(0)
            }
        }
        if (settings.todayStudyDateKey.isBlank() || settings.todayStudyDateKey == todayKey) {
            val existingToday = studySecByDay[todayKey] ?: 0
            studySecByDay[todayKey] = maxOf(existingToday, settings.todayStudySeconds.coerceAtLeast(0))
        }

        val blocksByDay = HashMap<String, Int>()
        for (evt in events) {
            val k = dateKeyFmt.format(Date(evt.timestampMillis))
            if (k in shortDateMap) {
                blocksByDay[k] = (blocksByDay[k] ?: 0) + 1
            }
        }

        val mathByDay = HashMap<String, Int>()
        for (rec in mathRecords) {
            val k = dateKeyFmt.format(Date(rec.timestampMillis))
            if (k in shortDateMap) {
                mathByDay[k] = (mathByDay[k] ?: 0) + rec.correctCount.coerceAtLeast(0)
            }
        }

        val batchedByDay = HashMap<String, Int>()
        for (item in batchedNotifications) {
            val k = dateKeyFmt.format(Date(item.receivedAtMillis))
            if (k in shortDateMap) {
                batchedByDay[k] = (batchedByDay[k] ?: 0) + 1
            }
        }

        val screenMinByDay = HashMap<String, Int>()
        for (log in usageLogs) {
            val k = log.dateKey
            if (k in shortDateMap) {
                screenMinByDay[k] = (screenMinByDay[k] ?: 0) + log.durationMinutes.coerceAtLeast(0)
            }
        }

        val targetMinutes = settings.studyDailyTargetMinutes.coerceAtLeast(15)
        val cleanStreakWindowStartIndex = (WINDOW_DAYS - settings.cleanStreakDays.coerceAtLeast(0))
            .coerceIn(0, WINDOW_DAYS)

        var runningStreak = 0
        var bestStreakInWindow = 0
        val points = ArrayList<DailyProductivityPoint>(WINDOW_DAYS)

        orderedDateKeys.forEachIndexed { index, key ->
            val studyMin = (studySecByDay[key] ?: 0) / 60
            val mathCount = mathByDay[key] ?: 0
            val blocksCount = blocksByDay[key] ?: 0
            val batchedCount = batchedByDay[key] ?: 0
            val screenMin = screenMinByDay[key] ?: 0

            val withinCleanStreak = index >= cleanStreakWindowStartIndex && settings.cleanStreakDays > 0
            val hasDirectActivity = studyMin > 0 || mathCount > 0 || batchedCount > 0
            val focusActive = withinCleanStreak || hasDirectActivity

            if (focusActive) {
                runningStreak += 1
                if (runningStreak > bestStreakInWindow) {
                    bestStreakInWindow = runningStreak
                }
            } else {
                runningStreak = 0
            }

            // Composite daily productivity score (0..100) from real recorded signals
            val studyRatio = (studyMin.toFloat() / targetMinutes.toFloat()).coerceIn(0f, 1f)
            val studyPoints = (studyRatio * 50f).toInt()
            val mathPoints = (mathCount * 4).coerceAtMost(20)
            val focusHabitPoints = (batchedCount * 2).coerceAtMost(10)
            val cleanDayPoints = if (withinCleanStreak) 20 else if (hasDirectActivity) 10 else 0
            val rawScore = (studyPoints + mathPoints + focusHabitPoints + cleanDayPoints).coerceIn(0, 100)

            points.add(
                DailyProductivityPoint(
                    dayIndex = index,
                    dateKey = key,
                    shortDateLabel = shortDateMap[key] ?: key,
                    dayNumberLabel = dayNumberMap[key] ?: "",
                    studyMinutes = studyMin,
                    mathSolvedCount = mathCount,
                    blocksPrevented = blocksCount,
                    alertsBatched = batchedCount,
                    screenTimeMinutes = screenMin,
                    productivityScore = rawScore,
                    focusStreakActive = focusActive,
                    streakDayNumber = if (focusActive) runningStreak else 0
                )
            )
        }

        val activeCount = points.count { it.focusStreakActive }
        val totalStudy = points.sumOf { it.studyMinutes }
        val totalBlocks = points.sumOf { it.blocksPrevented }
        val totalMath = points.sumOf { it.mathSolvedCount }
        val totalBatched = points.sumOf { it.alertsBatched }
        val activeScores = points.filter { it.productivityScore > 0 }
        val avgScore = if (activeScores.isNotEmpty()) {
            activeScores.sumOf { it.productivityScore } / activeScores.size
        } else {
            0
        }
        val peak = points.maxByOrNull { it.productivityScore * 1000 + it.studyMinutes }
            ?.takeIf { it.productivityScore > 0 || it.studyMinutes > 0 }

        val effectiveCurrentStreak = maxOf(runningStreak, settings.cleanStreakDays, settings.dailyChallengeStreak)

        return ThirtyDayAnalyticsSummary(
            days = points,
            activeFocusDaysCount = activeCount,
            currentStreakDays = effectiveCurrentStreak,
            bestStreakInWindow = maxOf(bestStreakInWindow, settings.cleanStreakDays.coerceAtMost(WINDOW_DAYS)),
            totalStudyMinutes30d = totalStudy,
            totalBlocksPrevented30d = totalBlocks,
            totalMathSolved30d = totalMath,
            totalAlertsBatched30d = totalBatched,
            averageProductivityScore = avgScore,
            peakDay = peak
        )
    }
}
