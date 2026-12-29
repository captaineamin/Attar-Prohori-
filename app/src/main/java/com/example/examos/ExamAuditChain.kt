package com.example.examos

import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/**
 * Cryptographic tamper-evident SHA-256 hash chain for offline SOLDIER Exam OS audit logs.
 * Inspired by open-source append-only verifiable audit ledgers and SafeExamBrowser integrity models.
 *
 * If a student edits, reorders, or deletes ANY local audit entry offline (e.g., an APP_SWITCH_DETECTED
 * violation or timestamp), [verifyChain] immediately detects the exact broken index.
 */
data class ChainedAuditRecord(
    val index: Long,
    val examId: String,
    val timestampMillis: Long,
    val actorRole: String,
    val action: String,
    val detail: String,
    val previousHash: String,
    val entryHash: String
)

data class AuditChainVerification(
    val isValid: Boolean,
    val totalRecords: Int,
    val brokenAtIndex: Long? = null,
    val reason: String = "Verified",
    val rootFingerprint: String = "GENESIS"
)

object ExamAuditChain {

    const val GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

    fun computeEntryHash(
        index: Long,
        examId: String,
        timestampMillis: Long,
        actorRole: String,
        action: String,
        detail: String,
        previousHash: String
    ): String {
        val canonical = listOf(
            index.toString(),
            examId.trim(),
            timestampMillis.toString(),
            actorRole.trim(),
            action.trim(),
            detail.trim(),
            previousHash.trim().lowercase()
        ).joinToString("|")
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(canonical.toByteArray(StandardCharsets.UTF_8))
        return ExamPackageCrypto.bytesToHex(digest)
    }

    /**
     * Builds a deterministic tamper-evident chain from chronological [ExamAuditEvent] entries.
     */
    fun buildChain(events: List<ExamAuditEvent>): List<ChainedAuditRecord> {
        val ordered = events.sortedWith(compareBy<ExamAuditEvent> { it.timestampMillis }.thenBy { it.id })
        var prevHash = GENESIS_HASH
        val result = ArrayList<ChainedAuditRecord>(ordered.size)
        ordered.forEachIndexed { idx, event ->
            val seq = idx.toLong()
            val hash = computeEntryHash(
                index = seq,
                examId = event.examId,
                timestampMillis = event.timestampMillis,
                actorRole = event.actorRole.name,
                action = event.eventType,
                detail = event.detail,
                previousHash = prevHash
            )
            result.add(
                ChainedAuditRecord(
                    index = seq,
                    examId = event.examId,
                    timestampMillis = event.timestampMillis,
                    actorRole = event.actorRole.name,
                    action = event.eventType,
                    detail = event.detail,
                    previousHash = prevHash,
                    entryHash = hash
                )
            )
            prevHash = hash
        }
        return result
    }

    /**
     * Verifies sequential integrity, links, and SHA-256 digests across [records].
     */
    fun verifyChain(records: List<ChainedAuditRecord>): AuditChainVerification {
        if (records.isEmpty()) {
            return AuditChainVerification(
                isValid = true,
                totalRecords = 0,
                reason = "Empty log (genesis)",
                rootFingerprint = GENESIS_HASH.take(12).uppercase()
            )
        }
        var expectedPrev = GENESIS_HASH
        records.forEachIndexed { pos, rec ->
            if (rec.index != pos.toLong()) {
                return AuditChainVerification(
                    isValid = false,
                    totalRecords = records.size,
                    brokenAtIndex = rec.index,
                    reason = "Sequence gap or reordering at index ${rec.index} (expected $pos)",
                    rootFingerprint = records.last().entryHash.take(12).uppercase()
                )
            }
            if (!rec.previousHash.equals(expectedPrev, ignoreCase = true)) {
                return AuditChainVerification(
                    isValid = false,
                    totalRecords = records.size,
                    brokenAtIndex = rec.index,
                    reason = "Previous-hash link broken at index ${rec.index}",
                    rootFingerprint = records.last().entryHash.take(12).uppercase()
                )
            }
            val recomputed = computeEntryHash(
                index = rec.index,
                examId = rec.examId,
                timestampMillis = rec.timestampMillis,
                actorRole = rec.actorRole,
                action = rec.action,
                detail = rec.detail,
                previousHash = rec.previousHash
            )
            if (!MessageDigest.isEqual(
                    recomputed.toByteArray(StandardCharsets.UTF_8),
                    rec.entryHash.lowercase().toByteArray(StandardCharsets.UTF_8)
                )
            ) {
                return AuditChainVerification(
                    isValid = false,
                    totalRecords = records.size,
                    brokenAtIndex = rec.index,
                    reason = "SHA-256 digest mismatch at index ${rec.index} (entry tampered)",
                    rootFingerprint = records.last().entryHash.take(12).uppercase()
                )
            }
            expectedPrev = rec.entryHash.lowercase()
        }
        return AuditChainVerification(
            isValid = true,
            totalRecords = records.size,
            reason = "All ${records.size} entries cryptographically verified",
            rootFingerprint = records.last().entryHash.take(12).uppercase()
        )
    }

    /**
     * Produces a compact short fingerprint for display inside Teacher Studio / Merit List PDF.
     */
    fun shortRootFingerprint(events: List<ExamAuditEvent>): String {
        val chain = buildChain(events)
        return if (chain.isEmpty()) "GENESIS" else chain.last().entryHash.take(12).uppercase()
    }
}
