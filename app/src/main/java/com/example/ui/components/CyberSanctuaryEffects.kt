package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.HikmatixThemeState
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TacticalCyberSanctuary
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Context-aware ambient mood for the Living Command Core dashboard.
 */
enum class SanctuaryMood(
    val label: String,
    val badge: String,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val ambientGlow: Color,
    val icon: ImageVector,
    val isSelectable: Boolean = true
) {
    SHIELD(
        label = "Shield",
        badge = "SECURE",
        primaryAccent = TacticalCyberSanctuary.ElectricCyan,
        secondaryAccent = TacticalCyberSanctuary.SanctuaryEmerald,
        ambientGlow = Color(0xFF062C2B),
        icon = Icons.Rounded.Shield
    ),
    DEEP_WORK(
        label = "Deep Work",
        badge = "FOCUS",
        primaryAccent = TacticalCyberSanctuary.SapphireCalm,
        secondaryAccent = Color(0xFF60A5FA),
        ambientGlow = Color(0xFF0D2144),
        icon = Icons.Rounded.Timer
    ),
    PRAYER(
        label = "Prayer",
        badge = "SACRED",
        primaryAccent = TacticalCyberSanctuary.SoftGold,
        secondaryAccent = TacticalCyberSanctuary.SapphireCalm,
        ambientGlow = Color(0xFF1E2235),
        icon = Icons.Rounded.AutoAwesome
    ),
    NIGHT_CURFEW(
        label = "Curfew",
        badge = "REST",
        primaryAccent = TacticalCyberSanctuary.IndigoNight,
        secondaryAccent = TacticalCyberSanctuary.SoftGold,
        ambientGlow = Color(0xFF14122B),
        icon = Icons.Rounded.Schedule
    ),
    ALERT(
        label = "Alert",
        badge = "FRICTION",
        primaryAccent = TacticalCyberSanctuary.CrimsonAlert,
        secondaryAccent = TacticalCyberSanctuary.TacticalAmber,
        ambientGlow = Color(0xFF331015),
        icon = Icons.Rounded.Warning,
        isSelectable = false
    );

    companion object {
        val selectableMoods: List<SanctuaryMood>
            get() = entries.filter { it.isSelectable }
    }
}

/**
 * Translucent glassmorphic panel with a subtle 1.dp luminous border tailored for
 * the Tactical Cyber-Sanctuary dark obsidian aesthetic (adapts cleanly in light mode).
 */
@Composable
fun GlassSanctuaryCard(
    modifier: Modifier = Modifier,
    accentColor: Color = TacticalCyberSanctuary.ElectricCyan,
    cornerRadius: Dp = 22.dp,
    fillAlpha: Float = 0.78f,
    borderWidth: Dp = 1.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = HikmatixThemeState.isDark
    val shape = RoundedCornerShape(cornerRadius)
    val baseFill = if (isDark) {
        TacticalCyberSanctuary.SlateGlass.copy(alpha = fillAlpha)
    } else {
        Color.White.copy(alpha = 0.94f)
    }
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            accentColor.copy(alpha = if (isDark) 0.45f else 0.35f),
            if (isDark) Color.White.copy(alpha = 0.08f) else accentColor.copy(alpha = 0.14f),
            accentColor.copy(alpha = if (isDark) 0.18f else 0.22f)
        )
    )
    val baseModifier = modifier
        .clip(shape)
        .background(baseFill)
        .border(borderWidth, borderBrush, shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Box(modifier = baseModifier, content = content)
}

/**
 * 3D-layered Breathing Shield Orb for the Home Command Core.
 * Slowly breathes cyan-emerald when safe; speeds up and pulses crimson-amber under alert.
 */
