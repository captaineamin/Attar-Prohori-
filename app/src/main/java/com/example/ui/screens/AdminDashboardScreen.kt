package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.AdminConfig
import com.example.data.remote.GlobalAppConfigDoc
import com.example.data.remote.MotivationDoc
import com.example.data.remote.PaymentRequestDoc
import com.example.data.remote.SubscriptionTier
import com.example.ui.AdminDashboardUiState
import com.example.ui.components.MotivationPopupOverlay
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberGold
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonPurple

@Composable
fun AdminDashboardScreen(
    language: String,
    adminEmail: String,
    uiState: AdminDashboardUiState,
    isBusy: Boolean,
    statusMessage: String?,
    onDismissStatus: () -> Unit,
    onUpdateUserEntitlement: (
        targetUserId: String,
        isPremium: Boolean,
        tier: SubscriptionTier,
        expiresAtMillis: Long,
        accountSuspended: Boolean,
        adminNote: String,
        onDone: () -> Unit
    ) -> Unit,
    onPublishNotice: (current: GlobalAppConfigDoc, title: String, message: String, active: Boolean) -> Unit,
    onAddGlobalRule: (current: GlobalAppConfigDoc, pattern: String, isDomain: Boolean) -> Unit,
    onRemoveGlobalRule: (current: GlobalAppConfigDoc, pattern: String, isDomain: Boolean) -> Unit,
    onSaveCommerceConfig: (GlobalAppConfigDoc, Int, Int, Int, String, String, String) -> Unit,
    onApprovePayment: (PaymentRequestDoc, String) -> Unit,
    onRejectPayment: (String, String) -> Unit,
    onCreateLicenseCode: (String, SubscriptionTier, Int, Int, String, (String) -> Unit) -> Unit,
    onToggleLicenseActive: (String, Boolean) -> Unit,
    onDeleteLicenseCode: (String) -> Unit,
    onSaveMotivation: (draft: MotivationDoc, existingId: String?, onDone: () -> Unit) -> Unit = { _, _, _ -> },
    onToggleMotivationActive: (String, Boolean) -> Unit = { _, _ -> },
    onDeleteMotivation: (String) -> Unit = {},
    onSaveRemoteConfig: (GlobalAppConfigDoc) -> Unit = {},
    onUpdateSupportTicket: (ticketId: String, status: String, reply: String) -> Unit = { _, _, _ -> },
    onDeleteSupportTicket: (ticketId: String) -> Unit = {},
    onOpenParentalControl: () -> Unit = {},
    onOpenCampusControl: () -> Unit = {},
    onOpenApHifHub: () -> Unit = {},
    onRecordQaException: (String, String, String, String, () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    BackHandler(onBack = onBack)
    var selectedTab by remember { mutableIntStateOf(ADMIN_TAB_OVERVIEW) }
    var activeModuleSpec by remember { mutableStateOf<AdminModuleSpec?>(null) }
    var supportFilterKey by remember { mutableStateOf("ALL") }
    var previewMotivation by remember { mutableStateOf<MotivationDoc?>(null) }

    fun navigateToTabOrRoute(tabId: Int, moduleSpec: AdminModuleSpec? = null) {
        when (tabId) {
            ADMIN_TAB_PARENTAL_NAV -> onOpenParentalControl()
            ADMIN_TAB_CAMPUS_NAV -> onOpenCampusControl()
            ADMIN_TAB_AP_HIF_NAV -> onOpenApHifHub()
            ADMIN_TAB_SUPPORT -> {
                supportFilterKey = if (moduleSpec?.id == 14) "DATA" else "ALL"
                activeModuleSpec = moduleSpec
                selectedTab = tabId
            }
            else -> {
                activeModuleSpec = moduleSpec
                selectedTab = tabId
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            // Header
            Surface(
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = {
                                    if (selectedTab != ADMIN_TAB_OVERVIEW) selectedTab = ADMIN_TAB_OVERVIEW else onBack()
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = cs.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = NeonBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "HIKMATIX Owner Console",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurface
                                    )
                                }
                                Text(
                                    text = adminEmail.ifBlank { AdminConfig.ADMIN_EMAIL },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GuardGreen
                                )
                            }
                        }
                        StatusPill(text = "21 MOD", color = NeonBlue)
                    }

                    val tabs = listOf(
                        ADMIN_TAB_OVERVIEW to "01 Overview",
                        ADMIN_TAB_MODULES to "All 21",
                        ADMIN_TAB_USERS to "02 Users",
                        ADMIN_TAB_MOTIVATIONS to "05 Hope CMS",
                        ADMIN_TAB_MEDIA to "06-07 Media",
                        ADMIN_TAB_RULES to "08-09 Notice/Rules",
                        ADMIN_TAB_SALES to "12 Sales",
                        ADMIN_TAB_ANALYTICS to "13/20 Reports",
                        ADMIN_TAB_SUPPORT to "14/19 Support",
                        ADMIN_TAB_CLOUD to "15-16 Cloud",
                        ADMIN_TAB_SECURITY to "17 Audit",
                        ADMIN_TAB_QUALITY to "QC Gate",
                        ADMIN_TAB_SYSTEM to "03/04/18/21 Owner"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        tabs.forEach { (id, label) ->
                            FilterChip(
                                selected = selectedTab == id,
                                onClick = {
                                    activeModuleSpec = null
                                    selectedTab = id
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("admin_tab_$id")
                            )
                        }
                    }

                    activeModuleSpec?.let { spec ->
                        val badgeColor = statusBadgeColor(spec.status)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = badgeColor.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "MODULE ${spec.code} • ${spec.title}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = cs.onSurface
                                        )
                                        StatusPill(text = spec.status, color = badgeColor)
                                    }
                                    Text(
                                        text = spec.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        activeModuleSpec = null
                                        selectedTab = ADMIN_TAB_MODULES
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("All 21")
                                }
                            }
                        }
                    }

                    if (isBusy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = cs.tertiaryContainer,
                    border = BorderStroke(1.dp, NeonBlue.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onTertiaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismissStatus,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = cs.onTertiaryContainer, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            when (uiState) {
                AdminDashboardUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "Loading live platform metrics...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }

                is AdminDashboardUiState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = cs.surface,
                            border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AlertRed, modifier = Modifier.size(32.dp))
                                Text("Admin Access Error", style = MaterialTheme.typography.titleMedium, color = AlertRed)
                                Text(uiState.message, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                        }
                    }
                }

                is AdminDashboardUiState.Ready -> {
                    if (uiState.streamWarnings.isNotEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = AmberGold.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Partial sync issue: ${uiState.streamWarnings.joinToString(" • ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurface
                                )
                            }
                        }
                    }
                    when (selectedTab) {
                        ADMIN_TAB_OVERVIEW -> AdminExecutiveOverviewSection(
                            state = uiState,
                            isBusy = isBusy,
                            onPublishNotice = onPublishNotice,
                            onNavigateTab = { navigateToTabOrRoute(it) },
                            onOpenApHifHub = onOpenApHifHub
                        )
                        ADMIN_TAB_MODULES -> Admin21ModuleDirectorySection(
                            onOpenModule = { spec -> navigateToTabOrRoute(spec.routeTab, spec) },
                            onOpenApHifHub = onOpenApHifHub
                        )
                        ADMIN_TAB_USERS -> AdminUsersTabContent(
                            lang = language,
                            users = uiState.users,
                            supportTickets = uiState.supportTickets,
                            paymentRequests = uiState.paymentRequests,
                            isBusy = isBusy,
                            onUpdateEntitlement = onUpdateUserEntitlement
                        )
                        ADMIN_TAB_RULES -> AdminGlobalRulesTabContent(
                            lang = language,
                            config = uiState.globalConfig,
                            isBusy = isBusy,
                            onPublishNotice = onPublishNotice,
                            onAddGlobalRule = onAddGlobalRule,
                            onRemoveGlobalRule = onRemoveGlobalRule
                        )
                        ADMIN_TAB_SALES -> AdminCommerceTabContent(
                            lang = language,
                            globalConfig = uiState.globalConfig,
                            paymentRequests = uiState.paymentRequests,
                            licenseCodes = uiState.licenseCodes,
                            isBusy = isBusy,
                            onApprovePayment = onApprovePayment,
                            onRejectPayment = onRejectPayment,
                            onCreateLicenseCode = onCreateLicenseCode,
                            onToggleLicenseActive = onToggleLicenseActive,
                            onDeleteLicenseCode = onDeleteLicenseCode,
                            onSaveCommerceConfig = onSaveCommerceConfig
                        )
                        ADMIN_TAB_MOTIVATIONS -> AdminMotivationTabContent(
                            motivations = uiState.motivations,
                            isBusy = isBusy,
                            onSaveMotivation = onSaveMotivation,
                            onToggleActive = onToggleMotivationActive,
                            onDeleteMotivation = onDeleteMotivation,
                            onPreviewMotivation = { previewMotivation = it }
                        )
                        ADMIN_TAB_MEDIA -> AdminMediaAssetSection(
                            motivations = uiState.motivations,
                            config = uiState.globalConfig,
                            isBusy = isBusy,
                            onSaveRemoteConfig = onSaveRemoteConfig
                        )
                        ADMIN_TAB_ANALYTICS -> AdminGlobalAnalyticsSection(state = uiState)
                        ADMIN_TAB_SUPPORT -> AdminSupportInboxSection(
                            tickets = uiState.supportTickets,
                            isBusy = isBusy,
                            initialFilter = supportFilterKey,
                            onUpdateTicket = onUpdateSupportTicket,
                            onDeleteTicket = onDeleteSupportTicket
                        )
                        ADMIN_TAB_SECURITY -> AdminAuditLogsSection(
                            logs = uiState.adminLogs,
                            state = uiState,
                            adminEmail = adminEmail
                        )
                        ADMIN_TAB_SYSTEM -> AdminRemoteSystemControlSection(
                            config = uiState.globalConfig,
                            isBusy = isBusy,
                            onSaveRemoteConfig = onSaveRemoteConfig,
                            onOpenApHifHub = onOpenApHifHub,
                            onNavigateTab = { navigateToTabOrRoute(it) }
                        )
                        ADMIN_TAB_CLOUD -> AdminCloudStatusSection(state = uiState)
                        ADMIN_TAB_QUALITY -> AdminQualityCenterSection(
                            adminEmail = adminEmail.ifBlank { AdminConfig.ADMIN_EMAIL },
                            isBusy = isBusy,
                            onRecordException = onRecordQaException
                        )
                        else -> AdminExecutiveOverviewSection(
                            state = uiState,
                            isBusy = isBusy,
                            onPublishNotice = onPublishNotice,
                            onNavigateTab = { navigateToTabOrRoute(it) },
                            onOpenApHifHub = onOpenApHifHub
                        )
                    }
                }
            }
        }

        previewMotivation?.let { doc ->
            MotivationPopupOverlay(
                motivation = doc,
                isPreview = true,
                onDismiss = { previewMotivation = null }
            )
        }
    }
}


