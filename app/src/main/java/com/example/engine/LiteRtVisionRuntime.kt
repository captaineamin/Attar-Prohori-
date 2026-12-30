package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.SystemClock
import android.provider.OpenableColumns
import android.util.Log
import androidx.core.graphics.scale
import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.CompiledModel
import com.google.ai.edge.litert.Environment
import com.google.ai.edge.litert.LiteRtException
import com.google.ai.edge.litert.TensorBuffer
import com.google.android.gms.litert.LiteRt
import com.google.android.gms.litert.client.LiteRtInitializationOptions
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.Executors

/**
 * Production Android LiteRT 2.3.0 (TFLite / YOLOv8) on-device vision runtime with
 * optional cloud verification hook via [VisionModelDecoders.OnlineVisionProvider].
 *
 * Follows official Google LiteRT 2.3.0 lifecycle rules:
 * - All `CompiledModel` creation, warm-up, inference, and close run on one dedicated thread.
 * - Tries `Accelerator.GPU` first and automatically falls back to `Accelerator.CPU`
 *   with XNNPack weight cache (`xnnPackFlags = 0x23`).
 * - Allocates `TensorBuffer`s once per loaded model, reuses them across frames, and
 *   closes them before `model.close()`.
 * - Atomic `.tmp` -> rename model staging into `noBackupFilesDir/vision_models/`.
 */
