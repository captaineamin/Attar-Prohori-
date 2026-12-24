package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.AdminRepository
import com.example.data.remote.GlobalAppConfigDoc
import com.example.data.remote.LicenseCodeDoc
import com.example.data.remote.MotivationDoc
import com.example.data.remote.PaymentRequestDoc
import com.example.data.remote.PaymentRequestStatus
import com.example.data.remote.SubscriptionTier
import com.example.data.remote.UserGuardProfile
import com.example.engine.AdultFilterEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import com.example.data.remote.AdminActivityLogDoc
import com.example.data.remote.SupportTicketDoc

import com.example.security.SafeUrlValidator

data class CampaignPerformanceRow(
    val campaignName: String,
    val itemCount: Int,
    val views: Long,
    val listens: Long,
    val saves: Long,
    val dismisses: Long
)

data class AdminAnalyticsSummary(
    val totalUsers: Int = 0,
    val dauUsers: Int = 0,
    val mauUsers: Int = 0,
    val newUsers7d: Int = 0,
    val activePremiumUsers: Int = 0,
    val suspendedUsers: Int = 0,
    val onboardedUsers: Int = 0,
    val shieldEnabledUsers: Int = 0,
    val adultBlurUsers: Int = 0,
    val reelsBlockUsers: Int = 0,
    val antiTamperUsers: Int = 0,
    val avgStreak: Double = 0.0,
    val pendingPayments: Int = 0,
    val approvedPayments: Int = 0,
    val rejectedPayments: Int = 0,
    val approvedRevenueBdt: Long = 0L,
    val bkashRevenueBdt: Long = 0L,
    val nagadRevenueBdt: Long = 0L,
    val activeLicenseCodes: Int = 0,
    val totalLicenseSeats: Int = 0,
    val usedLicenseSeats: Int = 0,
    val totalMotivations: Int = 0,
    val activeMotivations: Int = 0,
    val scheduledMotivations: Int = 0,
    val expiredMotivations: Int = 0,
    val audioAssetsCount: Int = 0,
    val videoAssetsCount: Int = 0,
    val imageAssetsCount: Int = 0,
    val unsafeMediaCount: Int = 0,
    val totalContentViews: Long = 0L,
    val totalContentListens: Long = 0L,
    val totalContentSaves: Long = 0L,
    val totalContentDismisses: Long = 0L,
    val openTickets: Int = 0,
    val exportRequestsCount: Int = 0,
    val deleteRequestsCount: Int = 0,
    val countryCounts: Map<String, Int> = emptyMap(),
    val languageCounts: Map<String, Int> = emptyMap(),
    val religionCounts: Map<String, Int> = emptyMap(),
    val studyGroupCounts: Map<String, Int> = emptyMap(),
    val campaigns: List<CampaignPerformanceRow> = emptyList(),
    val streamHealth: Map<String, String> = emptyMap()
)

sealed interface AdminDashboardUiState {
    data object Loading : AdminDashboardUiState
    data class Ready(
        val analytics: AdminAnalyticsSummary,
        val users: List<UserGuardProfile>,
        val globalConfig: GlobalAppConfigDoc,
        val paymentRequests: List<PaymentRequestDoc>,
        val licenseCodes: List<LicenseCodeDoc>,
        val motivations: List<MotivationDoc> = emptyList(),
        val adminLogs: List<AdminActivityLogDoc> = emptyList(),
        val supportTickets: List<SupportTicketDoc> = emptyList(),
        val streamWarnings: List<String> = emptyList()
    ) : AdminDashboardUiState
    data class Error(val message: String) : AdminDashboardUiState
}

