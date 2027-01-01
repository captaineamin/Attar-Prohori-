package com.example

import com.example.campus.InstitutionClassDoc
import com.example.campus.InstitutionDoc
import com.example.campus.InstitutionPolicyEngine
import com.example.engine.LocalDnsPacketParser
import com.example.examos.DeviceExamRole
import com.example.examos.ExamAuditChain
import com.example.examos.ExamAuditEvent
import com.example.examos.transport.ExamConcurrentSocketServer
import com.example.parental.ParentalLinkDoc
import com.example.parental.ParentalPinHelper
import com.example.parental.ParentalPinLockout
import com.example.parental.ParentalPolicyEvaluator
import com.example.sentinel.DnsAction
import com.example.sentinel.SentinelDnsFirewall
import com.example.sentinel.SentinelFileHeuristicScanner
import com.example.sentinel.ThreatLevel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedWriter
import java.io.ByteArrayInputStream
import java.io.OutputStreamWriter
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.Calendar
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean

class PrototypeHardeningStressTest {

    // -------------------------------------------------------------------------
    // 1. Protection & DNS Guard Fuzzing + TXID Validation
    // -------------------------------------------------------------------------

    private fun buildIpv4UdpDnsQuery(
        domain: String,
        txId: Int = 0x1234,
        flags: Int = 0x0100,
        qdCount: Int = 1,
        dstPort: Int = 53,
        protocol: Int = 17,
        rawQNameOverride: ByteArray? = null
    ): ByteArray {
        val qName = rawQNameOverride ?: buildQNameBytes(domain)
        val dns = ByteArray(12 + qName.size + 4)
        dns[0] = ((txId ushr 8) and 0xFF).toByte()
        dns[1] = (txId and 0xFF).toByte()
        dns[2] = ((flags ushr 8) and 0xFF).toByte()
        dns[3] = (flags and 0xFF).toByte()
        dns[4] = ((qdCount ushr 8) and 0xFF).toByte()
        dns[5] = (qdCount and 0xFF).toByte()
        System.arraycopy(qName, 0, dns, 12, qName.size)
        val qTypeOff = 12 + qName.size
        dns[qTypeOff] = 0; dns[qTypeOff + 1] = 1 // A
        dns[qTypeOff + 2] = 0; dns[qTypeOff + 3] = 1 // IN

        val udpLen = 8 + dns.size
        val totalLen = 20 + udpLen
        val pkt = ByteArray(totalLen)
        pkt[0] = 0x45.toByte()
        pkt[2] = ((totalLen ushr 8) and 0xFF).toByte()
        pkt[3] = (totalLen and 0xFF).toByte()
        pkt[9] = protocol.toByte()
        pkt[12] = 10; pkt[13] = 8; pkt[14] = 8; pkt[15] = 1
        pkt[16] = 10; pkt[17] = 8; pkt[18] = 8; pkt[19] = 2
        pkt[20] = 0xC0.toByte(); pkt[21] = 0x01 // srcPort 49153
        pkt[22] = ((dstPort ushr 8) and 0xFF).toByte()
        pkt[23] = (dstPort and 0xFF).toByte()
        pkt[24] = ((udpLen ushr 8) and 0xFF).toByte()
        pkt[25] = (udpLen and 0xFF).toByte()
        System.arraycopy(dns, 0, pkt, 28, dns.size)
        return pkt
    }

    private fun buildQNameBytes(domain: String): ByteArray {
        val parts = domain.trimEnd('.').split('.').filter { it.isNotEmpty() }
        val total = parts.sumOf { it.length + 1 } + 1
        val out = ByteArray(total)
        var i = 0
        for (label in parts) {
            out[i++] = label.length.toByte()
            for (ch in label) out[i++] = ch.code.toByte()
        }
        out[i] = 0
        return out
    }

