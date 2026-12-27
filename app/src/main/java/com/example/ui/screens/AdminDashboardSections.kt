package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.PaymentRequestDoc
import com.example.data.remote.SubscriptionTier
import com.example.data.remote.SupportTicketDoc
import com.example.data.remote.UserGuardProfile
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberGold
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PureWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun AdminKpiTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    bgTint: Color,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = cs.onSurface
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private enum class UserFilterOption { ALL, PRO, FREE, SUSPENDED, ONBOARDED }

@Composable
internal fun AdminUsersTabContent(
    lang: String,
    users: List<UserGuardProfile>,
    supportTickets: List<SupportTicketDoc> = emptyList(),
    paymentRequests: List<PaymentRequestDoc> = emptyList(),
    isBusy: Boolean,
    onUpdateEntitlement: (
        targetUserId: String,
        isPremium: Boolean,
        tier: SubscriptionTier,
        expiresAtMillis: Long,
        accountSuspended: Boolean,
        adminNote: String,
        onDone: () -> Unit
    ) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var searchQuery by remember { mutableStateOf("") }
    var filterOption by remember { mutableStateOf(UserFilterOption.ALL) }
    var countryFilter by remember { mutableStateOf("ALL") }
    var langFilter by remember { mutableStateOf("ALL") }
    var editingUser by remember { mutableStateOf<UserGuardProfile?>(null) }

    val availableCountries = remember(users) {
        listOf("ALL") + users.map { it.countryCode.ifBlank { "UNSET" }.uppercase() }.distinct().sorted()
    }
    val now = System.currentTimeMillis()
    val filteredUsers = remember(users, searchQuery, filterOption, countryFilter, langFilter) {
        val q = searchQuery.trim().lowercase()
        users.filter { user ->
            val matchesQuery = q.isEmpty() ||
                user.displayName.lowercase().contains(q) ||
                user.email.lowercase().contains(q) ||
                user.userId.lowercase().contains(q) ||
                user.studyGroup.lowercase().contains(q) ||
                user.countryCode.lowercase().contains(q)
            val isPro = user.hasActivePremium(now)
            val matchesFilter = when (filterOption) {
                UserFilterOption.ALL -> true
                UserFilterOption.PRO -> isPro && !user.accountSuspended
                UserFilterOption.FREE -> !isPro && !user.accountSuspended
                UserFilterOption.SUSPENDED -> user.accountSuspended
                UserFilterOption.ONBOARDED -> user.onboardingCompleted
            }
            val matchesCountry = countryFilter == "ALL" ||
                user.countryCode.ifBlank { "UNSET" }.equals(countryFilter, ignoreCase = true)
            val matchesLang = langFilter == "ALL" ||
                user.language.ifBlank { "en" }.equals(langFilter, ignoreCase = true)
            matchesQuery && matchesFilter && matchesCountry && matchesLang
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search name, email, UID, group or country...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_user_search_field")
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterOption == UserFilterOption.ALL,
                    onClick = { filterOption = UserFilterOption.ALL },
                    label = { Text("All (${users.size})") }
                )
                FilterChip(
                    selected = filterOption == UserFilterOption.PRO,
                    onClick = { filterOption = UserFilterOption.PRO },
                    label = { Text("Pro (${users.count { it.hasActivePremium(now) && !it.accountSuspended }})") }
                )
                FilterChip(
                    selected = filterOption == UserFilterOption.FREE,
                    onClick = { filterOption = UserFilterOption.FREE },
                    label = { Text("Free (${users.count { !it.hasActivePremium(now) && !it.accountSuspended }})") }
                )
                FilterChip(
                    selected = filterOption == UserFilterOption.SUSPENDED,
                    onClick = { filterOption = UserFilterOption.SUSPENDED },
                    label = { Text("Suspended (${users.count { it.accountSuspended }})") }
                )
                FilterChip(
                    selected = filterOption == UserFilterOption.ONBOARDED,
                    onClick = { filterOption = UserFilterOption.ONBOARDED },
                    label = { Text("Onboarded (${users.count { it.onboardingCompleted }})") }
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("ALL" to "Any Lang", "bn" to "BN", "en" to "EN").forEach { (code, lbl) ->
                    FilterChip(
                        selected = langFilter == code,
                        onClick = { langFilter = code },
                        label = { Text(lbl) }
                    )
                }
                availableCountries.take(8).forEach { cc ->
                    FilterChip(
                        selected = countryFilter == cc,
                        onClick = { countryFilter = cc },
                        label = { Text(if (cc == "ALL") "Any Country" else cc) }
                    )
                }
            }
        }

        if (filteredUsers.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceVariant,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = cs.onSurfaceVariant)
                        Text(
                            text = "No matching user accounts",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredUsers, key = { it.userId.ifBlank { it.id } }) { user ->
                val activePro = user.hasActivePremium(now)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { editingUser = user }
                        .testTag("admin_user_card_${user.userId}"),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surface,
                    border = BorderStroke(
                        1.dp,
                        when {
                            user.accountSuspended -> AlertRed.copy(alpha = 0.55f)
                            activePro -> GuardGreen.copy(alpha = 0.5f)
                            else -> cs.outlineVariant
                        }
                    ),
                    shadowElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.displayName.ifBlank { "Attar Prohori User" },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = user.email.ifBlank { "UID: ${user.userId.take(16)}..." },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (user.accountSuspended) {
                                    StatusPill(text = "SUSPENDED", color = AlertRed)
                                } else {
                                    StatusPill(
                                        text = if (activePro) user.subscriptionTier else "FREE",
                                        color = if (activePro) GuardGreen else cs.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { editingUser = user },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Manage User Plan",
                                        tint = NeonBlue
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(text = "${user.countryCode.ifBlank { "BD" }} • ${user.language.uppercase()}", color = NeonBlue)
                            StatusPill(text = user.religion.ifBlank { "OTHER" }, color = NeonPurple)
                            Text(
                                text = "Streak ${user.dailyChallengeStreak}d",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberGold
                            )
                            Text(
                                text = if (user.protectionEnabled) "Shield ON" else "Shield OFF",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (user.protectionEnabled) GuardGreen else AlertRed
                            )
                            if (user.reelsBlockEnabled) {
                                Text(
                                    text = "Reels Block",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GuardGreen
                                )
                            }
                        }

                        if (activePro && user.subscriptionExpiresAtMillis > 0L) {
                            Text(
                                text = "Valid until: ${formatAdminDate(user.subscriptionExpiresAtMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = GuardGreen
                            )
                        }
                        if (user.adminNote.isNotBlank()) {
                            Text(
                                text = "Note: ${user.adminNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    editingUser?.let { target ->
        val uid = target.userId.ifBlank { target.id }
        val userTickets = remember(supportTickets, uid) { supportTickets.filter { it.userId == uid } }
        val userPayments = remember(paymentRequests, uid) { paymentRequests.filter { it.userId == uid } }
        UserEntitlementDialog(
            lang = lang,
            user = target,
            userTickets = userTickets,
            userPayments = userPayments,
            isBusy = isBusy,
            onDismiss = { editingUser = null },
            onSave = { isPrem, tier, expMs, suspended, note ->
                onUpdateEntitlement(uid, isPrem, tier, expMs, suspended, note) {
                    editingUser = null
                }
            }
        )
    }
}

@Composable
private fun UserEntitlementDialog(
    lang: String,
    user: UserGuardProfile,
    userTickets: List<SupportTicketDoc>,
    userPayments: List<PaymentRequestDoc>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        isPremium: Boolean,
        tier: SubscriptionTier,
        expiresAtMillis: Long,
        accountSuspended: Boolean,
        adminNote: String
    ) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val clipboard = LocalClipboardManager.current
    var isPremium by remember(user.userId) { mutableStateOf(user.isPremium) }
    var selectedTier by remember(user.userId) {
        mutableStateOf(SubscriptionTier.fromCode(user.subscriptionTier))
    }
    var expiresAtMillis by remember(user.userId) { mutableLongStateOf(user.subscriptionExpiresAtMillis) }
    var suspended by remember(user.userId) { mutableStateOf(user.accountSuspended) }
    var adminNote by remember(user.userId) { mutableStateOf(user.adminNote) }
    var copiedMsg by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = user.displayName.ifBlank { "Manage User" },
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = user.email.ifBlank { user.userId },
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Full Profile Summary & Export Helper
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = cs.surfaceVariant
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("UID: ${user.userId}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = cs.onSurface)
                        Text(
                            "Country: ${user.countryName.ifBlank { user.countryCode }} • Lang: ${user.language.uppercase()} • Religion: ${user.religion}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Text(
                            "Study Group: ${user.studyGroup} • Streak: ${user.dailyChallengeStreak}d • Onboarded: ${if (user.onboardingCompleted) "Yes" else "No"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Text(
                            "Shield: ${if (user.protectionEnabled) "ON" else "OFF"} • Blur: ${if (user.adultBlurEnabled) "ON" else "OFF"} • Reels: ${if (user.reelsBlockEnabled) "ON" else "OFF"} • AntiTamper: ${if (user.antiTamperEnabled) "ON" else "OFF"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = GuardGreen
                        )
                        if (user.activeLicenseCode.isNotBlank()) {
                            Text("License: ${user.activeLicenseCode}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = NeonPurple)
                        }
                        val joined = user.createdAt?.toDate()?.time ?: 0L
                        val seen = user.updatedAt?.toDate()?.time ?: 0L
                        if (joined > 0L || seen > 0L) {
                            Text(
                                "Joined: ${if (joined > 0L) formatAdminDate(joined) else "-"} • Active: ${if (seen > 0L) formatAdminDate(seen) else "-"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = {
                                    val summary = buildString {
                                        appendLine("UID: ${user.userId}")
                                        appendLine("Name: ${user.displayName}")
                                        appendLine("Email: ${user.email}")
                                        appendLine("Country: ${user.countryName} (${user.countryCode})")
                                        appendLine("Language: ${user.language}")
                                        appendLine("Religion: ${user.religion}")
                                        appendLine("StudyGroup: ${user.studyGroup}")
                                        appendLine("Tier: ${user.subscriptionTier} (Premium=${user.isPremium})")
                                        appendLine("Suspended: ${user.accountSuspended}")
                                        appendLine("Tickets: ${userTickets.size} | Payments: ${userPayments.size}")
                                    }
                                    clipboard.setText(AnnotatedString(summary))
                                    copiedMsg = true
                                }
                            ) {
                                Text(if (copiedMsg) "Copied Summary" else "Copy Export Summary")
                            }
                        }
                    }
                }

                // Live Support & Payment History for this User
                if (userTickets.isNotEmpty() || userPayments.isNotEmpty()) {
                    Text(
                        "History: ${userPayments.size} payment(s) • ${userTickets.size} ticket(s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonBlue
                    )
                    userPayments.take(2).forEach { p ->
                        Text("• ${p.method} ${p.trxId} (BDT ${p.amountBdt}) — ${p.status}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                    userTickets.take(2).forEach { t ->
                        Text("• [${t.status}] ${t.subject}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                HorizontalDivider(color = cs.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Premium Access (Pro)", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                        Text(
                            if (isPremium) "Pro Active" else "Free Account",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isPremium) GuardGreen else cs.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isPremium,
                        onCheckedChange = { checked ->
                            isPremium = checked
                            if (checked && selectedTier == SubscriptionTier.FREE) {
                                selectedTier = SubscriptionTier.MONTHLY
                                expiresAtMillis = System.currentTimeMillis() + 30L * 24L * 3600_000L
                            } else if (!checked) {
                                selectedTier = SubscriptionTier.FREE
                                expiresAtMillis = 0L
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = GuardGreen),
                        modifier = Modifier.testTag("admin_dialog_premium_switch")
                    )
                }

                if (isPremium) {
                    Text("Plan & Duration", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedTier == SubscriptionTier.MONTHLY,
                            onClick = {
                                selectedTier = SubscriptionTier.MONTHLY
                                expiresAtMillis = System.currentTimeMillis() + 30L * 24L * 3600_000L
                            },
                            label = { Text("30d Monthly") }
                        )
                        FilterChip(
                            selected = selectedTier == SubscriptionTier.YEARLY,
                            onClick = {
                                selectedTier = SubscriptionTier.YEARLY
                                expiresAtMillis = System.currentTimeMillis() + 365L * 24L * 3600_000L
                            },
                            label = { Text("1y Yearly") }
                        )
                        FilterChip(
                            selected = selectedTier == SubscriptionTier.LIFETIME,
                            onClick = {
                                selectedTier = SubscriptionTier.LIFETIME
                                expiresAtMillis = 0L
                            },
                            label = { Text("Lifetime") }
                        )
                    }
                    if (selectedTier != SubscriptionTier.LIFETIME) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(30 to "+30d", 90 to "+90d", 365 to "+1y").forEach { (days, lbl) ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val base = maxOf(expiresAtMillis, System.currentTimeMillis())
                                        expiresAtMillis = base + days * 24L * 3600_000L
                                    },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                    }
                    Text(
                        text = if (selectedTier == SubscriptionTier.LIFETIME || expiresAtMillis == 0L) {
                            "Expiry: Never (Lifetime)"
                        } else {
                            "Expires: ${formatAdminDate(expiresAtMillis)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = GuardGreen
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Suspend / Deactivate Account", style = MaterialTheme.typography.titleSmall, color = AlertRed)
                        Text("Blocks Pro feature access for this account", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    Switch(
                        checked = suspended,
                        onCheckedChange = { suspended = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = AlertRed),
                        modifier = Modifier.testTag("admin_dialog_suspend_switch")
                    )
                }

                OutlinedTextField(
                    value = adminNote,
                    onValueChange = { if (it.length <= 300) adminNote = it },
                    label = { Text("Admin Note / Payment Ref") },
                    placeholder = { Text("e.g., bKash TxID, School batch...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = { onSave(isPremium, selectedTier, expiresAtMillis, suspended, adminNote) },
                modifier = Modifier.testTag("admin_dialog_save_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

internal fun formatAdminDate(millis: Long): String {
    if (millis <= 0L) return "Lifetime"
    return SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(millis))
}
