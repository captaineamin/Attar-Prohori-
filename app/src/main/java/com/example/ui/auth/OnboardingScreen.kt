package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppReligion
import com.example.data.local.CountryStudyCatalog
import com.example.ui.theme.AlarmCardBg
import com.example.ui.theme.AlarmCardBorder
import com.example.ui.theme.BorderLight
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.NeonPurpleSoft
import com.example.ui.theme.ProtectionCardBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay

/**
 * One-Time 3-Step Onboarding Continuation (Step 1 is Google Sign-In in AuthScreen):
 * - Step 2 of 3: Faith Selection (Islam, Hinduism, Christianity, Buddhism, Other / Secular)
 * - Step 3 of 3: All-Countries Searchable Selector + Study Cohort Preview
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialReligion: AppReligion,
    initialCountryCode: String,
    initialStudyGroup: String,
    onCompleteOnboarding: (
        religion: AppReligion,
        countryCode: String,
        countryName: String,
        studyGroup: String
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(2) }
    var selectedReligion by remember { mutableStateOf(initialReligion) }
    var selectedCountry by remember {
        mutableStateOf(CountryStudyCatalog.presetForCode(initialCountryCode))
    }
    var selectedGroup by remember {
        val groups = selectedCountry.studyGroups
        mutableStateOf(
            if (initialStudyGroup in groups) initialStudyGroup else groups.first()
        )
    }
    var countrySearchQuery by remember { mutableStateOf("") }

    var headerVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        headerVisible = true
    }

    var stepContentRevealed by remember(step) { mutableStateOf(false) }
    LaunchedEffect(step) {
        stepContentRevealed = false
        delay(35L)
        stepContentRevealed = true
    }

    BackHandler(enabled = step == 3) {
        step = 2
    }

    val filteredCountries = remember(countrySearchQuery) {
        CountryStudyCatalog.searchCountries(countrySearchQuery)
    }
    val suggestedGroup = remember(selectedCountry.countryCode, selectedGroup) {
        CountryStudyCatalog.suggestedOpenGroupsFor(selectedCountry.countryCode, selectedGroup).firstOrNull()
    }

    val animatedProgress by animateFloatAsState(
        targetValue = step / 3f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "onboardingProgress"
    )

    val ctaContainerColor by animateColorAsState(
        targetValue = if (step == 2) NeonBlueSoft else GuardGreen,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ctaContainerColor"
    )

    val ctaInteractionSource = remember { MutableInteractionSource() }
    val ctaPressed by ctaInteractionSource.collectIsPressedAsState()
    val ctaScale by animateFloatAsState(
        targetValue = if (ctaPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "ctaScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonBlue.copy(alpha = 0.07f), Color.Transparent),
                        center = Offset(size.width * 0.14f, size.height * 0.12f),
                        radius = size.width * 0.68f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(GuardGreen.copy(alpha = 0.07f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.85f),
                        radius = size.width * 0.68f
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Step Progress Header with Smooth Entrance
                AnimatedVisibility(
                    visible = headerVisible,
                    enter = fadeIn(tween(220)) + slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { -it / 4 }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AnimatedVisibility(
                                    visible = step == 3,
                                    enter = fadeIn(tween(180)) + expandHorizontally(
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    ),
                                    exit = fadeOut(tween(140)) + shrinkHorizontally(
                                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                                    )
                                ) {
                                    IconButton(
                                        onClick = { step = 2 },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("onboarding_back_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "Back to religion step",
                                            tint = InkPrimary
                                        )
                                    }
                                }

                                AnimatedContent(
                                    targetState = step,
                                    transitionSpec = {
                                        (scaleIn(
                                            initialScale = 0.78f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        ) + fadeIn(tween(200))) togetherWith
                                            (scaleOut(targetScale = 0.78f) + fadeOut(tween(140)))
                                    },
                                    label = "stepBadgeIcon"
                                ) { activeStep ->
                                    val badgeColor = if (activeStep == 2) NeonBlueSoft else GuardGreen
                                    Surface(
                                        shape = CircleShape,
                                        color = badgeColor.copy(alpha = 0.14f)
                                    ) {
                                        Icon(
                                            imageVector = if (activeStep == 2) Icons.Rounded.AutoStories else Icons.Rounded.School,
                                            contentDescription = null,
                                            tint = badgeColor,
                                            modifier = Modifier
                                                .padding(10.dp)
                                                .size(22.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.size(10.dp))

                                AnimatedContent(
                                    targetState = step,
                                    transitionSpec = {
                                        val forward = targetState > initialState
                                        (fadeIn(tween(220)) + slideInHorizontally(
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        ) { w -> if (forward) w / 6 else -w / 6 }) togetherWith
                                            (fadeOut(tween(140)) + slideOutHorizontally { w ->
                                                if (forward) -w / 6 else w / 6
                                            })
                                    },
                                    label = "stepHeaderTitle"
                                ) { activeStep ->
                                    Column {
                                        Text(
                                            text = "STEP $activeStep OF 3 • ONE-TIME SETUP",
                                            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.7.sp),
                                            color = if (activeStep == 2) NeonBlueSoft else GuardGreenSoft,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (activeStep == 2) {
                                                "Choose Your Faith & Reflection"
                                            } else {
                                                "Select Country & Study Cohort"
                                            },
                                            style = MaterialTheme.typography.titleLarge,
                                            color = InkPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // Segmented 3-Step Visual Breadcrumb Pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OnboardingStepPill(
                                stepNumber = 1,
                                title = "Google",
                                isCompleted = true,
                                isCurrent = false,
                                accent = GuardGreen,
                                modifier = Modifier.weight(1f)
                            )
                            OnboardingStepPill(
                                stepNumber = 2,
                                title = "Faith",
                                isCompleted = step > 2,
                                isCurrent = step == 2,
                                accent = NeonBlueSoft,
                                modifier = Modifier.weight(1f)
                            )
                            OnboardingStepPill(
                                stepNumber = 3,
                                title = "Country",
                                isCompleted = false,
                                isCurrent = step == 3,
                                accent = NeonPurpleSoft,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = if (step == 2) NeonBlueSoft else GuardGreen,
                            trackColor = SurfaceSoft,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }

                // Directional Spring Page Transition between Step 2 (Faith) and Step 3 (Country & Class)
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val movingForward = targetState > initialState
                        val enterTransition = slideInHorizontally(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { fullWidth ->
                            if (movingForward) fullWidth / 3 else -fullWidth / 3
                        } + fadeIn(tween(240)) + scaleIn(
                            initialScale = 0.96f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )

                        val exitTransition = slideOutHorizontally(
                            animationSpec = tween(200)
                        ) { fullWidth ->
                            if (movingForward) -fullWidth / 4 else fullWidth / 4
                        } + fadeOut(tween(160)) + scaleOut(
                            targetScale = 0.97f,
                            animationSpec = tween(180)
                        )

                        enterTransition.togetherWith(exitTransition).using(
                            SizeTransform(
                                clip = false,
                                sizeAnimationSpec = { _, _ ->
                                    spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                }
                            )
                        )
                    },
                    label = "onboardingStepTransition"
                ) { activeStep ->
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (activeStep == 2) {
                            Text(
                                text = "Attar Prohori tailors scripture reminders, audio guidance, and faith routines to your belief. SOLDIER 5-Waqt Prayer Lock is exclusively enabled for Islam.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary
                            )

                            AppReligion.entries.forEachIndexed { index, religion ->
                                val selected = selectedReligion == religion
                                StaggeredRevealItem(
                                    visible = stepContentRevealed,
                                    delayMs = index * 42
                                ) {
                                    FaithOptionCard(
                                        religion = religion,
                                        selected = selected,
                                        onClick = { selectedReligion = religion }
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Select any country worldwide and your academic cohort to personalize your Smart Study Lock, exam countdowns, and YouTube study presets.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary
                            )

                            // Section 1: Country Picker Card (stagger 0ms)
                            StaggeredRevealItem(
                                visible = stepContentRevealed,
                                delayMs = 0
                            ) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = SurfaceCard,
                                    border = BorderStroke(1.dp, BorderLight),
                                    shadowElevation = 1.dp
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Language,
                                                    contentDescription = null,
                                                    tint = NeonBlueSoft,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Text(
                                                    text = "1. Select Country (${selectedCountry.countryName})",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = InkPrimary
                                                )
                                            }
                                        }

                                        OutlinedTextField(
                                            value = countrySearchQuery,
                                            onValueChange = { countrySearchQuery = it },
                                            placeholder = {
                                                Text("Search any of ${CountryStudyCatalog.allWorldCountries.size} countries...")
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Rounded.Search, contentDescription = null)
                                            },
                                            trailingIcon = {
                                                if (countrySearchQuery.isNotEmpty()) {
                                                    IconButton(
                                                        onClick = { countrySearchQuery = "" },
                                                        modifier = Modifier.minimumInteractiveComponentSize()
                                                    ) {
                                                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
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
                                                text = "Quick Select",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = InkSecondary
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                CountryStudyCatalog.featuredCountries.take(8).forEach { preset ->
                                                    FilterChip(
                                                        selected = selectedCountry.countryCode == preset.countryCode,
                                                        onClick = {
                                                            selectedCountry = preset
                                                            selectedGroup = preset.studyGroups.first()
                                                        },
                                                        label = { Text(preset.countryName) },
                                                        modifier = Modifier.testTag("country_chip_${preset.countryCode}")
                                                    )
                                                }
                                            }
                                        }

                                        LazyColumn(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 170.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            items(
                                                items = filteredCountries,
                                                key = { it.countryCode }
                                            ) { preset ->
                                                val isSelected = selectedCountry.countryCode == preset.countryCode
                                                val rowBg by animateColorAsState(
                                                    targetValue = if (isSelected) AlarmCardBg else SurfaceSoft,
                                                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                                    label = "countryRowBg"
                                                )
                                                val rowBorder by animateColorAsState(
                                                    targetValue = if (isSelected) NeonBlueSoft else BorderLight,
                                                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                                    label = "countryRowBorder"
                                                )
                                                Surface(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable {
                                                            selectedCountry = preset
                                                            selectedGroup = preset.studyGroups.first()
                                                        }
                                                        .testTag("country_row_${preset.countryCode}"),
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = rowBg,
                                                    border = BorderStroke(
                                                        width = if (isSelected) 1.5.dp else 1.dp,
                                                        color = rowBorder
                                                    )
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "${preset.countryName} (${preset.countryCode})",
                                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                            ),
                                                            color = InkPrimary
                                                        )
                                                        AnimatedVisibility(
                                                            visible = isSelected,
                                                            enter = scaleIn(
                                                                animationSpec = spring(
                                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                                    stiffness = Spring.StiffnessMedium
                                                                )
                                                            ) + fadeIn(tween(150)),
                                                            exit = scaleOut(targetScale = 0.6f) + fadeOut(tween(100))
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Check,
                                                                contentDescription = "Selected",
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
                            }

                            // Section 2: Class or Exam Cohort Card (stagger 60ms)
                            StaggeredRevealItem(
                                visible = stepContentRevealed,
                                delayMs = 60
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateContentSize(
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioLowBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        ),
                                    shape = RoundedCornerShape(18.dp),
                                    color = SurfaceCard,
                                    border = BorderStroke(1.dp, BorderLight),
                                    shadowElevation = 1.dp
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.School,
                                                contentDescription = null,
                                                tint = GuardGreen,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = "2. Class or Exam Cohort (${selectedCountry.countryName})",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = InkPrimary
                                            )
                                        }

                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            selectedCountry.studyGroups.forEach { group ->
                                                FilterChip(
                                                    selected = selectedGroup == group,
                                                    onClick = { selectedGroup = group },
                                                    label = { Text(group) },
                                                    modifier = Modifier.testTag("study_group_chip_${group.lowercase().replace(" ", "_")}")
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

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedVisibility(
                    visible = step == 3,
                    enter = fadeIn(tween(200)) + expandHorizontally(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                    exit = fadeOut(tween(150)) + shrinkHorizontally(
                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                    ),
                    modifier = if (step == 3) Modifier.weight(1f) else Modifier
                ) {
                    OutlinedButton(
                        onClick = { step = 2 },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Back")
                    }
                }

                Button(
                    onClick = {
                        if (step == 2) {
                            step = 3
                        } else {
                            onCompleteOnboarding(
                                selectedReligion,
                                selectedCountry.countryCode,
                                selectedCountry.countryName,
                                selectedGroup
                            )
                        }
                    },
                    interactionSource = ctaInteractionSource,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ctaContainerColor,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(if (step == 3) 2f else 1f)
                        .height(52.dp)
                        .graphicsLayer {
                            scaleX = ctaScale
                            scaleY = ctaScale
                        }
                        .testTag(if (step == 2) "onboarding_next_button" else "onboarding_finish_button")
                ) {
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            (fadeIn(tween(180)) + slideInVertically { it / 3 }) togetherWith
                                (fadeOut(tween(120)) + slideOutHorizontally { -it / 6 })
                        },
                        label = "ctaLabel"
                    ) { activeStep ->
                        Text(
                            text = if (activeStep == 2) "Continue to Country & Class" else "Finish Setup",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StaggeredRevealItem(
    visible: Boolean,
    delayMs: Int,
    content: @Composable () -> Unit
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) {
            if (delayMs > 0) delay(delayMs.toLong())
            shown = true
        } else {
            shown = false
        }
    }
    AnimatedVisibility(
        visible = shown,
        enter = fadeIn(tween(220)) + slideInVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) { it / 4 },
        exit = fadeOut(tween(120))
    ) {
        content()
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
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "stepPillBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isCompleted -> GuardGreen.copy(alpha = 0.5f)
            isCurrent -> accent.copy(alpha = 0.65f)
            else -> BorderLight
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "stepPillBorder"
    )
    val dotColor by animateColorAsState(
        targetValue = when {
            isCompleted -> GuardGreen
            isCurrent -> accent
            else -> InkSecondary.copy(alpha = 0.25f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "stepPillDot"
    )
    val pillScale by animateFloatAsState(
        targetValue = if (isCurrent) 1.02f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "stepPillScale"
    )

    Surface(
        modifier = modifier.graphicsLayer {
            scaleX = pillScale
            scaleY = pillScale
        },
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(if (isCurrent) 1.4.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .background(dotColor, CircleShape),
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
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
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
                    isCompleted -> GuardGreenSoft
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
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.97f
            selected -> 1.0f
            else -> 0.992f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "faithCardScale"
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) ProtectionCardBg else SurfaceCard,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "faithCardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) GuardGreen else BorderLight,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "faithCardBorder"
    )
    val badgeColor by animateColorAsState(
        targetValue = if (selected) GuardGreen else SurfaceSoft,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "faithBadgeColor"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .testTag("religion_option_${religion.name.lowercase()}"),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = borderColor
        ),
        shadowElevation = if (selected) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = badgeColor,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AnimatedContent(
                        targetState = selected,
                        transitionSpec = {
                            (scaleIn(
                                initialScale = 0.55f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            ) + fadeIn(tween(150))) togetherWith
                                (scaleOut(targetScale = 0.55f) + fadeOut(tween(100)))
                        },
                        label = "faithCheckIcon"
                    ) { isSelected ->
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = PureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = InkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = religion.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
                Text(
                    text = religion.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                Text(
                    text = "Lock Screen Audio & Text: ${religion.scriptureName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) GuardGreen else NeonBlueSoft
                )
            }
        }
    }
}
