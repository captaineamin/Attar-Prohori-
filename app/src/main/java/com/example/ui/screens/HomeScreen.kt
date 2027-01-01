package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.alarm.AlarmScheduler
import com.example.data.local.BatchedNotificationEntity
import com.example.data.local.BlockedAppEntity
import com.example.data.local.ExamCountdownEntity
import com.example.data.local.FiveHourLockEntity
import com.example.data.local.GuardSettingsState
import com.example.data.local.MathAlarmEntity
import com.example.data.local.ProtectionEventEntity
import com.example.protection.GuardPermissionsStatus
import com.example.protection.LocalShieldVpnService
import com.example.ui.components.BreathingShieldOrb
import com.example.ui.components.ContextModeSwitcher
import com.example.ui.components.SanctuaryMood
import com.example.ui.components.SoldierSpring
import com.example.ui.components.StatusPill
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.TacticalCyberSanctuary
import com.example.ui.theme.AlarmCardBg
import com.example.ui.theme.AlarmCardBorder
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedSoft
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldSoft
import com.example.ui.theme.BlockCardBg
import com.example.ui.theme.BlockCardBorder
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldLightBg
import com.example.ui.theme.EmeraldRich
import com.example.ui.theme.GoldCrest
import com.example.ui.theme.GoldCream
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.GoldWarm
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.HikmatixThemeMode
import com.example.ui.theme.HikmatixThemeState
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MathCardBg
import com.example.ui.theme.MathCardBorder
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleSoft
import com.example.ui.theme.ProtectionCardBg
import com.example.ui.theme.ProtectionCardBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class HomeAlertItem(
    val id: String,
    val title: String,
    val message: String,
    val category: String,
    val accent: Color,
    val icon: ImageVector,
    val onAction: (() -> Unit)? = null,
    val actionLabel: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    settings: GuardSettingsState,
    alarms: List<MathAlarmEntity>,
    activeFiveHourLocks: List<FiveHourLockEntity>,
    blockedApps: List<BlockedAppEntity>,
    protectionEvents: List<ProtectionEventEntity> = emptyList(),
    permissions: GuardPermissionsStatus = GuardPermissionsStatus(),
    exams: List<ExamCountdownEntity> = emptyList(),
    batchedNotifications: List<BatchedNotificationEntity> = emptyList(),
    userDisplayName: String? = null,
    userEmail: String? = null,
    isAdmin: Boolean = false,
    isProOrAdmin: Boolean = false,
    themeMode: HikmatixThemeMode = HikmatixThemeState.mode,
    onSelectThemeMode: (HikmatixThemeMode) -> Unit = {},
    onOpenAlarm: () -> Unit,
    onOpenProtection: () -> Unit,
    onOpenAppBlock: () -> Unit,
    onOpenFocusMode: () -> Unit = {},
    onOpenPrayerSilence: () -> Unit = {},
    onOpenStudyLock: () -> Unit = {},
    onOpenSoldier: () -> Unit = {},
    onOpenNightCurfew: () -> Unit = {},
    onOpenYouTubeStudy: () -> Unit = {},
    onOpenParentalControl: () -> Unit = {},
    onOpenCampusControl: () -> Unit = {},
    onOpenHopeCenter: () -> Unit = {},
    onOpenUnstoppableSoul: () -> Unit = {},
    onOpenActivationGuide: () -> Unit = {},
    onOpenWeeklyReport: () -> Unit = {},
    onOpenOfflineShield: () -> Unit = {},
    onOpenSacredTools: () -> Unit = {},
    onOpenMindfulLoop: () -> Unit = {},
    onOpenApicDashboard: () -> Unit = {},
    onOpenApHifHub: () -> Unit = {},
    onOpenVisualShield: () -> Unit = {},
    onOpenOmniShieldXdr: () -> Unit = {},
    onOpenExamOs: () -> Unit = {},
    onOpenSentinelShieldPro: () -> Unit = {},
    onClearBatchedNotifications: () -> Unit = {},
    onDismissFocusDigest: () -> Unit = {},
    onOpenUsageReport: () -> Unit = {},
    onOpenSchedule: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenAdminPanel: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onDismissNotice: (String) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var showNotificationsSheet by remember { mutableStateOf(false) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(settings.focusSessionEndMillis) {
        nowMillis = System.currentTimeMillis()
        while (settings.focusSessionEndMillis > nowMillis) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val enabledAlarms = alarms.filter { it.isEnabled }
    val nextAlarm = remember(enabledAlarms, nowMillis / 60_000L) {
        enabledAlarms.minByOrNull { AlarmScheduler.computeNextTriggerMillis(it, nowMillis) }
    }
    val focusRemainingMs = (settings.focusSessionEndMillis - nowMillis).coerceAtLeast(0L)
    val focusRemainingMin = focusRemainingMs / 60_000L
    val activeBlockRuleCount = blockedApps.count { rule ->
        rule.isAlwaysBlocked ||
            rule.tempBlockUntilMillis > nowMillis ||
            (focusRemainingMs > 0L && rule.focusBlockActive) ||
            rule.dailyLimitMinutes > 0
    }

    val noticeSignature = "${settings.globalNoticeTitle}|${settings.globalNoticeMessage}"
    val hasUnreadAdminNotice = settings.globalNoticeActive &&
        settings.globalNoticeMessage.isNotBlank() &&
        settings.dismissedNoticeSignature != noticeSignature

    val alerts = remember(
        settings,
        activeFiveHourLocks,
        protectionEvents,
        batchedNotifications,
        hasUnreadAdminNotice,
        isProOrAdmin
    ) {
        buildList {
            if (batchedNotifications.isNotEmpty()) {
                val appSummary = batchedNotifications.map { it.appName }.distinct().take(3).joinToString(", ")
                add(
                    HomeAlertItem(
                        id = "focus_digest",
                        title = "Focus Digest: ${batchedNotifications.size} Batched Alert(s)",
                        message = "Held silently from $appSummary during active Focus / Curfew.",
                        category = "DIGEST",
                        accent = DeepEmerald,
                        icon = Icons.Rounded.NotificationsActive,
                        onAction = {
                            onClearBatchedNotifications()
                        },
                        actionLabel = "Clear Digest"
                    )
                )
            }
            if (settings.globalNoticeActive && settings.globalNoticeMessage.isNotBlank()) {
                add(
                    HomeAlertItem(
                        id = "admin_notice",
                        title = settings.globalNoticeTitle.ifBlank { "Admin Announcement" },
                        message = settings.globalNoticeMessage,
                        category = "NOTICE",
                        accent = AmberGoldSoft,
                        icon = Icons.Rounded.WarningAmber,
                        onAction = if (hasUnreadAdminNotice) {
                            { onDismissNotice(noticeSignature) }
                        } else null,
                        actionLabel = if (hasUnreadAdminNotice) "Mark Read" else null
                    )
                )
            }
            if (settings.isSoldierAllowedForUser) {
                add(
                    HomeAlertItem(
                        id = "soldier_status",
                        title = if (settings.soldierEnabled) {
                            "Musalla Prayer Shield Active"
                        } else {
                            "Musalla Prayer Accountability"
                        },
                        message = if (settings.soldierEnabled) {
                            "${settings.soldierCity} • ${settings.soldierCompletedPrayers.size}/5 Waqt verified today."
                        } else {
                            "Enable 5-Waqt Prayer QR accountability for ${settings.soldierCity}."
                        },
                        category = "MUSALLA",
                        accent = if (settings.soldierEnabled) GuardGreenSoft else NeonBlueSoft,
                        icon = Icons.Rounded.VerifiedUser,
                        onAction = {
                            showNotificationsSheet = false
                            onOpenSoldier()
                        },
                        actionLabel = "Open"
                    )
                )
            }
            if (settings.studyLockEnabled) {
                val studiedMin = settings.todayStudySeconds / 60
                val targetMin = settings.studyDailyTargetMinutes
                add(
                    HomeAlertItem(
                        id = "study_goal",
                        title = "Study Lock Daily Target",
                        message = "Completed $studiedMin of $targetMin minutes today.",
                        category = "STUDY",
                        accent = NeonPurpleSoft,
                        icon = Icons.Rounded.MenuBook,
                        onAction = {
                            showNotificationsSheet = false
                            onOpenStudyLock()
                        },
                        actionLabel = "View"
                    )
                )
            }
            if (activeFiveHourLocks.isNotEmpty()) {
                add(
                    HomeAlertItem(
                        id = "five_hour_locks",
                        title = "${activeFiveHourLocks.size} App(s) Under 5-Hour Lock",
                        message = activeFiveHourLocks.joinToString(", ") { it.appName },
                        category = "SHIELD",
                        accent = AlertRedSoft,
                        icon = Icons.Rounded.Lock,
                        onAction = {
                            showNotificationsSheet = false
                            onOpenProtection()
                        },
                        actionLabel = "Logs"
                    )
                )
            }
            val fmt = SimpleDateFormat("MMM dd, HH:mm", Locale.US)
            protectionEvents.take(5).forEach { evt ->
                add(
                    HomeAlertItem(
                        id = "evt_${evt.id}_${evt.timestampMillis}",
                        title = "${evt.appName} — ${evt.matchedTerm}",
                        message = "Blocked at ${fmt.format(Date(evt.timestampMillis))} • ${evt.ayahRef}",
                        category = "BLOCKED",
                        accent = GuardGreenSoft,
                        icon = Icons.Rounded.Shield
                    )
                )
            }
        }
    }

    val unreadBadgeCount = (if (hasUnreadAdminNotice) 1 else 0) +
        activeFiveHourLocks.size +
        (if (settings.focusDigestPending && batchedNotifications.isNotEmpty()) 1 else 0)

    val signOutLocked = settings.isChildProtectionLocked ||
        settings.isStrictModeActive(nowMillis)

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = SurfaceWhite,
                modifier = Modifier.widthIn(max = 310.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 18.dp)
                ) {
                    // Branded User Header with SOLDIER Golden Era Logo
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF072A23),
                                border = BorderStroke(1.5.dp, Color(0xFFE6B95C).copy(alpha = 0.78f)),
                                shadowElevation = 3.dp,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_soldier_logo_gold),
                                    contentDescription = "SOLDIER Brand Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(13.dp))
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userDisplayName?.takeIf { it.isNotBlank() } ?: com.example.i18n.LocalAppStrings.current.appName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = userEmail?.takeIf { it.isNotBlank() } ?: com.example.i18n.LocalAppStrings.current.tagline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                    maxLines = 1
                                )
                            }
                            StatusPill(
                                text = if (isAdmin) "ADMIN" else "CONTEST",
                                color = if (isAdmin) NeonBlueSoft else GuardGreenSoft
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HikmatixThemeMode.entries.forEach { option ->
                                val selected = themeMode == option
                                Surface(
                                    onClick = { onSelectThemeMode(option) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) EmeraldRich else SurfaceSoft,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) EmeraldRich else BorderLight
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .height(48.dp)
                                        .testTag("drawer_theme_${option.code.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = option.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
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

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = BorderLight)

                    fun closeAndNavigate(action: () -> Unit) {
                        scope.launch { drawerState.close() }
                        action()
                    }

                    DrawerSectionLabel("STUDY & FOCUS")
                    DrawerItem("Focus Mode", Icons.Rounded.Timer, "drawer_focus_mode") { closeAndNavigate(onOpenFocusMode) }
                    DrawerItem("Study Lock", Icons.Rounded.MenuBook, "drawer_study_lock") { closeAndNavigate(onOpenStudyLock) }
                    DrawerItem("YouTube Study Mode", Icons.Rounded.PlayArrow, "drawer_youtube_study") { closeAndNavigate(onOpenYouTubeStudy) }
                    DrawerItem("Hope & Motivation Center", Icons.Rounded.AutoAwesome, "drawer_hope_center") { closeAndNavigate(onOpenHopeCenter) }
                    DrawerItem("Unstoppable Soul (Scholars & Courses)", Icons.Rounded.VerifiedUser, "drawer_unstoppable_soul") { closeAndNavigate(onOpenUnstoppableSoul) }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = BorderLight)
                    DrawerSectionLabel("PROTECTION & DISCIPLINE")
                    DrawerItem("Protection Hub & Reels", Icons.Rounded.Shield, "drawer_protection") { closeAndNavigate(onOpenProtection) }
                    DrawerItem("OmniShield XDR & Command Center", Icons.Rounded.Security, "drawer_omnishield_xdr") { closeAndNavigate(onOpenOmniShieldXdr) }
                    DrawerItem("Sentinel Shield Pro (Zero-Day AI)", Icons.Rounded.Shield, "drawer_sentinel_shield_pro") { closeAndNavigate(onOpenSentinelShieldPro) }
                    DrawerItem("AI Visual Shield & Kids Safety", Icons.Rounded.VerifiedUser, "drawer_visual_shield") { closeAndNavigate(onOpenVisualShield) }
                    DrawerItem("Parent & Kids Control", Icons.Rounded.Person, "drawer_parental_control") { closeAndNavigate(onOpenParentalControl) }
                    DrawerItem("Campus Control (School/College)", Icons.Rounded.School, "drawer_campus_control") { closeAndNavigate(onOpenCampusControl) }
                    DrawerItem("SOLDIER Exam OS (Offline)", Icons.Rounded.MenuBook, "drawer_exam_os") { closeAndNavigate(onOpenExamOs) }
                    DrawerItem("App Block", Icons.Rounded.Lock, "drawer_app_block") { closeAndNavigate(onOpenAppBlock) }
                    DrawerItem("Smart Alarm", Icons.Rounded.Alarm, "drawer_alarm") { closeAndNavigate(onOpenAlarm) }
                    if (settings.isSoldierAllowedForUser) {
                        DrawerItem("Prayer Silence", Icons.Rounded.Schedule, "drawer_prayer_silence") { closeAndNavigate(onOpenPrayerSilence) }
                        DrawerItem("Musalla Prayer Guard", Icons.Rounded.VerifiedUser, "drawer_soldier") { closeAndNavigate(onOpenSoldier) }
                    }
                    DrawerItem("Night Curfew Lock", Icons.Rounded.Schedule, "drawer_night_curfew") { closeAndNavigate(onOpenNightCurfew) }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = BorderLight)
                    DrawerSectionLabel("INTELLIGENCE & DISCIPLINE")
                    DrawerItem("APIC v1.0 Intelligence", Icons.Rounded.AutoAwesome, "drawer_apic_dashboard") { closeAndNavigate(onOpenApicDashboard) }
                    DrawerItem("AP-HIF Lab (AES•IVE•FCX)", Icons.Rounded.Shield, "drawer_ap_hif_hub") { closeAndNavigate(onOpenApHifHub) }
                    DrawerItem("Impulse Control", Icons.Rounded.Bolt, "drawer_mindful_loop") { closeAndNavigate(onOpenMindfulLoop) }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = BorderLight)
                    DrawerSectionLabel("INSIGHTS & ACCOUNT")
                    DrawerItem("Activation Setup Guide", Icons.Rounded.VerifiedUser, "drawer_activation_guide") { closeAndNavigate(onOpenActivationGuide) }
                    DrawerItem("Usage Report", Icons.Rounded.BarChart, "drawer_usage") { closeAndNavigate(onOpenUsageReport) }
                    DrawerItem("App Schedule", Icons.Rounded.CalendarMonth, "drawer_schedule") { closeAndNavigate(onOpenSchedule) }
                    DrawerItem("Settings & Sync", Icons.Rounded.Settings, "drawer_settings") { closeAndNavigate(onOpenSettings) }
                    if (isAdmin) {
                        DrawerItem("Admin Console", Icons.Rounded.AdminPanelSettings, "drawer_admin") { closeAndNavigate(onOpenAdminPanel) }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = BorderLight)
                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = if (signOutLocked) "Sign Out Locked (Strict Mode)" else "Sign Out",
                                color = if (signOutLocked) InkMuted else AlertRedSoft,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selected = false,
                        onClick = {
                            if (!signOutLocked) {
                                closeAndNavigate(onSignOut)
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (signOutLocked) Icons.Rounded.Lock else Icons.Rounded.Logout,
                                contentDescription = null,
                                tint = if (signOutLocked) InkMuted else AlertRedSoft
                            )
                        },
                        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = Color.Transparent),
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("drawer_sign_out")
                    )
                }
            }
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (HikmatixThemeState.isDark) Color.Transparent else SurfaceWhite)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                DeepEmerald.copy(alpha = 0.045f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.14f, size.height * 0.08f),
                            radius = size.width * 0.60f
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                GoldCrest.copy(alpha = 0.055f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.90f, size.height * 0.28f),
                            radius = size.width * 0.50f
                        )
                    )
                },
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                // Top Brand Header with Menu Button & Notification Center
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
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceSoft,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { scope.launch { drawerState.open() } }
                                .testTag("home_menu_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = "Open Navigation Menu",
                                    tint = InkPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF059669),
                            border = BorderStroke(1.2.dp, Color(0xFFFCD34D).copy(alpha = 0.85f)),
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .testTag("home_brand_banner")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color(0xFF059669),
                                                Color(0xFF0D9488),
                                                Color(0xFF0284C7)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF072A23),
                                        border = BorderStroke(1.2.dp, Color(0xFFE6B95C)),
                                        shadowElevation = 2.dp,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_soldier_logo_gold),
                                            contentDescription = "SOLDIER Emblem",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.Start,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = com.example.i18n.LocalAppStrings.current.appName,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 2.6.sp
                                            ),
                                            color = PureWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = com.example.i18n.LocalAppStrings.current.tagline,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Medium,
                                                letterSpacing = 0.2.sp
                                            ),
                                            color = Color(0xFFF3D58D),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Notification Bell with Live Badge
                    Box(contentAlignment = Alignment.TopEnd) {
                        Surface(
                            shape = CircleShape,
                            color = SurfaceSoft,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { showNotificationsSheet = true }
                                .testTag("home_notifications_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (unreadBadgeCount > 0) {
                                        Icons.Rounded.NotificationsActive
                                    } else {
                                        Icons.Rounded.Notifications
                                    },
                                    contentDescription = "Notifications Center",
                                    tint = if (unreadBadgeCount > 0) DeepEmerald else InkSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        if (unreadBadgeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(AlertRed)
                            )
                        }
                    }
                }

                // Admin Global Broadcast Notice Banner
                if (hasUnreadAdminNotice) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_global_notice_banner"),
                        shape = RoundedCornerShape(18.dp),
                        color = BlockCardBg,
                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f)),
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = "Announcement",
                                tint = AmberGoldSoft,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = settings.globalNoticeTitle.ifBlank { "Important Notice" },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = InkPrimary
                                )
                                Text(
                                    text = settings.globalNoticeMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                            IconButton(
                                onClick = { onDismissNotice(noticeSignature) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss Notice",
                                    tint = InkSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // 7-Step Activation Setup Guide Reminder Banner
                if (!settings.activationGuideCompleted || !permissions.accessibilityEnabled || !permissions.privateDnsVerified) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenActivationGuide)
                            .testTag("home_activation_guide_banner"),
                        shape = RoundedCornerShape(16.dp),
                        color = EmeraldLightBg,
                        border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = "Setup Guide",
                                    tint = DeepEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Complete 7-Step Protection Setup",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = DeepEmerald
                                    )
                                    Text(
                                        text = "Configure Private DNS (AdGuard Family), Accessibility & Notification Batching.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                }
                            }
                            StatusPill(text = "SETUP", color = DeepEmerald)
                        }
                    }
                }

                // Focus Digest Ready Card (batched notifications captured during Focus / Curfew)
                if (settings.focusDigestPending && batchedNotifications.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_focus_digest_card"),
                        shape = RoundedCornerShape(16.dp),
                        color = GoldSoftBg,
                        border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = "Focus Digest",
                                        tint = GoldWarm,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Focus Digest Ready (${batchedNotifications.size})",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                }
                                StatusPill(text = "BATCHED", color = GoldWarm)
                            }
                            Text(
                                text = "Held silently from: " + batchedNotifications
                                    .map { it.appName }
                                    .distinct()
                                    .take(4)
                                    .joinToString(", "),
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                TextButton(onClick = { showNotificationsSheet = true }) {
                                    Text("View Digest", color = DeepEmerald, fontWeight = FontWeight.Bold)
                                }
                                TextButton(onClick = onClearBatchedNotifications) {
                                    Text("Clear All", color = InkSecondary)
                                }
                                TextButton(onClick = onDismissFocusDigest) {
                                    Text("Dismiss", color = InkMuted)
                                }
                            }
                        }
                    }
                }

                // Nearest Exam Countdown Pill
                val nearestExam = remember(exams, nowMillis) {
                    exams.filter { it.examDateMillis > nowMillis }.minByOrNull { it.examDateMillis }
                }
                if (nearestExam != null) {
                    val daysLeft = (((nearestExam.examDateMillis - nowMillis) + 86_399_999L) / 86_400_000L).toInt().coerceAtLeast(1)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenStudyLock)
                            .testTag("home_nearest_exam_card"),
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, EmeraldRich.copy(alpha = 0.30f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MenuBook,
                                    contentDescription = "Upcoming Exam",
                                    tint = EmeraldRich,
                                    modifier = Modifier.size(19.dp)
                                )
                                Column {
                                    Text(
                                        text = nearestExam.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${nearestExam.subject} • Study Lock Countdown",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            StatusPill(text = "${daysLeft}d left", color = EmeraldRich)
                        }
                    }
                }

                // Living Command Core: Breathing Shield Orb + Context-Aware Mode Switcher
                val strictActive = settings.isStrictModeActive(nowMillis)
                val greetingText = remember(nowMillis / 300_000L) {
                    val hr = java.util.Calendar.getInstance().apply { timeInMillis = nowMillis }.get(java.util.Calendar.HOUR_OF_DAY)
                    when (hr) {
                        in 5..11 -> "Good Morning"
                        in 12..16 -> "Good Afternoon"
                        in 17..20 -> "Good Evening"
                        else -> "Restful Night"
                    }
                }
                val sicScore = remember(
                    settings.mindfulLoopDailyTriggeredLoops,
                    settings.mindfulLoopDailyBlockedLoops,
                    settings.mindfulLoopDailyGhostChecks
                ) {
                    com.example.engine.MindfulLoopGuardEngine.computeSelfControlScore(
                        triggeredImpulses = settings.mindfulLoopDailyTriggeredLoops,
                        resistedImpulses = settings.mindfulLoopDailyBlockedLoops,
                        ghostChecks = settings.mindfulLoopDailyGhostChecks
                    )
                }
                var selectedMoodOverride by remember { mutableStateOf<SanctuaryMood?>(null) }
                val autoMood = when {
                    strictActive -> SanctuaryMood.ALERT
                    focusRemainingMs > 0 -> SanctuaryMood.DEEP_WORK
                    else -> SanctuaryMood.SHIELD
                }
                val activeMood = selectedMoodOverride ?: autoMood
                val visualMood = if (strictActive && selectedMoodOverride == null) SanctuaryMood.ALERT else activeMood
                val heroAccent by animateColorAsState(
                    targetValue = visualMood.primaryAccent,
                    animationSpec = tween(550),
                    label = "heroAccent"
                )
                val heroSecondary by animateColorAsState(
                    targetValue = visualMood.secondaryAccent,
                    animationSpec = tween(550),
                    label = "heroSecondary"
                )
                val heroAmbient by animateColorAsState(
                    targetValue = visualMood.ambientGlow,
                    animationSpec = tween(650),
                    label = "heroAmbient"
                )
                val coreSurface = if (HikmatixThemeState.isDark) TacticalCyberSanctuary.SlateGlass else Color(0xFF0A1624)
                val coreBgTop = if (HikmatixThemeState.isDark) TacticalCyberSanctuary.ObsidianBg else Color(0xFF0D2132)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(index = 0, delayStepMs = 45, offsetYDp = 24f)
                        .testTag("home_golden_hero_card"),
                    shape = RoundedCornerShape(26.dp),
                    color = coreSurface,
                    border = BorderStroke(
                        if (strictActive) 1.5.dp else 1.dp,
                        Brush.linearGradient(
                            colors = listOf(
                                heroAccent.copy(alpha = if (strictActive) 0.88f else 0.55f),
                                PureWhite.copy(alpha = 0.12f),
                                heroSecondary.copy(alpha = 0.35f)
                            )
                        )
                    ),
                    shadowElevation = 8.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(heroAmbient.copy(alpha = 0.92f), coreSurface, coreBgTop)
                                )
                            )
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(heroAccent.copy(alpha = 0.24f), Color.Transparent),
                                        center = Offset(size.width * 0.84f, size.height * 0.26f),
                                        radius = size.width * 0.72f
                                    )
                                )
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(heroSecondary.copy(alpha = 0.14f), Color.Transparent),
                                        center = Offset(size.width * 0.12f, size.height * 0.88f),
                                        radius = size.width * 0.55f
                                    )
                                )
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$greetingText • ${visualMood.label}".uppercase(Locale.US),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 1.25.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = heroAccent.copy(alpha = 0.92f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = heroAccent.copy(alpha = if (strictActive) 0.92f else 0.16f),
                                    border = BorderStroke(1.dp, heroAccent.copy(alpha = 0.72f))
                                ) {
                                    Text(
                                        text = when {
                                            !isProOrAdmin -> "PRO"
                                            strictActive -> "ALERT • STRICT"
                                            settings.effectiveAntiTamperEnabled -> "TAMPER LOCK"
                                            else -> visualMood.badge
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.6.sp
                                        ),
                                        color = if (strictActive) TacticalCyberSanctuary.ObsidianBg else PureWhite,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = when {
                                            strictActive -> "Disciplined Focus"
                                            activeMood == SanctuaryMood.PRAYER -> "Prayer Sanctuary"
                                            activeMood == SanctuaryMood.NIGHT_CURFEW -> "Night Curfew"
                                            activeMood == SanctuaryMood.DEEP_WORK || focusRemainingMs > 0 -> "Deep Focus Active"
                                            else -> "Unstoppable Soul"
                                        },
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = (-0.3).sp
                                        ),
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (settings.mindfulLoopEnabled) {
                                            "SIC Score $sicScore/100 • ${settings.cleanStreakDays}d clean streak"
                                        } else {
                                            "Guard your mind. Master every unlock."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PureWhite.copy(alpha = 0.80f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                BreathingShieldOrb(
                                    mood = visualMood,
                                    isThreatAlert = strictActive,
                                    shieldActive = settings.effectiveProtectionEnabled,
                                    size = 90.dp,
                                    onClick = {
                                        selectedMoodOverride = when (activeMood) {
                                            SanctuaryMood.SHIELD -> SanctuaryMood.DEEP_WORK
                                            SanctuaryMood.DEEP_WORK -> SanctuaryMood.PRAYER
                                            SanctuaryMood.PRAYER -> SanctuaryMood.NIGHT_CURFEW
                                            else -> SanctuaryMood.SHIELD
                                        }
                                    }
                                )
                            }

                            // Context-Aware Living Mode Switcher
                            ContextModeSwitcher(
                                activeMood = activeMood,
                                onSelectMood = { chosen ->
                                    selectedMoodOverride = chosen
                                    when (chosen) {
                                        SanctuaryMood.DEEP_WORK -> if (focusRemainingMs == 0L) onOpenFocusMode()
                                        SanctuaryMood.PRAYER -> Unit
                                        SanctuaryMood.NIGHT_CURFEW -> Unit
                                        else -> Unit
                                    }
                                }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val chipItems = listOf(
                                    when {
                                        !isProOrAdmin -> "Locked"
                                        strictActive -> "Strict ON"
                                        settings.effectiveProtectionEnabled -> "Shield ON"
                                        else -> "Shield OFF"
                                    },
                                    "SIC $sicScore",
                                    if (nextAlarm != null) {
                                        String.format(Locale.US, "%02d:%02d", nextAlarm.hour, nextAlarm.minute)
                                    } else "No Alarm",
                                    when {
                                        focusRemainingMin > 0 -> "${focusRemainingMin}m"
                                        focusRemainingMs > 0 -> "<1m"
                                        else -> "${settings.cleanStreakDays}d"
                                    }
                                )
                                chipItems.forEach { label ->
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        color = PureWhite.copy(alpha = 0.06f),
                                        border = BorderStroke(0.8.dp, heroAccent.copy(alpha = 0.26f))
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = PureWhite,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            // Primary Command Core Action Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = onOpenFocusMode,
                                    shape = RoundedCornerShape(14.dp),
                                    color = heroAccent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("hero_primary_focus_cta")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Timer,
                                            contentDescription = null,
                                            tint = TacticalCyberSanctuary.ObsidianBg,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (focusRemainingMs > 0) "Active Focus" else "Start Focus",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = TacticalCyberSanctuary.ObsidianBg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    onClick = onOpenUnstoppableSoul,
                                    shape = RoundedCornerShape(14.dp),
                                    color = PureWhite.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, heroAccent.copy(alpha = 0.50f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("hero_secondary_soul_cta")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = heroAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Soul Hub",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = PureWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // SOLDIER (Islam Only) + Adaptive Bento Module Grid
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (settings.isSoldierAllowedForUser) {
                        val soldierMadhab = com.example.soldier.PrayerMadhab.fromName(settings.soldierMadhab)
                        val soldierAccent = if (settings.soldierEnabled) GuardGreenSoft else NeonBlueSoft
                        val soldierBg = if (settings.soldierEnabled) ProtectionCardBg else AlarmCardBg
                        val soldierBorder = if (settings.soldierEnabled) ProtectionCardBorder else AlarmCardBorder
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable(onClick = onOpenSoldier)
                                .testTag("module_card_soldier"),
                            shape = RoundedCornerShape(22.dp),
                            color = SurfaceCard,
                            border = BorderStroke(1.dp, soldierAccent.copy(alpha = 0.30f)),
                            shadowElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(SurfaceCard)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(soldierAccent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (settings.soldierEnabled) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                                            contentDescription = "Musalla Prayer Shield",
                                            tint = soldierAccent,
                                            modifier = Modifier.size(25.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "Musalla",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = InkPrimary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = if (settings.soldierEnabled) {
                                                "${settings.soldierCity} • ${soldierMadhab.displayName} • Prayer QR Lock"
                                            } else {
                                                "Prayer QR Lock & 1-Yr Timetable"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                StatusPill(
                                    text = if (settings.soldierEnabled) "ACTIVE" else "SETUP",
                                    color = soldierAccent
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .staggeredEntrance(index = 1, delayStepMs = 55),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModuleBentoCard(
                            title = "Smart Alarm",
                            subtitle = "Optional math, QR & 7 tones",
                            icon = Icons.Rounded.Alarm,
                            bgStart = AlarmCardBg,
                            bgEnd = SurfaceWhite,
                            borderColor = AlarmCardBorder,
                            accentColor = NeonBlueSoft,
                            badgeText = if (enabledAlarms.isNotEmpty()) "${enabledAlarms.size} On" else null,
                            badgeColor = NeonBlueSoft,
                            onClick = onOpenAlarm,
                            testTag = "module_card_alarm",
                            modifier = Modifier.weight(1f)
                        )
                        ModuleBentoCard(
                            title = "Protection",
                            subtitle = "Safe Web, App Block & Reels",
                            icon = Icons.Rounded.Shield,
                            bgStart = ProtectionCardBg,
                            bgEnd = SurfaceWhite,
                            borderColor = DeepEmerald.copy(alpha = 0.22f),
                            accentColor = DeepEmerald,
                            badgeText = when {
                                strictActive -> "Strict ON"
                                activeFiveHourLocks.isNotEmpty() -> "${activeFiveHourLocks.size} Locked"
                                activeBlockRuleCount > 0 -> "$activeBlockRuleCount Rules"
                                settings.effectiveReelsBlockEnabled -> "Reels Guard"
                                settings.effectiveBlockAllAdultWebsites -> "Safe Web"
                                else -> null
                            },
                            badgeColor = if (strictActive) GoldWarm else GuardGreenSoft,
                            onClick = onOpenProtection,
                            testTag = "module_card_protection",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Universal AI Visual Shield & Kids Safety Guard
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .staggeredEntrance(index = 2, delayStepMs = 55),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModuleBentoCard(
                            title = "AI Visual Shield",
                            subtitle = "Kids Safety, Modesty blur & Safe Browser",
                            icon = Icons.Rounded.VerifiedUser,
                            bgStart = ProtectionCardBg,
                            bgEnd = SurfaceWhite,
                            borderColor = GuardGreen.copy(alpha = 0.4f),
                            accentColor = GuardGreen,
                            badgeText = if (settings.visualShieldConfig.enabled) {
                                if (settings.visualShieldConfig.mode == com.example.engine.VisualShieldMode.KIDS_SAFETY) "Kids ON" else "Guard ON"
                            } else "Setup",
                            badgeColor = if (settings.visualShieldConfig.enabled) GuardGreenSoft else DeepEmerald,
                            onClick = onOpenVisualShield,
                            testTag = "module_card_visual_shield",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .staggeredEntrance(index = 3, delayStepMs = 55),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModuleBentoCard(
                            title = "OmniShield XDR",
                            subtitle = "Dual-ring Command Center, audit & ZTNA profiles",
                            icon = Icons.Rounded.Security,
                            bgStart = ProtectionCardBg,
                            bgEnd = SurfaceCard,
                            borderColor = GuardGreen.copy(alpha = 0.45f),
                            accentColor = DeepEmerald,
                            badgeText = "XDR OS",
                            badgeColor = NeonPurpleSoft,
                            onClick = onOpenOmniShieldXdr,
                            testTag = "module_card_omnishield_xdr",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Standalone Focus Mode Sanctuary + Auto-Silent Prayer Times
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .staggeredEntrance(index = 4, delayStepMs = 55),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModuleBentoCard(
                            title = "Focus Mode",
                            subtitle = "Desk timer, photo, music & lock",
                            icon = Icons.Rounded.Timer,
                            bgStart = EmeraldLightBg,
                            bgEnd = SurfaceWhite,
                            borderColor = DeepEmerald.copy(alpha = 0.28f),
                            accentColor = DeepEmerald,
                            badgeText = when {
                                focusRemainingMin > 0 -> "${focusRemainingMin}m"
                                focusRemainingMs > 0 -> "<1m"
                                else -> "Ready"
                            },
                            badgeColor = if (focusRemainingMs > 0) GoldWarm else DeepEmerald,
                            onClick = onOpenFocusMode,
                            testTag = "module_card_focus_mode",
                            modifier = Modifier.weight(1f)
                        )
                        if (settings.isSoldierAllowedForUser) {
                            ModuleBentoCard(
                                title = "Prayer Silence",
                                subtitle = "Auto-mute during Salat times",
                                icon = Icons.Rounded.Schedule,
                                bgStart = GoldSoftBg,
                                bgEnd = SurfaceWhite,
                                borderColor = GoldCrest.copy(alpha = 0.35f),
                                accentColor = GoldWarm,
                                badgeText = if (settings.prayerSilenceEnabled) "${settings.prayerSilenceDurationMin}m DND" else "OFF",
                                badgeColor = if (settings.prayerSilenceEnabled) DeepEmerald else InkMuted,
                                onClick = onOpenPrayerSilence,
                                testTag = "module_card_prayer_silence",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    val todayStudyMin = settings.todayStudySeconds / 60
                    val studyBadge = when {
                        settings.studyLockEnabled -> "${todayStudyMin}/${settings.studyDailyTargetMinutes}m"
                        todayStudyMin > 0 -> "${todayStudyMin}m"
                        else -> null
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .staggeredEntrance(index = 5, delayStepMs = 55),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModuleBentoCard(
                            title = "Study Lock",
                            subtitle = "Schedule & goal lock",
                            icon = Icons.Rounded.MenuBook,
                            bgStart = ProtectionCardBg,
                            bgEnd = SurfaceWhite,
                            borderColor = ProtectionCardBorder,
                            accentColor = GuardGreenSoft,
                            badgeText = studyBadge,
                            badgeColor = GuardGreenSoft,
                            onClick = onOpenStudyLock,
                            testTag = "module_card_study_lock",
                            modifier = Modifier.weight(1f)
                        )
                        ModuleBentoCard(
                            title = "App Block",
                            subtitle = "Always block & timers",
                            icon = Icons.Rounded.Lock,
                            bgStart = BlockCardBg,
                            bgEnd = SurfaceWhite,
                            borderColor = BlockCardBorder,
                            accentColor = AmberGoldSoft,
                            badgeText = "$activeBlockRuleCount Rules",
                            badgeColor = AmberGoldSoft,
                            onClick = onOpenAppBlock,
                            testTag = "module_card_app_block",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .staggeredEntrance(index = 6, delayStepMs = 55),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModuleBentoCard(
                            title = "Night Curfew",
                            subtitle = "Calls & SMS only at night",
                            icon = Icons.Rounded.Schedule,
                            bgStart = MathCardBg,
                            bgEnd = SurfaceWhite,
                            borderColor = MathCardBorder,
                            accentColor = NeonPurpleSoft,
                            badgeText = if (settings.nightCurfewEnabled) "ON" else "OFF",
                            badgeColor = if (settings.nightCurfewEnabled) NeonPurpleSoft else InkMuted,
                            onClick = onOpenNightCurfew,
                            testTag = "module_card_night_curfew",
                            modifier = Modifier.weight(1f)
                        )
                        ModuleBentoCard(
                            title = "YouTube Study",
                            subtitle = "Search channels • Silent back-out",
                            icon = Icons.Rounded.PlayArrow,
                            bgStart = BlockCardBg,
                            bgEnd = SurfaceWhite,
                            borderColor = BlockCardBorder,
                            accentColor = NeonBlueSoft,
                            badgeText = if (settings.youtubeStudyModeEnabled) "Study Only" else "OFF",
                            badgeColor = if (settings.youtubeStudyModeEnabled) GuardGreenSoft else InkMuted,
                            onClick = onOpenYouTubeStudy,
                            testTag = "module_card_youtube_study",
                            modifier = Modifier.weight(1f)
                        )
                    }



                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenApicDashboard)
                            .testTag("module_card_apic_dashboard"),
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, com.example.ui.theme.EmeraldBright.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(EmeraldLightBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "APIC Intelligence Core",
                                        tint = com.example.ui.theme.EmeraldBright,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "APIC v1.0 Intelligence Core",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = InkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "DGE • HTE • OCI — 15 Offline Self-Control Algorithms",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusPill(text = "APIC", color = com.example.ui.theme.EmeraldBright)
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenMindfulLoop)
                            .testTag("module_card_mindful_loop"),
                        shape = RoundedCornerShape(22.dp),
                        color = SurfaceCard,
                        border = BorderStroke(
                            1.dp,
                            if (settings.mindfulLoopEnabled) GoldCrest.copy(alpha = 0.7f) else BorderLight
                        ),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(DeepEmerald.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = "Mindful Loop Guard",
                                        tint = DeepEmerald,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Smart Impulse Control (SIC)",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = InkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "অপ্রয়োজনীয় ফোন ব্যবহার শনাক্তকরণ ও স্ব-নিয়ন্ত্রণ ইঞ্জিন",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            StatusPill(
                                text = if (settings.mindfulLoopEnabled) "SIC ON" else "SIC ENGINE",
                                color = if (settings.mindfulLoopEnabled) DeepEmerald else GoldWarm
                            )
                        }
                    }



                    // Dedicated Parent & Kids Control spotlight card
                    val parentalBadgeText = when {
                        settings.isParentModeActive -> "PARENT"
                        settings.isChildModeActive -> "CHILD"
                        else -> "SETUP"
                    }
                    val parentalAccent = when {
                        settings.isParentModeActive -> NeonBlueSoft
                        settings.isChildModeActive -> GuardGreenSoft
                        else -> NeonPurpleSoft
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenParentalControl)
                            .testTag("module_card_parental_control"),
                        shape = RoundedCornerShape(22.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, parentalAccent.copy(alpha = 0.28f)),
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SurfaceCard)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(parentalAccent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = "Parent & Kids Control",
                                        tint = parentalAccent,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Parent & Kids Control",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = when {
                                            settings.isParentModeActive -> "Parent Controller — Supervise & Pause Child Phone"
                                            settings.isChildModeActive -> "Child Protected Mode — Parent PIN & Rules Active"
                                            else -> "Separate Parent Controller & Child Protected Modes"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusPill(text = parentalBadgeText, color = parentalAccent)
                        }
                    }

                    // Flagship Institutional / Campus Control spotlight card
                    val campusBadgeText = when (settings.campusRole) {
                        "INSTITUTION_ADMIN" -> "ADMIN"
                        "TEACHER" -> "STAFF"
                        "STUDENT" -> "STUDENT"
                        else -> "NEW"
                    }
                    val campusAccent = when (settings.campusRole) {
                        "INSTITUTION_ADMIN" -> NeonPurpleSoft
                        "TEACHER" -> NeonBlueSoft
                        "STUDENT" -> GuardGreenSoft
                        else -> DeepEmerald
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenCampusControl)
                            .testTag("module_card_campus_control"),
                        shape = RoundedCornerShape(22.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, campusAccent.copy(alpha = 0.30f)),
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SurfaceCard)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(campusAccent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.School,
                                        contentDescription = "Campus Control",
                                        tint = campusAccent,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Campus Control",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = when (settings.campusRole) {
                                            "INSTITUTION_ADMIN" -> "${settings.campusInstName.ifBlank { "Institution" }} — Principal Console"
                                            "TEACHER" -> "${settings.campusInstName.ifBlank { "Institution" }} — Teacher Portal"
                                            "STUDENT" -> "${settings.campusInstName.ifBlank { "Campus" }} • ${settings.campusClassName.ifBlank { "Enrolled" }}"
                                            else -> "School, College, Madrasa & Coaching Management"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusPill(text = campusBadgeText, color = campusAccent)
                        }
                    }

                    // Flagship Offline SOLDIER Exam OS Spotlight Card
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenExamOs)
                            .testTag("module_card_exam_os"),
                        shape = RoundedCornerShape(22.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.35f)),
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SurfaceCard)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(DeepEmerald.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MenuBook,
                                        contentDescription = "SOLDIER Exam OS",
                                        tint = DeepEmerald,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "SOLDIER Exam OS",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "Offline Exam • AutoMap • ATLE Templates • Merit PDF",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusPill(text = "OFFLINE", color = DeepEmerald)
                        }
                    }

                    // Sentinel Shield Pro (Blueprint v2) Spotlight Card
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenSentinelShieldPro)
                            .testTag("module_card_sentinel_shield_pro"),
                        shape = RoundedCornerShape(22.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, NeonBlueSoft.copy(alpha = 0.35f)),
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SurfaceCard)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(NeonBlueSoft.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = "Sentinel Shield Pro",
                                        tint = NeonBlueSoft,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Sentinel Shield Pro",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "Zero-Day AI • Trie DNS • EXIF Scrubber • LAN Guard",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusPill(text = "AI GUARD", color = NeonBlueSoft)
                        }
                    }
                    // Hope & Motivation Center Spotlight Card
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenHopeCenter)
                            .testTag("module_card_hope_center"),
                        shape = RoundedCornerShape(22.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, GuardGreenSoft.copy(alpha = 0.35f)),
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SurfaceCard)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(GuardGreenSoft.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "Hope & Motivation Center",
                                        tint = GuardGreenSoft,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Hope & Motivation Center",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "Daily Hope • Calm Mode • Journal • Comeback • Help Now",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusPill(text = "HOPE", color = GuardGreenSoft)
                        }
                    }
                    // Unstoppable Soul — Human Development & Global Scholar Support Network
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenUnstoppableSoul)
                            .testTag("module_card_unstoppable_soul"),
                        shape = RoundedCornerShape(22.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.4f)),
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SurfaceCard)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(DeepEmerald.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = "Unstoppable Soul",
                                        tint = DeepEmerald,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Unstoppable Soul",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "Video Courses • Playlists • Live Classes • Local Scholars",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusPill(text = "SOUL", color = DeepEmerald)
                        }
                    }
                }
            }
        }
    }

    if (showNotificationsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            sheetState = sheetState,
            containerColor = SurfaceWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = NeonBlueSoft
                        )
                        Text(
                            text = "Notifications & Alerts",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary
                        )
                    }
                    StatusPill(
                        text = "${alerts.size} Updates",
                        color = NeonBlueSoft
                    )
                }

                if (alerts.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = ProtectionCardBg,
                        border = BorderStroke(1.dp, ProtectionCardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = GuardGreenSoft)
                            Column {
                                Text(
                                    text = "All Shields Quiet",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InkPrimary
                                )
                                Text(
                                    text = "No pending notices or recent guard interruptions.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        alerts.forEach { alert ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = SurfaceSoft,
                                border = BorderStroke(1.dp, BorderLight)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(alert.accent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = alert.icon,
                                            contentDescription = null,
                                            tint = alert.accent,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = alert.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = InkPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            StatusPill(text = alert.category, color = alert.accent)
                                        }
                                        Text(
                                            text = alert.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                        if (alert.onAction != null && alert.actionLabel != null) {
                                            TextButton(
                                                onClick = alert.onAction,
                                                modifier = Modifier.padding(top = 2.dp)
                                            ) {
                                                Text(alert.actionLabel, color = alert.accent)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.9.sp),
        color = InkMuted,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
    )
}

@Composable
private fun DrawerItem(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        label = { Text(label, style = MaterialTheme.typography.titleSmall, color = InkPrimary) },
        selected = false,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = label, tint = NeonBlueSoft) },
        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = Color.Transparent),
        modifier = Modifier
            .padding(horizontal = 12.dp)
            .testTag(testTag)
    )
}

