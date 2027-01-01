package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDateRangePickerState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.HikmatixThemeState
import com.example.ui.theme.TacticalCyberSanctuary
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BlockedAppEntity
import com.example.protection.InstalledAppInfo
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRedSoft
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldSoft
import com.example.ui.theme.BlockCardBg
import com.example.ui.theme.BorderLight
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceWhite
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private fun localDayStartMillis(millis: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

private fun localDayEndMillis(millis: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }
    return cal.timeInMillis
}

private fun localMillisToUtcPickerDate(localMillis: Long): Long {
    val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH),
            0,
            0,
            0
        )
        set(Calendar.MILLISECOND, 0)
    }
    return utcCal.timeInMillis
}

private fun utcPickerDateToLocalDayStart(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    val localCal = Calendar.getInstance().apply {
        clear()
        set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH),
            0,
            0,
            0
        )
        set(Calendar.MILLISECOND, 0)
    }
    return localCal.timeInMillis
}

private fun utcPickerDateToLocalDayEnd(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    val localCal = Calendar.getInstance().apply {
        clear()
        set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH),
            23,
            59,
            59
        )
        set(Calendar.MILLISECOND, 999)
    }
    return localCal.timeInMillis
}

@Composable
fun ScheduleScreen(
    language: String,
    installedApps: List<InstalledAppInfo>,
    blockedRules: List<BlockedAppEntity>,
    onSaveSchedule: (packageName: String, appName: String, dailyLimitMinutes: Int, startMillis: Long, endMillis: Long) -> Unit,
    onDeleteSchedule: (packageName: String) -> Unit,
    recurringSchedules: List<com.attarprohori.shared.RecurringBlockSchedule> = emptyList(),
    onSaveRecurringSchedule: (com.attarprohori.shared.RecurringBlockSchedule) -> Unit = {},
    onToggleRecurringSchedule: (String, Boolean) -> Unit = { _, _ -> },
    onDeleteRecurringSchedule: (String) -> Unit = {}
) {
    val scheduledRules = remember(blockedRules) {
        blockedRules.filter { it.dailyLimitMinutes > 0 }
    }
    var showCreator by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = if (HikmatixThemeState.isDark) Color.Transparent else SurfaceWhite,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreator = true },
                containerColor = AmberGold,
                contentColor = PureWhite,
                modifier = Modifier.testTag("add_schedule_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Usage Schedule")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (HikmatixThemeState.isDark) Color.Transparent else SurfaceWhite)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(
                        text = "Usage Schedules",
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Daily limits & calendar date-range rules",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberGoldSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "recurring_schedules_section") {
                        RecurringSchedulesSection(
                            schedules = recurringSchedules,
                            onSaveSchedule = onSaveRecurringSchedule,
                            onToggleSchedule = onToggleRecurringSchedule,
                            onDeleteSchedule = onDeleteRecurringSchedule
                        )
                    }

                    if (scheduledRules.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = SurfaceCard,
                                border = BorderStroke(1.dp, BorderLight)
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = AmberGoldSoft)
                                    Text(
                                        text = "No usage schedules active",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "Tap + to set a daily limit & date range for Facebook, YouTube, or any app.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkSecondary
                                    )
                                }
                            }
                        }
                    }

                    items(scheduledRules, key = { it.packageName }) { rule ->
                        ScheduleRuleCard(
                            rule = rule,
                            language = language,
                            onDelete = { onDeleteSchedule(rule.packageName) }
                        )
                    }
                }
            }
        }
    }

    if (showCreator) {
        ScheduleEditorDialog(
            installedApps = installedApps,
            onDismiss = { showCreator = false },
            onSave = { pkg, name, mins, start, end ->
                onSaveSchedule(pkg, name, mins, start, end)
                showCreator = false
            }
        )
    }
}

