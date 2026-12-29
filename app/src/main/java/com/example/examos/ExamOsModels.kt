package com.example.examos

enum class DeviceExamRole(val label: String, val shortCode: String) {
    TEACHER_ROOT("Teacher Root", "TEACHER"),
    STUDENT("Student Device", "STUDENT"),
    RELAY("Relay Node", "RELAY")
}

enum class ExamQuestionType(val label: String, val autoGradable: Boolean) {
    MCQ("MCQ", true),
    TRUE_FALSE("True / False", true),
    FILL_BLANK("Fill in Blank", true),
    SHORT_ANSWER("Short Answer", false),
    CQ("Creative / CQ", false)
}

enum class ExamDisplayMode(val label: String) {
    FULL_PAGE("Full Page"),
    INDIVIDUAL("Individual"),
    MIXED("Mixed")
}

enum class ExamTemplateLevel(val label: String) {
    BOOK("Book Template"),
    CHAPTER("Chapter Template"),
    PATTERN("Pattern Template")
}

enum class ExamStatus(val label: String) {
    DRAFT("Draft"),
    READY("Ready"),
    LIVE("Live"),
    CLOSED("Closed")
}

enum class AutoMapConfidenceTier(val label: String) {
    AUTO_ACCEPTED("Auto"),
    PREVIEW("Preview"),
    NEEDS_REVIEW("Review")
}

enum class RelayPacketType {
    EXAM_START,
    EXAM_PACKAGE_META,
    EXAM_PACKAGE_CHUNK,
    ANSWER_SUBMISSION,
    ACK,
    PING,
    EXAM_END
}

enum class RelayDeliveryState {
    QUEUED,
    SENT,
    DELIVERED,
    RETRYING,
    FAILED
}

data class ExamDefinition(
    val id: String,
    val title: String,
    val subject: String,
    val className: String,
    val teacherName: String,
    val durationMinutes: Int,
    val totalMarks: Double,
    val negativeMarkPerWrong: Double = 0.0,
    val displayMode: ExamDisplayMode = ExamDisplayMode.MIXED,
    val status: ExamStatus = ExamStatus.DRAFT,
    val joinCode: String,
    val examSecretHex: String,
    val expiresAtMillis: Long,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val lockedModeRequired: Boolean = true,
    val allowRelayForwarding: Boolean = true
)

data class ExamPage(
    val id: String,
    val examId: String,
    val pageIndex: Int,
    val imagePath: String,
    val widthPx: Int,
    val heightPx: Int,
    val sourceLabel: String = "Page"
)

data class ExamQuestionRegion(
    val id: String,
    val examId: String,
    val pageIndex: Int,
    val questionNumber: Int,
    val type: ExamQuestionType = ExamQuestionType.MCQ,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val columnIndex: Int = 0,
    val confidence: Float = 1.0f,
    val source: String = "MANUAL",
    val correctAnswer: String = "",
    val options: List<String> = listOf("A", "B", "C", "D"),
    val marks: Double = 1.0,
    val negativeMarks: Double = 0.0,
    val topic: String = ""
) {
    val confidenceTier: AutoMapConfidenceTier
        get() = when {
            confidence >= 0.95f -> AutoMapConfidenceTier.AUTO_ACCEPTED
            confidence >= 0.75f -> AutoMapConfidenceTier.PREVIEW
            else -> AutoMapConfidenceTier.NEEDS_REVIEW
        }

    val widthNormalized: Float get() = (right - left).coerceAtLeast(0f)
    val heightNormalized: Float get() = (bottom - top).coerceAtLeast(0f)

    fun clamped(): ExamQuestionRegion {
        val l = left.coerceIn(0f, 0.98f)
        val t = top.coerceIn(0f, 0.98f)
        val r = right.coerceIn(l + 0.02f, 1f)
        val b = bottom.coerceIn(t + 0.02f, 1f)
        return copy(left = l, top = t, right = r, bottom = b)
    }
}

