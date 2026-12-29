package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.i18n.LocalAppStrings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class IntroParticle(
    val xFrac: Float,
    val startYFrac: Float,
    val speed: Float,
    val radius: Float,
    val isGold: Boolean,
    val alpha: Float
)

private const val SOLDIER_SUPER_APP_TAGLINE = "Protect. Focus. Learn. — Offline & Zero-Day Ready"
private const val SOLDIER_PILLARS_LINE = "CYBER SHIELD  •  OFFLINE EXAM OS  •  DEEP FOCUS"
private const val SOLDIER_PLATFORMS_LINE = "ANDROID  •  iOS  •  macOS  •  WINDOWS  •  LINUX"

/**
 * Cinematic, distraction-free launch intro for SOLDIER.
 * Auto-advances smoothly with layered radar geometry, hexagonal orbital rings,
 * floating metallic particles, beveled forged-gold shield crest, and metallic sheen sweep.
 */
@Composable
fun WarriorLaunchIntro(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val progress = remember { Animatable(0f) }
    var finished by remember { mutableStateOf(false) }

    val finishCleanly = remember(onFinished) {
        {
            if (!finished) {
                finished = true
                onFinished()
            }
        }
    }

    val easeOutExpo = remember { CubicBezierEasing(0.16f, 1f, 0.3f, 1f) }
    val easeOutBack = remember { CubicBezierEasing(0.18f, 1.18f, 0.32f, 1f) }

    val particles = remember {
        listOf(
            IntroParticle(0.12f, 0.88f, 0.30f, 3.0f, true, 0.45f),
            IntroParticle(0.22f, 0.76f, 0.24f, 2.2f, false, 0.38f),
            IntroParticle(0.31f, 0.94f, 0.36f, 2.6f, true, 0.50f),
            IntroParticle(0.42f, 0.84f, 0.28f, 1.8f, false, 0.35f),
            IntroParticle(0.58f, 0.90f, 0.34f, 2.8f, true, 0.48f),
            IntroParticle(0.68f, 0.72f, 0.26f, 2.0f, false, 0.40f),
            IntroParticle(0.79f, 0.86f, 0.32f, 3.1f, true, 0.44f),
            IntroParticle(0.88f, 0.78f, 0.22f, 2.4f, false, 0.36f),
            IntroParticle(0.17f, 0.60f, 0.18f, 1.9f, false, 0.32f),
            IntroParticle(0.84f, 0.54f, 0.20f, 2.1f, true, 0.35f),
            IntroParticle(0.48f, 0.96f, 0.40f, 2.5f, false, 0.42f),
            IntroParticle(0.63f, 0.64f, 0.21f, 1.7f, true, 0.30f)
        )
    }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 3200, easing = LinearEasing)
        )
        finishCleanly()
    }

    val p = progress.value
    val overallAlpha = if (p >= 0.88f) ((1f - p) / 0.12f).coerceIn(0f, 1f) else 1f
    val atmosphereT = easeOutExpo.transform((p / 0.28f).coerceIn(0f, 1f))
    val orbitalT = easeOutExpo.transform(((p - 0.04f) / 0.46f).coerceIn(0f, 1f))
    val shieldScaleT = easeOutBack.transform(((p - 0.08f) / 0.34f).coerceIn(0f, 1f))
    val shieldAlphaT = ((p - 0.06f) / 0.22f).coerceIn(0f, 1f)
    val chevronT = easeOutExpo.transform(((p - 0.22f) / 0.28f).coerceIn(0f, 1f))
    val pillarsT = easeOutExpo.transform(((p - 0.28f) / 0.26f).coerceIn(0f, 1f))
    val titleT = easeOutExpo.transform(((p - 0.34f) / 0.28f).coerceIn(0f, 1f))
    val taglineT = easeOutExpo.transform(((p - 0.44f) / 0.26f).coerceIn(0f, 1f))
    val shimmerT = ((p - 0.46f) / 0.34f).coerceIn(0f, 1f)

    val phaseIndex = when {
        p < 0.34f -> 0
        p < 0.68f -> 1
        else -> 2
    }
    val phaseStatus = when (phaseIndex) {
        0 -> "ARMING ZERO-DAY SHIELD"
        1 -> "PREPARING OFFLINE EXAM OS"
        else -> "PROTECT. FOCUS. LEARN."
    }

    val obsidian = Color(0xFF030A0D)
    val deepSlate = Color(0xFF061B19)
    val abyssTeal = Color(0xFF092A24)
    val forgedGold = Color(0xFFE7BC62)
    val warmGold = Color(0xFFFFEAB5)
    val brightEmerald = Color(0xFF10B981)
    val cyanAccent = Color(0xFF2DD4BF)
    val ivory = Color(0xFFF8F5EB)

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overallAlpha }
            .background(
                Brush.verticalGradient(
                    colors = listOf(obsidian, deepSlate, abyssTeal, obsidian)
                )
            )
            .testTag("warrior_launch_intro")
    ) {
        // 1. Atmospheric background, particles, orbital hex & radar geometry
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.41f
            val minDim = size.minDimension

            // Subtle architectural blueprint grid
            val gridColor = cyanAccent.copy(alpha = 0.045f * atmosphereT)
            val step = minDim * 0.14f
            var gx = cx % step
            while (gx < size.width) {
                drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                gx += step
            }
            var gy = cy % step
            while (gy < size.height) {
                drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                gy += step
            }

            // Dual atmospheric radial halos
            val primaryHaloR = minDim * (0.30f + 0.28f * orbitalT)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        brightEmerald.copy(alpha = 0.26f * atmosphereT),
                        cyanAccent.copy(alpha = 0.10f * atmosphereT),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = primaryHaloR
                ),
                radius = primaryHaloR,
                center = Offset(cx, cy)
            )
            val goldHaloR = minDim * (0.18f + 0.12f * (sin(p * PI.toFloat() * 2f) * 0.5f + 0.5f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        forgedGold.copy(alpha = 0.14f * shieldAlphaT),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = goldHaloR
                ),
                radius = goldHaloR,
                center = Offset(cx, cy)
            )

            // Floating ambient particles drifting upward
            particles.forEach { pt ->
                val yOffset = (pt.startYFrac - p * pt.speed).let { if (it < 0.04f) it + 0.92f else it }
                val fadeEnvelope = (sin(yOffset * PI).toFloat()).coerceIn(0f, 1f)
                drawCircle(
                    color = (if (pt.isGold) warmGold else cyanAccent)
                        .copy(alpha = pt.alpha * fadeEnvelope * atmosphereT),
                    radius = pt.radius * (0.7f + 0.3f * atmosphereT),
                    center = Offset(size.width * pt.xFrac, size.height * yOffset)
                )
            }

            // Three expanding radar wave pulses
            listOf(0.08f, 0.32f, 0.56f).forEachIndexed { idx, startAt ->
                val rt = ((p - startAt) / 0.42f).coerceIn(0f, 1f)
                if (rt > 0f && rt < 1f) {
                    val waveColor = when (idx) {
                        0 -> forgedGold
                        1 -> brightEmerald
                        else -> cyanAccent
                    }
                    drawCircle(
                        color = waveColor.copy(alpha = (1f - rt) * 0.30f),
                        radius = minDim * (0.16f + rt * 0.44f),
                        center = Offset(cx, cy),
                        style = Stroke(width = (3.0f * (1f - rt)).coerceAtLeast(0.8f))
                    )
                }
            }

            // Slowly rotating outer hexagon armor frame
            val hexR = minDim * 0.34f
            rotate(degrees = p * 28f, pivot = Offset(cx, cy)) {
                val hexPath = Path().apply {
                    for (i in 0 until 6) {
                        val angle = (i * 60.0 - 30.0) * (PI / 180.0)
                        val hx = cx + (cos(angle) * hexR).toFloat()
                        val hy = cy + (sin(angle) * hexR).toFloat()
                        if (i == 0) moveTo(hx, hy) else lineTo(hx, hy)
                    }
                    close()
                }
                drawPath(
                    path = hexPath,
                    color = forgedGold.copy(alpha = 0.16f * orbitalT),
                    style = Stroke(
                        width = 1.6f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 10f), 0f)
                    )
                )
            }

            // Outer dashed orbital compass ring
            val outerR = minDim * 0.395f
            rotate(degrees = -p * 36f, pivot = Offset(cx, cy)) {
                drawArc(
                    color = forgedGold.copy(alpha = 0.36f * orbitalT),
                    startAngle = -90f,
                    sweepAngle = 360f * orbitalT,
                    useCenter = false,
                    topLeft = Offset(cx - outerR, cy - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(
                        width = 2.0f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 16f), 0f)
                    )
                )
            }

            // Inner glowing sweep arc (emerald -> cyan -> forged gold)
            val innerR = minDim * 0.27f
            rotate(degrees = p * 92f, pivot = Offset(cx, cy)) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color.Transparent,
                            brightEmerald.copy(alpha = 0.85f * orbitalT),
                            cyanAccent.copy(alpha = 0.65f * orbitalT),
                            warmGold.copy(alpha = 0.90f * orbitalT),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * orbitalT,
                    useCenter = false,
                    topLeft = Offset(cx - innerR, cy - innerR),
                    size = Size(innerR * 2f, innerR * 2f),
                    style = Stroke(width = 3.6f, cap = StrokeCap.Round)
                )
            }

            // 24 precision compass degree ticks
            for (i in 0 until 24) {
                val rad = i * 15.0 * (PI / 180.0)
                val isCardinal = i % 6 == 0
                val isMajor = i % 2 == 0
                val r1 = minDim * 0.42f
                val r2 = minDim * when {
                    isCardinal -> 0.468f
                    isMajor -> 0.448f
                    else -> 0.435f
                }
                drawLine(
                    color = when {
                        isCardinal -> forgedGold.copy(alpha = 0.72f * orbitalT)
                        isMajor -> brightEmerald.copy(alpha = 0.44f * orbitalT)
                        else -> cyanAccent.copy(alpha = 0.22f * orbitalT)
                    },
                    start = Offset(cx + (cos(rad) * r1).toFloat(), cy + (sin(rad) * r1).toFloat()),
                    end = Offset(cx + (cos(rad) * r2).toFloat(), cy + (sin(rad) * r2).toFloat()),
                    strokeWidth = when {
                        isCardinal -> 3.6f
                        isMajor -> 2.0f
                        else -> 1.2f
                    },
                    cap = StrokeCap.Round
                )
            }

            // Subtle cross-axis horizon beams
            val beamAlpha = 0.14f * orbitalT
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, brightEmerald.copy(alpha = beamAlpha), Color.Transparent)
                ),
                start = Offset(0f, cy),
                end = Offset(size.width, cy),
                strokeWidth = 1.4f
            )
        }

        // 2. Subtle top brand status line (no mic button, no skip button)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 20.dp)
                .graphicsLayer { alpha = atmosphereT },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(brightEmerald)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "HIKMATIX SECURITY SUITE",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 2.6.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = ivory.copy(alpha = 0.65f)
            )
        }

        // 3. Center Armored SOLDIER Emblem & Wordmark
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 36.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(148.dp)
                    .graphicsLayer {
                        alpha = shieldAlphaT
                        val s = (0.64f + 0.36f * shieldScaleT).coerceAtLeast(0.1f)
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

                    // Outer ambient shield halo
                    val shieldGlow = Path().apply {
                        moveTo(w * 0.50f, h * 0.02f)
                        lineTo(w * 0.92f, h * 0.19f)
                        lineTo(w * 0.86f, h * 0.62f)
                        lineTo(w * 0.50f, h * 0.98f)
                        lineTo(w * 0.14f, h * 0.62f)
                        lineTo(w * 0.08f, h * 0.19f)
                        close()
                    }
                    drawPath(
                        path = shieldGlow,
                        color = brightEmerald.copy(alpha = 0.12f * shieldAlphaT),
                        style = Stroke(width = 10f, join = StrokeJoin.Round)
                    )

                    // Outer armored shield body
                    val shieldPath = Path().apply {
                        moveTo(w * 0.50f, h * 0.06f)
                        lineTo(w * 0.87f, h * 0.21f)
                        lineTo(w * 0.82f, h * 0.60f)
                        lineTo(w * 0.50f, h * 0.94f)
                        lineTo(w * 0.18f, h * 0.60f)
                        lineTo(w * 0.13f, h * 0.21f)
                        close()
                    }
                    drawPath(
                        path = shieldPath,
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFF12463B), Color(0xFF07211C), Color(0xFF03100E))
                        )
                    )
                    // Metallic diagonal bevel rim
                    drawPath(
                        path = shieldPath,
                        brush = Brush.linearGradient(
                            listOf(warmGold, brightEmerald, forgedGold, cyanAccent, warmGold)
                        ),
                        style = Stroke(width = 4.6f, join = StrokeJoin.Round)
                    )

                    // Inner faceted shield border
                    val innerShield = Path().apply {
                        moveTo(w * 0.50f, h * 0.16f)
                        lineTo(w * 0.76f, h * 0.27f)
                        lineTo(w * 0.72f, h * 0.57f)
                        lineTo(w * 0.50f, h * 0.82f)
                        lineTo(w * 0.28f, h * 0.57f)
                        lineTo(w * 0.24f, h * 0.27f)
                        close()
                    }
                    drawPath(
                        path = innerShield,
                        color = forgedGold.copy(alpha = 0.34f),
                        style = Stroke(width = 1.9f, join = StrokeJoin.Round)
                    )

                    // Subtle vertical center ridge lighting
                    drawLine(
                        brush = Brush.verticalGradient(
                            listOf(Color.Transparent, warmGold.copy(alpha = 0.18f), Color.Transparent)
                        ),
                        start = Offset(w * 0.50f, h * 0.16f),
                        end = Offset(w * 0.50f, h * 0.82f),
                        strokeWidth = 2.0f
                    )

                    // Twin animated tactical chevron rank bars
                    if (chevronT > 0.02f) {
                        val lift = (1f - chevronT) * h * 0.06f
                        val upperChevron = Path().apply {
                            moveTo(w * 0.30f, h * 0.48f + lift)
                            lineTo(w * 0.50f, h * 0.30f + lift)
                            lineTo(w * 0.70f, h * 0.48f + lift)
                        }
                        val lowerChevron = Path().apply {
                            moveTo(w * 0.34f, h * 0.61f + lift * 1.25f)
                            lineTo(w * 0.50f, h * 0.45f + lift * 1.25f)
                            lineTo(w * 0.66f, h * 0.61f + lift * 1.25f)
                        }
                        drawPath(
                            path = upperChevron,
                            brush = Brush.horizontalGradient(listOf(forgedGold, warmGold, forgedGold)),
                            alpha = chevronT,
                            style = Stroke(width = 8.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        drawPath(
                            path = lowerChevron,
                            brush = Brush.horizontalGradient(listOf(brightEmerald, cyanAccent, brightEmerald)),
                            alpha = chevronT,
                            style = Stroke(width = 6.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )

                        // Center star diamond
                        val diamond = Path().apply {
                            moveTo(w * 0.50f, h * 0.63f)
                            lineTo(w * 0.555f, h * 0.695f)
                            lineTo(w * 0.50f, h * 0.76f)
                            lineTo(w * 0.445f, h * 0.695f)
                            close()
                        }
                        drawPath(diamond, warmGold.copy(alpha = chevronT))
                    }

                    // Diagonal metallic sheen sweep across the emblem
                    if (shimmerT in 0.01f..0.99f) {
                        val sx = -w * 0.55f + shimmerT * w * 2.1f
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    warmGold.copy(alpha = 0.28f),
                                    Color.White.copy(alpha = 0.22f),
                                    Color.Transparent
                                ),
                                start = Offset(sx - 42f, 0f),
                                end = Offset(sx + 42f, h)
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = SOLDIER_PILLARS_LINE,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    letterSpacing = 1.9.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = cyanAccent.copy(alpha = 0.92f),
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = pillarsT
                    translationY = (1f - pillarsT) * 16f
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = strings.appName,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 42.sp,
                    lineHeight = 46.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 10.sp
                ),
                color = ivory,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = titleT
                    translationY = (1f - titleT) * 24f
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = SOLDIER_SUPER_APP_TAGLINE,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.35.sp
                ),
                color = forgedGold.copy(alpha = 0.95f),
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = taglineT
                    translationY = (1f - taglineT) * 14f
                }
            )
        }

        // 4. Bottom animated phase indicator, sleek progress bar & platform strip
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedContent(
                targetState = phaseStatus,
                transitionSpec = {
                    fadeIn(tween(260)) togetherWith fadeOut(tween(200))
                },
                label = "intro_phase_label"
            ) { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        letterSpacing = 2.0.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp
                    ),
                    color = ivory.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.58f)
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(p.coerceIn(0f, 1f))
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(brightEmerald, cyanAccent, forgedGold)
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = SOLDIER_PLATFORMS_LINE,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = ivory.copy(alpha = 0.45f),
                textAlign = TextAlign.Center
            )
        }
    }
}
