package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.GuardSettingsState
import com.example.protection.AppIntegrityHelper
import com.example.protection.GuardPermissionsStatus
import com.example.protection.PermissionHelper
import com.example.ui.CloudSyncUiState
import com.example.ui.components.PermissionStatusRow
import com.example.ui.components.StatusPill
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.theme.AlertRedSoft
import com.example.ui.theme.AmberGoldSoft
import com.example.ui.theme.BorderLight
import com.example.ui.theme.EmeraldRich
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.HikmatixThemeMode
import com.example.ui.theme.HikmatixThemeState
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite

@Composable
fun SettingsScreen(
    settings: GuardSettingsState,
    permissions: GuardPermissionsStatus,
    syncState: CloudSyncUiState = CloudSyncUiState.Loading,
    userDisplayName: String? = null,
    userEmail: String? = null,
    isAdmin: Boolean = false,
    themeMode: HikmatixThemeMode = HikmatixThemeState.mode,
    onSelectThemeMode: (HikmatixThemeMode) -> Unit = {},
    onSelectLanguage: (String) -> Unit = {},
    onOpenAdminPanel: () -> Unit = {},
    onOpenUpgradePro: () -> Unit = {},
    onOpenActivationGuide: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onToggleVisualDetection: (Boolean) -> Unit,
    onRefreshPermissions: () -> Unit
) {
    val context = LocalContext.current
    val strings = com.example.i18n.LocalAppStrings.current
    val activeLangSpec = remember(settings.language) {
        com.attarprohori.shared.GlobalLanguageCatalog.resolveLanguage(settings.language)
    }
    val integrityReport = remember(context) { AppIntegrityHelper.inspectAppIntegrity(context) }
    val clipboard = LocalClipboardManager.current
    val hasPro = settings.hasActivePro()
    val isProOrAdmin = isAdmin || hasPro
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var supportCopied by remember { mutableStateOf(false) }

    val deviceAdminLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshPermissions()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    text = "${strings.appName} • v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, BorderLight),
                        shadowElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.appearanceTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = strings.appearanceSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                }
                                StatusPill(
                                    text = themeMode.label.uppercase(),
                                    color = GuardGreenSoft
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HikmatixThemeMode.entries.forEach { option ->
                                    val selected = themeMode == option
                                    Surface(
                                        onClick = { onSelectThemeMode(option) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) EmeraldRich else SurfaceSoft,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) EmeraldRich else BorderLight
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .height(48.dp)
                                            .testTag("theme_mode_${option.code.lowercase()}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = option.label,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (selected) PureWhite else InkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Surface(
                        onClick = { showLanguageSheet = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_language_picker_button"),
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, BorderLight),
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = strings.languageTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = InkPrimary
                                )
                                Text(
                                    text = "${activeLangSpec.nativeName} (${activeLangSpec.englishName}) • ${activeLangSpec.script.fontLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = strings.languageSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                StatusPill(
                                    text = activeLangSpec.code.uppercase() + if (activeLangSpec.isRtl) " • RTL" else "",
                                    color = GuardGreenSoft
                                )
                                Text(
                                    text = strings.offlinePackReady,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary
                                )
                            }
                        }
                    }
                }
                item {
                    Surface(
                        onClick = onOpenActivationGuide,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_activation_guide_button"),
                        shape = RoundedCornerShape(18.dp),
                        color = com.example.ui.theme.EmeraldLightBg,
                        border = BorderStroke(1.dp, com.example.ui.theme.DeepEmerald.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Activation Guide",
                                tint = com.example.ui.theme.DeepEmerald
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Replay Activation & Setup Guide",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPrimary
                                )
                                Text(
                                    text = "Configure Private DNS (family.adguard-dns.com), Notification Batching & Home Widget",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                    }
                }
                if (isAdmin) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = NeonBlueSoft.copy(alpha = 0.08f),
                            border = BorderStroke(1.2.dp, NeonBlueSoft.copy(alpha = 0.45f)),
                            shadowElevation = 1.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AdminPanelSettings,
                                            contentDescription = "Admin Console",
                                            tint = NeonBlueSoft,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Owner Admin Console",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = InkPrimary
                                            )
                                            Text(
                                                text = "Users, Pro plans, global blocks, notices & moderation",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkSecondary
                                            )
                                        }
                                    }
                                    StatusPill(text = "ADMIN", color = NeonBlueSoft)
                                }
                                Button(
                                    onClick = onOpenAdminPanel,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldRich),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_open_admin_panel_button")
                                ) {
                                    Text(
                                        text = "Open Admin Dashboard",
                                        color = PureWhite
                                    )
                                }
                            }
                        }
                    }
                }

                // Subscription Plan & Account Status Card
                item {
                    val expiredPro = settings.isPremium && !settings.accountSuspended && !hasPro && settings.subscriptionExpiresAtMillis > 0L
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceCard,
                        border = BorderStroke(
                            1.dp,
                            when {
                                settings.accountSuspended && !isAdmin -> AlertRedSoft.copy(alpha = 0.55f)
                                isProOrAdmin -> GuardGreenSoft.copy(alpha = 0.55f)
                                else -> BorderLight
                            }
                        ),
                        shadowElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = "Subscription Status",
                                        tint = when {
                                            settings.accountSuspended && !isAdmin -> AlertRedSoft
                                            isProOrAdmin -> GuardGreenSoft
                                            else -> InkSecondary
                                        },
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Subscription Plan",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = InkPrimary
                                        )
                                        val planDetail = when {
                                            settings.accountSuspended && !isAdmin -> "Account suspended by administrator"
                                            isAdmin -> "Owner Admin • Unlimited Access"
                                            hasPro && settings.subscriptionExpiresAtMillis > 0L ->
                                                "${settings.subscriptionTier} Pro • Valid until ${formatAdminDate(settings.subscriptionExpiresAtMillis)}"
                                            hasPro -> "${settings.subscriptionTier} Pro Active"
                                            expiredPro ->
                                                "Pro Plan expired on ${formatAdminDate(settings.subscriptionExpiresAtMillis)}"
                                            else -> "Free Plan • Upgrade to unlock all features"
                                        }
                                        Text(
                                            text = planDetail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                        if (settings.activeLicenseCode.isNotBlank() && hasPro) {
                                            Text(
                                                text = "License: ${settings.activeLicenseCode}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NeonBlueSoft
                                            )
                                        }
                                    }
                                }
                                StatusPill(
                                    text = when {
                                        settings.accountSuspended && !isAdmin -> "SUSPENDED"
                                        isAdmin -> "OWNER"
                                        hasPro -> "PRO"
                                        expiredPro -> "EXPIRED"
                                        else -> "FREE"
                                    },
                                    color = when {
                                        settings.accountSuspended && !isAdmin -> AlertRedSoft
                                        isProOrAdmin -> GuardGreenSoft
                                        else -> InkSecondary
                                    }
                                )
                            }

                            if (!settings.accountSuspended) {
                                Button(
                                    onClick = onOpenUpgradePro,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (hasPro) NeonBlueSoft else GuardGreen
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_upgrade_pro_button")
                                ) {
                                    Icon(
                                        imageVector = if (hasPro) Icons.Rounded.Key else Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = PureWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (hasPro) {
                                            "Manage Plan / Redeem Key"
                                        } else {
                                            "Upgrade to Pro / Redeem Code"
                                        },
                                        color = PureWhite
                                    )
                                }
                            }
                        }
                    }
                }

                // Firebase Cloud Sync & Google Account Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, BorderLight),
                        shadowElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = when (syncState) {
                                            is CloudSyncUiState.Synced -> Icons.Rounded.CloudDone
                                            is CloudSyncUiState.Error -> Icons.Rounded.CloudOff
                                            CloudSyncUiState.Loading -> Icons.Rounded.CloudSync
                                        },
                                        contentDescription = "Firebase Sync Status",
                                        tint = when (syncState) {
                                            is CloudSyncUiState.Synced -> GuardGreenSoft
                                            is CloudSyncUiState.Error -> AlertRedSoft
                                            CloudSyncUiState.Loading -> NeonBlueSoft
                                        },
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = userDisplayName?.takeIf { it.isNotBlank() }
                                                ?: "Firebase Cloud Account",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = InkPrimary
                                        )
                                        Text(
                                            text = userEmail?.takeIf { it.isNotBlank() }
                                                ?: "Signed in with Google",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkSecondary
                                        )
                                    }
                                }

                                StatusPill(
                                    text = when (syncState) {
                                        is CloudSyncUiState.Synced -> "Synced"
                                        is CloudSyncUiState.Error -> "Sync Issue"
                                        CloudSyncUiState.Loading -> "Syncing"
                                    },
                                    color = when (syncState) {
                                        is CloudSyncUiState.Synced -> GuardGreenSoft
                                        is CloudSyncUiState.Error -> AlertRedSoft
                                        CloudSyncUiState.Loading -> NeonBlueSoft
                                    }
                                )
                            }

                            when (syncState) {
                                is CloudSyncUiState.Synced -> {
                                    Text(
                                        text = "Cloud Backup: ${syncState.customFilterCount} filters • ${syncState.activeLockCount} active 5h locks • ${syncState.eventCount} events",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkSecondary
                                    )
                                }
                                is CloudSyncUiState.Error -> {
                                    Text(
                                        text = syncState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AlertRedSoft
                                    )
                                }
                                CloudSyncUiState.Loading -> {
                                    Text(
                                        text = "Connecting to Firebase Firestore...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkSecondary
                                    )
                                }
                            }

                            val signOutLocked = settings.isChildProtectionLocked || settings.isStrictModeActive()
                            OutlinedButton(
                                onClick = onSignOut,
                                enabled = !signOutLocked,
                                border = BorderStroke(1.dp, if (signOutLocked) BorderLight else AlertRedSoft.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = null,
                                    tint = if (signOutLocked) InkSecondary else AlertRedSoft,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (signOutLocked) "Sign Out Locked (Strict Protection)" else "Sign Out",
                                    color = if (signOutLocked) InkSecondary else AlertRedSoft
                                )
                            }
                        }
                    }
                }

                // Visual Image & Video Guard Quick Toggle
                item {
                    val canUseVisualGuard = isProOrAdmin && !(settings.accountSuspended && !isAdmin)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .let { base ->
                                if (!isProOrAdmin && !settings.accountSuspended) {
                                    base.clickable(onClick = onOpenUpgradePro)
                                } else {
                                    base
                                }
                            },
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, BorderLight),
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Image & Video Auto Detection",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPrimary
                                )
                                Text(
                                    text = "On-device frame scanner blocks explicit media with 5h lock",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkSecondary
                                )
                            }
                            if (canUseVisualGuard) {
                                Switch(
                                    checked = settings.effectiveVisualDetectionEnabled,
                                    enabled = !settings.isStrictModeActive() || !settings.effectiveVisualDetectionEnabled,
                                    onCheckedChange = onToggleVisualDetection,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = PureWhite,
                                        checkedTrackColor = GuardGreen
                                    ),
                                    modifier = Modifier.testTag("settings_visual_guard_switch")
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Pro Required",
                                        tint = AmberGoldSoft,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    StatusPill(text = "PRO", color = AmberGoldSoft)
                                }
                            }
                        }
                    }
                }

                // Permissions Hub
                item {
                    Text(
                        text = "SYSTEM PERMISSIONS",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSecondary
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PermissionStatusRow(
                            title = "Accessibility Guard Service",
                            description = "Enables Safe Web filtering, Uninstall Lock, YouTube Study & App Block.",
                            isGranted = permissions.accessibilityEnabled,
                            buttonLabel = "Open",
                            onGrantClick = { PermissionHelper.openAccessibilitySettings(context) },
                            testTag = "settings_perm_accessibility"
                        )
                        if (!permissions.accessibilityEnabled) {
                            OutlinedButton(
                                onClick = { PermissionHelper.openAppInfoSettings(context) },
                                border = BorderStroke(1.dp, BorderLight),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Android 13+? Open App Info → Allow Restricted Settings",
                                    color = NeonBlueSoft
                                )
                            }
                        }
                    }
                }
                item {
                    PermissionStatusRow(
                        title = "Usage Access",
                        description = "Required for Usage Report and Daily Usage Limit tracking.",
                        isGranted = permissions.usageStatsGranted,
                        buttonLabel = "Open",
                        onGrantClick = { PermissionHelper.openUsageAccessSettings(context) },
                        testTag = "settings_perm_usage"
                    )
                }
                item {
                    PermissionStatusRow(
                        title = "Display Over Other Apps",
                        description = "Displays instant Uninstall Lock, Safe Web Shield & calm 20s reflection cards.",
                        isGranted = permissions.overlayGranted,
                        buttonLabel = "Open",
                        onGrantClick = { PermissionHelper.openOverlaySettings(context) },
                        testTag = "settings_perm_overlay"
                    )
                }
                item {
                    PermissionStatusRow(
                        title = "Device Admin Uninstall Lock",
                        description = "Prevents impulsive app removal while Strict Lock is active.",
                        isGranted = permissions.deviceAdminEnabled,
                        buttonLabel = "Activate",
                        onGrantClick = {
                            try {
                                deviceAdminLauncher.launch(PermissionHelper.createDeviceAdminIntent(context))
                            } catch (_: Exception) {
                                PermissionHelper.requestDeviceAdmin(context)
                            }
                        },
                        testTag = "settings_perm_admin"
                    )
                }
                item {
                    PermissionStatusRow(
                        title = "Exact Alarms",
                        description = "Ensures Smart Alarm & Prayer Silence run precisely at set times.",
                        isGranted = permissions.exactAlarmGranted,
                        buttonLabel = "Allow",
                        onGrantClick = { PermissionHelper.openExactAlarmSettings(context) },
                        testTag = "settings_perm_alarm"
                    )
                }
                item {
                    PermissionStatusRow(
                        title = "Full-Screen Alarm Pop-up",
                        description = "Allows Smart Alarm screen to appear over the lock screen.",
                        isGranted = permissions.fullScreenIntentGranted,
                        buttonLabel = "Allow",
                        onGrantClick = { PermissionHelper.openFullScreenIntentSettings(context) },
                        testTag = "settings_perm_fullscreen_alarm"
                    )
                }
                item {
                    PermissionStatusRow(
                        title = "Private DNS (family.adguard-dns.com)",
                        description = "Blocks adult domains and trackers across all apps with zero battery drain.",
                        isGranted = permissions.privateDnsVerified,
                        buttonLabel = if (permissions.privateDnsVerified) "Verified" else "Setup",
                        onGrantClick = { PermissionHelper.openNetworkPrivateDnsSettings(context) },
                        testTag = "settings_perm_private_dns"
                    )
                }
                item {
                    PermissionStatusRow(
                        title = "Smart Notification Batching",
                        description = "Auto-batches distracting alerts during Study Lock & Night Curfew while allowing calls and SMS.",
                        isGranted = permissions.notificationListenerEnabled,
                        buttonLabel = if (permissions.notificationListenerEnabled) "Active" else "Enable",
                        onGrantClick = { PermissionHelper.openNotificationListenerSettings(context) },
                        testTag = "settings_perm_notification_listener"
                    )
                }
                item {
                    PermissionStatusRow(
                        title = "Unrestricted Background Battery",
                        description = "Stops OS battery savers from killing Protection Shield or Alarms.",
                        isGranted = permissions.batteryOptimizationIgnored,
                        buttonLabel = if (permissions.batteryOptimizationIgnored) "Allowed" else "Open",
                        onGrantClick = { PermissionHelper.openBatteryOptimizationSettings(context) },
                        testTag = "settings_perm_battery"
                    )
                }

                // Trust, Support, Privacy Policy & Terms Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, BorderLight),
                        shadowElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Security, contentDescription = null, tint = GuardGreenSoft)
                                    Text(
                                        text = "Support, Privacy & Integrity",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkPrimary
                                    )
                                }
                                StatusPill(
                                    text = integrityReport.summaryBadge,
                                    color = if (integrityReport.isSignatureValid) GuardGreenSoft else AmberGoldSoft
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Customer Support & School Licensing",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkSecondary
                                    )
                                    Text(
                                        text = settings.supportContact,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkPrimary
                                    )
                                    if (supportCopied) {
                                        Text(
                                            text = "Contact copied!",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GuardGreenSoft
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(settings.supportContact))
                                        supportCopied = true
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("Copy")
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showPrivacyDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_privacy_button")
                                ) {
                                    Text("Privacy Policy")
                                }
                                OutlinedButton(
                                    onClick = { showTermsDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_terms_button")
                                ) {
                                    Text("Terms of Use")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Policy & On-Device Shield") },
            text = {
                Text(
                    "SOLDIER processes screen visual checks, adult domain filtering, notification batching, and app locks 100% locally on your device. No screen images, browsing history, notification contents, or personal files are uploaded to any server.\n\nPrivate DNS Protection: When you configure Android Private DNS to family.adguard-dns.com, your device resolves DNS safely without requiring a battery-draining VPN service.\n\nGoogle Sign-In and Firestore store only your account profile, custom rules, parental pairing policies, and subscription status."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text(strings.close)
                }
            }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text(strings.termsOfUse) },
            text = {
                Text(
                    "All SOLDIER protection, alarm, focus, and study features require an active Pro subscription activated via bKash/Nagad TrxID verification or a valid license key. When a Pro term expires, app locks and Smart Study Lock disengage automatically so you are never locked out."
                )
            },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) {
                    Text(strings.close)
                }
            }
        )
    }

    if (showLanguageSheet) {
        com.example.ui.components.GlobalLanguageSelectorSheet(
            selectedCode = settings.language,
            onSelectLanguage = onSelectLanguage,
            onDismiss = { showLanguageSheet = false }
        )
    }
}
