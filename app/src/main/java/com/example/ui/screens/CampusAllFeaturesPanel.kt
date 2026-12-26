package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.campus.CampusControlRegistry
import com.example.campus.CampusExtendedPolicies
import com.example.campus.CampusModuleEntry
import com.example.campus.InstitutionDoc

/**
 * Full Attar Prohori Feature Control & Command Hub inside Campus Control.
 * - Admin can toggle remote enforcement policies for every Attar Prohori feature.
 * - Phone-only modules (Smart Alarm, SOLDIER Prayer Guard, Prayer Silence) are shown
 *   only on compact/handheld layouts and automatically hidden on wide tablet/desktop widths.
 * - Adaptive layout renders single-column cards on phones and a balanced 2-column grid
 *   on wide screens.
 */
@Composable
internal fun CampusAllFeaturesPanel(
    inst: InstitutionDoc?,
    isAdmin: Boolean,
    isWideScreen: Boolean,
    localExtendedPolicies: CampusExtendedPolicies,
    onUpdatePolicy: (Map<String, Any>, String) -> Unit,
    onOpenRoute: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = inst?.let { CampusExtendedPolicies.fromMap(it.extendedPolicies) } ?: localExtendedPolicies

    fun updateExt(label: String, transform: (CampusExtendedPolicies) -> CampusExtendedPolicies) {
        val next = transform(ext)
        onUpdatePolicy(mapOf("extendedPolicies" to next.toFirestoreMap()), "$label updated.")
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Header Card explaining adaptive & full-feature control
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("campus_all_features_header"),
            shape = RoundedCornerShape(22.dp),
            color = cs.primaryContainer,
            border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "All Attar Prohori Controls",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onPrimaryContainer
                    )
                }
                Text(
                    text = if (isAdmin) {
                        "Control every protection, focus, study, and discipline feature directly from Campus Control."
                    } else {
                        "View active campus-enforced policies and open any Attar Prohori module directly."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onPrimaryContainer.copy(alpha = 0.88f)
                )
            }
        }

        if (isWideScreen) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campus_wide_phone_only_notice"),
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerHigh,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Tablet / Desktop layout active — Phone-only modules (Smart Alarm, SOLDIER Prayer Guard, Prayer Silence) are reserved for handheld phones.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }

        // Section 1: Remote Policy Controls (Editable for Principal/Admin; read-only status for Staff/Student)
        if (inst != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("campus_extended_policies_card"),
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerHigh,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = cs.primary, modifier = Modifier.size(20.dp))
                        Text(
                            text = if (isAdmin) "Campus Feature Policy Controls" else "Active Feature Policies",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Core & Web Protection
                    PolicyGroupLabel("Protection & Web Safety")
                    ExtendedSwitchRow("Force Adult / Unsafe Web Shield", inst.adultBlockForced, isAdmin, "campus_pol_adult") {
                        onUpdatePolicy(mapOf("adultBlockForced" to it), "Adult Shield updated.")
                    }
                    ExtendedSwitchRow("Lock Anti-Tamper Protection", inst.protectionLocked, isAdmin, "campus_pol_lock") {
                        onUpdatePolicy(mapOf("protectionLocked" to it), "Anti-Tamper lock updated.")
                    }
                    ExtendedSwitchRow("Force DNS Guard (Family Safe)", ext.dnsGuardForced, isAdmin, "campus_pol_dns") {
                        updateExt("DNS Guard") { p -> p.copy(dnsGuardForced = it) }
                    }
                    if (ext.dnsGuardForced || isAdmin) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CampusExtendedPolicies.VALID_DNS_PRESETS.forEach { (code, label) ->
                                FilterChip(
                                    selected = ext.dnsPreset == code,
                                    enabled = isAdmin,
                                    onClick = { updateExt("DNS preset") { p -> p.copy(dnsPreset = code) } },
                                    label = { Text(label, maxLines = 1) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }
                    ExtendedSwitchRow("Force Offline Shield (Local VPN DNS)", ext.offlineShieldForced, isAdmin, "campus_pol_offline") {
                        updateExt("Offline Shield") { p -> p.copy(offlineShieldForced = it) }
                    }

                    // Focus & Discipline
                    PolicyGroupLabel("Focus, Study & Discipline")
                    ExtendedSwitchRow("Force Block Reels / Shorts / TikTok", inst.reelsBlockForced, isAdmin, "campus_pol_reels") {
                        onUpdatePolicy(mapOf("reelsBlockForced" to it), "Short-video policy updated.")
                    }
                    ExtendedSwitchRow("Force YouTube Study Mode", inst.youtubeStudyForced, isAdmin, "campus_pol_yt") {
                        onUpdatePolicy(mapOf("youtubeStudyForced" to it), "YouTube Study Mode updated.")
                    }
                    ExtendedSwitchRow("Force Focus Mode Sessions", ext.focusModeForced, isAdmin, "campus_pol_focus") {
                        updateExt("Focus Mode") { p -> p.copy(focusModeForced = it) }
                    }
                    ExtendedSwitchRow("Force Night Curfew Lock", ext.nightCurfewForced, isAdmin, "campus_pol_curfew") {
                        updateExt("Night Curfew") { p -> p.copy(nightCurfewForced = it) }
                    }
                    ExtendedSwitchRow("Force Impulse Control (SIC)", ext.mindfulLoopForced, isAdmin, "campus_pol_sic") {
                        updateExt("Impulse Control") { p -> p.copy(mindfulLoopForced = it) }
                    }
                    ExtendedSwitchRow("Force Focus Digest Batching", ext.focusDigestForced, isAdmin, "campus_pol_digest") {
                        updateExt("Focus Digest") { p -> p.copy(focusDigestForced = it) }
                    }
                    ExtendedSwitchRow("Strict Anti-Uninstall Lock", ext.strictAntiUninstallForced, isAdmin, "campus_pol_uninstall") {
                        updateExt("Anti-Uninstall Lock") { p -> p.copy(strictAntiUninstallForced = it) }
                    }
                    ExtendedSwitchRow("Block Split-Screen & Floating Window", ext.strictSplitFloatingForced, isAdmin, "campus_pol_split") {
                        updateExt("Split/Floating Window Block") { p -> p.copy(strictSplitFloatingForced = it) }
                    }

                    Text(
                        text = "Daily Study Target (${if (ext.studyTargetMinutes == 0) "Off" else "${ext.studyTargetMinutes}m"})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0 to "Off", 30 to "30m", 60 to "1h", 120 to "2h", 180 to "3h", 240 to "4h").forEach { (mins, label) ->
                            FilterChip(
                                selected = ext.studyTargetMinutes == mins,
                                enabled = isAdmin,
                                onClick = { updateExt("Study Target") { p -> p.copy(studyTargetMinutes = mins) } },
                                label = { Text(label) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    // Community & Wellness
                    PolicyGroupLabel("Community & Insights")
                    ExtendedSwitchRow("Enable Reading Room Access", ext.readingRoomEnabled, isAdmin, "campus_pol_reading") {
                        updateExt("Reading Room") { p -> p.copy(readingRoomEnabled = it) }
                    }
                    ExtendedSwitchRow("Enable Hope & Motivation Center", ext.hopeCenterEnabled, isAdmin, "campus_pol_hope") {
                        updateExt("Hope Center") { p -> p.copy(hopeCenterEnabled = it) }
                    }
                    ExtendedSwitchRow("Enable APIC Analytics Insights", ext.apicInsightsEnabled, isAdmin, "campus_pol_apic") {
                        updateExt("APIC Insights") { p -> p.copy(apicInsightsEnabled = it) }
                    }
                    ExtendedSwitchRow("Private Campus Focus Leaderboard", ext.privateLeaderboardEnabled, isAdmin, "campus_pol_private_lb") {
                        updateExt("Private Leaderboard") { p -> p.copy(privateLeaderboardEnabled = it) }
                    }

                    // Phone-Only Hardware Modules (omitted on wide desktop/tablet screens)
                    if (!isWideScreen) {
                        PolicyGroupLabel("Phone-Only Modules")
                        ExtendedSwitchRow("Enforce Smart Math / QR Alarm", ext.smartAlarmForced, isAdmin, "campus_pol_alarm") {
                            updateExt("Smart Alarm Policy") { p -> p.copy(smartAlarmForced = it) }
                        }
                        ExtendedSwitchRow("Enforce SOLDIER Prayer Guard (Islam)", ext.soldierPrayerForced, isAdmin, "campus_pol_soldier") {
                            updateExt("SOLDIER Prayer Policy") { p -> p.copy(soldierPrayerForced = it) }
                        }
                    }
                }
            }
        }

        // Section 2: Direct Quick-Launch Grid for ALL Attar Prohori Modules
        val availableModules = CampusControlRegistry.modulesForFormFactor(isWideDesktopOrTablet = isWideScreen)
        val grouped = availableModules.groupBy { it.category }
        grouped.forEach { (category, items) ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = category.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.primary
                )
                if (isWideScreen) {
                    items.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { entry ->
                                CampusModuleLauncherCard(
                                    entry = entry,
                                    onClick = { onOpenRoute(entry.route) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                } else {
                    items.forEach { entry ->
                        CampusModuleLauncherCard(
                            entry = entry,
                            onClick = { onOpenRoute(entry.route) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PolicyGroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 6.dp)
    )
}

@Composable
private fun ExtendedSwitchRow(
    label: String,
    checked: Boolean,
    isEditable: Boolean,
    testTag: String,
    onChange: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurface,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        if (isEditable) {
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                modifier = Modifier.testTag(testTag)
            )
        } else {
            Icon(
                imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                contentDescription = if (checked) "Enabled" else "Off",
                tint = if (checked) cs.primary else cs.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun CampusModuleLauncherCard(
    entry: CampusModuleEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("campus_launch_${entry.route}"),
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (entry.isPhoneOnly) cs.primary.copy(alpha = 0.45f) else cs.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Open ${entry.title}",
                tint = cs.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
