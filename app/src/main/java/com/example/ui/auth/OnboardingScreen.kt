package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attarprohori.shared.GlobalLanguageCatalog
import com.example.data.local.AppReligion
import com.example.data.local.CountryStudyCatalog
import com.example.i18n.AppLanguagePreferences
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.LocaleFlagHelper
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite

/**
 * Clean 3-Step Post-Sign-In Onboarding (NO College/School/Exam Prep step!):
 * 1. Faith Selection
 * 2. Country Selection WITH crisp Unicode flag emojis & instant search
 * 3. Language Selection (LAST) — all 15 offline packs with flags & live preview
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialReligion: AppReligion,
    initialCountryCode: String,
    initialStudyGroup: String = "",
    initialLanguageCode: String = LocalAppLanguage.current,
    onLanguageSelected: ((String) -> Unit)? = null,
    onCompleteOnboarding: (
        religion: AppReligion,
        countryCode: String,
        countryName: String,
        studyGroup: String
    ) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var step by remember { mutableIntStateOf(1) }
    var selectedReligion by remember { mutableStateOf(initialReligion) }
    var selectedCountry by remember {
        mutableStateOf(CountryStudyCatalog.presetForCode(initialCountryCode))
    }
    var selectedLanguage by remember {
        mutableStateOf(GlobalLanguageCatalog.normalizeCode(initialLanguageCode))
    }
    var countrySearchQuery by remember { mutableStateOf("") }
    var langSearchQuery by remember { mutableStateOf("") }

    BackHandler(enabled = step > 1) {
        step -= 1
    }

    val filteredCountries = remember(countrySearchQuery) {
        CountryStudyCatalog.searchCountries(countrySearchQuery)
    }
    val filteredLanguages = remember(langSearchQuery) {
        GlobalLanguageCatalog.search(langSearchQuery)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = step / 3f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "onboardingProgress"
    )

    val stepAccent = when (step) {
        1 -> DeepEmerald
        2 -> NeonBlueSoft
        else -> GuardGreen
    }

    val cs = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(DeepEmerald.copy(alpha = 0.08f), Color.Transparent),
                        center = Offset(size.width * 0.14f, size.height * 0.1f),
                        radius = size.width * 0.7f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonBlue.copy(alpha = 0.07f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.88f),
                        radius = size.width * 0.7f
                    )
                )
            }
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedVisibility(
                        visible = step > 1,
                        enter = fadeIn(tween(180)) + expandHorizontally(),
                        exit = fadeOut(tween(140)) + shrinkHorizontally()
                    ) {
                        IconButton(
                            onClick = { step -= 1 },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.back,
                                tint = cs.onBackground
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = stepAccent.copy(alpha = 0.14f)
                    ) {
                        Icon(
                            imageVector = when (step) {
                                1 -> Icons.Rounded.AutoStories
                                2 -> Icons.Rounded.LocationOn
                                else -> Icons.Rounded.Language
                            },
                            contentDescription = null,
                            tint = stepAccent,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.size(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SOLDIER • $step / 3",
                            style = MaterialTheme.typography.labelLarge.copy(
                                letterSpacing = 0.8.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = stepAccent
                        )
                        Text(
                            text = when (step) {
                                1 -> strings.onboardingFaithTitle
                                2 -> strings.onboardingCountryTitle
                                else -> strings.onboardingLangTitle
                            },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = cs.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Segmented 3-Step Pills: Faith -> Country -> Language (LAST)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OnboardingStepPill(
                        stepNumber = 1,
                        title = strings.onboardingStepFaith,
                        isCompleted = step > 1,
                        isCurrent = step == 1,
                        accent = DeepEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    OnboardingStepPill(
                        stepNumber = 2,
                        title = strings.onboardingStepCountry,
                        isCompleted = step > 2,
                        isCurrent = step == 2,
                        accent = NeonBlueSoft,
                        modifier = Modifier.weight(1f)
                    )
                    OnboardingStepPill(
                        stepNumber = 3,
                        title = strings.onboardingStepLanguage,
                        isCompleted = false,
                        isCurrent = step == 3,
                        accent = GuardGreen,
                        modifier = Modifier.weight(1f)
                    )
                }

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = stepAccent,
                    trackColor = cs.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )

                // Step Content
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState > initialState
                        (slideInHorizontally { w -> if (forward) w / 4 else -w / 4 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally { w -> if (forward) -w / 4 else w / 4 } + fadeOut(tween(150))) using
                            SizeTransform(clip = false)
                    },
                    label = "onboardingStepBody"
                ) { activeStep ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        when (activeStep) {
                            1 -> {
                                Text(
                                    text = strings.onboardingFaithSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant
                                )
                                AppReligion.entries.forEach { religion ->
                                    FaithOptionCard(
                                        religion = religion,
                                        selected = selectedReligion == religion,
                                        onClick = { selectedReligion = religion }
                                    )
                                }
                            }

                            2 -> {
                                Text(
                                    text = strings.onboardingCountrySubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant
                                )

                                // Selected Country Preview Banner
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = NeonBlueSoft.copy(alpha = 0.09f),
                                    border = BorderStroke(1.2.dp, NeonBlueSoft.copy(alpha = 0.4f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = LocaleFlagHelper.countryCodeToFlagEmoji(selectedCountry.countryCode),
                                            fontSize = 28.sp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = selectedCountry.countryName,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = cs.onSurface
                                            )
                                            Text(
                                                text = selectedCountry.countryCode,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NeonBlueSoft
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = strings.activeLabel,
                                            tint = NeonBlueSoft
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = countrySearchQuery,
                                    onValueChange = { countrySearchQuery = it },
                                    placeholder = { Text(strings.onboardingCountrySearch) },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (countrySearchQuery.isNotEmpty()) {
                                            IconButton(onClick = { countrySearchQuery = "" }) {
                                                Icon(Icons.Rounded.Close, contentDescription = strings.close)
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_country_search")
                                )

                                if (countrySearchQuery.isBlank()) {
                                    Text(
                                        text = strings.onboardingQuickSelect,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = cs.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CountryStudyCatalog.featuredCountries.take(10).forEach { preset ->
                                            val flag = LocaleFlagHelper.countryCodeToFlagEmoji(preset.countryCode)
                                            FilterChip(
                                                selected = selectedCountry.countryCode == preset.countryCode,
                                                onClick = { selectedCountry = preset },
                                                label = { Text("$flag  ${preset.countryName}") },
                                                modifier = Modifier.testTag("country_chip_${preset.countryCode}")
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = cs.surface,
                                    border = BorderStroke(1.dp, cs.outlineVariant)
                                ) {
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 280.dp)
                                            .padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        items(filteredCountries, key = { it.countryCode }) { preset ->
                                            val isSelected = selectedCountry.countryCode == preset.countryCode
                                            val flag = LocaleFlagHelper.countryCodeToFlagEmoji(preset.countryCode)
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { selectedCountry = preset }
                                                    .testTag("country_row_${preset.countryCode}"),
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSelected) NeonBlueSoft.copy(alpha = 0.12f) else cs.surfaceVariant.copy(alpha = 0.45f),
                                                border = BorderStroke(
                                                    width = if (isSelected) 1.5.dp else 1.dp,
                                                    color = if (isSelected) NeonBlueSoft else Color.Transparent
                                                )
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Text(text = flag, fontSize = 22.sp)
                                                    Text(
                                                        text = preset.countryName,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                        ),
                                                        color = cs.onSurface,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        text = preset.countryCode,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = cs.onSurfaceVariant
                                                    )
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = strings.activeLabel,
                                                            tint = NeonBlueSoft,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            else -> {
                                Text(
                                    text = strings.onboardingLangSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant
                                )

                                OutlinedTextField(
                                    value = langSearchQuery,
                                    onValueChange = { langSearchQuery = it },
                                    placeholder = { Text(strings.languageSearchHint) },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (langSearchQuery.isNotEmpty()) {
                                            IconButton(onClick = { langSearchQuery = "" }) {
                                                Icon(Icons.Rounded.Close, contentDescription = strings.close)
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_language_search")
                                )

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = cs.surface,
                                    border = BorderStroke(1.dp, cs.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        filteredLanguages.forEach { spec ->
                                            val isSelected = selectedLanguage == spec.code
                                            val flag = LocaleFlagHelper.languageCodeToFlagEmoji(spec.code)
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable {
                                                        selectedLanguage = spec.code
                                                        // Instant live preview across all 15 languages!
                                                        AppLanguagePreferences.setLanguage(context, spec.code)
                                                        onLanguageSelected?.invoke(spec.code)
                                                    }
                                                    .testTag("onboarding_lang_${spec.code}"),
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (isSelected) DeepEmerald.copy(alpha = 0.12f) else cs.surfaceVariant.copy(alpha = 0.42f),
                                                border = BorderStroke(
                                                    width = if (isSelected) 1.6.dp else 1.dp,
                                                    color = if (isSelected) DeepEmerald else Color.Transparent
                                                )
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Text(text = flag, fontSize = 24.sp)
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = spec.nativeName,
                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = cs.onSurface
                                                        )
                                                        Text(
                                                            text = "${spec.englishName} • ${spec.regionSummary}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = cs.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    if (spec.isRtl) {
                                                        Surface(
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = NeonBlueSoft.copy(alpha = 0.14f)
                                                        ) {
                                                            Text(
                                                                text = strings.rtlBadge,
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = NeonBlueSoft,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                    if (isSelected) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = DeepEmerald,
                                                            modifier = Modifier.size(24.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Check,
                                                                    contentDescription = strings.activeLabel,
                                                                    tint = PureWhite,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 1) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Text(strings.back)
                    }
                }

                Button(
                    onClick = {
                        when (step) {
                            1 -> step = 2
                            2 -> step = 3
                            else -> {
                                AppLanguagePreferences.setLanguage(context, selectedLanguage)
                                onLanguageSelected?.invoke(selectedLanguage)
                                onCompleteOnboarding(
                                    selectedReligion,
                                    selectedCountry.countryCode,
                                    selectedCountry.countryName,
                                    "" // School/College/Exam cohort intentionally removed from onboarding
                                )
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = stepAccent,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(if (step > 1) 2f else 1f)
                        .height(52.dp)
                        .testTag(if (step < 3) "onboarding_next_button" else "onboarding_finish_button")
                ) {
                    Text(
                        text = when (step) {
                            1 -> strings.onboardingContinueCountry
                            2 -> strings.onboardingContinueLanguage
                            else -> strings.onboardingFinishSetup
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepPill(
    stepNumber: Int,
    title: String,
    isCompleted: Boolean,
    isCurrent: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            isCompleted -> GuardGreen.copy(alpha = 0.14f)
            isCurrent -> accent.copy(alpha = 0.14f)
            else -> SurfaceSoft
        },
        label = "stepPillBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isCompleted -> GuardGreen.copy(alpha = 0.5f)
            isCurrent -> accent.copy(alpha = 0.65f)
            else -> BorderLight
        },
        label = "stepPillBorder"
    )
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(if (isCurrent) 1.4.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(
                        when {
                            isCompleted -> GuardGreen
                            isCurrent -> accent
                            else -> InkSecondary.copy(alpha = 0.22f)
                        },
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isCompleted) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(12.dp)
                    )
                } else {
                    Text(
                        text = "$stepNumber",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isCurrent) PureWhite else InkSecondary
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isCurrent || isCompleted) FontWeight.Bold else FontWeight.Medium
                ),
                color = when {
                    isCompleted -> GuardGreen
                    isCurrent -> accent
                    else -> InkSecondary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FaithOptionCard(
    religion: AppReligion,
    selected: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val emoji = when (religion) {
        AppReligion.ISLAM -> "🌙"
        AppReligion.HINDUISM -> "🪔"
        AppReligion.CHRISTIANITY -> "✝️"
        AppReligion.BUDDHISM -> "🪷"
        AppReligion.OTHER -> "🌿"
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("faith_option_${religion.name.lowercase()}"),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) DeepEmerald.copy(alpha = 0.1f) else cs.surface,
        border = BorderStroke(if (selected) 1.8.dp else 1.dp, if (selected) DeepEmerald else cs.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) DeepEmerald.copy(alpha = 0.18f) else cs.surfaceVariant,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = emoji, fontSize = 22.sp)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = religion.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
                Text(
                    text = religion.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AnimatedVisibility(
                visible = selected,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                Surface(
                    shape = CircleShape,
                    color = DeepEmerald,
                    modifier = Modifier.size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