@Composable
fun BreathingShieldOrb(
    mood: SanctuaryMood,
    isThreatAlert: Boolean,
    shieldActive: Boolean,
    size: Dp = 92.dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val effectiveMood = if (isThreatAlert) SanctuaryMood.ALERT else mood
    val primaryColor by animateColorAsState(
        targetValue = effectiveMood.primaryAccent,
        animationSpec = tween(550),
        label = "orbPrimaryColor"
    )
    val secondaryColor by animateColorAsState(
        targetValue = effectiveMood.secondaryAccent,
        animationSpec = tween(550),
        label = "orbSecondaryColor"
    )

    val transition = rememberInfiniteTransition(label = "breathingShieldOrb")
    val breathDuration = when {
        isThreatAlert -> 850
        !shieldActive -> 3400
        else -> 2500
    }
    val breath by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(breathDuration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbBreath"
    )
    val orbitDeg by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isThreatAlert) 2400 else 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbOrbit"
    )
    val counterOrbitDeg by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isThreatAlert) 3200 else 13000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbCounterOrbit"
    )

    var dragTiltX by remember { mutableFloatStateOf(0f) }
    var dragTiltY by remember { mutableFloatStateOf(0f) }
    val tiltX by animateFloatAsState(dragTiltX, SoldierSpring.Gentle, label = "orbTiltX")
    val tiltY by animateFloatAsState(dragTiltY, SoldierSpring.Gentle, label = "orbTiltY")

    val clickMod = if (onClick != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .springPressBounce(pressedScale = 0.93f, onClick = onClick)
    } else Modifier

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                rotationX = tiltX
                rotationY = tiltY
                cameraDistance = 12f * density
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { dragTiltX = 0f; dragTiltY = 0f },
                    onDragCancel = { dragTiltX = 0f; dragTiltY = 0f }
                ) { _, dragAmount ->
                    dragTiltY = (dragTiltY + dragAmount.x * 0.25f).coerceIn(-18f, 18f)
                    dragTiltX = (dragTiltX - dragAmount.y * 0.25f).coerceIn(-18f, 18f)
                }
            }
            .clip(CircleShape)
            .then(clickMod),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val pulseScale = 0.86f + breath * 0.14f

            // Ambient outer aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.34f + breath * 0.18f),
                        secondaryColor.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = r * pulseScale
                ),
                radius = r,
                center = center
            )

            // Outer rotating orbital arc (3D gyroscope feel)
            rotate(degrees = orbitDeg, pivot = center) {
                val outerPad = r * 0.14f
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            primaryColor.copy(alpha = 0.90f),
                            secondaryColor.copy(alpha = 0.65f),
                            Color.Transparent
                        ),
                        center = center
                    ),
                    startAngle = 0f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(outerPad, outerPad),
                    size = Size(this.size.width - outerPad * 2f, this.size.height - outerPad * 2f),
                    style = Stroke(width = r * 0.065f, cap = StrokeCap.Round)
                )
            }

            // Counter-rotating inner tactical ring
            rotate(degrees = counterOrbitDeg, pivot = center) {
                val innerPad = r * 0.27f
                drawArc(
                    color = secondaryColor.copy(alpha = 0.55f + breath * 0.25f),
                    startAngle = 30f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(innerPad, innerPad),
                    size = Size(this.size.width - innerPad * 2f, this.size.height - innerPad * 2f),
                    style = Stroke(width = r * 0.038f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = primaryColor.copy(alpha = 0.45f + breath * 0.25f),
                    startAngle = 210f,
                    sweepAngle = 95f,
                    useCenter = false,
                    topLeft = Offset(innerPad, innerPad),
                    size = Size(this.size.width - innerPad * 2f, this.size.height - innerPad * 2f),
                    style = Stroke(width = r * 0.038f, cap = StrokeCap.Round)
                )
            }

            // 3D glassy core sphere
            val coreR = r * (0.50f + breath * 0.045f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.30f),
                        primaryColor.copy(alpha = 0.42f),
                        TacticalCyberSanctuary.ObsidianBg.copy(alpha = 0.92f)
                    ),
                    center = Offset(center.x - coreR * 0.28f, center.y - coreR * 0.30f),
                    radius = coreR * 1.4f
                ),
                radius = coreR,
                center = center
            )
            drawCircle(
                color = primaryColor.copy(alpha = 0.65f + breath * 0.28f),
                radius = coreR,
                center = center,
                style = Stroke(width = r * 0.032f)
            )
        }

        Icon(
            imageVector = effectiveMood.icon,
            contentDescription = if (isThreatAlert) "Active threat or friction alert" else "${effectiveMood.label} Shield Core",
            tint = PureWhite,
            modifier = Modifier
                .size(size * 0.34f)
                .graphicsLayer {
                    val scale = 0.95f + breath * 0.08f
                    scaleX = scale
                    scaleY = scale
                }
        )
    }
}

