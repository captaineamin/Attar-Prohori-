package com.example.soul.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soul.LiveClassStatus
import com.example.soul.SoulCourseDoc
import com.example.soul.SoulDomain
import com.example.soul.SoulLesson
import com.example.soul.SoulLiveClassDoc
import com.example.soul.SoulMediaUtils
import com.example.soul.SoulScholarDoc
import com.example.ui.theme.AlertRed
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.GuardGreen
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class AdminCourseFormPayload(
    val existingCourseId: String?,
    val domain: SoulDomain,
    val titleEn: String,
    val titleBn: String,
    val summaryEn: String,
    val summaryBn: String,
    val level: String,
    val estimatedMinutes: Int,
    val youtubeUrl: String,
    val lessons: List<SoulLesson>,
    val active: Boolean
)

data class AdminLiveClassFormPayload(
    val existingClassId: String?,
    val domain: SoulDomain,
    val titleEn: String,
    val titleBn: String,
    val descriptionEn: String,
    val descriptionBn: String,
    val instructorName: String,
    val scholarId: String,
    val scheduledAtMillis: Long,
    val durationMinutes: Int,
    val status: LiveClassStatus,
    val joinUrl: String,
    val replayYoutubeUrl: String,
    val active: Boolean
)

@Composable
internal fun AdminCourseEditorDialog(
    editingCourse: SoulCourseDoc?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (AdminCourseFormPayload) -> Unit
) {
    var domain by remember(editingCourse) { mutableStateOf(editingCourse?.resolvedDomain() ?: SoulDomain.PERSONAL_GROWTH) }
    var level by remember(editingCourse) { mutableStateOf(editingCourse?.level?.ifBlank { "PRACTICE" } ?: "PRACTICE") }
    var titleEn by remember(editingCourse) { mutableStateOf(editingCourse?.titleEn.orEmpty()) }
    var titleBn by remember(editingCourse) { mutableStateOf(editingCourse?.titleBn.orEmpty()) }
    var summaryEn by remember(editingCourse) { mutableStateOf(editingCourse?.summaryEn.orEmpty()) }
    var summaryBn by remember(editingCourse) { mutableStateOf(editingCourse?.summaryBn.orEmpty()) }
    var minutesStr by remember(editingCourse) { mutableStateOf((editingCourse?.estimatedMinutes ?: 40).toString()) }
    var youtubeUrl by remember(editingCourse) { mutableStateOf(editingCourse?.youtubeUrl.orEmpty()) }
    val lessons = remember(editingCourse) {
        mutableStateListOf<SoulLesson>().apply {
            val existing = editingCourse?.parsedLessons().orEmpty()
            if (existing.isNotEmpty()) addAll(existing)
            else add(SoulLesson(lessonId = "l1", minutes = 12))
        }
    }

    val ytPreviewId = remember(youtubeUrl) { SoulMediaUtils.extractYouTubeVideoId(youtubeUrl) }
    val hasValidLesson = lessons.any { it.titleEn.trim().length >= 3 || it.titleBn.trim().length >= 3 }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (editingCourse == null) "Create YouTube Video Course" else "Edit Course & Videos",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SoulDomain.entries.forEach { d ->
                        FilterChip(selected = domain == d, onClick = { domain = d }, label = { Text(d.shortEn) })
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("FOUNDATION", "PRACTICE", "MASTERY").forEach { lv ->
                        FilterChip(selected = level == lv, onClick = { level = lv }, label = { Text(lv) })
                    }
                }
                OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Course Title (English) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = titleBn, onValueChange = { titleBn = it }, label = { Text("Course Title (Bangla) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = summaryEn, onValueChange = { summaryEn = it }, label = { Text("Summary (English)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = summaryBn, onValueChange = { summaryBn = it }, label = { Text("Summary (Bangla)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = minutesStr,
                    onValueChange = { minutesStr = it.filter(Char::isDigit).take(3) },
                    label = { Text("Total Duration (minutes)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = youtubeUrl,
                    onValueChange = { youtubeUrl = it },
                    label = { Text("Main Course YouTube Link (Low server cost!)") },
                    supportingText = {
                        if (youtubeUrl.isNotBlank()) {
                            Text(
                                text = if (ytPreviewId != null) "✓ YouTube video detected: $ytPreviewId"
                                else if (SoulMediaUtils.isValidHttpsUrl(youtubeUrl)) "HTTPS link valid (external open)"
                                else "Paste a valid https://youtube.com/... or youtu.be/... link",
                                color = if (ytPreviewId != null) GuardGreen else AlertRed
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Lessons (${lessons.size})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    OutlinedButton(
                        enabled = lessons.size < 30,
                        onClick = { lessons.add(SoulLesson(lessonId = "l${lessons.size + 1}_${System.currentTimeMillis() % 1000}", minutes = 10)) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Add Lesson")
                    }
                }

                lessons.forEachIndexed { idx, lesson ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DeepEmerald.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.25f))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Lesson ${idx + 1}", fontWeight = FontWeight.Bold, color = DeepEmerald)
                                if (lessons.size > 1) {
                                    IconButton(onClick = { lessons.removeAt(idx) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove lesson", tint = AlertRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = lesson.titleEn,
                                onValueChange = { lessons[idx] = lesson.copy(titleEn = it) },
                                label = { Text("Title (English) *") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = lesson.titleBn,
                                onValueChange = { lessons[idx] = lesson.copy(titleBn = it) },
                                label = { Text("Title (Bangla)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = lesson.summaryEn,
                                onValueChange = { lessons[idx] = lesson.copy(summaryEn = it) },
                                label = { Text("Explanation (EN)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = lesson.summaryBn,
                                onValueChange = { lessons[idx] = lesson.copy(summaryBn = it) },
                                label = { Text("Explanation (BN)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = lesson.practiceEn,
                                onValueChange = { lessons[idx] = lesson.copy(practiceEn = it) },
                                label = { Text("Practice Task (EN)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = lesson.practiceBn,
                                onValueChange = { lessons[idx] = lesson.copy(practiceBn = it) },
                                label = { Text("Practice Task (BN)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = lesson.youtubeUrl,
                                onValueChange = { lessons[idx] = lesson.copy(youtubeUrl = it) },
                                label = { Text("Lesson YouTube Video URL (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && titleEn.trim().length >= 3 && titleBn.trim().length >= 3 && hasValidLesson,
                onClick = {
                    onSubmit(
                        AdminCourseFormPayload(
                            existingCourseId = editingCourse?.resolvedCourseId(),
                            domain = domain,
                            titleEn = titleEn,
                            titleBn = titleBn,
                            summaryEn = summaryEn,
                            summaryBn = summaryBn,
                            level = level,
                            estimatedMinutes = minutesStr.toIntOrNull()?.coerceIn(5, 600) ?: 40,
                            youtubeUrl = youtubeUrl,
                            lessons = lessons.toList(),
                            active = editingCourse?.active ?: true
                        )
                    )
                }
            ) {
                Text(if (editingCourse == null) "Publish Course" else "Save Changes")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
internal fun AdminLiveClassEditorDialog(
    editingClass: SoulLiveClassDoc?,
    verifiedScholars: List<SoulScholarDoc>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (AdminLiveClassFormPayload) -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }
    var domain by remember(editingClass) { mutableStateOf(editingClass?.resolvedDomain() ?: SoulDomain.SPIRITUAL_MORAL) }
    var status by remember(editingClass) { mutableStateOf(editingClass?.resolvedStatus() ?: LiveClassStatus.UPCOMING) }
    var titleEn by remember(editingClass) { mutableStateOf(editingClass?.titleEn.orEmpty()) }
    var titleBn by remember(editingClass) { mutableStateOf(editingClass?.titleBn.orEmpty()) }
    var descEn by remember(editingClass) { mutableStateOf(editingClass?.descriptionEn.orEmpty()) }
    var descBn by remember(editingClass) { mutableStateOf(editingClass?.descriptionBn.orEmpty()) }
    var instructorName by remember(editingClass) { mutableStateOf(editingClass?.instructorName.orEmpty()) }
    var scholarId by remember(editingClass) { mutableStateOf(editingClass?.scholarId.orEmpty()) }
    var durationStr by remember(editingClass) { mutableStateOf((editingClass?.durationMinutes ?: 60).toString()) }
    var joinUrl by remember(editingClass) { mutableStateOf(editingClass?.joinUrl.orEmpty()) }
    var replayYoutubeUrl by remember(editingClass) { mutableStateOf(editingClass?.replayYoutubeUrl.orEmpty()) }
    var dateTimeStr by remember(editingClass) {
        val base = editingClass?.scheduledAtMillis?.takeIf { it > 0L } ?: (System.currentTimeMillis() + 3_600_000L * 24)
        mutableStateOf(dateFmt.format(Date(base)))
    }

    val applyQuickOffset = { addHours: Int ->
        val cal = Calendar.getInstance()
        cal.add(Calendar.HOUR_OF_DAY, addHours)
        cal.set(Calendar.MINUTE, 0)
        dateTimeStr = dateFmt.format(cal.time)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (editingClass == null) "Schedule Live Class" else "Edit Live Class",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LiveClassStatus.entries.forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.labelEn) })
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SoulDomain.entries.forEach { d ->
                        FilterChip(selected = domain == d, onClick = { domain = d }, label = { Text(d.shortEn) })
                    }
                }
                OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Class Title (English) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = titleBn, onValueChange = { titleBn = it }, label = { Text("Class Title (Bangla) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = descEn, onValueChange = { descEn = it }, label = { Text("Topic Summary (English)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = descBn, onValueChange = { descBn = it }, label = { Text("Topic Summary (Bangla)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instructorName, onValueChange = { instructorName = it }, label = { Text("Instructor / Scholar Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                if (verifiedScholars.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        verifiedScholars.forEach { s ->
                            FilterChip(
                                selected = scholarId == s.resolvedScholarId(),
                                onClick = {
                                    scholarId = s.resolvedScholarId()
                                    instructorName = s.name
                                },
                                label = { Text(s.name) }
                            )
                        }
                    }
                }

                Text("Quick Schedule:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = false, onClick = { applyQuickOffset(1) }, label = { Text("+1 Hour") })
                    FilterChip(selected = false, onClick = { applyQuickOffset(6) }, label = { Text("+6 Hours") })
                    FilterChip(selected = false, onClick = { applyQuickOffset(24) }, label = { Text("Tomorrow") })
                    FilterChip(selected = false, onClick = { applyQuickOffset(72) }, label = { Text("+3 Days") })
                }
                OutlinedTextField(
                    value = dateTimeStr,
                    onValueChange = { dateTimeStr = it },
                    label = { Text("Date & Time (yyyy-MM-dd HH:mm)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = durationStr,
                    onValueChange = { durationStr = it.filter(Char::isDigit).take(3) },
                    label = { Text("Duration (minutes)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = joinUrl,
                    onValueChange = { joinUrl = it },
                    label = { Text("Live Join Link (YouTube Live / Meet / Zoom https://)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = replayYoutubeUrl,
                    onValueChange = { replayYoutubeUrl = it },
                    label = { Text("Recorded Replay YouTube URL (after class ends)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && titleEn.trim().length >= 3 && titleBn.trim().length >= 3 && instructorName.trim().length >= 2,
                onClick = {
                    val millis = runCatching { dateFmt.parse(dateTimeStr.trim())?.time ?: 0L }.getOrDefault(0L)
                    onSubmit(
                        AdminLiveClassFormPayload(
                            existingClassId = editingClass?.resolvedClassId(),
                            domain = domain,
                            titleEn = titleEn,
                            titleBn = titleBn,
                            descriptionEn = descEn,
                            descriptionBn = descBn,
                            instructorName = instructorName,
                            scholarId = scholarId,
                            scheduledAtMillis = millis,
                            durationMinutes = durationStr.toIntOrNull()?.coerceIn(5, 360) ?: 60,
                            status = status,
                            joinUrl = joinUrl,
                            replayYoutubeUrl = replayYoutubeUrl,
                            active = editingClass?.active ?: true
                        )
                    )
                }
            ) {
                Text(if (editingClass == null) "Publish Live Class" else "Save Changes")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
