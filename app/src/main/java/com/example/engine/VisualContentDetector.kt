package com.example.engine

import android.graphics.Bitmap
import androidx.core.graphics.scale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * 100%-on-device real-time visual image & video frame analyzer.
 * Evaluates sampled screen/media frames using YCbCr + RGB/HSV skin-chrominance modeling,
 * center-frame region weighting, and contiguous spatial block clustering (zero network/AI APIs).
 */
object VisualContentDetector {

    data class VisualAnalysisResult(
        val isSuspicious: Boolean,
        val isHighConfidence: Boolean,
        val skinRatio: Float,
        val centralSkinRatio: Float,
        val maxClusterRatio: Float
    )

    data class ExtendedVisualResult(
        val explicitResult: VisualAnalysisResult,
        val crimsonViolenceRatio: Float,
        val isViolenceGoreFlagged: Boolean,
        val recommendedBlurPx: Int
    ) {
        val shouldBlur: Boolean
            get() = explicitResult.isSuspicious || isViolenceGoreFlagged
    }

    private const val TARGET_WIDTH = 72
    private const val TARGET_HEIGHT = 108

    /**
     * Extended zero-server on-device frame scan adding dense crimson/blood-red clustering
     * for violence/gore thumbnail & video frame protection alongside explicit skin analysis.
     */
    fun analyzeExtendedPixels(
        argbPixels: IntArray,
        width: Int,
        height: Int
    ): ExtendedVisualResult {
        val explicit = analyzeSampledPixels(argbPixels, width, height)
        if (width < 12 || height < 12 || argbPixels.size < width * height) {
            return ExtendedVisualResult(explicit, 0f, false, 0)
        }
        val yStart = (height * 0.10f).toInt()
        val yEnd = (height * 0.92f).toInt().coerceAtLeast(yStart + 1)
        var total = 0
        var crimson = 0
        for (y in yStart until yEnd) {
            val rowOff = y * width
            for (x in 0 until width) {
                val p = argbPixels[rowOff + x]
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF
                total++
                if (r in 120..240 && g < 48 && b < 48 && (r - g) >= 85 && (r - b) >= 85) {
                    crimson++
                }
            }
        }
        val ratio = if (total > 0) crimson.toFloat() / total.toFloat() else 0f
        val violenceFlagged = ratio >= 0.24f
        val blurPx = when {
            explicit.isHighConfidence || ratio >= 0.36f -> 24
            explicit.isSuspicious || violenceFlagged -> 18
            else -> 0
        }
        return ExtendedVisualResult(
            explicitResult = explicit,
            crimsonViolenceRatio = ratio,
            isViolenceGoreFlagged = violenceFlagged,
            recommendedBlurPx = blurPx
        )
    }

    fun analyzeExtendedPixelsFromBitmap(sourceBitmap: Bitmap): ExtendedVisualResult {
        var swBitmap: Bitmap? = null
        var scaledBitmap: Bitmap? = null
        return try {
            swBitmap = if (sourceBitmap.config == Bitmap.Config.ARGB_8888) {
                sourceBitmap
            } else {
                sourceBitmap.copy(Bitmap.Config.ARGB_8888, false)
            } ?: return ExtendedVisualResult(
                VisualAnalysisResult(false, false, 0f, 0f, 0f), 0f, false, 0
            )
            scaledBitmap = if (swBitmap.width == TARGET_WIDTH && swBitmap.height == TARGET_HEIGHT) {
                swBitmap
            } else {
                swBitmap.scale(TARGET_WIDTH, TARGET_HEIGHT, false)
            }
            val w = scaledBitmap.width
            val h = scaledBitmap.height
            val pixels = IntArray(w * h)
            scaledBitmap.getPixels(pixels, 0, w, 0, 0, w, h)
            analyzeExtendedPixels(pixels, w, h)
        } catch (_: Exception) {
            ExtendedVisualResult(
                VisualAnalysisResult(false, false, 0f, 0f, 0f), 0f, false, 0
            )
        } finally {
            if (scaledBitmap != null && scaledBitmap !== swBitmap && scaledBitmap !== sourceBitmap) {
                scaledBitmap.recycle()
            }
            if (swBitmap != null && swBitmap !== sourceBitmap) {
                swBitmap.recycle()
            }
        }
    }

