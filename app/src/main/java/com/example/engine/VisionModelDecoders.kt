package com.example.engine

import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/**
 * Pure-JVM decoders, tensor preprocessors, model validators, and online/offline
 * hybrid contracts for the AI Visual Shield engine.
 *
 * Compatible with:
 * - Bundled 100% free open-source `nsfw.tflite` (Apache 2.0, `[1, 224, 224, 3]` BGR Caffe-mean, `[SFW, NSFW]`)
 * - Ultralytics YOLOv8 `.tflite` object detection exports (`[1, 4+C, N]` and `[1, N, 4+C]`)
 * - MobileNetV2 / EfficientNet / NSFW / Violence `.tflite` classification exports (`[1, C]`)
 */
object VisionModelDecoders {

    val DEFAULT_YOLO_SAFETY_LABELS = listOf(
        "person",
        "exposed_content",
        "suggestive_attire",
        "violence",
        "weapon",
        "blood_gore"
    )

    val DEFAULT_CLASSIFIER_LABELS = listOf(
        "safe",
        "suggestive",
        "explicit",
        "violence_gore",
        "disturbing"
    )

    val FLAGGED_CLASS_KEYWORDS = listOf(
        "explicit", "nsfw", "nude", "porn", "hentai", "sexy", "suggestive",
        "exposed", "violence", "gore", "blood", "weapon", "knife", "gun", "fight", "disturbing"
    )

    const val MIN_MODEL_BYTES = 1024L
    const val MAX_MODEL_BYTES = 200L * 1024L * 1024L // 200 MB safety guard
    private const val TFLITE_MAGIC = "TFL3"

    data class DetectionBox(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
        val confidence: Float,
        val classId: Int,
        val label: String
    ) {
        val isSafetyFlag: Boolean
            get() = FLAGGED_CLASS_KEYWORDS.any { kw -> label.lowercase().contains(kw) }
    }

    data class ClassificationResult(
        val topIndex: Int,
        val topLabel: String,
        val topConfidence: Float,
        val probabilities: FloatArray,
        val flagged: Boolean
    )

    data class ModelValidationResult(
        val valid: Boolean,
        val sha256Hex: String = "",
        val sizeBytes: Long = 0L,
        val error: String = ""
    )

    data class VisionScanResult(
        val source: String,
        val flagged: Boolean,
        val highConfidence: Boolean,
        val confidence: Float,
        val summary: String,
        val detections: List<DetectionBox> = emptyList(),
        val latencyMs: Long = 0L,
        val accelerator: String = "CPU"
    )

    sealed interface OnlineVisionAvailability {
        data object Available : OnlineVisionAvailability
        data class PendingSetup(val reason: String) : OnlineVisionAvailability
    }

    interface OnlineVisionProvider {
        val displayName: String
        fun availability(): OnlineVisionAvailability
        suspend fun analyzeFrame(
            jpegBytes: ByteArray,
            config: VisualShieldConfig
        ): Result<VisionScanResult>
    }

    /**
     * Default offline-only provider. Paid cloud AI (Firebase AI Logic) has been removed
     * so all visual detection stays 100% free, open-source, and private on-device.
     */
    object UnprovisionedOnlineVisionProvider : OnlineVisionProvider {
        override val displayName: String = "Open-Source Offline Only"

        override fun availability(): OnlineVisionAvailability =
            OnlineVisionAvailability.PendingSetup(
                "Cloud AI removed — 100% free open-source on-device scanning is active."
            )

        override suspend fun analyzeFrame(
            jpegBytes: ByteArray,
            config: VisualShieldConfig
        ): Result<VisionScanResult> = Result.failure(
            IllegalStateException("Cloud AI is disabled. All scanning runs 100% offline & free on-device.")
        )
    }

