package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BlockedAppEntity
import com.example.data.local.GuardSettingsState
import com.example.engine.FeatureLockKeys
import com.example.engine.GeneratedEmergencyCode

private enum class ChildControlTab(val label: String) {
    SOCIAL("Social"),
    APPS("Apps"),
    WEBSITES("Websites"),
    SECURITY("Security")
}

private data class ManagedAppSpec(
    val id: String,
    val label: String,
    val packageName: String,
    val shortsLabel: String? = null,
    val shortsFeatureKey: String? = null
)

private val MANAGED_SOCIAL_PLATFORMS = listOf(
    ManagedAppSpec(
        id = "youtube",
        label = "YouTube",
        packageName = "com.google.android.youtube",
        shortsLabel = "Block Shorts",
        shortsFeatureKey = FeatureLockKeys.REELS_YOUTUBE_SHORTS
    ),
    ManagedAppSpec(
        id = "instagram",
        label = "Instagram",
        packageName = "com.instagram.android",
        shortsLabel = "Block Reels",
        shortsFeatureKey = FeatureLockKeys.REELS_INSTAGRAM
    ),
    ManagedAppSpec(
        id = "facebook",
        label = "Facebook",
        packageName = "com.facebook.katana",
        shortsLabel = "Block Reels",
        shortsFeatureKey = FeatureLockKeys.REELS_FACEBOOK
    ),
    ManagedAppSpec(
        id = "tiktok",
        label = "TikTok",
        packageName = "com.zhiliaoapp.musically",
        shortsLabel = "Block Short Feed",
        shortsFeatureKey = FeatureLockKeys.REELS_TIKTOK
    )
)

private val QUICK_BLOCK_APPS = listOf(
    "YouTube" to "com.google.android.youtube",
    "Instagram" to "com.instagram.android",
    "Facebook" to "com.facebook.katana",
    "TikTok" to "com.zhiliaoapp.musically",
    "Snapchat" to "com.snapchat.android",
    "X (Twitter)" to "com.twitter.android",
    "Reddit" to "com.reddit.frontpage"
)

/**
 * Competitor-parity Child Device Control Panel featuring:
 * - Emergency Codes (salted SHA-256 one-time 6-digit bypass codes)
 * - 4-tab strip: Social | Apps | Websites | Security
 * - Expandable per-platform Social Accordions (YouTube Shorts + App, IG Reels + App, FB Reels + App, TikTok)
 * - Embedded WebsiteCategoriesCard inside the Websites tab
 */
