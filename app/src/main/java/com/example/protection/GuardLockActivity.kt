package com.example.protection

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.HikmatixApp
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppReligion
import com.example.data.local.GuardSettingsState
import com.example.data.local.QuranSeedData
import com.example.ui.theme.AlertRed
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldLightBg
import com.example.ui.theme.EmeraldRich
import com.example.ui.theme.GoldCrest
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.GoldWarm
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.HikmatixGuardTheme
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ProtectionCardBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay
import java.util.Locale

class GuardLockActivity : ComponentActivity() {

    private var lockModeState by mutableStateOf(MODE_FIVE_HOUR)
    private var appNameState by mutableStateOf("App")
    private var unlockAtMillisState by mutableLongStateOf(0L)
    private var ayahIdState by mutableIntStateOf(1)
    private var reasonState by mutableStateOf("")
    private var isPreviewState by mutableStateOf(false)
    private var triggerSeqState by mutableIntStateOf(0)

    private fun readExtras(intent: Intent?) {
        if (intent == null) return
        lockModeState = intent.getStringExtra(EXTRA_LOCK_MODE) ?: MODE_FIVE_HOUR
        appNameState = intent.getStringExtra(EXTRA_APP_NAME) ?: "App"
        unlockAtMillisState = intent.getLongExtra(EXTRA_UNLOCK_AT_MILLIS, 0L)
        ayahIdState = intent.getIntExtra(EXTRA_AYAH_ID, 1)
        reasonState = intent.getStringExtra(EXTRA_REASON) ?: ""
        isPreviewState = intent.getBooleanExtra(EXTRA_IS_PREVIEW, false)
        triggerSeqState++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        readExtras(intent)

        setContent {
            HikmatixGuardTheme {
                val app = applicationContext as? HikmatixApp
                val settingsState by (app?.repository?.settingsFlow?.collectAsStateWithLifecycle(
                    initialValue = GuardSettingsState()
                ) ?: remember { mutableStateOf(GuardSettingsState()) })
                val religion = settingsState.resolvedReligion

                val ayahId = ayahIdState
                val triggerSeq = triggerSeqState
                val mode = lockModeState
                var ayah by remember(ayahId) {
                    mutableStateOf(QuranSeedData.ayahs.firstOrNull { it.id == ayahId } ?: QuranSeedData.ayahs.first())
                }
                LaunchedEffect(ayahId) {
                    if (app != null) {
                        ayah = app.repository.getAyahById(ayahId)
                    }
                }

                val faithPassage = remember(religion, triggerSeq, ayahId) {
                    FaithContentEngine.passageForSeed(religion.name, triggerSeq.toLong() * 1000L + ayahId)
                }

                GuardLockScreen(
                    triggerSeq = triggerSeq,
                    mode = mode,
                    appName = appNameState,
                    unlockAtMillis = unlockAtMillisState,
                    reasonText = reasonState,
                    isPreview = isPreviewState,
                    religion = religion,
                    faithPassage = faithPassage,
                    onGoHome = {
                        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                            addCategory(Intent.CATEGORY_HOME)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        startActivity(homeIntent)
                        finish()
                    },
                    onOpenAttarProhori = {
                        val i = Intent(this, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            when (mode) {
                                MODE_STUDY_LOCK -> putExtra(MainActivity.EXTRA_START_ROUTE, com.example.ui.Routes.STUDY_LOCK)
                                MODE_SOLDIER_PRAYER -> putExtra(MainActivity.EXTRA_START_ROUTE, com.example.ui.Routes.SOLDIER)
                                MODE_NIGHT_CURFEW -> putExtra(MainActivity.EXTRA_START_ROUTE, com.example.ui.Routes.NIGHT_CURFEW)
                                MODE_YOUTUBE_DISTRACTION -> putExtra(MainActivity.EXTRA_START_ROUTE, com.example.ui.Routes.YOUTUBE_STUDY)
                                MODE_PARENTAL_LOCK -> putExtra(MainActivity.EXTRA_START_ROUTE, com.example.ui.Routes.PARENTAL_CONTROL)
                                MODE_CAMPUS_LOCK -> putExtra(MainActivity.EXTRA_START_ROUTE, com.example.ui.Routes.CAMPUS_CONTROL)
                            }
                        }
                        startActivity(i)
                        finish()
                    },
                    onExitPreview = {
                        finish()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readExtras(intent)
    }

    companion object {
        const val EXTRA_LOCK_MODE = "extra_lock_mode"
        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_UNLOCK_AT_MILLIS = "extra_unlock_at_millis"
        const val EXTRA_AYAH_ID = "extra_ayah_id"
        const val EXTRA_REASON = "extra_reason"
        const val EXTRA_IS_PREVIEW = "extra_is_preview"

        const val MODE_EXPLICIT_SHIELD = "explicit_shield"
        const val MODE_PORN_SURAH = "porn_surah" // Legacy alias mapped to instant calm 20s reflection shield
        const val MODE_ADULT_BLUR = "adult_blur"
        const val MODE_FIVE_HOUR = "five_hour"
        const val MODE_APP_BLOCK = "app_block"
        const val MODE_STUDY_LOCK = "study_lock"
        const val MODE_SOLDIER_PRAYER = "soldier_prayer"
        const val MODE_NIGHT_CURFEW = "night_curfew"
        const val MODE_YOUTUBE_DISTRACTION = "youtube_distraction"
        const val MODE_REELS_BLOCK = "reels_block"
        const val MODE_ANTI_REMOVAL = "anti_removal"
        const val MODE_CUSTOM_FILTER = "custom_filter"
        const val MODE_PARENTAL_LOCK = "PARENTAL_LOCK"
        const val MODE_CAMPUS_LOCK = "CAMPUS_LOCK"
    }
}

@Composable
private fun GuardLockScreen(
    triggerSeq: Int,
    mode: String,
    appName: String,
    unlockAtMillis: Long,
    reasonText: String,
    isPreview: Boolean,
    religion: AppReligion,
    faithPassage: FaithPassage,
    onGoHome: () -> Unit,
    onOpenAttarProhori: () -> Unit,
    onExitPreview: () -> Unit
) {
    val isExplicitShield = mode == GuardLockActivity.MODE_EXPLICIT_SHIELD ||
        mode == GuardLockActivity.MODE_PORN_SURAH
    val isBlurMode = mode == GuardLockActivity.MODE_ADULT_BLUR
    val isStudyLockMode = mode == GuardLockActivity.MODE_STUDY_LOCK
    val isSoldierLockMode = mode == GuardLockActivity.MODE_SOLDIER_PRAYER
    val isNightCurfewMode = mode == GuardLockActivity.MODE_NIGHT_CURFEW
    val isYouTubeStudyMode = mode == GuardLockActivity.MODE_YOUTUBE_DISTRACTION

    var mandatoryRemainingSec by remember(triggerSeq, mode) {
        mutableIntStateOf(if (isBlurMode) 0 else GuardOverlayManager.MANDATORY_WAIT_SECONDS)
    }

    LaunchedEffect(triggerSeq, mode) {
        if (!isBlurMode) {
            mandatoryRemainingSec = GuardOverlayManager.MANDATORY_WAIT_SECONDS
            while (mandatoryRemainingSec > 0) {
                delay(1000L)
                mandatoryRemainingSec--
            }
        }
    }

    val canExit = isBlurMode || mandatoryRemainingSec <= 0

    BackHandler(enabled = true) {
        if (canExit) {
            onGoHome()
        }
    }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(unlockAtMillis) {
        nowMillis = System.currentTimeMillis()
        while (unlockAtMillis > nowMillis) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val remainingMs = (unlockAtMillis - nowMillis).coerceAtLeast(0L)
    val countdownText = formatCountdown(remainingMs)

    val accent = when (mode) {
        GuardLockActivity.MODE_ANTI_REMOVAL,
        GuardLockActivity.MODE_PARENTAL_LOCK,
        GuardLockActivity.MODE_CAMPUS_LOCK,
        GuardLockActivity.MODE_SOLDIER_PRAYER -> AlertRed
        GuardLockActivity.MODE_REELS_BLOCK -> GoldWarm
        else -> DeepEmerald
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // Approved pure geometric noksha crest
            Surface(
                modifier = Modifier.size(84.dp),
                shape = RoundedCornerShape(22.dp),
                color = androidx.compose.ui.graphics.Color(0xFF072A23),
                border = BorderStroke(1.4.dp, if (accent == AlertRed) AlertRed.copy(alpha = 0.65f) else androidx.compose.ui.graphics.Color(0xFFE6B95C).copy(alpha = 0.80f)),
                shadowElevation = 3.dp
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_attar_logo_v2),
                    contentDescription = "Attar Prohori Brand Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (accent == AlertRed) AlertRed.copy(alpha = 0.08f) else EmeraldLightBg,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
            ) {
                Text(
                    text = when {
                        isExplicitShield -> "SAFE WEB SHIELD • 20s RESET"
                        mode == GuardLockActivity.MODE_ADULT_BLUR -> "PRIVACY VEIL ACTIVE"
                        mode == GuardLockActivity.MODE_ANTI_REMOVAL -> "UNINSTALL & SYSTEM LOCK"
                        mode == GuardLockActivity.MODE_SOLDIER_PRAYER -> "SOLDIER PRAYER LOCK"
                        mode == GuardLockActivity.MODE_REELS_BLOCK -> "SHORT-VIDEO GUARD"
                        mode == GuardLockActivity.MODE_STUDY_LOCK -> "STUDY LOCK ACTIVE"
                        mode == GuardLockActivity.MODE_NIGHT_CURFEW -> "NIGHT CURFEW"
                        mode == GuardLockActivity.MODE_YOUTUBE_DISTRACTION -> "YOUTUBE STUDY MODE"
                        mode == GuardLockActivity.MODE_CAMPUS_LOCK -> "CAMPUS CONTROL ACTIVE"
                        else -> "GUARD SHIELD ACTIVE"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Text(
                text = when {
                    isExplicitShield -> "$appName — Safe Web Shield"
                    mode == GuardLockActivity.MODE_ADULT_BLUR -> "$appName — Privacy Veil Active"
                    mode == GuardLockActivity.MODE_FIVE_HOUR -> "$appName — 5-Hour Shield"
                    mode == GuardLockActivity.MODE_ANTI_REMOVAL -> "System Settings Protected"
                    mode == GuardLockActivity.MODE_STUDY_LOCK -> "$appName — Study Lock Active"
                    mode == GuardLockActivity.MODE_SOLDIER_PRAYER -> "$appName — Prayer Lock (SOLDIER)"
                    mode == GuardLockActivity.MODE_NIGHT_CURFEW -> "$appName — Night Curfew Active"
                    mode == GuardLockActivity.MODE_YOUTUBE_DISTRACTION -> "YouTube Study Mode Only"
                    mode == GuardLockActivity.MODE_REELS_BLOCK -> "$appName — Short-Video Paused"
                    mode == GuardLockActivity.MODE_PARENTAL_LOCK -> "$appName — Family Shield Active"
                    mode == GuardLockActivity.MODE_CAMPUS_LOCK -> "$appName — Campus Policy Active"
                    mode == GuardLockActivity.MODE_CUSTOM_FILTER -> "Domain Guarded ($appName)"
                    else -> "$appName is Guarded"
                },
                style = MaterialTheme.typography.headlineMedium,
                color = InkPrimary,
                textAlign = TextAlign.Center
            )

            Text(
                text = when {
                    isExplicitShield ->
                        "Safe Web Shield paused $appName for 5 hours. Take a calm 20-second reflection pause before returning."
                    mode == GuardLockActivity.MODE_ADULT_BLUR ->
                        "Sensitive visual or text content was veiled on $appName."
                    mode == GuardLockActivity.MODE_FIVE_HOUR ->
                        "$appName is resting under a 5-hour shield. Wait 20 seconds before returning home."
                    mode == GuardLockActivity.MODE_STUDY_LOCK ->
                        "${reasonText.ifBlank { "Complete your daily study target to unlock $appName." }} (20s reset)"
                    mode == GuardLockActivity.MODE_SOLDIER_PRAYER ->
                        reasonText.ifBlank { "Scan your Prayer QR to unlock apps until the next waqt. Phone, SMS & Camera stay open." }
                    mode == GuardLockActivity.MODE_NIGHT_CURFEW ->
                        reasonText.ifBlank { "Night Curfew is active. Only Phone, SMS & essential communication apps stay open until morning." }
                    mode == GuardLockActivity.MODE_YOUTUBE_DISTRACTION ->
                        reasonText.ifBlank { "Shorts and non-academic channels are paused during YouTube Study Mode." }
                    mode == GuardLockActivity.MODE_REELS_BLOCK ->
                        reasonText.ifBlank { "Short-video feeds are paused to protect your focus & attention. (20s reset)" }
                    mode == GuardLockActivity.MODE_ANTI_REMOVAL ->
                        reasonText.ifBlank { "Uninstall Lock and Strict Lock keep your active protections secure. (20s reset)" }
                    mode == GuardLockActivity.MODE_PARENTAL_LOCK ->
                        "${reasonText.ifBlank { "Restricted by Family Shield settings." }} (20s reset)"
                    mode == GuardLockActivity.MODE_CAMPUS_LOCK ->
                        "${reasonText.ifBlank { "Paused by your School / College Campus policy." }} (Emergency calls stay open)"
                    mode == GuardLockActivity.MODE_CUSTOM_FILTER ->
                        "${reasonText.ifBlank { "Domain Guard rule matched" }} — 20s reset."
                    else -> "${reasonText.ifBlank { "$appName is paused by your active rule." }} (20s reset)"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center
            )

            if (isBlurMode) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f)),
                    shadowElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Privacy Veil Active",
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepEmerald
                        )
                        Text(
                            text = "Sensitive content on this feed has been veiled cleanly. Return safely below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, if (canExit) DeepEmerald.copy(alpha = 0.45f) else GoldCrest),
                    shadowElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = if (canExit) DeepEmerald else GoldWarm
                            )
                            Text(
                                text = if (canExit) "20-Second Reflection Complete" else "Calm Reflection Reset (20s)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (canExit) DeepEmerald else GoldWarm
                            )
                        }
                        Text(
                            text = String.format(Locale.US, "00:%02d", mandatoryRemainingSec),
                            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = MonoFontFamily),
                            color = InkPrimary
                        )
                        LinearProgressIndicator(
                            progress = {
                                ((GuardOverlayManager.MANDATORY_WAIT_SECONDS - mandatoryRemainingSec).toFloat() /
                                    GuardOverlayManager.MANDATORY_WAIT_SECONDS.toFloat()).coerceIn(0f, 1f)
                            },
                            color = if (canExit) DeepEmerald else GoldCrest,
                            trackColor = SurfaceMuted,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }

            if (unlockAtMillis > nowMillis) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, ProtectionCardBorder),
                    shadowElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "SHIELD COOLDOWN REMAINING",
                            style = MaterialTheme.typography.labelMedium,
                            color = DeepEmerald
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = countdownText,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = MonoFontFamily,
                                fontSize = 34.sp
                            ),
                            color = InkPrimary
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = SurfaceSoft,
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${religion.scriptureName.uppercase()} • ${faithPassage.category.uppercase()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = DeepEmerald
                    )
                    Text(
                        text = "“${faithPassage.englishText}”",
                        style = MaterialTheme.typography.titleMedium.copy(
                            lineHeight = 25.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = InkPrimary
                    )
                    Text(
                        text = faithPassage.reference,
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldRich,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onGoHome,
                    enabled = canExit,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepEmerald,
                        disabledContainerColor = SurfaceMuted
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("lock_open_home_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = if (canExit) Icons.Rounded.Home else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (canExit) PureWhite else InkSecondary
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = if (canExit) "Return Home" else "Wait (${mandatoryRemainingSec}s)",
                        color = if (canExit) PureWhite else InkSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onOpenAttarProhori,
                    enabled = canExit || isSoldierLockMode,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("lock_open_app_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (canExit || isSoldierLockMode) DeepEmerald else BorderLight
                    )
                ) {
                    Text(
                        text = when {
                            isSoldierLockMode -> "SCAN PRAYER QR"
                            isStudyLockMode -> "STUDY ROOM"
                            isNightCurfewMode -> "NIGHT CURFEW"
                            isYouTubeStudyMode -> "STUDY CHANNELS"
                            mode == GuardLockActivity.MODE_PARENTAL_LOCK -> "FAMILY SHIELD"
                            mode == GuardLockActivity.MODE_CAMPUS_LOCK -> "CAMPUS SHIELD"
                            else -> "OPEN ATTAR"
                        },
                        color = if (canExit || isSoldierLockMode) DeepEmerald else InkSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (isPreview) {
                TextButton(onClick = onExitPreview) {
                    Text("End Preview", color = InkSecondary)
                }
            }
        }
    }
}

private fun formatCountdown(ms: Long): String {
    val totalSec = ms / 1000L
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
}
