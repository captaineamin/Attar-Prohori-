package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayDisabled
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BlockedAppEntity
import com.example.data.local.CustomFilterRuleEntity
import com.example.data.local.FilterRuleType
import com.example.data.local.FiveHourLockEntity
import com.example.data.local.GuardSettingsState
import com.example.data.local.ProtectionEventEntity
import com.example.data.local.QuranAyahEntity
import com.example.data.local.QuranSeedData
import com.example.engine.AdultFilterEngine
import com.example.engine.FeatureLockKeys
import com.example.engine.StrictLockPolicyEngine
import com.example.protection.GuardLockActivity
import com.example.protection.GuardPermissionsStatus
import com.example.protection.InstalledAppInfo
import com.example.protection.PermissionHelper
import com.example.protection.PrivateDnsHelper
import com.example.ui.CloudSyncUiState
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.PermissionStatusRow
import com.example.ui.components.StatusPill
import com.example.ui.components.TimeLockBadgeAction
import com.example.ui.components.TimeLockPickerDialog
import com.example.ui.theme.AlarmCardBg
import com.example.ui.theme.AlarmCardBorder
import com.example.ui.theme.AlertRedSoft
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldSoft
import com.example.ui.theme.BlockCardBg
import com.example.ui.theme.BlockCardBorder
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldLightBg
import com.example.ui.theme.GoldCrest
import com.example.ui.theme.GoldWarm
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MathCardBg
import com.example.ui.theme.MathCardBorder
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.NeonPurpleSoft
import com.example.ui.theme.ProtectionCardBg
import com.example.ui.theme.ProtectionCardBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay
import java.util.Locale

private enum class ProtectionSection(
    val sectionTitle: String,
    val sectionSubtitle: String,
    val tag: String
) {
    CORE_SHIELD(
        sectionTitle = "Strict Mode",
        sectionSubtitle = "All shields, Uninstall Lock, Split-Screen & DNS guard",
        tag = "protection_hub_core"
    ),
    REELS_BLOCKER(
        sectionTitle = "Short-Video Guard",
        sectionSubtitle = "Independent controls for IG, FB, YT Shorts & TikTok",
        tag = "protection_hub_reels"
    ),
    APP_BLOCK(
        sectionTitle = "App Block",
        sectionSubtitle = "Block distracting apps & set focus timers",
        tag = "protection_hub_app_block"
    ),
    CUSTOM_FILTERS(
        sectionTitle = "Websites & Keywords",
        sectionSubtitle = "Blocklist or Allowlist mode & custom keyword rules",
        tag = "protection_hub_filters"
    ),
    PERMISSIONS_DNS(
        sectionTitle = "Permissions & Private DNS",
        sectionSubtitle = "Private DNS (AdGuard Family), Notification Batcher & Guards",
        tag = "protection_hub_permissions"
    ),
    VAULT_LOGS(
        sectionTitle = "Protection Logs & Quotes",
        sectionSubtitle = "Active 5-hour locks, blocked events & reflections",
        tag = "protection_hub_logs"
    )
}