    @Test
    fun dnsParserRejectsMalformedPacketsAndNormalizesValidQueries() {
        assertNull(LocalDnsPacketParser.parseIpv4UdpDnsQuery(ByteArray(0)))
        assertNull(LocalDnsPacketParser.parseIpv4UdpDnsQuery(ByteArray(15)))
        assertNull(LocalDnsPacketParser.parseIpv4UdpDnsQuery(buildIpv4UdpDnsQuery("example.com", dstPort = 80)))
        assertNull(LocalDnsPacketParser.parseIpv4UdpDnsQuery(buildIpv4UdpDnsQuery("example.com", protocol = 6)))
        assertNull(LocalDnsPacketParser.parseIpv4UdpDnsQuery(buildIpv4UdpDnsQuery("example.com", qdCount = 0)))
        assertNull(LocalDnsPacketParser.parseIpv4UdpDnsQuery(buildIpv4UdpDnsQuery("example.com", flags = 0x8100))) // QR=1
        assertNull(LocalDnsPacketParser.parseIpv4UdpDnsQuery(buildIpv4UdpDnsQuery("example.com", flags = 0x0900))) // opcode != 0

        // Compression pointer & reserved label bits must be rejected
        assertNull(LocalDnsPacketParser.parseIpv4UdpDnsQuery(buildIpv4UdpDnsQuery("", rawQNameOverride = byteArrayOf(0xC0.toByte(), 0x0C, 0x00))))
        assertNull(LocalDnsPacketParser.parseIpv4UdpDnsQuery(buildIpv4UdpDnsQuery("", rawQNameOverride = byteArrayOf(0x40.toByte(), 0x01, 'a'.code.toByte(), 0x00))))
        // Control char inside label must be rejected
        assertNull(LocalDnsPacketParser.parseIpv4UdpDnsQuery(buildIpv4UdpDnsQuery("", rawQNameOverride = byteArrayOf(0x03, 'a'.code.toByte(), 0x00, 'b'.code.toByte(), 0x00))))

        // Valid gambling domain with uppercase & trailing root dot normalizes cleanly
        val pkt = buildIpv4UdpDnsQuery("1XBET.COM.", txId = 0xBEEF)
        val parsed = LocalDnsPacketParser.parseIpv4UdpDnsQuery(pkt)
        assertNotNull(parsed)
        assertEquals("1xbet.com", parsed!!.queryDomain)
        assertEquals(0xBEEF, parsed.transactionId)
        assertTrue(
            LocalDnsPacketParser.shouldBlockDomain(
                domain = "1XBET.COM.",
                blockAdult = true,
                blockGambling = true,
                customDomains = emptySet(),
                allowlistMode = false,
                allowedWebsites = emptySet()
            )
        )

        // Synthetic NXDOMAIN response must pass reply validation
        val nx = LocalDnsPacketParser.buildNxDomainResponsePacket(parsed)
        val nxDnsPayload = nx.copyOfRange(28, nx.size)
        assertTrue(LocalDnsPacketParser.isValidDnsReply(0xBEEF, nxDnsPayload))
        assertEquals(0x03, nxDnsPayload[3].toInt() and 0x0F) // RCODE = NXDOMAIN
        assertFalse(LocalDnsPacketParser.isValidDnsReply(0xCAFE, nxDnsPayload)) // Wrong TXID
        assertFalse(LocalDnsPacketParser.isValidDnsReply(0xBEEF, ByteArray(8))) // Too short
        assertFalse(LocalDnsPacketParser.isValidDnsReply(0xBEEF, ByteArray(1480))) // Oversized
        assertFalse(LocalDnsPacketParser.isValidDnsReply(0xBEEF, parsed.dnsPayload)) // QR=0 query
    }

    // -------------------------------------------------------------------------
    // 2. Parent & Kids Control + Campus Control Hardening
    // -------------------------------------------------------------------------

