package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.HikmatixThemeState
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.GuardSettingsState
import com.example.engine.MindfulLoopGuardEngine
import com.example.protection.MindfulLoopRuntime
import com.example.ui.components.BreathingFrictionVeil
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.RadarSweepCanvas
import com.example.ui.components.StatusPill
import com.example.ui.theme.TacticalCyberSanctuary
import com.example.ui.theme.AlertRed
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldLightBg
import com.example.ui.theme.GoldCrest
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.GoldWarm
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay

@Composable
fun MindfulLoopScreen(
    settings: GuardSettingsState,
    onSetEnabled: (Boolean) -> Unit,
    onUpdateConfig: (sensitivityCode: String, cooldownMinutes: Int, lateNightBoost: Boolean) -> Unit,
    onStartCooldownNow: (Int) -> Unit,
    onClearCooldownNow: () -> Unit,
    onResetStats: () -> Unit,
    onOpenFocusMode: () -> Unit = {},
    onBack: () -> Unit
) {
    val liveEval by MindfulLoopRuntime.evaluationFlow.collectAsStateWithLifecycle()
    val cooldownUntil by MindfulLoopRuntime.cooldownUntilFlow.collectAsStateWithLifecycle()

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val selectedSensitivity = remember(settings.mindfulLoopSensitivity) {
        MindfulLoopGuardEngine.Sensitivity.fromCode(settings.mindfulLoopSensitivity)
    }

    val habitHistogram = remember(settings.mindfulLoopHourlyHabitHistogram) {
        MindfulLoopGuardEngine.parseHourlyHistogram(settings.mindfulLoopHourlyHabitHistogram)
    }
    val habitInsight = remember(habitHistogram) {
        MindfulLoopGuardEngine.analyzeHabitProfile(habitHistogram)
    }
    val selfControlScore = remember(
        settings.mindfulLoopDailyTriggeredLoops,
        settings.mindfulLoopDailyBlockedLoops,
        settings.mindfulLoopDailyGhostChecks
    ) {
        MindfulLoopGuardEngine.computeSelfControlScore(
            triggeredImpulses = settings.mindfulLoopDailyTriggeredLoops,
            resistedImpulses = settings.mindfulLoopDailyBlockedLoops,
            ghostChecks = settings.mindfulLoopDailyGhostChecks
        )
    }

    // Isolated sandbox simulator state so users can test the real SIC equations without polluting daily stats
    var simModeActive by remember { mutableStateOf(false) }
    var simWindow by remember { mutableStateOf(MindfulLoopGuardEngine.BehaviorWindow()) }
    var simClockOffsetMs by remember { mutableLongStateOf(0L) }
    var simSwitchCounter by remember { mutableIntStateOf(0) }
    val simNow = nowMillis + simClockOffsetMs
    val simEval = remember(simWindow, simNow, selectedSensitivity, settings.mindfulLoopLateNightBoost, habitHistogram, settings.mindfulLoopCooldownMinutes) {
        MindfulLoopGuardEngine.evaluate(
            window = simWindow,
            nowMillis = simNow,
            sensitivity = selectedSensitivity,
            lateNightBoostEnabled = settings.mindfulLoopLateNightBoost,
            hourlyHabitCounts = habitHistogram,
            currentPackageName = if (simWindow.activeDistractingApp.isNotBlank()) simWindow.activeDistractingApp else "com.instagram.android",
            baseCooldownMinutes = settings.mindfulLoopCooldownMinutes
        )
    }

    val activeEval = if (simModeActive) simEval else liveEval
    val cooldownRemainingMs = (cooldownUntil - nowMillis).coerceAtLeast(0L)
    var showBreathingVeil by remember { mutableStateOf(false) }

    val animatedRiskFraction by animateFloatAsState(
        targetValue = (activeEval.riskScore / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "riskArc"
    )

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (HikmatixThemeState.isDark) Color.Transparent else SurfaceWhite),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ModuleTopBar(
            title = "Smart Impulse Control (SIC)",
            subtitle = "ফোন ব্যবহারের আগে একটু থামতে শেখানোর ইঞ্জিন",
            accentColor = DeepEmerald,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 15.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            // 1. Hero Live Behavioral Impulse Radar Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mindful_loop_radar_card"),
                shape = RoundedCornerShape(24.dp),
                color = DeepEmerald,
                border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.45f)),
                shadowElevation = 3.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF0A1D24), TacticalCyberSanctuary.ObsidianBg)
                            )
                        )
                ) {
                    RadarSweepCanvas(
                        isScanning = settings.mindfulLoopEnabled || simModeActive,
                        threatAlert = activeEval.tier.level >= 3,
                        accentColor = TacticalCyberSanctuary.ElectricCyan,
                        modifier = Modifier.matchParentSize()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 15.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = if (simModeActive) "SIMULATION" else if (settings.mindfulLoopEnabled) "SIC ACTIVE" else "PAUSED",
                                color = if (simModeActive) GoldCrest else if (settings.mindfulLoopEnabled) Color(0xFF34D399) else Color(0xFF94A3B8)
                            )
                            StatusPill(
                                text = "L${activeEval.tier.level} • ${activeEval.tier.code}",
                                color = if (activeEval.tier.level >= 3) Color(0xFFFBBF24) else GoldCrest
                            )
                        }

                        // Radial Impulse Score Arc Canvas
                        Box(
                            modifier = Modifier.size(148.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = 14.dp.toPx()
                                val inset = strokeWidth / 2f + 6.dp.toPx()
                                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                                val topLeft = Offset(inset, inset)

                                drawArc(
                                    color = Color.White.copy(alpha = 0.14f),
                                    startAngle = 135f,
                                    sweepAngle = 270f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                                val sweep = 270f * animatedRiskFraction
                                val arcBrush = Brush.sweepGradient(
                                    colors = listOf(Color(0xFF34D399), GoldCrest, Color(0xFFEF4444))
                                )
                                drawArc(
                                    brush = arcBrush,
                                    startAngle = 135f,
                                    sweepAngle = sweep.coerceAtLeast(4f),
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${activeEval.riskScore}",
                                    fontSize = 38.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = MonoFontFamily,
                                    color = PureWhite
                                )
                                Text(
                                    text = "IMPULSE / 100",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldCrest,
                                    letterSpacing = 0.8.sp
                                )
                            }
                        }

                        // Self-Control Score Pill inside hero
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "আজকের Self-Control Score: $selfControlScore / 100",
                                color = PureWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = MonoFontFamily,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }

                        Text(
                            text = activeEval.insightBn,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = PureWhite,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = activeEval.insightEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center
                        )

                        Surface(
                            onClick = { showBreathingVeil = true },
                            shape = RoundedCornerShape(14.dp),
                            color = TacticalCyberSanctuary.ElectricCyan.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, TacticalCyberSanctuary.ElectricCyan.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("sic_open_breathing_veil")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = TacticalCyberSanctuary.ElectricCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Launch Breathing Friction Veil (5s)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite
                                )
                            }
                        }

                        AnimatedVisibility(visible = cooldownRemainingMs > 0L && !simModeActive) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AlertRed.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.5f))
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
                                            imageVector = Icons.Rounded.Timer,
                                            contentDescription = "Active cooldown",
                                            tint = Color(0xFFFECACA),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "কুল-ডাউন চলছে: ${MindfulLoopGuardEngine.formatRemainingCooldown(cooldownRemainingMs)}",
                                            color = PureWhite,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = MonoFontFamily,
                                            fontSize = 13.sp
                                        )
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(onClick = onClearCooldownNow)
                                            .testTag("mindful_clear_cooldown_button"),
                                        color = PureWhite.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "বাতিল",
                                            color = PureWhite,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Master Switch Row
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Smart Impulse Control চালু করুন",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = PureWhite
                                    )
                                    Text(
                                        text = "অফলাইন-ফার্স্ট • কোনো ব্যক্তিগত ডেটা বাইরে যায় না",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.72f)
                                    )
                                }
                                Switch(
                                    checked = settings.mindfulLoopEnabled,
                                    onCheckedChange = onSetEnabled,
                                    modifier = Modifier.testTag("mindful_loop_master_switch"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = DeepEmerald,
                                        checkedTrackColor = GoldCrest,
                                        uncheckedThumbColor = PureWhite,
                                        uncheckedTrackColor = Color.White.copy(alpha = 0.25f)
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 2. Daily Impact Metrics Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = "আনলক (আজ)",
                    value = "${settings.mindfulLoopDailyPickups}",
                    accent = DeepEmerald,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "নোটিফ. ছাড়া",
                    value = "${settings.mindfulLoopDailyNoNotifChecks}",
                    accent = Color(0xFFB54708),
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "বিরতি সফল",
                    value = "${settings.mindfulLoopDailyBlockedLoops}",
                    accent = GoldWarm,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "বাঁচা সময়",
                    value = "${settings.mindfulLoopDailyMinutesSaved}m",
                    accent = Color(0xFF0E7490),
                    modifier = Modifier.weight(1f)
                )
            }

            // 3. Corrected 6-Signal Behavioral Breakdown Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "সংশোধিত ৬-সিগন্যাল Behavioral Scoring",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = InkPrimary
                            )
                            Text(
                                text = "ডাবল-কাউন্টিং মুক্ত • Smooth Time Decay (0–100)",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "SIC signals",
                            tint = DeepEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    SignalProgressRow(
                        label = "১. বারবার আনলক (Unlock Frequency • 22%)",
                        detail = "${activeEval.pickupsLast5Min}x / 5m • ${activeEval.pickupsLast10Min}x / 10m • ${activeEval.pickupsLastHour}x / 1h",
                        score = activeEval.pickupScore,
                        tint = DeepEmerald
                    )
                    SignalProgressRow(
                        label = "২. একই অ্যাপ বারবার খোলা (App Open Loop • 18%)",
                        detail = "সর্বোচ্চ ${activeEval.maxSameAppOpens5Min} বার একই অ্যাপ / 5m",
                        score = activeEval.appOpenLoopScore,
                        tint = Color(0xFF047857)
                    )
                    SignalProgressRow(
                        label = "৩. দ্রুত অ্যাপ পরিবর্তন (App Switching • 15%)",
                        detail = "${activeEval.pingPongLoopsLast5Min} ping-pong • ${activeEval.rapidSwitchesLast5Min} rapid",
                        score = activeEval.switchScore,
                        tint = Color(0xFF0E7490)
                    )
                    SignalProgressRow(
                        label = "৪. দীর্ঘ উদ্দেশ্যহীন ব্যবহার (Continuous • 18%)",
                        detail = "${activeEval.continuousDistractingMinutes} মিনিট একটানা ডিস্ট্র্যাক্টিং অ্যাপে",
                        score = activeEval.continuousUsageScore,
                        tint = Color(0xFF7C3AED)
                    )
                    SignalProgressRow(
                        label = "৫. নোটিফিকেশন ছাড়া চেক (Compulsive Check • 17%)",
                        detail = "${activeEval.noNotifChecksLast30Min} unprompted • ${activeEval.ghostChecksLast30Min} ghost (<15s)",
                        score = activeEval.noNotifCheckScore,
                        tint = Color(0xFFB54708)
                    )
                    SignalProgressRow(
                        label = "৬. স্ক্রল ও ট্যাপ গতি (Optional Burst • 10%)",
                        detail = "${activeEval.tapsLast30Sec} taps • ${activeEval.scrollsLast30Sec} scrolls / 30s",
                        score = activeEval.tapBurstScore,
                        tint = GoldWarm
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceSoft)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Rest: ${"%.2f".format(activeEval.restDecayFactor)}×",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                            color = DeepEmerald
                        )
                        Text(
                            text = "Night: ${"%.2f".format(activeEval.circadianMultiplier)}×",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                            color = if (activeEval.circadianMultiplier > 1f) Color(0xFFB54708) else InkSecondary
                        )
                        Text(
                            text = "Habit: ${"%.2f".format(activeEval.habitLearnedBoost)}×",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                            color = if (activeEval.habitLearnedBoost > 1f) GoldWarm else InkSecondary
                        )
                    }
                }
            }

            // 4. Habit Learning 24-Hour Profile Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Habit Learning (২৪ ঘণ্টার অভ্যাস মানচিত্র)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = InkPrimary
                    )
                    Text(
                        text = habitInsight.labelBn,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = DeepEmerald
                    )
                    val maxVal = (habitInsight.hourlyDistribution.maxOrNull() ?: 0).coerceAtLeast(1)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        habitInsight.hourlyDistribution.forEachIndexed { hour, count ->
                            val frac = (count.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                            val isPeak = hour == habitInsight.peakHourOfDay && count > 0
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height((56 * frac).dp)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(if (isPeak) GoldWarm else DeepEmerald.copy(alpha = if (count > 0) 0.55f else 0.14f))
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("00h", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = InkSecondary)
                        Text("06h", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = InkSecondary)
                        Text("12h", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = InkSecondary)
                        Text("18h", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = InkSecondary)
                        Text("23h", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = InkSecondary)
                    }
                }
            }

            // 5. Smart Cooldown, Sensitivity & Focus Mode Action
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Smart Cooldown ও সেন্সিটিভিটি",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = InkPrimary
                        )
                        StatusPill(
                            text = "NEXT: ${activeEval.suggestedCooldownMinutes}m",
                            color = GoldWarm
                        )
                    }
                    Text(
                        text = "বারবার চেষ্টা করলে বিরতি ধাপে ধাপে বাড়ে (1m → 2m → 5m → 10m)। শান্ত থাকলে ৪৫ মিনিটে স্বয়ংক্রিয়ভাবে কমে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MindfulLoopGuardEngine.Sensitivity.entries.forEach { sens ->
                            val selected = selectedSensitivity == sens
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onUpdateConfig(
                                            sens.code,
                                            settings.mindfulLoopCooldownMinutes,
                                            settings.mindfulLoopLateNightBoost
                                        )
                                    }
                                    .testTag("mindful_sens_${sens.code.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) DeepEmerald else SurfaceSoft,
                                border = BorderStroke(1.dp, if (selected) GoldCrest else BorderLight)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = sens.labelBn,
                                        color = if (selected) PureWhite else InkPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "${sens.multiplier}×",
                                        color = if (selected) GoldCrest else InkSecondary,
                                        fontSize = 11.sp,
                                        fontFamily = MonoFontFamily
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1, 2, 3, 5, 10).forEach { mins ->
                            val selected = settings.mindfulLoopCooldownMinutes == mins
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        onUpdateConfig(
                                            selectedSensitivity.code,
                                            mins,
                                            settings.mindfulLoopLateNightBoost
                                        )
                                    }
                                    .testTag("mindful_cooldown_${mins}m"),
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) GoldSoftBg else SurfaceSoft,
                                border = BorderStroke(1.dp, if (selected) GoldWarm else BorderLight)
                            ) {
                                Text(
                                    text = "বেস $mins মি.",
                                    color = if (selected) InkPrimary else InkSecondary,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "রাতের অতিরিক্ত সতর্কতা (২২:০০–০৫:০০)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = InkPrimary
                            )
                            Text(
                                text = "ঘুমানোর আগে স্ক্রলিং কমাতে ১.১৬× বাড়তি সেন্সিটিভিটি",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        Switch(
                            checked = settings.mindfulLoopLateNightBoost,
                            onCheckedChange = {
                                onUpdateConfig(selectedSensitivity.code, settings.mindfulLoopCooldownMinutes, it)
                            },
                            modifier = Modifier.testTag("mindful_late_night_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = DeepEmerald
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onStartCooldownNow(activeEval.suggestedCooldownMinutes) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mindful_start_cooldown_now"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald)
                        ) {
                            Icon(imageVector = Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "Mindful Reset (${activeEval.suggestedCooldownMinutes}m)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = onOpenFocusMode,
                            modifier = Modifier.testTag("sic_open_focus_mode"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.45f))
                        ) {
                            Icon(imageVector = Icons.Rounded.Bolt, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Focus", color = DeepEmerald, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = onResetStats,
                            modifier = Modifier.testTag("mindful_reset_stats_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BorderLight)
                        ) {
                            Icon(imageVector = Icons.Rounded.Refresh, contentDescription = "Reset stats", tint = InkSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // 6. Interactive Algorithm Simulator Lab (Isolated from real stats)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SurfaceMuted,
                border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SIC সিমুলেটর (লাইভ টেস্ট ল্যাব)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = InkPrimary
                            )
                            Text(
                                text = "আসল ডেটা না বদলে প্রতিটি সিগন্যাল পরীক্ষা করুন",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        Switch(
                            checked = simModeActive,
                            onCheckedChange = { enabled ->
                                simModeActive = enabled
                                if (!enabled) {
                                    simWindow = MindfulLoopGuardEngine.BehaviorWindow()
                                    simClockOffsetMs = 0L
                                }
                            },
                            modifier = Modifier.testTag("mindful_simulator_toggle"),
                            colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = GoldWarm)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SimActionChip("+১ আনলক (নোটিফ. ছাড়া)", Modifier.weight(1f), "sim_add_pickup") {
                            simModeActive = true
                            simWindow = MindfulLoopGuardEngine.recordPickup(simWindow, simNow).first
                            simClockOffsetMs += 10_000L
                        }
                        SimActionChip("+একই অ্যাপ লুপ", Modifier.weight(1f), "sim_add_loop") {
                            simModeActive = true
                            var w = MindfulLoopGuardEngine.recordAppSwitch(simWindow, "com.instagram.android", simNow)
                            w = MindfulLoopGuardEngine.recordAppSwitch(w, "com.launcher.home", simNow + 4_000L)
                            w = MindfulLoopGuardEngine.recordAppSwitch(w, "com.instagram.android", simNow + 8_000L)
                            simWindow = w
                            simClockOffsetMs += 12_000L
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SimActionChip("+ঘোস্ট চেক (<১৫ সে.)", Modifier.weight(1f), "sim_add_ghost") {
                            simModeActive = true
                            val w = MindfulLoopGuardEngine.recordPickup(simWindow, simNow).first
                            simWindow = MindfulLoopGuardEngine.recordScreenOff(w, simNow + 8_000L).first
                            simClockOffsetMs += 15_000L
                        }
                        SimActionChip("+১৫ মি. একটানা ব্যবহার", Modifier.weight(1f), "sim_add_continuous") {
                            simModeActive = true
                            val w = MindfulLoopGuardEngine.recordAppSwitch(simWindow, "com.instagram.android", simNow)
                            simWindow = w
                            simClockOffsetMs += 16L * 60_000L
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SimActionChip("১৫ মি. বিশ্রাম (Decay)", Modifier.weight(1f), "sim_rest_decay") {
                            simModeActive = true
                            simWindow = MindfulLoopGuardEngine.recordScreenOff(simWindow, simNow).first
                            simClockOffsetMs += 15L * 60_000L
                        }
                        SimActionChip("রিসেট", Modifier.weight(1f), "sim_reset") {
                            simWindow = MindfulLoopGuardEngine.BehaviorWindow()
                            simClockOffsetMs = 0L
                            simSwitchCounter = 0
                        }
                    }
                }
            }

            // 7. Exact 4-Level SIC Intervention Ladder Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "৪-স্তরের Smart Impulse Control (SIC)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = InkPrimary
                    )
                    TierRow("0–24", "Level 1 • Normal Mode", "স্বাভাবিক ব্যবহার, কোনো বাধা নেই", DeepEmerald, activeEval.tier.level == 1)
                    TierRow("25–49", "Level 2 • Awareness Mode", "মৃদু সচেতনতা বার্তা — কোনো লক নেই", Color(0xFF0E7490), activeEval.tier.level == 2)
                    TierRow("50–74", "Level 3 • Mindful Pause", "১২ সে. বিরতি + Intent Detection + Focus প্রস্তাব", GoldWarm, activeEval.tier.level == 3)
                    TierRow("75–100", "Level 4 • Impulse Protection", "নির্বাচিত ডিস্ট্র্যাক্টিং অ্যাপে স্মার্ট কুল-ডাউন", AlertRed, activeEval.tier.level == 4)
                }
            }

            // 8. Engineering Corrections & Privacy Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = EmeraldLightBg,
                border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = "SIC engineering corrections and privacy",
                        tint = DeepEmerald,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "খসড়া থেকে সংশোধিত মূল বিষয়গুলো",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = DeepEmerald
                        )
                        Text(
                            text = "• ৫/১০ মি. ডাবল-কাউন্টিং ও ৮৫-ক্যাপ বাদ দিয়ে Smooth 0–100 ওয়েটেড স্কোরিং।\n• জরুরি ও কাজের অ্যাপ (কল, ম্যাপ, কুরআন/নোট, সেটিংস) কখনোই লক হবে না।\n• নোটিফিকেশন এলে ও না এলে চেক করার পার্থক্য (গোপনীয়তা বজায় রেখে শুধু টাইমস্ট্যাম্প)।\n• ট্যাপ ট্র্যাকিংয়ের বদলে Usage Event ও সেশন-ভিত্তিক নির্ভরযোগ্য পর্যবেক্ষণ।",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

        AnimatedVisibility(visible = showBreathingVeil) {
            BreathingFrictionVeil(
                title = "Break the Loop",
                subtitle = "Tap anywhere to ripple. Finish one 5-second breath, then slide to continue or step back.",
                breathSeconds = 5,
                accentColor = if (activeEval.tier.level >= 3) TacticalCyberSanctuary.TacticalAmber else TacticalCyberSanctuary.ElectricCyan,
                onCompleted = { showBreathingVeil = false },
                onDismiss = { showBreathingVeil = false }
            )
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = value, fontSize = 16.sp, fontWeight = FontWeight.Black, fontFamily = MonoFontFamily, color = accent, maxLines = 1)
            Text(
                text = label,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = InkSecondary,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SignalProgressRow(label: String, detail: String, score: Float, tint: Color) {
    val animatedProgress by animateFloatAsState(
        targetValue = (score / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 320),
        label = "signalBar"
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = InkPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${score.toInt()}%",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.ExtraBold),
                color = tint
            )
        }
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = tint,
            trackColor = SurfaceMuted
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
            color = InkSecondary
        )
    }
}

@Composable
private fun SimActionChip(label: String, modifier: Modifier = Modifier, testTag: String, onClick: () -> Unit) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f))
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = DeepEmerald,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun TierRow(range: String, title: String, desc: String, color: Color, isActive: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) color.copy(alpha = 0.12f) else SurfaceSoft,
        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, if (isActive) color else BorderLight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(color)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(text = range, color = PureWhite, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, fontFamily = MonoFontFamily)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold), color = InkPrimary)
                Text(text = desc, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
            }
            if (isActive) {
                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
            }
        }
    }
}