@Composable
private fun AdminGlobalRulesTabContent(
    lang: String,
    config: GlobalAppConfigDoc,
    isBusy: Boolean,
    onPublishNotice: (GlobalAppConfigDoc, String, String, Boolean) -> Unit,
    onAddGlobalRule: (GlobalAppConfigDoc, String, Boolean) -> Unit,
    onRemoveGlobalRule: (GlobalAppConfigDoc, String, Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var inputPattern by remember { mutableStateOf("") }
    var ruleSearch by remember { mutableStateOf("") }
    var isDomain by remember { mutableStateOf(true) }

    // Module 08: Full Global Notice & Alerts editor
    var noticeTitle by remember(config.noticeTitle) { mutableStateOf(config.noticeTitle) }
    var noticeMsg by remember(config.noticeMessage) { mutableStateOf(config.noticeMessage) }
    var noticeActive by remember(config.noticeActive) { mutableStateOf(config.noticeActive) }

    val filteredDomains = remember(config.globalBlockedDomains, ruleSearch) {
        val q = ruleSearch.trim().lowercase()
        if (q.isEmpty()) config.globalBlockedDomains else config.globalBlockedDomains.filter { it.lowercase().contains(q) }
    }
    val filteredKeywords = remember(config.globalBlockedKeywords, ruleSearch) {
        val q = ruleSearch.trim().lowercase()
        if (q.isEmpty()) config.globalBlockedKeywords else config.globalBlockedKeywords.filter { it.lowercase().contains(q) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Module 08: Global Notice & Alerts Publisher
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, if (noticeActive) AmberGold.copy(alpha = 0.55f) else cs.outlineVariant)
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "08 • Global Notice & Alerts",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface
                            )
                            Text(
                                text = if (noticeActive) "Live banner shown to all users" else "Banner hidden",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (noticeActive) AmberGold else cs.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = noticeActive,
                            onCheckedChange = { noticeActive = it },
                            modifier = Modifier.testTag("admin_rules_notice_switch")
                        )
                    }
                    OutlinedTextField(
                        value = noticeTitle,
                        onValueChange = { if (it.length <= 100) noticeTitle = it },
                        label = { Text("Announcement Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noticeMsg,
                        onValueChange = { if (it.length <= 600) noticeMsg = it },
                        label = { Text("Announcement Message") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = !isBusy,
                            onClick = { onPublishNotice(config, noticeTitle, noticeMsg, noticeActive) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("admin_rules_publish_notice_btn")
                        ) {
                            Text("Save & Publish")
                        }
                        if (config.noticeActive || config.noticeMessage.isNotBlank()) {
                            OutlinedButton(
                                enabled = !isBusy,
                                onClick = {
                                    noticeTitle = ""
                                    noticeMsg = ""
                                    noticeActive = false
                                    onPublishNotice(config, "", "", false)
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Clear")
                            }
                        }
                    }
                }
            }
        }

        // Module 09: Global Protection Rules
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = cs.surface,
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
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = GuardGreen)
                        Text(
                            text = "09 • Push Global Website / Keyword Block",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isDomain,
                            onClick = { isDomain = true },
                            label = { Text("Website Domain") }
                        )
                        FilterChip(
                            selected = !isDomain,
                            onClick = { isDomain = false },
                            label = { Text("Blocked Keyword") }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = inputPattern,
                            onValueChange = { if (it.length <= 120) inputPattern = it },
                            placeholder = {
                                Text(if (isDomain) "e.g., badsite.com" else "e.g., gambling")
                            },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_global_rule_input")
                        )
                        Button(
                            enabled = !isBusy && inputPattern.trim().length >= 2,
                            onClick = {
                                onAddGlobalRule(config, inputPattern, isDomain)
                                inputPattern = ""
                            },
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("admin_add_global_rule_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add Rule")
                        }
                    }

                    Text("QUICK PRESETS", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val presets = if (isDomain) {
                            listOf("1xbet.com", "bet365.com", "melbet.com", "betwinner.com")
                        } else {
                            listOf("gambling", "casino", "betting", "slot game", "nsfw")
                        }
                        presets.forEach { preset ->
                            FilterChip(
                                selected = false,
                                enabled = !isBusy,
                                onClick = { onAddGlobalRule(config, preset, isDomain) },
                                label = { Text("+ $preset") }
                            )
                        }
                    }

                    Text(
                        text = "All active apps sync these rules automatically in Protection & Private DNS guard.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = ruleSearch,
                onValueChange = { ruleSearch = it },
                placeholder = { Text("Search blocked domains or keywords...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Text(
                text = "GLOBAL BLOCKED DOMAINS (${filteredDomains.size}/${config.globalBlockedDomains.size})",
                style = MaterialTheme.typography.labelMedium,
                color = GuardGreen
            )
        }
        if (filteredDomains.isEmpty()) {
            item {
                Text(
                    text = if (ruleSearch.isBlank()) "No global blocked websites yet." else "No matching domains.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        } else {
            items(filteredDomains, key = { "dom_$it" }) { domain ->
                GlobalRuleItemRow(
                    label = domain,
                    badge = "DOMAIN",
                    badgeColor = GuardGreen,
                    isBusy = isBusy,
                    onDelete = { onRemoveGlobalRule(config, domain, true) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "GLOBAL BLOCKED KEYWORDS (${filteredKeywords.size}/${config.globalBlockedKeywords.size})",
                style = MaterialTheme.typography.labelMedium,
                color = NeonPurple
            )
        }
        if (filteredKeywords.isEmpty()) {
            item {
                Text(
                    text = if (ruleSearch.isBlank()) "No global blocked keywords yet." else "No matching keywords.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        } else {
            items(filteredKeywords, key = { "kw_$it" }) { keyword ->
                GlobalRuleItemRow(
                    label = keyword,
                    badge = "KEYWORD",
                    badgeColor = NeonPurple,
                    isBusy = isBusy,
                    onDelete = { onRemoveGlobalRule(config, keyword, false) }
                )
            }
        }
    }
}

@Composable
private fun GlobalRuleItemRow(
    label: String,
    badge: String,
    badgeColor: androidx.compose.ui.graphics.Color,
    isBusy: Boolean,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceVariant,
        border = BorderStroke(1.dp, cs.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = badgeColor, modifier = Modifier.size(16.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurface
                )
                StatusPill(text = badge, color = badgeColor)
            }
            IconButton(
                enabled = !isBusy,
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = AlertRed)
            }
        }
    }
}

