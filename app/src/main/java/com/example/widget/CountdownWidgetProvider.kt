package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

/**
 * Golden Era home-screen Countdown Widget.
 * Allows users to pin ANY countdown (Exam, Goal, Project, Ramadan, Event, Custom)
 * from Study Lock directly onto the Android launcher with zero database unlock delay.
 */
class CountdownWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val state = readPinned(context)
        appWidgetIds.forEach { widgetId ->
            updateSingleWidget(context, appWidgetManager, widgetId, state)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            updateAllWidgets(context)
        }
    }

    data class PinnedCountdownState(
        val id: Int,
        val title: String,
        val category: String,
        val targetMillis: Long
    )

    companion object {
        private const val PREFS_NAME = "soldier_countdown_widget_prefs"
        private const val KEY_ID = "pinned_id"
        private const val KEY_TITLE = "pinned_title"
        private const val KEY_CATEGORY = "pinned_category"
        private const val KEY_TARGET_MILLIS = "pinned_target_millis"
        const val ACTION_REFRESH = "com.example.widget.ACTION_REFRESH_COUNTDOWN"

        fun readPinned(context: Context): PinnedCountdownState? {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val title = prefs.getString(KEY_TITLE, null)?.takeIf { it.isNotBlank() } ?: return null
            val targetMillis = prefs.getLong(KEY_TARGET_MILLIS, 0L)
            if (targetMillis <= 0L) return null
            val id = prefs.getInt(KEY_ID, -1)
            val category = prefs.getString(KEY_CATEGORY, "COUNTDOWN").orEmpty().ifBlank { "COUNTDOWN" }
            return PinnedCountdownState(id = id, title = title, category = category, targetMillis = targetMillis)
        }

        fun getPinnedId(context: Context): Int = readPinned(context)?.id ?: -1

        fun saveAndRefresh(
            context: Context,
            id: Int,
            title: String,
            category: String,
            targetMillis: Long
        ) {
            val cleanTitle = title.trim().ifBlank { "Target Countdown" }.take(60)
            val cleanCategory = category.trim().ifBlank { "COUNTDOWN" }.take(24)
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_ID, id)
                .putString(KEY_TITLE, cleanTitle)
                .putString(KEY_CATEGORY, cleanCategory)
                .putLong(KEY_TARGET_MILLIS, targetMillis)
                .apply()
            updateAllWidgets(context)
        }

        /**
         * Saves the chosen countdown as the active home-screen widget target, updates any
         * existing widgets immediately, and asks the launcher to pin a new widget if supported.
         */
        fun pinCountdownToHome(
            context: Context,
            id: Int,
            title: String,
            category: String,
            targetMillis: Long
        ): Boolean {
            saveAndRefresh(context, id, title, category, targetMillis)
            val manager = AppWidgetManager.getInstance(context)
            val provider = ComponentName(context, CountdownWidgetProvider::class.java)
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
                runCatching { manager.requestPinAppWidget(provider, null, null) }.getOrDefault(false)
            } else {
                false
            }
        }

        fun refreshIfMatchesDeleted(context: Context, deletedId: Int) {
            val current = readPinned(context) ?: return
            if (current.id == deletedId) {
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
                updateAllWidgets(context)
            }
        }

        fun requestRefresh(context: Context) {
            updateAllWidgets(context)
        }

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, CountdownWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            val state = readPinned(context)
            ids.forEach { widgetId ->
                updateSingleWidget(context, manager, widgetId, state)
            }
        }

        private fun updateSingleWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int,
            state: PinnedCountdownState?
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_countdown)
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_START_ROUTE, "study_lock")
            }
            val openPending = PendingIntent.getActivity(
                context,
                widgetId + 7000,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.countdown_widget_root, openPending)

            if (state == null) {
                views.setTextViewText(R.id.countdown_widget_category, "SOLDIER")
                views.setTextViewText(R.id.countdown_widget_title, "Pin Any Countdown")
                views.setTextViewText(R.id.countdown_widget_date, "Tap to add in Study Lock")
                views.setTextViewText(R.id.countdown_widget_days, "+")
                views.setTextViewText(R.id.countdown_widget_unit, "SETUP")
            } else {
                val now = System.currentTimeMillis()
                val diffMs = state.targetMillis - now
                val dateFmt = SimpleDateFormat("MMM d, yyyy", Locale.US)
                views.setTextViewText(
                    R.id.countdown_widget_category,
                    state.category.uppercase(Locale.US)
                )
                views.setTextViewText(R.id.countdown_widget_title, state.title)
                views.setTextViewText(
                    R.id.countdown_widget_date,
                    "Target: ${dateFmt.format(Date(state.targetMillis))}"
                )
                when {
                    diffMs <= 0L -> {
                        views.setTextViewText(R.id.countdown_widget_days, "✓")
                        views.setTextViewText(R.id.countdown_widget_unit, "TODAY")
                    }
                    diffMs < 86_400_000L -> {
                        val hours = ceil(diffMs / 3_600_000.0).toInt().coerceAtLeast(1)
                        views.setTextViewText(R.id.countdown_widget_days, "${hours}h")
                        views.setTextViewText(R.id.countdown_widget_unit, "HOURS LEFT")
                    }
                    else -> {
                        val days = ceil(diffMs / 86_400_000.0).toInt().coerceAtLeast(1)
                        views.setTextViewText(R.id.countdown_widget_days, days.toString())
                        views.setTextViewText(
                            R.id.countdown_widget_unit,
                            if (days == 1) "DAY LEFT" else "DAYS LEFT"
                        )
                    }
                }
            }
            manager.updateAppWidget(widgetId, views)
        }
    }
}