/**
 * Interactive context-aware mode switcher (Shield, Deep Work, Prayer, Night Curfew).
 * Shifts ambient glow, orb hue, and fires subtle haptic feedback.
 */
@Composable
fun ContextModeSwitcher(
    activeMood: SanctuaryMood,
    onSelectMood: (SanctuaryMood) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SanctuaryMood.selectableMoods.forEach { mood ->
            val selected = activeMood == mood
            val chipColor by animateColorAsState(
                targetValue = if (selected) mood.primaryAccent.copy(alpha = 0.22f) else PureWhite.copy(alpha = 0.06f),
                animationSpec = tween(300),
                label = "moodChipBg"
            )
            val borderColor by animateColorAsState(
                targetValue = if (selected) mood.primaryAccent.copy(alpha = 0.90f) else PureWhite.copy(alpha = 0.14f),
                animationSpec = tween(300),
                label = "moodChipBorder"
            )
            Surface(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectMood(mood)
                },
                shape = RoundedCornerShape(999.dp),
                color = chipColor,
                border = BorderStroke(if (selected) 1.2.dp else 0.8.dp, borderColor),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("mode_chip_${mood.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = mood.icon,
                        contentDescription = null,
                        tint = if (selected) mood.primaryAccent else PureWhite.copy(alpha = 0.72f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = mood.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            letterSpacing = 0.2.sp
                        ),
                        color = if (selected) PureWhite else PureWhite.copy(alpha = 0.78f),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

private data class TouchRipple(
    val id: Long,
    val origin: Offset,
    val bornAtMs: Long,
    val color: Color
)

/**
 * Interactive "Breathing Friction Veil" for SIC & AP-HIF Lab:
 * - Live Canvas touch-driven ripple physics on tap/drag anywhere on the veil.
 * - 5-second guided deep-breath cycle ring.
 * - Smooth drag-to-unlock slider (disabled until user completes breath or glides past 88%).
 */
@Composable
fun BreathingFrictionVeil(
    title: String = "Pause & Breathe",
    subtitle: String = "Take one mindful 5-second breath before continuing.",
    breathSeconds: Int = 5,
    accentColor: Color = TacticalCyberSanctuary.ElectricCyan,
    onCompleted: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val ripples = remember { mutableStateListOf<TouchRipple>() }
    var rippleSeq by remember { mutableStateOf(0L) }
    var frameClockMs by remember { mutableStateOf(System.currentTimeMillis()) }

    var secondsLeft by remember { mutableIntStateOf(breathSeconds) }
    var dragProgress by remember { mutableFloatStateOf(0f) }
    var sliderWidthPx by remember { mutableFloatStateOf(1f) }
    var unlocked by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            frameClockMs = System.currentTimeMillis()
            ripples.removeAll { frameClockMs - it.bornAtMs > 1100L }
            delay(24L)
        }
    }

    LaunchedEffect(unlocked) {
        if (unlocked) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            delay(650L)
            onCompleted()
        }
    }

    val breathPhase by rememberInfiniteTransition(label = "veilBreath").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "veilBreathPhase"
    )
    val smoothProgress by animateFloatAsState(
        targetValue = if (unlocked) 1f else dragProgress,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "sliderProgress"
    )
    val breathLabel = when {
        unlocked -> "Mindful Unlock Complete"
        secondsLeft > 2 -> "Inhale slowly… ${secondsLeft}s"
        secondsLeft > 0 -> "Exhale softly… ${secondsLeft}s"
        else -> "Ready — slide to proceed"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TacticalCyberSanctuary.ObsidianBg.copy(alpha = 0.94f))
            .pointerInput(accentColor) {
                detectTapGestures { offset ->
                    rippleSeq += 1L
                    ripples.add(TouchRipple(rippleSeq, offset, System.currentTimeMillis(), accentColor))
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
            .pointerInput(accentColor) {
                detectDragGestures { change, _ ->
                    val now = System.currentTimeMillis()
                    if (ripples.isEmpty() || now - ripples.last().bornAtMs > 70L) {
                        rippleSeq += 1L
                        ripples.add(TouchRipple(rippleSeq, change.position, now, TacticalCyberSanctuary.TacticalAmber))
                    }
                }
            }
            .testTag("breathing_friction_veil")
    ) {
        // Live touch-driven ripple canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            ripples.forEach { ripple ->
                val age = ((frameClockMs - ripple.bornAtMs) / 1000f).coerceIn(0f, 1.1f)
                val t = (age / 1.1f).coerceIn(0f, 1f)
                val radius = 24f + t * 420f
                val alpha = (1f - t) * 0.55f
                drawCircle(
                    color = ripple.color.copy(alpha = alpha),
                    radius = radius,
                    center = ripple.origin,
                    style = Stroke(width = (1f - t) * 6f + 1.5f)
                )
                drawCircle(
                    color = ripple.color.copy(alpha = alpha * 0.16f),
                    radius = radius * 0.58f,
                    center = ripple.origin
                )
            }
        }

        // Top close button
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 42.dp, end = 16.dp)
                .testTag("veil_close_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close breathing veil",
                tint = PureWhite.copy(alpha = 0.85f)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = "BREATHING FRICTION VEIL",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.6.sp
                ),
                color = accentColor
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = PureWhite,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = PureWhite.copy(alpha = 0.72f),
                textAlign = TextAlign.Center
            )

            // Animated breathing ring countdown
            Box(
                modifier = Modifier.size(190.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(this.size.width / 2f, this.size.height / 2f)
                    val maxR = this.size.minDimension / 2f
                    val dynamicR = maxR * (0.62f + breathPhase * 0.24f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                (if (unlocked) TacticalCyberSanctuary.SanctuaryEmerald else accentColor).copy(alpha = 0.36f),
                                Color.Transparent
                            ),
                            center = c,
                            radius = maxR
                        ),
                        radius = maxR,
                        center = c
                    )
                    drawCircle(
                        color = accentColor.copy(alpha = 0.25f),
                        radius = maxR * 0.86f,
                        center = c,
                        style = Stroke(width = 4f)
                    )
                    val sweep = if (secondsLeft <= 0 || unlocked) 360f else ((breathSeconds - secondsLeft) / breathSeconds.toFloat()) * 360f
                    drawArc(
                        color = if (unlocked) TacticalCyberSanctuary.SanctuaryEmerald else accentColor,
                        startAngle = -90f,
                        sweepAngle = sweep.coerceIn(18f, 360f),
                        useCenter = false,
                        topLeft = Offset(maxR * 0.14f, maxR * 0.14f),
                        size = Size(maxR * 1.72f, maxR * 1.72f),
                        style = Stroke(width = 10f, cap = StrokeCap.Round)
                    )
                    drawCircle(
                        color = accentColor.copy(alpha = 0.28f + breathPhase * 0.22f),
                        radius = dynamicR * 0.65f,
                        center = c
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (unlocked) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Unlocked",
                            tint = TacticalCyberSanctuary.SanctuaryEmerald,
                            modifier = Modifier.size(44.dp)
                        )
                    } else if (secondsLeft > 0) {
                        Text(
                            text = "${secondsLeft}s",
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = PureWhite
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Breath complete",
                            tint = accentColor,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Text(
                        text = if (secondsLeft > 0) "TAP TO RIPPLE" else "BREATH READY",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        color = PureWhite.copy(alpha = 0.65f)
                    )
                }
            }

            Text(
                text = breathLabel,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (secondsLeft == 0 || unlocked) accentColor else PureWhite.copy(alpha = 0.88f)
            )

            // Drag-to-unlock friction slider
            val thumbSizeDp = 52.dp
            val thumbSizePx = with(LocalDensity.current) { thumbSizeDp.toPx() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(TacticalCyberSanctuary.SlateGlass)
                    .border(
                        1.dp,
                        if (secondsLeft == 0) accentColor.copy(alpha = 0.65f) else PureWhite.copy(alpha = 0.16f),
                        RoundedCornerShape(999.dp)
                    )
                    .onSizeChanged { sliderWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                    .padding(4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = if (unlocked) "RELEASED" else if (secondsLeft > 0) "Slide when calm →" else "Slide to continue →",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite.copy(alpha = 0.56f * (1f - smoothProgress * 0.7f)),
                    modifier = Modifier.align(Alignment.Center)
                )
                val maxTravelPx = (sliderWidthPx - thumbSizePx - 8f).coerceAtLeast(1f)
                Surface(
                    shape = CircleShape,
                    color = if (unlocked) TacticalCyberSanctuary.SanctuaryEmerald else accentColor,
                    modifier = Modifier
                        .offset { IntOffset((smoothProgress * maxTravelPx).roundToInt(), 0) }
                        .size(thumbSizeDp)
                        .pointerInput(unlocked) {
                            if (!unlocked) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        if (dragProgress >= 0.82f) {
                                            unlocked = true
                                        } else {
                                            dragProgress = 0f
                                        }
                                    },
                                    onHorizontalDrag = { _, dragAmount ->
                                        dragProgress = (dragProgress + dragAmount / maxTravelPx).coerceIn(0f, 1f)
                                    }
                                )
                            }
                        }
                        .testTag("veil_slide_thumb")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (unlocked) Icons.Rounded.VerifiedUser else Icons.Rounded.PlayArrow,
                            contentDescription = "Slide to unlock",
                            tint = TacticalCyberSanctuary.ObsidianBg,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Surface(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                color = TacticalCyberSanctuary.SanctuaryEmerald.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, TacticalCyberSanctuary.SanctuaryEmerald.copy(alpha = 0.5f)),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("veil_stay_focused_button")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Step Back & Stay Focused",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = TacticalCyberSanctuary.SanctuaryEmerald
                    )
                }
            }
        }
    }
}

