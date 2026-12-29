package com.example.examos.data

import com.example.examos.DeviceExamRole
import com.example.examos.ExamAnswerEntry
import com.example.examos.ExamAuditEvent
import com.example.examos.ExamDefinition
import com.example.examos.ExamDisplayMode
import com.example.examos.ExamPage
import com.example.examos.ExamQuestionRegion
import com.example.examos.ExamQuestionType
import com.example.examos.ExamStatus
import com.example.examos.ExamSubmission
import com.example.examos.ExamTemplateLevel
import com.example.examos.ExamTemplateProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class ExamOsRepository(private val dao: ExamOsDao) {

    fun observeExams(): Flow<List<ExamDefinition>> =
        dao.observeExams().map { list -> list.map { it.toDomain() } }

    suspend fun saveExam(exam: ExamDefinition) {
        dao.upsertExam(exam.toEntity())
    }

    suspend fun deleteExam(examId: String) {
        dao.deleteExamCascade(examId)
    }

    fun observePages(examId: String): Flow<List<ExamPage>> =
        dao.observePages(examId).map { list -> list.map { it.toDomain() } }

    suspend fun savePages(pages: List<ExamPage>) {
        if (pages.isNotEmpty()) dao.upsertPages(pages.map { it.toEntity() })
    }

    fun observeRegions(examId: String): Flow<List<ExamQuestionRegion>> =
        dao.observeRegions(examId).map { list -> list.map { it.toDomain() } }

    suspend fun saveRegions(regions: List<ExamQuestionRegion>) {
        if (regions.isNotEmpty()) dao.upsertRegions(regions.map { it.toEntity() })
    }

    suspend fun replacePageRegions(examId: String, pageIndex: Int, regions: List<ExamQuestionRegion>) {
        dao.clearRegionsForPage(examId, pageIndex)
        if (regions.isNotEmpty()) dao.upsertRegions(regions.map { it.toEntity() })
    }

    suspend fun deleteRegion(regionId: String) {
        dao.deleteRegion(regionId)
    }

    fun observeTemplates(): Flow<List<ExamTemplateProfile>> =
        dao.observeTemplates().map { list -> list.map { it.toDomain() } }

    suspend fun saveTemplate(template: ExamTemplateProfile) {
        dao.upsertTemplate(template.toEntity())
    }

    suspend fun deleteTemplate(templateId: String) {
        dao.deleteTemplate(templateId)
    }

    fun observeSubmissions(examId: String): Flow<List<ExamSubmission>> =
        dao.observeSubmissions(examId).map { list -> list.map { it.toDomain() } }

    suspend fun saveSubmission(submission: ExamSubmission) {
        dao.upsertSubmission(submission.toEntity())
    }

    fun observeStudentAnswers(examId: String, studentId: String): Flow<Map<String, ExamAnswerEntry>> =
        dao.observeStudentAnswers(examId, studentId).map { rows ->
            rows.associate {
                it.questionId to ExamAnswerEntry(
                    questionId = it.questionId,
                    questionNumber = it.questionNumber,
                    response = it.response,
                    updatedAtMillis = it.updatedAtMillis
                )
            }
        }

    suspend fun autoSaveAnswer(
        examId: String,
        studentId: String,
        questionId: String,
        questionNumber: Int,
        response: String
    ) {
        dao.upsertAnswer(
            ExamAnswerEntity(
                examId = examId,
                studentId = studentId,
                questionId = questionId,
                questionNumber = questionNumber,
                response = response,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearDraftAnswers(examId: String, studentId: String) {
        dao.clearDraftAnswers(examId, studentId)
    }

    fun observeAuditLogs(examId: String): Flow<List<ExamAuditEvent>> =
        dao.observeAuditLogs(examId).map { list -> list.map { it.toDomain() } }

    suspend fun logAudit(
        examId: String,
        role: DeviceExamRole,
        eventType: String,
        detail: String
    ) {
        dao.insertAuditLog(
            ExamAuditLogEntity(
                id = "aud_${UUID.randomUUID().toString().take(10)}",
                examId = examId,
                actorRole = role.name,
                eventType = eventType,
                detail = detail,
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun queuePendingRelay(messageId: String, examId: String, packetType: String, targetId: String, payload: String) {
        dao.upsertRelayItem(
            ExamRelayQueueEntity(
                messageId = messageId,
                examId = examId,
                packetType = packetType,
                targetId = targetId,
                payload = payload,
                state = "QUEUED",
                attempts = 0,
                nextRetryAtMillis = System.currentTimeMillis(),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun observePendingRelayCount(): Flow<Int> = dao.observePendingRelayQueue().map { it.size }

    suspend fun markRelayDelivered(messageId: String) {
        dao.markRelayDelivered(messageId, System.currentTimeMillis())
    }

    private fun ExamEntity.toDomain() = ExamDefinition(
        id = id,
        title = title,
        subject = subject,
        className = className,
        teacherName = teacherName,
        durationMinutes = durationMinutes,
        totalMarks = totalMarks,
        negativeMarkPerWrong = negativeMarkPerWrong,
        displayMode = runCatching { ExamDisplayMode.valueOf(displayMode) }.getOrDefault(ExamDisplayMode.MIXED),
        status = runCatching { ExamStatus.valueOf(status) }.getOrDefault(ExamStatus.DRAFT),
        joinCode = joinCode,
        examSecretHex = examSecretHex,
        expiresAtMillis = expiresAtMillis,
        createdAtMillis = createdAtMillis,
        lockedModeRequired = lockedModeRequired,
        allowRelayForwarding = allowRelayForwarding
    )

    private fun ExamDefinition.toEntity() = ExamEntity(
        id = id,
        title = title,
        subject = subject,
        className = className,
        teacherName = teacherName,
        durationMinutes = durationMinutes,
        totalMarks = totalMarks,
        negativeMarkPerWrong = negativeMarkPerWrong,
        displayMode = displayMode.name,
        status = status.name,
        joinCode = joinCode,
        examSecretHex = examSecretHex,
        expiresAtMillis = expiresAtMillis,
        createdAtMillis = createdAtMillis,
        lockedModeRequired = lockedModeRequired,
        allowRelayForwarding = allowRelayForwarding
    )

    private fun ExamPageEntity.toDomain() = ExamPage(id, examId, pageIndex, imagePath, widthPx, heightPx, sourceLabel)
    private fun ExamPage.toEntity() = ExamPageEntity(id, examId, pageIndex, imagePath, widthPx, heightPx, sourceLabel)

    private fun ExamQuestionRegionEntity.toDomain() = ExamQuestionRegion(
        id = id,
        examId = examId,
        pageIndex = pageIndex,
        questionNumber = questionNumber,
        type = runCatching { ExamQuestionType.valueOf(type) }.getOrDefault(ExamQuestionType.MCQ),
        left = left,
        top = top,
        right = right,
        bottom = bottom,
        columnIndex = columnIndex,
        confidence = confidence,
        source = source,
        correctAnswer = correctAnswer,
        options = optionsCsv.split("|").filter { it.isNotBlank() }.ifEmpty { listOf("A", "B", "C", "D") },
        marks = marks,
        negativeMarks = negativeMarks,
        topic = topic
    )

    private fun ExamQuestionRegion.toEntity() = ExamQuestionRegionEntity(
        id = id,
        examId = examId,
        pageIndex = pageIndex,
        questionNumber = questionNumber,
        type = type.name,
        left = left,
        top = top,
        right = right,
        bottom = bottom,
        columnIndex = columnIndex,
        confidence = confidence,
        source = source,
        correctAnswer = correctAnswer,
        optionsCsv = options.joinToString("|"),
        marks = marks,
        negativeMarks = negativeMarks,
        topic = topic
    )

    private fun ExamTemplateEntity.toDomain(): ExamTemplateProfile {
        val bounds = mutableListOf<Pair<Float, Float>>()
        runCatching {
            val arr = JSONArray(columnBoundsJson)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                bounds.add(obj.getDouble("l").toFloat() to obj.getDouble("r").toFloat())
            }
        }
        val samples = mutableListOf<ExamQuestionRegion>()
        runCatching {
            val arr = JSONArray(sampleRegionsJson)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                samples.add(
                    ExamQuestionRegion(
                        id = o.optString("id", "s_$i"),
                        examId = "",
                        pageIndex = 0,
                        questionNumber = o.optInt("qn", i + 1),
                        type = runCatching { ExamQuestionType.valueOf(o.optString("type", "MCQ")) }.getOrDefault(ExamQuestionType.MCQ),
                        left = o.getDouble("l").toFloat(),
                        top = o.getDouble("t").toFloat(),
                        right = o.getDouble("r").toFloat(),
                        bottom = o.getDouble("b").toFloat(),
                        columnIndex = o.optInt("col", 0),
                        confidence = 1f,
                        source = "ATLE_SAMPLE"
                    )
                )
            }
        }
        val sig = mutableListOf<Float>()
        runCatching {
            val arr = JSONArray(rowInkSignatureJson)
            for (i in 0 until arr.length()) sig.add(arr.getDouble(i).toFloat())
        }
        return ExamTemplateProfile(
            id = id,
            name = name,
            level = runCatching { ExamTemplateLevel.valueOf(level) }.getOrDefault(ExamTemplateLevel.BOOK),
            subject = subject,
            bookOrPublisher = bookOrPublisher,
            columnCount = columnCount,
            optionLayout = optionLayout,
            avgRegionHeight = avgRegionHeight,
            verticalPitch = verticalPitch,
            columnBounds = bounds,
            sampleRegions = samples,
            rowInkSignature = sig,
            parentTemplateId = parentTemplateId,
            updatedAtMillis = updatedAtMillis
        )
    }

    private fun ExamTemplateProfile.toEntity(): ExamTemplateEntity {
        val boundsArr = JSONArray().apply {
            columnBounds.forEach { (l, r) ->
                put(JSONObject().put("l", l).put("r", r))
            }
        }
        val samplesArr = JSONArray().apply {
            sampleRegions.forEach { s ->
                put(
                    JSONObject()
                        .put("id", s.id)
                        .put("qn", s.questionNumber)
                        .put("type", s.type.name)
                        .put("l", s.left)
                        .put("t", s.top)
                        .put("r", s.right)
                        .put("b", s.bottom)
                        .put("col", s.columnIndex)
                )
            }
        }
        val sigArr = JSONArray().apply { rowInkSignature.forEach { put(it) } }
        return ExamTemplateEntity(
            id = id,
            name = name,
            level = level.name,
            subject = subject,
            bookOrPublisher = bookOrPublisher,
            columnCount = columnCount,
            optionLayout = optionLayout,
            avgRegionHeight = avgRegionHeight,
            verticalPitch = verticalPitch,
            columnBoundsJson = boundsArr.toString(),
            sampleRegionsJson = samplesArr.toString(),
            rowInkSignatureJson = sigArr.toString(),
            parentTemplateId = parentTemplateId,
            updatedAtMillis = updatedAtMillis
        )
    }

    private fun ExamSubmissionEntity.toDomain(): ExamSubmission {
        val map = mutableMapOf<String, String>()
        runCatching {
            val obj = JSONObject(answersJson)
            obj.keys().forEach { k -> map[k] = obj.optString(k, "") }
        }
        return ExamSubmission(
            id = id,
            examId = examId,
            studentId = studentId,
            studentName = studentName,
            rollNumber = rollNumber,
            answers = map,
            startedAtMillis = startedAtMillis,
            submittedAtMillis = submittedAtMillis,
            autoSubmitted = autoSubmitted,
            appSwitchCount = appSwitchCount,
            deviceToken = deviceToken,
            relayDelivered = relayDelivered
        )
    }

    private fun ExamSubmission.toEntity(): ExamSubmissionEntity {
        val obj = JSONObject().apply {
            answers.forEach { (k, v) -> put(k, v) }
        }
        return ExamSubmissionEntity(
            id = id,
            examId = examId,
            studentId = studentId,
            studentName = studentName,
            rollNumber = rollNumber,
            answersJson = obj.toString(),
            startedAtMillis = startedAtMillis,
            submittedAtMillis = submittedAtMillis,
            autoSubmitted = autoSubmitted,
            appSwitchCount = appSwitchCount,
            deviceToken = deviceToken,
            relayDelivered = relayDelivered
        )
    }

    private fun ExamAuditLogEntity.toDomain() = ExamAuditEvent(
        id = id,
        examId = examId,
        actorRole = runCatching { DeviceExamRole.valueOf(actorRole) }.getOrDefault(DeviceExamRole.STUDENT),
        eventType = eventType,
        detail = detail,
        timestampMillis = timestampMillis
    )
}
