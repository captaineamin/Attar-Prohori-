package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnishield.xdr.bridge.NetworkPacketInfo
import com.omnishield.xdr.bridge.OmniShieldPolicyEngine
import com.omnishield.xdr.bridge.PacketEvaluationResult
import com.omnishield.xdr.bridge.PacketVerdict
import com.omnishield.xdr.bridge.SecurityProfile

internal val XdrObsidian = Color(0xFF0A0E17)
internal val XdrCardDark = Color(0xFF121826)
internal val XdrEmerald = Color(0xFF10B981)
internal val XdrIndigo = Color(0xFF6366F1)
internal val XdrCrimson = Color(0xFFEF4444)
internal val XdrAmber = Color(0xFFF59E0B)

/**
 * Blueprint dual-ring Command Center gauge:
 * Outer Ring = Real Device Safety Score (0..100)
 * Inner Ring = Daily Focus Progress (0..100%)
 */
@Composable
fun DualRingCommandGauge(
    safetyScore: Int,
    focusProgress: Float,
    modifier: Modifier = Modifier
) {
    val safeTarget = (safetyScore.coerceIn(0, 100) / 100f)
    val focusTarget = focusProgress.coerceIn(0f, 1f)

    val outerSweep by animateFloatAsState(
        targetValue = safeTarget * 360f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "xdr_outer_ring"
    )
    val innerSweep by animateFloatAsState(
        targetValue = focusTarget * 360f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "xdr_inner_ring"
    )

    val outerColor = when {
        safetyScore >= 80 -> XdrEmerald
        safetyScore >= 60 -> XdrAmber
        else -> XdrCrimson
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(164.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val outerStroke = 14.dp.toPx()
            val innerStroke = 10.dp.toPx()
            val outerInset = outerStroke / 2f
            val innerInset = outerStroke + 12.dp.toPx() + innerStroke / 2f

            drawArc(
                color = Color.White.copy(alpha = 0.08f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(outerInset, outerInset),
                size = Size(size.width - outerInset * 2, size.height - outerInset * 2),
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(outerColor.copy(alpha = 0.7f), outerColor)),
                startAngle = -90f,
                sweepAngle = outerSweep,
                useCenter = false,
                topLeft = Offset(outerInset, outerInset),
                size = Size(size.width - outerInset * 2, size.height - outerInset * 2),
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )

            drawArc(
                color = Color.White.copy(alpha = 0.07f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(innerInset, innerInset),
                size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
                style = Stroke(width = innerStroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(XdrIndigo.copy(alpha = 0.75f), XdrIndigo)),
                startAngle = -90f,
                sweepAngle = innerSweep,
                useCenter = false,
                topLeft = Offset(innerInset, innerInset),
                size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
                style = Stroke(width = innerStroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$safetyScore",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Black
                ),
                color = Color.White
            )
            Text(
                text = "SAFETY SCORE",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                color = outerColor
            )
        }
    }
}

@Composable
fun ContextProfileStrip(
    activeProfile: SecurityProfile,
    onSelectProfile: (SecurityProfile) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(SecurityProfile.entries, key = { it.code }) { profile ->
            val selected = profile == activeProfile
            FilterChip(
                selected = selected,
                onClick = { onSelectProfile(profile) },
                label = { Text(profile.label, maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = when (profile) {
                        SecurityProfile.BANKING_LOCK -> XdrCrimson.copy(alpha = 0.22f)
                        SecurityProfile.DEEP_WORK, SecurityProfile.STUDY_CAMPUS -> XdrIndigo.copy(alpha = 0.25f)
                        SecurityProfile.AUTOPILOT -> XdrEmerald.copy(alpha = 0.22f)
                    },
                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(48.dp)
                    .testTag("xdr_profile_${profile.code}")
            )
        }
    }
}

/**
 * Real zero-permission Android SAF file scanner computing genuine FIPS 180-4 SHA-256 digests
 * and checking executable / double-extension spoofing via :shared Sha256MalwareAnalyzer.
 */
@Composable
fun OmniShieldRealFileScannerCard(
    scanReport: com.soldier.omnishield.core.Sha256MalwareAnalyzer.FileScanReport?,
    isScanning: Boolean,
    errorText: String?,
    onPickFileToScan: () -> Unit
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
            Text(
                text = "File & APK SHA-256 Malware Scanner",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Computes the real SHA-256 digest of any downloaded file (via Android Storage Picker) and detects double-extension or risky executable spoofing.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onPickFileToScan,
                enabled = !isScanning,
                colors = ButtonDefaults.buttonColors(containerColor = XdrIndigo, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("xdr_pick_file_scan_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.size(6.dp))
                Text(if (isScanning) "Hashing SHA-256..." else "Select File / APK to Scan")
            }

            errorText?.let { msg ->
                Text(text = msg, style = MaterialTheme.typography.labelSmall, color = XdrCrimson)
            }

            scanReport?.let { report ->
                val accent = when (report.verdict) {
                    com.soldier.omnishield.core.Sha256MalwareAnalyzer.FileVerdict.CLEAN -> XdrEmerald
                    com.soldier.omnishield.core.Sha256MalwareAnalyzer.FileVerdict.SUSPICIOUS -> XdrAmber
                    com.soldier.omnishield.core.Sha256MalwareAnalyzer.FileVerdict.MALICIOUS -> XdrCrimson
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("xdr_file_scan_result")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = report.fileName,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = report.verdict.name,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = accent
                            )
                        }
                        Text(
                            text = "Size: ${report.sizeBytes} bytes • Ext: .${report.extension.ifBlank { "none" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "SHA-256: ${report.sha256Hex.take(32)}...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        report.findings.forEach { finding ->
                            Text(
                                text = "• $finding",
                                style = MaterialTheme.typography.bodySmall,
                                color = accent
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Real Ransomware Canary Trap card managing hidden SHA-256-verified sentinel files.
 */
@Composable
fun OmniShieldCanaryTrapCard(
    canaryResult: com.soldier.omnishield.core.RansomwareCanarySpec.CanaryAuditResult?,
    onDeploy: () -> Unit,
    onVerify: () -> Unit
) {
    val accent = when (canaryResult?.status) {
        com.soldier.omnishield.core.RansomwareCanarySpec.CanaryStatus.INTACT -> XdrEmerald
        com.soldier.omnishield.core.RansomwareCanarySpec.CanaryStatus.MODIFIED,
        com.soldier.omnishield.core.RansomwareCanarySpec.CanaryStatus.MISSING -> XdrCrimson
        else -> XdrAmber
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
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
                Text(
                    text = "Ransomware Canary Traps",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = canaryResult?.status?.name ?: "CHECKING",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
            }
            Text(
                text = canaryResult?.summary
                    ?: "Checking hidden sentinel files in app-owned Documents storage.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onDeploy,
                    colors = ButtonDefaults.buttonColors(containerColor = XdrEmerald, contentColor = XdrObsidian),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("xdr_deploy_canary_button")
                ) {
                    Text("Deploy / Reset", fontWeight = FontWeight.Bold, maxLines = 1)
                }
                androidx.compose.material3.OutlinedButton(
                    onClick = onVerify,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("xdr_verify_canary_button")
                ) {
                    Text("Verify SHA-256", maxLines = 1)
                }
            }
        }
    }
}