/**
 * Animated Radar Sweep + matrix-style micro-particles overlay for Sentinel Shield Pro
 * and AI Visual Shield scanning surfaces.
 */
@Composable
fun RadarSweepCanvas(
    isScanning: Boolean,
    threatAlert: Boolean = false,
    accentColor: Color = TacticalCyberSanctuary.ElectricCyan,
    modifier: Modifier = Modifier
) {
    val activeColor = if (threatAlert) TacticalCyberSanctuary.CrimsonAlert else accentColor
    val transition = rememberInfiniteTransition(label = "radarSweep")
    val sweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isScanning) 1900 else 5800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarAngle"
    )
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isScanning) 2600 else 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "matrixDrift"
    )

    val particleSeeds = remember {
        List(18) { idx ->
            val x = ((idx * 37 + 13) % 97) / 97f
            val y = ((idx * 53 + 7) % 89) / 89f
            val size = 1.6f + (idx % 3) * 0.9f
            val speed = 0.6f + (idx % 4) * 0.25f
            floatArrayOf(x, y, size, speed)
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.80f, h * 0.50f)
        val maxR = minOf(w, h) * 0.62f

        // Concentric radar range rings
        for (i in 1..3) {
            drawCircle(
                color = activeColor.copy(alpha = if (isScanning) 0.20f else 0.10f),
                radius = maxR * (i / 3f),
                center = center,
                style = Stroke(width = 1.4f)
            )
        }

        // Crosshair axes
        drawLine(
            color = activeColor.copy(alpha = 0.12f),
            start = Offset(center.x - maxR, center.y),
            end = Offset(center.x + maxR, center.y),
            strokeWidth = 1f
        )
        drawLine(
            color = activeColor.copy(alpha = 0.12f),
            start = Offset(center.x, center.y - maxR),
            end = Offset(center.x, center.y + maxR),
            strokeWidth = 1f
        )

        // Sweeping radar cone
        rotate(degrees = sweepAngle, pivot = center) {
            drawArc(
                brush = Brush.sweepGradient(
                    0f to Color.Transparent,
                    0.72f to Color.Transparent,
                    0.96f to activeColor.copy(alpha = if (isScanning) 0.42f else 0.18f),
                    1f to activeColor.copy(alpha = if (isScanning) 0.62f else 0.26f),
                    center = center
                ),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = true,
                topLeft = Offset(center.x - maxR, center.y - maxR),
                size = Size(maxR * 2f, maxR * 2f)
            )
        }

        // Matrix-style micro-particles drifting vertically
        particleSeeds.forEach { p ->
            val px = p[0] * w
            val py = ((p[1] + drift * p[3]) % 1f) * h
            val r = p[2]
            drawCircle(
                color = activeColor.copy(alpha = if (isScanning) 0.42f else 0.16f),
                radius = r,
                center = Offset(px, py)
            )
            if (isScanning) {
                drawLine(
                    color = activeColor.copy(alpha = 0.14f),
                    start = Offset(px, py - r * 5f),
                    end = Offset(px, py),
                    strokeWidth = 1f
                )
            }
        }
    }
}

