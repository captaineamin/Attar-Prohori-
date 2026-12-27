package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.GlobalAppConfigDoc
import com.example.security.SafeUrlValidator
import com.example.ui.AdminDashboardUiState
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberGold
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonPurple

data class AdminModuleSpec(
    val id: Int,
    val code: String,
    val title: String,
    val subtitle: String,
    val status: String, // "LIVE", "REMOTE", "LOCAL", "CLOUD OPT."
    val icon: ImageVector,
    val routeTab: Int
)

// Tab indices inside AdminDashboardScreen
internal const val ADMIN_TAB_OVERVIEW = 0
internal const val ADMIN_TAB_MODULES = 1
internal const val ADMIN_TAB_USERS = 2
internal const val ADMIN_TAB_RULES = 3
internal const val ADMIN_TAB_SALES = 4
internal const val ADMIN_TAB_MOTIVATIONS = 5
internal const val ADMIN_TAB_MEDIA = 6
internal const val ADMIN_TAB_ANALYTICS = 7
internal const val ADMIN_TAB_SUPPORT = 8
internal const val ADMIN_TAB_SECURITY = 9
internal const val ADMIN_TAB_SYSTEM = 10
internal const val ADMIN_TAB_CLOUD = 11
internal const val ADMIN_TAB_QUALITY = 12
internal const val ADMIN_TAB_PARENTAL_NAV = 101
internal const val ADMIN_TAB_CAMPUS_NAV = 102
internal const val ADMIN_TAB_AP_HIF_NAV = 103

internal val HIKMATIX_21_MODULES: List<AdminModuleSpec> = listOf(
    AdminModuleSpec(1, "01", "Main Dashboard & Overview", "DAU, MAU, revenue, alerts, countries & activity", "LIVE", Icons.Rounded.BarChart, ADMIN_TAB_OVERVIEW),
    AdminModuleSpec(2, "02", "Global User Management", "Filters, profile export, history, Pro & suspension", "LIVE", Icons.Rounded.Groups, ADMIN_TAB_USERS),
    AdminModuleSpec(3, "03", "APIC Intelligence Center", "Remote APIC toggle, DNS preset & AP-HIF link", "REMOTE", Icons.Rounded.Shield, ADMIN_TAB_SYSTEM),
    AdminModuleSpec(4, "04", "SIC Smart Intervention", "Global check-in, Hope & SIC intervention flags", "REMOTE", Icons.Rounded.Tune, ADMIN_TAB_SYSTEM),
    AdminModuleSpec(5, "05", "Hope & Motivation CMS", "Date/time schedule, campaigns & targeting", "LIVE", Icons.Rounded.NotificationsActive, ADMIN_TAB_MOTIVATIONS),
    AdminModuleSpec(6, "06", "Media Library & Assets", "Type filters, HTTPS check, inline KB & links", "LIVE", Icons.Rounded.CloudDone, ADMIN_TAB_MEDIA),
    AdminModuleSpec(7, "07", "Smart Download Manager", "Default offline cache switch & cache cleanup", "LOCAL", Icons.Rounded.Save, ADMIN_TAB_MEDIA),
    AdminModuleSpec(8, "08", "Global Notice & Alerts", "Live announcement banner editor & publisher", "LIVE", Icons.Rounded.NotificationsActive, ADMIN_TAB_RULES),
    AdminModuleSpec(9, "09", "Global Protection Rules", "Presets, search, domains & keywords sync", "LIVE", Icons.Rounded.Lock, ADMIN_TAB_RULES),
    AdminModuleSpec(10, "10", "Parental Control Hub", "Open family pairing & screen-limit manager", "LIVE", Icons.Rounded.VerifiedUser, ADMIN_TAB_PARENTAL_NAV),
    AdminModuleSpec(11, "11", "Campus & School Control", "Multi-tenant schools, teachers & exam lock", "LIVE", Icons.Rounded.School, ADMIN_TAB_CAMPUS_NAV),
    AdminModuleSpec(12, "12", "Plans, Sales & Licenses", "Revenue KPIs, bKash/Nagad queue & keys", "LIVE", Icons.Rounded.Key, ADMIN_TAB_SALES),
    AdminModuleSpec(13, "13", "Global Country & Lang", "User split by country, language & religion", "LIVE", Icons.Rounded.Language, ADMIN_TAB_ANALYTICS),
    AdminModuleSpec(14, "14", "Account & Data Requests", "Pre-filtered export & deletion request queue", "LIVE", Icons.Rounded.Edit, ADMIN_TAB_SUPPORT),
    AdminModuleSpec(15, "15", "AI & Python Backend", "FastAPI / Celery / external server status", "CLOUD OPT.", Icons.Rounded.CloudOff, ADMIN_TAB_CLOUD),
    AdminModuleSpec(16, "16", "Firebase & Database", "Per-collection stream health & doc counts", "LIVE", Icons.Rounded.CloudDone, ADMIN_TAB_CLOUD),
    AdminModuleSpec(17, "17", "Security & Audit Logs", "Policy audit card, search & immutable logs", "LIVE", Icons.Rounded.Security, ADMIN_TAB_SECURITY),
    AdminModuleSpec(18, "18", "System Configuration", "Min version, rollout %, DNS & legal HTTPS", "REMOTE", Icons.Rounded.Tune, ADMIN_TAB_SYSTEM),
    AdminModuleSpec(19, "19", "Customer Support Center", "Search, quick reply templates & ticket inbox", "LIVE", Icons.Rounded.History, ADMIN_TAB_SUPPORT),
    AdminModuleSpec(20, "20", "Analytics & Intelligence", "Campaign stats, protection adoption & plans", "LIVE", Icons.Rounded.BarChart, ADMIN_TAB_ANALYTICS),
    AdminModuleSpec(21, "21", "Owner Super Control", "Maintenance mode & emergency shutdown switch", "REMOTE", Icons.Rounded.AdminPanelSettings, ADMIN_TAB_SYSTEM)
)

