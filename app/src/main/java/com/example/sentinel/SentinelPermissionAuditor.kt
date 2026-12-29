package com.example.sentinel

import android.content.Context
import android.os.Build
import android.provider.Settings

data class HardeningCheckItem(
    val id: String,
    val layer: String,
    val platform: String,
    val title: String,
    val guidance: String,
    val autoDetected: Boolean = false,
    val isEnabled: Boolean = false
)

data class SpywareAuditSnapshot(
    val adbEnabled: Boolean,
    val devOptionsEnabled: Boolean,
    val enabledAccessibilityCount: Int,
    val enabledNotificationListenerCount: Int,
    val androidHardeningItems: List<HardeningCheckItem>
)

/**
 * Module 3 + Part 1 (Personal Device Security Blueprint v2) Auditor.
 * Reads real Android OS hardening settings (USB debugging, Developer Options,
 * Private DNS, Accessibility services, Notification Listeners) and provides
 * the 5-layer cross-platform hardening checklist (Android, iOS, Windows, macOS, Linux).
 */
object SentinelPermissionAuditor {

    fun runAndroidAudit(context: Context): SpywareAuditSnapshot {
        val resolver = context.contentResolver
        val adb = runCatching {
            Settings.Global.getInt(resolver, Settings.Global.ADB_ENABLED, 0) == 1
        }.getOrDefault(false)
        val devOptions = runCatching {
            Settings.Global.getInt(resolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
        }.getOrDefault(false)
        val privateDnsMode = runCatching {
            Settings.Global.getString(resolver, "private_dns_mode").orEmpty()
        }.getOrDefault("")
        val dnsEncrypted = privateDnsMode.equals("hostname", true) || privateDnsMode.equals("opportunistic", true)

        val enabledAcc = runCatching {
            Settings.Secure.getString(resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                .orEmpty().split(':').filter { it.isNotBlank() }.size
        }.getOrDefault(0)
        val enabledNotif = runCatching {
            Settings.Secure.getString(resolver, "enabled_notification_listeners")
                .orEmpty().split(':').filter { it.isNotBlank() }.size
        }.getOrDefault(0)

        val items = listOf(
            HardeningCheckItem(
                id = "and_adb",
                layer = "Layer 1 • OS Lockdown",
                platform = "Android",
                title = "USB Debugging Disabled",
                guidance = "Keep ADB / USB Debugging off outside development to block unauthorized access.",
                autoDetected = true,
                isEnabled = !adb
            ),
            HardeningCheckItem(
                id = "and_dev",
                layer = "Layer 1 • OS Lockdown",
                platform = "Android",
                title = "Developer Options Disabled",
                guidance = "Disable Developer Options when not actively testing apps.",
                autoDetected = true,
                isEnabled = !devOptions
            ),
            HardeningCheckItem(
                id = "and_dns",
                layer = "Layer 2 • Network & DNS",
                platform = "Android",
                title = "Encrypted Private DNS (DoT/DoH)",
                guidance = "Set Private DNS to Cloudflare Security (1dot1dot1dot1.cloudflare-dns.com) or NextDNS.",
                autoDetected = true,
                isEnabled = dnsEncrypted
            ),
            HardeningCheckItem(
                id = "and_acc",
                layer = "Layer 3 • Spyware Guard",
                platform = "Android",
                title = "Review Accessibility Services ($enabledAcc active)",
                guidance = "Lock down sideloaded Accessibility permissions (Android 13+ Restricted Settings).",
                autoDetected = true,
                isEnabled = enabledAcc <= 1
            ),
            HardeningCheckItem(
                id = "and_notif",
                layer = "Layer 3 • Spyware Guard",
                platform = "Android",
                title = "Review Notification Listeners ($enabledNotif active)",
                guidance = "Only grant Notification Listener access to trusted apps to stop OTP interception.",
                autoDetected = true,
                isEnabled = enabledNotif <= 1
            ),
            HardeningCheckItem(
                id = "and_play_protect",
                layer = "Layer 3 • File & App Sandbox",
                platform = "Android",
                title = "Google Play Protect & Unknown Sources Lock",
                guidance = "Keep Play Protect ON and disable Install Unknown Apps for browsers/chats.",
                autoDetected = false,
                isEnabled = false
            ),
            HardeningCheckItem(
                id = "and_2fa",
                layer = "Layer 4 • Identity & EXIF",
                platform = "Android",
                title = "Password Manager + TOTP / Passkeys",
                guidance = "Avoid saving passwords in browsers; use Bitwarden/KeePassXC + Aegis/Ente Auth.",
                autoDetected = false,
                isEnabled = false
            ),
            HardeningCheckItem(
                id = "and_usb",
                layer = "Layer 5 • Hardware Security",
                platform = "Android",
                title = "USB Data Blocker in Public",
                guidance = "Prevent Juice Jacking at public chargers using a charge-only USB cable/blocker.",
                autoDetected = false,
                isEnabled = false
            )
        )

        return SpywareAuditSnapshot(
            adbEnabled = adb,
            devOptionsEnabled = devOptions,
            enabledAccessibilityCount = enabledAcc,
            enabledNotificationListenerCount = enabledNotif,
            androidHardeningItems = items
        )
    }

    fun crossPlatformChecklist(): List<HardeningCheckItem> = listOf(
        HardeningCheckItem("ios_1", "Layer 1 • OS", "iOS", "Auto-Updates & Lockdown Mode", "Enable automatic iOS updates; turn on Lockdown Mode if high-risk targeted."),
        HardeningCheckItem("ios_2", "Layer 2 • Privacy", "iOS", "Limit Tracking & Location", "Restrict background location and audit unknown MDM profiles."),
        HardeningCheckItem("win_1", "Layer 1 • OS", "Windows", "Standard User & AppLocker", "Use Standard User daily; block unsigned PowerShell/VBS via AppLocker/GPO."),
        HardeningCheckItem("win_2", "Layer 3 • Sandbox", "Windows", "Controlled Folder Access & Sandbox", "Enable Defender Controlled Folder Access, BitLocker, and Windows Sandbox."),
        HardeningCheckItem("mac_1", "Layer 1 • OS", "macOS", "Gatekeeper, FileVault & XProtect", "Keep Gatekeeper on, FileVault full-disk encryption active, and XProtect updated."),
        HardeningCheckItem("lin_1", "Layer 1 • OS", "Linux", "UFW, SSH Keys & AppArmor", "Enable UFW firewall, disable Root SSH login, enforce AppArmor/SELinux."),
        HardeningCheckItem("hw_1", "Layer 5 • Hardware", "All Desktops", "BIOS Password, Secure Boot & Shutter", "Set UEFI/BIOS admin password, keep Secure Boot ON, and cover webcams."),
        HardeningCheckItem("bak_1", "Layer 3 • Backup", "All Platforms", "3-2-1 Encrypted Backup", "Keep Cryptomator-encrypted cloud copies + monthly offline external drive backup.")
    )

    fun androidPatchSummary(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Build.VERSION.SECURITY_PATCH.ifBlank { "Unknown" }
        else "API ${Build.VERSION.SDK_INT}"
}
