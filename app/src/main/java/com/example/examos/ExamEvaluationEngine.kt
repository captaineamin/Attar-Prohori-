package com.example.examos

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Deterministic, 100% offline evaluation engine supporting MCQ, True/False,
 * Fill in the Blank, negative marking, pending manual CQ/Short Answer slots,
 * topic/subject accuracy analytics, duplicate suppression, and Merit List ranking.
 */
object ExamEvaluationEngine {

    fun evaluateSubmission(
        exam: ExamDefinition,
        questions: List<ExamQuestionRegion>,
        submission: ExamSubmission
    ): ExamResultSummary {
        val sortedQuestions = questions.sortedWith(compareBy({ it.pageIndex }, { it.questionNumber }))
        val evaluations = mutableListOf<QuestionEvaluation>()
        val topicBuckets = linkedMapOf<String, MutableList<QuestionEvaluation>>()

        var score = 0.0
        var maxAutoMarks = 0.0
        var negativeDeduction = 0.0
        var correctCount = 0
        var wrongCount = 0
        var skippedCount = 0
        var pendingManualCount = 0

        for (q in sortedQuestions) {
            val rawStudent = submission.answers[q.id].orEmpty().trim()
            val rawCorrect = q.correctAnswer.trim()
            val topicName = q.topic.ifBlank { exam.subject.ifBlank { "General" } }

            val eval = if (!q.type.autoGradable || rawCorrect.isBlank()) {
                if (rawStudent.isBlank()) skippedCount++ else pendingManualCount++
                QuestionEvaluation(
                    questionId = q.id,
                    questionNumber = q.questionNumber,
                    type = q.type,
                    topic = topicName,
                    studentAnswer = rawStudent,
                    correctAnswer = rawCorrect,
                    isCorrect = false,
                    isSkipped = rawStudent.isBlank(),
                    isPendingManual = rawStudent.isNotBlank() && !q.type.autoGradable,
                    awardedMarks = 0.0
                )
            } else {
                maxAutoMarks += q.marks
                if (rawStudent.isBlank()) {
                    skippedCount++
                    QuestionEvaluation(
                        questionId = q.id,
                        questionNumber = q.questionNumber,
                        type = q.type,
                        topic = topicName,
                        studentAnswer = "",
                        correctAnswer = rawCorrect,
                        isCorrect = false,
                        isSkipped = true,
                        isPendingManual = false,
                        awardedMarks = 0.0
                    )
                } else if (normalizeAnswer(rawStudent, q.type) == normalizeAnswer(rawCorrect, q.type)) {
                    correctCount++
                    score += q.marks
                    QuestionEvaluation(
                        questionId = q.id,
                        questionNumber = q.questionNumber,
                        type = q.type,
                        topic = topicName,
                        studentAnswer = rawStudent,
                        correctAnswer = rawCorrect,
                        isCorrect = true,
                        isSkipped = false,
                        isPendingManual = false,
                        awardedMarks = q.marks
                    )
                } else {
                    wrongCount++
                    val penalty = if (q.negativeMarks > 0.0) q.negativeMarks else exam.negativeMarkPerWrong
                    negativeDeduction += penalty
                    score -= penalty
                    QuestionEvaluation(
                        questionId = q.id,
                        questionNumber = q.questionNumber,
                        type = q.type,
                        topic = topicName,
                        studentAnswer = rawStudent,
                        correctAnswer = rawCorrect,
                        isCorrect = false,
                        isSkipped = false,
                        isPendingManual = false,
                        awardedMarks = -penalty
                    )
                }
            }

            evaluations.add(eval)
            topicBuckets.getOrPut(topicName) { mutableListOf() }.add(eval)
        }

        val qMarksMap = sortedQuestions.associate { it.id to it.marks }
        val topicBreakdown = topicBuckets.map { (topic, list) ->
            val corr = list.count { it.isCorrect }
            val wrg = list.count { !it.isCorrect && !it.isSkipped && !it.isPendingManual }
            val skip = list.count { it.isSkipped }
            val earned = list.sumOf { it.awardedMarks }.coerceAtLeast(0.0)
            val possible = list.filter { it.type.autoGradable && it.correctAnswer.isNotBlank() }
                .sumOf { qMarksMap[it.questionId] ?: 1.0 }
            SubjectAccuracy(
                topic = topic,
                correct = corr,
                wrong = wrg,
                skipped = skip,
                earnedMarks = round2(earned),
                possibleMarks = round2(possible)
            )
        }

        return ExamResultSummary(
            examId = exam.id,
            submissionId = submission.id,
            studentId = submission.studentId,
            studentName = submission.studentName,
            rollNumber = submission.rollNumber,
            score = round2(score),
            maxAutoMarks = round2(maxAutoMarks),
            negativeDeduction = round2(negativeDeduction),
            correctCount = correctCount,
            wrongCount = wrongCount,
            skippedCount = skippedCount,
            pendingManualCount = pendingManualCount,
            elapsedSeconds = submission.elapsedSeconds,
            appSwitchCount = submission.appSwitchCount,
            questionEvaluations = evaluations,
            topicBreakdown = topicBreakdown
        )
    }

    /**
     * Deduplicates submissions by (examId, studentId) keeping the earliest submitted copy,
     * evaluates each, and ranks by score DESC then elapsedSeconds ASC.
     */
    fun buildMeritList(
        exam: ExamDefinition,
        questions: List<ExamQuestionRegion>,
        submissions: List<ExamSubmission>
    ): List<MeritEntry> {
        val uniqueSubmissions = submissions
            .filter { it.examId == exam.id }
            .sortedBy { it.submittedAtMillis }
            .distinctBy { "${it.examId}|${it.studentId.trim().lowercase(Locale.ROOT)}" }

        val summaries = uniqueSubmissions.map { evaluateSubmission(exam, questions, it) }
        val ranked = summaries.sortedWith(
            compareByDescending<ExamResultSummary> { it.score }
                .thenBy { it.elapsedSeconds }
                .thenBy { it.appSwitchCount }
                .thenBy { it.studentName.lowercase(Locale.ROOT) }
        )

        return ranked.mapIndexed { idx, s ->
            MeritEntry(
                rank = idx + 1,
                studentId = s.studentId,
                studentName = s.studentName,
                rollNumber = s.rollNumber,
                score = s.score,
                maxAutoMarks = s.maxAutoMarks,
                correctCount = s.correctCount,
                wrongCount = s.wrongCount,
                elapsedSeconds = s.elapsedSeconds,
                appSwitchCount = s.appSwitchCount
            )
        }
    }

    private fun normalizeAnswer(raw: String, type: ExamQuestionType): String {
        val compact = raw.trim().replace(Regex("\\s+"), " ").uppercase(Locale.ROOT)
        return when (type) {
            ExamQuestionType.TRUE_FALSE -> when (compact) {
                "T", "TRUE", "1", "YES", "সত্য" -> "TRUE"
                "F", "FALSE", "0", "NO", "মিথ্যা" -> "FALSE"
                else -> compact
            }
            ExamQuestionType.MCQ -> compact.take(1)
            else -> compact
        }
    }

    private fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}
