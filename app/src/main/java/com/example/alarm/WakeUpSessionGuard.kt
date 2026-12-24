package com.example.alarm

import android.content.Context

/**
 * Process-wide + synchronously persisted guard preventing verified-dismissed alarms from
 * re-triggering during asynchronous DataStore clearance, foreground-service teardown,
 * or Activity transitions.
 */
object WakeUpSessionGuard {

    const val DISMISS_COOLDOWN_MS = 30_000L
    private const val PREFS_NAME = "wakeup_sync_guard"
    private const val KEY_IS_DISMISSED = "is_dismissed"
    private const val KEY_DISMISSED_AT_WALL = "dismissed_at_wall"
    private const val KEY_DISMISSED_IDS = "dismissed_ids"
    private const val PERSISTED_COOLDOWN_MS = 45_000L

    @Volatile
    private var dismissedAlarmId: Int = Int.MIN_VALUE

    @Volatile
    private var dismissedAltAlarmId: Int = Int.MIN_VALUE

    @Volatile
    private var dismissedAtElapsedMs: Long = 0L

    fun monotonicNowMs(): Long = System.nanoTime() / 1_000_000L

    fun markWakeUpActive(context: Context, alarmId: Int = -1) {
        clearDismissalForNewTrigger(context)
    }

    fun markVerifiedDismissed(
        alarmId: Int,
        nowElapsedMs: Long = monotonicNowMs()
    ) {
        markVerifiedDismissed(
            context = null,
            alarmId = alarmId,
            altAlarmId = -1,
            nowElapsedMs = nowElapsedMs
        )
    }

    fun markVerifiedDismissed(
        context: Context?,
        alarmId: Int,
        altAlarmId: Int = -1,
        nowElapsedMs: Long = monotonicNowMs()
    ) {
        dismissedAlarmId = alarmId
        dismissedAltAlarmId = altAlarmId
        dismissedAtElapsedMs = nowElapsedMs

        if (context != null) {
            val idsCsv = listOf(alarmId, altAlarmId)
                .filter { it > 0 }
                .distinct()
                .joinToString(",")
            runCatching {
                context.applicationContext
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(KEY_IS_DISMISSED, true)
                    .putLong(KEY_DISMISSED_AT_WALL, System.currentTimeMillis())
                    .putString(KEY_DISMISSED_IDS, idsCsv)
                    .commit()
            }
        }
    }

    fun clearDismissalForNewTrigger() {
        clearDismissalForNewTrigger(context = null)
    }

    fun clearDismissalForNewTrigger(context: Context?) {
        dismissedAlarmId = Int.MIN_VALUE
        dismissedAltAlarmId = Int.MIN_VALUE
        dismissedAtElapsedMs = 0L

        if (context != null) {
            runCatching {
                context.applicationContext
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(KEY_IS_DISMISSED, false)
                    .putLong(KEY_DISMISSED_AT_WALL, 0L)
                    .remove(KEY_DISMISSED_IDS)
                    .commit()
            }
        }
    }

    fun isRecentlyDismissed(
        alarmId: Int? = null,
        nowElapsedMs: Long = monotonicNowMs()
    ): Boolean {
        val dismissedAt = dismissedAtElapsedMs
        if (dismissedAt <= 0L) return false
        val elapsed = nowElapsedMs - dismissedAt
        if (elapsed < 0L || elapsed > DISMISS_COOLDOWN_MS) {
            return false
        }
        if (alarmId == null || alarmId <= 0) {
            return true
        }
        val primaryValid = dismissedAlarmId > 0
        val altValid = dismissedAltAlarmId > 0
        if (!primaryValid && !altValid) {
            return true
        }
        return (primaryValid && alarmId == dismissedAlarmId) ||
            (altValid && alarmId == dismissedAltAlarmId)
    }

    fun isRecentlyDismissed(
        context: Context,
        alarmId: Int? = null,
        nowElapsedMs: Long = monotonicNowMs()
    ): Boolean {
        if (isRecentlyDismissed(alarmId = alarmId, nowElapsedMs = nowElapsedMs)) {
            return true
        }
        val prefs = runCatching {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }.getOrNull() ?: return false

        if (!prefs.getBoolean(KEY_IS_DISMISSED, false)) return false
        val dismissedWall = prefs.getLong(KEY_DISMISSED_AT_WALL, 0L)
        if (dismissedWall <= 0L) return false
        val elapsedWall = System.currentTimeMillis() - dismissedWall
        if (elapsedWall < 0L || elapsedWall > PERSISTED_COOLDOWN_MS) {
            return false
        }
        if (alarmId == null || alarmId <= 0) return true
        val ids = prefs.getString(KEY_DISMISSED_IDS, "").orEmpty()
            .split(',')
            .mapNotNull { it.toIntOrNull() }
            .filter { it > 0 }
        return ids.isEmpty() || alarmId in ids
    }
}
