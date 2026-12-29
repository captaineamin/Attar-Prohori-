package com.example.examos.ui

import android.app.Activity
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.examos.ExamDisplayMode
import com.example.examos.ExamQuestionRegion
import com.example.ui.auth.GoogleSignInHelper
import com.example.examos.ExamQuestionType
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentExamRunnerScreen(
    state: ExamOsUiState,
    vm: ExamOsViewModel,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val exam = state.selectedExam
    var pairingPayloadInput by remember { mutableStateOf("") }
    var lockPinned by remember { mutableStateOf(false) }

    // App-Switch Detection (timestamped audit log whenever student leaves exam screen)
    DisposableEffect(lifecycleOwner, state.studentSessionActive) {
        val observer = LifecycleEventObserver { _, event ->
            if (state.studentSessionActive && event == Lifecycle.Event.ON_STOP) {
                vm.recordAppSwitchDetected()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val mm = state.studentRemainingSeconds / 60L
    val ss = state.studentRemainingSeconds % 60L
    val timeText = String.format(Locale.US, "%02d:%02d", mm, ss)
    val lowTime = state.studentSessionActive && state.studentRemainingSeconds in 1L..300L

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = exam?.title ?: "Student Exam Runner",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                        Text(
                            text = if (state.studentSessionActive) {
                                "Time $timeText • Switches: ${state.studentAppSwitchCount} • Auto-Saved"
                            } else {
                                "Offline Exam Mode"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (lowTime) cs.error else cs.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("student_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (state.studentSessionActive) {
                        IconButton(
                            onClick = {
                                val act = GoogleSignInHelper.findActivity(context)
                                if (act != null) {
                                    runCatching {
                                        if (!lockPinned) {
                                            act.startLockTask()
                                            lockPinned = true
                                        } else {
                                            act.stopLockTask()
                                            lockPinned = false
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.testTag("student_lock_pin_button")
                        ) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = "Toggle Exam Screen Pin",
                                tint = if (lockPinned) cs.primary else cs.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.surface)
            )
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
                    .widthIn(max = 700.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Spacer(Modifier.height(4.dp)) }

                state.statusMessage?.let { msg ->
                    item { StatusBanner(msg, isError = false, onDismiss = vm::clearMessages) }
                }
                state.errorMessage?.let { msg ->
                    item { StatusBanner(msg, isError = true, onDismiss = vm::clearMessages) }
                }

                // Result summary right after submit
                state.lastStudentResult?.let { res ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cs.primaryContainer,
                            border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = cs.primary)
                                    Text("Exam Submitted Offline", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                }
                                Text(
                                    "Score: ${res.score} / ${res.maxAutoMarks}  •  Correct: ${res.correctCount}  •  Wrong: ${res.wrongCount}  •  Skipped: ${res.skippedCount}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    "Negative Deducted: -${res.negativeDeduction}  •  App Switches: ${res.appSwitchCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                                OutlinedButton(onClick = { vm.openSubScreen(ExamOsSubScreen.RESULTS) }) {
                                    Text("View Merit List & Audit Log")
                                }
                            }
                        }
                    }
                }

                if (!state.studentSessionActive) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = cs.surface,
                            border = BorderStroke(1.dp, cs.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Student Check-In", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                OutlinedTextField(
                                    value = state.studentName,
                                    onValueChange = { vm.updateStudentProfile(it, state.studentRoll, state.studentHostIp) },
                                    label = { Text("Student Name") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_name_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = state.studentRoll,
                                        onValueChange = { vm.updateStudentProfile(state.studentName, it, state.studentHostIp) },
                                        label = { Text("Roll No") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = state.studentHostIp,
                                        onValueChange = { vm.updateStudentProfile(state.studentName, state.studentRoll, it) },
                                        label = { Text("Teacher IP (Optional)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Button(
                                    onClick = vm::startStudentExamSession,
                                    enabled = exam != null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_start_exam_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (exam != null) "Start '${exam.title}' (${exam.durationMinutes} min)" else "No Exam Selected")
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = cs.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, cs.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Join via Offline Pairing Payload", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                OutlinedTextField(
                                    value = pairingPayloadInput,
                                    onValueChange = { pairingPayloadInput = it },
                                    label = { Text("Paste QR JSON Payload") },
                                    maxLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedButton(
                                    onClick = { vm.joinExamFromQrPayload(pairingPayloadInput) },
                                    enabled = pairingPayloadInput.isNotBlank()
                                ) {
                                    Text("Import Exam Offline")
                                }
                            }
                        }
                    }
                } else {
                    // Display Mode Bar (Full Page / Individual / Mixed)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExamDisplayMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = state.studentDisplayMode == mode,
                                    onClick = { vm.setStudentDisplayMode(mode) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                        if (state.studentAppSwitchCount > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = cs.error, modifier = Modifier.size(16.dp))
                                Text(
                                    "Audit recorded ${state.studentAppSwitchCount} app switch(es).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.error
                                )
                            }
                        }
                    }

                    // Full Page Paper Preview (Full Page or Mixed)
                    if (state.studentDisplayMode != ExamDisplayMode.INDIVIDUAL && state.pages.isNotEmpty()) {
                        items(state.pages, key = { it.id }) { pg ->
                            val bmp = remember(pg.imagePath) { vm.loadBitmapForPath(pg.imagePath) }
                            if (bmp != null) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, cs.outlineVariant),
                                    color = Color.White,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Question paper page ${pg.pageIndex + 1}",
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    // Digital Answer Grid (with cached cropped question preview in Individual mode)
                    items(state.regions.sortedWith(compareBy({ it.pageIndex }, { it.questionNumber })), key = { it.id }) { q ->
                        val pagePath = state.pages.firstOrNull { it.pageIndex == q.pageIndex }?.imagePath
                        val pageBitmap = remember(pagePath) {
                            pagePath?.let { vm.loadBitmapForPath(it) }
                        }
                        val cropBmp = remember(q.id, pageBitmap, state.studentDisplayMode) {
                            if (state.studentDisplayMode == ExamDisplayMode.INDIVIDUAL) {
                                cropRegionBitmap(pageBitmap, q)
                            } else null
                        }
                        StudentAnswerCard(
                            question = q,
                            cropBitmap = cropBmp,
                            selectedResponse = state.studentAnswers[q.id].orEmpty(),
                            onAnswer = { vm.recordStudentAnswer(q, it) }
                        )
                    }

                    item {
                        Button(
                            onClick = { vm.submitStudentExam(autoSubmitted = false) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("student_submit_exam_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Submit Answers Offline")
                        }
                    }
                }

                item { Spacer(Modifier.height(36.dp)) }
            }
        }
    }
}

@Composable
private fun StudentAnswerCard(
    question: ExamQuestionRegion,
    cropBitmap: Bitmap?,
    selectedResponse: String,
    onAnswer: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surface,
        border = BorderStroke(
            1.dp,
            if (selectedResponse.isNotBlank()) cs.primary.copy(alpha = 0.55f) else cs.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Q${question.questionNumber} • ${question.type.label}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    "${question.marks} mark(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
            if (cropBitmap != null) {
                Image(
                    bitmap = cropBitmap.asImageBitmap(),
                    contentDescription = "Question ${question.questionNumber} image crop",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                )
            }
            when (question.type) {
                ExamQuestionType.MCQ -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("A", "B", "C", "D").forEach { opt ->
                            FilterChip(
                                selected = selectedResponse.equals(opt, ignoreCase = true),
                                onClick = { onAnswer(opt) },
                                label = { Text(opt, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }
                ExamQuestionType.TRUE_FALSE -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("TRUE", "FALSE").forEach { opt ->
                            FilterChip(
                                selected = selectedResponse.equals(opt, ignoreCase = true),
                                onClick = { onAnswer(opt) },
                                label = { Text(opt, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }
                else -> {
                    OutlinedTextField(
                        value = selectedResponse,
                        onValueChange = onAnswer,
                        label = { Text("Type your answer") },
                        maxLines = if (question.type == ExamQuestionType.CQ) 5 else 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

private fun cropRegionBitmap(full: Bitmap?, q: ExamQuestionRegion): Bitmap? {
    if (full == null || full.isRecycled) return null
    return runCatching {
        val x = (q.left * full.width).toInt().coerceIn(0, full.width - 1)
        val y = (q.top * full.height).toInt().coerceIn(0, full.height - 1)
        val w = ((q.right - q.left) * full.width).toInt().coerceIn(1, full.width - x)
        val h = ((q.bottom - q.top) * full.height).toInt().coerceIn(1, full.height - y)
        Bitmap.createBitmap(full, x, y, w, h)
    }.getOrNull()
}
