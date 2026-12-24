package com.example.ui.screens

import android.Manifest
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TimeInput
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.alarm.WakeUpQrEngine
import com.example.data.local.GuardSettingsState
import com.example.protection.GuardPermissionsStatus
import com.example.protection.PermissionHelper
import com.example.soldier.AnnualPrayerSchedule
import com.example.soldier.PrayerMadhab
import com.example.soldier.PrayerTimeEngine
import com.example.soldier.SoldierEvaluation
import com.example.soldier.SoldierPhase
import com.example.soldier.SoldierPosterPdfGenerator
import com.example.soldier.WorldCityPreset
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.PermissionStatusRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedSoft
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.GoldCrest
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Completely redesigned SOLDIER Tactical Command screen featuring:
 * - Animated radar lock hero status
 * - NEW Custom Mission Timer (presets + custom H/M) & Daily Schedule Window (offline enforced!)
 * - Clean 5-Waqt accountability timeline + Madhab/City selector + QR Poster Pass + 1-year timetable
 */
@Composable
fun SoldierScreen(
    settings: GuardSettingsState,
    schedule: AnnualPrayerSchedule?,
    isSyncing: Boolean,
    syncMessage: String?,
    permissions: GuardPermissionsStatus,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectMadhab: (PrayerMadhab) -> Unit,
    onSelectMethod: (Int) -> Unit,
    onSelectWorldCity: (WorldCityPreset) -> Unit,
    onSaveCustomCity: (String, String, Int) -> Unit,
    onAutoDetectLocation: () -> Unit,
    onSyncFullYear: () -> Unit,
    onPrayerQrScanned: (SoldierEvaluation) -> Unit,
    onDismissSyncMessage: () -> Unit,
    onStartCustomTimer: (Int, String) -> Unit = { _, _ -> },
    onStopCustomTimer: () -> Unit = {},
    onUpdateCustomSchedule: (Boolean, Int, Int, Set<String>) -> Unit = { _, _, _, _ -> },
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val madhab = remember(settings.soldierMadhab) { PrayerMadhab.fromName(settings.soldierMadhab) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    var showLocationDialog by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }
    var showPosterPreview by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var qrExpanded by remember { mutableStateOf(false) }
    var isExportingPdf by remember { mutableStateOf(false) }
    var posterFeedback by remember { mutableStateOf<String?>(null) }
    var cameraGrantedLocal by remember(permissions.cameraGranted) {
        mutableStateOf(permissions.cameraGranted || PermissionHelper.isCameraGranted(context))
    }

    // Local custom timer builder state
    var timerLabel by remember { mutableStateOf("Deep Mission") }
    var customHours by remember { mutableIntStateOf(1) }
    var customMinutes by remember { mutableIntStateOf(0) }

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

    val prayerEval = remember(
        nowMillis / 1000L,
        effectiveSchedule,
        settings.soldierEnabled,
        settings.soldierActivatedAtMillis,
        settings.soldierCompletedDateKey,
        settings.soldierCompletedPrayers,
        settings.soldierPrevDateKey,
        settings.soldierPrevIshaCompleted
    ) {
        PrayerTimeEngine.evaluateSoldierState(
            nowMillis = nowMillis,
            schedule = effectiveSchedule,
            soldierEnabled = settings.soldierEnabled,
            soldierActivatedAtMillis = settings.soldierActivatedAtMillis,
            completedDateKey = settings.soldierCompletedDateKey,
            completedPrayersRaw = settings.soldierCompletedPrayers,
            prevDateKey = settings.soldierPrevDateKey,
            prevIshaCompleted = settings.soldierPrevIshaCompleted
        )
    }

    val customLockEval = remember(
        nowMillis / 1000L,
        settings.soldierCustomTimerEndMillis,
        settings.soldierCustomTimerLabel,
        settings.soldierScheduleEnabled,
        settings.soldierScheduleStartMinute,
        settings.soldierScheduleEndMinute,
        settings.soldierScheduleActiveDays
    ) {
        PrayerTimeEngine.evaluateCustomSoldierLock(
            nowMillis = nowMillis,
            timerEndMillis = settings.soldierCustomTimerEndMillis,
            timerLabel = settings.soldierCustomTimerLabel,
            scheduleEnabled = settings.soldierScheduleEnabled,
            scheduleStartMinute = settings.soldierScheduleStartMinute,
            scheduleEndMinute = settings.soldierScheduleEndMinute,
            activeDays = settings.soldierScheduleActiveDays
        )
    }

    val qrBitmap = remember {
        WakeUpQrEngine.generateQrBitmap(
            payload = WakeUpQrEngine.SOLDIER_PRAYER_QR_PAYLOAD,
            sizePx = 320
        ).asImageBitmap()
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraGrantedLocal = granted
        if (granted) showQrScanner = true
    }

    val legacyPdfSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = SoldierPosterPdfGenerator.writePosterToUri(context, uri)
                posterFeedback = if (ok) "PDF saved successfully." else "Could not write PDF."
            }
        }
    }

    val isAnyLockActive = customLockEval.isLocked || prayerEval.isLocked

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            ModuleTopBar(
                title = "SOLDIER Command",
                subtitle = if (isAnyLockActive) "LOCK ACTIVE • Essential apps only" else "Custom Timer • Schedule • Prayer Shield",
                accentColor = if (isAnyLockActive) AlertRedSoft else DeepEmerald,
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Status/Sync Feedback
                AnimatedVisibility(visible = !syncMessage.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceSoft,
                        border = BorderStroke(1.dp, GuardGreen.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = syncMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onDismissSyncMessage,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = InkSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // 1. TACTICAL RADAR HERO
                SoldierRadarHeroCard(
                    isLocked = isAnyLockActive,
                    customLockEval = customLockEval,
                    prayerEval = prayerEval,
                    prayerEnabled = settings.soldierEnabled,
                    nowMillis = nowMillis,
                    onStopTimer = onStopCustomTimer,
                    onOpenQrScan = {
                        if (cameraGrantedLocal) showQrScanner = true
                        else cameraLauncher.launch(Manifest.permission.CAMERA)
                    }
                )

                // 2. Permissions Check (compact)
                if (!permissions.accessibilityEnabled || !permissions.overlayGranted) {
                    PermissionStatusRow(
                        title = "App Lock Shield Needed",
                        description = "Enable Accessibility & Overlay so SOLDIER enforces timer, schedule & prayer locks offline.",
                        isGranted = false,
                        buttonLabel = "Setup",
                        onGrantClick = { PermissionHelper.openAccessibilitySettings(context) },
                        testTag = "soldier_grant_shield_btn"
                    )
                }

                // 3. NEW: CUSTOM LOCK TIMER CARD
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = SurfaceCard,
                    border = BorderStroke(
                        1.dp,
                        if (customLockEval.source == "TIMER") AlertRed.copy(alpha = 0.55f) else DeepEmerald.copy(alpha = 0.35f)
                    ),
                    shadowElevation = 2.dp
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(DeepEmerald.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(20.dp))
                                }
                                Column {
                                    Text(
                                        text = "Custom Mission Timer",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "Lock distracting apps for an exact duration",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                }
                            }
                            StatusPill(
                                text = if (customLockEval.source == "TIMER") "LIVE" else "OFFLINE",
                                color = if (customLockEval.source == "TIMER") AlertRedSoft else GuardGreenSoft
                            )
                        }

                        if (customLockEval.source == "TIMER") {
                            val remMs = (customLockEval.unlockAtMillis - nowMillis).coerceAtLeast(0L)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = AlertRed.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = customLockEval.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = AlertRedSoft
                                    )
                                    Text(
                                        text = PrayerTimeEngine.formatCountdownMs(remMs),
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "Only Calls, SMS, Camera & Photos stay unlocked.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedButton(
                                        onClick = onStopCustomTimer,
                                        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("soldier_stop_timer_button")
                                    ) {
                                        Icon(Icons.Rounded.Stop, contentDescription = null, tint = AlertRedSoft, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("End Mission Early", color = AlertRedSoft, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            // Preset quick duration chips
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(15 to "15m", 30 to "30m", 60 to "1h", 120 to "2h", 180 to "3h", 240 to "4h")
                                    .forEach { (mins, label) ->
                                        val selected = customHours * 60 + customMinutes == mins
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                customHours = mins / 60
                                                customMinutes = mins % 60
                                            },
                                            label = { Text(label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = DeepEmerald.copy(alpha = 0.16f),
                                                selectedLabelColor = DeepEmerald
                                            )
                                        )
                                    }
                            }

                            // Custom Hours & Minutes Steppers
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DurationStepperTile(
                                    modifier = Modifier.weight(1f),
                                    label = "HOURS",
                                    value = customHours,
                                    onDec = { customHours = (customHours - 1).coerceAtLeast(0) },
                                    onInc = { customHours = (customHours + 1).coerceAtMost(23) }
                                )
                                DurationStepperTile(
                                    modifier = Modifier.weight(1f),
                                    label = "MINUTES",
                                    value = customMinutes,
                                    onDec = { customMinutes = (customMinutes - 5).coerceAtLeast(0) },
                                    onInc = { customMinutes = (customMinutes + 5).coerceAtMost(55) }
                                )
                            }

                            OutlinedTextField(
                                value = timerLabel,
                                onValueChange = { if (it.length <= 50) timerLabel = it },
                                label = { Text("Mission Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            val totalMins = (customHours * 60 + customMinutes).coerceAtLeast(0)
                            Button(
                                enabled = totalMins >= 1,
                                onClick = {
                                    onStartCustomTimer(totalMins, timerLabel.ifBlank { "SOLDIER Mission" })
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald, contentColor = PureWhite),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("soldier_start_timer_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Start ${if (customHours > 0) "${customHours}h " else ""}${customMinutes}m Lock",
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                // 4. NEW: DAILY SCHEDULED LOCK WINDOW CARD
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = SurfaceCard,
                    border = BorderStroke(
                        1.dp,
                        if (settings.soldierScheduleEnabled) NeonBlue.copy(alpha = 0.45f) else BorderLight
                    ),
                    shadowElevation = 2.dp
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(NeonBlue.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = NeonBlueSoft, modifier = Modifier.size(20.dp))
                                }
                                Column {
                                    Text(
                                        text = "Scheduled Daily Lock",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "Auto-locks every selected day (supports overnight)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = settings.soldierScheduleEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateCustomSchedule(
                                        enabled,
                                        settings.soldierScheduleStartMinute,
                                        settings.soldierScheduleEndMinute,
                                        settings.soldierScheduleActiveDays
                                    )
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = NeonBlue),
                                modifier = Modifier.testTag("soldier_schedule_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { showStartTimePicker = true },
                                shape = RoundedCornerShape(14.dp),
                                color = SurfaceSoft,
                                border = BorderStroke(1.dp, BorderLight)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("START", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                    Text(
                                        text = formatMinuteOfDay12h(settings.soldierScheduleStartMinute),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = NeonBlueSoft
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { showEndTimePicker = true },
                                shape = RoundedCornerShape(14.dp),
                                color = SurfaceSoft,
                                border = BorderStroke(1.dp, BorderLight)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("END", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                    Text(
                                        text = formatMinuteOfDay12h(settings.soldierScheduleEndMinute),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = DeepEmerald
                                    )
                                }
                            }
                        }

                        // Weekday Chips ("1"=Sun .. "7"=Sat)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("1" to "S", "2" to "M", "3" to "T", "4" to "W", "5" to "T", "6" to "F", "7" to "S")
                                .forEach { (code, letter) ->
                                    val selected = code in settings.soldierScheduleActiveDays
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clickable {
                                                val next = if (selected) {
                                                    settings.soldierScheduleActiveDays - code
                                                } else {
                                                    settings.soldierScheduleActiveDays + code
                                                }
                                                onUpdateCustomSchedule(
                                                    settings.soldierScheduleEnabled,
                                                    settings.soldierScheduleStartMinute,
                                                    settings.soldierScheduleEndMinute,
                                                    next.ifEmpty { setOf(code) }
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (selected) NeonBlue else SurfaceMuted),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = letter,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (selected) PureWhite else InkSecondary
                                            )
                                        }
                                    }
                                }
                        }
                    }
                }

                // 5. Prayer-First Accountability Toggle & Location
                if (settings.isSoldierAllowedForUser) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, BorderLight),
                        shadowElevation = 2.dp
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = GoldCrest, modifier = Modifier.size(22.dp))
                                    Column {
                                        Text(
                                            text = "5-Waqt Prayer Shield",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = InkPrimary
                                        )
                                        Text(
                                            text = "${settings.soldierCity}, ${settings.soldierCountry} • ${madhab.displayName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                    }
                                }
                                Switch(
                                    checked = settings.soldierEnabled,
                                    onCheckedChange = onToggleEnabled,
                                    colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = GuardGreen),
                                    modifier = Modifier.testTag("soldier_prayer_switch")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showLocationDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Place, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("City & Madhab", maxLines = 1)
                                }
                                OutlinedButton(
                                    enabled = !isSyncing,
                                    onClick = onSyncFullYear,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isSyncing) "Syncing..." else "Sync Year", maxLines = 1)
                                }
                            }

                            // 5-Waqt Compact Timeline
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                prayerEval.todayWaqtItems.forEach { item ->
                                    val rowTint = when {
                                        item.isCompleted -> GuardGreen.copy(alpha = 0.12f)
                                        item.isMissed -> AlertRed.copy(alpha = 0.12f)
                                        item.isActiveNow -> GoldCrest.copy(alpha = 0.16f)
                                        else -> SurfaceSoft
                                    }
                                    val accent = when {
                                        item.isCompleted -> GuardGreenSoft
                                        item.isMissed -> AlertRedSoft
                                        item.isActiveNow -> AmberGold
                                        else -> InkSecondary
                                    }
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = rowTint,
                                        border = BorderStroke(
                                            1.dp,
                                            if (item.isActiveNow) GoldCrest.copy(alpha = 0.5f) else Color.Transparent
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = when {
                                                        item.isCompleted -> Icons.Rounded.CheckCircle
                                                        item.isMissed -> Icons.Rounded.Lock
                                                        else -> Icons.Rounded.Shield
                                                    },
                                                    contentDescription = null,
                                                    tint = accent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column {
                                                    Text(
                                                        text = item.waqt.displayName,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = InkPrimary
                                                    )
                                                    Text(
                                                        text = "${item.startTimeLabel} → ${item.endTimeLabel}",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                                        color = InkSecondary
                                                    )
                                                }
                                            }
                                            StatusPill(
                                                text = when {
                                                    item.isCompleted -> "DONE"
                                                    item.isMissed -> "MISSED"
                                                    item.isActiveNow -> "NOW"
                                                    else -> "NEXT"
                                                },
                                                color = accent
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 6. Collapsible Musalla QR Poster Pass
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { qrExpanded = !qrExpanded },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Islamic Prayer QR Poster",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "Scan at Musalla to verify prayer & unlock",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                }
                                StatusPill(text = if (qrExpanded) "HIDE" else "OPEN", color = GoldCrest)
                            }

                            AnimatedVisibility(visible = qrExpanded) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(shape = RoundedCornerShape(16.dp), color = PureWhite) {
                                        Image(
                                            bitmap = qrBitmap,
                                            contentDescription = "Soldier Prayer QR",
                                            modifier = Modifier
                                                .size(160.dp)
                                                .padding(8.dp)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            enabled = !isExportingPdf,
                                            onClick = {
                                                isExportingPdf = true
                                                scope.launch {
                                                    val res = SoldierPosterPdfGenerator.exportPosterToDownloads(context)
                                                    isExportingPdf = false
                                                    if (res.savedToDownloads) posterFeedback = res.message
                                                    else legacyPdfSaveLauncher.launch(SoldierPosterPdfGenerator.POSTER_FILE_NAME)
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald, contentColor = PureWhite),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Icon(painter = painterResource(id = R.drawable.ic_download_pdf), contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("A4 PDF")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    val uri = SoldierPosterPdfGenerator.createSharePosterUri(context)
                                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "application/pdf"
                                                        putExtra(Intent.EXTRA_STREAM, uri)
                                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                    }
                                                    context.startActivity(Intent.createChooser(intent, "Share Prayer QR Poster"))
                                                }
                                            },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = "Share")
                                        }
                                    }
                                    if (!posterFeedback.isNullOrBlank()) {
                                        Text(posterFeedback.orEmpty(), style = MaterialTheme.typography.bodySmall, color = GuardGreenSoft)
                                    }
                                }
                            }
                        }
                    }

                    // 7. Full 1-Year Timetable (Preserved from SoldierComponents.kt)
                    AnnualTimetableCard(
                        language = "en",
                        schedule = effectiveSchedule,
                        todayDateKey = prayerEval.todayDateKey
                    )
                }

                // Always-open Safety Note
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceSoft,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, tint = GuardGreenSoft, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Emergency Safety: Phone Calls, SMS, Camera, Photos & Keyboard remain unlocked even during strict SOLDIER lock.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showStartTimePicker) {
        ScheduleTimePickerDialog(
            title = "Lock Start Time",
            initialMinute = settings.soldierScheduleStartMinute,
            onDismiss = { showStartTimePicker = false },
            onConfirm = { newMin ->
                showStartTimePicker = false
                onUpdateCustomSchedule(
                    settings.soldierScheduleEnabled,
                    newMin,
                    settings.soldierScheduleEndMinute,
                    settings.soldierScheduleActiveDays
                )
            }
        )
    }

    if (showEndTimePicker) {
        ScheduleTimePickerDialog(
            title = "Lock End Time",
            initialMinute = settings.soldierScheduleEndMinute,
            onDismiss = { showEndTimePicker = false },
            onConfirm = { newMin ->
                showEndTimePicker = false
                onUpdateCustomSchedule(
                    settings.soldierScheduleEnabled,
                    settings.soldierScheduleStartMinute,
                    newMin,
                    settings.soldierScheduleActiveDays
                )
            }
        )
    }

    if (showLocationDialog) {
        SoldierLocationMethodDialog(
            language = "en",
            currentCity = settings.soldierCity,
            currentCountry = settings.soldierCountry,
            currentMethodId = settings.soldierMethodId,
            currentMadhab = madhab,
            onSelectWorldCity = { preset ->
                onSelectWorldCity(preset)
                showLocationDialog = false
            },
            onSaveCustomCity = { city, country, methodId ->
                onSaveCustomCity(city, country, methodId)
                showLocationDialog = false
            },
            onSelectMethod = { methodId ->
                onSelectMethod(methodId)
            },
            onDismiss = { showLocationDialog = false }
        )
    }

    if (showQrScanner) {
        SoldierPrayerQrScannerDialog(
            targetWaqtLabel = prayerEval.targetWaqtToScan.displayName,
            isRecoveryFromLock = prayerEval.isLocked,
            onVerified = {
                onPrayerQrScanned(prayerEval)
                showQrScanner = false
            },
            onDismiss = { showQrScanner = false }
        )
    }

    if (showPosterPreview) {
        IslamicPrayerPosterPreviewDialog(
            qrBitmap = qrBitmap,
            onDownloadPdf = {
                isExportingPdf = true
                scope.launch {
                    val res = SoldierPosterPdfGenerator.exportPosterToDownloads(context)
                    isExportingPdf = false
                    if (res.savedToDownloads) posterFeedback = res.message
                    else legacyPdfSaveLauncher.launch(SoldierPosterPdfGenerator.POSTER_FILE_NAME)
                }
            },
            onDismiss = { showPosterPreview = false }
        )
    }
}

