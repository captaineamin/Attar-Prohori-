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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.protection.GuardPermissionsStatus
import com.example.protection.PermissionHelper
import com.example.protection.PrivateDnsHelper
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldLightBg
import com.example.ui.theme.GoldCrest
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.GoldWarm
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite
import com.example.widget.AttarFocusWidgetProvider

private val ImperialEmerald = Color(0xFF042A20)
private val ImperialEmeraldMid = Color(0xFF084233)
private val RoyalGold = Color(0xFFE7BC62)
private val RoyalGoldSoft = Color(0xFFF6DF9F)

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
        permissions.batteryOptimizationIgnored,
        widgetPinnedRequested
    ).count { it }

    val progressTarget = (coreStepsCompleted.toFloat() / 8f).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "setupProgressSpring"
    )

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
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Compact Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isFirstTimeFlow) {
                    IconButton(
                        onClick = onSkipSetup,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("guide_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = InkPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Shield Activation Guide",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Golden Era Sanctuary • Zero-Battery Protection",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onRefreshPermissions,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("guide_refresh_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh status", tint = DeepEmerald)
                }
            }

            // 1. Gilded Arabic Calligraphy Hero Banner + Live Setup Progress
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = ImperialEmerald,
                border = BorderStroke(1.2.dp, RoyalGold.copy(alpha = 0.65f)),
                shadowElevation = 4.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_setup_calligraphy_banner),
                            contentDescription = "Golden Era illuminated calligraphy banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0x33042A20),
                                            Color(0x88042A20),
                                            ImperialEmerald
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(13.dp),
                                color = Color(0xFF032B20),
                                border = BorderStroke(1.2.dp, RoyalGold),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_soldier_logo_gold),
                                    contentDescription = "SOLDIER Golden Era Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "WISDOM & SERENITY",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 1.6.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = RoyalGoldSoft
                                )
                                Text(
                                    text = "$coreStepsCompleted / 8 Protection Steps Ready",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = RoyalGold
                            ) {
                                Text(
                                    text = if (coreStepsCompleted >= 6) "STRONG" else "SETUP",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ImperialEmerald,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            color = RoyalGold,
                            trackColor = ImperialEmeraldMid,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                        Text(
                            text = "SOLDIER combines native Private DNS with calm on-device focus locks—protecting your attention without a battery-draining VPN.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.86f)
                        )
                    }
                }
            }

            // 2. Visual 3-Layer Shield Architecture Diagram Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderLight),
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "HOW YOUR SHIELD WORKS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.1.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = GoldWarm
                            )
                            Text(
                                text = "3-Ring Layered Architecture",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = InkPrimary
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = DeepEmerald,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .aspectRatio(16f / 9f)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_setup_shield_diagram),
                            contentDescription = "Three concentric emerald and gold protection rings around a smartphone",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DiagramLayerChip(
                            step = "RING 1",
                            title = "DNS Filter",
                            subtitle = "Zero battery",
                            active = permissions.privateDnsVerified,
                            modifier = Modifier.weight(1f)
                        )
                        DiagramLayerChip(
                            step = "RING 2",
                            title = "App Shield",
                            subtitle = "Reels & URLs",
                            active = permissions.accessibilityEnabled && permissions.overlayGranted,
                            modifier = Modifier.weight(1f)
                        )
                        DiagramLayerChip(
                            step = "RING 3",
                            title = "Anti-Tamper",
                            subtitle = "Focus & Lock",
                            active = permissions.deviceAdminEnabled,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Step 1: Private DNS (family.adguard-dns.com)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guide_step_private_dns"),
                shape = RoundedCornerShape(20.dp),
                color = if (permissions.privateDnsVerified) EmeraldLightBg else SurfaceCard,
                border = BorderStroke(
                    1.dp,
                    if (permissions.privateDnsVerified) DeepEmerald.copy(alpha = 0.6f) else RoyalGold.copy(alpha = 0.65f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StepCircle(number = 1, completed = permissions.privateDnsVerified)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Adult & Malware DNS Filter",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = InkPrimary
                            )
                            Text(
                                text = "Status: ${permissions.privateDnsLabel}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (permissions.privateDnsVerified) DeepEmerald else GoldWarm
                            )
                        }
                    }

                    Text(
                        text = "Settings → Network & Internet → Private DNS → Private DNS provider hostname:",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceSoft,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = PrivateDnsHelper.ADGUARD_FAMILY_HOSTNAME,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = DeepEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = DeepEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(
                                    ClipData.newPlainText(
                                        "Private DNS Hostname",
                                        PrivateDnsHelper.ADGUARD_FAMILY_HOSTNAME
                                    )
                                )
                                Toast.makeText(
                                    context,
                                    "Copied: ${PrivateDnsHelper.ADGUARD_FAMILY_HOSTNAME}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            border = BorderStroke(1.dp, DeepEmerald),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("guide_copy_dns_button")
                        ) {
                            Text(
                                "Copy Host",
                                color = DeepEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = { PermissionHelper.openNetworkPrivateDnsSettings(context) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeepEmerald,
                                contentColor = PureWhite
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("guide_open_dns_button")
                        ) {
                            Text(
                                "Open DNS",
                                color = PureWhite,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Section Label
            Text(
                text = "CORE PERMISSIONS & WIDGET",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = InkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )

            GuidePermissionCard(
                stepNumber = 2,
                title = "Accessibility Content Shield",
                description = "Blocks adult searches, Reels/Shorts feeds, Study Lock distractions, and uninstall tampering.",
                icon = Icons.Rounded.Shield,
                isGranted = permissions.accessibilityEnabled,
                buttonLabel = if (permissions.accessibilityEnabled) "Active" else "Enable",
                testTag = "guide_step_accessibility",
                onAction = { PermissionHelper.openAccessibilitySettings(context) }
            )

            GuidePermissionCard(
                stepNumber = 3,
                title = "App Usage Insights",
                description = "Tracks daily screen time, study goal limits, and weekly reports locally on device.",
                icon = Icons.Rounded.VerifiedUser,
                isGranted = permissions.usageStatsGranted,
                buttonLabel = if (permissions.usageStatsGranted) "Granted" else "Grant",
                testTag = "guide_step_usage",
                onAction = { PermissionHelper.openUsageAccessSettings(context) }
            )

            GuidePermissionCard(
                stepNumber = 4,
                title = "Display Over Other Apps",
                description = "Allows SOLDIER to display instant Guard Lock overlays and wake-up math puzzles.",
                icon = Icons.Rounded.AutoAwesome,
                isGranted = permissions.overlayGranted,
                buttonLabel = if (permissions.overlayGranted) "Granted" else "Allow",
                testTag = "guide_step_overlay",
                onAction = { PermissionHelper.openOverlaySettings(context) }
            )

            GuidePermissionCard(
                stepNumber = 5,
                title = "Smart Notification Batching",
                description = "Auto-batches distracting social & game alerts during Study Lock while calls and SMS ring normally.",
                icon = Icons.Rounded.NotificationsActive,
                isGranted = permissions.notificationListenerEnabled,
                buttonLabel = if (permissions.notificationListenerEnabled) "Active" else "Enable",
                testTag = "guide_step_notification_listener",
                onAction = { PermissionHelper.openNotificationListenerSettings(context) }
            )

            GuidePermissionCard(
                stepNumber = 6,
                title = "Anti-Uninstall Device Admin",
                description = "Prevents impulsive uninstall or force-stop while Study Lock, Musalla, or SOS Lock is active.",
                icon = Icons.Rounded.AdminPanelSettings,
                isGranted = permissions.deviceAdminEnabled,
                buttonLabel = if (permissions.deviceAdminEnabled) "Protected" else "Enable",
                testTag = "guide_step_device_admin",
                onAction = {
                    runCatching {
                        deviceAdminLauncher.launch(PermissionHelper.createDeviceAdminIntent(context))
                    }.onFailure {
                        PermissionHelper.requestDeviceAdmin(context)
                    }
                }
            )

            GuidePermissionCard(
                stepNumber = 7,
                title = "Unrestricted Battery (OEM Fix)",
                description = "Stops Xiaomi, Samsung, Oppo, Vivo & Realme from sleeping SOLDIER's shield and alarms in the background.",
                icon = Icons.Rounded.Security,
                isGranted = permissions.batteryOptimizationIgnored,
                buttonLabel = if (permissions.batteryOptimizationIgnored) "Unrestricted" else "Fix",
                testTag = "guide_step_battery",
                onAction = { PermissionHelper.openBatteryOptimizationSettings(context) }
            )

            GuidePermissionCard(
                stepNumber = 8,
                title = "Pin Home Screen Focus Widget",
                description = "Shows your Clean Streak, Today's Study Goal, 1-Tap 25m Quick Focus, and SOS Rescue on your home screen.",
                icon = Icons.Rounded.AutoAwesome,
                isGranted = widgetPinnedRequested,
                buttonLabel = if (widgetPinnedRequested) "Requested" else "Pin",
                testTag = "guide_step_widget",
                onAction = {
                    val pinned = AttarFocusWidgetProvider.requestPinWidget(context)
                    widgetPinnedRequested = true
                    if (!pinned) {
                        Toast.makeText(
                            context,
                            "Long-press your home screen → Widgets → SOLDIER Focus",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )

            // 3. Closing Sanctuary Photo Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = ImperialEmerald,
                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.50f)),
                shadowElevation = 2.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_setup_sanctuary_photo),
                        contentDescription = "Sunlit scholarly sanctuary desk inspired by the Golden Era",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xE0042A20),
                                        Color(0x99042A20),
                                        Color(0x33042A20)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxWidth(0.76f)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "GOLDEN ERA DISCIPLINE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.4.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = RoyalGoldSoft
                        )
                        Text(
                            text = "Guard your mind.\nBuild something timeless.",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 22.sp
                            ),
                            color = PureWhite
                        )
                        Text(
                            text = "Unstoppable Soul.",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // Primary Action Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isFirstTimeFlow) {
                    TextButton(
                        onClick = onSkipSetup,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("guide_skip_button")
                    ) {
                        Text(
                            "Configure Later",
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Button(
                    onClick = onFinishSetup,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepEmerald,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(if (isFirstTimeFlow) 1.5f else 1f)
                        .height(52.dp)
                        .testTag("guide_finish_button")
                ) {
                    Text(
                        text = if (isFirstTimeFlow) "Enter SOLDIER" else "Done",
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun DiagramLayerChip(
    step: String,
    title: String,
    subtitle: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (active) EmeraldLightBg else SurfaceSoft,
        border = BorderStroke(
            1.dp,
            if (active) DeepEmerald.copy(alpha = 0.55f) else BorderLight
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = if (active) "✓ $step" else step,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                color = if (active) DeepEmerald else GoldWarm,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StepCircle(number: Int, completed: Boolean) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (completed) DeepEmerald else GoldSoftBg),
        contentAlignment = Alignment.Center
    ) {
        if (completed) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = "Completed",
                tint = PureWhite,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Text(
                text = number.toString(),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = GoldWarm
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
        shape = RoundedCornerShape(20.dp),
        color = if (isGranted) EmeraldLightBg else SurfaceCard,
        border = BorderStroke(
            1.dp,
            if (isGranted) DeepEmerald.copy(alpha = 0.55f) else BorderLight
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StepCircle(number = stepNumber, completed = isGranted)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = DeepEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = InkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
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
                        shape = RoundedCornerShape(999.dp),
                        color = DeepEmerald
                    ) {
                        Text(
                            text = buttonLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onAction,
                        border = BorderStroke(1.dp, DeepEmerald),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("${testTag}_btn")
                    ) {
                        Text(
                            text = buttonLabel,
                            color = DeepEmerald,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
