package com.example.ui.screens

import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.GuardSettingsState
import com.example.engine.FeatureLockKeys
import com.example.protection.GuardPermissionsStatus
import com.example.protection.PermissionHelper
import com.example.ui.components.StatusPill
import com.example.ui.components.TimeLockBadgeAction
import com.example.ui.components.TimeLockPickerDialog
import com.example.ui.theme.AlarmCardBg
import com.example.ui.theme.AmberGoldSoft
import com.example.ui.theme.BorderLight
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MathCardBg
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.NeonPurpleSoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NightCurfewScreen(
    settings: GuardSettingsState,
    permissions: GuardPermissionsStatus,
    onUpdateCurfew: (enabled: Boolean, startMinute: Int, endMinute: Int) -> Unit,
    onLockFeatureDuration: (String, Int) -> Unit = { _, _ -> },
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var showTimeLockDialog by remember { mutableStateOf(false) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val isCurfewLocked = settings.isFeatureTimeLocked(FeatureLockKeys.NIGHT_CURFEW, nowMillis)

    val startMin = settings.nightCurfewStartMinute
    val endMin = settings.nightCurfewEndMinute

    val presets = listOf(
        Triple("10:00 PM - 5:00 AM", 22 * 60, 5 * 60),
        Triple("10:30 PM - 5:30 AM", 22 * 60 + 30, 5 * 60 + 30),
        Triple("11:00 PM - 6:00 AM", 23 * 60, 6 * 60),
        Triple("11:30 PM - 6:30 AM", 23 * 60 + 30, 6 * 60 + 30)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("night_curfew_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = InkPrimary
                        )
                    }
                    Column {
                        Text(
                            text = "Night Curfew Lock",
                            style = MaterialTheme.typography.headlineMedium,
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Sleep-time phone lock (Calls & SMS only)",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
                StatusPill(
                    text = if (settings.nightCurfewEnabled) "ACTIVE" else "OFF",
                    color = if (settings.nightCurfewEnabled) NeonPurpleSoft else InkSecondary
                )
            }

            if (!permissions.accessibilityEnabled) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = AlarmCardBg,
                    border = BorderStroke(1.dp, AmberGoldSoft)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Accessibility Service Required",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary
                            )
                            Text(
                                text = "Enable Attar Prohori Accessibility Service to lock apps during night hours.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        OutlinedButton(
                            onClick = { PermissionHelper.openAccessibilitySettings(context) },
                            modifier = Modifier.testTag("night_curfew_perm_button")
                        ) {
                            Text("Enable")
                        }
                    }
                }
            }

            // Master Enable Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = if (settings.nightCurfewEnabled) MathCardBg else SurfaceCard,
                border = BorderStroke(
                    1.5.dp,
                    if (settings.nightCurfewEnabled) NeonPurpleSoft else BorderLight
                )
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (settings.nightCurfewEnabled) NeonPurpleSoft else InkSecondary,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = "Enable Night Curfew",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = InkPrimary
                                )
                                Text(
                                    text = "Automatically locks all apps except Communication from bedtime until morning unlock.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                        Switch(
                            checked = settings.nightCurfewEnabled,
                            enabled = !isCurfewLocked || !settings.nightCurfewEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateCurfew(enabled, startMin, endMin)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = NeonPurpleSoft
                            ),
                            modifier = Modifier.testTag("night_curfew_enable_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isCurfewLocked) "Committed until timer expires" else "Prevent turning off early",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                        TimeLockBadgeAction(
                            isLocked = isCurfewLocked,
                            unlockAtMillis = settings.featureLockUntil(FeatureLockKeys.NIGHT_CURFEW),
                            nowMillis = nowMillis,
                            isStrictModeActive = settings.isStrictModeActive(nowMillis),
                            accent = NeonPurpleSoft,
                            onRequestLock = { showTimeLockDialog = true },
                            testTag = "night_curfew_timelock_btn"
                        )
                    }
                }
            }

            // Curfew Schedule Picker Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = NeonBlueSoft,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Bedtime & Morning Unlock Window",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TimeSlotPickerTile(
                            label = "LOCK STARTS",
                            timeText = formatCurfewMinute(startMin),
                            onClick = {
                                if (!isCurfewLocked) {
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            onUpdateCurfew(settings.nightCurfewEnabled, h * 60 + m, endMin)
                                        },
                                        startMin / 60,
                                        startMin % 60,
                                        false
                                    ).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("night_curfew_start_picker")
                        )

                        TimeSlotPickerTile(
                            label = "UNLOCKS AT",
                            timeText = formatCurfewMinute(endMin),
                            onClick = {
                                if (!isCurfewLocked) {
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            onUpdateCurfew(settings.nightCurfewEnabled, startMin, h * 60 + m)
                                        },
                                        endMin / 60,
                                        endMin % 60,
                                        false
                                    ).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("night_curfew_end_picker")
                        )
                    }

                    Text(
                        text = "Quick Presets",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkSecondary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { (label, sMin, eMin) ->
                            val selected = startMin == sMin && endMin == eMin
                            OutlinedButton(
                                onClick = {
                                    onUpdateCurfew(settings.nightCurfewEnabled, sMin, eMin)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) NeonPurpleSoft else BorderLight
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) NeonPurpleSoft else InkPrimary,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            // Communication-Only Policy Explanation Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = AlarmCardBg,
                border = BorderStroke(1.dp, GuardGreenSoft.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = null,
                            tint = GuardGreenSoft,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Only Communication Apps Stay Open",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                    }
                    Text(
                        text = "During your active curfew (${formatCurfewMinute(startMin)} to ${formatCurfewMinute(endMin)}), Phone Dialer, Contacts, SMS, and your whitelisted messaging apps stay open for urgent calls. Social media, YouTube, browsers, photos, and games remain locked until morning.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = GuardGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Allowed list syncs from Study Lock > Allowed Communication Apps",
                            style = MaterialTheme.typography.labelMedium,
                            color = GuardGreenSoft
                        )
                    }
                }
            }
        }
    }

    if (showTimeLockDialog) {
        TimeLockPickerDialog(
            featureTitle = "Night Curfew",
            accent = NeonPurpleSoft,
            onSelectDurationMinutes = { mins ->
                if (!settings.nightCurfewEnabled) {
                    onUpdateCurfew(true, startMin, endMin)
                }
                onLockFeatureDuration(FeatureLockKeys.NIGHT_CURFEW, mins)
            },
            onDismiss = { showTimeLockDialog = false }
        )
    }
}

@Composable
private fun TimeSlotPickerTile(
    label: String,
    timeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, NeonBlueSoft.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = NeonBlueSoft,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = timeText,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                color = InkPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tap to change",
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary
            )
        }
    }
}

private fun formatCurfewMinute(minuteOfDay: Int): String {
    val total = ((minuteOfDay % 1440) + 1440) % 1440
    val hour24 = total / 60
    val min = total % 60
    val amPm = if (hour24 >= 12) "PM" else "AM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(Locale.US, "%02d:%02d %s", hour12, min, amPm)
}
