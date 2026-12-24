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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.alarm.WakeUpQrEngine
import com.example.data.local.GuardSettingsState
import com.example.protection.GuardPermissionsStatus
import com.example.protection.PermissionHelper
import com.example.soldier.AnnualPrayerSchedule
import com.example.soldier.PrayerMadhab
import com.example.soldier.PrayerTimeEngine
import com.example.soldier.SoldierEvaluation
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
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * SOLDIER Tactical Command screen featuring:
 * - Animated radar lock hero status
 * - Unbreakable Strict Mode Lock (1 day up to 365 days / 1 full year — cannot disable until expiry)
 * - 5-Waqt prayer accountability timeline + Madhab/City selector + QR Poster Pass + 1-year timetable
 *
 * Legacy "Custom Mission Timer" and "Scheduled Daily Lock" options have been removed.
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
    onActivateStrictLock: (Int) -> Unit = {},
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
    var showStrictConfirmDialog by remember { mutableStateOf(false) }
    var showExtendOptions by remember { mutableStateOf(false) }
    var qrExpanded by remember { mutableStateOf(false) }
    var isExportingPdf by remember { mutableStateOf(false) }
    var posterFeedback by remember { mutableStateOf<String?>(null) }
    var cameraGrantedLocal by remember(permissions.cameraGranted) {
        mutableStateOf(permissions.cameraGranted || PermissionHelper.isCameraGranted(context))
    }

    var selectedStrictDays by remember(settings.soldierStrictSelectedDays) {
        mutableIntStateOf(
            settings.soldierStrictSelectedDays.coerceIn(
                PrayerTimeEngine.MIN_STRICT_DAYS,
                PrayerTimeEngine.MAX_STRICT_DAYS
            )
        )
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

    val isStrictLocked = settings.isSoldierStrictLocked(nowMillis)
    val effectiveSoldierOn = settings.isEffectiveSoldierEnabled(nowMillis)

    val prayerEval = remember(
        nowMillis / 1000L,
        effectiveSchedule,
        effectiveSoldierOn,
        settings.soldierActivatedAtMillis,
        settings.soldierCompletedDateKey,
        settings.soldierCompletedPrayers,
        settings.soldierPrevDateKey,
        settings.soldierPrevIshaCompleted
    ) {
        PrayerTimeEngine.evaluateSoldierState(
            nowMillis = nowMillis,
            schedule = effectiveSchedule,
            soldierEnabled = effectiveSoldierOn,
            soldierActivatedAtMillis = settings.soldierActivatedAtMillis,
            completedDateKey = settings.soldierCompletedDateKey,
            completedPrayersRaw = settings.soldierCompletedPrayers,
            prevDateKey = settings.soldierPrevDateKey,
            prevIshaCompleted = settings.soldierPrevIshaCompleted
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

    val unlockDateFormatter = remember { SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.US) }
    val strictRemainingMs = (settings.soldierStrictLockedUntilMillis - nowMillis).coerceAtLeast(0L)
    val previewUnlockMillis = remember(nowMillis / 60_000L, selectedStrictDays, settings.soldierStrictLockedUntilMillis) {
        PrayerTimeEngine.computeStrictUnlockAtMillis(
            nowMillis = nowMillis,
            existingUnlockAtMillis = settings.soldierStrictLockedUntilMillis,
            durationDays = selectedStrictDays
        )
    }
    val wouldExtend = !isStrictLocked || previewUnlockMillis > settings.soldierStrictLockedUntilMillis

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
                subtitle = when {
                    prayerEval.isLocked -> "PRAYER LOCK ACTIVE • Scan QR to unlock"
                    isStrictLocked -> "STRICT LOCK ACTIVE • Cannot turn off"
                    else -> "Strict Mode (1 Day – 1 Year) • Prayer Shield"
                },
                accentColor = if (prayerEval.isLocked || isStrictLocked) AlertRedSoft else DeepEmerald,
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
                    isPrayerLocked = prayerEval.isLocked,
                    isStrictLocked = isStrictLocked,
                    strictRemainingMs = strictRemainingMs,
                    prayerEval = prayerEval,
                    prayerEnabled = effectiveSoldierOn,
                    nowMillis = nowMillis,
                    onOpenQrScan = {
                        if (cameraGrantedLocal) showQrScanner = true
                        else cameraLauncher.launch(Manifest.permission.CAMERA)
                    }
                )

                // 2. Permissions Check (compact)
                if (!permissions.accessibilityEnabled || !permissions.overlayGranted) {
                    PermissionStatusRow(
                        title = "App Lock Shield Needed",
                        description = "Enable Accessibility & Overlay so SOLDIER enforces your strict prayer lock offline.",
                        isGranted = false,
                        buttonLabel = "Setup",
                        onGrantClick = { PermissionHelper.openAccessibilitySettings(context) },
                        testTag = "soldier_grant_shield_btn"
                    )
                }

                // 3. UNBREAKABLE STRICT MODE LOCK (1 DAY TO 365 DAYS / 1 FULL YEAR)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("soldier_strict_mode_card"),
                    shape = RoundedCornerShape(24.dp),
                    color = SurfaceCard,
                    border = BorderStroke(
                        1.4.dp,
                        if (isStrictLocked) GoldCrest.copy(alpha = 0.85f) else DeepEmerald.copy(alpha = 0.35f)
                    ),
                    shadowElevation = 3.dp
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
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isStrictLocked) GoldCrest.copy(alpha = 0.20f)
                                            else DeepEmerald.copy(alpha = 0.14f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = if (isStrictLocked) AmberGold else DeepEmerald,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Strict Mode Lock (1 Day – 1 Year)",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = if (isStrictLocked) {
                                            "Locked • Cannot be turned off until expiry"
                                        } else {
                                            "একবার চালু করলে মেয়াদ শেষ না হওয়া পর্যন্ত অফ করা যাবে না"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isStrictLocked) AlertRedSoft else InkSecondary
                                    )
                                }
                            }
                            StatusPill(
                                text = if (isStrictLocked) "LOCKED" else "1–365D",
                                color = if (isStrictLocked) AlertRedSoft else DeepEmerald
                            )
                        }

                        if (isStrictLocked) {
                            val totalPlannedMs = (settings.soldierStrictSelectedDays * 86_400_000L).coerceAtLeast(86_400_000L)
                            val elapsedFraction = (1f - (strictRemainingMs.toFloat() / totalPlannedMs.toFloat())).coerceIn(0f, 1f)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("soldier_strict_active_panel"),
                                shape = RoundedCornerShape(18.dp),
                                color = AlertRed.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.55f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "REMAINING COMMITMENT TIME",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = AlertRedSoft
                                    )
                                    Text(
                                        text = PrayerTimeEngine.formatCountdownMs(strictRemainingMs),
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = InkPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Unlocks on ${unlockDateFormatter.format(Date(settings.soldierStrictLockedUntilMillis))}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = InkSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { elapsedFraction },
                                        color = GoldCrest,
                                        trackColor = BorderLight,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Disable switch is permanently locked until this countdown reaches zero.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AlertRedSoft,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { showExtendOptions = !showExtendOptions },
                                border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("soldier_extend_toggle_button")
                            ) {
                                Text(
                                    text = if (showExtendOptions) "Hide Extend Options" else "Extend Lock Duration (Longer Only)",
                                    color = DeepEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (!isStrictLocked || showExtendOptions) {
                            StrictDurationPickerContent(
                                selectedDays = selectedStrictDays,
                                onSelectDays = { selectedStrictDays = it.coerceIn(1, 365) },
                                previewUnlockText = unlockDateFormatter.format(Date(previewUnlockMillis)),
                                isExtending = isStrictLocked,
                                canCommit = wouldExtend,
                                onActivateClick = { showStrictConfirmDialog = true }
                            )
                        }
                    }
                }

                // 4. Prayer-First Accountability Toggle & Location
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
                                    Icon(
                                        imageVector = if (isStrictLocked) Icons.Rounded.Lock else Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = GoldCrest,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "5-Waqt Prayer Shield",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = InkPrimary
                                        )
                                        Text(
                                            text = if (isStrictLocked) {
                                                "Strict Mode Locked ON • ${settings.soldierCity}"
                                            } else {
                                                "${settings.soldierCity}, ${settings.soldierCountry} • ${madhab.displayName}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isStrictLocked) AlertRedSoft else InkSecondary
                                        )
                                    }
                                }
                                Switch(
                                    checked = effectiveSoldierOn,
                                    enabled = !isStrictLocked,
                                    onCheckedChange = { checked ->
                                        if (!isStrictLocked) {
                                            onToggleEnabled(checked)
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = PureWhite,
                                        checkedTrackColor = GuardGreen,
                                        disabledCheckedThumbColor = PureWhite,
                                        disabledCheckedTrackColor = GoldCrest
                                    ),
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

                    // 5. Collapsible Musalla QR Poster Pass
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

                    // 6. Full 1-Year Timetable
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

    if (showStrictConfirmDialog) {
        val unlockLabel = unlockDateFormatter.format(Date(previewUnlockMillis))
        AlertDialog(
            onDismissRequest = { showStrictConfirmDialog = false },
            containerColor = SurfaceWhite,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = AlertRedSoft
                )
            },
            title = {
                Text(
                    text = if (isStrictLocked) "Extend Strict Lock?" else "Lock SOLDIER Strict Mode?",
                    fontWeight = FontWeight.ExtraBold,
                    color = InkPrimary
                )
            },
            text = {
                Text(
                    text = "Duration: ${PrayerTimeEngine.describeStrictDuration(selectedStrictDays)}\n\n" +
                        "Unlocks on: $unlockLabel\n\n" +
                        "Once confirmed, SOLDIER CANNOT be turned off or shortened until this period expires.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showStrictConfirmDialog = false
                        showExtendOptions = false
                        onActivateStrictLock(selectedStrictDays)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald, contentColor = PureWhite),
                    modifier = Modifier.testTag("soldier_strict_confirm_button")
                ) {
                    Text("Lock & Commit", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStrictConfirmDialog = false }) {
                    Text("Cancel", color = InkSecondary)
                }
            },
            modifier = Modifier.testTag("soldier_strict_confirm_dialog")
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
private fun StrictDurationPickerContent(
    selectedDays: Int,
    onSelectDays: (Int) -> Unit,
    previewUnlockText: String,
    isExtending: Boolean,
    canCommit: Boolean,
    onActivateClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Preset duration chips spanning 1 day to 1 full year (365 days)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PrayerTimeEngine.SOLDIER_STRICT_PRESET_DAYS.forEach { days ->
                val chipLabel = when (days) {
                    1 -> "1 Day"
                    7 -> "7d"
                    30 -> "1 Mo"
                    60 -> "2 Mo"
                    90 -> "3 Mo"
                    120 -> "4 Mo"
                    180 -> "6 Mo"
                    270 -> "9 Mo"
                    365 -> "1 Year"
                    else -> "${days}d"
                }
                val selected = selectedDays == days
                FilterChip(
                    selected = selected,
                    onClick = { onSelectDays(days) },
                    label = { Text(chipLabel, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DeepEmerald.copy(alpha = 0.16f),
                        selectedLabelColor = DeepEmerald
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("soldier_strict_chip_$days")
                )
            }
        }

        // Exact day stepper + slider (1..365 days)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = SurfaceSoft,
            border = BorderStroke(1.dp, BorderLight)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { onSelectDays((selectedDays - 1).coerceAtLeast(1)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("soldier_strict_dec_day")
                    ) {
                        Icon(Icons.Rounded.HorizontalRule, contentDescription = "Decrease days", tint = InkPrimary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = PrayerTimeEngine.describeStrictDuration(selectedDays),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = DeepEmerald
                        )
                        Text(
                            text = "Unlocks: $previewUnlockText",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                    IconButton(
                        onClick = { onSelectDays((selectedDays + 1).coerceAtMost(365)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("soldier_strict_inc_day")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase days", tint = InkPrimary)
                    }
                }
                Slider(
                    value = selectedDays.toFloat(),
                    onValueChange = { onSelectDays(it.roundToInt().coerceIn(1, 365)) },
                    valueRange = 1f..365f,
                    colors = SliderDefaults.colors(
                        thumbColor = DeepEmerald,
                        activeTrackColor = DeepEmerald,
                        inactiveTrackColor = BorderLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("soldier_strict_slider")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("1 Day", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                    Text("6 Months", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                    Text("365 Days", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                }
            }
        }

        Button(
            enabled = canCommit,
            onClick = onActivateClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = DeepEmerald,
                contentColor = PureWhite
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("soldier_activate_strict_button")
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = when {
                    isExtending && !canCommit -> "Choose Longer Duration to Extend"
                    isExtending -> "Extend Strict Lock to $selectedDays Days"
                    else -> "Activate $selectedDays-Day Strict Lock"
                },
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun SoldierRadarHeroCard(
    isPrayerLocked: Boolean,
    isStrictLocked: Boolean,
    strictRemainingMs: Long,
    prayerEval: SoldierEvaluation,
    prayerEnabled: Boolean,
    nowMillis: Long,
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
    val accent = when {
        isPrayerLocked -> AlertRed
        isStrictLocked -> GoldCrest
        else -> GuardGreen
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = Color(0xFF0A1419),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)),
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
                    imageVector = if (isPrayerLocked || isStrictLocked) Icons.Rounded.Lock else Icons.Rounded.Shield,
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
                        isPrayerLocked -> "PRAYER LOCK"
                        isStrictLocked -> "STRICT LOCKED"
                        else -> "STANDBY READY"
                    },
                    color = accent
                )
                Text(
                    text = when {
                        isPrayerLocked -> "${prayerEval.missedWaqt?.displayName ?: "Prayer"} Missed"
                        isStrictLocked -> "Commitment Active"
                        prayerEnabled -> "Next: ${prayerEval.nextWaqtName}"
                        else -> "SOLDIER Command"
                    },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                    color = Color.White
                )
                val targetSubtitle = when {
                    isStrictLocked && strictRemainingMs > 0L ->
                        "Locked: ${PrayerTimeEngine.formatCountdownMs(strictRemainingMs)}"
                    prayerEnabled && prayerEval.nextTransitionMillis > nowMillis ->
                        "Next in: ${PrayerTimeEngine.formatCountdownMs(prayerEval.nextTransitionMillis - nowMillis)}"
                    else -> "Pick a 1–365 day strict lock below"
                }
                Text(
                    text = targetSubtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                    color = Color(0xFFBBD0D6)
                )
                if (isPrayerLocked) {
                    Button(
                        onClick = onOpenQrScan,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldCrest, contentColor = Color(0xFF0A1419)),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Scan Prayer QR", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