class LiteRtVisionRuntime(
    private val context: Context,
    var onlineProvider: VisionModelDecoders.OnlineVisionProvider =
        VisionModelDecoders.UnprovisionedOnlineVisionProvider
) : AutoCloseable {

    sealed interface RuntimeState {
        data object HeuristicFallback : RuntimeState
        data class Loading(val modelName: String) : RuntimeState
        data class Ready(
            val modelName: String,
            val modelPath: String,
            val sha256Hex: String,
            val profile: LiteRtModelProfile,
            val accelerator: String,
            val inputSize: Int
        ) : RuntimeState
        data class Error(val message: String) : RuntimeState
    }

    data class ImportedModelInfo(
        val filePath: String,
        val displayName: String,
        val sha256Hex: String,
        val sizeBytes: Long
    )

    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "LiteRtVisionThread").apply { isDaemon = true }
    }
    private val dispatcher = executor.asCoroutineDispatcher()
    private val envMutex = Mutex()
    private var playServicesEnv: Environment? = null

    private suspend fun getEnvironment(): Environment = envMutex.withLock {
        playServicesEnv ?: LiteRt.initialize(
            context.applicationContext,
            LiteRtInitializationOptions.builder().setEnableGpu(true).build()
        ).await().also { playServicesEnv = it }
    }

    private var activeModel: CompiledModel? = null
    private var activeInputs: MutableList<TensorBuffer> = mutableListOf()
    private var activeOutputs: MutableList<TensorBuffer> = mutableListOf()
    private var activePath: String = ""
    private var activeProfile: LiteRtModelProfile = LiteRtModelProfile.YOLOV8_DETECTOR
    private var activeAccelerator: String = "CPU"
    private var activeSha256: String = ""
    private var activeName: String = ""

    private val _state = MutableStateFlow<RuntimeState>(RuntimeState.HeuristicFallback)
    val state: StateFlow<RuntimeState> = _state.asStateFlow()

    private fun modelsDir(): File = File(context.noBackupFilesDir, "vision_models").apply { mkdirs() }

    /**
     * Copies a user-selected `.tflite` file via zero-permission SAF URI into app-private storage,
     * validates its `TFL3` FlatBuffer header + SHA-256 checksum, and returns metadata.
     */
    suspend fun importModelFromUri(uri: Uri): Result<ImportedModelInfo> = withContext(dispatcher) {
        try {
            val displayName = resolveDisplayName(uri) ?: "custom_model.tflite"
            val sanitizedName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .let { if (it.endsWith(".tflite", ignoreCase = true)) it else "$it.tflite" }
            val dir = modelsDir()
            val targetFile = File(dir, "active_$sanitizedName")
            val tmpFile = File(dir, "active_$sanitizedName.tmp")

            var totalBytes = 0L
            context.contentResolver.openInputStream(uri)?.use { input ->
                tmpFile.outputStream().use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > VisionModelDecoders.MAX_MODEL_BYTES) {
                            throw IllegalArgumentException("Model file exceeds 200 MB limit.")
                        }
                        output.write(buf, 0, read)
                    }
                }
            } ?: return@withContext Result.failure(IllegalStateException("Could not open selected file."))

            val validation = VisionModelDecoders.validateModelFile(tmpFile)
            if (!validation.valid) {
                tmpFile.delete()
                return@withContext Result.failure(IllegalArgumentException(validation.error))
            }

            // Replace previous staged model cleanly
            dir.listFiles()?.forEach { existing ->
                if (existing.name.startsWith("active_") && existing != tmpFile) {
                    existing.delete()
                }
            }
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }

            Result.success(
                ImportedModelInfo(
                    filePath = targetFile.absolutePath,
                    displayName = sanitizedName,
                    sha256Hex = validation.sha256Hex,
                    sizeBytes = validation.sizeBytes
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Model import failed", e)
            Result.failure(e)
        }
    }

    suspend fun loadModel(
        filePath: String,
        modelName: String,
        profile: LiteRtModelProfile
    ): Result<RuntimeState.Ready> = withContext(dispatcher) {
        if (filePath.isBlank()) {
            releaseModelLocked()
            _state.value = RuntimeState.HeuristicFallback
            return@withContext Result.failure(IllegalArgumentException("No model file path provided."))
        }
        if (activeModel != null && activePath == filePath && activeProfile == profile) {
            val current = _state.value
            if (current is RuntimeState.Ready) {
                return@withContext Result.success(current)
            }
        }

        _state.value = RuntimeState.Loading(modelName)
        releaseModelLocked()

        val file = File(filePath)
        val validation = VisionModelDecoders.validateModelFile(file)
        if (!validation.valid) {
            _state.value = RuntimeState.Error(validation.error)
            return@withContext Result.failure(IllegalArgumentException(validation.error))
        }

        val inputDim = profile.inputSize
        val expectedInputFloats = inputDim * inputDim * 3

        val environment = try {
            getEnvironment()
        } catch (e: Throwable) {
            val msg = e.localizedMessage ?: "Google Play services LiteRT runtime unavailable."
            _state.value = RuntimeState.Error(msg)
            return@withContext Result.failure(e)
        }

        // Attempt GPU first, fall back cleanly to XNNPack CPU
        val candidates = listOf(Accelerator.GPU, Accelerator.CPU)
        var lastError: Throwable? = null

        for (accel in candidates) {
            var model: CompiledModel? = null
            val inputs = mutableListOf<TensorBuffer>()
            val outputs = mutableListOf<TensorBuffer>()
            try {
                val options = if (accel == Accelerator.CPU) {
                    CompiledModel.Options(Accelerator.CPU).apply {
                        val cachePrefix = "vs_litert_"
                        val cacheFile = File(context.codeCacheDir, "${cachePrefix}${validation.sha256Hex.take(12)}.xnnpack_cache")
                        context.codeCacheDir.listFiles()?.forEach {
                            if (it.name.startsWith(cachePrefix) && it != cacheFile) it.delete()
                        }
                        cpuOptions = CompiledModel.CpuOptions(
                            numThreads = 4,
                            xnnPackFlags = 0x23,
                            xnnPackWeightCachePath = cacheFile.absolutePath
                        )
                    }
                } else {
                    CompiledModel.Options(Accelerator.GPU)
                }

                model = CompiledModel.create(file.absolutePath, options, environment)
                inputs += model.createInputBuffers()
                outputs += model.createOutputBuffers()
                // Warm-up pass (compiles GPU shaders / primes XNNPack buffers)
                inputs[0].writeFloat(FloatArray(expectedInputFloats))
                model.run(inputs, outputs)
                outputs[0].readFloat()

                activeModel = model
                activeInputs = inputs
                activeOutputs = outputs
                activePath = file.absolutePath
                activeProfile = profile
                activeAccelerator = accel.name
                activeSha256 = validation.sha256Hex
                activeName = modelName

                val ready = RuntimeState.Ready(
                    modelName = modelName,
                    modelPath = file.absolutePath,
                    sha256Hex = validation.sha256Hex,
                    profile = profile,
                    accelerator = accel.name,
                    inputSize = inputDim
                )
                _state.value = ready
                Log.i(TAG, "Loaded LiteRT model '$modelName' (${profile.code}) on ${accel.name}")
                return@withContext Result.success(ready)
            } catch (e: LiteRtException) {
                lastError = e
                Log.w(TAG, "LiteRT ${accel.name} load failed for $modelName; trying fallback", e)
                (inputs + outputs).forEach { runCatching { it.close() } }
                runCatching { model?.close() }
            } catch (e: Throwable) {
                lastError = e
                Log.e(TAG, "Unexpected LiteRT load error on ${accel.name}", e)
                (inputs + outputs).forEach { runCatching { it.close() } }
                runCatching { model?.close() }
                if (accel == Accelerator.CPU) break
            }
        }

        val errMsg = lastError?.localizedMessage ?: "Failed to load LiteRT model."
        _state.value = RuntimeState.Error(errMsg)
        Result.failure(lastError ?: IllegalStateException(errMsg))
    }

    suspend fun removeActiveModel() = withContext(dispatcher) {
        releaseModelLocked()
        runCatching {
            modelsDir().listFiles()?.forEach { it.delete() }
        }
        _state.value = RuntimeState.HeuristicFallback
    }

    /**
     * Evaluates a bitmap according to [VisualShieldConfig.visionEngineMode]:
     * - `OFFLINE_ONLY`: LiteRT (YOLOv8 or Classifier) if loaded, otherwise local chrominance/crimson heuristic.
     * - `ONLINE_ONLY`: Invokes [onlineProvider] only when user granted explicit cloud opt-in AND provider is ready.
     * - `HYBRID`: Instant offline LiteRT/heuristic scan first; escalates to cloud verification only if consented,
     *   available, and offline result is borderline/uncertain.
     */
    suspend fun analyzeBitmap(
        sourceBitmap: Bitmap,
        config: VisualShieldConfig
    ): VisionModelDecoders.VisionScanResult {
        val start = SystemClock.elapsedRealtime()
        val mode = config.visionEngineMode

        if (mode == VisionEngineMode.ONLINE_ONLY) {
            if (!config.onlineCloudConsentGranted ||
                onlineProvider.availability() !is VisionModelDecoders.OnlineVisionAvailability.Available
            ) {
                return VisionModelDecoders.VisionScanResult(
                    source = "Online Unavailable",
                    flagged = false,
                    highConfidence = false,
                    confidence = 0f,
                    summary = onlineBlockedReason(config),
                    latencyMs = SystemClock.elapsedRealtime() - start,
                    accelerator = "Cloud"
                )
            }
            val jpeg = encodeThumbnailJpeg(sourceBitmap)
                ?: return VisionModelDecoders.VisionScanResult(
                    source = "Online Error",
                    flagged = false,
                    highConfidence = false,
                    confidence = 0f,
                    summary = "Failed to encode frame thumbnail for online analysis.",
                    latencyMs = SystemClock.elapsedRealtime() - start,
                    accelerator = "Cloud"
                )
            val result = onlineProvider.analyzeFrame(jpeg, config)
            return result.getOrElse { err ->
                VisionModelDecoders.VisionScanResult(
                    source = "Online Error",
                    flagged = false,
                    highConfidence = false,
                    confidence = 0f,
                    summary = err.localizedMessage ?: "Cloud AI vision request failed.",
                    latencyMs = SystemClock.elapsedRealtime() - start,
                    accelerator = "Cloud"
                )
            }
        }

        val offlineResult = runOffline(sourceBitmap, config)
        if (mode == VisionEngineMode.OFFLINE_ONLY || offlineResult.highConfidence) {
            return offlineResult
        }

        // HYBRID: only escalate when cloud provider is provisioned AND user explicitly opted in
        val onlineAllowed = config.onlineCloudConsentGranted &&
            onlineProvider.availability() is VisionModelDecoders.OnlineVisionAvailability.Available
        if (!onlineAllowed) {
            return offlineResult
        }
        val onlineResult = runOnlineIfPermitted(sourceBitmap, config)
        return onlineResult ?: offlineResult
    }

    private suspend fun runOffline(
        sourceBitmap: Bitmap,
        config: VisualShieldConfig
    ): VisionModelDecoders.VisionScanResult {
        if (config.importedModelPath.isNotBlank() &&
            (activeModel == null || activePath != config.importedModelPath || activeProfile != config.modelProfile)
        ) {
            loadModel(
                filePath = config.importedModelPath,
                modelName = config.importedModelName.ifBlank { "custom.tflite" },
                profile = config.modelProfile
            )
        }

        val liteRtResult = withContext(dispatcher) {
            val model = activeModel ?: return@withContext null
            val inputBuf = activeInputs.firstOrNull() ?: return@withContext null
            val outputBuf = activeOutputs.firstOrNull() ?: return@withContext null
            val started = SystemClock.elapsedRealtime()
            val inputDim = activeProfile.inputSize
            var swSource: Bitmap? = null
            var scaled: Bitmap? = null
            try {
                swSource = if (sourceBitmap.config == Bitmap.Config.ARGB_8888) {
                    sourceBitmap
                } else {
                    sourceBitmap.copy(Bitmap.Config.ARGB_8888, false)
                } ?: return@withContext null
                scaled = if (swSource.width == inputDim && swSource.height == inputDim) {
                    swSource
                } else {
                    swSource.scale(inputDim, inputDim, false)
                }
                val sw = scaled

                val pixels = IntArray(inputDim * inputDim)
                sw.getPixels(pixels, 0, inputDim, 0, 0, inputDim, inputDim)
                val tensor = VisionModelDecoders.preprocessArgbToRgbFloat(
                    argbPixels = pixels,
                    srcWidth = inputDim,
                    srcHeight = inputDim,
                    dstWidth = inputDim,
                    dstHeight = inputDim
                )

                inputBuf.writeFloat(tensor)
                model.run(activeInputs, activeOutputs)
                val output = outputBuf.readFloat()
                val elapsed = SystemClock.elapsedRealtime() - started
                val threshold = config.modelConfidenceThreshold.coerceIn(0.20f, 0.95f)

                if (activeProfile == LiteRtModelProfile.YOLOV8_DETECTOR) {
                    val boxes = VisionModelDecoders.decodeYoloV8Auto(
                        output = output,
                        inputSize = inputDim,
                        confidenceThreshold = threshold
                    )
                    val safetyHits = boxes.filter { it.isSafetyFlag }
                    val topConf = safetyHits.maxOfOrNull { it.confidence } ?: boxes.maxOfOrNull { it.confidence } ?: 0f
                    val flagged = safetyHits.isNotEmpty()
                    VisionModelDecoders.VisionScanResult(
                        source = "LiteRT YOLOv8",
                        flagged = flagged,
                        highConfidence = flagged && topConf >= 0.72f,
                        confidence = topConf,
                        summary = if (flagged) {
                            "${safetyHits.size} flagged box(es) (${safetyHits.first().label} ${(topConf * 100).toInt()}%)"
                        } else {
                            "Clear (${boxes.size} box(es), ${(elapsed)}ms)"
                        },
                        detections = boxes,
                        latencyMs = elapsed,
                        accelerator = activeAccelerator
                    )
                } else {
                    val cls = VisionModelDecoders.decodeClassifierOutput(
                        logitsOrProbs = output,
                        confidenceThreshold = threshold
                    )
                    VisionModelDecoders.VisionScanResult(
                        source = "LiteRT Classifier",
                        flagged = cls.flagged,
                        highConfidence = cls.flagged && cls.topConfidence >= 0.75f,
                        confidence = cls.topConfidence,
                        summary = "${cls.topLabel} (${(cls.topConfidence * 100).toInt()}%, ${elapsed}ms)",
                        latencyMs = elapsed,
                        accelerator = activeAccelerator
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "LiteRT inference failed; falling back to heuristic", e)
                null
            } finally {
                if (scaled != null && scaled !== swSource && scaled !== sourceBitmap) scaled.recycle()
                if (swSource != null && swSource !== sourceBitmap) swSource.recycle()
            }
        }
        if (liteRtResult != null) return liteRtResult

        // Guaranteed zero-server heuristic fallback when no .tflite model is loaded yet
        val hStart = SystemClock.elapsedRealtime()
        val ext = VisualContentDetector.analyzeExtendedPixelsFromBitmap(sourceBitmap)
        val elapsed = SystemClock.elapsedRealtime() - hStart
        val flagged = (config.effectiveExplicitBlur && ext.explicitResult.isSuspicious) ||
            (config.effectiveViolenceGuard && ext.isViolenceGoreFlagged)
        val high = (config.effectiveExplicitBlur && ext.explicitResult.isHighConfidence) ||
            (config.effectiveViolenceGuard && ext.crimsonViolenceRatio >= 0.36f)
        val conf = maxOf(ext.explicitResult.centralSkinRatio, ext.crimsonViolenceRatio)
        val reason = when {
            ext.isViolenceGoreFlagged && config.effectiveViolenceGuard ->
                "Crimson/disturbing region (${(ext.crimsonViolenceRatio * 100).toInt()}%)"
            ext.explicitResult.isSuspicious && config.effectiveExplicitBlur ->
                "Explicit-risk skin cluster (${(ext.explicitResult.centralSkinRatio * 100).toInt()}%)"
            else -> "No risk detected (${elapsed}ms)"
        }
        return VisionModelDecoders.VisionScanResult(
            source = "On-Device Heuristic",
            flagged = flagged,
            highConfidence = high,
            confidence = conf,
            summary = reason,
            latencyMs = elapsed,
            accelerator = "CPU"
        )
    }

    private suspend fun runOnlineIfPermitted(
        sourceBitmap: Bitmap,
        config: VisualShieldConfig
    ): VisionModelDecoders.VisionScanResult? {
        if (!config.onlineCloudConsentGranted) return null
        if (onlineProvider.availability() !is VisionModelDecoders.OnlineVisionAvailability.Available) {
            return null
        }
        val jpeg = encodeThumbnailJpeg(sourceBitmap) ?: return null
        return onlineProvider.analyzeFrame(jpeg, config).getOrNull()
    }

    private fun onlineBlockedReason(config: VisualShieldConfig): String {
        val availability = onlineProvider.availability()
        return when {
            availability is VisionModelDecoders.OnlineVisionAvailability.PendingSetup -> availability.reason
            !config.onlineCloudConsentGranted -> "Enable cloud verification consent to use Online mode."
            else -> "Online AI vision unavailable."
        }
    }

    private fun encodeThumbnailJpeg(bitmap: Bitmap): ByteArray? {
        var swSource: Bitmap? = null
        var scaled: Bitmap? = null
        return try {
            swSource = if (bitmap.config == Bitmap.Config.ARGB_8888) bitmap else bitmap.copy(Bitmap.Config.ARGB_8888, false)
            val sw = swSource ?: return null
            scaled = if (sw.width == 384 && sw.height == 384) sw else sw.scale(384, 384, true)
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 72, baos)
            baos.toByteArray()
        } catch (_: Exception) {
            null
        } finally {
            if (scaled != null && scaled !== swSource && scaled !== bitmap) scaled.recycle()
            if (swSource != null && swSource !== bitmap) swSource.recycle()
        }
    }

    private fun resolveDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    private fun releaseModelLocked() {
        (activeInputs + activeOutputs).forEach { runCatching { it.close() } }
        activeInputs = mutableListOf()
        activeOutputs = mutableListOf()
        runCatching { activeModel?.close() }
        activeModel = null
        activePath = ""
    }

    override fun close() {
        executor.execute {
            releaseModelLocked()
            executor.shutdown()
        }
    }

    companion object {
        private const val TAG = "LiteRtVisionRuntime"

        @Volatile
        private var instance: LiteRtVisionRuntime? = null

        fun getInstance(context: Context): LiteRtVisionRuntime {
            return instance ?: synchronized(this) {
                instance ?: LiteRtVisionRuntime(context.applicationContext).also { instance = it }
            }
        }
    }
}
