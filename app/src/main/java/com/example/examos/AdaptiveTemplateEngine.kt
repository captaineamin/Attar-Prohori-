package com.example.examos

import java.util.UUID
import kotlin.math.abs

/**
 * SOLDIER Adaptive Template Learning Engine (ATLE).
 * Learns reusable layout geometry from 2-3 teacher-drawn sample crops and applies
 * column rules + vertical signature cross-correlation alignment to new pages
 * from the same book, chapter, or publisher—100% offline with zero AI APIs.
 */
object AdaptiveTemplateEngine {

    fun learnTemplate(
        name: String,
        level: ExamTemplateLevel,
        subject: String,
        bookOrPublisher: String,
        optionLayout: String,
        sampleRegions: List<ExamQuestionRegion>,
        pageRowInkSignature: List<Float> = emptyList(),
        parentTemplateId: String? = null
    ): ExamTemplateProfile {
        val cleaned = sampleRegions.map { it.clamped() }.sortedWith(compareBy({ it.columnIndex }, { it.top }))
        require(cleaned.isNotEmpty()) { "At least one sample crop is required to learn a template." }

        val inferredColumns = cleaned.map { region ->
            val centerX = (region.left + region.right) / 2f
            if (centerX > 0.52f && cleaned.any { (it.left + it.right) / 2f < 0.48f }) 1 else 0
        }
        val columnCount = if (inferredColumns.distinct().size >= 2) 2 else 1

        val colBounds = (0 until columnCount).map { col ->
            val inCol = cleaned.filterIndexed { idx, _ -> inferredColumns[idx] == col }
            if (inCol.isEmpty()) {
                if (columnCount == 1) 0.04f to 0.96f
                else if (col == 0) 0.03f to 0.49f
                else 0.51f to 0.97f
            } else {
                val minL = inCol.minOf { it.left }.coerceIn(0f, 0.9f)
                val maxR = inCol.maxOf { it.right }.coerceIn(minL + 0.08f, 1f)
                minL to maxR
            }
        }

        val avgHeight = cleaned.map { it.heightNormalized }.average().toFloat().coerceIn(0.04f, 0.5f)
        val pitches = mutableListOf<Float>()
        for (col in 0 until columnCount) {
            val inCol = cleaned.filterIndexed { idx, _ -> inferredColumns[idx] == col }.sortedBy { it.top }
            for (i in 1 until inCol.size) {
                val diff = inCol[i].top - inCol[i - 1].top
                if (diff > 0.03f) pitches.add(diff)
            }
        }
        val verticalPitch = if (pitches.isNotEmpty()) {
            pitches.average().toFloat().coerceIn(avgHeight, 0.6f)
        } else {
            (avgHeight + 0.02f).coerceIn(0.05f, 0.6f)
        }

        val normalizedSamples = cleaned.mapIndexed { idx, region ->
            region.copy(columnIndex = inferredColumns[idx])
        }

        return ExamTemplateProfile(
            id = "tpl_${UUID.randomUUID().toString().take(8)}",
            name = name.trim().ifBlank { "Untitled Template" },
            level = level,
            subject = subject.trim().ifBlank { "General" },
            bookOrPublisher = bookOrPublisher.trim(),
            columnCount = columnCount,
            optionLayout = optionLayout.trim().ifBlank { "2x2 Grid" },
            avgRegionHeight = avgHeight,
            verticalPitch = verticalPitch,
            columnBounds = colBounds,
            sampleRegions = normalizedSamples,
            rowInkSignature = pageRowInkSignature,
            parentTemplateId = parentTemplateId
        )
    }

