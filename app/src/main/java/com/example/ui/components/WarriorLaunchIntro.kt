package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TacticalCyberSanctuary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class IntroParticle(
    val xFrac: Float,
    val startYFrac: Float,
    val speed: Float,
    val radius: Float,
    val colorKind: Int,
    val alpha: Float
)

private const val SOLDIER_SUPER_APP_TAGLINE = "Unstoppable Soul"
private const val SOLDIER_PILLARS_LINE = "CYBER SHIELD  •  APIC & SIC  •  EXAM OS"
private const val SOLDIER_PLATFORMS_LINE = "ANDROID  •  iOS  •  macOS  •  WINDOWS  •  LINUX"

/**
 * Zero-flash Tactical Cyber-Sanctuary launch intro for SOLDIER.
 * Built directly over AGSL LiquidAuroraShaderLayer (#0A0E17) so Frame 0 matches the
 * OS splash window seamlessly, and exits at full opacity via the host AnimatedVisibility
 * fade + scale dissolve right into the live Login or Command Core screen.
 */
@Composable
fun WarriorLaunchIntro(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current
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
    val easeOutBack = remember { CubicBezierEasing(0.20f, 1.22f, 0.34f, 1f) }

    val particles = remember {
        listOf(
            IntroParticle(0.11f, 0.88f, 0.34f, 3.2f, 0, 0.55f),
            IntroParticle(0.21f, 0.74f, 0.28f, 2.2f, 1, 0.44f),
            IntroParticle(0.30f, 0.94f, 0.38f, 2.8f, 2, 0.52f),
            IntroParticle(0.41f, 0.82f, 0.30f, 2.0f, 0, 0.38f),
            IntroParticle(0.57f, 0.90f, 0.36f, 3.0f, 2, 0.50f),
            IntroParticle(0.67f, 0.70f, 0.26f, 2.2f, 1, 0.46f),
            IntroParticle(0.78f, 0.86f, 0.34f, 3.3f, 0, 0.48f),
            IntroParticle(0.89f, 0.76f, 0.24f, 2.5f, 1, 0.40f),
            IntroParticle(0.16f, 0.58f, 0.20f, 2.0f, 1, 0.36f),
            IntroParticle(0.85f, 0.52f, 0.22f, 2.3f, 2, 0.38f),
            IntroParticle(0.47f, 0.96f, 0.42f, 2.7f, 0, 0.46f),
            IntroParticle(0.62f, 0.62f, 0.23f, 1.9f, 2, 0.34f),
            IntroParticle(0.35f, 0.48f, 0.25f, 2.1f, 1, 0.32f),
            IntroParticle(0.73f, 0.42f, 0.19f, 1.8f, 0, 0.35f)
        )
    }

    LaunchedEffect(Unit) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2350, easing = LinearEasing)
        )
        finishCleanly()
    }

    val p = progress.value
    val atmosphereT = easeOutExpo.transform((p / 0.26f).coerceIn(0f, 1f))
    val orbitalT = easeOutExpo.transform(((p - 0.02f) / 0.48f).coerceIn(0f, 1f))
    val shieldScaleT = easeOutBack.transform(((p - 0.06f) / 0.34f).coerceIn(0f, 1f))
    val shieldAlphaT = ((p - 0.04f) / 0.20f).coerceIn(0f, 1f)
    val chevronT = easeOutExpo.transform(((p - 0.20f) / 0.28f).coerceIn(0f, 1f))
    val pillarsT = easeOutExpo.transform(((p - 0.26f) / 0.24f).coerceIn(0f, 1f))
    val titleT = easeOutExpo.transform(((p - 0.32f) / 0.26f).coerceIn(0f, 1f))
    val taglineT = easeOutExpo.transform(((p - 0.42f) / 0.24f).coerceIn(0f, 1f))
    val shimmerT = ((p - 0.44f) / 0.38f).coerceIn(0f, 1f)

    val phaseIndex = when {
        p < 0.34f -> 0
        p < 0.68f -> 1
        else -> 2
    }
    val phaseStatus = when (phaseIndex) {
        0 -> "INITIALIZING CYBER SHIELD"
        1 -> "ARMING APIC, SIC & EXAM OS"
        else -> "UNSTOPPABLE SOUL"
    }

    val obsidian = TacticalCyberSanctuary.ObsidianBg
    val cyan = TacticalCyberSanctuary.ElectricCyan
    val emerald = TacticalCyberSanctuary.SanctuaryEmerald
    val sapphire = TacticalCyberSanctuary.SapphireCalm
    val gold = TacticalCyberSanctuary.SoftGold
    val ivory = Color(0xFFF1F5F9)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(obsidian)
            .testTag("warrior_launch_intro")
    ) {
        // Native AGSL Liquid Aurora Layer (#0A0E17 base matches OS window & Login screen identically)
        LiquidAuroraShaderLayer(
            primaryGlow = cyan,
            secondaryGlow = sapphire,
            tertiaryGlow = emerald,
            modifier = Modifier.fillMaxSize()
        )

        // 1. Tactical orbital rings, radar sweep cone, energy waves & particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.41f
            val minDim = size.minDimension

            // Ultra-fine tactical grid matrix
            val gridColor = cyan.copy(alpha = 0.042f * atmosphereT)
            val step = minDim * 0.13f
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

            // Dual radial energy halos
            val primaryHaloR = minDim * (0.30f + 0.30f * orbitalT)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        cyan.copy(alpha = 0.24f * atmosphereT),
                        sapphire.copy(alpha = 0.12f * atmosphereT),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = primaryHaloR
                ),
                radius = primaryHaloR,
                center = Offset(cx, cy)
            )
            val corePulseR = minDim * (0.18f + 0.10f * (sin(p * PI.toFloat() * 3f) * 0.5f + 0.5f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        gold.copy(alpha = 0.14f * shieldAlphaT),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = corePulseR
                ),
                radius = corePulseR,
                center = Offset(cx, cy)
            )

            // Floating cyber particles
            particles.forEach { pt ->
                val yOffset = (pt.startYFrac - p * pt.speed).let { if (it < 0.04f) it + 0.92f else it }
                val fadeEnvelope = (sin(yOffset * PI).toFloat()).coerceIn(0f, 1f)
                val pColor = when (pt.colorKind) {
                    0 -> cyan
                    1 -> sapphire
                    else -> gold
                }
                drawCircle(
                    color = pColor.copy(alpha = pt.alpha * fadeEnvelope * atmosphereT),
                    radius = pt.radius * (0.72f + 0.32f * atmosphereT),
                    center = Offset(size.width * pt.xFrac, size.height * yOffset)
                )
            }

            // 3 expanding sonar shockwave rings
            listOf(0.05f, 0.28f, 0.52f).forEachIndexed { idx, startAt ->
                val rt = ((p - startAt) / 0.44f).coerceIn(0f, 1f)
                if (rt > 0f && rt < 1f) {
                    val waveColor = when (idx) {
                        0 -> cyan
                        1 -> sapphire
                        else -> gold
                    }
                    drawCircle(
                        color = waveColor.copy(alpha = (1f - rt) * 0.34f),
                        radius = minDim * (0.14f + rt * 0.46f),
                        center = Offset(cx, cy),
                        style = Stroke(width = (3.4f * (1f - rt)).coerceAtLeast(0.9f))
                    )
                }
            }

            // Rotating hexagonal defense frame
            val hexR = minDim * 0.34f
            rotate(degrees = p * 34f, pivot = Offset(cx, cy)) {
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
                    color = cyan.copy(alpha = 0.22f * orbitalT),
                    style = Stroke(
                        width = 1.8f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 10f), 0f)
                    )
                )
            }

            // Outer dashed orbital compass
            val outerR = minDim * 0.405f
            rotate(degrees = -p * 42f, pivot = Offset(cx, cy)) {
                drawArc(
                    color = gold.copy(alpha = 0.38f * orbitalT),
                    startAngle = -90f,
                    sweepAngle = 360f * orbitalT,
                    useCenter = false,
                    topLeft = Offset(cx - outerR, cy - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(
                        width = 2.0f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 14f), 0f)
                    )
                )
            }

            // Sweeping radar cone & inner energy ring
            val innerR = minDim * 0.275f
            rotate(degrees = p * 145f, pivot = Offset(cx, cy)) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color.Transparent,
                            Color.Transparent,
                            sapphire.copy(alpha = 0.14f * orbitalT),
                            cyan.copy(alpha = 0.30f * orbitalT),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy)
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = true,
                    topLeft = Offset(cx - innerR, cy - innerR),
                    size = Size(innerR * 2f, innerR * 2f)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color.Transparent,
                            emerald.copy(alpha = 0.9f * orbitalT),
                            cyan.copy(alpha = 0.95f * orbitalT),
                            gold.copy(alpha = 0.92f * orbitalT),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * orbitalT,
                    useCenter = false,
                    topLeft = Offset(cx - innerR, cy - innerR),
                    size = Size(innerR * 2f, innerR * 2f),
                    style = Stroke(width = 4.0f, cap = StrokeCap.Round)
                )
            }

            // 24 tactical degree ticks
            for (i in 0 until 24) {
                val rad = i * 15.0 * (PI / 180.0)
                val isCardinal = i % 6 == 0
                val isMajor = i % 2 == 0
                val r1 = minDim * 0.425f
                val r2 = minDim * when {
                    isCardinal -> 0.474f
                    isMajor -> 0.452f
                    else -> 0.439f
                }
                drawLine(
                    color = when {
                        isCardinal -> gold.copy(alpha = 0.78f * orbitalT)
                        isMajor -> cyan.copy(alpha = 0.48f * orbitalT)
                        else -> sapphire.copy(alpha = 0.25f * orbitalT)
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

            // Subtle horizon energy beam
            val beamAlpha = 0.16f * orbitalT
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, cyan.copy(alpha = beamAlpha), Color.Transparent)
                ),
                start = Offset(0f, cy),
                end = Offset(size.width, cy),
                strokeWidth = 1.5f
            )
        }

        // 2. Top status capsule
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 18.dp)
                .graphicsLayer { alpha = atmosphereT },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(TacticalCyberSanctuary.SlateGlass.copy(alpha = 0.68f))
                    .border(1.dp, cyan.copy(alpha = 0.30f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(cyan)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "SOLDIER ECOSYSTEM v4.1",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        letterSpacing = 2.0.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = ivory.copy(alpha = 0.85f)
                )
            }
        }

        // 3. Center Forged Armored Crest & Wordmark
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 36.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(152.dp)
                    .graphicsLayer {
                        alpha = shieldAlphaT
                        val s = (0.58f + 0.42f * shieldScaleT).coerceAtLeast(0.1f)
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

                    // Outer luminous aura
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
                        color = cyan.copy(alpha = 0.18f * shieldAlphaT),
                        style = Stroke(width = 11f, join = StrokeJoin.Round)
                    )

                    // Deep obsidian-sapphire metallic shield body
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
                            listOf(Color(0xFF152A44), Color(0xFF0B1626), Color(0xFF070C14))
                        )
                    )
                    drawPath(
                        path = shieldPath,
                        brush = Brush.linearGradient(
                            listOf(cyan, sapphire, gold, emerald, cyan)
                        ),
                        style = Stroke(width = 4.8f, join = StrokeJoin.Round)
                    )

                    // Inner faceted border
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
                        color = cyan.copy(alpha = 0.30f),
                        style = Stroke(width = 1.9f, join = StrokeJoin.Round)
                    )

                    // Center ridge highlight
                    drawLine(
                        brush = Brush.verticalGradient(
                            listOf(Color.Transparent, cyan.copy(alpha = 0.24f), Color.Transparent)
                        ),
                        start = Offset(w * 0.50f, h * 0.16f),
                        end = Offset(w * 0.50f, h * 0.82f),
                        strokeWidth = 2.2f
                    )

                    // Twin animated tactical chevron rank bars
                    if (chevronT > 0.02f) {
                        val lift = (1f - chevronT) * h * 0.065f
                        val upperChevron = Path().apply {
                            moveTo(w * 0.30f, h * 0.48f + lift)
                            lineTo(w * 0.50f, h * 0.29f + lift)
                            lineTo(w * 0.70f, h * 0.48f + lift)
                        }
                        val lowerChevron = Path().apply {
                            moveTo(w * 0.34f, h * 0.61f + lift * 1.25f)
                            lineTo(w * 0.50f, h * 0.45f + lift * 1.25f)
                            lineTo(w * 0.66f, h * 0.61f + lift * 1.25f)
                        }
                        drawPath(
                            path = upperChevron,
                            brush = Brush.horizontalGradient(listOf(cyan, Color(0xFFA7F3D0), gold)),
                            alpha = chevronT,
                            style = Stroke(width = 8.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        drawPath(
                            path = lowerChevron,
                            brush = Brush.horizontalGradient(listOf(sapphire, cyan, sapphire)),
                            alpha = chevronT,
                            style = Stroke(width = 6.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        val diamond = Path().apply {
                            moveTo(w * 0.50f, h * 0.63f)
                            lineTo(w * 0.558f, h * 0.695f)
                            lineTo(w * 0.50f, h * 0.76f)
                            lineTo(w * 0.442f, h * 0.695f)
                            close()
                        }
                        drawPath(diamond, gold.copy(alpha = chevronT))
                    }

                    // Diagonal metallic sheen sweep
                    if (shimmerT in 0.01f..0.99f) {
                        val sx = -w * 0.55f + shimmerT * w * 2.1f
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    cyan.copy(alpha = 0.24f),
                                    Color.White.copy(alpha = 0.22f),
                                    Color.Transparent
                                ),
                                start = Offset(sx - 44f, 0f),
                                end = Offset(sx + 44f, h)
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = SOLDIER_PILLARS_LINE,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.9.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = cyan.copy(alpha = 0.92f),
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = pillarsT
                    translationY = (1f - pillarsT) * 18f
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = strings.appName,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 44.sp,
                    lineHeight = 48.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 11.sp
                ),
                color = ivory,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = titleT
                    translationY = (1f - titleT) * 26f
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = SOLDIER_SUPER_APP_TAGLINE,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                ),
                color = gold.copy(alpha = 0.96f),
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = taglineT
                    translationY = (1f - taglineT) * 16f
                }
            )
        }

        // 4. Bottom animated status phase, progress beam & platform strip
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
                    (fadeIn(tween(240)) + slideInVertically { it / 2 }) togetherWith
                        (fadeOut(tween(180)) + slideOutVertically { -it / 2 })
                },
                label = "intro_phase_label"
            ) { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = MonoFontFamily,
                        letterSpacing = 2.0.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    ),
                    color = ivory.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.60f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(p.coerceIn(0f, 1f))
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(emerald, cyan, sapphire, gold)
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = SOLDIER_PLATFORMS_LINE,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontSize = 9.5.sp,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = ivory.copy(alpha = 0.50f),
                textAlign = TextAlign.Center
            )
        }
    }
}
