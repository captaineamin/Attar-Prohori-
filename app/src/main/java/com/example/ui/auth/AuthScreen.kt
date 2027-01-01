package com.example.ui.auth

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.i18n.LocalAppStrings
import com.example.ui.components.BreathingAmbientBackdrop
import com.example.ui.components.BreathingShieldOrb
import com.example.ui.components.GlassSanctuaryCard
import com.example.ui.components.SanctuaryMood
import com.example.ui.components.springPressBounce
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.HikmatixThemeState
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TacticalCyberSanctuary
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private data class ShowcaseSlide(
    val imageRes: Int,
    val badge: String,
    val metricPill: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onAuthSuccessWithUser: (FirebaseUser) -> Unit = { onAuthSuccess() }
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isDark = HikmatixThemeState.isDark
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }

    var isCheckingAuto by remember { mutableStateOf(true) }
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSoftNotice by remember { mutableStateOf(false) }
    var autoSignInJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(Unit) {
        autoSignInJob = GoogleSignInHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                isCheckingAuto = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingAuto = false
            },
            onAuthSuccessWithUser = { user ->
                isCheckingAuto = false
                onAuthSuccessWithUser(user)
            }
        )
        // Safety timeout so offline or non-GMS devices never stay busy.
        delay(1_800L)
        isCheckingAuto = false
    }

    val slides = remember {
        listOf(
            ShowcaseSlide(
                imageRes = R.drawable.img_auth_hero_showcase,
                badge = "SENTINEL SHIELD PRO",
                metricPill = "OFFLINE XDR",
                title = "Next-Gen Cyber & Device Shield",
                subtitle = "SHA-256 malware checks, ransomware canary, anti-phishing, DNS firewall & zero-ad protection.",
                icon = Icons.Rounded.Security,
                accent = TacticalCyberSanctuary.ElectricCyan
            ),
            ShowcaseSlide(
                imageRes = R.drawable.img_setup_shield_diagram,
                badge = "APIC • SIC • AP-HIF",
                metricPill = "15 ALGORITHMS",
                title = "Adaptive Self-Control Intelligence",
                subtitle = "On-device impulse loop detection, EWMA personal baseline, gentle friction & emergency-safe bypass.",
                icon = Icons.Rounded.Bolt,
                accent = TacticalCyberSanctuary.TacticalAmber
            ),
            ShowcaseSlide(
                imageRes = R.drawable.img_auth_focus_study,
                badge = "SOLDIER EXAM OS",
                metricPill = "AES-256 LOCAL",
                title = "Offline Classroom Exam Automation",
                subtitle = "PDF/image exams, Tap-to-Map regions, encrypted QR pairing, LAN sync & instant merit sheets.",
                icon = Icons.Rounded.MenuBook,
                accent = TacticalCyberSanctuary.SapphireCalm
            ),
            ShowcaseSlide(
                imageRes = R.drawable.img_setup_sanctuary_photo,
                badge = "YOUTUBE STUDY MODE",
                metricPill = "ZERO POPUPS",
                title = "Study Channels Only & Shorts Guard",
                subtitle = "Browse freely, auto-allow verified academic channels & silently exit Reels, Shorts & distractions.",
                icon = Icons.Rounded.PlayArrow,
                accent = TacticalCyberSanctuary.SanctuaryEmerald
            ),
            ShowcaseSlide(
                imageRes = R.drawable.img_setup_guide_hero,
                badge = "AI VISUAL & OMNISHIELD",
                metricPill = "PRIVATE AI",
                title = "Visual Blur Shield & Cross-Platform XDR",
                subtitle = "On-device frame moderation, deepfake awareness & unified architecture across Android, iOS & Desktop.",
                icon = Icons.Rounded.Shield,
                accent = TacticalCyberSanctuary.IndigoNight
            ),
            ShowcaseSlide(
                imageRes = R.drawable.img_auth_campus_control,
                badge = "PARENT & CAMPUS CONTROL",
                metricPill = "FAMILY SAFE",
                title = "PIN-Locked Family & School Safety",
                subtitle = "Pair child or student devices, manage bedtime curfews, exam policies & verified safe apps.",
                icon = Icons.Rounded.School,
                accent = TacticalCyberSanctuary.ElectricCyan
            ),
            ShowcaseSlide(
                imageRes = R.drawable.img_soul_academy_hero,
                badge = "UNSTOPPABLE SOUL",
                metricPill = "FOCUS & PRAYER",
                title = "Scholars, Sacred Focus & Smart Alarm",
                subtitle = "Verified scholars, Deep Work Sanctuary, Prayer Shield DND, Sacred Tools & Math/QR wake alarms.",
                icon = Icons.Rounded.AutoAwesome,
                accent = TacticalCyberSanctuary.SoftGold
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val activeSlide = slides[pagerState.currentPage.coerceIn(slides.indices)]

    LaunchedEffect(pagerState, isSigningIn, errorMessage) {
        if (isSigningIn || errorMessage != null) return@LaunchedEffect
        while (true) {
            delay(4600L)
            if (!pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage(
                    page = (pagerState.currentPage + 1) % slides.size,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
        }
    }

    val onSignInClick: () -> Unit = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        autoSignInJob?.cancel()
        autoSignInJob = null
        errorMessage = null
        isSoftNotice = false
        isSigningIn = true
        GoogleSignInHelper.onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                isSigningIn = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isSigningIn = false
                isSoftNotice = false
                errorMessage = msg
            },
            onAuthCancelled = {
                isSigningIn = false
                isSoftNotice = true
                errorMessage = "Sign-in was not completed. Tap Continue with Google to try again."
            },
            onAuthSuccessWithUser = { user ->
                isSigningIn = false
                isSoftNotice = false
                errorMessage = null
                onAuthSuccessWithUser(user)
            }
        )
    }

    BreathingAmbientBackdrop(
        primaryGlow = activeSlide.accent,
        secondaryGlow = TacticalCyberSanctuary.SapphireCalm
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            val isWide = maxWidth >= 720.dp
            val isCompactHeight = maxHeight < 700.dp

            if (isWide) {
                // Balanced 2-column Tactical Command layout for tablets, foldables & desktop
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1040.dp)
                        .align(Alignment.Center)
                        .padding(horizontal = 32.dp, vertical = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.15f)
                            .staggeredEntrance(index = 1),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ShowcaseHeaderStrip(activeSlide = activeSlide, isDark = isDark)
                        TacticalShowcaseCarousel(
                            slides = slides,
                            pagerState = pagerState,
                            heroHeight = 270.dp
                        )
                        CompactCarouselDots(
                            slides = slides,
                            current = pagerState.currentPage,
                            onSelect = { idx ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            }
                        )
                    }

                    GlassSanctuaryCard(
                        modifier = Modifier
                            .weight(0.85f)
                            .staggeredEntrance(index = 0),
                        accentColor = activeSlide.accent,
                        cornerRadius = 28.dp,
                        fillAlpha = 0.80f
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 28.dp)
                                .animateContentSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            AuthBrandHeader(tagline = strings.tagline, accent = activeSlide.accent, isDark = isDark)
                            AuthTrustMatrix()
                            errorMessage?.let { msg ->
                                AuthNoticeBanner(message = msg, isSoft = isSoftNotice)
                            }
                            GoogleSignInCta(
                                isBusy = isSigningIn,
                                isCheckingSession = isCheckingAuto && !isSigningIn,
                                label = if (isSigningIn) strings.authSigningIn else "Continue with Google",
                                accent = activeSlide.accent,
                                onClick = onSignInClick
                            )
                            AuthPrivacyFootnote()
                        }
                    }
                }
            } else {
                // Single-viewport flagship mobile layout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 468.dp)
                        .align(Alignment.Center)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 18.dp, vertical = if (isCompactHeight) 10.dp else 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    AuthBrandHeader(
                        tagline = strings.tagline,
                        accent = activeSlide.accent,
                        isDark = isDark,
                        compact = isCompactHeight,
                        modifier = Modifier.staggeredEntrance(index = 0)
                    )

                    Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 16.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .staggeredEntrance(index = 1),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ShowcaseHeaderStrip(activeSlide = activeSlide, isDark = isDark)
                        TacticalShowcaseCarousel(
                            slides = slides,
                            pagerState = pagerState,
                            heroHeight = if (isCompactHeight) 152.dp else 198.dp
                        )
                        CompactCarouselDots(
                            slides = slides,
                            current = pagerState.currentPage,
                            onSelect = { idx ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f, fill = true).height(if (isCompactHeight) 12.dp else 18.dp))

                    GlassSanctuaryCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .staggeredEntrance(index = 2),
                        accentColor = activeSlide.accent,
                        cornerRadius = 26.dp,
                        fillAlpha = 0.82f
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                                .animateContentSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AuthTrustMatrix()
                            errorMessage?.let { msg ->
                                AuthNoticeBanner(message = msg, isSoft = isSoftNotice)
                            }
                            GoogleSignInCta(
                                isBusy = isSigningIn,
                                isCheckingSession = isCheckingAuto && !isSigningIn,
                                label = if (isSigningIn) strings.authSigningIn else "Continue with Google",
                                accent = activeSlide.accent,
                                onClick = onSignInClick
                            )
                            AuthPrivacyFootnote()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthBrandHeader(
    tagline: String,
    accent: Color,
    isDark: Boolean,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.testTag("auth_shield_logo")
        ) {
            BreathingShieldOrb(
                mood = SanctuaryMood.SHIELD,
                isThreatAlert = false,
                shieldActive = true,
                size = if (compact) 74.dp else 88.dp
            )
            Image(
                painter = painterResource(id = R.drawable.img_soldier_logo_gold),
                contentDescription = "SOLDIER Golden Era logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(if (compact) 42.dp else 50.dp)
                    .clip(CircleShape)
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            listOf(TacticalCyberSanctuary.ElectricCyan, TacticalCyberSanctuary.SoftGold)
                        ),
                        shape = CircleShape
                    )
            )
        }

        Text(
            text = "SOLDIER",
            style = (if (compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge).copy(
                fontWeight = FontWeight.Black,
                letterSpacing = 6.sp
            ),
            color = if (isDark) Color(0xFFF1F5F9) else MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(
                    if (isDark) TacticalCyberSanctuary.SlateGlass.copy(alpha = 0.72f)
                    else accent.copy(alpha = 0.10f)
                )
                .border(1.dp, accent.copy(alpha = 0.36f), RoundedCornerShape(999.dp))
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = tagline.ifBlank { "Unstoppable Soul" },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                ),
                color = if (isDark) TacticalCyberSanctuary.SoftGold else accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ShowcaseHeaderStrip(activeSlide: ShowcaseSlide, isDark: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "ECOSYSTEM SHOWCASE",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp
            ),
            color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = activeSlide.metricPill,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp
            ),
            color = activeSlide.accent
        )
    }
}

