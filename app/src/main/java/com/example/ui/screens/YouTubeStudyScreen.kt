package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CountryStudyCatalog
import com.example.data.local.GuardSettingsState
import com.example.engine.FeatureLockKeys
import com.example.engine.YouTubeChannelResult
import com.example.engine.YouTubeChannelSearchService
import com.example.engine.YouTubeStudyGuardEngine
import com.example.protection.GuardPermissionsStatus
import com.example.protection.PermissionHelper
import com.example.ui.components.StatusPill
import com.example.ui.components.TimeLockBadgeAction
import com.example.ui.components.TimeLockPickerDialog
import com.example.ui.theme.AlarmCardBg
import com.example.ui.theme.AlertRedSoft
import com.example.ui.theme.AmberGoldSoft
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.ProtectionCardBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YouTubeStudyScreen(
    settings: GuardSettingsState,
    permissions: GuardPermissionsStatus,
    onUpdateConfig: (enabled: Boolean, blockShorts: Boolean) -> Unit,
    onSetAllowedChannel: (channelName: String, allowed: Boolean) -> Unit,
    onLockFeatureDuration: (String, Int) -> Unit = { _, _ -> },
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current

    var searchQuery by remember { mutableStateOf("") }
    var testChannelInput by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf(YouTubeChannelSearchService.offlineCatalog.take(8)) }
    var searchUsedFallback by remember { mutableStateOf(true) }
    var searchSourceLabel by remember { mutableStateOf("Offline Academic Catalog") }
    var isSearching by remember { mutableStateOf(false) }
    var showTimeLockDialog by remember { mutableStateOf(false) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    fun executeSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2) {
            searchResults = YouTubeChannelSearchService.offlineCatalog.take(8)
            searchUsedFallback = true
            searchSourceLabel = "Offline Academic Catalog"
            isSearching = false
            return
        }
        scope.launch {
            isSearching = true
            val outcome = YouTubeChannelSearchService.searchChannels(clean)
            searchResults = outcome.results
            searchUsedFallback = outcome.usedOfflineFallback
            searchSourceLabel = outcome.sourceLabel
            isSearching = false
        }
    }

    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.length < 2) {
            searchResults = YouTubeChannelSearchService.offlineCatalog.take(8)
            searchUsedFallback = true
            searchSourceLabel = "Offline Academic Catalog"
            isSearching = false
        } else {
            delay(380L)
            isSearching = true
            val outcome = YouTubeChannelSearchService.searchChannels(q)
            searchResults = outcome.results
            searchUsedFallback = outcome.usedOfflineFallback
            searchSourceLabel = outcome.sourceLabel
            isSearching = false
        }
    }

    val isYtLocked = settings.isFeatureTimeLocked(FeatureLockKeys.YOUTUBE_STUDY, nowMillis)

    val sortedChannels = remember(settings.youtubeAllowedChannels) {
        settings.youtubeAllowedChannels.sorted()
    }
    val suggestions = remember(settings.youtubeAllowedChannels) {
        CountryStudyCatalog.defaultAcademicYouTubeChannels
            .filterNot { preset ->
                val normPreset = YouTubeStudyGuardEngine.normalizeChannelInput(preset)
                settings.youtubeAllowedChannels.any { it.equals(normPreset, ignoreCase = true) }
            }
            .sorted()
    }

    val customNormalized = remember(searchQuery) {
        YouTubeStudyGuardEngine.normalizeChannelInput(searchQuery)
    }
    val customAlreadyAdded = remember(customNormalized, settings.youtubeAllowedChannels) {
        customNormalized.length >= 2 && settings.youtubeAllowedChannels.any {
            YouTubeStudyGuardEngine.normalizeChannelInput(it).equals(customNormalized, ignoreCase = true)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (com.example.ui.theme.HikmatixThemeState.isDark) Color.Transparent else SurfaceWhite),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("yt_study_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = InkPrimary
                        )
                    }
                    Column {
                        Text(
                            text = "YouTube Study Mode",
                            style = MaterialTheme.typography.headlineSmall,
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Silent back-out • Keeps your exact scroll position",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
                StatusPill(
                    text = if (settings.effectiveYouTubeStudyModeEnabled) "STUDY ONLY" else "OFF",
                    color = if (settings.effectiveYouTubeStudyModeEnabled) GuardGreenSoft else InkSecondary
                )
            }

            if (!permissions.accessibilityEnabled) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = AlarmCardBg,
                    border = BorderStroke(1.dp, AmberGoldSoft)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Accessibility Guard Needed",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary
                            )
                            Text(
                                text = "Enable Accessibility so SOLDIER can check clicked videos and silently step back without popups.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        OutlinedButton(
                            onClick = { PermissionHelper.openAccessibilitySettings(context) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Enable")
                        }
                    }
                }
            }

            // Master Toggle Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = if (settings.effectiveYouTubeStudyModeEnabled) ProtectionCardBg else SurfaceCard,
                border = BorderStroke(
                    1.5.dp,
                    if (settings.effectiveYouTubeStudyModeEnabled) GuardGreenSoft else BorderLight
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = if (settings.effectiveYouTubeStudyModeEnabled) GuardGreen else InkSecondary,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = "Enable YouTube Study Mode",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = InkPrimary
                                )
                                Text(
                                    text = "Scroll freely with zero popups. Clicking any non-study video silently steps back right where you were.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                        Switch(
                            checked = settings.effectiveYouTubeStudyModeEnabled,
                            enabled = !isYtLocked || !settings.effectiveYouTubeStudyModeEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateConfig(enabled, settings.youtubeBlockShorts)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = GuardGreen
                            ),
                            modifier = Modifier.testTag("yt_study_enable_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Silently Close YouTube Shorts",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = InkPrimary
                            )
                            Text(
                                text = "Steps right back to your exact feed spot whenever a Short opens.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        Switch(
                            checked = settings.youtubeBlockShorts,
                            enabled = !isYtLocked || !settings.youtubeBlockShorts,
                            onCheckedChange = { shorts ->
                                onUpdateConfig(settings.youtubeStudyModeEnabled, shorts)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = NeonBlueSoft
                            ),
                            modifier = Modifier.testTag("yt_study_shorts_switch")
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = DeepEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "How it works: Browse Home, Search & Subscriptions normally. Only opening a non-study video triggers a silent Back press (zero popup or lock screen).",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isYtLocked) "Locked against early disable" else "Commit YouTube Study Mode",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                        TimeLockBadgeAction(
                            isLocked = isYtLocked,
                            unlockAtMillis = settings.featureLockUntil(FeatureLockKeys.YOUTUBE_STUDY),
                            nowMillis = nowMillis,
                            isStrictModeActive = settings.isStrictModeActive(nowMillis),
                            accent = DeepEmerald,
                            onRequestLock = { showTimeLockDialog = true },
                            testTag = "yt_study_timelock_btn"
                        )
                    }
                }
            }

            // One-Tap Study Track Bundles
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, GuardGreenSoft.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Quick-Add Study Track Bundles",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    Text(
                        text = "Allow a curated academic track in one tap.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        YouTubeChannelSearchService.studyBundles.forEach { (bundleName, channels) ->
                            val allAdded = channels.all { ch ->
                                val norm = YouTubeStudyGuardEngine.normalizeChannelInput(ch)
                                settings.youtubeAllowedChannels.any {
                                    YouTubeStudyGuardEngine.normalizeChannelInput(it).equals(norm, ignoreCase = true)
                                }
                            }
                            FilterChip(
                                selected = allAdded,
                                onClick = {
                                    channels.forEach { ch ->
                                        onSetAllowedChannel(YouTubeStudyGuardEngine.normalizeChannelInput(ch), true)
                                    }
                                },
                                label = {
                                    Text(if (allAdded) "✓ $bundleName" else "+ $bundleName (${channels.size})")
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("yt_study_bundle_${bundleName.lowercase().replace(Regex("[^a-z0-9]+"), "_")}")
                            )
                        }
                    }
                }
            }

            // Live Channel Rule Tester
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, NeonBlueSoft.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Live Rule Tester",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    OutlinedTextField(
                        value = testChannelInput,
                        onValueChange = { testChannelInput = it },
                        label = { Text("Type any channel or @handle to test") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("yt_study_rule_tester_input")
                    )
                    if (testChannelInput.trim().length >= 2) {
                        val matchedRule = YouTubeStudyGuardEngine.testChannelAllowed(
                            candidate = testChannelInput,
                            allowedChannels = settings.youtubeAllowedChannels
                        )
                        StatusPill(
                            text = if (matchedRule != null) {
                                "ALLOWED • matches \"$matchedRule\""
                            } else {
                                "WILL SILENTLY BACK OUT"
                            },
                            color = if (matchedRule != null) GuardGreenSoft else AlertRedSoft
                        )
                    }
                }
            }

            // Live Channel Search Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = NeonBlueSoft,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Search & Add YouTube Channel",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Search channel name or @handle") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    keyboard?.hide()
                                    executeSearch(searchQuery)
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("yt_study_channel_input")
                        )
                        Button(
                            onClick = {
                                keyboard?.hide()
                                executeSearch(searchQuery)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeepEmerald,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(52.dp)
                                .testTag("yt_study_search_button")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = "Search YouTube Channels")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isSearching) "Searching YouTube channels..." else searchSourceLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (searchUsedFallback) InkSecondary else DeepEmerald,
                            fontWeight = if (searchUsedFallback) FontWeight.Normal else FontWeight.SemiBold
                        )
                        if (isSearching) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        }
                    }

                    // Search Results List
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        searchResults.take(10).forEach { result: YouTubeChannelResult ->
                            val normTitle = YouTubeStudyGuardEngine.normalizeChannelInput(result.title)
                            val normHandle = YouTubeStudyGuardEngine.normalizeChannelInput(result.handleOrToken)
                            val alreadyAdded = settings.youtubeAllowedChannels.any { stored ->
                                val normStored = YouTubeStudyGuardEngine.normalizeChannelInput(stored)
                                normStored.equals(normTitle, ignoreCase = true) ||
                                    (normHandle.isNotEmpty() && normStored.equals(normHandle, ignoreCase = true))
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SurfaceWhite,
                                border = BorderStroke(
                                    1.dp,
                                    if (alreadyAdded) GuardGreenSoft.copy(alpha = 0.6f) else BorderLight
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(if (alreadyAdded) GuardGreenSoft.copy(alpha = 0.16f) else ProtectionCardBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = result.title.firstOrNull()?.uppercaseChar()?.toString() ?: "Y",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = DeepEmerald
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = result.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val metaLine = buildString {
                                            append(result.category)
                                            if (result.subscriberCount.isNotBlank()) {
                                                append(" • ")
                                                append(result.subscriberCount)
                                            }
                                        }
                                        Text(
                                            text = metaLine,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (alreadyAdded) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = "Allowed",
                                                tint = GuardGreen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Allowed",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = GuardGreen
                                            )
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = {
                                                onSetAllowedChannel(normTitle.ifBlank { result.title }, true)
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("yt_study_allow_result_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text("Allow")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Explicit secondary option to add a custom typed channel/handle/URL
                    if (customNormalized.length >= 2 && !customAlreadyAdded) {
                        OutlinedButton(
                            onClick = {
                                onSetAllowedChannel(customNormalized, true)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("yt_study_add_custom_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = " Add \"$customNormalized\" directly",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (suggestions.isNotEmpty()) {
                        Text(
                            text = "Quick academic presets:",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            suggestions.take(8).forEach { sug ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onSetAllowedChannel(sug, true) },
                                    label = { Text("+ $sug") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }
                }
            }

            // Active Whitelist
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Whitelisted Study Channels",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                        StatusPill(text = "${sortedChannels.size} Active", color = GuardGreenSoft)
                    }

                    if (sortedChannels.isEmpty()) {
                        Text(
                            text = "No channels whitelisted yet. Clicking any video will silently step back until you allow at least one study channel.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertRedSoft
                        )
                    } else {
                        sortedChannels.forEach { channel ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = channel.replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = InkPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(
                                    onClick = { if (!isYtLocked) onSetAllowedChannel(channel, false) },
                                    enabled = !isYtLocked,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove $channel",
                                        tint = if (isYtLocked) InkSecondary else AlertRedSoft
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.size(8.dp))
        }
    }

    if (showTimeLockDialog) {
        TimeLockPickerDialog(
            featureTitle = "YouTube Study Mode",
            accent = DeepEmerald,
            onSelectDurationMinutes = { mins ->
                if (!settings.youtubeStudyModeEnabled) {
                    onUpdateConfig(true, settings.youtubeBlockShorts)
                }
                onLockFeatureDuration(FeatureLockKeys.YOUTUBE_STUDY, mins)
            },
            onDismiss = { showTimeLockDialog = false }
        )
    }
}