@Composable
private fun MiniStatusBadge(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = SurfaceWhite,
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.26f))
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = color,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ModuleBentoCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    bgStart: Color,
    bgEnd: Color,
    borderColor: Color,
    accentColor: Color,
    badgeText: String?,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    badgeColor: Color = accentColor
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = SoldierSpring.Bounce,
        label = "cardScale"
    )

    val isDarkGlass = HikmatixThemeState.isDark
    val glassFill = if (isDarkGlass) {
        TacticalCyberSanctuary.SlateGlass.copy(alpha = 0.80f)
    } else {
        SurfaceCard
    }
    val glassBorder = Brush.linearGradient(
        colors = listOf(
            accentColor.copy(alpha = if (isDarkGlass) 0.52f else 0.30f),
            if (isDarkGlass) PureWhite.copy(alpha = 0.10f) else accentColor.copy(alpha = 0.12f),
            accentColor.copy(alpha = if (isDarkGlass) 0.22f else 0.22f)
        )
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .heightIn(min = 114.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = glassFill,
        border = BorderStroke(1.dp, glassBorder),
        shadowElevation = if (isDarkGlass) 4.dp else 1.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (isDarkGlass) {
                        Brush.verticalGradient(
                            colors = listOf(
                                TacticalCyberSanctuary.SlateElevated.copy(alpha = 0.38f),
                                Color.Transparent
                            )
                        )
                    } else {
                        Brush.verticalGradient(colors = listOf(SurfaceCard, SurfaceCard))
                    }
                )
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (isDarkGlass) 0.18f else 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.88f, size.height * 0.16f),
                            radius = size.width * 0.65f
                        )
                    )
                }
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(accentColor.copy(alpha = 0.13f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = accentColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    if (badgeText != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        StatusPill(text = badgeText, color = badgeColor)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title.trimEnd(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 18.sp
                        ),
                        color = InkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            lineHeight = 15.sp
                        ),
                        color = InkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
