package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import androidx.core.os.UserManagerCompat
import com.example.HikmatixApp
import com.example.MainActivity
import com.example.R
import com.example.data.local.GuardSettingsState
import com.example.ui.Routes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AttarFocusWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = readSettingsSafely(context)
                for (id in appWidgetIds) {
                    appWidgetManager.updateAppWidget(id, buildRemoteViews(context, settings))
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_QUICK_FOCUS_LOCK) {
            if (intent.`package` != context.packageName) return
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val app = context.applicationContext as? HikmatixApp
                    if (app != null && UserManagerCompat.isUserUnlocked(context) && app.ensureUnlockedStorageInitialized()) {
                        val repo = app.repository
                        val now = System.currentTimeMillis()
                        val snapshot = repo.getSettingsSnapshot()
                        if (snapshot.focusSessionEndMillis > now) {
                            repo.stopFocusSession()
                        } else {
                            repo.startFocusSession(
                                durationMinutes = 25,
                                label = "Widget Quick Focus (25m)",
                                selectedPackages = emptyList()
                            )
                        }
                        val updated = repo.getSettingsSnapshot()
                        pushUpdateToAll(context, updated)
                    }
                } finally {
                    pendingResult?.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_QUICK_FOCUS_LOCK = "com.example.widget.ACTION_QUICK_FOCUS_LOCK"

        private suspend fun readSettingsSafely(context: Context): GuardSettingsState {
            val app = context.applicationContext as? HikmatixApp ?: return GuardSettingsState()
            if (!UserManagerCompat.isUserUnlocked(context) || !app.ensureUnlockedStorageInitialized()) {
                return GuardSettingsState()
            }
            return runCatching { app.repository.getSettingsSnapshot() }.getOrDefault(GuardSettingsState())
        }

        fun buildRemoteViews(context: Context, settings: GuardSettingsState): RemoteViews {
            val now = System.currentTimeMillis()
            val streak = maxOf(settings.cleanStreakDays, settings.dailyChallengeStreak)
            val studiedMin = (settings.todayStudySeconds / 60).coerceAtLeast(0)
            val targetMin = settings.studyDailyTargetMinutes.coerceAtLeast(5)
            val progressPct = ((studiedMin.toFloat() / targetMin.toFloat()) * 100f).toInt().coerceIn(0, 100)
            val focusActive = settings.focusSessionEndMillis > now

            val views = RemoteViews(context.packageName, R.layout.widget_attar_focus)
            views.setTextViewText(
                R.id.widget_streak_text,
                "$streak-Day Clean Streak"
            )
            views.setTextViewText(
                R.id.widget_status_badge,
                when {
                    settings.isStrictModeActive(now) -> "STRICT ON"
                    focusActive -> "FOCUSING"
                    settings.effectiveProtectionEnabled -> "SHIELD ON"
                    else -> "PAUSED"
                }
            )
            views.setTextViewText(
                R.id.widget_study_text,
                "Today's Study: $studiedMin / $targetMin min"
            )
            views.setProgressBar(R.id.widget_study_progress, 100, progressPct, false)
            views.setTextViewText(
                R.id.widget_quick_focus_btn,
                if (focusActive) "Focus Active" else "Focus Mode"
            )

            val focusIntent = Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_START_ROUTE, Routes.FOCUS_MODE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val focusPi = PendingIntent.getActivity(
                context,
                401,
                focusIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_quick_focus_btn, focusPi)

            val homeIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val homePi = PendingIntent.getActivity(
                context,
                403,
                homeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, homePi)

            return views
        }

        private fun pushUpdateToAll(context: Context, settings: GuardSettingsState) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val comp = ComponentName(context, AttarFocusWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(comp)
            if (ids.isEmpty()) return
            val views = buildRemoteViews(context, settings)
            for (id in ids) {
                manager.updateAppWidget(id, views)
            }
        }

        fun requestRefresh(context: Context) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    val settings = readSettingsSafely(context)
                    pushUpdateToAll(context, settings)
                }
            }
        }

        fun canRequestPin(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val manager = context.getSystemService(AppWidgetManager::class.java) ?: return false
            return runCatching { manager.isRequestPinAppWidgetSupported }.getOrDefault(false)
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val manager = context.getSystemService(AppWidgetManager::class.java) ?: return false
            if (!runCatching { manager.isRequestPinAppWidgetSupported }.getOrDefault(false)) return false
            val provider = ComponentName(context, AttarFocusWidgetProvider::class.java)
            return runCatching { manager.requestPinAppWidget(provider, null, null) }.getOrDefault(false)
        }
    }
}
