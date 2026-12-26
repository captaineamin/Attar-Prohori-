package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.GuardSettingsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

private val FocusAmberGlow = Color(0xFFF5B041)
private val FocusWarmGold = Color(0xFFFFCF70)
private val FocusNightObsidian = Color(0xFF070C14)
private val FocusGlassSurface = Color(0xB80B1320)
private val FocusGlassBorder = Color(0x38F5B041)
private val FocusTextPrimary = Color(0xFFF8FAFC)
private val FocusTextMuted = Color(0xFFC2CDD9)
private val FocusDanger = Color(0xFFEF5350)

private val FOCUS_PRESETS_MIN = listOf(15, 25, 45, 60, 90, 120)

@Composable
fun FocusSanctuaryScreen(
    settings: GuardSettingsState,
    onStartFocusSession: (durationMinutes: Int, label: String, selectedPackages: List<Pair<String, String>>, lockInApp: Boolean) -> Unit,
    onStopFocusSession: () -> Unit,
    onSaveCustomImagePath: (String) -> Unit,
    onSaveCustomAudio: (uri: String, displayName: String) -> Unit,
    onSaveCustomNote: (String) -> Unit,
    onToggleFocusLock: (Boolean) -> Unit,
    onSavePomodoroConfig: (Boolean, Int) -> Unit = { _, _ -> },
    onDismissAntiCheatWarning: () -> Unit = {},
    onEnsureMaskedCodename: (String) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activity = context as? Activity

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedMinutes by remember(settings.focusSessionDurationMinutes) {
        mutableIntStateOf(settings.focusSessionDurationMinutes.coerceIn(1, 480))
    }
    var lockInApp by remember(settings.focusLockEnabled) {
        mutableStateOf(settings.focusLockEnabled)
    }

    val isSessionActive = settings.focusSessionEndMillis > nowMillis
    val remainingMillis = (settings.focusSessionEndMillis - nowMillis).coerceAtLeast(0L)
    val totalSessionMillis = remember(isSessionActive, settings.focusSessionEndMillis, settings.focusSessionDurationMinutes) {
        if (isSessionActive) {
            maxOf(remainingMillis, settings.focusSessionDurationMinutes.coerceAtLeast(1) * 60_000L)
        } else {
            selectedMinutes.coerceAtLeast(1) * 60_000L
        }
    }
    val progress = if (isSessionActive && totalSessionMillis > 0L) {
        (remainingMillis.toFloat() / totalSessionMillis.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }

    LaunchedEffect(settings.focusSessionEndMillis) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            if (settings.focusSessionEndMillis > nowMillis) {
                delay(500L)
            } else {
                break
            }
        }
    }

    LaunchedEffect(settings.focusMaskedCodename, settings.campusInstId) {
        if (settings.focusMaskedCodename.isBlank()) {
            val seed = "${context.packageName}_${settings.dailyChallengeDateKey}_${settings.campusInstId}"
            onEnsureMaskedCodename(seed)
        }
    }

    val effectiveCodename = remember(settings.focusMaskedCodename) {
        settings.focusMaskedCodename.ifBlank {
            com.example.engine.FocusLeaderboardEngine.generateMaskedCodename("${context.packageName}_attar")
        }
    }
    val leaderboardSnapshot = remember(
        nowMillis / 60_000L,
        settings.focusDailyMinutes,
        settings.focusDailyTargetHours,
        settings.focusLeaderboardDifficulty,
        settings.focusChallengeTitle,
        settings.focusLeaderboardCustomNames,
        settings.campusInstId,
        effectiveCodename
    ) {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = nowMillis }
        val minOfDay = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
        val useCampusPrivate = settings.campusInstId.isNotBlank() &&
            settings.parsedCampusExtendedPolicies().privateLeaderboardEnabled
        com.example.engine.FocusLeaderboardEngine.computeDailyLeaderboard(
            dayKey = com.example.engine.FocusLeaderboardEngine.currentDayKey(nowMillis),
            minuteOfDay = minOfDay,
            userMinutes = settings.focusDailyMinutes,
            userCodename = effectiveCodename,
            dailyTargetHours = settings.focusDailyTargetHours,
            difficulty = com.example.engine.LeaderboardDifficulty.fromCode(settings.focusLeaderboardDifficulty),
            challengeTitle = settings.focusChallengeTitle,
            customNamesCsv = settings.focusLeaderboardCustomNames,
            campusBatchId = if (useCampusPrivate) "${settings.campusInstId}_${settings.campusClassId}" else ""
        )
    }

    // Screen-awake + safe back-button lockdown while a locked focus session is running.
    val isLockedRunning = isSessionActive && settings.focusLockEnabled
    BackHandler(enabled = isLockedRunning) {
        // Intentionally held inside Focus Mode while locked; use Hold-to-Unlock button below.
    }

    DisposableEffect(isSessionActive, isLockedRunning) {
        if (isSessionActive) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        if (isLockedRunning) {
            runCatching { activity?.startLockTask() }
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (isLockedRunning) {
                runCatching { activity?.stopLockTask() }
            }
        }
    }

    // Load custom photo safely off main thread (or fall back to the bundled night study-desk photo).
    var customBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(settings.focusCustomImagePath) {
        customBitmap = if (settings.focusCustomImagePath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                decodeSampledBitmap(settings.focusCustomImagePath, maxDim = 1920)
            }
        } else {
            null
        }
    }

    // Zero-permission Photo Picker (copies into app filesDir for reboot persistence).
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    copyUriToInternalFocusBg(context, uri)
                }
                if (!savedPath.isNullOrBlank()) {
                    onSaveCustomImagePath(savedPath)
                }
            }
        }
    }

    // Custom audio playback (OpenDocument SAF with persistable permission, zero broad storage perms).
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isAudioPlaying by remember { mutableStateOf(false) }
    var audioVolume by remember { mutableFloatStateOf(0.65f) }
    var audioError by remember { mutableStateOf<String?>(null) }
    var showAudioControls by remember { mutableStateOf(false) }

    fun releasePlayer() {
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
        isAudioPlaying = false
    }

    fun startOrToggleAudio(uriStr: String) {
        if (uriStr.isBlank()) return
        val existing = mediaPlayer
        if (existing != null) {
            runCatching {
                if (existing.isPlaying) {
                    existing.pause()
                    isAudioPlaying = false
                } else {
                    existing.start()
                    isAudioPlaying = true
                }
            }.onFailure {
                releasePlayer()
                audioError = "Could not resume audio."
            }
            return
        }
        releasePlayer()
        audioError = null
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, Uri.parse(uriStr))
                isLooping = true
                setVolume(audioVolume, audioVolume)
                prepare()
                start()
            }
            mediaPlayer = mp
            isAudioPlaying = true
        }.onFailure {
            audioError = "Selected audio cannot be played. Choose another file."
            isAudioPlaying = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            releasePlayer()
        }
    }

    LaunchedEffect(audioVolume) {
        runCatching { mediaPlayer?.setVolume(audioVolume, audioVolume) }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val displayName = queryDisplayName(context, uri) ?: "Focus Audio"
            releasePlayer()
            onSaveCustomAudio(uri.toString(), displayName)
            audioError = null
            showAudioControls = true
            startOrToggleAudio(uri.toString())
        }
    }

    var showNoteDialog by remember { mutableStateOf(false) }
    var draftNote by remember(settings.focusCustomNote) { mutableStateOf(settings.focusCustomNote) }
    var showCustomDurationDialog by remember { mutableStateOf(false) }
    var customDurationText by remember { mutableStateOf(selectedMinutes.toString()) }

    // 3-second hold progress for safe Emergency Unlock when locked.
    var isHoldingUnlock by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isHoldingUnlock) {
        if (isHoldingUnlock) {
            val start = System.currentTimeMillis()
            val durationMs = 3000L
            while (isHoldingUnlock) {
                val frac = ((System.currentTimeMillis() - start).toFloat() / durationMs).coerceIn(0f, 1f)
                holdProgress = frac
                if (frac >= 1f) {
                    isHoldingUnlock = false
                    holdProgress = 0f
                    runCatching { activity?.stopLockTask() }
                    onStopFocusSession()
                    break
                }
                delay(24L)
            }
        } else {
            holdProgress = 0f
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(FocusNightObsidian)
    ) {
        val isCompactHeight = maxHeight < 700.dp
        val timerSize = minOf(maxWidth * 0.62f, maxHeight * 0.34f).coerceIn(148.dp, 290.dp)
        val scrollState = rememberScrollState()

        // 1. Full-bleed background: user custom photo or bundled night study desk photo.
        val activeBitmap = customBitmap
        if (activeBitmap != null) {
            Image(
                bitmap = activeBitmap.asImageBitmap(),
                contentDescription = "Custom Focus background photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.bg_focus_default),
                contentDescription = "Night study desk with warm glowing lamp",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 2. Subtle atmospheric scrim so timer & bottom glass controls stay razor-sharp without hiding the desk photo.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0x8A050911),
                            0.24f to Color(0x38050911),
                            0.52f to Color(0x46050911),
                            0.74f to Color(0x96050911),
                            1.0f to Color(0xE6050911)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = if (isCompactHeight) 6.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: Back button + Title + Lock Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = FocusGlassSurface,
                    border = BorderStroke(1.dp, Color(0x2EFFFFFF)),
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = { if (!isLockedRunning) onBack() },
                        enabled = !isLockedRunning,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("focus_back_button")
                    ) {
                        Icon(
                            imageVector = if (isLockedRunning) Icons.Rounded.Lock else Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = if (isLockedRunning) "Focus locked" else "Go back",
                            tint = if (isLockedRunning) FocusWarmGold else FocusTextPrimary
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "FOCUS MODE",
                        style = MaterialTheme.typography.labelMedium.copy(
                            letterSpacing = 2.4.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = FocusWarmGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isLockedRunning) "Stay-in-App Lock Active" else "Deep Study Sanctuary",
                        style = MaterialTheme.typography.labelSmall,
                        color = FocusTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Quick audio play/pause badge (visible when custom audio is loaded)
                if (settings.focusCustomAudioUri.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = FocusGlassSurface,
                        border = BorderStroke(1.dp, if (isAudioPlaying) FocusAmberGlow else Color(0x2EFFFFFF)),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = { showAudioControls = !showAudioControls },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("focus_audio_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isAudioPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                                contentDescription = "Toggle music controls",
                                tint = if (isAudioPlaying) FocusWarmGold else FocusTextPrimary
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 28.dp))

            // 3. Centerpiece proportional timer floating calmly in the dark wall area above the desk.
            val animatedProgress by animateFloatAsState(
                targetValue = progress,
                animationSpec = tween(durationMillis = 380),
                label = "focus_ring_progress"
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(timerSize)
                    .testTag("focus_timer_dial")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 7.dp.toPx()
                    val pad = strokePx * 1.4f
                    val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                    val topLeft = Offset(pad, pad)

                    // Subtle dark backing halo for crisp legibility on any custom user photo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x88070C14), Color(0x36070C14), Color.Transparent)
                        ),
                        radius = size.minDimension * 0.52f
                    )

                    // Track ring
                    drawArc(
                        color = Color(0x33FFFFFF),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    // Warm amber glow ring
                    drawArc(
                        color = FocusAmberGlow.copy(alpha = 0.28f),
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx + 6.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Crisp main progress arc
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(FocusWarmGold, FocusAmberGlow, FocusWarmGold)
                        ),
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    val formattedTime = if (isSessionActive) {
                        formatCountdownClock(remainingMillis)
                    } else {
                        formatCountdownClock(selectedMinutes * 60_000L)
                    }
                    Text(
                        text = formattedTime,
                        fontSize = if (formattedTime.length > 5) 38.sp else 46.sp,
                        fontWeight = FontWeight.Bold,
                        color = FocusTextPrimary,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        modifier = Modifier.testTag("focus_timer_text")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isSessionActive) {
                            settings.focusSessionLabel.ifBlank { "Stay focused" }
                        } else {
                            "Tap Start when ready"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = FocusWarmGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. Personal Note / Mantra display right beneath the timer.
            Surface(
                onClick = {
                    draftNote = settings.focusCustomNote
                    showNoteDialog = true
                },
                shape = RoundedCornerShape(16.dp),
                color = Color(0x66070C14),
                border = BorderStroke(1.dp, if (settings.focusCustomNote.isNotBlank()) FocusGlassBorder else Color(0x28FFFFFF)),
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("focus_note_display")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit focus note",
                        tint = FocusWarmGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = settings.focusCustomNote.ifBlank { "Write a focus note or goal..." },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (settings.focusCustomNote.isNotBlank()) FontWeight.Medium else FontWeight.Normal
                        ),
                        color = if (settings.focusCustomNote.isNotBlank()) FocusTextPrimary else FocusTextMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 18.dp))

            if (settings.focusAntiCheatWarning.isNotBlank()) {
                FocusAntiCheatBanner(
                    warning = settings.focusAntiCheatWarning,
                    onDismiss = onDismissAntiCheatWarning,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            if (!settings.focusModeEnabled && !isSessionActive) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = FocusGlassSurface,
                    border = BorderStroke(1.dp, FocusGlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .padding(bottom = 12.dp)
                ) {
                    Text(
                        text = "Focus Mode is temporarily paused by Admin remote configuration.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FocusWarmGold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            if (settings.focusLeaderboardEnabled) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0x66070C14),
                    border = BorderStroke(1.dp, FocusGlassBorder),
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .testTag("focus_rank_summary_pill")
                ) {
                    Text(
                        text = "Rank #${leaderboardSnapshot.userRank} • ${leaderboardSnapshot.userCodename} • Today ${com.example.engine.FocusLeaderboardEngine.formatMinutesCompact(settings.focusDailyMinutes)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = FocusWarmGold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            // 5. Optional mini audio player drawer when user selects phone music.
            AnimatedVisibility(
                visible = showAudioControls && settings.focusCustomAudioUri.isNotBlank(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = FocusGlassSurface,
                    border = BorderStroke(1.dp, FocusGlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .padding(bottom = 10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = { startOrToggleAudio(settings.focusCustomAudioUri) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("focus_audio_play_pause")
                            ) {
                                Icon(
                                    imageVector = if (isAudioPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isAudioPlaying) "Pause music" else "Play music",
                                    tint = FocusWarmGold
                                )
                            }
                            Text(
                                text = settings.focusCustomAudioName.ifBlank { "Custom Audio" },
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = FocusTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    releasePlayer()
                                    onSaveCustomAudio("", "")
                                    showAudioControls = false
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("focus_audio_remove")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove custom audio",
                                    tint = FocusTextMuted
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Volume",
                                tint = FocusTextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Slider(
                                value = audioVolume,
                                onValueChange = { audioVolume = it },
                                colors = SliderDefaults.colors(
                                    thumbColor = FocusWarmGold,
                                    activeTrackColor = FocusAmberGlow,
                                    inactiveTrackColor = Color(0x33FFFFFF)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (!audioError.isNullOrBlank()) {
                            Text(
                                text = audioError.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = FocusDanger
                            )
                        }
                    }
                }
            }

            // 6. Sleek Bottom Frosted Glass Control Dock.
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = FocusGlassSurface,
                border = BorderStroke(1.dp, Color(0x2EFFFFFF)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Duration presets (visible when idle)
                    if (!isSessionActive) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(FOCUS_PRESETS_MIN) { mins ->
                                val selected = selectedMinutes == mins
                                Surface(
                                    onClick = { selectedMinutes = mins },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) FocusAmberGlow else Color(0x22FFFFFF),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) FocusWarmGold else Color(0x26FFFFFF)
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(48.dp)
                                        .testTag("focus_preset_$mins")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Text(
                                            text = "${mins}m",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) FocusNightObsidian else FocusTextPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            item {
                                Surface(
                                    onClick = {
                                        customDurationText = selectedMinutes.toString()
                                        showCustomDurationDialog = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selectedMinutes !in FOCUS_PRESETS_MIN) FocusAmberGlow else Color(0x22FFFFFF),
                                    border = BorderStroke(1.dp, Color(0x36FFFFFF)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(48.dp)
                                        .testTag("focus_preset_custom")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Text(
                                            text = if (selectedMinutes !in FOCUS_PRESETS_MIN) "${selectedMinutes}m" else "Custom",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selectedMinutes !in FOCUS_PRESETS_MIN) FocusNightObsidian else FocusTextPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Photo + Music + Note quick controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FocusQuickToolButton(
                            icon = Icons.Rounded.AddPhotoAlternate,
                            label = if (settings.focusCustomImagePath.isNotBlank()) "Change" else "Photo",
                            active = settings.focusCustomImagePath.isNotBlank(),
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            testTag = "focus_pick_photo_button",
                            modifier = Modifier.weight(1f)
                        )
                        if (settings.focusCustomImagePath.isNotBlank()) {
                            Surface(
                                onClick = {
                                    runCatching { File(settings.focusCustomImagePath).delete() }
                                    onSaveCustomImagePath("")
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0x22FFFFFF),
                                border = BorderStroke(1.dp, Color(0x2EFFFFFF)),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("focus_reset_photo_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Reset to default photo",
                                        tint = FocusWarmGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        FocusQuickToolButton(
                            icon = Icons.Rounded.MusicNote,
                            label = if (settings.focusCustomAudioUri.isNotBlank()) "Audio" else "Music",
                            active = settings.focusCustomAudioUri.isNotBlank(),
                            onClick = {
                                audioPickerLauncher.launch(arrayOf("audio/*"))
                            },
                            testTag = "focus_pick_audio_button",
                            modifier = Modifier.weight(1f)
                        )
                        FocusQuickToolButton(
                            icon = Icons.Rounded.Edit,
                            label = "Note",
                            active = settings.focusCustomNote.isNotBlank(),
                            onClick = {
                                draftNote = settings.focusCustomNote
                                showNoteDialog = true
                            },
                            testTag = "focus_edit_note_button",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Stay-in-App Lock Toggle (only editable before starting session)
                    if (!isSessionActive) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    lockInApp = !lockInApp
                                    onToggleFocusLock(lockInApp)
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Stay in app lock",
                                    tint = if (lockInApp) FocusWarmGold else FocusTextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "Stay-in-App Lock",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = FocusTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Prevents leaving during focus time",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FocusTextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Switch(
                                checked = lockInApp,
                                onCheckedChange = {
                                    lockInApp = it
                                    onToggleFocusLock(it)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = FocusNightObsidian,
                                    checkedTrackColor = FocusAmberGlow,
                                    uncheckedThumbColor = FocusTextMuted,
                                    uncheckedTrackColor = Color(0x33FFFFFF)
                                ),
                                modifier = Modifier.testTag("focus_lock_switch")
                            )
                        }

                        // Pomodoro Cycle Toggle & Break Selection
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pomodoro Cycle (${selectedMinutes}m / ${settings.focusPomodoroBreakMinutes}m)",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = FocusTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Quick presets: 25/5 • 50/10",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FocusTextMuted
                                )
                            }
                            Switch(
                                checked = settings.focusPomodoroEnabled,
                                onCheckedChange = { enabled ->
                                    onSavePomodoroConfig(enabled, settings.focusPomodoroBreakMinutes)
                                    if (enabled && selectedMinutes !in listOf(25, 50)) {
                                        selectedMinutes = 25
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = FocusNightObsidian,
                                    checkedTrackColor = FocusAmberGlow,
                                    uncheckedThumbColor = FocusTextMuted,
                                    uncheckedTrackColor = Color(0x33FFFFFF)
                                ),
                                modifier = Modifier.testTag("focus_pomodoro_switch")
                            )
                        }
                        if (settings.focusPomodoroEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(25 to 5, 50 to 10, 45 to 10).forEach { (focusMin, breakMin) ->
                                    val chosen = selectedMinutes == focusMin && settings.focusPomodoroBreakMinutes == breakMin
                                    Surface(
                                        onClick = {
                                            selectedMinutes = focusMin
                                            onSavePomodoroConfig(true, breakMin)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (chosen) FocusAmberGlow else Color(0x22FFFFFF),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .height(48.dp)
                                            .testTag("focus_pomo_${focusMin}_${breakMin}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "$focusMin / $breakMin",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (chosen) FocusNightObsidian else FocusTextPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Primary Start / End / Hold-3s Emergency Unlock Action
                    if (!isSessionActive) {
                        Button(
                            enabled = settings.focusModeEnabled,
                            onClick = {
                                val label = settings.focusCustomNote.trim().take(36).ifBlank { "Deep Focus" }
                                onStartFocusSession(selectedMinutes, label, emptyList(), lockInApp)
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FocusAmberGlow,
                                contentColor = FocusNightObsidian
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("focus_start_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (lockInApp) "Start Locked Focus (${selectedMinutes}m)" else "Start Focus (${selectedMinutes}m)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else if (isLockedRunning) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0x33EF5350))
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onPress = {
                                            isHoldingUnlock = true
                                            try {
                                                awaitRelease()
                                            } finally {
                                                isHoldingUnlock = false
                                            }
                                        }
                                    )
                                }
                                .testTag("focus_emergency_unlock_hold"),
                            contentAlignment = Alignment.Center
                        ) {
                            // Animated fill bar during 3-second hold
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .align(Alignment.CenterStart)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(holdProgress)
                                        .height(52.dp)
                                        .background(FocusDanger.copy(alpha = 0.72f))
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = FocusTextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isHoldingUnlock) {
                                        "Keep holding to unlock (${((1f - holdProgress) * 3f).toInt() + 1}s)..."
                                    } else {
                                        "Hold 3s for Emergency Unlock"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = FocusTextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onStopFocusSession,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, FocusWarmGold.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = FocusWarmGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("focus_stop_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "End Focus Session",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (settings.focusLeaderboardEnabled) {
                Spacer(modifier = Modifier.height(14.dp))
                FocusLeaderboardPanel(
                    snapshot = leaderboardSnapshot,
                    totalSessions = settings.focusTotalSessions
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }

    // Personal Note Dialog
    if (showNoteDialog) {
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            containerColor = Color(0xFF0F1826),
            titleContentColor = FocusTextPrimary,
            textContentColor = FocusTextMuted,
            title = { Text("Your Focus Note") },
            text = {
                OutlinedTextField(
                    value = draftNote,
                    onValueChange = { if (it.length <= 240) draftNote = it },
                    placeholder = { Text("Write a study goal, dua, or reminder...") },
                    minLines = 3,
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FocusAmberGlow,
                        unfocusedBorderColor = Color(0x44FFFFFF),
                        focusedTextColor = FocusTextPrimary,
                        unfocusedTextColor = FocusTextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("focus_note_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCustomNote(draftNote.trim())
                        showNoteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FocusAmberGlow,
                        contentColor = FocusNightObsidian
                    ),
                    modifier = Modifier.testTag("focus_note_save_button")
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) {
                    Text("Cancel", color = FocusTextMuted)
                }
            }
        )
    }

    // Custom Duration Dialog
    if (showCustomDurationDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDurationDialog = false },
            containerColor = Color(0xFF0F1826),
            titleContentColor = FocusTextPrimary,
            title = { Text("Custom Duration (Minutes)") },
            text = {
                OutlinedTextField(
                    value = customDurationText,
                    onValueChange = { txt -> customDurationText = txt.filter { it.isDigit() }.take(3) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    placeholder = { Text("e.g. 50 or 180") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FocusAmberGlow,
                        unfocusedBorderColor = Color(0x44FFFFFF),
                        focusedTextColor = FocusTextPrimary,
                        unfocusedTextColor = FocusTextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("focus_custom_minutes_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = customDurationText.toIntOrNull()?.coerceIn(1, 480)
                        if (parsed != null) selectedMinutes = parsed
                        showCustomDurationDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FocusAmberGlow,
                        contentColor = FocusNightObsidian
                    )
                ) {
                    Text("Set", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDurationDialog = false }) {
                    Text("Cancel", color = FocusTextMuted)
                }
            }
        )
    }
}

@Composable
private fun FocusQuickToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (active) Color(0x30F5B041) else Color(0x1EFFFFFF),
        border = BorderStroke(1.dp, if (active) FocusGlassBorder else Color(0x28FFFFFF)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) FocusWarmGold else FocusTextPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = if (active) FocusWarmGold else FocusTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatCountdownClock(millis: Long): String {
    val totalSec = (millis / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

private fun copyUriToInternalFocusBg(context: Context, uri: Uri): String? {
    return runCatching {
        val targetFile = File(context.filesDir, "focus_bg_custom.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(targetFile).use { output ->
                input.copyTo(output)
            }
        }
        if (targetFile.exists() && targetFile.length() > 0L) targetFile.absolutePath else null
    }.getOrNull()
}

private fun decodeSampledBitmap(path: String, maxDim: Int): Bitmap? {
    val file = File(path)
    if (!file.exists() || file.length() == 0L) return null
    return runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        var sample = 1
        while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) {
            sample *= 2
        }
        val loadOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(path, loadOpts)
    }.getOrNull()
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()
}