    /**
     * Resizes ARGB pixel buffer into a flat normalized RGB float tensor (`[H * W * 3]`)
     * suitable for LiteRT `TensorBuffer.writeFloat(...)`.
     */
    fun preprocessArgbToRgbFloat(
        argbPixels: IntArray,
        srcWidth: Int,
        srcHeight: Int,
        dstWidth: Int,
        dstHeight: Int,
        mean: Float = 0f,
        std: Float = 255f
    ): FloatArray {
        require(srcWidth > 0 && srcHeight > 0 && dstWidth > 0 && dstHeight > 0) {
            "Invalid image dimensions"
        }
        require(argbPixels.size >= srcWidth * srcHeight) {
            "Pixel buffer smaller than srcWidth * srcHeight"
        }
        val safeStd = if (std == 0f) 1f else std
        val out = FloatArray(dstWidth * dstHeight * 3)
        val xScale = srcWidth.toFloat() / dstWidth.toFloat()
        val yScale = srcHeight.toFloat() / dstHeight.toFloat()

        var outIdx = 0
        for (y in 0 until dstHeight) {
            val srcY = min(srcHeight - 1, (y * yScale).toInt())
            val rowOff = srcY * srcWidth
            for (x in 0 until dstWidth) {
                val srcX = min(srcWidth - 1, (x * xScale).toInt())
                val p = argbPixels[rowOff + srcX]
                val r = ((p ushr 16) and 0xFF).toFloat()
                val g = ((p ushr 8) and 0xFF).toFloat()
                val b = (p and 0xFF).toFloat()
                out[outIdx++] = (r - mean) / safeStd
                out[outIdx++] = (g - mean) / safeStd
                out[outIdx++] = (b - mean) / safeStd
            }
        }
        return out
    }

    /**
     * Exact preprocessing required by the bundled Apache-2.0 Open NSFW `.tflite` model
     * (`devzwy/TensorflowLite-NSFW-Android`, `[1, 224, 224, 3]` float32):
     * BGR channel order with Caffe mean subtraction (`B - 104`, `G - 117`, `R - 123`).
     */
    fun preprocessArgbToOpenNsfwBgrFloat(
        argbPixels: IntArray,
        srcWidth: Int,
        srcHeight: Int,
        dstSize: Int = 224
    ): FloatArray {
        require(srcWidth > 0 && srcHeight > 0 && dstSize > 0) { "Invalid image dimensions" }
        require(argbPixels.size >= srcWidth * srcHeight) { "Pixel buffer smaller than srcWidth * srcHeight" }
        val out = FloatArray(dstSize * dstSize * 3)
        val xScale = srcWidth.toFloat() / dstSize.toFloat()
        val yScale = srcHeight.toFloat() / dstSize.toFloat()
        var outIdx = 0
        for (y in 0 until dstSize) {
            val srcY = min(srcHeight - 1, (y * yScale).toInt())
            val rowOff = srcY * srcWidth
            for (x in 0 until dstSize) {
                val srcX = min(srcWidth - 1, (x * xScale).toInt())
                val p = argbPixels[rowOff + srcX]
                val r = ((p ushr 16) and 0xFF).toFloat()
                val g = ((p ushr 8) and 0xFF).toFloat()
                val b = (p and 0xFF).toFloat()
                out[outIdx++] = b - 104f
                out[outIdx++] = g - 117f
                out[outIdx++] = r - 123f
            }
        }
        return out
    }

    /**
     * Decodes `[sfwProb, nsfwProb]` output from the bundled open-source Open NSFW `.tflite` model.
     */
    fun decodeOpenNsfwOutput(
        output: FloatArray,
        confidenceThreshold: Float = 0.55f
    ): ClassificationResult {
        if (output.size < 2) {
            return decodeClassifierOutput(output, confidenceThreshold = confidenceThreshold)
        }
        val probs = if (output.any { it < 0f || it > 1f } || output.sum() > 1.05f) {
            softmax(floatArrayOf(output[0], output[1]))
        } else {
            floatArrayOf(output[0].coerceIn(0f, 1f), output[1].coerceIn(0f, 1f))
        }
        val nsfwProb = probs[1]
        val flagged = nsfwProb >= confidenceThreshold
        return ClassificationResult(
            topIndex = if (flagged) 1 else 0,
            topLabel = if (flagged) "explicit_nsfw" else "safe",
            topConfidence = if (flagged) nsfwProb else probs[0],
            probabilities = probs,
            flagged = flagged
        )
    }

    /**
     * Infers Ultralytics YOLOv8 output tensor layout (`[1, 4+C, N]` vs `[1, N, 4+C]`)
     * and returns NMS-filtered bounding boxes normalized to `[0f..1f]`.
     */
    fun decodeYoloV8Auto(
        output: FloatArray,
        inputSize: Int = 640,
        confidenceThreshold: Float = 0.45f,
        iouThreshold: Float = 0.45f,
        labels: List<String> = DEFAULT_YOLO_SAFETY_LABELS
    ): List<DetectionBox> {
        if (output.isEmpty()) return emptyList()
        val candidates = listOf(8400, 2100, 5040, 3549, 1029)
        val numAnchors = candidates.firstOrNull { anchor ->
            output.size % anchor == 0 && (output.size / anchor) in 5..120
        } ?: return emptyList()
        val numChannels = output.size / numAnchors
        // Default Ultralytics TFLite export is channel-major [1, 4+C, N]
        return decodeYoloV8Output(
            output = output,
            numChannels = numChannels,
            numAnchors = numAnchors,
            channelMajor = true,
            inputScale = if (inputSize > 0) inputSize.toFloat() else 1f,
            confidenceThreshold = confidenceThreshold,
            iouThreshold = iouThreshold,
            labels = labels
        )
    }

