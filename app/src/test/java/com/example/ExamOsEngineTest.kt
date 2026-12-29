package com.example

import com.example.examos.AdaptiveTemplateEngine
import com.example.examos.AutoMapConfidenceTier
import com.example.examos.AutoMapEngine
import com.example.examos.DeviceExamRole
import com.example.examos.ExamDefinition
import com.example.examos.ExamEvaluationEngine
import com.example.examos.ExamPackageCrypto
import com.example.examos.ExamQuestionRegion
import com.example.examos.ExamQuestionType
import com.example.examos.ExamRelayProtocol
import com.example.examos.ExamSubmission
import com.example.examos.ExamTemplateLevel
import com.example.examos.RelayAck
import com.example.examos.RelayPacketType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExamOsEngineTest {

    @Test
    fun cryptoRoundTripAndTamperDetection() {
        val secret = ExamPackageCrypto.generateExamSecretHex()
        val exp = System.currentTimeMillis() + 60_000L
        val env = ExamPackageCrypto.encryptPackage(
            examId = "exam_101",
            joinCode = "AB12CD",
            plaintextPayload = """{"q":"E=mc2"}""",
            secretHex = secret,
            expiresAtMillis = exp,
            deviceHint = "class-room-a"
        )

        val json = ExamPackageCrypto.envelopeToJson(env)
        val parsed = ExamPackageCrypto.envelopeFromJson(json).getOrThrow()
        val ok = ExamPackageCrypto.decryptAndVerifyPackage(parsed, secret, expectedDeviceHint = "class-room-a")
        assertTrue(ok.isSuccess)
        assertEquals("""{"q":"E=mc2"}""", ok.getOrNull())

        // Wrong key rejected
        val badKey = ExamPackageCrypto.generateExamSecretHex()
        assertTrue(ExamPackageCrypto.decryptAndVerifyPackage(parsed, badKey).isFailure)

        // Tampered ciphertext rejected
        val tampered = parsed.copy(ciphertextHex = parsed.ciphertextHex.replaceFirst("a", "b").let {
            if (it == parsed.ciphertextHex) "00" + parsed.ciphertextHex.drop(2) else it
        })
        assertTrue(ExamPackageCrypto.decryptAndVerifyPackage(tampered, secret).isFailure)

        // Expired package rejected
        assertTrue(ExamPackageCrypto.decryptAndVerifyPackage(parsed, secret, nowMillis = exp + 1_000L).isFailure)
    }

    @Test
    fun cryptoQrPairingPayloadRoundTrip() {
        val exam = ExamDefinition(
            id = "exam_qr_1",
            title = "HSC Physics Test",
            subject = "Physics",
            className = "HSC-26",
            teacherName = "Teacher Root",
            durationMinutes = 40,
            totalMarks = 25.0,
            negativeMarkPerWrong = 0.25,
            joinCode = ExamPackageCrypto.generateJoinCode(6),
            examSecretHex = ExamPackageCrypto.generateExamSecretHex(),
            expiresAtMillis = System.currentTimeMillis() + 3_600_000L
        )
        val qr = ExamPackageCrypto.buildQrPairingPayload(exam)
        val restored = ExamPackageCrypto.parseQrPairingPayload(qr).getOrThrow()
        assertEquals(exam.id, restored.id)
        assertEquals(exam.joinCode, restored.joinCode)
        assertEquals(exam.examSecretHex, restored.examSecretHex)
        assertEquals(0.25, restored.negativeMarkPerWrong, 0.001)
    }

    @Test
    fun autoMapDetectsTwoColumnInkBlocks() {
        val w = 240
        val h = 320
        val gray = IntArray(w * h) { 250 } // white paper background

        fun fillBlock(x0: Int, y0: Int, x1: Int, y1: Int) {
            for (y in y0 until y1) {
                for (x in x0 until x1) {
                    if (y % 4 != 0) gray[y * w + x] = 30
                }
            }
        }
        // Left column: 3 question blocks
        fillBlock(14, 30, 102, 74)
        fillBlock(14, 110, 102, 154)
        fillBlock(14, 190, 102, 234)
        // Right column: 3 question blocks (clear whitespace gutter in center)
        fillBlock(138, 30, 226, 74)
        fillBlock(138, 110, 226, 154)
        fillBlock(138, 190, 226, 234)

        val result = AutoMapEngine.detectFromGrayscale(gray, w, h, "exam_am", pageIndex = 0)
        assertEquals(2, result.detectedColumns)
        assertEquals(6, result.regions.size)
        assertTrue(result.regions.all { it.confidenceTier != AutoMapConfidenceTier.NEEDS_REVIEW })

        val sig = AutoMapEngine.computeRowInkSignature(gray, w, h, buckets = 32)
        assertEquals(32, sig.size)
        assertTrue(sig.any { it > 0.1f })
    }

    @Test
    fun autoMapReturnsEmptyOnBlankPage() {
        val w = 120
        val h = 160
        val blank = IntArray(w * h) { 255 }
        val result = AutoMapEngine.detectFromGrayscale(blank, w, h, "exam_blank", 0)
        assertTrue(result.regions.isEmpty())
    }

    @Test
    fun atleLearnsAndAppliesWithShiftAndInheritance() {
        val samples = listOf(
            ExamQuestionRegion("s1", "e1", 0, 1, ExamQuestionType.MCQ, 0.05f, 0.10f, 0.46f, 0.24f),
            ExamQuestionRegion("s2", "e1", 0, 2, ExamQuestionType.MCQ, 0.05f, 0.28f, 0.46f, 0.42f),
            ExamQuestionRegion("s3", "e1", 0, 3, ExamQuestionType.MCQ, 0.54f, 0.10f, 0.95f, 0.24f)
        )
        val templateSig = List(32) { i -> if (i in 4..8 || i in 10..14) 0.8f else 0.02f }
        // Next page shifted down by 2 buckets (+0.0625)
        val shiftedSig = List(32) { i -> if (i in 6..10 || i in 12..16) 0.8f else 0.02f }

        val bookTpl = AdaptiveTemplateEngine.learnTemplate(
            name = "Physics Book",
            level = ExamTemplateLevel.BOOK,
            subject = "Physics",
            bookOrPublisher = "Board",
            optionLayout = "2x2 Grid",
            sampleRegions = samples,
            pageRowInkSignature = templateSig
        )
        assertEquals(2, bookTpl.columnCount)

        val chapterTpl = bookTpl.copy(
            id = "tpl_ch2",
            name = "Chapter 2",
            level = ExamTemplateLevel.CHAPTER,
            optionLayout = "1x4 Row"
        )
        val resolved = AdaptiveTemplateEngine.resolveWithInheritance(bookTpl, chapterTpl, null)
        assertNotNull(resolved)
        assertEquals("1x4 Row", resolved!!.optionLayout)

        val mapped = AdaptiveTemplateEngine.applyTemplate(
            template = resolved,
            examId = "exam_next",
            targetPageIndex = 1,
            startQuestionNumber = 11,
            targetPageSignature = shiftedSig,
            fillRemainingPage = true
        )
        assertTrue(mapped.size >= 4)
        assertEquals(11, mapped.first().questionNumber)
    }

    @Test
    fun evaluationNegativeMarkingAndMeritList() {
        val exam = ExamDefinition(
            id = "exam_eval",
            title = "Model Test",
            subject = "Math",
            className = "SSC",
            teacherName = "Teacher",
            durationMinutes = 30,
            totalMarks = 10.0,
            negativeMarkPerWrong = 0.25,
            joinCode = "XYZ123",
            examSecretHex = ExamPackageCrypto.generateExamSecretHex(),
            expiresAtMillis = System.currentTimeMillis() + 60_000L
        )
        val qs = listOf(
            ExamQuestionRegion("q1", exam.id, 0, 1, ExamQuestionType.MCQ, 0f, 0f, 1f, 0.2f, correctAnswer = "A", marks = 1.0, topic = "Algebra"),
            ExamQuestionRegion("q2", exam.id, 0, 2, ExamQuestionType.TRUE_FALSE, 0f, 0.2f, 1f, 0.4f, correctAnswer = "TRUE", marks = 1.0, topic = "Logic"),
            ExamQuestionRegion("q3", exam.id, 0, 3, ExamQuestionType.FILL_BLANK, 0f, 0.4f, 1f, 0.6f, correctAnswer = "Newton", marks = 2.0, topic = "Physics"),
            ExamQuestionRegion("q4", exam.id, 0, 4, ExamQuestionType.CQ, 0f, 0.6f, 1f, 0.8f, correctAnswer = "", marks = 5.0, topic = "Written")
        )
        val sFast = ExamSubmission("sub1", exam.id, "stu1", "Arafat", "01", mapOf("q1" to "A", "q2" to "T", "q3" to " newton ", "q4" to "My proof"), 1000L, 61_000L, false, 0, "dev1")
        val sWrong = ExamSubmission("sub2", exam.id, "stu2", "Nusrat", "02", mapOf("q1" to "A", "q2" to "FALSE"), 1000L, 50_000L, false, 1, "dev2")
        // Duplicate submission for stu1 should be ignored
        val sDup = sFast.copy(id = "sub1_dup", submittedAtMillis = 90_000L, answers = mapOf("q1" to "D"))

        val eval1 = ExamEvaluationEngine.evaluateSubmission(exam, qs, sFast)
        assertEquals(4.0, eval1.score, 0.001)
        assertEquals(3, eval1.correctCount)
        assertEquals(1, eval1.pendingManualCount)

        val eval2 = ExamEvaluationEngine.evaluateSubmission(exam, qs, sWrong)
        assertEquals(0.75, eval2.score, 0.001)
        assertEquals(0.25, eval2.negativeDeduction, 0.001)

        val merit = ExamEvaluationEngine.buildMeritList(exam, qs, listOf(sWrong, sFast, sDup))
        assertEquals(2, merit.size)
        assertEquals("Arafat", merit.first().studentName)
        assertEquals(1, merit.first().rank)
    }

    @Test
    fun relayProtocolDedupHopLimitChunkReassemblyAndAck() {
        val teacher = ExamRelayProtocol("teacher", DeviceExamRole.TEACHER_ROOT, defaultMaxHops = 2)
        val relay = ExamRelayProtocol("relay_1", DeviceExamRole.RELAY, defaultMaxHops = 2)
        val student = ExamRelayProtocol("student_1", DeviceExamRole.STUDENT, defaultMaxHops = 2)

        val payload = "X".repeat(1_100)
        val chunks = teacher.chunkPayload("exam_r", "student_1", payload, chunkSize = 400)
        assertEquals(3, chunks.size)

        var assembled: String? = null
        chunks.forEach { chk ->
            val rDec = relay.ingestIncoming(chk)
            assertTrue(rDec.shouldForward)
            assertNotNull(rDec.forwardPacket)
            val dupDec = relay.ingestIncoming(chk)
            assertTrue(dupDec.deduplicated)
            assertFalse(dupDec.shouldForward)

            val sDec = student.ingestIncoming(rDec.forwardPacket!!)
            assertTrue(sDec.accepted)
            if (sDec.reassembledPayload != null) assembled = sDec.reassembledPayload
            assertTrue(teacher.handleAck(RelayAck(chk.messageId, "student_1", "exam_r")))
        }
        assertEquals(payload, assembled)
        assertEquals(3, teacher.telemetry().deliveredCount)

        // Packet already at maxHops must NOT forward
        val exhausted = chunks.first().copy(messageId = "msg_hop_limit", hopCount = 2, maxHops = 2)
        val stopDec = relay.ingestIncoming(exhausted)
        assertFalse(stopDec.shouldForward)
        assertNull(stopDec.forwardPacket)

        // Retry queue backoff
        val retryPkt = teacher.createPacket("exam_r", RelayPacketType.EXAM_START, "student_1")
        teacher.markSendAttempt(retryPkt.messageId, success = false, error = "offline", nowMillis = 10_000L)
        assertTrue(teacher.packetsDueForRetry(nowMillis = 10_500L).isEmpty())
        assertEquals(1, teacher.packetsDueForRetry(nowMillis = 20_000L).size)
    }
}
