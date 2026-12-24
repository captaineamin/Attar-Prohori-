package com.example.protection

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.os.UserManagerCompat
import com.example.HikmatixApp
import com.example.data.local.BatchedNotificationEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class GuardNotificationListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val posted = sbn ?: return
        val pkg = posted.packageName ?: return
        if (!UserManagerCompat.isUserUnlocked(this)) return
        val app = applicationContext as? HikmatixApp ?: return
        if (!app.ensureUnlockedStorageInitialized()) return

        val notification = posted.notification ?: return
        val category = notification.category
        val isOngoing = posted.isOngoing
        val isClearable = posted.isClearable
        val extras = notification.extras
        val title = extras?.getCharSequence("android.title")?.toString().orEmpty().trim()
        val text = extras?.getCharSequence("android.text")?.toString().orEmpty().trim()
        val now = System.currentTimeMillis()
        if (!isOngoing && isClearable && pkg != packageName) {
            MindfulLoopRuntime.recordNotificationReceived(now)
            com.example.intelligence.ApicRuntime.recordNotification(pkg, now)
        }
        val sbnKey = posted.key

        scope.launch {
            runCatching {
                val repo = app.repository
                val settings = repo.getSettingsSnapshot()
                if (FocusNotificationFilter.shouldBatchNotification(
                        packageName = pkg,
                        category = category,
                        isOngoing = isOngoing,
                        isClearable = isClearable,
                        settings = settings,
                        nowMillis = now,
                        ownPackageName = packageName
                    )
                ) {
                    runCatching { cancelNotification(sbnKey) }
                    val appName = UsageStatsHelper.resolveAppName(this@GuardNotificationListenerService, pkg)
                    val classified = FocusNotificationFilter.classifyCategory(pkg, category)
                    val sessionLabel = FocusNotificationFilter.activeSessionLabel(settings, now)
                    repo.insertBatchedNotification(
                        BatchedNotificationEntity(
                            packageName = pkg,
                            appName = appName,
                            title = title.ifBlank { appName }.take(80),
                            textPreview = text.ifBlank { "Held silently in Focus Digest" }.take(140),
                            category = classified,
                            receivedAtMillis = now,
                            sessionLabel = sessionLabel
                        )
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
