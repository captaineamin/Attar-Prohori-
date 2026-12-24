package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ap_hif.core.AP_HIF_VERSION
import com.example.ap_hif.core.AttentionEnergyState
import com.example.ap_hif.core.HifIntentCategory
import com.example.ap_hif.core.IntentVerificationState
import com.example.ap_hif.fcx.FcxScenarioConfig
import com.example.ap_hif.integration.HIFCoordinator
import com.example.ap_hif.integration.HifCoordinatorSnapshot
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRedSoft
import com.example.ui.theme.AmberGoldSoft
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.NeonPurpleSoft
import kotlin.math.roundToInt

@Composable
fun ApHifDashboardScreen(
    samples: List<com.example.data.local.HifEnergySampleEntity> = emptyList(),
    sessions: List<com.example.data.local.HifIntentSessionEntity> = emptyList(),
    feedbackEvents: List<com.example.data.local.HifFeedbackEventEntity> = emptyList(),
    onRefreshEvaluation: (Boolean) -> Unit,
    onDeclareIntent: (HifIntentCategory, String, Int) -> Unit,
    onOverrideIntent: () -> Unit,
    onCompleteIntent: () -> Unit,
    onClearIntent: () -> Unit,
    onSelfReportFocus: (Int) -> Unit,
    onUpdateScenario: (FcxScenarioConfig) -> Unit,
    onRecordFeedback: (String, String) -> Unit,
    onResetLocalData: () -> Unit,
    onOpenFocusMode: () -> Unit,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val snapshot by HIFCoordinator.snapshotFlow.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Overview, 1=AES, 2=IVE, 3=FCX, 4=Lab

    LaunchedEffect(Unit) {
        onRefreshEvaluation(false)
    }

    val aesAccent = when (snapshot.aes.state) {
        AttentionEnergyState.FOCUS_READY -> EmeraldBright
        AttentionEnergyState.ATTENTION_STABLE -> NeonBlueSoft
        AttentionEnergyState.ATTENTION_DECLINING -> AmberGoldSoft
        AttentionEnergyState.RECOVERY_RECOMMENDED -> AlertRedSoft
    }

    val tabs = listOf("Main", "AES", "IVE", "FCX", "Lab")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            ModuleTopBar(
                title = "AP-HIF Research Lab",
                subtitle = "AES • IVE • FCX — v$AP_HIF_VERSION (Offline)",
                accentColor = cs.primary,
                onBack = onBack,
                trailingIcon = Icons.Rounded.Refresh,
                trailingContentDescription = "Refresh AP-HIF",
                onTrailingClick = { onRefreshEvaluation(true) }
            )

            // Segmented Tabs (48dp touch targets)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    val selected = selectedTab == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedTab = idx }
                            .testTag("ap_hif_tab_${label.lowercase()}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) cs.primaryContainer else cs.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) cs.primary else cs.outlineVariant
                        )
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                ),
                                color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedVisibility(visible = selectedTab == 0) {
                    ApHifOverviewSection(
                        snapshot = snapshot,
                        aesAccent = aesAccent,
                        onOpenTab = { selectedTab = it },
                        onOpenFocusMode = onOpenFocusMode,
                        onRecordFeedback = onRecordFeedback,
                        onResetLocalData = onResetLocalData
                    )
                }
                AnimatedVisibility(visible = selectedTab == 1) {
                    ApHifAesSection(
                        snapshot = snapshot,
                        aesAccent = aesAccent,
                        onSelfReportFocus = onSelfReportFocus
                    )
                }
                AnimatedVisibility(visible = selectedTab == 2) {
                    ApHifIveSection(
                        snapshot = snapshot,
                        onDeclareIntent = onDeclareIntent,
                        onOverrideIntent = onOverrideIntent,
                        onCompleteIntent = onCompleteIntent,
                        onClearIntent = onClearIntent
                    )
                }
                AnimatedVisibility(visible = selectedTab == 3) {
                    ApHifFcxSection(
                        snapshot = snapshot,
                        onUpdateScenario = onUpdateScenario
                    )
                }
                AnimatedVisibility(visible = selectedTab == 4) {
                    ApHifMetricsSection(
                        samples = samples,
                        sessions = sessions,
                        feedbackEvents = feedbackEvents
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ApHifOverviewSection(
    snapshot: HifCoordinatorSnapshot,
    aesAccent: Color,
    onOpenTab: (Int) -> Unit,
    onOpenFocusMode: () -> Unit,
    onRecordFeedback: (String, String) -> Unit,
    onResetLocalData: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, aesAccent.copy(alpha = 0.5f))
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
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill("100% OFFLINE", EmeraldBright)
                        StatusPill(snapshot.ive.state.code, NeonPurpleSoft)
                    }
                    Text(
                        text = "${(snapshot.aes.factors.confidence * 100).roundToInt()}% conf",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = cs.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier.size(110.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AesEnergyArcGauge(
                            score = snapshot.aes.computation.displayScore,
                            accent = aesAccent,
                            modifier = Modifier.fillMaxSize()
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${snapshot.aes.computation.displayScore}",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = cs.onSurface
                            )
                            Text(
                                text = "AE / 100",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = snapshot.aes.state.labelEn,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = aesAccent
                        )
                        Text(
                            text = snapshot.adaptiveAction.labelBn,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        Text(
                            text = snapshot.integratedReasonBn,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Clear scientific disclaimer
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = cs.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = snapshot.nonMedicalDisclaimerBn,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onOpenFocusMode,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ap_hif_start_focus_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Focus Mode", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onOpenTab(2) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ap_hif_declare_intent_nav_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Set Intent", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // 3 Pillar Quick Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HifQuickPillar("AES", "${snapshot.aes.computation.displayScore}", "Energy Est.", aesAccent, { onOpenTab(1) }, Modifier.weight(1f))
            HifQuickPillar("IVE", "${snapshot.ive.driftScore}", "Drift / 100", NeonPurpleSoft, { onOpenTab(2) }, Modifier.weight(1f))
            HifQuickPillar("FCX", "${snapshot.fcx.annualReclaimedDaysEquivalent}d", "365d Est.", NeonBlueSoft, { onOpenTab(3) }, Modifier.weight(1f))
        }

        // FCX 365-Day Preview Banner
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onOpenTab(3) }
                .testTag("ap_hif_fcx_preview_card"),
            shape = RoundedCornerShape(16.dp),
            color = cs.primaryContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "FCX 365-Day Habit Simulation",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onPrimaryContainer
                    )
                }
                Text(
                    text = snapshot.fcx.headlineBn,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurface
                )
                Text(
                    text = snapshot.fcx.disclaimerBn,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
        }

        // Feedback Calibration Loop
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Closed-Loop Feedback & Privacy",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
                Text(
                    text = "Recorded locally: ${snapshot.feedbackCount} events • ${snapshot.falseAlarmCount} false alarms • ${snapshot.overrideCount} overrides.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onRecordFeedback("AES", "HELPFUL") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ap_hif_feedback_helpful_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = EmeraldBright)
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Helpful", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onRecordFeedback("AES", "FALSE_ALARM") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ap_hif_feedback_false_alarm_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Not Accurate", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onResetLocalData,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ap_hif_reset_local_btn"),
                    border = BorderStroke(1.dp, AlertRedSoft.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = AlertRedSoft, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Clear Local AP-HIF Data", color = AlertRedSoft, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun HifQuickPillar(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.ExtraBold),
                color = cs.onSurface
            )
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun ApHifAesSection(
    snapshot: HifCoordinatorSnapshot,
    aesAccent: Color,
    onSelfReportFocus: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val f = snapshot.aes.factors
    val w = snapshot.weights
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outlineVariant)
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
                        text = "AES — Attention Energy Formula",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface
                    )
                    StatusPill("${snapshot.aes.computation.displayScore}/100", aesAccent)
                }
                Text(
                    text = "AE_t = 100 - (${"%.2f".format(w.weightU)}U + ${"%.2f".format(w.weightS)}S + ${"%.2f".format(w.weightF)}F + ${"%.2f".format(w.weightD)}D)",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = cs.primary
                )

                AesFactorBar("U • Continuous Usage Load", f.continuousUsageLoadU, AmberGoldSoft)
                AesFactorBar("S • App Switching Volatility", f.appSwitchingVolatilityS, NeonPurpleSoft)
                AesFactorBar("F • Focus Consistency Deficit", f.focusConsistencyDeficitF, NeonBlueSoft)
                AesFactorBar("D • Scroll & Alert Density", f.distractionScrollDensityD, AlertRedSoft)

                Text(
                    text = "Recovery bonus: +${"%.1f".format(snapshot.aes.computation.recoveryBonus)} • Recommended break: ${snapshot.aes.recommendedBreakMinutes} min",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Text(
                    text = snapshot.aes.recommendationBn,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = cs.onSurface
                )
            }
        }

        // Self-report calibration (1..5)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Self-Reported Focus Check-In (1–5)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
                Text(
                    text = "আপনার নিজের অনুভব অনুযায়ী এখন মনোযোগের অবস্থা কেমন? এটি পরীক্ষামূলক সূত্রকে আরও বাস্তবসম্মত করতে সাহায্য করে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..5).forEach { rating ->
                        val active = f.selfReportedFocusRating == rating
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelfReportFocus(rating) }
                                .testTag("ap_hif_self_report_$rating"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) cs.primaryContainer else cs.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, if (active) cs.primary else cs.outlineVariant)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$rating",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = if (active) cs.onPrimaryContainer else cs.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AesFactorBar(label: String, value: Double, color: Color) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            Text(
                text = "${value.roundToInt()}/100",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                color = color
            )
        }
        LinearProgressIndicator(
            progress = { (value / 100.0).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = cs.surfaceVariant
        )
    }
}

