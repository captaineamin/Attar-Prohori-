package com.example.ui.auth

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldSoft
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldLightBg
import com.example.ui.theme.GoldCrest
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class ShowcaseSlide(
    val shortTab: String,
    val imageRes: Int,
    val badge: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentTint: Color,
    val pills: List<String>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onAuthSuccessWithUser: (FirebaseUser) -> Unit = { onAuthSuccess() }
) {
    val context = LocalContext.current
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
        // Safety timeout so older, offline, or non-GMS devices never stay stuck on a loading gate.
        delay(1_800L)
        isCheckingAuto = false
    }

    LaunchedEffect(errorMessage, isCheckingAuto, isSigningIn) {
        if (errorMessage != null && !isCheckingAuto && !isSigningIn) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    if (isCheckingAuto) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF040D10))
                .testTag("seamless_auth_gate"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(
                    color = GoldCrest,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = com.example.i18n.LocalAppStrings.current.authPreparing,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }
        return
    }

    val slides = remember {
        listOf(
            ShowcaseSlide(
                shortTab = "Shield Pro",
                imageRes = R.drawable.img_auth_hero_showcase,
                badge = "CYBERSECURITY & ZERO-DAY AI",
                title = "Sentinel Shield Pro & XDR",
                subtitle = "On-device Welford behavioral AI, Trie DNS sinkhole, zero-click URL & file sandbox, EXIF scrubber, 30s clipboard wipe, and Wi-Fi LAN guard.",
                icon = Icons.Rounded.Security,
                accentTint = Color(0xFF10B981),
                pills = listOf("Zero-Day AI", "Trie DNS", "File Sandbox", "EXIF Scrubber", "LAN Guard")
            ),
            ShowcaseSlide(
                shortTab = "Exam OS",
                imageRes = R.drawable.img_auth_focus_study,
                badge = "100% OFFLINE B2B EXAM ENGINE",
                title = "SOLDIER Exam OS",
                subtitle = "Run digital exams in schools, colleges & coaching centers with zero internet — AutoMap, adaptive templates, AES-256 QR pairing & instant merit PDF.",
                icon = Icons.Rounded.MenuBook,
                accentTint = Color(0xFF38BDF8),
                pills = listOf("100% Offline", "AutoMap", "ATLE Templates", "AES-256 QR", "Merit PDF")
            ),
            ShowcaseSlide(
                shortTab = "Self-Control",
                imageRes = R.drawable.img_auth_hero_showcase,
                badge = "SHIELD & SELF-CONTROL",
                title = "Total Digital Discipline",
                subtitle = "Automatically block harmful domains, distracting apps, Reels & Shorts, visual triggers, and unauthorized uninstalls — even offline.",
                icon = Icons.Rounded.Shield,
                accentTint = Color(0xFF10B981),
                pills = listOf("App Block", "Reels Guard", "Visual Shield", "Uninstall Lock")
            ),
            ShowcaseSlide(
                shortTab = "Focus & Alarm",
                imageRes = R.drawable.img_auth_focus_study,
                badge = "FOCUS, ALARM & ANALYTICS",
                title = "Deep Focus & Smart Alarm",
                subtitle = "Custom Sanctuary timers, Math/QR wake-up alarms, YouTube Study Mode, and live screen-time & productivity infographics.",
                icon = Icons.Rounded.Alarm,
                accentTint = Color(0xFFE7BC62),
                pills = listOf("Focus Room", "Math/QR Alarm", "YouTube Study", "Usage Analytics")
            ),
            ShowcaseSlide(
                shortTab = "Campus & Hope",
                imageRes = R.drawable.img_auth_campus_control,
                badge = "INSTITUTIONS, FAMILY & WELLNESS",
                title = "Campus, Parent & Wellness",
                subtitle = "School/Madrasa admin policy locks, night curfew, parental controls, offline Hope & Motivation library, and daily discipline streaks.",
                icon = Icons.Rounded.School,
                accentTint = Color(0xFF34D399),
                pills = listOf("Campus Admin", "Parent Mode", "Night Curfew", "Hope Center")
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { slides.size })
    // Pause auto-scroll during sign-in, when showing an error/notice, or while the user is swiping
    LaunchedEffect(pagerState, isSigningIn, errorMessage) {
        if (isSigningIn || errorMessage != null) return@LaunchedEffect
        while (true) {
            delay(4600L)
            if (!pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage(
                    page = (pagerState.currentPage + 1) % slides.size,
                    animationSpec = tween(durationMillis = 480)
                )
            }
        }
    }

    val onSignInClick: () -> Unit = {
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
                errorMessage = "Sign-in was not completed. Please tap Continue with Google to try again."
            },
            onAuthSuccessWithUser = { user ->
                isSigningIn = false
                isSoftNotice = false
                errorMessage = null
                onAuthSuccessWithUser(user)
            }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite)
            .safeDrawingPadding()
    ) {
        val isWideScreen = maxWidth >= 720.dp

        if (isWideScreen) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1140.dp)
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.15f)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PillarSelectorStrip(slides = slides, pagerState = pagerState, scope = scope)
                    ShowcaseCarouselCard(
                        slides = slides,
                        pagerState = pagerState,
                        scope = scope,
                        heroHeight = 250.dp
                    )
                    PlatformSupportStrip()
                }

                Column(
                    modifier = Modifier
                        .weight(0.85f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    BrandHeaderRow()
                    AllModulesHighlightCard(
                        slides = slides,
                        activeIndex = pagerState.currentPage,
                        onSelectSlide = { idx ->
                            scope.launch {
                                pagerState.animateScrollToPage(idx, animationSpec = tween(360))
                            }
                        }
                    )
                    TrustSummaryStrip()
                    ErrorBannerIfPresent(errorMessage = errorMessage, isSoftNotice = isSoftNotice)
                    GoogleSignInButton(
                        isSigningIn = isSigningIn,
                        hasError = errorMessage != null,
                        onClick = onSignInClick
                    )
                    SignInPrivacyFootnote()
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .verticalScroll(scrollState),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BrandHeaderRow()
                    PlatformSupportStrip()
                    PillarSelectorStrip(slides = slides, pagerState = pagerState, scope = scope)
                    ShowcaseCarouselCard(
                        slides = slides,
                        pagerState = pagerState,
                        scope = scope,
                        heroHeight = 200.dp
                    )
                    AllModulesCompactSummary()
                    TrustSummaryStrip()
                    ErrorBannerIfPresent(errorMessage = errorMessage, isSoftNotice = isSoftNotice)
                    GoogleSignInButton(
                        isSigningIn = isSigningIn,
                        hasError = errorMessage != null,
                        onClick = onSignInClick
                    )
                    SignInPrivacyFootnote()
                }
            }
        }
    }
}