@Composable
private fun SoldierRadarHeroCard(
    isLocked: Boolean,
    customLockEval: PrayerTimeEngine.CustomSoldierLockEval,
    prayerEval: SoldierEvaluation,
    prayerEnabled: Boolean,
    nowMillis: Long,
    onStopTimer: () -> Unit,
    onOpenQrScan: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "soldier_radar")
    val sweepAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_sweep"
    )
    val accent = if (isLocked) AlertRed else GuardGreen

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = Color(0xFF0A1419),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.6f)),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = 0.16f),
                            Color(0xFF0A1419)
                        )
                    )
                )
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(98.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 3.dp.toPx()
                    drawCircle(color = accent.copy(alpha = 0.16f), style = Stroke(stroke))
                    drawCircle(color = accent.copy(alpha = 0.25f), radius = size.minDimension * 0.34f, style = Stroke(1.5.dp.toPx()))
                    rotate(sweepAngle) {
                        drawArc(
                            brush = Brush.sweepGradient(listOf(Color.Transparent, accent.copy(alpha = 0.85f))),
                            startAngle = 0f,
                            sweepAngle = 110f,
                            useCenter = true
                        )
                    }
                }
                Icon(
                    imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    text = when {
                        customLockEval.source == "TIMER" -> "MISSION LOCK"
                        customLockEval.source == "SCHEDULE" -> "SCHEDULE LOCK"
                        prayerEval.isLocked -> "PRAYER LOCK"
                        else -> "STANDBY READY"
                    },
                    color = accent
                )
                Text(
                    text = when {
                        customLockEval.isLocked -> customLockEval.label
                        prayerEval.isLocked -> "${prayerEval.missedWaqt?.displayName ?: "Prayer"} Missed"
                        prayerEnabled -> "Next: ${prayerEval.nextWaqtName}"
                        else -> "SOLDIER Command"
                    },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                    color = Color.White
                )
                val targetMs = when {
                    customLockEval.isLocked -> customLockEval.unlockAtMillis
                    prayerEnabled -> prayerEval.nextTransitionMillis
                    else -> 0L
                }
                Text(
                    text = if (targetMs > nowMillis) {
                        "Remaining: ${PrayerTimeEngine.formatCountdownMs(targetMs - nowMillis)}"
                    } else {
                        "Set a timer or daily window below"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                    color = Color(0xFFBBD0D6)
                )
                if (prayerEval.isLocked) {
                    Button(
                        onClick = onOpenQrScan,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldCrest, contentColor = Color(0xFF0A1419)),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text("Scan Prayer QR", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    }
                } else if (customLockEval.source == "TIMER") {
                    TextButton(onClick = onStopTimer) {
                        Text("Stop Timer", color = AlertRedSoft, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DurationStepperTile(
    modifier: Modifier,
    label: String,
    value: Int,
    onDec: () -> Unit,
    onInc: () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = SurfaceSoft,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onDec, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.HorizontalRule, contentDescription = "Decrease $label", tint = InkPrimary)
                }
                Text(
                    text = String.format(Locale.US, "%02d", value),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = DeepEmerald
                )
                IconButton(onClick = onInc, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Add, contentDescription = "Increase $label", tint = InkPrimary)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleTimePickerDialog(
    title: String,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = (initialMinute / 60).coerceIn(0, 23),
        initialMinute = (initialMinute % 60).coerceIn(0, 59),
        is24Hour = false
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        title = { Text(title, fontWeight = FontWeight.Bold, color = InkPrimary) },
        text = { TimeInput(state = state) },
        confirmButton = {
            Button(
                onClick = { onConfirm(state.hour * 60 + state.minute) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = PureWhite)
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = InkSecondary) }
        }
    )
}

private fun formatMinuteOfDay12h(totalMinutes: Int): String {
    val safe = ((totalMinutes % 1440) + 1440) % 1440
    val h24 = safe / 60
    val m = safe % 60
    val h12 = if (h24 % 12 == 0) 12 else h24 % 12
    val amPm = if (h24 < 12) "AM" else "PM"
    return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
}
