package com.example.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.HikmatixThemeState
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TacticalCyberSanctuary
import kotlin.math.PI
import kotlin.math.sin

/**
 * Native Android AGSL liquid aurora shader (API 33+).
 * Renders silky flowing waves of electric cyan, sapphire, and emerald across #0A0E17.
 */
private const val LIQUID_AURORA_AGSL = """
    uniform float2 iResolution;
    uniform float iTime;
    uniform float3 iBaseColor;
    uniform float3 iColorA;
    uniform float3 iColorB;
    uniform float3 iColorC;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(iResolution, float2(1.0));
        float wave1 = sin(uv.x * 3.2 + iTime * 0.45 + cos(uv.y * 2.4 - iTime * 0.30));
        float wave2 = cos(uv.y * 3.8 - iTime * 0.35 + sin(uv.x * 2.8 + iTime * 0.25));
        float glowA = smoothstep(-0.3, 1.0, wave1) * (1.0 - uv.y * 0.75);
        float glowB = smoothstep(-0.2, 1.0, wave2) * uv.x;
        float glowC = smoothstep(0.1, 1.0, sin((uv.x + uv.y) * 2.5 - iTime * 0.40)) * uv.y;

        float3 col = iBaseColor;
        col += iColorA * (glowA * 0.14);
        col += iColorB * (glowB * 0.13);
        col += iColorC * (glowC * 0.10);
        return half4(col, 1.0);
    }
"""

/**
 * Hardware-accelerated AGSL Liquid Aurora Shader on Android 13+ (API 33),
 * with a silky procedural radial-gradient Canvas fallback on API 24–32.
 */
@Composable
fun LiquidAuroraShaderLayer(
    primaryGlow: Color = TacticalCyberSanctuary.ElectricCyan,
    secondaryGlow: Color = TacticalCyberSanctuary.SapphireCalm,
    tertiaryGlow: Color = TacticalCyberSanctuary.SanctuaryEmerald,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "agslAuroraClock")
    val timeSec by transition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 20.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 60_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "agslTime"
    )

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(LIQUID_AURORA_AGSL) }
        val brush = remember(shader) { ShaderBrush(shader) }
        Canvas(modifier = modifier.fillMaxSize()) {
            shader.setFloatUniform("iResolution", size.width, size.height)
            shader.setFloatUniform("iTime", timeSec)
            val base = TacticalCyberSanctuary.ObsidianBg
            shader.setFloatUniform("iBaseColor", base.red, base.green, base.blue)
            shader.setFloatUniform("iColorA", primaryGlow.red, primaryGlow.green, primaryGlow.blue)
            shader.setFloatUniform("iColorB", secondaryGlow.red, secondaryGlow.green, secondaryGlow.blue)
            shader.setFloatUniform("iColorC", tertiaryGlow.red, tertiaryGlow.green, tertiaryGlow.blue)
            drawRect(brush = brush)
        }
    } else {
        val drift = (sin(timeSec * 0.6f) * 0.5f + 0.5f)
        Canvas(modifier = modifier.fillMaxSize()) {
            drawRect(color = TacticalCyberSanctuary.ObsidianBg)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryGlow.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * (0.20f + drift * 0.50f), size.height * 0.15f),
                    radius = size.width * 0.80f
                ),
                radius = size.width * 0.80f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondaryGlow.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * (0.85f - drift * 0.40f), size.height * 0.50f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tertiaryGlow.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(size.width * 0.35f, size.height * 0.88f),
                    radius = size.width * 0.68f
                ),
                radius = size.width * 0.68f
            )
        }
    }
}

/**
 * Tactile Neumorphic raised button with dual bevel lighting (top-left soft rim,
 * bottom-right deep shadow), glowing accent edge, spring bounce, and subtle haptic feedback.
 */
@Composable
fun NeumorphicTactileButton(
    text: String,
    icon: ImageVector? = null,
    accentColor: Color = TacticalCyberSanctuary.ElectricCyan,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = SoldierSpring.Bounce,
        label = "neuBtnScale"
    )
    val elevDp by animateDpAsState(
        targetValue = if (pressed) 1.dp else 8.dp,
        animationSpec = tween(140),
        label = "neuBtnElev"
    )
    val isDark = HikmatixThemeState.isDark
    val shape = RoundedCornerShape(16.dp)

    val taggedMod = if (testTag != null) modifier.testTag(testTag) else modifier
    Box(
        modifier = taggedMod
            .heightIn(min = 48.dp)
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = elevDp,
                shape = shape,
                ambientColor = accentColor.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.70f)
            )
            .clip(shape)
            .background(
                if (isDark) {
                    Brush.linearGradient(
                        colors = listOf(
                            TacticalCyberSanctuary.SlateElevated,
                            TacticalCyberSanctuary.SlateGlass
                        )
                    )
                } else {
                    Brush.linearGradient(colors = listOf(Color(0xFFFFFFFF), Color(0xFFEFF5F3)))
                }
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        PureWhite.copy(alpha = if (isDark) 0.22f else 0.90f),
                        accentColor.copy(alpha = 0.55f),
                        Color.Black.copy(alpha = if (isDark) 0.45f else 0.08f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = if (isDark) PureWhite else InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Tactile Neumorphic switch with physical spring sliding thumb and glowing LED status dot.
 */
@Composable
fun NeumorphicTactileSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accentColor: Color = TacticalCyberSanctuary.ElectricCyan,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 4.dp,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
        label = "neuSwitchThumb"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) accentColor.copy(alpha = 0.24f) else TacticalCyberSanctuary.SlateElevated,
        animationSpec = tween(220),
        label = "neuSwitchTrack"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(56.dp)
            .height(34.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(trackColor)
            .border(
                1.dp,
                if (checked) accentColor.copy(alpha = 0.80f) else PureWhite.copy(alpha = 0.14f),
                RoundedCornerShape(999.dp)
            )
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(26.dp)
                .shadow(4.dp, CircleShape, ambientColor = accentColor)
                .clip(CircleShape)
                .background(if (checked) accentColor else Color(0xFF94A3B8)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (checked) TacticalCyberSanctuary.ObsidianBg else PureWhite.copy(alpha = 0.6f))
            )
        }
    }
}