@Composable
fun ProtectionScreen(
    settings: GuardSettingsState,
    ayahs: List<QuranAyahEntity>,
    activeFiveHourLocks: List<FiveHourLockEntity>,
    recentEvents: List<ProtectionEventEntity>,
    customFilterRules: List<CustomFilterRuleEntity>,
    permissions: GuardPermissionsStatus,
    syncState: CloudSyncUiState = CloudSyncUiState.Loading,
    installedApps: List<InstalledAppInfo> = emptyList(),
    blockedRules: List<BlockedAppEntity> = emptyList(),
    initialSection: String? = null,
    onToggleProtection: (Boolean) -> Unit,
    onToggleBlockAllAdultWebsites: (Boolean) -> Unit = {},
    onToggleVisualDetection: (Boolean) -> Unit,
    onToggleBlur: (Boolean) -> Unit,
    onToggleAntiTamper: (Boolean) -> Unit,
    onToggleReelsBlock: (Boolean) -> Unit = {},
    onToggleReelsPlatform: (String, Boolean) -> Unit = { _, _ -> },
    onToggleCustomFiveHourLock: (Boolean) -> Unit,
    onActivateStrictMode: (Int, Boolean, Boolean, Boolean, Boolean) -> Unit = { _, _, _, _, _ -> },
    onLockFeatureDuration: (String, Int) -> Unit = { _, _ -> },
    onSetWebsiteFilterMode: (AdultFilterEngine.WebsiteFilterMode) -> Unit = {},
    onSetAllowedWebsite: (String, Boolean) -> Unit = { _, _ -> },
    onToggleWebCategory: (String, Boolean) -> Unit = { _, _ -> },
    onAddCustomFilterRule: (String, FilterRuleType) -> Unit,
    onToggleCustomFilterRule: (Int, Boolean) -> Unit,
    onDeleteCustomFilterRule: (Int) -> Unit,
    onToggleAlwaysBlock: (String, String, Boolean) -> Unit = { _, _, _ -> },
    onSetTempBlock: (String, String, Int) -> Unit = { _, _, _ -> },
    onStartFocusSession: (Int, String, List<Pair<String, String>>) -> Unit = { _, _, _ -> },
    onStopFocusSession: () -> Unit = {},
    onRefreshPermissions: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val ayahList = ayahs.ifEmpty { QuranSeedData.ayahs }
    var ayahIndex by remember { mutableIntStateOf(0) }
    val currentAyah = ayahList[ayahIndex % ayahList.size]

    var currentSection by remember(initialSection) {
        mutableStateOf(
            when (initialSection) {
                "app_block" -> ProtectionSection.APP_BLOCK
                "reels" -> ProtectionSection.REELS_BLOCKER
                "core" -> ProtectionSection.CORE_SHIELD
                "filters" -> ProtectionSection.CUSTOM_FILTERS
                "permissions" -> ProtectionSection.PERMISSIONS_DNS
                "logs" -> ProtectionSection.VAULT_LOGS
                else -> null
            }
        )
    }
    BackHandler(enabled = currentSection != null && initialSection == null) {
        currentSection = null
    }

    var showStrictConfirmDialog by remember { mutableStateOf(false) }
    var timeLockTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var strictDaysFloat by remember { mutableFloatStateOf(7f) }
    var strictUninstallOpt by remember { mutableStateOf(true) }
    var strictSplitOpt by remember { mutableStateOf(true) }
    var strictFloatingOpt by remember { mutableStateOf(true) }
    var strictDnsOpt by remember { mutableStateOf(true) }
    var privateDnsCopied by remember { mutableStateOf(false) }

    var filterTypeTab by remember { mutableStateOf(FilterRuleType.DOMAIN) }
    var customPatternInput by remember { mutableStateOf("") }
    var allowedSiteInput by remember { mutableStateOf("") }
    var testQueryInput by remember { mutableStateOf("") }
    var testFeedback by remember { mutableStateOf<String?>(null) }

    val deviceAdminLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshPermissions()
    }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(
        activeFiveHourLocks.isNotEmpty(),
        settings.strictModeUnlockAtMillis,
        settings.featureLockUntilMillis
    ) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val activeCustomDomains = remember(customFilterRules, settings.globalBlockedDomains, settings.childBlockedDomains, settings.isChildModeActive) {
        val local = customFilterRules.filter { it.isEnabled && it.ruleType == FilterRuleType.DOMAIN.name }.map { it.pattern }
        val parental = if (settings.isChildModeActive) settings.childBlockedDomains else emptySet()
        (local + settings.globalBlockedDomains + parental).distinct()
    }
    val activeCustomKeywords = remember(customFilterRules, settings.globalBlockedKeywords) {
        val local = customFilterRules.filter { it.isEnabled && it.ruleType == FilterRuleType.KEYWORD.name }.map { it.pattern }
        (local + settings.globalBlockedKeywords).distinct()
    }

    val enabledRuleCount = customFilterRules.count { it.isEnabled }
    val activeAppBlockCount = blockedRules.count {
        it.isAlwaysBlocked || it.tempBlockUntilMillis > nowMillis || it.dailyLimitMinutes > 0 ||
            (settings.focusSessionEndMillis > nowMillis && it.focusBlockActive)
    }
    val focusSessionActive = settings.focusSessionEndMillis > nowMillis
    val grantedPermissionsCount = listOf(
        permissions.accessibilityEnabled,
        permissions.deviceAdminEnabled,
        permissions.overlayGranted,
        permissions.privateDnsVerified
    ).count { it }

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
            val section = currentSection
            ModuleTopBar(
                title = section?.sectionTitle ?: "Protection Hub",
                subtitle = section?.sectionSubtitle ?: "Safe Web, App Block, Short-Video Guard & Strict Lock",
                accentColor = when (section) {
                    ProtectionSection.REELS_BLOCKER -> AlertRedSoft
                    ProtectionSection.APP_BLOCK -> AmberGoldSoft
                    else -> GuardGreenSoft
                },
                onBack = {
                    if (section != null && initialSection == null) {
                        currentSection = null
                    } else {
                        onBack()
                    }
                }
            )

            AnimatedContent(
                targetState = section,
                label = "protectionSectionNav",
                modifier = Modifier.weight(1f)
            ) { activeSection ->
                when (activeSection) {
                    null -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Summary Hero Banner
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(22.dp),
                                    color = ProtectionCardBg,
                                    border = BorderStroke(1.dp, ProtectionCardBorder),
                                    shadowElevation = 2.dp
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
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Icon(
                                                    imageVector = if (settings.effectiveProtectionEnabled) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                                                    contentDescription = null,
                                                    tint = GuardGreenSoft,
                                                    modifier = Modifier.size(30.dp)
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column {
                                                    Text(
                                                        text = "Prohori Shield Engine",
                                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                        color = InkPrimary
                                                    )
                                                    Text(
                                                        text = if (settings.isStrictModeActive(nowMillis)) {
                                                            "Strict Mode Locked • ${StrictLockPolicyEngine.formatRemainingShort(settings.strictModeUnlockAtMillis, nowMillis)} left"
                                                        } else if (settings.effectiveProtectionEnabled) {
                                                            "Active across browsers, typed search & short-video feeds"
                                                        } else {
                                                            "Shield paused — open Strict Mode to enable"
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = GuardGreenSoft
                                                    )
                                                }
                                            }
                                            StatusPill(
                                                text = if (settings.isStrictModeActive(nowMillis)) {
                                                    "STRICT"
                                                } else if (settings.effectiveProtectionEnabled) {
                                                    "ARMED"
                                                } else {
                                                    "PAUSED"
                                                },
                                                color = if (settings.effectiveProtectionEnabled) GuardGreenSoft else AlertRedSoft
                                            )
                                        }

                                        CloudSyncBadgeRow(syncState = syncState, ruleCount = enabledRuleCount)
                                    }
                                }
                            }

                            // Prominent Quick Shield: All Adult Websites Blocker
                            item {
                                val hubStrictActive = settings.isStrictModeActive(nowMillis)
                                val hubAdultLocked = settings.isFeatureTimeLocked(FeatureLockKeys.ADULT_WEBSITES, nowMillis)
                                val hubWebLockActive = settings.isChildProtectionLocked ||
                                    settings.isChildShieldEnforced ||
                                    hubStrictActive ||
                                    hubAdultLocked
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (settings.effectiveBlockAllAdultWebsites) ProtectionCardBg else SurfaceCard,
                                    border = BorderStroke(
                                        1.2.dp,
                                        if (settings.effectiveBlockAllAdultWebsites) GuardGreenSoft.copy(alpha = 0.55f) else BorderLight
                                    ),
                                    shadowElevation = 2.dp
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(GuardGreenSoft.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Language,
                                                    contentDescription = "All Adult Websites",
                                                    tint = GuardGreenSoft
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "All Adult Websites",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = InkPrimary
                                                )
                                                Text(
                                                    text = if (hubStrictActive) {
                                                        "Locked ON by Strict Mode (${StrictLockPolicyEngine.formatRemainingShort(settings.strictModeUnlockAtMillis, nowMillis)} left)"
                                                    } else if (settings.isChildProtectionLocked || settings.isChildShieldEnforced) {
                                                        "Locked ON by Parental Control (AdGuard Family + On-device filter)"
                                                    } else if (hubAdultLocked) {
                                                        "Locked ON (${StrictLockPolicyEngine.formatRemainingShort(settings.featureLockUntil(FeatureLockKeys.ADULT_WEBSITES), nowMillis)} left)"
                                                    } else if (settings.effectiveBlockAllAdultWebsites) {
                                                        "Blocking all adult sites, mirrors & explicit domains across browsers"
                                                    } else {
                                                        "Tap to block all adult websites across browsers & DNS"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = InkSecondary
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Switch(
                                            checked = settings.effectiveBlockAllAdultWebsites,
                                            enabled = !hubWebLockActive || !settings.effectiveBlockAllAdultWebsites,
                                            onCheckedChange = onToggleBlockAllAdultWebsites,
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = PureWhite,
                                                checkedTrackColor = GuardGreen
                                            ),
                                            modifier = Modifier.testTag("protection_hub_all_adult_websites_switch")
                                        )
                                    }
                                }
                            }

                            item {
                                ProtectionHubTile(
                                    title = ProtectionSection.CORE_SHIELD.sectionTitle,
                                    description = if (settings.isStrictModeActive(nowMillis)) {
                                        "Strict Mode Locked ON • ${StrictLockPolicyEngine.formatRemainingShort(settings.strictModeUnlockAtMillis, nowMillis)}"
                                    } else {
                                        "Core Shield ${onOffText(settings.effectiveProtectionEnabled)} • Visual Shield ${onOffText(settings.effectiveVisualDetectionEnabled)}"
                                    },
                                    badge = if (settings.isStrictModeActive(nowMillis)) "Strict ON" else if (settings.effectiveProtectionEnabled) "Active" else "Off",
                                    badgeColor = if (settings.effectiveProtectionEnabled) DeepEmerald else InkSecondary,
                                    accent = DeepEmerald,
                                    containerColor = SurfaceCard,
                                    borderColor = DeepEmerald.copy(alpha = 0.25f),
                                    icon = Icons.Rounded.VerifiedUser,
                                    testTag = ProtectionSection.CORE_SHIELD.tag,
                                    onClick = { currentSection = ProtectionSection.CORE_SHIELD }
                                )
                            }

                            item {
                                ProtectionHubTile(
                                    title = ProtectionSection.APP_BLOCK.sectionTitle,
                                    description = "Always guard distracting apps or set temporary cooldown timers",
                                    badge = when {
                                        activeAppBlockCount > 0 -> "$activeAppBlockCount Rules"
                                        else -> "Setup"
                                    },
                                    badgeColor = if (activeAppBlockCount > 0) GoldWarm else InkSecondary,
                                    accent = GoldWarm,
                                    containerColor = SurfaceCard,
                                    borderColor = GoldCrest.copy(alpha = 0.45f),
                                    icon = Icons.Rounded.Lock,
                                    testTag = ProtectionSection.APP_BLOCK.tag,
                                    onClick = { currentSection = ProtectionSection.APP_BLOCK }
                                )
                            }

                            item {
                                ProtectionHubTile(
                                    title = ProtectionSection.REELS_BLOCKER.sectionTitle,
                                    description = "Independent controls for Instagram Reels, FB Reels, YT Shorts & TikTok.",
                                    badge = if (settings.effectiveReelsBlockEnabled) "Guarding" else "Off",
                                    badgeColor = if (settings.effectiveReelsBlockEnabled) DeepEmerald else InkSecondary,
                                    accent = GoldWarm,
                                    containerColor = SurfaceCard,
                                    borderColor = GoldCrest.copy(alpha = 0.40f),
                                    icon = Icons.Rounded.PlayDisabled,
                                    testTag = ProtectionSection.REELS_BLOCKER.tag,
                                    onClick = { currentSection = ProtectionSection.REELS_BLOCKER }
                                )
                            }

                            item {
                                val modeTag = if (settings.resolvedWebsiteFilterMode == AdultFilterEngine.WebsiteFilterMode.ALLOWLIST) {
                                    "Allowlist (${settings.allowedWebsites.size})"
                                } else {
                                    "$enabledRuleCount Rules"
                                }
                                ProtectionHubTile(
                                    title = ProtectionSection.CUSTOM_FILTERS.sectionTitle,
                                    description = "$enabledRuleCount blocklist rules • Website Allowlist mode & keyword tester",
                                    badge = modeTag,
                                    badgeColor = NeonBlueSoft,
                                    accent = NeonBlueSoft,
                                    containerColor = AlarmCardBg.copy(alpha = 0.65f),
                                    borderColor = AlarmCardBorder,
                                    icon = Icons.Rounded.Language,
                                    testTag = ProtectionSection.CUSTOM_FILTERS.tag,
                                    onClick = { currentSection = ProtectionSection.CUSTOM_FILTERS }
                                )
                            }

                            item {
                                ProtectionHubTile(
                                    title = ProtectionSection.PERMISSIONS_DNS.sectionTitle,
                                    description = "Accessibility Guard, Device Admin, Private DNS & Smart Notification Batching",
                                    badge = "$grantedPermissionsCount / 4",
                                    badgeColor = if (grantedPermissionsCount >= 3) GuardGreenSoft else AmberGoldSoft,
                                    accent = AmberGoldSoft,
                                    containerColor = SurfaceCard,
                                    borderColor = BorderLight,
                                    icon = Icons.Rounded.Security,
                                    testTag = ProtectionSection.PERMISSIONS_DNS.tag,
                                    onClick = { currentSection = ProtectionSection.PERMISSIONS_DNS }
                                )
                            }

                            item {
                                ProtectionHubTile(
                                    title = ProtectionSection.VAULT_LOGS.sectionTitle,
                                    description = "${activeFiveHourLocks.size} active 5h locks • ${recentEvents.size} recent blocks",
                                    badge = if (activeFiveHourLocks.isNotEmpty()) "${activeFiveHourLocks.size} Locked" else "Logs",
                                    badgeColor = NeonPurpleSoft,
                                    accent = NeonPurpleSoft,
                                    containerColor = MathCardBg.copy(alpha = 0.65f),
                                    borderColor = MathCardBorder,
                                    icon = Icons.Rounded.AutoStories,
                                    testTag = ProtectionSection.VAULT_LOGS.tag,
                                    onClick = { currentSection = ProtectionSection.VAULT_LOGS }
                                )
                            }
                        }
                    }

                    ProtectionSection.CORE_SHIELD -> {
                        StrictModeSectionContent(
                            settings = settings,
                            permissions = permissions,
                            nowMillis = nowMillis,
                            strictDaysFloat = strictDaysFloat,
                            strictUninstallOpt = strictUninstallOpt,
                            strictSplitOpt = strictSplitOpt,
                            strictFloatingOpt = strictFloatingOpt,
                            strictDnsOpt = strictDnsOpt,
                            onStrictDaysChange = { strictDaysFloat = it },
                            onStrictUninstallChange = { strictUninstallOpt = it },
                            onStrictSplitChange = { strictSplitOpt = it },
                            onStrictFloatingChange = { strictFloatingOpt = it },
                            onStrictDnsChange = { strictDnsOpt = it },
                            onRequestActivateStrict = { showStrictConfirmDialog = true },
                            onToggleProtection = onToggleProtection,
                            onToggleBlockAllAdultWebsites = onToggleBlockAllAdultWebsites,
                            onToggleAntiTamper = onToggleAntiTamper,
                            onToggleVisualDetection = onToggleVisualDetection,
                            onToggleBlur = onToggleBlur,
                            onRequestTimeLock = { key, title -> timeLockTarget = key to title },
                            onOpenPermissions = { currentSection = ProtectionSection.PERMISSIONS_DNS }
                        )
                    }

                    ProtectionSection.REELS_BLOCKER -> {
                        val strictActive = settings.isStrictModeActive(nowMillis)
                        val childForced = settings.isChildModeActive && (settings.childProtectionLocked || settings.childForcedReelsBlock)
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(22.dp),
                                    color = SurfaceCard,
                                    border = BorderStroke(1.2.dp, GoldCrest.copy(alpha = 0.45f)),
                                    shadowElevation = 1.dp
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
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayDisabled,
                                                    contentDescription = "Short-Video Guard",
                                                    tint = GoldWarm,
                                                    modifier = Modifier.size(30.dp)
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column {
                                                    Text(
                                                        text = "Short-Video Guard",
                                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                        color = InkPrimary
                                                    )
                                                    Text(
                                                        text = "Toggle each short-video platform independently and Time-Lock against early disable.",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = InkSecondary
                                                    )
                                                }
                                            }
                                            Switch(
                                                checked = settings.effectiveReelsBlockEnabled,
                                                enabled = !childForced && (!strictActive || !settings.effectiveReelsBlockEnabled),
                                                onCheckedChange = onToggleReelsBlock,
                                                modifier = Modifier.testTag("reels_blocker_switch")
                                            )
                                        }

                                        if (!permissions.accessibilityEnabled) {
                                            OutlinedButton(
                                                onClick = { PermissionHelper.openAccessibilitySettings(context) },
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, AmberGold),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                            ) {
                                                Text("Enable Accessibility Service to Detect Reels", color = AmberGoldSoft, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    color = SurfaceCard,
                                    border = BorderStroke(1.dp, BorderLight)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "PER-PLATFORM SHORT VIDEO BLOCKERS",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = InkSecondary
                                        )

                                        val platforms = listOf(
                                            Triple(
                                                FeatureLockKeys.REELS_INSTAGRAM,
                                                "Instagram Reels" to "Blocks Reels player & /reels/ tabs while keeping DMs open.",
                                                settings.effectiveReelsBlockInstagram
                                            ),
                                            Triple(
                                                FeatureLockKeys.REELS_FACEBOOK,
                                                "Facebook Reels & Lite" to "Stops Reels feeds while Messenger calls & chat stay open.",
                                                settings.effectiveReelsBlockFacebook
                                            ),
                                            Triple(
                                                FeatureLockKeys.REELS_YOUTUBE_SHORTS,
                                                "YouTube Shorts" to "Redirects Shorts straight to YouTube Home while lectures stay open.",
                                                settings.effectiveReelsBlockYoutubeShorts
                                            ),
                                            Triple(
                                                FeatureLockKeys.REELS_TIKTOK,
                                                "TikTok Feeds" to "Shields For You & Following infinite short-video loops.",
                                                settings.effectiveReelsBlockTikTok
                                            )
                                        )

                                        platforms.forEach { (key, info, checked) ->
                                            val locked = settings.isFeatureTimeLocked(key, nowMillis) || childForced
                                            ReelsPlatformToggleCard(
                                                name = info.first,
                                                detail = info.second,
                                                checked = checked,
                                                switchEnabled = !locked || !checked,
                                                isLocked = locked,
                                                unlockAtMillis = settings.featureLockUntil(key),
                                                nowMillis = nowMillis,
                                                isStrictModeActive = strictActive,
                                                onToggle = { on -> onToggleReelsPlatform(key, on) },
                                                onRequestTimeLock = { timeLockTarget = key to info.first },
                                                switchTag = "reels_switch_${key}",
                                                lockTag = "reels_lock_${key}"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ProtectionSection.APP_BLOCK -> {
                        AppBlockSectionContent(
                            settings = settings,
                            installedApps = installedApps,
                            blockedRules = blockedRules,
                            permissions = permissions,
                            onToggleAlwaysBlock = onToggleAlwaysBlock,
                            onSetTempBlock = onSetTempBlock,
                            onStartFocusSession = onStartFocusSession,
                            onStopFocusSession = onStopFocusSession,
                            onToggleBlockAllAdultWebsites = onToggleBlockAllAdultWebsites,
                            showAdultWebsitesToggle = false
                        )
                    }

                    ProtectionSection.CUSTOM_FILTERS -> {
                        val isAllowlistMode = settings.resolvedWebsiteFilterMode == AdultFilterEngine.WebsiteFilterMode.ALLOWLIST
                        val customFiltersLocked = settings.isFeatureTimeLocked(FeatureLockKeys.CUSTOM_FILTERS, nowMillis)
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item {
                                CloudSyncStatusCard(syncState = syncState, ruleCount = customFilterRules.size)
                            }

                            // Website Filter Mode Card: Blocklist vs Allowlist
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(22.dp),
                                    color = SurfaceCard,
                                    border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.35f)),
                                    shadowElevation = 2.dp
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "BROWSER WEBSITE POLICY",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = DeepEmerald
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilterChip(
                                                selected = !isAllowlistMode,
                                                onClick = { onSetWebsiteFilterMode(AdultFilterEngine.WebsiteFilterMode.BLOCKLIST) },
                                                label = { Text("Block These") },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = GuardGreen,
                                                    selectedLabelColor = PureWhite
                                                ),
                                                modifier = Modifier.testTag("website_mode_blocklist")
                                            )
                                            FilterChip(
                                                selected = isAllowlistMode,
                                                onClick = { onSetWebsiteFilterMode(AdultFilterEngine.WebsiteFilterMode.ALLOWLIST) },
                                                label = { Text("Only Allow These") },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = DeepEmerald,
                                                    selectedLabelColor = PureWhite
                                                ),
                                                modifier = Modifier.testTag("website_mode_allowlist")
                                            )
                                        }
                                        Text(
                                            text = if (isAllowlistMode) {
                                                "Strict Allowlist Mode: Browsers will ONLY open domains listed below. Every other website is blocked."
                                            } else {
                                                "Blocklist Mode: All websites stay open except adult content and your custom blocked rules."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )

                                        if (isAllowlistMode) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                OutlinedTextField(
                                                    value = allowedSiteInput,
                                                    onValueChange = { allowedSiteInput = it },
                                                    label = { Text("e.g. wikipedia.org, khanacademy.org") },
                                                    singleLine = true,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("allowlist_domain_input")
                                                )
                                                Button(
                                                    onClick = {
                                                        if (allowedSiteInput.isNotBlank()) {
                                                            onSetAllowedWebsite(allowedSiteInput, true)
                                                            allowedSiteInput = ""
                                                        }
                                                    },
                                                    enabled = !customFiltersLocked,
                                                    colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .height(54.dp)
                                                        .testTag("add_allowlist_domain_button")
                                                ) {
                                                    Icon(Icons.Rounded.Add, contentDescription = "Allow Website", tint = PureWhite)
                                                }
                                            }

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                listOf("wikipedia.org", "khanacademy.org", "coursera.org", "scholar.google.com").forEach { site ->
                                                    FilterChip(
                                                        selected = site in settings.allowedWebsites,
                                                        onClick = { onSetAllowedWebsite(site, true) },
                                                        label = { Text("+ $site") }
                                                    )
                                                }
                                            }

                                            val sortedAllowed = remember(settings.allowedWebsites) { settings.allowedWebsites.sorted() }
                                            if (sortedAllowed.isEmpty()) {
                                                Text(
                                                    text = "No allowed domains yet. Add study domains above before browsing.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = AlertRedSoft
                                                )
                                            } else {
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    sortedAllowed.forEach { dom ->
                                                        Surface(
                                                            shape = RoundedCornerShape(12.dp),
                                                            color = EmeraldLightBg,
                                                            border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f))
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text(dom, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                                                IconButton(
                                                                    onClick = { onSetAllowedWebsite(dom, false) },
                                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                                ) {
                                                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove $dom", tint = AlertRedSoft)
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

                            item {
                                WebsiteCategoriesCard(
                                    blockedCategories = settings.blockedWebCategories,
                                    enabled = !customFiltersLocked,
                                    onToggleCategory = onToggleWebCategory
                                )
                            }

                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(22.dp),
                                    color = SurfaceCard,
                                    border = BorderStroke(1.dp, ProtectionCardBorder),
                                    shadowElevation = 2.dp
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "CUSTOM WEBSITE & TEXT FILTER",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GuardGreenSoft
                                        )
                                        Text(
                                            text = "Add any website domain or keyword/phrase. Every rule syncs safely to your cloud account.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkSecondary
                                        )

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilterChip(
                                                selected = filterTypeTab == FilterRuleType.DOMAIN,
                                                onClick = { filterTypeTab = FilterRuleType.DOMAIN },
                                                leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                label = { Text("Websites / Domains") },
                                                modifier = Modifier.testTag("tab_custom_domain")
                                            )
                                            FilterChip(
                                                selected = filterTypeTab == FilterRuleType.KEYWORD,
                                                onClick = { filterTypeTab = FilterRuleType.KEYWORD },
                                                leadingIcon = { Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                label = { Text("Text / Keywords") },
                                                modifier = Modifier.testTag("tab_custom_keyword")
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = customPatternInput,
                                                onValueChange = { customPatternInput = it },
                                                label = {
                                                    Text(
                                                        if (filterTypeTab == FilterRuleType.DOMAIN) {
                                                            "e.g. facebook.com, youtube.com"
                                                        } else {
                                                            "e.g. gambling, shorts, badword"
                                                        }
                                                    )
                                                },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("custom_filter_input")
                                            )
                                            Button(
                                                onClick = {
                                                    if (customPatternInput.isNotBlank()) {
                                                        onAddCustomFilterRule(customPatternInput, filterTypeTab)
                                                        customPatternInput = ""
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = GuardGreen),
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .height(54.dp)
                                                    .testTag("add_custom_filter_button")
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = "Add Rule", tint = PureWhite)
                                            }
                                        }

                                        val presets = if (filterTypeTab == FilterRuleType.DOMAIN) {
                                            listOf("facebook.com", "youtube.com", "instagram.com", "tiktok.com", "reddit.com")
                                        } else {
                                            listOf("reels", "shorts", "gambling", "betting", "casino")
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            presets.forEach { preset ->
                                                FilterChip(
                                                    selected = customFilterRules.any { it.pattern == preset },
                                                    onClick = { onAddCustomFilterRule(preset, filterTypeTab) },
                                                    label = { Text("+ $preset") }
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = SurfaceSoft,
                                            border = BorderStroke(1.dp, BorderLight)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Apply 5-hour lock to custom rules too",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = InkPrimary,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Switch(
                                                    checked = settings.customFilterFiveHourLock,
                                                    enabled = !customFiltersLocked || !settings.customFilterFiveHourLock,
                                                    onCheckedChange = onToggleCustomFiveHourLock
                                                )
                                            }
                                        }

                                        val displayedRules = customFilterRules.filter { it.ruleType == filterTypeTab.name }
                                        if (displayedRules.isEmpty()) {
                                            Text(
                                                text = if (filterTypeTab == FilterRuleType.DOMAIN) {
                                                    "No custom websites blocked yet."
                                                } else {
                                                    "No custom text/keywords blocked yet."
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = InkSecondary
                                            )
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                displayedRules.forEach { rule ->
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = SurfaceSoft,
                                                        border = BorderStroke(1.dp, BorderLight)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                modifier = Modifier.weight(1f)
                                                            ) {
                                                                Icon(
                                                                    imageVector = if (rule.ruleType == FilterRuleType.DOMAIN.name) Icons.Rounded.Language else Icons.Rounded.TextFields,
                                                                    contentDescription = null,
                                                                    tint = GuardGreenSoft,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                                Spacer(modifier = Modifier.width(8.dp))
                                                                Text(
                                                                    text = rule.pattern,
                                                                    style = MaterialTheme.typography.titleMedium,
                                                                    color = InkPrimary
                                                                )
                                                            }
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                Switch(
                                                                    checked = rule.isEnabled,
                                                                    enabled = !customFiltersLocked || !rule.isEnabled,
                                                                    onCheckedChange = { onToggleCustomFilterRule(rule.id, it) }
                                                                )
                                                                IconButton(
                                                                    onClick = { onDeleteCustomFilterRule(rule.id) },
                                                                    enabled = !customFiltersLocked,
                                                                    modifier = Modifier
                                                                        .minimumInteractiveComponentSize()
                                                                        .testTag("delete_custom_rule_${rule.id}")
                                                                ) {
                                                                    Icon(
                                                                        Icons.Rounded.DeleteOutline,
                                                                        contentDescription = "Delete Rule",
                                                                        tint = if (customFiltersLocked) InkSecondary.copy(alpha = 0.4f) else AlertRedSoft
                                                                    )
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

                            // Live Filter Test Card
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = SurfaceCard,
                                    border = BorderStroke(1.dp, BorderLight)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "TEST FILTER & LOCK PREVIEW",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GuardGreenSoft
                                        )
                                        OutlinedTextField(
                                            value = testQueryInput,
                                            onValueChange = {
                                                testQueryInput = it
                                                testFeedback = null
                                            },
                                            label = { Text("Enter URL, domain, or keyword to test") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("filter_test_input")
                                        )
                                        Button(
                                            onClick = {
                                                if (isAllowlistMode) {
                                                    val allowRes = AdultFilterEngine.evaluateWebsiteAllowlist(
                                                        urlOrHostText = testQueryInput,
                                                        allowedDomains = settings.allowedWebsites
                                                    )
                                                    if (allowRes.isBlocked) {
                                                        testFeedback = "Blocked by Allowlist (${allowRes.matchedTerm.removePrefix("allowlist:")})"
                                                        return@Button
                                                    }
                                                }
                                                val res = AdultFilterEngine.evaluate(
                                                    rawText = testQueryInput,
                                                    customDomains = activeCustomDomains,
                                                    customKeywords = activeCustomKeywords,
                                                    includeBuiltinAdult = settings.effectiveBlockAllAdultWebsites
                                                )
                                                if (res.isBlocked) {
                                                    val mode = when {
                                                        res.category == AdultFilterEngine.MatchCategory.ADULT -> GuardLockActivity.MODE_EXPLICIT_SHIELD
                                                        settings.customFilterFiveHourLock -> GuardLockActivity.MODE_FIVE_HOUR
                                                        else -> GuardLockActivity.MODE_CUSTOM_FILTER
                                                    }
                                                    testFeedback = "Blocked (${res.category.name}: '${res.matchedTerm}') -> Opening Shield Preview."
                                                    val previewIntent = Intent(context, GuardLockActivity::class.java).apply {
                                                        putExtra(GuardLockActivity.EXTRA_LOCK_MODE, mode)
                                                        putExtra(GuardLockActivity.EXTRA_APP_NAME, "Browser (Preview)")
                                                        putExtra(
                                                            GuardLockActivity.EXTRA_UNLOCK_AT_MILLIS,
                                                            if (mode == GuardLockActivity.MODE_EXPLICIT_SHIELD || mode == GuardLockActivity.MODE_FIVE_HOUR) {
                                                                System.currentTimeMillis() + 5L * 3600_000L
                                                            } else {
                                                                0L
                                                            }
                                                        )
                                                        putExtra(GuardLockActivity.EXTRA_AYAH_ID, currentAyah.id)
                                                        putExtra(GuardLockActivity.EXTRA_REASON, "Matched: ${res.matchedTerm}")
                                                        putExtra(GuardLockActivity.EXTRA_IS_PREVIEW, true)
                                                    }
                                                    context.startActivity(previewIntent)
                                                } else {
                                                    testFeedback = "Clean input — allowed safely."
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = GuardGreen),
                                            modifier = Modifier.testTag("run_filter_test_button")
                                        ) {
                                            Text("Test Filter", color = PureWhite, fontWeight = FontWeight.Bold)
                                        }
                                        testFeedback?.let { feedback ->
                                            Text(feedback, style = MaterialTheme.typography.bodyMedium, color = GuardGreenSoft)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ProtectionSection.PERMISSIONS_DNS -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PermissionStatusRow(
                                        title = "Accessibility Guard Service",
                                        description = "Reads browser URLs, enforces Short-Video Guard, 5h locks & Uninstall Lock.",
                                        isGranted = permissions.accessibilityEnabled,
                                        buttonLabel = "Enable",
                                        onGrantClick = { PermissionHelper.openAccessibilitySettings(context) },
                                        testTag = "grant_accessibility_button"
                                    )
                                    if (!permissions.accessibilityEnabled) {
                                        OutlinedButton(
                                            onClick = { PermissionHelper.openAppInfoSettings(context) },
                                            border = BorderStroke(1.dp, BorderLight),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Android 13+? Open App Info -> Allow Restricted Settings",
                                                color = NeonBlueSoft
                                            )
                                        }
                                    }
                                }
                            }
                            item {
                                PermissionStatusRow(
                                    title = "Device Admin Uninstall Lock",
                                    description = "Prevents casual app removal while Guard Shield is active.",
                                    isGranted = permissions.deviceAdminEnabled,
                                    buttonLabel = "Activate",
                                    onGrantClick = {
                                        try {
                                            deviceAdminLauncher.launch(PermissionHelper.createDeviceAdminIntent(context))
                                        } catch (_: Exception) {
                                            PermissionHelper.requestDeviceAdmin(context)
                                        }
                                    },
                                    testTag = "grant_device_admin_button"
                                )
                            }
                            item {
                                PermissionStatusRow(
                                    title = "Display Over Other Apps",
                                    description = "Shows Uninstall Lock shields, 20s calm reflection & 5-hour countdown directly on screen.",
                                    isGranted = permissions.overlayGranted,
                                    buttonLabel = "Allow",
                                    onGrantClick = { PermissionHelper.openOverlaySettings(context) },
                                    testTag = "grant_overlay_button"
                                )
                            }
                            item {
                                PermissionStatusRow(
                                    title = "Smart Notification Batching",
                                    description = "Holds distracting social & game alerts silently during Study Lock & Night Curfew while calls and SMS ring normally.",
                                    isGranted = permissions.notificationListenerEnabled,
                                    buttonLabel = if (permissions.notificationListenerEnabled) "Active" else "Enable",
                                    onGrantClick = { PermissionHelper.openNotificationListenerSettings(context) },
                                    testTag = "grant_notification_batching_button"
                                )
                            }
                            item {
                                PermissionStatusRow(
                                    title = "Unrestricted Background Battery",
                                    description = "Prevents Xiaomi, Samsung, Oppo & Vivo battery savers from killing Focus Shield or Alarms.",
                                    isGranted = permissions.batteryOptimizationIgnored,
                                    buttonLabel = if (permissions.batteryOptimizationIgnored) "Unrestricted" else "Allow",
                                    onGrantClick = { PermissionHelper.openBatteryOptimizationSettings(context) },
                                    testTag = "grant_battery_optimization_button"
                                )
                            }
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = ProtectionCardBg,
                                    border = BorderStroke(1.dp, ProtectionCardBorder)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Private DNS Adult & Malware Shield",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = InkPrimary
                                            )
                                            StatusPill(
                                                text = permissions.privateDnsLabel,
                                                color = if (permissions.privateDnsVerified) GuardGreenSoft else AmberGoldSoft
                                            )
                                        }
                                        Text(
                                            text = "Zero-battery, zero-VPN DNS protection! Set Android Settings -> Network & Internet -> Private DNS -> Private DNS provider hostname to:",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = SurfaceWhite,
                                            border = BorderStroke(1.dp, BorderLight),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = PrivateDnsHelper.ADGUARD_FAMILY_HOSTNAME,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                                    color = GuardGreenSoft
                                                )
                                                TextButton(
                                                    onClick = {
                                                        clipboard.setText(AnnotatedString(PrivateDnsHelper.ADGUARD_FAMILY_HOSTNAME))
                                                        privateDnsCopied = true
                                                    },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("copy_private_dns_button")
                                                ) {
                                                    Text(if (privateDnsCopied) "Copied!" else "Copy")
                                                }
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { PermissionHelper.openNetworkPrivateDnsSettings(context) },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, GuardGreenSoft),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("open_private_dns_settings_button")
                                        ) {
                                            Text("Open Network & Private DNS Settings", color = GuardGreenSoft, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ProtectionSection.VAULT_LOGS -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (activeFiveHourLocks.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "ACTIVE 5-HOUR APP LOCKS",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AlertRedSoft
                                    )
                                }
                                items(activeFiveHourLocks, key = { it.packageName }) { lock ->
                                    val remSec = ((lock.unlockAtMillis - nowMillis) / 1000L).coerceAtLeast(0L)
                                    val hh = remSec / 3600L
                                    val mm = (remSec % 3600L) / 60L
                                    val ss = remSec % 60L
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        color = SurfaceCard,
                                        border = BorderStroke(1.dp, AlertRedSoft.copy(alpha = 0.45f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(lock.appName, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                                Text("Only this app is locked • Attar Prohori stays open", style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                                            }
                                            Text(
                                                text = String.format(Locale.US, "%02d:%02d:%02d", hh, mm, ss),
                                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                                                color = AlertRedSoft
                                            )
                                        }
                                    }
                                }
                            }

                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(22.dp),
                                    color = SurfaceCard,
                                    border = BorderStroke(1.dp, ProtectionCardBorder),
                                    shadowElevation = 2.dp
                                ) {
                                    Column(
                                        modifier = Modifier.padding(15.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "SCRIPTURE REMINDER VAULT",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = GuardGreenSoft
                                            )
                                            IconButton(
                                                onClick = { ayahIndex = (ayahIndex + 1) % ayahList.size },
                                                modifier = Modifier.testTag("next_ayah_button")
                                            ) {
                                                Icon(Icons.Rounded.Refresh, contentDescription = "Next Ayah", tint = GuardGreenSoft)
                                            }
                                        }

                                        Text(
                                            text = currentAyah.arabicText,
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontSize = 23.sp,
                                                lineHeight = 36.sp
                                            ),
                                            color = InkPrimary,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        Text(
                                            text = "English Reflection:",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = GuardGreenSoft
                                        )
                                        Text(
                                            text = "“${currentAyah.englishTranslation}”",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = InkPrimary
                                        )
                                        Text(
                                            text = currentAyah.surahRefEnglish,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = InkSecondary,
                                            modifier = Modifier.fillMaxWidth(),
                                            textAlign = TextAlign.End
                                        )
                                    }
                                }
                            }

                            item {
                                Text(
                                    text = "RECENT BLOCK EVENTS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkSecondary
                                )
                            }

                            if (recentEvents.isEmpty()) {
                                item {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = SurfaceSoft,
                                        border = BorderStroke(1.dp, BorderLight)
                                    ) {
                                        Text(
                                            text = "No blocked events recorded yet.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkSecondary,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                }
                            } else {
                                items(recentEvents.take(15)) { ev ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = SurfaceCard,
                                        border = BorderStroke(1.dp, BorderLight)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(ev.appName, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                                Text("${ev.matchedTerm} • ${ev.ayahRef}", style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                                            }
                                            StatusPill(text = "Blocked", color = AlertRedSoft)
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

    if (showStrictConfirmDialog) {
        val days = strictDaysFloat.toInt().coerceIn(1, 365)
        AlertDialog(
            onDismissRequest = { showStrictConfirmDialog = false },
            containerColor = SurfaceWhite,
            title = { Text("Activate $days-Day Strict Mode?", color = InkPrimary, fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    text = "Strict Mode locks Core Shield, All Adult Websites, Uninstall Lock, Visual Scan, Blur, and your selected device guards ON for $days days until the timer expires. Nothing is locked permanently.",
                    color = InkSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onActivateStrictMode(days, strictUninstallOpt, strictSplitOpt, strictFloatingOpt, strictDnsOpt)
                        showStrictConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald)
                ) {
                    Text("Commit $days Days", color = PureWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStrictConfirmDialog = false }) {
                    Text("Cancel", color = InkSecondary)
                }
            }
        )
    }

    timeLockTarget?.let { (featureKey, featureTitle) ->
        TimeLockPickerDialog(
            featureTitle = featureTitle,
            accent = DeepEmerald,
            onSelectDurationMinutes = { mins -> onLockFeatureDuration(featureKey, mins) },
            onDismiss = { timeLockTarget = null }
        )
    }
}

@Composable
private fun ProtectionHubTile(
    title: String,
    description: String,
    badge: String,
    badgeColor: Color,
    accent: Color,
    containerColor: Color,
    borderColor: Color,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusPill(text = badge, color = badgeColor)
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Open", tint = accent)
            }
        }
    }
}