/**
 * Geometric pulsing concentric octagons for the ringing Smart Math / QR Alarm backdrop.
 */
@Composable
fun GeometricAlarmPulseBackdrop(
    accentColor: Color = TacticalCyberSanctuary.CrimsonAlert,
    secondaryColor: Color = TacticalCyberSanctuary.TacticalAmber,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "alarmGeometry")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alarmPulse"
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "alarmSpin"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height * 0.34f)
        val baseR = size.minDimension * 0.42f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.28f + pulse * 0.16f),
                    secondaryColor.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = center,
                radius = baseR * 1.45f
            ),
            radius = baseR * 1.45f,
            center = center
        )

        for (layer in 1..4) {
            val radius = baseR * (0.35f + layer * 0.22f + pulse * 0.06f)
            rotate(degrees = spin * (if (layer % 2 == 0) 1f else -0.65f), pivot = center) {
                val path = Path()
                val sides = 8
                for (i in 0 until sides) {
                    val angle = (2.0 * PI * i / sides)
                    val x = center.x + (radius * cos(angle)).toFloat()
                    val y = center.y + (radius * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(
                    path = path,
                    color = (if (layer % 2 == 0) secondaryColor else accentColor)
                        .copy(alpha = (0.30f - layer * 0.05f).coerceAtLeast(0.06f)),
                    style = Stroke(width = 2.2f)
                )
            }
        }
    }
}

