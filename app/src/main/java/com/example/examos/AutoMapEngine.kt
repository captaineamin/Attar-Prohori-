package com.example.examos

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * SOLDIER AutoMap Engine (Level 1 — OCR-Free Visual Layout Detector).
 * Pure Kotlin grayscale projection analyzer:
 * 1. Adaptive brightness thresholding -> binary ink mask.
 * 2. Vertical projection profile -> automatic 1-column vs 2-column gutter split.
 * 3. Horizontal projection profile per column -> question block segmentation.
 * 4. Confidence calibration: >=95% Auto, 75-94% Preview, <75% Review.
 */
object AutoMapEngine {

    fun detectFromBitmap(
        bitmap: Bitmap,
        examId: String,
        pageIndex: Int,
        startQuestionNumber: Int = 1,
        defaultType: ExamQuestionType = ExamQuestionType.MCQ,
        maxAnalysisWidth: Int = 420
    ): AutoMapResult {
        val start = System.nanoTime()
        val origW = bitmap.width.coerceAtLeast(1)
        val origH = bitmap.height.coerceAtLeast(1)
        val scale = if (origW > maxAnalysisWidth) maxAnalysisWidth.toFloat() / origW.toFloat() else 1f
        val targetW = (origW * scale).toInt().coerceAtLeast(32)
        val targetH = (origH * scale).toInt().coerceAtLeast(32)
        val scaled = if (scale < 1f) Bitmap.createScaledBitmap(bitmap, targetW, targetH, true) else bitmap

        val pixels = IntArray(targetW * targetH)
        scaled.getPixels(pixels, 0, targetW, 0, 0, targetW, targetH)
        val grayscale = IntArray(pixels.size) { idx ->
            val argb = pixels[idx]
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            (r * 299 + g * 587 + b * 114) / 1000
        }
        if (scaled !== bitmap) {
            scaled.recycle()
        }
        val elapsedOffset = (System.nanoTime() - start) / 1_000_000L
        val core = detectFromGrayscale(
            grayscale = grayscale,
            width = targetW,
            height = targetH,
            examId = examId,
            pageIndex = pageIndex,
            startQuestionNumber = startQuestionNumber,
            defaultType = defaultType
        )
        return core.copy(processingTimeMs = core.processingTimeMs + elapsedOffset)
    }

    fun detectFromGrayscale(
        grayscale: IntArray,
        width: Int,
        height: Int,
        examId: String,
        pageIndex: Int,
        startQuestionNumber: Int = 1,
        defaultType: ExamQuestionType = ExamQuestionType.MCQ,
        forcedColumnCount: Int? = null
    ): AutoMapResult {
        val t0 = System.nanoTime()
        if (width < 16 || height < 16 || grayscale.size < width * height) {
            return AutoMapResult(emptyList(), 1, 0, 0, 0, 0L)
        }

        val inkMask = binarizeAdaptive(grayscale, width, height)
        val columns = detectColumnBounds(inkMask, width, height, forcedColumnCount)

        val regions = mutableListOf<ExamQuestionRegion>()
        var qNumber = startQuestionNumber
        val minBlockHeight = max(8, (height * 0.032f).toInt())
        val minMergeGap = max(3, (height * 0.016f).toInt())
        val padY = max(2, (height * 0.008f).toInt())
        val padX = max(2, (width * 0.01f).toInt())

        columns.forEachIndexed { colIdx, (colStartX, colEndX) ->
            val colWidth = (colEndX - colStartX).coerceAtLeast(1)
            val rowInkCounts = FloatArray(height) { y ->
                var ink = 0
                val rowBase = y * width
                for (x in colStartX until colEndX) {
                    if (inkMask[rowBase + x]) ink++
                }
                ink.toFloat() / colWidth.toFloat()
            }

            val rowActiveThreshold = computeRowThreshold(rowInkCounts)
            val rawBands = extractInkBands(rowInkCounts, rowActiveThreshold, minMergeGap, minBlockHeight)
            val medianHeight = median(rawBands.map { (it.second - it.first).toFloat() })

            for ((rawTop, rawBottom) in rawBands) {
                val bandH = rawBottom - rawTop
                if (bandH < minBlockHeight) continue

                // Ignore very thin top header/page-number band if spanning full width near edge
                val relTop = rawTop.toFloat() / height.toFloat()
                val relH = bandH.toFloat() / height.toFloat()
                if (relTop < 0.025f && relH < 0.04f && columns.size == 1) continue

                // Tight horizontal bounds within column
                val (tightLeft, tightRight) = findTightHorizontalBounds(
                    inkMask = inkMask,
                    width = width,
                    top = rawTop,
                    bottom = rawBottom,
                    colStartX = colStartX,
                    colEndX = colEndX
                )
                val inkFill = averageInkDensity(rowInkCounts, rawTop, rawBottom)
                val confidence = computeConfidence(
                    bandHeight = bandH.toFloat(),
                    medianHeight = medianHeight,
                    inkDensity = inkFill,
                    horizontalCoverage = (tightRight - tightLeft).toFloat() / colWidth.toFloat()
                )

                val l = (max(colStartX, tightLeft - padX)).toFloat() / width.toFloat()
                val r = (min(colEndX, tightRight + padX)).toFloat() / width.toFloat()
                val t = (max(0, rawTop - padY)).toFloat() / height.toFloat()
                val b = (min(height, rawBottom + padY)).toFloat() / height.toFloat()

                regions.add(
                    ExamQuestionRegion(
                        id = "${examId}_p${pageIndex}_q${qNumber}",
                        examId = examId,
                        pageIndex = pageIndex,
                        questionNumber = qNumber,
                        type = defaultType,
                        left = l,
                        top = t,
                        right = r,
                        bottom = b,
                        columnIndex = colIdx,
                        confidence = confidence,
                        source = "AUTOMAP"
                    ).clamped()
                )
                qNumber++
            }
        }

        val autoCount = regions.count { it.confidenceTier == AutoMapConfidenceTier.AUTO_ACCEPTED }
        val previewCount = regions.count { it.confidenceTier == AutoMapConfidenceTier.PREVIEW }
        val reviewCount = regions.count { it.confidenceTier == AutoMapConfidenceTier.NEEDS_REVIEW }
        val elapsedMs = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)

