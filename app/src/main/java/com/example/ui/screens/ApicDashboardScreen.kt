package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ApicBehaviorSnapshotEntity
import com.example.data.local.ApicInterventionEntity
import com.example.intelligence.APIC_VERSION
import com.example.intelligence.ApicAlgorithmStatus
import com.example.intelligence.ApicControlLevel
import com.example.intelligence.ApicEngineId
import com.example.intelligence.ApicRuntime
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRedSoft
import com.example.ui.theme.AmberGoldSoft
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldLightBg
import com.example.ui.theme.EmeraldRich
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.NeonPurpleSoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ApicDashboardScreen(
    snapshots: List<ApicBehaviorSnapshotEntity>,
    interventions: List<ApicInterventionEntity>,
    onRefreshEvaluation: (Boolean) -> Unit,
    onClearApicData: () -> Unit,
    onOpenFocusMode: () -> Unit,
    onOpenMindfulLoop: () -> Unit,
    onOpenApHifHub: () -> Unit = {},
    onBack: () -> Unit
) {
    val decision by ApicRuntime.decisionFlow.collectAsStateWithLifecycle()
    val riskTrend by ApicRuntime.riskTrendFlow.collectAsStateWithLifecycle()
    val riskVelocity by ApicRuntime.riskVelocityFlow.collectAsStateWithLifecycle()
    var selectedEngineTab by remember { mutableIntStateOf(0) } // 0=DGE, 1=HTE, 2=OCI

    LaunchedEffect(Unit) {
        onRefreshEvaluation(false)
    }

    val levelAccent = when (decision.controlLevel) {
        ApicControlLevel.NORMAL -> EmeraldBright
        ApicControlLevel.GENTLE -> NeonBlueSoft
        ApicControlLevel.MODERATE -> AmberGoldSoft
        ApicControlLevel.STRICT -> AlertRedSoft
    }

    val engineTabs = listOf(
        ApicEngineId.DGE to "Guardian (5)",
        ApicEngineId.HTE to "Habit (7)",
        ApicEngineId.OCI to "Cognitive (3)"
    )
    val activeEngine = engineTabs[selectedEngineTab].first
    val visibleAlgos = remember(decision, activeEngine) {
        decision.algorithmStatuses.filter { it.algo.engine == activeEngine }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (com.example.ui.theme.HikmatixThemeState.isDark) Color.Transparent else SurfaceWhite),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            ModuleTopBar(
                title = "APIC v$APIC_VERSION Core",
                subtitle = "100% On-Device • 15 Self-Control Algorithms",
                accentColor = EmeraldBright,
                onBack = onBack,
                trailingIcon = Icons.Rounded.Refresh,
                trailingContentDescription = "Refresh APIC",
                onTrailingClick = { onRefreshEvaluation(true) }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // AP-HIF Research Lab Entry Card (AES • IVE • FCX)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenApHifHub)
                        .testTag("apic_open_ap_hif_card"),
                    shape = RoundedCornerShape(16.dp),
                    color = EmeraldLightBg,
                    border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(20.dp))
                            Column {
                                Text(
                                    text = "AP-HIF Research Lab (NEW)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = InkPrimary
                                )
                                Text(
                                    text = "AES Attention • IVE Intent • FCX 365-Day Simulator",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary
                                )
                            }
                        }
                        StatusPill("OPEN", EmeraldBright)
                    }
                }

                // Hero: Adaptive Control Level & DCI Gauge
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, levelAccent.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusPill("OFFLINE ENGINE", EmeraldBright)
                                StatusPill(
                                    text = riskVelocity,
                                    color = when (riskVelocity) {
                                        "RISING" -> AlertRedSoft
                                        "COOLING" -> EmeraldBright
                                        else -> NeonBlueSoft
                                    }
                                )
                                if (decision.hysteresisHeld) {
                                    StatusPill("STABILIZED", NeonBlueSoft)
                                }
                                if (decision.emergencyOverrideActive) {
                                    StatusPill("EAI SAFE", EmeraldBright)
                                }
                            }
                            Text(
                                text = "${(decision.confidence * 100).roundToInt()}% conf",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = InkSecondary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(116.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val sweep = (decision.mathScores.digitalCompulsionIndex / 100f).coerceIn(0.03f, 1f) * 260f
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = 11.dp.toPx()
                                    val arcSize = Size(size.width - stroke, size.height - stroke)
                                    val topLeft = Offset(stroke / 2f, stroke / 2f)
                                    drawArc(
                                        color = BorderLight,
                                        startAngle = 140f,
                                        sweepAngle = 260f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = levelAccent,
                                        startAngle = 140f,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${decision.mathScores.digitalCompulsionIndex}",
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "DCI / 100",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "LEVEL ${decision.controlLevel.level} • ${decision.controlLevel.labelEn.uppercase()}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = levelAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = decision.recommendedAction.labelEn,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = InkPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = decision.reasonEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Behavioral indicator only — not a medical diagnosis.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                            }
                        }

                        // Live Risk Trend Sparkline
                        if (riskTrend.size >= 2) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SurfaceSoft)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                riskTrend.forEach { sample ->
                                    val barColor = when {
                                        sample >= 0.75f -> AlertRedSoft
                                        sample >= 0.50f -> AmberGoldSoft
                                        sample >= 0.25f -> NeonBlueSoft
                                        else -> EmeraldBright
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height((sample.coerceIn(0.10f, 1f) * 18f).dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(barColor.copy(alpha = 0.85f))
                                    )
                                }
                            }
                        }

                        // Compact Core Math Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ApicMiniMetric("Risk", "${decision.mathScores.adaptiveRiskScore}", levelAccent, Modifier.weight(1f))
                            ApicMiniMetric("Habit", "${decision.mathScores.habitImprovementScore.roundToInt()}", EmeraldBright, Modifier.weight(1f))
                            ApicMiniMetric("Effect", "${decision.mathScores.interventionEffectivenessScore.roundToInt()}%", NeonBlueSoft, Modifier.weight(1f))
                            ApicMiniMetric("Alert", "${decision.notificationFatigueScore.roundToInt()}", AmberGoldSoft, Modifier.weight(1f))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenFocusMode,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("apic_start_focus_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldRich),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp), tint = PureWhite)
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Focus Mode", color = PureWhite, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = onOpenMindfulLoop,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("apic_open_sic_btn"),
                                border = BorderStroke(1.dp, BorderLight),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp), tint = EmeraldBright)
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("SIC Controls", color = InkPrimary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                // 3 Engine Selector Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    engineTabs.forEachIndexed { idx, (engine, label) ->
                        val selected = selectedEngineTab == idx
                        val accent = when (engine) {
                            ApicEngineId.DGE -> EmeraldBright
                            ApicEngineId.HTE -> NeonPurpleSoft
                            ApicEngineId.OCI -> NeonBlueSoft
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedEngineTab = idx }
                                .testTag("apic_engine_tab_${engine.code.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) SurfaceMuted else SurfaceCard,
                            border = BorderStroke(1.dp, if (selected) accent else BorderLight)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = engine.code,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (selected) accent else InkPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Engine Algorithm Cards
                visibleAlgos.forEach { item ->
                    ApicAlgorithmRowCard(item)
                }

                // Recovery & Break Guidance Card (BRI / RRI)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = EmeraldLightBg,
                    border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Recovery & Guidance (BRI + RRI)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldBright
                            )
                        }
                        Text(
                            text = decision.recoveryPlanEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary
                        )
                        Text(
                            text = decision.recoveryPlanBn,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }

                // Explainable Decision History (Room apic_interventions)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, BorderLight)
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
                            Text(
                                text = "Explainable Decision Log",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = InkPrimary
                            )
                            StatusPill("${interventions.size} local", NeonBlueSoft)
                        }
                        if (interventions.isEmpty()) {
                            Text(
                                text = "No interventions recorded yet. Every future nudge or pause will explain exactly why it fired and store locally only.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        } else {
                            interventions.take(8).forEach { row ->
                                val timeStr = remember(row.timestampMillis) {
                                    SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(row.timestampMillis))
                                }
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = SurfaceSoft,
                                    border = BorderStroke(1.dp, BorderLight)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${row.appName} • ${row.primarySignalCode}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = InkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = timeStr,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                                color = InkMuted
                                            )
                                        }
                                        Text(
                                            text = row.reasonEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            StatusPill(
                                                text = if (row.complied) "Resisted" else "Continued",
                                                color = if (row.complied) EmeraldBright else AmberGoldSoft
                                            )
                                            StatusPill("L${row.controlLevel}", NeonPurpleSoft)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Privacy & Retention Controls
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Privacy-First Local Storage",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = InkPrimary
                            )
                        }
                        Text(
                            text = "APIC runs 100% offline with zero cloud uploads. ${snapshots.size} behavioral snapshot(s) retained locally (auto-pruned after 30 days).",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                        OutlinedButton(
                            onClick = onClearApicData,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("apic_clear_local_data_btn"),
                            border = BorderStroke(1.dp, AlertRedSoft.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = AlertRedSoft, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Reset & Clear Local APIC Data", color = AlertRedSoft, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ApicMiniMetric(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = SurfaceSoft,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ApicAlgorithmRowCard(item: ApicAlgorithmStatus) {
    val accent = when {
        item.statusLabel == "PROTECTED" || item.statusLabel == "STRONG" || item.statusLabel == "ACTIVE" -> EmeraldBright
        item.statusLabel == "HIGH" -> AlertRedSoft
        item.statusLabel == "ELEVATED" || item.statusLabel == "WATCH" -> AmberGoldSoft
        else -> NeonBlueSoft
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.algo.code,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 9.sp
                            ),
                            color = accent
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.algo.fullName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                StatusPill(item.statusLabel, accent)
            }
            LinearProgressIndicator(
                progress = { (item.score / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accent,
                trackColor = SurfaceMuted
            )
        }
    }
}
