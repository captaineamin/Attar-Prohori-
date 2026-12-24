package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.GuardSettingsState
import com.example.engine.FeatureLockKeys
import com.example.engine.StrictLockPolicyEngine
import com.example.protection.GuardPermissionsStatus
import com.example.ui.components.StatusPill
import com.example.ui.components.TimeLockBadgeAction
import com.example.ui.theme.AlertRedSoft
import com.example.ui.theme.AmberGoldSoft
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldLightBg
import com.example.ui.theme.GoldCrest
import com.example.ui.theme.GoldCream
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.GoldWarm
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ProtectionCardBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceSoft
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StrictModeSectionContent(
    settings: GuardSettingsState,
    permissions: GuardPermissionsStatus,
    nowMillis: Long,
    strictDaysFloat: Float,
    strictUninstallOpt: Boolean,
    strictSplitOpt: Boolean,
    strictFloatingOpt: Boolean,
    strictDnsOpt: Boolean,
    onStrictDaysChange: (Float) -> Unit,
    onStrictUninstallChange: (Boolean) -> Unit,
    onStrictSplitChange: (Boolean) -> Unit,
    onStrictFloatingChange: (Boolean) -> Unit,
    onStrictDnsChange: (Boolean) -> Unit,
    onRequestActivateStrict: () -> Unit,
    onToggleProtection: (Boolean) -> Unit,
    onToggleBlockAllAdultWebsites: (Boolean) -> Unit,
    onToggleAntiTamper: (Boolean) -> Unit,
    onToggleVisualDetection: (Boolean) -> Unit,
    onToggleBlur: (Boolean) -> Unit,
    onRequestTimeLock: (featureKey: String, title: String) -> Unit,
    onOpenPermissions: () -> Unit
) {
    val strictActive = settings.isStrictModeActive(nowMillis)
    val strictShieldLocked = settings.isFeatureTimeLocked(FeatureLockKeys.STRICT_SHIELD, nowMillis)
    val adultLocked = settings.isFeatureTimeLocked(FeatureLockKeys.ADULT_WEBSITES, nowMillis)
    val tamperLocked = settings.isStrictUninstallLocked(nowMillis) ||
        StrictLockPolicyEngine.isLocked(settings.featureLockUntil(FeatureLockKeys.ANTI_TAMPER), nowMillis)
    val visualLocked = settings.isFeatureTimeLocked(FeatureLockKeys.VISUAL_DETECTION, nowMillis)
    val coreLocked = strictActive || settings.isChildProtectionLocked

    val selectedDays = strictDaysFloat.toInt().coerceIn(1, 365)
    val dateFmt = remember { SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.US) }
    val previewUnlockLabel = remember(selectedDays, nowMillis / 60_000L) {
        dateFmt.format(Date(StrictLockPolicyEngine.computeStrictModeUnlockMillis(selectedDays, nowMillis)))
    }
    val activeUnlockLabel = remember(settings.strictModeUnlockAtMillis) {
        if (settings.strictModeUnlockAtMillis > 0L) dateFmt.format(Date(settings.strictModeUnlockAtMillis)) else ""
    }

    val missingCritical = listOf(
        !permissions.accessibilityEnabled,
        !permissions.overlayGranted,
        !permissions.deviceAdminEnabled,
        !permissions.privateDnsVerified
    ).count { it }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Hero Pure Geometric Noksha Strict Mode Banner Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("strict_mode_card"),
                shape = RoundedCornerShape(24.dp),
                color = DeepEmerald,
                border = BorderStroke(1.5.dp, GoldCrest.copy(alpha = if (strictActive) 0.90f else 0.65f)),
                shadowElevation = 4.dp
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_attar_banner_v2),
                        contentDescription = "Attar Prohori emerald and gold banner background",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xC9041B15),
                                        Color(0xDE052B20)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(15.dp),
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
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(GoldCrest.copy(alpha = 0.20f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (strictActive) Icons.Rounded.Lock else Icons.Rounded.VerifiedUser,
                                        contentDescription = "Strict Mode",
                                        tint = GoldCream,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Strict Mode",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.2.sp
                                        ),
                                        color = PureWhite
                                    )
                                    Text(
                                        text = if (strictActive) {
                                            "Discipline lock is actively enforced"
                                        } else {
                                            "Time-locked commitment • Zero permanent lock"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GoldCream.copy(alpha = 0.92f)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (strictActive) GoldCrest else PureWhite.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.75f))
                            ) {
                                Text(
                                    text = if (strictActive) "LOCKED ON" else "READY",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (strictActive) Color(0xFF032D20) else GoldCream,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        if (strictActive) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = PureWhite.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "TIME REMAINING",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = 1.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = GoldCream.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = StrictLockPolicyEngine.formatRemainingShort(settings.strictModeUnlockAtMillis, nowMillis),
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = MonoFontFamily
                                        ),
                                        color = PureWhite
                                    )
                                    if (activeUnlockLabel.isNotBlank()) {
                                        Text(
                                            text = "Unlocks on $activeUnlockLabel",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PureWhite.copy(alpha = 0.84f)
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Lock Core Shield, Adult Web Blocking, Visual Scan, Blur, and your selected system guards for 1–365 days. Unlocks automatically when your timer ends.",
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                color = PureWhite.copy(alpha = 0.90f)
                            )
                        }
                    }
                }
            }
        }

        // 2. System Guard Readiness Strip (shows live permission health & jumps to Permissions tab)
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenPermissions)
                    .testTag("strict_readiness_card"),
                shape = RoundedCornerShape(18.dp),
                color = if (missingCritical == 0) EmeraldLightBg else GoldSoftBg.copy(alpha = 0.6f),
                border = BorderStroke(
                    1.dp,
                    if (missingCritical == 0) DeepEmerald.copy(alpha = 0.30f) else GoldCrest.copy(alpha = 0.65f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                imageVector = if (missingCritical == 0) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                contentDescription = "Protection Readiness",
                                tint = if (missingCritical == 0) DeepEmerald else GoldWarm,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (missingCritical == 0) {
                                    "All 4 system shields armed"
                                } else {
                                    "$missingCritical system guard(s) need setup"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = InkPrimary
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Open Permissions",
                            tint = if (missingCritical == 0) DeepEmerald else GoldWarm
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReadinessChip("Accessibility", permissions.accessibilityEnabled)
                        ReadinessChip("Overlay", permissions.overlayGranted)
                        ReadinessChip("Admin", permissions.deviceAdminEnabled)
                        ReadinessChip("Private DNS", permissions.privateDnsVerified)
                    }
                }
            }
        }

        // 3. Active Rules Summary Grid OR Setup Commitment Card
        item {
            if (strictActive) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f)),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "ENFORCED DEVICE RULES",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            ),
                            color = DeepEmerald
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ActiveRuleTile(
                                title = "Uninstall Lock",
                                active = settings.strictBlockUninstall,
                                icon = Icons.Rounded.AdminPanelSettings,
                                modifier = Modifier.weight(1f)
                            )
                            ActiveRuleTile(
                                title = "Split-Screen",
                                active = settings.strictBlockSplitScreen,
                                icon = Icons.Rounded.Apps,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ActiveRuleTile(
                                title = "Floating / PiP",
                                active = settings.strictBlockFloatingWindow,
                                icon = Icons.Rounded.Timer,
                                modifier = Modifier.weight(1f)
                            )
                            ActiveRuleTile(
                                title = "Private DNS",
                                active = settings.strictLockPrivateDns,
                                icon = Icons.Rounded.Language,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedButton(
                            onClick = onRequestActivateStrict,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, DeepEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("extend_strict_mode_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Extend Commitment (+$selectedDays Days)",
                                color = DeepEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.2.dp, GoldCrest.copy(alpha = 0.45f)),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "COMMITMENT DURATION",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = DeepEmerald
                            )
                            StatusPill(text = "$selectedDays Days", color = DeepEmerald)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1, 3, 7, 14, 30, 90, 180, 365).forEach { days ->
                                val picked = selectedDays == days
                                FilterChip(
                                    selected = picked,
                                    onClick = { onStrictDaysChange(days.toFloat()) },
                                    label = { Text("${days}d", fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DeepEmerald,
                                        selectedLabelColor = PureWhite
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("strict_days_chip_$days")
                                )
                            }
                        }

                        Slider(
                            value = strictDaysFloat,
                            onValueChange = onStrictDaysChange,
                            valueRange = 1f..365f,
                            colors = SliderDefaults.colors(
                                thumbColor = GoldCrest,
                                activeTrackColor = DeepEmerald,
                                inactiveTrackColor = BorderLight
                            )
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldLightBg,
                            border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.18f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Auto-unlocks on $previewUnlockLabel",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = DeepEmerald
                                )
                            }
                        }

                        Text(
                            text = "CHOOSE DEVICE GUARDS TO LOCK",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            ),
                            color = InkSecondary
                        )

                        StrictRuleSwitchCard(
                            title = "Block Uninstall & Sign-Out",
                            subtitle = "Blocks force-stop, uninstall & Settings bypass",
                            icon = Icons.Rounded.AdminPanelSettings,
                            checked = strictUninstallOpt,
                            onCheckedChange = onStrictUninstallChange
                        )
                        StrictRuleSwitchCard(
                            title = "Block Split-Screen",
                            subtitle = "Prevents opening browsers in multi-window",
                            icon = Icons.Rounded.Apps,
                            checked = strictSplitOpt,
                            onCheckedChange = onStrictSplitChange
                        )
                        StrictRuleSwitchCard(
                            title = "Block Floating & PiP Windows",
                            subtitle = "Stops pop-up / mini-player shield bypass",
                            icon = Icons.Rounded.Timer,
                            checked = strictFloatingOpt,
                            onCheckedChange = onStrictFloatingChange
                        )
                        StrictRuleSwitchCard(
                            title = "Lock Private DNS",
                            subtitle = "Keeps family.adguard-dns.com enforced",
                            icon = Icons.Rounded.Language,
                            checked = strictDnsOpt,
                            onCheckedChange = onStrictDnsChange
                        )

                        Button(
                            onClick = onRequestActivateStrict,
                            colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("activate_strict_mode_button")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = GoldCream, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Activate Strict Mode ($selectedDays Days)",
                                color = PureWhite,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                        }
                    }
                }
            }
        }

        // 4. Unified Core Protection Modules
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, ProtectionCardBorder),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "CORE PROTECTION MODULES",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = DeepEmerald
                    )

                    CoreModuleRow(
                        title = "Core Shield Protection",
                        subtitle = if (strictActive || strictShieldLocked) {
                            "Locked ON until timer expires"
                        } else {
                            "Monitors typed queries, browser URLs & custom rules"
                        },
                        icon = if (settings.effectiveProtectionEnabled) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                        tint = GuardGreenSoft,
                        checked = settings.effectiveProtectionEnabled,
                        switchEnabled = (!coreLocked && !strictShieldLocked) || !settings.effectiveProtectionEnabled,
                        onCheckedChange = onToggleProtection,
                        switchTag = "protection_master_switch",
                        lockAction = {
                            TimeLockBadgeAction(
                                isLocked = strictShieldLocked,
                                unlockAtMillis = settings.featureLockUntil(FeatureLockKeys.STRICT_SHIELD),
                                nowMillis = nowMillis,
                                isStrictModeActive = strictActive,
                                accent = DeepEmerald,
                                onRequestLock = { onRequestTimeLock(FeatureLockKeys.STRICT_SHIELD, "Core Shield") },
                                testTag = "timelock_strict_shield"
                            )
                        }
                    )

                    HorizontalDivider(color = BorderLight)

                    CoreModuleRow(
                        title = "All Adult Websites",
                        subtitle = if (strictActive || settings.isChildProtectionLocked || settings.isChildShieldEnforced) {
                            "Locked ON inside Strict / Family rules"
                        } else {
                            "Blocks explicit domains, mirrors & adult searches"
                        },
                        icon = Icons.Rounded.Language,
                        tint = GuardGreenSoft,
                        checked = settings.effectiveBlockAllAdultWebsites,
                        switchEnabled = (!coreLocked && !settings.isChildShieldEnforced && !adultLocked) || !settings.effectiveBlockAllAdultWebsites,
                        onCheckedChange = onToggleBlockAllAdultWebsites,
                        switchTag = "protection_all_adult_websites_switch",
                        lockAction = {
                            TimeLockBadgeAction(
                                isLocked = adultLocked,
                                unlockAtMillis = settings.featureLockUntil(FeatureLockKeys.ADULT_WEBSITES),
                                nowMillis = nowMillis,
                                isStrictModeActive = strictActive,
                                accent = GuardGreenSoft,
                                onRequestLock = { onRequestTimeLock(FeatureLockKeys.ADULT_WEBSITES, "All Adult Websites") },
                                testTag = "timelock_adult_websites"
                            )
                        }
                    )

                    HorizontalDivider(color = BorderLight)

                    CoreModuleRow(
                        title = "Uninstall Lock",
                        subtitle = if (tamperLocked || settings.isChildProtectionLocked) {
                            "Locked ON until your commitment expires"
                        } else {
                            "Blocks force-stop, uninstall & permission removal"
                        },
                        icon = Icons.Rounded.Security,
                        tint = DeepEmerald,
                        checked = settings.effectiveAntiTamperEnabled,
                        switchEnabled = (!settings.isChildProtectionLocked && !tamperLocked) || !settings.effectiveAntiTamperEnabled,
                        onCheckedChange = onToggleAntiTamper,
                        switchTag = "anti_tamper_switch",
                        lockAction = {
                            TimeLockBadgeAction(
                                isLocked = tamperLocked,
                                unlockAtMillis = if (settings.isStrictUninstallLocked(nowMillis)) {
                                    settings.strictModeUnlockAtMillis
                                } else {
                                    settings.featureLockUntil(FeatureLockKeys.ANTI_TAMPER)
                                },
                                nowMillis = nowMillis,
                                isStrictModeActive = settings.isStrictUninstallLocked(nowMillis),
                                accent = DeepEmerald,
                                onRequestLock = { onRequestTimeLock(FeatureLockKeys.ANTI_TAMPER, "Uninstall Lock") },
                                testTag = "timelock_anti_tamper"
                            )
                        }
                    )

                    HorizontalDivider(color = BorderLight)

                    CoreModuleRow(
                        title = "Image & Video Auto Detection",
                        subtitle = "Scans frames on-device & locks offending app 5h",
                        icon = Icons.Rounded.Visibility,
                        tint = GuardGreenSoft,
                        checked = settings.effectiveVisualDetectionEnabled,
                        switchEnabled = (!coreLocked && !settings.isChildShieldEnforced && !visualLocked) || !settings.effectiveVisualDetectionEnabled,
                        onCheckedChange = onToggleVisualDetection,
                        switchTag = "visual_detection_switch",
                        lockAction = {
                            TimeLockBadgeAction(
                                isLocked = visualLocked,
                                unlockAtMillis = settings.featureLockUntil(FeatureLockKeys.VISUAL_DETECTION),
                                nowMillis = nowMillis,
                                isStrictModeActive = strictActive,
                                accent = GuardGreenSoft,
                                onRequestLock = { onRequestTimeLock(FeatureLockKeys.VISUAL_DETECTION, "Visual Detection") },
                                testTag = "timelock_visual_detection"
                            )
                        }
                    )

                    HorizontalDivider(color = BorderLight)

                    CoreModuleRow(
                        title = "Adult Content Blur",
                        subtitle = if (coreLocked || settings.isChildShieldEnforced) {
                            "Locked ON inside Strict Mode"
                        } else {
                            "Veils explicit content in social & video apps"
                        },
                        icon = Icons.Rounded.BlurOn,
                        tint = GuardGreenSoft,
                        checked = settings.effectiveAdultBlurEnabled,
                        switchEnabled = (!coreLocked && !settings.isChildShieldEnforced) || !settings.effectiveAdultBlurEnabled,
                        onCheckedChange = onToggleBlur,
                        switchTag = "adult_blur_switch",
                        lockAction = null
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadinessChip(label: String, ready: Boolean) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, if (ready) DeepEmerald.copy(alpha = 0.35f) else AlertRedSoft.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (ready) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (ready) GuardGreenSoft else AlertRedSoft,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (ready) DeepEmerald else AlertRedSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActiveRuleTile(
    title: String,
    active: Boolean,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (active) EmeraldLightBg else SurfaceSoft,
        border = BorderStroke(1.dp, if (active) DeepEmerald.copy(alpha = 0.35f) else BorderLight)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) DeepEmerald else InkSecondary,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (active) "Locked ON" else "Optional",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) DeepEmerald else InkSecondary
                )
            }
        }
    }
}

@Composable
private fun StrictRuleSwitchCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) },
        shape = RoundedCornerShape(14.dp),
        color = if (checked) EmeraldLightBg.copy(alpha = 0.65f) else SurfaceSoft,
        border = BorderStroke(1.dp, if (checked) DeepEmerald.copy(alpha = 0.35f) else BorderLight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) DeepEmerald else InkSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary
                    )
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = PureWhite,
                    checkedTrackColor = DeepEmerald
                )
            )
        }
    }
}

@Composable
private fun CoreModuleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    checked: Boolean,
    switchEnabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTag: String,
    lockAction: (@Composable () -> Unit)?
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                enabled = switchEnabled,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = PureWhite,
                    checkedTrackColor = GuardGreen
                ),
                modifier = Modifier.testTag(switchTag)
            )
        }
        if (lockAction != null) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                lockAction()
            }
        }
    }
}
