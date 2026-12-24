package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.campus.CampusRole
import com.example.campus.CampusUiState
import com.example.campus.InstitutionClassDoc
import com.example.campus.InstitutionDoc
import com.example.campus.InstitutionNoticeDoc
import com.example.campus.InstitutionPolicyEngine
import com.example.campus.InstitutionStudentDoc
import com.example.campus.InstitutionType
import com.example.campus.NoticePriority
import com.example.data.local.GuardSettingsState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampusControlScreen(
    settings: GuardSettingsState,
    uiState: CampusUiState,
    onCreateInstitution: (String, InstitutionType, String) -> Unit,
    onLookupCode: (String) -> Unit,
    onJoinAsTeacher: (String) -> Unit,
    onEnrollAsStudent: (String, String, String, InstitutionClassDoc?, Boolean) -> Unit,
    onActivateExistingStaff: (InstitutionDoc) -> Unit,
    onSetExamLock: (Boolean, Int, String) -> Unit,
    onSyncStaffAccess: () -> Unit,
    onUpdatePolicy: (Map<String, Any>, String) -> Unit,
    onCreateClass: (String, String) -> Unit,
    onToggleClassExamLock: (InstitutionClassDoc, Boolean, Int) -> Unit,
    onDeleteClass: (InstitutionClassDoc) -> Unit,
    onToggleStudentPause: (InstitutionStudentDoc) -> Unit,
    onRemoveStudent: (InstitutionStudentDoc) -> Unit,
    onBroadcastNotice: (String, String, NoticePriority) -> Unit,
    onDeleteNotice: (InstitutionNoticeDoc) -> Unit,
    onSubmitException: (String, Int) -> Unit,
    onReviewException: (com.example.campus.InstitutionExceptionDoc, Boolean) -> Unit,
    onSyncTelemetry: () -> Unit,
    onLeaveCampusMode: () -> Unit,
    onClearMessages: () -> Unit,
    onOpenRoute: (String) -> Unit = {},
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    LaunchedEffect(uiState.role) {
        if (uiState.role == CampusRole.STUDENT) {
            onSyncTelemetry()
        }
    }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("campus_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = when (uiState.role) {
                                CampusRole.INSTITUTION_ADMIN -> uiState.institution?.name?.ifBlank { "Campus Admin" } ?: "Campus Admin"
                                CampusRole.TEACHER -> uiState.institution?.name?.ifBlank { "Teacher Portal" } ?: "Teacher Portal"
                                CampusRole.STUDENT -> settings.campusInstName.ifBlank { "Campus Study Mode" }
                                CampusRole.NONE -> "Campus Control"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = when (uiState.role) {
                                CampusRole.INSTITUTION_ADMIN -> "Principal / Institution Admin"
                                CampusRole.TEACHER -> "Teacher / Staff Controller"
                                CampusRole.STUDENT -> "Student • ${settings.campusClassName.ifBlank { "Enrolled" }}"
                                CampusRole.NONE -> "School • College • Madrasa • Coaching"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (uiState.role != CampusRole.NONE) {
                        IconButton(onClick = onLeaveCampusMode, modifier = Modifier.testTag("campus_exit_role_btn")) {
                            Icon(Icons.Rounded.Logout, contentDescription = "Exit Campus Mode")
                        }
                    }
                }
            )
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val isWideScreen = maxWidth >= 840.dp
            var tabIndex by remember { mutableIntStateOf(0) }
            val staffTabs = listOf(
                "Overview" to Icons.Rounded.AdminPanelSettings,
                "Classes" to Icons.Rounded.School,
                "Students" to Icons.Rounded.GroupAdd,
                "All Controls" to Icons.Rounded.Shield,
                "Notices" to Icons.Rounded.NotificationsActive
            )

            val isStaffActive = uiState.role.isStaff && uiState.institution != null

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center
            ) {
                if (isWideScreen && isStaffActive) {
                    NavigationRail(
                        containerColor = cs.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxHeight()
                            .testTag("campus_adaptive_nav_rail")
                    ) {
                        Spacer(Modifier.height(12.dp))
                        staffTabs.forEachIndexed { idx, (label, icon) ->
                            NavigationRailItem(
                                selected = tabIndex == idx,
                                onClick = { tabIndex = idx },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("campus_rail_${label.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .widthIn(max = if (isWideScreen) 1120.dp else 720.dp)
                        .weight(1f)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    uiState.statusMessage?.let { msg ->
                        StatusBanner(text = msg, isError = false, onDismiss = onClearMessages)
                    }
                    uiState.errorMessage?.let { err ->
                        StatusBanner(text = err, isError = true, onDismiss = onClearMessages)
                    }
                    if (uiState.isBusy) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Syncing with Campus Cloud…", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    when (uiState.role) {
                        CampusRole.NONE -> {
                            CampusRoleOnboarding(
                                uiState = uiState,
                                onCreateInstitution = onCreateInstitution,
                                onLookupCode = onLookupCode,
                                onJoinAsTeacher = onJoinAsTeacher,
                                onEnrollAsStudent = onEnrollAsStudent,
                                onActivateExistingStaff = onActivateExistingStaff
                            )
                            Spacer(Modifier.height(6.dp))
                            CampusAllFeaturesPanel(
                                inst = null,
                                isAdmin = false,
                                isWideScreen = isWideScreen,
                                localExtendedPolicies = settings.parsedCampusExtendedPolicies(),
                                onUpdatePolicy = onUpdatePolicy,
                                onOpenRoute = onOpenRoute
                            )
                        }
                        CampusRole.INSTITUTION_ADMIN, CampusRole.TEACHER -> {
                            val inst = uiState.institution
                            if (inst == null) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = cs.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = "Loading institution dashboard… Make sure you are signed in with Google and online.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(20.dp)
                                    )
                                }
                            } else {
                                if (!isWideScreen) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        staffTabs.forEachIndexed { idx, (title, _) ->
                                            FilterChip(
                                                selected = tabIndex == idx,
                                                onClick = { tabIndex = idx },
                                                label = { Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("campus_tab_${title.lowercase().replace(" ", "_")}")
                                            )
                                        }
                                    }
                                }
                                when (tabIndex) {
                                    0 -> CampusOverviewTab(
                                        inst = inst,
                                        uiState = uiState,
                                        isAdmin = uiState.role == CampusRole.INSTITUTION_ADMIN,
                                        onSetExamLock = onSetExamLock,
                                        onSyncStaffAccess = onSyncStaffAccess,
                                        onUpdatePolicy = onUpdatePolicy
                                    )
                                    1 -> CampusClassesTab(
                                        classes = uiState.classes,
                                        onCreateClass = onCreateClass,
                                        onToggleClassExamLock = onToggleClassExamLock,
                                        onDeleteClass = onDeleteClass
                                    )
                                    2 -> CampusStudentsTab(
                                        students = uiState.students,
                                        exceptions = uiState.exceptions,
                                        onTogglePause = onToggleStudentPause,
                                        onRemoveStudent = onRemoveStudent,
                                        onReviewException = onReviewException
                                    )
                                    3 -> CampusAllFeaturesPanel(
                                        inst = inst,
                                        isAdmin = uiState.role == CampusRole.INSTITUTION_ADMIN,
                                        isWideScreen = isWideScreen,
                                        localExtendedPolicies = settings.parsedCampusExtendedPolicies(),
                                        onUpdatePolicy = onUpdatePolicy,
                                        onOpenRoute = onOpenRoute
                                    )
                                    4 -> CampusPolicyAndNoticesTab(
                                        inst = inst,
                                        notices = uiState.notices,
                                        isAdmin = uiState.role == CampusRole.INSTITUTION_ADMIN,
                                        onUpdatePolicy = onUpdatePolicy,
                                        onBroadcastNotice = onBroadcastNotice,
                                        onDeleteNotice = onDeleteNotice
                                    )
                                }
                            }
                        }
                        CampusRole.STUDENT -> {
                            CampusStudentView(
                                settings = settings,
                                notices = uiState.notices,
                                onSyncTelemetry = onSyncTelemetry,
                                onSubmitException = onSubmitException,
                                onLeaveCampusMode = onLeaveCampusMode
                            )
                            Spacer(Modifier.height(6.dp))
                            CampusAllFeaturesPanel(
                                inst = uiState.institution,
                                isAdmin = false,
                                isWideScreen = isWideScreen,
                                localExtendedPolicies = settings.parsedCampusExtendedPolicies(),
                                onUpdatePolicy = onUpdatePolicy,
                                onOpenRoute = onOpenRoute
                            )
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun CampusRoleOnboarding(
    uiState: CampusUiState,
    onCreateInstitution: (String, InstitutionType, String) -> Unit,
    onLookupCode: (String) -> Unit,
    onJoinAsTeacher: (String) -> Unit,
    onEnrollAsStudent: (String, String, String, InstitutionClassDoc?, Boolean) -> Unit,
    onActivateExistingStaff: (InstitutionDoc) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var selectedFlow by remember { mutableStateOf("MENU") }

    // Existing institutions discovered for signed-in staff
    if (uiState.staffInstitutions.isNotEmpty() && selectedFlow == "MENU") {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = cs.primaryContainer,
            border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Your Institutions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = cs.onPrimaryContainer)
                uiState.staffInstitutions.forEach { inst ->
                    Button(
                        onClick = { onActivateExistingStaff(inst) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Open ${inst.name}")
                    }
                }
            }
        }
    }

    when (selectedFlow) {
        "MENU" -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerHigh,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.School, contentDescription = null, tint = cs.primary, modifier = Modifier.size(28.dp))
                        Text("Transparent Campus Study Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "Built for Schools, Colleges, Madrasas, Coaching Centers & Universities. Principals and Teachers manage focus schedules, exam locks, and safe web rules with full student & guardian consent. Emergency calls always remain open.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
            RoleCard(
                title = "Create Institution (Principal / Admin)",
                subtitle = "Set up your School, College, Madrasa, or Coaching Center and get Join & Teacher codes.",
                icon = Icons.Rounded.AdminPanelSettings,
                onClick = { selectedFlow = "CREATE" },
                testTag = "campus_role_create_inst"
            )
            RoleCard(
                title = "Join as Teacher / Staff",
                subtitle = "Enter the Teacher Invite Code from your Principal to manage classes and exam locks.",
                icon = Icons.Rounded.GroupAdd,
                onClick = { selectedFlow = "TEACHER" },
                testTag = "campus_role_join_teacher"
            )
            RoleCard(
                title = "Join as Student (With Consent)",
                subtitle = "Enroll with your Institution Code, pick your Class/Batch, and sync study & safety rules.",
                icon = Icons.Rounded.School,
                onClick = { selectedFlow = "STUDENT" },
                testTag = "campus_role_join_student"
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Text(
                    text = "Privacy Guarantee: Attar Prohori Campus Mode never secretly reads SMS, call logs, passwords, or private photos. Only shield status, daily screen minutes, and distraction block counts are shared.",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        "CREATE" -> {
            var name by remember { mutableStateOf("") }
            var city by remember { mutableStateOf("") }
            var type by remember { mutableStateOf(InstitutionType.SCHOOL) }

            TextButton(onClick = { selectedFlow = "MENU" }) { Text("← Back to options") }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerHigh,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Register Your Institution", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(100) },
                        label = { Text("Institution Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("campus_inst_name_input")
                    )
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it.take(80) },
                        label = { Text("City / Campus Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        InstitutionType.entries.forEach { t ->
                            FilterChip(
                                selected = type == t,
                                onClick = { type = t },
                                label = { Text(t.labelEn) }
                            )
                        }
                    }
                    Button(
                        onClick = { onCreateInstitution(name, type, city) },
                        enabled = !uiState.isBusy && name.trim().length >= 3,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("campus_create_inst_submit"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Create Institution", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        "TEACHER" -> {
            var code by remember { mutableStateOf("") }
            TextButton(onClick = { selectedFlow = "MENU" }) { Text("← Back to options") }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerHigh,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Join as Teacher / Staff", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.uppercase().take(12) },
                        label = { Text("Teacher Invite Code (e.g. TCH8K2M)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("campus_teacher_code_input")
                    )
                    Button(
                        onClick = { onJoinAsTeacher(code) },
                        enabled = !uiState.isBusy && code.length >= 6,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("campus_teacher_join_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Verify & Join Staff", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        "STUDENT" -> {
            var code by remember { mutableStateOf("") }
            var studentName by remember { mutableStateOf("") }
            var roll by remember { mutableStateOf("") }
            var selectedClass by remember { mutableStateOf<InstitutionClassDoc?>(null) }
            var consent by remember { mutableStateOf(false) }

            TextButton(onClick = { selectedFlow = "MENU" }) { Text("← Back to options") }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerHigh,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Student Enrollment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = code,
                            onValueChange = { code = it.uppercase().take(12) },
                            label = { Text("Student Join Code") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("campus_student_code_input")
                        )
                        Button(
                            onClick = { onLookupCode(code) },
                            enabled = !uiState.isBusy && code.length >= 6,
                            modifier = Modifier.height(52.dp).testTag("campus_lookup_code_btn")
                        ) { Text("Find") }
                    }
                    uiState.lookupInstitution?.let { found ->
                        Text(
                            text = "Found: ${found.instName} (${found.instType})",
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.primary,
                            fontWeight = FontWeight.Bold
                        )
                        if (uiState.lookupClasses.isNotEmpty()) {
                            Text("Select Class / Batch:", style = MaterialTheme.typography.labelMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                uiState.lookupClasses.forEach { cls ->
                                    FilterChip(
                                        selected = selectedClass?.classId == cls.classId,
                                        onClick = { selectedClass = cls },
                                        label = { Text(cls.name) }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = studentName,
                            onValueChange = { studentName = it.take(80) },
                            label = { Text("Student Full Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = roll,
                            onValueChange = { roll = it.take(24) },
                            label = { Text("Roll / Student ID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = consent,
                                onCheckedChange = { consent = it },
                                modifier = Modifier.testTag("campus_consent_checkbox")
                            )
                            Text(
                                text = "I (and my guardian, if under 18) agree to enroll in ${found.instName} Study Mode.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Button(
                            onClick = { onEnrollAsStudent(code, studentName, roll, selectedClass, consent) },
                            enabled = !uiState.isBusy && consent,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("campus_enroll_submit_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Enroll Now", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CampusStudentView(
    settings: GuardSettingsState,
    notices: List<InstitutionNoticeDoc>,
    onSyncTelemetry: () -> Unit,
    onSubmitException: (String, Int) -> Unit,
    onLeaveCampusMode: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val now = System.currentTimeMillis()
    val examActive = InstitutionPolicyEngine.isExamLockActiveNow(settings.campusExamLockActive, settings.campusExamLockUntilMillis, now)
    var excReason by remember { mutableStateOf("") }
    var excMinutes by remember { mutableIntStateOf(15) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = if (examActive || settings.campusIndividualPaused) cs.errorContainer else cs.primaryContainer,
        border = BorderStroke(1.dp, if (examActive || settings.campusIndividualPaused) cs.error.copy(alpha = 0.5f) else cs.primary.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = if (examActive || settings.campusIndividualPaused) Icons.Rounded.Lock else Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = if (examActive || settings.campusIndividualPaused) cs.error else cs.primary,
                    modifier = Modifier.size(28.dp)
                )
                Column {
                    Text(
                        text = settings.campusInstName.ifBlank { "Enrolled Institution" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${settings.campusClassName.ifBlank { "General" }}" +
                            if (settings.campusRollNumber.isNotBlank()) " • Roll ${settings.campusRollNumber}" else "",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            if (examActive) {
                Text(
                    text = "EXAM LOCK ACTIVE: ${settings.campusExamLockLabel.ifBlank { "Exam Mode" }} — Only emergency calls & SMS remain open.",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.error
                )
            } else if (settings.campusIndividualPaused) {
                Text(
                    text = "Your phone is currently paused by your institution administrator.",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.error
                )
            }
            OutlinedButton(
                onClick = onSyncTelemetry,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sync Status with Campus")
            }
        }
    }

    // Active Rules Summary
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = cs.primary)
                Text("Active Campus Policies", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text("• Adult / Unsafe Web Shield: ${if (settings.campusAdultBlockForced) "Enforced" else "Standard"}", style = MaterialTheme.typography.bodySmall)
            Text("• Reels / Shorts / TikTok Block: ${if (settings.campusReelsBlockForced) "Enforced" else "Standard"}", style = MaterialTheme.typography.bodySmall)
            Text("• YouTube Study Mode: ${if (settings.campusYoutubeStudyForced) "Enforced" else "Optional"}", style = MaterialTheme.typography.bodySmall)
            Text(
                "• Class Hours: " + if (settings.campusScheduleEnabled) {
                    "${InstitutionPolicyEngine.formatMinutesOfDay(settings.campusScheduleStartMinute)} – ${InstitutionPolicyEngine.formatMinutesOfDay(settings.campusScheduleEndMinute)}"
                } else "Off",
                style = MaterialTheme.typography.bodySmall
            )
            Text("• Blocked Apps: ${settings.campusBlockedPackages.size} • Blocked Sites: ${settings.campusBlockedDomains.size}", style = MaterialTheme.typography.bodySmall)
        }
    }

    // Request Temporary Leave / Emergency Pass
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Request Temporary Pass", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = excReason,
                onValueChange = { excReason = it.take(240) },
                label = { Text("Reason (e.g. Need dictionary for assignment)") },
                modifier = Modifier.fillMaxWidth().testTag("campus_exception_reason")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(10, 15, 30, 60).forEach { mins ->
                    FilterChip(
                        selected = excMinutes == mins,
                        onClick = { excMinutes = mins },
                        label = { Text("${mins}m") }
                    )
                }
            }
            Button(
                onClick = {
                    if (excReason.trim().length >= 4) {
                        onSubmitException(excReason, excMinutes)
                        excReason = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("campus_submit_exception_btn")
            ) {
                Text("Send Request to Teacher", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (notices.isNotEmpty()) {
        Text("Campus Notices", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        notices.take(8).forEach { n ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerHigh,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                        Text(n.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    Text(n.body, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
            }
        }
    }

    OutlinedButton(
        onClick = onLeaveCampusMode,
        modifier = Modifier.fillMaxWidth().height(48.dp)
    ) {
        Text("Leave Institution Mode")
    }
}

@Composable
private fun RoleCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(30.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = cs.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun StatusBanner(text: String, isError: Boolean, onDismiss: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onDismiss,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (isError) cs.errorContainer else cs.primaryContainer
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = if (isError) cs.onErrorContainer else cs.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}
