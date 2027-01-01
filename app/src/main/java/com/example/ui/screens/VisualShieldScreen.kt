package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.VisualShieldConfig
import com.example.engine.VisualShieldEngine
import com.example.engine.VisualShieldMode
import com.example.protection.GuardPermissionsStatus
import com.example.ui.components.RadarSweepCanvas
import com.example.ui.theme.TacticalCyberSanctuary

/**
 * Universal, privacy-first AI Visual Shield & Kids Safety Guard dashboard.
 * Neutral global naming (zero religious terminology). All scanning stays on-device.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisualShieldScreen(
    config: VisualShieldConfig,
    permissions: GuardPermissionsStatus,
    onSaveConfig: (VisualShieldConfig) -> Unit,
    onOpenSafeBrowser: () -> Unit,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    BackHandler(onBack = onBack)

    var showSetupPinDialog by remember { mutableStateOf(false) }
    var pendingPinAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var pinConfirmInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }

    fun runWithPinGuard(action: () -> Unit) {
        if (config.isKidsPinLocked) {
            pinInput = ""
            pinError = ""
            pendingPinAction = action
        } else {
            action()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "AI Visual Shield",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Kids Safety & Modesty Guard",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("visual_shield_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Status Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (config.enabled) cs.primaryContainer else cs.surfaceContainerHigh,
                    border = BorderStroke(
                        1.dp,
                        if (config.enabled) cs.primary.copy(alpha = 0.5f) else cs.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("visual_shield_hero_card")
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (config.enabled) {
                            RadarSweepCanvas(
                                isScanning = true,
                                threatAlert = false,
                                accentColor = TacticalCyberSanctuary.ElectricCyan,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = "Visual Shield status",
                                    tint = if (config.enabled) cs.primary else cs.onSurfaceVariant,
                                    modifier = Modifier.size(34.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (config.enabled) "${config.mode.title} Active" else "Visual Shield Paused",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurface
                                    )
                                    Text(
                                        text = "${config.visionEngineMode.title} AI Engine • ${if (config.importedModelName.isNotBlank()) config.importedModelName else "LiteRT ready"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Switch(
                                    checked = config.enabled,
                                    onCheckedChange = { enable ->
                                        if (!enable && config.isKidsPinLocked) {
                                            runWithPinGuard { onSaveConfig(config.copy(enabled = false)) }
                                        } else {
                                            onSaveConfig(config.copy(enabled = enable))
                                        }
                                    },
                                    modifier = Modifier.testTag("visual_shield_master_switch")
                                )
                            }

                            Button(
                                onClick = onOpenSafeBrowser,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("visual_shield_open_safe_browser_btn")
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Open Safe Browser & Video Player", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Two-Mode Switcher
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Protection Mode",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VisualShieldMode.entries.forEach { mode ->
                                val selected = config.mode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (mode == config.mode) return@FilterChip
                                        runWithPinGuard {
                                            val updated = if (mode == VisualShieldMode.KIDS_SAFETY) {
                                                config.copy(
                                                    enabled = true,
                                                    mode = mode,
                                                    explicitBlurEnabled = true,
                                                    violenceGoreGuardEnabled = true,
                                                    gamblingAdDnsEnabled = true,
                                                    toxicTextFilterEnabled = true,
                                                    shortVideoHidingEnabled = true,
                                                    safeSearchForced = true
                                                )
                                            } else {
                                                config.copy(mode = mode)
                                            }
                                            onSaveConfig(updated)
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = if (mode == VisualShieldMode.KIDS_SAFETY) "Kids Safety" else "Modesty & Gaze",
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("visual_shield_mode_${mode.code.lowercase()}")
                                )
                            }
                        }
                        Text(
                            text = config.mode.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                // Offline LiteRT / YOLOv8 + Online Hybrid AI Engine Panel
                AiVisionEnginePanel(
                    config = config,
                    onSaveConfig = onSaveConfig
                )

                // Privacy-Safe Aggregate Daily Counters
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("visual_shield_counters_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Today's Protection Summary",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ShieldMetricTile("Visuals Blurred", config.visualsBlurredToday, Modifier.weight(1f))
                            ShieldMetricTile("Sites Blocked", config.sitesBlockedToday, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ShieldMetricTile("Toxic Filtered", config.toxicSearchesBlockedToday, Modifier.weight(1f))
                            ShieldMetricTile("Shorts Hidden", config.shortsHiddenToday, Modifier.weight(1f))
                        }
                    }
                }

                // Granular Filter Toggles (5-Category Harm Matrix + Gaze Options)
                val kidsLocked = config.mode == VisualShieldMode.KIDS_SAFETY
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Harm Filtering Matrix",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        ShieldToggleRow(
                            title = "Explicit & Immodest Content Blur",
                            subtitle = "NSFW/suggestive visual frame detection & blur",
                            checked = config.explicitBlurEnabled || kidsLocked,
                            locked = kidsLocked,
                            testTag = "vs_toggle_explicit"
                        ) { onSaveConfig(config.copy(explicitBlurEnabled = it)) }

                        ShieldToggleRow(
                            title = "Violence, Gore & Disturbing Media",
                            subtitle = "Detects intense crimson/disturbing visual cues",
                            checked = config.violenceGoreGuardEnabled || kidsLocked,
                            locked = kidsLocked,
                            testTag = "vs_toggle_violence"
                        ) { onSaveConfig(config.copy(violenceGoreGuardEnabled = it)) }

                        ShieldToggleRow(
                            title = "Female Imagery & Video Blur",
                            subtitle = "Safe Browser full image/video blur for gaze control",
                            checked = config.femaleImageryBlurEnabled,
                            locked = false,
                            testTag = "vs_toggle_female"
                        ) { onSaveConfig(config.copy(femaleImageryBlurEnabled = it)) }

                        ShieldToggleRow(
                            title = "Male Imagery & Video Blur",
                            subtitle = "Safe Browser full image/video blur for gaze control",
                            checked = config.maleImageryBlurEnabled,
                            locked = false,
                            testTag = "vs_toggle_male"
                        ) { onSaveConfig(config.copy(maleImageryBlurEnabled = it)) }

                        ShieldToggleRow(
                            title = "Gambling, Betting & Toxic Ad DNS",
                            subtitle = "Blocks betting portals, pop-ups & tracker domains",
                            checked = config.gamblingAdDnsEnabled || kidsLocked,
                            locked = kidsLocked,
                            testTag = "vs_toggle_gambling"
                        ) { onSaveConfig(config.copy(gamblingAdDnsEnabled = it)) }

                        ShieldToggleRow(
                            title = "Cyberbullying & Harmful Text Filter",
                            subtitle = "Blocks self-harm, abusive & risky viral searches",
                            checked = config.toxicTextFilterEnabled || kidsLocked,
                            locked = kidsLocked,
                            testTag = "vs_toggle_toxic"
                        ) { onSaveConfig(config.copy(toxicTextFilterEnabled = it)) }

                        ShieldToggleRow(
                            title = "Hide Short-Video Feeds (Shorts/Reels)",
                            subtitle = "Collapses endless short clips in Safe Browser & apps",
                            checked = config.shortVideoHidingEnabled || kidsLocked,
                            locked = kidsLocked,
                            testTag = "vs_toggle_shorts"
                        ) { onSaveConfig(config.copy(shortVideoHidingEnabled = it)) }

                        ShieldToggleRow(
                            title = "Enforce SafeSearch & Restricted Mode",
                            subtitle = "Strict safe parameters on Google, Bing & DuckDuckGo",
                            checked = config.safeSearchForced || kidsLocked,
                            locked = kidsLocked,
                            testTag = "vs_toggle_safesearch"
                        ) { onSaveConfig(config.copy(safeSearchForced = it)) }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Blur Style",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = !config.mosaicPixelateEnabled,
                                onClick = { onSaveConfig(config.copy(mosaicPixelateEnabled = false)) },
                                label = { Text("Gaussian Blur") },
                                modifier = Modifier.testTag("vs_blur_style_gaussian")
                            )
                            FilterChip(
                                selected = config.mosaicPixelateEnabled,
                                onClick = { onSaveConfig(config.copy(mosaicPixelateEnabled = true)) },
                                label = { Text("Mosaic / Pixelate") },
                                modifier = Modifier.testTag("vs_blur_style_mosaic")
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (config.mosaicPixelateEnabled) {
                                "Pixelate Block Size: ${config.blurIntensityPx}px"
                            } else {
                                "Blur Intensity: ${config.blurIntensityPx}px"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.primary
                        )
                        Slider(
                            value = config.blurIntensityPx.toFloat(),
                            onValueChange = { onSaveConfig(config.copy(blurIntensityPx = it.toInt().coerceIn(6, 32))) },
                            valueRange = 6f..32f,
                            modifier = Modifier.testTag("vs_blur_intensity_slider")
                        )
                    }
                }

                // Parent PIN Control Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = cs.primary, modifier = Modifier.size(20.dp))
                            Text(
                                text = if (config.hasParentPin) "Parent PIN Protection Enabled" else "Parent PIN Protection",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface
                            )
                        }
                        Text(
                            text = if (config.hasParentPin) {
                                "Stored as salted SHA-256 hash. Required to disable Kids Safety Shield or switch modes."
                            } else {
                                "Set a 4–8 digit PIN so children cannot turn off Kids Safety Shield."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    pinInput = ""
                                    pinConfirmInput = ""
                                    pinError = ""
                                    runWithPinGuard { showSetupPinDialog = true }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("visual_shield_pin_setup_btn")
                            ) {
                                Text(if (config.hasParentPin) "Change PIN" else "Set Parent PIN")
                            }
                            if (config.hasParentPin) {
                                OutlinedButton(
                                    onClick = {
                                        runWithPinGuard {
                                            onSaveConfig(config.copy(parentPinSalt = "", parentPinHash = ""))
                                        }
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("visual_shield_pin_remove_btn")
                                ) {
                                    Text("Remove")
                                }
                            }
                        }
                    }
                }

                // On-Device Protection Layer Status
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Multi-Layer Readiness",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        LayerReadinessRow("Accessibility Screen Guard", permissions.accessibilityEnabled)
                        LayerReadinessRow("Overlay Blur Window", permissions.overlayGranted)
                        LayerReadinessRow("Device Admin Anti-Uninstall", permissions.deviceAdminEnabled)
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Verify existing Parent PIN dialog
    if (pendingPinAction != null) {
        AlertDialog(
            onDismissRequest = { pendingPinAction = null },
            title = { Text("Enter Parent PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pinInput = it },
                        label = { Text("Parent PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = pinError.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pinError.isNotBlank()) {
                        Text(pinError, color = cs.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (VisualShieldEngine.verifyPin(pinInput, config.parentPinSalt, config.parentPinHash)) {
                        val action = pendingPinAction
                        pendingPinAction = null
                        pinError = ""
                        action?.invoke()
                    } else {
                        pinError = "Incorrect PIN. Please try again."
                    }
                }) { Text("Unlock") }
            },
            dismissButton = {
                TextButton(onClick = { pendingPinAction = null }) { Text("Cancel") }
            }
        )
    }

    // Setup / Change Parent PIN dialog
    if (showSetupPinDialog) {
        AlertDialog(
            onDismissRequest = { showSetupPinDialog = false },
            title = { Text("Set Parent PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pinInput = it },
                        label = { Text("New PIN (4–8 digits)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pinConfirmInput,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pinConfirmInput = it },
                        label = { Text("Confirm PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = pinError.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pinError.isNotBlank()) {
                        Text(pinError, color = cs.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    when {
                        !VisualShieldEngine.isValidPin(pinInput) ->
                            pinError = "Enter 4 to 8 digits."
                        pinInput != pinConfirmInput ->
                            pinError = "PINs do not match."
                        else -> {
                            val salt = VisualShieldEngine.generatePinSalt()
                            val hash = VisualShieldEngine.hashPin(pinInput, salt)
                            onSaveConfig(config.copy(parentPinSalt = salt, parentPinHash = hash))
                            showSetupPinDialog = false
                            pinError = ""
                        }
                    }
                }) { Text("Save PIN") }
            },
            dismissButton = {
                TextButton(onClick = { showSetupPinDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ShieldMetricTile(label: String, value: Int, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "$value",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = cs.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ShieldToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    locked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = cs.onSurface
            )
            Text(
                text = if (locked) "Locked ON by Kids Safety Shield" else subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
        if (locked) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Locked by Kids Safety Shield",
                tint = cs.primary,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
private fun LayerReadinessRow(label: String, ready: Boolean) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
        Icon(
            imageVector = if (ready) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
            contentDescription = if (ready) "Ready" else "Setup recommended",
            tint = if (ready) cs.primary else cs.secondary,
            modifier = Modifier.size(18.dp)
        )
    }
}
