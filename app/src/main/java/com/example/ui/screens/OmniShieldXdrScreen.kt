package com.example.ui.screens

import android.app.Activity
import android.net.VpnService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.protection.LocalShieldVpnService
import com.example.xdr.AndroidFileSecurityScanner
import com.example.xdr.OmniShieldAndroidBridge
import com.example.xdr.OmniShieldFeedSyncManager
import com.example.xdr.OmniShieldSoarSyncRepository
import com.example.xdr.SensitiveAppPermissionInfo
import com.omnishield.xdr.bridge.DeviceHealthReport
import com.omnishield.xdr.bridge.OmniShieldPolicyEngine
import com.soldier.omnishield.core.RansomwareCanarySpec
import com.soldier.omnishield.core.Sha256MalwareAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OmniShieldXdrScreen(
    dailyFocusProgress: Float,
    customBlockedDomains: Set<String>,
    onOpenFocusMode: () -> Unit,
    onOpenStudyLock: () -> Unit,
    onOpenProtection: () -> Unit,
    onOpenAppBlock: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bridge = remember(context) { OmniShieldAndroidBridge(context.applicationContext) }
    val soarRepo = remember(context) { OmniShieldSoarSyncRepository(context.applicationContext) }
    var prefsState by remember { mutableStateOf(bridge.loadState()) }
    var healthReport by remember { mutableStateOf<DeviceHealthReport?>(null) }
    var sensitiveApps by remember { mutableStateOf<List<SensitiveAppPermissionInfo>>(emptyList()) }
    var scanNonce by remember { mutableStateOf(0) }
    var fileScanReport by remember { mutableStateOf<Sha256MalwareAnalyzer.FileScanReport?>(null) }
    var isScanningFile by remember { mutableStateOf(false) }
    var fileScanError by remember { mutableStateOf<String?>(null) }
    var canaryResult by remember { mutableStateOf<RansomwareCanarySpec.CanaryAuditResult?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isScanningFile = true
                fileScanError = null
                AndroidFileSecurityScanner.scanContentUri(context.applicationContext, uri)
                    .onSuccess { fileScanReport = it }
                    .onFailure { fileScanError = it.message ?: "Unable to scan file." }
                isScanningFile = false
            }
        }
    }

    val vpnRunning by LocalShieldVpnService.isRunningFlow.collectAsStateWithLifecycle()
    val feedStatus by OmniShieldFeedSyncManager.feedStatus.collectAsStateWithLifecycle()
    val liveTelemetry by OmniShieldFeedSyncManager.liveTelemetry.collectAsStateWithLifecycle()
    val soarState by soarRepo.state.collectAsStateWithLifecycle()

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            LocalShieldVpnService.start(context.applicationContext)
        }
    }

    val startOrStopVpn: () -> Unit = {
        if (vpnRunning) {
            LocalShieldVpnService.stop(context.applicationContext)
        } else {
            val prepIntent = VpnService.prepare(context)
            if (prepIntent != null) {
                vpnPermissionLauncher.launch(prepIntent)
            } else {
                LocalShieldVpnService.start(context.applicationContext)
            }
        }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            OmniShieldFeedSyncManager.ensureCacheLoaded(context.applicationContext)
        }
        val audit = AndroidFileSecurityScanner.auditCanaryTraps(context.applicationContext)
        canaryResult = audit
        if (audit.triggerAlertAndKillSwitch && !prefsState.networkKillSwitch) {
            bridge.updateToggle(OmniShieldAndroidBridge.KEY_NETWORK_KILL_SWITCH, true)
            prefsState = prefsState.copy(networkKillSwitch = true)
        }
    }

    DisposableEffect(soarRepo) {
        soarRepo.startObserving { remoteKill ->
            if (remoteKill != prefsState.networkKillSwitch) {
                bridge.updateToggle(OmniShieldAndroidBridge.KEY_NETWORK_KILL_SWITCH, remoteKill)
                prefsState = prefsState.copy(networkKillSwitch = remoteKill)
            }
        }
        onDispose { soarRepo.stopObserving() }
    }

    LaunchedEffect(scanNonce) {
        withContext(Dispatchers.IO) {
            healthReport = bridge.checkDeviceIntegrity()
            sensitiveApps = bridge.auditSensitivePermissionApps(limit = 12)
        }
    }

    val report = healthReport

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "OmniShield XDR",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Command Center • Productivity OS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("xdr_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { scanNonce++ },
                        modifier = Modifier.testTag("xdr_rescan_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Re-scan device integrity"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Dark-First Dual-Ring Command Center Hero
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = XdrObsidian,
                        border = BorderStroke(1.dp, XdrEmerald.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF0E1B2A), XdrObsidian)
                                    )
                                )
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            DualRingCommandGauge(
                                safetyScore = report?.safetyScore ?: 0,
                                focusProgress = dailyFocusProgress
                            )
                            Text(
                                text = "Outer: Device Safety • Inner: Daily Focus (${(dailyFocusProgress.coerceIn(0f, 1f) * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCBD5E1)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                XdrMiniStat(
                                    label = "Profile",
                                    value = prefsState.activeProfile.label,
                                    accent = XdrIndigo,
                                    modifier = Modifier.weight(1f)
                                )
                                XdrMiniStat(
                                    label = "DNS",
                                    value = if (report?.isDnsEncrypted == true) "Encrypted" else "Unset",
                                    accent = if (report?.isDnsEncrypted == true) XdrEmerald else XdrAmber,
                                    modifier = Modifier.weight(1f)
                                )
                                XdrMiniStat(
                                    label = "Risk Apps",
                                    value = "${report?.suspiciousApps?.size ?: 0}",
                                    accent = if ((report?.suspiciousApps?.size ?: 0) == 0) XdrEmerald else XdrCrimson,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // 1b. 3-Step Zero-Friction Guided Onboarding (first run)
                if (!prefsState.onboardingCompleted) {
                    item {
                        OmniShieldOnboardingCard(
                            selectedProfile = prefsState.activeProfile,
                            vpnRunning = vpnRunning,
                            safetyScore = report?.safetyScore ?: 0,
                            onSelectProfile = { profile ->
                                bridge.applySecurityProfile(profile)
                                prefsState = prefsState.copy(activeProfile = profile)
                            },
                            onRequestVpnStart = {
                                if (!vpnRunning) startOrStopVpn()
                            },
                            onRunScan = { scanNonce++ },
                            onComplete = {
                                bridge.updateToggle(OmniShieldAndroidBridge.KEY_ONBOARDING_DONE, true)
                                prefsState = prefsState.copy(onboardingCompleted = true)
                            }
                        )
                    }
                }

                // 2. Context-Aware One-Tap Profile Strip
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Context-Aware Profiles",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        ContextProfileStrip(
                            activeProfile = prefsState.activeProfile,
                            onSelectProfile = { profile ->
                                bridge.applySecurityProfile(profile)
                                prefsState = prefsState.copy(activeProfile = profile)
                            }
                        )
                        Text(
                            text = prefsState.activeProfile.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 2b. Live DNS Firewall & Public Threat Feed Sync
                item {
                    OmniShieldThreatFeedCard(
                        vpnRunning = vpnRunning,
                        feedStatus = feedStatus,
                        telemetry = liveTelemetry,
                        onToggleVpn = startOrStopVpn,
                        onSyncFeed = { feed ->
                            scope.launch {
                                OmniShieldFeedSyncManager.syncFeed(context.applicationContext, feed)
                            }
                        },
                        onClearCache = {
                            OmniShieldFeedSyncManager.clearLocalCache(context.applicationContext)
                        }
                    )
                }

                // 2c. Multi-Device Cloud SOAR Control Panel
                item {
                    OmniShieldSoarDevicesCard(
                        soarState = soarState,
                        localKillSwitch = prefsState.networkKillSwitch,
                        onLocalKillSwitchChanged = { enabled ->
                            bridge.updateToggle(OmniShieldAndroidBridge.KEY_NETWORK_KILL_SWITCH, enabled)
                            prefsState = prefsState.copy(networkKillSwitch = enabled)
                            if (enabled && !vpnRunning) {
                                startOrStopVpn()
                            }
                        },
                        onSyncCurrentDevice = {
                            soarRepo.registerOrHeartbeatCurrentDevice(
                                activeProfile = prefsState.activeProfile,
                                networkKillSwitch = prefsState.networkKillSwitch,
                                focusLockActive = dailyFocusProgress > 0f,
                                safetyScore = report?.safetyScore ?: 0
                            )
                        },
                        onSendKillSwitch = { device, enable ->
                            soarRepo.sendRemotePolicy(device.deviceId, networkKillSwitch = enable)
                        },
                        onSendFocusLock = { device, enable ->
                            soarRepo.sendRemotePolicy(device.deviceId, focusLockActive = enable)
                        }
                    )
                }

                // 3. Real On-Device Hardening & Vulnerability Audit
                item {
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
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Security, contentDescription = "Audit", tint = XdrEmerald)
                                Text(
                                    text = "Device Hardening Audit (Live)",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            AuditRow(
                                label = "Security Patch Level",
                                value = report?.securityPatchLevel ?: "Scanning...",
                                ok = report != null
                            )
                            AuditRow(
                                label = "Private DNS Encryption",
                                value = report?.dnsModeLabel ?: "Scanning...",
                                ok = report?.isDnsEncrypted == true
                            )
                            AuditRow(
                                label = "USB Debugging (ADB)",
                                value = if (report?.isAdbDebuggingEnabled == true) "Enabled (Risk)" else "Disabled",
                                ok = report?.isAdbDebuggingEnabled != true
                            )
                            AuditRow(
                                label = "Root / Tamper Indicators",
                                value = if (report?.isRootedOrJailbroken == true) "Detected" else "None Found",
                                ok = report?.isRootedOrJailbroken != true
                            )
                            AuditRow(
                                label = "Active VPN Transport",
                                value = if (report?.isVpnActive == true) "Active" else "Not Active",
                                ok = report?.isVpnActive == true || report?.isDnsEncrypted == true
                            )
                        }
                    }
                }

                // 4. Six-Layer Shield Controls
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "6-Layer XDR Policy Toggles",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            XdrToggleRow(
                                title = "Layer 1 • AI Anomaly Guard",
                                subtitle = "Flag outbound traffic scoring > 0.85",
                                checked = prefsState.anomalyGuardEnabled,
                                testTag = "xdr_toggle_anomaly",
                                onCheckedChange = {
                                    bridge.updateToggle(OmniShieldAndroidBridge.KEY_ANOMALY, it)
                                    prefsState = prefsState.copy(anomalyGuardEnabled = it)
                                }
                            )
                            XdrToggleRow(
                                title = "Layer 2 • Ransomware Heuristics",
                                subtitle = "Policy threshold: >10 rapid edits / 5s",
                                checked = prefsState.ransomwareHeuristicEnabled,
                                testTag = "xdr_toggle_ransomware",
                                onCheckedChange = {
                                    bridge.updateToggle(OmniShieldAndroidBridge.KEY_RANSOMWARE, it)
                                    prefsState = prefsState.copy(ransomwareHeuristicEnabled = it)
                                }
                            )
                            XdrToggleRow(
                                title = "Layer 4 • Sensor & Privacy Guard",
                                subtitle = "Highlight apps holding Camera/Mic/Overlay",
                                checked = prefsState.sensorGuardEnabled,
                                testTag = "xdr_toggle_sensor",
                                onCheckedChange = {
                                    bridge.updateToggle(OmniShieldAndroidBridge.KEY_SENSOR, it)
                                    prefsState = prefsState.copy(sensorGuardEnabled = it)
                                }
                            )
                            XdrToggleRow(
                                title = "Layer 6 • SOAR Remote Lock Ready",
                                subtitle = "Marks this device ready for cloud policy sync",
                                checked = prefsState.soarRemoteLockArmed,
                                testTag = "xdr_toggle_soar",
                                onCheckedChange = {
                                    bridge.updateToggle(OmniShieldAndroidBridge.KEY_SOAR_ARMED, it)
                                    prefsState = prefsState.copy(soarRemoteLockArmed = it)
                                }
                            )
                        }
                    }
                }

                // 5. Real Sensitive Permission Auditor
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Installed App Permission Auditor",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            if (sensitiveApps.isEmpty()) {
                                Text(
                                    text = "No third-party apps holding multiple sensitive permissions were returned by Android.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                sensitiveApps.take(6).forEach { app ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = app.appLabel,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = app.permissions.joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "${app.permissions.size}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (app.permissions.size >= 3) XdrCrimson else XdrAmber
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. Real File / APK SHA-256 Malware Scanner
                item {
                    OmniShieldRealFileScannerCard(
                        scanReport = fileScanReport,
                        isScanning = isScanningFile,
                        errorText = fileScanError,
                        onPickFileToScan = {
                            filePickerLauncher.launch(arrayOf("*/*"))
                        }
                    )
                }

                // 6b. Real Ransomware Canary Trap Guard
                item {
                    OmniShieldCanaryTrapCard(
                        canaryResult = canaryResult,
                        onDeploy = {
                            scope.launch {
                                canaryResult = AndroidFileSecurityScanner.deployCanaryTraps(context.applicationContext)
                            }
                        },
                        onVerify = {
                            scope.launch {
                                val res = AndroidFileSecurityScanner.auditCanaryTraps(context.applicationContext)
                                canaryResult = res
                                if (res.triggerAlertAndKillSwitch) {
                                    bridge.updateToggle(OmniShieldAndroidBridge.KEY_NETWORK_KILL_SWITCH, true)
                                    prefsState = prefsState.copy(networkKillSwitch = true)
                                }
                            }
                        }
                    )
                }

                // 7. Quick Links to Existing SOLDIER Productivity OS Modules
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Productivity & Enforcement Links",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenFocusMode,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("xdr_open_focus")
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Focus Mode", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenProtection,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("xdr_open_dns")
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("DNS Guard", maxLines = 1)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenStudyLock,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("xdr_open_study")
                            ) {
                                Text("Study Lock", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenAppBlock,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("xdr_open_app_block")
                            ) {
                                Text("App Block", maxLines = 1)
                            }
                        }
                    }
                }

                // 8. Honest KMP Cross-Platform Bridge Matrix
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "KMP Cross-Platform Bridge Matrix",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            OmniShieldPolicyEngine.PLATFORM_BRIDGE_MATRIX.forEach { spec ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = spec.platform,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = if (spec.isActiveHere) "ACTIVE" else "CI BUILT",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (spec.isActiveHere) XdrEmerald else XdrIndigo
                                        )
                                    }
                                    Text(
                                        text = "${spec.nativeApi} • ${spec.implementationLanguage}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
private fun XdrMiniStat(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = XdrCardDark,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AuditRow(label: String, value: String, ok: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                contentDescription = if (ok) "Healthy" else "Attention needed",
                tint = if (ok) XdrEmerald else XdrAmber,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun XdrToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
