package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.engine.AdultFilterEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireVerifiedAdmin(): String {
        val user = auth.currentUser
            ?: throw SecurityException("Please sign in with Google.")
        if (!AdminConfig.isAdminUser(user.email, user.isEmailVerified)) {
            throw SecurityException("Admin access is restricted to ${AdminConfig.ADMIN_EMAIL}.")
        }
        return user.uid
    }

    private suspend fun <T> kotlinx.coroutines.flow.FlowCollector<T>.unwrapStreamError(
        error: Throwable,
        op: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser != null) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw (firestoreError ?: error)
    }

    fun observeAllUsers(): Flow<List<UserGuardProfile>> = flow {
        requireVerifiedAdmin()
        val path = "users"
        emitAll(
            db.collection(path)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        UserGuardProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> unwrapStreamError(error, OperationType.LIST, path) }
        )
    }

    fun observeGlobalConfig(): Flow<GlobalAppConfigDoc?> = flow {
        requireVerifiedAdmin()
        val path = "app_config/${AdminConfig.GLOBAL_CONFIG_DOC_ID}"
        emitAll(
            db.collection("app_config").document(AdminConfig.GLOBAL_CONFIG_DOC_ID)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(
                        GlobalAppConfigDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> unwrapStreamError(error, OperationType.GET, path) }
        )
    }

    fun observeAllPaymentRequests(): Flow<List<PaymentRequestDoc>> = flow {
        requireVerifiedAdmin()
        val path = "payment_requests"
        emitAll(
            db.collection(path)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PaymentRequestDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> unwrapStreamError(error, OperationType.LIST, path) }
        )
    }

    fun observeAllLicenseCodes(): Flow<List<LicenseCodeDoc>> = flow {
        requireVerifiedAdmin()
        val path = "license_codes"
        emitAll(
            db.collection(path)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        LicenseCodeDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> unwrapStreamError(error, OperationType.LIST, path) }
        )
    }

    fun observeAllMotivations(): Flow<List<MotivationDoc>> = flow {
        requireVerifiedAdmin()
        val path = "motivations"
        emitAll(
            db.collection(path)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        MotivationDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> unwrapStreamError(error, OperationType.LIST, path) }
        )
    }

    fun observeAdminLogs(): Flow<List<AdminActivityLogDoc>> = flow {
        requireVerifiedAdmin()
        val path = "admin_logs"
        emitAll(
            db.collection(path)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AdminActivityLogDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> unwrapStreamError(error, OperationType.LIST, path) }
        )
    }

    fun observeSupportTickets(): Flow<List<SupportTicketDoc>> = flow {
        requireVerifiedAdmin()
        val path = "support_tickets"
        emitAll(
            db.collection(path)
                .limit(150)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SupportTicketDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> unwrapStreamError(error, OperationType.LIST, path) }
        )
    }

    suspend fun logAdminAction(
        action: String,
        module: String,
        targetId: String,
        summary: String
    ) {
        try {
            val user = auth.currentUser ?: return
            if (!AdminConfig.isAdminUser(user.email, user.isEmailVerified)) return
            val id = "log_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}"
            db.collection("admin_logs").document(id).set(
                mapOf(
                    "action" to action.trim().take(60),
                    "module" to module.trim().uppercase().take(40),
                    "targetId" to targetId.trim().take(128),
                    "summary" to summary.trim().take(300),
                    "adminUid" to user.uid,
                    "adminEmail" to (user.email ?: AdminConfig.ADMIN_EMAIL).take(160),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Audit logging should not crash the primary operation after it succeeded
        }
    }

    suspend fun recordQaReleaseException(
        checkId: String,
        checkTitle: String,
        reason: String,
        riskSummary: String
    ): Result<Unit> {
        return try {
            requireVerifiedAdmin()
            val cleanId = checkId.trim().take(80)
            val cleanReason = reason.trim().take(180)
            val cleanRisk = riskSummary.trim().take(180)
            require(cleanId.isNotBlank()) { "Check ID is required." }
            require(cleanReason.length >= 8) { "Justification must be at least 8 characters." }
            require(cleanRisk.length >= 8) { "Risk summary must be at least 8 characters." }
            logAdminAction(
                action = "QA_RELEASE_EXCEPTION",
                module = "QUALITY_GATE",
                targetId = cleanId,
                summary = "$checkTitle | Reason: $cleanReason | Risk: $cleanRisk"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateUserEntitlement(
        targetUserId: String,
        isPremium: Boolean,
        tier: SubscriptionTier,
        expiresAtMillis: Long,
        accountSuspended: Boolean,
        adminNote: String
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireVerifiedAdmin()
            require(targetUserId.isNotBlank()) { "Target user ID is required." }
            val safeTier = if (isPremium && tier == SubscriptionTier.FREE) {
                SubscriptionTier.MONTHLY
            } else if (!isPremium) {
                SubscriptionTier.FREE
            } else {
                tier
            }
            val safeExpiry = if (!isPremium || safeTier == SubscriptionTier.LIFETIME) {
                0L
            } else {
                expiresAtMillis.coerceAtLeast(0L)
            }
            val payload = mapOf(
                "isPremium" to isPremium,
                "subscriptionTier" to safeTier.code,
                "subscriptionExpiresAtMillis" to safeExpiry,
                "accountSuspended" to accountSuspended,
                "adminNote" to adminNote.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(targetUserId).update(payload).await()
            logAdminAction(
                action = if (accountSuspended) "USER_SUSPEND" else "USER_ENTITLEMENT",
                module = "USERS",
                targetId = targetUserId,
                summary = "Tier=${safeTier.code}, premium=$isPremium, suspended=$accountSuspended"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveGlobalAppConfig(
        noticeTitle: String,
        noticeMessage: String,
        noticeActive: Boolean,
        domains: List<String>,
        keywords: List<String>,
        monthlyPriceBdt: Int = 99,
        yearlyPriceBdt: Int = 799,
        lifetimePriceBdt: Int = 1999,
        bkashNumber: String = "",
        nagadNumber: String = "",
        supportContact: String = AdminConfig.ADMIN_EMAIL
    ): Result<Unit> {
        val path = "app_config/${AdminConfig.GLOBAL_CONFIG_DOC_ID}"
        return try {
            val adminUid = requireVerifiedAdmin()
            val cleanDomains = domains
                .asSequence()
                .map { AdultFilterEngine.normalizeDomainInput(it) }
                .filter { it.length in 2..120 }
                .distinct()
                .take(200)
                .toList()
            val cleanKeywords = keywords
                .asSequence()
                .map { it.trim().lowercase() }
                .filter { it.length in 2..120 }
                .distinct()
                .take(200)
                .toList()
            val payload = mapOf(
                "noticeTitle" to noticeTitle.trim().take(100),
                "noticeMessage" to noticeMessage.trim().take(600),
                "noticeActive" to noticeActive,
                "globalBlockedDomains" to cleanDomains,
                "globalBlockedKeywords" to cleanKeywords,
                "monthlyPriceBdt" to monthlyPriceBdt.coerceIn(0, 100_000),
                "yearlyPriceBdt" to yearlyPriceBdt.coerceIn(0, 500_000),
                "lifetimePriceBdt" to lifetimePriceBdt.coerceIn(0, 1_000_000),
                "bkashNumber" to bkashNumber.trim().take(30),
                "nagadNumber" to nagadNumber.trim().take(30),
                "supportContact" to supportContact.trim().ifEmpty { AdminConfig.ADMIN_EMAIL }.take(120),
                "updatedByUid" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_config").document(AdminConfig.GLOBAL_CONFIG_DOC_ID)
                .set(payload, com.google.firebase.firestore.SetOptions.merge())
                .await()
            logAdminAction("CONFIG_UPDATE", "GLOBAL_RULES", AdminConfig.GLOBAL_CONFIG_DOC_ID, "Updated global notice/rules/pricing")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveRemoteSystemConfig(
        current: GlobalAppConfigDoc
    ): Result<Unit> {
        val path = "app_config/${AdminConfig.GLOBAL_CONFIG_DOC_ID}"
        return try {
            val adminUid = requireVerifiedAdmin()
            val safePrivacy = current.privacyPolicyUrl.trim().let {
                if (it.isEmpty() || com.example.security.SafeUrlValidator.isSafeHttpsUrl(it)) it.take(500) else throw IllegalArgumentException("Privacy URL must be a valid HTTPS link.")
            }
            val safeTerms = current.termsUrl.trim().let {
                if (it.isEmpty() || com.example.security.SafeUrlValidator.isSafeHttpsUrl(it)) it.take(500) else throw IllegalArgumentException("Terms URL must be a valid HTTPS link.")
            }
            val safeDns = when (current.dnsProviderPreset.trim().uppercase()) {
                "ADGUARD_FAMILY", "CLOUDFLARE_FAMILY", "OPENDNS_FAMILY", "CLEANBROWSING_FAMILY" -> current.dnsProviderPreset.trim().uppercase()
                else -> "ADGUARD_FAMILY"
            }
            val payload = mapOf(
                "noticeTitle" to current.noticeTitle.trim().take(100),
                "noticeMessage" to current.noticeMessage.trim().take(600),
                "noticeActive" to current.noticeActive,
                "globalBlockedDomains" to current.globalBlockedDomains.take(200),
                "globalBlockedKeywords" to current.globalBlockedKeywords.take(200),
                "monthlyPriceBdt" to current.monthlyPriceBdt.coerceIn(0, 100_000),
                "yearlyPriceBdt" to current.yearlyPriceBdt.coerceIn(0, 500_000),
                "lifetimePriceBdt" to current.lifetimePriceBdt.coerceIn(0, 1_000_000),
                "bkashNumber" to current.bkashNumber.trim().take(30),
                "nagadNumber" to current.nagadNumber.trim().take(30),
                "supportContact" to current.supportContact.trim().ifEmpty { AdminConfig.ADMIN_EMAIL }.take(120),
                "maintenanceMode" to current.maintenanceMode,
                "maintenanceMessage" to current.maintenanceMessage.trim().take(400),
                "emergencyShutdown" to current.emergencyShutdown,
                "minSupportedVersionCode" to current.minSupportedVersionCode.coerceIn(1, 9999),
                "featureRolloutPercent" to current.featureRolloutPercent.coerceIn(0, 100),
                "apicEnabled" to current.apicEnabled,
                "sicEnabled" to current.sicEnabled,
                "hopeCenterEnabled" to current.hopeCenterEnabled,
                "globalCheckInEnabled" to current.globalCheckInEnabled,
                "autoDownloadDefault" to current.autoDownloadDefault,
                "dnsProviderPreset" to safeDns,
                "privacyPolicyUrl" to safePrivacy,
                "termsUrl" to safeTerms,
                "focusModeEnabled" to current.focusModeEnabled,
                "focusLeaderboardEnabled" to current.focusLeaderboardEnabled,
                "focusLeaderboardDifficulty" to com.example.engine.LeaderboardDifficulty.fromCode(current.focusLeaderboardDifficulty).code,
                "focusDailyTargetHours" to current.focusDailyTargetHours.coerceIn(1, 12),
                "focusChallengeTitle" to current.focusChallengeTitle.trim().take(60).ifBlank { "Daily Deep Study Sprint" },
                "focusLeaderboardCustomNames" to current.focusLeaderboardCustomNames.trim().take(300),
                "updatedByUid" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_config").document(AdminConfig.GLOBAL_CONFIG_DOC_ID)
                .set(payload, com.google.firebase.firestore.SetOptions.merge())
                .await()
            logAdminAction(
                action = if (current.emergencyShutdown) "EMERGENCY_SHUTDOWN" else "SYSTEM_CONFIG",
                module = "OWNER_CONTROL",
                targetId = AdminConfig.GLOBAL_CONFIG_DOC_ID,
                summary = "Maint=${current.maintenanceMode}, Emer=${current.emergencyShutdown}, APIC=${current.apicEnabled}, SIC=${current.sicEnabled}, Hope=${current.hopeCenterEnabled}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSupportTicket(
        ticketId: String,
        status: String,
        adminReply: String
    ): Result<Unit> {
        val path = "support_tickets/$ticketId"
        return try {
            requireVerifiedAdmin()
            val safeStatus = when (status.trim().uppercase()) {
                "OPEN", "IN_PROGRESS", "RESOLVED" -> status.trim().uppercase()
                else -> "OPEN"
            }
            db.collection("support_tickets").document(ticketId).update(
                mapOf(
                    "status" to safeStatus,
                    "adminReply" to adminReply.trim().take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction("TICKET_$safeStatus", "SUPPORT", ticketId, "Replied to ticket")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSupportTicket(ticketId: String): Result<Unit> {
        val path = "support_tickets/$ticketId"
        return try {
            requireVerifiedAdmin()
            db.collection("support_tickets").document(ticketId).delete().await()
            logAdminAction("TICKET_DELETE", "SUPPORT", ticketId, "Deleted support ticket")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun approvePaymentRequest(
        req: PaymentRequestDoc,
        feedback: String
    ): Result<Unit> {
        val path = "payment_requests/${req.id}"
        return try {
            requireVerifiedAdmin()
            require(req.id.isNotBlank() && req.userId.isNotBlank()) { "Invalid payment request." }
            val tier = SubscriptionTier.fromCode(req.planTier).let {
                if (it == SubscriptionTier.FREE) SubscriptionTier.MONTHLY else it
            }
            val now = System.currentTimeMillis()
            val expiresAtMillis = when (tier) {
                SubscriptionTier.MONTHLY -> now + 30L * 86_400_000L
                SubscriptionTier.YEARLY -> now + 365L * 86_400_000L
                SubscriptionTier.LIFETIME, SubscriptionTier.FREE -> 0L
            }
            val cleanFeedback = feedback.trim().ifEmpty { "Payment verified (${req.method} ${req.trxId})" }.take(240)
            val batch = db.batch()
            batch.update(
                db.collection("payment_requests").document(req.id),
                mapOf(
                    "status" to PaymentRequestStatus.APPROVED.code,
                    "adminFeedback" to cleanFeedback,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(req.userId),
                mapOf(
                    "isPremium" to true,
                    "subscriptionTier" to tier.code,
                    "subscriptionExpiresAtMillis" to expiresAtMillis,
                    "adminNote" to "${req.method} ${req.trxId}".take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            logAdminAction(
                action = "PAYMENT_APPROVE",
                module = "PAYMENTS",
                targetId = req.id,
                summary = "Approved ${req.method} ${req.trxId} (BDT ${req.amountBdt}) for ${req.userName} • ${tier.code}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectPaymentRequest(
        requestId: String,
        feedback: String
    ): Result<Unit> {
        val path = "payment_requests/$requestId"
        return try {
            requireVerifiedAdmin()
            require(requestId.isNotBlank()) { "Invalid payment request." }
            db.collection("payment_requests").document(requestId).update(
                mapOf(
                    "status" to PaymentRequestStatus.REJECTED.code,
                    "adminFeedback" to feedback.trim().ifEmpty { "TrxID could not be verified." }.take(240),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction(
                action = "PAYMENT_REJECT",
                module = "PAYMENTS",
                targetId = requestId,
                summary = "Rejected payment request: ${feedback.trim().take(120)}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createLicenseCode(
        rawCode: String,
        tier: SubscriptionTier,
        durationDays: Int,
        maxUses: Int,
        buyerLabel: String
    ): Result<String> {
        val cleanCode = if (rawCode.isBlank()) {
            generateReadableCode()
        } else {
            rawCode.trim().uppercase().replace(" ", "-")
        }
        val path = "license_codes/$cleanCode"
        return try {
            val adminUid = requireVerifiedAdmin()
            require(cleanCode.matches(Regex("^[A-Z0-9_-]{4,40}$"))) {
                "Code must be 4-40 letters, numbers, or dashes."
            }
            val safeTier = if (tier == SubscriptionTier.FREE) SubscriptionTier.MONTHLY else tier
            val safeDuration = if (safeTier == SubscriptionTier.LIFETIME) 0 else durationDays.coerceIn(1, 3650)
            val safeMaxUses = maxUses.coerceIn(1, 1000)
            val docRef = db.collection("license_codes").document(cleanCode)
            if (docRef.get().await().exists()) {
                throw IllegalStateException("License code '$cleanCode' already exists.")
            }
            docRef.set(
                mapOf(
                    "code" to cleanCode,
                    "tier" to safeTier.code,
                    "durationDays" to safeDuration,
                    "maxUses" to safeMaxUses,
                    "usedCount" to 0,
                    "buyerLabel" to buyerLabel.trim().take(120),
                    "active" to true,
                    "createdByUid" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction(
                action = "LICENSE_CREATE",
                module = "LICENSES",
                targetId = cleanCode,
                summary = "${safeTier.code} • ${safeMaxUses} seat(s) • ${if (safeDuration == 0) "Lifetime" else "${safeDuration}d"}"
            )
            Result.success(cleanCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLicenseCodeActive(code: String, active: Boolean): Result<Unit> {
        val path = "license_codes/$code"
        return try {
            requireVerifiedAdmin()
            require(code.isNotBlank())
            db.collection("license_codes").document(code).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction(
                action = if (active) "LICENSE_ENABLE" else "LICENSE_PAUSE",
                module = "LICENSES",
                targetId = code,
                summary = "Set license active=$active"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLicenseCode(code: String): Result<Unit> {
        val path = "license_codes/$code"
        return try {
            requireVerifiedAdmin()
            require(code.isNotBlank())
            db.collection("license_codes").document(code).delete().await()
            logAdminAction(
                action = "LICENSE_DELETE",
                module = "LICENSES",
                targetId = code,
                summary = "Deleted license code"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMotivation(
        draft: MotivationDoc,
        existingId: String? = null
    ): Result<String> {
        val trimmedExistingId = existingId?.trim().orEmpty()
        val isEdit = trimmedExistingId.isNotEmpty()
        val id = if (isEdit) trimmedExistingId else "mot_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}"
        val path = "motivations/$id"
        return try {
            val adminUid = requireVerifiedAdmin()
            val cleanTitle = draft.title.trim().take(120)
            val cleanMsg = draft.message.trim().take(1000)
            require(cleanTitle.length >= 2) { "Title must be at least 2 characters." }
            require(cleanMsg.length >= 4) { "Message must be at least 4 characters." }
            val cleanRel = when (draft.targetReligion.trim().uppercase()) {
                "ALL", "MUSLIM", "NON_MUSLIM", "ISLAM", "HINDUISM", "CHRISTIANITY", "BUDDHISM", "OTHER" ->
                    draft.targetReligion.trim().uppercase()
                else -> "ALL"
            }
            val cleanCountry = draft.targetCountry.trim().uppercase().ifEmpty { "ALL" }.take(10)
            val cleanLang = draft.targetLanguage.trim().lowercase().ifEmpty { "ALL" }.let {
                if (it == "bn" || it == "en") it else "ALL"
            }
            val cleanSound = when (draft.soundPreset.trim().uppercase()) {
                "CHIME", "GENTLE", "BELL", "NONE" -> draft.soundPreset.trim().uppercase()
                else -> "CHIME"
            }
            val cleanType = when (draft.contentType.trim().uppercase()) {
                "QUOTE", "POSTER", "AUDIO", "VOICE", "VIDEO", "EXERCISE" -> draft.contentType.trim().uppercase()
                else -> "QUOTE"
            }
            val cleanMode = if (draft.displayMode.trim().uppercase() == "FLOATING") "FLOATING" else "FULLSCREEN"
            val cleanTrigger = when (draft.triggerType.trim().uppercase()) {
                "ANY", "SCHEDULED", "DAILY_OPEN", "SCROLL_FATIGUE", "FOCUS_CANCEL", "STUDY_END", "INACTIVE_RETURN", "EMOTIONAL_LOW" ->
                    draft.triggerType.trim().uppercase()
                else -> "ANY"
            }
            val cleanCategory = draft.category.trim().uppercase().ifEmpty { "HOPE" }.take(32)
            val cleanAccent = com.example.security.SafeUrlValidator.sanitizeAccentHex(draft.accentHex)
            val cleanImg = draft.imageUrl.trim().take(220_000).also {
                if (it.isNotEmpty() && !it.startsWith("data:image/")) {
                    require(com.example.security.SafeUrlValidator.isSafeHttpsUrl(it)) {
                        "Image URL must be a valid public HTTPS link."
                    }
                    val lowerPath = runCatching { java.net.URI(it).path.orEmpty().lowercase() }.getOrDefault(it.lowercase())
                    val forbidden = listOf(".apk", ".aab", ".dex", ".jar", ".so", ".exe", ".sh", ".bat", ".js", ".html", ".php", ".zip", ".mp3", ".mp4")
                    require(forbidden.none { ext -> lowerPath.endsWith(ext) }) {
                        "Image URL must point to a safe image file (.jpg, .png, .webp) — executables and non-images are blocked."
                    }
                }
            }
            val cleanAudio = draft.audioUrl.trim().take(500).also {
                if (it.isNotEmpty()) {
                    require(com.example.security.SafeUrlValidator.isSafeHttpsUrl(it)) {
                        "Audio URL must be a valid public HTTPS link."
                    }
                    require(GitHubReleasesMediaHelper.classifyAssetKind(it) == GitHubReleasesMediaHelper.AssetKind.AUDIO) {
                        "Audio URL must point to an audio file (.mp3, .m4a, .ogg, .wav)."
                    }
                }
            }
            val cleanVideo = draft.videoUrl.trim().take(500).also {
                if (it.isNotEmpty()) {
                    require(com.example.security.SafeUrlValidator.isSafeHttpsUrl(it)) {
                        "Video URL must be a valid public HTTPS link."
                    }
                    require(GitHubReleasesMediaHelper.classifyAssetKind(it) == GitHubReleasesMediaHelper.AssetKind.VIDEO) {
                        "Video URL must point to a video file (.mp4, .webm)."
                    }
                }
            }
            val safeSeconds = draft.requireViewSeconds.coerceIn(0, 120)
            val safeMaxPerDay = draft.maxDisplaysPerDay.coerceIn(0, 20)
            val safeMask = draft.activeDaysMask.coerceIn(0, 127)
            val safeDailyStart = if (draft.dailyStartMinute in 0..1439) draft.dailyStartMinute else -1
            val safeDailyEnd = if (draft.dailyEndMinute in 0..1439) draft.dailyEndMinute else -1
            val safeStartAt = draft.startAtMillis.coerceAtLeast(0L)
            val safeEndAt = draft.endAtMillis.coerceAtLeast(0L)
            require(safeEndAt == 0L || safeStartAt == 0L || safeEndAt >= safeStartAt) {
                "End date/time must be after start date/time."
            }

            val commonFields = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "message" to cleanMsg,
                "sourceRef" to draft.sourceRef.trim().take(120),
                "targetCountry" to cleanCountry,
                "targetReligion" to cleanRel,
                "targetLanguage" to cleanLang,
                "targetUserId" to draft.targetUserId.trim().take(128),
                "imageUrl" to cleanImg,
                "audioUrl" to cleanAudio,
                "videoUrl" to cleanVideo,
                "contentType" to cleanType,
                "campaignName" to draft.campaignName.trim().take(80),
                "accentHex" to cleanAccent,
                "displayMode" to cleanMode,
                "triggerType" to cleanTrigger,
                "category" to cleanCategory,
                "startAtMillis" to safeStartAt,
                "endAtMillis" to safeEndAt,
                "dailyStartMinute" to safeDailyStart,
                "dailyEndMinute" to safeDailyEnd,
                "activeDaysMask" to safeMask,
                "maxDisplaysPerDay" to safeMaxPerDay,
                "autoDownload" to draft.autoDownload,
                "requireConsentPlay" to draft.requireConsentPlay,
                "speakMessageAloud" to draft.speakMessageAloud,
                "soundPreset" to cleanSound,
                "requireViewSeconds" to safeSeconds,
                "active" to draft.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (isEdit) {
                db.collection("motivations").document(id).update(commonFields).await()
            } else {
                commonFields["viewCount"] = 0L
                commonFields["listenCount"] = 0L
                commonFields["savedCount"] = 0L
                commonFields["dismissCount"] = 0L
                commonFields["createdByUid"] = adminUid
                commonFields["createdAt"] = FieldValue.serverTimestamp()
                db.collection("motivations").document(id).set(commonFields).await()
            }
            logAdminAction(
                action = if (isEdit) "MOTIVATION_UPDATE" else "MOTIVATION_CREATE",
                module = "HOPE_CMS",
                targetId = id,
                summary = "$cleanType • $cleanTitle"
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMotivationActive(id: String, active: Boolean): Result<Unit> {
        val path = "motivations/$id"
        return try {
            requireVerifiedAdmin()
            require(id.isNotBlank())
            db.collection("motivations").document(id).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction(
                action = if (active) "MOTIVATION_ENABLE" else "MOTIVATION_PAUSE",
                module = "HOPE_CMS",
                targetId = id,
                summary = "Set motivation active=$active"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMotivation(id: String): Result<Unit> {
        val path = "motivations/$id"
        return try {
            requireVerifiedAdmin()
            require(id.isNotBlank())
            db.collection("motivations").document(id).delete().await()
            logAdminAction("MOTIVATION_DELETE", "HOPE_CMS", id, "Deleted motivation card")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        private val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private val random = SecureRandom()

        fun generateReadableCode(prefix: String = "AT"): String {
            fun block(len: Int) = buildString {
                repeat(len) { append(CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)]) }
            }
            return "$prefix-${block(4)}-${block(4)}"
        }
    }
}
