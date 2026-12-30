package com.example.ui.auth

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.GoldCrest
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.PureWhite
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
    val accent: Color
)

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onAuthSuccessWithUser: (FirebaseUser) -> Unit = { onAuthSuccess() }
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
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
                imageRes = R.drawable.img_auth_campus_control,
                badge = "UNSTOPPABLE SOUL",
                title = "Courses, Live & Local Scholars",
                subtitle = "YouTube video courses, live classes, and direct Call or WhatsApp access to verified local scholars.",
                icon = Icons.Rounded.AutoAwesome,
                accent = DeepEmerald
            ),
            ShowcaseSlide(
                imageRes = R.drawable.img_auth_hero_showcase,
                badge = "SENTINEL SHIELD PRO",
                title = "Total Protection & Digital Control",
                subtitle = "Block harmful domains, distracting apps, Shorts & Reels, and unauthorized uninstalls offline.",
                icon = Icons.Rounded.Security,
                accent = GuardGreen
            ),
            ShowcaseSlide(
                imageRes = R.drawable.img_auth_focus_study,
                badge = "OFFLINE EXAM OS",
                title = "Exam Engine & Campus Tools",
                subtitle = "Run offline digital exams, AES-256 QR pairing, merit PDFs, and institution policies anywhere.",
                icon = Icons.Rounded.MenuBook,
                accent = Color(0xFF0EA5E9)
            ),
            ShowcaseSlide(
                imageRes = R.drawable.img_auth_focus_study,
                badge = "DISCIPLINE & ROUTINE",
                title = "Deep Focus & Smart Alarm",
                subtitle = "Custom focus timers, Math/QR wake-up alarms, YouTube Study Mode, and screen-time insights.",
                icon = Icons.Rounded.Alarm,
                accent = AmberGold
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { slides.size })
    LaunchedEffect(pagerState, isSigningIn, errorMessage) {
        if (isSigningIn || errorMessage != null) return@LaunchedEffect
        while (true) {
            delay(4400L)
            if (!pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage(
                    page = (pagerState.currentPage + 1) % slides.size,
                    animationSpec = tween(durationMillis = 420)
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

    // Subtle branded backdrop matching app theme (eliminates harsh black flash when intro fades out)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        cs.background,
                        cs.surfaceVariant.copy(alpha = 0.25f),
                        cs.background
                    )
                )
            )
            .safeDrawingPadding()
    ) {
        val isWide = maxWidth >= 720.dp
        val isCompactHeight = maxHeight < 680.dp

        if (isWide) {
            // Balanced 2-column layout for tablets, foldables & landscape screens
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 980.dp)
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp, vertical = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1.1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CompactShowcaseCarousel(
                        slides = slides,
                        pagerState = pagerState,
                        heroHeight = 250.dp
                    )
                    CompactCarouselDots(
                        count = slides.size,
                        current = pagerState.currentPage,
                        onSelect = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } }
                    )
                }

                Surface(
                    modifier = Modifier.weight(0.9f),
                    shape = RoundedCornerShape(28.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        AuthBrandHeader(tagline = strings.tagline)
                        AuthTrustRow()
                        errorMessage?.let { msg ->
                            AuthNoticeBanner(message = msg, isSoft = isSoftNotice)
                        }
                        GoogleSignInCta(
                            isBusy = isSigningIn,
                            isCheckingSession = isCheckingAuto && !isSigningIn,
                            label = if (isSigningIn) strings.authSigningIn else "Continue with Google",
                            onClick = onSignInClick
                        )
                        AuthPrivacyFootnote()
                    }
                }
            }
        } else {
            // Crisp single-viewport mobile layout (no sprawling stack or awkward scrolling)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 460.dp)
                    .align(Alignment.Center)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = if (isCompactHeight) 14.dp else 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                AuthBrandHeader(
                    tagline = strings.tagline,
                    compact = isCompactHeight
                )

                Spacer(modifier = Modifier.height(if (isCompactHeight) 14.dp else 22.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactShowcaseCarousel(
                        slides = slides,
                        pagerState = pagerState,
                        heroHeight = if (isCompactHeight) 136.dp else 172.dp
                    )
                    CompactCarouselDots(
                        count = slides.size,
                        current = pagerState.currentPage,
                        onSelect = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } }
                    )
                }

                Spacer(modifier = Modifier.weight(1f, fill = true).height(if (isCompactHeight) 16.dp else 24.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                            .animateContentSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AuthTrustRow()
                        errorMessage?.let { msg ->
                            AuthNoticeBanner(message = msg, isSoft = isSoftNotice)
                        }
                        GoogleSignInCta(
                            isBusy = isSigningIn,
                            isCheckingSession = isCheckingAuto && !isSigningIn,
                            label = if (isSigningIn) strings.authSigningIn else "Continue with Google",
                            onClick = onSignInClick
                        )
                        AuthPrivacyFootnote()
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthBrandHeader(
    tagline: String,
    compact: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 52.dp else 62.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF064E3B), DeepEmerald, Color(0xFF042F2E))
                    )
                )
                .testTag("auth_shield_logo"),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_soldier_logo_gold),
                contentDescription = "SOLDIER Golden Era logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(if (compact) 16.dp else 19.dp))
            )
        }
        Text(
            text = "SOLDIER",
            style = (if (compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge).copy(
                fontWeight = FontWeight.Black,
                letterSpacing = 4.sp
            ),
            color = cs.onBackground,
            textAlign = TextAlign.Center
        )
        Text(
            text = tagline.ifBlank { "Unstoppable Soul." },
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            ),
            color = DeepEmerald,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CompactShowcaseCarousel(
    slides: List<ShowcaseSlide>,
    pagerState: PagerState,
    heroHeight: Dp
) {
    val cs = MaterialTheme.colorScheme
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxWidth(),
        pageSpacing = 12.dp
    ) { page ->
        val slide = slides[page]
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, slide.accent.copy(alpha = 0.28f))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight)
                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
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
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.18f),
                                        Color.Black.copy(alpha = 0.68f)
                                    )
                                )
                            )
                    )
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp),
                        shape = RoundedCornerShape(999.dp),
                        color = slide.accent.copy(alpha = 0.92f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = slide.icon,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = slide.badge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = PureWhite,
                                maxLines = 1
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = slide.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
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
    count: Int,
    current: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { idx ->
            val active = idx == current
            val dotWidth by animateDpAsState(
                targetValue = if (active) 22.dp else 7.dp,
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
                            if (active) DeepEmerald else MaterialTheme.colorScheme.outlineVariant
                        )
                )
            }
        }
    }
}

