package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.campus.CampusUiState
import com.example.campus.ExceptionStatus
import com.example.campus.InstitutionClassDoc
import com.example.campus.InstitutionDoc
import com.example.campus.InstitutionExceptionDoc
import com.example.campus.InstitutionNoticeDoc
import com.example.campus.InstitutionPolicyEngine
import com.example.campus.InstitutionStudentDoc
import com.example.campus.NoticePriority

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}

@Composable
internal fun CampusOverviewTab(
    inst: InstitutionDoc,
    uiState: CampusUiState,
    isAdmin: Boolean,
    onSetExamLock: (Boolean, Int, String) -> Unit,
    onSyncStaffAccess: () -> Unit,
    onUpdatePolicy: (Map<String, Any>, String) -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val summary = uiState.summary
    val now = System.currentTimeMillis()
    val examActive = InstitutionPolicyEngine.isExamLockActiveNow(inst.examLockActive, inst.examLockUntilMillis, now)
    var examLabel by remember(inst.examLockLabel) { mutableStateOf(inst.examLockLabel.ifBlank { "Exam Focus Lock" }) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // KPI Summary Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CampusKpiCard(
                title = "Students",
                value = "${summary.activeStudents}",
                subtitle = "${summary.onlineTodayCount} active today",
                icon = Icons.Rounded.Groups,
                modifier = Modifier.weight(1f)
            )
            CampusKpiCard(
                title = "Shield Health",
                value = "${summary.shieldHealthyPercent}%",
                subtitle = "${summary.shieldHealthyCount}/${summary.activeStudents} ready",
                icon = Icons.Rounded.VerifiedUser,
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CampusKpiCard(
                title = "Blocked",
                value = "${summary.totalBlockedAttempts}",
                subtitle = "Distraction attempts",
                icon = Icons.Rounded.Shield,
                modifier = Modifier.weight(1f)
            )
            CampusKpiCard(
                title = "Avg Screen",
                value = InstitutionPolicyEngine.formatDurationShort(summary.averageScreenMinutes),
                subtitle = "${summary.pendingExceptionsCount} pending req",
                icon = Icons.Rounded.Timer,
                modifier = Modifier.weight(1f)
            )
        }

        // 1-Tap Exam / Assembly Lock Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = if (examActive) cs.errorContainer else cs.surfaceContainerHigh,
            border = BorderStroke(1.dp, if (examActive) cs.error.copy(alpha = 0.5f) else cs.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        imageVector = if (examActive) Icons.Rounded.Lock else Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = if (examActive) cs.error else cs.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (examActive) "EXAM LOCK ACTIVE" else "Instant Exam / Assembly Lock",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (examActive) cs.onErrorContainer else cs.onSurface
                        )
                        Text(
                            text = if (examActive) {
                                val rem = ((inst.examLockUntilMillis - now) / 60_000L).coerceAtLeast(1L)
                                "${inst.examLockLabel.ifBlank { "Exam Lock" }} • ${InstitutionPolicyEngine.formatDurationShort(rem.toInt())} remaining"
                            } else {
                                "Pause distracting apps across all student phones instantly. Emergency calls stay open."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (examActive) cs.onErrorContainer.copy(alpha = 0.85f) else cs.onSurfaceVariant
                        )
                    }
                }
                if (examActive) {
                    Button(
                        onClick = { onSetExamLock(false, 0, "") },
                        colors = ButtonDefaults.buttonColors(containerColor = cs.error),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("campus_exam_unlock_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("End Exam Lock Now", fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedTextField(
                        value = examLabel,
                        onValueChange = { examLabel = it.take(50) },
                        label = { Text("Lock label (e.g. Midterm Exam)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("campus_exam_label_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(30 to "30m", 60 to "1h", 120 to "2h", 180 to "3h").forEach { (mins, lbl) ->
                            OutlinedButton(
                                onClick = { onSetExamLock(true, mins, examLabel) },
                                modifier = Modifier.height(48.dp).testTag("campus_exam_lock_${lbl}"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Lock $lbl", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Join Codes & Staff Sync Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = cs.surfaceContainerHigh,
            border = BorderStroke(1.dp, cs.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enrollment & Staff Codes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
                CodeCopyRow(
                    label = "Student Join Code",
                    code = inst.joinCode,
                    onCopy = { copyToClipboard(context, "Student Join Code", inst.joinCode) },
                    testTag = "campus_copy_student_code"
                )
                if (isAdmin) {
                    CodeCopyRow(
                        label = "Teacher Invite Code",
                        code = inst.teacherInviteCode,
                        onCopy = { copyToClipboard(context, "Teacher Invite Code", inst.teacherInviteCode) },
                        testTag = "campus_copy_teacher_code"
                    )
                    OutlinedButton(
                        onClick = onSyncStaffAccess,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("campus_sync_staff_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sync Staff Access (${inst.staffUids.size} staff)")
                    }
                }
            }
        }

        // Class Hours Schedule Quick Card
        if (isAdmin) {
            CampusScheduleCard(inst = inst, onUpdatePolicy = onUpdatePolicy)
        }
    }
}

@Composable
private fun CampusScheduleCard(
    inst: InstitutionDoc,
    onUpdatePolicy: (Map<String, Any>, String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var enabled by remember(inst.classScheduleEnabled) { mutableStateOf(inst.classScheduleEnabled) }
    var startMin by remember(inst.classStartMinute) { mutableIntStateOf(inst.classStartMinute) }
    var endMin by remember(inst.classEndMinute) { mutableIntStateOf(inst.classEndMinute) }
    var selectedDays by remember(inst.classActiveDays) {
        mutableStateOf(inst.classActiveDays.filter { it in 1..7 }.toSet())
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = cs.primary)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Class Hours Schedule", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${InstitutionPolicyEngine.formatMinutesOfDay(startMin)} – ${InstitutionPolicyEngine.formatMinutesOfDay(endMin)} • ${InstitutionPolicyEngine.formatDaysSummary(selectedDays)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                    modifier = Modifier.testTag("campus_schedule_switch")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { startMin = ((startMin - 30) + 1440) % 1440 },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Start -30m") }
                OutlinedButton(
                    onClick = { startMin = (startMin + 30) % 1440 },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Start +30m") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { endMin = ((endMin - 30) + 1440) % 1440 },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("End -30m") }
                OutlinedButton(
                    onClick = { endMin = (endMin + 30) % 1440 },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("End +30m") }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                InstitutionPolicyEngine.WEEKDAY_LABELS_SHORT.forEach { (dayInt, dayLabel) ->
                    FilterChip(
                        selected = dayInt in selectedDays,
                        onClick = {
                            selectedDays = if (dayInt in selectedDays) selectedDays - dayInt else selectedDays + dayInt
                        },
                        label = { Text(dayLabel) }
                    )
                }
            }
            Button(
                onClick = {
                    onUpdatePolicy(
                        mapOf(
                            "classScheduleEnabled" to enabled,
                            "classStartMinute" to startMin,
                            "classEndMinute" to endMin,
                            "classActiveDays" to selectedDays.sorted().ifEmpty { InstitutionPolicyEngine.DEFAULT_SCHOOL_DAYS_BD }
                        ),
                        "Class schedule saved."
                    )
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("campus_save_schedule_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Class Schedule", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun CampusClassesTab(
    classes: List<InstitutionClassDoc>,
    onCreateClass: (String, String) -> Unit,
    onToggleClassExamLock: (InstitutionClassDoc, Boolean, Int) -> Unit,
    onDeleteClass: (InstitutionClassDoc) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var className by remember { mutableStateOf("") }
    var teacherName by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = cs.surfaceContainerHigh,
            border = BorderStroke(1.dp, cs.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Add Class / Section / Batch", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = className,
                    onValueChange = { className = it.take(60) },
                    label = { Text("e.g. Class 10 - Science / HSC 1st Year") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("campus_new_class_name")
                )
                OutlinedTextField(
                    value = teacherName,
                    onValueChange = { teacherName = it.take(60) },
                    label = { Text("Class teacher (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (className.trim().length >= 2) {
                            onCreateClass(className, teacherName)
                            className = ""
                            teacherName = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("campus_create_class_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Create Class", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (classes.isEmpty()) {
            Text(
                text = "No classes created yet. Add classes or batches so students can pick their group when enrolling.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(8.dp)
            )
        } else {
            classes.forEach { cls ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, if (cls.overrideExamLockActive) cs.error.copy(alpha = 0.5f) else cs.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.School, contentDescription = null, tint = cs.primary)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cls.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Code: ${cls.classCode}" + if (cls.teacherName.isNotBlank()) " • ${cls.teacherName}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteClass(cls) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete class", tint = cs.error)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { onToggleClassExamLock(cls, !cls.overrideExamLockActive, 60) },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(if (cls.overrideExamLockActive) "Unlock Class" else "1h Exam Lock")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CampusStudentsTab(
    students: List<InstitutionStudentDoc>,
    exceptions: List<InstitutionExceptionDoc>,
    onTogglePause: (InstitutionStudentDoc) -> Unit,
    onRemoveStudent: (InstitutionStudentDoc) -> Unit,
    onReviewException: (InstitutionExceptionDoc, Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var search by remember { mutableStateOf("") }
    val pending = exceptions.filter { it.status == ExceptionStatus.PENDING.code }
    val filtered = remember(students, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) students else students.filter {
            it.studentName.lowercase().contains(q) ||
                it.rollNumber.lowercase().contains(q) ||
                it.className.lowercase().contains(q)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (pending.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = cs.secondaryContainer,
                border = BorderStroke(1.dp, cs.secondary.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = cs.secondary)
                        Text(
                            text = "Pending Pass Requests (${pending.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    pending.forEach { req ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = cs.surface
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "${req.studentName} (Roll ${req.rollNumber.ifBlank { "-" }}) • ${req.requestedMinutes}m",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(req.reason, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onReviewException(req, true) },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Approve")
                                    }
                                    OutlinedButton(
                                        onClick = { onReviewException(req, false) },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Decline")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Search name, roll, or class") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("campus_student_search")
        )

        if (filtered.isEmpty()) {
            Text(
                text = "No enrolled students match. Share your Student Join Code for students to enroll with consent.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(8.dp)
            )
        } else {
            filtered.forEach { student ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, if (student.individualPaused) cs.error.copy(alpha = 0.45f) else cs.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (student.accessibilityEnabled) Icons.Rounded.VerifiedUser else Icons.Rounded.WarningAmber,
                                contentDescription = if (student.accessibilityEnabled) "Shield Active" else "Shield Off",
                                tint = if (student.accessibilityEnabled) cs.primary else cs.error
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = student.studentName + if (student.rollNumber.isNotBlank()) " • Roll ${student.rollNumber}" else "",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${student.className} • ${student.todayScreenMinutes}m today • ${student.blockedAttempts} blocked",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onRemoveStudent(student) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove student", tint = cs.error)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { onTogglePause(student) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(if (student.individualPaused) "Resume Phone" else "Pause Phone")
                            }
                            Text(
                                text = if (student.accessibilityEnabled) "Shield ON" else "Shield OFF",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (student.accessibilityEnabled) cs.primary else cs.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CampusPolicyAndNoticesTab(
    inst: InstitutionDoc,
    notices: List<InstitutionNoticeDoc>,
    isAdmin: Boolean,
    onUpdatePolicy: (Map<String, Any>, String) -> Unit,
    onBroadcastNotice: (String, String, NoticePriority) -> Unit,
    onDeleteNotice: (InstitutionNoticeDoc) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var noticeTitle by remember { mutableStateOf("") }
    var noticeBody by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(NoticePriority.NORMAL) }
    var domainInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Notice Broadcast
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = cs.surfaceContainerHigh,
            border = BorderStroke(1.dp, cs.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = cs.primary)
                    Text("Broadcast Campus Notice", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(
                    value = noticeTitle,
                    onValueChange = { noticeTitle = it.take(100) },
                    label = { Text("Title (e.g. Exam Routine Update)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("campus_notice_title_input")
                )
                OutlinedTextField(
                    value = noticeBody,
                    onValueChange = { noticeBody = it.take(400) },
                    label = { Text("Message to all students") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("campus_notice_body_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NoticePriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.labelEn) }
                        )
                    }
                }
                Button(
                    onClick = {
                        if (noticeTitle.isNotBlank() && noticeBody.isNotBlank()) {
                            onBroadcastNotice(noticeTitle, noticeBody, priority)
                            noticeTitle = ""
                            noticeBody = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("campus_send_notice_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Send Notice", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (isAdmin) {
            // Forced Protection Policy Toggles
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerHigh,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = cs.primary)
                        Text("Enforced Safety Policies", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    PolicySwitchRow("Lock Protection & Anti-Tamper", inst.protectionLocked) {
                        onUpdatePolicy(mapOf("protectionLocked" to it), "Protection lock updated.")
                    }
                    PolicySwitchRow("Force Adult / Unsafe Web Shield", inst.adultBlockForced) {
                        onUpdatePolicy(mapOf("adultBlockForced" to it), "Adult shield policy updated.")
                    }
                    PolicySwitchRow("Force Block Reels / Shorts / TikTok", inst.reelsBlockForced) {
                        onUpdatePolicy(mapOf("reelsBlockForced" to it), "Short-video policy updated.")
                    }
                    PolicySwitchRow("Force YouTube Study Mode", inst.youtubeStudyForced) {
                        onUpdatePolicy(mapOf("youtubeStudyForced" to it), "YouTube Study policy updated.")
                    }

                    Spacer(Modifier.height(4.dp))
                    Text("Daily Non-Essential Limit", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0 to "Off", 60 to "1h", 120 to "2h", 180 to "3h", 240 to "4h").forEach { (mins, lbl) ->
                            FilterChip(
                                selected = inst.dailyLimitMinutes == mins,
                                onClick = { onUpdatePolicy(mapOf("dailyLimitMinutes" to mins), "Daily limit set to $lbl.") },
                                label = { Text(lbl) }
                            )
                        }
                    }
                }
            }

            // Campus Blocked App Presets
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerHigh,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Blocked Distraction & Gaming Apps", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Tap to toggle apps restricted on student phones.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    val blockedSet = inst.blockedAppPackages.toSet()
                    InstitutionPolicyEngine.CAMPUS_BLOCK_APP_PRESETS.chunked(2).forEach { rowItems ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowItems.forEach { preset ->
                                val selected = preset.packageName in blockedSet
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val next = if (selected) blockedSet - preset.packageName else (blockedSet + preset.packageName).take(40).toSet()
                                        onUpdatePolicy(mapOf("blockedAppPackages" to next.toList()), "${preset.displayName} updated.")
                                    },
                                    label = { Text(preset.displayName, maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // Campus Blocked Domains
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerHigh,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Campus Blocked Websites (${inst.blockedDomains.size}/50)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = domainInput,
                            onValueChange = { domainInput = it },
                            label = { Text("e.g. gambling-site.com") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val d = InstitutionPolicyEngine.sanitizeDomain(domainInput)
                                if (InstitutionPolicyEngine.isValidDomain(d)) {
                                    val next = (inst.blockedDomains + d).distinct().take(50)
                                    onUpdatePolicy(mapOf("blockedDomains" to next), "Added $d")
                                    domainInput = ""
                                }
                            },
                            modifier = Modifier.height(52.dp)
                        ) { Text("Add") }
                    }
                    inst.blockedDomains.forEach { dom ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(dom, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                val next = inst.blockedDomains.filterNot { it == dom }
                                onUpdatePolicy(mapOf("blockedDomains" to next), "Removed $dom")
                            }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove domain", tint = cs.error)
                            }
                        }
                    }
                }
            }
        }

        // Recent Notices Feed
        if (notices.isNotEmpty()) {
            Text("Recent Notices", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            notices.take(10).forEach { n ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${n.title} • ${n.priority}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(n.body, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDeleteNotice(n) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete notice", tint = cs.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PolicySwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun CampusKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            }
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
    }
}

@Composable
private fun CodeCopyRow(
    label: String,
    code: String,
    onCopy: () -> Unit,
    testTag: String
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Key, contentDescription = null, tint = cs.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                Text(code, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cs.onSurface)
            }
            IconButton(onClick = onCopy, modifier = Modifier.testTag(testTag)) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $label", tint = cs.primary)
            }
        }
    }
}
