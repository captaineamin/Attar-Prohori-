package com.example.examos.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamResultsScreen(
    state: ExamOsUiState,
    vm: ExamOsViewModel,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val exam = state.selectedExam
    val timeFmt = androidx.compose.runtime.remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Merit List & Audit Log",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = exam?.title ?: "Offline Results",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("results_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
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

                // Export PDF Button
                item {
                    Button(
                        onClick = vm::exportAndShareMeritPdf,
                        enabled = exam != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("results_export_pdf_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Export & Share Offline PDF Result Sheet")
                    }
                }

                // Topic Accuracy Summary (from latest student evaluation if available)
                state.lastStudentResult?.let { latest ->
                    if (latest.topicBreakdown.isNotEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = cs.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, cs.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Subject / Topic Accuracy", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    latest.topicBreakdown.forEach { topic ->
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(topic.topic, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                                                Text(
                                                    "${topic.accuracyPercent.toInt()}% (${topic.correct}C/${topic.wrong}W)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = cs.primary
                                                )
                                            }
                                            LinearProgressIndicator(
                                                progress = { (topic.accuracyPercent / 100f).coerceIn(0f, 1f) },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        "Merit List (${state.meritList.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                if (state.meritList.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cs.surface,
                            border = BorderStroke(1.dp, cs.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "No submissions yet. Students who finish the exam will automatically appear ranked here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(state.meritList, key = { "${it.rank}_${it.studentId}" }) { entry ->
                        val mm = entry.elapsedSeconds / 60L
                        val ss = entry.elapsedSeconds % 60L
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (entry.rank == 1) cs.primaryContainer else cs.surface,
                            border = BorderStroke(1.dp, if (entry.rank == 1) cs.primary else cs.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = cs.primary.copy(alpha = 0.14f)) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (entry.rank == 1) {
                                                Icon(Icons.Rounded.Star, contentDescription = null, tint = cs.primary, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(2.dp))
                                            }
                                            Text("#${entry.rank}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                                        }
                                    }
                                    Column {
                                        Text(entry.studentName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            "Roll ${entry.rollNumber.ifBlank { "-" }} • ${String.format(Locale.US, "%02d:%02d", mm, ss)} • Sw: ${entry.appSwitchCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${entry.score}/${entry.maxAutoMarks}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                                    Text("${entry.correctCount}C / ${entry.wrongCount}W", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        "Exam Audit Log (${state.auditLogs.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                items(state.auditLogs.take(40), key = { it.id }) { ev ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cs.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${ev.eventType} • ${ev.actorRole.shortCode}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                Text(ev.detail, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                            Text(timeFmt.format(Date(ev.timestampMillis)), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                    }
                }

                item { Spacer(Modifier.height(32.dp)) }
            }
        }
    }
}