@Composable
private fun AuthTrustRow() {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TrustChip(icon = Icons.Rounded.VerifiedUser, label = "Offline Guard", tint = GuardGreen)
        TrustChip(icon = Icons.Rounded.School, label = "Live & Courses", tint = DeepEmerald)
        TrustChip(icon = Icons.Rounded.Lock, label = "Zero Ads", tint = cs.primary)
    }
}

@Composable
private fun TrustChip(icon: ImageVector, label: String, tint: Color) {
    val cs = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = cs.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun AuthNoticeBanner(message: String, isSoft: Boolean) {
    val cs = MaterialTheme.colorScheme
    val accent = if (isSoft) AmberGold else cs.error
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("auth_error_banner"),
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        SelectionContainer {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurface,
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
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = !isBusy,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = DeepEmerald,
            contentColor = PureWhite
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("google_sign_in_button")
    ) {
        if (isBusy || isCheckingSession) {
            CircularProgressIndicator(
                color = PureWhite,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
        } else {
            Surface(
                shape = CircleShape,
                color = PureWhite,
                modifier = Modifier.size(26.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "G",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = DeepEmerald
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(
            text = if (isCheckingSession && !isBusy) "Checking session…" else label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AuthPrivacyFootnote() {
    val cs = MaterialTheme.colorScheme
    Text(
        text = "Android • iOS • Desktop  •  Encrypted & private by design",
        style = MaterialTheme.typography.labelSmall,
        color = cs.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 2
    )
}
