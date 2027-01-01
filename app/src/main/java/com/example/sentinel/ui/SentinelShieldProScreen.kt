package com.example.sentinel.ui

import android.app.Activity
import android.content.Context
import android.net.VpnService
import android.net.TrafficStats
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.protection.LocalShieldVpnService
import com.example.sentinel.AnomalyVerdict
import com.example.sentinel.ClipboardScanResult
import com.example.sentinel.LanAuditReport
import com.example.sentinel.SentinelBehavioralAi
import com.example.sentinel.SentinelClipboardGuard
import com.example.sentinel.SentinelDnsFirewall
import com.example.sentinel.SentinelLanGuard
import com.example.sentinel.SentinelPermissionAuditor
import com.example.sentinel.SpywareAuditSnapshot
import com.example.sentinel.TelemetryEvent
import com.example.ui.components.RadarSweepCanvas
import com.example.ui.theme.TacticalCyberSanctuary
import com.example.xdr.OmniShieldAndroidBridge
import com.example.xdr.SensitiveAppPermissionInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class SentinelTab(val label: String) {
    DASHBOARD("Dashboard"),
    FIREWALL_AI("Firewall & AI"),
    SCAN_EXIF("Scan & EXIF"),
    PRIVACY_LAN("Privacy & LAN")
}

