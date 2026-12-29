package com.example.sentinel.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.sentinel.AnomalyVerdict
import com.example.sentinel.ClipboardScanResult
import com.example.sentinel.DnsAction
import com.example.sentinel.DnsVerdict
import com.example.sentinel.ExifScrubResult
import com.example.sentinel.HeuristicFileReport
import com.example.sentinel.LanAuditReport
import com.example.sentinel.LinkScanResult
import com.example.sentinel.SentinelDnsFirewall
import com.example.sentinel.SentinelExifScrubber
import com.example.sentinel.SentinelFileHeuristicScanner
import com.example.sentinel.SentinelPermissionAuditor
import com.example.sentinel.SpywareAuditSnapshot
import com.example.sentinel.ThreatLevel
import com.example.xdr.AndroidFileSecurityScanner
import com.example.xdr.SensitiveAppPermissionInfo
import com.soldier.omnishield.core.Sha256MalwareAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun SentinelFirewallAiTab(
    firewall: SentinelDnsFirewall,
    lockdownActive: Boolean,
    installedApps: List<SensitiveAppPermissionInfo>,
    quarantinedSet: Set<String>,
    onCheckDomain: () -> Unit,
    onAddBlockedDomain: (String) -> Unit = {},
    onToggleQuarantine: (String, Boolean) -> Unit,
    recentAlerts: List<AnomalyVerdict>
) {
    val cs = MaterialTheme.colorScheme
    var domainInput by remember { mutableStateOf("") }
    var lastVerdict by remember { mutableStateOf<DnsVerdict?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Trie DNS Sinkhole Inspector", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                OutlinedTextField(
                    value = domainInput,
                    onValueChange = { domainInput = it },
                    label = { Text("Domain (e.g. sub.doubleclick.net)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("sentinel_domain_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            lastVerdict = firewall.checkDomain(domainInput, lockdownActive = lockdownActive)
                            onCheckDomain()
                        },
                        modifier = Modifier.weight(1f).testTag("sentinel_check_domain_button")
                    ) {
                        Text("Check Domain")
                    }
                    OutlinedButton(
                        onClick = {
                            firewall.addBlockedDomain(domainInput, "USER_BLOCK")
                            onAddBlockedDomain(domainInput)
                            lastVerdict = firewall.checkDomain(domainInput, lockdownActive = lockdownActive)
                            onCheckDomain()
                        },
                        enabled = domainInput.contains('.'),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Block Rule")
                    }
                }
                lastVerdict?.let { v ->
                    val bad = v.action == DnsAction.BLOCK
                    Text(
                        "${v.action.name} • ${v.domain} • ${v.reasonCode}${v.matchedRule?.let { " ($it)" }.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = if (bad) cs.error else Color(0xFF059669)
                    )
                }
            }
        }

        if (recentAlerts.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.errorContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Behavioral AI Alerts (${recentAlerts.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    recentAlerts.take(4).forEach { a ->
                        Text("• ${a.alertMessage}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Per-App Quarantine & Permission Watch", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                if (installedApps.isEmpty()) {
                    Text("No multi-permission user apps flagged.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                } else {
                    installedApps.forEach { app ->
                        val isQ = app.packageName.lowercase() in quarantinedSet
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.appLabel, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    app.permissions.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = isQ,
                                onCheckedChange = { onToggleQuarantine(app.packageName, it) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SentinelScanAndExifTab(onStatus: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    var urlInput by remember { mutableStateOf("") }
    var urlReport by remember { mutableStateOf<LinkScanResult?>(null) }
    var fileHashReport by remember { mutableStateOf<Sha256MalwareAnalyzer.FileScanReport?>(null) }
    var fileHeuristic by remember { mutableStateOf<HeuristicFileReport?>(null) }
    var exifResult by remember { mutableStateOf<ExifScrubResult?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val hashRes = AndroidFileSecurityScanner.scanContentUri(context.applicationContext, uri)
                val heurRes = withContext(Dispatchers.IO) {
                    runCatching {
                        val sample = context.contentResolver.openInputStream(uri)?.use { stream ->
                            val buf = ByteArray(16_384)
                            val read = stream.read(buf)
                            if (read > 0) buf.copyOf(read) else ByteArray(0)
                        } ?: ByteArray(0)
                        SentinelFileHeuristicScanner.inspectSampleBytes(
                            hashRes.getOrNull()?.fileName ?: "selected_file",
                            sample
                        )
                    }.getOrNull()
                }
                fileHashReport = hashRes.getOrNull()
                fileHeuristic = heurRes
                hashRes.onSuccess {
                    onStatus("Zero-permission file scan completed.")
                }.onFailure { err ->
                    onStatus("File scan failed: ${err.message ?: "Unable to read file."}")
                }
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                SentinelExifScrubber.scrubPhotoExif(context.applicationContext, uri)
                    .onSuccess {
                        exifResult = it
                        onStatus("EXIF scrubbed (${it.removedTags.size} tag(s) removed) — ready to share safely.")
                    }
                    .onFailure { onStatus(it.message ?: "EXIF scrub failed.") }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Pre-Click URL Scanner
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Zero-Click URL Safety Scanner", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Paste suspicious link before opening") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("sentinel_url_input")
                )
                Button(
                    onClick = { urlReport = SentinelFileHeuristicScanner.scanUrl(urlInput) },
                    enabled = urlInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("sentinel_scan_url_button")
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Inspect URL Offline")
                }
                urlReport?.let { r ->
                    val col = threatColor(r.level)
                    Text("${r.level.name} • Risk ${r.riskScore}/100", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = col)
                    r.findings.forEach { f -> Text("• $f", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }

        // SHA-256 + Heuristic File Sandbox Scanner
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("File SHA-256 & Byte-Pattern Scanner", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(
                    "Checks APK, PDF, EXE, DMG magic headers, masquerading extensions, Shannon entropy & suspicious script patterns offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth().testTag("sentinel_pick_file_button")
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick File to Scan (SAF)")
                }
                fileHashReport?.let { r ->
                    Text("SHA-256: ${r.sha256Hex.take(24)}... • ${r.verdict}", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                }
                fileHeuristic?.let { h ->
                    Text(
                        "${h.fileName} • Magic: ${h.detectedMagic} • ${h.level.name} (${h.riskScore}/100)",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = threatColor(h.level)
                    )
                    h.findings.forEach { f -> Text("• $f", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }

        // EXIF Metadata Scrubber (Module 4b)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.primaryContainer,
            border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Photo EXIF Metadata Scrubber", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(
                    "Removes GPS location, camera model, device serial & timestamps before you share a photo online (zero storage permissions).",
                    style = MaterialTheme.typography.bodySmall
                )
                Button(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth().testTag("sentinel_exif_pick_button")
                ) {
                    Text("Select Photo & Strip EXIF")
                }
                exifResult?.let { ex ->
                    Text(
                        if (ex.removedTags.isEmpty()) "Re-encoded cleanly (no EXIF tags found)."
                        else "Stripped: ${ex.removedTags.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                    )
                    OutlinedButton(
                        onClick = { SentinelExifScrubber.shareCleanedPhoto(context, ex.cleanedFile) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share Clean Photo")
                    }
                }
            }
        }
    }
}

@Composable
internal fun SentinelPrivacyLanTab(
    autoClipboardClear: Boolean,
    clipboardCountdown: Int,
    clipboardScan: ClipboardScanResult?,
    onToggleAutoClipboard: (Boolean) -> Unit,
    onInspectClipboard: () -> Unit,
    onClearClipboardNow: () -> Unit,
    lanReport: LanAuditReport?,
    spywareAudit: SpywareAuditSnapshot?,
    checkedManualIds: Set<String>,
    onToggleManualCheck: (String) -> Unit,
    onRescanLan: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 30s Clipboard Auto-Clear Guard
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Clipboard Auto-Clear (30s)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("Detects passwords, OTPs, API keys & crypto wallets.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    Switch(checked = autoClipboardClear, onCheckedChange = onToggleAutoClipboard)
                }
                if (clipboardCountdown > 0) {
                    Text("Auto-clearing clipboard in ${clipboardCountdown}s...", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = cs.error)
                }
                clipboardScan?.let { res ->
                    Text(
                        if (res.isSensitive) "Detected: ${res.categories.joinToString(", ")} (${res.previewMasked})" else "Clipboard safe.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (res.isSensitive) cs.error else Color(0xFF059669)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onInspectClipboard, modifier = Modifier.weight(1f).testTag("sentinel_inspect_clipboard_button")) {
                        Text("Check & Arm 30s")
                    }
                    Button(onClick = onClearClipboardNow, modifier = Modifier.weight(1f).testTag("sentinel_clear_clipboard_button")) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear Now")
                    }
                }
            }
        }

        // LAN Guard / Wi-Fi Intrusion Detector
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("LAN Guard (Wi-Fi / MITM / ARP)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    OutlinedButton(onClick = onRescanLan) { Text("Scan") }
                }
                lanReport?.let { lan ->
                    Text(
                        "Wi-Fi: ${if (lan.isWifiConnected) "Connected" else "Off/Mobile"} • VPN: ${if (lan.isVpnProtected) "ON" else "OFF"} • Gateway: ${lan.gatewayIp}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text("Risk: ${lan.riskLevel.name}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = threatColor(lan.riskLevel))
                    lan.alerts.forEach { a -> Text("• $a", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant) }
                }
            }
        }

        // 5-Layer Personal Hardening Checklist (Android auto-checked + Cross-Platform)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("5-Layer Personal Hardening (Android)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                spywareAudit?.androidHardeningItems.orEmpty().forEach { item ->
                    val checked = if (item.autoDetected) item.isEnabled else item.id in checkedManualIds
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        if (item.autoDetected) {
                            Icon(
                                if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = if (checked) Color(0xFF059669) else Color(0xFFD97706),
                                modifier = Modifier.size(20.dp).padding(end = 4.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Checkbox(checked = checked, onCheckedChange = { onToggleManualCheck(item.id) })
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.title} (${item.layer})", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                            Text(item.guidance, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Cross-Platform Hardening Reference (iOS, Windows, macOS, Linux)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surfaceVariant.copy(alpha = 0.4f),
            border = BorderStroke(1.dp, cs.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Cross-Platform Hardening Guide (iOS • Win • Mac • Linux)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                SentinelPermissionAuditor.crossPlatformChecklist().forEach { item ->
                    val checked = item.id in checkedManualIds
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Checkbox(checked = checked, onCheckedChange = { onToggleManualCheck(item.id) })
                        Column(modifier = Modifier.weight(1f)) {
                            Text("[${item.platform}] ${item.title}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                            Text(item.guidance, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

private fun threatColor(level: ThreatLevel): Color = when (level) {
    ThreatLevel.SAFE -> Color(0xFF059669)
    ThreatLevel.CAUTION -> Color(0xFFD97706)
    ThreatLevel.HIGH_RISK -> Color(0xFFDC2626)
}