    fun isVisualScanTargetApp(packageName: String): Boolean {
        if (AdultFilterEngine.isKeyboardPackage(packageName)) return false
        if (AdultFilterEngine.isBrowserOrFileOrVideoApp(packageName)) return true
        if (AdultFilterEngine.isSocialOrYouTubeApp(packageName)) return true
        val lower = packageName.lowercase()
        if (AdultFilterEngine.isDefaultCommunicationApp(packageName) &&
            !lower.contains("telegram")
        ) {
            return false
        }
        return lower.contains("video") ||
            lower.contains("player") ||
            lower.contains("gallery") ||
            lower.contains("photos") ||
            lower.contains("telegram") ||
            lower.contains("discord")
    }

    /**
     * Converts an Accessibility screenshot Bitmap (often HARDWARE config) into a small
     * downsampled software ARGB_8888 grid and recycles all temporary bitmaps immediately.
     */
    fun analyzeBitmap(sourceBitmap: Bitmap): VisualAnalysisResult {
        var swBitmap: Bitmap? = null
        var scaledBitmap: Bitmap? = null
        return try {
            swBitmap = if (sourceBitmap.config == Bitmap.Config.ARGB_8888) {
                sourceBitmap
            } else {
                sourceBitmap.copy(Bitmap.Config.ARGB_8888, false)
            } ?: return VisualAnalysisResult(false, false, 0f, 0f, 0f)

            scaledBitmap = if (swBitmap.width == TARGET_WIDTH && swBitmap.height == TARGET_HEIGHT) {
                swBitmap
            } else {
                swBitmap.scale(TARGET_WIDTH, TARGET_HEIGHT, false)
            }

            val w = scaledBitmap.width
            val h = scaledBitmap.height
            val pixels = IntArray(w * h)
            scaledBitmap.getPixels(pixels, 0, w, 0, 0, w, h)
            analyzeSampledPixels(pixels, w, h)
        } catch (_: Exception) {
            VisualAnalysisResult(false, false, 0f, 0f, 0f)
        } finally {
            if (scaledBitmap != null && scaledBitmap !== swBitmap && scaledBitmap !== sourceBitmap) {
                scaledBitmap.recycle()
            }
            if (swBitmap != null && swBitmap !== sourceBitmap) {
                swBitmap.recycle()
            }
        }
    }