@Composable
internal fun statusBadgeColor(status: String): Color = when (status) {
    "LIVE" -> GuardGreen
    "REMOTE" -> NeonBlue
    "LOCAL" -> AmberGold
    "CLOUD OPT." -> NeonPurple
    else -> MaterialTheme.colorScheme.outline
}

@Composable
internal fun AdminExecutiveOverviewSection(
    state: AdminDashboardUiState.Ready,
    isBusy: Boolean,
    onPublishNotice: (GlobalAppConfigDoc, String, String, Boolean) -> Unit,
    onNavigateTab: (Int) -> Unit,
    onOpenApHifHub: () -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val a = state.analytics
    val cfg = state.globalConfig
    var quickTitle by remember(cfg.noticeTitle) { mutableStateOf(cfg.noticeTitle) }
    var quickMsg by remember(cfg.noticeMessage) { mutableStateOf(cfg.noticeMessage) }
    var quickActive by remember(cfg.noticeActive) { mutableStateOf(cfg.noticeActive) }

    val activeAlerts = remember(a, cfg, state.streamWarnings) {
        buildList {
            if (cfg.emergencyShutdown) add("Emergency shutdown flag is active.")
            if (cfg.maintenanceMode) add("Maintenance banner is live across apps.")
            if (a.pendingPayments > 0) add("${a.pendingPayments} pending bKash/Nagad payment(s) awaiting review.")
            if (a.openTickets > 0) add("${a.openTickets} open support ticket(s) in queue.")
            if (a.exportRequestsCount + a.deleteRequestsCount > 0) {
                add("${a.exportRequestsCount} export & ${a.deleteRequestsCount} deletion request(s).")
            }
            if (a.unsafeMediaCount > 0) add("${a.unsafeMediaCount} non-HTTPS/unsafe media link(s) flagged.")
            if (a.suspendedUsers > 0) add("${a.suspendedUsers} account(s) currently suspended.")
            if (state.streamWarnings.isNotEmpty()) add("${state.streamWarnings.size} Firestore stream warning(s).")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (cfg.emergencyShutdown || cfg.maintenanceMode) {
            item {
                val color = if (cfg.emergencyShutdown) AlertRed else AmberGold
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = color.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, color.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = color)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (cfg.emergencyShutdown) "EMERGENCY SHUTDOWN FLAG ACTIVE" else "MAINTENANCE MODE ACTIVE",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = color
                            )
                            Text(
                                text = cfg.maintenanceMessage.ifBlank { "Tap Owner Control to inspect or restore normal operation." },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface
                            )
                        }
                        TextButton(onClick = { onNavigateTab(ADMIN_TAB_SYSTEM) }) { Text("Manage") }
                    }
                }
            }
        }

        // KPI Bento Row 1
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                M3KpiCard("Total Users", "${a.totalUsers}", "+${a.newUsers7d} in 7d • ${a.onboardedUsers} onboarded", GuardGreen, Icons.Rounded.Groups, Modifier.weight(1f))
                M3KpiCard("DAU / MAU", "${a.dauUsers}/${a.mauUsers}", "Active 24h / 30d", NeonBlue, Icons.Rounded.BarChart, Modifier.weight(1f))
            }
        }
        // KPI Bento Row 2
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                M3KpiCard("Revenue (BDT)", "BDT ${a.approvedRevenueBdt}", "${a.activePremiumUsers} Pro • ${a.pendingPayments} pend", AmberGold, Icons.Rounded.VerifiedUser, Modifier.weight(1f))
                M3KpiCard("Media & Views", "${a.totalContentViews}", "A:${a.audioAssetsCount} V:${a.videoAssetsCount} I:${a.imageAssetsCount}", NeonPurple, Icons.Rounded.NotificationsActive, Modifier.weight(1f))
            }
        }

        // Live System Alerts
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, if (activeAlerts.isNotEmpty()) AmberGold.copy(alpha = 0.5f) else GuardGreen.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("SYSTEM ALERTS & HEALTH", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (activeAlerts.isNotEmpty()) AmberGold else GuardGreen)
                        StatusPill(text = if (activeAlerts.isEmpty()) "ALL CLEAR" else "${activeAlerts.size} ACTIVE", color = if (activeAlerts.isEmpty()) GuardGreen else AmberGold)
                    }
                    if (activeAlerts.isEmpty()) {
                        Text("All synced Firestore streams, media checks, and moderation queues look healthy.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    } else {
                        activeAlerts.forEach { alert ->
                            Text("• $alert", style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                        }
                    }
                }
            }
        }

        // 21-Module Directory CTA
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onNavigateTab(ADMIN_TAB_MODULES) }
                    .testTag("admin_open_21_modules"),
                shape = RoundedCornerShape(18.dp),
                color = cs.primaryContainer,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = cs.primary, modifier = Modifier.size(28.dp))
                        Column {
                            Text(
                                text = "HIKMATIX 21-Module Console",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimaryContainer
                            )
                            Text(
                                text = "Browse all 21 modules (Live, Remote Flags & Cloud Status)",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Open 21 modules", tint = cs.primary)
                }
            }
        }

        // Quick Module Shortcuts including AP-HIF Hub
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenApHifHub, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("AP-HIF Hub", maxLines = 1)
                }
                OutlinedButton(onClick = { onNavigateTab(ADMIN_TAB_SUPPORT) }, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("Support (${a.openTickets})", maxLines = 1)
                }
                OutlinedButton(onClick = { onNavigateTab(ADMIN_TAB_SYSTEM) }, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("Owner Ctrl", maxLines = 1)
                }
            }
        }

        // Protection Adoption Mini-Card
        if (a.totalUsers > 0) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("PROTECTION ADOPTION & ENGAGEMENT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = GuardGreen)
                        AdminDistributionBar("Shield Enabled", a.shieldEnabledUsers, a.totalUsers, GuardGreen)
                        AdminDistributionBar("Adult Blur ON", a.adultBlurUsers, a.totalUsers, NeonBlue)
                        AdminDistributionBar("Reels Block ON", a.reelsBlockUsers, a.totalUsers, NeonPurple)
                        Text(
                            text = "Avg streak: ${String.format(java.util.Locale.US, "%.1f", a.avgStreak)}d • Saves: ${a.totalContentSaves} • Listens: ${a.totalContentListens} • Seats: ${a.usedLicenseSeats}/${a.totalLicenseSeats}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Country Breakdown Preview
        if (a.countryCounts.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("TOP COUNTRIES", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = NeonBlue)
                        val maxVal = (a.countryCounts.values.maxOrNull() ?: 1).coerceAtLeast(1)
                        a.countryCounts.entries.take(4).forEach { (cc, count) ->
                            AdminDistributionBar(cc, count, maxVal, NeonBlue)
                        }
                    }
                }
            }
        }

        // Recent Admin Activities
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("RECENT ADMIN ACTIVITIES", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = NeonPurple)
                        TextButton(onClick = { onNavigateTab(ADMIN_TAB_SECURITY) }) { Text("View All") }
                    }
                    if (state.adminLogs.isEmpty()) {
                        Text("No audit entries recorded yet. Every user, payment, license, CMS & config action logs here.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    } else {
                        state.adminLogs.take(4).forEach { log ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(log.action, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                                    Text(log.summary.ifBlank { log.targetId }, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                StatusPill(text = log.module, color = NeonBlue)
                            }
                        }
                    }
                }
            }
        }

        // Quick Notice Publisher
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Global Home Notice", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Switch(
                            checked = quickActive,
                            onCheckedChange = { quickActive = it },
                            modifier = Modifier.testTag("admin_notice_active_switch")
                        )
                    }
                    OutlinedTextField(
                        value = quickTitle,
                        onValueChange = { if (it.length <= 100) quickTitle = it },
                        label = { Text("Notice Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = quickMsg,
                        onValueChange = { if (it.length <= 600) quickMsg = it },
                        label = { Text("Announcement Message") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = !isBusy,
                        onClick = { onPublishNotice(cfg, quickTitle, quickMsg, quickActive) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_publish_notice_button")
                    ) {
                        Text("Save & Publish Notice")
                    }
                }
            }
        }
    }
}

