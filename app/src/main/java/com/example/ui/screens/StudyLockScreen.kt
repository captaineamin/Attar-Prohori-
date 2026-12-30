package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundscapePreset
import com.example.audio.SoundscapeUiState
import com.example.data.local.ExamCountdownEntity
import com.example.data.local.GuardSettingsState
import com.example.data.local.StudyLogEntry
import com.example.data.local.StudyPlanTier
import com.example.engine.AdultFilterEngine
import com.example.protection.GuardPermissionsStatus
import com.example.protection.InstalledAppInfo
import com.example.ui.components.OfflineSoundscapeCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldLightBg
import com.example.ui.theme.GoldCrest
import com.example.ui.theme.PureWhite
import com.example.ui.theme.AlarmCardBg
import com.example.ui.theme.AlarmCardBorder
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldSoft
import com.example.ui.theme.BlockCardBg
import com.example.ui.theme.BlockCardBorder
import com.example.ui.theme.BorderLight
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MathCardBg
import com.example.ui.theme.MathCardBorder
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleSoft
import com.example.ui.theme.ProtectionCardBg
import com.example.ui.theme.ProtectionCardBorder
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite
import com.example.widget.CountdownWidgetProvider
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

private val knownCommDisplayNames: Map<String, String> = mapOf(
    "com.android.dialer" to "Phone / Dialer",
    "com.google.android.dialer" to "Google Phone",
    "com.samsung.android.dialer" to "Samsung Phone",
    "com.miui.dialer" to "Xiaomi Phone",
    "com.android.contacts" to "Contacts",
    "com.google.android.contacts" to "Google Contacts",
    "com.miui.contacts" to "Xiaomi Contacts",
    "com.samsung.android.app.contacts" to "Samsung Contacts",
    "com.google.android.apps.messaging" to "Google Messages",
    "com.android.mms" to "Messages (SMS)",
    "com.samsung.android.messaging" to "Samsung Messages",
    "com.whatsapp" to "WhatsApp",
    "com.whatsapp.w4b" to "WhatsApp Business",
    "com.facebook.orca" to "Messenger",
    "com.facebook.mlite" to "Messenger Lite",
    "org.telegram.messenger" to "Telegram",
    "org.telegram.plus" to "Telegram Plus",
    "org.thunderdog.challegram" to "Telegram X",
    "com.imo.android.imoim" to "imo",
    "com.viber.voip" to "Viber",
    "org.thoughtcrime.securesms" to "Signal",
    "com.google.android.apps.tachyon" to "Google Meet / Duo",
    "com.google.android.apps.meetings" to "Google Meet",
    "us.zoom.videomeetings" to "Zoom"
)

private data class StudyWindowPreset(
    val label: String,
    val startMin: Int,
    val endMin: Int
)

