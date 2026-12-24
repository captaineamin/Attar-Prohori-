package com.example.data.remote

import android.content.Context
import com.example.R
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
import java.util.UUID

class BillingRepository(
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
            ?: throw IllegalStateException("Please sign in with Google before upgrading.")
    }

    fun observeMyPaymentRequests(uid: String): Flow<List<PaymentRequestDoc>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank." }
        val path = "payment_requests"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .limit(25)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PaymentRequestDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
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
                    throw (firestoreError ?: error)
                }
        )
    }

    suspend fun submitPaymentRequest(
        planTier: SubscriptionTier,
        amountBdt: Int,
        method: PaymentMethod,
        senderNumber: String,
        trxId: String,
        note: String
    ): Result<Unit> {
        val requestId = "pay_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val path = "payment_requests/$requestId"
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Please sign in with Google first.")
            val uid = user.uid
            val cleanSender = senderNumber.trim()
            val cleanTrxId = trxId.trim().uppercase()
            require(planTier != SubscriptionTier.FREE) { "Select Monthly, Yearly, or Lifetime plan." }
            require(amountBdt in 1..1_000_000) { "Invalid payment amount." }
            require(cleanSender.length in 4..30) { "Enter a valid sender mobile number." }
            require(cleanTrxId.length in 4..40) { "Enter a valid transaction ID (TrxID)." }

            val safeName = (user.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Attar Prohori User").take(100)
            val safeEmail = (user.email?.trim() ?: "").take(160)
            val payload = mapOf(
                "userId" to uid,
                "userName" to safeName,
                "userEmail" to safeEmail,
                "planTier" to planTier.code,
                "amountBdt" to amountBdt,
                "method" to method.code,
                "senderNumber" to cleanSender,
                "trxId" to cleanTrxId,
                "note" to note.trim().take(200),
                "status" to PaymentRequestStatus.PENDING.code,
                "adminFeedback" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("payment_requests").document(requestId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemLicenseCode(rawCode: String): Result<Pair<LicenseCodeDoc, Long>> {
        val cleanCode = rawCode.trim().uppercase()
        val path = "license_codes/$cleanCode"
        return try {
            val uid = requireUserId()
            require(cleanCode.matches(Regex("^[A-Z0-9_-]{4,40}$"))) {
                "Enter a valid license key (4–40 letters, numbers, or dashes)."
            }
            val user = auth.currentUser
            val safeName = (user?.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Attar Prohori User").take(100)

            val codeRef = db.collection("license_codes").document(cleanCode)
            val redemptionRef = codeRef.collection("redemptions").document(uid)
            val userRef = db.collection("users").document(uid)

            val resultPair = db.runTransaction { tx ->
                val codeSnap = tx.get(codeRef)
                if (!codeSnap.exists()) {
                    throw IllegalArgumentException("License code '$cleanCode' was not found.")
                }
                val active = codeSnap.getBoolean("active") == true
                if (!active) {
                    throw IllegalStateException("This license code is currently inactive.")
                }
                val usedCount = (codeSnap.getLong("usedCount") ?: 0L).toInt()
                val maxUses = (codeSnap.getLong("maxUses") ?: 0L).toInt()
                if (usedCount >= maxUses) {
                    throw IllegalStateException("All seats for '$cleanCode' have already been claimed.")
                }

                val redemptionSnap = tx.get(redemptionRef)
                if (redemptionSnap.exists()) {
                    throw IllegalStateException("You have already activated '$cleanCode' on this account.")
                }

                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) {
                    throw IllegalStateException("Account sync is still finishing. Please wait a second and try again.")
                }
                if (userSnap.getBoolean("accountSuspended") == true) {
                    throw IllegalStateException("Suspended accounts cannot activate license codes.")
                }

                val tier = SubscriptionTier.fromCode(codeSnap.getString("tier")).let {
                    if (it == SubscriptionTier.FREE) SubscriptionTier.MONTHLY else it
                }
                val durationDays = (codeSnap.getLong("durationDays") ?: 30L).toInt()
                    .coerceIn(if (tier == SubscriptionTier.LIFETIME) 0 else 1, 3650)
                val now = System.currentTimeMillis()
                val expiresAtMillis = if (tier == SubscriptionTier.LIFETIME) {
                    0L
                } else {
                    now + durationDays.toLong() * 86_400_000L
                }

                tx.set(
                    redemptionRef,
                    mapOf(
                        "uid" to uid,
                        "code" to cleanCode,
                        "userName" to safeName,
                        "redeemedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    codeRef,
                    mapOf(
                        "usedCount" to (usedCount + 1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "isPremium" to true,
                        "subscriptionTier" to tier.code,
                        "subscriptionExpiresAtMillis" to expiresAtMillis,
                        "activeLicenseCode" to cleanCode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val redeemedDoc = LicenseCodeDoc(
                    id = cleanCode,
                    code = cleanCode,
                    tier = tier.code,
                    durationDays = durationDays,
                    maxUses = maxUses,
                    usedCount = usedCount + 1,
                    buyerLabel = codeSnap.getString("buyerLabel").orEmpty(),
                    active = true,
                    createdByUid = codeSnap.getString("createdByUid").orEmpty()
                )
                redeemedDoc to expiresAtMillis
            }.await()

            Result.success(resultPair)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
