package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.GuardSettingsState
import com.example.engine.AdultFilterEngine
import com.example.parental.ParentalControlUiState
import com.example.parental.ParentalLinkDoc
import com.example.parental.ParentalPinHelper
import com.example.parental.ParentalPolicyEvaluator
import com.example.parental.ParentalRole
import com.example.ui.components.ModuleTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlarmCardBg
import com.example.ui.theme.AlarmCardBorder
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.AlertRedSoft
import com.example.ui.theme.AmberGoldSoft
import com.example.ui.theme.BlockCardBg
import com.example.ui.theme.BlockCardBorder
import com.example.ui.theme.BorderLight
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MathCardBg
import com.example.ui.theme.MathCardBorder
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.NeonPurpleSoft
import com.example.ui.theme.ProtectionCardBg
import com.example.ui.theme.ProtectionCardBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite

@Composable
fun ParentalControlScreen(
    settings: GuardSettingsState,
    uiState: ParentalControlUiState,
    onSelectParentMode: () -> Unit,
    onActivateChildMode: (
        pin: String,
        protectionLocked: Boolean,
        forcedShield: Boolean,
        forcedReelsBlock: Boolean,
        forcedYouTubeStudy: Boolean,
        dailyLimitMinutes: Int,
        bedtimeEnabled: Boolean,
        bedtimeStartMinute: Int,
        bedtimeEndMinute: Int
    ) -> Unit,
    onPairChildByCode: (String) -> Unit,
    onSelectChild: (String) -> Unit,
    onPushParentPolicy: (
        childUid: String,
        protectionLocked: Boolean,
        blockAdultWebsitesForced: Boolean,
        reelsBlockForced: Boolean,
        youtubeStudyForced: Boolean,
        instantLockActive: Boolean,
        dailyScreenLimitMinutes: Int,
        bedtimeEnabled: Boolean,
        bedtimeStartMinute: Int,
        bedtimeEndMinute: Int,
        blockedDomains: List<String>
    ) -> Unit,
    onUnlinkChild: (String) -> Unit,
    onSwitchBackFromParent: () -> Unit,
    onVerifyChildPin: (String) -> Boolean,
    onLockChildSession: () -> Unit,
    onRegeneratePairingCode: () -> Unit,
    onUpdateLocalChildPolicy: (
        protectionLocked: Boolean,
        forcedShield: Boolean,
        forcedReelsBlock: Boolean,
        forcedYouTubeStudy: Boolean,
        dailyLimitMinutes: Int,
        bedtimeEnabled: Boolean,
        bedtimeStartMinute: Int,
        bedtimeEndMinute: Int,
        blockedDomains: Set<String>
    ) -> Unit,
    onExitChildModeWithPin: (String) -> Unit,
    onSyncChildTelemetryNow: () -> Unit,
    onClearMessages: () -> Unit,
    onBack: () -> Unit,
    blockedApps: List<com.example.data.local.BlockedAppEntity> = emptyList(),
    onToggleReelsPlatform: (String, Boolean) -> Unit = { _, _ -> },
    onToggleAppAlwaysBlock: (String, String, Boolean) -> Unit = { _, _, _ -> },
    onToggleWebCategory: (String, Boolean) -> Unit = { _, _ -> },
    onGenerateEmergencyCodes: (Int, (List<com.example.engine.GeneratedEmergencyCode>) -> Unit) -> Unit = { _, _ -> },
    onRedeemEmergencyCode: (String, (Boolean) -> Unit) -> Unit = { _, _ -> }
) {
    val activeRole = ParentalRole.fromCode(settings.parentalRole)

    LaunchedEffect(activeRole) {
        if (activeRole == ParentalRole.CHILD) {
            onSyncChildTelemetryNow()
        }
    }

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
        ) {
            ModuleTopBar(
                title = when (activeRole) {
                    ParentalRole.PARENT -> "Parent Controller"
                    ParentalRole.CHILD -> "Child Protected Device"
                    ParentalRole.NONE -> "Parent & Kids Control"
                },
                subtitle = when (activeRole) {
                    ParentalRole.PARENT -> "Monitor & remotely lock your child's phone"
                    ParentalRole.CHILD -> "PIN-locked safety shield for kids & teens"
                    ParentalRole.NONE -> "Dedicated modes for Parent's phone & Child's phone"
                },
                accentColor = when (activeRole) {
                    ParentalRole.PARENT -> NeonBlueSoft
                    ParentalRole.CHILD -> GuardGreenSoft
                    ParentalRole.NONE -> NeonPurpleSoft
                },
                onBack = onBack
            )

            AnimatedVisibility(visible = uiState.errorMessage != null || uiState.statusMessage != null) {
                val isErr = uiState.errorMessage != null
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isErr) AlertRedBg else ProtectionCardBg,
                    border = BorderStroke(
                        1.dp,
                        if (isErr) AlertRed.copy(alpha = 0.45f) else ProtectionCardBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = uiState.errorMessage ?: uiState.statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isErr) AlertRedSoft else GuardGreenSoft,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onClearMessages) {
                            Text("OK", color = if (isErr) AlertRedSoft else GuardGreenSoft)
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = activeRole,
                label = "parentalRoleContent",
                modifier = Modifier.weight(1f)
            ) { role ->
                when (role) {
                    ParentalRole.NONE -> RoleSelectorContent(
                        isSignedIn = uiState.signedInUid.isNotBlank(),
                        onSelectParentMode = onSelectParentMode,
                        onActivateChildMode = onActivateChildMode
                    )

                    ParentalRole.PARENT -> ParentControllerContent(
                        settings = settings,
                        uiState = uiState,
                        blockedApps = blockedApps,
                        onPairChildByCode = onPairChildByCode,
                        onSelectChild = onSelectChild,
                        onPushParentPolicy = onPushParentPolicy,
                        onUnlinkChild = onUnlinkChild,
                        onSwitchBackFromParent = onSwitchBackFromParent,
                        onToggleReelsPlatform = onToggleReelsPlatform,
                        onToggleAppAlwaysBlock = onToggleAppAlwaysBlock,
                        onToggleWebCategory = onToggleWebCategory,
                        onGenerateEmergencyCodes = onGenerateEmergencyCodes,
                        onRedeemEmergencyCode = onRedeemEmergencyCode
                    )

                    ParentalRole.CHILD -> ChildProtectedContent(
                        settings = settings,
                        uiState = uiState,
                        blockedApps = blockedApps,
                        onVerifyChildPin = onVerifyChildPin,
                        onLockChildSession = onLockChildSession,
                        onRegeneratePairingCode = onRegeneratePairingCode,
                        onUpdateLocalChildPolicy = onUpdateLocalChildPolicy,
                        onExitChildModeWithPin = onExitChildModeWithPin,
                        onToggleReelsPlatform = onToggleReelsPlatform,
                        onToggleAppAlwaysBlock = onToggleAppAlwaysBlock,
                        onToggleWebCategory = onToggleWebCategory,
                        onGenerateEmergencyCodes = onGenerateEmergencyCodes,
                        onRedeemEmergencyCode = onRedeemEmergencyCode
                    )
                }
            }
        }
    }
}

