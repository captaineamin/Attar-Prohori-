package com.example.soul.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.soul.ConsultationMode
import com.example.soul.SoulCourseDoc
import com.example.soul.SoulCourseProgressDoc
import com.example.soul.SoulDomain
import com.example.soul.SoulLocations
import com.example.soul.SoulScholarDoc
import com.example.soul.SoulUiState
import com.example.soul.SoulValidators
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberGold
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.PureWhite

@Composable
fun UnstoppableSoulScreen(
    language: String,
    isAdmin: Boolean,
    uiState: SoulUiState,
    onToggleLesson: (courseId: String, lessonId: String) -> Unit,
    onSaveReflection: (courseId: String, note: String) -> Unit,
    onSubmitScholarApplication: (ScholarFormPayload, onDone: () -> Unit) -> Unit,
    onDismissStatus: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onBack: () -> Unit
) {
    val isBangla = language.startsWith("bn", ignoreCase = true)
    val cs = MaterialTheme.colorScheme
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedDomainFilter by remember { mutableStateOf<SoulDomain?>(null) }
    var activeCourse by remember { mutableStateOf<SoulCourseDoc?>(null) }
    var showApplyScholarDialog by remember { mutableStateOf(false) }
    var activeVideo by remember { mutableStateOf<Pair<String, String>?>(null) }

    val activeCourseCount = uiState.activeCourses.size
    val liveCount = uiState.activeLiveCount

    Scaffold(
        containerColor = cs.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(color = cs.surface, border = BorderStroke(1.dp, cs.outlineVariant)) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("soul_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onSurface)
                            }
                            Column {
                                Text(
                                    text = "Unstoppable Soul",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isBangla) "কোর্স • লাইভ ক্লাস • কল ও WhatsApp আলেম নেটওয়ার্ক" else "Courses • Live Classes • Call & WhatsApp Scholars",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeepEmerald
                                )
                            }
                        }
                        if (isAdmin) {
                            OutlinedButton(
                                onClick = onOpenAdminPanel,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("soul_open_admin_button"),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Admin", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }

                    val tabs = listOf(
                        0 to if (isBangla) "মূল পাতা" else "Overview",
                        1 to if (isBangla) "কোর্স ($activeCourseCount)" else "Courses ($activeCourseCount)",
                        2 to (if (liveCount > 0) {
                            if (isBangla) "● লাইভ ($liveCount)" else "● Live ($liveCount)"
                        } else {
                            if (isBangla) "লাইভ ক্লাস" else "Live Classes"
                        }),
                        3 to if (isBangla) "আলেম খুঁজুন" else "Scholars"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        tabs.forEach { (id, label) ->
                            FilterChip(
                                selected = selectedTab == id,
                                onClick = { selectedTab = id },
                                label = { Text(label) },
                                modifier = Modifier.testTag("soul_tab_$id")
                            )
                        }
                    }
                    if (uiState.isBusy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = DeepEmerald)
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
            ) {
                uiState.statusMessage?.let { msg ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = DeepEmerald.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = cs.onSurface, modifier = Modifier.weight(1f))
                            IconButton(onClick = onDismissStatus) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                when (selectedTab) {
                    0 -> SoulOverviewTab(
                        isBangla = isBangla,
                        uiState = uiState,
                        onPickDomain = { domain ->
                            selectedDomainFilter = domain
                            selectedTab = 1
                        },
                        onOpenCourses = { selectedTab = 1 },
                        onOpenLive = { selectedTab = 2 },
                        onOpenScholars = { selectedTab = 3 }
                    )
                    1 -> SoulCoursesTab(
                        isBangla = isBangla,
                        courses = uiState.activeCourses,
                        progressByCourse = uiState.progressByCourse,
                        domainFilter = selectedDomainFilter,
                        onDomainFilterChange = { selectedDomainFilter = it },
                        onSelectCourse = { activeCourse = it }
                    )
                    2 -> SoulLiveClassesTab(
                        isBangla = isBangla,
                        liveClasses = uiState.liveClasses,
                        onPlayYouTubeInApp = { vid, title -> activeVideo = vid to title }
                    )
                    3 -> SoulScholarsTab(
                        isBangla = isBangla,
                        verifiedScholars = uiState.verifiedScholars,
                        myApplications = uiState.myScholarApplications,
                        initialDomainFilter = selectedDomainFilter,
                        onApplyClick = { showApplyScholarDialog = true }
                    )
                }
            }
        }
    }

    activeCourse?.let { course ->
        SoulCourseDetailDialog(
            isBangla = isBangla,
            course = course,
            progress = uiState.progressByCourse[course.resolvedCourseId()],
            onToggleLesson = { lessonId -> onToggleLesson(course.resolvedCourseId(), lessonId) },
            onSaveReflection = { note -> onSaveReflection(course.resolvedCourseId(), note) },
            onPlayYouTubeInApp = { vid, title -> activeVideo = vid to title },
            onDismiss = { activeCourse = null }
        )
    }

    activeVideo?.let { (videoId, title) ->
        YouTubePlayerDialog(
            videoId = videoId,
            title = title,
            isBangla = isBangla,
            onDismiss = { activeVideo = null }
        )
    }

    if (showApplyScholarDialog) {
        ScholarApplicationDialog(
            isBangla = isBangla,
            isAdminMode = false,
            isBusy = uiState.isBusy,
            onDismiss = { showApplyScholarDialog = false },
            onSubmit = { payload ->
                onSubmitScholarApplication(payload) { showApplyScholarDialog = false }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SoulOverviewTab(
    isBangla: Boolean,
    uiState: SoulUiState,
    onPickDomain: (SoulDomain) -> Unit,
    onOpenCourses: () -> Unit,
    onOpenLive: () -> Unit,
    onOpenScholars: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .floatingParallax(seed = 0, amplitudeDp = 3.5f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(DeepEmerald, Color(0xFF064E3B))))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                        text = if (isBangla) "কম খরচে সরাসরি কল ও WhatsApp সাপোর্ট" else "DIRECT CALL & WHATSAPP • LOW COST",
                        color = AmberGold
                    )
                    Text(
                        text = if (isBangla) "আপনি একা নন — শিখুন ও নতুন করে শুরু করুন" else "Never Walk Alone. Learn & Rebuild.",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = PureWhite
                    )
                    Text(
                        text = if (isBangla) {
                            "YouTube ভিডিও কোর্স, লাইভ ক্লাস, এবং আপনার বিভাগ-জেলা-উপজেলা-ইউনিয়নের যাচাইকৃত আলেমের নাম, ঠিকানা ও সরাসরি কল, SMS বা WhatsApp বাটন।"
                        } else {
                            "YouTube video courses, live classes, and verified local scholars with address plus direct Call, SMS & WhatsApp buttons."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.9f)
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onOpenScholars,
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = Color(0xFF0A0A0C)),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(if (isBangla) "স্থানীয় আলেম খুঁজুন" else "Find Local Scholar", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onOpenLive,
                            border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                if (uiState.activeLiveCount > 0) {
                                    if (isBangla) "● এখন লাইভ (${uiState.activeLiveCount})" else "● Live Now (${uiState.activeLiveCount})"
                                } else {
                                    if (isBangla) "লাইভ ক্লাস" else "Live Classes"
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenCourses,
                            border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(if (isBangla) "ভিডিও কোর্স" else "Video Courses")
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SoulMetricTile(
                    label = if (isBangla) "সম্পন্ন পাঠ" else "Lessons Done",
                    value = "${uiState.totalCompletedLessons}/${uiState.totalLessonsAvailable}",
                    accent = DeepEmerald,
                    modifier = Modifier.weight(1f)
                )
                SoulMetricTile(
                    label = if (isBangla) "লাইভ / রিপ্লে" else "Live Classes",
                    value = "${uiState.liveClasses.count { it.active }}",
                    accent = AlertRed,
                    modifier = Modifier.weight(1f)
                )
                SoulMetricTile(
                    label = if (isBangla) "যাচাইকৃত আলেম" else "Scholars",
                    value = "${uiState.verifiedScholars.size}",
                    accent = AmberGold,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item { SoulPrivacyPledgeBanner(isBangla = isBangla) }
        item { SoulCrisisSupportBanner(isBangla = isBangla) }

        item {
            Text(
                text = if (isBangla) "৭টি প্রধান সহায়তা ক্ষেত্র" else "7 Core Support Pillars",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(SoulDomain.entries) { domain ->
            val accent = domainColor(domain)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onPickDomain(domain) }
                    .testTag("soul_domain_${domain.code}"),
                shape = RoundedCornerShape(18.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(domainIcon(domain), contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(domain.title(isBangla), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text(domain.subtitle(isBangla), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun SoulCoursesTab(
    isBangla: Boolean,
    courses: List<SoulCourseDoc>,
    progressByCourse: Map<String, SoulCourseProgressDoc>,
    domainFilter: SoulDomain?,
    onDomainFilterChange: (SoulDomain?) -> Unit,
    onSelectCourse: (SoulCourseDoc) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val filtered = remember(courses, domainFilter) {
        if (domainFilter == null) courses else courses.filter { it.resolvedDomain() == domainFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = domainFilter == null,
                    onClick = { onDomainFilterChange(null) },
                    label = { Text(if (isBangla) "সব কোর্স" else "All Tracks") }
                )
                SoulDomain.entries.forEach { d ->
                    FilterChip(
                        selected = domainFilter == d,
                        onClick = { onDomainFilterChange(if (domainFilter == d) null else d) },
                        label = { Text(d.shortLabel(isBangla)) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                SoulEmptyCard(
                    title = if (isBangla) "এই বিভাগে কোর্স নেই" else "No courses in this category",
                    subtitle = if (isBangla) "অন্য বিভাগ নির্বাচন করুন।" else "Try selecting All Tracks."
                )
            }
        }

        items(filtered, key = { it.resolvedCourseId() }) { course ->
            val lessons = course.parsedLessons()
            val doneIds = progressByCourse[course.resolvedCourseId()]?.completedLessonIds.orEmpty()
            val doneCount = lessons.count { it.lessonId in doneIds }
            val videoCount = (if (course.youtubeUrl.isNotBlank()) 1 else 0) + lessons.count { it.youtubeUrl.isNotBlank() }
            val frac = if (lessons.isEmpty()) 0f else doneCount.toFloat() / lessons.size.toFloat()
            val accent = domainColor(course.resolvedDomain())

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelectCourse(course) }
                    .testTag("soul_course_${course.resolvedCourseId()}"),
                shape = RoundedCornerShape(18.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(text = course.resolvedDomain().shortLabel(isBangla), color = accent)
                            if (videoCount > 0) {
                                StatusPill(
                                    text = if (isBangla) "▶ $videoCount ভিডিও" else "▶ $videoCount video",
                                    color = AlertRed
                                )
                            }
                        }
                        Text(
                            text = "${course.estimatedMinutes} min • $doneCount/${lessons.size}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onSurfaceVariant
                        )
                    }
                    Text(course.title(isBangla), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    Text(course.summary(isBangla), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    LinearProgressIndicator(
                        progress = { frac },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                        color = accent,
                        trackColor = accent.copy(alpha = 0.15f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SoulCourseDetailDialog(
    isBangla: Boolean,
    course: SoulCourseDoc,
    progress: SoulCourseProgressDoc?,
    onToggleLesson: (String) -> Unit,
    onSaveReflection: (String) -> Unit,
    onPlayYouTubeInApp: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val lessons = remember(course) { course.parsedLessons() }
    val doneSet = remember(progress) { progress?.completedLessonIds.orEmpty().toSet() }
    var note by remember(course.resolvedCourseId(), progress?.reflectionNote) {
        mutableStateOf(progress?.reflectionNote.orEmpty())
    }
    var dirtyNote by remember(course.resolvedCourseId()) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {
            if (dirtyNote && note != progress?.reflectionNote.orEmpty()) {
                onSaveReflection(note)
            }
            onDismiss()
        },
        title = { Text(course.title(isBangla), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(course.summary(isBangla), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                if (course.youtubeUrl.isNotBlank()) {
                    YouTubeVideoCard(
                        videoUrl = course.youtubeUrl,
                        label = if (isBangla) "কোর্স ভিডিও লেকচার" else "Course Video Lecture",
                        isBangla = isBangla,
                        onPlayInApp = { vid -> onPlayYouTubeInApp(vid, course.title(isBangla)) }
                    )
                }
                HorizontalDivider()
                lessons.forEachIndexed { index, lesson ->
                    val done = lesson.lessonId in doneSet
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleLesson(lesson.lessonId) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (done) GuardGreen.copy(alpha = 0.1f) else cs.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, if (done) GuardGreen.copy(alpha = 0.4f) else cs.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (done) GuardGreen else cs.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = "${index + 1}. ${lesson.title(isBangla)} (${lesson.minutes}m)",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurface
                                    )
                                    Text(lesson.summary(isBangla), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                    Text(
                                        text = (if (isBangla) "অনুশীলন: " else "Practice: ") + lesson.practice(isBangla),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = DeepEmerald
                                    )
                                }
                            }
                            if (lesson.youtubeUrl.isNotBlank()) {
                                val ytId = lesson.youtubeVideoId()
                                if (ytId != null) {
                                    OutlinedButton(
                                        onClick = { onPlayYouTubeInApp(ytId, lesson.title(isBangla)) },
                                        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = AlertRed, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(if (isBangla) "এই পাঠের ভিডিও দেখুন" else "Watch Lesson Video", color = AlertRed)
                                    }
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = {
                        if (it.length <= 1000) {
                            note = it
                            dirtyNote = true
                        }
                    },
                    label = { Text(if (isBangla) "ব্যক্তিগত নোট / আত্মপর্যালোচনা" else "Private Reflection Note") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSaveReflection(note); dirtyNote = false; onDismiss() }) {
                Text(if (isBangla) "নোট সংরক্ষণ" else "Save Note")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (dirtyNote && note != progress?.reflectionNote.orEmpty()) {
                    onSaveReflection(note)
                }
                onDismiss()
            }) { Text(if (isBangla) "বন্ধ" else "Close") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SoulScholarsTab(
    isBangla: Boolean,
    verifiedScholars: List<SoulScholarDoc>,
    myApplications: List<SoulScholarDoc>,
    initialDomainFilter: SoulDomain?,
    onApplyClick: () -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var countryFilter by remember { mutableStateOf("BD") }
    var divisionFilter by remember { mutableStateOf("ALL") }
    var districtFilter by remember { mutableStateOf("ALL") }
    var unionQuery by remember { mutableStateOf("") }
    var domainFilter by remember(initialDomainFilter) { mutableStateOf(initialDomainFilter) }

    val districtChoices = remember(divisionFilter) {
        listOf("ALL") + SoulLocations.districtsFor(divisionFilter)
    }

    val filtered = remember(verifiedScholars, countryFilter, divisionFilter, districtFilter, unionQuery, domainFilter) {
        verifiedScholars.filter { scholar ->
            val locOk = SoulValidators.matchesLocationFilter(scholar, countryFilter, divisionFilter, districtFilter, unionQuery)
            val activeDomain = domainFilter
            val domOk = activeDomain == null || scholar.domains.any { it.equals(activeDomain.code, true) }
            locOk && domOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isBangla) "স্থানীয় ও আন্তর্জাতিক আলেম খুঁজুন" else "Find Local & Global Scholars",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    Text(
                        text = if (isBangla) {
                            "বিভাগ → জেলা → উপজেলা → ইউনিয়ন অনুযায়ী আলেমের নাম, ঠিকানা ও সরাসরি কল, SMS বা WhatsApp বাটন পান।"
                        } else {
                            "Filter by country, division, 64 BD districts, upazila, or union to view address, Call, SMS & WhatsApp."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = unionQuery,
                        onValueChange = { unionQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        label = { Text(if (isBangla) "ইউনিয়ন, উপজেলা, ঠিকানা বা আলেমের নাম" else "Union, Upazila, Address or Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SoulLocations.countries.forEach { (code, label) ->
                            FilterChip(
                                selected = countryFilter == code,
                                onClick = {
                                    countryFilter = code
                                    if (code != "BD") {
                                        divisionFilter = "ALL"
                                        districtFilter = "ALL"
                                    }
                                },
                                label = { Text(if (isBangla) label.substringAfter(" / ") else label.substringBefore(" / ")) }
                            )
                        }
                    }

                    if (countryFilter == "BD") {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SoulLocations.bdDivisions.forEach { div ->
                                FilterChip(
                                    selected = divisionFilter == div,
                                    onClick = {
                                        divisionFilter = div
                                        districtFilter = "ALL"
                                    },
                                    label = { Text(if (div == "ALL") (if (isBangla) "সব বিভাগ" else "All Divisions") else div) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            districtChoices.forEach { dist ->
                                FilterChip(
                                    selected = districtFilter == dist,
                                    onClick = { districtFilter = dist },
                                    label = { Text(if (dist == "ALL") (if (isBangla) "সব জেলা" else "All Districts") else dist) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = domainFilter == null,
                            onClick = { domainFilter = null },
                            label = { Text(if (isBangla) "সব বিষয়" else "All Topics") }
                        )
                        SoulDomain.entries.forEach { d ->
                            FilterChip(
                                selected = domainFilter == d,
                                onClick = { domainFilter = if (domainFilter == d) null else d },
                                label = { Text(d.shortLabel(isBangla)) }
                            )
                        }
                    }

                    Button(
                        onClick = onApplyClick,
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("soul_apply_scholar_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (isBangla) "আলেম হিসেবে আবেদন / মনোনয়ন দিন" else "Apply / Nominate Local Scholar")
                    }
                }
            }
        }

        if (myApplications.isNotEmpty()) {
            item {
                Text(
                    text = if (isBangla) "আপনার জমা দেওয়া আবেদন" else "Your Submitted Applications",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurfaceVariant
                )
            }
            items(myApplications, key = { "mine_${it.resolvedScholarId()}" }) { app ->
                val sc = scholarStatusColor(app.resolvedStatus())
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, sc.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            Text(app.locationLabel(), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        StatusPill(text = if (isBangla) app.resolvedStatus().labelBn else app.resolvedStatus().labelEn, color = sc)
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                SoulEmptyCard(
                    title = if (isBangla) "এই এলাকায় এখনো যাচাইকৃত আলেম নেই" else "No Verified Scholars Match Yet",
                    subtitle = if (isBangla) {
                        "সব দেশ বা অন্য বিভাগ নির্বাচন করে দেখুন, অথবা আপনার ইউনিয়নের একজন আলেমকে মনোনয়ন দিন।"
                    } else {
                        "Try switching to All Countries / Divisions, or nominate a trusted Imam or counselor from your area above."
                    }
                )
            }
        } else {
            items(filtered, key = { it.resolvedScholarId() }) { scholar ->
                val canDirectContact = scholar.canShowDirectContact()
                val dialNumber = scholar.phoneNumber.ifBlank { scholar.whatsappNumber }
                val waNumber = scholar.effectiveWhatsApp()
                val waGreeting = if (isBangla) {
                    "আসসালামু আলাইকুম ${scholar.name}, আমি Unstoppable Soul অ্যাপ থেকে আপনার সাথে পরামর্শের জন্য যোগাযোগ করছি।"
                } else {
                    "Assalamu Alaikum ${scholar.name}, I found your verified profile on Unstoppable Soul and would like guidance."
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(scholar.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Icon(Icons.Rounded.VerifiedUser, contentDescription = "Verified", tint = GuardGreen, modifier = Modifier.size(18.dp))
                                }
                                Text(scholar.title, style = MaterialTheme.typography.bodySmall, color = DeepEmerald)
                            }
                            StatusPill(text = if (isBangla) "যাচাইকৃত" else "VERIFIED", color = GuardGreen)
                        }

                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(16.dp))
                            Text(scholar.fullAddressLabel(), style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                        }

                        if (scholar.credentials.isNotBlank()) {
                            Text(scholar.credentials, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        if (scholar.bio.isNotBlank()) {
                            Text(scholar.bio, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            scholar.consultationModes.forEach { modeCode ->
                                StatusPill(text = ConsultationMode.fromCode(modeCode).label(isBangla), color = AmberGold)
                            }
                        }
                        if (scholar.availability.isNotBlank()) {
                            Text(
                                text = (if (isBangla) "সময়সূচি: " else "Availability: ") + scholar.availability,
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        if (scholar.contactHint.isNotBlank()) {
                            Text(
                                text = (if (isBangla) "যোগাযোগ নির্দেশনা: " else "Note: ") + scholar.contactHint,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = DeepEmerald
                            )
                        }

                        if (canDirectContact) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = GuardGreen.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, GuardGreen.copy(alpha = 0.3f))
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (dialNumber.isNotBlank()) {
                                        Text(
                                            text = (if (isBangla) "ফোন: " else "Phone: ") + dialNumber,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = cs.onSurface
                                        )
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (dialNumber.isNotBlank()) {
                                            Button(
                                                onClick = { openExternalDialer(context, dialNumber, isBangla) },
                                                colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald, contentColor = PureWhite),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.size(4.dp))
                                                Text(if (isBangla) "কল" else "Call", maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = { openExternalSms(context, dialNumber, waGreeting, isBangla) },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.size(4.dp))
                                                Text("SMS", maxLines = 1)
                                            }
                                        }
                                        if (waNumber.isNotBlank()) {
                                            Button(
                                                onClick = { openExternalWhatsApp(context, waNumber, waGreeting, isBangla) },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A), contentColor = PureWhite),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                modifier = Modifier.weight(1.2f).minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.size(4.dp))
                                                Text("WhatsApp", maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = if (isBangla) {
                                    "সরাসরি ফোন/WhatsApp এখনো সম্মতির অপেক্ষায় বা দেওয়া হয়নি।"
                                } else {
                                    "Direct phone/WhatsApp not publicly enabled by this scholar yet."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