/**
 * Apple-style Bento Grid Metric Tile featuring a live animated mini ring gauge,
 * frosted glass depth, specular corner sheen, and subtle 3D drag tilt.
 */
@Composable
fun BentoRingStatCard(
    title: String,
    value: String,
    subtitle: String,
    progress: Float,
    accentColor: Color,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val isDark = HikmatixThemeState.isDark
    val haptics = LocalHapticFeedback.current
    val animatedSweep by animateFloatAsState(
        targetValue = (progress.coerceIn(0f, 1f)) * 360f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "bentoRingSweep"
    )
    var dragTiltX by remember { mutableFloatStateOf(0f) }
    var dragTiltY by remember { mutableFloatStateOf(0f) }
    val smoothTiltX by animateFloatAsState(dragTiltX, SoldierSpring.Gentle, label = "tiltX")
    val smoothTiltY by animateFloatAsState(dragTiltY, SoldierSpring.Gentle, label = "tiltY")

    val shape = RoundedCornerShape(22.dp)
    val baseMod = if (testTag != null) modifier.testTag(testTag) else modifier
    Surface(
        shape = shape,
        color = if (isDark) TacticalCyberSanctuary.SlateGlass.copy(alpha = 0.80f) else Color.White.copy(alpha = 0.94f),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    accentColor.copy(alpha = if (isDark) 0.56f else 0.35f),
                    PureWhite.copy(alpha = if (isDark) 0.10f else 0.25f),
                    accentColor.copy(alpha = 0.18f)
                )
            )
        ),
        shadowElevation = if (isDark) 6.dp else 2.dp,
        modifier = baseMod
            .graphicsLayer {
                rotationX = smoothTiltX
                rotationY = smoothTiltY
                cameraDistance = 12f * density
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { dragTiltX = 0f; dragTiltY = 0f },
                    onDragCancel = { dragTiltX = 0f; dragTiltY = 0f }
                ) { _, dragAmount ->
                    dragTiltY = (dragTiltY + dragAmount.x * 0.08f).coerceIn(-9f, 9f)
                    dragTiltX = (dragTiltX - dragAmount.y * 0.08f).coerceIn(-9f, 9f)
                }
            }
            .let {
                if (onClick != null) {
                    it.springPressBounce(pressedScale = 0.95f) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                } else it
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = if (isDark) 0.20f else 0.09f), Color.Transparent),
                            center = Offset(size.width * 0.88f, size.height * 0.14f),
                            radius = size.width * 0.65f
                        )
                    )
                }
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp
                        ),
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Black
                        ),
                        color = InkPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 5.dp.toPx()
                        val pad = stroke / 2f
                        drawArc(
                            color = accentColor.copy(alpha = 0.18f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = animatedSweep.coerceAtLeast(12f),
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "${(progress.coerceIn(0f, 1f) * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        ),
                        color = InkPrimary
                    )
                }
            }
        }
    }
}

/**
 * Wide Bento Grid Spotlight card with mini live equalizer/activity sparkline,
 * frosted glass depth, 1.dp neon rim, spring bounce, and subtle haptics.
 */
@Composable
fun BentoSpotlightCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    accentColor: Color,
    sparkValues: List<Float> = listOf(0.3f, 0.65f, 0.42f, 0.85f, 0.58f, 0.92f, 0.70f),
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val isDark = HikmatixThemeState.isDark
    val shape = RoundedCornerShape(22.dp)
    val baseMod = if (testTag != null) modifier.testTag(testTag) else modifier

    Surface(
        shape = shape,
        color = if (isDark) TacticalCyberSanctuary.SlateGlass.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.96f),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    accentColor.copy(alpha = if (isDark) 0.58f else 0.38f),
                    PureWhite.copy(alpha = if (isDark) 0.08f else 0.25f),
                    accentColor.copy(alpha = 0.22f)
                )
            )
        ),
        shadowElevation = if (isDark) 6.dp else 2.dp,
        modifier = baseMod
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .springPressBounce(pressedScale = 0.96f, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = if (isDark) 0.16f else 0.07f), Color.Transparent),
                            center = Offset(size.width * 0.92f, size.height * 0.20f),
                            radius = size.width * 0.55f
                        )
                    )
                    // Subtle live Bento sparkline wave on bottom-right
                    if (sparkValues.size >= 2) {
                        val path = Path()
                        val w = size.width * 0.26f
                        val h = size.height * 0.38f
                        val startX = size.width - w - 16f
                        val baseY = size.height - 14f
                        sparkValues.forEachIndexed { idx, v ->
                            val x = startX + (w * idx / (sparkValues.size - 1f))
                            val y = baseY - (v.coerceIn(0f, 1f) * h)
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = accentColor.copy(alpha = 0.30f),
                            style = Stroke(width = 3f, cap = StrokeCap.Round)
                        )
                    }
                }
                .padding(horizontal = 15.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accentColor.copy(alpha = 0.14f))
                            .border(0.8.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(text = badge, color = accentColor)
            }
        }
    }
}
