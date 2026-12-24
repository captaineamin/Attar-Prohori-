package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.GuardSettingsState
import com.example.engine.WellbeingDetoxEngine
import com.example.protection.LocalShieldVpnService
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldLightBg
import com.example.ui.theme.GoldCrest
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.GoldWarm
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun OfflineShieldScreen(
    settings: GuardSettingsState,
    onSetLocalVpnEnabled: (Boolean) -> Unit,
    onSetLocalVpnBlockGambling: (Boolean) -> Unit,
    onUpdateDetoxVeil: (enabled: Boolean, scheduled: Boolean, startMin: Int, endMin: Int, intensity: Float) -> Unit,
    onSetPostureGuardEnabled: (Boolean) -> Unit,
    onSetBreathingFrictionEnabled: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val vpnRunning by LocalShieldVpnService.isRunningFlow.collectAsStateWithLifecycle()

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            LocalShieldVpnService.start(context)
            onSetLocalVpnEnabled(true)
        }
    }

    var breathTrainerRunning by remember { mutableStateOf(false) }
    var breathElapsedSec by remember { mutableIntStateOf(0) }
    LaunchedEffect(breathTrainerRunning) {
        if (!breathTrainerRunning) return@LaunchedEffect
        while (breathTrainerRunning) {
            delay(1000L)
            breathElapsedSec++
        }
    }
    val breathState = remember(breathElapsedSec) {
        WellbeingDetoxEngine.evaluateBreathCycle(breathElapsedSec)
    }
    val targetFraction = when {
        !breathTrainerRunning -> 0.45f
        breathState.phase == WellbeingDetoxEngine.BreathPhase.INHALE -> 0.45f + 0.50f * breathState.phaseProgress
        breathState.phase == WellbeingDetoxEngine.BreathPhase.HOLD -> 0.95f
        else -> 0.95f - 0.50f * breathState.phaseProgress
    }
    val animatedRadiusFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 850),
        label = "breathRadius"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ModuleTopBar(
            title = "Offline Shield & Detox",
            subtitle = "Zero-Cloud DNS, Grayscale Veil, Posture & 4-7-8 Breath",
            accentColor = DeepEmerald,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. On-Device Local VPN DNS Blocker
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f)),
                shadowElevation = 1.dp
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = "Local DNS Shield", tint = DeepEmerald)
                            Column {
                                Text(
                                    text = "On-Device DNS Firewall (VPN)",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = InkPrimary
                                )
                                Text(
                                    text = "Filters adult, gambling & custom domains locally — 0 bytes sent to cloud",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                        StatusPill(
                            text = if (vpnRunning) "ACTIVE" else "OFF",
                            color = if (vpnRunning) GuardGreenSoft else InkSecondary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Block Gambling & Betting Domains",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = settings.localVpnBlockGambling,
                            onCheckedChange = onSetLocalVpnBlockGambling,
                            colors = SwitchDefaults.colors(checkedTrackColor = DeepEmerald),
                            modifier = Modifier.testTag("local_vpn_gambling_switch")
                        )
                    }

                    if (settings.localVpnBlockedCount > 0) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldLightBg,
                            border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.20f))
                        ) {
                            Text(
                                text = "Blocked ${settings.localVpnBlockedCount} DNS lookup(s)" +
                                    if (settings.localVpnLastBlockedDomain.isNotBlank()) {
                                        " • Last: ${settings.localVpnLastBlockedDomain}"
                                    } else "",
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepEmerald,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (vpnRunning) {
                                LocalShieldVpnService.stop(context)
                                onSetLocalVpnEnabled(false)
                            } else {
                                val prepareIntent = VpnService.prepare(context)
                                if (prepareIntent != null) {
                                    vpnPermissionLauncher.launch(prepareIntent)
                                } else {
                                    LocalShieldVpnService.start(context)
                                    onSetLocalVpnEnabled(true)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (vpnRunning) GoldWarm else DeepEmerald
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("local_vpn_toggle_button")
                    ) {
                        Text(
                            text = if (vpnRunning) "Pause Local DNS Shield" else "Activate Local DNS Shield",
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 2. Grayscale & Dopamine Detox Veil
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderLight),
                shadowElevation = 1.dp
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dopamine Detox Screen Veil",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = InkPrimary
                            )
                            Text(
                                text = "Dulls addictive screen colors outside Attar Prohori to curb scrolling",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        Switch(
                            checked = settings.detoxVeilEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateDetoxVeil(
                                    enabled,
                                    settings.detoxVeilScheduled,
                                    settings.detoxVeilStartMinute,
                                    settings.detoxVeilEndMinute,
                                    settings.detoxVeilIntensity
                                )
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = DeepEmerald),
                            modifier = Modifier.testTag("detox_veil_switch")
                        )
                    }

                    Text(
                        text = "Veil Intensity: ${(settings.detoxVeilIntensity * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = DeepEmerald
                    )
                    Slider(
                        value = settings.detoxVeilIntensity,
                        onValueChange = { v ->
                            onUpdateDetoxVeil(
                                settings.detoxVeilEnabled,
                                settings.detoxVeilScheduled,
                                settings.detoxVeilStartMinute,
                                settings.detoxVeilEndMinute,
                                v
                            )
                        },
                        valueRange = 0.18f..0.75f,
                        colors = SliderDefaults.colors(thumbColor = DeepEmerald, activeTrackColor = DeepEmerald),
                        modifier = Modifier.testTag("detox_veil_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Schedule Only (${formatMinute(settings.detoxVeilStartMinute)} – ${formatMinute(settings.detoxVeilEndMinute)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = settings.detoxVeilScheduled,
                            onCheckedChange = { sched ->
                                onUpdateDetoxVeil(
                                    settings.detoxVeilEnabled,
                                    sched,
                                    settings.detoxVeilStartMinute,
                                    settings.detoxVeilEndMinute,
                                    settings.detoxVeilIntensity
                                )
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = DeepEmerald),
                            modifier = Modifier.testTag("detox_veil_schedule_switch")
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("detox_accessibility_shortcut")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open System Color / Accessibility Settings", color = InkPrimary)
                    }
                }
            }

            // 3. Posture & Motion Scroll Guard
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderLight),
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = "Posture Guard", tint = GoldWarm)
                        Column {
                            Text(
                                text = "Posture & Motion Scroll Guard",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = InkPrimary
                            )
                            Text(
                                text = "Uses on-device accelerometer only while screen is awake to warn on lying-down or walking scrolling.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = settings.postureGuardEnabled,
                        onCheckedChange = onSetPostureGuardEnabled,
                        colors = SwitchDefaults.colors(checkedTrackColor = DeepEmerald),
                        modifier = Modifier.testTag("posture_guard_switch")
                    )
                }
            }

            // 4. 4-7-8 Breathing Impulse Friction + Interactive Trainer
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.45f)),
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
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
                            Icon(Icons.Rounded.Lock, contentDescription = "Breathing Friction", tint = DeepEmerald)
                            Column {
                                Text(
                                    text = "4-7-8 Breathing App Friction",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = InkPrimary
                                )
                                Text(
                                    text = "Inserts a 10s mindful breathing pause before opening YouTube, Social & Browsers",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                        Switch(
                            checked = settings.breathingFrictionEnabled,
                            onCheckedChange = onSetBreathingFrictionEnabled,
                            colors = SwitchDefaults.colors(checkedTrackColor = DeepEmerald),
                            modifier = Modifier.testTag("breathing_friction_switch")
                        )
                    }

                    // Live Interactive 4-7-8 Trainer Circle
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceSoft,
                        border = BorderStroke(1.dp, BorderLight)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "4-7-8 CALM URGE-SURFING PACER",
                                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp, fontWeight = FontWeight.Bold),
                                color = DeepEmerald
                            )
                            Box(
                                modifier = Modifier.size(164.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val maxR = size.minDimension / 2f - 8f
                                    drawCircle(
                                        color = Color(0xFF04523A).copy(alpha = 0.14f),
                                        radius = maxR
                                    )
                                    drawCircle(
                                        color = Color(0xFF04523A).copy(alpha = 0.24f),
                                        radius = maxR * animatedRadiusFraction
                                    )
                                    drawCircle(
                                        color = Color(0xFFF59E0B),
                                        radius = maxR * animatedRadiusFraction,
                                        style = Stroke(width = 4f)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (breathTrainerRunning) breathState.phase.label else "Ready",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = DeepEmerald
                                    )
                                    Text(
                                        text = if (breathTrainerRunning) "${breathState.phaseSecondRemaining}s" else "4 • 7 • 8",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                }
                            }
                            Text(
                                text = if (breathTrainerRunning) {
                                    "${breathState.phase.instruction} (Cycles completed: ${breathState.completedCycles})"
                                } else {
                                    "Tap Start to ride out urges with calming 4s Inhale / 7s Hold / 8s Exhale."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { breathTrainerRunning = !breathTrainerRunning },
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("breath_pacer_toggle")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = PureWhite)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (breathTrainerRunning) "Pause" else "Start 4-7-8",
                                        color = PureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        breathTrainerRunning = false
                                        breathElapsedSec = 0
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 48.dp)
                                        .testTag("breath_pacer_reset")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset Pacer", tint = InkPrimary)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun formatMinute(minOfDay: Int): String {
    val safe = minOfDay.coerceIn(0, 1439)
    val h24 = safe / 60
    val m = safe % 60
    val amPm = if (h24 < 12) "AM" else "PM"
    val h12 = when {
        h24 == 0 -> 12
        h24 > 12 -> h24 - 12
        else -> h24
    }
    return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
}
