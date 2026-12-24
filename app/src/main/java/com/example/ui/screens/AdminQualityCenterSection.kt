package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.qa.QaCheckSnapshot
import com.example.qa.QualityReportLoader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberGold
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonPurple
import java.io.File

private fun qaColorForStatus(status: String): Color = when (status.uppercase()) {
    "PASS", "READY" -> GuardGreen
    "FAIL", "BLOCKED" -> AlertRed
    "READY_WITH_EXCEPTIONS" -> AmberGold
    "NOT_TESTED" -> NeonPurple
    else -> NeonBlue
}

@Composable
internal fun AdminQualityCenterSection(
    adminEmail: String,
    isBusy: Boolean,
    onRecordException: (checkId: String, checkTitle: String, reason: String, riskSummary: String, onDone: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val cs = MaterialTheme.colorScheme
    val snapshot = remember(context) { QualityReportLoader.loadLatest(context) }

    var selectedFilter by remember { mutableStateOf("ALL") }
    var actionFeedback by remember { mutableStateOf<String?>(null) }
    var exceptionTarget by remember { mutableStateOf<QaCheckSnapshot?>(null) }

    if (snapshot == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("qa_empty_state_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberGold)
                            Text("No Verified Pipeline Report Found", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        }
                        Text(
                            text = "Quality Control Center displays only real outputs produced by Gradle tests and scripts/run_quality_gate.py — zero mock or fake test numbers are ever generated.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Text(
                            text = "Run: ./gradlew :app:testDebugUnitTest && python3 scripts/run_quality_gate.py --sync-assets",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonBlue
                        )
                    }
                }
            }
        }
        return
    }

    val gateColor = qaColorForStatus(snapshot.releaseReadiness)
    val allChecks = remember(snapshot) { snapshot.engines.flatMap { it.checks } }
    val filteredChecks = remember(allChecks, selectedFilter) {
        when (selectedFilter) {
            "ALL" -> allChecks
            "FAILED" -> allChecks.filter { it.status == "FAIL" || it.status == "BLOCKED" }
            "NOT_TESTED" -> allChecks.filter { it.status == "NOT_TESTED" }
            else -> allChecks.filter { it.category == selectedFilter }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_quality_center_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Release Gate Banner
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = gateColor.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, gateColor.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().testTag("qa_release_gate_banner")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = if (snapshot.releaseReadiness == "BLOCKED") Icons.Rounded.WarningAmber else Icons.Rounded.VerifiedUser,
                                contentDescription = "Release gate verdict",
                                tint = gateColor,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = "Release Gate: ${snapshot.releaseReadiness}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "v${snapshot.appVersionName} (code ${snapshot.appVersionCode}) • ${snapshot.auditTimestampIso}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                        StatusPill(text = "REAL DATA", color = GuardGreen)
                    }
                    if (snapshot.blockingReasons.isNotEmpty()) {
                        snapshot.blockingReasons.forEach { reason ->
                            Text("• $reason", style = MaterialTheme.typography.bodySmall, color = AlertRed)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val md = QualityReportLoader.toMarkdownReport(snapshot)
                                clipboard.setText(AnnotatedString(md))
                                actionFeedback = "Audit report copied to clipboard."
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("qa_copy_report_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Report")
                        }
                        Button(
                            onClick = {
                                runCatching {
                                    val md = QualityReportLoader.toMarkdownReport(snapshot)
                                    val outDir = File(context.cacheDir, "reports").apply { mkdirs() }
                                    val outFile = File(outDir, "attar_prohori_qa_report.md")
                                    outFile.writeText(md)
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        outFile
                                    )
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/markdown"
                                        putExtra(Intent.EXTRA_SUBJECT, "Attar Prohori QA Report v${snapshot.appVersionName}")
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(share, "Share QA Report"))
                                }.onFailure {
                                    actionFeedback = "Could not export report: ${it.localizedMessage}"
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("qa_export_report_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export Report")
                        }
                    }
                    actionFeedback?.let { msg ->
                        Text(msg, style = MaterialTheme.typography.labelSmall, color = GuardGreen)
                    }
                }
            }
        }

        // 2. KPI Metrics Bento Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    QaKpiCard("Total Cases", snapshot.totalCases.toString(), NeonBlue, Modifier.weight(1f))
                    QaKpiCard("Passed", snapshot.passedCases.toString(), GuardGreen, Modifier.weight(1f))
                    QaKpiCard("Failed", snapshot.failedCases.toString(), AlertRed, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    QaKpiCard("Blocked", snapshot.blockedCases.toString(), AlertRed, Modifier.weight(1f))
                    QaKpiCard("Not Tested", snapshot.notTestedCases.toString(), NeonPurple, Modifier.weight(1f))
                    QaKpiCard("Critical Vulns", snapshot.criticalSecurityVulns.toString(), if (snapshot.criticalSecurityVulns > 0) AlertRed else GuardGreen, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    QaKpiCard("Unit Tests", "${snapshot.junitPassed}/${snapshot.junitTotal}", if (snapshot.junitFailures == 0 && snapshot.junitTotal > 0) GuardGreen else AmberGold, Modifier.weight(1f))
                    QaKpiCard("Build", snapshot.buildStatus, qaColorForStatus(snapshot.buildStatus), Modifier.weight(1f))
                    QaKpiCard("Lint", snapshot.lintStatus.substringBefore(" "), if (snapshot.lintStatus.startsWith("PASS")) GuardGreen else if (snapshot.lintStatus.startsWith("FAIL")) AlertRed else NeonPurple, Modifier.weight(1f))
                }
            }
        }

        // 3. Engine Status Overview
        item {
            Text(
                text = "Quality Gate Engines (${snapshot.engines.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface
            )
        }
        items(snapshot.engines, key = { it.engineName }) { eng ->
            val col = qaColorForStatus(eng.status)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, col.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(eng.engineName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        Text(
                            "Pass: ${eng.passed} • Fail: ${eng.failed} • Blocked: ${eng.blocked} • Not Tested: ${eng.notTested}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    StatusPill(text = eng.status, color = col)
                }
            }
        }

        // 4. Filterable Check Evidence List
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Detailed Verification Checks (${filteredChecks.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
                val filters = listOf("ALL", "FAILED", "NOT_TESTED", "SECURITY", "REGRESSION", "FEATURE", "UI_UX", "PERFORMANCE", "DEVICE")
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    filters.forEach { key ->
                        FilterChip(
                            selected = selectedFilter == key,
                            onClick = { selectedFilter = key },
                            label = { Text(key.replace('_', ' ')) },
                            modifier = Modifier.testTag("qa_filter_$key")
                        )
                    }
                }
            }
        }
        items(filteredChecks, key = { it.id }) { check ->
            val col = qaColorForStatus(check.status)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = check.title,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onSurface,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        StatusPill(text = check.status, color = col)
                    }
                    Text(
                        text = "${check.category} • ${check.severity}" + if (check.requiredForRelease) " • REQUIRED" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                    Text(text = check.evidence, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    if (check.remediation.isNotBlank() && check.status != "PASS") {
                        Text("Next step: ${check.remediation}", style = MaterialTheme.typography.labelSmall, color = NeonBlue)
                    }
                    if (check.status == "FAIL") {
                        val isCriticalSecurity = check.category == "SECURITY" && check.severity == "CRITICAL"
                        OutlinedButton(
                            onClick = { exceptionTarget = check },
                            enabled = !isBusy,
                            modifier = Modifier.height(48.dp).padding(top = 4.dp)
                        ) {
                            Icon(
                                if (isCriticalSecurity) Icons.Rounded.Security else Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isCriticalSecurity) "Policy: Cannot Waive Critical" else "Record Owner Exception")
                        }
                    }
                }
            }
        }

        // 5. Performance Benchmarks
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = NeonBlue, modifier = Modifier.size(18.dp))
                Text("Performance Benchmarks", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
            }
        }
        items(snapshot.benchmarks, key = { it.id }) { b ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${b.name} (${b.scope})", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        Text(
                            text = if (b.valueMs != null) {
                                "Avg: ${b.valueMs} ms / Budget: ${b.budgetMs} ms • Heap Δ: ${b.memoryDeltaKb ?: 0} KB"
                            } else {
                                b.notes
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    StatusPill(text = b.status, color = qaColorForStatus(b.status))
                }
            }
        }

        // 6. Device Compatibility Matrix
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = GuardGreen, modifier = Modifier.size(18.dp))
                Text("Device & Emulator Matrix", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
            }
        }
        items(snapshot.deviceMatrix, key = { it.apiLevel }) { d ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("API ${d.apiLevel} • ${d.androidVersion}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        Text(d.role, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                    StatusPill(text = d.status, color = qaColorForStatus(d.status))
                }
            }
        }

        // 7. Audit History
        if (snapshot.history.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                    Text("Pipeline Audit History (${snapshot.history.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                }
            }
            items(snapshot.history, key = { "${it.auditTimestampIso}_${it.appVersionCode}" }) { h ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("v${h.appVersionName} • ${h.auditTimestampIso}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                            Text("Gate: ${h.passedCases} pass / ${h.failedCases} fail / ${h.notTestedCases} n/t • JUnit: ${h.junitPassed}/${h.junitTotal}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        StatusPill(text = h.releaseReadiness, color = qaColorForStatus(h.releaseReadiness))
                    }
                }
            }
        }
    }

    exceptionTarget?.let { target ->
        val isCriticalSecurity = target.category == "SECURITY" && target.severity == "CRITICAL"
        var reason by remember(target.id) { mutableStateOf("") }
        var riskSummary by remember(target.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { exceptionTarget = null },
            title = {
                Text(if (isCriticalSecurity) "Exception Prohibited" else "Approve Documented Exception")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(target.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                    if (isCriticalSecurity) {
                        Text(
                            "Release Gate Policy forbids waiving any CRITICAL security vulnerability. Resolve the finding and re-run the pipeline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertRed
                        )
                    } else {
                        Text("Owner: $adminEmail. Recorded permanently in immutable /admin_logs.", style = MaterialTheme.typography.labelSmall)
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it },
                            label = { Text("Justification (min 8 chars)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = riskSummary,
                            onValueChange = { riskSummary = it },
                            label = { Text("Risk Record & Mitigation (min 8 chars)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                if (isCriticalSecurity) {
                    TextButton(onClick = { exceptionTarget = null }) { Text("Understood") }
                } else {
                    Button(
                        enabled = reason.trim().length >= 8 && riskSummary.trim().length >= 8 && !isBusy,
                        onClick = {
                            onRecordException(target.id, target.title, reason.trim(), riskSummary.trim()) {
                                actionFeedback = "Exception logged to immutable audit trail for ${target.id}."
                                exceptionTarget = null
                            }
                        }
                    ) { Text("Record Exception") }
                }
            },
            dismissButton = {
                if (!isCriticalSecurity) {
                    TextButton(onClick = { exceptionTarget = null }) { Text("Cancel") }
                }
            }
        )
    }
}

@Composable
private fun QaKpiCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1)
        }
    }
}
