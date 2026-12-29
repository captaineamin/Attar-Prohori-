package com.example.examos

import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Pure-Kotlin distributed relay state machine for SOLDIER Exam OS.
 * Supports Phase 1 -> 2 -> 3 scaling:
 * - Message ID deduplication (prevents broadcast storms / duplicate submissions)
 * - Hop limit enforcement (maxHops)
 * - Chunking & reassembly for large encrypted PDF/image exam packages
 * - ACK tracking & exponential backoff Retry queue
 */
class ExamRelayProtocol(
    val nodeId: String,
    var role: DeviceExamRole,
    private val defaultMaxHops: Int = 3,
    private val baseRetryDelayMs: Long = 2_000L,
    private val maxAttempts: Int = 5
) {
    private val seenMessageIds = LinkedHashSet<String>()
    private val maxSeenCache = 2_000
    private val outgoingQueue = ConcurrentHashMap<String, RelayQueueItem>()
    private val chunkBuffers = ConcurrentHashMap<String, MutableMap<Int, String>>()
    private val chunkTotals = ConcurrentHashMap<String, Int>()

    private val deduplicatedCounter = AtomicInteger(0)
    private val forwardedCounter = AtomicInteger(0)
    private val deliveredCounter = AtomicInteger(0)

    data class IngestDecision(
        val accepted: Boolean,
        val deduplicated: Boolean,
        val shouldForward: Boolean,
        val forwardPacket: RelayPacket? = null,
        val ackToSend: RelayAck? = null,
        val reassembledPayload: String? = null
    )

    fun createPacket(
        examId: String,
        type: RelayPacketType,
        targetId: String = "BROADCAST",
        payload: String = "",
        maxHops: Int = defaultMaxHops
    ): RelayPacket {
        val packet = RelayPacket(
            messageId = "msg_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            examId = examId,
            type = type,
            senderId = nodeId,
            targetId = targetId,
            hopCount = 0,
            maxHops = maxHops.coerceIn(1, 6),
            payload = payload
        )
        markSeen(packet.messageId)
        enqueueForDelivery(packet)
        return packet
    }

    fun chunkPayload(
        examId: String,
        targetId: String,
        fullPayload: String,
        chunkSize: Int = 8_192,
        maxHops: Int = defaultMaxHops
    ): List<RelayPacket> {
        val safeChunkSize = chunkSize.coerceAtLeast(256)
        val total = ((fullPayload.length + safeChunkSize - 1) / safeChunkSize).coerceAtLeast(1)
        val groupPrefix = UUID.randomUUID().toString().replace("-", "").take(8)
        return (0 until total).map { idx ->
            val start = idx * safeChunkSize
            val end = (start + safeChunkSize).coerceAtMost(fullPayload.length)
            val slice = if (start < fullPayload.length) fullPayload.substring(start, end) else ""
            val packet = RelayPacket(
                messageId = "chk_${groupPrefix}_${idx}",
                examId = examId,
                type = RelayPacketType.EXAM_PACKAGE_CHUNK,
                senderId = nodeId,
                targetId = targetId,
                hopCount = 0,
                maxHops = maxHops.coerceIn(1, 6),
                chunkIndex = idx,
                totalChunks = total,
                payload = slice
            )
            markSeen(packet.messageId)
            enqueueForDelivery(packet)
            packet
        }
    }

    fun ingestIncoming(packet: RelayPacket, nowMillis: Long = System.currentTimeMillis()): IngestDecision {
        synchronized(seenMessageIds) {
            if (!seenMessageIds.add(packet.messageId)) {
                deduplicatedCounter.incrementAndGet()
                return IngestDecision(accepted = false, deduplicated = true, shouldForward = false)
            }
            while (seenMessageIds.size > maxSeenCache) {
                val first = seenMessageIds.iterator().next()
                seenMessageIds.remove(first)
            }
        }

        val isForMe = packet.targetId == "BROADCAST" || packet.targetId == nodeId
        val shouldForward = role == DeviceExamRole.RELAY &&
            packet.hopCount < packet.maxHops &&
            packet.senderId != nodeId &&
            (packet.targetId == "BROADCAST" || packet.targetId != nodeId)

        val forwardPacket = if (shouldForward) {
            forwardedCounter.incrementAndGet()
            packet.copy(hopCount = packet.hopCount + 1)
        } else {
            null
        }

        val reassembled = if (isForMe && packet.type == RelayPacketType.EXAM_PACKAGE_CHUNK) {
            collectChunk(packet)
        } else if (isForMe) {
            packet.payload
        } else {
            null
        }

        val ack = if (isForMe && packet.type != RelayPacketType.ACK && packet.type != RelayPacketType.PING) {
            RelayAck(messageId = packet.messageId, receiverId = nodeId, examId = packet.examId, acknowledgedAtMillis = nowMillis)
        } else {
            null
        }

        return IngestDecision(
            accepted = isForMe,
            deduplicated = false,
            shouldForward = shouldForward,
            forwardPacket = forwardPacket,
            ackToSend = ack,
            reassembledPayload = reassembled
        )
    }

    fun handleAck(ack: RelayAck): Boolean {
        val current = outgoingQueue[ack.messageId] ?: return false
        if (current.state != RelayDeliveryState.DELIVERED) {
            outgoingQueue[ack.messageId] = current.copy(state = RelayDeliveryState.DELIVERED, lastError = "")
            deliveredCounter.incrementAndGet()
        }
        return true
    }

    fun markSendAttempt(messageId: String, success: Boolean, error: String = "", nowMillis: Long = System.currentTimeMillis()) {
        val item = outgoingQueue[messageId] ?: return
        if (item.state == RelayDeliveryState.DELIVERED) return
        val nextAttempts = item.attempts + 1
        val nextState = when {
            success -> RelayDeliveryState.SENT
            nextAttempts >= maxAttempts -> RelayDeliveryState.FAILED
            else -> RelayDeliveryState.RETRYING
        }
        val backoffMs = baseRetryDelayMs * (1L shl (nextAttempts - 1).coerceAtMost(4))
        outgoingQueue[messageId] = item.copy(
            state = nextState,
            attempts = nextAttempts,
            nextRetryAtMillis = nowMillis + backoffMs,
            lastError = if (success) "" else error
        )
    }

    fun packetsDueForRetry(nowMillis: Long = System.currentTimeMillis()): List<RelayPacket> {
        return outgoingQueue.values
            .filter {
                (it.state == RelayDeliveryState.QUEUED || it.state == RelayDeliveryState.RETRYING || it.state == RelayDeliveryState.SENT) &&
                    it.attempts < maxAttempts &&
                    it.nextRetryAtMillis <= nowMillis
            }
            .map { it.packet }
    }

    fun telemetry(): RelayTelemetry {
        val items = outgoingQueue.values
        val seenCount = synchronized(seenMessageIds) { seenMessageIds.size }
        return RelayTelemetry(
            role = role,
            seenMessageCount = seenCount,
            deduplicatedCount = deduplicatedCounter.get(),
            forwardedCount = forwardedCounter.get(),
            deliveredCount = deliveredCounter.get(),
            pendingCount = items.count { it.state == RelayDeliveryState.QUEUED || it.state == RelayDeliveryState.SENT },
            retryingCount = items.count { it.state == RelayDeliveryState.RETRYING },
            failedCount = items.count { it.state == RelayDeliveryState.FAILED }
        )
    }

    private fun enqueueForDelivery(packet: RelayPacket) {
        outgoingQueue[packet.messageId] = RelayQueueItem(packet = packet)
    }

    private fun markSeen(messageId: String) {
        synchronized(seenMessageIds) {
            seenMessageIds.add(messageId)
        }
    }

    private fun collectChunk(packet: RelayPacket): String? {
        val groupKey = packet.messageId.substringBeforeLast('_')
        val buffer = chunkBuffers.getOrPut(groupKey) { ConcurrentHashMap() }
        buffer[packet.chunkIndex] = packet.payload
        chunkTotals[groupKey] = packet.totalChunks
        val expected = chunkTotals[groupKey] ?: packet.totalChunks
        if (buffer.size < expected) return null
        val assembled = buildString {
            for (i in 0 until expected) {
                append(buffer[i].orEmpty())
            }
        }
        chunkBuffers.remove(groupKey)
        chunkTotals.remove(groupKey)
        return assembled
    }
}