    @Test
    fun parentalPinLockoutPairingExpiryAndPolicyPrecedence() {
        val salt = ParentalPinHelper.generateSalt()
        val hash = ParentalPinHelper.hashPin("4829", salt)
        assertTrue(ParentalPinHelper.verifyPin("4829", hash, salt))
        assertFalse(ParentalPinHelper.verifyPin("4828", hash, salt))
        assertFalse(ParentalPinHelper.verifyPin("abcd", hash, salt))
        assertFalse(ParentalPinHelper.verifyPin("12", hash, salt))

        val lockout = ParentalPinLockout()
        val t0 = 1_000_000L
        repeat(4) {
            assertEquals(0L, lockout.recordFailure(t0))
            assertFalse(lockout.isLockedOut(t0))
        }
        assertEquals(30_000L, lockout.recordFailure(t0)) // 5th fail -> 30s
        assertTrue(lockout.isLockedOut(t0 + 10_000L))
        assertFalse(lockout.isLockedOut(t0 + 30_001L))
        repeat(3) { lockout.recordFailure(t0 + 40_000L) } // 8th fail -> 2m
        assertTrue(lockout.remainingLockoutMillis(t0 + 40_000L) == 120_000L)
        repeat(2) { lockout.recordFailure(t0 + 200_000L) } // 10th fail -> 15m
        assertTrue(lockout.remainingLockoutMillis(t0 + 200_000L) == 900_000L)
        lockout.recordSuccess()
        assertEquals(0, lockout.currentFailedAttempts())
        assertFalse(lockout.isLockedOut(t0 + 200_000L))

        // Pairing expiry
        assertFalse(ParentalPolicyEvaluator.isPairingCodeExpired(t0, t0 + 3_600_000L))
        assertTrue(ParentalPolicyEvaluator.isPairingCodeExpired(t0, t0 + ParentalPolicyEvaluator.DEFAULT_PAIRING_CODE_TTL_MS + 1L))
        assertTrue(ParentalPolicyEvaluator.isPairingCodeExpired(0L, t0))

        // Policy precedence: exempt dialer > instantLock > bedtime > daily limit
        val doc = ParentalLinkDoc(
            parentName = "Mom",
            instantLockActive = true,
            bedtimeEnabled = true,
            bedtimeStartMinute = 22 * 60,
            bedtimeEndMinute = 6 * 60,
            dailyScreenLimitMinutes = 60,
            childTodayScreenMinutes = 90
        )
        val exempt = setOf("com.google.android.dialer")
        assertNull(ParentalPolicyEvaluator.evaluateLockReason("COM.GOOGLE.ANDROID.DIALER", doc, 23 * 60, exempt))
        assertTrue(ParentalPolicyEvaluator.evaluateLockReason("com.instagram.android", doc, 23 * 60, exempt)!!.contains("Paused instantly"))
        assertTrue(ParentalPolicyEvaluator.evaluateLockReason("com.instagram.android", doc.copy(instantLockActive = false), 23 * 60, exempt)!!.contains("Bedtime"))
        assertTrue(ParentalPolicyEvaluator.evaluateLockReason("com.instagram.android", doc.copy(instantLockActive = false), 14 * 60, exempt)!!.contains("Daily screen limit"))
    }

    @Test
    fun campusDomainValidationAndIndefiniteExamLockPrecedence() {
        assertTrue(InstitutionPolicyEngine.isValidDomain("https://www.example-school.edu.bd/path"))
        assertFalse(InstitutionPolicyEngine.isValidDomain("foo..bar.com"))
        assertFalse(InstitutionPolicyEngine.isValidDomain("good.com@evil.com"))
        assertFalse(InstitutionPolicyEngine.isValidDomain("-bad.com"))
        assertFalse(InstitutionPolicyEngine.isValidDomain("bad-.com"))

        // Institution indefinite lock (0L) must NOT be shortened by a class override timestamp
        val inst = InstitutionDoc(instId = "i1", name = "National Academy", examLockActive = true, examLockUntilMillis = 0L, blockedAppPackages = listOf("com.dts.freefireth"))
        val cls = InstitutionClassDoc(classId = "c1", instId = "i1", name = "Grade 9", overrideExamLockActive = true, overrideExamLockUntilMillis = 500_000L)
        val merged = InstitutionPolicyEngine.mergeEffectivePolicy(inst, cls, null)
        assertTrue(merged.examLockActive)
        assertEquals(0L, merged.examLockUntilMillis)

        // Uppercase/whitespace package name cannot bypass blockedAppPackages
        val reason = InstitutionPolicyEngine.evaluateCampusLockReason(
            pkg = "  COM.DTS.FREEFIRETH  ",
            policy = merged.copy(examLockActive = false),
            todayNonCommScreenMinutes = 0,
            nowMillis = 1_000_000L,
            dayOfWeek = Calendar.SATURDAY,
            minuteOfDay = 15 * 60,
            alwaysExemptPackages = setOf("com.google.android.dialer")
        )
        assertNotNull(reason)
    }

    // -------------------------------------------------------------------------
    // 3. SOLDIER Exam OS Concurrent Loopback TCP Stress + Audit Chain Tamper Test
    // -------------------------------------------------------------------------