@Composable
private fun TacticalShowcaseCarousel(
    slides: List<ShowcaseSlide>,
    pagerState: PagerState,
    heroHeight: Dp
) {
    val isDark = HikmatixThemeState.isDark
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxWidth(),
        pageSpacing = 12.dp,
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) { page ->
        val slide = slides[page]
        val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
        val scale = (1f - pageOffset * 0.055f).coerceIn(0.92f, 1f)
        val alpha = (1f - pageOffset * 0.25f).coerceIn(0.72f, 1f)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                },
            shape = RoundedCornerShape(24.dp),
            color = if (isDark) TacticalCyberSanctuary.SlateGlass.copy(alpha = 0.86f) else Color.White,
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        slide.accent.copy(alpha = 0.65f),
                        Color.White.copy(alpha = if (isDark) 0.08f else 0.3f),
                        slide.accent.copy(alpha = 0.24f)
                    )
                )
            )
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight)
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                ) {
                    Image(
                        painter = painterResource(id = slide.imageRes),
                        contentDescription = slide.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF0A0E17).copy(alpha = 0.14f),
                                        Color(0xFF0A0E17).copy(alpha = 0.28f),
                                        Color(0xFF0A0E17).copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )
                    // Top-right slide index pill
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF0A0E17).copy(alpha = 0.68f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Text(
                            text = "${page + 1} / ${slides.size}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    // Bottom-left feature badge
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp),
                        shape = RoundedCornerShape(999.dp),
                        color = slide.accent.copy(alpha = 0.94f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = slide.icon,
                                contentDescription = null,
                                tint = Color(0xFF071018),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = slide.badge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = Color(0xFF071018),
                                maxLines = 1
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isDark) Color(0xFFF1F5F9) else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = slide.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactCarouselDots(
    slides: List<ShowcaseSlide>,
    current: Int,
    onSelect: (Int) -> Unit
) {
    val isDark = HikmatixThemeState.isDark
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        slides.forEachIndexed { idx, slide ->
            val active = idx == current
            val dotWidth by animateDpAsState(
                targetValue = if (active) 24.dp else 7.dp,
                animationSpec = tween(220),
                label = "auth_dot_width"
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onSelect(idx) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(dotWidth)
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) slide.accent
                            else if (isDark) Color.White.copy(alpha = 0.22f)
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuthTrustMatrix() {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        TrustPill(icon = Icons.Rounded.VerifiedUser, label = "Offline-First", tint = TacticalCyberSanctuary.SanctuaryEmerald)
        TrustPill(icon = Icons.Rounded.Bolt, label = "15 AI Engines", tint = TacticalCyberSanctuary.ElectricCyan)
        TrustPill(icon = Icons.Rounded.Lock, label = "Zero Ads", tint = TacticalCyberSanctuary.SoftGold)
        TrustPill(icon = Icons.Rounded.Alarm, label = "Focus & Prayer", tint = TacticalCyberSanctuary.SapphireCalm)
    }
}

@Composable
private fun TrustPill(icon: ImageVector, label: String, tint: Color) {
    val isDark = HikmatixThemeState.isDark
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (isDark) tint.copy(alpha = 0.12f)
                else tint.copy(alpha = 0.10f)
            )
            .border(1.dp, tint.copy(alpha = 0.30f), RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (isDark) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun AuthNoticeBanner(message: String, isSoft: Boolean) {
    val isDark = HikmatixThemeState.isDark
    val accent = if (isSoft) TacticalCyberSanctuary.TacticalAmber else TacticalCyberSanctuary.CrimsonAlert
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("auth_error_banner"),
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        SelectionContainer {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = if (isDark) Color(0xFFF1F5F9) else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GoogleSignInCta(
    isBusy: Boolean,
    isCheckingSession: Boolean,
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    val interactionEnabled = !isBusy
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = accent.copy(alpha = 0.42f),
                spotColor = accent.copy(alpha = 0.42f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        TacticalCyberSanctuary.SanctuaryEmerald,
                        TacticalCyberSanctuary.ElectricCyan
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
            .springPressBounce(
                enabled = interactionEnabled,
                pressedScale = 0.96f,
                fireHapticOnClick = false,
                onClick = if (interactionEnabled) onClick else null
            )
            .testTag("google_sign_in_button"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            if (isBusy || isCheckingSession) {
                CircularProgressIndicator(
                    color = Color(0xFF041418),
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
            } else {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF06161C),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "G",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = TacticalCyberSanctuary.ElectricCyan
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            }
            Text(
                text = if (isCheckingSession && !isBusy) "Checking session…" else label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.3.sp
                ),
                color = Color(0xFF041418),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AuthPrivacyFootnote() {
    val isDark = HikmatixThemeState.isDark
    Text(
        text = "Android • iOS • Desktop  •  Private, encrypted & offline-first",
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
        color = if (isDark) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 2
    )
}