@Composable
private fun CloudSyncBadgeRow(
    syncState: CloudSyncUiState,
    ruleCount: Int
) {
    val (label, tint) = when (syncState) {
        CloudSyncUiState.Loading -> "Syncing protection & rules with cloud..." to NeonBlueSoft
        is CloudSyncUiState.Synced -> "Cloud Sync Safe • ${syncState.customFilterCount.coerceAtLeast(ruleCount)} custom rules backed up" to GuardGreenSoft
        is CloudSyncUiState.Error -> "Offline / Sync Pending: ${syncState.message}" to AmberGoldSoft
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (syncState is CloudSyncUiState.Error) Icons.Rounded.WarningAmber else Icons.Rounded.CloudDone,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tint
        )
    }
}

@Composable
private fun CloudSyncStatusCard(
    syncState: CloudSyncUiState,
    ruleCount: Int
) {
    val isError = syncState is CloudSyncUiState.Error
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isError) BlockCardBg else ProtectionCardBg,
        border = BorderStroke(1.dp, if (isError) BlockCardBorder else ProtectionCardBorder)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.WarningAmber else Icons.Rounded.CloudDone,
                contentDescription = "Cloud Sync Status",
                tint = if (isError) AmberGoldSoft else GuardGreenSoft
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (syncState) {
                        CloudSyncUiState.Loading -> "Synchronizing Filter Vault..."
                        is CloudSyncUiState.Synced -> "Custom Websites & Settings Synced"
                        is CloudSyncUiState.Error -> "Cloud Sync Attention Needed"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary
                )
                Text(
                    text = when (syncState) {
                        CloudSyncUiState.Loading -> "Connecting to Firebase Cloud..."
                        is CloudSyncUiState.Synced -> "$ruleCount local rules • ${syncState.customFilterCount} synced in cloud • Protection settings backed up across devices."
                        is CloudSyncUiState.Error -> syncState.message
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
        }
    }
}

@Composable
private fun ReelsPlatformToggleCard(
    name: String,
    detail: String,
    checked: Boolean,
    switchEnabled: Boolean,
    isLocked: Boolean,
    unlockAtMillis: Long,
    nowMillis: Long,
    isStrictModeActive: Boolean,
    onToggle: (Boolean) -> Unit,
    onRequestTimeLock: () -> Unit,
    switchTag: String,
    lockTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (checked) BlockCardBg.copy(alpha = 0.45f) else SurfaceSoft,
        border = BorderStroke(1.dp, if (checked) AlertRedSoft.copy(alpha = 0.45f) else BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary
                    )
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = checked,
                    enabled = switchEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = AlertRedSoft),
                    modifier = Modifier.testTag(switchTag)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TimeLockBadgeAction(
                    isLocked = isLocked,
                    unlockAtMillis = unlockAtMillis,
                    nowMillis = nowMillis,
                    isStrictModeActive = isStrictModeActive,
                    accent = AlertRedSoft,
                    onRequestLock = onRequestTimeLock,
                    testTag = lockTag
                )
            }
        }
    }
}

private fun onOffText(enabled: Boolean): String = if (enabled) "ON" else "OFF"
