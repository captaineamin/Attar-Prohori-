package com.example.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.attarprohori.shared.RecurringBlockSchedule
import com.attarprohori.shared.ScheduleAppGroup

/**
 * Named recurring block schedules section (e.g., "Deep Sleep", 10:00 PM -> 6:00 AM, S M T W T F S).
 * Enforced live inside GuardAccessibilityService.
 */
@Composable
fun RecurringSchedulesSection(
    schedules: List<RecurringBlockSchedule>,
    onSaveSchedule: (RecurringBlockSchedule) -> Unit,
    onToggleSchedule: (scheduleId: String, enabled: Boolean) -> Unit,
    onDeleteSchedule: (scheduleId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    var editingSchedule by remember { mutableStateOf<RecurringBlockSchedule?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("recurring_schedules_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = cs.surfaceContainerHigh,
            border = BorderStroke(1.dp, cs.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DateRange,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Recurring Block Schedules",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface
                            )
                            Text(
                                text = "Stop the scroll on repeat (e.g. Deep Sleep)",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            editingSchedule = RecurringBlockSchedule(
                                id = "sched_${System.currentTimeMillis()}",
                                name = "Deep Sleep",
                                startMinuteOfDay = 22 * 60,
                                endMinuteOfDay = 6 * 60,
                                daysOfWeek = setOf(0, 1, 2, 3, 4, 5, 6),
                                appGroup = ScheduleAppGroup.SOCIAL_MEDIA,
                                enabled = true
                            )
                            showDialog = true
                        },
                        modifier = Modifier.testTag("add_recurring_schedule_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New")
                    }
                }

                if (schedules.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No recurring schedules yet",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onSurface
                            )
                            Text(
                                text = "Create a Deep Sleep or Study Focus window to automatically block social feeds every day.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    onSaveSchedule(
                                        RecurringBlockSchedule.defaultDeepSleep().copy(enabled = true)
                                    )
                                },
                                modifier = Modifier.testTag("quick_add_deep_sleep_btn")
                            ) {
                                Text("Add Deep Sleep (10 PM – 6 AM)")
                            }
                        }
                    }
                } else {
                    schedules.forEach { sched ->
                        RecurringScheduleCard(
                            schedule = sched,
                            onEdit = {
                                editingSchedule = sched
                                showDialog = true
                            },
                            onToggle = { checked -> onToggleSchedule(sched.id, checked) },
                            onDelete = { onDeleteSchedule(sched.id) }
                        )
                    }
                }
            }
        }
    }

    val currentEditing = editingSchedule
    if (showDialog && currentEditing != null) {
        RecurringScheduleEditorDialog(
            initial = currentEditing,
            onDismiss = { showDialog = false },
            onSave = { updated ->
                onSaveSchedule(updated)
                showDialog = false
            }
        )
    }
}

@Composable
private fun RecurringScheduleCard(
    schedule: RecurringBlockSchedule,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val rangeText = "${RecurringBlockSchedule.formatTime12h(schedule.startMinuteOfDay)} – ${RecurringBlockSchedule.formatTime12h(schedule.endMinuteOfDay)}"
    val dayLetters = listOf("S", "M", "T", "W", "T", "F", "S")

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, if (schedule.enabled) cs.primary.copy(alpha = 0.4f) else cs.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .testTag("recurring_schedule_card_${schedule.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = schedule.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$rangeText · ${schedule.daysSummary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.primary
                    )
                    Text(
                        text = "Blocks: ${schedule.appGroup.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Switch(
                    checked = schedule.enabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("recurring_schedule_switch_${schedule.id}")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    dayLetters.forEachIndexed { idx, letter ->
                        val selected = idx in schedule.daysOfWeek
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (selected) cs.primary else cs.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) cs.onPrimary else cs.onSurfaceVariant
                            )
                        }
                    }
                }
                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("recurring_schedule_edit_${schedule.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit ${schedule.name}",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("recurring_schedule_delete_${schedule.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Delete ${schedule.name}",
                            tint = cs.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecurringScheduleEditorDialog(
    initial: RecurringBlockSchedule,
    onDismiss: () -> Unit,
    onSave: (RecurringBlockSchedule) -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var name by remember { mutableStateOf(initial.name) }
    var startMin by remember { mutableIntStateOf(initial.startMinuteOfDay) }
    var endMin by remember { mutableIntStateOf(initial.endMinuteOfDay) }
    var selectedDays by remember { mutableStateOf(initial.daysOfWeek) }
    var selectedGroup by remember { mutableStateOf(initial.appGroup) }

    val draft = remember(name, startMin, endMin, selectedDays, selectedGroup) {
        initial.copy(
            name = name.trim().ifBlank { "Focus Block" },
            startMinuteOfDay = startMin,
            endMinuteOfDay = endMin,
            daysOfWeek = selectedDays,
            appGroup = selectedGroup
        )
    }
    val dayLetters = listOf("S", "M", "T", "W", "T", "F", "S")

    fun openTimePicker(currentMinutes: Int, onPicked: (Int) -> Unit) {
        val h = (currentMinutes / 60).coerceIn(0, 23)
        val m = (currentMinutes % 60).coerceIn(0, 59)
        TimePickerDialog(context, { _, pickedHour, pickedMin ->
            onPicked(pickedHour * 60 + pickedMin)
        }, h, m, false).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Block Schedule",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(36) },
                    label = { Text("Schedule Name") },
                    placeholder = { Text("Deep Sleep") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recurring_dialog_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { openTimePicker(startMin) { startMin = it } },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("recurring_dialog_from_btn")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("From", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(
                                text = RecurringBlockSchedule.formatTime12h(startMin),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { openTimePicker(endMin) { endMin = it } },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("recurring_dialog_to_btn")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("To", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(
                                text = RecurringBlockSchedule.formatTime12h(endMin),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                Text(
                    text = if (draft.durationMinutes < RecurringBlockSchedule.MIN_DURATION_MINUTES) {
                        "Schedule must be at least ${RecurringBlockSchedule.MIN_DURATION_MINUTES} minutes long"
                    } else if (draft.isOvernight) {
                        "Overnight schedule (${draft.durationMinutes / 60}h ${draft.durationMinutes % 60}m)"
                    } else {
                        "Duration: ${draft.durationMinutes / 60}h ${draft.durationMinutes % 60}m"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (draft.durationMinutes < RecurringBlockSchedule.MIN_DURATION_MINUTES) cs.error else cs.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "On these days:",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurface
                    )
                    Text(
                        text = draft.daysSummary,
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    dayLetters.forEachIndexed { idx, letter ->
                        val isSelected = idx in selectedDays
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) cs.primary else cs.surfaceContainerHigh)
                                .clickable {
                                    selectedDays = if (isSelected) selectedDays - idx else selectedDays + idx
                                }
                                .testTag("recurring_day_pill_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) cs.onPrimary else cs.onSurfaceVariant
                            )
                        }
                    }
                }

                Text(
                    text = "Apps Blocked",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurface
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ScheduleAppGroup.entries.forEach { group ->
                        FilterChip(
                            selected = selectedGroup == group,
                            onClick = { selectedGroup = group },
                            label = { Text(group.title) },
                            modifier = Modifier.testTag("recurring_group_chip_${group.code}")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft) },
                enabled = draft.isValidDuration,
                modifier = Modifier.testTag("recurring_dialog_save_btn")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
