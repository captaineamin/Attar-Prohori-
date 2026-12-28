package com.example.ui.auth

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.School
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.selection.SelectionContainer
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class ShowcaseSlide(
    val imageRes: Int,
    val badge: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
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
                .background(Color(0xFF05080E))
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
                imageRes = R.drawable.img_auth_hero_showcase,
                badge = "SHIELD & SELF-CONTROL",
                title = "Total Digital Discipline",
                subtitle = "Block harmful sites, distracting apps, Reels & Shorts automatically — even offline.",
                icon = Icons.Rounded.Shield,
                pills = listOf("App Block", "DNS Shield", "Reels Guard", "Uninstall Lock")
            ),
            ShowcaseSlide(
                imageRes = R.drawable.img_auth_focus_study,
                badge = "FOCUS, ALARM & ANALYTICS",
                title = "Deep Focus & Smart Alarm",
                subtitle = "Custom Sanctuary timers, optional Math/QR alarms, YouTube Study Mode & live infographics.",
                icon = Icons.Rounded.Alarm,
                pills = listOf("Focus Room", "Smart Alarm", "YouTube Study", "Usage Analytics")
            ),
            ShowcaseSlide(
                imageRes = R.drawable.img_auth_campus_control,
                badge = "CAMPUS, FAMILY & SOLDIER",
                title = "Built for You & Institutions",
                subtitle = "School/College admin control, Parental Lock & SOLDIER custom timer/schedule & prayer guard.",
                icon = Icons.Rounded.School,
                pills = listOf("Campus Control", "Parent Mode", "SOLDIER Timer", "5-Waqt QR")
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite)
            .safeDrawingPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth()
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact Brand Row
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
                            letterSpacing = 2.4.sp
                        ),
                        color = InkPrimary
                    )
                    Text(
                        text = com.example.i18n.LocalAppStrings.current.authTagline,
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.4.sp),
                        color = DeepEmerald
                    )
                }
            }

            // Subtle Startup Contest Edition Pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = EmeraldLightBg,
                border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.5f)),
                modifier = Modifier.testTag("contest_edition_badge")
            ) {
                Text(
                    text = "STARTUP CONTEST EDITION • ALL FEATURES UNLOCKED",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp
                    ),
                    color = DeepEmerald,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            // World-Class Swipeable Visual Showcase Carousel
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
                                    .height(210.dp)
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
                                                    Color.Black.copy(alpha = 0.25f),
                                                    Color.Transparent,
                                                    Color(0xCC061611)
                                                )
                                            )
                                        )
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xBF061611),
                                    border = BorderStroke(1.dp, GoldCrest.copy(alpha = 0.65f)),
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
                                    .padding(horizontal = 6.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(7.dp)
                                        .width(if (selected) 24.dp else 7.dp)
                                        .animateContentSize()
                                        .clip(CircleShape)
                                        .background(if (selected) DeepEmerald else InkSecondary.copy(alpha = 0.32f))
                                )
                            }
                        }
                    }
                }
            }

            // What's Included vs Zero Distractions Summary Strip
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
                    QuickTrustBadge(Icons.Rounded.AutoAwesome, "No Ads / Spam", GoldCrest)
                }
            }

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
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            color = bannerText,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // High-Contrast Google Sign-In CTA (keeps screen mounted so Credential Manager never flashes black)
            Button(
                onClick = {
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
                },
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
                        text = if (errorMessage != null) "Try Google Sign-In Again" else "Continue with Google",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = "Your locks, campus policies, and schedules sync securely to your Google account.",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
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