    /**
     * Decodes YOLOv8 detection outputs in either:
     * - `channelMajor = true`: `[1, 4 + numClasses, numAnchors]`
     * - `channelMajor = false`: `[1, numAnchors, 4 + numClasses]`
     *
     * Coordinates are normalized into `[0f..1f]` regardless of whether the model emits
     * pixel coordinates (`0..640`) or normalized coordinates (`0..1`).
     */
    fun decodeYoloV8Output(
        output: FloatArray,
        numChannels: Int,
        numAnchors: Int,
        channelMajor: Boolean = true,
        inputScale: Float = 640f,
        confidenceThreshold: Float = 0.45f,
        iouThreshold: Float = 0.45f,
        labels: List<String> = DEFAULT_YOLO_SAFETY_LABELS
    ): List<DetectionBox> {
        if (numChannels <= 4 || numAnchors <= 0 || output.size < numChannels * numAnchors) {
            return emptyList()
        }
        val numClasses = numChannels - 4
        val rawBoxes = ArrayList<DetectionBox>(32)

        fun readValue(channel: Int, anchor: Int): Float {
            return if (channelMajor) {
                output[channel * numAnchors + anchor]
            } else {
                output[anchor * numChannels + channel]
            }
        }

        for (a in 0 until numAnchors) {
            var bestClass = -1
            var bestScore = confidenceThreshold
            for (c in 0 until numClasses) {
                val score = readValue(4 + c, a)
                if (score > bestScore && score.isFinite()) {
                    bestScore = score
                    bestClass = c
                }
            }
            if (bestClass < 0) continue

            val cx = readValue(0, a)
            val cy = readValue(1, a)
            val w = readValue(2, a)
            val h = readValue(3, a)
            if (!cx.isFinite() || !cy.isFinite() || !w.isFinite() || !h.isFinite() || w <= 0f || h <= 0f) {
                continue
            }

            // Normalize pixel coordinates (e.g. 0..640) down to 0..1 while leaving already-normalized intact
            val denom = if (max(max(cx, cy), max(w, h)) > 2f && inputScale > 1f) inputScale else 1f
            val ncx = cx / denom
            val ncy = cy / denom
            val nw = w / denom
            val nh = h / denom

            val left = (ncx - nw / 2f).coerceIn(0f, 1f)
            val top = (ncy - nh / 2f).coerceIn(0f, 1f)
            val right = (ncx + nw / 2f).coerceIn(0f, 1f)
            val bottom = (ncy + nh / 2f).coerceIn(0f, 1f)
            if (right <= left || bottom <= top) continue

            val label = labels.getOrElse(bestClass) { "class_$bestClass" }
            rawBoxes += DetectionBox(
                left = left,
                top = top,
                right = right,
                bottom = bottom,
                confidence = bestScore.coerceIn(0f, 1f),
                classId = bestClass,
                label = label
            )
        }

        return nonMaxSuppression(rawBoxes, iouThreshold)
    }

    fun nonMaxSuppression(
        boxes: List<DetectionBox>,
        iouThreshold: Float = 0.45f,
        maxDetections: Int = 25
    ): List<DetectionBox> {
        if (boxes.size <= 1) return boxes
        val sorted = boxes.sortedByDescending { it.confidence }
        val kept = ArrayList<DetectionBox>(min(sorted.size, maxDetections))

        for (candidate in sorted) {
            var suppressed = false
            for (chosen in kept) {
                if (chosen.classId == candidate.classId && computeIoU(chosen, candidate) > iouThreshold) {
                    suppressed = true
                    break
                }
            }
            if (!suppressed) {
                kept += candidate
                if (kept.size >= maxDetections) break
            }
        }
        return kept
    }

