package com.example

import com.example.examos.DeviceExamRole
import com.example.examos.ExamAuditChain
import com.example.examos.ExamAuditEvent
import com.example.examos.transport.ExamConcurrentSocketServer
import com.example.examos.transport.HOTSPOT_DEFAULT_GATEWAY_IP
import com.example.examos.transport.WIFI_DIRECT_DEFAULT_GO_IP
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.Collections
import java.util.concurrent.atomic.AtomicBoolean

class ExamOsArchitectureTest {

    private fun sampleEvents(): List<ExamAuditEvent> = listOf(
        ExamAuditEvent("e1", "exam_1", DeviceExamRole.TEACHER_ROOT, "EXAM_CREATED", "Code ABC123", 1_000L),
        ExamAuditEvent("e2", "exam_1", DeviceExamRole.STUDENT, "EXAM_STARTED", "Alice Roll 01", 2_000L),
        ExamAuditEvent("e3", "exam_1", DeviceExamRole.STUDENT, "APP_SWITCH_DETECTED", "Alice left screen #1", 3_500L),
        ExamAuditEvent("e4", "exam_1", DeviceExamRole.STUDENT, "SUBMITTED", "Score 18/20", 9_000L)
    )

    @Test
    fun auditChain_emptyLogReturnsValidGenesis() {
        val result = ExamAuditChain.verifyChain(ExamAuditChain.buildChain(emptyList()))
        assertTrue(result.isValid)
        assertEquals(0, result.totalRecords)
        assertEquals("000000000000", result.rootFingerprint)
    }

    @Test
    fun auditChain_validMultiEventChainPasses() {
        val chain = ExamAuditChain.buildChain(sampleEvents().reversed())
        assertEquals(4, chain.size)
        val result = ExamAuditChain.verifyChain(chain)
        assertTrue(result.isValid)
        assertEquals(4, result.totalRecords)
        assertEquals(12, result.rootFingerprint.length)
    }

    @Test
    fun auditChain_detectsSingleFieldTampering() {
        val chain = ExamAuditChain.buildChain(sampleEvents()).toMutableList()
        chain[2] = chain[2].copy(detail = "Alice stayed on screen")
        val result = ExamAuditChain.verifyChain(chain)
        assertFalse(result.isValid)
        assertEquals(2L, result.brokenAtIndex)
        assertTrue(result.reason.contains("tampered", ignoreCase = true))
    }

    @Test
    fun auditChain_detectsDeletedEntry() {
        val chain = ExamAuditChain.buildChain(sampleEvents()).toMutableList()
        chain.removeAt(1)
        val result = ExamAuditChain.verifyChain(chain)
        assertFalse(result.isValid)
        assertEquals(2L, result.brokenAtIndex)
    }

    @Test
    fun fallbackIpResolver_followsPriorityOrder() {
        assertEquals(
            "192.168.1.50",
            ExamConcurrentSocketServer.resolveBestHostIpFallback("192.168.1.50", "192.168.49.1", true, true)
        )
        assertEquals(
            "192.168.49.77",
            ExamConcurrentSocketServer.resolveBestHostIpFallback("", "192.168.49.77", true, true)
        )
        assertEquals(
            WIFI_DIRECT_DEFAULT_GO_IP,
            ExamConcurrentSocketServer.resolveBestHostIpFallback("", "", false, true)
        )
        assertEquals(
            HOTSPOT_DEFAULT_GATEWAY_IP,
            ExamConcurrentSocketServer.resolveBestHostIpFallback("", "", true, false)
        )
        assertEquals(
            "",
            ExamConcurrentSocketServer.resolveBestHostIpFallback("", "", false, false)
        )
    }

    @Test
    fun concurrentTcpServer_handlesSimultaneousSubmissionsAndPingPong() = runBlocking {
        val server = ServerSocket(0, 32, InetAddress.getLoopbackAddress())
        val port = server.localPort
        val running = AtomicBoolean(true)
        val received = Collections.synchronizedList(mutableListOf<String>())
        var maxConcurrent = 0

        val serverJob = launch(Dispatchers.IO) {
            ExamConcurrentSocketServer.serve(
                server = server,
                scope = this,
                isRunning = { running.get() },
                onClientCountChanged = { count ->
                    synchronized(received) { if (count > maxConcurrent) maxConcurrent = count }
                },
                onPacketReceived = { line -> received.add(line) },
                onPayload = { raw ->
                    "{\"ack\":true,\"len\":${raw.length}}"
                }
            )
        }

        try {
            val submissionAcks = (1..10).map { idx ->
                async(Dispatchers.IO) {
                    sendLine(port, "{\"kind\":\"SUBMISSION\",\"id\":\"s_$idx\",\"name\":\"Student $idx\"}")
                }
            }.awaitAll()

            val pingAck = async(Dispatchers.IO) {
                sendLine(port, "{\"kind\":\"PING\"}")
            }.await()

            assertEquals(10, received.size)
            assertTrue(submissionAcks.all { it.contains("\"ack\":true") })
            assertTrue(pingAck.contains("\"kind\":\"PONG\""))
        } finally {
            running.set(false)
            runCatching { server.close() }
            serverJob.cancel()
        }
    }

    private fun sendLine(port: Int, line: String): String {
        Socket(InetAddress.getLoopbackAddress(), port).use { socket ->
            socket.soTimeout = 5_000
            val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))
            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))
            writer.write(line)
            writer.newLine()
            writer.flush()
            return reader.readLine().orEmpty()
        }
    }
}
