package com.example.ui.screens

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ap_hif.fcx.FcxHorizonPoint
import com.example.ui.theme.MonoFontFamily
import kotlin.math.roundToInt

/**
 * Radial Attention Energy gauge using Material 3 theme colors.
 */
@Composable
internal fun AesEnergyArcGauge(
    score: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = modifier) {
        val stroke = 11.dp.toPx()
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(stroke / 2f, stroke / 2f)
        drawArc(
            color = trackColor,
            startAngle = 140f,
            sweepAngle = 260f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        val sweep = (score.coerceIn(0, 100) / 100f).coerceAtLeast(0.03f) * 260f
        drawArc(
            color = accent,
            startAngle = 140f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }
}

/**
 * Dual-path Future Consequence Simulator chart comparing Current Path vs Improved Path
 * cumulative distraction hours across 7 / 30 / 90 / 365 days with shaded savings gap.
 */
@Composable
internal fun FcxTrajectoryCanvas(
    horizons: List<FcxHorizonPoint>,
    currentColor: Color,
    improvedColor: Color,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    if (horizons.isEmpty()) return

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            val maxHours = horizons.maxOf { maxOf(it.currentPathDistractionHours, it.improvedPathDistractionHours) }
                .coerceAtLeast(1.0)
            val padLeft = 10.dp.toPx()
            val padRight = 10.dp.toPx()
            val padTop = 10.dp.toPx()
            val padBottom = 18.dp.toPx()
            val chartW = (size.width - padLeft - padRight).coerceAtLeast(1f)
            val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

            // Horizontal reference lines
            for (step in 0..3) {
                val y = padTop + chartH * (step / 3f)
                drawLine(
                    color = cs.outlineVariant.copy(alpha = 0.65f),
                    start = Offset(padLeft, y),
                    end = Offset(padLeft + chartW, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            fun xFor(index: Int): Float =
                if (horizons.size == 1) padLeft + chartW / 2f
                else padLeft + (chartW * index / (horizons.size - 1).toFloat())

            fun yFor(hours: Double): Float =
                padTop + chartH * (1f - (hours / maxHours).toFloat().coerceIn(0f, 1f))

            val curPath = Path()
            val impPath = Path()
            val bandPath = Path()

            horizons.forEachIndexed { idx, p ->
                val x = xFor(idx)
                val yc = yFor(p.currentPathDistractionHours)
                val yi = yFor(p.improvedPathDistractionHours)
                if (idx == 0) {
                    curPath.moveTo(x, yc)
                    impPath.moveTo(x, yi)
                    bandPath.moveTo(x, yc)
                } else {
                    curPath.lineTo(x, yc)
                    impPath.lineTo(x, yi)
                    bandPath.lineTo(x, yc)
                }
            }
            for (idx in horizons.lastIndex downTo 0) {
                bandPath.lineTo(xFor(idx), yFor(horizons[idx].improvedPathDistractionHours))
            }
            bandPath.close()

            drawPath(path = bandPath, color = improvedColor.copy(alpha = 0.16f))
            drawPath(
                path = curPath,
                color = currentColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = impPath,
                color = improvedColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            horizons.forEachIndexed { idx, p ->
                val x = xFor(idx)
                drawCircle(color = currentColor, radius = 4.5.dp.toPx(), center = Offset(x, yFor(p.currentPathDistractionHours)))
                drawCircle(color = improvedColor, radius = 4.5.dp.toPx(), center = Offset(x, yFor(p.improvedPathDistractionHours)))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            horizons.forEach { p ->
                Text(
                    text = "${p.days}d",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = cs.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FcxLegendDot("Current Path (est. hrs)", currentColor)
            FcxLegendDot("Improved Path (gap = saved)", improvedColor)
        }
    }
}

@Composable
private fun FcxLegendDot(label: String, color: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .height(8.dp)
                .padding(top = 0.dp),
            shape = RoundedCornerShape(4.dp),
            color = color
        ) {
            Text(text = "  ", style = MaterialTheme.typography.labelSmall)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun FcxHorizonCard(
    point: FcxHorizonPoint,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "${point.days} Days",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface
            )
            Text(
                text = "+${point.reclaimedHoursMid.roundToInt()} hrs",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = accent,
                maxLines = 1
            )
            Text(
                text = "Range ${point.reclaimedHoursLow}–${point.reclaimedHoursHigh}h",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Focus: ${point.currentPathFocusHours}h → ${point.improvedPathFocusHours}h",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
