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
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.example.ui.components.BreathingAmbientBackdrop
import com.example.ui.components.GlassSanctuaryCard
import com.example.ui.components.springPressBounce
import com.example.ui.theme.HikmatixThemeState
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TacticalCyberSanctuary

/**
 * Modern Tactical Cyber-Sanctuary 3-Step Post-Sign-In Onboarding:
 * 1. Faith Selection + modern SOLDIER capability preview
 * 2. Country Selection WITH crisp Unicode flag emojis & instant search
 * 3. Language Selection (LAST) — all 15 offline packs with flags & live Hind Siliguri/script preview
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
    val haptics = LocalHapticFeedback.current
    val isDark = HikmatixThemeState.isDark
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
        1 -> TacticalCyberSanctuary.ElectricCyan
        2 -> TacticalCyberSanctuary.SapphireCalm
        else -> TacticalCyberSanctuary.SanctuaryEmerald
    }

    val cs = MaterialTheme.colorScheme

    BreathingAmbientBackdrop(
        primaryGlow = stepAccent,
        secondaryGlow = TacticalCyberSanctuary.IndigoNight
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Glass Header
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
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    step -= 1
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("onboarding_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = strings.back,
                                    tint = if (isDark) Color(0xFFF1F5F9) else cs.onBackground
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(stepAccent.copy(alpha = 0.16f))
                                .border(1.dp, stepAccent.copy(alpha = 0.48f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (step) {
                                    1 -> Icons.Rounded.AutoStories
                                    2 -> Icons.Rounded.LocationOn
                                    else -> Icons.Rounded.Language
                                },
                                contentDescription = null,
                                tint = stepAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.size(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SOLDIER • STEP $step / 3",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    letterSpacing = 1.1.sp,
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
                                color = if (isDark) Color(0xFFF1F5F9) else cs.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Segmented 3-Step Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OnboardingStepPill(
                            stepNumber = 1,
                            title = strings.onboardingStepFaith,
                            isCompleted = step > 1,
                            isCurrent = step == 1,
                            accent = TacticalCyberSanctuary.ElectricCyan,
                            modifier = Modifier.weight(1f)
                        )
                        OnboardingStepPill(
                            stepNumber = 2,
                            title = strings.onboardingStepCountry,
                            isCompleted = step > 2,
                            isCurrent = step == 2,
                            accent = TacticalCyberSanctuary.SapphireCalm,
                            modifier = Modifier.weight(1f)
                        )
                        OnboardingStepPill(
                            stepNumber = 3,
                            title = strings.onboardingStepLanguage,
                            isCompleted = false,
                            isCurrent = step == 3,
                            accent = TacticalCyberSanctuary.SanctuaryEmerald,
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
                        trackColor = if (isDark) Color.White.copy(alpha = 0.12f) else cs.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )

                    // Step Content
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            val forward = targetState > initialState
                            (slideInHorizontally { w -> if (forward) w / 4 else -w / 4 } + fadeIn(tween(240))) togetherWith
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
                                        color = if (isDark) Color(0xFF94A3B8) else cs.onSurfaceVariant
                                    )

                                    // Compact Modern Ecosystem Strip so onboarding showcases the full SOLDIER suite
                                    GlassSanctuaryCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        accentColor = TacticalCyberSanctuary.ElectricCyan,
                                        cornerRadius = 18.dp,
                                        fillAlpha = 0.72f
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = TacticalCyberSanctuary.ElectricCyan,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Ready inside your SOLDIER Command Core",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isDark) Color(0xFFF1F5F9) else cs.onSurface
                                                )
                                            }
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf(
                                                    "Sentinel Pro" to TacticalCyberSanctuary.ElectricCyan,
                                                    "APIC & SIC" to TacticalCyberSanctuary.TacticalAmber,
                                                    "Exam OS" to TacticalCyberSanctuary.SapphireCalm,
                                                    "YouTube Study" to TacticalCyberSanctuary.SanctuaryEmerald,
                                                    "AI Visual Shield" to TacticalCyberSanctuary.IndigoNight,
                                                    "Unstoppable Soul" to TacticalCyberSanctuary.SoftGold
                                                ).forEach { (label, tint) ->
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .background(tint.copy(alpha = 0.14f))
                                                            .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(tint)
                                                        )
                                                        Text(
                                                            text = label,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = if (isDark) Color(0xFFE2E8F0) else cs.onSurface,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    AppReligion.entries.forEach { religion ->
                                        FaithOptionCard(
                                            religion = religion,
                                            selected = selectedReligion == religion,
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                selectedReligion = religion
                                            }
                                        )
                                    }
                                }

                                2 -> {
                                    Text(
                                        text = strings.onboardingCountrySubtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isDark) Color(0xFF94A3B8) else cs.onSurfaceVariant
                                    )

                                    GlassSanctuaryCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        accentColor = TacticalCyberSanctuary.SapphireCalm,
                                        cornerRadius = 18.dp,
                                        fillAlpha = 0.78f
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(
                                                text = LocaleFlagHelper.countryCodeToFlagEmoji(selectedCountry.countryCode),
                                                fontSize = 30.sp
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = selectedCountry.countryName,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isDark) Color(0xFFF1F5F9) else cs.onSurface
                                                )
                                                Text(
                                                    text = selectedCountry.countryCode,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                                    color = TacticalCyberSanctuary.SapphireCalm
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = strings.activeLabel,
                                                tint = TacticalCyberSanctuary.SapphireCalm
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
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_country_search")
                                    )

                                    if (countrySearchQuery.isBlank()) {
                                        Text(
                                            text = strings.onboardingQuickSelect,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isDark) Color(0xFF94A3B8) else cs.onSurfaceVariant
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CountryStudyCatalog.featuredCountries.take(10).forEach { preset ->
                                                val flag = LocaleFlagHelper.countryCodeToFlagEmoji(preset.countryCode)
                                                FilterChip(
                                                    selected = selectedCountry.countryCode == preset.countryCode,
                                                    onClick = {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        selectedCountry = preset
                                                    },
                                                    label = { Text("$flag  ${preset.countryName}") },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("country_chip_${preset.countryCode}")
                                                )
                                            }
                                        }
                                    }

                                    GlassSanctuaryCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        accentColor = TacticalCyberSanctuary.SapphireCalm,
                                        cornerRadius = 18.dp,
                                        fillAlpha = 0.72f
                                    ) {
                                        LazyColumn(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 290.dp)
                                                .padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            items(filteredCountries, key = { it.countryCode }) { preset ->
                                                val isSelected = selectedCountry.countryCode == preset.countryCode
                                                val flag = LocaleFlagHelper.countryCodeToFlagEmoji(preset.countryCode)
                                                Surface(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .springPressBounce(onClick = {
                                                            selectedCountry = preset
                                                        })
                                                        .testTag("country_row_${preset.countryCode}"),
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = when {
                                                        isSelected -> TacticalCyberSanctuary.SapphireCalm.copy(alpha = 0.20f)
                                                        isDark -> Color.White.copy(alpha = 0.04f)
                                                        else -> cs.surfaceVariant.copy(alpha = 0.45f)
                                                    },
                                                    border = BorderStroke(
                                                        width = if (isSelected) 1.5.dp else 1.dp,
                                                        color = if (isSelected) TacticalCyberSanctuary.SapphireCalm else Color.Transparent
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
                                                            color = if (isDark) Color(0xFFF1F5F9) else cs.onSurface,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Text(
                                                            text = preset.countryCode,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                                            color = if (isDark) Color(0xFF94A3B8) else cs.onSurfaceVariant
                                                        )
                                                        if (isSelected) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Check,
                                                                contentDescription = strings.activeLabel,
                                                                tint = TacticalCyberSanctuary.SapphireCalm,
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
                                        color = if (isDark) Color(0xFF94A3B8) else cs.onSurfaceVariant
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
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_language_search")
                                    )

                                    GlassSanctuaryCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        accentColor = TacticalCyberSanctuary.SanctuaryEmerald,
                                        cornerRadius = 18.dp,
                                        fillAlpha = 0.72f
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
                                                        .springPressBounce(onClick = {
                                                            selectedLanguage = spec.code
                                                            AppLanguagePreferences.setLanguage(context, spec.code)
                                                            onLanguageSelected?.invoke(spec.code)
                                                        })
                                                        .testTag("onboarding_lang_${spec.code}"),
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = when {
                                                        isSelected -> TacticalCyberSanctuary.SanctuaryEmerald.copy(alpha = 0.20f)
                                                        isDark -> Color.White.copy(alpha = 0.04f)
                                                        else -> cs.surfaceVariant.copy(alpha = 0.42f)
                                                    },
                                                    border = BorderStroke(
                                                        width = if (isSelected) 1.6.dp else 1.dp,
                                                        color = if (isSelected) TacticalCyberSanctuary.ElectricCyan else Color.Transparent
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
                                                                color = if (isDark) Color(0xFFF1F5F9) else cs.onSurface
                                                            )
                                                            Text(
                                                                text = "${spec.englishName} • ${spec.regionSummary}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (isDark) Color(0xFF94A3B8) else cs.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        if (spec.isRtl) {
                                                            Surface(
                                                                shape = RoundedCornerShape(8.dp),
                                                                color = TacticalCyberSanctuary.SapphireCalm.copy(alpha = 0.18f)
                                                            ) {
                                                                Text(
                                                                    text = strings.rtlBadge,
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                    color = TacticalCyberSanctuary.SapphireCalm,
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                        if (isSelected) {
                                                            Surface(
                                                                shape = CircleShape,
                                                                color = TacticalCyberSanctuary.ElectricCyan,
                                                                modifier = Modifier.size(24.dp)
                                                            ) {
                                                                Box(contentAlignment = Alignment.Center) {
                                                                    Icon(
                                                                        imageVector = Icons.Rounded.Check,
                                                                        contentDescription = strings.activeLabel,
                                                                        tint = Color(0xFF041418),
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
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                step -= 1
                            },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, stepAccent.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                        ) {
                            Text(strings.back, color = if (isDark) Color(0xFFF1F5F9) else cs.onSurface)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(if (step > 1) 2f else 1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        TacticalCyberSanctuary.SanctuaryEmerald,
                                        stepAccent
                                    )
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                            .springPressBounce(
                                pressedScale = 0.96f,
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
                                                ""
                                            )
                                        }
                                    }
                                }
                            )
                            .testTag(if (step < 3) "onboarding_next_button" else "onboarding_finish_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (step) {
                                1 -> strings.onboardingContinueCountry
                                2 -> strings.onboardingContinueLanguage
                                else -> strings.onboardingFinishSetup
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFF041418),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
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
    val isDark = HikmatixThemeState.isDark
    val bgColor by animateColorAsState(
        targetValue = when {
            isCompleted -> TacticalCyberSanctuary.SanctuaryEmerald.copy(alpha = 0.16f)
            isCurrent -> accent.copy(alpha = 0.18f)
            isDark -> Color.White.copy(alpha = 0.05f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        },
        label = "stepPillBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isCompleted -> TacticalCyberSanctuary.SanctuaryEmerald.copy(alpha = 0.55f)
            isCurrent -> accent.copy(alpha = 0.72f)
            isDark -> TacticalCyberSanctuary.GlassBorder
            else -> MaterialTheme.colorScheme.outlineVariant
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
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(
                        when {
                            isCompleted -> TacticalCyberSanctuary.SanctuaryEmerald
                            isCurrent -> accent
                            else -> Color(0xFF64748B).copy(alpha = 0.35f)
                        },
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isCompleted) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color(0xFF041418),
                        modifier = Modifier.size(12.dp)
                    )
                } else {
                    Text(
                        text = "$stepNumber",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isCurrent) Color(0xFF041418) else Color(0xFFCBD5E1)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isCurrent || isCompleted) FontWeight.Bold else FontWeight.Medium
                ),
                color = when {
                    isCompleted -> TacticalCyberSanctuary.SanctuaryEmerald
                    isCurrent -> accent
                    isDark -> Color(0xFF94A3B8)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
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
    val isDark = HikmatixThemeState.isDark
    val cs = MaterialTheme.colorScheme
    val emoji = when (religion) {
        AppReligion.ISLAM -> "🌙"
        AppReligion.HINDUISM -> "🪔"
        AppReligion.CHRISTIANITY -> "✝️"
        AppReligion.BUDDHISM -> "🪷"
        AppReligion.OTHER -> "🌿"
    }
    val accent = TacticalCyberSanctuary.ElectricCyan
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .springPressBounce(onClick = onClick)
            .testTag("faith_option_${religion.name.lowercase()}"),
        shape = RoundedCornerShape(16.dp),
        color = when {
            selected -> accent.copy(alpha = 0.14f)
            isDark -> TacticalCyberSanctuary.SlateGlass.copy(alpha = 0.72f)
            else -> cs.surface
        },
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) accent else if (isDark) TacticalCyberSanctuary.GlassBorder else cs.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) accent.copy(alpha = 0.20f) else if (isDark) Color.White.copy(alpha = 0.06f) else cs.surfaceVariant,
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
                    color = if (isDark) Color(0xFFF1F5F9) else cs.onSurface
                )
                Text(
                    text = religion.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDark) Color(0xFF94A3B8) else cs.onSurfaceVariant,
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
                    color = accent,
                    modifier = Modifier.size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color(0xFF041418),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