    @Test
    fun examBoundedUtf8LineReaderHandlesMultibyteAndOversizedStreams() {
        val okInput = ByteArrayInputStream("{\"name\":\"আরিফ\"}\r\nextra".toByteArray(StandardCharsets.UTF_8))
        val okRes = ExamConcurrentSocketServer.readBoundedUtf8Line(okInput, maxBytes = 64)
        assertTrue(okRes is ExamConcurrentSocketServer.BoundedLineResult.Ok)
        assertEquals("{\"name\":\"আরিফ\"}", (okRes as ExamConcurrentSocketServer.BoundedLineResult.Ok).line)

        val tooBig = ByteArrayInputStream(("A".repeat(129) + "\n").toByteArray(StandardCharsets.UTF_8))
        assertEquals(
            ExamConcurrentSocketServer.BoundedLineResult.TooLarge,
            ExamConcurrentSocketServer.readBoundedUtf8Line(tooBig, maxBytes = 128)
        )
        assertEquals(
            ExamConcurrentSocketServer.BoundedLineResult.Eof,
            ExamConcurrentSocketServer.readBoundedUtf8Line(ByteArrayInputStream(ByteArray(0)), maxBytes = 128)
        )
    }

    @Test
    fun examSocketServerHandles40ConcurrentStudentsAndRejectsOversizedPayload() = runBlocking {
        val server = ServerSocket().apply {
            reuseAddress = true
            bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 128)
        }
        val port = server.localPort
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val received = CopyOnWriteArrayList<String>()
        val started = CompletableDeferred<Unit>()
        val running = AtomicBoolean(true)

        val serverJob = scope.launch {
            started.complete(Unit)
            ExamConcurrentSocketServer.serve(
                server = server,
                scope = scope,
                isRunning = { running.get() },
                onClientCountChanged = {},
                onPacketReceived = { received.add(it) },
                onPayload = { "{\"ack\":true,\"bytes\":${it.toByteArray(StandardCharsets.UTF_8).size}}" },
                maxPacketBytes = ExamConcurrentSocketServer.MAX_PACKET_BYTES,
                maxConcurrentClients = ExamConcurrentSocketServer.MAX_CONCURRENT_CLIENTS
            )
        }
        started.await()

