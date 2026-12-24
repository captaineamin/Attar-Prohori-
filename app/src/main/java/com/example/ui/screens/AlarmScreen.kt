package com.example.ui.screens

import android.Manifest
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.alarm.AlarmScheduler
import com.example.alarm.AlarmSoundEngine
import com.example.alarm.OfflineQrScannerView
import com.example.alarm.WakeUpPosterPdfGenerator
import com.example.alarm.WakeUpQrEngine
import com.example.data.local.MathAlarmEntity
import com.example.data.local.MathDifficulty
import com.example.protection.GuardPermissionsStatus
import com.example.protection.PermissionHelper
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.PermissionStatusRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlarmCardBg
import com.example.ui.theme.AlarmCardBorder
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
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleSoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Completely redesigned Smart Alarm cockpit featuring animated wake-up radar hero,
 * modular schedule cards with day-pill matrices, optional Math & QR verification badges,
 * and preserved offline alarm, custom audio, PDF poster, and scanner workflows.
 */
@Composable
fun AlarmScreen(
    @Suppress("UNUSED_PARAMETER") language: String,
    alarms: List<MathAlarmEntity>,
    permissions: GuardPermissionsStatus,
    onSaveAlarm: (MathAlarmEntity) -> Unit,
    onToggleAlarm: (MathAlarmEntity, Boolean) -> Unit,
    onDeleteAlarm: (MathAlarmEntity) -> Unit,
    onTestRing: (Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editingAlarm by remember { mutableStateOf<MathAlarmEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showTestScanner by remember { mutableStateOf(false) }
    var testScannerSuccess by remember { mutableStateOf(false) }
    var cameraGrantedLocal by remember(permissions.cameraGranted) {
        mutableStateOf(permissions.cameraGranted || PermissionHelper.isCameraGranted(context))
    }
    var posterFeedback by remember { mutableStateOf<String?>(null) }
    var isExportingPdf by remember { mutableStateOf(false) }
    var qrExpanded by remember { mutableStateOf(false) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(alarms) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val nextAlarmPair = remember(alarms, nowMillis) {
        alarms.filter { it.isEnabled }
            .map { it to AlarmScheduler.computeNextTriggerMillis(it, nowMillis) }
            .minByOrNull { it.second }
    }

    val qrBitmap = remember {
        WakeUpQrEngine.generateQrBitmap(sizePx = 320).asImageBitmap()
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraGrantedLocal = granted
        if (granted) {
            testScannerSuccess = false
            showTestScanner = true
        }
    }

    val legacyPdfSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = WakeUpPosterPdfGenerator.writePosterToUri(context, uri)
                posterFeedback = if (ok) "PDF saved successfully." else "Failed to write PDF file."
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { AlarmSoundEngine.stopPreview() }
    }

    val enabledCount = remember(alarms) { alarms.count { it.isEnabled } }

    Scaffold(
        containerColor = SurfaceWhite,
        topBar = {
            ModuleTopBar(
                title = "Smart Alarm",
                subtitle = "$enabledCount active • Customizable Wake-Up",
                accentColor = NeonBlueSoft,
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingAlarm = null
                    showEditor = true
                },
                containerColor = NeonBlue,
                contentColor = PureWhite,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.testTag("add_alarm_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Smart Alarm")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Digital Cockpit Hero Card
                item {
                    SmartAlarmCockpitHero(
                        nextAlarm = nextAlarmPair?.first,
                        nextTriggerMillis = nextAlarmPair?.second ?: 0L,
                        nowMillis = nowMillis,
                        activeCount = enabledCount,
                        totalCount = alarms.size,
                        onQuickAdd = {
                            editingAlarm = null
                            showEditor = true
                        },
                        onQuickTestRing = {
                            val target = nextAlarmPair?.first ?: alarms.firstOrNull()
                            if (target != null) onTestRing(target.id)
                        }
                    )
                }

                // 2. Permission Banners (Only when missing)
                if (!permissions.exactAlarmGranted || !permissions.fullScreenIntentGranted) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!permissions.exactAlarmGranted) {
                                PermissionStatusRow(
                                    title = "Exact Alarm Access",
                                    description = "Needed so alarms wake you up on the exact minute.",
                                    isGranted = false,
                                    buttonLabel = "Allow",
                                    onGrantClick = { PermissionHelper.openExactAlarmSettings(context) },
                                    testTag = "alarm_grant_exact_btn"
                                )
                            }
                            if (!permissions.fullScreenIntentGranted) {
                                PermissionStatusRow(
                                    title = "Full-Screen Alert",
                                    description = "Enables full-screen wake-up ring overlay.",
                                    isGranted = false,
                                    buttonLabel = "Allow",
                                    onGrantClick = { PermissionHelper.openFullScreenIntentSettings(context) },
                                    testTag = "alarm_grant_fullscreen_btn"
                                )
                            }
                        }
                    }
                }

                // 3. Alarm Schedules Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SCHEDULES (${alarms.size})",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = NeonBlueSoft
                        )
                        StatusPill(
                            text = "Math & QR Optional",
                            color = GuardGreenSoft
                        )
                    }
                }

                if (alarms.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = SurfaceCard,
                            border = BorderStroke(1.dp, BorderLight)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(NeonBlue.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Alarm, contentDescription = null, tint = NeonBlueSoft, modifier = Modifier.size(28.dp))
                                }
                                Text(
                                    text = "No Smart Alarms Yet",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = InkPrimary
                                )
                                Text(
                                    text = "Tap + to schedule a gentle alarm, math challenge, or QR wake-up mission.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                                Button(
                                    onClick = { editingAlarm = null; showEditor = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = PureWhite)
                                ) {
                                    Text("Create First Alarm")
                                }
                            }
                        }
                    }
                } else {
                    items(alarms, key = { it.id }) { alarm ->
                        RedesignedAlarmCard(
                            alarm = alarm,
                            nowMillis = nowMillis,
                            onToggle = { enabled -> onToggleAlarm(alarm, enabled) },
                            onEdit = {
                                editingAlarm = alarm
                                showEditor = true
                            },
                            onTestRing = { onTestRing(alarm.id) },
                            onDelete = { onDeleteAlarm(alarm) }
                        )
                    }
                }

                // 4. Collapsible Wake-Up QR Poster Pass Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.30f)),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { qrExpanded = !qrExpanded },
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
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(NeonPurple.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.CropSquare, contentDescription = null, tint = NeonPurpleSoft, modifier = Modifier.size(22.dp))
                                    }
                                    Column {
                                        Text(
                                            text = "Universal Wake-Up QR Pass",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = InkPrimary
                                        )
                                        Text(
                                            text = "Optional • Place far from bed for morning scan",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                    }
                                }
                                StatusPill(text = if (qrExpanded) "HIDE" else "OPEN", color = NeonPurpleSoft)
                            }

                            AnimatedVisibility(visible = qrExpanded) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = PureWhite,
                                        border = BorderStroke(1.dp, BorderLight)
                                    ) {
                                        Image(
                                            bitmap = qrBitmap,
                                            contentDescription = "Wake-Up QR Poster Code",
                                            modifier = Modifier
                                                .size(168.dp)
                                                .padding(10.dp)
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
                                                    val res = WakeUpPosterPdfGenerator.exportPosterToDownloads(context)
                                                    isExportingPdf = false
                                                    if (res.savedToDownloads) {
                                                        posterFeedback = res.message
                                                    } else {
                                                        legacyPdfSaveLauncher.launch(WakeUpPosterPdfGenerator.POSTER_FILE_NAME)
                                                    }
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = PureWhite),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("download_a4_qr_pdf_button")
                                        ) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_download_pdf),
                                                contentDescription = null,
                                                tint = PureWhite,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (isExportingPdf) "Creating..." else "A4 PDF", maxLines = 1)
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    val uri = WakeUpPosterPdfGenerator.createSharePosterUri(context)
                                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "application/pdf"
                                                        putExtra(Intent.EXTRA_STREAM, uri)
                                                        putExtra(Intent.EXTRA_SUBJECT, "Attar Prohori Wake-Up QR Poster (A4 PDF)")
                                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                    }
                                                    context.startActivity(Intent.createChooser(shareIntent, "Share or Print A4 QR Poster"))
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("share_a4_qr_pdf_button")
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = "Share PDF", modifier = Modifier.size(18.dp))
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            if (cameraGrantedLocal) {
                                                testScannerSuccess = false
                                                showTestScanner = true
                                            } else {
                                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.CropSquare, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Test Camera QR Scanner")
                                    }

                                    if (!posterFeedback.isNullOrBlank()) {
                                        Text(
                                            text = posterFeedback.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = GuardGreenSoft
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTestScanner) {
        AlertDialog(
            onDismissRequest = { showTestScanner = false },
            containerColor = SurfaceCard,
            title = {
                Text(
                    text = "Test QR Poster Scan",
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (testScannerSuccess) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = GuardGreen.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, GuardGreen)
                        ) {
                            Text(
                                text = "Universal Attar Prohori QR matched successfully! Ready for wake-up missions.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = GuardGreenSoft,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        OfflineQrScannerView(
                            modifier = Modifier.fillMaxWidth(),
                            onValidQrScanned = { testScannerSuccess = true }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showTestScanner = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (testScannerSuccess) GuardGreen else NeonBlue
                    )
                ) {
                    Text(if (testScannerSuccess) "Done" else "Close", color = PureWhite)
                }
            }
        )
    }

    if (showEditor) {
        AlarmEditorDialog(
            initial = editingAlarm,
            onDismiss = {
                AlarmSoundEngine.stopPreview()
                showEditor = false
            },
            onSave = { saved ->
                AlarmSoundEngine.stopPreview()
                onSaveAlarm(saved)
                showEditor = false
            }
        )
    }
}

