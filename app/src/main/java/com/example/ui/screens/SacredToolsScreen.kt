package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.SoundscapePreset
import com.example.audio.SoundscapeUiState
import com.example.data.local.AppReligion
import com.example.data.local.GuardSettingsState
import com.example.engine.OfflineCalendarEngine
import com.example.engine.WellbeingDetoxEngine
import com.example.protection.FaithContentEngine
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldLightBg
import com.example.ui.theme.GoldCrest
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.GoldWarm
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

@Composable
fun SacredToolsScreen(
    settings: GuardSettingsState,
    soundscapeState: SoundscapeUiState,
    onIncrementTasbih: () -> Unit,
    onResetTasbih: () -> Unit,
    onSetTasbihTarget: (Int) -> Unit,
    onUpdateKhatamProgress: (pagesRead: Int, targetDays: Int) -> Unit,
    onUpdateSabbathConfig: (enabled: Boolean, dayOfWeek: Int, startMinute: Int, endMinute: Int) -> Unit,
    onToggleSingingBowlAmbient: () -> Unit,
    onStrikeBowl: () -> Unit,
    onBack: () -> Unit
) {
    val defaultTab = when (settings.resolvedReligion) {
        AppReligion.ISLAM -> 0
        AppReligion.HINDUISM -> 1
        AppReligion.BUDDHISM -> 2
        AppReligion.CHRISTIANITY -> 3
        AppReligion.OTHER -> 4
    }
    var activeTab by remember { mutableIntStateOf(defaultTab) }
    val tabs = listOf("Islam", "Hindu", "Buddhist", "Christian", "Stoic & Search")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ModuleTopBar(
            title = "Sacred & Focus Tools",
            subtitle = "100% Offline • Multi-Year Calendar & Utilities",
            accentColor = DeepEmerald,
            onBack = onBack
        )

        Row(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val selected = activeTab == idx
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { activeTab = idx }
                        .testTag("sacred_tab_$idx"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) DeepEmerald else SurfaceSoft,
                    border = BorderStroke(1.dp, if (selected) DeepEmerald else BorderLight)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) PureWhite else InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTab) {
                0 -> SacredMuslimToolsSection(
                    settings = settings,
                    onIncrementTasbih = onIncrementTasbih,
                    onResetTasbih = onResetTasbih,
                    onSetTasbihTarget = onSetTasbihTarget,
                    onUpdateKhatamProgress = onUpdateKhatamProgress
                )
                1 -> HinduPanchangaSection(settings = settings)
                2 -> BuddhistMindfulnessSection(
                    settings = settings,
                    soundscapeState = soundscapeState,
                    onToggleSingingBowlAmbient = onToggleSingingBowlAmbient,
                    onStrikeBowl = onStrikeBowl
                )
                3 -> ChristianLectioSabbathSection(
                    settings = settings,
                    onUpdateSabbathConfig = onUpdateSabbathConfig
                )
                else -> StoicAndSearchSection()
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HinduPanchangaSection(settings: GuardSettingsState) {
    val cal = remember { Calendar.getInstance() }
    val todayY = cal.get(Calendar.YEAR)
    val todayM = cal.get(Calendar.MONTH) + 1
    val todayD = cal.get(Calendar.DAY_OF_MONTH)
    val panchanga = remember(todayY, todayM, todayD, settings.soldierLatitude, settings.soldierLongitude) {
        OfflineCalendarEngine.calculateHinduPanchanga(todayY, todayM, todayD, settings.soldierLatitude, settings.soldierLongitude)
    }
    var selectedYear by remember { mutableIntStateOf(todayY.coerceIn(2026, 2050)) }
    val yearDates = remember(selectedYear, settings.soldierLatitude, settings.soldierLongitude) {
        OfflineCalendarEngine.listKeyDatesForYear(selectedYear, settings.soldierLatitude, settings.soldierLongitude)
            .filter { it.hindu.isEkadashi || it.hindu.isPurnima || it.hindu.isAmavasya }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.45f)),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hindu Panchanga & Brahma Muhurta",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary
                    )
                    Text(
                        text = "${panchanga.paksha} • ${panchanga.tithiName} (Tithi ${panchanga.tithiNumber})",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = DeepEmerald
                    )
                }
                when {
                    panchanga.isEkadashi -> StatusPill("EKADASHI", GoldWarm)
                    panchanga.isPurnima -> StatusPill("PURNIMA", DeepEmerald)
                    panchanga.isAmavasya -> StatusPill("AMAVASYA", InkSecondary)
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = GoldSoftBg,
                border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Brahma Muhurta Today: ${panchanga.brahmaMuhurtaStart} – ${panchanga.brahmaMuhurtaEnd}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary
                    )
                    Text(
                        text = "${settings.soldierCity}: Sunrise ${panchanga.sunriseLabel} • Sunset ${panchanga.sunsetLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Ekadashi / Purnima / Amavasya ($selectedYear)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = InkPrimary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (selectedYear > 2026) selectedYear-- }, enabled = selectedYear > 2026, modifier = Modifier.size(48.dp)) {
                        Text("-", style = MaterialTheme.typography.titleLarge)
                    }
                    Text("$selectedYear", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = DeepEmerald)
                    IconButton(onClick = { if (selectedYear < 2050) selectedYear++ }, enabled = selectedYear < 2050, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = "Next Year")
                    }
                }
            }

            yearDates.take(15).forEach { item ->
                val tag = when {
                    item.hindu.isPurnima -> "Purnima"
                    item.hindu.isAmavasya -> "Amavasya"
                    else -> "Ekadashi (${item.hindu.paksha.substringBefore(" ")})"
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceSoft,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(tag, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = InkPrimary)
                        Text("${item.dateKey} (${item.hindu.brahmaMuhurtaStart})", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                    }
                }
            }
        }
    }

    FaithPassagesCard("Bhagavad Gita Focus Reflections", FaithContentEngine.passagesFor(AppReligion.HINDUISM))
}

