package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MotivationMediaCacheManager
import com.example.data.remote.AdminActivityLogDoc
import com.example.data.remote.AdminConfig
import com.example.data.remote.GlobalAppConfigDoc
import com.example.data.remote.GitHubReleasesMediaHelper
import com.example.data.remote.MotivationDoc
import com.example.data.remote.SubscriptionTier
import com.example.data.remote.SupportTicketDoc
import com.example.security.SafeUrlValidator
import com.example.ui.AdminDashboardUiState
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberGold
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonPurple
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
internal fun AdminSupportInboxSection(
    tickets: List<SupportTicketDoc>,
    isBusy: Boolean,
    initialFilter: String = "ALL",
    onUpdateTicket: (ticketId: String, status: String, reply: String) -> Unit,
    onDeleteTicket: (ticketId: String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val fmt = remember { SimpleDateFormat("dd MMM • h:mm a", Locale.US) }
    var filter by remember { mutableStateOf(initialFilter) }
    var search by remember { mutableStateOf("") }
    var activeTicket by remember { mutableStateOf<SupportTicketDoc?>(null) }

    LaunchedEffect(initialFilter) {
        filter = initialFilter
    }

    val exportCount = tickets.count { it.category == "DATA_EXPORT" && it.status != "RESOLVED" }
    val deleteCount = tickets.count { it.category == "DELETE_ACCOUNT" && it.status != "RESOLVED" }

    val filtered = remember(tickets, filter, search) {
        val q = search.trim().lowercase()
        tickets.filter { t ->
            val stMatch = when (filter) {
                "OPEN" -> t.status == "OPEN"
                "IN_PROGRESS" -> t.status == "IN_PROGRESS"
                "RESOLVED" -> t.status == "RESOLVED"
                "DATA" -> t.category == "DATA_EXPORT" || t.category == "DELETE_ACCOUNT"
                "BUG" -> t.category == "BUG"
                "FEATURE" -> t.category == "FEATURE"
                "COMPLAINT" -> t.category == "COMPLAINT"
                else -> true
            }
            val qMatch = q.isEmpty() ||
                t.subject.lowercase().contains(q) ||
                t.message.lowercase().contains(q) ||
                t.userName.lowercase().contains(q) ||
                t.userEmail.lowercase().contains(q)
            stMatch && qMatch
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Module 14 summary strip
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "14 • Data Requests: $exportCount Export • $deleteCount Deletion",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (exportCount + deleteCount > 0) AmberGold else GuardGreen
                    )
                    Text("${tickets.size} total", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                }
            }
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search subject, user, email or message...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "ALL" to "All (${tickets.size})",
                    "OPEN" to "Open",
                    "IN_PROGRESS" to "In Progress",
                    "RESOLVED" to "Resolved",
                    "DATA" to "Export / Delete",
                    "BUG" to "Bug",
                    "FEATURE" to "Feature",
                    "COMPLAINT" to "Complaint"
                ).forEach { (code, lbl) ->
                    FilterChip(selected = filter == code, onClick = { filter = code }, label = { Text(lbl) })
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = cs.surfaceVariant) {
                    Text("No support tickets in this queue yet.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                }
            }
        } else {
            items(filtered, key = { it.id }) { t ->
                val stCol = when (t.status) {
                    "RESOLVED" -> GuardGreen
                    "IN_PROGRESS" -> AmberGold
                    else -> AlertRed
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(text = t.status, color = stCol)
                                StatusPill(text = t.category.replace("_", " "), color = NeonBlue)
                            }
                            Text(t.createdAt?.toDate()?.let { fmt.format(it) }.orEmpty(), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        Text(t.subject, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text("${t.userName} • ${t.userEmail}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text(t.message, style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                        if (t.adminReply.isNotBlank()) {
                            Surface(shape = RoundedCornerShape(10.dp), color = cs.surfaceVariant) {
                                Text("Reply: ${t.adminReply}", style = MaterialTheme.typography.bodySmall, color = cs.onSurface, modifier = Modifier.padding(10.dp))
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            OutlinedButton(onClick = { activeTicket = t }, modifier = Modifier.height(48.dp)) {
                                Text("Reply / Status")
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(enabled = !isBusy, onClick = { onDeleteTicket(t.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete ticket", tint = AlertRed)
                            }
                        }
                    }
                }
            }
        }
    }

    activeTicket?.let { t ->
        var nextStatus by remember(t.id) { mutableStateOf(t.status) }
        var replyText by remember(t.id) { mutableStateOf(t.adminReply) }
        AlertDialog(
            onDismissRequest = { activeTicket = null },
            title = { Text("Manage Ticket") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(t.subject, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("OPEN", "IN_PROGRESS", "RESOLVED").forEach { st ->
                            FilterChip(selected = nextStatus == st, onClick = { nextStatus = st }, label = { Text(st.replace("_", " ")) })
                        }
                    }
                    Text("QUICK REPLIES", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "Received & under review.",
                            "Your data export request is queued.",
                            "Account deletion request verified.",
                            "Fixed in the latest app build."
                        ).forEach { tpl ->
                            FilterChip(selected = false, onClick = { replyText = tpl }, label = { Text(tpl.take(22)) })
                        }
                    }
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { if (it.length <= 1000) replyText = it },
                        label = { Text("Admin Reply") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    onClick = {
                        onUpdateTicket(t.id, nextStatus, replyText)
                        activeTicket = null
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { activeTicket = null }) { Text("Cancel") } }
        )
    }
}

@Composable
internal fun AdminMediaAssetSection(
    motivations: List<MotivationDoc>,
    config: GlobalAppConfigDoc = GlobalAppConfigDoc(),
    isBusy: Boolean = false,
    onSaveRemoteConfig: (GlobalAppConfigDoc) -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    var cacheBytes by remember { mutableLongStateOf(MotivationMediaCacheManager.getCacheSizeBytes(context)) }
    var cacheFiles by remember { mutableIntStateOf(MotivationMediaCacheManager.getCacheFileCount(context)) }
    var filter by remember { mutableStateOf("ALL") }

    val mediaItems = remember(motivations) {
        motivations.filter { it.imageUrl.isNotBlank() || it.audioUrl.isNotBlank() || it.videoUrl.isNotBlank() }
    }
    val inlineKbTotal = remember(mediaItems) {
        mediaItems.filter { it.imageUrl.startsWith("data:image") }.sumOf { (it.imageUrl.length * 3 / 4) / 1024 }
    }
    val unsafeCount = remember(mediaItems) {
        mediaItems.sumOf { m ->
            var bad = 0
            if (m.imageUrl.isNotBlank() && !m.imageUrl.startsWith("data:image") && !SafeUrlValidator.isSafeHttpsUrl(m.imageUrl)) bad++
            if (m.audioUrl.isNotBlank() && !SafeUrlValidator.isSafeHttpsUrl(m.audioUrl)) bad++
            if (m.videoUrl.isNotBlank() && !SafeUrlValidator.isSafeHttpsUrl(m.videoUrl)) bad++
            bad
        }
    }
    val filtered = remember(mediaItems, filter) {
        when (filter) {
            "IMAGE" -> mediaItems.filter { it.imageUrl.isNotBlank() }
            "AUDIO" -> mediaItems.filter { it.audioUrl.isNotBlank() }
            "VIDEO" -> mediaItems.filter { it.videoUrl.isNotBlank() }
            "GITHUB" -> mediaItems.filter { m ->
                GitHubReleasesMediaHelper.isGitHubHostedMediaUrl(m.imageUrl) ||
                    GitHubReleasesMediaHelper.isGitHubHostedMediaUrl(m.audioUrl) ||
                    GitHubReleasesMediaHelper.isGitHubHostedMediaUrl(m.videoUrl)
            }
            "UNSAFE" -> mediaItems.filter { m ->
                (m.imageUrl.isNotBlank() && !m.imageUrl.startsWith("data:image") && !SafeUrlValidator.isSafeHttpsUrl(m.imageUrl)) ||
                    (m.audioUrl.isNotBlank() && !SafeUrlValidator.isSafeHttpsUrl(m.audioUrl)) ||
                    (m.videoUrl.isNotBlank() && !SafeUrlValidator.isSafeHttpsUrl(m.videoUrl))
            }
            else -> mediaItems
        }
    }
    val githubHostedCount = remember(mediaItems) {
        mediaItems.count { m ->
            GitHubReleasesMediaHelper.isGitHubHostedMediaUrl(m.imageUrl) ||
                GitHubReleasesMediaHelper.isGitHubHostedMediaUrl(m.audioUrl) ||
                GitHubReleasesMediaHelper.isGitHubHostedMediaUrl(m.videoUrl)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = cs.surface, border = BorderStroke(1.dp, cs.outlineVariant)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("07 • Smart Download & Cache", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                            val mb = cacheBytes / (1024.0 * 1024.0)
                            Text(String.format(Locale.US, "%d cached files • %.2f MB • Inline %d KB", cacheFiles, mb, inlineKbTotal), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        OutlinedButton(
                            onClick = {
                                MotivationMediaCacheManager.clearCache(context)
                                cacheBytes = 0L; cacheFiles = 0
                            },
                            modifier = Modifier.height(48.dp)
                        ) { Text("Clear") }
                    }
                    AdminM3SwitchRow(
                        title = "Default Offline Auto-Download",
                        subtitle = "Global default flag saved to Firestore config",
                        checked = config.autoDownloadDefault
                    ) { next ->
                        if (!isBusy) onSaveRemoteConfig(config.copy(autoDownloadDefault = next))
                    }
                }
            }
        }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "ALL" to "All (${mediaItems.size})",
                    "GITHUB" to "GitHub 0-Cost ($githubHostedCount)",
                    "IMAGE" to "Images",
                    "AUDIO" to "Audio",
                    "VIDEO" to "Video",
                    "UNSAFE" to "Unsafe ($unsafeCount)"
                ).forEach { (k, l) ->
                    FilterChip(selected = filter == k, onClick = { filter = k }, label = { Text(l) })
                }
            }
        }
        item {
            Text("06 • MEDIA ASSET INVENTORY (${filtered.size})", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = GuardGreen)
        }
        items(filtered, key = { it.id }) { m ->
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = cs.surface, border = BorderStroke(1.dp, cs.outlineVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(m.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (GitHubReleasesMediaHelper.isGitHubHostedMediaUrl(m.imageUrl) ||
                                GitHubReleasesMediaHelper.isGitHubHostedMediaUrl(m.audioUrl) ||
                                GitHubReleasesMediaHelper.isGitHubHostedMediaUrl(m.videoUrl)
                            ) {
                                StatusPill(text = "GH 0-COST", color = GuardGreen)
                            }
                            StatusPill(text = if (m.autoDownload) "AUTO-CACHE" else "STREAM", color = if (m.autoDownload) GuardGreen else NeonBlue)
                        }
                    }
                    if (m.imageUrl.isNotBlank()) {
                        val isInline = m.imageUrl.startsWith("data:image")
                        val safe = isInline || SafeUrlValidator.isSafeHttpsUrl(m.imageUrl)
                        val info = if (isInline) "Inline Photo (~${(m.imageUrl.length * 3 / 4) / 1024} KB)" else m.imageUrl
                        AssetStatusRow("IMAGE", info, safe)
                    }
                    if (m.audioUrl.isNotBlank()) AssetStatusRow("AUDIO", m.audioUrl, SafeUrlValidator.isSafeHttpsUrl(m.audioUrl))
                    if (m.videoUrl.isNotBlank()) AssetStatusRow("VIDEO", m.videoUrl, SafeUrlValidator.isSafeHttpsUrl(m.videoUrl))
                }
            }
        }
    }
}