/**
 * Satisfying "Lock Disengaged" mechanical unlock animation played when the user
 * solves the Smart Math / QR alarm challenge.
 */
@Composable
fun LockDisengagedOverlay(
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var started by remember { mutableStateOf(false) }
    val ringExpand by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "unlockRingExpand"
    )
    val iconPop by animateFloatAsState(
        targetValue = if (started) 1f else 0.45f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 300f),
        label = "unlockIconPop"
    )

    LaunchedEffect(Unit) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        started = true
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TacticalCyberSanctuary.ObsidianBg.copy(alpha = 0.96f))
            .testTag("alarm_lock_disengaged_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(260.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f
            drawCircle(
                color = TacticalCyberSanctuary.ElectricCyan.copy(alpha = (1f - ringExpand) * 0.65f),
                radius = maxR * (0.28f + ringExpand * 0.72f),
                center = c,
                style = Stroke(width = (1f - ringExpand) * 14f + 2f)
            )
            drawCircle(
                color = TacticalCyberSanctuary.SanctuaryEmerald.copy(alpha = 0.25f + ringExpand * 0.15f),
                radius = maxR * 0.52f,
                center = c
            )
            drawArc(
                color = TacticalCyberSanctuary.ElectricCyan,
                startAngle = -90f,
                sweepAngle = ringExpand * 360f,
                useCenter = false,
                topLeft = Offset(c.x - maxR * 0.56f, c.y - maxR * 0.56f),
                size = Size(maxR * 1.12f, maxR * 1.12f),
                style = Stroke(width = 8f, cap = StrokeCap.Round)
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.graphicsLayer {
                scaleX = iconPop
                scaleY = iconPop
            }
        ) {
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = "Lock disengaged",
                tint = TacticalCyberSanctuary.ElectricCyan,
                modifier = Modifier.size(56.dp)
            )
            Text(
                text = "LOCK DISENGAGED",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.6.sp
                ),
                color = PureWhite
            )
            Text(
                text = "Good morning, Soldier. Mission begins.",
                style = MaterialTheme.typography.bodyMedium,
                color = TacticalCyberSanctuary.ElectricCyan.copy(alpha = 0.85f)
            )
        }
    }
}

/**
 * Airy floating parallax drift motion for Unstoppable Soul & Hope Center cards.
 */
@Composable
fun Modifier.floatingParallax(
    seed: Int = 0,
    amplitudeDp: Float = 4.5f,
    durationMs: Int = 3800
): Modifier {
    val transition = rememberInfiniteTransition(label = "floatingParallax_$seed")
    val drift by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMs + (seed % 3) * 550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "parallaxY_$seed"
    )
    val tilt by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMs + 900 + (seed % 4) * 380, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "parallaxTilt_$seed"
    )
    return this.graphicsLayer {
        val sign = if (seed % 2 == 0) 1f else -1f
        translationY = drift * amplitudeDp * density * sign
        rotationZ = tilt * 0.6f * sign
    }
}
