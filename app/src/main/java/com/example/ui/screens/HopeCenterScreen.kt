package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.example.ui.components.floatingParallax
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.MotivationMediaCacheManager
import com.example.data.remote.MotivationDoc
import com.example.hope.EmotionalMood
import com.example.hope.HopeCatalog
import com.example.hope.HopeUserPreferences
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberGold
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

@Composable
fun HopeCenterScreen(
    language: String,
    hopePrefs: HopeUserPreferences,
    motivations: List<MotivationDoc>,
    onBack: () -> Unit,
    onOpenCheckIn: () -> Unit,
    onOpenMotivation: (MotivationDoc) -> Unit,
    onToggleSaveMotivation: (String) -> Unit,
    onToggleListenLater: (String) -> Unit,
    onCalmSessionCompleted: () -> Unit,
    onStartChallenge: (Int, String) -> Unit,
    onToggleChallengeDay: (Int) -> Unit,
    onResetChallenge: () -> Unit,
    onAddSmallWin: (String) -> Unit,
    onDeleteSmallWin: (String) -> Unit,
    onAddJournalEntry: (String, String) -> Unit,
    onDeleteJournalEntry: (String) -> Unit,
    onAddFutureLetter: (String, String, Long) -> Unit,
    onDeleteFutureLetter: (String) -> Unit,
    onAddTrustedContact: (String, String, String) -> Unit,
    onDeleteTrustedContact: (String) -> Unit,
    onSetAutoDownload: (Boolean) -> Unit,
    onSetCheckInEnabled: (Boolean) -> Unit,
    onSetDisplayMode: (String) -> Unit,
    onSubmitSupportTicket: ((category: String, subject: String, message: String, onDone: (Result<String>) -> Unit) -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val isBn = language.startsWith("bn", ignoreCase = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        if (isBn) "আজকের আশা" else "Today",
        if (isBn) "শান্ত মন" else "Calm",
        if (isBn) "এগিয়ে চলো" else "Grow",
        if (isBn) "জার্নাল" else "Journal",
        if (isBn) "সহায়তা" else "Help"
    )

    Scaffold(
        containerColor = cs.background,
        topBar = {
            ModuleTopBar(
                title = "Hope & Motivation Center",
                subtitle = if (isBn) "শক্ত হও • আশা খোঁজো • নতুন করে শুরু করো" else "Be Strong • Find Hope • Start Again",
                accentColor = GuardGreen,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = cs.surface,
                contentColor = GuardGreen,
                edgePadding = 12.dp
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = label,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("hope_tab_$idx")
                    )
                }
            }

            when (selectedTab) {
                0 -> HopeTodayTab(
                    isBn = isBn,
                    hopePrefs = hopePrefs,
                    motivations = motivations,
                    onOpenCheckIn = onOpenCheckIn,
                    onOpenMotivation = onOpenMotivation,
                    onToggleSave = onToggleSaveMotivation,
                    onToggleLater = onToggleListenLater,
                    onJumpToTab = { selectedTab = it }
                )
                1 -> HopeCalmTab(
                    isBn = isBn,
                    calmCount = hopePrefs.calmSessionsCompleted,
                    onCalmCompleted = onCalmSessionCompleted,
                    motivations = motivations,
                    onOpenMotivation = onOpenMotivation
                )
                2 -> HopeGrowTab(
                    isBn = isBn,
                    hopePrefs = hopePrefs,
                    onStartChallenge = onStartChallenge,
                    onToggleChallengeDay = onToggleChallengeDay,
                    onResetChallenge = onResetChallenge,
                    onAddSmallWin = onAddSmallWin,
                    onDeleteSmallWin = onDeleteSmallWin,
                    onAddFutureLetter = onAddFutureLetter,
                    onDeleteFutureLetter = onDeleteFutureLetter
                )
                3 -> HopeJournalTab(
                    isBn = isBn,
                    entries = hopePrefs.journalEntries,
                    onAddEntry = onAddJournalEntry,
                    onDeleteEntry = onDeleteJournalEntry
                )
                else -> HopeHelpAndSettingsTab(
                    isBn = isBn,
                    hopePrefs = hopePrefs,
                    onAddContact = onAddTrustedContact,
                    onDeleteContact = onDeleteTrustedContact,
                    onSetAutoDownload = onSetAutoDownload,
                    onSetCheckInEnabled = onSetCheckInEnabled,
                    onSetDisplayMode = onSetDisplayMode,
                    onSubmitSupportTicket = onSubmitSupportTicket
                )
            }
        }
    }
}

