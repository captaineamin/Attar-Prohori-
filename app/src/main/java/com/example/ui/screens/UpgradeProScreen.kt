package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.GuardSettingsState
import com.example.data.remote.PaymentMethod
import com.example.data.remote.PaymentRequestDoc
import com.example.data.remote.PaymentRequestStatus
import com.example.data.remote.SubscriptionTier
import com.example.ui.BillingRequestsUiState
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlarmCardBg
import com.example.ui.theme.AlarmCardBorder
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedSoft
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldSoft
import com.example.ui.theme.BlockCardBg
import com.example.ui.theme.BorderLight
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MathCardBg
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.NeonPurpleSoft
import com.example.ui.theme.ProtectionCardBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite

@Composable
fun UpgradeProScreen(
    settings: GuardSettingsState,
    requestsState: BillingRequestsUiState,
    isBusy: Boolean,
    statusMessage: String?,
    promptedFeature: String? = null,
    isAdmin: Boolean = false,
    onDismissStatus: () -> Unit,
    onSubmitPayment: (
        planTier: SubscriptionTier,
        amountBdt: Int,
        method: PaymentMethod,
        senderNumber: String,
        trxId: String,
        note: String,
        onDone: () -> Unit
    ) -> Unit,
    onRedeemCode: (rawCode: String, onDone: () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val clipboard = LocalClipboardManager.current
    val hasActivePro = settings.hasActivePro() || isAdmin

    var modeIndex by remember { mutableIntStateOf(0) } // 0 = bKash/Nagad, 1 = License Code
    var selectedTier by remember { mutableStateOf(SubscriptionTier.YEARLY) }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.BKASH) }
    var senderNumber by remember { mutableStateOf("") }
    var trxId by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var licenseInput by remember { mutableStateOf("") }
    var copiedBanner by remember { mutableStateOf<String?>(null) }

    val selectedAmountBdt = when (selectedTier) {
        SubscriptionTier.MONTHLY -> settings.monthlyPriceBdt
        SubscriptionTier.YEARLY -> settings.yearlyPriceBdt
        SubscriptionTier.LIFETIME -> settings.lifetimePriceBdt
        SubscriptionTier.FREE -> settings.monthlyPriceBdt
    }

    val activeMerchantNumber = when (selectedMethod) {
        PaymentMethod.BKASH -> settings.bkashNumber.trim()
        PaymentMethod.NAGAD -> settings.nagadNumber.trim()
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
            // Top Header
            Surface(
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderLight)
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
                                onClick = onBack,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("upgrade_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = InkPrimary
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text(
                                    text = "Attar Prohori Pro",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = InkPrimary
                                )
                                Text(
                                    text = "Full Protection, Smart Alarm, Focus Sanctuary, Study Lock & Prayer Silence",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                        StatusPill(
                            text = when {
                                settings.accountSuspended && !isAdmin -> "SUSPENDED"
                                hasActivePro -> "PRO"
                                else -> "FREE"
                            },
                            color = when {
                                settings.accountSuspended && !isAdmin -> AlertRedSoft
                                hasActivePro -> GuardGreenSoft
                                else -> NeonBlueSoft
                            }
                        )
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
                    color = ProtectionCardBg,
                    border = BorderStroke(1.dp, GuardGreenSoft.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissStatus, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = InkSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!promptedFeature.isNullOrBlank() && !hasActivePro) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = BlockCardBg,
                            border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = AmberGoldSoft)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$promptedFeature is a Pro Feature",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "Upgrade via bKash/Nagad or redeem a school/individual license code to unlock immediately.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Current Plan + Free vs Pro Comparison Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        border = BorderStroke(
                            1.dp,
                            if (hasActivePro) GuardGreenSoft.copy(alpha = 0.5f) else AlarmCardBorder
                        ),
                        shadowElevation = 1.dp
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (hasActivePro) Icons.Rounded.VerifiedUser else Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (hasActivePro) GuardGreenSoft else NeonPurpleSoft
                                    )
                                    Text(
                                        text = when {
                                            isAdmin -> "Owner Unlimited Access"
                                            hasActivePro -> "${settings.subscriptionTier} Pro Active"
                                            settings.isPremium && settings.subscriptionExpiresAtMillis > 0L -> "Pro Plan Expired"
                                            else -> "Free Plan Active"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                }
                                if (hasActivePro && !isAdmin) {
                                    Text(
                                        text = if (settings.subscriptionExpiresAtMillis > 0L) {
                                            formatAdminDate(settings.subscriptionExpiresAtMillis)
                                        } else {
                                            "Lifetime"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = GuardGreenSoft
                                    )
                                }
                            }

                            if (settings.activeLicenseCode.isNotBlank()) {
                                Text(
                                    text = "License Key: ${settings.activeLicenseCode}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                    color = NeonBlueSoft
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MathCardBg.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Included in Pro:",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = NeonPurpleSoft
                                    )
                                    ProBenefitLine("Safe Web Shield, Private DNS (AdGuard Family), Allowlist & Uninstall Lock")
                                    ProBenefitLine("Smart Alarm (optional Math/QR), App Block & Per-Platform Short-Video Guard")
                                    ProBenefitLine("Focus Sanctuary Soundscapes, Auto-Silent Prayer Times & Study Lock")
                                }
                            }

                            Text(
                                text = "All Attar Prohori features unlock immediately upon bKash/Nagad verification or a valid License Code.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                }

                // Mode Switcher: bKash/Nagad vs License Code
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterChip(
                            selected = modeIndex == 0,
                            onClick = { modeIndex = 0 },
                            label = { Text("Pay via bKash / Nagad") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("upgrade_mode_payment")
                        )
                        FilterChip(
                            selected = modeIndex == 1,
                            onClick = { modeIndex = 1 },
                            leadingIcon = {
                                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("License / School Key") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("upgrade_mode_license")
                        )
                    }
                }

                if (modeIndex == 0) {
                    // Plan Tier Cards
                    item {
                        Text(
                            text = "1. SELECT A PRO PLAN",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonBlueSoft
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PlanChoiceCard(
                                title = "Monthly Pro",
                                subtitle = "30 days full Pro access",
                                priceText = "৳${settings.monthlyPriceBdt}",
                                badge = "FLEXIBLE",
                                selected = selectedTier == SubscriptionTier.MONTHLY,
                                onClick = { selectedTier = SubscriptionTier.MONTHLY },
                                testTag = "plan_monthly"
                            )
                            PlanChoiceCard(
                                title = "Yearly Pro",
                                subtitle = "365 days • Ideal for exam year",
                                priceText = "৳${settings.yearlyPriceBdt}",
                                badge = "BEST VALUE",
                                selected = selectedTier == SubscriptionTier.YEARLY,
                                onClick = { selectedTier = SubscriptionTier.YEARLY },
                                testTag = "plan_yearly"
                            )
                            PlanChoiceCard(
                                title = "Lifetime Pro",
                                subtitle = "One-time payment • Never expires",
                                priceText = "৳${settings.lifetimePriceBdt}",
                                badge = "ONE-TIME",
                                selected = selectedTier == SubscriptionTier.LIFETIME,
                                onClick = { selectedTier = SubscriptionTier.LIFETIME },
                                testTag = "plan_lifetime"
                            )
                        }
                    }

                    // Send Money Instructions & Form
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = SurfaceCard,
                            border = BorderStroke(1.dp, BorderLight)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "2. SEND ৳$selectedAmountBdt & SUBMIT TRXID",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = InkPrimary
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    FilterChip(
                                        selected = selectedMethod == PaymentMethod.BKASH,
                                        onClick = { selectedMethod = PaymentMethod.BKASH },
                                        label = { Text("bKash") },
                                        modifier = Modifier.testTag("method_bkash_chip")
                                    )
                                    FilterChip(
                                        selected = selectedMethod == PaymentMethod.NAGAD,
                                        onClick = { selectedMethod = PaymentMethod.NAGAD },
                                        label = { Text("Nagad") },
                                        modifier = Modifier.testTag("method_nagad_chip")
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = AlarmCardBg,
                                    border = BorderStroke(1.dp, AlarmCardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${selectedMethod.label} Send Money Number",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = InkSecondary
                                            )
                                            Text(
                                                text = activeMerchantNumber.ifBlank {
                                                    "Not set yet — contact owner below"
                                                },
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = if (activeMerchantNumber.isNotBlank()) MonoFontFamily else null,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = InkPrimary
                                            )
                                        }
                                        if (activeMerchantNumber.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(activeMerchantNumber))
                                                    copiedBanner = "${selectedMethod.label} number copied!"
                                                },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("copy_merchant_number_button")
                                            ) {
                                                Text("Copy")
                                            }
                                        }
                                    }
                                }

                                if (copiedBanner != null) {
                                    Text(
                                        text = copiedBanner.orEmpty(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = GuardGreenSoft
                                    )
                                }

                                OutlinedTextField(
                                    value = senderNumber,
                                    onValueChange = { if (it.length <= 24) senderNumber = it },
                                    label = { Text("Your bKash / Nagad Number") },
                                    placeholder = { Text("01XXXXXXXXX") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("upgrade_sender_input")
                                )

                                OutlinedTextField(
                                    value = trxId,
                                    onValueChange = { if (it.length <= 36) trxId = it.uppercase() },
                                    label = { Text("Transaction ID (TrxID)") },
                                    placeholder = { Text("e.g., BGD7K92LMQ") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("upgrade_trx_input")
                                )

                                OutlinedTextField(
                                    value = note,
                                    onValueChange = { if (it.length <= 160) note = it },
                                    label = { Text("Optional Note / Class") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("upgrade_note_input")
                                )

                                val canSubmit = !isBusy &&
                                    senderNumber.trim().length >= 4 &&
                                    trxId.trim().length >= 4 &&
                                    selectedAmountBdt > 0

                                Button(
                                    enabled = canSubmit,
                                    onClick = {
                                        onSubmitPayment(
                                            selectedTier,
                                            selectedAmountBdt,
                                            selectedMethod,
                                            senderNumber,
                                            trxId,
                                            note
                                        ) {
                                            senderNumber = ""
                                            trxId = ""
                                            note = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GuardGreen),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("upgrade_submit_payment_button")
                                ) {
                                    Text(
                                        text = "Submit Verification (৳$selectedAmountBdt)",
                                        color = PureWhite
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // License Code Redemption Card (Individuals & Schools / Coaching)
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = SurfaceCard,
                            border = BorderStroke(1.dp, BorderLight)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.School, contentDescription = null, tint = NeonPurpleSoft)
                                    Text(
                                        text = "Redeem Individual or School/Coaching Key",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                }
                                Text(
                                    text = "Received a license key from your school, madrasa, coaching center, or direct purchase? Enter it below for instant Pro activation.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )

                                OutlinedTextField(
                                    value = licenseInput,
                                    onValueChange = { if (it.length <= 40) licenseInput = it.uppercase() },
                                    label = { Text("License Key") },
                                    placeholder = { Text("AT-XXXX-XXXX") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("upgrade_license_input")
                                )

                                Button(
                                    enabled = !isBusy && licenseInput.trim().length >= 4,
                                    onClick = {
                                        onRedeemCode(licenseInput) {
                                            licenseInput = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurpleSoft),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("upgrade_redeem_button")
                                ) {
                                    Icon(Icons.Rounded.Key, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Activate Pro License",
                                        color = PureWhite
                                    )
                                }
                            }
                        }
                    }
                }

                // My Submitted Payment Requests
                item {
                    Text(
                        text = "MY PAYMENT REQUESTS",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSecondary
                    )
                }

                when (requestsState) {
                    BillingRequestsUiState.Loading -> {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Loading payment history...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                    }

                    is BillingRequestsUiState.Error -> {
                        item {
                            Text(
                                text = requestsState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = AlertRedSoft
                            )
                        }
                    }

                    is BillingRequestsUiState.Ready -> {
                        if (requestsState.requests.isEmpty()) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = SurfaceSoft,
                                    border = BorderStroke(1.dp, BorderLight)
                                ) {
                                    Text(
                                        text = "No payment verification requests submitted yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        } else {
                            items(requestsState.requests, key = { it.id }) { req ->
                                MyPaymentRequestCard(req = req)
                            }
                        }
                    }
                }

                // Support & Bulk School Licensing Footer
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceSoft,
                        border = BorderStroke(1.dp, BorderLight)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = GuardGreenSoft)
                                Column {
                                    Text(
                                        text = "Support & School Bulk Licensing",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = settings.supportContact,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                }
                            }
                            TextButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(settings.supportContact))
                                    copiedBanner = "Support contact copied!"
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Copy")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProBenefitLine(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = GuardGreenSoft,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = InkPrimary
        )
    }
}

@Composable
private fun PlanChoiceCard(
    title: String,
    subtitle: String,
    priceText: String,
    badge: String?,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) AlarmCardBg else SurfaceCard,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) NeonBlueSoft else BorderLight
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary
                    )
                    if (badge != null) {
                        StatusPill(text = badge, color = GuardGreenSoft)
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
            Text(
                text = priceText,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (selected) NeonBlueSoft else InkPrimary
            )
        }
    }
}

@Composable
private fun MyPaymentRequestCard(req: PaymentRequestDoc) {
    val statusColor = when (PaymentRequestStatus.fromCode(req.status)) {
        PaymentRequestStatus.APPROVED -> GuardGreenSoft
        PaymentRequestStatus.REJECTED -> AlertRedSoft
        PaymentRequestStatus.PENDING -> AmberGoldSoft
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${req.method} • ${req.trxId}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = InkPrimary
                )
                StatusPill(text = req.status, color = statusColor)
            }
            Text(
                text = "${req.planTier} • ৳${req.amountBdt} • From ${req.senderNumber}",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
            if (req.adminFeedback.isNotBlank()) {
                Text(
                    text = req.adminFeedback,
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor
                )
            }
        }
    }
}
