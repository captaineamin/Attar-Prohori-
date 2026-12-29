package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.CustomFilterRuleEntity
import com.example.data.local.FilterRuleType
import com.example.data.local.FiveHourLockEntity
import com.example.data.local.GuardSettingsState
import com.example.data.local.ProtectionEventEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

class FirebaseSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(uid: String): Flow<UserGuardProfile?> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(
                            UserGuardProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeCustomFilters(uid: String): Flow<List<CustomFilterRuleDoc>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid/custom_filters"
        emitAll(
            db.collection("users").document(uid).collection("custom_filters")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomFilterRuleDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFiveHourLocks(uid: String): Flow<List<FiveHourLockDoc>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid/five_hour_locks"
        emitAll(
            db.collection("users").document(uid).collection("five_hour_locks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FiveHourLockDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProtectionEvents(uid: String): Flow<List<ProtectionEventDoc>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid/protection_events"
        emitAll(
            db.collection("users").document(uid).collection("protection_events")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ProtectionEventDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeGlobalAppConfig(): Flow<GlobalAppConfigDoc?> = flow {
        val path = "app_config/${AdminConfig.GLOBAL_CONFIG_DOC_ID}"
        emitAll(
            db.collection("app_config").document(AdminConfig.GLOBAL_CONFIG_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(
                            GlobalAppConfigDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    fun observeActiveMotivations(): Flow<List<MotivationDoc>> = flow {
        requireUserId()
        val path = "motivations"
        emitAll(
            db.collection(path)
                .whereEqualTo("active", true)
                .limit(10)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MotivationDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun upsertUserProfile(settings: GuardSettingsState): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val safeName = (auth.currentUser?.displayName?.trim()?.takeIf { it.isNotEmpty() }
                ?: "SOLDIER User").take(100)
            val safeEmail = (auth.currentUser?.email?.trim() ?: "").take(160)
            val safeLang = if (settings.language.startsWith("bn", ignoreCase = true)) "bn" else "en"
            val safeStreak = settings.dailyChallengeStreak.coerceIn(0, 100_000)
            val safeReligion = settings.resolvedReligion.name
            val safeCountryCode = settings.countryCode.trim().uppercase().ifEmpty { "BD" }.take(10)
            val safeCountryName = settings.countryName.trim().ifEmpty { "Bangladesh" }.take(80)
            val safeStudyGroup = settings.studyGroup.trim().ifEmpty { "General Focus" }.take(80)

            val snap = docRef.get().await()
            if (!snap.exists()) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "language" to safeLang,
                    "protectionEnabled" to settings.protectionEnabled,
                    "adultBlurEnabled" to settings.adultBlurEnabled,
                    "antiTamperEnabled" to settings.antiTamperEnabled,
                    "customFilterFiveHourLock" to settings.customFilterFiveHourLock,
                    "dailyChallengeStreak" to safeStreak,
                    "religion" to safeReligion,
                    "countryCode" to safeCountryCode,
                    "countryName" to safeCountryName,
                    "studyGroup" to safeStudyGroup,
                    "onboardingCompleted" to settings.onboardingCompleted,
                    "reelsBlockEnabled" to settings.reelsBlockEnabled,
                    "isPremium" to false,
                    "subscriptionTier" to SubscriptionTier.FREE.code,
                    "subscriptionExpiresAtMillis" to 0L,
                    "accountSuspended" to false,
                    "adminNote" to "",
                    "activeLicenseCode" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "language" to safeLang,
                    "protectionEnabled" to settings.protectionEnabled,
                    "adultBlurEnabled" to settings.adultBlurEnabled,
                    "antiTamperEnabled" to settings.antiTamperEnabled,
                    "customFilterFiveHourLock" to settings.customFilterFiveHourLock,
                    "dailyChallengeStreak" to safeStreak,
                    "religion" to safeReligion,
                    "countryCode" to safeCountryCode,
                    "countryName" to safeCountryName,
                    "studyGroup" to safeStudyGroup,
                    "onboardingCompleted" to settings.onboardingCompleted,
                    "reelsBlockEnabled" to settings.reelsBlockEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (snap.contains("permanentAntiRemoval")) {
                    updatePayload["permanentAntiRemoval"] = FieldValue.delete()
                }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertCustomFilterRule(rule: CustomFilterRuleEntity): Result<Unit> {
        val pattern = rule.pattern.trim().lowercase().take(120)
        val ruleType = if (rule.ruleType == FilterRuleType.KEYWORD.name) "KEYWORD" else "DOMAIN"
        val docId = customFilterDocId(ruleType, pattern)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/custom_filters/$docId"
        return try {
            val uid = requireUserId()
            require(pattern.length in 2..120) { "Pattern must be between 2 and 120 characters." }

            val docRef = db.collection("users").document(uid)
                .collection("custom_filters").document(docId)
            docPath = docRef.path

            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "pattern" to pattern,
                    "ruleType" to ruleType,
                    "enabled" to rule.isEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updatePayload = mapOf(
                    "pattern" to pattern,
                    "ruleType" to ruleType,
                    "enabled" to rule.isEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomFilterRule(ruleType: String, pattern: String): Result<Unit> {
        val cleanType = if (ruleType == FilterRuleType.KEYWORD.name) "KEYWORD" else "DOMAIN"
        val docId = customFilterDocId(cleanType, pattern.trim().lowercase())
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/custom_filters/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("custom_filters").document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertFiveHourLock(lock: FiveHourLockEntity): Result<Unit> {
        val cleanPkg = lock.packageName.trim().take(160)
        val lockId = sanitizeDocId(cleanPkg)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/five_hour_locks/$lockId"
        return try {
            val uid = requireUserId()
            require(cleanPkg.isNotEmpty()) { "Package name cannot be blank" }
            val safeAppName = lock.appName.trim().ifEmpty { cleanPkg }.take(100)
            val safeUnlock = lock.unlockAtMillis.coerceAtLeast(0L)
            val safeAyahId = lock.ayahId.coerceIn(1, 1000)

            val docRef = db.collection("users").document(uid)
                .collection("five_hour_locks").document(lockId)
            docPath = docRef.path

            val snap = docRef.get().await()
            if (!snap.exists()) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "packageName" to cleanPkg,
                    "appName" to safeAppName,
                    "unlockAtMillis" to safeUnlock,
                    "ayahId" to safeAyahId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mapOf(
                    "appName" to safeAppName,
                    "unlockAtMillis" to safeUnlock,
                    "ayahId" to safeAyahId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteFiveHourLock(packageName: String): Result<Unit> {
        val lockId = sanitizeDocId(packageName.trim())
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/five_hour_locks/$lockId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("five_hour_locks").document(lockId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordProtectionEventIfNew(event: ProtectionEventEntity): Result<Unit> {
        val eventId = eventDocId(event)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/protection_events/$eventId"
        return try {
            val uid = requireUserId()
            val safePkg = event.packageName.trim().ifEmpty { "unknown.app" }.take(160)
            val safeApp = event.appName.trim().ifEmpty { safePkg }.take(100)
            val safeTerm = event.matchedTerm.trim().ifEmpty { "blocked" }.take(120)
            val safeRef = event.ayahRef.trim().ifEmpty { "Quran Reminder" }.take(100)

            val docRef = db.collection("users").document(uid)
                .collection("protection_events").document(eventId)
            docPath = docRef.path

            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "packageName" to safePkg,
                    "appName" to safeApp,
                    "matchedTerm" to safeTerm,
                    "ayahRef" to safeRef,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun incrementMotivationMetric(motivationId: String, field: String): Result<Unit> {
        if (motivationId.isBlank() || field !in setOf("viewCount", "listenCount", "savedCount", "dismissCount")) {
            return Result.success(Unit)
        }
        val docPath = "motivations/$motivationId"
        return try {
            requireUserId()
            db.collection("motivations").document(motivationId).update(
                mapOf(field to FieldValue.increment(1L))
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitSupportTicket(
        userName: String,
        userEmail: String,
        category: String,
        subject: String,
        message: String
    ): Result<String> {
        val id = "tkt_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}"
        val path = "support_tickets/$id"
        return try {
            val uid = requireUserId()
            val cleanSub = subject.trim().take(120)
            val cleanMsg = message.trim().take(1000)
            require(cleanSub.length >= 3) { "Subject must be at least 3 characters." }
            require(cleanMsg.length >= 5) { "Message must be at least 5 characters." }
            val safeCat = when (category.trim().uppercase()) {
                "SUPPORT", "BUG", "FEATURE", "COMPLAINT", "DATA_EXPORT", "DELETE_ACCOUNT" -> category.trim().uppercase()
                else -> "SUPPORT"
            }
            val priority = if (safeCat == "DELETE_ACCOUNT" || safeCat == "BUG") "HIGH" else "NORMAL"
            db.collection("support_tickets").document(id).set(
                mapOf(
                    "userId" to uid,
                    "userName" to userName.trim().ifEmpty { "User" }.take(100),
                    "userEmail" to userEmail.trim().take(160),
                    "category" to safeCat,
                    "priority" to priority,
                    "subject" to cleanSub,
                    "message" to cleanMsg,
                    "status" to "OPEN",
                    "adminReply" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    companion object {
        fun sanitizeDocId(raw: String): String {
            return raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .take(120)
                .ifEmpty { "item_doc" }
        }

        fun customFilterDocId(ruleType: String, pattern: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("${ruleType}:${pattern.trim().lowercase()}".toByteArray())
            val hex = digest.joinToString("") { "%02x".format(it) }.take(24)
            return "cf_$hex"
        }

        fun eventDocId(event: ProtectionEventEntity): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("${event.timestampMillis}:${event.packageName}:${event.matchedTerm}".toByteArray())
            val hex = digest.joinToString("") { "%02x".format(it) }.take(24)
            return "evt_$hex"
        }
    }
}