@Composable
private fun BuddhistMindfulnessSection(
    settings: GuardSettingsState,
    soundscapeState: SoundscapeUiState,
    onToggleSingingBowlAmbient: () -> Unit,
    onStrikeBowl: () -> Unit
) {
    val cal = remember { Calendar.getInstance() }
    val todayY = cal.get(Calendar.YEAR)
    val todayM = cal.get(Calendar.MONTH) + 1
    val todayD = cal.get(Calendar.DAY_OF_MONTH)
    val uposatha = remember(todayY, todayM, todayD) {
        OfflineCalendarEngine.calculateBuddhistUposatha(todayY, todayM, todayD)
    }
    var selectedYear by remember { mutableIntStateOf(todayY.coerceIn(2026, 2050)) }
    val uposathaDays = remember(selectedYear) {
        OfflineCalendarEngine.listKeyDatesForYear(selectedYear, settings.soldierLatitude, settings.soldierLongitude)
            .filter { it.buddhist.isUposathaDay }
    }

    var durationMinutes by remember { mutableIntStateOf(10) }
    var remainingSeconds by remember { mutableIntStateOf(600) }
    var timerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(timerRunning) {
        if (!timerRunning) return@LaunchedEffect
        while (timerRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
            if (remainingSeconds == 0) {
                timerRunning = false
                onStrikeBowl()
            } else if (remainingSeconds % 300 == 0) {
                onStrikeBowl()
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f)),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Canvas(modifier = Modifier.size(38.dp)) {
                        val r = size.minDimension / 2f
                        drawCircle(color = Color(0xFF04523A).copy(alpha = 0.14f), radius = r)
                        drawCircle(
                            color = Color(0xFFF59E0B).copy(alpha = (uposatha.moonPhasePercent / 100f).coerceIn(0.15f, 1f)),
                            radius = r * 0.72f
                        )
                        drawCircle(color = Color(0xFF04523A), radius = r, style = Stroke(width = 2.5f))
                    }
                    Column {
                        Text(
                            text = "Buddhist Uposatha Lunar Calendar",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = InkPrimary
                        )
                        Text(
                            text = "${uposatha.phaseLabel} • ${uposatha.moonPhasePercent}% illuminated",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
                if (uposatha.isUposathaDay) {
                    StatusPill("UPOSATHA", GuardGreenSoft)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Observance Days ($selectedYear)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = InkPrimary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (selectedYear > 2026) selectedYear-- }, enabled = selectedYear > 2026, modifier = Modifier.size(48.dp)) {
                        Text("-", style = MaterialTheme.typography.titleLarge)
                    }
                    Text("$selectedYear", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = DeepEmerald)
                    IconButton(onClick = { if (selectedYear < 2050) selectedYear++ }, enabled = selectedYear < 2050, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = "Next Year")
                    }
                }
            }

            uposathaDays.take(12).forEach { item ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceSoft,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(item.buddhist.uposathaType ?: item.buddhist.phaseLabel, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = InkPrimary)
                        Text(item.dateKey, style = MaterialTheme.typography.labelSmall, color = DeepEmerald)
                    }
                }
            }
        }
    }

    // Singing Bowl Meditation Timer
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.45f)),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Tibetan Singing Bowl Meditation",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = InkPrimary
            )
            Text(
                text = String.format(Locale.US, "%02d:%02d", remainingSeconds / 60, remainingSeconds % 60),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                color = DeepEmerald
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 20, 30).forEach { min ->
                    FilterChip(
                        selected = durationMinutes == min,
                        onClick = {
                            timerRunning = false
                            durationMinutes = min
                            remainingSeconds = min * 60
                        },
                        label = { Text("${min}m") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (!timerRunning) {
                            if (remainingSeconds <= 0) remainingSeconds = durationMinutes * 60
                            onStrikeBowl()
                        }
                        timerRunning = !timerRunning
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("bowl_timer_toggle")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = PureWhite)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (timerRunning) "Pause" else "Start & Strike", color = PureWhite, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onStrikeBowl,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("bowl_strike_now")
                ) {
                    Text("Strike Bell", color = DeepEmerald, fontWeight = FontWeight.Bold)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Continuous Singing Bowl Ambient Pad", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                Switch(
                    checked = soundscapeState.activePreset == SoundscapePreset.SINGING_BOWL && soundscapeState.isPlaying,
                    onCheckedChange = { onToggleSingingBowlAmbient() },
                    colors = SwitchDefaults.colors(checkedTrackColor = DeepEmerald)
                )
            }
        }
    }

    FaithPassagesCard("Dhammapada Mindfulness Verses", FaithContentEngine.passagesFor(AppReligion.BUDDHISM))
}