    fun computeIoU(a: DetectionBox, b: DetectionBox): Float {
        val interLeft = max(a.left, b.left)
        val interTop = max(a.top, b.top)
        val interRight = min(a.right, b.right)
        val interBottom = min(a.bottom, b.bottom)
        val interW = max(0f, interRight - interLeft)
        val interH = max(0f, interBottom - interTop)
        val interArea = interW * interH
        if (interArea <= 0f) return 0f

        val areaA = max(0f, a.right - a.left) * max(0f, a.bottom - a.top)
        val areaB = max(0f, b.right - b.left) * max(0f, b.bottom - b.top)
        val union = areaA + areaB - interArea
        return if (union > 0f) interArea / union else 0f
    }

    /**
     * Decodes MobileNetV2 / NSFW / Violence classifier logits or probabilities.
     */
    fun decodeClassifierOutput(
        logitsOrProbs: FloatArray,
        labels: List<String> = DEFAULT_CLASSIFIER_LABELS,
        confidenceThreshold: Float = 0.50f
    ): ClassificationResult {
        if (logitsOrProbs.isEmpty()) {
            return ClassificationResult(0, "safe", 0f, FloatArray(0), flagged = false)
        }
        val needsSoftmax = logitsOrProbs.any { it < 0f || it > 1f } || logitsOrProbs.sum() > 1.05f
        val probs = if (needsSoftmax) softmax(logitsOrProbs) else logitsOrProbs.copyOf()

        var bestIdx = 0
        var bestVal = probs[0]
        for (i in 1 until probs.size) {
            if (probs[i] > bestVal) {
                bestVal = probs[i]
                bestIdx = i
            }
        }
        val label = labels.getOrElse(bestIdx) { "class_$bestIdx" }
        val isSafetyRiskLabel = bestIdx != 0 && FLAGGED_CLASS_KEYWORDS.any { label.lowercase().contains(it) } ||
            (probs.size == 2 && bestIdx == 1)
        return ClassificationResult(
            topIndex = bestIdx,
            topLabel = label,
            topConfidence = bestVal.coerceIn(0f, 1f),
            probabilities = probs,
            flagged = isSafetyRiskLabel && bestVal >= confidenceThreshold
        )
    }

    private fun softmax(values: FloatArray): FloatArray {
        val maxVal = values.maxOrNull() ?: 0f
        var sum = 0.0
        val exps = DoubleArray(values.size)
        for (i in values.indices) {
            val e = exp((values[i] - maxVal).toDouble())
            exps[i] = e
            sum += e
        }
        val out = FloatArray(values.size)
        val denom = if (sum > 0.0) sum else 1.0
        for (i in values.indices) {
            out[i] = (exps[i] / denom).toFloat()
        }
        return out
    }

    /**
     * Validates that a file looks like a genuine TensorFlow Lite / LiteRT FlatBuffer (`TFL3` magic)
     * within safe storage bounds, and computes its SHA-256 fingerprint for integrity verification.
     */
    fun validateModelFile(file: File): ModelValidationResult {
        if (!file.exists() || !file.isFile) {
            return ModelValidationResult(valid = false, error = "Model file does not exist.")
        }
        val size = file.length()
        if (size < MIN_MODEL_BYTES) {
            return ModelValidationResult(valid = false, sizeBytes = size, error = "File is too small to be a valid .tflite model.")
        }
        if (size > MAX_MODEL_BYTES) {
            return ModelValidationResult(valid = false, sizeBytes = size, error = "Model exceeds 200 MB safety limit.")
        }
        return try {
            val header = ByteArray(8)
            file.inputStream().use { input ->
                val read = input.read(header)
                if (read < 8) {
                    return ModelValidationResult(valid = false, sizeBytes = size, error = "Truncated model header.")
                }
            }
            val magic = String(header, 4, 4, Charsets.US_ASCII)
            if (magic != TFLITE_MAGIC) {
                return ModelValidationResult(
                    valid = false,
                    sizeBytes = size,
                    error = "Invalid .tflite header (expected TFL3 FlatBuffer magic)."
                )
            }
            val sha = file.inputStream().use { computeSha256Hex(it) }
            ModelValidationResult(valid = true, sha256Hex = sha, sizeBytes = size)
        } catch (e: Exception) {
            ModelValidationResult(valid = false, sizeBytes = size, error = e.localizedMessage ?: "Failed to verify model.")
        }
    }

    fun computeSha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(bytes).joinToString("") { "%02x".format(it) }
    }

    fun computeSha256Hex(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(8192)
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            digest.update(buffer, 0, read)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
