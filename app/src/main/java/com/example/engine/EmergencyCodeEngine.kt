package com.example.engine

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Persisted one-time emergency bypass code record.
 * Never stores plaintext codes — only salted SHA-256 hashes.
 */
data class EmergencyCodeRecord(
    val id: String,
    val label: String,
    val salt: String,
    val codeHash: String,
    val createdAtMillis: Long,
    val used: Boolean = false,
    val usedAtMillis: Long = 0L
)

data class GeneratedEmergencyCode(
    val record: EmergencyCodeRecord,
    val plaintextOnce: String
)

/**
 * Salted SHA-256 one-time Emergency Code generator and verifier for Child Device Protection.
 */
object EmergencyCodeEngine {

    private val secureRandom = SecureRandom()
    const val MAX_ACTIVE_CODES = 5

    fun generateBatch(count: Int = 3, nowMillis: Long = System.currentTimeMillis()): List<GeneratedEmergencyCode> {
        val safeCount = count.coerceIn(1, MAX_ACTIVE_CODES)
        return (1..safeCount).map { idx ->
            val numeric = (100000 + secureRandom.nextInt(900000)).toString()
            val saltBytes = ByteArray(16)
            secureRandom.nextBytes(saltBytes)
            val salt = saltBytes.joinToString("") { "%02x".format(it) }
            val hash = hashCodeValue(numeric, salt)
            GeneratedEmergencyCode(
                record = EmergencyCodeRecord(
                    id = "em_${nowMillis}_$idx",
                    label = "Code #$idx",
                    salt = salt,
                    codeHash = hash,
                    createdAtMillis = nowMillis,
                    used = false
                ),
                plaintextOnce = numeric
            )
        }
    }

    fun hashCodeValue(code: String, salt: String): String {
        val clean = code.filter(Char::isDigit)
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest("$salt:$clean".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    /**
     * Checks an entered code against unused records using constant-time equality.
     * Returns the matched record ID (or null if invalid/already used).
     */
    fun findMatchingUnusedCodeId(enteredCode: String, records: List<EmergencyCodeRecord>): String? {
        val clean = enteredCode.trim().filter(Char::isDigit)
        if (clean.length != 6) return null
        for (rec in records) {
            if (rec.used || rec.salt.isBlank() || rec.codeHash.isBlank()) continue
            val actual = hashCodeValue(clean, rec.salt).toByteArray(Charsets.UTF_8)
            val expected = rec.codeHash.toByteArray(Charsets.UTF_8)
            if (MessageDigest.isEqual(actual, expected)) {
                return rec.id
            }
        }
        return null
    }

    fun markUsed(
        records: List<EmergencyCodeRecord>,
        codeId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): List<EmergencyCodeRecord> {
        return records.map { rec ->
            if (rec.id == codeId) rec.copy(used = true, usedAtMillis = nowMillis) else rec
        }
    }
}