@Composable
private fun HopeTodayTab(
    isBn: Boolean,
    hopePrefs: HopeUserPreferences,
    motivations: List<MotivationDoc>,
    onOpenCheckIn: () -> Unit,
    onOpenMotivation: (MotivationDoc) -> Unit,
    onToggleSave: (String) -> Unit,
    onToggleLater: (String) -> Unit,
    onJumpToTab: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val todayHope = remember { HopeCatalog.dailyHopeForToday(Calendar.getInstance().get(Calendar.DAY_OF_YEAR)) }
    var wallFilter by remember { mutableStateOf("ALL") }

    val activeWall = remember(motivations, wallFilter, hopePrefs.listenLaterIds, hopePrefs.savedMotivationIds) {
        when (wallFilter) {
            "LATER" -> motivations.filter { it.id in hopePrefs.listenLaterIds }
            "SAVED" -> motivations.filter { it.id in hopePrefs.savedMotivationIds }
            "STUDY" -> motivations.filter { it.category.equals("STUDY", true) }
            "VOICE" -> motivations.filter { it.audioUrl.isNotBlank() || it.contentType.equals("VOICE", true) || it.contentType.equals("AUDIO", true) }
            else -> motivations
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Daily Hope Message Hero Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .floatingParallax(seed = 1, amplitudeDp = 4.0f),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF0B231D),
                border = BorderStroke(1.dp, GuardGreen.copy(alpha = 0.45f)),
                shadowElevation = 4.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF0A2E25), Color(0xFF0E1B24)))
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                            Text(
                                text = "DAILY HOPE MESSAGE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                ),
                                color = AmberGold
                            )
                        }
                        Text(
                            text = todayHope.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                        Text(
                            text = todayHope.message,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                            color = Color(0xFFD5E9E3)
                        )
                        Text(
                            text = "— ${todayHope.source}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF7BE7BE)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onOpenCheckIn,
                                colors = ButtonDefaults.buttonColors(containerColor = GuardGreen, contentColor = Color(0xFF051812)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("hope_open_checkin_button")
                            ) {
                                Text(if (isBn) "তোমার কি মন খারাপ?" else "Check In Now", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onJumpToTab(1) },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(if (isBn) "শান্ত হও" else "Calm Mode", color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Last chosen mood compassionate response
        if (hopePrefs.lastCheckInMood.isNotBlank()) {
            item {
                val mood = EmotionalMood.fromCode(hopePrefs.lastCheckInMood)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(mood.emoji, fontSize = 26.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "সর্বশেষ অনুভূতি: ${mood.labelBn}" else "Last Check-In: ${mood.labelEn}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface
                            )
                            Text(
                                text = if (isBn) mood.encouragementBn else mood.encouragementEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Smart Support Shortcuts (Consent-First, Never Auto-Diagnosing)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickHopePill(
                    title = if (isBn) "কামব্যাক" else "Comeback",
                    subtitle = "${hopePrefs.comebackChallenge.totalDays}-Day Plan",
                    color = AmberGold,
                    modifier = Modifier.weight(1f),
                    onClick = { onJumpToTab(2) }
                )
                QuickHopePill(
                    title = if (isBn) "সহায়তা" else "Help Now",
                    subtitle = "Not Alone",
                    color = Color(0xFFFB7185),
                    modifier = Modifier.weight(1f),
                    onClick = { onJumpToTab(4) }
                )
            }
        }

        // Never Give Up Wall Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "NEVER GIVE UP WALL",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                    color = GuardGreen
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "ALL" to "All",
                        "VOICE" to "Voice / Audio",
                        "STUDY" to "Student Motivation",
                        "LATER" to "Listen Later",
                        "SAVED" to "Saved"
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = wallFilter == code,
                            onClick = { wallFilter = code },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        // Live Firebase Motivation Cards
        if (activeWall.isNotEmpty()) {
            items(activeWall, key = { it.id }) { doc ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenMotivation(doc) },
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(text = doc.contentType, color = GuardGreen)
                                StatusPill(text = doc.category.replace("_", " "), color = AmberGold)
                            }
                            Row {
                                IconButton(
                                    onClick = { onToggleLater(doc.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = "Listen later",
                                        tint = if (doc.id in hopePrefs.listenLaterIds) AmberGold else cs.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleSave(doc.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        if (doc.id in hopePrefs.savedMotivationIds) Icons.Rounded.Star else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Save motivation",
                                        tint = if (doc.id in hopePrefs.savedMotivationIds) AmberGold else cs.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Text(
                            text = doc.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        Text(
                            text = doc.resolvedMessage(),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            // Built-in Offline Hope Library fallback
            items(HopeCatalog.builtInDailyHope, key = { it.id }) { card ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(text = card.category.replace("_", " "), color = GuardGreen)
                        Text(
                            text = card.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        Text(
                            text = card.message,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                            color = cs.onSurfaceVariant
                        )
                        Text(
                            text = "— ${card.source}",
                            style = MaterialTheme.typography.labelSmall,
                            color = GuardGreen
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickHopePill(
    title: String,
    subtitle: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = color)
        }
    }
}

@Composable
private fun HopeCalmTab(
    isBn: Boolean,
    calmCount: Int,
    onCalmCompleted: () -> Unit,
    motivations: List<MotivationDoc>,
    onOpenMotivation: (MotivationDoc) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    var breathingActive by remember { mutableStateOf(false) }
    var breathPhase by remember { mutableStateOf("Ready") }
    var cycleCount by remember { mutableIntStateOf(0) }
    var groundStep by remember { mutableIntStateOf(0) }
    var speakingId by remember { mutableStateOf<String?>(null) }

    val groundSteps = listOf(
        "5 • Look around and name 5 quiet things you can see.",
        "4 • Notice 4 things you can gently touch right now.",
        "3 • Listen softly for 3 distinct sounds around you.",
        "2 • Take note of 2 pleasant or neutral scents.",
        "1 • Say 1 kind sentence to yourself: 'I am doing my best today.'"
    )

    var ttsRef by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            try { ttsRef?.stop(); ttsRef?.shutdown() } catch (_: Exception) {}
        }
    }

    LaunchedEffect(breathingActive) {
        if (!breathingActive) {
            breathPhase = if (isBn) "প্রস্তুত" else "Ready"
            return@LaunchedEffect
        }
        while (breathingActive) {
            breathPhase = if (isBn) "শ্বাস নাও (৪ সে.)" else "Breathe In (4s)"
            delay(4000L)
            if (!breathingActive) break
            breathPhase = if (isBn) "ধরে রাখো (৪ সে.)" else "Hold Gently (4s)"
            delay(4000L)
            if (!breathingActive) break
            breathPhase = if (isBn) "ধীরে ছাড়ো (৬ সে.)" else "Exhale Slowly (6s)"
            delay(6000L)
            cycleCount += 1
            if (cycleCount % 3 == 0) onCalmCompleted()
        }
    }

    val inf = rememberInfiniteTransition(label = "calm_orb")
    val orbScale by inf.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_scale"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Calm Mode Breathing Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, GuardGreen.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isBn) "Calm Mode • শান্ত শ্বাস অনুশীলন" else "Calm Mode • 4-4-6 Breathing",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    Box(modifier = Modifier.size(168.dp), contentAlignment = Alignment.Center) {
                        val factor = if (breathingActive) orbScale else 0.78f
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.minDimension * 0.44f * factor
                            drawCircle(color = GuardGreen.copy(alpha = 0.16f), radius = r * 1.15f)
                            drawCircle(color = GuardGreen.copy(alpha = 0.32f), radius = r)
                            drawCircle(
                                color = GuardGreen,
                                radius = size.minDimension * 0.44f,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = breathPhase,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    Text(
                        text = "Cycles: $cycleCount • Total Calm Sessions: $calmCount",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = cs.onSurfaceVariant
                    )
                    Button(
                        onClick = { breathingActive = !breathingActive },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (breathingActive) AmberGold else GuardGreen,
                            contentColor = Color(0xFF061611)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("hope_calm_toggle")
                    ) {
                        Icon(if (breathingActive) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (breathingActive) "Stop Session" else "Start Calm Breathing", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Emotional Reset 5-4-3-2-1 Grounding Exercise
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Emotional Reset • 5-4-3-2-1 Grounding",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    Text(
                        text = groundSteps[groundStep],
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, lineHeight = 24.sp),
                        color = GuardGreen
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { groundStep = (groundStep + 1) % groundSteps.size },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Next Step (${groundStep + 1}/5)")
                        }
                        if (groundStep == groundSteps.lastIndex) {
                            Button(
                                onClick = {
                                    groundStep = 0
                                    onCalmCompleted()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GuardGreen, contentColor = Color(0xFF061611)),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Complete Reset")
                            }
                        }
                    }
                }
            }
        }

        // Voice of Hope Section
        item {
            Text(
                text = "VOICE OF HOPE • TAP TO LISTEN",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = AmberGold
            )
        }

        val voiceList = motivations.filter { it.audioUrl.isNotBlank() || it.speakMessageAloud }
        if (voiceList.isNotEmpty()) {
            items(voiceList.take(8), key = { it.id }) { doc ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = AmberGold)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(doc.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                            Text(doc.resolvedSource(), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        Button(
                            onClick = { onOpenMotivation(doc) },
                            colors = ButtonDefaults.buttonColors(containerColor = GuardGreen, contentColor = Color(0xFF061611)),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Listen")
                        }
                    }
                }
            }
        } else {
            items(HopeCatalog.builtInDailyHope.take(3), key = { "voice_${it.id}" }) { card ->
                val active = speakingId == card.id
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = GuardGreen)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(card.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                            Text(card.source, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        OutlinedButton(
                            onClick = {
                                if (active) {
                                    ttsRef?.stop()
                                    speakingId = null
                                } else {
                                    speakingId = card.id
                                    val spoken = "${card.title}. ${card.message}"
                                    ttsRef?.shutdown()
                                    ttsRef = TextToSpeech(context) { status ->
                                        if (status == TextToSpeech.SUCCESS) {
                                            val loc = if (spoken.any { it in '\u0980'..'\u09FF' }) Locale("bn", "BD") else Locale.US
                                            ttsRef?.language = loc
                                            ttsRef?.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, card.id)
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(if (active) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (active) "Stop" else "Voice")
                        }
                    }
                }
            }
        }
    }
}
