package com.example.xdr

import android.Manifest
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import com.omnishield.xdr.bridge.DeviceHealthReport
import com.omnishield.xdr.bridge.NetworkPacketInfo
import com.omnishield.xdr.bridge.OmniShieldPolicyEngine
import com.omnishield.xdr.bridge.PacketEvaluationResult
import com.omnishield.xdr.bridge.PlatformSecurityBridge
import com.omnishield.xdr.bridge.SecurityProfile
import java.io.File

data class SensitiveAppPermissionInfo(
    val appLabel: String,
    val packageName: String,
    val permissions: List<String>
)

data class OmniShieldPrefsState(
    val activeProfile: SecurityProfile = SecurityProfile.AUTOPILOT,
    val anomalyGuardEnabled: Boolean = true,
    val ransomwareHeuristicEnabled: Boolean = true,
    val sensorGuardEnabled: Boolean = true,
    val antiScraperEnabled: Boolean = true,
    val soarRemoteLockArmed: Boolean = false,
    val networkKillSwitch: Boolean = false,
    val onboardingCompleted: Boolean = false
)

/**
 * Real on-device Android implementation of OmniShield's PlatformSecurityBridge.
 * Reads genuine Android system state (Private DNS, ADB debugging, security patch,
 * root indicators, VPN transport, and installed apps' sensitive permissions)
 * without requiring root privileges or fabricating fake telemetry.
 */
class OmniShieldAndroidBridge(private val context: Context) : PlatformSecurityBridge {

    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun loadState(): OmniShieldPrefsState = OmniShieldPrefsState(
        activeProfile = SecurityProfile.fromCode(prefs.getString(KEY_PROFILE, SecurityProfile.AUTOPILOT.code)),
        anomalyGuardEnabled = prefs.getBoolean(KEY_ANOMALY, true),
        ransomwareHeuristicEnabled = prefs.getBoolean(KEY_RANSOMWARE, true),
        sensorGuardEnabled = prefs.getBoolean(KEY_SENSOR, true),
        antiScraperEnabled = prefs.getBoolean(KEY_SCRAPER, true),
        soarRemoteLockArmed = prefs.getBoolean(KEY_SOAR_ARMED, false),
        networkKillSwitch = prefs.getBoolean(KEY_NETWORK_KILL_SWITCH, false),
        onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
    )

    override fun applySecurityProfile(profile: SecurityProfile) {
        prefs.edit().putString(KEY_PROFILE, profile.code).apply()
    }

    fun updateToggle(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    override fun evaluatePacket(
        packet: NetworkPacketInfo,
        profile: SecurityProfile
    ): PacketEvaluationResult {
        val state = loadState()
        return OmniShieldPolicyEngine.evaluatePacket(
            packet = packet,
            profile = profile,
            anomalyGuardEnabled = state.anomalyGuardEnabled
        )
    }

    override fun checkDeviceIntegrity(): DeviceHealthReport {
        val adbEnabled = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
        }.getOrDefault(false)

        val privateDnsMode = runCatching {
            Settings.Global.getString(context.contentResolver, "private_dns_mode").orEmpty()
        }.getOrDefault("")
        val privateDnsSpecifier = runCatching {
            Settings.Global.getString(context.contentResolver, "private_dns_specifier").orEmpty()
        }.getOrDefault("")

        val isDnsEncrypted = privateDnsMode.equals("hostname", ignoreCase = true) ||
            privateDnsMode.equals("opportunistic", ignoreCase = true)
        val dnsModeLabel = when {
            privateDnsMode.equals("hostname", ignoreCase = true) && privateDnsSpecifier.isNotBlank() ->
                "Strict ($privateDnsSpecifier)"
            privateDnsMode.equals("opportunistic", ignoreCase = true) -> "Automatic (Opportunistic)"
            privateDnsMode.equals("off", ignoreCase = true) -> "Disabled (Off)"
            else -> "Default / Unconfigured"
        }

        val isVpnActive = runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = cm?.activeNetwork
            val caps = if (network != null) cm.getNetworkCapabilities(network) else null
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        }.getOrDefault(false)

        val rooted = detectRootIndicators()
        val patchLevel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Build.VERSION.SECURITY_PATCH.ifBlank { "Unknown" }
        } else {
            "API ${Build.VERSION.SDK_INT}"
        }

        val auditedApps = auditSensitivePermissionApps(limit = 12)
        val highRiskApps = auditedApps.filter { it.permissions.size >= 3 }.map { it.appLabel }

        var score = 100
        if (rooted) score -= 30
        if (adbEnabled) score -= 12
        if (!isDnsEncrypted) score -= 18
        if (highRiskApps.size >= 4) score -= 10
        else if (highRiskApps.isNotEmpty()) score -= 5
        if (!isVpnActive && !privateDnsMode.equals("hostname", ignoreCase = true)) score -= 5

        return DeviceHealthReport(
            safetyScore = score.coerceIn(0, 100),
            isRootedOrJailbroken = rooted,
            isAdbDebuggingEnabled = adbEnabled,
            isDnsEncrypted = isDnsEncrypted,
            dnsModeLabel = dnsModeLabel,
            isVpnActive = isVpnActive,
            securityPatchLevel = patchLevel,
            openRiskyPorts = emptyList(), // Android app sandbox cannot enumerate global listening kernel ports without root.
            suspiciousApps = highRiskApps
        )
    }

    fun auditSensitivePermissionApps(limit: Int = 20): List<SensitiveAppPermissionInfo> {
        val pm = context.packageManager
        val watchedPermissions = mapOf(
            Manifest.permission.CAMERA to "Camera",
            Manifest.permission.RECORD_AUDIO to "Mic",
            Manifest.permission.ACCESS_FINE_LOCATION to "Location",
            Manifest.permission.READ_CONTACTS to "Contacts",
            Manifest.permission.SYSTEM_ALERT_WINDOW to "Overlay"
        )
        return runCatching {
            val packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
            packages.mapNotNull { pkg ->
                val appInfo = pkg.applicationInfo ?: return@mapNotNull null
                val isUserApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0
                if (!isUserApp || pkg.packageName == context.packageName) return@mapNotNull null
                val requested = pkg.requestedPermissions ?: return@mapNotNull null
                val matched = requested.mapNotNull { watchedPermissions[it] }.distinct()
                if (matched.size < 2) return@mapNotNull null
                val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                    .getOrDefault(pkg.packageName)
                SensitiveAppPermissionInfo(label, pkg.packageName, matched)
            }
                .sortedByDescending { it.permissions.size }
                .take(limit)
        }.getOrDefault(emptyList())
    }

    private fun detectRootIndicators(): Boolean {
        val buildTags = Build.TAGS.orEmpty()
        if (buildTags.contains("test-keys")) return true
        val paths = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/system/app/Superuser.apk",
            "/data/local/xbin/su"
        )
        return paths.any { runCatching { File(it).exists() }.getOrDefault(false) }
    }

    companion object {
        private const val PREFS_NAME = "omnishield_xdr_prefs"
        private const val KEY_PROFILE = "active_profile"
        const val KEY_ANOMALY = "anomaly_guard_enabled"
        const val KEY_RANSOMWARE = "ransomware_heuristic_enabled"
        const val KEY_SENSOR = "sensor_guard_enabled"
        const val KEY_SCRAPER = "anti_scraper_enabled"
        const val KEY_SOAR_ARMED = "soar_remote_lock_armed"
        const val KEY_NETWORK_KILL_SWITCH = "network_kill_switch"
        const val KEY_ONBOARDING_DONE = "onboarding_completed"
    }
}