@Composable
private fun BrandHeaderRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF072A23),
            border = BorderStroke(1.2.dp, Color(0xFFE6B95C).copy(alpha = 0.78f)),
            modifier = Modifier
                .size(48.dp)
                .testTag("auth_shield_logo")
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_attar_logo_v2),
                contentDescription = "SOLDIER Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = com.example.i18n.LocalAppStrings.current.appName,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.6.sp
                ),
                color = InkPrimary
            )
            Text(
                text = "Protect. Focus. Learn. — Offline & Zero-Day Ready",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 0.25.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = DeepEmerald
            )
        }
    }
}

@Composable
private fun PlatformSupportStrip() {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = EmeraldLightBg,
        border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.24f)),
        modifier = Modifier.testTag("soldier_platform_badge")
    ) {
        Text(
            text = "ANDROID  •  iOS  •  macOS  •  WINDOWS  •  LINUX",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.9.sp
            ),
            color = DeepEmerald,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun PillarSelectorStrip(
    slides: List<ShowcaseSlide>,
    pagerState: PagerState,
    scope: CoroutineScope
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        slides.forEachIndexed { index, slide ->
            val selected = pagerState.currentPage == index
            Surface(
                onClick = {
                    scope.launch {
                        pagerState.animateScrollToPage(
                            page = index,
                            animationSpec = tween(durationMillis = 360)
                        )
                    }
                },
                shape = RoundedCornerShape(999.dp),
                color = if (selected) DeepEmerald else SurfaceSoft,
                border = BorderStroke(
                    1.dp,
                    if (selected) GoldCrest.copy(alpha = 0.72f) else BorderLight
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(48.dp)
                    .testTag("auth_pillar_chip_$index")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = slide.icon,
                        contentDescription = slide.shortTab,
                        tint = if (selected) GoldCrest else DeepEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = slide.shortTab,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = if (selected) PureWhite else InkPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShowcaseCarouselCard(
    slides: List<ShowcaseSlide>,
    pagerState: PagerState,
    scope: CoroutineScope,
    heroHeight: androidx.compose.ui.unit.Dp
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
            ) { page ->
                val slide = slides[page]
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(heroHeight)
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
                                        listOf(
                                            Color.Black.copy(alpha = 0.28f),
                                            Color.Black.copy(alpha = 0.08f),
                                            Color(0xDE041511)
                                        )
                                    )
                                )
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xD0061813),
                            border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.68f)),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = slide.icon,
                                    contentDescription = null,
                                    tint = GoldCrest,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = slide.badge,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    color = GoldCrest
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xB8061813),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "${page + 1} / ${slides.size}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }

                        Text(
                            text = slide.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = slide.subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = InkSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            slide.pills.forEach { pill ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = EmeraldLightBg,
                                    border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.22f))
                                ) {
                                    Text(
                                        text = pill,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = DeepEmerald,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Smooth Clickable Carousel Indicator Dots (48dp touch targets)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(slides.size) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable {
                                scope.launch {
                                    pagerState.animateScrollToPage(
                                        page = index,
                                        animationSpec = tween(durationMillis = 360)
                                    )
                                }
                            }
                            .padding(horizontal = 5.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(if (selected) 24.dp else 7.dp)
                                .animateContentSize()
                                .clip(CircleShape)
                                .background(if (selected) DeepEmerald else InkSecondary.copy(alpha = 0.30f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AllModulesHighlightCard(
    slides: List<ShowcaseSlide>,
    activeIndex: Int,
    onSelectSlide: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceSoft,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "EVERYTHING INCLUDED IN SOLDIER",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    fontSize = 10.sp
                ),
                color = DeepEmerald
            )
            slides.forEachIndexed { idx, slide ->
                val isSelected = idx == activeIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) EmeraldLightBg else Color.Transparent)
                        .clickable { onSelectSlide(idx) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = slide.icon,
                        contentDescription = null,
                        tint = DeepEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = slide.title,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = slide.pills.joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (isSelected) DeepEmerald else GuardGreen.copy(alpha = 0.5f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AllModulesCompactSummary() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "ALL-IN-ONE SECURITY & EDUCATION SUITE",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp
                ),
                color = DeepEmerald
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SuiteBullet("Sentinel Shield Pro")
                SuiteBullet("SOLDIER Exam OS")
                SuiteBullet("Zero-Day AI Firewall")
                SuiteBullet("Focus & Smart Alarm")
                SuiteBullet("Campus & Parent Lock")
                SuiteBullet("Hope & Wellness")
            }
        }
    }
}