@Composable
private fun SmartAlarmCockpitHero(
    nextAlarm: MathAlarmEntity?,
    nextTriggerMillis: Long,
    nowMillis: Long,
    activeCount: Int,
    totalCount: Int,
    onQuickAdd: () -> Unit,
    onQuickTestRing: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "alarm_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val diffMinutes = if (nextAlarm != null && nextTriggerMillis > nowMillis) {
        ((nextTriggerMillis - nowMillis) / 60_000L).toInt().coerceAtLeast(1)
    } else 0
    val hoursLeft = diffMinutes / 60
    val minsLeft = diffMinutes % 60
    val dayFraction = if (diffMinutes > 0) (1f - (diffMinutes.toFloat() / 1440f)).coerceIn(0.08f, 1f) else 0f

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = SurfaceCard,
        border = BorderStroke(
            1.2.dp,
            Brush.linearGradient(
                listOf(NeonBlue.copy(alpha = 0.5f), DeepEmerald.copy(alpha = 0.35f), NeonPurple.copy(alpha = 0.4f))
            )
        ),
        shadowElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(NeonBlue.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(180f, 80f),
                        radius = 580f
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Animated Orbital Countdown Ring
                    Box(
                        modifier = Modifier.size(116.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 8.dp.toPx()
                            val inset = stroke / 2f
                            drawCircle(
                                color = NeonBlue.copy(alpha = 0.10f * pulse),
                                radius = (size.minDimension / 2f) * (pulse.coerceAtMost(1.0f))
                            )
                            drawArc(
                                color = SurfaceMuted,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - inset * 2, size.height - inset * 2),
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            if (nextAlarm != null) {
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(NeonBlue, DeepEmerald, NeonPurple, NeonBlue)),
                                    startAngle = -90f,
                                    sweepAngle = 360f * dayFraction,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - inset * 2, size.height - inset * 2),
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = if (nextAlarm != null) NeonBlueSoft else InkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (nextAlarm != null) "${hoursLeft}h ${minsLeft}m" else "IDLE",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Black
                                ),
                                color = InkPrimary
                            )
                            Text(
                                text = if (nextAlarm != null) "REMAINING" else "NO ALARM",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.8.sp),
                                color = if (nextAlarm != null) NeonBlueSoft else InkMuted
                            )
                        }
                    }

                    // Next Alarm Time Readout
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            text = "$activeCount / $totalCount ARMED",
                            color = if (activeCount > 0) GuardGreenSoft else InkMuted
                        )
                        if (nextAlarm != null) {
                            val h12 = if (nextAlarm.hour % 12 == 0) 12 else nextAlarm.hour % 12
                            val amPm = if (nextAlarm.hour < 12) "AM" else "PM"
                            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = String.format(Locale.US, "%d:%02d", h12, nextAlarm.minute),
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = InkPrimary
                                )
                                Text(
                                    text = amPm,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = NeonBlueSoft,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                            Text(
                                text = nextAlarm.label.ifBlank { "Smart Alarm" },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = "All Alarms Paused",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = InkPrimary
                            )
                            Text(
                                text = "Schedule a Smart Alarm to start your disciplined morning.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                }

                // Quick Actions Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onQuickAdd,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = PureWhite),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Alarm", fontWeight = FontWeight.Bold)
                    }
                    if (totalCount > 0) {
                        OutlinedButton(
                            onClick = onQuickTestRing,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, NeonBlue.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp), tint = NeonBlueSoft)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Test Ring", color = NeonBlueSoft, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RedesignedAlarmCard(
    alarm: MathAlarmEntity,
    nowMillis: Long,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onTestRing: () -> Unit,
    onDelete: () -> Unit
) {
    val h12 = if (alarm.hour % 12 == 0) 12 else alarm.hour % 12
    val amPm = if (alarm.hour < 12) "AM" else "PM"
    val toneLabel = AlarmSoundEngine.getToneName(alarm.soundId, "en", alarm.customAudioName)
    val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")
    val nextMs = if (alarm.isEnabled) AlarmScheduler.computeNextTriggerMillis(alarm, nowMillis) else 0L
    val minsLeft = if (alarm.isEnabled && nextMs > nowMillis) ((nextMs - nowMillis) / 60_000L).toInt() else -1

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() },
        shape = RoundedCornerShape(22.dp),
        color = SurfaceCard,
        border = BorderStroke(
            1.dp,
            if (alarm.isEnabled) NeonBlue.copy(alpha = 0.42f) else BorderLight
        ),
        shadowElevation = if (alarm.isEnabled) 2.dp else 0.dp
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
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%d:%02d", h12, alarm.minute),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 34.sp
                            ),
                            color = if (alarm.isEnabled) InkPrimary else InkMuted
                        )
                        Text(
                            text = amPm,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (alarm.isEnabled) NeonBlueSoft else InkMuted,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                        if (minsLeft >= 0) {
                            Text(
                                text = "• in ${minsLeft / 60}h ${minsLeft % 60}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = GuardGreenSoft,
                                modifier = Modifier.padding(bottom = 6.dp, start = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = alarm.label.ifBlank { "Smart Alarm" },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (alarm.isEnabled) InkSecondary else InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Switch(
                    checked = alarm.isEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = PureWhite,
                        checkedTrackColor = NeonBlue
                    ),
                    modifier = Modifier.testTag("alarm_toggle_${alarm.id}")
                )
            }

            // Crisp Day Matrix Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                dayLetters.forEachIndexed { idx, letter ->
                    val on = (alarm.repeatDaysMask and (1 shl idx)) != 0
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    on && alarm.isEnabled -> NeonBlue.copy(alpha = 0.16f)
                                    on -> SurfaceSoft
                                    else -> Color.Transparent
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (on) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = when {
                                on && alarm.isEnabled -> NeonBlueSoft
                                on -> InkSecondary
                                else -> InkMuted.copy(alpha = 0.45f)
                            }
                        )
                    }
                }
            }

            // Badges + Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (alarm.requireMath) {
                        StatusPill(text = "MATH ${alarm.questionCount}Q", color = AmberGold)
                    } else {
                        StatusPill(text = "NO MATH", color = InkMuted)
                    }
                    if (alarm.requireQrScan) {
                        StatusPill(text = "QR", color = NeonPurpleSoft)
                    }
                    StatusPill(text = toneLabel.take(12), color = DeepEmerald)
                }

                Row {
                    IconButton(
                        onClick = onTestRing,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Test Ring", tint = NeonBlueSoft)
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Alarm", tint = AlertRedSoft)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmEditorDialog(
    initial: MathAlarmEntity?,
    onDismiss: () -> Unit,
    onSave: (MathAlarmEntity) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val timeState = rememberTimePickerState(
        initialHour = initial?.hour ?: 6,
        initialMinute = initial?.minute ?: 0,
        is24Hour = false
    )
    var label by remember { mutableStateOf(initial?.label ?: "Morning Alarm") }
    var requireMath by remember { mutableStateOf(initial?.requireMath ?: true) }
    var requireQrScan by remember { mutableStateOf(initial?.requireQrScan ?: false) }
    var difficulty by remember {
        val loaded = runCatching { MathDifficulty.valueOf(initial?.difficulty ?: MathDifficulty.EASY.name) }
            .getOrDefault(MathDifficulty.EASY)
        mutableStateOf(
            if (loaded in listOf(MathDifficulty.EASY, MathDifficulty.MEDIUM, MathDifficulty.HARD)) loaded
            else MathDifficulty.MEDIUM
        )
    }
    var questionCount by remember { mutableIntStateOf(initial?.questionCount ?: 2) }
    var gradualVolume by remember { mutableStateOf(initial?.gradualVolume ?: true) }
    var repeatMask by remember { mutableIntStateOf(initial?.repeatDaysMask ?: 127) }
    var soundId by remember { mutableStateOf(initial?.soundId ?: AlarmSoundEngine.TONE_DAWN_CHIME) }
    var customAudioUri by remember { mutableStateOf(initial?.customAudioUri) }
    var customAudioName by remember { mutableStateOf(initial?.customAudioName) }
    var previewingToneId by remember { mutableStateOf<String?>(null) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            customAudioUri = uri.toString()
            customAudioName = AlarmSoundEngine.resolveDisplayName(context, uri)
            soundId = AlarmSoundEngine.TONE_CUSTOM_AUDIO
        }
    }

    val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        title = {
            Text(
                text = if (initial == null) "New Smart Alarm" else "Edit Smart Alarm",
                color = InkPrimary,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TimeInput(state = timeState)

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Alarm Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Repeat Days", style = MaterialTheme.typography.labelLarge, color = InkSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    dayLabels.forEachIndexed { idx, d ->
                        val active = (repeatMask and (1 shl idx)) != 0
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable { repeatMask = repeatMask xor (1 shl idx) },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (active) NeonBlue else SurfaceMuted),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = d,
                                    color = if (active) PureWhite else InkSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = BorderLight)

                // Tone & Custom Audio Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = NeonBlueSoft, modifier = Modifier.size(18.dp))
                        Text("Alarm Sound", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                    }
                    TextButton(onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) }) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Custom Audio")
                    }
                }

                if (!customAudioUri.isNullOrBlank()) {
                    val isCustomSelected = soundId == AlarmSoundEngine.TONE_CUSTOM_AUDIO
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isCustomSelected) AlarmCardBg else SurfaceSoft,
                        border = BorderStroke(1.dp, if (isCustomSelected) NeonBlue else BorderLight),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { soundId = AlarmSoundEngine.TONE_CUSTOM_AUDIO }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isCustomSelected,
                                onClick = { soundId = AlarmSoundEngine.TONE_CUSTOM_AUDIO }
                            )
                            Text(
                                text = customAudioName ?: "Custom Audio File",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    if (previewingToneId == AlarmSoundEngine.TONE_CUSTOM_AUDIO) {
                                        AlarmSoundEngine.stopPreview()
                                        previewingToneId = null
                                    } else {
                                        previewingToneId = AlarmSoundEngine.TONE_CUSTOM_AUDIO
                                        AlarmSoundEngine.playPreview(
                                            context = context,
                                            toneId = AlarmSoundEngine.TONE_CUSTOM_AUDIO,
                                            customAudioUri = customAudioUri,
                                            scope = scope,
                                            onFinished = { previewingToneId = null }
                                        )
                                    }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    if (previewingToneId == AlarmSoundEngine.TONE_CUSTOM_AUDIO) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Preview custom audio",
                                    tint = NeonBlueSoft
                                )
                            }
                            IconButton(
                                onClick = {
                                    AlarmSoundEngine.stopPreview()
                                    customAudioUri = null
                                    customAudioName = null
                                    if (soundId == AlarmSoundEngine.TONE_CUSTOM_AUDIO) {
                                        soundId = AlarmSoundEngine.TONE_DAWN_CHIME
                                    }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = AlertRedSoft)
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AlarmSoundEngine.allTones.forEach { tone ->
                        val selected = soundId == tone.id
                        val playing = previewingToneId == tone.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) AlarmCardBg else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { soundId = tone.id }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = selected, onClick = { soundId = tone.id })
                                Text(
                                    text = tone.nameEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        if (playing) {
                                            AlarmSoundEngine.stopPreview()
                                            previewingToneId = null
                                        } else {
                                            AlarmSoundEngine.stopPreview()
                                            previewingToneId = tone.id
                                            AlarmSoundEngine.playPreview(
                                                context = context,
                                                toneId = tone.id,
                                                customAudioUri = null,
                                                scope = scope,
                                                onFinished = { previewingToneId = null }
                                            )
                                        }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        if (playing) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Preview tone",
                                        tint = NeonBlueSoft
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = BorderLight)

                // Optional Math & QR Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Calculate, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                        Text("Math Challenge (Optional)", color = InkPrimary, fontWeight = FontWeight.Medium)
                    }
                    Switch(checked = requireMath, onCheckedChange = { requireMath = it })
                }

                if (requireMath) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        alarmDifficultyOptions().forEach { (d, desc) ->
                            FilterChip(
                                selected = difficulty == d,
                                onClick = { difficulty = d },
                                label = { Text("${d.labelEn} — $desc") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AlarmCardBg,
                                    selectedLabelColor = NeonBlueSoft
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Questions: $questionCount", color = InkPrimary, fontWeight = FontWeight.Medium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1, 2, 3, 5).forEach { count ->
                                FilterChip(
                                    selected = questionCount == count,
                                    onClick = { questionCount = count },
                                    label = { Text("$count") }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.CropSquare, contentDescription = null, tint = NeonPurpleSoft, modifier = Modifier.size(18.dp))
                        Text("QR Poster Scan (Optional)", color = InkPrimary, fontWeight = FontWeight.Medium)
                    }
                    Switch(checked = requireQrScan, onCheckedChange = { requireQrScan = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Gradual Volume Ramp", color = InkPrimary)
                    Switch(checked = gradualVolume, onCheckedChange = { gradualVolume = it })
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AlarmCardBg,
                    border = BorderStroke(1.dp, AlarmCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when {
                            requireMath && requireQrScan -> "Dismissal: Solve Mental Math → Scan QR Poster"
                            requireMath -> "Dismissal: Solve Mental Math → Alarm Stops"
                            requireQrScan -> "Dismissal: Scan QR Poster → Alarm Stops (No Math)"
                            else -> "Dismissal: Tap Dismiss directly (No Math, No QR)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonBlueSoft,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val resolvedSoundId = if (soundId == AlarmSoundEngine.TONE_CUSTOM_AUDIO && customAudioUri.isNullOrBlank()) {
                        AlarmSoundEngine.TONE_DAWN_CHIME
                    } else {
                        soundId
                    }
                    onSave(
                        MathAlarmEntity(
                            id = initial?.id ?: 0,
                            hour = timeState.hour,
                            minute = timeState.minute,
                            label = label.ifBlank { "Smart Alarm" },
                            isEnabled = true,
                            difficulty = difficulty.name,
                            questionCount = questionCount,
                            repeatDaysMask = if (repeatMask == 0) 127 else repeatMask,
                            gradualVolume = gradualVolume,
                            snoozeLimit = 0,
                            soundId = resolvedSoundId,
                            customAudioUri = customAudioUri,
                            customAudioName = customAudioName,
                            requireMath = requireMath,
                            requireQrScan = requireQrScan
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonBlue),
                modifier = Modifier.testTag("save_alarm_button")
            ) {
                Text("Save", color = PureWhite)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = InkSecondary) }
        }
    )
}

private fun alarmDifficultyOptions(): List<Pair<MathDifficulty, String>> = listOf(
    MathDifficulty.EASY to "Quick +, − & times tables",
    MathDifficulty.MEDIUM to "2-digit mental +, − & ×",
    MathDifficulty.HARD to "Brisk mental ×, + & −"
)
