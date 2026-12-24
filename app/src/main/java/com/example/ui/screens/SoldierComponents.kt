package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.OfflineQrScannerView
import com.example.alarm.WakeUpQrEngine
import com.example.soldier.AnnualPrayerSchedule
import com.example.soldier.DayPrayerTimes
import com.example.soldier.PrayerMadhab
import com.example.soldier.PrayerTimeEngine
import com.example.soldier.WorldCityPreset
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlarmCardBg
import com.example.ui.theme.AlarmCardBorder
import com.example.ui.theme.BorderLight
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.ProtectionCardBg
import com.example.ui.theme.ProtectionCardBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite
import java.util.Calendar
import java.util.Locale

@Composable
fun AnnualTimetableCard(
    language: String,
    schedule: AnnualPrayerSchedule?,
    todayDateKey: String
) {
    var expanded by remember { mutableStateOf(false) }
    val currentMonth = remember { Calendar.getInstance().get(Calendar.MONTH) + 1 }
    var selectedMonth by remember { mutableIntStateOf(currentMonth) }
    val monthNames = remember {
        listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    }

    val monthDays: List<DayPrayerTimes> = remember(schedule, selectedMonth, expanded) {
        if (!expanded || schedule == null) {
            emptyList()
        } else {
            schedule.days.values
                .filter { it.month == selectedMonth }
                .sortedBy { it.day }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { expanded = !expanded }
                    .padding(vertical = 4.dp)
                    .testTag("soldier_annual_timetable_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ProtectionCardBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = GuardGreenSoft,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Full 1-Year Timetable (${schedule?.year ?: PrayerTimeEngine.currentYear()})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                        Text(
                            text = if (schedule != null) {
                                "${schedule.days.size} days • ${schedule.city} • ${schedule.madhab.displayName}"
                            } else {
                                "Tap to view all 12 months offline"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse timetable" else "Expand timetable",
                    tint = InkSecondary
                )
            }

            if (expanded && schedule != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    monthNames.forEachIndexed { idx, label ->
                        val monthNum = idx + 1
                        FilterChip(
                            selected = selectedMonth == monthNum,
                            onClick = { selectedMonth = monthNum },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GuardGreen,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }

                // Column Headers
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceSoft)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimetableCell("Day", modifier = Modifier.weight(0.75f), bold = true, alignLeft = true)
                    TimetableCell("Fajr", modifier = Modifier.weight(1f), bold = true)
                    TimetableCell("Sun", modifier = Modifier.weight(1f), bold = true)
                    TimetableCell("Dhuhr", modifier = Modifier.weight(1f), bold = true)
                    TimetableCell("Asr", modifier = Modifier.weight(1f), bold = true)
                    TimetableCell("Magh", modifier = Modifier.weight(1f), bold = true)
                    TimetableCell("Isha", modifier = Modifier.weight(1f), bold = true)
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    monthDays.forEach { d ->
                        val isToday = d.dateKey == todayDateKey
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isToday) ProtectionCardBg else SurfaceWhite)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TimetableCell(
                                text = String.format(Locale.US, "%02d", d.day),
                                modifier = Modifier.weight(0.75f),
                                bold = isToday,
                                highlight = isToday,
                                alignLeft = true
                            )
                            TimetableCell(d.fajr, Modifier.weight(1f), isToday, isToday)
                            TimetableCell(d.sunrise, Modifier.weight(1f), isToday, isToday)
                            TimetableCell(d.dhuhr, Modifier.weight(1f), isToday, isToday)
                            TimetableCell(d.asr, Modifier.weight(1f), isToday, isToday)
                            TimetableCell(d.maghrib, Modifier.weight(1f), isToday, isToday)
                            TimetableCell(d.isha, Modifier.weight(1f), isToday, isToday)
                        }
                        if (isToday) {
                            HorizontalDivider(color = GuardGreen.copy(alpha = 0.3f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimetableCell(
    text: String,
    modifier: Modifier = Modifier,
    bold: Boolean = false,
    highlight: Boolean = false,
    alignLeft: Boolean = false
) {
    Text(
        text = text,
        modifier = modifier,
        textAlign = if (alignLeft) TextAlign.Start else TextAlign.Center,
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = MonoFontFamily,
            fontSize = 10.5.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
        ),
        color = if (highlight) GuardGreenSoft else InkPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun SoldierLocationMethodDialog(
    language: String,
    currentCity: String,
    currentCountry: String,
    currentMethodId: Int,
    currentMadhab: PrayerMadhab,
    onSelectWorldCity: (WorldCityPreset) -> Unit,
    onSaveCustomCity: (String, String, Int) -> Unit,
    onSelectMethod: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var customCity by remember { mutableStateOf(currentCity) }
    var customCountry by remember { mutableStateOf(currentCountry) }
    var selectedMethodId by remember { mutableIntStateOf(currentMethodId) }
    var showCustomForm by remember { mutableStateOf(false) }

    val filteredCities = remember(searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) {
            PrayerTimeEngine.worldCities
        } else {
            PrayerTimeEngine.worldCities.filter {
                it.city.lowercase(Locale.US).contains(q) ||
                    it.country.lowercase(Locale.US).contains(q) ||
                    it.countryCode.lowercase(Locale.US).contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        title = {
            Text(
                text = "City & Calculation Method",
                color = InkPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Active Madhab: ${currentMadhab.displayName}. Choose any global city or customize regional angle method.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !showCustomForm,
                        onClick = { showCustomForm = false },
                        label = { Text("World Cities") }
                    )
                    FilterChip(
                        selected = showCustomForm,
                        onClick = { showCustomForm = true },
                        label = { Text("Custom City / Method") }
                    )
                }

                if (!showCustomForm) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search city or country...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 270.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredCities, key = { "${it.city}_${it.countryCode}" }) { preset ->
                            val isSelected = preset.city.equals(currentCity, ignoreCase = true)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSelectWorldCity(preset)
                                        onDismiss()
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) ProtectionCardBg else SurfaceSoft,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) GuardGreen else BorderLight
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Place,
                                            contentDescription = null,
                                            tint = if (isSelected) GuardGreenSoft else InkMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "${preset.city}, ${preset.country}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = InkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${PrayerTimeEngine.methodOptionById(preset.recommendedMethodId).shortName} • ${preset.timezoneId}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkSecondary
                                            )
                                        }
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = GuardGreenSoft,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = customCity,
                        onValueChange = { customCity = it },
                        label = { Text("City Name (e.g. Sylhet, London)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customCountry,
                        onValueChange = { customCountry = it },
                        label = { Text("Country (e.g. Bangladesh, UK)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Calculation Authority / Method:",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPrimary
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 170.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(PrayerTimeEngine.calculationMethods, key = { it.id }) { m ->
                            val isSel = selectedMethodId == m.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedMethodId = m.id },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSel) AlarmCardBg else SurfaceSoft,
                                border = BorderStroke(1.dp, if (isSel) NeonBlue else BorderLight)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = m.shortName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = InkPrimary
                                        )
                                        Text(
                                            text = "${m.fullName} (Fajr ${m.fajrAngle}°)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isSel) {
                                        StatusPill("Selected", NeonBlueSoft)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (showCustomForm) {
                Button(
                    onClick = {
                        if (customCity.isNotBlank() && customCountry.isNotBlank()) {
                            onSaveCustomCity(customCity, customCountry, selectedMethodId)
                        } else {
                            onSelectMethod(selectedMethodId)
                        }
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GuardGreen)
                ) {
                    Text("Save & Sync 1 Year", color = PureWhite)
                }
            } else {
                OutlinedButton(
                    onClick = {
                        onSelectMethod(selectedMethodId)
                        onDismiss()
                    }
                ) {
                    Text("Done", color = InkPrimary)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = InkSecondary)
            }
        }
    )
}

@Composable
fun SoldierPrayerQrScannerDialog(
    targetWaqtLabel: String,
    isRecoveryFromLock: Boolean,
    onVerified: () -> Unit,
    onDismiss: () -> Unit
) {
    var verified by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        title = {
            Text(
                text = if (verified) {
                    "$targetWaqtLabel Verified!"
                } else if (isRecoveryFromLock) {
                    "Unlock via $targetWaqtLabel Prayer QR"
                } else {
                    "Scan Prayer QR ($targetWaqtLabel)"
                },
                color = if (verified) GuardGreenSoft else InkPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (verified) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = ProtectionCardBg,
                        border = BorderStroke(1.dp, ProtectionCardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Prayer Verified",
                                tint = GuardGreenSoft,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Alhamdulillah! $targetWaqtLabel prayer verified.",
                                style = MaterialTheme.typography.titleMedium,
                                color = GuardGreenSoft,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Your apps remain unlocked until the next prayer waqt starts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    OfflineQrScannerView(
                        expectedPayload = WakeUpQrEngine.SOLDIER_PRAYER_QR_PAYLOAD,
                        permissionRationaleText = "Allow camera access so SOLDIER can scan your Prayer Mat QR Poster completely offline.",
                        wrongQrText = "Wrong QR code — scan the SOLDIER Prayer QR Poster (not Wake-Up Alarm QR).",
                        verifiedBannerText = "Prayer Verified! Apps Unlocked.",
                        scannerHintText = "Point rear camera at your Prayer Mat QR Poster",
                        onValidQrScanned = {
                            if (!verified) {
                                verified = true
                                onVerified()
                            }
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (verified) "Done" else "Close", color = GuardGreenSoft, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun IslamicPrayerPosterPreviewDialog(
    qrBitmap: ImageBitmap,
    onDownloadPdf: () -> Unit,
    onDismiss: () -> Unit
) {
    val parchmentBg = Color(0xFFFFFDF7)
    val parchmentCard = Color(0xFFFDF9EE)
    val emeraldDeep = Color(0xFF064E3B)
    val emeraldMid = Color(0xFF059669)
    val antiqueGold = Color(0xFFB45309)
    val warmGold = Color(0xFFD97706)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        title = {
            Text(
                text = "Islamic Prayer Poster",
                color = emeraldDeep,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = parchmentBg,
                    border = BorderStroke(2.5.dp, emeraldDeep),
                    shadowElevation = 4.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(6.dp)
                    ) {
                        // Inner gold + corner Rub el Hizb ornament frame
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawRect(
                                color = warmGold,
                                topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                                size = Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()),
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                            val corners = listOf(
                                Offset(12.dp.toPx(), 12.dp.toPx()),
                                Offset(size.width - 12.dp.toPx(), 12.dp.toPx()),
                                Offset(12.dp.toPx(), size.height - 12.dp.toPx()),
                                Offset(size.width - 12.dp.toPx(), size.height - 12.dp.toPx())
                            )
                            val half = 6.dp.toPx()
                            corners.forEach { c ->
                                drawRect(
                                    color = emeraldDeep,
                                    topLeft = Offset(c.x - half, c.y - half),
                                    size = Size(half * 2, half * 2),
                                    style = Stroke(width = 1.dp.toPx())
                                )
                                rotate(45f, pivot = c) {
                                    drawRect(
                                        color = warmGold,
                                        topLeft = Offset(c.x - half, c.y - half),
                                        size = Size(half * 2, half * 2),
                                        style = Stroke(width = 1.dp.toPx())
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Crescent Medallion
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(emeraldDeep),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val c = Offset(size.width / 2f, size.height / 2f)
                                    drawCircle(
                                        color = warmGold,
                                        radius = size.minDimension / 2f - 1.dp.toPx(),
                                        style = Stroke(1.5.dp.toPx())
                                    )
                                    drawCircle(
                                        color = Color(0xFFFEF3C7),
                                        radius = 7.dp.toPx(),
                                        center = Offset(c.x - 1.dp.toPx(), c.y)
                                    )
                                    drawCircle(
                                        color = emeraldDeep,
                                        radius = 6.dp.toPx(),
                                        center = Offset(c.x + 2.5.dp.toPx(), c.y - 1.dp.toPx())
                                    )
                                }
                            }

                            Text(
                                text = "BISMILLAHIR RAHMANIR RAHIM",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp
                                ),
                                color = antiqueGold,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "GUARD YOUR SALAH",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = InkPrimary,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "\"Indeed, prayer has been decreed upon the believers at specified times.\" — Qur'an 4:103",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 11.sp
                                ),
                                color = InkSecondary,
                                textAlign = TextAlign.Center
                            )

                            // Mihrab Arch Frame around QR
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val w = size.width
                                    val h = size.height
                                    val shoulderY = h * 0.24f
                                    val mihrab = Path().apply {
                                        moveTo(0f, h)
                                        lineTo(0f, shoulderY)
                                        quadraticTo(0f, 12.dp.toPx(), w / 2f, 0f)
                                        quadraticTo(w, 12.dp.toPx(), w, shoulderY)
                                        lineTo(w, h)
                                        close()
                                    }
                                    drawPath(mihrab, color = parchmentCard)
                                    drawPath(mihrab, color = emeraldDeep, style = Stroke(2.dp.toPx()))
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 24.dp, bottom = 14.dp, start = 18.dp, end = 18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = emeraldDeep
                                    ) {
                                        Text(
                                            text = "MUSALLA VERIFICATION QR",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.8.sp
                                            ),
                                            color = PureWhite,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = PureWhite,
                                        border = BorderStroke(1.2.dp, emeraldMid),
                                        modifier = Modifier.size(164.dp)
                                    ) {
                                        Image(
                                            bitmap = qrBitmap,
                                            contentDescription = "Islamic Prayer Mat QR Poster",
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(8.dp)
                                        )
                                    }

                                    Text(
                                        text = "MUSALLA CODE: ${WakeUpQrEngine.SOLDIER_PRAYER_QR_PAYLOAD}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = antiqueGold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            Text(
                                text = "FAJR • DHUHR • ASR • MAGHRIB • ISHA",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = emeraldDeep,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onDownloadPdf()
                },
                colors = ButtonDefaults.buttonColors(containerColor = emeraldDeep)
            ) {
                Text("Save A4 PDF", color = PureWhite)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = InkSecondary)
            }
        }
    )
}