@Composable
private fun ApHifIveSection(
    snapshot: HifCoordinatorSnapshot,
    onDeclareIntent: (HifIntentCategory, String, Int) -> Unit,
    onOverrideIntent: () -> Unit,
    onCompleteIntent: () -> Unit,
    onClearIntent: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var selectedCategory by remember { mutableStateOf(HifIntentCategory.STUDY) }
    var purposeNote by remember { mutableStateOf("") }
    var durationMin by remember { mutableIntStateOf(45) }
    val ive = snapshot.ive

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Active Intent Status
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "IVE — Intent Verification Status",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface
                    )
                    StatusPill(ive.state.code, if (ive.driftScore >= 68) AlertRedSoft else EmeraldBright)
                }
                Text(
                    text = ive.messageBn,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurface
                )
                Text(
                    text = snapshot.intentDisclaimerEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Compatibility: ${(ive.compatibilityScore * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = cs.onSurfaceVariant
                    )
                    Text(
                        text = "Drift: ${ive.driftScore}/100",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = if (ive.driftScore >= 42) AmberGoldSoft else EmeraldBright
                    )
                }

                if (ive.activeSession != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOverrideIntent,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ap_hif_ive_override_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Override 15m", maxLines = 1)
                        }
                        Button(
                            onClick = onCompleteIntent,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ap_hif_ive_complete_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Complete", maxLines = 1)
                        }
                    }
                    if (ive.state == IntentVerificationState.COMPLETED) {
                        OutlinedButton(
                            onClick = onClearIntent,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Start New Intent")
                        }
                    }
                }
            }
        }

        // Declare Intent Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Declare Your Current Purpose",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HifIntentCategory.entries.forEach { cat ->
                        val active = selectedCategory == cat
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedCategory = cat
                                    durationMin = cat.defaultMinutes
                                }
                                .testTag("ap_hif_intent_cat_${cat.code.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) cs.primaryContainer else cs.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, if (active) cs.primary else cs.outlineVariant)
                        ) {
                            Text(
                                text = cat.labelEn,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = purposeNote,
                    onValueChange = { purposeNote = it.take(120) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ap_hif_intent_note_input"),
                    label = { Text("Purpose (optional)") },
                    placeholder = { Text("e.g., Physics lecture on YouTube") },
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15, 30, 45, 60).forEach { mins ->
                        val active = durationMin == mins
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { durationMin = mins },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) cs.primaryContainer else cs.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, if (active) cs.primary else cs.outlineVariant)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${mins}m",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                    color = if (active) cs.onPrimaryContainer else cs.onSurface
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        onDeclareIntent(selectedCategory, purposeNote, durationMin)
                        purposeNote = ""
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ap_hif_declare_intent_submit_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Activate Intent Session")
                }
            }
        }
    }
}

