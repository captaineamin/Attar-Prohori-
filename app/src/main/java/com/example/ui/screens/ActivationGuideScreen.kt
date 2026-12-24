package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.protection.GuardPermissionsStatus
import com.example.protection.PermissionHelper
import com.example.protection.PrivateDnsHelper
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldLightBg
import com.example.ui.theme.EmeraldRich
import com.example.ui.theme.GoldCrest
import com.example.ui.theme.GoldCream
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.GoldWarm
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceSoft
import com.example.widget.AttarFocusWidgetProvider

@Composable
fun ActivationGuideScreen(
    permissions: GuardPermissionsStatus,
    isFirstTimeFlow: Boolean,
    onRefreshPermissions: () -> Unit,
    onFinishSetup: () -> Unit,
    onSkipSetup: () -> Unit
) {
    BackHandler(enabled = !isFirstTimeFlow, onBack = onSkipSetup)
    val context = LocalContext.current
    var widgetPinnedRequested by remember { mutableStateOf(false) }

    val deviceAdminLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshPermissions()
    }

    val coreStepsCompleted = listOf(
        permissions.privateDnsVerified,
        permissions.accessibilityEnabled,
        permissions.usageStatsGranted,
        permissions.overlayGranted,
        permissions.notificationListenerEnabled,
        permissions.deviceAdminEnabled,
        widgetPinnedRequested
    ).count { it }

    val progressTarget = (coreStepsCompleted.toFloat() / 7f).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "setupProgressSpring"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceSoft)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isFirstTimeFlow) {
                IconButton(
                    onClick = onSkipSetup,
                    modifier = Modifier.testTag("guide_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = InkPrimary)
                }
                Spacer(modifier = Modifier.width(4.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Shield Activation Guide",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Zero-battery Private DNS + full device focus setup",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
            IconButton(
                onClick = onRefreshPermissions,
                modifier = Modifier.testTag("guide_refresh_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh status", tint = DeepEmerald)
            }
        }

        // Animated Emerald & Gold Header Progress Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = DeepEmerald,
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$coreStepsCompleted / 7 Steps Ready",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GoldCrest
                    ) {
                        Text(
                            text = if (coreStepsCompleted >= 5) "STRONG SHIELD" else "GUIDED SETUP",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepEmerald,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = GoldCrest,
                    trackColor = EmeraldRich,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Text(
                    text = "Attar Prohori uses native Private DNS (family.adguard-dns.com) instead of a battery-draining VPN—keeping your internet fast and reliable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldCream
                )
            }
        }

        // Step 1: Private DNS (family.adguard-dns.com)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("guide_step_private_dns"),
            shape = RoundedCornerShape(18.dp),
            color = if (permissions.privateDnsVerified) EmeraldLightBg else SurfaceCard,
            border = BorderStroke(1.dp, if (permissions.privateDnsVerified) DeepEmerald else GoldWarm.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StepCircle(number = 1, completed = permissions.privateDnsVerified)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Adult & Malware DNS Filter",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Status: ${permissions.privateDnsLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (permissions.privateDnsVerified) DeepEmerald else GoldWarm,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Text(
                    text = "Go to Android Settings -> Network & Internet -> Private DNS -> Private DNS provider hostname and enter:",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceMuted,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = PrivateDnsHelper.ADGUARD_FAMILY_HOSTNAME,
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                        color = DeepEmerald,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(
                                ClipData.newPlainText("Private DNS Hostname", PrivateDnsHelper.ADGUARD_FAMILY_HOSTNAME)
                            )
                            Toast.makeText(context, "Copied: ${PrivateDnsHelper.ADGUARD_FAMILY_HOSTNAME}", Toast.LENGTH_SHORT).show()
                        },
                        border = BorderStroke(1.dp, DeepEmerald),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("guide_copy_dns_button")
                    ) {
                        Text("Copy Hostname", color = DeepEmerald)
                    }
                    Button(
                        onClick = { PermissionHelper.openNetworkPrivateDnsSettings(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("guide_open_dns_button")
                    ) {
                        Text("Open DNS Settings", color = PureWhite)
                    }
                }
            }
        }

        // Step 2: Accessibility Service
        GuidePermissionCard(
            stepNumber = 2,
            title = "Accessibility Content Shield",
            description = "Blocks adult searches, Reels/Shorts feeds, Study Lock distractions, and uninstall tampering.",
            icon = Icons.Rounded.Shield,
            isGranted = permissions.accessibilityEnabled,
            buttonLabel = if (permissions.accessibilityEnabled) "Active" else "Enable Accessibility",
            testTag = "guide_step_accessibility",
            onAction = { PermissionHelper.openAccessibilitySettings(context) }
        )

        // Step 3: Usage Access
        GuidePermissionCard(
            stepNumber = 3,
            title = "App Usage Insights",
            description = "Tracks daily screen time, study goal limits, and weekly reports locally on device.",
            icon = Icons.Rounded.VerifiedUser,
            isGranted = permissions.usageStatsGranted,
            buttonLabel = if (permissions.usageStatsGranted) "Granted" else "Grant Usage Access",
            testTag = "guide_step_usage",
            onAction = { PermissionHelper.openUsageAccessSettings(context) }
        )

        // Step 4: Display Over Apps
        GuidePermissionCard(
            stepNumber = 4,
            title = "Display Over Other Apps",
            description = "Allows Attar Prohori to show instant Guard Lock overlays and wake-up math puzzles.",
            icon = Icons.Rounded.AutoAwesome,
            isGranted = permissions.overlayGranted,
            buttonLabel = if (permissions.overlayGranted) "Granted" else "Allow Overlay",
            testTag = "guide_step_overlay",
            onAction = { PermissionHelper.openOverlaySettings(context) }
        )

        // Step 5: Smart Notification Batcher
        GuidePermissionCard(
            stepNumber = 5,
            title = "Smart Notification Batching",
            description = "Auto-batches distracting social & game alerts during Study Lock while calls and SMS ring normally.",
            icon = Icons.Rounded.NotificationsActive,
            isGranted = permissions.notificationListenerEnabled,
            buttonLabel = if (permissions.notificationListenerEnabled) "Active" else "Enable Batching",
            testTag = "guide_step_notification_listener",
            onAction = { PermissionHelper.openNotificationListenerSettings(context) }
        )

        // Step 6: Device Admin Anti-Uninstall
        GuidePermissionCard(
            stepNumber = 6,
            title = "Anti-Uninstall Device Admin",
            description = "Prevents impulsive uninstall or force-stop while Study Lock, SOLDIER, or SOS Lock is active.",
            icon = Icons.Rounded.AdminPanelSettings,
            isGranted = permissions.deviceAdminEnabled,
            buttonLabel = if (permissions.deviceAdminEnabled) "Protected" else "Enable Admin Lock",
            testTag = "guide_step_device_admin",
            onAction = {
                runCatching {
                    deviceAdminLauncher.launch(PermissionHelper.createDeviceAdminIntent(context))
                }.onFailure {
                    PermissionHelper.requestDeviceAdmin(context)
                }
            }
        )

        // Step 7: Home Screen Focus Widget
        GuidePermissionCard(
            stepNumber = 7,
            title = "Pin Home Screen Focus Widget",
            description = "Shows your Clean Streak, Today's Study Goal, 1-Tap 25m Quick Focus, and SOS Rescue on your home screen.",
            icon = Icons.Rounded.AutoAwesome,
            isGranted = widgetPinnedRequested,
            buttonLabel = if (widgetPinnedRequested) "Requested" else "Pin Widget",
            testTag = "guide_step_widget",
            onAction = {
                val pinned = AttarFocusWidgetProvider.requestPinWidget(context)
                widgetPinnedRequested = true
                if (!pinned) {
                    Toast.makeText(
                        context,
                        "Long-press your home screen -> Widgets -> Attar Prohori Focus Shield",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isFirstTimeFlow) {
                TextButton(
                    onClick = onSkipSetup,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("guide_skip_button")
                ) {
                    Text("Configure Later", color = InkSecondary)
                }
            }
            Button(
                onClick = onFinishSetup,
                colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(if (isFirstTimeFlow) 1.5f else 1f)
                    .height(50.dp)
                    .testTag("guide_finish_button")
            ) {
                Text(
                    text = if (isFirstTimeFlow) "Enter Attar Prohori" else "Done",
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun StepCircle(number: Int, completed: Boolean) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (completed) DeepEmerald else GoldSoftBg),
        contentAlignment = Alignment.Center
    ) {
        if (completed) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = GoldCrest, modifier = Modifier.size(18.dp))
        } else {
            Text(
                text = number.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = GoldWarm,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun GuidePermissionCard(
    stepNumber: Int,
    title: String,
    description: String,
    icon: ImageVector,
    isGranted: Boolean,
    buttonLabel: String,
    testTag: String,
    onAction: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = if (isGranted) EmeraldLightBg else SurfaceCard,
        border = BorderStroke(1.dp, if (isGranted) DeepEmerald else BorderLight)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StepCircle(number = stepNumber, completed = isGranted)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(icon, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(16.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
            if (isGranted) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DeepEmerald
                ) {
                    Text(
                        text = buttonLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldCrest,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onAction,
                    border = BorderStroke(1.dp, DeepEmerald),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("${testTag}_btn")
                ) {
                    Text(buttonLabel, color = DeepEmerald, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