@Composable
fun ChildDeviceControlPanel(
    settings: GuardSettingsState,
    blockedApps: List<BlockedAppEntity>,
    controlsEnabled: Boolean,
    onToggleReelsPlatform: (platformFeatureKey: String, enabled: Boolean) -> Unit,
    onToggleAppAlwaysBlock: (packageName: String, appName: String, blocked: Boolean) -> Unit,
    onToggleWebCategory: (categoryId: String, blocked: Boolean) -> Unit,
    onGenerateEmergencyCodes: (count: Int, onGenerated: (List<GeneratedEmergencyCode>) -> Unit) -> Unit,
    onRedeemEmergencyCode: (enteredCode: String, onResult: (Boolean) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    var activeTab by remember { mutableStateOf(ChildControlTab.SOCIAL) }
    var showEmergencyDialog by remember { mutableStateOf(false) }
    var generatedCodesOnce by remember { mutableStateOf<List<GeneratedEmergencyCode>>(emptyList()) }
    var redeemInput by remember { mutableStateOf("") }
    var redeemStatus by remember { mutableStateOf<String?>(null) }

    val expandedPlatforms = remember {
        mutableStateMapOf(
            "youtube" to true,
            "instagram" to false,
            "facebook" to false,
            "tiktok" to false
        )
    }

    val blockedPkgSet = remember(blockedApps) {
        blockedApps.filter { it.isAlwaysBlocked }.map { it.packageName }.toSet()
    }
    val emergencyRecords = remember(settings.emergencyCodesJson) {
        settings.parsedEmergencyCodes()
    }
    val unusedCodeCount = remember(emergencyRecords) {
        emergencyRecords.count { !it.used }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("child_device_control_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Emergency Codes & Active Summary Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    redeemStatus = null
                    showEmergencyDialog = true
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("emergency_codes_btn")
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (unusedCodeCount > 0) "Emergency Codes ($unusedCodeCount)" else "Emergency Codes",
                    maxLines = 1
                )
            }
        }

        // 4-Tab Control Strip: Social | Apps | Websites | Security
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = cs.surfaceContainerHigh,
            border = BorderStroke(1.dp, cs.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ChildControlTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clickable { activeTab = tab }
                            .testTag("child_tab_${tab.name.lowercase()}")
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            modifier = Modifier
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Tab Body
        when (activeTab) {
            ChildControlTab.SOCIAL -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MANAGED_SOCIAL_PLATFORMS.forEach { platform ->
                        val isExpanded = expandedPlatforms[platform.id] == true
                        val shortsBlocked = when (platform.shortsFeatureKey) {
                            FeatureLockKeys.REELS_YOUTUBE_SHORTS -> settings.reelsBlockYoutubeShorts
                            FeatureLockKeys.REELS_INSTAGRAM -> settings.reelsBlockInstagram
                            FeatureLockKeys.REELS_FACEBOOK -> settings.reelsBlockFacebook
                            FeatureLockKeys.REELS_TIKTOK -> settings.reelsBlockTikTok
                            else -> false
                        }
                        val appBlocked = platform.packageName in blockedPkgSet

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = cs.surfaceContainerHigh,
                            border = BorderStroke(1.dp, cs.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clickable { expandedPlatforms[platform.id] = !isExpanded }
                                        .testTag("social_accordion_${platform.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = platform.label,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = cs.onSurface
                                        )
                                        Text(
                                            text = when {
                                                appBlocked -> "App Blocked"
                                                shortsBlocked -> "Short Feeds Blocked"
                                                else -> "Open"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (appBlocked || shortsBlocked) cs.primary else cs.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Toggle ${platform.label}",
                                        tint = cs.onSurfaceVariant
                                    )
                                }

                                AnimatedVisibility(visible = isExpanded) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                                        if (platform.shortsLabel != null && platform.shortsFeatureKey != null) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = platform.shortsLabel,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = cs.onSurface
                                                )
                                                Switch(
                                                    checked = shortsBlocked,
                                                    enabled = controlsEnabled,
                                                    onCheckedChange = { checked ->
                                                        onToggleReelsPlatform(platform.shortsFeatureKey, checked)
                                                    },
                                                    modifier = Modifier.testTag("social_shorts_switch_${platform.id}")
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Block ${platform.label}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = cs.onSurface
                                            )
                                            Switch(
                                                checked = appBlocked,
                                                enabled = controlsEnabled,
                                                onCheckedChange = { checked ->
                                                    onToggleAppAlwaysBlock(platform.packageName, platform.label, checked)
                                                },
                                                modifier = Modifier.testTag("social_app_switch_${platform.id}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ChildControlTab.APPS -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Block Specific Apps",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        QUICK_BLOCK_APPS.forEachIndexed { idx, (label, pkg) ->
                            val isBlocked = pkg in blockedPkgSet
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurface
                                )
                                Switch(
                                    checked = isBlocked,
                                    enabled = controlsEnabled,
                                    onCheckedChange = { checked ->
                                        onToggleAppAlwaysBlock(pkg, label, checked)
                                    },
                                    modifier = Modifier.testTag("child_app_block_$pkg")
                                )
                            }
                            if (idx < QUICK_BLOCK_APPS.lastIndex) {
                                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))
                            }
                        }
                    }
                }
            }

            ChildControlTab.WEBSITES -> {
                WebsiteCategoriesCard(
                    blockedCategories = settings.blockedWebCategories,
                    enabled = controlsEnabled,
                    onToggleCategory = onToggleWebCategory
                )
            }

            ChildControlTab.SECURITY -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = cs.primary)
                            Text(
                                text = "Device Security Overview",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface
                            )
                        }
                        SecurityStatusLine("Anti-Tamper Lock", if (settings.antiTamperEnabled) "Active" else "Off")
                        SecurityStatusLine("Adult & Unsafe DNS", if (settings.effectiveBlockAllAdultWebsites) "Blocked" else "Off")
                        SecurityStatusLine("Visual Shield", if (settings.visualShieldConfig.enabled) "Active" else "Off")
                        SecurityStatusLine("Blur Style", if (settings.visualShieldConfig.mosaicPixelateEnabled) "Mosaic / Pixelate" else "Gaussian Blur")
                        SecurityStatusLine("Emergency Codes Unused", "$unusedCodeCount / ${emergencyRecords.size}")
                    }
                }
            }
        }
    }

    if (showEmergencyDialog) {
        val clipboard = LocalClipboardManager.current
        AlertDialog(
            onDismissRequest = {
                generatedCodesOnce = emptyList()
                showEmergencyDialog = false
            },
            title = {
                Text(
                    text = "Emergency Codes",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "One-time 6-digit recovery codes stored only as salted SHA-256 hashes. Each code can be used exactly once.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Unused: $unusedCodeCount of ${emergencyRecords.size}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.primary
                        )
                        TextButton(
                            onClick = {
                                onGenerateEmergencyCodes(3) { batch ->
                                    generatedCodesOnce = batch
                                    redeemStatus = "Save these codes now — they won't be shown again."
                                }
                            },
                            modifier = Modifier.testTag("generate_emergency_codes_btn")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Generate 3")
                        }
                    }

                    if (generatedCodesOnce.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                generatedCodesOnce.forEach { item ->
                                    Text(
                                        text = "${item.record.label}: ${item.plaintextOnce}",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = cs.onPrimaryContainer
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        val joined = generatedCodesOnce.joinToString("\n") {
                                            "${it.record.label}: ${it.plaintextOnce}"
                                        }
                                        clipboard.setText(AnnotatedString(joined))
                                        redeemStatus = "Codes copied to clipboard."
                                    },
                                    modifier = Modifier.testTag("copy_emergency_codes_btn")
                                ) {
                                    Text("Copy All")
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = cs.outlineVariant)

                    OutlinedTextField(
                        value = redeemInput,
                        onValueChange = { redeemInput = it.filter(Char::isDigit).take(6) },
                        label = { Text("Verify / Redeem 6-digit Code") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("redeem_emergency_code_input")
                    )
                    Button(
                        onClick = {
                            onRedeemEmergencyCode(redeemInput) { ok ->
                                redeemStatus = if (ok) {
                                    redeemInput = ""
                                    "Emergency code verified & consumed (one-time use)."
                                } else {
                                    "Invalid or already used emergency code."
                                }
                            }
                        },
                        enabled = redeemInput.length == 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("redeem_emergency_code_btn")
                    ) {
                        Text("Verify & Consume Code")
                    }

                    if (!redeemStatus.isNullOrBlank()) {
                        Text(
                            text = redeemStatus.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (redeemStatus?.startsWith("Invalid") == true) cs.error else cs.primary
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        generatedCodesOnce = emptyList()
                        showEmergencyDialog = false
                    }
                ) {
                    Text("Done")
                }
            }
        )
    }
}

@Composable
private fun SecurityStatusLine(label: String, value: String) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = cs.onSurface
        )
    }
}
