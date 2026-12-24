package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.GuardSettingsState
import com.example.engine.JournalCryptoEngine
import com.example.engine.OfflineCalendarEngine
import com.example.engine.QiblaEngine
import com.example.engine.ZakatMirasEngine
import com.example.protection.FaithContentEngine
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldLightBg
import com.example.ui.theme.GoldCrest
import com.example.ui.theme.GoldCream
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.GoldWarm
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceSoft
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SacredMuslimToolsSection(
    settings: GuardSettingsState,
    onIncrementTasbih: () -> Unit,
    onResetTasbih: () -> Unit,
    onSetTasbihTarget: (Int) -> Unit,
    onUpdateKhatamProgress: (pagesRead: Int, targetDays: Int) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    // 1. Live SensorManager Qibla Compass
    var deviceAzimuthDeg by remember { mutableFloatStateOf(0f) }
    var compassSensorAvailable by remember { mutableStateOf(true) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (sensorManager == null || (rotationSensor == null && (accelSensor == null || magSensor == null))) {
            compassSensorAvailable = false
            onDispose { }
        } else {
            val gravity = FloatArray(3)
            val geomagnetic = FloatArray(3)
            val rotMatrix = FloatArray(9)
            val orientation = FloatArray(3)
            var hasGravity = false
            var hasMag = false

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    when (event.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR -> {
                            SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                            SensorManager.getOrientation(rotMatrix, orientation)
                            val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                            deviceAzimuthDeg = smoothAzimuth(deviceAzimuthDeg, deg)
                        }
                        Sensor.TYPE_ACCELEROMETER -> {
                            for (i in 0..2) gravity[i] = gravity[i] * 0.85f + event.values[i] * 0.15f
                            hasGravity = true
                        }
                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            for (i in 0..2) geomagnetic[i] = geomagnetic[i] * 0.85f + event.values[i] * 0.15f
                            hasMag = true
                        }
                    }
                    if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR && hasGravity && hasMag) {
                        if (SensorManager.getRotationMatrix(rotMatrix, null, gravity, geomagnetic)) {
                            SensorManager.getOrientation(rotMatrix, orientation)
                            val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                            deviceAzimuthDeg = smoothAzimuth(deviceAzimuthDeg, deg)
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            if (rotationSensor != null) {
                sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
            } else {
                sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
                sensorManager.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
            }
            onDispose { sensorManager.unregisterListener(listener) }
        }
    }

    val qiblaInfo = remember(settings.soldierLatitude, settings.soldierLongitude) {
        QiblaEngine.getQiblaInfo(settings.soldierLatitude, settings.soldierLongitude)
    }
    val needleAngle = QiblaEngine.relativeNeedleAngle(qiblaInfo.bearingDegrees, deviceAzimuthDeg.toDouble())
    val qiblaAligned = compassSensorAvailable &&
        QiblaEngine.isAlignedToQibla(qiblaInfo.bearingDegrees, deviceAzimuthDeg.toDouble())

    // Today & 2026–2050 Hijri calendar
    val todayCal = remember { Calendar.getInstance() }
    val todayY = todayCal.get(Calendar.YEAR)
    val todayM = todayCal.get(Calendar.MONTH) + 1
    val todayD = todayCal.get(Calendar.DAY_OF_MONTH)
    val todaySummary = remember(todayY, todayM, todayD, settings.soldierLatitude, settings.soldierLongitude) {
        OfflineCalendarEngine.analyzeDate(todayY, todayM, todayD, settings.soldierLatitude, settings.soldierLongitude)
    }
    val daysToRamadan = remember(todayY, todayM, todayD) {
        OfflineCalendarEngine.daysUntilNextRamadan(todayY, todayM, todayD)
    }
    var selectedHijriYear by remember { mutableIntStateOf(todayY.coerceIn(2026, 2050)) }
    var includeAyyamulBidh by remember { mutableStateOf(false) }
    val yearHijriDates = remember(selectedHijriYear, includeAyyamulBidh) {
        OfflineCalendarEngine.listKeyDatesForYear(selectedHijriYear)
            .filter { item ->
                val obs = item.hijri.specialObservance
                obs != null && (includeAyyamulBidh || !item.hijri.isAyyamulBidh || obs.contains("Ramadan") || obs.contains("Sha'ban") || obs.contains("Arafah") || obs.contains("Eid"))
            }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Card 1: Qibla Compass
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, if (qiblaAligned) GuardGreenSoft else DeepEmerald.copy(alpha = 0.25f)),
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Offline Qibla Compass",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = InkPrimary
                        )
                        Text(
                            text = "${settings.soldierCity} • ${qiblaInfo.distanceKm} km to Makkah",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                    StatusPill(
                        text = if (qiblaAligned) "ALIGNED" else String.format(Locale.US, "%.0f° %s", qiblaInfo.bearingDegrees, qiblaInfo.cardinalLabel),
                        color = if (qiblaAligned) GuardGreenSoft else DeepEmerald
                    )
                }

                Box(modifier = Modifier.size(176.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val radius = size.minDimension / 2f - 10f
                        val center = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(color = Color(0xFFECFDF5), radius = radius)
                        drawCircle(color = Color(0xFF04523A), radius = radius, style = Stroke(width = 4f))
                        drawCircle(color = Color(0xFFF59E0B).copy(alpha = 0.45f), radius = radius * 0.72f, style = Stroke(width = 2f))

                        // North reference tick rotated opposite to device azimuth
                        rotate(degrees = -deviceAzimuthDeg, pivot = center) {
                            drawLine(
                                color = Color(0xFFB91C1C),
                                start = Offset(center.x, center.y - radius + 4f),
                                end = Offset(center.x, center.y - radius + 22f),
                                strokeWidth = 5f
                            )
                        }

                        // Qibla pointer needle
                        rotate(degrees = needleAngle, pivot = center) {
                            val arrowPath = Path().apply {
                                moveTo(center.x, center.y - radius * 0.78f)
                                lineTo(center.x - 16f, center.y + 12f)
                                lineTo(center.x, center.y + 2f)
                                lineTo(center.x + 16f, center.y + 12f)
                                close()
                            }
                            drawPath(arrowPath, color = if (qiblaAligned) Color(0xFF047857) else Color(0xFFD97706))
                        }
                        drawCircle(color = Color(0xFF04523A), radius = 8f, center = center)
                    }
                }

                Text(
                    text = if (compassSensorAvailable) {
                        "Bearing ${String.format(Locale.US, "%.1f°", qiblaInfo.bearingDegrees)} (${qiblaInfo.cardinalLabel}) • Hold phone flat away from magnets"
                    } else {
                        "True-North Qibla Bearing: ${String.format(Locale.US, "%.1f°", qiblaInfo.bearingDegrees)} (${qiblaInfo.cardinalLabel})"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Card 2: 2026–2050 Hijri Calendar & Ramadan Countdown
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.45f)),
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = "Hijri Calendar", tint = DeepEmerald)
                        Column {
                            Text(
                                text = "Hijri Calendar (2026–2050)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = InkPrimary
                            )
                            Text(
                                text = "${todaySummary.hijri.day} ${todaySummary.hijri.monthName} ${todaySummary.hijri.year} AH",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = DeepEmerald
                            )
                        }
                    }
                    StatusPill(
                        text = if (daysToRamadan == 0) "RAMADAN" else "${daysToRamadan}d to Ramadan",
                        color = GoldWarm
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (todaySummary.isMondayOrThursday) {
                        StatusPill(text = "Sunnah Fasting Day (${todaySummary.dayOfWeekName})", color = GuardGreenSoft)
                    }
                    if (todaySummary.hijri.isAyyamulBidh) {
                        StatusPill(text = "Ayyamul Bidh (13–15)", color = DeepEmerald)
                    }
                    todaySummary.hijri.specialObservance?.let {
                        StatusPill(text = it, color = GoldWarm)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Observances in $selectedHijriYear",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (selectedHijriYear > 2026) selectedHijriYear-- },
                            enabled = selectedHijriYear > 2026,
                            modifier = Modifier.size(48.dp).testTag("hijri_prev_year")
                        ) {
                            Text("-", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                        }
                        Text(
                            text = "$selectedHijriYear",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = DeepEmerald
                        )
                        IconButton(
                            onClick = { if (selectedHijriYear < 2050) selectedHijriYear++ },
                            enabled = selectedHijriYear < 2050,
                            modifier = Modifier.size(48.dp).testTag("hijri_next_year")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Next Year", tint = InkPrimary)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Include Monthly Ayyamul Bidh (13–15)", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    Switch(
                        checked = includeAyyamulBidh,
                        onCheckedChange = { includeAyyamulBidh = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = DeepEmerald)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    yearHijriDates.take(14).forEach { item ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceSoft,
                            border = BorderStroke(1.dp, BorderLight)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.hijri.specialObservance ?: "",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "${item.hijri.day} ${item.hijri.monthName} ${item.hijri.year} AH",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DeepEmerald
                                    )
                                }
                                Text(
                                    text = item.dateKey,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = InkSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Card 3: Digital Tasbih, Post-Salah Adhkar & 604-Page Khatam Planner
        var adhkarIndex by remember { mutableIntStateOf(0) }
        val currentAdhkar = FaithContentEngine.postSalahAdhkar[adhkarIndex % FaithContentEngine.postSalahAdhkar.size]
        val khatamPlan = remember(settings.khatamPagesRead, settings.khatamTargetDays) {
            JournalCryptoEngine.computeKhatamPlan(settings.khatamPagesRead, settings.khatamTargetDays)
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f)),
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
                    Text(
                        text = "Tasbih Counter & Khatam",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary
                    )
                    StatusPill(text = "Total ${settings.tasbihTotalAllTime}", color = DeepEmerald)
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val targetLabel = if (settings.tasbihTarget > 0) " / ${settings.tasbihTarget}" else " (∞)"
                    Surface(
                        modifier = Modifier
                            .size(132.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onIncrementTasbih()
                            }
                            .testTag("tasbih_tap_button"),
                        shape = CircleShape,
                        color = DeepEmerald,
                        border = BorderStroke(3.dp, GoldCrest),
                        shadowElevation = 3.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${settings.tasbihCount}",
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = PureWhite
                            )
                            Text(
                                text = "TAP$targetLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldCream
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(33 to "33", 99 to "99", 0 to "∞").forEach { (tgt, label) ->
                            FilterChip(
                                selected = settings.tasbihTarget == tgt,
                                onClick = { onSetTasbihTarget(tgt) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldLightBg,
                                    selectedLabelColor = DeepEmerald
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                        IconButton(
                            onClick = onResetTasbih,
                            modifier = Modifier.size(48.dp).testTag("tasbih_reset_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset Tasbih", tint = InkSecondary)
                        }
                    }
                }

                // Post-Salah Adhkar
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldLightBg,
                    border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f))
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
                                text = currentAdhkar.title,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = DeepEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { adhkarIndex = (adhkarIndex + 1) % FaithContentEngine.postSalahAdhkar.size },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Next Dhikr", color = GoldWarm, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            text = currentAdhkar.primaryText,
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        Text(
                            text = "${currentAdhkar.secondaryText} (${currentAdhkar.reference})",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }

                HorizontalDivider(color = BorderLight)

                // 604-Page Khatam Planner
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = "Quran Khatam", tint = DeepEmerald)
                        Text(
                            text = "Quran Khatam Planner (604p)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = InkPrimary
                        )
                    }
                    Text(
                        text = "${khatamPlan.pagesRead}/604 (${khatamPlan.progressPercent}%)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = DeepEmerald
                    )
                }

                LinearProgressIndicator(
                    progress = { (khatamPlan.progressPercent / 100f).coerceIn(0f, 1f) },
                    color = DeepEmerald,
                    trackColor = SurfaceMuted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )

                Text(
                    text = "Goal (${khatamPlan.targetDays}d): ~${String.format(Locale.US, "%.1f", khatamPlan.pagesPerDay)} pages/day (${String.format(Locale.US, "%.1f", khatamPlan.pagesPerPrayer)}/Salah)",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(-1 to "-1p", 1 to "+1p", 5 to "+5p", 20 to "+1 Juz").forEach { (delta, label) ->
                        OutlinedButton(
                            onClick = {
                                onUpdateKhatamProgress(
                                    (settings.khatamPagesRead + delta).coerceIn(0, 604),
                                    settings.khatamTargetDays
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = DeepEmerald)
                        }
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 30, 60, 90).forEach { days ->
                        FilterChip(
                            selected = settings.khatamTargetDays == days,
                            onClick = { onUpdateKhatamProgress(settings.khatamPagesRead, days) },
                            label = { Text("${days}d") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }
        }

        // Card 4: Zakat, Sadaqatul Fitr & Miras Inheritance Calculator
        ZakatAndMirasCard()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ZakatAndMirasCard() {
    var mode by remember { mutableIntStateOf(0) } // 0 = Zakat & Fitr, 1 = Miras

    var cashInput by remember { mutableStateOf("100000") }
    var goldGramsInput by remember { mutableStateOf("0") }
    var silverGramsInput by remember { mutableStateOf("0") }
    var investInput by remember { mutableStateOf("0") }
    var debtInput by remember { mutableStateOf("0") }
    var fitrMembers by remember { mutableIntStateOf(1) }
    var useSilverNisab by remember { mutableStateOf(true) }

    val zakatRes = remember(cashInput, goldGramsInput, silverGramsInput, investInput, debtInput, fitrMembers, useSilverNisab) {
        ZakatMirasEngine.calculateZakat(
            ZakatMirasEngine.ZakatInput(
                cashAndBank = cashInput.toDoubleOrNull() ?: 0.0,
                goldGrams = goldGramsInput.toDoubleOrNull() ?: 0.0,
                silverGrams = silverGramsInput.toDoubleOrNull() ?: 0.0,
                investmentsAndShares = investInput.toDoubleOrNull() ?: 0.0,
                immediateLiabilities = debtInput.toDoubleOrNull() ?: 0.0,
                useSilverNisab = useSilverNisab,
                familyMembersForFitr = fitrMembers
            )
        )
    }

    var estateInput by remember { mutableStateOf("1000000") }
    var spouseState by remember { mutableStateOf(ZakatMirasEngine.DeceasedSpouse.HUSBAND_DIED_LEAVE_WIFE) }
    var fatherAlive by remember { mutableStateOf(false) }
    var motherAlive by remember { mutableStateOf(true) }
    var sonsCount by remember { mutableIntStateOf(1) }
    var daughtersCount by remember { mutableIntStateOf(1) }
    var brothersCount by remember { mutableIntStateOf(0) }
    var sistersCount by remember { mutableIntStateOf(0) }

    val mirasRes = remember(estateInput, spouseState, fatherAlive, motherAlive, sonsCount, daughtersCount, brothersCount, sistersCount) {
        ZakatMirasEngine.calculateMiras(
            ZakatMirasEngine.MirasInput(
                netEstateValue = estateInput.toDoubleOrNull() ?: 0.0,
                spouseState = spouseState,
                fatherAlive = fatherAlive,
                motherAlive = motherAlive,
                sonsCount = sonsCount,
                daughtersCount = daughtersCount,
                fullBrothersCount = brothersCount,
                fullSistersCount = sistersCount
            )
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Star, contentDescription = "Zakat & Miras", tint = GoldWarm)
                Text(
                    text = "Zakat, Fitr & Miras Calculator",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("Zakat & Fitr", "Miras (Inheritance)").forEachIndexed { idx, label ->
                    val selected = mode == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { mode = idx }
                            .testTag("calc_mode_$idx"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) DeepEmerald else SurfaceSoft,
                        border = BorderStroke(1.dp, if (selected) DeepEmerald else BorderLight)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) PureWhite else InkPrimary
                            )
                        }
                    }
                }
            }

            if (mode == 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cashInput,
                        onValueChange = { cashInput = it },
                        label = { Text("Cash & Bank") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = investInput,
                        onValueChange = { investInput = it },
                        label = { Text("Business / Stock") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = goldGramsInput,
                        onValueChange = { goldGramsInput = it },
                        label = { Text("Gold (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = silverGramsInput,
                        onValueChange = { silverGramsInput = it },
                        label = { Text("Silver (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = debtInput,
                        onValueChange = { debtInput = it },
                        label = { Text("Debt Due") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (useSilverNisab) "Nisab: Silver (612.36g)" else "Nisab: Gold (87.48g)",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Switch(
                        checked = useSilverNisab,
                        onCheckedChange = { useSilverNisab = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = DeepEmerald)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Fitr Family Members: $fitrMembers", style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                    Row {
                        IconButton(onClick = { if (fitrMembers > 0) fitrMembers-- }, modifier = Modifier.size(48.dp)) {
                            Text("-", style = MaterialTheme.typography.titleLarge)
                        }
                        IconButton(onClick = { fitrMembers++ }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add Member")
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldLightBg,
                    border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (zakatRes.isZakatDue) {
                                "Zakat Due (2.5%): ${formatWholeAmount(zakatRes.zakatPayable)}"
                            } else {
                                "Below Nisab (${formatWholeAmount(zakatRes.nisabThreshold)}): Zakat = 0"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = DeepEmerald
                        )
                        Text(
                            text = "Net Wealth: ${formatWholeAmount(zakatRes.netZakatableWealth)} • Sadaqatul Fitr: ${formatWholeAmount(zakatRes.fitrPayable)} • Total Charitable: ${formatWholeAmount(zakatRes.totalCharitableDue)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = estateInput,
                    onValueChange = { estateInput = it },
                    label = { Text("Net Estate Value") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        ZakatMirasEngine.DeceasedSpouse.NONE to "No Spouse",
                        ZakatMirasEngine.DeceasedSpouse.HUSBAND_DIED_LEAVE_WIFE to "Wife Survives",
                        ZakatMirasEngine.DeceasedSpouse.WIFE_DIED_LEAVE_HUSBAND to "Husband Survives"
                    ).forEach { (st, lbl) ->
                        FilterChip(
                            selected = spouseState == st,
                            onClick = { spouseState = st },
                            label = { Text(lbl) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Father", style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.width(6.dp))
                        Switch(checked = fatherAlive, onCheckedChange = { fatherAlive = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Mother", style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.width(6.dp))
                        Switch(checked = motherAlive, onCheckedChange = { motherAlive = it })
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    HeirCounter("Sons", sonsCount, { if (sonsCount > 0) sonsCount-- }, { sonsCount++ })
                    HeirCounter("Daughters", daughtersCount, { if (daughtersCount > 0) daughtersCount-- }, { daughtersCount++ })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    HeirCounter("Brothers", brothersCount, { if (brothersCount > 0) brothersCount-- }, { brothersCount++ })
                    HeirCounter("Sisters", sistersCount, { if (sistersCount > 0) sistersCount-- }, { sistersCount++ })
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = GoldSoftBg,
                    border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = mirasRes.note,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = InkPrimary
                        )
                        mirasRes.shares.forEach { share ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${share.heirLabel} (${share.count}x • ${share.shareFractionLabel})",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = InkPrimary
                                )
                                Text(
                                    text = "${share.percentage}% (${formatWholeAmount(share.totalAmount)})",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = DeepEmerald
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
private fun HeirCounter(
    label: String,
    count: Int,
    onDec: () -> Unit,
    onInc: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$label: $count", style = MaterialTheme.typography.bodySmall, color = InkPrimary)
        IconButton(onClick = onDec, modifier = Modifier.size(48.dp)) {
            Text("-", style = MaterialTheme.typography.titleMedium)
        }
        IconButton(onClick = onInc, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Add, contentDescription = "Add $label", modifier = Modifier.size(18.dp))
        }
    }
}

private fun smoothAzimuth(prev: Float, next: Float): Float {
    var diff = next - prev
    while (diff > 180f) diff -= 360f
    while (diff < -180f) diff += 360f
    return ((prev + diff * 0.22f) % 360f + 360f) % 360f
}

private fun formatWholeAmount(value: Double): String =
    if (value.isFinite()) value.roundToLong().toString() else "0"
