package com.example.examos.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.examos.DeviceExamRole
import com.example.examos.ExamDefinition

@Composable
fun ExamOsRoute(
    onBack: () -> Unit,
    vm: ExamOsViewModel = viewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = state.subScreen != ExamOsSubScreen.HUB) {
        vm.openSubScreen(ExamOsSubScreen.HUB)
    }

    when (state.subScreen) {
        ExamOsSubScreen.HUB -> ExamOsHubScreen(
            state = state,
            onSelectRole = vm::selectRole,
            onOpenStudio = { examId ->
                examId?.let(vm::selectExam)
                vm.openSubScreen(ExamOsSubScreen.TEACHER_STUDIO)
            },
            onOpenRunner = { examId ->
                examId?.let(vm::selectExam)
                vm.openSubScreen(ExamOsSubScreen.STUDENT_RUNNER)
            },
            onOpenResults = { examId ->
                examId?.let(vm::selectExam)
                vm.openSubScreen(ExamOsSubScreen.RESULTS)
            },
            onCreateExam = vm::createExam,
            onDiscoverPeers = vm::startNearbyDiscovery,
            onClearMessages = vm::clearMessages,
            onBack = onBack
        )

        ExamOsSubScreen.TEACHER_STUDIO -> TeacherExamStudioScreen(
            state = state,
            vm = vm,
            onBack = { vm.openSubScreen(ExamOsSubScreen.HUB) }
        )

        ExamOsSubScreen.STUDENT_RUNNER -> StudentExamRunnerScreen(
            state = state,
            vm = vm,
            onBack = { vm.openSubScreen(ExamOsSubScreen.HUB) }
        )

        ExamOsSubScreen.RESULTS -> ExamResultsScreen(
            state = state,
            vm = vm,
            onBack = { vm.openSubScreen(ExamOsSubScreen.HUB) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExamOsHubScreen(
    state: ExamOsUiState,
    onSelectRole: (DeviceExamRole) -> Unit,
    onOpenStudio: (String?) -> Unit,
    onOpenRunner: (String?) -> Unit,
    onOpenResults: (String?) -> Unit,
    onCreateExam: (String, String, String, Int, Double, Double, Boolean) -> Unit,
    onDiscoverPeers: () -> Unit,
    onClearMessages: () -> Unit,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "SOLDIER Exam OS",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "100% Offline • Zero Server • Zero Internet",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("examos_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onDiscoverPeers,
                        modifier = Modifier.testTag("examos_discover_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Scan nearby exams")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.surface)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = cs.primary,
                contentColor = cs.onPrimary,
                modifier = Modifier.testTag("examos_create_exam_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create Exam")
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Spacer(Modifier.height(4.dp)) }

                state.statusMessage?.let { msg ->
                    item {
                        StatusBanner(text = msg, isError = false, onDismiss = onClearMessages)
                    }
                }
                state.errorMessage?.let { msg ->
                    item {
                        StatusBanner(text = msg, isError = true, onDismiss = onClearMessages)
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = cs.primaryContainer,
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            cs.primary.copy(alpha = 0.14f),
                                            cs.primaryContainer
                                        )
                                    )
                                )
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "AES-256-GCM • AutoMap • ATLE • Relay",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.primary
                                )
                            }
                            Text(
                                text = "Run digital exams without Wi-Fi routers, servers, or mobile data.",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimaryContainer
                            )
                            Text(
                                text = "Photo & PDF exams stay pixel-perfect with OCR-free AutoMap, adaptive template learning, auto-save, negative marking, and PDF merit sheets.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MetricChip("Exams", "${state.exams.size}", Modifier.weight(1f))
                                MetricChip("Templates", "${state.templates.size}", Modifier.weight(1f))
                                MetricChip("Queue", "${state.pendingRelayQueueCount}", Modifier.weight(1f))
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Select Device Role",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoleCard(
                            role = DeviceExamRole.TEACHER_ROOT,
                            subtitle = "Create & Control",
                            icon = Icons.Rounded.Edit,
                            selected = state.role == DeviceExamRole.TEACHER_ROOT,
                            onClick = { onSelectRole(DeviceExamRole.TEACHER_ROOT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("examos_role_teacher")
                        )
                        RoleCard(
                            role = DeviceExamRole.STUDENT,
                            subtitle = "Take Exam",
                            icon = Icons.Rounded.Person,
                            selected = state.role == DeviceExamRole.STUDENT,
                            onClick = { onSelectRole(DeviceExamRole.STUDENT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("examos_role_student")
                        )
                        RoleCard(
                            role = DeviceExamRole.RELAY,
                            subtitle = "Extend Range",
                            icon = Icons.Rounded.Share,
                            selected = state.role == DeviceExamRole.RELAY,
                            onClick = { onSelectRole(DeviceExamRole.RELAY) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("examos_role_relay")
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (state.selectedExam != null) {
                                    onOpenStudio(state.selectedExamId)
                                } else {
                                    showCreateDialog = true
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("examos_open_studio_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Teacher Studio")
                        }
                        OutlinedButton(
                            onClick = { onOpenRunner(state.selectedExamId) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("examos_open_student_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Student Exam")
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Local Transport & Relay Status",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = state.transportStatus.lastStatusNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Seen: ${state.relayTelemetry.seenMessageCount}", style = MaterialTheme.typography.labelSmall)
                                Text("Dedup: ${state.relayTelemetry.deduplicatedCount}", style = MaterialTheme.typography.labelSmall)
                                Text("Fwd: ${state.relayTelemetry.forwardedCount}", style = MaterialTheme.typography.labelSmall)
                                Text("Peers: ${state.transportStatus.discoveredPeers.size}", style = MaterialTheme.typography.labelSmall)
                            }
                            if (state.transportStatus.discoveredPeers.isNotEmpty()) {
                                state.transportStatus.discoveredPeers.take(4).forEach { peer ->
                                    Text(
                                        text = "• ${peer.name} (${peer.channel})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.primary
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Offline Exams",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        if (state.selectedExam != null) {
                            TextButton(
                                onClick = { onOpenResults(state.selectedExamId) },
                                modifier = Modifier.testTag("examos_open_results_button")
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Merit List")
                            }
                        }
                    }
                }

                if (state.exams.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = cs.surface,
                            border = BorderStroke(1.dp, cs.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = cs.primary, modifier = Modifier.size(32.dp))
                                Text("No offline exams yet", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    "Create an exam to import paper photos or PDFs, run AutoMap, teach ATLE templates, and distribute offline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                                Button(
                                    onClick = { showCreateDialog = true },
                                    modifier = Modifier.testTag("examos_empty_create_button")
                                ) {
                                    Text("Create First Exam")
                                }
                            }
                        }
                    }
                } else {
                    items(state.exams, key = { it.id }) { exam ->
                        ExamListCard(
                            exam = exam,
                            selected = exam.id == state.selectedExamId,
                            onEdit = { onOpenStudio(exam.id) },
                            onStartStudent = { onOpenRunner(exam.id) },
                            onResults = { onOpenResults(exam.id) }
                        )
                    }
                }

                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }

    if (showCreateDialog) {
        CreateExamDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { title, subject, className, dur, marks, neg, locked ->
                showCreateDialog = false
                onCreateExam(title, subject, className, dur, marks, neg, locked)
            }
        )
    }
}

