package com.example.soul

import android.content.Context
import android.content.SharedPreferences
import com.example.R
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Repository for Unstoppable Soul — Human Development, YouTube Courses, Live Classes & Global Scholar Network.
 */
class SoulRepository(
    context: Context,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    ),
    private val userId: String,
    private val isAdmin: Boolean
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(
            "unstoppable_soul_cache_${userId.ifBlank { "anon" }}",
            Context.MODE_PRIVATE
        )

    private fun requireUid(): String {
        val uid = userId.trim()
        require(uid.isNotEmpty()) { "Please sign in with Google to use Unstoppable Soul sync." }
        return uid
    }

    private fun requireAdmin() {
        require(isAdmin) { "Only the verified Admin can perform this action." }
    }

    // ------------------------------------------------------------------
    // Local offline cache for course lesson progress
    // ------------------------------------------------------------------

    fun loadLocalProgress(): Map<String, SoulCourseProgressDoc> {
        val raw = prefs.getString("progress_json", null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, SoulCourseProgressDoc>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val courseId = keys.next()
                val item = obj.optJSONObject(courseId) ?: continue
                val arr = item.optJSONArray("completed") ?: JSONArray()
                val list = (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
                result[courseId] = SoulCourseProgressDoc(
                    id = courseId,
                    userId = userId,
                    courseId = courseId,
                    completedLessonIds = list,
                    reflectionNote = item.optString("note", "")
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun saveLocalProgress(map: Map<String, SoulCourseProgressDoc>) {
        runCatching {
            val root = JSONObject()
            map.forEach { (courseId, doc) ->
                val obj = JSONObject().apply {
                    put("completed", JSONArray(doc.completedLessonIds))
                    put("note", doc.reflectionNote)
                }
                root.put(courseId, obj)
            }
            prefs.edit().putString("progress_json", root.toString()).apply()
        }
    }

    // ------------------------------------------------------------------
    // Firestore Real-Time Observations (Query-to-Rules Aligned)
    // ------------------------------------------------------------------

    fun observeVerifiedScholars(): Flow<List<SoulScholarDoc>> {
        requireUid()
        return firestore.collection(COL_SCHOLARS)
            .whereEqualTo("status", ScholarStatus.VERIFIED.code)
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(SoulScholarDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedBy { it.name.lowercase() }
            }
            .catch { e ->
                if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                handleFirestoreError(e, OperationType.LIST, COL_SCHOLARS)
                emit(emptyList())
            }
    }

    fun observeMyScholarApplications(): Flow<List<SoulScholarDoc>> {
        val uid = requireUid()
        return firestore.collection(COL_SCHOLARS)
            .whereEqualTo("submittedByUid", uid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(SoulScholarDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { e ->
                if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                handleFirestoreError(e, OperationType.LIST, COL_SCHOLARS)
                emit(emptyList())
            }
    }

    fun observeAllScholarsForAdmin(): Flow<List<SoulScholarDoc>> {
        requireAdmin()
        return firestore.collection(COL_SCHOLARS)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(SoulScholarDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedWith(
                    compareBy<SoulScholarDoc> {
                        when (it.resolvedStatus()) {
                            ScholarStatus.PENDING -> 0
                            ScholarStatus.VERIFIED -> 1
                            ScholarStatus.SUSPENDED -> 2
                        }
                    }.thenBy { it.name.lowercase() }
                )
            }
            .catch { e ->
                if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                handleFirestoreError(e, OperationType.LIST, COL_SCHOLARS)
                emit(emptyList())
            }
    }

    fun observeCourses(): Flow<List<SoulCourseDoc>> {
        requireUid()
        val query: Query = if (isAdmin) {
            firestore.collection(COL_COURSES)
        } else {
            firestore.collection(COL_COURSES).whereEqualTo("active", true)
        }
        return query.snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(SoulCourseDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { e ->
                if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                handleFirestoreError(e, OperationType.LIST, COL_COURSES)
                emit(emptyList())
            }
    }

    fun observeLiveClasses(): Flow<List<SoulLiveClassDoc>> {
        requireUid()
        val query: Query = if (isAdmin) {
            firestore.collection(COL_LIVE_CLASSES)
        } else {
            firestore.collection(COL_LIVE_CLASSES).whereEqualTo("active", true)
        }
        return query.snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(SoulLiveClassDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedWith(
                    compareBy<SoulLiveClassDoc> {
                        when (it.resolvedStatus()) {
                            LiveClassStatus.LIVE -> 0
                            LiveClassStatus.UPCOMING -> 1
                            LiveClassStatus.ENDED -> 2
                            LiveClassStatus.CANCELLED -> 3
                        }
                    }.thenBy { it.scheduledAtMillis }
                )
            }
            .catch { e ->
                if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                handleFirestoreError(e, OperationType.LIST, COL_LIVE_CLASSES)
                emit(emptyList())
            }
    }

    fun observeMySupportRequests(): Flow<List<SoulSupportRequestDoc>> {
        val uid = requireUid()
        return firestore.collection(COL_REQUESTS)
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(SoulSupportRequestDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                handleFirestoreError(e, OperationType.LIST, COL_REQUESTS)
                emit(emptyList())
            }
    }

    fun observeAssignedSupportRequests(): Flow<List<SoulSupportRequestDoc>> {
        val uid = requireUid()
        return firestore.collection(COL_REQUESTS)
            .whereEqualTo("assignedScholarUid", uid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(SoulSupportRequestDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                handleFirestoreError(e, OperationType.LIST, COL_REQUESTS)
                emit(emptyList())
            }
    }

    fun observeAllSupportRequestsForAdmin(): Flow<List<SoulSupportRequestDoc>> {
        requireAdmin()
        return firestore.collection(COL_REQUESTS)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(SoulSupportRequestDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedWith(
                    compareBy<SoulSupportRequestDoc> {
                        if (it.resolvedUrgency() == RequestUrgency.CRISIS_REFERRAL && it.resolvedStatus() != RequestStatus.CLOSED) 0 else 1
                    }.thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                )
            }
            .catch { e ->
                if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                handleFirestoreError(e, OperationType.LIST, COL_REQUESTS)
                emit(emptyList())
            }
    }

    fun observeRequestMessages(requestId: String): Flow<List<SoulSupportMessageDoc>> {
        requireUid()
        return firestore.collection(COL_REQUESTS)
            .document(requestId)
            .collection(COL_MESSAGES)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(SoulSupportMessageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                handleFirestoreError(e, OperationType.LIST, "$COL_REQUESTS/$requestId/$COL_MESSAGES")
                emit(emptyList())
            }
    }

    fun observeMyProgress(): Flow<Map<String, SoulCourseProgressDoc>> {
        val uid = requireUid()
        return firestore.collection("users")
            .document(uid)
            .collection(COL_PROGRESS)
            .snapshots()
            .map { snap ->
                val map = snap.documents.mapNotNull { doc ->
                    doc.toObject(SoulCourseProgressDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.let { it.courseId.ifBlank { doc.id } to it }
                }.toMap()
                // Always sync local cache to authoritative server snapshot (clears stale entries if deleted remotely)
                if (!snap.metadata.isFromCache || map.isNotEmpty()) {
                    saveLocalProgress(map)
                }
                map
            }
            .catch { e ->
                if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                handleFirestoreError(e, OperationType.LIST, "users/$uid/$COL_PROGRESS")
                emit(loadLocalProgress())
            }
    }

    // ------------------------------------------------------------------
    // Mutations (Result<T>, Strict Validation & Privacy Safeguards)
    // ------------------------------------------------------------------

    suspend fun saveCourseProgress(
        courseId: String,
        completedLessonIds: List<String>,
        reflectionNote: String
    ): Result<Unit> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val cleanCourseId = courseId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val cleanLessons = completedLessonIds.distinct().take(60)
        val cleanNote = reflectionNote.trim().take(1000)

        val current = loadLocalProgress().toMutableMap()
        current[cleanCourseId] = SoulCourseProgressDoc(
            id = cleanCourseId,
            userId = uid,
            courseId = cleanCourseId,
            completedLessonIds = cleanLessons,
            reflectionNote = cleanNote
        )
        saveLocalProgress(current)

        return try {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "courseId" to cleanCourseId,
                "completedLessonIds" to cleanLessons,
                "reflectionNote" to cleanNote,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            firestore.collection("users")
                .document(uid)
                .collection(COL_PROGRESS)
                .document(cleanCourseId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/$COL_PROGRESS/$cleanCourseId")
            Result.failure(e)
        }
    }

    suspend fun submitScholarApplicationOrCreate(
        name: String,
        title: String,
        credentials: String,
        bio: String,
        countryCode: String,
        countryName: String,
        division: String,
        district: String,
        upazila: String,
        unionName: String,
        address: String,
        phoneNumber: String,
        whatsappNumber: String,
        publicContactConsent: Boolean,
        languages: List<String>,
        domains: List<String>,
        modes: List<String>,
        availability: String,
        contactHint: String,
        assignedUid: String = "",
        verifyImmediatelyAsAdmin: Boolean = false
    ): Result<String> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val validation = SoulValidators.validateScholarSubmission(
            name = name,
            title = title,
            countryCode = countryCode,
            domains = domains,
            modes = modes,
            phoneNumber = phoneNumber,
            whatsappNumber = whatsappNumber
        )
        if (!validation.isValid) {
            return Result.failure(IllegalArgumentException(validation.errorMessage))
        }
        val isVerifiedNow = isAdmin && verifyImmediatelyAsAdmin
        val scholarId = SoulValidators.sanitizeId("sch", "${name}_${UUID.randomUUID().toString().take(8)}")
        val payload = hashMapOf<String, Any>(
            "scholarId" to scholarId,
            "name" to name.trim().take(100),
            "title" to title.trim().take(80),
            "credentials" to credentials.trim().take(240),
            "bio" to bio.trim().take(600),
            "countryCode" to countryCode.trim().uppercase().take(10),
            "countryName" to countryName.trim().take(80),
            "division" to division.trim().take(80),
            "district" to district.trim().take(80),
            "upazila" to upazila.trim().take(80),
            "unionName" to unionName.trim().take(80),
            "address" to address.trim().take(240),
            "phoneNumber" to phoneNumber.trim().take(32),
            "whatsappNumber" to whatsappNumber.trim().take(32),
            "publicContactConsent" to publicContactConsent,
            "languages" to languages.filter { it.isNotBlank() }.ifEmpty { listOf("bn", "en") }.take(10),
            "domains" to domains.distinct().take(7),
            "consultationModes" to modes.distinct().take(3),
            "availability" to availability.trim().take(160),
            "contactHint" to contactHint.trim().take(120),
            "status" to if (isVerifiedNow) ScholarStatus.VERIFIED.code else ScholarStatus.PENDING.code,
            "active" to isVerifiedNow,
            "submittedByUid" to uid,
            "verifiedByUid" to if (isVerifiedNow) uid else "",
            "assignedUid" to if (isAdmin) assignedUid.trim().take(128) else "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            firestore.collection(COL_SCHOLARS).document(scholarId).set(payload).await()
            Result.success(scholarId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "$COL_SCHOLARS/$scholarId")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateScholarDetails(
        scholarId: String,
        name: String,
        title: String,
        credentials: String,
        bio: String,
        countryCode: String,
        countryName: String,
        division: String,
        district: String,
        upazila: String,
        unionName: String,
        address: String,
        phoneNumber: String,
        whatsappNumber: String,
        publicContactConsent: Boolean,
        languages: List<String>,
        domains: List<String>,
        modes: List<String>,
        availability: String,
        contactHint: String,
        assignedUid: String
    ): Result<Unit> {
        runCatching { requireAdmin(); requireUid() }.getOrElse { return Result.failure(it) }
        val validation = SoulValidators.validateScholarSubmission(
            name = name,
            title = title,
            countryCode = countryCode,
            domains = domains,
            modes = modes,
            phoneNumber = phoneNumber,
            whatsappNumber = whatsappNumber
        )
        if (!validation.isValid) {
            return Result.failure(IllegalArgumentException(validation.errorMessage))
        }
        return try {
            firestore.collection(COL_SCHOLARS).document(scholarId).update(
                mapOf(
                    "name" to name.trim().take(100),
                    "title" to title.trim().take(80),
                    "credentials" to credentials.trim().take(240),
                    "bio" to bio.trim().take(600),
                    "countryCode" to countryCode.trim().uppercase().take(10),
                    "countryName" to countryName.trim().take(80),
                    "division" to division.trim().take(80),
                    "district" to district.trim().take(80),
                    "upazila" to upazila.trim().take(80),
                    "unionName" to unionName.trim().take(80),
                    "address" to address.trim().take(240),
                    "phoneNumber" to phoneNumber.trim().take(32),
                    "whatsappNumber" to whatsappNumber.trim().take(32),
                    "publicContactConsent" to publicContactConsent,
                    "languages" to languages.filter { it.isNotBlank() }.ifEmpty { listOf("bn", "en") }.take(10),
                    "domains" to domains.distinct().take(7),
                    "consultationModes" to modes.distinct().take(3),
                    "availability" to availability.trim().take(160),
                    "contactHint" to contactHint.trim().take(120),
                    "assignedUid" to assignedUid.trim().take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COL_SCHOLARS/$scholarId")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateScholarStatus(
        scholarId: String,
        status: ScholarStatus,
        active: Boolean
    ): Result<Unit> {
        val uid = runCatching { requireAdmin(); requireUid() }.getOrElse { return Result.failure(it) }
        return try {
            firestore.collection(COL_SCHOLARS).document(scholarId).update(
                mapOf(
                    "status" to status.code,
                    "active" to active,
                    "verifiedByUid" to if (status == ScholarStatus.VERIFIED) uid else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COL_SCHOLARS/$scholarId")
            Result.failure(e)
        }
    }

    suspend fun deleteScholar(scholarId: String): Result<Unit> {
        runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        return try {
            firestore.collection(COL_SCHOLARS).document(scholarId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "$COL_SCHOLARS/$scholarId")
            Result.failure(e)
        }
    }

    suspend fun submitSupportRequest(
        realName: String?,
        useAnonymousAlias: Boolean,
        domain: SoulDomain,
        scholarId: String,
        scholarName: String,
        unionLocationSummary: String,
        preferredMode: ConsultationMode,
        preferredTime: String,
        message: String,
        consentToShare: Boolean,
        urgencyLevel: RequestUrgency
    ): Result<String> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val validation = SoulValidators.validateSupportRequest(
            message = message,
            consentToShare = consentToShare,
            preferredTime = preferredTime,
            unionLocation = unionLocationSummary
        )
        if (!validation.isValid) {
            return Result.failure(IllegalArgumentException(validation.errorMessage))
        }
        val requestId = "req_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        val displayName = SoulValidators.resolveDisplayName(useAnonymousAlias, realName)
        val payload = hashMapOf<String, Any>(
            "requestId" to requestId,
            "userId" to uid,
            "userDisplayName" to displayName,
            "useAnonymousAlias" to useAnonymousAlias,
            "domain" to domain.code,
            "scholarId" to scholarId.trim().take(128),
            "scholarName" to scholarName.trim().take(100),
            "assignedScholarUid" to "",
            "unionLocationSummary" to unionLocationSummary.trim().take(200),
            "preferredMode" to preferredMode.code,
            "preferredTime" to preferredTime.trim().take(120),
            "message" to message.trim().take(1200),
            "consentToShare" to true,
            "urgencyLevel" to urgencyLevel.code,
            "status" to RequestStatus.OPEN.code,
            "adminOrScholarReply" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            firestore.collection(COL_REQUESTS).document(requestId).set(payload).await()
            Result.success(requestId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "$COL_REQUESTS/$requestId")
            Result.failure(e)
        }
    }

    suspend fun closeMySupportRequest(requestId: String): Result<Unit> {
        runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        return try {
            firestore.collection(COL_REQUESTS).document(requestId).update(
                mapOf(
                    "status" to RequestStatus.CLOSED.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COL_REQUESTS/$requestId")
            Result.failure(e)
        }
    }

    suspend fun deleteMySupportRequest(requestId: String): Result<Unit> {
        runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        return try {
            firestore.collection(COL_REQUESTS).document(requestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "$COL_REQUESTS/$requestId")
            Result.failure(e)
        }
    }

    suspend fun scholarUpdateAssignedRequest(
        requestId: String,
        status: RequestStatus,
        preferredTime: String,
        reply: String
    ): Result<Unit> {
        runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val allowed = if (status in listOf(RequestStatus.ASSIGNED, RequestStatus.SCHEDULED, RequestStatus.COMPLETED)) {
            status
        } else {
            RequestStatus.SCHEDULED
        }
        return try {
            firestore.collection(COL_REQUESTS).document(requestId).update(
                mapOf(
                    "status" to allowed.code,
                    "preferredTime" to preferredTime.trim().take(120),
                    "adminOrScholarReply" to reply.trim().take(1200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COL_REQUESTS/$requestId")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateSupportRequest(
        requestId: String,
        status: RequestStatus,
        assignedScholar: SoulScholarDoc?,
        preferredTime: String,
        reply: String
    ): Result<Unit> {
        runCatching { requireAdmin(); requireUid() }.getOrElse { return Result.failure(it) }
        val updates = hashMapOf<String, Any>(
            "status" to status.code,
            "preferredTime" to preferredTime.trim().take(120),
            "adminOrScholarReply" to reply.trim().take(1200),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (assignedScholar != null) {
            updates["scholarId"] = assignedScholar.resolvedScholarId()
            updates["scholarName"] = assignedScholar.name.take(100)
            updates["assignedScholarUid"] = assignedScholar.assignedUid.take(128)
        }
        return try {
            firestore.collection(COL_REQUESTS).document(requestId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COL_REQUESTS/$requestId")
            Result.failure(e)
        }
    }

    suspend fun sendRequestMessage(
        requestId: String,
        senderRole: String,
        senderLabel: String,
        text: String
    ): Result<String> {
        val uid = runCatching { requireUid() }.getOrElse { return Result.failure(it) }
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty."))
        val safeRole = when (senderRole.uppercase()) {
            "ADMIN" -> "ADMIN"
            "SCHOLAR" -> "SCHOLAR"
            else -> "USER"
        }
        val msgId = "msg_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val payload = hashMapOf<String, Any>(
            "messageId" to msgId,
            "senderUid" to uid,
            "senderRole" to safeRole,
            "senderLabel" to senderLabel.trim().ifBlank { safeRole }.take(100),
            "text" to cleanText.take(1000),
            "createdAt" to FieldValue.serverTimestamp()
        )
        return try {
            firestore.collection(COL_REQUESTS)
                .document(requestId)
                .collection(COL_MESSAGES)
                .document(msgId)
                .set(payload)
                .await()
            Result.success(msgId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "$COL_REQUESTS/$requestId/$COL_MESSAGES/$msgId")
            Result.failure(e)
        }
    }

    suspend fun adminSaveCourse(
        existingCourseId: String?,
        domain: SoulDomain,
        titleEn: String,
        titleBn: String,
        summaryEn: String,
        summaryBn: String,
        level: String,
        estimatedMinutes: Int,
        youtubeUrl: String,
        lessons: List<SoulLesson>,
        active: Boolean = true
    ): Result<String> {
        val uid = runCatching { requireAdmin(); requireUid() }.getOrElse { return Result.failure(it) }
        val validation = SoulValidators.validateCourseDraft(titleEn, titleBn, lessons, estimatedMinutes, youtubeUrl)
        if (!validation.isValid) {
            return Result.failure(IllegalArgumentException(validation.errorMessage))
        }
        val normalizedLessons = lessons
            .filter { it.titleEn.trim().length >= 3 || it.titleBn.trim().length >= 3 }
            .take(30)
            .mapIndexed { idx, l ->
                l.copy(
                    lessonId = l.lessonId.ifBlank { "l${idx + 1}" },
                    titleEn = l.titleEn.ifBlank { l.titleBn },
                    titleBn = l.titleBn.ifBlank { l.titleEn }
                ).toMap()
            }
        val isEdit = !existingCourseId.isNullOrBlank()
        val courseId = existingCourseId?.trim().takeIf { !it.isNullOrBlank() }
            ?: SoulValidators.sanitizeId("crs", "${titleEn}_${UUID.randomUUID().toString().take(6)}")
        val safeLevel = if (level in listOf("FOUNDATION", "PRACTICE", "MASTERY")) level else "FOUNDATION"
        return try {
            if (isEdit) {
                firestore.collection(COL_COURSES).document(courseId).update(
                    mapOf(
                        "domain" to domain.code,
                        "titleEn" to titleEn.trim().take(120),
                        "titleBn" to titleBn.trim().take(160),
                        "summaryEn" to summaryEn.trim().take(500),
                        "summaryBn" to summaryBn.trim().take(600),
                        "level" to safeLevel,
                        "estimatedMinutes" to estimatedMinutes.coerceIn(5, 600),
                        "youtubeUrl" to youtubeUrl.trim().take(300),
                        "lessons" to normalizedLessons,
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = hashMapOf<String, Any>(
                    "courseId" to courseId,
                    "domain" to domain.code,
                    "titleEn" to titleEn.trim().take(120),
                    "titleBn" to titleBn.trim().take(160),
                    "summaryEn" to summaryEn.trim().take(500),
                    "summaryBn" to summaryBn.trim().take(600),
                    "level" to safeLevel,
                    "estimatedMinutes" to estimatedMinutes.coerceIn(5, 600),
                    "youtubeUrl" to youtubeUrl.trim().take(300),
                    "lessons" to normalizedLessons,
                    "active" to active,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                firestore.collection(COL_COURSES).document(courseId).set(payload).await()
            }
            Result.success(courseId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, "$COL_COURSES/$courseId")
            Result.failure(e)
        }
    }

    suspend fun adminToggleCourseActive(courseId: String, active: Boolean): Result<Unit> {
        runCatching { requireAdmin(); requireUid() }.getOrElse { return Result.failure(it) }
        return try {
            firestore.collection(COL_COURSES).document(courseId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COL_COURSES/$courseId")
            Result.failure(e)
        }
    }

    suspend fun adminDeleteCourse(courseId: String): Result<Unit> {
        runCatching { requireAdmin(); requireUid() }.getOrElse { return Result.failure(it) }
        return try {
            firestore.collection(COL_COURSES).document(courseId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "$COL_COURSES/$courseId")
            Result.failure(e)
        }
    }

    // ------------------------------------------------------------------
    // Live Classes (Admin CMS)
    // ------------------------------------------------------------------

    suspend fun adminSaveLiveClass(
        existingClassId: String?,
        domain: SoulDomain,
        titleEn: String,
        titleBn: String,
        descriptionEn: String,
        descriptionBn: String,
        instructorName: String,
        scholarId: String,
        scheduledAtMillis: Long,
        durationMinutes: Int,
        status: LiveClassStatus,
        joinUrl: String,
        replayYoutubeUrl: String,
        active: Boolean = true
    ): Result<String> {
        val uid = runCatching { requireAdmin(); requireUid() }.getOrElse { return Result.failure(it) }
        val validation = SoulValidators.validateLiveClassDraft(
            titleEn = titleEn,
            titleBn = titleBn,
            instructorName = instructorName,
            durationMinutes = durationMinutes,
            joinUrl = joinUrl,
            replayYoutubeUrl = replayYoutubeUrl
        )
        if (!validation.isValid) {
            return Result.failure(IllegalArgumentException(validation.errorMessage))
        }
        val isEdit = !existingClassId.isNullOrBlank()
        val classId = existingClassId?.trim().takeIf { !it.isNullOrBlank() }
            ?: SoulValidators.sanitizeId("live", "${titleEn}_${UUID.randomUUID().toString().take(6)}")
        return try {
            if (isEdit) {
                firestore.collection(COL_LIVE_CLASSES).document(classId).update(
                    mapOf(
                        "domain" to domain.code,
                        "titleEn" to titleEn.trim().take(120),
                        "titleBn" to titleBn.trim().take(160),
                        "descriptionEn" to descriptionEn.trim().take(600),
                        "descriptionBn" to descriptionBn.trim().take(800),
                        "instructorName" to instructorName.trim().take(100),
                        "scholarId" to scholarId.trim().take(128),
                        "scheduledAtMillis" to scheduledAtMillis.coerceAtLeast(0L),
                        "durationMinutes" to durationMinutes.coerceIn(5, 360),
                        "status" to status.code,
                        "joinUrl" to joinUrl.trim().take(400),
                        "replayYoutubeUrl" to replayYoutubeUrl.trim().take(300),
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = hashMapOf<String, Any>(
                    "classId" to classId,
                    "domain" to domain.code,
                    "titleEn" to titleEn.trim().take(120),
                    "titleBn" to titleBn.trim().take(160),
                    "descriptionEn" to descriptionEn.trim().take(600),
                    "descriptionBn" to descriptionBn.trim().take(800),
                    "instructorName" to instructorName.trim().take(100),
                    "scholarId" to scholarId.trim().take(128),
                    "scheduledAtMillis" to scheduledAtMillis.coerceAtLeast(0L),
                    "durationMinutes" to durationMinutes.coerceIn(5, 360),
                    "status" to status.code,
                    "joinUrl" to joinUrl.trim().take(400),
                    "replayYoutubeUrl" to replayYoutubeUrl.trim().take(300),
                    "active" to active,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                firestore.collection(COL_LIVE_CLASSES).document(classId).set(payload).await()
            }
            Result.success(classId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, "$COL_LIVE_CLASSES/$classId")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateLiveClassStatus(classId: String, status: LiveClassStatus, active: Boolean = true): Result<Unit> {
        runCatching { requireAdmin(); requireUid() }.getOrElse { return Result.failure(it) }
        return try {
            firestore.collection(COL_LIVE_CLASSES).document(classId).update(
                mapOf(
                    "status" to status.code,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COL_LIVE_CLASSES/$classId")
            Result.failure(e)
        }
    }

    suspend fun adminDeleteLiveClass(classId: String): Result<Unit> {
        runCatching { requireAdmin(); requireUid() }.getOrElse { return Result.failure(it) }
        return try {
            firestore.collection(COL_LIVE_CLASSES).document(classId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "$COL_LIVE_CLASSES/$classId")
            Result.failure(e)
        }
    }

    companion object {
        const val COL_SCHOLARS = "soul_scholars"
        const val COL_COURSES = "soul_courses"
        const val COL_LIVE_CLASSES = "soul_live_classes"
        const val COL_REQUESTS = "soul_support_requests"
        const val COL_MESSAGES = "messages"
        const val COL_PROGRESS = "soul_progress"
    }
}