private data class SentinelAuditRefreshResult(
    val audit: SpywareAuditSnapshot,
    val lan: LanAuditReport,
    val apps: List<SensitiveAppPermissionInfo>,
    val verdict: AnomalyVerdict,
    val riskScore: Int,
    val txBytes: Long,
    val rxBytes: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SentinelShieldProScreen(
    customBlockedDomains: Set<String> = emptySet(),
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { context.getSharedPreferences("sentinel_shield_pro", Context.MODE_PRIVATE) }
    val bridge = remember(context) { OmniShieldAndroidBridge(context.applicationContext) }
    val userBlockedDomains = remember(prefs) {
        prefs.getStringSet("user_blocked_domains", emptySet()).orEmpty().toSet()
    }
    val firewall = remember(customBlockedDomains, userBlockedDomains) {
        SentinelDnsFirewall(SentinelDnsFirewall.DEFAULT_BLOCKED_DOMAINS + customBlockedDomains + userBlockedDomains)
    }
    val behavioralAi = remember { SentinelBehavioralAi() }

    var activeTab by remember { mutableStateOf(SentinelTab.DASHBOARD) }
    var lockdownActive by remember { mutableStateOf(prefs.getBoolean("lockdown_shield", false)) }
    var autoClipboardClear by remember { mutableStateOf(prefs.getBoolean("auto_clipboard_30s", true)) }
    var clipboardCountdown by remember { mutableIntStateOf(0) }
    var clipboardScan by remember { mutableStateOf<ClipboardScanResult?>(null) }
    var refreshNonce by remember { mutableIntStateOf(0) }
    var spywareAudit by remember { mutableStateOf<SpywareAuditSnapshot?>(null) }
    var lanReport by remember { mutableStateOf<LanAuditReport?>(null) }
    var installedApps by remember { mutableStateOf<List<SensitiveAppPermissionInfo>>(emptyList()) }
    var quarantinedSet by remember {
        val persisted = prefs.getStringSet("quarantined_packages", emptySet()).orEmpty()
        persisted.forEach { firewall.setAppQuarantined(it, true) }
        mutableStateOf(firewall.quarantinedPackages())
    }
    var blockedCount by remember { mutableStateOf(0L) }
    var liveRiskScore by remember { mutableIntStateOf(12) }
    var latestAiVerdict by remember { mutableStateOf<AnomalyVerdict?>(null) }
    var checkedHardeningIds by remember {
        mutableStateOf(prefs.getStringSet("manual_hardening_ids", emptySet()).orEmpty())
    }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var activeScanBurst by remember { mutableStateOf(false) }
    var prevTxBytes by remember { mutableStateOf(-1L) }
    var prevRxBytes by remember { mutableStateOf(-1L) }

    LaunchedEffect(refreshNonce) {
        activeScanBurst = true
        delay(2800L)
        activeScanBurst = false
    }

    BackHandler(enabled = activeTab != SentinelTab.DASHBOARD) {
        activeTab = SentinelTab.DASHBOARD
    }

    val vpnRunning by LocalShieldVpnService.isRunningFlow.collectAsStateWithLifecycle()
    val vpnLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            LocalShieldVpnService.start(context.applicationContext)
        }
    }

    val toggleLockdown: (Boolean) -> Unit = { enable ->
        lockdownActive = enable
        prefs.edit().putBoolean("lockdown_shield", enable).apply()
        if (enable) {
            if (!vpnRunning) {
                val prep = VpnService.prepare(context)
                if (prep != null) vpnLauncher.launch(prep)
                else LocalShieldVpnService.start(context.applicationContext)
            } else {
                LocalShieldVpnService.notifyPolicyChanged(context.applicationContext)
            }
        } else if (vpnRunning) {
            LocalShieldVpnService.stop(context.applicationContext)
        }
        statusBanner = if (enable) {
            "LOCKDOWN SHIELD engaged — strict DNS & high-risk TLD blocking active."
        } else {
            "Lockdown Shield disengaged — local DNS VPN stopped."
        }
    }

    // Real 30-second clipboard auto-clear timer
    LaunchedEffect(clipboardCountdown) {
        if (clipboardCountdown > 0) {
            delay(1_000L)
            clipboardCountdown--
            if (clipboardCountdown == 0 && autoClipboardClear) {
                SentinelClipboardGuard.clearClipboardNow(context.applicationContext)
                clipboardScan = null
                statusBanner = "Clipboard cleared automatically after 30s."
            }
        }
    }

    LaunchedEffect(refreshNonce) {
        val lastTx = prevTxBytes
        val lastRx = prevRxBytes
        val snapshot = withContext(Dispatchers.IO) {
            val audit = SentinelPermissionAuditor.runAndroidAudit(context.applicationContext)
            val lan = SentinelLanGuard.auditCurrentNetwork(context.applicationContext)
            val apps = bridge.auditSensitivePermissionApps(limit = 16)
            val currentTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
            val currentRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
            val deltaTx = if (lastTx >= 0L && currentTx >= lastTx) currentTx - lastTx else 0L
            val deltaRx = if (lastRx >= 0L && currentRx >= lastRx) currentRx - lastRx else 0L
            val verdict = behavioralAi.evaluateAndLearn(
                TelemetryEvent(
                    appId = context.packageName,
                    timestampMillis = System.currentTimeMillis(),
                    bytesUploaded = deltaTx,
                    bytesDownloaded = deltaRx,
                    destinationIpEntropy = if (lan.isCaptivePortal) 4.4 else 1.8,
                    isBackground = false,
                    sensitiveApiFlag = if (audit.enabledAccessibilityCount > 1) SentinelBehavioralAi.FLAG_ACCESSIBILITY else 0
                )
            )
            var baseRisk = verdict.riskScore
            if (audit.adbEnabled) baseRisk += 14
            if (lan.isCaptivePortal) baseRisk += 20
            if (lan.duplicateMacIps.isNotEmpty()) baseRisk += 35
            SentinelAuditRefreshResult(
                audit = audit,
                lan = lan,
                apps = apps,
                verdict = verdict,
                riskScore = baseRisk.coerceIn(0, 100),
                txBytes = currentTx,
                rxBytes = currentRx
            )
        }
        prevTxBytes = snapshot.txBytes
        prevRxBytes = snapshot.rxBytes
        spywareAudit = snapshot.audit
        lanReport = snapshot.lan
        installedApps = snapshot.apps
        latestAiVerdict = snapshot.verdict
        liveRiskScore = snapshot.riskScore
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Sentinel Shield Pro",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Zero-Day AI • DNS Firewall • Privacy & LAN",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("sentinel_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { refreshNonce++ },
                        modifier = Modifier.testTag("sentinel_refresh_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Re-audit device security")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Navigation Chips
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SentinelTab.entries.forEach { tab ->
                            FilterChip(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                label = { Text(tab.label) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("sentinel_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                statusBanner?.let { msg ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                when (activeTab) {
                    SentinelTab.DASHBOARD -> {
                        item {
                            SentinelHeroGaugeCard(
                                riskScore = liveRiskScore,
                                lockdownActive = lockdownActive,
                                vpnActive = vpnRunning,
                                isScanning = activeScanBurst || vpnRunning,
                                blockedCount = blockedCount,
                                quarantinedCount = quarantinedSet.size,
                                dnsRuleCount = firewall.blockedRuleCount(),
                                onToggleLockdown = toggleLockdown
                            )
                        }
                        item {
                            latestAiVerdict?.let { v ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                            Text("On-Device Zero-Day AI Status", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        }
                                        Text(v.alertMessage, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "Action: ${v.action.name} • Patch: ${SentinelPermissionAuditor.androidPatchSummary()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    refreshNonce++
                                                    statusBanner = "Live security audit refreshed."
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("sentinel_ai_rescan_button")
                                            ) {
                                                Text("Rescan Now", maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = { activeTab = SentinelTab.SCAN_EXIF },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Scan File / URL")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            QuickModuleRow(
                                spywareAudit = spywareAudit,
                                lanReport = lanReport,
                                onOpenTab = { activeTab = it }
                            )
                        }
                    }

                    SentinelTab.FIREWALL_AI -> {
                        item {
                            SentinelFirewallAiTab(
                                firewall = firewall,
                                lockdownActive = lockdownActive,
                                installedApps = installedApps,
                                quarantinedSet = quarantinedSet,
                                onCheckDomain = { blockedCount = firewall.blockedCount() },
                                onAddBlockedDomain = { rawDomain ->
                                    val normalized = rawDomain.trim().lowercase()
                                    if (normalized.contains('.')) {
                                        val nextSet = prefs.getStringSet("user_blocked_domains", emptySet()).orEmpty() + normalized
                                        prefs.edit().putStringSet("user_blocked_domains", nextSet).apply()
                                        LocalShieldVpnService.notifyPolicyChanged(context.applicationContext)
                                        statusBanner = if (vpnRunning) "Blocking $normalized live via DNS Shield." else "Saved rule for $normalized — enable Lockdown VPN to enforce."
                                    }
                                },
                                onToggleQuarantine = { pkg, q ->
                                    firewall.setAppQuarantined(pkg, q)
                                    quarantinedSet = firewall.quarantinedPackages()
                                    prefs.edit().putStringSet("quarantined_packages", quarantinedSet).apply()
                                    blockedCount = firewall.blockedCount()
                                    LocalShieldVpnService.notifyPolicyChanged(context.applicationContext)
                                    statusBanner = when {
                                        q && vpnRunning -> "DNS quarantine active for $pkg."
                                        q -> "Quarantine saved for $pkg — enable Lockdown VPN to enforce."
                                        else -> "Removed quarantine for $pkg."
                                    }
                                },
                                recentAlerts = behavioralAi.recentAlerts()
                            )
                        }
                    }

                    SentinelTab.SCAN_EXIF -> {
                        item {
                            SentinelScanAndExifTab(
                                onStatus = { statusBanner = it }
                            )
                        }
                    }

                    SentinelTab.PRIVACY_LAN -> {
                        item {
                            SentinelPrivacyLanTab(
                                autoClipboardClear = autoClipboardClear,
                                clipboardCountdown = clipboardCountdown,
                                clipboardScan = clipboardScan,
                                onToggleAutoClipboard = { enabled ->
                                    autoClipboardClear = enabled
                                    prefs.edit().putBoolean("auto_clipboard_30s", enabled).apply()
                                },
                                onInspectClipboard = {
                                    val text = SentinelClipboardGuard.readCurrentClipboardText(context.applicationContext)
                                    val res = SentinelClipboardGuard.inspectText(text)
                                    clipboardScan = res
                                    if (res.isSensitive && autoClipboardClear) {
                                        clipboardCountdown = 30
                                        statusBanner = "Sensitive text detected (${res.categories.joinToString()}) — auto-clearing in 30s!"
                                    } else {
                                        statusBanner = if (res.isSensitive) "Sensitive text detected on clipboard." else "Clipboard looks safe."
                                    }
                                },
                                onClearClipboardNow = {
                                    SentinelClipboardGuard.clearClipboardNow(context.applicationContext)
                                    clipboardCountdown = 0
                                    clipboardScan = null
                                    statusBanner = "Clipboard cleared immediately."
                                },
                                lanReport = lanReport,
                                spywareAudit = spywareAudit,
                                checkedManualIds = checkedHardeningIds,
                                onToggleManualCheck = { id ->
                                    val next = if (id in checkedHardeningIds) checkedHardeningIds - id else checkedHardeningIds + id
                                    checkedHardeningIds = next
                                    prefs.edit().putStringSet("manual_hardening_ids", next).apply()
                                },
                                onRescanLan = {
                                    scope.launch {
                                        lanReport = withContext(Dispatchers.IO) {
                                            SentinelLanGuard.auditCurrentNetwork(context.applicationContext)
                                        }
                                        statusBanner = "LAN security check updated."
                                    }
                                }
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(28.dp)) }
            }
        }
    }
}

@Composable
private fun SentinelHeroGaugeCard(
    riskScore: Int,
    lockdownActive: Boolean,
    vpnActive: Boolean,
    isScanning: Boolean,
    blockedCount: Long,
    quarantinedCount: Int,
    dnsRuleCount: Int,
    onToggleLockdown: (Boolean) -> Unit
) {
    val gaugeColor = when {
        riskScore >= 80 -> TacticalCyberSanctuary.CrimsonAlert
        riskScore >= 50 -> TacticalCyberSanctuary.TacticalAmber
        else -> TacticalCyberSanctuary.ElectricCyan
    }
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = TacticalCyberSanctuary.SlateGlass,
        border = BorderStroke(1.dp, gaugeColor.copy(alpha = 0.50f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(TacticalCyberSanctuary.DeepSlate, TacticalCyberSanctuary.ObsidianBg)
                    )
                )
        ) {
            RadarSweepCanvas(
                isScanning = isScanning,
                threatAlert = riskScore >= 60,
                accentColor = gaugeColor,
                modifier = Modifier.matchParentSize()
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            Box(modifier = Modifier.size(148.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 14.dp.toPx()
                    val pad = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        color = Color.White.copy(alpha = 0.12f),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = gaugeColor,
                        startAngle = 135f,
                        sweepAngle = 270f * (riskScore.coerceIn(0, 100) / 100f),
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$riskScore",
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = gaugeColor
                    )
                    Text(
                        text = "AI RISK SCORE",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniDarkMetric("Blocked", "$blockedCount", Modifier.weight(1f))
                MiniDarkMetric("Rules", "$dnsRuleCount", Modifier.weight(1f))
                MiniDarkMetric("Isolated", "$quarantinedCount", Modifier.weight(1f))
                MiniDarkMetric("DNS VPN", if (vpnActive) "ON" else "OFF", Modifier.weight(1f))
            }
            Button(
                onClick = { onToggleLockdown(!lockdownActive) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (lockdownActive) Color(0xFFDC2626) else Color(0xFF059669),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sentinel_lockdown_toggle_button")
            ) {
                Icon(
                    if (lockdownActive) Icons.Rounded.Lock else Icons.Rounded.Shield,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (lockdownActive) "LOCKDOWN SHIELD: ACTIVE (Tap to Relax)" else "ACTIVATE LOCKDOWN SHIELD",
                    fontWeight = FontWeight.Bold
                )
            }
            }
        }
    }
}

@Composable
private fun MiniDarkMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.08f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f), maxLines = 1)
        }
    }
}

@Composable
private fun QuickModuleRow(
    spywareAudit: SpywareAuditSnapshot?,
    lanReport: LanAuditReport?,
    onOpenTab: (SentinelTab) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            onClick = { onOpenTab(SentinelTab.PRIVACY_LAN) },
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Spyware Audit", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                Text(
                    "Acc: ${spywareAudit?.enabledAccessibilityCount ?: 0} • Notif: ${spywareAudit?.enabledNotificationListenerCount ?: 0}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Surface(
            onClick = { onOpenTab(SentinelTab.PRIVACY_LAN) },
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("LAN Guard", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                Text(
                    lanReport?.riskLevel?.name ?: "Checking...",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