@Composable
private fun SuiteBullet(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = GuardGreen,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = InkPrimary
        )
    }
}

@Composable
private fun TrustSummaryStrip() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceSoft,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            QuickTrustBadge(Icons.Rounded.VerifiedUser, "Offline Guard", GuardGreen)
            QuickTrustBadge(Icons.Rounded.BarChart, "Live Analytics", NeonBlueSoft)
            QuickTrustBadge(Icons.Rounded.AutoAwesome, "Zero Ads", GoldCrest)
        }
    }
}

@Composable
private fun ErrorBannerIfPresent(
    errorMessage: String?,
    isSoftNotice: Boolean
) {
    if (errorMessage != null) {
        val bannerBg = if (isSoftNotice) AmberGoldSoft else AlertRedBg
        val bannerBorder = if (isSoftNotice) AmberGold.copy(alpha = 0.45f) else AlertRed.copy(alpha = 0.35f)
        val bannerText = if (isSoftNotice) InkPrimary else AlertRed
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_error_banner"),
            shape = RoundedCornerShape(14.dp),
            color = bannerBg,
            border = BorderStroke(1.dp, bannerBorder)
        ) {
            SelectionContainer {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = bannerText,
                    modifier = Modifier.padding(12.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun GoogleSignInButton(
    isSigningIn: Boolean,
    hasError: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = !isSigningIn,
        colors = ButtonDefaults.buttonColors(
            containerColor = DeepEmerald,
            contentColor = PureWhite,
            disabledContainerColor = DeepEmerald.copy(alpha = 0.72f),
            disabledContentColor = PureWhite
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("google_sign_in_button")
    ) {
        if (isSigningIn) {
            CircularProgressIndicator(
                color = GoldCrest,
                strokeWidth = 2.4.dp,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = com.example.i18n.LocalAppStrings.current.authSigningIn,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = GoldCrest,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (hasError) "Try Google Sign-In Again" else "Continue with Google",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SignInPrivacyFootnote() {
    Text(
        text = "Your shields, Exam OS workspaces, campus policies, and focus schedules sync securely to your Google account.",
        style = MaterialTheme.typography.bodySmall,
        color = InkSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 8.dp)
    )
}

@Composable
private fun QuickTrustBadge(icon: ImageVector, label: String, accent: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = InkPrimary
        )
    }
}