    /**
     * Pure JVM-testable pixel frame analyzer.
     */
    fun analyzeSampledPixels(argbPixels: IntArray, width: Int, height: Int): VisualAnalysisResult {
        if (width < 12 || height < 12 || argbPixels.size < width * height) {
            return VisualAnalysisResult(false, false, 0f, 0f, 0f)
        }

        // Ignore top status/address bar (10%) and bottom nav bar (8%)
        val yStart = (height * 0.10f).toInt()
        val yEnd = (height * 0.92f).toInt().coerceAtLeast(yStart + 1)

        val centralXStart = (width * 0.12f).toInt()
        val centralXEnd = (width * 0.88f).toInt()
        val centralYStart = (height * 0.18f).toInt()
        val centralYEnd = (height * 0.84f).toInt()

        var totalSampled = 0
        var skinCount = 0
        var centralTotal = 0
        var centralSkin = 0

        val skinMask = BooleanArray(width * height)

        for (y in yStart until yEnd) {
            val rowOffset = y * width
            val inCentralY = y in centralYStart until centralYEnd
            for (x in 0 until width) {
                val pixel = argbPixels[rowOffset + x]
                totalSampled++
                val isSkin = isSkinPixel(pixel)
                if (isSkin) {
                    skinCount++
                    skinMask[rowOffset + x] = true
                }
                if (inCentralY && x in centralXStart until centralXEnd) {
                    centralTotal++
                    if (isSkin) centralSkin++
                }
            }
        }

        if (totalSampled == 0 || centralTotal == 0) {
            return VisualAnalysisResult(false, false, 0f, 0f, 0f)
        }

        val skinRatio = skinCount.toFloat() / totalSampled.toFloat()
        val centralSkinRatio = centralSkin.toFloat() / centralTotal.toFloat()
        val maxClusterRatio = computeLargestSkinClusterRatio(skinMask, width, yStart, yEnd, totalSampled)

        val isHighConfidence = centralSkinRatio >= 0.54f && maxClusterRatio >= 0.40f
        val isSuspicious = isHighConfidence ||
            (centralSkinRatio >= 0.38f && skinRatio >= 0.30f && maxClusterRatio >= 0.28f)

        return VisualAnalysisResult(
            isSuspicious = isSuspicious,
            isHighConfidence = isHighConfidence,
            skinRatio = skinRatio,
            centralSkinRatio = centralSkinRatio,
            maxClusterRatio = maxClusterRatio
        )
    }

    private fun isSkinPixel(argb: Int): Boolean {
        val r = (argb ushr 16) and 0xFF
        val g = (argb ushr 8) and 0xFF
        val b = argb and 0xFF

        // Filter out dark shadows, near-white UI backgrounds, and low-saturation neutral grays
        if (r < 75 || g < 40 || b < 20) return false
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        if (maxC - minC <= 14) return false
        if (r <= g || r <= b) return false
        if (abs(r - g) <= 10) return false

        // YCbCr chrominance skin subspace
        val y = 0.299 * r + 0.587 * g + 0.114 * b
        if (y < 60.0 || y > 238.0) return false
        val cb = 128.0 - 0.168736 * r - 0.331264 * g + 0.5 * b
        val cr = 128.0 + 0.5 * r - 0.418688 * g - 0.081312 * b
        return cb in 77.0..127.0 && cr in 133.0..175.0
    }

    private fun computeLargestSkinClusterRatio(
        mask: BooleanArray,
        width: Int,
        yStart: Int,
        yEnd: Int,
        totalSampled: Int
    ): Float {
        val visited = BooleanArray(mask.size)
        val queue = IntArray(mask.size)
        var maxComponent = 0

        for (y in yStart until yEnd) {
            val rowOff = y * width
            for (x in 0 until width) {
                val startIdx = rowOff + x
                if (!mask[startIdx] || visited[startIdx]) continue

                var head = 0
                var tail = 0
                queue[tail++] = startIdx
                visited[startIdx] = true
                var count = 0

                while (head < tail) {
                    val idx = queue[head++]
                    count++
                    val cy = idx / width
                    val cx = idx % width

                    if (cx + 1 < width) {
                        val n = idx + 1
                        if (mask[n] && !visited[n]) {
                            visited[n] = true
                            queue[tail++] = n
                        }
                    }
                    if (cx - 1 >= 0) {
                        val n = idx - 1
                        if (mask[n] && !visited[n]) {
                            visited[n] = true
                            queue[tail++] = n
                        }
                    }
                    if (cy + 1 < yEnd) {
                        val n = idx + width
                        if (mask[n] && !visited[n]) {
                            visited[n] = true
                            queue[tail++] = n
                        }
                    }
                    if (cy - 1 >= yStart) {
                        val n = idx - width
                        if (mask[n] && !visited[n]) {
                            visited[n] = true
                            queue[tail++] = n
                        }
                    }
                }
                if (count > maxComponent) maxComponent = count
            }
        }
        return maxComponent.toFloat() / totalSampled.toFloat()
    }
}