@Composable
private fun ApHifFcxSection(
    snapshot: HifCoordinatorSnapshot,
    onUpdateScenario: (FcxScenarioConfig) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val report = snapshot.fcx
    var reductionPct by remember(report.config.distractionReductionPercent) {
        mutableFloatStateOf(report.config.distractionReductionPercent.toFloat())
    }
    var focusGainMin by remember(report.config.dailyFocusGainMinutes) {
        mutableFloatStateOf(report.config.dailyFocusGainMinutes.toFloat())
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "FCX — Future Consequence Simulator",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface
                )
                Text(
                    text = report.headlineBn,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.primary
                )

                FcxTrajectoryCanvas(
                    horizons = report.horizons,
                    currentColor = AmberGoldSoft,
                    improvedColor = EmeraldBright,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = report.disclaimerBn,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
        }

        // What-If Sliders
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "What-If Scenario Controls",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
                Text(
                    text = "Distraction reduction target: ${reductionPct.roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = cs.onSurfaceVariant
                )
                Slider(
                    value = reductionPct,
                    onValueChange = { reductionPct = it },
                    onValueChangeFinished = {
                        onUpdateScenario(report.config.copy(distractionReductionPercent = reductionPct.toDouble()))
                    },
                    valueRange = 5f..60f,
                    modifier = Modifier.testTag("ap_hif_fcx_reduction_slider")
                )
                Text(
                    text = "Extra daily focus gain: +${focusGainMin.roundToInt()} min/day",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = cs.onSurfaceVariant
                )
                Slider(
                    value = focusGainMin,
                    onValueChange = { focusGainMin = it },
                    onValueChangeFinished = {
                        onUpdateScenario(report.config.copy(dailyFocusGainMinutes = focusGainMin.toDouble()))
                    },
                    valueRange = 0f..90f,
                    modifier = Modifier.testTag("ap_hif_fcx_focus_slider")
                )
            }
        }

        // 4 Horizon Comparison Grid
        report.horizons.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { p ->
                    FcxHorizonCard(point = p, accent = EmeraldBright, modifier = Modifier.weight(1f))
                }
            }
        }

        // Annual Goal Progress Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "365-Day Goal Progress (${report.config.annualGoalHours.roundToInt()}h Target)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
                AesFactorBar("Current Path (est.)", report.currentPathAnnualGoalPercent.toDouble().coerceAtMost(100.0), AmberGoldSoft)
                AesFactorBar("Improved Path (est.)", report.improvedPathAnnualGoalPercent.toDouble().coerceAtMost(100.0), EmeraldBright)
            }
        }
    }
}