@Composable
fun StudyLockScreen(
    settings: GuardSettingsState,
    installedApps: List<InstalledAppInfo>,
    permissions: GuardPermissionsStatus,
    onUpdateConfig: (
        enabled: Boolean,
        targetMinutes: Int,
        allDay: Boolean,
        windowStartMinute: Int,
        windowEndMinute: Int,
        blockAllNonComm: Boolean
    ) -> Unit,
    onLockStudyPlan: (
        tier: StudyPlanTier,
        targetMinutes: Int,
        allDay: Boolean,
        windowStartMinute: Int,
        windowEndMinute: Int,
        blockAllNonComm: Boolean
    ) -> Unit = { _, _, _, _, _, _ -> },
    onToggleCommApp: (packageName: String, allowed: Boolean) -> Unit,
    onOpenFocusMode: () -> Unit = {},
    exams: List<ExamCountdownEntity> = emptyList(),
    soundscapeState: SoundscapeUiState = SoundscapeUiState(),
    onAddExam: (title: String, subject: String, daysFromNow: Int) -> Unit = { _, _, _ -> },
    onDeleteExam: (Int) -> Unit = {},
    onSelectSoundscape: (SoundscapePreset) -> Unit = {},
    onSoundscapeVolumeChange: (Float) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var appSearchQuery by remember { mutableStateOf("") }
    var pendingPlanConfirm by remember { mutableStateOf<StudyPlanTier?>(null) }
    var showCustomTargetDialog by remember { mutableStateOf(false) }
    var showAddExamDialog by remember { mutableStateOf(false) }
    var examTitleInput by remember { mutableStateOf("") }
    var examSubjectInput by remember { mutableStateOf("Goal") }
    var examDaysInput by remember { mutableIntStateOf(14) }
    var pinnedWidgetId by remember { mutableIntStateOf(CountdownWidgetProvider.getPinnedId(context)) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    val planLocked = settings.isStudyPlanLocked(nowMillis)
    val lockedDaysLeft = if (planLocked) {
        (((settings.studyPlanLockedUntilMillis - nowMillis) + 86_399_999L) / 86_400_000L).toInt().coerceAtLeast(1)
    } else 0
    val unlockDateText = remember(settings.studyPlanLockedUntilMillis) {
        if (settings.studyPlanLockedUntilMillis > 0L) {
            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(settings.studyPlanLockedUntilMillis))
        } else ""
    }

    val targetMinutes = settings.studyDailyTargetMinutes.coerceAtLeast(5)
    val todayMinutes = settings.todayStudySeconds / 60
    val goalCompleted = todayMinutes >= targetMinutes
    val progressFraction = (settings.todayStudySeconds.toFloat() / (targetMinutes * 60f)).coerceIn(0f, 1f)

    val allTimeMinutes = settings.totalStudySecondsAllTime / 60
    val allTimeText = formatCompactStudyMinutes(allTimeMinutes)

    val targetPresets = remember { listOf(30, 60, 90, 120, 180) }
    val windowPresets = remember {
        listOf(
            StudyWindowPreset("Morning 6–10 AM", 6 * 60, 10 * 60),
            StudyWindowPreset("Afternoon 2–5 PM", 14 * 60, 17 * 60),
            StudyWindowPreset("Evening 6–10 PM", 18 * 60, 22 * 60),
            StudyWindowPreset("Night 8–11:30 PM", 20 * 60, 23 * 60 + 30)
        )
    }

    val mergedApps = remember(installedApps, appSearchQuery, settings.allowedCommPackages) {
        val byPkg = linkedMapOf<String, String>()
        installedApps.forEach { info ->
            if (!AdultFilterEngine.isKeyboardPackage(info.packageName) &&
                info.packageName != context.packageName
            ) {
                byPkg[info.packageName] = info.appName
            }
        }
        knownCommDisplayNames.forEach { (pkg, friendly) ->
            if (!byPkg.containsKey(pkg)) {
                byPkg[pkg] = friendly
            }
        }
        settings.allowedCommPackages.forEach { pkg ->
            if (!byPkg.containsKey(pkg) && pkg != "com.android.incallui" && pkg != "com.android.server.telecom") {
                byPkg[pkg] = knownCommDisplayNames[pkg] ?: pkg
            }
        }

        val query = appSearchQuery.trim().lowercase(Locale.US)
        byPkg.entries
            .filter { (pkg, label) ->
                if (query.isEmpty()) true
                else label.lowercase(Locale.US).contains(query) || pkg.lowercase(Locale.US).contains(query)
            }
            .sortedWith(
                compareByDescending<Map.Entry<String, String>> { it.key in settings.allowedCommPackages }
                    .thenBy { it.value.lowercase(Locale.US) }
            )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite),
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
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("study_lock_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = InkPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SMART STUDY LOCK & SCHEDULE",
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.1.sp),
                        color = NeonBlueSoft
                    )
                    Text(
                        text = "Smart Study Lock",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = InkPrimary
                    )
                }
                StatusPill(
                    text = if (goalCompleted) {
                        "Goal Done"
                    } else if (settings.studyLockEnabled) {
                        "Lock Active"
                    } else {
                        "Lock Off"
                    },
                    color = if (goalCompleted) GuardGreenSoft else if (settings.studyLockEnabled) AmberGoldSoft else InkMuted
                )
            }

            if (!permissions.accessibilityEnabled) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BlockCardBg,
                    border = BorderStroke(1.dp, BlockCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Enable Accessibility Guard in Protection settings so Smart Study Lock can block distracting apps automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberGoldSoft,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // Daily Goal Progress Hero Card + Focus Sanctuary Launch
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, if (goalCompleted) ProtectionCardBorder else AlarmCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            if (goalCompleted) ProtectionCardBg else SurfaceCard
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Today's Study Progress",
                                style = MaterialTheme.typography.labelMedium,
                                color = InkSecondary
                            )
                            Text(
                                text = "$todayMinutes / $targetMinutes min",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = if (goalCompleted) GuardGreenSoft else NeonBlueSoft
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Total Logged",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary
                            )
                            Text(
                                text = allTimeText,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = InkPrimary
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        color = if (goalCompleted) GuardGreenSoft else NeonBlueSoft,
                        trackColor = SurfaceSoft
                    )

                    Text(
                        text = if (goalCompleted) {
                            "Daily study target completed! Blocked social & distraction apps are unlocked for today."
                        } else {
                            "${(targetMinutes - todayMinutes).coerceAtLeast(1)} minutes remaining in Focus Sanctuary to unlock blocked apps."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (goalCompleted) GuardGreenSoft else InkSecondary
                    )

                    Button(
                        onClick = onOpenFocusMode,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("study_lock_open_focus_mode_btn")
                    ) {
                        Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = GoldCrest)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "Start Focus Sanctuary Session",
                            fontWeight = FontWeight.Bold,
                            color = PureWhite
                        )
                    }
                }
            }

            // Offline Focus Soundscape Strip
            OfflineSoundscapeCard(
                soundscapeState = soundscapeState,
                onSelectPreset = onSelectSoundscape,
                onVolumeChange = onSoundscapeVolumeChange
            )

            // Custom Countdowns & Home-Screen Widget Card
            val countdownDateFmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("study_exam_countdown_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Countdowns & Home Widget",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = InkPrimary
                            )
                            Text(
                                text = "Track any exam, goal, project, or event — pin live to your phone home screen.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        Spacer(modifier = Modifier.size(8.dp))
                        OutlinedButton(
                            onClick = { showAddExamDialog = true },
                            border = BorderStroke(1.dp, DeepEmerald),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_exam_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Add", color = DeepEmerald, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (exams.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceSoft,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No countdowns yet. Tap Add to create one for an Exam, Goal, Ramadan, Project, or Launch — then tap Pin Widget to show it on your home screen.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        exams.forEach { exam ->
                            val diffMs = (exam.examDateMillis - nowMillis).coerceAtLeast(0L)
                            val daysLeft = ceil(diffMs / 86_400_000.0).toInt().coerceAtLeast(0)
                            val isPinned = pinnedWidgetId == exam.id
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isPinned) EmeraldLightBg else SurfaceSoft,
                                border = BorderStroke(
                                    1.dp,
                                    if (isPinned) DeepEmerald.copy(alpha = 0.65f) else BorderLight
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = DeepEmerald
                                        ) {
                                            Text(
                                                text = if (diffMs <= 0L) "TODAY" else "${daysLeft}d",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = MonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = PureWhite,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = exam.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = InkPrimary,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = "${exam.subject} • ${countdownDateFmt.format(Date(exam.examDateMillis))}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkSecondary,
                                                maxLines = 1
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                onDeleteExam(exam.id)
                                                if (pinnedWidgetId == exam.id) pinnedWidgetId = -1
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("delete_exam_${exam.id}")
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete countdown", tint = AlertRed)
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isPinned) "Shown on Home Screen Widget" else "Ready to pin on home screen",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isPinned) DeepEmerald else InkSecondary,
                                            fontWeight = if (isPinned) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                val requested = CountdownWidgetProvider.pinCountdownToHome(
                                                    context = context,
                                                    id = exam.id,
                                                    title = exam.title,
                                                    category = exam.subject,
                                                    targetMillis = exam.examDateMillis
                                                )
                                                pinnedWidgetId = exam.id
                                                val msg = if (requested) {
                                                    "Widget updated! Confirm placement on your home screen."
                                                } else {
                                                    "Active widget updated! Long-press home screen → Widgets → SOLDIER Countdown."
                                                }
                                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                            },
                                            border = BorderStroke(1.dp, if (isPinned) GoldCrest else DeepEmerald),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("pin_countdown_widget_${exam.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Star,
                                                contentDescription = null,
                                                tint = if (isPinned) AmberGoldSoft else DeepEmerald,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.size(4.dp))
                                            Text(
                                                text = if (isPinned) "Pinned" else "Pin Widget",
                                                color = if (isPinned) AmberGoldSoft else DeepEmerald,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showAddExamDialog) {
                val presetCategories = listOf("Exam", "Goal", "Project", "Ramadan", "Event", "Custom")
                val targetPreviewMillis = nowMillis + examDaysInput * 86_400_000L
                AlertDialog(
                    onDismissRequest = { showAddExamDialog = false },
                    containerColor = SurfaceWhite,
                    title = {
                        Text(
                            "New Custom Countdown",
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = examTitleInput,
                                onValueChange = { examTitleInput = it },
                                label = { Text("Title (Exam, Launch, Trip, Goal…)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("exam_title_input")
                            )
                            Text(
                                "Category",
                                style = MaterialTheme.typography.labelMedium,
                                color = InkSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                presetCategories.forEach { cat ->
                                    FilterChip(
                                        selected = examSubjectInput.equals(cat, ignoreCase = true),
                                        onClick = { examSubjectInput = cat },
                                        label = { Text(cat) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = examSubjectInput,
                                onValueChange = { examSubjectInput = it },
                                label = { Text("Category Label") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("exam_subject_input")
                            )
                            Text(
                                "Target: ${countdownDateFmt.format(Date(targetPreviewMillis))} ($examDaysInput days)",
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepEmerald,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(1, 3, 7, 14, 30, 60, 90, 365).forEach { days ->
                                    FilterChip(
                                        selected = examDaysInput == days,
                                        onClick = { examDaysInput = days },
                                        label = { Text("${days}d") }
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val cal = Calendar.getInstance().apply {
                                        timeInMillis = targetPreviewMillis
                                    }
                                    DatePickerDialog(
                                        context,
                                        { _, year, month, dayOfMonth ->
                                            val chosen = Calendar.getInstance().apply {
                                                set(year, month, dayOfMonth, 23, 59, 0)
                                                set(Calendar.MILLISECOND, 0)
                                            }.timeInMillis
                                            val diffDays = ceil((chosen - System.currentTimeMillis()) / 86_400_000.0)
                                                .toInt()
                                                .coerceIn(1, 3650)
                                            examDaysInput = diffDays
                                        },
                                        cal.get(Calendar.YEAR),
                                        cal.get(Calendar.MONTH),
                                        cal.get(Calendar.DAY_OF_MONTH)
                                    ).apply {
                                        datePicker.minDate = System.currentTimeMillis() + 86_400_000L
                                    }.show()
                                },
                                border = BorderStroke(1.dp, DeepEmerald),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pick_countdown_date_button")
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Pick Exact Date", color = DeepEmerald, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val cleanTitle = examTitleInput.trim().ifBlank { "My Target" }
                                val cleanSubj = examSubjectInput.trim().ifBlank { "Goal" }
                                val targetMillis = System.currentTimeMillis() + examDaysInput * 86_400_000L
                                onAddExam(cleanTitle, cleanSubj, examDaysInput)
                                CountdownWidgetProvider.saveAndRefresh(
                                    context = context,
                                    id = 0,
                                    title = cleanTitle,
                                    category = cleanSubj,
                                    targetMillis = targetMillis
                                )
                                examTitleInput = ""
                                examSubjectInput = "Goal"
                                showAddExamDialog = false
                                Toast.makeText(context, "Countdown saved & ready to pin!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeepEmerald,
                                contentColor = PureWhite
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("confirm_add_exam_button")
                        ) {
                            Text("Save", color = PureWhite, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { showAddExamDialog = false },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Cancel", color = InkSecondary)
                        }
                    }
                )
            }

            // Smart Lock Time Selection & Schedule Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, AlarmCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = NeonBlueSoft)
                            Column {
                                Text(
                                    text = "Enable Smart Study Lock",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = InkPrimary
                                )
                                Text(
                                    text = "Blocks distracting apps until daily study time target is met",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                        Switch(
                            checked = settings.studyLockEnabled,
                            enabled = !planLocked || !settings.studyLockEnabled,
                            onCheckedChange = { enabled ->
                                if (planLocked && !enabled) return@Switch
                                onUpdateConfig(
                                    enabled,
                                    settings.studyDailyTargetMinutes,
                                    settings.studyScheduleAllDay,
                                    settings.studyWindowStartMinute,
                                    settings.studyWindowEndMinute,
                                    settings.studyBlockAllNonCommApps
                                )
                            },
                            modifier = Modifier.testTag("study_lock_master_switch")
                        )
                    }

                    // Study Time Selection: Presets + Custom Hours/Minutes
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (planLocked) {
                                    "Daily Study Time (Min ${settings.studyDailyTargetMinutes}m locked)"
                                } else {
                                    "Select Daily Study Time"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = InkPrimary
                            )
                            Text(
                                text = "Selected: ${formatCompactStudyMinutes(targetMinutes)} ($targetMinutes min/day)",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonBlueSoft
                            )
                        }
                        OutlinedButton(
                            onClick = { showCustomTargetDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AlarmCardBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("study_lock_custom_time_btn")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Custom study duration", modifier = Modifier.size(16.dp), tint = NeonBlueSoft)
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Custom Time", color = NeonBlueSoft)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        targetPresets.forEach { mins ->
                            val allowedTarget = !planLocked || mins >= settings.studyDailyTargetMinutes
                            val label = if (mins >= 60 && mins % 60 == 0) "${mins / 60}h (${mins}m)" else "${mins}m"
                            FilterChip(
                                selected = settings.studyDailyTargetMinutes == mins,
                                enabled = allowedTarget,
                                onClick = {
                                    if (!allowedTarget) return@FilterChip
                                    onUpdateConfig(
                                        settings.studyLockEnabled,
                                        mins,
                                        settings.studyScheduleAllDay,
                                        settings.studyWindowStartMinute,
                                        settings.studyWindowEndMinute,
                                        settings.studyBlockAllNonCommApps
                                    )
                                },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonBlue.copy(alpha = 0.15f),
                                    selectedLabelColor = NeonBlueSoft
                                ),
                                modifier = Modifier.testTag("study_target_chip_$mins")
                            )
                        }
                    }

                    // Schedule Toggle: All Day vs Specific Time Window
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = InkSecondary)
                            Column {
                                Text(
                                    text = "Enforce All Day",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = InkPrimary
                                )
                                Text(
                                    text = "Turn off to choose start & end lock times",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                        Switch(
                            checked = settings.studyScheduleAllDay,
                            onCheckedChange = { allDay ->
                                onUpdateConfig(
                                    settings.studyLockEnabled,
                                    settings.studyDailyTargetMinutes,
                                    allDay,
                                    settings.studyWindowStartMinute,
                                    settings.studyWindowEndMinute,
                                    settings.studyBlockAllNonCommApps
                                )
                            },
                            modifier = Modifier.testTag("study_lock_all_day_switch")
                        )
                    }

                    if (!settings.studyScheduleAllDay) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            windowPresets.forEach { preset ->
                                val selected = settings.studyWindowStartMinute == preset.startMin &&
                                    settings.studyWindowEndMinute == preset.endMin
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateConfig(
                                            settings.studyLockEnabled,
                                            settings.studyDailyTargetMinutes,
                                            false,
                                            preset.startMin,
                                            preset.endMin,
                                            settings.studyBlockAllNonCommApps
                                        )
                                    },
                                    label = { Text(preset.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NeonPurple.copy(alpha = 0.14f),
                                        selectedLabelColor = NeonPurpleSoft
                                    )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val h = settings.studyWindowStartMinute / 60
                                    val m = settings.studyWindowStartMinute % 60
                                    TimePickerDialog(context, { _, pickedH, pickedM ->
                                        onUpdateConfig(
                                            settings.studyLockEnabled,
                                            settings.studyDailyTargetMinutes,
                                            false,
                                            pickedH * 60 + pickedM,
                                            settings.studyWindowEndMinute,
                                            settings.studyBlockAllNonCommApps
                                        )
                                    }, h, m, false).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("study_lock_start_time_btn")
                            ) {
                                Text("Start: ${formatMinuteOfDay(settings.studyWindowStartMinute)}")
                            }

                            OutlinedButton(
                                onClick = {
                                    val h = settings.studyWindowEndMinute / 60
                                    val m = settings.studyWindowEndMinute % 60
                                    TimePickerDialog(context, { _, pickedH, pickedM ->
                                        onUpdateConfig(
                                            settings.studyLockEnabled,
                                            settings.studyDailyTargetMinutes,
                                            false,
                                            settings.studyWindowStartMinute,
                                            pickedH * 60 + pickedM,
                                            settings.studyBlockAllNonCommApps
                                        )
                                    }, h, m, false).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("study_lock_end_time_btn")
                            ) {
                                Text("End: ${formatMinuteOfDay(settings.studyWindowEndMinute)}")
                            }
                        }
                    }

                    // Block Mode Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Block All Non-Communication Apps",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = InkPrimary
                            )
                            Text(
                                text = if (settings.studyBlockAllNonCommApps) {
                                    "Strict: Only selected Communication apps, Keyboards & SOLDIER stay open."
                                } else {
                                    "Social Only: Blocks YouTube & Social Media apps while keeping utility apps open."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        Switch(
                            checked = settings.studyBlockAllNonCommApps,
                            onCheckedChange = { strict ->
                                onUpdateConfig(
                                    settings.studyLockEnabled,
                                    settings.studyDailyTargetMinutes,
                                    settings.studyScheduleAllDay,
                                    settings.studyWindowStartMinute,
                                    settings.studyWindowEndMinute,
                                    strict
                                )
                            },
                            modifier = Modifier.testTag("study_lock_strict_mode_switch")
                        )
                    }
                }
            }

            // Unbreakable Study Commitment Plans (7-Day, Monthly, Yearly)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (planLocked) ProtectionCardBg else SurfaceCard,
                border = BorderStroke(1.5.dp, if (planLocked) GuardGreen else AmberGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = if (planLocked) GuardGreen else AmberGoldSoft)
                            Column {
                                Text(
                                    text = "Study Commitment Contract",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = InkPrimary
                                )
                                Text(
                                    text = if (planLocked) {
                                        "${settings.resolvedStudyPlanTier.displayName} active • $lockedDaysLeft day(s) remaining"
                                    } else {
                                        "Lock a 7-Day, Monthly (30d), or Yearly (365d) contract — unbreakable until finished"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                        if (planLocked) {
                            StatusPill(text = settings.resolvedStudyPlanTier.badgeLabel, color = GuardGreen)
                        }
                    }

                    if (planLocked) {
                        Text(
                            text = "Locked until: $unlockDateText. Study Lock cannot be disabled and your daily target (${settings.studyDailyTargetMinutes}m) cannot be lowered during this commitment.",
                            style = MaterialTheme.typography.bodySmall,
                            color = GuardGreenSoft
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                StudyPlanTier.DAYS_7,
                                StudyPlanTier.MONTHLY,
                                StudyPlanTier.YEARLY
                            ).forEach { tier ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = SurfaceSoft,
                                    border = BorderStroke(1.dp, BorderLight),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = tier.displayName,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = InkPrimary
                                                )
                                                StatusPill(text = tier.badgeLabel, color = NeonBlueSoft)
                                            }
                                            Text(
                                                text = tier.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkSecondary
                                            )
                                        }
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Button(
                                            onClick = { pendingPlanConfirm = tier },
                                            colors = ButtonDefaults.buttonColors(containerColor = AmberGoldSoft),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("lock_plan_btn_${tier.name.lowercase()}")
                                        ) {
                                            Text("Lock")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Always-Open Communication Apps
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, ProtectionCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, tint = GuardGreenSoft)
                        Column {
                            Text(
                                text = "Always-Open Communication Apps",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = InkPrimary
                            )
                            Text(
                                text = "Phone, SMS, WhatsApp, Messenger & selected apps stay usable even during Study Lock.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }

                    OutlinedTextField(
                        value = appSearchQuery,
                        onValueChange = { appSearchQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        label = { Text("Search apps...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        mergedApps.take(30).forEach { (pkg, label) ->
                            val isAllowed = pkg in settings.allowedCommPackages
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isAllowed) ProtectionCardBg.copy(alpha = 0.65f) else SurfaceSoft,
                                border = BorderStroke(1.dp, if (isAllowed) ProtectionCardBorder else BorderLight),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleCommApp(pkg, !isAllowed) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = InkPrimary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = pkg,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkMuted,
                                            maxLines = 1
                                        )
                                    }
                                    Switch(
                                        checked = isAllowed,
                                        onCheckedChange = { checked -> onToggleCommApp(pkg, checked) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Study Log History
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = NeonBlueSoft)
                        Text(
                            text = "Smart Study Log",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = InkPrimary
                        )
                    }

                    if (settings.studyLogs.isEmpty()) {
                        Text(
                            text = "No logged study sessions yet. Start Focus Sanctuary to log study time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    } else {
                        settings.studyLogs.take(15).forEach { entry ->
                            StudyLogRow(entry = entry)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }

        if (showCustomTargetDialog) {
            CustomStudyTargetDialog(
                initialMinutes = targetMinutes,
                minAllowedMinutes = if (planLocked) settings.studyDailyTargetMinutes else 5,
                onDismiss = { showCustomTargetDialog = false },
                onConfirm = { pickedMinutes ->
                    onUpdateConfig(
                        settings.studyLockEnabled,
                        pickedMinutes,
                        settings.studyScheduleAllDay,
                        settings.studyWindowStartMinute,
                        settings.studyWindowEndMinute,
                        settings.studyBlockAllNonCommApps
                    )
                    showCustomTargetDialog = false
                }
            )
        }

        val chosenTier = pendingPlanConfirm
        if (chosenTier != null) {
            AlertDialog(
                onDismissRequest = { pendingPlanConfirm = null },
                title = {
                    Text(
                        text = "Confirm ${chosenTier.displayName}?",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = "Once you lock ${chosenTier.badgeLabel} with a ${settings.studyDailyTargetMinutes}m/day target, you CANNOT cancel, disable Study Lock, or lower your daily goal for the next ${chosenTier.durationDays} days."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onLockStudyPlan(
                                chosenTier,
                                maxOf(15, settings.studyDailyTargetMinutes),
                                settings.studyScheduleAllDay,
                                settings.studyWindowStartMinute,
                                settings.studyWindowEndMinute,
                                settings.studyBlockAllNonCommApps
                            )
                            pendingPlanConfirm = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AlertRed)
                    ) {
                        Text("Lock Study Plan (${chosenTier.durationDays}d)")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingPlanConfirm = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun CustomStudyTargetDialog(
    initialMinutes: Int,
    minAllowedMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var hours by remember { mutableIntStateOf((initialMinutes / 60).coerceIn(0, 12)) }
    var mins by remember { mutableIntStateOf((initialMinutes % 60 / 5) * 5) }
    val totalMinutes = (hours * 60 + mins).coerceIn(minAllowedMinutes, 720)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        title = {
            Text(
                text = "Set Custom Daily Study Time",
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Select Hours",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (0..8).forEach { h ->
                        FilterChip(
                            selected = hours == h,
                            onClick = { hours = h },
                            label = { Text("${h}h") }
                        )
                    }
                }

                Text(
                    text = "Select Minutes",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0, 10, 15, 20, 30, 45).forEach { m ->
                        FilterChip(
                            selected = mins == m,
                            onClick = { mins = m },
                            label = { Text("${m}m") }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MathCardBg,
                    border = BorderStroke(1.dp, MathCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = formatCompactStudyMinutes(totalMinutes),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = NeonBlueSoft
                        )
                        Text(
                            text = if (totalMinutes <= minAllowedMinutes && minAllowedMinutes > 5) {
                                "Minimum $minAllowedMinutes min locked by active plan"
                            } else {
                                "$totalMinutes minutes daily study goal"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(totalMinutes) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonBlueSoft),
                modifier = Modifier.testTag("confirm_custom_study_time_btn")
            ) {
                Text("Save Target")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun StudyLogRow(entry: StudyLogEntry) {
    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }
    val timeLabel = remember(entry.timestampMillis) {
        if (entry.timestampMillis > 0L) dateFormat.format(Date(entry.timestampMillis)) else entry.dateKey
    }
    val mins = maxOf(1, (entry.durationSeconds + 30) / 60)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceSoft,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = NeonBlueSoft, modifier = Modifier.size(18.dp))
                Column {
                    Text(
                        text = entry.subject,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = InkPrimary
                    )
                    Text(
                        text = "${entry.source} • $timeLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary
                    )
                }
            }
            StatusPill(text = "+${mins}m", color = GuardGreenSoft)
        }
    }
}

private fun formatCompactStudyMinutes(totalMinutes: Int): String {
    val h = totalMinutes / 60
    val m = totalMinutes % 60
    return if (h > 0 && m > 0) "${h}h ${m}m" else if (h > 0) "${h}h" else "${m}m"
}

private fun formatMinuteOfDay(minuteOfDay: Int): String {
    val h24 = (minuteOfDay / 60) % 24
    val m = minuteOfDay % 60
    val amPm = if (h24 < 12) "AM" else "PM"
    val h12 = when {
        h24 == 0 -> 12
        h24 > 12 -> h24 - 12
        else -> h24
    }
    return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
}
