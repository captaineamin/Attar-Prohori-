package com.example.parental

import android.app.Application
import com.example.R
import com.example.data.local.GuardSettingsState
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.engine.AdultFilterEngine
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Locale

class ParentalControlRepository(application: Application) {

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        application.getString(R.string.firestore_database_id)
    )

    fun observeParentLinkedChildren(parentUid: String): Flow<List<ParentalLinkDoc>> = callbackFlow {
        val path = "parental_links"
        val reg = db.collection(path)
            .whereEqualTo("parentUid", parentUid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(ParentalLinkDoc::class.java) }
                    ?.sortedByDescending { it.childLastSyncAtMillis }
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeChildLink(childUid: String): Flow<ParentalLinkDoc?> = callbackFlow {
        val path = "parental_links/$childUid"
        val reg = db.collection("parental_links")
            .document(childUid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, path)
                    return@addSnapshotListener
                }
                trySend(snap?.toObject(ParentalLinkDoc::class.java))
            }
        awaitClose { reg.remove() }
    }

    suspend fun ensureChildLinkPublished(
        childUid: String,
        childName: String,
        pairingCode: String,
        settings: GuardSettingsState
    ): Result<Unit> {
        val cleanCode = pairingCode.trim().uppercase(Locale.US)
        val cleanName = childName.trim().ifEmpty { "Child Phone" }.take(80)
        val linkPath = "parental_links/$childUid"
        return try {
            val linkRef = db.collection("parental_links").document(childUid)
            val existing = linkRef.get().await()
            val codeRef = db.collection("parental_pairing_codes").document(cleanCode)
            if (!existing.exists()) {
                val batch = db.batch()
                batch.set(
                    linkRef,
                    hashMapOf(
                        "childUid" to childUid,
                        "childName" to cleanName,
                        "parentUid" to "",
                        "parentName" to "",
                        "pairingCode" to cleanCode,
                        "protectionLocked" to settings.childProtectionLocked,
                        "blockAdultWebsitesForced" to settings.childForcedShield,
                        "reelsBlockForced" to settings.childForcedReelsBlock,
                        "youtubeStudyForced" to settings.childForcedYouTubeStudy,
                        "instantLockActive" to false,
                        "dailyScreenLimitMinutes" to settings.childDailyLimitMinutes.coerceIn(0, 720),
                        "bedtimeEnabled" to settings.childBedtimeEnabled,
                        "bedtimeStartMinute" to settings.childBedtimeStartMinute.coerceIn(0, 1439),
                        "bedtimeEndMinute" to settings.childBedtimeEndMinute.coerceIn(0, 1439),
                        "blockedDomains" to settings.childBlockedDomains.take(30),
                        "childTodayScreenMinutes" to 0,
                        "childBlockedAttempts" to 0,
                        "childLastSyncAtMillis" to System.currentTimeMillis(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    codeRef,
                    hashMapOf(
                        "code" to cleanCode,
                        "childUid" to childUid,
                        "childName" to cleanName,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            } else {
                val oldCode = existing.getString("pairingCode").orEmpty()
                if (oldCode != cleanCode) {
                    val codeSnap = runCatching { codeRef.get().await() }.getOrNull()
                    if (codeSnap == null || !codeSnap.exists()) {
                        codeRef.set(
                            hashMapOf(
                                "code" to cleanCode,
                                "childUid" to childUid,
                                "childName" to cleanName,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    linkRef.update(
                        mapOf(
                            "pairingCode" to cleanCode,
                            "childName" to cleanName,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    val existingCodeSnap = runCatching { codeRef.get().await() }.getOrNull()
                    if (existingCodeSnap == null || !existingCodeSnap.exists()) {
                        codeRef.set(
                            hashMapOf(
                                "code" to cleanCode,
                                "childUid" to childUid,
                                "childName" to cleanName,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, linkPath)
            Result.failure(e)
        }
    }

    suspend fun pushLocalChildPolicyIfUnlinked(
        childUid: String,
        childName: String,
        pairingCode: String,
        protectionLocked: Boolean,
        forcedShield: Boolean,
        forcedReelsBlock: Boolean,
        forcedYouTubeStudy: Boolean,
        dailyLimitMinutes: Int,
        bedtimeEnabled: Boolean,
        bedtimeStartMinute: Int,
        bedtimeEndMinute: Int,
        blockedDomains: Set<String>
    ): Result<Unit> {
        val linkPath = "parental_links/$childUid"
        return try {
            val linkRef = db.collection("parental_links").document(childUid)
            val snap = linkRef.get().await()
            if (!snap.exists()) {
                return Result.success(Unit)
            }
            val parentUid = snap.getString("parentUid").orEmpty()
            if (parentUid.isNotBlank()) {
                return Result.success(Unit)
            }
            linkRef.update(
                mapOf(
                    "childName" to childName.trim().ifEmpty { "Child Phone" }.take(80),
                    "pairingCode" to pairingCode.trim().uppercase(Locale.US),
                    "protectionLocked" to protectionLocked,
                    "blockAdultWebsitesForced" to forcedShield,
                    "reelsBlockForced" to forcedReelsBlock,
                    "youtubeStudyForced" to forcedYouTubeStudy,
                    "instantLockActive" to false,
                    "dailyScreenLimitMinutes" to dailyLimitMinutes.coerceIn(0, 720),
                    "bedtimeEnabled" to bedtimeEnabled,
                    "bedtimeStartMinute" to bedtimeStartMinute.coerceIn(0, 1439),
                    "bedtimeEndMinute" to bedtimeEndMinute.coerceIn(0, 1439),
                    "blockedDomains" to blockedDomains.take(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, linkPath)
            Result.failure(e)
        }
    }

    suspend fun syncChildTelemetry(
        childUid: String,
        childName: String,
        pairingCode: String,
        todayScreenMinutes: Int,
        blockedAttempts: Int
    ): Result<Unit> {
        val linkPath = "parental_links/$childUid"
        return try {
            val linkRef = db.collection("parental_links").document(childUid)
            val snap = linkRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            linkRef.update(
                mapOf(
                    "childName" to childName.trim().ifEmpty { "Child Phone" }.take(80),
                    "pairingCode" to pairingCode.trim().uppercase(Locale.US),
                    "childTodayScreenMinutes" to todayScreenMinutes.coerceIn(0, 1440),
                    "childBlockedAttempts" to blockedAttempts.coerceIn(0, 1_000_000),
                    "childLastSyncAtMillis" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, linkPath)
            Result.failure(e)
        }
    }

    suspend fun linkChildByPairingCode(
        parentUid: String,
        parentName: String,
        rawCode: String
    ): Result<ParentalLinkDoc> {
        val code = rawCode.trim().uppercase(Locale.US)
        if (!code.matches(Regex("^[A-Z0-9]{6,12}$"))) {
            return Result.failure(IllegalArgumentException("Enter the 6–12 character Child Pairing Code."))
        }
        val codePath = "parental_pairing_codes/$code"
        return try {
            val codeSnap = db.collection("parental_pairing_codes").document(code).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalStateException("Pairing code not found. Ask the child device to open Child Mode first."))
            }
            val childUid = codeSnap.getString("childUid").orEmpty()
            if (childUid.isBlank()) {
                return Result.failure(IllegalStateException("Invalid pairing code record."))
            }
            if (childUid == parentUid) {
                return Result.failure(IllegalStateException("Use a separate Google account on the Child's phone to pair remotely."))
            }
            val linkPath = "parental_links/$childUid"
            val linkRef = db.collection("parental_links").document(childUid)
            val linkSnap = linkRef.get().await()
            if (!linkSnap.exists()) {
                return Result.failure(IllegalStateException("Child device supervision profile is missing."))
            }
            val existingParent = linkSnap.getString("parentUid").orEmpty()
            if (existingParent.isNotBlank() && existingParent != parentUid) {
                return Result.failure(IllegalStateException("This child device is already paired with another parent."))
            }
            val cleanParentName = parentName.trim().ifEmpty { "Parent Controller" }.take(80)
            if (existingParent.isBlank()) {
                linkRef.update(
                    mapOf(
                        "parentUid" to parentUid,
                        "parentName" to cleanParentName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val updatedSnap = linkRef.get().await()
            val doc = updatedSnap.toObject(ParentalLinkDoc::class.java)
                ?: return Result.failure(IllegalStateException("Unable to read linked child profile."))
            Result.success(doc)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.WRITE, codePath)
            Result.failure(e)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, codePath)
            Result.failure(e)
        }
    }

    suspend fun updateChildPolicyAsParent(
        childUid: String,
        parentName: String,
        protectionLocked: Boolean,
        blockAdultWebsitesForced: Boolean,
        reelsBlockForced: Boolean,
        youtubeStudyForced: Boolean,
        instantLockActive: Boolean,
        dailyScreenLimitMinutes: Int,
        bedtimeEnabled: Boolean,
        bedtimeStartMinute: Int,
        bedtimeEndMinute: Int,
        blockedDomains: List<String>
    ): Result<Unit> {
        val linkPath = "parental_links/$childUid"
        val cleanedDomains = blockedDomains
            .asSequence()
            .map { AdultFilterEngine.normalizeDomainInput(it) }
            .filter { it.length >= 3 }
            .distinct()
            .take(30)
            .toList()
        return try {
            db.collection("parental_links").document(childUid).update(
                mapOf(
                    "parentName" to parentName.trim().ifEmpty { "Parent Controller" }.take(80),
                    "protectionLocked" to protectionLocked,
                    "blockAdultWebsitesForced" to blockAdultWebsitesForced,
                    "reelsBlockForced" to reelsBlockForced,
                    "youtubeStudyForced" to youtubeStudyForced,
                    "instantLockActive" to instantLockActive,
                    "dailyScreenLimitMinutes" to dailyScreenLimitMinutes.coerceIn(0, 720),
                    "bedtimeEnabled" to bedtimeEnabled,
                    "bedtimeStartMinute" to bedtimeStartMinute.coerceIn(0, 1439),
                    "bedtimeEndMinute" to bedtimeEndMinute.coerceIn(0, 1439),
                    "blockedDomains" to cleanedDomains,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, linkPath)
            Result.failure(e)
        }
    }

    suspend fun unlinkChildAsParent(childUid: String): Result<Unit> {
        val linkPath = "parental_links/$childUid"
        return try {
            db.collection("parental_links").document(childUid).update(
                mapOf(
                    "parentUid" to "",
                    "parentName" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, linkPath)
            Result.failure(e)
        }
    }
}