@Composable
internal fun Admin21ModuleDirectorySection(
    onOpenModule: (AdminModuleSpec) -> Unit,
    onOpenApHifHub: () -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }

    val filtered = remember(query, filter) {
        HIKMATIX_21_MODULES.filter { m ->
            val matchStatus = filter == "ALL" || m.status == filter
            val q = query.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                m.title.lowercase().contains(q) ||
                m.subtitle.lowercase().contains(q) ||
                m.code.contains(q)
            matchStatus && matchQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, GuardGreen.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "All 21 HIKMATIX Admin Modules",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        StatusPill(text = "21/21", color = GuardGreen)
                    }
                    Text(
                        text = "15 LIVE • 4 REMOTE • 1 LOCAL • 1 CLOUD OPT.",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = GuardGreen
                    )
                }
            }
        }
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenApHifHub)
                    .testTag("admin_open_ap_hif_hub_banner"),
                shape = RoundedCornerShape(16.dp),
                color = NeonPurple.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AP-HIF Human Intelligence Lab", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text("Open AES Energy • IVE Intent • FCX Forecast • Metrics Lab", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    StatusPill(text = "LIVE", color = GuardGreen)
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search 21 HIKMATIX modules...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_module_search")
            )
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL", "LIVE", "REMOTE", "LOCAL", "CLOUD OPT.").forEach { st ->
                    FilterChip(
                        selected = filter == st,
                        onClick = { filter = st },
                        label = { Text(st) }
                    )
                }
            }
        }
        items(filtered, key = { it.id }) { mod ->
            val badgeCol = statusBadgeColor(mod.status)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onOpenModule(mod) }
                    .testTag("admin_module_card_${mod.code}"),
                shape = RoundedCornerShape(16.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = badgeCol.copy(alpha = 0.14f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(mod.icon, contentDescription = null, tint = badgeCol, modifier = Modifier.size(22.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${mod.code}. ${mod.title}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            StatusPill(text = mod.status, color = badgeCol)
                        }
                        Text(
                            text = mod.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Open ${mod.title}", tint = cs.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
internal fun AdminRemoteSystemControlSection(
    config: GlobalAppConfigDoc,
    isBusy: Boolean,
    onSaveRemoteConfig: (GlobalAppConfigDoc) -> Unit,
    onOpenApHifHub: () -> Unit = {},
    onNavigateTab: (Int) -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    var maintenanceMode by remember(config.maintenanceMode) { mutableStateOf(config.maintenanceMode) }
    var maintenanceMessage by remember(config.maintenanceMessage) { mutableStateOf(config.maintenanceMessage) }
    var emergencyShutdown by remember(config.emergencyShutdown) { mutableStateOf(config.emergencyShutdown) }
    var minVersionText by remember(config.minSupportedVersionCode) { mutableStateOf(config.minSupportedVersionCode.toString()) }
    var rolloutPercent by remember(config.featureRolloutPercent) { mutableIntStateOf(config.featureRolloutPercent) }
    var apicEnabled by remember(config.apicEnabled) { mutableStateOf(config.apicEnabled) }
    var sicEnabled by remember(config.sicEnabled) { mutableStateOf(config.sicEnabled) }
    var hopeCenterEnabled by remember(config.hopeCenterEnabled) { mutableStateOf(config.hopeCenterEnabled) }
    var globalCheckInEnabled by remember(config.globalCheckInEnabled) { mutableStateOf(config.globalCheckInEnabled) }
    var autoDownloadDefault by remember(config.autoDownloadDefault) { mutableStateOf(config.autoDownloadDefault) }
    var dnsPreset by remember(config.dnsProviderPreset) { mutableStateOf(config.dnsProviderPreset.ifBlank { "ADGUARD_FAMILY" }) }
    var privacyUrl by remember(config.privacyPolicyUrl) { mutableStateOf(config.privacyPolicyUrl) }
    var termsUrl by remember(config.termsUrl) { mutableStateOf(config.termsUrl) }
    var focusModeEnabled by remember(config.focusModeEnabled) { mutableStateOf(config.focusModeEnabled) }
    var focusLeaderboardEnabled by remember(config.focusLeaderboardEnabled) { mutableStateOf(config.focusLeaderboardEnabled) }
    var focusDifficulty by remember(config.focusLeaderboardDifficulty) { mutableStateOf(config.focusLeaderboardDifficulty.ifBlank { "BALANCED" }) }
    var focusTargetHours by remember(config.focusDailyTargetHours) { mutableIntStateOf(config.focusDailyTargetHours.coerceIn(1, 12)) }
    var focusChallengeTitle by remember(config.focusChallengeTitle) { mutableStateOf(config.focusChallengeTitle.ifBlank { "Daily Deep Study Sprint" }) }
    var focusCustomNames by remember(config.focusLeaderboardCustomNames) { mutableStateOf(config.focusLeaderboardCustomNames) }
    var confirmShutdownDialog by remember { mutableStateOf(false) }

    val privacyValid = privacyUrl.isBlank() || SafeUrlValidator.isSafeHttpsUrl(privacyUrl.trim())
    val termsValid = termsUrl.isBlank() || SafeUrlValidator.isSafeHttpsUrl(termsUrl.trim())

    fun commit() {
        onSaveRemoteConfig(
            config.copy(
                maintenanceMode = maintenanceMode,
                maintenanceMessage = maintenanceMessage.trim(),
                emergencyShutdown = emergencyShutdown,
                minSupportedVersionCode = minVersionText.toIntOrNull()?.coerceIn(1, 9999) ?: 1,
                featureRolloutPercent = rolloutPercent.coerceIn(0, 100),
                apicEnabled = apicEnabled,
                sicEnabled = sicEnabled,
                hopeCenterEnabled = hopeCenterEnabled,
                globalCheckInEnabled = globalCheckInEnabled,
                autoDownloadDefault = autoDownloadDefault,
                dnsProviderPreset = dnsPreset,
                privacyPolicyUrl = privacyUrl.trim(),
                termsUrl = termsUrl.trim(),
                focusModeEnabled = focusModeEnabled,
                focusLeaderboardEnabled = focusLeaderboardEnabled,
                focusLeaderboardDifficulty = focusDifficulty,
                focusDailyTargetHours = focusTargetHours.coerceIn(1, 12),
                focusChallengeTitle = focusChallengeTitle.trim().take(60).ifBlank { "Daily Deep Study Sprint" },
                focusLeaderboardCustomNames = focusCustomNames.trim().take(300)
            )
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Module 21: Owner Super Control
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, if (emergencyShutdown) AlertRed else cs.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = AlertRed)
                        Text("21 • Owner Super Control", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    }
                    AdminM3SwitchRow("Maintenance Mode", "Display maintenance notice banner in apps", maintenanceMode) { maintenanceMode = it }
                    OutlinedTextField(
                        value = maintenanceMessage,
                        onValueChange = { if (it.length <= 400) maintenanceMessage = it },
                        label = { Text("Maintenance Message") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    AdminM3SwitchRow(
                        title = "Emergency Shutdown Flag",
                        subtitle = "Broadcasts urgent stop flag to all synced clients",
                        checked = emergencyShutdown
                    ) { next ->
                        if (next) confirmShutdownDialog = true else emergencyShutdown = false
                    }
                }
            }
        }

        // Modules 03 & 04: APIC & SIC Intelligence Flags
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("03 & 04 • APIC & SIC Remote Flags", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    AdminM3SwitchRow("APIC Protection Engine", "Enable adult/scroll shield policy globally", apicEnabled) { apicEnabled = it }
                    AdminM3SwitchRow("SIC Smart Intervention", "Enable distraction intervention triggers", sicEnabled) { sicEnabled = it }
                    AdminM3SwitchRow("Hope & Motivation Center", "Show Hope Center module across apps", hopeCenterEnabled) { hopeCenterEnabled = it }
                    AdminM3SwitchRow("Global Check-In Prompts", "Allow gentle emotional check-in prompts", globalCheckInEnabled) { globalCheckInEnabled = it }
                    AdminM3SwitchRow("Default Auto-Download", "Recommend offline media cache by default", autoDownloadDefault) { autoDownloadDefault = it }
                    Text(
                        text = "Synced rules: ${config.globalBlockedDomains.size} domains • ${config.globalBlockedKeywords.size} keywords",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = cs.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenApHifHub, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("Open AP-HIF Hub", maxLines = 1)
                        }
                        OutlinedButton(onClick = { onNavigateTab(ADMIN_TAB_MOTIVATIONS) }, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("Hope CMS", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Focus Mode & Zero-Cost Leaderboard Remote Config
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_focus_leaderboard_card"),
                shape = RoundedCornerShape(18.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, GuardGreen.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Focus Mode & Zero-Cost Leaderboard",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    AdminM3SwitchRow("Focus Mode Feature Flag", "Remotely enable/disable Focus Sanctuary globally", focusModeEnabled) { focusModeEnabled = it }
                    AdminM3SwitchRow("Zero-Cost Leaderboard", "Show seeded privacy-masked Top-10 ranking", focusLeaderboardEnabled) { focusLeaderboardEnabled = it }
                    Text("Leaderboard Difficulty", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("EASY" to "Easy", "BALANCED" to "Balanced", "COMPETITIVE" to "Competitive", "ELITE" to "Elite").forEach { (code, label) ->
                            FilterChip(
                                selected = focusDifficulty == code,
                                onClick = { focusDifficulty = code },
                                label = { Text(label) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    Text("Daily Target: ${focusTargetHours}h", style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
                    Slider(
                        value = focusTargetHours.toFloat(),
                        onValueChange = { focusTargetHours = it.toInt().coerceIn(1, 12) },
                        valueRange = 1f..12f,
                        steps = 10
                    )
                    OutlinedTextField(
                        value = focusChallengeTitle,
                        onValueChange = { if (it.length <= 60) focusChallengeTitle = it },
                        label = { Text("Active Challenge Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = focusCustomNames,
                        onValueChange = { if (it.length <= 300) focusCustomNames = it },
                        label = { Text("Custom Top-10 Codenames (comma-separated)") },
                        placeholder = { Text("Student_409, Seeker_BD, Scholar_118...") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Module 18: System Config & Legal HTTPS URLs
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("18 • System Configuration & DNS", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    Text("Family DNS Preset", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "ADGUARD_FAMILY" to "AdGuard Family",
                            "CLOUDFLARE_FAMILY" to "Cloudflare Family",
                            "OPENDNS_FAMILY" to "OpenDNS Family",
                            "CLEANBROWSING_FAMILY" to "CleanBrowsing"
                        ).forEach { (code, label) ->
                            FilterChip(selected = dnsPreset == code, onClick = { dnsPreset = code }, label = { Text(label) })
                        }
                    }
                    OutlinedTextField(
                        value = minVersionText,
                        onValueChange = { if (it.all { ch -> ch.isDigit() } && it.length <= 4) minVersionText = it },
                        label = { Text("Min Supported Version Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column {
                        Text("Feature Rollout: $rolloutPercent%", style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
                        Slider(
                            value = rolloutPercent.toFloat(),
                            onValueChange = { rolloutPercent = it.toInt() },
                            valueRange = 0f..100f
                        )
                    }
                    OutlinedTextField(
                        value = privacyUrl,
                        onValueChange = { if (it.length <= 500) privacyUrl = it },
                        label = { Text("Privacy Policy URL (HTTPS only)") },
                        isError = !privacyValid,
                        supportingText = if (!privacyValid) ({ Text("Must be a valid public https:// link.") }) else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = termsUrl,
                        onValueChange = { if (it.length <= 500) termsUrl = it },
                        label = { Text("Terms of Service URL (HTTPS only)") },
                        isError = !termsValid,
                        supportingText = if (!termsValid) ({ Text("Must be a valid public https:// link.") }) else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = !isBusy && privacyValid && termsValid,
                        onClick = ::commit,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_save_system_config_btn")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Remote Config", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (confirmShutdownDialog) {
        AlertDialog(
            onDismissRequest = { confirmShutdownDialog = false },
            title = { Text("Enable Emergency Shutdown?") },
            text = { Text("This sets the live emergencyShutdown flag in Firestore global config and records an immutable audit entry.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = AlertRed, contentColor = Color.White),
                    onClick = {
                        emergencyShutdown = true
                        confirmShutdownDialog = false
                    }
                ) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { confirmShutdownDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun M3KpiCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
                Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontFamily = MonoFontFamily), color = accent)
            }
            Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = cs.onSurface, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun AdminDistributionBar(label: String, count: Int, maxCount: Int, color: Color) {
    val cs = MaterialTheme.colorScheme
    val safeMax = maxCount.coerceAtLeast(1)
    val pct = (count.toFloat() / safeMax.toFloat()).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
            Text("$count", style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), color = color)
        }
        LinearProgressIndicator(
            progress = { pct },
            color = color,
            trackColor = cs.surfaceVariant,
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp))
        )
    }
}

@Composable
internal fun AdminM3SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
