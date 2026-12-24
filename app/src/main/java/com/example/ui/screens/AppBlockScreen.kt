package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BlockedAppEntity
import com.example.data.local.GuardSettingsState
import com.example.engine.AdultFilterEngine
import com.example.protection.GuardPermissionsStatus
import com.example.protection.InstalledAppInfo
import com.example.protection.PermissionHelper
import com.example.ui.components.AppIconThumb
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.PermissionStatusRow
import com.example.ui.theme.AlertRedSoft
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldSoft
import com.example.ui.theme.BlockCardBorder
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay

@Composable
fun AppBlockScreen(
    settings: GuardSettingsState,
    installedApps: List<InstalledAppInfo>,
    blockedRules: List<BlockedAppEntity>,
    permissions: GuardPermissionsStatus,
    onToggleAlwaysBlock: (String, String, Boolean) -> Unit,
    onSetTempBlock: (String, String, Int) -> Unit,
    @Suppress("UNUSED_PARAMETER") onStartFocusSession: (Int, String, List<Pair<String, String>>) -> Unit = { _, _, _ -> },
    @Suppress("UNUSED_PARAMETER") onStopFocusSession: () -> Unit = {},
    onToggleBlockAllAdultWebsites: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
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
            ModuleTopBar(
                title = "App Block",
                subtitle = "Block distracting apps & set focus timers",
                accentColor = DeepEmerald,
                onBack = onBack
            )

            AppBlockSectionContent(
                settings = settings,
                installedApps = installedApps,
                blockedRules = blockedRules,
                permissions = permissions,
                onToggleAlwaysBlock = onToggleAlwaysBlock,
                onSetTempBlock = onSetTempBlock,
                onToggleBlockAllAdultWebsites = onToggleBlockAllAdultWebsites,
                showAdultWebsitesToggle = true,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun AppBlockSectionContent(
    settings: GuardSettingsState,
    installedApps: List<InstalledAppInfo>,
    blockedRules: List<BlockedAppEntity>,
    permissions: GuardPermissionsStatus,
    onToggleAlwaysBlock: (String, String, Boolean) -> Unit,
    onSetTempBlock: (String, String, Int) -> Unit,
    @Suppress("UNUSED_PARAMETER") onStartFocusSession: (Int, String, List<Pair<String, String>>) -> Unit = { _, _, _ -> },
    @Suppress("UNUSED_PARAMETER") onStopFocusSession: () -> Unit = {},
    onToggleBlockAllAdultWebsites: (Boolean) -> Unit = {},
    showAdultWebsitesToggle: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("All") }
    var tempBlockTarget by remember { mutableStateOf<InstalledAppInfo?>(null) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val focusActive = settings.focusSessionEndMillis > nowMillis
    val ruleMap = remember(blockedRules) { blockedRules.associateBy { it.packageName } }
    val timeBucket = if (categoryFilter == "Blocked") nowMillis / 10_000L else 0L
    val filteredApps = remember(installedApps, searchQuery, categoryFilter, ruleMap, timeBucket, settings.focusSessionEndMillis) {
        val nowCheck = System.currentTimeMillis()
        installedApps.filter { app ->
            val matchesQuery = searchQuery.isBlank() ||
                app.appName.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            val rule = ruleMap[app.packageName]
            val isBlocked = rule != null && (
                rule.isAlwaysBlocked ||
                    rule.tempBlockUntilMillis > nowCheck ||
                    (settings.focusSessionEndMillis > nowCheck && rule.focusBlockActive)
                )
            val matchesCat = when (categoryFilter) {
                "Social" -> app.packageName in AdultFilterEngine.monitoredSocialApps
                "Browsers" -> app.packageName in AdultFilterEngine.supportedBrowsers
                "Blocked" -> isBlocked
                else -> true
            }
            matchesQuery && matchesCat
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!permissions.accessibilityEnabled) {
            item {
                PermissionStatusRow(
                    title = "Accessibility Service Required",
                    description = "Enable Accessibility so Attar Prohori can enforce App Block and focus timers.",
                    isGranted = false,
                    buttonLabel = "Enable",
                    onGrantClick = { PermissionHelper.openAccessibilitySettings(context) },
                    testTag = "block_grant_accessibility"
                )
            }
        }

        if (showAdultWebsitesToggle) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceCard,
                    border = BorderStroke(
                        1.dp,
                        if (settings.blockAllAdultWebsites) GuardGreenSoft.copy(alpha = 0.45f) else BorderLight
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = "All Adult Websites",
                                tint = GuardGreenSoft
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Safe Web Shield",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPrimary
                                )
                                Text(
                                    text = if (settings.isStrictModeActive()) {
                                        "Locked ON (Strict Mode active)"
                                    } else {
                                        "Blocks all adult websites & explicit domains across browsers"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = settings.effectiveBlockAllAdultWebsites,
                            enabled = (!settings.isStrictModeActive() && !settings.isChildShieldEnforced) || !settings.effectiveBlockAllAdultWebsites,
                            onCheckedChange = onToggleBlockAllAdultWebsites,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = GuardGreenSoft
                            ),
                            modifier = Modifier.testTag("app_block_all_adult_websites_switch")
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = InkSecondary) },
                    label = { Text("Search installed apps (Facebook, TikTok, YouTube...)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_block_search_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "Social", "Browsers", "Blocked").forEach { cat ->
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }
        }

        if (filteredApps.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Text(
                        text = "No apps matched this filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary,
                        modifier = Modifier.padding(15.dp)
                    )
                }
            }
        }

        items(filteredApps, key = { it.packageName }) { appInfo ->
            val rule = ruleMap[appInfo.packageName]
            val isAlways = rule?.isAlwaysBlocked == true
            val tempRemainingMin = if (rule != null && rule.tempBlockUntilMillis > nowMillis) {
                ((rule.tempBlockUntilMillis - nowMillis) / 60_000L + 1L).toInt()
            } else 0
            val isFocusLocked = focusActive && rule?.focusBlockActive == true

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCard,
                border = BorderStroke(
                    1.dp,
                    if (isAlways || tempRemainingMin > 0 || isFocusLocked) AmberGold.copy(alpha = 0.55f) else BorderLight
                ),
                shadowElevation = 1.dp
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
                            modifier = Modifier.weight(1f)
                        ) {
                            AppIconThumb(appInfo.icon)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = appInfo.appName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPrimary
                                )
                                Text(
                                    text = when {
                                        isAlways -> "Always Blocked"
                                        tempRemainingMin > 0 -> "Temp blocked: ${tempRemainingMin}m left"
                                        isFocusLocked -> "Focus Sanctuary Active"
                                        else -> appInfo.packageName
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isAlways || tempRemainingMin > 0 || isFocusLocked) AmberGoldSoft else InkSecondary
                                )
                            }
                        }

                        Switch(
                            checked = isAlways,
                            onCheckedChange = {
                                onToggleAlwaysBlock(appInfo.packageName, appInfo.appName, it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = AmberGold
                            ),
                            modifier = Modifier.testTag("block_switch_${appInfo.packageName}")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { tempBlockTarget = appInfo },
                            border = BorderStroke(1.dp, BlockCardBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = AmberGoldSoft, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (tempRemainingMin > 0) "Change Temp Block" else "Temporary Block",
                                color = AmberGoldSoft
                            )
                        }
                        if (tempRemainingMin > 0) {
                            TextButton(
                                onClick = { onSetTempBlock(appInfo.packageName, appInfo.appName, 0) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Clear Timer", color = AlertRedSoft)
                            }
                        }
                    }
                }
            }
        }
    }

    tempBlockTarget?.let { target ->
        TemporaryBlockDialog(
            appName = target.appName,
            onDismiss = { tempBlockTarget = null },
            onSelectMinutes = { mins ->
                onSetTempBlock(target.packageName, target.appName, mins)
                tempBlockTarget = null
            }
        )
    }
}

@Composable
private fun TemporaryBlockDialog(
    appName: String,
    onDismiss: () -> Unit,
    onSelectMinutes: (Int) -> Unit
) {
    var customMin by remember { mutableStateOf("45") }
    val presets = listOf(
        30 to "30 min",
        60 to "1 hour",
        180 to "3 hours",
        300 to "5 hours"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = { Text("Temporary Guard: $appName", color = InkPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                presets.forEach { (mins, label) ->
                    OutlinedButton(
                        onClick = { onSelectMinutes(mins) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = AmberGoldSoft)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(label, color = InkPrimary)
                    }
                }
                OutlinedTextField(
                    value = customMin,
                    onValueChange = { customMin = it.filter { c -> c.isDigit() } },
                    label = { Text("Custom minutes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val m = customMin.toIntOrNull()?.coerceAtLeast(1) ?: 30
                    onSelectMinutes(m)
                },
                colors = ButtonDefaults.buttonColors(containerColor = AmberGold)
            ) {
                Text("Block Custom", color = PureWhite, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = InkSecondary) }
        }
    )
}