class AdminViewModel(
    private val adminRepo: AdminRepository
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private fun <T> safeResultFlow(flow: kotlinx.coroutines.flow.Flow<T>) = flow
        .map<T, Result<T>> { Result.success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(Result.failure(firestoreError ?: error))
        }

    private val usersStream = safeResultFlow(adminRepo.observeAllUsers())
    private val globalConfigStream = safeResultFlow(adminRepo.observeGlobalConfig())
    private val paymentsStream = safeResultFlow(adminRepo.observeAllPaymentRequests())
    private val licenseCodesStream = safeResultFlow(adminRepo.observeAllLicenseCodes())
    private val motivationsStream = safeResultFlow(adminRepo.observeAllMotivations())
    private val adminLogsStream = safeResultFlow(adminRepo.observeAdminLogs())
    private val supportTicketsStream = safeResultFlow(adminRepo.observeSupportTickets())

    private val coreStreams = combine(
        usersStream,
        globalConfigStream,
        paymentsStream,
        licenseCodesStream,
        motivationsStream
    ) { u, c, p, l, m -> arrayOf(u, c, p, l, m) }

    @Suppress("UNCHECKED_CAST")
    val dashboardState: StateFlow<AdminDashboardUiState> = combine(
        coreStreams,
        adminLogsStream,
        supportTicketsStream
    ) { core, logsRes, ticketsRes ->
        val usersRes = core[0] as Result<List<UserGuardProfile>>
        val cfgRes = core[1] as Result<GlobalAppConfigDoc?>
        val paymentsRes = core[2] as Result<List<PaymentRequestDoc>>
        val licensesRes = core[3] as Result<List<LicenseCodeDoc>>
        val motivationsRes = core[4] as Result<List<MotivationDoc>>

        // Only block the entire console when primary user/config authorization fails.
        // Secondary stream issues surface as visible warnings so all 21 modules remain usable.
        val criticalFailure = if (usersRes.isFailure && cfgRes.isFailure) {
            usersRes.exceptionOrNull() ?: cfgRes.exceptionOrNull()
        } else null
        if (criticalFailure != null) {
            AdminDashboardUiState.Error(
                criticalFailure.localizedMessage ?: "Admin data could not be loaded."
            )
        } else {
            val warnings = buildList {
                if (usersRes.isFailure) add("Users: ${usersRes.exceptionOrNull()?.localizedMessage ?: "failed"}")
                if (cfgRes.isFailure) add("Config: ${cfgRes.exceptionOrNull()?.localizedMessage ?: "failed"}")
                if (paymentsRes.isFailure) add("Payments: ${paymentsRes.exceptionOrNull()?.localizedMessage ?: "failed"}")
                if (licensesRes.isFailure) add("Licenses: ${licensesRes.exceptionOrNull()?.localizedMessage ?: "failed"}")
                if (motivationsRes.isFailure) add("Hope CMS: ${motivationsRes.exceptionOrNull()?.localizedMessage ?: "failed"}")
                if (logsRes.isFailure) add("Audit Logs: ${logsRes.exceptionOrNull()?.localizedMessage ?: "failed"}")
                if (ticketsRes.isFailure) add("Support Tickets: ${ticketsRes.exceptionOrNull()?.localizedMessage ?: "failed"}")
            }
            val now = System.currentTimeMillis()
            val dayMs = 24L * 60L * 60L * 1000L
            val users = usersRes.getOrNull().orEmpty()
            val cfg = cfgRes.getOrNull() ?: GlobalAppConfigDoc()
            val payments = paymentsRes.getOrNull().orEmpty()
            val licenses = licensesRes.getOrNull().orEmpty()
            val motivations = motivationsRes.getOrNull().orEmpty()
            val logs = logsRes.getOrNull().orEmpty()
            val tickets = ticketsRes.getOrNull().orEmpty()

            val countryCounts = users.groupingBy { it.countryCode.ifBlank { "UNSET" }.uppercase() }.eachCount()
                .entries.sortedByDescending { it.value }.associate { it.key to it.value }
            val languageCounts = users.groupingBy { it.language.ifBlank { "en" }.lowercase() }.eachCount()
                .entries.sortedByDescending { it.value }.associate { it.key to it.value }
            val religionCounts = users.groupingBy { it.religion.ifBlank { "OTHER" }.uppercase() }.eachCount()
                .entries.sortedByDescending { it.value }.associate { it.key to it.value }
            val studyGroupCounts = users.groupingBy { it.studyGroup.ifBlank { "General Focus" } }.eachCount()
                .entries.sortedByDescending { it.value }.associate { it.key to it.value }

            val approvedPaymentsList = payments.filter { it.status == PaymentRequestStatus.APPROVED.code }
            val unsafeMedia = motivations.sumOf { m ->
                var bad = 0
                if (m.imageUrl.isNotBlank() && !m.imageUrl.startsWith("data:image/") && !SafeUrlValidator.isSafeHttpsUrl(m.imageUrl)) bad++
                if (m.audioUrl.isNotBlank() && !SafeUrlValidator.isSafeHttpsUrl(m.audioUrl)) bad++
                if (m.videoUrl.isNotBlank() && !SafeUrlValidator.isSafeHttpsUrl(m.videoUrl)) bad++
                bad
            }
            val campaignRows = motivations
                .groupBy { it.campaignName.trim().ifBlank { "Unassigned" } }
                .map { (name, items) ->
                    CampaignPerformanceRow(
                        campaignName = name,
                        itemCount = items.size,
                        views = items.sumOf { it.viewCount },
                        listens = items.sumOf { it.listenCount },
                        saves = items.sumOf { it.savedCount },
                        dismisses = items.sumOf { it.dismissCount }
                    )
                }
                .sortedByDescending { it.views + it.listens + it.saves }

            val streamHealth = linkedMapOf(
                "users" to if (usersRes.isSuccess) "OK" else "WARN",
                "app_config" to if (cfgRes.isSuccess) "OK" else "WARN",
                "payment_requests" to if (paymentsRes.isSuccess) "OK" else "WARN",
                "license_codes" to if (licensesRes.isSuccess) "OK" else "WARN",
                "motivations" to if (motivationsRes.isSuccess) "OK" else "WARN",
                "support_tickets" to if (ticketsRes.isSuccess) "OK" else "WARN",
                "admin_logs" to if (logsRes.isSuccess) "OK" else "WARN"
            )

            val summary = AdminAnalyticsSummary(
                totalUsers = users.size,
                dauUsers = users.count { (it.updatedAt?.toDate()?.time ?: 0L) >= now - dayMs },
                mauUsers = users.count { (it.updatedAt?.toDate()?.time ?: 0L) >= now - 30L * dayMs },
                newUsers7d = users.count { (it.createdAt?.toDate()?.time ?: 0L) >= now - 7L * dayMs },
                activePremiumUsers = users.count { it.hasActivePremium(now) && !it.accountSuspended },
                suspendedUsers = users.count { it.accountSuspended },
                onboardedUsers = users.count { it.onboardingCompleted },
                shieldEnabledUsers = users.count { it.protectionEnabled },
                adultBlurUsers = users.count { it.adultBlurEnabled },
                reelsBlockUsers = users.count { it.reelsBlockEnabled },
                antiTamperUsers = users.count { it.antiTamperEnabled },
                avgStreak = if (users.isEmpty()) 0.0 else users.map { it.dailyChallengeStreak }.average(),
                pendingPayments = payments.count { it.status == PaymentRequestStatus.PENDING.code },
                approvedPayments = approvedPaymentsList.size,
                rejectedPayments = payments.count { it.status == PaymentRequestStatus.REJECTED.code },
                approvedRevenueBdt = approvedPaymentsList.sumOf { it.amountBdt.toLong() },
                bkashRevenueBdt = approvedPaymentsList.filter { it.method == "BKASH" }.sumOf { it.amountBdt.toLong() },
                nagadRevenueBdt = approvedPaymentsList.filter { it.method == "NAGAD" }.sumOf { it.amountBdt.toLong() },
                activeLicenseCodes = licenses.count { it.active && it.usedCount < it.maxUses },
                totalLicenseSeats = licenses.sumOf { it.maxUses },
                usedLicenseSeats = licenses.sumOf { it.usedCount },
                totalMotivations = motivations.size,
                activeMotivations = motivations.count { it.active && (it.endAtMillis == 0L || it.endAtMillis >= now) && (it.startAtMillis == 0L || it.startAtMillis <= now) },
                scheduledMotivations = motivations.count { it.active && it.startAtMillis > now },
                expiredMotivations = motivations.count { it.endAtMillis in 1 until now },
                audioAssetsCount = motivations.count { it.audioUrl.isNotBlank() },
                videoAssetsCount = motivations.count { it.videoUrl.isNotBlank() },
                imageAssetsCount = motivations.count { it.imageUrl.isNotBlank() },
                unsafeMediaCount = unsafeMedia,
                totalContentViews = motivations.sumOf { it.viewCount },
                totalContentListens = motivations.sumOf { it.listenCount },
                totalContentSaves = motivations.sumOf { it.savedCount },
                totalContentDismisses = motivations.sumOf { it.dismissCount },
                openTickets = tickets.count { it.status != "RESOLVED" },
                exportRequestsCount = tickets.count { it.category == "DATA_EXPORT" && it.status != "RESOLVED" },
                deleteRequestsCount = tickets.count { it.category == "DELETE_ACCOUNT" && it.status != "RESOLVED" },
                countryCounts = countryCounts,
                languageCounts = languageCounts,
                religionCounts = religionCounts,
                studyGroupCounts = studyGroupCounts,
                campaigns = campaignRows,
                streamHealth = streamHealth
            )

            AdminDashboardUiState.Ready(
                analytics = summary,
                users = users,
                globalConfig = cfg,
                paymentRequests = payments,
                licenseCodes = licenses,
                motivations = motivations,
                adminLogs = logs,
                supportTickets = tickets,
                streamWarnings = warnings
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AdminDashboardUiState.Loading
    )

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun updateUserEntitlement(
        targetUserId: String,
        isPremium: Boolean,
        tier: SubscriptionTier,
        expiresAtMillis: Long,
        accountSuspended: Boolean,
        adminNote: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val result = adminRepo.updateUserEntitlement(
                targetUserId = targetUserId,
                isPremium = isPremium,
                tier = tier,
                expiresAtMillis = expiresAtMillis,
                accountSuspended = accountSuspended,
                adminNote = adminNote
            )
            _isBusy.value = false
            result.onSuccess {
                _statusMessage.value = "Updated user subscription & account status."
                onSuccess()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to update user."
            }
        }
    }

    fun publishGlobalNotice(
        currentConfig: GlobalAppConfigDoc,
        title: String,
        message: String,
        active: Boolean
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val res = adminRepo.saveGlobalAppConfig(
                noticeTitle = title,
                noticeMessage = message,
                noticeActive = active,
                domains = currentConfig.globalBlockedDomains,
                keywords = currentConfig.globalBlockedKeywords,
                monthlyPriceBdt = currentConfig.monthlyPriceBdt,
                yearlyPriceBdt = currentConfig.yearlyPriceBdt,
                lifetimePriceBdt = currentConfig.lifetimePriceBdt,
                bkashNumber = currentConfig.bkashNumber,
                nagadNumber = currentConfig.nagadNumber,
                supportContact = currentConfig.supportContact
            )
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = if (active) {
                    "Global notice published to all users."
                } else {
                    "Global notice turned off."
                }
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Could not save notice."
            }
        }
    }

    fun addGlobalBlockedItem(
        currentConfig: GlobalAppConfigDoc,
        rawPattern: String,
        isDomain: Boolean
    ) {
        val cleaned = if (isDomain) {
            AdultFilterEngine.normalizeDomainInput(rawPattern)
        } else {
            rawPattern.trim().lowercase()
        }
        if (cleaned.length < 2) {
            _statusMessage.value = "Enter at least 2 valid characters."
            return
        }
        val nextDomains = if (isDomain) {
            (currentConfig.globalBlockedDomains + cleaned).distinct()
        } else {
            currentConfig.globalBlockedDomains
        }
        val nextKeywords = if (!isDomain) {
            (currentConfig.globalBlockedKeywords + cleaned).distinct()
        } else {
            currentConfig.globalBlockedKeywords
        }
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val res = adminRepo.saveGlobalAppConfig(
                noticeTitle = currentConfig.noticeTitle,
                noticeMessage = currentConfig.noticeMessage,
                noticeActive = currentConfig.noticeActive,
                domains = nextDomains,
                keywords = nextKeywords,
                monthlyPriceBdt = currentConfig.monthlyPriceBdt,
                yearlyPriceBdt = currentConfig.yearlyPriceBdt,
                lifetimePriceBdt = currentConfig.lifetimePriceBdt,
                bkashNumber = currentConfig.bkashNumber,
                nagadNumber = currentConfig.nagadNumber,
                supportContact = currentConfig.supportContact
            )
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = "Added '$cleaned' to Global Blocklist."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to add global rule."
            }
        }
    }

    fun removeGlobalBlockedItem(
        currentConfig: GlobalAppConfigDoc,
        pattern: String,
        isDomain: Boolean
    ) {
        val nextDomains = if (isDomain) {
            currentConfig.globalBlockedDomains.filterNot { it.equals(pattern, ignoreCase = true) }
        } else {
            currentConfig.globalBlockedDomains
        }
        val nextKeywords = if (!isDomain) {
            currentConfig.globalBlockedKeywords.filterNot { it.equals(pattern, ignoreCase = true) }
        } else {
            currentConfig.globalBlockedKeywords
        }
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val res = adminRepo.saveGlobalAppConfig(
                noticeTitle = currentConfig.noticeTitle,
                noticeMessage = currentConfig.noticeMessage,
                noticeActive = currentConfig.noticeActive,
                domains = nextDomains,
                keywords = nextKeywords,
                monthlyPriceBdt = currentConfig.monthlyPriceBdt,
                yearlyPriceBdt = currentConfig.yearlyPriceBdt,
                lifetimePriceBdt = currentConfig.lifetimePriceBdt,
                bkashNumber = currentConfig.bkashNumber,
                nagadNumber = currentConfig.nagadNumber,
                supportContact = currentConfig.supportContact
            )
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = "Removed '$pattern' from Global Blocklist."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to remove global rule."
            }
        }
    }

    fun saveCommerceConfig(
        currentConfig: GlobalAppConfigDoc,
        monthlyPriceBdt: Int,
        yearlyPriceBdt: Int,
        lifetimePriceBdt: Int,
        bkashNumber: String,
        nagadNumber: String,
        supportContact: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val res = adminRepo.saveGlobalAppConfig(
                noticeTitle = currentConfig.noticeTitle,
                noticeMessage = currentConfig.noticeMessage,
                noticeActive = currentConfig.noticeActive,
                domains = currentConfig.globalBlockedDomains,
                keywords = currentConfig.globalBlockedKeywords,
                monthlyPriceBdt = monthlyPriceBdt,
                yearlyPriceBdt = yearlyPriceBdt,
                lifetimePriceBdt = lifetimePriceBdt,
                bkashNumber = bkashNumber,
                nagadNumber = nagadNumber,
                supportContact = supportContact
            )
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = "Updated live plan pricing & merchant numbers."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to save pricing config."
            }
        }
    }

    fun approvePaymentRequest(req: PaymentRequestDoc, feedback: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val res = adminRepo.approvePaymentRequest(req, feedback)
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = "Approved ${req.trxId} & activated ${req.planTier} Pro for ${req.userName}."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to approve payment request."
            }
        }
    }

    fun rejectPaymentRequest(requestId: String, feedback: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val res = adminRepo.rejectPaymentRequest(requestId, feedback)
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = "Marked payment request as Rejected."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to reject request."
            }
        }
    }

    fun createLicenseCode(
        rawCode: String,
        tier: SubscriptionTier,
        durationDays: Int,
        maxUses: Int,
        buyerLabel: String,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val res = adminRepo.createLicenseCode(
                rawCode = rawCode,
                tier = tier,
                durationDays = durationDays,
                maxUses = maxUses,
                buyerLabel = buyerLabel
            )
            _isBusy.value = false
            res.onSuccess { createdCode ->
                _statusMessage.value = "Created license code $createdCode ($maxUses seats)."
                onCreated(createdCode)
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Could not create license code."
            }
        }
    }

    fun toggleLicenseCodeActive(code: String, active: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val res = adminRepo.toggleLicenseCodeActive(code, active)
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = if (active) "Activated code $code." else "Paused code $code."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to update license code."
            }
        }
    }

    fun deleteLicenseCode(code: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val res = adminRepo.deleteLicenseCode(code)
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = "Deleted license code $code."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to delete license code."
            }
        }
    }

    fun saveMotivationCampaign(
        draft: MotivationDoc,
        existingId: String? = null,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val res = adminRepo.saveMotivation(draft = draft, existingId = existingId)
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = if (existingId.isNullOrBlank()) {
                    "Hope & Motivation campaign published."
                } else {
                    "Hope & Motivation campaign updated."
                }
                onSaved()
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to save motivation campaign."
            }
        }
    }

    fun toggleMotivationActive(id: String, active: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val res = adminRepo.toggleMotivationActive(id, active)
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = if (active) "Motivation popup enabled." else "Motivation popup paused."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to update popup."
            }
        }
    }

    fun deleteMotivation(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val res = adminRepo.deleteMotivation(id)
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = "Motivation popup deleted."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to delete popup."
            }
        }
    }

    fun saveRemoteSystemConfig(config: GlobalAppConfigDoc) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val res = adminRepo.saveRemoteSystemConfig(config)
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = if (config.emergencyShutdown) {
                    "Emergency shutdown flag saved to live config."
                } else {
                    "System configuration & feature flags updated."
                }
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to save system config."
            }
        }
    }

    fun updateSupportTicket(ticketId: String, status: String, adminReply: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val res = adminRepo.updateSupportTicket(ticketId, status, adminReply)
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = "Support ticket marked $status."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to update support ticket."
            }
        }
    }

    fun deleteSupportTicket(ticketId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val res = adminRepo.deleteSupportTicket(ticketId)
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = "Support ticket deleted."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to delete support ticket."
            }
        }
    }

    fun recordQaException(
        checkId: String,
        checkTitle: String,
        reason: String,
        riskSummary: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val res = adminRepo.recordQaReleaseException(checkId, checkTitle, reason, riskSummary)
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = "Documented QA exception recorded in immutable audit logs."
                kotlinx.coroutines.withContext(Dispatchers.Main) { onDone() }
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to record QA exception."
            }
        }
    }
}

