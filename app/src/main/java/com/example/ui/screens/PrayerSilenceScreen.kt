package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.GuardSettingsState
import com.example.engine.FeatureLockKeys
import com.example.engine.StrictLockPolicyEngine
import com.example.protection.GuardPermissionsStatus
import com.example.protection.PermissionHelper
import com.example.soldier.AnnualPrayerSchedule
import com.example.soldier.PrayerMadhab
import com.example.soldier.PrayerSilenceScheduler
import com.example.soldier.PrayerSilenceWindow
import com.example.soldier.PrayerTimeEngine
import com.example.soldier.PrayerWaqt
import com.example.soldier.SilenceTransitionType
import com.example.soldier.WorldCityPreset
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.PermissionStatusRow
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
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ProtectionCardBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun PrayerSilenceScreen(
    settings: GuardSettingsState,
    schedule: AnnualPrayerSchedule?,
    permissions: GuardPermissionsStatus,
    onTogglePrayerSilence: (Boolean) -> Unit,
    onToggleWaqtSilence: (PrayerWaqt, Boolean) -> Unit,
    onSetGlobalDuration: (Int) -> Unit,
    onUpdateWaqtOffsets: (PrayerWaqt, Int, Int) -> Unit,
    onSelectMadhab: (PrayerMadhab) -> Unit,
    onSelectMethod: (Int) -> Unit,
    onSelectWorldCity: (WorldCityPreset) -> Unit,
    onSaveCustomCity: (String, String, Int) -> Unit,
    onAutoDetectLocation: () -> Unit,
    onSyncFullYear: () -> Unit,
    onLockFeatureDuration: (String, Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val madhab = remember(settings.soldierMadhab) { PrayerMadhab.fromName(settings.soldierMadhab) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val effectiveSchedule = remember(
        schedule,
        settings.soldierCity,
        settings.soldierCountry,
        settings.soldierCountryCode,
        settings.soldierLatitude,
        settings.soldierLongitude,
        settings.soldierTimezoneId,
        settings.soldierMethodId,
        madhab
    ) {
        schedule ?: PrayerTimeEngine.calculateAnnualScheduleOffline(
            year = PrayerTimeEngine.currentYear(),
            city = settings.soldierCity,
            country = settings.soldierCountry,
            countryCode = settings.soldierCountryCode,
            latitude = settings.soldierLatitude,
            longitude = settings.soldierLongitude,
            timezoneId = settings.soldierTimezoneId,
            methodId = settings.soldierMethodId,
            madhab = madhab
        )
    }

    val todayWindows = remember(
        nowMillis / 60_000L,
        effectiveSchedule,
        settings.prayerSilenceEnabled,
        settings.prayerSilenceWaqts,
        settings.prayerSilenceDurationMin,
        settings.prayerSilenceStartOffsets,
        settings.prayerSilenceWaqtDurations
    ) {
        val cal = Calendar.getInstance(effectiveSchedule.resolveTimeZone()).apply {
            timeInMillis = nowMillis
        }
        PrayerSilenceScheduler.resolveWaqtSilenceWindowsForDate(cal, effectiveSchedule, settings)
    }

    val nextTransition = remember(
        nowMillis / 15_000L,
        effectiveSchedule,
        settings.prayerSilenceEnabled,
        settings.prayerSilenceWaqts,
        settings.prayerSilenceDurationMin,
        settings.prayerSilenceStartOffsets,
        settings.prayerSilenceWaqtDurations
    ) {
        PrayerSilenceScheduler.computeNextTransition(nowMillis, effectiveSchedule, settings)
    }

    val isLocked = settings.isFeatureTimeLocked(FeatureLockKeys.PRAYER_SILENCE, nowMillis)
    val lockUntil = settings.featureLockUntil(FeatureLockKeys.PRAYER_SILENCE)

    var showLocationDialog by remember { mutableStateOf(false) }
    var showMadhabMenu by remember { mutableStateOf(false) }
    var showTimeLockDialog by remember { mutableStateOf(false) }

    val coarseLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted || PermissionHelper.isCoarseLocationGranted(context)) {
            onAutoDetectLocation()
        }
    }

    val timeFmt = remember(effectiveSchedule.timezoneId) {
        SimpleDateFormat("hh:mm a", Locale.US).apply {
            timeZone = effectiveSchedule.resolveTimeZone()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            ModuleTopBar(
                title = "Auto-Silent Prayer Times",
                subtitle = "Automatic DND during daily Salah windows",
                accentColor = DeepEmerald,
                onBack = onBack,
                trailingIcon = Icons.Rounded.Sync,
                trailingContentDescription = "Sync Prayer Timetable",
                onTrailingClick = onSyncFullYear
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!permissions.notificationPolicyGranted) {
                    item {
                        PermissionStatusRow(
                            title = "Do Not Disturb Access Needed",
                            description = "Allow DND policy access so SOLDIER can auto-silence and restore your ringtone.",
                            isGranted = false,
                            buttonLabel = "Grant",
                            onGrantClick = { PermissionHelper.openNotificationPolicySettings(context) },
                            testTag = "prayer_silence_grant_dnd"
                        )
                    }
                }

                // Master Enable + Global Mute Duration + Time-Lock Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = SurfaceCard,
                        border = BorderStroke(
                            1.dp,
                            if (settings.prayerSilenceEnabled) DeepEmerald.copy(alpha = 0.28f) else BorderLight
                        ),
                        shadowElevation = 1.dp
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
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = "Auto-Silent Master Toggle",
                                        tint = DeepEmerald
                                    )
                                    Column {
                                        Text(
                                            text = "Enable Auto-Silent Prayer",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = InkPrimary
                                        )
                                        Text(
                                            text = when {
                                                !settings.prayerSilenceEnabled -> "Off • Device rings normally"
                                                nextTransition?.type == SilenceTransitionType.EXIT_SILENT ->
                                                    "${nextTransition.waqt.displayName} DND active until ${timeFmt.format(Date(nextTransition.triggerAtMillis))}"
                                                nextTransition != null ->
                                                    "Next: ${nextTransition.waqt.displayName} at ${timeFmt.format(Date(nextTransition.triggerAtMillis))}"
                                                else -> "Select at least one prayer below"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DeepEmerald
                                        )
                                    }
                                }
                                Switch(
                                    checked = settings.prayerSilenceEnabled,
                                    enabled = !isLocked || !settings.prayerSilenceEnabled,
                                    onCheckedChange = onTogglePrayerSilence,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = PureWhite,
                                        checkedTrackColor = DeepEmerald
                                    ),
                                    modifier = Modifier.testTag("prayer_silence_master_switch")
                                )
                            }

                            // Default Mute Duration Chips
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Default Silence Duration",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = InkSecondary
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(15, 20, 25, 30, 45).forEach { mins ->
                                        FilterChip(
                                            selected = settings.prayerSilenceDurationMin == mins,
                                            onClick = { onSetGlobalDuration(mins) },
                                            label = { Text("${mins}m", fontWeight = FontWeight.Bold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = DeepEmerald,
                                                selectedLabelColor = PureWhite
                                            ),
                                            modifier = Modifier.testTag("prayer_silence_dur_$mins")
                                        )
                                    }
                                }
                            }

                            // Time-Lock Status / Action Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isLocked) {
                                    val remText = if (settings.isStrictModeActive(nowMillis)) {
                                        "Strict Lock (${StrictLockPolicyEngine.formatRemainingShort(settings.strictModeUnlockAtMillis, nowMillis)})"
                                    } else {
                                        "Time-Locked (${StrictLockPolicyEngine.formatRemainingShort(lockUntil, nowMillis)})"
                                    }
                                    StatusPill(text = remText, color = GoldWarm)
                                } else {
                                    Text(
                                        text = "Commit with an unbreakable Time-Lock",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                    OutlinedButton(
                                        onClick = { showTimeLockDialog = true },
                                        border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.5f)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("prayer_silence_timelock_btn")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = DeepEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Time-Lock", color = DeepEmerald, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Select Location Card (Kahf Guard-inspired clean outlined pickers)
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, BorderLight)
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
                                Text(
                                    text = "Select Location",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = DeepEmerald
                                )
                                TextButton(
                                    onClick = {
                                        if (PermissionHelper.isCoarseLocationGranted(context)) {
                                            onAutoDetectLocation()
                                        } else {
                                            coarseLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                        }
                                    },
                                    modifier = Modifier.testTag("prayer_silence_gps_btn")
                                ) {
                                    Icon(
                                        Icons.Rounded.LocationOn,
                                        contentDescription = "Auto-detect GPS",
                                        tint = DeepEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Auto-Detect", color = DeepEmerald, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            PrayerLocationPickerField(
                                label = "Country",
                                value = settings.soldierCountry.ifBlank { settings.countryName },
                                trailingIcon = Icons.Rounded.Search,
                                onClick = { showLocationDialog = true },
                                testTag = "prayer_silence_country_field"
                            )
                            PrayerLocationPickerField(
                                label = "City",
                                value = settings.soldierCity,
                                trailingIcon = Icons.Rounded.Search,
                                onClick = { showLocationDialog = true },
                                testTag = "prayer_silence_city_field"
                            )

                            Box {
                                PrayerLocationPickerField(
                                    label = "Madhab",
                                    value = madhab.displayName,
                                    trailingIcon = Icons.Rounded.ArrowDropDown,
                                    onClick = { showMadhabMenu = true },
                                    testTag = "prayer_silence_madhab_field"
                                )
                                DropdownMenu(
                                    expanded = showMadhabMenu,
                                    onDismissRequest = { showMadhabMenu = false }
                                ) {
                                    PrayerMadhab.entries.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text("${option.displayName} — ${option.summaryEn}") },
                                            onClick = {
                                                onSelectMadhab(option)
                                                showMadhabMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            PrayerLocationPickerField(
                                label = "Calculation Method (Based on Location)",
                                value = PrayerTimeEngine.methodOptionById(settings.soldierMethodId).fullName,
                                trailingIcon = Icons.Rounded.ArrowDropDown,
                                onClick = { showLocationDialog = true },
                                testTag = "prayer_silence_method_field"
                            )
                        }
                    }
                }

                // 5 Daily Prayer Silence Cards
                items(todayWindows, key = { it.waqt.name }) { win ->
                    val enabledForWaqt = win.enabled
                    val offsetLabel = when {
                        win.startOffsetMinutes > 0 -> "+${win.startOffsetMinutes}m start"
                        win.startOffsetMinutes < 0 -> "${win.startOffsetMinutes}m start"
                        else -> "On Azan"
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prayer_silence_card_${win.waqt.name.lowercase(Locale.US)}"),
                        shape = RoundedCornerShape(18.dp),
                        color = if (enabledForWaqt) ProtectionCardBg else SurfaceCard,
                        border = BorderStroke(
                            1.dp,
                            if (enabledForWaqt) DeepEmerald.copy(alpha = 0.45f) else BorderLight
                        ),
                        shadowElevation = if (enabledForWaqt) 2.dp else 0.dp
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = win.waqt.displayName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = DeepEmerald
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${win.waqtStartLabel}  →  ${win.waqtEndLabel}",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = InkPrimary
                                    )
                                    if (enabledForWaqt) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Silent: ${timeFmt.format(Date(win.silenceStartMillis))} → ${timeFmt.format(Date(win.silenceEndMillis))} ($offsetLabel • ${win.durationMinutes}m)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GuardGreenSoft
                                        )
                                    }
                                }
                                Switch(
                                    checked = win.waqt.name in settings.prayerSilenceWaqts,
                                    enabled = !isLocked || win.waqt.name !in settings.prayerSilenceWaqts,
                                    onCheckedChange = { checked -> onToggleWaqtSilence(win.waqt, checked) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = PureWhite,
                                        checkedTrackColor = DeepEmerald
                                    ),
                                    modifier = Modifier.testTag("prayer_silence_switch_${win.waqt.name.lowercase(Locale.US)}")
                                )
                            }

                            if (win.waqt.name in settings.prayerSilenceWaqts) {
                                PrayerSilenceTimelineBar(
                                    window = win,
                                    silentStartText = timeFmt.format(Date(win.silenceStartMillis)),
                                    silentEndText = timeFmt.format(Date(win.silenceEndMillis))
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    WaqtStepperPill(
                                        label = "Start",
                                        valueLabel = if (win.startOffsetMinutes >= 0) "+${win.startOffsetMinutes}m" else "${win.startOffsetMinutes}m",
                                        onMinus = {
                                            onUpdateWaqtOffsets(
                                                win.waqt,
                                                (win.startOffsetMinutes - 5).coerceAtLeast(-15),
                                                win.durationMinutes
                                            )
                                        },
                                        onPlus = {
                                            onUpdateWaqtOffsets(
                                                win.waqt,
                                                (win.startOffsetMinutes + 5).coerceAtMost(30),
                                                win.durationMinutes
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    WaqtStepperPill(
                                        label = "Silent",
                                        valueLabel = "${win.durationMinutes}m",
                                        onMinus = {
                                            onUpdateWaqtOffsets(
                                                win.waqt,
                                                win.startOffsetMinutes,
                                                (win.durationMinutes - 5).coerceAtLeast(5)
                                            )
                                        },
                                        onPlus = {
                                            onUpdateWaqtOffsets(
                                                win.waqt,
                                                win.startOffsetMinutes,
                                                (win.durationMinutes + 5).coerceAtMost(90)
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLocationDialog) {
        SoldierLocationMethodDialog(
            language = "en",
            currentCity = settings.soldierCity,
            currentCountry = settings.soldierCountry,
            currentMethodId = settings.soldierMethodId,
            currentMadhab = madhab,
            onSelectWorldCity = onSelectWorldCity,
            onSaveCustomCity = onSaveCustomCity,
            onSelectMethod = onSelectMethod,
            onDismiss = { showLocationDialog = false }
        )
    }

    if (showTimeLockDialog) {
        AlertDialog(
            onDismissRequest = { showTimeLockDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = DeepEmerald)
                    Text("Time-Lock Prayer Silence", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Once locked, Auto-Silent Prayer Times cannot be switched off early until your chosen timer expires.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    StrictLockPolicyEngine.presets.drop(1).forEach { opt ->
                        OutlinedButton(
                            onClick = {
                                if (!settings.prayerSilenceEnabled) onTogglePrayerSilence(true)
                                onLockFeatureDuration(FeatureLockKeys.PRAYER_SILENCE, opt.minutes)
                                showTimeLockDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lock for ${opt.label}")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTimeLockDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PrayerLocationPickerField(
    label: String,
    value: String,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InkSecondary
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable(onClick = onClick)
                .testTag(testTag),
            shape = RoundedCornerShape(14.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, BorderLight)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = InkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = label,
                    tint = InkSecondary
                )
            }
        }
    }
}

@Composable
private fun WaqtStepperPill(
    label: String,
    valueLabel: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = SurfaceMuted
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onMinus,
                modifier = Modifier.size(48.dp)
            ) {
                Text(
                    text = "−",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                Text(valueLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = DeepEmerald)
            }
            IconButton(
                onClick = onPlus,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label", tint = InkPrimary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun PrayerSilenceTimelineBar(
    window: PrayerSilenceWindow,
    silentStartText: String,
    silentEndText: String
) {
    val span = (window.waqtEndMillis - window.waqtStartMillis).coerceAtLeast(1L)
    val startFraction = ((window.silenceStartMillis - window.waqtStartMillis).toFloat() / span.toFloat()).coerceIn(0f, 0.92f)
    val endFraction = ((window.silenceEndMillis - window.waqtStartMillis).toFloat() / span.toFloat()).coerceIn(startFraction + 0.08f, 1f)
    val hours = window.durationMinutes / 60
    val mins = window.durationMinutes % 60
    val durationLabel = if (hours > 0) "${hours}h ${mins}m DND" else "${mins}m DND"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = GoldSoftBg.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.16f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = silentStartText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = DeepEmerald
                )
                Surface(
                    shape = CircleShape,
                    color = EmeraldLightBg,
                    border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = durationLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = DeepEmerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = silentEndText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = DeepEmerald
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            ) {
                val trackHeight = 10.dp.toPx()
                val trackTop = (size.height - trackHeight) / 2f
                val dotCount = 16
                for (i in 0..dotCount) {
                    val f = i.toFloat() / dotCount.toFloat()
                    val x = f * size.width
                    val inside = f in startFraction..endFraction
                    drawCircle(
                        color = if (inside) DeepEmerald else DeepEmerald.copy(alpha = 0.24f),
                        radius = if (inside) 2.2.dp.toPx() else 1.8.dp.toPx(),
                        center = Offset(x, size.height / 2f)
                    )
                }
                val barLeft = startFraction * size.width
                val barWidth = ((endFraction - startFraction) * size.width).coerceAtLeast(18.dp.toPx())
                drawRoundRect(
                    color = DeepEmerald,
                    topLeft = Offset(barLeft, trackTop),
                    size = Size(barWidth, trackHeight),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                )
                val dotCountInside = 5
                for (j in 1 until dotCountInside) {
                    val dx = barLeft + (barWidth * j / dotCountInside.toFloat())
                    drawCircle(
                        color = PureWhite.copy(alpha = 0.85f),
                        radius = 1.6.dp.toPx(),
                        center = Offset(dx, size.height / 2f)
                    )
                }
                val markerWidth = 3.dp.toPx()
                drawRoundRect(
                    color = GoldWarm,
                    topLeft = Offset((barLeft - markerWidth / 2f).coerceAtLeast(0f), 1.dp.toPx()),
                    size = Size(markerWidth, size.height - 2.dp.toPx()),
                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                )
                drawRoundRect(
                    color = GoldWarm,
                    topLeft = Offset((barLeft + barWidth - markerWidth / 2f).coerceAtMost(size.width - markerWidth), 1.dp.toPx()),
                    size = Size(markerWidth, size.height - 2.dp.toPx()),
                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                )
            }
        }
    }
}
