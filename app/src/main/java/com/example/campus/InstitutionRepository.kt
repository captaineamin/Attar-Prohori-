package com.example.campus

import android.app.Application
import com.example.R
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class InstitutionRepository(application: Application) {

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        application.getString(R.string.firestore_database_id)
    )

    // --- Real-time listeners ---

    fun observeInstitution(instId: String): Flow<InstitutionDoc?> = callbackFlow {
        if (instId.isBlank()) {
            trySend(null)
            awaitClose {}
            return@callbackFlow
        }
        val path = "institutions/$instId"
        val reg = db.collection("institutions").document(instId)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, path)
                    return@addSnapshotListener
                }
                trySend(snap?.toObject(InstitutionDoc::class.java))
            }
        awaitClose { reg.remove() }
    }

    fun observeStaffInstitutions(uid: String): Flow<List<InstitutionDoc>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val path = "institutions"
        val reg = db.collection(path)
            .whereArrayContains("staffUids", uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(InstitutionDoc::class.java) }
                    ?.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeClasses(instId: String): Flow<List<InstitutionClassDoc>> = callbackFlow {
        if (instId.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val path = "institutions/$instId/classes"
        val reg = db.collection(path)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(InstitutionClassDoc::class.java) }
                    ?.sortedBy { it.name.lowercase() }
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeStudentsForStaff(instId: String, staffUid: String): Flow<List<InstitutionStudentDoc>> = callbackFlow {
        if (instId.isBlank() || staffUid.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val path = "institutions/$instId/students"
        val reg = db.collection(path)
            .whereArrayContains("staffUids", staffUid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(InstitutionStudentDoc::class.java) }
                    ?.sortedWith(compareBy({ it.className.lowercase() }, { it.rollNumber.lowercase() }, { it.studentName.lowercase() }))
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeSingleStudent(instId: String, studentUid: String): Flow<InstitutionStudentDoc?> = callbackFlow {
        if (instId.isBlank() || studentUid.isBlank()) {
            trySend(null)
            awaitClose {}
            return@callbackFlow
        }
        val path = "institutions/$instId/students/$studentUid"
        val reg = db.collection("institutions").document(instId)
            .collection("students").document(studentUid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, path)
                    return@addSnapshotListener
                }
                trySend(snap?.toObject(InstitutionStudentDoc::class.java))
            }
        awaitClose { reg.remove() }
    }

    fun observeNotices(instId: String): Flow<List<InstitutionNoticeDoc>> = callbackFlow {
        if (instId.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val path = "institutions/$instId/notices"
        val reg = db.collection(path)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(InstitutionNoticeDoc::class.java) }
                    ?.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    ?.take(40)
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeExceptionsForStaff(instId: String, staffUid: String): Flow<List<InstitutionExceptionDoc>> = callbackFlow {
        if (instId.isBlank() || staffUid.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val path = "institutions/$instId/exceptions"
        val reg = db.collection(path)
            .whereArrayContains("staffUids", staffUid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(InstitutionExceptionDoc::class.java) }
                    ?.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeExceptionsForStudent(instId: String, studentUid: String): Flow<List<InstitutionExceptionDoc>> = callbackFlow {
        if (instId.isBlank() || studentUid.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val path = "institutions/$instId/exceptions"
        val reg = db.collection(path)
            .whereEqualTo("studentUid", studentUid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(InstitutionExceptionDoc::class.java) }
                    ?.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    ?.take(20)
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    // --- Admin / Institution Creation ---

    suspend fun createInstitution(
        adminUid: String,
        adminName: String,
        name: String,
        type: InstitutionType,
        city: String
    ): Result<InstitutionDoc> {
        val cleanName = name.trim().take(100)
        val cleanCity = city.trim().take(80)
        val cleanAdminName = adminName.trim().ifEmpty { "Principal" }.take(80)
        if (cleanName.length < 3) {
            return Result.failure(IllegalArgumentException("Institution name must be at least 3 characters."))
        }
        val instId = "inst_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val prefix = when (type) {
            InstitutionType.SCHOOL -> "SCH"
            InstitutionType.COLLEGE -> "COL"
            InstitutionType.MADRASA -> "MAD"
            InstitutionType.COACHING -> "CCH"
            InstitutionType.UNIVERSITY -> "UNI"
            InstitutionType.OTHER -> "INS"
        }
        val joinCode = InstitutionPolicyEngine.generateCode(prefix, 5)
        val teacherCode = InstitutionPolicyEngine.generateCode("TCH", 5)

        val instRef = db.collection("institutions").document(instId)
        val studentCodeRef = db.collection("institution_codes").document(joinCode)
        val teacherCodeRef = db.collection("institution_codes").document(teacherCode)

        val payload = hashMapOf<String, Any>(
            "instId" to instId,
            "name" to cleanName,
            "type" to type.code,
            "city" to cleanCity,
            "joinCode" to joinCode,
            "teacherInviteCode" to teacherCode,
            "adminUid" to adminUid,
            "adminName" to cleanAdminName,
            "staffUids" to listOf(adminUid),
            "studentCount" to 0,
            "protectionLocked" to true,
            "adultBlockForced" to true,
            "reelsBlockForced" to true,
            "youtubeStudyForced" to false,
            "examLockActive" to false,
            "examLockUntilMillis" to 0L,
            "examLockLabel" to "",
            "classScheduleEnabled" to false,
            "classStartMinute" to (9 * 60),
            "classEndMinute" to (14 * 60),
            "classActiveDays" to InstitutionPolicyEngine.DEFAULT_SCHOOL_DAYS_BD,
            "dailyLimitMinutes" to 0,
            "blockedDomains" to emptyList<String>(),
            "allowedYouTubeChannels" to emptyList<String>(),
            "blockedAppPackages" to emptyList<String>(),
            "noticeTitle" to "",
            "noticeMessage" to "",
            "noticeUpdatedAtMillis" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            val batch = db.batch()
            batch.set(instRef, payload)
            batch.set(
                studentCodeRef,
                hashMapOf(
                    "code" to joinCode,
                    "instId" to instId,
                    "instName" to cleanName,
                    "instType" to type.code,
                    "role" to CampusRole.STUDENT.code,
                    "createdByUid" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                teacherCodeRef,
                hashMapOf(
                    "code" to teacherCode,
                    "instId" to instId,
                    "instName" to cleanName,
                    "instType" to type.code,
                    "role" to CampusRole.TEACHER.code,
                    "createdByUid" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(
                InstitutionDoc(
                    instId = instId,
                    name = cleanName,
                    type = type.code,
                    city = cleanCity,
                    joinCode = joinCode,
                    teacherInviteCode = teacherCode,
                    adminUid = adminUid,
                    adminName = cleanAdminName,
                    staffUids = listOf(adminUid)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "institutions/$instId")
            Result.failure(e)
        }
    }

    // --- Code Lookup & Enrollment ---

    suspend fun lookupCode(rawCode: String): Result<InstitutionCodeDoc> {
        val code = InstitutionPolicyEngine.normalizeCode(rawCode)
        if (!InstitutionPolicyEngine.isValidCode(code)) {
            return Result.failure(IllegalArgumentException("Enter a valid 6–12 character Campus Code."))
        }
        val path = "institution_codes/$code"
        return try {
            val snap = db.collection("institution_codes").document(code).get().await()
            val doc = snap.toObject(InstitutionCodeDoc::class.java)
                ?: return Result.failure(IllegalStateException("Campus code not found. Double-check with your institution."))
            Result.success(doc)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun fetchClassesOnce(instId: String): Result<List<InstitutionClassDoc>> {
        val path = "institutions/$instId/classes"
        return try {
            val snap = db.collection(path).get().await()
            val list = snap.documents
                .mapNotNull { it.toObject(InstitutionClassDoc::class.java) }
                .sortedBy { it.name.lowercase() }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun joinAsTeacher(teacherUid: String, rawCode: String): Result<InstitutionDoc> {
        return try {
            val codeDoc = lookupCode(rawCode).getOrThrow()
            if (codeDoc.role != CampusRole.TEACHER.code) {
                return Result.failure(IllegalArgumentException("That code is for Students. Ask your Principal for the Teacher Invite Code."))
            }
            val instRef = db.collection("institutions").document(codeDoc.instId)
            val instSnap = instRef.get().await()
            val inst = instSnap.toObject(InstitutionDoc::class.java)
                ?: return Result.failure(IllegalStateException("Institution record not found."))
            if (teacherUid !in inst.staffUids) {
                if (inst.staffUids.size >= InstitutionPolicyEngine.MAX_STAFF_UIDS) {
                    return Result.failure(IllegalStateException("Staff limit (${InstitutionPolicyEngine.MAX_STAFF_UIDS}) reached for this institution."))
                }
                val updatedStaff = (inst.staffUids + teacherUid).distinct()
                instRef.update(
                    mapOf(
                        "staffUids" to updatedStaff,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(inst.copy(staffUids = updatedStaff))
            }
            Result.success(inst)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "institutions")
            Result.failure(e)
        }
    }

    suspend fun enrollAsStudent(
        studentUid: String,
        studentName: String,
        rollNumber: String,
        rawCode: String,
        classDoc: InstitutionClassDoc?,
        guardianConsentGiven: Boolean,
        accessibilityEnabled: Boolean
    ): Result<Pair<InstitutionDoc, InstitutionStudentDoc>> {
        if (!guardianConsentGiven) {
            return Result.failure(IllegalArgumentException("Student / Guardian consent must be accepted to enroll."))
        }
        val cleanName = studentName.trim().ifEmpty { "Student" }.take(80)
        val cleanRoll = rollNumber.trim().take(24)
        return try {
            val codeDoc = lookupCode(rawCode).getOrThrow()
            if (codeDoc.role != CampusRole.STUDENT.code) {
                return Result.failure(IllegalArgumentException("That code is for Teachers. Please use the Student Join Code."))
            }
            val instRef = db.collection("institutions").document(codeDoc.instId)
            val inst = instRef.get().await().toObject(InstitutionDoc::class.java)
                ?: return Result.failure(IllegalStateException("Institution not found."))
            val studentRef = instRef.collection("students").document(studentUid)
            val existing = studentRef.get().await()
            val classId = classDoc?.classId.orEmpty()
            val className = classDoc?.name.orEmpty().ifBlank { "General" }
            val nowMillis = System.currentTimeMillis()
            val payload = hashMapOf<String, Any>(
                "studentUid" to studentUid,
                "instId" to inst.instId,
                "adminUid" to inst.adminUid,
                "staffUids" to inst.staffUids,
                "classId" to classId,
                "className" to className.take(60),
                "studentName" to cleanName,
                "rollNumber" to cleanRoll,
                "guardianConsentGiven" to true,
                "status" to "ACTIVE",
                "todayScreenMinutes" to 0,
                "blockedAttempts" to 0,
                "accessibilityEnabled" to accessibilityEnabled,
                "lastSyncAtMillis" to nowMillis,
                "individualPaused" to false,
                "approvedExceptionUntilMillis" to 0L,
                "studentNote" to "",
                "createdAt" to (existing.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                studentRef.update(
                    mapOf(
                        "classId" to classId,
                        "className" to className.take(60),
                        "studentName" to cleanName,
                        "rollNumber" to cleanRoll,
                        "guardianConsentGiven" to true,
                        "status" to "ACTIVE",
                        "accessibilityEnabled" to accessibilityEnabled,
                        "lastSyncAtMillis" to nowMillis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                studentRef.set(payload).await()
            }
            val studentObj = InstitutionStudentDoc(
                studentUid = studentUid,
                instId = inst.instId,
                adminUid = inst.adminUid,
                staffUids = inst.staffUids,
                classId = classId,
                className = className,
                studentName = cleanName,
                rollNumber = cleanRoll,
                guardianConsentGiven = true,
                status = "ACTIVE",
                accessibilityEnabled = accessibilityEnabled,
                lastSyncAtMillis = nowMillis
            )
            Result.success(inst to studentObj)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "institutions/students/$studentUid")
            Result.failure(e)
        }
    }

    // --- Admin Sync Staff Access Across Subcollections (keeps zero-get list queries accurate) ---

    suspend fun syncStaffUidsAcrossSubcollections(
        instId: String,
        staffUids: List<String>
    ): Result<Int> {
        val instRef = db.collection("institutions").document(instId)
        val cleanStaff = staffUids.distinct().take(InstitutionPolicyEngine.MAX_STAFF_UIDS)
        var updatedCount = 0
        return try {
            val classes = instRef.collection("classes").get().await()
            val students = instRef.collection("students").get().await()
            val exceptions = instRef.collection("exceptions").get().await()
            val batch = db.batch()
            classes.documents.forEach { doc ->
                val cur = (doc.get("staffUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                if (cur.toSet() != cleanStaff.toSet()) {
                    batch.update(doc.reference, mapOf("staffUids" to cleanStaff, "updatedAt" to FieldValue.serverTimestamp()))
                    updatedCount++
                }
            }
            students.documents.forEach { doc ->
                val cur = (doc.get("staffUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                if (cur.toSet() != cleanStaff.toSet()) {
                    batch.update(doc.reference, mapOf("staffUids" to cleanStaff, "updatedAt" to FieldValue.serverTimestamp()))
                    updatedCount++
                }
            }
            exceptions.documents.forEach { doc ->
                val cur = (doc.get("staffUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                if (cur.toSet() != cleanStaff.toSet()) {
                    batch.update(doc.reference, mapOf("staffUids" to cleanStaff, "updatedAt" to FieldValue.serverTimestamp()))
                    updatedCount++
                }
            }
            if (updatedCount > 0) batch.commit().await()
            Result.success(updatedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "institutions/$instId")
            Result.failure(e)
        }
    }

    // --- Admin Policy Mutations ---

    suspend fun updateInstitutionPolicy(
        instId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        val path = "institutions/$instId"
        val clean = updates.toMutableMap().apply {
            put("updatedAt", FieldValue.serverTimestamp())
        }
        return try {
            db.collection("institutions").document(instId).update(clean).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setExamLock(
        instId: String,
        active: Boolean,
        durationMinutes: Int,
        label: String
    ): Result<Unit> {
        val now = System.currentTimeMillis()
        val untilMillis = if (active && durationMinutes > 0) now + durationMinutes * 60_000L else 0L
        return updateInstitutionPolicy(
            instId = instId,
            updates = mapOf(
                "examLockActive" to active,
                "examLockUntilMillis" to untilMillis,
                "examLockLabel" to label.trim().ifEmpty { "Exam Focus Lock" }.take(60)
            )
        )
    }

    // --- Classes ---

    suspend fun createClass(
        inst: InstitutionDoc,
        name: String,
        teacherName: String
    ): Result<InstitutionClassDoc> {
        val cleanName = name.trim().take(60)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Class / Batch name is required."))
        }
        val classId = "cls_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val classCode = InstitutionPolicyEngine.generateCode("CLS", 4)
        val docRef = db.collection("institutions").document(inst.instId).collection("classes").document(classId)
        val payload = hashMapOf<String, Any>(
            "classId" to classId,
            "instId" to inst.instId,
            "name" to cleanName,
            "classCode" to classCode,
            "adminUid" to inst.adminUid,
            "teacherUid" to "",
            "teacherName" to teacherName.trim().take(80),
            "staffUids" to inst.staffUids.take(InstitutionPolicyEngine.MAX_STAFF_UIDS),
            "overrideExamLockActive" to false,
            "overrideExamLockUntilMillis" to 0L,
            "overrideScheduleEnabled" to false,
            "overrideStartMinute" to inst.classStartMinute,
            "overrideEndMinute" to inst.classEndMinute,
            "overrideBlockedDomains" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).await()
            Result.success(
                InstitutionClassDoc(
                    classId = classId,
                    instId = inst.instId,
                    name = cleanName,
                    classCode = classCode,
                    adminUid = inst.adminUid,
                    teacherName = teacherName.trim().take(80),
                    staffUids = inst.staffUids
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "institutions/${inst.instId}/classes/$classId")
            Result.failure(e)
        }
    }

    suspend fun toggleClassExamLock(
        instId: String,
        classId: String,
        active: Boolean,
        durationMinutes: Int
    ): Result<Unit> {
        val until = if (active && durationMinutes > 0) System.currentTimeMillis() + durationMinutes * 60_000L else 0L
        val path = "institutions/$instId/classes/$classId"
        return try {
            db.collection("institutions").document(instId).collection("classes").document(classId)
                .update(
                    mapOf(
                        "overrideExamLockActive" to active,
                        "overrideExamLockUntilMillis" to until,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteClass(instId: String, classId: String): Result<Unit> {
        val path = "institutions/$instId/classes/$classId"
        return try {
            db.collection("institutions").document(instId).collection("classes").document(classId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Students ---

    suspend fun setStudentPaused(
        instId: String,
        studentUid: String,
        paused: Boolean
    ): Result<Unit> {
        val path = "institutions/$instId/students/$studentUid"
        return try {
            db.collection("institutions").document(instId).collection("students").document(studentUid)
                .update(
                    mapOf(
                        "individualPaused" to paused,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeStudent(instId: String, studentUid: String): Result<Unit> {
        val path = "institutions/$instId/students/$studentUid"
        return try {
            db.collection("institutions").document(instId).collection("students").document(studentUid)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun pushStudentTelemetry(
        instId: String,
        studentUid: String,
        todayScreenMinutes: Int,
        blockedAttempts: Int,
        accessibilityEnabled: Boolean
    ): Result<Unit> {
        val path = "institutions/$instId/students/$studentUid"
        return try {
            db.collection("institutions").document(instId).collection("students").document(studentUid)
                .update(
                    mapOf(
                        "todayScreenMinutes" to todayScreenMinutes.coerceIn(0, 1440),
                        "blockedAttempts" to blockedAttempts.coerceIn(0, 1_000_000),
                        "accessibilityEnabled" to accessibilityEnabled,
                        "lastSyncAtMillis" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                Result.failure(e)
            } else {
                handleFirestoreError(e, OperationType.UPDATE, path)
                Result.failure(e)
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Notices ---

    suspend fun broadcastNotice(
        inst: InstitutionDoc,
        authorUid: String,
        authorName: String,
        title: String,
        body: String,
        targetClassId: String,
        priority: NoticePriority
    ): Result<Unit> {
        val cleanTitle = title.trim().take(100)
        val cleanBody = body.trim().take(400)
        if (cleanTitle.isEmpty() || cleanBody.isEmpty()) {
            return Result.failure(IllegalArgumentException("Notice title and message are required."))
        }
        val noticeId = "ntc_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val instRef = db.collection("institutions").document(inst.instId)
        val noticeRef = instRef.collection("notices").document(noticeId)
        return try {
            val batch = db.batch()
            batch.set(
                noticeRef,
                hashMapOf(
                    "noticeId" to noticeId,
                    "instId" to inst.instId,
                    "adminUid" to inst.adminUid,
                    "staffUids" to inst.staffUids.take(InstitutionPolicyEngine.MAX_STAFF_UIDS),
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "targetClassId" to targetClassId.take(64),
                    "priority" to priority.code,
                    "authorUid" to authorUid,
                    "authorName" to authorName.trim().ifEmpty { "Staff" }.take(80),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            // Only Institution Admin updates the summary banner directly on institution doc;
            // teachers still post to notices subcollection cleanly.
            if (authorUid == inst.adminUid) {
                batch.update(
                    instRef,
                    mapOf(
                        "noticeTitle" to cleanTitle,
                        "noticeMessage" to cleanBody,
                        "noticeUpdatedAtMillis" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "institutions/${inst.instId}/notices/$noticeId")
            Result.failure(e)
        }
    }

    suspend fun deleteNotice(instId: String, noticeId: String): Result<Unit> {
        return try {
            db.collection("institutions").document(instId).collection("notices").document(noticeId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "institutions/$instId/notices/$noticeId")
            Result.failure(e)
        }
    }

    // --- Student Exception / Leave Requests ---

    suspend fun submitExceptionRequest(
        instId: String,
        student: InstitutionStudentDoc,
        reason: String,
        requestedMinutes: Int
    ): Result<Unit> {
        val cleanReason = reason.trim().take(240)
        if (cleanReason.length < 4) {
            return Result.failure(IllegalArgumentException("Please enter a short reason for your request."))
        }
        val safeMins = requestedMinutes.coerceIn(5, 180)
        val exceptionId = "exc_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val ref = db.collection("institutions").document(instId).collection("exceptions").document(exceptionId)
        return try {
            ref.set(
                hashMapOf(
                    "exceptionId" to exceptionId,
                    "instId" to instId,
                    "adminUid" to student.adminUid,
                    "staffUids" to student.staffUids.take(InstitutionPolicyEngine.MAX_STAFF_UIDS),
                    "studentUid" to student.studentUid,
                    "studentName" to student.studentName.take(80),
                    "rollNumber" to student.rollNumber.take(24),
                    "classId" to student.classId.take(64),
                    "reason" to cleanReason,
                    "requestedMinutes" to safeMins,
                    "status" to ExceptionStatus.PENDING.code,
                    "reviewedByUid" to "",
                    "reviewedByName" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "institutions/$instId/exceptions/$exceptionId")
            Result.failure(e)
        }
    }

    suspend fun reviewExceptionRequest(
        instId: String,
        request: InstitutionExceptionDoc,
        approve: Boolean,
        reviewerUid: String,
        reviewerName: String
    ): Result<Unit> {
        val instRef = db.collection("institutions").document(instId)
        val excRef = instRef.collection("exceptions").document(request.exceptionId)
        val studentRef = instRef.collection("students").document(request.studentUid)
        return try {
            val batch = db.batch()
            batch.update(
                excRef,
                mapOf(
                    "status" to if (approve) ExceptionStatus.APPROVED.code else ExceptionStatus.REJECTED.code,
                    "reviewedByUid" to reviewerUid,
                    "reviewedByName" to reviewerName.trim().ifEmpty { "Staff" }.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve) {
                val untilMillis = System.currentTimeMillis() + request.requestedMinutes.coerceIn(5, 180) * 60_000L
                batch.update(
                    studentRef,
                    mapOf(
                        "approvedExceptionUntilMillis" to untilMillis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "institutions/$instId/exceptions/${request.exceptionId}")
            Result.failure(e)
        }
    }
}