@Composable
private fun ChristianLectioSabbathSection(
    settings: GuardSettingsState,
    onUpdateSabbathConfig: (enabled: Boolean, dayOfWeek: Int, startMinute: Int, endMinute: Int) -> Unit
) {
    val context = LocalContext.current
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = OfflineCalendarEngine.lectioDivinaSteps[stepIndex % OfflineCalendarEngine.lectioDivinaSteps.size]
    val passages = remember { FaithContentEngine.passagesFor(AppReligion.CHRISTIANITY) }
    var passageIdx by remember { mutableIntStateOf(0) }
    val curPassage = passages[passageIdx % passages.size]

    val inSabbathNow = remember(settings.sabbathSilentEnabled, settings.sabbathDayOfWeek, settings.sabbathStartMinute, settings.sabbathEndMinute) {
        WellbeingDetoxEngine.isWithinSabbathWindow(
            enabled = settings.sabbathSilentEnabled,
            targetDayOfWeek = settings.sabbathDayOfWeek,
            startMinute = settings.sabbathStartMinute,
            endMinute = settings.sabbathEndMinute,
            nowMillis = System.currentTimeMillis()
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f)),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.MenuBook, contentDescription = "Lectio Divina", tint = DeepEmerald)
                    Text("Lectio Divina Guided Reader", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = InkPrimary)
                }
                StatusPill("Step ${step.stepNumber}/4", DeepEmerald)
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = EmeraldLightBg,
                border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${step.latinTitle} — ${step.title}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = DeepEmerald)
                    Text(step.instruction, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = SurfaceSoft,
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(curPassage.englishText, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                    Text(curPassage.reference, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = GoldWarm)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { stepIndex = (stepIndex + 1) % OfflineCalendarEngine.lectioDivinaSteps.size },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("Next Lectio Step", color = DeepEmerald, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { passageIdx = (passageIdx + 1) % passages.size },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("Next Reading", color = GoldWarm, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Sabbath Silent Mode
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.45f)),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Notifications, contentDescription = "Sabbath Silent Mode", tint = GoldWarm)
                    Column {
                        Text("Weekly Sabbath Silent Mode", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = InkPrimary)
                        Text(
                            text = if (inSabbathNow) "Sabbath window active now" else "Blocks distracting social & browser apps during worship rest",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
                Switch(
                    checked = settings.sabbathSilentEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSabbathConfig(enabled, settings.sabbathDayOfWeek, settings.sabbathStartMinute, settings.sabbathEndMinute)
                    },
                    colors = SwitchDefaults.colors(checkedTrackColor = DeepEmerald),
                    modifier = Modifier.testTag("sabbath_switch")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Calendar.SUNDAY to "Sunday", Calendar.SATURDAY to "Saturday").forEach { (dow, label) ->
                    FilterChip(
                        selected = settings.sabbathDayOfWeek == dow,
                        onClick = { onUpdateSabbathConfig(settings.sabbathSilentEnabled, dow, settings.sabbathStartMinute, settings.sabbathEndMinute) },
                        label = { Text(label) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Hours: ${formatHourMin(settings.sabbathStartMinute)} – ${formatHourMin(settings.sabbathEndMinute)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = DeepEmerald
                )
                Row {
                    OutlinedButton(
                        onClick = {
                            onUpdateSabbathConfig(settings.sabbathSilentEnabled, settings.sabbathDayOfWeek, 8 * 60, 14 * 60)
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("8 AM–2 PM", color = InkPrimary)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    OutlinedButton(
                        onClick = {
                            onUpdateSabbathConfig(settings.sabbathSilentEnabled, settings.sabbathDayOfWeek, 6 * 60, 21 * 60)
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Full Day", color = InkPrimary)
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Configure Do Not Disturb Access", color = InkPrimary)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StoicAndSearchSection() {
    var searchQuery by remember { mutableStateOf("") }
    var filterTradition by remember { mutableStateOf<AppReligion?>(null) }
    val results = remember(searchQuery, filterTradition) {
        FaithContentEngine.searchOfflineWisdom(searchQuery, filterTradition)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f)),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Search, contentDescription = "Offline Search", tint = DeepEmerald)
                    Text("Offline Scripture & Wisdom Search", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = InkPrimary)
                }
                StatusPill("${results.size} matches", DeepEmerald)
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search Quran, Gita, Dhammapada, Bible, Stoics...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("offline_wisdom_search_input")
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = filterTradition == null,
                    onClick = { filterTradition = null },
                    label = { Text("All") },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
                AppReligion.entries.forEach { rel ->
                    FilterChip(
                        selected = filterTradition == rel,
                        onClick = { filterTradition = rel },
                        label = { Text(rel.displayName) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmeraldLightBg, selectedLabelColor = DeepEmerald),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }

            results.take(25).forEach { item ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceSoft,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(item.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = DeepEmerald, modifier = Modifier.weight(1f))
                            Text(item.tradition.displayName, style = MaterialTheme.typography.labelSmall, color = GoldWarm)
                        }
                        Text(item.primaryText, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                        Text(item.secondaryText, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    }
                }
            }
        }
    }

    // Stoic & Dopamine Drills
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Star, contentDescription = "Stoic Drills", tint = GoldWarm)
                Text("Stoic & Dopamine Self-Control Drills", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = InkPrimary)
            }
            FaithContentEngine.stoicAndWellbeingDrills.forEach { drill ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = GoldSoftBg,
                    border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(drill.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = InkPrimary)
                        Text(drill.primaryText, style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                        Text("${drill.secondaryText} (${drill.reference})", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun FaithPassagesCard(title: String, passages: List<com.example.protection.FaithPassage>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = InkPrimary)
            passages.forEach { p ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceSoft,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(p.category, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = DeepEmerald)
                        Text(p.englishText, style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                        Text(p.reference, style = MaterialTheme.typography.labelSmall, color = GoldWarm)
                    }
                }
            }
        }
    }
}

private fun formatHourMin(minuteOfDay: Int): String {
    val safe = minuteOfDay.coerceIn(0, 1439)
    val h24 = safe / 60
    val m = safe % 60
    val amPm = if (h24 < 12) "AM" else "PM"
    val h12 = when {
        h24 == 0 -> 12
        h24 > 12 -> h24 - 12
        else -> h24
    }
    return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
}