        try {
            // 1. Fire 40 simultaneous student submissions + 5 PINGs
            val studentJobs = (1..40).map { i ->
                async(Dispatchers.IO) {
                    Socket().use { sock ->
                        sock.connect(InetSocketAddress("127.0.0.1", port), 3_000)
                        sock.soTimeout = 5_000
                        val w = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), StandardCharsets.UTF_8))
                        w.write("{\"student\":\"শিক্ষার্থী-$i\",\"ans\":\"ABCD\"}")
                        w.newLine()
                        w.flush()
                        val res = ExamConcurrentSocketServer.readBoundedUtf8Line(sock.getInputStream(), 4096)
                        (res as ExamConcurrentSocketServer.BoundedLineResult.Ok).line
                    }
                }
            }
            val pingJobs = (1..5).map {
                async(Dispatchers.IO) {
                    Socket().use { sock ->
                        sock.connect(InetSocketAddress("127.0.0.1", port), 3_000)
                        sock.soTimeout = 5_000
                        val w = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), StandardCharsets.UTF_8))
                        w.write("{\"kind\":\"PING\"}")
                        w.newLine()
                        w.flush()
                        val res = ExamConcurrentSocketServer.readBoundedUtf8Line(sock.getInputStream(), 4096)
                        (res as ExamConcurrentSocketServer.BoundedLineResult.Ok).line
                    }
                }
            }
            val studentAcks = studentJobs.awaitAll()
            val pingAcks = pingJobs.awaitAll()
            assertEquals(40, studentAcks.count { it.contains("\"ack\":true") })
            assertEquals(5, pingAcks.count { it.contains("\"kind\":\"PONG\"") })
            assertEquals(40, received.size)

            // 2. Malicious oversized (>256 KB) payload without newline must be cleanly rejected
            val oversizedReply = Socket().use { sock ->
                sock.connect(InetSocketAddress("127.0.0.1", port), 3_000)
                sock.soTimeout = 5_000
                val out = sock.getOutputStream()
                val chunk = ByteArray(16 * 1024) { 'X'.code.toByte() }
                runCatching {
                    repeat(18) { out.write(chunk) } // 288 KB
                    out.flush()
                }
                val res = ExamConcurrentSocketServer.readBoundedUtf8Line(sock.getInputStream(), 4096)
                (res as ExamConcurrentSocketServer.BoundedLineResult.Ok).line
            }
            assertTrue("Expected PAYLOAD_TOO_LARGE but got $oversizedReply", oversizedReply.contains("PAYLOAD_TOO_LARGE"))

            // 3. Abrupt empty disconnect must not crash server
            Socket().use { sock ->
                sock.connect(InetSocketAddress("127.0.0.1", port), 3_000)
            }

            // 4. Server still accepts healthy submission right after hostile inputs
            val recoveryAck = Socket().use { sock ->
                sock.connect(InetSocketAddress("127.0.0.1", port), 3_000)
                sock.soTimeout = 5_000
                val w = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), StandardCharsets.UTF_8))
                w.write("{\"student\":\"recovery\",\"ans\":\"B\"}")
                w.newLine()
                w.flush()
                val res = ExamConcurrentSocketServer.readBoundedUtf8Line(sock.getInputStream(), 4096)
                (res as ExamConcurrentSocketServer.BoundedLineResult.Ok).line
            }
            assertTrue(recoveryAck.contains("\"ack\":true"))
            assertEquals(41, received.size)
        } finally {
            running.set(false)
            runCatching { server.close() }
            serverJob.cancel()
            scope.cancel()
        }
    }

    @Test
    fun examAuditChainStressDetectsSingleEntryTamperIn250Events() {
        val events = (0 until 250).map { i ->
            ExamAuditEvent(
                id = "ev_$i",
                examId = "exam_stress",
                actorRole = DeviceExamRole.STUDENT,
                eventType = if (i == 127) "APP_SWITCH_DETECTED" else "ANSWER_SAVED",
                detail = "q=$i",
                timestampMillis = 1_700_000_000_000L + i * 1_000L
            )
        }
        val chain = ExamAuditChain.buildChain(events)
        assertTrue(ExamAuditChain.verifyChain(chain).isValid)

        val tampered = chain.toMutableList()
        tampered[127] = tampered[127].copy(action = "ANSWER_SAVED")
        val check = ExamAuditChain.verifyChain(tampered)
        assertFalse(check.isValid)
        assertEquals(127L, check.brokenAtIndex)
    }

    // -------------------------------------------------------------------------
    // 4. Sentinel Shield Pro Scanner & DNS Firewall Hardening
    // -------------------------------------------------------------------------

    @Test
    fun sentinelScannerCatchesQueryApkUserinfoSpoofRtloAndDoubleExt() {
        // Query-param .apk download must be caught
        val apkQuery = SentinelFileHeuristicScanner.scanUrl("http://cdn.example.xyz/dropper.apk?token=123#dl")
        assertEquals(ThreatLevel.HIGH_RISK, apkQuery.level)
        assertTrue(apkQuery.findings.any { it.contains(".apk") })

        // Userinfo @ hiding raw IPv4 host must be caught
        val userInfoIp = SentinelFileHeuristicScanner.scanUrl("https://trusted-bank.com@185.220.101.1/verify")
        assertEquals(ThreatLevel.HIGH_RISK, userInfoIp.level)
        assertTrue(userInfoIp.findings.any { it.contains("IPv4") })

        // Clean URL with '@' inside query param must NOT trigger false positive
        val cleanEmailQuery = SentinelFileHeuristicScanner.scanUrl("https://docs.android.com/support?email=user@example.com")
        assertEquals(ThreatLevel.SAFE, cleanEmailQuery.level)

        // Expanded double-extension & Unicode RTLO filename spoofing
        val doubleExt = SentinelFileHeuristicScanner.inspectSampleBytes("salary.docx.apk", byteArrayOf(0x50, 0x4B, 0x03, 0x04))
        assertEquals(ThreatLevel.HIGH_RISK, doubleExt.level)
        val rtlo = SentinelFileHeuristicScanner.inspectSampleBytes("invoice\u202Efdp.exe", byteArrayOf(0x4D, 0x5A, 0x00, 0x00))
        assertEquals(ThreatLevel.HIGH_RISK, rtlo.level)
        assertTrue(rtlo.findings.any { it.contains("RTLO") })

        // Android dropper script token + traversal filename
        val dropper = SentinelFileHeuristicScanner.inspectSampleBytes(
            "../helper.txt",
            "su -c 'pm install /data/local/tmp/x.apk'".toByteArray(StandardCharsets.UTF_8)
        )
        assertEquals(ThreatLevel.HIGH_RISK, dropper.level)

        // SentinelDnsFirewall strips http://, #frag, and rejects malformed double dots
        val fw = SentinelDnsFirewall(setOf("bad-site.org"))
        assertEquals(DnsAction.BLOCK, fw.checkDomain("http://sub.bad-site.org/path#frag").action)
        assertEquals("INVALID_OR_EMPTY", fw.checkDomain("bad..site.org").reasonCode)
    }
}
