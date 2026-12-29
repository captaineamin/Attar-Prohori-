package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.HikmatixApp
import com.example.data.remote.AdminConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return

        val shouldRescheduleAlarms = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_USER_UNLOCKED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"

        if (!shouldRescheduleAlarms) return

        val pendingResult = goAsync()
        val app = context.applicationContext as? HikmatixApp
        if (app == null || !app.ensureUnlockedStorageInitialized()) {
            pendingResult?.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = app.repository.getSettingsSnapshot()
                val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                val isAdmin = AdminConfig.isAdminUser(
                    currentUser?.email,
                    currentUser?.isEmailVerified == true
                )
                val hasAccess = isAdmin || settings.hasUnlockedFeatureAccess() || settings.isChildShieldEnforced

                if (hasAccess) {
                    val enabled = app.repository.getEnabledAlarms()
                    enabled.forEach { alarm ->
                        AlarmScheduler.scheduleAlarm(context, alarm)
                    }
                }
                if (settings.prayerSilenceEnabled) {
                    runCatching { com.example.soldier.PrayerSilenceScheduler.scheduleNext(context) }
                }

                if (
                    settings.isWakeUpVerificationActive() &&
                    !WakeUpSessionGuard.isRecentlyDismissed(context, settings.pendingWakeUpAlarmId) &&
                    (hasAccess || !settings.accountSuspended)
                ) {
                    val resumeServiceIntent = Intent(context, AlarmService::class.java).apply {
                        putExtra(AlarmScheduler.EXTRA_ALARM_ID, settings.pendingWakeUpAlarmId)
                        putExtra(AlarmService.EXTRA_TEST_RING, settings.pendingWakeUpIsTestRing)
                        putExtra(AlarmService.EXTRA_SOUND_ID, settings.pendingWakeUpSoundId)
                        if (settings.pendingWakeUpCustomUri.isNotBlank()) {
                            putExtra(AlarmService.EXTRA_CUSTOM_AUDIO_URI, settings.pendingWakeUpCustomUri)
                        }
                    }
                    runCatching {
                        ContextCompat.startForegroundService(context, resumeServiceIntent)
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                android.util.Log.w("BootReceiver", "Boot reschedule skipped due to ${e.javaClass.simpleName}")
            } finally {
                pendingResult?.finish()
            }
        }
    }
}