@Composable
private fun AssetStatusRow(kind: String, value: String, safe: Boolean) {
    val cs = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatusPill(text = kind, color = if (safe) GuardGreen else AlertRed)
        Text(value, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(if (safe) "OK" else "BLOCKED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (safe) GuardGreen else AlertRed)
    }
}

@Composable
internal fun AdminAuditLogsSection(
    logs: List<AdminActivityLogDoc>,
    state: AdminDashboardUiState.Ready? = null,
    adminEmail: String = AdminConfig.ADMIN_EMAIL
) {
    val cs = MaterialTheme.colorScheme
    val fmt = remember { SimpleDateFormat("dd MMM yyyy • h:mm a", Locale.US) }
    var search by remember { mutableStateOf("") }
    var moduleFilter by remember { mutableStateOf("ALL") }

    val availableModules = remember(logs) {
        listOf("ALL") + logs.map { it.module.uppercase() }.distinct().sorted()
    }
    val filtered = remember(logs, search, moduleFilter) {
        val q = search.trim().lowercase()
        logs.filter { l ->
            val modOk = moduleFilter == "ALL" || l.module.equals(moduleFilter, ignoreCase = true)
            val qOk = q.isEmpty() ||
                l.action.lowercase().contains(q) ||
                l.summary.lowercase().contains(q) ||
                l.targetId.lowercase().contains(q) ||
                l.adminEmail.lowercase().contains(q)
            modOk && qMatchOrTrue(qOk)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = GuardGreen.copy(alpha = 0.12f), border = BorderStroke(1.dp, GuardGreen.copy(alpha = 0.4f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = GuardGreen)
                        Text("17 • Security Policy & Immutable Audit Trail", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    }
                    Text("Verified Owner: $adminEmail", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = GuardGreen)
                    Text(
                        "HTTPS-only URL enforcement: ACTIVE • Audit logs cannot be modified or deleted by any account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    state?.let {
                        val privacyOk = it.globalConfig.privacyPolicyUrl.isBlank() || SafeUrlValidator.isSafeHttpsUrl(it.globalConfig.privacyPolicyUrl)
                        val termsOk = it.globalConfig.termsUrl.isBlank() || SafeUrlValidator.isSafeHttpsUrl(it.globalConfig.termsUrl)
                        Text(
                            "Suspended: ${it.analytics.suspendedUsers} • Unsafe Media: ${it.analytics.unsafeMediaCount} • Privacy URL: ${if (privacyOk) "OK" else "INVALID"} • Terms URL: ${if (termsOk) "OK" else "INVALID"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurface
                        )
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search action, summary, target ID or email...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                availableModules.take(10).forEach { mod ->
                    FilterChip(selected = moduleFilter == mod, onClick = { moduleFilter = mod }, label = { Text(mod) })
                }
            }
        }
        if (filtered.isEmpty()) {
            item { Text("No matching audit log entries.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(8.dp)) }
        } else {
            items(filtered, key = { it.id }) { log ->
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = cs.surface, border = BorderStroke(1.dp, cs.outlineVariant)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(text = log.module, color = NeonBlue)
                            Text(log.createdAt?.toDate()?.let { fmt.format(it) }.orEmpty(), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        Text(log.action, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text(log.summary.ifBlank { log.targetId }, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        Text(log.adminEmail, style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = GuardGreen)
                    }
                }
            }
        }
    }
}

private fun qMatchOrTrue(value: Boolean): Boolean = value

@Composable
internal fun AdminGlobalAnalyticsSection(state: AdminDashboardUiState.Ready) {
    val cs = MaterialTheme.colorScheme
    val a = state.analytics
    val planCounts = remember(state.users) {
        state.users.groupingBy { SubscriptionTier.fromCode(it.subscriptionTier).code }.eachCount()
    }
    val topCards = remember(state.motivations) {
        state.motivations.sortedByDescending { it.viewCount + it.listenCount + it.savedCount }.take(5)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Shield Adoption & Content Engagement Overview
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                M3KpiCard("Shield Adoption", "${a.shieldEnabledUsers}/${a.totalUsers}", "Contest Mode • Full Access", GuardGreen, Icons.Rounded.CloudDone, Modifier.weight(1f))
                M3KpiCard("Hope Stats", "${a.activeMotivations}/${a.totalMotivations}", "${a.scheduledMotivations} sched • ${a.expiredMotivations} exp", NeonPurple, Icons.Rounded.Security, Modifier.weight(1f))
            }
        }
        // Protection Feature Adoption
        if (a.totalUsers > 0) {
            item {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = cs.surface, border = BorderStroke(1.dp, cs.outlineVariant)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("20 • PROTECTION & ONBOARDING ADOPTION", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = GuardGreen)
                        AdminDistributionBar("Onboarded", a.onboardedUsers, a.totalUsers, GuardGreen)
                        AdminDistributionBar("Shield ON", a.shieldEnabledUsers, a.totalUsers, NeonBlue)
                        AdminDistributionBar("Adult Blur ON", a.adultBlurUsers, a.totalUsers, NeonPurple)
                        AdminDistributionBar("Reels Block ON", a.reelsBlockUsers, a.totalUsers, AmberGold)
                        AdminDistributionBar("Anti-Tamper ON", a.antiTamperUsers, a.totalUsers, GuardGreen)
                    }
                }
            }
        }
        // Country Distribution
        item {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = cs.surface, border = BorderStroke(1.dp, cs.outlineVariant)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("13 • COUNTRY DISTRIBUTION", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = NeonBlue)
                    val maxC = (a.countryCounts.values.maxOrNull() ?: 1).coerceAtLeast(1)
                    if (a.countryCounts.isEmpty()) Text("No user data yet.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    a.countryCounts.forEach { (cc, n) -> AdminDistributionBar(cc, n, maxC, NeonBlue) }
                }
            }
        }
        // Language, Religion, Study Group & Plan Split
        item {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = cs.surface, border = BorderStroke(1.dp, cs.outlineVariant)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("LANGUAGE, RELIGION & PLAN SPLIT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = GuardGreen)
                    val maxL = (a.languageCounts.values.maxOrNull() ?: 1).coerceAtLeast(1)
                    a.languageCounts.forEach { (lang, n) -> AdminDistributionBar(lang.uppercase(), n, maxL, GuardGreen) }
                    Spacer(modifier = Modifier.height(6.dp))
                    val maxR = (a.religionCounts.values.maxOrNull() ?: 1).coerceAtLeast(1)
                    a.religionCounts.forEach { (rel, n) -> AdminDistributionBar(rel, n, maxR, NeonPurple) }
                    Spacer(modifier = Modifier.height(6.dp))
                    val maxP = (planCounts.values.maxOrNull() ?: 1).coerceAtLeast(1)
                    planCounts.forEach { (tier, n) -> AdminDistributionBar(tier, n, maxP, AmberGold) }
                }
            }
        }
        // Campaign Performance Breakdown
        if (a.campaigns.isNotEmpty()) {
            item {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = cs.surface, border = BorderStroke(1.dp, cs.outlineVariant)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("CAMPAIGN PERFORMANCE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AmberGold)
                        a.campaigns.take(8).forEach { row ->
                            val savePct = if (row.views > 0) (row.saves * 100.0 / row.views) else 0.0
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${row.campaignName} (${row.itemCount})", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(String.format(Locale.US, "Save rate: %.1f%% • Dismiss: %d", savePct, row.dismisses), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                }
                                Text("V:${row.views} L:${row.listens} S:${row.saves}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = GuardGreen)
                            }
                        }
                    }
                }
            }
        }
        // Top Hope Cards
        item {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = cs.surface, border = BorderStroke(1.dp, cs.outlineVariant)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TOP HOPE CONTENT ENGAGEMENT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = NeonPurple)
                    if (topCards.isEmpty()) Text("No content published yet.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    topCards.forEach { doc ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(doc.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("V:${doc.viewCount} L:${doc.listenCount} S:${doc.savedCount}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = GuardGreen)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminCloudStatusSection(state: AdminDashboardUiState.Ready) {
    val cs = MaterialTheme.colorScheme
    val clipboard = LocalClipboardManager.current
    var copiedDiag by remember { mutableStateOf(false) }

    val counts = listOf(
        "users" to state.users.size,
        "app_config" to 1,
        "motivations" to state.motivations.size,
        "support_tickets" to state.supportTickets.size,
        "admin_logs" to state.adminLogs.size
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = cs.surface, border = BorderStroke(1.dp, GuardGreen.copy(alpha = 0.45f))) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = GuardGreen)
                            Text("16 • Live Firebase Firestore Status", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        }
                    }
                    counts.forEach { (col, count) ->
                        val st = state.analytics.streamHealth[col] ?: "OK"
                        val stCol = if (st == "OK") GuardGreen else AmberGold
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("/$col", style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily), color = cs.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("$count docs", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontFamily = MonoFontFamily), color = cs.onSurface)
                                StatusPill(text = st, color = stCol)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val diag = buildString {
                                appendLine("SOLDIER Cloud Diagnostics")
                                counts.forEach { (c, n) ->
                                    val st = state.analytics.streamHealth[c] ?: "OK"
                                    appendLine("/$c: $n docs [$st]")
                                }
                                appendLine("Warnings: ${state.streamWarnings.size}")
                                appendLine("Blocked Rules: ${state.globalConfig.globalBlockedDomains.size}d / ${state.globalConfig.globalBlockedKeywords.size}k")
                            }
                            clipboard.setText(AnnotatedString(diag))
                            copiedDiag = true
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(if (copiedDiag) "Diagnostics Copied!" else "Copy Diagnostics Report")
                    }
                }
            }
        }
        item {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = cs.surface, border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.45f))) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = NeonPurple)
                        Text("15 • Optional External Infrastructure", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    }
                    Text(
                        text = "This standalone Android app runs directly on Firebase Firestore + Authentication + On-Device Kotlin engines. External servers below are NOT deployed in this container:",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    listOf(
                        "Next.js Web Admin Portal" to "CLOUD OPT.",
                        "Python / FastAPI / Celery Worker" to "CLOUD OPT.",
                        "FCM Push Server Broadcast" to "CLOUD OPT.",
                        "Firebase Storage Bucket" to "Inline/HTTPS"
                    ).forEach { (svc, note) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(svc, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface, modifier = Modifier.weight(1f))
                            StatusPill(text = note, color = NeonPurple)
                        }
                    }
                }
            }
        }
    }
}
