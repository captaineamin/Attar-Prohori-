package com.example.ui.components

import android.media.AudioTrack
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.IntroSoundEngine
import com.example.i18n.LocalAppStrings
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Redesigned flash-free tactical-guardian launch intro for SOLDIER.
 * Features a precision Canvas shield-chevron emblem, rotating compass radar arcs,
 * forged-gold hairline progress, localized 15-language taglines, and offline sonic chime.
 */
@Composable
fun WarriorLaunchIntro(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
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
            animationSpec = tween(durationMillis = 3600, easing = LinearEasing)
        )
        finishCleanly()
    }

    LaunchedEffect(isMuted, activeTrack) {
        runCatching { activeTrack?.setVolume(if (isMuted) 0f else 0.7f) }
    }

    val p = progress.value
    val overallAlpha = if (p >= 0.88f) ((1f - p) / 0.12f).coerceIn(0f, 1f) else 1f
    val gridFade = (p / 0.30f).coerceIn(0f, 1f)
    val arcT = easeOutExpo.transform(((p - 0.05f) / 0.50f).coerceIn(0f, 1f))
    val shieldT = easeOutExpo.transform(((p - 0.12f) / 0.34f).coerceIn(0f, 1f))
    val titleT = easeOutExpo.transform(((p - 0.28f) / 0.28f).coerceIn(0f, 1f))
    val shimmerT = ((p - 0.42f) / 0.30f).coerceIn(0f, 1f)

    val phaseTagline = when {
        p < 0.34f -> strings.introPhase1
        p < 0.68f -> strings.introPhase2
        else -> strings.introPhase3
    }

    val obsidian = Color(0xFF040D10)
    val deepSlateEmerald = Color(0xFF08211C)
    val forgedGold = Color(0xFFE7BC62)
    val brightEmerald = Color(0xFF10B981)
    val ivory = Color(0xFFF8F5EB)

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overallAlpha }
            .background(
                Brush.verticalGradient(
                    colors = listOf(obsidian, deepSlateEmerald, obsidian)
                )
            )
            .testTag("warrior_launch_intro")
    ) {
        // 1. Tactical horizon lines, compass reticle, shield pulse & sweeping arc
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.42f
            val minDim = size.minDimension

            // Subtle architectural cross-grid
            val gridColor = brightEmerald.copy(alpha = 0.06f * gridFade)
            val step = minDim * 0.16f
            var x = cx % step
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = cy % step
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }

            // Core emerald-gold atmospheric halo
            val auraR = minDim * (0.24f + 0.22f * arcT)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        brightEmerald.copy(alpha = 0.22f * gridFade),
                        forgedGold.copy(alpha = 0.08f * gridFade),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = auraR
                ),
                radius = auraR,
                center = Offset(cx, cy)
            )

            // Precision expanding pulse rings
            listOf(0.14f, 0.36f, 0.58f).forEachIndexed { idx, startAt ->
                val rt = ((p - startAt) / 0.40f).coerceIn(0f, 1f)
                if (rt > 0f && rt < 1f) {
                    drawCircle(
                        color = (if (idx == 1) brightEmerald else forgedGold)
                            .copy(alpha = (1f - rt) * 0.28f),
                        radius = minDim * (0.15f + rt * 0.38f),
                        center = Offset(cx, cy),
                        style = Stroke(width = (2.6f * (1f - rt)).coerceAtLeast(1f))
                    )
                }
            }

            // Outer dashed compass ring
            val outerR = minDim * 0.36f
            rotate(degrees = p * 44f, pivot = Offset(cx, cy)) {
                drawArc(
                    color = forgedGold.copy(alpha = 0.34f * arcT),
                    startAngle = 0f,
                    sweepAngle = 360f * arcT,
                    useCenter = false,
                    topLeft = Offset(cx - outerR, cy - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(
                        width = 2.0f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 14f), 0f)
                    )
                )
            }

            // Inner counter-rotating radar sweep arc
            val innerR = minDim * 0.265f
            rotate(degrees = -p * 78f, pivot = Offset(cx, cy)) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color.Transparent,
                            brightEmerald.copy(alpha = 0.78f * arcT),
                            forgedGold.copy(alpha = 0.82f * arcT),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * arcT,
                    useCenter = false,
                    topLeft = Offset(cx - innerR, cy - innerR),
                    size = Size(innerR * 2f, innerR * 2f),
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )
            }

            // 12 precision degree ticks
            for (i in 0 until 12) {
                val deg = i * 30.0
                val rad = deg * (PI / 180.0)
                val isCardinal = i % 3 == 0
                val r1 = minDim * (if (isCardinal) 0.38f else 0.385f)
                val r2 = minDim * (if (isCardinal) 0.425f else 0.405f)
                drawLine(
                    color = (if (isCardinal) forgedGold else brightEmerald).copy(alpha = 0.56f * arcT),
                    start = Offset(cx + (cos(rad) * r1).toFloat(), cy + (sin(rad) * r1).toFloat()),
                    end = Offset(cx + (cos(rad) * r2).toFloat(), cy + (sin(rad) * r2).toFloat()),
                    strokeWidth = if (isCardinal) 3.4f else 1.8f,
                    cap = StrokeCap.Round
                )
            }
        }

        // 2. Top controls: Sound toggle & Skip (strict 48dp touch targets)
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
                color = Color(0x99040D10),
                border = BorderStroke(1.dp, forgedGold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .semantics {
                        contentDescription = if (isMuted) "Unmute intro sound" else "Mute intro sound"
                    }
                    .testTag("intro_sound_toggle")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val iconColor = if (isMuted) Color(0xFF94A3B8) else forgedGold
                    Canvas(modifier = Modifier.size(20.dp)) {
                        val w = size.width
                        val h = size.height
                        val speaker = Path().apply {
                            moveTo(w * 0.14f, h * 0.36f)
                            lineTo(w * 0.34f, h * 0.36f)
                            lineTo(w * 0.56f, h * 0.16f)
                            lineTo(w * 0.56f, h * 0.84f)
                            lineTo(w * 0.34f, h * 0.64f)
                            lineTo(w * 0.14f, h * 0.64f)
                            close()
                        }
                        drawPath(speaker, iconColor)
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
                color = Color(0x99040D10),
                border = BorderStroke(1.dp, forgedGold.copy(alpha = 0.45f)),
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
                        text = strings.skip,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = ivory,
                        maxLines = 1
                    )
                }
            }
        }

        // 3. Center Geometric SOLDIER Shield-Chevron Crest & Wordmark
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 44.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(136.dp)
                    .graphicsLayer {
                        alpha = shieldT
                        val s = 0.72f + 0.28f * shieldT
                        scaleX = s
                        scaleY = s
                    }
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { contentDescription = "SOLDIER Shield Emblem" }
                ) {
                    val w = size.width
                    val h = size.height

                    // Outer armored shield silhouette
                    val shieldPath = Path().apply {
                        moveTo(w * 0.50f, h * 0.06f)
                        lineTo(w * 0.88f, h * 0.21f)
                        lineTo(w * 0.83f, h * 0.60f)
                        lineTo(w * 0.50f, h * 0.94f)
                        lineTo(w * 0.17f, h * 0.60f)
                        lineTo(w * 0.12f, h * 0.21f)
                        close()
                    }
                    drawPath(
                        path = shieldPath,
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFF0E3930), Color(0xFF051814))
                        )
                    )
                    drawPath(
                        path = shieldPath,
                        brush = Brush.linearGradient(
                            listOf(forgedGold, brightEmerald, forgedGold)
                        ),
                        style = Stroke(width = 4.5f, join = StrokeJoin.Round)
                    )

                    // Inner recessed shield frame
                    val innerShield = Path().apply {
                        moveTo(w * 0.50f, h * 0.16f)
                        lineTo(w * 0.77f, h * 0.27f)
                        lineTo(w * 0.73f, h * 0.57f)
                        lineTo(w * 0.50f, h * 0.82f)
                        lineTo(w * 0.27f, h * 0.57f)
                        lineTo(w * 0.23f, h * 0.27f)
                        close()
                    }
                    drawPath(
                        path = innerShield,
                        color = forgedGold.copy(alpha = 0.28f),
                        style = Stroke(width = 2.0f, join = StrokeJoin.Round)
                    )

                    // Twin forged-gold tactical chevron rank bars inside crest
                    val upperChevron = Path().apply {
                        moveTo(w * 0.31f, h * 0.48f)
                        lineTo(w * 0.50f, h * 0.31f)
                        lineTo(w * 0.69f, h * 0.48f)
                    }
                    val lowerChevron = Path().apply {
                        moveTo(w * 0.34f, h * 0.61f)
                        lineTo(w * 0.50f, h * 0.46f)
                        lineTo(w * 0.66f, h * 0.61f)
                    }
                    drawPath(
                        path = upperChevron,
                        brush = Brush.horizontalGradient(listOf(forgedGold, Color(0xFFFFEAB5), forgedGold)),
                        style = Stroke(width = 7.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = lowerChevron,
                        color = brightEmerald,
                        style = Stroke(width = 6.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    // Subtle center star diamond
                    val diamond = Path().apply {
                        moveTo(w * 0.50f, h * 0.63f)
                        lineTo(w * 0.55f, h * 0.69f)
                        lineTo(w * 0.50f, h * 0.75f)
                        lineTo(w * 0.45f, h * 0.69f)
                        close()
                    }
                    drawPath(diamond, forgedGold)

                    // Smooth metallic sheen sweep
                    if (shimmerT in 0.01f..0.99f) {
                        val sx = -w * 0.5f + shimmerT * w * 2.0f
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(Color.Transparent, Color(0x38FFEAB5), Color.Transparent),
                                start = Offset(sx - 44f, 0f),
                                end = Offset(sx + 44f, h)
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = titleT
                    translationY = (1f - titleT) * 26f
                }
            ) {
                Text(
                    text = "${strings.introPillarDiscipline}  •  ${strings.introPillarWellbeing}  •  ${strings.introPillarSafety}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.8.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = brightEmerald,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 38.sp,
                        lineHeight = 42.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 8.sp
                    ),
                    color = ivory,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.tagline,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.4.sp
                    ),
                    color = forgedGold.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center
                )
            }
        }

        // 4. Bottom localized phase tagline & forged-gold hairline progress bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = phaseTagline,
                style = MaterialTheme.typography.titleSmall.copy(
                    letterSpacing = 1.4.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = ivory.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.56f)
                    .height(3.dp)
                    .background(Color(0x28FFFFFF), RoundedCornerShape(999.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(p.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(
                            Brush.horizontalGradient(listOf(brightEmerald, forgedGold)),
                            RoundedCornerShape(999.dp)
                        )
                )
            }
        }
    }
}
