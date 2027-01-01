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
import java.io.File
import java.util.concurrent.Executors

/**
 * Production Android LiteRT 2.3.0 (TFLite / YOLOv8) 100% free, open-source on-device vision runtime.
 *
 * - Automatically bundles & loads `assets/nsfw.tflite` (Apache 2.0 Open NSFW MobileNet model,
 *   5.7 MB, `[1, 224, 224, 3]` BGR Caffe-mean, `[SFW, NSFW]`) with zero internet or API cost.
 * - Also supports zero-permission SAF import of custom YOLOv8 / classifier `.tflite` models.
 * - All `CompiledModel` creation, warm-up, inference, and close run on one dedicated thread.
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
    private var activeIsBuiltinOpenNsfw: Boolean = false

    private val _state = MutableStateFlow<RuntimeState>(RuntimeState.HeuristicFallback)
    val state: StateFlow<RuntimeState> = _state.asStateFlow()

    private fun modelsDir(): File = File(context.noBackupFilesDir, "vision_models").apply { mkdirs() }

    /**
     * Stages the bundled Apache-2.0 open-source `assets/nsfw.tflite` model into private storage
     * (once) and loads it so real on-device AI blur works out of the box at zero cost.
     */
    suspend fun ensureBuiltinModelLoaded(): Result<RuntimeState.Ready> = withContext(dispatcher) {
        val current = _state.value
        if (activeModel != null && activeIsBuiltinOpenNsfw && current is RuntimeState.Ready) {
            return@withContext Result.success(current)
        }
        val builtinFile = File(modelsDir(), BUILTIN_MODEL_FILENAME)
        if (!builtinFile.exists() || builtinFile.length() < VisionModelDecoders.MIN_MODEL_BYTES) {
            val tmpFile = File(modelsDir(), "$BUILTIN_MODEL_FILENAME.tmp")
            val copied = runCatching {
                context.assets.open(BUILTIN_ASSET_NAME).use { input ->
                    tmpFile.outputStream().use { output -> input.copyTo(output) }
                }
                if (!tmpFile.renameTo(builtinFile)) {
                    tmpFile.copyTo(builtinFile, overwrite = true)
                    tmpFile.delete()
                }
            }
            if (copied.isFailure) {
                tmpFile.delete()
                val err = copied.exceptionOrNull() ?: IllegalStateException("Bundled nsfw.tflite missing.")
                _state.value = RuntimeState.Error(err.localizedMessage ?: "Failed to unpack bundled model.")
                return@withContext Result.failure(err)
            }
        }
        loadModelInternal(
            filePath = builtinFile.absolutePath,
            modelName = BUILTIN_DISPLAY_NAME,
            profile = LiteRtModelProfile.CLASSIFIER_NSFW,
            isBuiltinOpenNsfw = true
        )
    }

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
        loadModelInternal(filePath, modelName, profile, isBuiltinOpenNsfw = false)
    }

    private suspend fun loadModelInternal(
        filePath: String,
        modelName: String,
        profile: LiteRtModelProfile,
        isBuiltinOpenNsfw: Boolean
    ): Result<RuntimeState.Ready> {
        if (filePath.isBlank()) {
            releaseModelLocked()
            _state.value = RuntimeState.HeuristicFallback
            return Result.failure(IllegalArgumentException("No model file path provided."))
        }
        if (activeModel != null && activePath == filePath && activeProfile == profile && activeIsBuiltinOpenNsfw == isBuiltinOpenNsfw) {
            val current = _state.value
            if (current is RuntimeState.Ready) {
                return Result.success(current)
            }
        }

        _state.value = RuntimeState.Loading(modelName)
        releaseModelLocked()

        val file = File(filePath)
        val validation = VisionModelDecoders.validateModelFile(file)
        if (!validation.valid) {
            _state.value = RuntimeState.Error(validation.error)
            return Result.failure(IllegalArgumentException(validation.error))
        }

        val inputDim = profile.inputSize
        val expectedInputFloats = inputDim * inputDim * 3

        val environment = try {
            getEnvironment()
        } catch (e: Throwable) {
            val msg = e.localizedMessage ?: "Google Play services LiteRT runtime unavailable."
            _state.value = RuntimeState.Error(msg)
            return Result.failure(e)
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
                activeIsBuiltinOpenNsfw = isBuiltinOpenNsfw

                val ready = RuntimeState.Ready(
                    modelName = modelName,
                    modelPath = file.absolutePath,
                    sha256Hex = validation.sha256Hex,
                    profile = profile,
                    accelerator = accel.name,
                    inputSize = inputDim
                )
                _state.value = ready
                Log.i(TAG, "Loaded LiteRT model '$modelName' (${profile.code}) on ${accel.name} builtin=$isBuiltinOpenNsfw")
                return Result.success(ready)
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
        return Result.failure(lastError ?: IllegalStateException(errMsg))
    }

    suspend fun removeActiveModel() = withContext(dispatcher) {
        releaseModelLocked()
        runCatching {
            modelsDir().listFiles()?.forEach { it.delete() }
        }
        _state.value = RuntimeState.HeuristicFallback
    }

    /**
     * Evaluates a bitmap 100% locally and free on-device:
     * 1. Runs custom imported `.tflite` if configured.
     * 2. Otherwise auto-loads and runs the bundled open-source Apache-2.0 `nsfw.tflite`.
     * 3. Falls back cleanly to YCbCr skin-cluster + crimson violence heuristics if LiteRT Play Services is unavailable.
     */
    suspend fun analyzeBitmap(
        sourceBitmap: Bitmap,
        config: VisualShieldConfig
    ): VisionModelDecoders.VisionScanResult {
        return runOffline(sourceBitmap, config)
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
        } else if (config.importedModelPath.isBlank() && (activeModel == null || !activeIsBuiltinOpenNsfw)) {
            ensureBuiltinModelLoaded()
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
                val tensor = if (activeIsBuiltinOpenNsfw) {
                    VisionModelDecoders.preprocessArgbToOpenNsfwBgrFloat(
                        argbPixels = pixels,
                        srcWidth = inputDim,
                        srcHeight = inputDim,
                        dstSize = inputDim
                    )
                } else {
                    VisionModelDecoders.preprocessArgbToRgbFloat(
                        argbPixels = pixels,
                        srcWidth = inputDim,
                        srcHeight = inputDim,
                        dstWidth = inputDim,
                        dstHeight = inputDim
                    )
                }

                inputBuf.writeFloat(tensor)
                model.run(activeInputs, activeOutputs)
                val output = outputBuf.readFloat()
                val elapsed = SystemClock.elapsedRealtime() - started
                val threshold = config.modelConfidenceThreshold.coerceIn(0.20f, 0.95f)

                if (activeIsBuiltinOpenNsfw) {
                    val cls = VisionModelDecoders.decodeOpenNsfwOutput(
                        output = output,
                        confidenceThreshold = threshold
                    )
                    val ext = VisualContentDetector.analyzeExtendedPixelsFromBitmap(sourceBitmap)
                    val violenceHit = config.effectiveViolenceGuard && ext.isViolenceGoreFlagged
                    val explicitHit = config.effectiveExplicitBlur && cls.flagged
                    val flagged = explicitHit || violenceHit
                    val high = (explicitHit && cls.topConfidence >= 0.78f) ||
                        (violenceHit && ext.crimsonViolenceRatio >= 0.36f)
                    VisionModelDecoders.VisionScanResult(
                        source = "Open NSFW .tflite (Free)",
                        flagged = flagged,
                        highConfidence = high,
                        confidence = if (violenceHit && !explicitHit) ext.crimsonViolenceRatio else cls.topConfidence,
                        summary = when {
                            explicitHit -> "Explicit risk ${(cls.topConfidence * 100).toInt()}% (${elapsed}ms)"
                            violenceHit -> "Violence/gore crimson ${(ext.crimsonViolenceRatio * 100).toInt()}% (${elapsed}ms)"
                            else -> "Safe (${(cls.topConfidence * 100).toInt()}%, ${elapsed}ms)"
                        },
                        latencyMs = elapsed,
                        accelerator = activeAccelerator
                    )
                } else if (activeProfile == LiteRtModelProfile.YOLOV8_DETECTOR) {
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
        activeIsBuiltinOpenNsfw = false
    }

    override fun close() {
        executor.execute {
            releaseModelLocked()
            executor.shutdown()
        }
    }

    companion object {
        private const val TAG = "LiteRtVisionRuntime"
        const val BUILTIN_ASSET_NAME = "nsfw.tflite"
        const val BUILTIN_MODEL_FILENAME = "builtin_open_nsfw.tflite"
        const val BUILTIN_DISPLAY_NAME = "Open NSFW (Apache 2.0)"

        @Volatile
        private var instance: LiteRtVisionRuntime? = null

        fun getInstance(context: Context): LiteRtVisionRuntime {
            return instance ?: synchronized(this) {
                instance ?: LiteRtVisionRuntime(context.applicationContext).also { instance = it }
            }
        }
    }
}
