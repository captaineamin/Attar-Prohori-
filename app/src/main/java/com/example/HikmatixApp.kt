package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.core.os.UserManagerCompat
import com.example.data.local.GuardPreferences
import com.example.data.local.GuardRepository
import com.example.data.local.HikmatixDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HikmatixApp : Application() {

    lateinit var database: HikmatixDatabase
        private set
    lateinit var preferences: GuardPreferences
        private set
    lateinit var repository: GuardRepository
        private set

    internal val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        if (UserManagerCompat.isUserUnlocked(this)) {
            com.example.ui.theme.HikmatixThemePreferences.init(this)
            ensureUnlockedStorageInitialized()
        }
    }

    @Synchronized
    fun ensureUnlockedStorageInitialized(): Boolean {
        if (!UserManagerCompat.isUserUnlocked(this)) {
            return false
        }
        if (!::repository.isInitialized) {
            database = HikmatixDatabase.getInstance(this)
            preferences = GuardPreferences(this)
            repository = GuardRepository(database, preferences)
            createNotificationChannels()
            appScope.launch {
                runCatching { repository.ensureSeeded() }
            }
        }
        return true
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val alarmChannel = NotificationChannel(
                CHANNEL_ALARM,
                getString(R.string.alarm_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.alarm_channel_desc)
                setSound(null, null) // Sound played directly by AlarmService MediaPlayer
                enableVibration(true)
            }
            val guardChannel = NotificationChannel(
                CHANNEL_GUARD,
                getString(R.string.guard_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.guard_channel_desc)
            }
            val focusDigestChannel = NotificationChannel(
                CHANNEL_FOCUS_DIGEST,
                "Focus Notification Digest",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Summary of social and game alerts held silently during Study Lock and Night Curfew."
            }
            nm.createNotificationChannel(alarmChannel)
            nm.createNotificationChannel(guardChannel)
            nm.createNotificationChannel(focusDigestChannel)
        }
    }

    companion object {
        const val CHANNEL_ALARM = "hikmatix_alarm_channel"
        const val CHANNEL_GUARD = "hikmatix_guard_channel"
        const val CHANNEL_FOCUS_DIGEST = "hikmatix_focus_digest_channel"
    }
}
