package com.example.soul.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soul.LiveClassStatus
import com.example.soul.ScholarStatus
import com.example.soul.SoulCourseDoc
import com.example.soul.SoulLiveClassDoc
import com.example.soul.SoulScholarDoc
import com.example.soul.SoulUiState
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberGold
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.PureWhite

@Composable
fun UnstoppableSoulAdminScreen(
    uiState: SoulUiState,
    onCreateVerifiedScholar: (ScholarFormPayload, onDone: () -> Unit) -> Unit,
    onEditScholar: (scholarId: String, ScholarFormPayload, onDone: () -> Unit) -> Unit,
    onUpdateScholarStatus: (scholarId: String, status: ScholarStatus, active: Boolean) -> Unit,
    onDeleteScholar: (scholarId: String) -> Unit,
    onSaveCourse: (AdminCourseFormPayload, onDone: () -> Unit) -> Unit,
    onToggleCourseActive: (courseId: String, active: Boolean) -> Unit,
    onDeleteCourse: (courseId: String) -> Unit,
    onSaveLiveClass: (AdminLiveClassFormPayload, onDone: () -> Unit) -> Unit,
    onUpdateLiveClassStatus: (classId: String, status: LiveClassStatus, active: Boolean) -> Unit,
    onDeleteLiveClass: (classId: String) -> Unit,
    onDismissStatus: () -> Unit,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddScholarDialog by remember { mutableStateOf(false) }
    var editingScholar by remember { mutableStateOf<SoulScholarDoc?>(null) }
    var showCourseDialog by remember { mutableStateOf(false) }
    var editingCourse by remember { mutableStateOf<SoulCourseDoc?>(null) }
    var showLiveDialog by remember { mutableStateOf(false) }
    var editingLiveClass by remember { mutableStateOf<SoulLiveClassDoc?>(null) }

    Scaffold(
        containerColor = cs.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(color = cs.surface, border = BorderStroke(1.dp, cs.outlineVariant)) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("soul_admin_back")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Unstoppable Soul Admin",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                                )
                            }
                            Text(
                                text = "Approve Scholars (Call/WA) • YouTube Courses • Live Classes",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(selected = selectedTab == 0, onClick = { selectedTab = 0 }, label = { Text("Scholars (${uiState.allScholarsAdmin.size})") })
                        FilterChip(selected = selectedTab == 1, onClick = { selectedTab = 1 }, label = { Text("Courses (${uiState.customCourses.size}+${uiState.totalSeededNotOverridden})") })
                        FilterChip(selected = selectedTab == 2, onClick = { selectedTab = 2 }, label = { Text("Live (${uiState.liveClasses.size})") })
                    }
                    if (uiState.isBusy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = DeepEmerald)
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding).navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoulMetricTile(label = "Pending", value = "${uiState.pendingScholarCount}", accent = AmberGold, modifier = Modifier.weight(1f))
                    SoulMetricTile(label = "Verified", value = "${uiState.verifiedScholars.size}", accent = GuardGreen, modifier = Modifier.weight(1f))
                    SoulMetricTile(label = "Live Now", value = "${uiState.activeLiveCount}", accent = AlertRed, modifier = Modifier.weight(1f))
                }

                uiState.statusMessage?.let { msg ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = DeepEmerald.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.4f))
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = onDismissStatus) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                when (selectedTab) {
                    0 -> AdminScholarsTab(
                        scholars = uiState.allScholarsAdmin,
                        onAddScholar = { editingScholar = null; showAddScholarDialog = true },
                        onEditScholar = { editingScholar = it; showAddScholarDialog = true },
                        onUpdateStatus = onUpdateScholarStatus,
                        onDelete = onDeleteScholar
                    )
                    1 -> AdminCoursesTab(
                        customCourses = uiState.customCourses,
                        totalSeeded = uiState.totalSeededNotOverridden,
                        onAddCourse = { editingCourse = null; showCourseDialog = true },
                        onEditCourse = { editingCourse = it; showCourseDialog = true },
                        onToggleActive = onToggleCourseActive,
                        onDelete = onDeleteCourse
                    )
                    2 -> AdminLiveClassesTab(
                        liveClasses = uiState.liveClasses,
                        onAddLive = { editingLiveClass = null; showLiveDialog = true },
                        onEditLive = { editingLiveClass = it; showLiveDialog = true },
                        onUpdateStatus = onUpdateLiveClassStatus,
                        onDelete = onDeleteLiveClass
                    )
                }
            }
        }
    }

    if (showAddScholarDialog) {
        ScholarApplicationDialog(
            isBangla = false,
            isAdminMode = true,
            editingScholar = editingScholar,
            isBusy = uiState.isBusy,
            onDismiss = { showAddScholarDialog = false; editingScholar = null },
            onSubmit = { payload ->
                val target = editingScholar
                if (target == null) {
                    onCreateVerifiedScholar(payload) { showAddScholarDialog = false }
                } else {
                    onEditScholar(target.resolvedScholarId(), payload) {
                        showAddScholarDialog = false
                        editingScholar = null
                    }
                }
            }
        )
    }

    if (showCourseDialog) {
        AdminCourseEditorDialog(
            editingCourse = editingCourse,
            isBusy = uiState.isBusy,
            onDismiss = { showCourseDialog = false; editingCourse = null },
            onSubmit = { payload ->
                onSaveCourse(payload) {
                    showCourseDialog = false
                    editingCourse = null
                }
            }
        )
    }

    if (showLiveDialog) {
        AdminLiveClassEditorDialog(
            editingClass = editingLiveClass,
            verifiedScholars = uiState.allScholarsAdmin.filter { it.resolvedStatus() == ScholarStatus.VERIFIED && it.active },
            isBusy = uiState.isBusy,
            onDismiss = { showLiveDialog = false; editingLiveClass = null },
            onSubmit = { payload ->
                onSaveLiveClass(payload) {
                    showLiveDialog = false
                    editingLiveClass = null
                }
            }
        )
    }
}