data class ExamTemplateProfile(
    val id: String,
    val name: String,
    val level: ExamTemplateLevel,
    val subject: String,
    val bookOrPublisher: String,
    val columnCount: Int,
    val optionLayout: String,
    val avgRegionHeight: Float,
    val verticalPitch: Float,
    val columnBounds: List<Pair<Float, Float>>,
    val sampleRegions: List<ExamQuestionRegion>,
    val rowInkSignature: List<Float>,
    val parentTemplateId: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class ExamAnswerEntry(
    val questionId: String,
    val questionNumber: Int,
    val response: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class ExamSubmission(
    val id: String,
    val examId: String,
    val studentId: String,
    val studentName: String,
    val rollNumber: String,
    val answers: Map<String, String>,
    val startedAtMillis: Long,
    val submittedAtMillis: Long,
    val autoSubmitted: Boolean,
    val appSwitchCount: Int,
    val deviceToken: String,
    val relayDelivered: Boolean = false
) {
    val elapsedSeconds: Long
        get() = ((submittedAtMillis - startedAtMillis) / 1000L).coerceAtLeast(0L)
}

data class ExamAuditEvent(
    val id: String,
    val examId: String,
    val actorRole: DeviceExamRole,
    val eventType: String,
    val detail: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class QuestionEvaluation(
    val questionId: String,
    val questionNumber: Int,
    val type: ExamQuestionType,
    val topic: String,
    val studentAnswer: String,
    val correctAnswer: String,
    val isCorrect: Boolean,
    val isSkipped: Boolean,
    val isPendingManual: Boolean,
    val awardedMarks: Double
)

data class SubjectAccuracy(
    val topic: String,
    val correct: Int,
    val wrong: Int,
    val skipped: Int,
    val earnedMarks: Double,
    val possibleMarks: Double
) {
    val accuracyPercent: Float
        get() {
            val attempted = correct + wrong
            return if (attempted == 0) 0f else (correct.toFloat() / attempted.toFloat()) * 100f
        }
}

data class ExamResultSummary(
    val examId: String,
    val submissionId: String,
    val studentId: String,
    val studentName: String,
    val rollNumber: String,
    val score: Double,
    val maxAutoMarks: Double,
    val negativeDeduction: Double,
    val correctCount: Int,
    val wrongCount: Int,
    val skippedCount: Int,
    val pendingManualCount: Int,
    val elapsedSeconds: Long,
    val appSwitchCount: Int,
    val questionEvaluations: List<QuestionEvaluation>,
    val topicBreakdown: List<SubjectAccuracy>
)

data class MeritEntry(
    val rank: Int,
    val studentId: String,
    val studentName: String,
    val rollNumber: String,
    val score: Double,
    val maxAutoMarks: Double,
    val correctCount: Int,
    val wrongCount: Int,
    val elapsedSeconds: Long,
    val appSwitchCount: Int
)

data class AutoMapResult(
    val regions: List<ExamQuestionRegion>,
    val detectedColumns: Int,
    val autoAcceptedCount: Int,
    val previewCount: Int,
    val reviewCount: Int,
    val processingTimeMs: Long
)

data class EncryptedExamEnvelope(
    val version: Int = 1,
    val examId: String,
    val joinCode: String,
    val ivHex: String,
    val ciphertextHex: String,
    val hmacHex: String,
    val sha256Fingerprint: String,
    val expiresAtMillis: Long,
    val deviceBindingToken: String
)

data class RelayPacket(
    val messageId: String,
    val examId: String,
    val type: RelayPacketType,
    val senderId: String,
    val targetId: String,
    val hopCount: Int,
    val maxHops: Int,
    val chunkIndex: Int = 0,
    val totalChunks: Int = 1,
    val payload: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class RelayAck(
    val messageId: String,
    val receiverId: String,
    val examId: String,
    val acknowledgedAtMillis: Long = System.currentTimeMillis()
)

data class RelayQueueItem(
    val packet: RelayPacket,
    val state: RelayDeliveryState = RelayDeliveryState.QUEUED,
    val attempts: Int = 0,
    val nextRetryAtMillis: Long = System.currentTimeMillis(),
    val lastError: String = ""
)

data class RelayTelemetry(
    val role: DeviceExamRole,
    val seenMessageCount: Int,
    val deduplicatedCount: Int,
    val forwardedCount: Int,
    val deliveredCount: Int,
    val pendingCount: Int,
    val retryingCount: Int,
    val failedCount: Int
)
