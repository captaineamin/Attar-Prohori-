package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.reports.DailyProductivityPoint
import com.example.reports.ThirtyDayAnalyticsSummary
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldLightBg
import com.example.ui.theme.GoldCrest
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.GoldWarm
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceSoft
import kotlin.math.roundToInt

enum class AnalyticsMetricMode(val label: String, val unitSuffix: String, val testTag: String) {
    SCORE("Productivity", "/100", "analytics_metric_score"),
    STUDY("Study Time", "m", "analytics_metric_study"),
    STREAK("Focus Streak", "d", "analytics_metric_streak")
}

@Composable
fun ProductivityAnalyticsDashboard(
    summary: ThirtyDayAnalyticsSummary,
    studyTargetMinutes: Int = 60,
    modifier: Modifier = Modifier
) {
    val days = summary.days
    if (days.isEmpty()) return

    var selectedMetric by remember { mutableStateOf(AnalyticsMetricMode.SCORE) }
    var selectedDayIndex by remember(days.size) { mutableIntStateOf((days.size - 1).coerceAtLeast(0)) }
    val safeIndex = selectedDayIndex.coerceIn(0, days.lastIndex)
    val selectedDay = days[safeIndex]

    var chartReady by remember { mutableStateOf(false) }
    LaunchedEffect(summary, selectedMetric) {
        chartReady = true
    }
    val revealProgress by animateFloatAsState(
        targetValue = if (chartReady) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "analyticsReveal"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("thirty_day_analytics_dashboard"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 4 KPI Summary Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnalyticsKpiCard(
                label = "CURRENT STREAK",
                value = "${summary.currentStreakDays}d",
                subtext = "${summary.activeFocusDaysCount}/30 active days",
                icon = Icons.Rounded.EmojiEvents,
                accent = DeepEmerald,
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_current_streak")
            )
            AnalyticsKpiCard(
                label = "BEST 30D STREAK",
                value = "${summary.bestStreakInWindow}d",
                subtext = "Longest unbroken run",
                icon = Icons.Rounded.AutoAwesome,
                accent = GoldWarm,
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_best_streak")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnalyticsKpiCard(
                label = "30D STUDY TIME",
                value = formatMinutesCompact(summary.totalStudyMinutes30d),
                subtext = "${summary.totalMathSolved30d} math solved",
                icon = Icons.Rounded.Timer,
                accent = DeepEmerald,
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_study_30d")
            )
            AnalyticsKpiCard(
                label = "AVG FOCUS SCORE",
                value = "${summary.averageProductivityScore}/100",
                subtext = "${summary.totalBlocksPrevented30d} shields triggered",
                icon = Icons.Rounded.Shield,
                accent = GoldWarm,
                modifier = Modifier
                    .weight(1f)
                    .testTag("kpi_avg_score")
            )
        }

        // Main Interactive 30-Day Area / Line Chart Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.22f)),
            shadowElevation = 2.dp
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "30-DAY PRODUCTIVITY & STREAK",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp
                            ),
                            color = DeepEmerald
                        )
                        Text(
                            text = "Tap or drag across the curve to inspect any day",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                    summary.peakDay?.let { peak ->
                        StatusPill(
                            text = "Peak ${peak.shortDateLabel}",
                            color = GoldWarm
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalyticsMetricMode.entries.forEach { mode ->
                        val active = selectedMetric == mode
                        FilterChip(
                            selected = active,
                            onClick = { selectedMetric = mode },
                            label = {
                                Text(
                                    text = mode.label,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepEmerald,
                                selectedLabelColor = PureWhite,
                                containerColor = SurfaceSoft,
                                labelColor = InkSecondary
                            ),
                            modifier = Modifier.testTag(mode.testTag)
                        )
                    }
                }

                val values = remember(days, selectedMetric) {
                    days.map { day ->
                        when (selectedMetric) {
                            AnalyticsMetricMode.SCORE -> day.productivityScore.toFloat()
                            AnalyticsMetricMode.STUDY -> day.studyMinutes.toFloat()
                            AnalyticsMetricMode.STREAK -> day.streakDayNumber.toFloat()
                        }
                    }
                }
                val maxChartValue = remember(values, selectedMetric, studyTargetMinutes) {
                    val rawMax = values.maxOrNull() ?: 0f
                    when (selectedMetric) {
                        AnalyticsMetricMode.SCORE -> 100f
                        AnalyticsMetricMode.STUDY -> maxOf(rawMax, studyTargetMinutes.toFloat(), 30f)
                        AnalyticsMetricMode.STREAK -> maxOf(rawMax, 7f)
                    }
                }

                val targetValue = when (selectedMetric) {
                    AnalyticsMetricMode.SCORE -> 70f
                    AnalyticsMetricMode.STUDY -> studyTargetMinutes.toFloat()
                    AnalyticsMetricMode.STREAK -> null
                }

                // Selected Day Tooltip Inspector
                SelectedDayInspectorCard(
                    day = selectedDay,
                    metricMode = selectedMetric
                )

                // Interactive Smooth Area + Spline Chart Canvas
                val lineColor = if (selectedMetric == AnalyticsMetricMode.STREAK) GoldWarm else DeepEmerald
                val fillTopColor = lineColor.copy(alpha = 0.24f)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .width(34.dp)
                            .height(156.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatAxisValue(maxChartValue, selectedMetric),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = InkMuted
                        )
                        Text(
                            text = formatAxisValue(maxChartValue / 2f, selectedMetric),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = InkMuted
                        )
                        Text(
                            text = "0",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = InkMuted
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(156.dp)
                            .pointerInput(days.size) {
                                detectTapGestures { offset ->
                                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    selectedDayIndex = (frac * (days.size - 1)).roundToInt()
                                        .coerceIn(0, days.lastIndex)
                                }
                            }
                            .pointerInput(days.size) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    selectedDayIndex = (frac * (days.size - 1)).roundToInt()
                                        .coerceIn(0, days.lastIndex)
                                }
                            }
                            .testTag("thirty_day_spline_canvas")
                    ) {
                        val w = size.width
                        val h = size.height
                        val topPad = 10.dp.toPx()
                        val bottomPad = 10.dp.toPx()
                        val plotH = (h - topPad - bottomPad).coerceAtLeast(1f)

                        // Horizontal dashed gridlines
                        val gridEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                        listOf(0f, 0.5f, 1f).forEach { level ->
                            val gy = topPad + plotH * level
                            drawLine(
                                color = BorderLight,
                                start = Offset(0f, gy),
                                end = Offset(w, gy),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = gridEffect
                            )
                        }

                        // Goal threshold line
                        if (targetValue != null && targetValue <= maxChartValue) {
                            val ty = topPad + plotH * (1f - (targetValue / maxChartValue).coerceIn(0f, 1f))
                            drawLine(
                                color = GoldWarm.copy(alpha = 0.65f),
                                start = Offset(0f, ty),
                                end = Offset(w, ty),
                                strokeWidth = 1.3.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                            )
                        }

                        val count = values.size.coerceAtLeast(2)
                        val stepX = w / (count - 1).toFloat()
                        val pts = values.mapIndexed { idx, v ->
                            val x = idx * stepX
                            val norm = ((v / maxChartValue).coerceIn(0f, 1f)) * revealProgress
                            val y = topPad + plotH * (1f - norm)
                            Offset(x, y)
                        }

                        val linePath = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size) {
                                val prev = pts[i - 1]
                                val curr = pts[i]
                                val cx = (prev.x + curr.x) / 2f
                                cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                            }
                        }

                        val areaPath = Path().apply {
                            addPath(linePath)
                            lineTo(pts.last().x, topPad + plotH)
                            lineTo(pts.first().x, topPad + plotH)
                            close()
                        }

                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(fillTopColor, Color.Transparent),
                                startY = topPad,
                                endY = topPad + plotH
                            )
                        )

                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(
                                width = 2.6.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )

                        // Small subtle dots on active focus days
                        pts.forEachIndexed { idx, pt ->
                            if (days[idx].focusStreakActive && values[idx] > 0f) {
                                drawCircle(
                                    color = lineColor,
                                    radius = 2.4.dp.toPx(),
                                    center = pt
                                )
                            }
                        }

                        // Selected day vertical crosshair + glowing ring
                        val selPt = pts[safeIndex]
                        drawLine(
                            color = GoldWarm.copy(alpha = 0.75f),
                            start = Offset(selPt.x, topPad),
                            end = Offset(selPt.x, topPad + plotH),
                            strokeWidth = 1.4.dp.toPx()
                        )
                        drawCircle(
                            color = GoldWarm.copy(alpha = 0.28f),
                            radius = 9.dp.toPx(),
                            center = selPt
                        )
                        drawCircle(
                            color = SurfaceCard,
                            radius = 5.5.dp.toPx(),
                            center = selPt
                        )
                        drawCircle(
                            color = GoldWarm,
                            radius = 3.8.dp.toPx(),
                            center = selPt
                        )
                    }
                }

                // Bottom X-axis labels
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 34.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = days.first().shortDateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                    Text(
                        text = days[days.size / 2].shortDateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                    Text(
                        text = "Today (${days.last().shortDateLabel})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = DeepEmerald
                    )
                }
            }
        }

        // 30-Day Focus Streak Heatmap Grid (5 rows x 6 columns)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.35f)),
            shadowElevation = 1.dp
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "30-DAY FOCUS CONSISTENCY GRID",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp
                            ),
                            color = DeepEmerald
                        )
                        Text(
                            text = "Tap any tile to jump to that day's metrics",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                    StatusPill(
                        text = "${summary.activeFocusDaysCount}/30 days",
                        color = DeepEmerald
                    )
                }

                val rows = remember(days) { days.chunked(6) }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rows.forEach { rowDays ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowDays.forEach { day ->
                                val isSelected = day.dayIndex == safeIndex
                                val tileColor = when {
                                    day.productivityScore >= 70 -> DeepEmerald
                                    day.productivityScore >= 35 -> DeepEmerald.copy(alpha = 0.58f)
                                    day.focusStreakActive -> EmeraldLightBg
                                    else -> SurfaceMuted
                                }
                                val tileTextColor = when {
                                    day.productivityScore >= 35 -> PureWhite
                                    day.focusStreakActive -> DeepEmerald
                                    else -> InkMuted
                                }
                                val borderStroke = when {
                                    isSelected -> BorderStroke(2.dp, GoldWarm)
                                    day.productivityScore >= 70 -> BorderStroke(1.dp, GoldCrest.copy(alpha = 0.65f))
                                    day.focusStreakActive -> BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f))
                                    else -> BorderStroke(1.dp, BorderLight)
                                }

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedDayIndex = day.dayIndex }
                                        .testTag("streak_heatmap_day_${day.dayIndex}"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = tileColor,
                                    border = borderStroke
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = day.dayNumberLabel,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = MonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = tileTextColor,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Heatmap Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Idle", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                    Spacer(modifier = Modifier.width(6.dp))
                    HeatmapLegendDot(SurfaceMuted)
                    HeatmapLegendDot(EmeraldLightBg)
                    HeatmapLegendDot(DeepEmerald.copy(alpha = 0.58f))
                    HeatmapLegendDot(DeepEmerald)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Peak", style = MaterialTheme.typography.labelSmall, color = DeepEmerald, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SelectedDayInspectorCard(
    day: DailyProductivityPoint,
    metricMode: AnalyticsMetricMode
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("analytics_selected_day_card"),
        shape = RoundedCornerShape(14.dp),
        color = GoldSoftBg.copy(alpha = 0.48f),
        border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = day.shortDateLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary
                )
                val primaryVal = when (metricMode) {
                    AnalyticsMetricMode.SCORE -> "Score ${day.productivityScore}/100"
                    AnalyticsMetricMode.STUDY -> "${day.studyMinutes}m studied"
                    AnalyticsMetricMode.STREAK -> if (day.streakDayNumber > 0) "Streak Day #${day.streakDayNumber}" else "No active streak"
                }
                StatusPill(
                    text = primaryVal,
                    color = if (day.focusStreakActive) DeepEmerald else InkMuted
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Study: ${day.studyMinutes}m",
                    style = MaterialTheme.typography.labelMedium,
                    color = DeepEmerald
                )
                Text(
                    text = "Math: ${day.mathSolvedCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary
                )
                Text(
                    text = "Shields: ${day.blocksPrevented}",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary
                )
                if (day.screenTimeMinutes > 0) {
                    Text(
                        text = "Screen: ${formatMinutesCompact(day.screenTimeMinutes)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldWarm
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalyticsKpiCard(
    label: String,
    value: String,
    subtext: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    ),
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = accent,
                maxLines = 1
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HeatmapLegendDot(color: Color) {
    Box(
        modifier = Modifier
            .padding(horizontal = 2.dp)
            .size(12.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(color)
    )
}

private fun formatAxisValue(value: Float, mode: AnalyticsMetricMode): String {
    val intVal = value.roundToInt()
    return when (mode) {
        AnalyticsMetricMode.SCORE -> "$intVal"
        AnalyticsMetricMode.STUDY -> "${intVal}m"
        AnalyticsMetricMode.STREAK -> "${intVal}d"
    }
}

private fun formatMinutesCompact(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}