    /**
     * Applies a learned ATLE template to a new page, optionally aligning vertical drift
     * by cross-correlating the target page's row ink density signature with the template.
     */
    fun applyTemplate(
        template: ExamTemplateProfile,
        examId: String,
        targetPageIndex: Int,
        startQuestionNumber: Int,
        targetPageSignature: List<Float> = emptyList(),
        defaultType: ExamQuestionType = ExamQuestionType.MCQ,
        fillRemainingPage: Boolean = false
    ): List<ExamQuestionRegion> {
        val (shiftY, alignmentScore) = estimateVerticalShift(template.rowInkSignature, targetPageSignature)
        val out = mutableListOf<ExamQuestionRegion>()
        var qNum = startQuestionNumber

        val grouped = template.sampleRegions
            .sortedWith(compareBy({ it.columnIndex }, { it.top }))

        for (sample in grouped) {
            val shiftedTop = (sample.top + shiftY).coerceIn(0f, 0.94f)
            val shiftedBottom = (sample.bottom + shiftY).coerceIn(shiftedTop + 0.03f, 1f)
            val confidence = (0.82f + alignmentScore * 0.16f).coerceIn(0.72f, 0.98f)
            out.add(
                ExamQuestionRegion(
                    id = "${examId}_p${targetPageIndex}_q${qNum}",
                    examId = examId,
                    pageIndex = targetPageIndex,
                    questionNumber = qNum,
                    type = sample.type.takeIf { it != ExamQuestionType.MCQ } ?: defaultType,
                    left = sample.left,
                    top = shiftedTop,
                    right = sample.right,
                    bottom = shiftedBottom,
                    columnIndex = sample.columnIndex,
                    confidence = confidence,
                    source = "ATLE:${template.level.name}",
                    options = sample.options,
                    marks = sample.marks,
                    negativeMarks = sample.negativeMarks,
                    topic = template.subject
                ).clamped()
            )
            qNum++
        }

        // Optional projection downward to cover full page matching the learned vertical pitch
        if (fillRemainingPage && template.verticalPitch >= 0.05f) {
            for (col in 0 until template.columnCount) {
                val bounds = template.columnBounds.getOrElse(col) { 0.04f to 0.96f }
                val colLastBottom = out.filter { it.columnIndex == col }.maxOfOrNull { it.bottom } ?: 0.05f
                val gap = (template.verticalPitch - template.avgRegionHeight).coerceAtLeast(0.01f)
                var cursorTop = colLastBottom + gap
                while (cursorTop + template.avgRegionHeight <= 0.97f && out.size < 60) {
                    val cursorBottom = (cursorTop + template.avgRegionHeight).coerceAtMost(0.99f)
                    out.add(
                        ExamQuestionRegion(
                            id = "${examId}_p${targetPageIndex}_q${qNum}",
                            examId = examId,
                            pageIndex = targetPageIndex,
                            questionNumber = qNum,
                            type = defaultType,
                            left = bounds.first,
                            top = cursorTop,
                            right = bounds.second,
                            bottom = cursorBottom,
                            columnIndex = col,
                            confidence = 0.84f,
                            source = "ATLE_EXTRAPOLATED",
                            marks = 1.0,
                            topic = template.subject
                        ).clamped()
                    )
                    qNum++
                    cursorTop = cursorBottom + gap
                }
            }
        }

        return out.sortedWith(compareBy({ it.columnIndex }, { it.top }))
            .mapIndexed { idx, region ->
                region.copy(
                    questionNumber = startQuestionNumber + idx,
                    id = "${examId}_p${targetPageIndex}_q${startQuestionNumber + idx}"
                )
            }
    }

    /**
     * Resolves a template with Book -> Chapter -> Pattern inheritance override semantics.
     */
    fun resolveWithInheritance(
        bookTemplate: ExamTemplateProfile?,
        chapterTemplate: ExamTemplateProfile?,
        patternTemplate: ExamTemplateProfile?
    ): ExamTemplateProfile? {
        val base = bookTemplate ?: chapterTemplate ?: patternTemplate ?: return null
        var merged = base
        if (chapterTemplate != null && chapterTemplate.id != base.id) {
            merged = merged.copy(
                id = chapterTemplate.id,
                name = chapterTemplate.name,
                level = ExamTemplateLevel.CHAPTER,
                parentTemplateId = base.id,
                columnCount = chapterTemplate.columnCount,
                optionLayout = chapterTemplate.optionLayout.ifBlank { merged.optionLayout },
                avgRegionHeight = chapterTemplate.avgRegionHeight,
                verticalPitch = chapterTemplate.verticalPitch,
                columnBounds = chapterTemplate.columnBounds.ifEmpty { merged.columnBounds },
                sampleRegions = chapterTemplate.sampleRegions.ifEmpty { merged.sampleRegions },
                rowInkSignature = chapterTemplate.rowInkSignature.ifEmpty { merged.rowInkSignature }
            )
        }
        if (patternTemplate != null && patternTemplate.id != merged.id) {
            merged = merged.copy(
                id = patternTemplate.id,
                name = patternTemplate.name,
                level = ExamTemplateLevel.PATTERN,
                parentTemplateId = merged.id,
                optionLayout = patternTemplate.optionLayout.ifBlank { merged.optionLayout },
                avgRegionHeight = patternTemplate.avgRegionHeight,
                verticalPitch = patternTemplate.verticalPitch,
                sampleRegions = patternTemplate.sampleRegions.ifEmpty { merged.sampleRegions },
                rowInkSignature = patternTemplate.rowInkSignature.ifEmpty { merged.rowInkSignature }
            )
        }
        return merged
    }

    internal fun estimateVerticalShift(
        templateSig: List<Float>,
        targetSig: List<Float>
    ): Pair<Float, Float> {
        if (templateSig.size < 8 || templateSig.size != targetSig.size) {
            return 0f to 0.5f
        }
        val n = templateSig.size
        val maxShift = (n / 6).coerceAtLeast(1)
        var bestShift = 0
        var bestScore = -1f

        for (shift in -maxShift..maxShift) {
            var num = 0f
            var denA = 0f
            var denB = 0f
            for (i in 0 until n) {
                val j = i + shift
                if (j in 0 until n) {
                    val a = templateSig[i]
                    val b = targetSig[j]
                    num += a * b
                    denA += a * a
                    denB += b * b
                }
            }
            val denom = kotlin.math.sqrt(denA * denB)
            val corr = if (denom > 0.0001f) num / denom else 0f
            if (corr > bestScore) {
                bestScore = corr
                bestShift = shift
            }
        }
        val normalizedShift = bestShift.toFloat() / n.toFloat()
        val safeShift = if (abs(normalizedShift) <= 0.18f) normalizedShift else 0f
        return safeShift to bestScore.coerceIn(0f, 1f)
    }
}
