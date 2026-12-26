package com.example.engine

import android.graphics.BitmapFactory
import android.os.SystemClock
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

/**
 * Live cloud AI vision verifier powered by Firebase AI Logic (`Firebase.ai` + App Check).
 *
 * - Primary model: `gemini-4-hydrogen` (`ThinkingLevel.LOW`, 25s timeout)
 * - Automatic failover: `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`, 35s timeout)
 * - Structured JSON output parsed directly via `JSONObject` (zero markdown fence stripping)
 * - Strictly respects user opt-in consent (`onlineCloudConsentGranted`) and never fabricates mock outputs.
 */
object FirebaseAiOnlineVisionProvider : VisionModelDecoders.OnlineVisionProvider {

    private const val TAG = "FirebaseOnlineVision"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L

    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded"
    )

    override val displayName: String = "Firebase AI Logic (Gemini Vision)"

    private val safetySchema = Schema.obj(
        properties = mapOf(
            "flagged" to Schema.boolean(description = "True if the image violates the active safety rules"),
            "highConfidence" to Schema.boolean(description = "True if risk confidence is strong (>= 0.75)"),
            "confidence" to Schema.double(description = "Risk probability between 0.0 and 1.0"),
            "category" to Schema.enumeration(
                values = listOf("safe", "explicit", "violence_gore", "suggestive", "weapon", "disturbing"),
                description = "Primary detected visual safety category"
            ),
            "summary" to Schema.string(description = "Short neutral one-line safety explanation")
        )
    )

    private val systemPrompt = content {
        text(
            "You are a neutral, universal visual content safety classifier. " +
                "Inspect the supplied image objectively for explicit/NSFW imagery, graphic violence/gore, weapons, " +
                "or suggestive attire according to the requested rules. Never use religious terminology. " +
                "Respond strictly according to the JSON schema."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = safetySchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    override fun availability(): VisionModelDecoders.OnlineVisionAvailability {
        return VisionModelDecoders.OnlineVisionAvailability.Available
    }

    override suspend fun analyzeFrame(
        jpegBytes: ByteArray,
        config: VisualShieldConfig
    ): Result<VisionModelDecoders.VisionScanResult> {
        if (jpegBytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("Empty image payload."))
        }
        val bitmap = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
            ?: return Result.failure(IllegalArgumentException("Failed to decode thumbnail bitmap."))

        val started = SystemClock.elapsedRealtime()
        return try {
            val rulesSummary = buildString {
                append("Active policy checks: ")
                append("explicit_blur=").append(config.effectiveExplicitBlur)
                append(", violence_gore=").append(config.effectiveViolenceGuard)
                append(", female_imagery_blur=").append(config.femaleImageryBlurEnabled)
                append(", male_imagery_blur=").append(config.maleImageryBlurEnabled)
                append(", kids_mode=").append(config.mode == VisualShieldMode.KIDS_SAFETY)
                append(", threshold=").append(config.modelConfidenceThreshold)
            }
            val prompt = content {
                image(bitmap)
                text("Classify this frame under the following neutral safety rules. $rulesSummary")
            }

            val (jsonText, usedModel) = runWithFallback { model, modelLabel ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString() to modelLabel
            }

            if (jsonText.isBlank()) {
                return Result.failure(IllegalStateException("Cloud vision model returned an empty response."))
            }

            val elapsed = SystemClock.elapsedRealtime() - started
            val parsed = parseClassificationJson(
                rawJson = jsonText,
                config = config,
                latencyMs = elapsed,
                modelLabel = usedModel
            )
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Cloud vision timed out after primary + fallback attempts", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Cloud vision analysis failed", e)
            Result.failure(e)
        } finally {
            bitmap.recycle()
        }
    }

    /**
     * Parses raw structured JSON emitted by `responseSchema` directly with `JSONObject`.
     */
    fun parseClassificationJson(
        rawJson: String,
        config: VisualShieldConfig,
        latencyMs: Long = 0L,
        modelLabel: String = "gemini-4-hydrogen"
    ): VisionModelDecoders.VisionScanResult {
        val obj = JSONObject(rawJson)
        val rawFlagged = obj.optBoolean("flagged", false)
        val confidence = obj.optDouble("confidence", if (rawFlagged) 0.8 else 0.0)
            .toFloat()
            .coerceIn(0f, 1f)
        val category = obj.optString("category", if (rawFlagged) "disturbing" else "safe")
        val summary = obj.optString("summary", category).ifBlank { category }
        val threshold = config.modelConfidenceThreshold.coerceIn(0.20f, 0.95f)
        val flagged = rawFlagged && confidence >= threshold
        val highConfidence = obj.optBoolean("highConfidence", false) || (flagged && confidence >= 0.75f)
        return VisionModelDecoders.VisionScanResult(
            source = "Cloud AI ($modelLabel)",
            flagged = flagged,
            highConfidence = highConfidence,
            confidence = confidence,
            summary = "$category • $summary (${(confidence * 100).toInt()}%, ${latencyMs}ms)",
            latencyMs = latencyMs,
            accelerator = "Cloud"
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel, "gemini-4-hydrogen") }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary cloud vision model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary cloud vision model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel, "gemini-3.5-flash-lite") }
    }
}
