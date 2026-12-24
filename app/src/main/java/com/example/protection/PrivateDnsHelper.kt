package com.example.protection

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.os.Build
import android.provider.Settings
import java.util.Locale

data class PrivateDnsInspection(
    val supported: Boolean = true,
    val isActive: Boolean = false,
    val serverName: String? = null,
    val isFamilyShieldVerified: Boolean = false,
    val statusLabel: String = "Checking..."
)

object PrivateDnsHelper {

    const val ADGUARD_FAMILY_HOSTNAME = "family.adguard-dns.com"

    val acceptedFamilyHostnames: Set<String> = setOf(
        "family.adguard-dns.com",
        "dns-family.adguard.com",
        "family-filter-dns.cleanbrowsing.org",
        "adult-filter-dns.cleanbrowsing.org"
    )

    fun isKnownFamilyHostname(rawHost: String?): Boolean {
        val clean = rawHost?.trim()?.lowercase(Locale.US).orEmpty()
        if (clean.isEmpty()) return false
        return clean in acceptedFamilyHostnames || clean.contains("adguard") && clean.contains("family")
    }

    fun inspect(context: Context): PrivateDnsInspection {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return PrivateDnsInspection(
                supported = false,
                isActive = false,
                serverName = null,
                isFamilyShieldVerified = false,
                statusLabel = "Android 9+ Required (Accessibility Guard Active)"
            )
        }
        return try {
            val cm = context.getSystemService(ConnectivityManager::class.java)
                ?: return PrivateDnsInspection(supported = true, statusLabel = "Network Unavailable")
            val activeNetwork = cm.activeNetwork
                ?: return PrivateDnsInspection(supported = true, statusLabel = "No Active Network")
            val linkProps = cm.getLinkProperties(activeNetwork)
                ?: return PrivateDnsInspection(supported = true, statusLabel = "Setup Needed")

            val active = linkProps.isPrivateDnsActive
            val host = linkProps.privateDnsServerName?.trim()?.takeIf { it.isNotEmpty() }
            val verified = active && isKnownFamilyHostname(host)

            val label = when {
                verified -> "VERIFIED ($host)"
                active && host != null -> "Custom DNS ($host)"
                active -> "Automatic Private DNS"
                else -> "Setup Needed ($ADGUARD_FAMILY_HOSTNAME)"
            }
            PrivateDnsInspection(
                supported = true,
                isActive = active,
                serverName = host,
                isFamilyShieldVerified = verified,
                statusLabel = label
            )
        } catch (_: Exception) {
            PrivateDnsInspection(supported = true, statusLabel = "Check Network Settings")
        }
    }

    fun openPrivateDnsSettings(context: Context) {
        try {
            context.startActivity(
                Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
}