@Composable
private fun RoleCard(
    role: DeviceExamRole,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) cs.primaryContainer else cs.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) cs.primary else cs.outlineVariant),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                icon,
                contentDescription = role.label,
                tint = if (selected) cs.primary else cs.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = role.shortCode,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MetricChip(label: String, value: String, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cs.surface.copy(alpha = 0.85f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
    }
}

@Composable
private fun ExamListCard(
    exam: ExamDefinition,
    selected: Boolean,
    onEdit: () -> Unit,
    onStartStudent: () -> Unit,
    onResults: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surface,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) cs.primary else cs.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        exam.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${exam.subject}${if (exam.className.isNotBlank()) " • ${exam.className}" else ""} • ${exam.durationMinutes} min • Neg -${exam.negativeMarkPerWrong}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Surface(shape = RoundedCornerShape(10.dp), color = cs.secondaryContainer) {
                    Text(
                        text = "${exam.joinCode} • ${exam.status.label}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                    Text("Studio")
                }
                OutlinedButton(onClick = onStartStudent, modifier = Modifier.weight(1f)) {
                    Text("Run")
                }
                OutlinedButton(onClick = onResults, modifier = Modifier.weight(1f)) {
                    Text("Results")
                }
            }
        }
    }
}

@Composable
internal fun StatusBanner(text: String, isError: Boolean, onDismiss: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isError) cs.errorContainer else cs.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = if (isError) cs.onErrorContainer else cs.onPrimaryContainer,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Dismiss message",
                    tint = if (isError) cs.onErrorContainer else cs.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun CreateExamDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, Int, Double, Double, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("Physics") }
    var className by remember { mutableStateOf("HSC") }
    var durationText by remember { mutableStateOf("30") }
    var totalMarksText by remember { mutableStateOf("25") }
    var negText by remember { mutableStateOf("0.25") }
    var locked by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Offline Exam", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Exam Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("examos_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = className,
                        onValueChange = { className = it },
                        label = { Text("Class") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter(Char::isDigit) },
                        label = { Text("Min") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = totalMarksText,
                        onValueChange = { totalMarksText = it },
                        label = { Text("Marks") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = negText,
                        onValueChange = { negText = it },
                        label = { Text("Neg") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = locked, onCheckedChange = { locked = it })
                    Text("Enable Exam Lock & App-Switch Audit", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        title,
                        subject,
                        className,
                        durationText.toIntOrNull() ?: 30,
                        totalMarksText.toDoubleOrNull() ?: 25.0,
                        negText.toDoubleOrNull() ?: 0.0,
                        locked
                    )
                },
                modifier = Modifier.testTag("examos_confirm_create_button")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
