package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ap_hif.integration.HifEnergyMetricPoint
import com.example.ap_hif.integration.HifEvaluationMetricsEngine
import com.example.ap_hif.integration.HifFeedbackMetricPoint
import com.example.ap_hif.integration.HifSessionMetricPoint
import com.example.data.local.HifEnergySampleEntity
import com.example.data.local.HifFeedbackEventEntity
import com.example.data.local.HifIntentSessionEntity
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberGoldSoft
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.NeonPurpleSoft
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun ApHifMetricsSection(
    samples: List<HifEnergySampleEntity>,
    sessions: List<HifIntentSessionEntity>,
    feedbackEvents: List<HifFeedbackEventEntity>
) {
    val cs = MaterialTheme.colorScheme
    val report = remember(samples, sessions, feedbackEvents) {
        HifEvaluationMetricsEngine.compute(
            samplesNewestFirst = samples.map {
                HifEnergyMetricPoint(
                    timestampMillis = it.timestampMillis,
                    aeScore = it.aeScore,
                    rawScore = it.rawScore,
                    stateCode = it.stateCode,
                    rawStateCode = it.rawStateCode,
                    confidence = it.confidence,
                    selfReportedFocus = it.selfReportedFocus
                )
            },
            sessions = sessions.map {
                HifSessionMetricPoint(
                    completed = it.completed,
                    overridden = it.overrideUntilMillis > 0L
                )
            },
            feedback = feedbackEvents.map {
                HifFeedbackMetricPoint(feedbackType = it.feedbackType)
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Live AE_t Trend Chart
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
                        text = "AE_t Local Trend (Room v9)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onSurface
                    )
                    StatusPill("${samples.size} samples", EmeraldBright)
                }

                if (samples.size < 2) {
                    Text(
                        text = "Collect at least 2 refreshes or check-ins to render your local AE_t smoothed vs raw trend chart. Data stays strictly on this device (auto-pruned after 30 days).",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                } else {
                    val ordered = remember(samples) { samples.sortedBy { it.timestampMillis }.takeLast(30) }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .padding(vertical = 4.dp)
                    ) {
                        val pad = 8.dp.toPx()
                        val w = (size.width - pad * 2).coerceAtLeast(1f)
                        val h = (size.height - pad * 2).coerceAtLeast(1f)

                        for (step in 0..2) {
                            val y = pad + h * (step / 2f)
                            drawLine(
                                color = cs.outlineVariant.copy(alpha = 0.6f),
                                start = Offset(pad, y),
                                end = Offset(pad + w, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        fun xAt(i: Int) = pad + w * (i / (ordered.size - 1).coerceAtLeast(1).toFloat())
                        fun yAt(v: Double) = pad + h * (1f - (v / 100.0).toFloat().coerceIn(0f, 1f))

                        val rawPath = Path()
                        val smoothPath = Path()
                        ordered.forEachIndexed { i, pt ->
                            val x = xAt(i)
                            if (i == 0) {
                                rawPath.moveTo(x, yAt(pt.rawScore))
                                smoothPath.moveTo(x, yAt(pt.aeScore.toDouble()))
                            } else {
                                rawPath.lineTo(x, yAt(pt.rawScore))
                                smoothPath.lineTo(x, yAt(pt.aeScore.toDouble()))
                            }
                        }

                        drawPath(rawPath, AmberGoldSoft.copy(alpha = 0.65f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(smoothPath, EmeraldBright, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("● Smoothed AE_t", style = MaterialTheme.typography.labelSmall, color = EmeraldBright)
                        Text("● Raw AE_raw", style = MaterialTheme.typography.labelSmall, color = AmberGoldSoft)
                    }
                }
            }
        }

        // Section 4 Research Evaluation Metrics Grid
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
                    text = "Experimental Validation Metrics",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val rhoText = report.spearmanRho?.let { "%.2f".format(it) } ?: "Need 3+"
                    LabMetricTile(
                        label = "Spearman ρ",
                        value = rhoText,
                        hint = "${report.pairedSelfReportCount} paired check-ins",
                        accent = NeonBlueSoft,
                        modifier = Modifier.weight(1f)
                    )
                    LabMetricTile(
                        label = "Override Rate",
                        value = "${report.overrideRatePercent}%",
                        hint = "Target < 25%",
                        accent = if (report.overrideRatePercent <= 25) EmeraldBright else AmberGoldSoft,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabMetricTile(
                        label = "Flapping Drop",
                        value = "${report.flappingReductionPercent}%",
                        hint = "Hysteresis vs Raw",
                        accent = NeonPurpleSoft,
                        modifier = Modifier.weight(1f)
                    )
                    LabMetricTile(
                        label = "Avg AE / Conf",
                        value = "${report.averageAeScore} / ${report.averageConfidencePercent}%",
                        hint = "H:${report.helpfulFeedbackCount} F:${report.falseAlarmCount}",
                        accent = EmeraldBright,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = "State transitions/hr — Smoothed: ${"%.2f".format(report.smoothedTransitionsPerHour)} vs Raw: ${"%.2f".format(report.rawTransitionsPerHour)}.",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = cs.onSurfaceVariant
                )
            }
        }

        // Recent Intent Sessions Log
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
                        text = "Intent Session History",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    StatusPill("${sessions.size} local", NeonPurpleSoft)
                }
                if (sessions.isEmpty()) {
                    Text(
                        text = "No intent sessions logged yet. Declare a purpose in the IVE tab to record sessions offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                } else {
                    sessions.take(6).forEach { s ->
                        val ts = remember(s.startedAtMillis) {
                            SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(s.startedAtMillis))
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = s.purposeNote,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${s.categoryCode} • $ts • Drift ${s.finalDriftScore}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = when {
                                        s.completed -> "DONE"
                                        s.overrideUntilMillis > 0L -> "OVERRIDE"
                                        else -> s.finalStateCode.take(8)
                                    },
                                    color = if (s.completed) EmeraldBright else AmberGoldSoft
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
private fun LabMetricTile(
    label: String,
    value: String,
    hint: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = cs.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(hint, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1)
        }
    }
}
