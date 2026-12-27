package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.xdr.OmniShieldFeedStatus
import com.example.xdr.OmniShieldLiveTelemetry
import com.example.xdr.SoarDeviceRecord
import com.example.xdr.SoarSyncUiState
import com.omnishield.xdr.bridge.OmniShieldBlocklistParser
import com.omnishield.xdr.bridge.SecurityProfile
import java.text.DateFormat
import java.util.Date

/**
 * 3-Step Zero-Friction Guided Onboarding from the OmniShield XDR blueprint:
 * (1) Select Goal -> (2) Grant Local DNS VPN Permission -> (3) Run Scan & Activate Shield
 */
@Composable
fun OmniShieldOnboardingCard(
    selectedProfile: SecurityProfile,
    vpnRunning: Boolean,
    safetyScore: Int,
    onSelectProfile: (SecurityProfile) -> Unit,
    onRequestVpnStart: () -> Unit,
    onRunScan: () -> Unit,
    onComplete: () -> Unit
) {
    var step by remember { mutableIntStateOf(1) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = XdrObsidian,
        border = BorderStroke(1.dp, XdrIndigo.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("xdr_onboarding_card")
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
                    text = "Quick Setup • Step $step of 3",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                TextButton(
                    onClick = onComplete,
                    modifier = Modifier.testTag("xdr_onboarding_skip")
                ) {
                    Text("Skip", color = Color(0xFF94A3B8))
                }
            }

            LinearProgressIndicator(
                progress = { step / 3f },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = XdrEmerald,
                trackColor = Color.White.copy(alpha = 0.12f)
            )

            when (step) {
                1 -> {
                    Text(
                        text = "1. Choose your protection goal",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFE2E8F0)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            SecurityProfile.AUTOPILOT,
                            SecurityProfile.DEEP_WORK,
                            SecurityProfile.BANKING_LOCK
                        ).forEach { profile ->
                            FilterChip(
                                selected = selectedProfile == profile,
                                onClick = { onSelectProfile(profile) },
                                label = { Text(profile.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(48.dp)
                                    .testTag("xdr_onboard_goal_${profile.code}")
                            )
                        }
                    }
                    Button(
                        onClick = { step = 2 },
                        colors = ButtonDefaults.buttonColors(containerColor = XdrIndigo, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("xdr_onboard_next_1")
                    ) {
                        Text("Next: Enable DNS Firewall")
                    }
                }
                2 -> {
                    Text(
                        text = "2. Turn on On-Device DNS Firewall",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFE2E8F0)
                    )
                    Text(
                        text = "Uses Android's local VpnService to block malware feeds, ads, and Shorts/Reels domains directly on this phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                    OutlinedButton(
                        onClick = onRequestVpnStart,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("xdr_onboard_vpn_btn")
                    ) {
                        Icon(
                            imageVector = if (vpnRunning) Icons.Rounded.CheckCircle else Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (vpnRunning) XdrEmerald else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = if (vpnRunning) "DNS Firewall Active" else "Grant & Start DNS Firewall",
                            color = if (vpnRunning) XdrEmerald else Color.White
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { step = 1 },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Back", color = Color.White) }
                        Button(
                            onClick = {
                                onRunScan()
                                step = 3
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = XdrIndigo, contentColor = Color.White),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("xdr_onboard_next_2")
                        ) { Text("Next: Scan") }
                    }
                }
                else -> {
                    Text(
                        text = "3. Integrity Scan Complete • Score $safetyScore/100",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = XdrEmerald
                    )
                    Text(
                        text = "Your profile (${selectedProfile.label}) is active. Sync public blocklists below to enforce thousands of threat domains offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )
                    Button(
                        onClick = onComplete,
                        colors = ButtonDefaults.buttonColors(containerColor = XdrEmerald, contentColor = XdrObsidian),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("xdr_onboard_finish")
                    ) {
                        Text("Activate Command Center", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Real HTTPS Public Blocklist Sync + Live DNS Firewall Telemetry from LocalShieldVpnService.
 */
@Composable
fun OmniShieldThreatFeedCard(
    vpnRunning: Boolean,
    feedStatus: OmniShieldFeedStatus,
    telemetry: OmniShieldLiveTelemetry,
    onToggleVpn: () -> Unit,
    onSyncFeed: (OmniShieldBlocklistParser.ThreatFeedSource) -> Unit,
    onClearCache: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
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
                        text = "Live DNS Firewall & Threat Feeds",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = if (vpnRunning) "Active on 10.8.8.2 • Real-time enforcement" else "Paused • Tap Start Shield to enforce",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (vpnRunning) XdrEmerald else XdrAmber
                    )
                }
                Button(
                    onClick = onToggleVpn,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (vpnRunning) XdrCrimson else XdrEmerald,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.height(48.dp).testTag("xdr_master_vpn_button")
                ) {
                    Icon(
                        imageVector = if (vpnRunning) Icons.Rounded.Close else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(if (vpnRunning) "Stop" else "Start")
                }
            }

            // Real telemetry counters directly from LocalShieldVpnService
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryPill("Synced Rules", "${feedStatus.syncedDomainCount}", XdrIndigo, Modifier.weight(1f))
                TelemetryPill("DNS Checked", "${telemetry.evaluatedDnsCount}", XdrEmerald, Modifier.weight(1f))
                TelemetryPill("Blocked", "${telemetry.blockedDnsCount}", XdrCrimson, Modifier.weight(1f))
            }

            val syncText = if (feedStatus.lastSyncedAtMillis > 0L) {
                val fmt = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                "${feedStatus.lastSourceName} • ${fmt.format(Date(feedStatus.lastSyncedAtMillis))}"
            } else {
                feedStatus.lastSourceName
            }
            Text(
                text = "Feed: $syncText",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            feedStatus.lastError?.let { err ->
                Text(
                    text = "Sync error: $err",
                    style = MaterialTheme.typography.labelSmall,
                    color = XdrCrimson
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OmniShieldBlocklistParser.PUBLIC_FEEDS.forEach { feed ->
                    OutlinedButton(
                        onClick = { onSyncFeed(feed) },
                        enabled = !feedStatus.isSyncing,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("xdr_sync_${feed.id}")
                    ) {
                        if (feedStatus.isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                text = feed.name.substringBefore(" "),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (feedStatus.syncedDomainCount > 0 || telemetry.blockedDnsCount > 0L) {
                OutlinedButton(
                    onClick = onClearCache,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("xdr_clear_feed_cache")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Clear Local XDR Cache")
                }
            }

            if (telemetry.recentBlockedEntries.isNotEmpty()) {
                Text(
                    text = "Recent Blocked DNS Queries",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                telemetry.recentBlockedEntries.take(5).forEach { entry ->
                    Text(
                        text = "• $entry",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Multi-Device Cloud SOAR Control Panel backed by Firestore `users/{uid}/xdr_devices/{deviceId}`.
 */
@Composable
fun OmniShieldSoarDevicesCard(
    soarState: SoarSyncUiState,
    localKillSwitch: Boolean,
    onLocalKillSwitchChanged: (Boolean) -> Unit,
    onSyncCurrentDevice: () -> Unit,
    onSendKillSwitch: (SoarDeviceRecord, Boolean) -> Unit,
    onSendFocusLock: (SoarDeviceRecord, Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = XdrIndigo)
                    Column {
                        Text(
                            text = "Multi-Device Cloud SOAR",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = soarState.statusMessage ?: "Syncs active profile & kill-switch across signed-in devices",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
            }

            // Local Network Kill-Switch (enforced directly in LocalShieldVpnService)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "DNS Network Kill-Switch",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (localKillSwitch) XdrCrimson else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Blocks non-essential DNS queries via LocalShieldVpnService (keeps Google/SOAR reachable).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = localKillSwitch,
                    onCheckedChange = onLocalKillSwitchChanged,
                    modifier = Modifier.testTag("xdr_local_kill_switch")
                )
            }

            soarState.errorMessage?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelSmall,
                    color = XdrAmber
                )
            }

            Button(
                onClick = onSyncCurrentDevice,
                enabled = soarState.isSignedIn,
                colors = ButtonDefaults.buttonColors(containerColor = XdrIndigo, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("xdr_soar_register_device")
            ) {
                Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    if (soarState.isSignedIn) "Register & Sync This Device" else "Sign In Required for Cloud SOAR"
                )
            }

            soarState.devices.forEach { device ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (device.networkKillSwitch) XdrCrimson.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (device.isCurrentDevice) "${device.deviceName} (This Device)" else device.deviceName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${device.platform} • ${device.activeProfile.label} • Score ${device.safetyScore} • v${device.appVersion}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSendKillSwitch(device, !device.networkKillSwitch) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(
                                    text = if (device.networkKillSwitch) "Unlock Net" else "Kill-Switch",
                                    color = if (device.networkKillSwitch) XdrEmerald else XdrCrimson,
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = { onSendFocusLock(device, !device.focusLockActive) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text(
                                    text = if (device.focusLockActive) "End Focus" else "Focus Lock",
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
