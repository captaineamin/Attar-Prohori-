package com.example.ui.components

import android.media.AudioTrack
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.IntroSoundEngine
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class GoldMote(
    val angleRad: Float,
    val orbitRadius: Float,
    val speed: Float,
    val sizePx: Float,
    val alpha: Float,
    val delay: Float
)

/**
 * International-standard, flash-free cinematic launch animation for Attar Prohori.
 * Features deep emerald-obsidian geometry, rotating gold orbital rings, stardust
 * motes, metallic logo shimmer reveal, bilingual Bengali/English typography, dynamic
 * phase taglines, and an offline procedural sonic logo (with mute & skip controls).
 */
@Composable
fun WarriorLaunchIntro(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    var isMuted by remember { mutableStateOf(false) }
    var activeTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var finished by remember { mutableStateOf(false) }

    val finishCleanly = remember(onFinished) {
        {
            if (!finished) {
                finished = true
                runCatching {
                    activeTrack?.stop()
                    activeTrack?.release()
                }
                activeTrack = null
                onFinished()
            }
        }
    }

    val easeOutExpo = remember { CubicBezierEasing(0.16f, 1f, 0.3f, 1f) }
    val motes = remember {
        val rng = Random(202604)
        List(34) { idx ->
            GoldMote(
                angleRad = rng.nextFloat() * (2f * PI.toFloat()),
                orbitRadius = 0.24f + rng.nextFloat() * 0.44f,
                speed = 0.14f + rng.nextFloat() * 0.24f,
                sizePx = if (idx % 4 == 0) 5.5f else 2.6f + rng.nextFloat() * 2.2f,
                alpha = 0.32f + rng.nextFloat() * 0.56f,
                delay = rng.nextFloat() * 0.22f
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                activeTrack?.stop()
                activeTrack?.release()
            }
            activeTrack = null
        }
    }

    LaunchedEffect(Unit) {
        launch {
            IntroSoundEngine.playIntroSonicLogo(
                isMuted = { isMuted || finished },
                onTrackReady = { t -> activeTrack = t }
            )
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 4100, easing = LinearEasing)
        )
        finishCleanly()
    }

    LaunchedEffect(isMuted, activeTrack) {
        runCatching { activeTrack?.setVolume(if (isMuted) 0f else 0.72f) }
    }

    val p = progress.value
    val overallAlpha = when {
        p >= 0.89f -> ((1f - p) / 0.11f).coerceIn(0f, 1f)
        else -> 1f
    }

    // Smooth staged choreography (zero strobe or white cut flashes)
    val bgFade = (p / 0.34f).coerceIn(0f, 1f)
    val ringT = ((p - 0.06f) / 0.62f).coerceIn(0f, 1f)
    val logoT = easeOutExpo.transform(((p - 0.18f) / 0.34f).coerceIn(0f, 1f))
    val wordmarkT = easeOutExpo.transform(((p - 0.34f) / 0.28f).coerceIn(0f, 1f))
    val shimmerT = ((p - 0.44f) / 0.32f).coerceIn(0f, 1f)

    val phaseIndex = when {
        p < 0.36f -> 0
        p < 0.68f -> 1
        else -> 2
    }
    val phaseTagline = when (phaseIndex) {
        0 -> "AWAKEN YOUR PURPOSE"
        1 -> "GUARD YOUR ATTENTION"
        else -> "MASTER EVERY MOMENT"
    }
    val phaseSubtitleBn = when (phaseIndex) {
        0 -> "জাগ্রত হোক আত্মার শক্তি"
        1 -> "সুরক্ষিত থাকুক প্রতিটি মুহূর্ত"
        else -> "নিয়ন্ত্রণে আসুক আধুনিক জীবন"
    }

    val emeraldObsidian = Color(0xFF041B15)
    val royalEmerald = Color(0xFF072A23)
    val champagneGold = Color(0xFFE6B95C)
    val luminousEmerald = Color(0xFF10B981)

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overallAlpha }
            .background(
                Brush.verticalGradient(
                    colors = listOf(emeraldObsidian, royalEmerald, emeraldObsidian)
                )
            )
            .testTag("warrior_launch_intro")
    ) {
        // 1. Ambient luxury geometric banner drifting smoothly behind the emblem
        Image(
            painter = painterResource(id = R.drawable.img_attar_banner_v2),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = bgFade * 0.44f
                    val sc = 1.14f - 0.08f * p
                    scaleX = sc
                    scaleY = sc
                }
        )

        // Deep radial vignette keeps center emblem & text razor-sharp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0x1810B981),
                            Color(0xA6041B15),
                            Color(0xEB041B15)
                        )
                    )
                )
        )

        // 2. Layered sacred geometry orbital rings, compass ticks, ripples & gold stardust
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.42f
            val minDim = size.minDimension

            // Breathing emerald core aura
            val auraR = minDim * (0.20f + 0.24f * easeOutExpo.transform(bgFade))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        luminousEmerald.copy(alpha = 0.20f * bgFade),
                        champagneGold.copy(alpha = 0.09f * bgFade),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = auraR
                ),
                radius = auraR,
                center = Offset(cx, cy)
            )

            // Expanding soft ripple rings synced with chime arpeggio
            listOf(0.16f, 0.36f, 0.54f).forEachIndexed { idx, startAt ->
                val rt = ((p - startAt) / 0.42f).coerceIn(0f, 1f)
                if (rt > 0f && rt < 1f) {
                    val alpha = (1f - rt) * (0.34f - idx * 0.06f)
                    drawCircle(
                        color = if (idx % 2 == 0) champagneGold.copy(alpha = alpha) else luminousEmerald.copy(alpha = alpha),
                        radius = minDim * (0.14f + rt * 0.40f),
                        center = Offset(cx, cy),
                        style = Stroke(width = (3.0f * (1f - rt)).coerceAtLeast(1f))
                    )
                }
            }

            // Outer dashed compass arc
            val outerR = minDim * 0.35f
            val outerArcSize = Size(outerR * 2f, outerR * 2f)
            val outerTopLeft = Offset(cx - outerR, cy - outerR)
            rotate(degrees = p * 54f, pivot = Offset(cx, cy)) {
                drawArc(
                    color = champagneGold.copy(alpha = 0.32f * ringT),
                    startAngle = 0f,
                    sweepAngle = 360f * ringT,
                    useCenter = false,
                    topLeft = outerTopLeft,
                    size = outerArcSize,
                    style = Stroke(
                        width = 2.2f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 16f), 0f)
                    )
                )
            }

            // Counter-rotating inner precision ring
            val innerR = minDim * 0.255f
            val innerArcSize = Size(innerR * 2f, innerR * 2f)
            val innerTopLeft = Offset(cx - innerR, cy - innerR)
            rotate(degrees = -p * 72f, pivot = Offset(cx, cy)) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(Color.Transparent, champagneGold.copy(alpha = 0.72f * ringT), luminousEmerald.copy(alpha = 0.52f * ringT), Color.Transparent),
                        center = Offset(cx, cy)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * easeOutExpo.transform(ringT),
                    useCenter = false,
                    topLeft = innerTopLeft,
                    size = innerArcSize,
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )
            }

            // Eight-point luxury diamond ticks around outer ring
            val tickCount = 8
            for (i in 0 until tickCount) {
                val deg = i * (360f / tickCount) + p * 16f
                val rad = deg * (PI / 180.0)
                val r1 = minDim * 0.37f
                val r2 = minDim * 0.405f
                drawLine(
                    color = champagneGold.copy(alpha = 0.46f * ringT),
                    start = Offset(cx + (cos(rad) * r1).toFloat(), cy + (sin(rad) * r1).toFloat()),
                    end = Offset(cx + (cos(rad) * r2).toFloat(), cy + (sin(rad) * r2).toFloat()),
                    strokeWidth = if (i % 2 == 0) 3.4f else 2.0f,
                    cap = StrokeCap.Round
                )
            }

            // Drifting golden stardust motes
            motes.forEach { m ->
                val mt = ((p - m.delay) / (1f - m.delay)).coerceIn(0f, 1f)
                if (mt > 0.02f) {
                    val theta = m.angleRad + mt * m.speed * 5.2f
                    val rad = minDim * m.orbitRadius * (0.65f + 0.55f * easeOutExpo.transform(mt))
                    val mx = cx + cos(theta) * rad
                    val my = cy + sin(theta) * rad - mt * 28f
                    val a = m.alpha * sin(PI * mt).toFloat().coerceIn(0f, 1f)
                    drawCircle(
                        color = if (m.sizePx > 4f) luminousEmerald.copy(alpha = a * 0.8f) else champagneGold.copy(alpha = a),
                        radius = m.sizePx,
                        center = Offset(mx, my)
                    )
                }
            }
        }

        // 3. Top Controls: Sound Toggle + Skip (strict 48dp touch targets)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { isMuted = !isMuted },
                shape = CircleShape,
                color = Color(0x88041B15),
                border = BorderStroke(1.dp, champagneGold.copy(alpha = 0.42f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .semantics {
                        contentDescription = if (isMuted) "Unmute intro sound" else "Mute intro sound"
                    }
                    .testTag("intro_sound_toggle")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val iconColor = if (isMuted) Color(0xFF94A3B8) else champagneGold
                    Canvas(modifier = Modifier.size(20.dp)) {
                        val w = size.width
                        val h = size.height
                        val path = androidx.compose.ui.graphics.Path().apply {
                            moveTo(w * 0.14f, h * 0.36f)
                            lineTo(w * 0.34f, h * 0.36f)
                            lineTo(w * 0.56f, h * 0.16f)
                            lineTo(w * 0.56f, h * 0.84f)
                            lineTo(w * 0.34f, h * 0.64f)
                            lineTo(w * 0.14f, h * 0.64f)
                            close()
                        }
                        drawPath(path = path, color = iconColor)
                        if (!isMuted) {
                            drawArc(
                                color = iconColor,
                                startAngle = -48f,
                                sweepAngle = 96f,
                                useCenter = false,
                                topLeft = Offset(w * 0.54f, h * 0.28f),
                                size = Size(w * 0.26f, h * 0.44f),
                                style = Stroke(width = 2.1f, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = iconColor.copy(alpha = 0.72f),
                                startAngle = -52f,
                                sweepAngle = 104f,
                                useCenter = false,
                                topLeft = Offset(w * 0.54f, h * 0.14f),
                                size = Size(w * 0.42f, h * 0.72f),
                                style = Stroke(width = 1.9f, cap = StrokeCap.Round)
                            )
                        } else {
                            drawLine(
                                color = iconColor,
                                start = Offset(w * 0.66f, h * 0.32f),
                                end = Offset(w * 0.90f, h * 0.68f),
                                strokeWidth = 2.3f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = iconColor,
                                start = Offset(w * 0.90f, h * 0.32f),
                                end = Offset(w * 0.66f, h * 0.68f),
                                strokeWidth = 2.3f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }

            Surface(
                onClick = finishCleanly,
                shape = RoundedCornerShape(999.dp),
                color = Color(0x88041B15),
                border = BorderStroke(1.dp, champagneGold.copy(alpha = 0.42f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(48.dp)
                    .testTag("intro_skip_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = Color(0xFFF3E8C8)
                    )
                }
            }
        }

        // 4. Center Brand Emblem (new luxury logo with smooth metallic shimmer sweep)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 52.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(146.dp)
                    .graphicsLayer {
                        alpha = logoT
                        val s = 0.72f + 0.28f * logoT
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .border(
                        width = 2.dp,
                        brush = Brush.sweepGradient(
                            listOf(champagneGold, luminousEmerald, Color(0xFFFFEAB5), champagneGold)
                        ),
                        shape = CircleShape
                    )
                    .background(royalEmerald)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_attar_logo_v2),
                    contentDescription = "Attar Prohori Brand Emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Soft diagonal metallic sheen sweep (not a bright flash)
                if (shimmerT in 0.01f..0.99f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sx = -size.width * 0.6f + shimmerT * size.width * 2.2f
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0x48FFEAB5),
                                    Color.Transparent
                                ),
                                start = Offset(sx - 60f, 0f),
                                end = Offset(sx + 60f, size.height)
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Staggered Bilingual International Brand Identity
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .graphicsLayer {
                        alpha = wordmarkT
                        translationY = (1f - wordmarkT) * 28f
                    }
            ) {
                Text(
                    text = "FOCUS  •  DISCIPLINE  •  PROTECTION",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 2.2.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = luminousEmerald,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "আত্মার প্রহরী",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    ),
                    color = Color(0xFFFDF8EC),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "ATTAR PROHORI",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 5.2.sp
                    ),
                    color = champagneGold,
                    textAlign = TextAlign.Center
                )
            }
        }

        // 5. Bottom Phase Tagline & Champagne-Gold Hairline Progress
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = phaseSubtitleBn,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color(0xFFF3E8C8),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = phaseTagline,
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 2.8.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = champagneGold.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.52f)
                    .height(2.5.dp)
                    .background(Color(0x2EFFFFFF), RoundedCornerShape(999.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(p.coerceIn(0f, 1f))
                        .height(2.5.dp)
                        .background(
                            Brush.horizontalGradient(listOf(luminousEmerald, champagneGold)),
                            RoundedCornerShape(999.dp)
                        )
                )
            }
        }
    }
}
