package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.HikmatixThemeState
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TacticalCyberSanctuary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Shared spring specification for rubbery, realistic physical motion.
 */
object SoldierSpring {
    val Bounce = spring<Float>(
        dampingRatio = 0.58f,
        stiffness = 380f
    )
    val Gentle = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = 220f
    )
    val Snappy = spring<Float>(
        dampingRatio = 0.68f,
        stiffness = 520f
    )
}

/**
 * Press-bounce micro-interaction with subtle haptic feedback:
 * Scales down smoothly to 0.95f on touch and springs back with realistic overshoot on release.
 */
fun Modifier.springPressBounce(
    enabled: Boolean = true,
    pressedScale: Float = 0.95f,
    fireHapticOnClick: Boolean = true,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = SoldierSpring.Bounce,
        label = "springPressScale"
    )

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                if (fireHapticOnClick) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
        )
    } else Modifier

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(clickMod)
}

/**
 * Staggered entrance animation: items float gently upward with spring physics
 * sequentially (by index) so screens bloom smoothly instead of appearing all at once.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    delayStepMs: Int = 55,
    offsetYDp: Float = 26f
): Modifier = composed {
    val alphaAnim = remember { Animatable(0f) }
    val offsetAnim = remember { Animatable(offsetYDp) }
    val scaleAnim = remember { Animatable(0.955f) }

    LaunchedEffect(Unit) {
        val staggerDelay = (index.coerceIn(0, 12) * delayStepMs).toLong()
        delay(staggerDelay)
        launch {
            alphaAnim.animateTo(1f, animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing))
        }
        launch {
            offsetAnim.animateTo(0f, animationSpec = SoldierSpring.Gentle)
        }
        launch {
            scaleAnim.animateTo(1f, animationSpec = SoldierSpring.Bounce)
        }
    }

    this.graphicsLayer {
        alpha = alphaAnim.value
        translationY = offsetAnim.value * density
        scaleX = scaleAnim.value
        scaleY = scaleAnim.value
    }
}

/**
 * Living Breathing Ambient Glow Backdrop on deep blue-black #0A0E17.
 * Subtle radial neon lights drift and breathe slowly behind every screen.
 */
@Composable
fun BreathingAmbientBackdrop(
    modifier: Modifier = Modifier,
    primaryGlow: Color = TacticalCyberSanctuary.ElectricCyan,
    secondaryGlow: Color = TacticalCyberSanctuary.SapphireCalm,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = HikmatixThemeState.isDark
    val transition = rememberInfiniteTransition(label = "ambientBreathing")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(7500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowDrift"
    )
    val huePulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (isDark) TacticalCyberSanctuary.ObsidianBg else MaterialTheme.colorScheme.background
            )
    ) {
        if (isDark) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Top drifting electric cyan / emerald glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = 0.10f + huePulse * 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(w * (0.18f + drift * 0.54f), h * (0.12f + drift * 0.08f)),
                        radius = w * 0.78f
                    ),
                    radius = w * 0.78f
                )

                // Mid-right breathing sapphire glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondaryGlow.copy(alpha = 0.12f + (1f - huePulse) * 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(w * (0.86f - drift * 0.36f), h * (0.48f - drift * 0.12f)),
                        radius = w * 0.72f
                    ),
                    radius = w * 0.72f
                )

                // Lower subtle emerald sanctuary pool
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            TacticalCyberSanctuary.SanctuaryEmerald.copy(alpha = 0.08f + huePulse * 0.04f),
                            Color.Transparent
                        ),
                        center = Offset(w * (0.30f + drift * 0.40f), h * 0.90f),
                        radius = w * 0.68f
                    ),
                    radius = w * 0.68f
                )
            }
        }
        content()
    }
}

data class FrostedNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

/**
 * Floating Frosted-Glass Navigation Bar with 1.dp luminous gradient border,
 * glowing active pill, rubbery spring bounce, and subtle haptic feedback.
 */
@Composable
fun FrostedGlassNavBar(
    items: List<FrostedNavItem>,
    currentRoute: String,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = HikmatixThemeState.isDark
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(28.dp)
    val glassBg = if (isDark) {
        TacticalCyberSanctuary.SlateGlass.copy(alpha = 0.86f)
    } else {
        Color.White.copy(alpha = 0.92f)
    }
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            TacticalCyberSanctuary.ElectricCyan.copy(alpha = if (isDark) 0.42f else 0.25f),
            PureWhite.copy(alpha = if (isDark) 0.10f else 0.30f),
            TacticalCyberSanctuary.SapphireCalm.copy(alpha = if (isDark) 0.32f else 0.18f)
        )
    )
    val activeAccent = if (isDark) TacticalCyberSanctuary.ElectricCyan else Color(0xFF059669)
    val inactiveTint = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (isDark) 18.dp else 10.dp,
                    shape = shape,
                    ambientColor = activeAccent.copy(alpha = 0.30f),
                    spotColor = TacticalCyberSanctuary.SapphireCalm.copy(alpha = 0.28f)
                )
                .clip(shape)
                .background(glassBg)
                .border(1.dp, borderBrush, shape)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = currentRoute == item.route
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = when {
                        pressed -> 0.90f
                        selected -> 1.04f
                        else -> 0.98f
                    },
                    animationSpec = SoldierSpring.Bounce,
                    label = "navItemScale_${item.route}"
                )
                val pillColor by animateColorAsState(
                    targetValue = if (selected) activeAccent.copy(alpha = if (isDark) 0.16f else 0.12f) else Color.Transparent,
                    animationSpec = tween(260),
                    label = "navPillColor"
                )
                val iconColor by animateColorAsState(
                    targetValue = if (selected) activeAccent else inactiveTint,
                    animationSpec = tween(240),
                    label = "navIconColor"
                )
                val tiltDeg by animateFloatAsState(
                    targetValue = if (selected) 0f else -4f,
                    animationSpec = SoldierSpring.Bounce,
                    label = "navIconTilt"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .minimumInteractiveComponentSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(22.dp))
                        .background(pillColor)
                        .border(
                            width = if (selected) 0.8.dp else 0.dp,
                            color = if (selected) activeAccent.copy(alpha = 0.45f) else Color.Transparent,
                            shape = RoundedCornerShape(22.dp)
                        )
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!selected) onSelectRoute(item.route)
                            }
                        )
                        .testTag(item.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (selected) {
                                Canvas(modifier = Modifier.size(28.dp)) {
                                    drawCircle(
                                        color = activeAccent.copy(alpha = 0.24f),
                                        radius = size.minDimension / 2f
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = iconColor,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer { rotationZ = tiltDeg }
                            )
                        }
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                fontSize = 10.sp
                            ),
                            color = iconColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (selected) {
                            Canvas(modifier = Modifier.size(width = 16.dp, height = 3.dp)) {
                                drawLine(
                                    color = activeAccent,
                                    start = Offset(0f, size.height / 2f),
                                    end = Offset(size.width, size.height / 2f),
                                    strokeWidth = size.height,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
