package com.example.alarm

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.KeyguardManager
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.HikmatixApp
import com.example.R
import com.example.data.local.GuardSettingsState
import com.example.data.local.MathDifficulty
import com.example.engine.MathQuestion
import com.example.engine.OfflineMathEngine
import com.example.protection.PermissionHelper
import com.example.ui.components.GeometricAlarmPulseBackdrop
import com.example.ui.components.LockDisengagedOverlay
import com.example.ui.theme.AlarmCardBg
import com.example.ui.theme.TacticalCyberSanctuary
import com.example.ui.theme.AlarmCardBorder
import com.example.ui.theme.AlertRedSoft
import com.example.ui.theme.BorderLight
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.HikmatixGuardTheme
import com.example.ui.theme.HikmatixThemeState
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AlarmRingActivity : ComponentActivity() {

    private var alarmIdState by mutableIntStateOf(-1)
    private var resolvedAlarmIdState by mutableIntStateOf(-1)
    private var isTestRingState by mutableStateOf(false)
    private var extraSoundIdState by mutableStateOf<String?>(null)
    private var triggerSeqState by mutableIntStateOf(0)

    @Volatile
    private var verificationComplete = false

    @Volatile
    private var isPermissionDialogOpen = false

    @Volatile
    private var lockTaskRequestedOnce = false

    @Volatile
    private var verificationChallengeRequired = true

    private val snapBackHandler = Handler(Looper.getMainLooper())
    private val snapBackRunnable = Runnable {
        if (!verificationComplete && !isPermissionDialogOpen && !isFinishing && !isDestroyed) {
            val resumeIntent = Intent(this, AlarmRingActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmIdState)
                putExtra(AlarmService.EXTRA_TEST_RING, isTestRingState)
                extraSoundIdState?.let { putExtra(AlarmService.EXTRA_SOUND_ID, it) }
            }
            runCatching { startActivity(resumeIntent) }
        }
    }

    private fun readExtras(intent: Intent?, isNewIntent: Boolean) {
        if (intent == null) return
        val incomingAlarmId = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
        val isNewTrigger = intent.getBooleanExtra(AlarmService.EXTRA_NEW_TRIGGER, false)
        if (!isNewTrigger && (verificationComplete || WakeUpSessionGuard.isRecentlyDismissed(this, incomingAlarmId))) {
            verificationComplete = true
            lockBackCallback.isEnabled = false
            snapBackHandler.removeCallbacksAndMessages(null)
            AlarmService.stopNow(applicationContext)
            runCatching { stopLockTask() }
            finishAndRemoveTask()
            return
        }
        val isDifferentAlarm = incomingAlarmId > 0 && alarmIdState > 0 && incomingAlarmId != alarmIdState
        if (isNewTrigger) {
            verificationComplete = false
            resolvedAlarmIdState = -1
        }
        alarmIdState = incomingAlarmId
        isTestRingState = intent.getBooleanExtra(AlarmService.EXTRA_TEST_RING, false)
        extraSoundIdState = intent.getStringExtra(AlarmService.EXTRA_SOUND_ID)
        if (!isNewIntent || isNewTrigger || isDifferentAlarm) {
            triggerSeqState++
        }
    }

    private val lockBackCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            // Wake-up verification lock disables system back until math + QR scan finish.
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onBackPressedDispatcher.addCallback(this, lockBackCallback)
        val isDarkUi = HikmatixThemeState.isDark
        enableEdgeToEdge(
            statusBarStyle = if (isDarkUi) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            },
            navigationBarStyle = if (isDarkUi) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            }
        )
        configureLockScreenDisplay()
        readExtras(intent, isNewIntent = false)
        if (isFinishing) return

        setContent {
            HikmatixGuardTheme {
                val scope = rememberCoroutineScope()
                val alarmId = alarmIdState
                val extraSoundId = extraSoundIdState
                val triggerSeq = triggerSeqState

                var difficulty by remember(alarmId, triggerSeq) { mutableStateOf(MathDifficulty.MEDIUM) }
                var questionCount by remember(alarmId, triggerSeq) { mutableIntStateOf(2) }
                var requireMath by remember(alarmId, triggerSeq) { mutableStateOf(true) }
                var requireQrScan by remember(alarmId, triggerSeq) { mutableStateOf(true) }
                var alarmLabel by remember(alarmId, triggerSeq) { mutableStateOf("Smart Alarm") }
                var toneName by remember(alarmId, extraSoundId, triggerSeq) { mutableStateOf("Dawn Chime") }
                var verificationStage by remember(triggerSeq) { mutableStateOf(GuardSettingsState.WAKEUP_STAGE_MATH) }
                var loaded by remember(alarmId, extraSoundId, triggerSeq) { mutableStateOf(false) }

                LaunchedEffect(alarmId, extraSoundId, triggerSeq) {
                    val app = applicationContext as? HikmatixApp
                    val snapshot = app?.repository?.getSettingsSnapshot()
                    val effectiveAlarmId = if (alarmId > 0) alarmId else (snapshot?.pendingWakeUpAlarmId ?: -1)
                    resolvedAlarmIdState = effectiveAlarmId
                    if (WakeUpSessionGuard.isRecentlyDismissed(this@AlarmRingActivity, effectiveAlarmId)) {
                        completeVerificationAndFinish()
                        return@LaunchedEffect
                    }

                    val entity = if (effectiveAlarmId > 0) app?.repository?.getAlarmById(effectiveAlarmId) else null
                    if (entity != null) {
                        difficulty = runCatching { MathDifficulty.valueOf(entity.difficulty) }
                            .getOrDefault(MathDifficulty.MEDIUM)
                        questionCount = entity.questionCount.coerceIn(1, 5)
                        requireMath = entity.requireMath
                        requireQrScan = entity.requireQrScan
                        alarmLabel = entity.label
                        toneName = AlarmSoundEngine.getToneName(
                            toneId = extraSoundId ?: entity.soundId,
                            lang = "en",
                            customAudioName = entity.customAudioName
                        )
                    } else if (extraSoundId != null) {
                        toneName = AlarmSoundEngine.getToneName(extraSoundId, "en")
                    }

                    verificationChallengeRequired = requireMath || requireQrScan
                    verificationStage = when {
                        !requireMath && !requireQrScan -> GuardSettingsState.WAKEUP_STAGE_SIMPLE
                        !requireMath && requireQrScan -> GuardSettingsState.WAKEUP_STAGE_QR
                        snapshot?.pendingWakeUpStage == GuardSettingsState.WAKEUP_STAGE_QR && requireQrScan ->
                            GuardSettingsState.WAKEUP_STAGE_QR
                        else -> GuardSettingsState.WAKEUP_STAGE_MATH
                    }
                    loaded = true
                }

                var showLockDisengaged by remember { mutableStateOf(false) }
                LaunchedEffect(showLockDisengaged) {
                    if (showLockDisengaged) {
                        AlarmService.stopNow(applicationContext)
                        kotlinx.coroutines.delay(850L)
                        completeVerificationAndFinish()
                    }
                }

                if (loaded) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AlarmRingScreen(
                            triggerSeq = triggerSeq,
                            verificationComplete = verificationComplete || showLockDisengaged,
                            alarmLabel = alarmLabel,
                            toneName = toneName,
                            difficulty = difficulty,
                            questionCount = questionCount,
                            requireMath = requireMath,
                            requireQrScan = requireQrScan,
                            currentStage = verificationStage,
                            onMathStageCompleted = {
                                if (requireQrScan) {
                                    verificationStage = GuardSettingsState.WAKEUP_STAGE_QR
                                    scope.launch(Dispatchers.IO) {
                                        (applicationContext as? HikmatixApp)?.repository?.advanceWakeUpToQr()
                                    }
                                } else {
                                    showLockDisengaged = true
                                }
                            },
                            onPermissionDialogActiveChange = { active ->
                                isPermissionDialogOpen = active
                                if (!active && verificationChallengeRequired && requireQrScan && PermissionHelper.isCameraGranted(this@AlarmRingActivity)) {
                                    tryActivateScreenPinning()
                                }
                            },
                            onQrVerifiedDismiss = {
                                showLockDisengaged = true
                            }
                        )
                        if (showLockDisengaged) {
                            LockDisengagedOverlay(modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readExtras(intent, isNewIntent = true)
    }

    override fun onResume() {
        super.onResume()
        snapBackHandler.removeCallbacks(snapBackRunnable)
        configureImmersiveStickyBars()
        if (!verificationComplete && !isPermissionDialogOpen && verificationChallengeRequired && PermissionHelper.isCameraGranted(this)) {
            tryActivateScreenPinning()
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!verificationComplete && !isPermissionDialogOpen) {
            snapBackHandler.removeCallbacks(snapBackRunnable)
            snapBackHandler.postDelayed(snapBackRunnable, 160L)
        }
    }

    override fun onStop() {
        super.onStop()
        if (!verificationComplete && !isPermissionDialogOpen && !isFinishing && !isChangingConfigurations) {
            snapBackHandler.removeCallbacks(snapBackRunnable)
            snapBackHandler.postDelayed(snapBackRunnable, 180L)
        }
    }

    override fun onDestroy() {
        snapBackHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (!verificationComplete) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP,
                KeyEvent.KEYCODE_VOLUME_DOWN,
                KeyEvent.KEYCODE_VOLUME_MUTE -> {
                    clampAlarmStreamMax()
                    return true
                }
                KeyEvent.KEYCODE_APP_SWITCH,
                KeyEvent.KEYCODE_MENU,
                KeyEvent.KEYCODE_SEARCH -> {
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun clampAlarmStreamMax() {
        runCatching {
            val am = getSystemService(AudioManager::class.java) ?: return
            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
            am.adjustStreamVolume(AudioManager.STREAM_ALARM, AudioManager.ADJUST_UNMUTE, 0)
            am.setStreamVolume(AudioManager.STREAM_ALARM, maxVol, 0)
        }
    }

    private fun tryActivateScreenPinning() {
        if (!verificationChallengeRequired || lockTaskRequestedOnce || verificationComplete) return
        val am = getSystemService(ActivityManager::class.java) ?: return
        if (am.lockTaskModeState == ActivityManager.LOCK_TASK_MODE_NONE) {
            lockTaskRequestedOnce = true
            runCatching { startLockTask() }
        }
    }

    private fun configureLockScreenDisplay() {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(KeyguardManager::class.java)
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        configureImmersiveStickyBars()
    }

    private fun configureImmersiveStickyBars() {
        runCatching {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun completeVerificationAndFinish() {
        if (verificationComplete) return
        verificationComplete = true
        WakeUpSessionGuard.markVerifiedDismissed(
            context = applicationContext,
            alarmId = alarmIdState,
            altAlarmId = resolvedAlarmIdState
        )
        lockBackCallback.isEnabled = false
        snapBackHandler.removeCallbacksAndMessages(null)

        // Immediately silence active playback, vibration, wakeLock, and alarm notification.
        AlarmService.stopNow(applicationContext)

        val app = applicationContext as? HikmatixApp
        kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.SupervisorJob() + Dispatchers.IO + kotlinx.coroutines.NonCancellable
        ).launch {
            runCatching { app?.repository?.clearWakeUpVerification() }
            withContext(Dispatchers.Main.immediate) {
                AlarmService.stopNow(applicationContext)
            }
        }
        runCatching { stopLockTask() }
        finishAndRemoveTask()
    }
}

@Composable
private fun AlarmRingScreen(
    triggerSeq: Int,
    verificationComplete: Boolean,
    alarmLabel: String,
    toneName: String,
    difficulty: MathDifficulty,
    questionCount: Int,
    requireMath: Boolean,
    requireQrScan: Boolean,
    currentStage: String,
    onMathStageCompleted: () -> Unit,
    onPermissionDialogActiveChange: (Boolean) -> Unit,
    onQrVerifiedDismiss: () -> Unit
) {
    BackHandler(enabled = !verificationComplete) { }

    val questions = remember(difficulty, questionCount, triggerSeq, requireMath) {
        if (requireMath) OfflineMathEngine.generateAlarmBatch(questionCount, difficulty) else emptyList()
    }
    var currentIndex by remember(triggerSeq) { mutableIntStateOf(0) }
    var answerInput by remember(triggerSeq) { mutableStateOf("") }
    var errorMessage by remember(triggerSeq) { mutableStateOf<String?>(null) }
    val currentQuestion: MathQuestion? = if (questions.isNotEmpty()) {
        questions[currentIndex.coerceIn(0, questions.lastIndex)]
    } else null
    val currentTime = remember(triggerSeq) {
        SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
    }

    fun submitAnswer() {
        val activeQ = currentQuestion ?: run {
            onMathStageCompleted()
            return
        }
        if (OfflineMathEngine.isAnswerCorrect(answerInput, activeQ.answerValue)) {
            errorMessage = null
            answerInput = ""
            if (currentIndex + 1 >= questions.size) {
                onMathStageCompleted()
            } else {
                currentIndex++
            }
        } else {
            errorMessage = "Incorrect answer — keep trying!"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        TacticalCyberSanctuary.ObsidianBg,
                        TacticalCyberSanctuary.DeepSlate,
                        TacticalCyberSanctuary.ObsidianBg
                    )
                )
            )
            .systemBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        GeometricAlarmPulseBackdrop(
            accentColor = TacticalCyberSanctuary.CrimsonAlert,
            secondaryColor = TacticalCyberSanctuary.TacticalAmber,
            modifier = Modifier.fillMaxSize()
        )
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Clock & Ringing Badge
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(AlarmCardBg)
                        .border(1.5.dp, NeonBlue, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = "Alarm ringing",
                        tint = NeonBlueSoft,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = currentTime,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = MonoFontFamily,
                        fontSize = 42.sp
                    ),
                    color = InkPrimary
                )
                Text(
                    text = "$alarmLabel • $toneName",
                    style = MaterialTheme.typography.titleMedium,
                    color = NeonBlueSoft
                )
            }

            // Dynamic Progress Stepper (shown only when verification challenges are active)
            val inQrStage = currentStage == GuardSettingsState.WAKEUP_STAGE_QR
            if (requireMath || requireQrScan) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, AlarmCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (requireMath) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = if (inQrStage) ProtectionCardBg else AlarmCardBg,
                                border = BorderStroke(1.dp, if (inQrStage) ProtectionCardBorder else NeonBlue)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (inQrStage) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Math completed",
                                            tint = GuardGreen,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = if (requireQrScan) {
                                            "1. Math (${if (inQrStage) "Done" else "${currentIndex + 1}/${questions.size}"})"
                                        } else {
                                            "Math (${currentIndex + 1}/${questions.size})"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (inQrStage) GuardGreenSoft else NeonBlueSoft
                                    )
                                }
                            }
                        }

                        if (requireQrScan) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = if (inQrStage) AlarmCardBg else SurfaceSoft,
                                border = BorderStroke(1.dp, if (inQrStage) NeonBlue else BorderLight)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_qr_scanner),
                                        contentDescription = null,
                                        tint = if (inQrStage) NeonBlueSoft else InkSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (requireMath) "2. Scan QR" else "Scan QR",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (inQrStage) NeonBlueSoft else InkSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = currentStage,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "wake_up_stage_transition"
            ) { stage ->
                if (stage == GuardSettingsState.WAKEUP_STAGE_SIMPLE) {
                    // SIMPLE DISMISS MODE (Math & QR both disabled)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, AlarmCardBorder),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "TIME TO WAKE UP",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonBlueSoft,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "No math or QR verification is required for this alarm. Tap below to silence and dismiss.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onQrVerifiedDismiss,
                                colors = ButtonDefaults.buttonColors(containerColor = GuardGreen),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("alarm_simple_dismiss_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = PureWhite)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Dismiss Alarm",
                                    color = PureWhite,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else if (stage == GuardSettingsState.WAKEUP_STAGE_MATH && currentQuestion != null) {
                    // MATH CHALLENGE
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, AlarmCardBorder),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (requireQrScan) {
                                    "STEP 1 OF 2 • SOLVE MATH (${currentIndex + 1} / ${questions.size})"
                                } else {
                                    "SOLVE MATH TO DISMISS (${currentIndex + 1} / ${questions.size})"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonBlueSoft
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = currentQuestion.expression,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = MonoFontFamily,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = InkPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = currentQuestion.promptEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = answerInput,
                                onValueChange = {
                                    answerInput = it
                                    errorMessage = null
                                },
                                label = { Text("Type or tap your answer") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { submitAnswer() }),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonBlue,
                                    unfocusedBorderColor = AlarmCardBorder,
                                    focusedTextColor = InkPrimary,
                                    unfocusedTextColor = InkPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("alarm_math_input")
                            )

                            AnimatedVisibility(visible = errorMessage != null) {
                                Text(
                                    text = errorMessage ?: "",
                                    color = AlertRedSoft,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            val rows = listOf(
                                listOf("1", "2", "3"),
                                listOf("4", "5", "6"),
                                listOf("7", "8", "9"),
                                listOf("-", "0", ".")
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                rows.forEach { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        row.forEach { key ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(SurfaceMuted)
                                                    .clickable {
                                                        answerInput += key
                                                        errorMessage = null
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = key,
                                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                                                    color = InkPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(SurfaceMuted)
                                            .clickable {
                                                if (answerInput.isNotEmpty()) {
                                                    answerInput = answerInput.dropLast(1)
                                                }
                                                errorMessage = null
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = "Backspace",
                                            tint = InkSecondary
                                        )
                                    }
                                    Button(
                                        onClick = { submitAnswer() },
                                        colors = ButtonDefaults.buttonColors(containerColor = GuardGreen),
                                        modifier = Modifier
                                            .weight(2f)
                                            .height(48.dp)
                                            .testTag("alarm_submit_button"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = PureWhite)
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(
                                            text = when {
                                                currentIndex + 1 < questions.size -> "Next"
                                                requireQrScan -> "Continue to QR Scan"
                                                else -> "Dismiss Alarm"
                                            },
                                            color = PureWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // STEP 2: MANDATORY BEDSIDE-AWAY QR CODE SCAN
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, AlarmCardBorder),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (requireMath) {
                                    "STEP 2 OF 2 • WALK TO POSTER & SCAN QR"
                                } else {
                                    "WALK TO POSTER & SCAN QR"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonBlueSoft,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Get out of bed and scan your printed SOLDIER QR Poster to stop the alarm.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary,
                                textAlign = TextAlign.Center
                            )

                            OfflineQrScannerView(
                                modifier = Modifier.fillMaxWidth(),
                                onValidQrScanned = onQrVerifiedDismiss,
                                onPermissionDialogActiveChange = onPermissionDialogActiveChange
                            )
                        }
                    }
                }
            }

            // Lock Mode Indicator Footer (Snooze completely removed)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = InkSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        requireMath && requireQrScan -> "Snooze disabled • Locks active until Math + QR Scan finish"
                        requireMath -> "Snooze disabled • Locks active until Math challenge finishes"
                        requireQrScan -> "Snooze disabled • Locks active until QR Scan finishes"
                        else -> "Smart Alarm active • Tap Dismiss Alarm to silence"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
