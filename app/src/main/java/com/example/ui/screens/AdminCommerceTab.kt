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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.remote.GlobalAppConfigDoc
import com.example.data.remote.LicenseCodeDoc
import com.example.data.remote.PaymentRequestDoc
import com.example.data.remote.PaymentRequestStatus
import com.example.data.remote.SubscriptionTier
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberGold
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.PureWhite

@Composable
internal fun AdminCommerceTabContent(
    lang: String,
    globalConfig: GlobalAppConfigDoc,
    paymentRequests: List<PaymentRequestDoc>,
    licenseCodes: List<LicenseCodeDoc>,
    isBusy: Boolean,
    onApprovePayment: (PaymentRequestDoc, String) -> Unit,
    onRejectPayment: (String, String) -> Unit,
    onCreateLicenseCode: (
        rawCode: String,
        tier: SubscriptionTier,
        durationDays: Int,
        maxUses: Int,
        buyerLabel: String,
        onCreated: (String) -> Unit
    ) -> Unit,
    onToggleLicenseActive: (String, Boolean) -> Unit,
    onDeleteLicenseCode: (String) -> Unit,
    onSaveCommerceConfig: (GlobalAppConfigDoc, Int, Int, Int, String, String, String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val clipboard = LocalClipboardManager.current

    var payFilter by remember { mutableStateOf("PENDING") }
    var paySearch by remember { mutableStateOf("") }
    var licenseFilter by remember { mutableStateOf("ALL") }
    var licenseSearch by remember { mutableStateOf("") }
    var copiedKey by remember { mutableStateOf<String?>(null) }

    var approveTarget by remember { mutableStateOf<PaymentRequestDoc?>(null) }
    var rejectTarget by remember { mutableStateOf<PaymentRequestDoc?>(null) }
    var actionFeedback by remember { mutableStateOf("") }
    var deleteCodeTarget by remember { mutableStateOf<String?>(null) }

    // License generator state
    var licenseTier by remember { mutableStateOf(SubscriptionTier.YEARLY) }
    var durationDaysInput by remember { mutableStateOf("365") }
    var maxUsesInput by remember { mutableStateOf("1") }
    var buyerLabelInput by remember { mutableStateOf("") }
    var customCodeInput by remember { mutableStateOf("") }

    // Live pricing & merchant number state
    var monthlyPriceInput by remember(globalConfig.monthlyPriceBdt) {
        mutableStateOf(globalConfig.monthlyPriceBdt.toString())
    }
    var yearlyPriceInput by remember(globalConfig.yearlyPriceBdt) {
        mutableStateOf(globalConfig.yearlyPriceBdt.toString())
    }
    var lifetimePriceInput by remember(globalConfig.lifetimePriceBdt) {
        mutableStateOf(globalConfig.lifetimePriceBdt.toString())
    }
    var bkashInput by remember(globalConfig.bkashNumber) {
        mutableStateOf(globalConfig.bkashNumber)
    }
    var nagadInput by remember(globalConfig.nagadNumber) {
        mutableStateOf(globalConfig.nagadNumber)
    }
    var supportInput by remember(globalConfig.supportContact) {
        mutableStateOf(globalConfig.supportContact)
    }

    val pendingCount = paymentRequests.count { it.status == PaymentRequestStatus.PENDING.code }
    val approvedList = paymentRequests.filter { it.status == PaymentRequestStatus.APPROVED.code }
    val rejectedCount = paymentRequests.count { it.status == PaymentRequestStatus.REJECTED.code }
    val totalRev = approvedList.sumOf { it.amountBdt.toLong() }
    val bkashRev = approvedList.filter { it.method == "BKASH" }.sumOf { it.amountBdt.toLong() }
    val nagadRev = approvedList.filter { it.method == "NAGAD" }.sumOf { it.amountBdt.toLong() }
    val totalSeats = licenseCodes.sumOf { it.maxUses }
    val usedSeats = licenseCodes.sumOf { it.usedCount }

    val displayedPayments = remember(paymentRequests, payFilter, paySearch) {
        val q = paySearch.trim().lowercase()
        paymentRequests.filter { r ->
            val stOk = payFilter == "ALL" || r.status == payFilter
            val qOk = q.isEmpty() ||
                r.userName.lowercase().contains(q) ||
                r.userEmail.lowercase().contains(q) ||
                r.trxId.lowercase().contains(q) ||
                r.senderNumber.lowercase().contains(q)
            stOk && qOk
        }
    }

    val displayedLicenses = remember(licenseCodes, licenseFilter, licenseSearch) {
        val q = licenseSearch.trim().lowercase()
        licenseCodes.filter { c ->
            val stOk = when (licenseFilter) {
                "ACTIVE" -> c.active && c.usedCount < c.maxUses
                "PAUSED" -> !c.active
                "FULL" -> c.usedCount >= c.maxUses
                else -> true
            }
            val qOk = q.isEmpty() ||
                c.code.lowercase().contains(q) ||
                c.buyerLabel.lowercase().contains(q)
            stOk && qOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Revenue & Seats Summary KPI Strip
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, GuardGreen.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("APPROVED REVENUE", style = MaterialTheme.typography.labelSmall, color = GuardGreen)
                        Text("BDT $totalRev", style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.ExtraBold), color = cs.onSurface)
                        Text("bKash BDT $bkashRev • Nagad BDT $nagadRev", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("LICENSE SEATS", style = MaterialTheme.typography.labelSmall, color = NeonPurple)
                        Text("$usedSeats/$totalSeats", style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.ExtraBold), color = cs.onSurface)
                        Text("${licenseCodes.size} issued keys", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                }
            }
        }

        // Section A: Payment Requests Queue
        item {
            Text(
                text = "PAYMENT REQUESTS ($pendingCount PENDING)",
                style = MaterialTheme.typography.labelMedium,
                color = NeonBlue
            )
        }
        item {
            OutlinedTextField(
                value = paySearch,
                onValueChange = { paySearch = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search name, email, TrxID or phone...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "PENDING" to "Pending ($pendingCount)",
                    "APPROVED" to "Approved (${approvedList.size})",
                    "REJECTED" to "Rejected ($rejectedCount)",
                    "ALL" to "All (${paymentRequests.size})"
                ).forEach { (code, lbl) ->
                    FilterChip(
                        selected = payFilter == code,
                        onClick = { payFilter = code },
                        label = { Text(lbl) }
                    )
                }
            }
        }

        if (displayedPayments.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surfaceVariant,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Text(
                        text = "No payment requests in this filter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(displayedPayments, key = { "pay_${it.id}" }) { req ->
                val statusColor = when (PaymentRequestStatus.fromCode(req.status)) {
                    PaymentRequestStatus.APPROVED -> GuardGreen
                    PaymentRequestStatus.REJECTED -> AlertRed
                    PaymentRequestStatus.PENDING -> AmberGold
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = req.userName.ifBlank { "Attar Prohori User" },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface
                                )
                                Text(
                                    text = req.userEmail.ifBlank { req.userId },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            StatusPill(text = req.status, color = statusColor)
                        }

                        Text(
                            text = "${req.method} • TrxID: ${req.trxId} • BDT ${req.amountBdt} (${req.planTier})",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = cs.onSurface
                        )
                        Text(
                            text = "From: ${req.senderNumber}" + if (req.note.isNotBlank()) " • Note: ${req.note}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )

                        if (req.status == PaymentRequestStatus.PENDING.code) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    enabled = !isBusy,
                                    onClick = {
                                        actionFeedback = "Verified ${req.method} ${req.trxId}"
                                        approveTarget = req
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GuardGreen),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_approve_pay_${req.id}")
                                ) {
                                    Text("Approve & Activate", color = PureWhite)
                                }
                                OutlinedButton(
                                    enabled = !isBusy,
                                    onClick = {
                                        actionFeedback = "Could not verify TrxID. Please check and resend."
                                        rejectTarget = req
                                    },
                                    border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_reject_pay_${req.id}")
                                ) {
                                    Text("Reject", color = AlertRed)
                                }
                            }
                        } else if (req.adminFeedback.isNotBlank()) {
                            Text(
                                text = "Feedback: ${req.adminFeedback}",
                                style = MaterialTheme.typography.bodySmall,
                                color = statusColor
                            )
                        }
                    }
                }
            }
        }

        // Section B: License Code Generator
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
                        Icon(Icons.Rounded.School, contentDescription = null, tint = NeonPurple)
                        Text(
                            text = "Generate License Codes (Individual / School)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            SubscriptionTier.MONTHLY to "30",
                            SubscriptionTier.YEARLY to "365",
                            SubscriptionTier.LIFETIME to "0"
                        ).forEach { (tier, defaultDays) ->
                            FilterChip(
                                selected = licenseTier == tier,
                                onClick = {
                                    licenseTier = tier
                                    durationDaysInput = defaultDays
                                },
                                label = { Text(tier.code) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = durationDaysInput,
                            onValueChange = { if (it.length <= 4) durationDaysInput = it.filter { ch -> ch.isDigit() } },
                            enabled = licenseTier != SubscriptionTier.LIFETIME,
                            label = { Text("Days") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxUsesInput,
                            onValueChange = { if (it.length <= 4) maxUsesInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Seats (1–1000)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 10, 25, 50, 100).forEach { seats ->
                            FilterChip(
                                selected = maxUsesInput == seats.toString(),
                                onClick = { maxUsesInput = seats.toString() },
                                label = { Text("$seats") }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = buyerLabelInput,
                        onValueChange = { if (it.length <= 120) buyerLabelInput = it },
                        label = { Text("Buyer / School / Coaching Name") },
                        placeholder = { Text("e.g., Ideal High School Batch 2026") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = customCodeInput,
                        onValueChange = { if (it.length <= 40) customCodeInput = it.uppercase() },
                        label = { Text("Custom Key (blank = auto AT-XXXX-XXXX)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        enabled = !isBusy,
                        onClick = {
                            val days = if (licenseTier == SubscriptionTier.LIFETIME) 0 else (durationDaysInput.toIntOrNull() ?: 30).coerceIn(1, 3650)
                            val seats = (maxUsesInput.toIntOrNull() ?: 1).coerceIn(1, 1000)
                            onCreateLicenseCode(
                                customCodeInput,
                                licenseTier,
                                days,
                                seats,
                                buyerLabelInput
                            ) {
                                customCodeInput = ""
                                buyerLabelInput = ""
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_create_license_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create License Code")
                    }
                }
            }
        }

        // Issued Licenses Search & Filter
        item {
            Text(
                text = "ISSUED LICENSE CODES (${displayedLicenses.size}/${licenseCodes.size})",
                style = MaterialTheme.typography.labelMedium,
                color = NeonPurple
            )
        }
        item {
            OutlinedTextField(
                value = licenseSearch,
                onValueChange = { licenseSearch = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search code or buyer label...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL" to "All", "ACTIVE" to "Active", "PAUSED" to "Paused", "FULL" to "Full").forEach { (k, l) ->
                    FilterChip(selected = licenseFilter == k, onClick = { licenseFilter = k }, label = { Text(l) })
                }
            }
        }

        if (displayedLicenses.isEmpty()) {
            item {
                Text("No matching license codes.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        } else {
            items(displayedLicenses, key = { "lic_${it.code}" }) { item ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(18.dp))
                                Text(
                                    text = item.code,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = cs.onSurface
                                )
                            }
                            StatusPill(
                                text = "${item.usedCount}/${item.maxUses} SEATS",
                                color = if (item.usedCount >= item.maxUses) AmberGold else GuardGreen
                            )
                        }
                        Text(
                            text = "${item.tier} • ${if (item.durationDays <= 0) "Lifetime" else "${item.durationDays}d"}" +
                                if (item.buyerLabel.isNotBlank()) " • ${item.buyerLabel}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(item.code))
                                        copiedKey = item.code
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(if (copiedKey == item.code) "Copied!" else "Copy Key")
                                }
                                IconButton(
                                    enabled = !isBusy,
                                    onClick = { deleteCodeTarget = item.code },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Code", tint = AlertRed)
                                }
                            }
                            Switch(
                                checked = item.active,
                                enabled = !isBusy,
                                onCheckedChange = { active -> onToggleLicenseActive(item.code, active) },
                                colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = GuardGreen)
                            )
                        }
                    }
                }
            }
        }

        // Section C: Live Pricing & Merchant Numbers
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
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = GuardGreen)
                        Text(
                            text = "Live Plan Pricing & Merchant Numbers",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = monthlyPriceInput,
                            onValueChange = { if (it.length <= 6) monthlyPriceInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Monthly (BDT)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = yearlyPriceInput,
                            onValueChange = { if (it.length <= 6) yearlyPriceInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Yearly (BDT)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = lifetimePriceInput,
                            onValueChange = { if (it.length <= 7) lifetimePriceInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Lifetime (BDT)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = bkashInput,
                        onValueChange = { if (it.length <= 30) bkashInput = it },
                        label = { Text("bKash Personal / Merchant Number") },
                        placeholder = { Text("01XXXXXXXXX") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nagadInput,
                        onValueChange = { if (it.length <= 30) nagadInput = it },
                        label = { Text("Nagad Personal / Merchant Number") },
                        placeholder = { Text("01XXXXXXXXX") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = supportInput,
                        onValueChange = { if (it.length <= 120) supportInput = it },
                        label = { Text("Support Email / WhatsApp Contact") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        enabled = !isBusy,
                        onClick = {
                            onSaveCommerceConfig(
                                globalConfig,
                                (monthlyPriceInput.toIntOrNull() ?: 99).coerceIn(0, 100_000),
                                (yearlyPriceInput.toIntOrNull() ?: 799).coerceIn(0, 500_000),
                                (lifetimePriceInput.toIntOrNull() ?: 1999).coerceIn(0, 1_000_000),
                                bkashInput,
                                nagadInput,
                                supportInput
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GuardGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_save_commerce_button")
                    ) {
                        Text("Save Live Pricing & Numbers", color = PureWhite)
                    }
                }
            }
        }
    }

    approveTarget?.let { req ->
        AlertDialog(
            onDismissRequest = { approveTarget = null },
            title = { Text("Approve Payment & Unlock Pro?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${req.userName} • ${req.planTier} (BDT ${req.amountBdt})\n${req.method} TrxID: ${req.trxId}")
                    OutlinedTextField(
                        value = actionFeedback,
                        onValueChange = { if (it.length <= 240) actionFeedback = it },
                        label = { Text("Confirmation Note") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = GuardGreen),
                    onClick = {
                        onApprovePayment(req, actionFeedback)
                        approveTarget = null
                    }
                ) { Text("Activate Pro", color = PureWhite) }
            },
            dismissButton = {
                OutlinedButton(onClick = { approveTarget = null }) { Text("Cancel") }
            }
        )
    }

    rejectTarget?.let { req ->
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            icon = { Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AlertRed) },
            title = { Text("Reject Payment Request?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${req.userName} • ${req.method} ${req.trxId}")
                    OutlinedTextField(
                        value = actionFeedback,
                        onValueChange = { if (it.length <= 240) actionFeedback = it },
                        label = { Text("Reason shown to user") },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = AlertRed),
                    onClick = {
                        onRejectPayment(req.id, actionFeedback)
                        rejectTarget = null
                    }
                ) { Text("Reject", color = PureWhite) }
            },
            dismissButton = {
                OutlinedButton(onClick = { rejectTarget = null }) { Text("Cancel") }
            }
        )
    }

    deleteCodeTarget?.let { code ->
        AlertDialog(
            onDismissRequest = { deleteCodeTarget = null },
            icon = { Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AlertRed) },
            title = { Text("Delete License Code?") },
            text = { Text("Delete '$code'? Users who already redeemed it keep their current term, and remaining seats become invalid.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = AlertRed),
                    onClick = {
                        onDeleteLicenseCode(code)
                        deleteCodeTarget = null
                    }
                ) { Text("Delete", color = PureWhite) }
            },
            dismissButton = {
                OutlinedButton(onClick = { deleteCodeTarget = null }) { Text("Cancel") }
            }
        )
    }
}
