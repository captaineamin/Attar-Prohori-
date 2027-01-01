package com.example.protection

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.app.AlarmManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.widget.Toast

import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.core.net.toUri

data class GuardPermissionsStatus(
    val accessibilityEnabled: Boolean = false,
    val usageStatsGranted: Boolean = false,
    val overlayGranted: Boolean = false,
    val deviceAdminEnabled: Boolean = false,
    val exactAlarmGranted: Boolean = false,
    val fullScreenIntentGranted: Boolean = true,
    val privateDnsSupported: Boolean = true,
    val privateDnsActive: Boolean = false,
    val privateDnsVerified: Boolean = false,
    val privateDnsHostname: String? = null,
    val privateDnsLabel: String = "Setup Needed",
    val notificationListenerEnabled: Boolean = false,
    val notificationPolicyGranted: Boolean = false,
    val cameraGranted: Boolean = false,
    val coarseLocationGranted: Boolean = false,
    val batteryOptimizationIgnored: Boolean = false
)

object PermissionHelper {

    fun getStatus(context: Context): GuardPermissionsStatus {
        val dns = PrivateDnsHelper.inspect(context)
        return GuardPermissionsStatus(
            accessibilityEnabled = isAccessibilityEnabled(context),
            usageStatsGranted = isUsageStatsGranted(context),
            overlayGranted = Settings.canDrawOverlays(context),
            deviceAdminEnabled = isDeviceAdminEnabled(context),
            exactAlarmGranted = isExactAlarmGranted(context),
            fullScreenIntentGranted = isFullScreenIntentGranted(context),
            privateDnsSupported = dns.supported,
            privateDnsActive = dns.isActive,
            privateDnsVerified = dns.isFamilyShieldVerified,
            privateDnsHostname = dns.serverName,
            privateDnsLabel = dns.statusLabel,
            notificationListenerEnabled = isNotificationListenerEnabled(context),
            notificationPolicyGranted = isNotificationPolicyGranted(context),
            cameraGranted = isCameraGranted(context),
            coarseLocationGranted = isCoarseLocationGranted(context),
            batteryOptimizationIgnored = isIgnoringBatteryOptimizations(context)
        )
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        return runCatching {
            context.getSystemService(PowerManager::class.java)
                ?.isIgnoringBatteryOptimizations(context.packageName)
                ?: false
        }.getOrDefault(false)
    }

    fun isCameraGranted(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isCoarseLocationGranted(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isAccessibilityEnabled(context: Context): Boolean {
        val am = context.getSystemService(AccessibilityManager::class.java) ?: return false
        val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        val expectedComponent = ComponentName(context, GuardAccessibilityService::class.java)
        return enabledServices.any {
            val id = it.resolveInfo?.serviceInfo?.let { si -> ComponentName(si.packageName, si.name) }
            id == expectedComponent
        }
    }

    fun isUsageStatsGranted(context: Context): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun isDeviceAdminEnabled(context: Context): Boolean {
        val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return false
        val comp = ComponentName(context, GuardDeviceAdminReceiver::class.java)
        return dpm.isAdminActive(comp)
    }

    fun isExactAlarmGranted(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() ?: true
        } else {
            true
        }
    }

    fun isFullScreenIntentGranted(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            context.getSystemService(NotificationManager::class.java)?.canUseFullScreenIntent() ?: true
        } else {
            true
        }
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    fun openAppInfoSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            "package:${context.packageName}".toUri()
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            openAppInfoSettings(context)
        }
    }

    fun openOverlaySettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            "package:${context.packageName}".toUri()
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            openAppInfoSettings(context)
        }
    }

    /**
     * Must be launched with ActivityResultLauncher (NO FLAG_ACTIVITY_NEW_TASK)
     * so Android's DeviceAdminAdd receives a valid callingPackage.
     */
    fun createDeviceAdminIntent(context: Context): Intent {
        val comp = ComponentName(context, GuardDeviceAdminReceiver::class.java)
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, comp)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                context.getString(com.example.R.string.device_admin_description)
            )
        }
    }

    fun requestDeviceAdmin(context: Context) {
        val intent = createDeviceAdminIntent(context)
        val activity = context.findActivity()
        try {
            if (activity != null) {
                @Suppress("DEPRECATION")
                activity.startActivityForResult(intent, 9001)
            } else {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                Toast.makeText(context, "Open Device admin apps and enable SOLDIER", Toast.LENGTH_LONG).show()
            } catch (_: Exception) {
            }
        }
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                "package:${context.packageName}".toUri()
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }.onFailure {
                openAppInfoSettings(context)
            }
        }
    }

    fun openFullScreenIntentSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    "package:${context.packageName}".toUri()
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            } catch (_: Exception) {
                openAppInfoSettings(context)
            }
        }
    }

    fun openBatteryOptimizationSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            openAppInfoSettings(context)
        }
    }

    fun isNotificationListenerEnabled(context: Context): Boolean {
        return try {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val myFlat = ComponentName(context, GuardNotificationListenerService::class.java).flattenToString()
            val myShort = "${context.packageName}/.protection.GuardNotificationListenerService"
            enabled.split(':').any { item ->
                val trimmed = item.trim()
                trimmed.equals(myFlat, ignoreCase = true) ||
                    trimmed.equals(myShort, ignoreCase = true)
            }
        } catch (_: Exception) {
            false
        }
    }

    fun openNotificationListenerSettings(context: Context) {
        try {
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
            openAppInfoSettings(context)
        }
    }

    fun isNotificationPolicyGranted(context: Context): Boolean {
        return runCatching {
            context.getSystemService(NotificationManager::class.java)?.isNotificationPolicyAccessGranted ?: false
        }.getOrDefault(false)
    }

    fun openNotificationPolicySettings(context: Context) {
        try {
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
            openAppInfoSettings(context)
        }
    }

    fun openNetworkPrivateDnsSettings(context: Context) {
        PrivateDnsHelper.openPrivateDnsSettings(context)
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