        return AutoMapResult(
            regions = regions,
            detectedColumns = columns.size,
            autoAcceptedCount = autoCount,
            previewCount = previewCount,
            reviewCount = reviewCount,
            processingTimeMs = elapsedMs
        )
    }

    /**
     * Computes a compact 32-bucket vertical ink-density signature used by ATLE for page alignment.
     */
    fun computeRowInkSignature(grayscale: IntArray, width: Int, height: Int, buckets: Int = 32): List<Float> {
        if (width <= 0 || height <= 0 || grayscale.size < width * height) return List(buckets) { 0f }
        val mask = binarizeAdaptive(grayscale, width, height)
        val out = MutableList(buckets) { 0f }
        for (b in 0 until buckets) {
            val y0 = (b * height) / buckets
            val y1 = max(y0 + 1, ((b + 1) * height) / buckets)
            var ink = 0
            var total = 0
            for (y in y0 until min(y1, height)) {
                val base = y * width
                for (x in 0 until width) {
                    if (mask[base + x]) ink++
                    total++
                }
            }
            out[b] = if (total == 0) 0f else ink.toFloat() / total.toFloat()
        }
        return out
    }

    private fun binarizeAdaptive(grayscale: IntArray, width: Int, height: Int): BooleanArray {
        val total = width * height
        var sum = 0L
        var minLum = 255
        var maxLum = 0
        for (i in 0 until total) {
            val lum = grayscale[i].coerceIn(0, 255)
            sum += lum
            if (lum < minLum) minLum = lum
            if (lum > maxLum) maxLum = lum
        }
        val mean = (sum / total).toInt()
        val contrast = maxLum - minLum
        if (contrast < 24) {
            // Blank or flat image: return empty mask
            return BooleanArray(total)
        }
        val threshold = (mean - max(18, (contrast * 0.22f).toInt())).coerceIn(40, 220)
        return BooleanArray(total) { i -> grayscale[i] < threshold }
    }

    private fun detectColumnBounds(
        inkMask: BooleanArray,
        width: Int,
        height: Int,
        forcedColumnCount: Int?
    ): List<Pair<Int, Int>> {
        if (forcedColumnCount == 1) return listOf(0 to width)
        if (forcedColumnCount == 2) {
            val mid = width / 2
            return listOf(0 to mid, mid to width)
        }

        val colDensity = FloatArray(width) { x ->
            var ink = 0
            for (y in 0 until height) {
                if (inkMask[y * width + x]) ink++
            }
            ink.toFloat() / height.toFloat()
        }

        // Search central band (38%..62%) for a clear vertical whitespace gutter
        val searchStart = (width * 0.38f).toInt()
        val searchEnd = (width * 0.62f).toInt()
        var bestGutterCenter = -1
        var lowestGutterDensity = Float.MAX_VALUE
        val winHalf = max(3, (width * 0.018f).toInt())

        for (x in searchStart..searchEnd) {
            var localSum = 0f
            var count = 0
            for (dx in -winHalf..winHalf) {
                val ix = x + dx
                if (ix in 0 until width) {
                    localSum += colDensity[ix]
                    count++
                }
            }
            val avg = localSum / max(1, count)
            if (avg < lowestGutterDensity) {
                lowestGutterDensity = avg
                bestGutterCenter = x
            }
        }

        val leftAvg = averageSlice(colDensity, (width * 0.08f).toInt(), (width * 0.38f).toInt())
        val rightAvg = averageSlice(colDensity, (width * 0.62f).toInt(), (width * 0.92f).toInt())
        val sideAvg = min(leftAvg, rightAvg)

        val hasStrongGutter = bestGutterCenter in searchStart..searchEnd &&
            sideAvg > 0.015f &&
            lowestGutterDensity < sideAvg * 0.22f

        return if (hasStrongGutter) {
            listOf(0 to bestGutterCenter, bestGutterCenter to width)
        } else {
            listOf(0 to width)
        }
    }

    private fun computeRowThreshold(rowInkCounts: FloatArray): Float {
        val maxVal = rowInkCounts.maxOrNull() ?: 0f
        if (maxVal < 0.01f) return 1.0f
        return max(0.012f, maxVal * 0.08f)
    }

    private fun extractInkBands(
        rowInkCounts: FloatArray,
        threshold: Float,
        minMergeGap: Int,
        minBlockHeight: Int
    ): List<Pair<Int, Int>> {
        val raw = mutableListOf<Pair<Int, Int>>()
        var inBand = false
        var bandStart = 0
        for (y in rowInkCounts.indices) {
            val active = rowInkCounts[y] >= threshold
            if (active && !inBand) {
                inBand = true
                bandStart = y
            } else if (!active && inBand) {
                inBand = false
                raw.add(bandStart to y)
            }
        }
        if (inBand) raw.add(bandStart to rowInkCounts.size)
        if (raw.isEmpty()) return emptyList()

        // Merge thin line gaps belonging to the same question block (e.g., stem + MCQ options)
        val merged = mutableListOf<Pair<Int, Int>>()
        var cur = raw.first()
        for (i in 1 until raw.size) {
            val next = raw[i]
            val gap = next.first - cur.second
            if (gap <= minMergeGap) {
                cur = cur.first to next.second
            } else {
                if (cur.second - cur.first >= minBlockHeight / 2) {
                    merged.add(cur)
                }
                cur = next
            }
        }
        if (cur.second - cur.first >= minBlockHeight / 2) {
            merged.add(cur)
        }
        return merged
    }

    private fun findTightHorizontalBounds(
        inkMask: BooleanArray,
        width: Int,
        top: Int,
        bottom: Int,
        colStartX: Int,
        colEndX: Int
    ): Pair<Int, Int> {
        var left = colEndX
        var right = colStartX
        for (y in top until bottom) {
            val rowBase = y * width
            for (x in colStartX until colEndX) {
                if (inkMask[rowBase + x]) {
                    if (x < left) left = x
                    if (x > right) right = x
                }
            }
        }
        return if (left < right) left to right else colStartX to colEndX
    }

    private fun averageInkDensity(rowInkCounts: FloatArray, start: Int, end: Int): Float {
        if (end <= start) return 0f
        var sum = 0f
        for (y in start until end) sum += rowInkCounts[y]
        return sum / (end - start).toFloat()
    }

    private fun averageSlice(arr: FloatArray, start: Int, end: Int): Float {
        val s = start.coerceIn(0, arr.size)
        val e = end.coerceIn(s, arr.size)
        if (e <= s) return 0f
        var sum = 0f
        for (i in s until e) sum += arr[i]
        return sum / (e - s).toFloat()
    }

    private fun median(values: List<Float>): Float {
        if (values.isEmpty()) return 0f
        val sorted = values.sorted()
        val m = sorted.size / 2
        return if (sorted.size % 2 == 0) (sorted[m - 1] + sorted[m]) / 2f else sorted[m]
    }

    private fun computeConfidence(
        bandHeight: Float,
        medianHeight: Float,
        inkDensity: Float,
        horizontalCoverage: Float
    ): Float {
        var score = 0.72f
        if (medianHeight > 0f) {
            val ratio = abs(bandHeight - medianHeight) / medianHeight
            score += when {
                ratio <= 0.28f -> 0.17f
                ratio <= 0.55f -> 0.08f
                else -> -0.14f
            }
        }
        score += when {
            inkDensity in 0.05f..0.42f -> 0.06f
            inkDensity < 0.025f -> -0.12f
            else -> -0.04f
        }
        score += when {
            horizontalCoverage >= 0.45f -> 0.03f
            horizontalCoverage < 0.22f -> -0.10f
            else -> 0f
        }
        return score.coerceIn(0.35f, 0.99f)
    }
}