@Composable
private fun ScheduleRuleCard(
    rule: BlockedAppEntity,
    language: String,
    onDelete: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }
    val now = System.currentTimeMillis()
    val effectiveEnd = if (rule.scheduleEndDateMillis == 0L) {
        Long.MAX_VALUE
    } else {
        val cal = Calendar.getInstance().apply { timeInMillis = rule.scheduleEndDateMillis }
        val isMidnight = cal.get(Calendar.HOUR_OF_DAY) == 0 &&
            cal.get(Calendar.MINUTE) == 0 &&
            cal.get(Calendar.SECOND) == 0
        if (isMidnight) rule.scheduleEndDateMillis + 86_399_999L else rule.scheduleEndDateMillis
    }
    val isActive = (rule.scheduleStartDateMillis == 0L || now >= rule.scheduleStartDateMillis) &&
        now <= effectiveEnd

    val startText = if (rule.scheduleStartDateMillis > 0L) dateFmt.format(Date(rule.scheduleStartDateMillis)) else "Today"
    val endText = if (rule.scheduleEndDateMillis > 0L) dateFmt.format(Date(rule.scheduleEndDateMillis)) else "Ongoing"

    val hrs = rule.dailyLimitMinutes / 60
    val mins = rule.dailyLimitMinutes % 60
    val limitText = when {
        hrs > 0 && mins > 0 -> "${hrs}h ${mins}m"
        hrs > 0 -> "${hrs}h"
        else -> "${mins}m"
    }

    val isDarkGlass = HikmatixThemeState.isDark
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = if (isDarkGlass) TacticalCyberSanctuary.SlateGlass.copy(alpha = 0.80f) else SurfaceCard,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    (if (isActive) TacticalCyberSanctuary.ElectricCyan else BorderLight).copy(alpha = if (isDarkGlass) 0.48f else 0.30f),
                    Color.White.copy(alpha = if (isDarkGlass) 0.08f else 0.20f)
                )
            )
        ),
        shadowElevation = if (isDarkGlass) 5.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${rule.appName} Usage Schedule",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Schedule", tint = AlertRedSoft)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Start Date",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSecondary
                    )
                    Text(startText, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = InkSecondary)
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "End Date",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSecondary
                    )
                    Text(endText, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                }
            }

            HorizontalDivider(color = BorderLight)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily Usage Limit",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
                Text(limitText, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Rule Status",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
                StatusPill(
                    text = if (isActive) "Active" else "Scheduled",
                    color = if (isActive) GuardGreenSoft else AmberGoldSoft
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleEditorDialog(
    installedApps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Long, Long) -> Unit
) {
    var appQuery by remember { mutableStateOf("") }
    val filteredApps = remember(installedApps, appQuery) {
        if (appQuery.isBlank()) installedApps
        else installedApps.filter { it.appName.contains(appQuery, ignoreCase = true) }
    }
    var selectedApp by remember { mutableStateOf(installedApps.firstOrNull()) }
    LaunchedEffect(installedApps) {
        if (selectedApp == null && installedApps.isNotEmpty()) {
            selectedApp = installedApps.first()
        }
    }
    var limitMinutes by remember { mutableIntStateOf(90) }
    var startMillis by remember { mutableLongStateOf(localDayStartMillis()) }
    var endMillis by remember {
        mutableLongStateOf(localDayEndMillis(System.currentTimeMillis() + 7L * 86_400_000L))
    }
    var showDatePicker by remember { mutableStateOf(false) }

    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceWhite,
        title = { Text("Create Usage Schedule", color = InkPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = appQuery,
                    onValueChange = { appQuery = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = InkSecondary) },
                    label = { Text("Find app") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.height(130.dp)) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val isSel = selectedApp?.packageName == app.packageName
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isSel) BlockCardBg else Color.Transparent)
                                .clickable { selectedApp = app }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(app.appName, color = if (isSel) AmberGoldSoft else InkPrimary)
                        }
                    }
                }

                val dlgHrs = limitMinutes / 60
                val dlgMins = limitMinutes % 60
                val dlgLimitLabel = when {
                    dlgHrs > 0 && dlgMins > 0 -> "${dlgHrs}h ${dlgMins}m"
                    dlgHrs > 0 -> "${dlgHrs}h"
                    else -> "${dlgMins}m"
                }
                Text(
                    text = "Daily Limit: $dlgLimitLabel",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(30 to "30m", 60 to "1h", 90 to "1h 30m", 120 to "2h", 180 to "3h").forEach { (m, l) ->
                        FilterChip(
                            selected = limitMinutes == m,
                            onClick = { limitMinutes = m },
                            label = { Text(l) }
                        )
                    }
                }
                Slider(
                    value = limitMinutes.toFloat(),
                    onValueChange = { limitMinutes = ((it.toInt() / 5) * 5).coerceAtLeast(15) },
                    valueRange = 15f..300f
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = AmberGoldSoft)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("${dateFmt.format(Date(startMillis))} → ${dateFmt.format(Date(endMillis))}", color = InkPrimary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = selectedApp ?: return@Button
                    val safeEnd = maxOf(startMillis, endMillis)
                    onSave(target.packageName, target.appName, limitMinutes, startMillis, safeEnd)
                },
                enabled = selectedApp != null,
                colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
                modifier = Modifier.testTag("save_schedule_button")
            ) {
                Text("Save Schedule", color = PureWhite, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = InkSecondary) }
        }
    )

    if (showDatePicker) {
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = localMillisToUtcPickerDate(startMillis),
            initialSelectedEndDateMillis = localMillisToUtcPickerDate(endMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedStartDateMillis?.let {
                            startMillis = utcPickerDateToLocalDayStart(it)
                        }
                        val pickedEnd = pickerState.selectedEndDateMillis
                            ?: pickerState.selectedStartDateMillis
                        pickedEnd?.let {
                            endMillis = utcPickerDateToLocalDayEnd(it)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DateRangePicker(state = pickerState, modifier = Modifier.height(420.dp))
        }
    }
}