@Composable
private fun RoleSelectorContent(
    isSignedIn: Boolean,
    onSelectParentMode: () -> Unit,
    onActivateChildMode: (
        pin: String,
        protectionLocked: Boolean,
        forcedShield: Boolean,
        forcedReelsBlock: Boolean,
        forcedYouTubeStudy: Boolean,
        dailyLimitMinutes: Int,
        bedtimeEnabled: Boolean,
        bedtimeStartMinute: Int,
        bedtimeEndMinute: Int
    ) -> Unit
) {
    var showChildSetupSheet by remember { mutableStateOf(false) }

    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    var lockProtection by remember { mutableStateOf(true) }
    var forceShield by remember { mutableStateOf(true) }
    var forceReels by remember { mutableStateOf(true) }
    var forceYtStudy by remember { mutableStateOf(false) }
    var dailyLimitMin by remember { mutableIntStateOf(120) }
    var bedtimeEnabled by remember { mutableStateOf(true) }
    var bedtimeStart by remember { mutableIntStateOf(21 * 60 + 30) }
    var bedtimeEnd by remember { mutableIntStateOf(6 * 60) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MathCardBg,
                border = BorderStroke(1.dp, MathCardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "CHOOSE DEVICE ROLE",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonPurpleSoft
                    )
                    Text(
                        text = "Separate Setup for Parents & Children",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary
                    )
                    Text(
                        text = "Install Attar Prohori on both phones: pick Parent Controller on the parent's phone, and Child Protected Mode on the kid's phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                }
            }
        }

        // Card 1: Parent Controller Phone
        item {
            Surface(
                onClick = onSelectParentMode,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("select_parent_mode_card"),
                shape = RoundedCornerShape(22.dp),
                color = AlarmCardBg,
                border = BorderStroke(1.3.dp, AlarmCardBorder),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(NeonBlue.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = "Parent Controller Mode",
                                    tint = NeonBlueSoft
                                )
                            }
                            Column {
                                Text(
                                    text = "I am the Parent (Controller Phone)",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = InkPrimary
                                )
                                Text(
                                    text = "Remotely manage & lock child device",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NeonBlueSoft
                                )
                            }
                        }
                        StatusPill(text = "PARENT", color = NeonBlueSoft)
                    }
                    Text(
                        text = "• View child's daily screen time & blocked alerts\n• Pause / Lock child phone instantly from anywhere\n• Enforce Adult Shield, AdGuard Family DNS, Reels block, bedtime curfew & custom domain blocks",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                    Button(
                        onClick = onSelectParentMode,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonBlue),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("parent_mode_continue_button")
                    ) {
                        Text(
                            text = if (isSignedIn) "Open Parent Controller" else "Use Parent Controller Mode",
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Card 2: Child Protected Phone
        item {
            Surface(
                onClick = { showChildSetupSheet = !showChildSetupSheet },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("select_child_mode_card"),
                shape = RoundedCornerShape(22.dp),
                color = ProtectionCardBg,
                border = BorderStroke(1.3.dp, ProtectionCardBorder),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(GuardGreen.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = "Child Protected Mode",
                                    tint = GuardGreenSoft
                                )
                            }
                            Column {
                                Text(
                                    text = "This is the Child's Phone",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = InkPrimary
                                )
                                Text(
                                    text = "Lock settings with Parent PIN + link remotely",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GuardGreenSoft
                                )
                            }
                        }
                        StatusPill(text = "CHILD", color = GuardGreenSoft)
                    }
                    Text(
                        text = "• Parent sets a secret 4–8 digit PIN so kids cannot disable protection\n• Generates a Pairing Code to connect with the Parent's phone\n• Works both offline (PIN-locked) & online (remote Parent control)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                    Button(
                        onClick = { showChildSetupSheet = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GuardGreen),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("child_mode_setup_button")
                    ) {
                        Text("Set Up Child Protected Phone", color = PureWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showChildSetupSheet) {
        AlertDialog(
            onDismissRequest = { showChildSetupSheet = false },
            containerColor = SurfaceWhite,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = GuardGreenSoft)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Configure Child Protection PIN", color = InkPrimary)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter a secret Parent PIN (4–8 digits). The child will not be able to turn off shields or change limits without this PIN.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    OutlinedTextField(
                        value = pin,
                        onValueChange = {
                            if (it.length <= 8 && it.all { ch -> ch in '0'..'9' }) {
                                pin = it
                                pinError = null
                            }
                        },
                        label = { Text("Create Parent PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("child_setup_pin_input")
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = {
                            if (it.length <= 8 && it.all { ch -> ch in '0'..'9' }) {
                                confirmPin = it
                                pinError = null
                            }
                        },
                        label = { Text("Confirm Parent PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("child_setup_confirm_pin_input")
                    )
                    pinError?.let { err ->
                        Text(err, color = AlertRedSoft, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Uninstall & Shield Lock", style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                        Switch(checked = lockProtection, onCheckedChange = { lockProtection = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Safe Web Shield + AdGuard DNS", style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                        Switch(checked = forceShield, onCheckedChange = { forceShield = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enforce Short-Video Guard", style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                        Switch(checked = forceReels, onCheckedChange = { forceReels = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Night Bedtime (9:30 PM – 6 AM)", style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                        Switch(checked = bedtimeEnabled, onCheckedChange = { bedtimeEnabled = it })
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0 to "No limit", 60 to "1h", 120 to "2h", 180 to "3h").forEach { (mins, label) ->
                            FilterChip(
                                selected = dailyLimitMin == mins,
                                onClick = { dailyLimitMin = mins },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            !ParentalPinHelper.isValidPinFormat(pin) ->
                                pinError = "Enter 4 to 8 digits."
                            pin != confirmPin ->
                                pinError = "PINs do not match."
                            else -> {
                                showChildSetupSheet = false
                                onActivateChildMode(
                                    pin,
                                    lockProtection,
                                    forceShield,
                                    forceReels,
                                    forceYtStudy,
                                    dailyLimitMin,
                                    bedtimeEnabled,
                                    bedtimeStart,
                                    bedtimeEnd
                                )
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GuardGreen),
                    modifier = Modifier.testTag("child_activate_button")
                ) {
                    Text("Activate Child Mode", color = PureWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChildSetupSheet = false }) {
                    Text("Cancel", color = InkSecondary)
                }
            }
        )
    }
}

@Composable
private fun ParentControllerContent(
    settings: GuardSettingsState,
    uiState: ParentalControlUiState,
    blockedApps: List<com.example.data.local.BlockedAppEntity>,
    onPairChildByCode: (String) -> Unit,
    onSelectChild: (String) -> Unit,
    onPushParentPolicy: (
        childUid: String,
        protectionLocked: Boolean,
        blockAdultWebsitesForced: Boolean,
        reelsBlockForced: Boolean,
        youtubeStudyForced: Boolean,
        instantLockActive: Boolean,
        dailyScreenLimitMinutes: Int,
        bedtimeEnabled: Boolean,
        bedtimeStartMinute: Int,
        bedtimeEndMinute: Int,
        blockedDomains: List<String>
    ) -> Unit,
    onUnlinkChild: (String) -> Unit,
    onSwitchBackFromParent: () -> Unit,
    onToggleReelsPlatform: (String, Boolean) -> Unit,
    onToggleAppAlwaysBlock: (String, String, Boolean) -> Unit,
    onToggleWebCategory: (String, Boolean) -> Unit,
    onGenerateEmergencyCodes: (Int, (List<com.example.engine.GeneratedEmergencyCode>) -> Unit) -> Unit,
    onRedeemEmergencyCode: (String, (Boolean) -> Unit) -> Unit
) {
    var pairingInput by remember { mutableStateOf("") }
    val selectedChild: ParentalLinkDoc? = remember(uiState.linkedChildren, uiState.selectedChildUid) {
        uiState.linkedChildren.firstOrNull { it.childUid == uiState.selectedChildUid }
            ?: uiState.linkedChildren.firstOrNull()
    }

    var editProtectionLocked by remember(selectedChild?.childUid, selectedChild?.protectionLocked) {
        mutableStateOf(selectedChild?.protectionLocked ?: true)
    }
    var editForcedAdult by remember(selectedChild?.childUid, selectedChild?.blockAdultWebsitesForced) {
        mutableStateOf(selectedChild?.blockAdultWebsitesForced ?: true)
    }
    var editForcedReels by remember(selectedChild?.childUid, selectedChild?.reelsBlockForced) {
        mutableStateOf(selectedChild?.reelsBlockForced ?: true)
    }
    var editForcedYtStudy by remember(selectedChild?.childUid, selectedChild?.youtubeStudyForced) {
        mutableStateOf(selectedChild?.youtubeStudyForced ?: false)
    }
    var editInstantLock by remember(selectedChild?.childUid, selectedChild?.instantLockActive) {
        mutableStateOf(selectedChild?.instantLockActive ?: false)
    }
    var editDailyLimit by remember(selectedChild?.childUid, selectedChild?.dailyScreenLimitMinutes) {
        mutableIntStateOf(selectedChild?.dailyScreenLimitMinutes ?: 0)
    }
    var editBedtimeEnabled by remember(selectedChild?.childUid, selectedChild?.bedtimeEnabled) {
        mutableStateOf(selectedChild?.bedtimeEnabled ?: false)
    }
    var editBedtimeStart by remember(selectedChild?.childUid, selectedChild?.bedtimeStartMinute) {
        mutableIntStateOf(selectedChild?.bedtimeStartMinute ?: (21 * 60 + 30))
    }
    var editBedtimeEnd by remember(selectedChild?.childUid, selectedChild?.bedtimeEndMinute) {
        mutableIntStateOf(selectedChild?.bedtimeEndMinute ?: (6 * 60))
    }
    var editDomains by remember(selectedChild?.childUid, selectedChild?.blockedDomains) {
        mutableStateOf(selectedChild?.blockedDomains ?: emptyList())
    }
    var newDomainInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Pair a Child Device Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = AlarmCardBg,
                border = BorderStroke(1.dp, AlarmCardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = NeonBlueSoft)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Link Child's Phone via Pairing Code",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = InkPrimary
                        )
                    }
                    Text(
                        text = "On your child's phone, open Attar Prohori → Parent & Kids Control → Child Mode to copy their 8-character Pairing Code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = pairingInput,
                            onValueChange = { pairingInput = it.uppercase().take(12) },
                            label = { Text("Child Pairing Code") },
                            placeholder = { Text("e.g. KID7A9X2") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("parent_pair_code_input")
                        )
                        Button(
                            onClick = { onPairChildByCode(pairingInput) },
                            enabled = !uiState.isBusy && pairingInput.trim().length >= 6,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("parent_pair_submit_button")
                        ) {
                            if (uiState.isBusy) {
                                CircularProgressIndicator(color = PureWhite, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Pair", color = PureWhite, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (uiState.linkedChildren.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceSoft,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Column(
                        modifier = Modifier.padding(15.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(36.dp))
                        Text("No Child Devices Linked Yet", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        Text(
                            text = if (uiState.signedInUid.isBlank()) {
                                "Please sign in with Google in Settings first, then enter your child's Pairing Code above."
                            } else {
                                "Once paired, you will see live screen-time stats and remote lock switches for each child here."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            if (uiState.linkedChildren.size > 1) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.linkedChildren.forEach { child ->
                            FilterChip(
                                selected = child.childUid == selectedChild?.childUid,
                                onClick = { onSelectChild(child.childUid) },
                                label = { Text(child.childName) }
                            )
                        }
                    }
                }
            }

            if (selectedChild != null) {
                item {
                    ChildDeviceControlPanel(
                        settings = settings,
                        blockedApps = blockedApps,
                        controlsEnabled = true,
                        onToggleReelsPlatform = onToggleReelsPlatform,
                        onToggleAppAlwaysBlock = onToggleAppAlwaysBlock,
                        onToggleWebCategory = onToggleWebCategory,
                        onGenerateEmergencyCodes = onGenerateEmergencyCodes,
                        onRedeemEmergencyCode = onRedeemEmergencyCode
                    )
                }

                // Live Telemetry Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = ProtectionCardBg,
                        border = BorderStroke(1.2.dp, ProtectionCardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = selectedChild.childName,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "Pairing Code: ${selectedChild.pairingCode}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                        color = InkSecondary
                                    )
                                }
                                StatusPill(
                                    text = if (editInstantLock) "PAUSED" else "ACTIVE",
                                    color = if (editInstantLock) AlertRedSoft else GuardGreenSoft
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    color = SurfaceWhite,
                                    border = BorderStroke(1.dp, BorderLight)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("Today's Screen Time", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                        Text(
                                            text = "${selectedChild.childTodayScreenMinutes}m",
                                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                            color = NeonBlueSoft
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    color = SurfaceWhite,
                                    border = BorderStroke(1.dp, BorderLight)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("Blocked Attempts", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                        Text(
                                            text = "${selectedChild.childBlockedAttempts}",
                                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                            color = AlertRedSoft
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Remote Controls & Instant Lock Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, BorderLight)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("REMOTE RULES & LOCKS", style = MaterialTheme.typography.labelMedium, color = NeonBlueSoft)

                            // Instant Pause Device
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (editInstantLock) AlertRedBg else BlockCardBg.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, if (editInstantLock) AlertRed else BlockCardBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AlertRedSoft)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text("Pause Child Phone Now", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                            Text("Locks non-essential apps immediately until you unpause", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                        }
                                    }
                                    Switch(
                                        checked = editInstantLock,
                                        onCheckedChange = { editInstantLock = it },
                                        modifier = Modifier.testTag("parent_instant_lock_switch")
                                    )
                                }
                            }

                            ParentToggleRow(
                                title = "Uninstall & Shield Lock",
                                subtitle = "Prevents child from turning off protection or uninstalling",
                                checked = editProtectionLocked,
                                onCheckedChange = { editProtectionLocked = it },
                                tag = "parent_lock_shield_switch"
                            )
                            ParentToggleRow(
                                title = "Safe Web Shield + AdGuard DNS",
                                subtitle = "Enforces AdGuard Family DNS & Safe Web Filter on child device",
                                checked = editForcedAdult,
                                onCheckedChange = { editForcedAdult = it },
                                tag = "parent_force_adult_switch"
                            )
                            ParentToggleRow(
                                title = "Enforce Short-Video Guard",
                                subtitle = "Pauses Instagram Reels, FB Reels, YT Shorts & TikTok",
                                checked = editForcedReels,
                                onCheckedChange = { editForcedReels = it },
                                tag = "parent_force_reels_switch"
                            )
                            ParentToggleRow(
                                title = "Force YouTube Study Mode",
                                subtitle = "Restricts YouTube on child's phone to study channels",
                                checked = editForcedYtStudy,
                                onCheckedChange = { editForcedYtStudy = it },
                                tag = "parent_force_yt_study_switch"
                            )

                            // Daily Screen Time Limit
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = NeonBlueSoft, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (editDailyLimit == 0) "Daily Screen Limit: Unlimited" else "Daily Screen Limit: ${editDailyLimit}m",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkPrimary
                                    )
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(0 to "Unlimited", 30 to "30m", 60 to "1h", 90 to "1.5h", 120 to "2h", 180 to "3h").forEach { (mins, label) ->
                                        FilterChip(
                                            selected = editDailyLimit == mins,
                                            onClick = { editDailyLimit = mins },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }

                            // Bedtime Curfew
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ParentToggleRow(
                                    title = "Bedtime Curfew (${ParentalPolicyEvaluator.formatMinutesOfDay(editBedtimeStart)} – ${ParentalPolicyEvaluator.formatMinutesOfDay(editBedtimeEnd)})",
                                    subtitle = "Blocks non-communication apps during sleep hours",
                                    checked = editBedtimeEnabled,
                                    onCheckedChange = { editBedtimeEnabled = it },
                                    tag = "parent_bedtime_switch"
                                )
                                if (editBedtimeEnabled) {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(
                                            Triple(21 * 60 + 30, 6 * 60, "9:30 PM – 6:00 AM"),
                                            Triple(22 * 60, 6 * 60 + 30, "10:00 PM – 6:30 AM"),
                                            Triple(23 * 60, 7 * 60, "11:00 PM – 7:00 AM")
                                        ).forEach { (s, e, label) ->
                                            FilterChip(
                                                selected = editBedtimeStart == s && editBedtimeEnd == e,
                                                onClick = {
                                                    editBedtimeStart = s
                                                    editBedtimeEnd = e
                                                },
                                                label = { Text(label) }
                                            )
                                        }
                                    }
                                }
                            }

                            // Custom Child Blocked Websites
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Child Custom Blocked Domains", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = newDomainInput,
                                        onValueChange = { newDomainInput = it },
                                        label = { Text("Domain (e.g. tiktok.com)") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("parent_domain_input")
                                    )
                                    IconButton(
                                        onClick = {
                                            val cleaned = AdultFilterEngine.normalizeDomainInput(newDomainInput)
                                            if (cleaned.length >= 3 && cleaned !in editDomains) {
                                                editDomains = editDomains + cleaned
                                                newDomainInput = ""
                                            }
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("parent_domain_add_button")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Add blocked domain", tint = NeonBlueSoft)
                                    }
                                }
                                editDomains.forEach { dom ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = SurfaceSoft,
                                        border = BorderStroke(1.dp, BorderLight)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(dom, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                                            IconButton(
                                                onClick = { editDomains = editDomains - dom },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Remove domain",
                                                    tint = AlertRedSoft,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    onPushParentPolicy(
                                        selectedChild.childUid,
                                        editProtectionLocked,
                                        editForcedAdult,
                                        editForcedReels,
                                        editForcedYtStudy,
                                        editInstantLock,
                                        editDailyLimit,
                                        editBedtimeEnabled,
                                        editBedtimeStart,
                                        editBedtimeEnd,
                                        editDomains
                                    )
                                },
                                enabled = !uiState.isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = GuardGreen),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("parent_save_rules_button")
                            ) {
                                Text("Save & Push Rules to Child Phone", color = PureWhite, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { onUnlinkChild(selectedChild.childUid) },
                                enabled = !uiState.isBusy,
                                border = BorderStroke(1.dp, AlertRedSoft),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("parent_unlink_child_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = AlertRedSoft)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Unlink ${selectedChild.childName}", color = AlertRedSoft)
                            }
                        }
                    }
                }
            }
        }

        if (uiState.linkedChildren.isEmpty()) {
            item {
                OutlinedButton(
                    onClick = onSwitchBackFromParent,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("parent_switch_role_button")
                ) {
                    Text("Switch Device Role", color = InkSecondary)
                }
            }
        }
    }
}

@Composable
private fun ChildProtectedContent(
    settings: GuardSettingsState,
    uiState: ParentalControlUiState,
    blockedApps: List<com.example.data.local.BlockedAppEntity>,
    onVerifyChildPin: (String) -> Boolean,
    onLockChildSession: () -> Unit,
    onRegeneratePairingCode: () -> Unit,
    onUpdateLocalChildPolicy: (
        protectionLocked: Boolean,
        forcedShield: Boolean,
        forcedReelsBlock: Boolean,
        forcedYouTubeStudy: Boolean,
        dailyLimitMinutes: Int,
        bedtimeEnabled: Boolean,
        bedtimeStartMinute: Int,
        bedtimeEndMinute: Int,
        blockedDomains: Set<String>
    ) -> Unit,
    onExitChildModeWithPin: (String) -> Unit,
    onToggleReelsPlatform: (String, Boolean) -> Unit,
    onToggleAppAlwaysBlock: (String, String, Boolean) -> Unit,
    onToggleWebCategory: (String, Boolean) -> Unit,
    onGenerateEmergencyCodes: (Int, (List<com.example.engine.GeneratedEmergencyCode>) -> Unit) -> Unit,
    onRedeemEmergencyCode: (String, (Boolean) -> Unit) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showExitPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinDialogErr by remember { mutableStateOf<String?>(null) }

    val canEditLocally = !settings.isChildProtectionLocked || uiState.childSessionUnlocked
    val isRemoteControlled = settings.linkedParentUid.isNotBlank()

    var localLock by remember(settings.childProtectionLocked) { mutableStateOf(settings.childProtectionLocked) }
    var localShield by remember(settings.childForcedShield) { mutableStateOf(settings.childForcedShield) }
    var localReels by remember(settings.childForcedReelsBlock) { mutableStateOf(settings.childForcedReelsBlock) }
    var localYtStudy by remember(settings.childForcedYouTubeStudy) { mutableStateOf(settings.childForcedYouTubeStudy) }
    var localLimit by remember(settings.childDailyLimitMinutes) { mutableIntStateOf(settings.childDailyLimitMinutes) }
    var localBedtime by remember(settings.childBedtimeEnabled) { mutableStateOf(settings.childBedtimeEnabled) }
    var localDomains by remember(settings.childBlockedDomains) { mutableStateOf(settings.childBlockedDomains) }
    var domainInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Protection Status
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = ProtectionCardBg,
                border = BorderStroke(1.3.dp, ProtectionCardBorder),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = GuardGreenSoft, modifier = Modifier.size(30.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Child Protection Active",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = InkPrimary
                                )
                                Text(
                                    text = if (isRemoteControlled) {
                                        "Supervised remotely by ${settings.linkedParentName.ifBlank { "Parent" }}"
                                    } else {
                                        "Protected locally by Parent PIN"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GuardGreenSoft
                                )
                            }
                        }
                        StatusPill(
                            text = if (canEditLocally) "UNLOCKED" else "PIN LOCKED",
                            color = if (canEditLocally) AmberGoldSoft else GuardGreenSoft
                        )
                    }

                    if (!canEditLocally) {
                        Button(
                            onClick = {
                                pinInput = ""
                                pinDialogErr = null
                                showPinDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonBlue),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("child_unlock_pin_button")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = PureWhite)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Parent Unlock with PIN", color = PureWhite, fontWeight = FontWeight.Bold)
                        }
                    } else if (settings.isChildProtectionLocked) {
                        OutlinedButton(
                            onClick = onLockChildSession,
                            border = BorderStroke(1.dp, GuardGreenSoft),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("child_relock_button")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = GuardGreenSoft)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Re-Lock Child Mode", color = GuardGreenSoft, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            ChildDeviceControlPanel(
                settings = settings,
                blockedApps = blockedApps,
                controlsEnabled = canEditLocally,
                onToggleReelsPlatform = onToggleReelsPlatform,
                onToggleAppAlwaysBlock = onToggleAppAlwaysBlock,
                onToggleWebCategory = onToggleWebCategory,
                onGenerateEmergencyCodes = onGenerateEmergencyCodes,
                onRedeemEmergencyCode = onRedeemEmergencyCode
            )
        }

        // Child Pairing Code Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = AlarmCardBg,
                border = BorderStroke(1.dp, AlarmCardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("PARENT LINK PAIRING CODE", style = MaterialTheme.typography.labelMedium, color = NeonBlueSoft)
                    Text(
                        text = if (isRemoteControlled) {
                            "Linked with ${settings.linkedParentName.ifBlank { "Parent Controller" }}. Parent controls remote rules & instant locks."
                        } else {
                            "Enter this code on the Parent's phone under Parent & Kids Control → Parent Controller to supervise remotely."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = settings.childPairingCode.ifBlank { "GENERATING..." },
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = InkPrimary,
                                modifier = Modifier.testTag("child_pairing_code_text")
                            )
                            Row {
                                IconButton(
                                    onClick = {
                                        if (settings.childPairingCode.isNotBlank()) {
                                            clipboard.setText(AnnotatedString(settings.childPairingCode))
                                            copied = true
                                        }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Pairing Code", tint = NeonBlueSoft)
                                }
                                if (canEditLocally && !isRemoteControlled) {
                                    IconButton(
                                        onClick = onRegeneratePairingCode,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate Pairing Code", tint = GuardGreenSoft)
                                    }
                                }
                            }
                        }
                    }
                    if (copied) {
                        Text("Pairing code copied!", style = MaterialTheme.typography.labelSmall, color = GuardGreenSoft)
                    }
                }
            }
        }

        // Enforced Policies Summary / Editor (Editable ONLY if PIN-unlocked and not overridden remotely)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isRemoteControlled) "ACTIVE PARENT POLICIES (REMOTE)" else "CHILD PROTECTION RULES",
                        style = MaterialTheme.typography.labelMedium,
                        color = GuardGreenSoft
                    )

                    PolicyStatusChipRow("Instant Pause Lock", settings.childInstantLocked)
                    PolicyStatusChipRow("Uninstall & Shield Lock", settings.childProtectionLocked)
                    PolicyStatusChipRow("Safe Web + AdGuard DNS", settings.childForcedShield)
                    PolicyStatusChipRow("Short-Video Guard", settings.childForcedReelsBlock)
                    PolicyStatusChipRow("YouTube Study Mode", settings.childForcedYouTubeStudy)
                    PolicyStatusChipRow(
                        label = if (settings.childDailyLimitMinutes > 0) "Daily Limit: ${settings.childDailyLimitMinutes}m" else "Daily Limit: Unlimited",
                        active = settings.childDailyLimitMinutes > 0
                    )
                    PolicyStatusChipRow(
                        label = if (settings.childBedtimeEnabled) {
                            "Bedtime: ${ParentalPolicyEvaluator.formatMinutesOfDay(settings.childBedtimeStartMinute)} – ${ParentalPolicyEvaluator.formatMinutesOfDay(settings.childBedtimeEndMinute)}"
                        } else {
                            "Bedtime Curfew: Off"
                        },
                        active = settings.childBedtimeEnabled
                    )

                    if (canEditLocally && !isRemoteControlled) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("PARENT PIN OVERRIDES (LOCAL)", style = MaterialTheme.typography.labelMedium, color = NeonBlueSoft)

                        ParentToggleRow("Lock Shield Settings", "Require PIN to turn off shields", localLock, { localLock = it }, "child_local_lock_switch")
                        ParentToggleRow("Safe Web + AdGuard DNS", "Filter explicit websites device-wide", localShield, { localShield = it }, "child_local_shield_switch")
                        ParentToggleRow("Enforce Short-Video Guard", "Pause Reels, Shorts & TikTok", localReels, { localReels = it }, "child_local_reels_switch")
                        ParentToggleRow("Force YouTube Study Mode", "Academic channels only", localYtStudy, { localYtStudy = it }, "child_local_yt_switch")
                        ParentToggleRow("Bedtime Curfew (9:30 PM – 6:00 AM)", "Lock apps at night", localBedtime, { localBedtime = it }, "child_local_bedtime_switch")

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0 to "No limit", 60 to "1h", 120 to "2h", 180 to "3h").forEach { (m, l) ->
                                FilterChip(selected = localLimit == m, onClick = { localLimit = m }, label = { Text(l) })
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = domainInput,
                                onValueChange = { domainInput = it },
                                label = { Text("Add blocked domain") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    val cleaned = AdultFilterEngine.normalizeDomainInput(domainInput)
                                    if (cleaned.length >= 3) {
                                        localDomains = localDomains + cleaned
                                        domainInput = ""
                                    }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add domain", tint = GuardGreenSoft)
                            }
                        }

                        Button(
                            onClick = {
                                onUpdateLocalChildPolicy(
                                    localLock,
                                    localShield,
                                    localReels,
                                    localYtStudy,
                                    localLimit,
                                    localBedtime,
                                    settings.childBedtimeStartMinute,
                                    settings.childBedtimeEndMinute,
                                    localDomains
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GuardGreen),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("child_save_local_policy_button")
                        ) {
                            Text("Save Child Rules", color = PureWhite, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (!isRemoteControlled && canEditLocally) {
                        OutlinedButton(
                            onClick = {
                                pinInput = ""
                                pinDialogErr = null
                                showExitPinDialog = true
                            },
                            border = BorderStroke(1.dp, AlertRedSoft),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("child_exit_mode_button")
                        ) {
                            Text("Disable Child Mode (Requires Parent PIN)", color = AlertRedSoft)
                        }
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = SurfaceWhite,
            title = { Text("Enter Parent PIN", color = InkPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            if (it.length <= 8 && it.all { c -> c in '0'..'9' }) {
                                pinInput = it
                                pinDialogErr = null
                            }
                        },
                        label = { Text("Parent PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("child_verify_pin_input")
                    )
                    pinDialogErr?.let { err ->
                        Text(err, color = AlertRedSoft, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onVerifyChildPin(pinInput)) {
                            showPinDialog = false
                        } else {
                            pinDialogErr = "Incorrect Parent PIN."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GuardGreen),
                    modifier = Modifier.testTag("child_verify_pin_submit")
                ) {
                    Text("Unlock", color = PureWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Cancel", color = InkSecondary) }
            }
        )
    }

    if (showExitPinDialog) {
        AlertDialog(
            onDismissRequest = { showExitPinDialog = false },
            containerColor = SurfaceWhite,
            title = { Text("Confirm Parent PIN to Exit Child Mode", color = InkPrimary) },
            text = {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        if (it.length <= 8 && it.all { c -> c in '0'..'9' }) {
                            pinInput = it
                        }
                    },
                    label = { Text("Parent PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitPinDialog = false
                        onExitChildModeWithPin(pinInput)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertRed)
                ) {
                    Text("Disable Child Mode", color = PureWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitPinDialog = false }) { Text("Cancel", color = InkSecondary) }
            }
        )
    }
}

@Composable
private fun ParentToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PureWhite,
                checkedTrackColor = GuardGreen
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun PolicyStatusChipRow(label: String, active: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
        StatusPill(
            text = if (active) "ENFORCED" else "OFF",
            color = if (active) GuardGreenSoft else InkSecondary
        )
    }
}