@Composable
private fun AdminScholarsTab(
    scholars: List<SoulScholarDoc>,
    onAddScholar: () -> Unit,
    onEditScholar: (SoulScholarDoc) -> Unit,
    onUpdateStatus: (String, ScholarStatus, Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(onClick = onAddScholar, modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Add Verified Scholar / Union Imam", fontWeight = FontWeight.Bold)
            }
        }
        if (scholars.isEmpty()) {
            item {
                SoulEmptyCard(
                    title = "No Scholar Records Yet",
                    subtitle = "Approve scholar applications or add verified scholars with phone, WhatsApp & address."
                )
            }
        }
        items(scholars, key = { it.resolvedScholarId() }) { s ->
            val sc = scholarStatusColor(s.resolvedStatus())
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, sc.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("${s.title} • ${s.fullAddressLabel()}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        StatusPill(text = s.resolvedStatus().labelEn, color = sc)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (s.phoneNumber.isNotBlank()) StatusPill(text = "Ph: ${s.phoneNumber}", color = DeepEmerald)
                        if (s.publicContactConsent) StatusPill(text = "PUBLIC CONTACT OK", color = GuardGreen)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (s.resolvedStatus() != ScholarStatus.VERIFIED || !s.active) {
                            Button(
                                onClick = { onUpdateStatus(s.resolvedScholarId(), ScholarStatus.VERIFIED, true) },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Approve")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onUpdateStatus(s.resolvedScholarId(), ScholarStatus.SUSPENDED, false) },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Suspend")
                            }
                        }
                        if (s.phoneNumber.isNotBlank()) {
                            IconButton(onClick = { openExternalDialer(context, s.phoneNumber, false) }) {
                                Icon(Icons.Rounded.Call, contentDescription = "Call scholar", tint = DeepEmerald)
                            }
                        }
                        if (s.effectiveWhatsApp().isNotBlank()) {
                            IconButton(onClick = { openExternalWhatsApp(context, s.effectiveWhatsApp(), "", false) }) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "WhatsApp scholar", tint = Color(0xFF16A34A))
                            }
                        }
                        IconButton(onClick = { onEditScholar(s) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit scholar", tint = NeonBlue)
                        }
                        IconButton(onClick = { onDelete(s.resolvedScholarId()) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete scholar", tint = AlertRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCoursesTab(
    customCourses: List<SoulCourseDoc>,
    totalSeeded: Int,
    onAddCourse: () -> Unit,
    onEditCourse: (SoulCourseDoc) -> Unit,
    onToggleActive: (String, Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = DeepEmerald.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Built-In Tracks: $totalSeeded active • Custom Cloud Courses: ${customCourses.size}", fontWeight = FontWeight.Bold)
                    Text("Upload videos to YouTube (unlisted/public) and paste the link here for minimal server cost.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
            }
        }
        item {
            Button(onClick = onAddCourse, modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Create YouTube Video Course", fontWeight = FontWeight.Bold)
            }
        }
        if (customCourses.isEmpty()) {
            item {
                SoulEmptyCard(
                    title = "No Custom Video Courses Yet",
                    subtitle = "Tap above to publish a multi-lesson bilingual course with YouTube links."
                )
            }
        }
        items(customCourses, key = { it.resolvedCourseId() }) { c ->
            val lessons = c.parsedLessons()
            val vids = (if (c.youtubeUrl.isNotBlank()) 1 else 0) + lessons.count { it.youtubeUrl.isNotBlank() }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.titleEn, fontWeight = FontWeight.Bold)
                        Text("${c.titleBn} • ${lessons.size} lessons • $vids YT videos", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    Switch(checked = c.active, onCheckedChange = { onToggleActive(c.resolvedCourseId(), it) })
                    IconButton(onClick = { onEditCourse(c) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit course", tint = NeonBlue)
                    }
                    IconButton(onClick = { onDelete(c.resolvedCourseId()) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete course", tint = AlertRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminLiveClassesTab(
    liveClasses: List<SoulLiveClassDoc>,
    onAddLive: () -> Unit,
    onEditLive: (SoulLiveClassDoc) -> Unit,
    onUpdateStatus: (String, LiveClassStatus, Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(onClick = onAddLive, modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Schedule Live Class (YouTube Live / Meet / Zoom)", fontWeight = FontWeight.Bold)
            }
        }
        if (liveClasses.isEmpty()) {
            item {
                SoulEmptyCard(
                    title = "No Live Classes Scheduled",
                    subtitle = "Create a class above and flip it to LIVE NOW when you start streaming."
                )
            }
        }
        items(liveClasses, key = { it.resolvedClassId() }) { cls ->
            val st = cls.resolvedStatus()
            val sc = liveStatusColor(st)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, sc.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cls.titleEn, fontWeight = FontWeight.Bold)
                            Text("${cls.instructorName} • ${formatLiveSchedule(cls.scheduledAtMillis, false)}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        StatusPill(text = st.labelEn, color = sc)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (st != LiveClassStatus.LIVE) {
                            Button(
                                onClick = { onUpdateStatus(cls.resolvedClassId(), LiveClassStatus.LIVE, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = AlertRed, contentColor = PureWhite),
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                            ) {
                                Text("Go Live", maxLines = 1)
                            }
                        } else {
                            Button(
                                onClick = { onUpdateStatus(cls.resolvedClassId(), LiveClassStatus.ENDED, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = PureWhite),
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                            ) {
                                Text("End Class", maxLines = 1)
                            }
                        }
                        OutlinedButton(onClick = { onEditLive(cls) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Edit")
                        }
                        IconButton(onClick = { onDelete(cls.resolvedClassId()) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete live class", tint = AlertRed)
                        }
                    }
                }
            }
        }
    }
}
