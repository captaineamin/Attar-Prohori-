package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.local.GuardPreferences
import com.example.engine.LiteRtModelProfile
import com.example.engine.VisionEngineMode
import com.example.engine.VisionModelDecoders
import com.example.engine.VisualShieldConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class VisionModelDecodersTest {

    @Test
    fun `yolo v8 channel-major decoder parses boxes and applies NMS`() {
        val numClasses = 2 // labels: ["person", "violence"]
        val numChannels = 4 + numClasses
        val numAnchors = 3
        val output = FloatArray(numChannels * numAnchors)

        // Anchor 0: high-confidence violence box (cx=320, cy=320, w=200, h=200)
        output[0 * numAnchors + 0] = 320f
        output[1 * numAnchors + 0] = 320f
        output[2 * numAnchors + 0] = 200f
        output[3 * numAnchors + 0] = 200f
        output[4 * numAnchors + 0] = 0.1f
        output[5 * numAnchors + 0] = 0.88f

        // Anchor 1: overlapping duplicate violence box with lower confidence -> should be suppressed by NMS
        output[0 * numAnchors + 1] = 325f
        output[1 * numAnchors + 1] = 318f
        output[2 * numAnchors + 1] = 198f
        output[3 * numAnchors + 1] = 202f
        output[4 * numAnchors + 1] = 0.1f
        output[5 * numAnchors + 1] = 0.61f

        // Anchor 2: low confidence noise -> filtered out
        output[0 * numAnchors + 2] = 100f
        output[1 * numAnchors + 2] = 100f
        output[2 * numAnchors + 2] = 50f
        output[3 * numAnchors + 2] = 50f
        output[4 * numAnchors + 2] = 0.05f
        output[5 * numAnchors + 2] = 0.20f

        val boxes = VisionModelDecoders.decodeYoloV8Output(
            output = output,
            numChannels = numChannels,
            numAnchors = numAnchors,
            channelMajor = true,
            inputScale = 640f,
            confidenceThreshold = 0.45f,
            iouThreshold = 0.45f,
            labels = listOf("person", "violence")
        )

        assertEquals(1, boxes.size)
        val b = boxes.first()
        assertEquals("violence", b.label)
        assertTrue(b.isSafetyFlag)
        assertEquals(0.88f, b.confidence, 0.001f)
        assertTrue(b.left in 0.30f..0.38f && b.right in 0.62f..0.70f)
    }

    @Test
    fun `yolo v8 anchor-major decoder handles normalized coordinates`() {
        val numChannels = 6
        val numAnchors = 1
        val output = floatArrayOf(
            // [cx, cy, w, h, safe, explicit]
            0.5f, 0.5f, 0.4f, 0.4f, 0.05f, 0.91f
        )
        val boxes = VisionModelDecoders.decodeYoloV8Output(
            output = output,
            numChannels = numChannels,
            numAnchors = numAnchors,
            channelMajor = false,
            inputScale = 640f,
            confidenceThreshold = 0.50f,
            labels = listOf("safe", "explicit")
        )
        assertEquals(1, boxes.size)
        assertEquals(0.3f, boxes[0].left, 0.001f)
        assertEquals(0.7f, boxes[0].right, 0.001f)
        assertTrue(boxes[0].isSafetyFlag)
    }

    @Test
    fun `classifier decoder applies softmax to logits and flags risky labels`() {
        val result = VisionModelDecoders.decodeClassifierOutput(
            logitsOrProbs = floatArrayOf(0.2f, 0.5f, 4.2f, 0.1f, -0.5f),
            confidenceThreshold = 0.50f
        )
        assertEquals("explicit", result.topLabel)
        assertTrue(result.flagged)
        assertTrue(result.topConfidence > 0.90f)

        val safeResult = VisionModelDecoders.decodeClassifierOutput(
            logitsOrProbs = floatArrayOf(0.92f, 0.04f, 0.02f, 0.01f, 0.01f),
            confidenceThreshold = 0.50f
        )
        assertEquals("safe", safeResult.topLabel)
        assertFalse(safeResult.flagged)
    }

    @Test
    fun `rgb float preprocessor resizes and normalizes channels`() {
        val red = (0xFF shl 24) or (0xFF shl 16)
        val blue = (0xFF shl 24) or 0xFF
        val pixels = intArrayOf(red, blue, red, blue)
        val out = VisionModelDecoders.preprocessArgbToRgbFloat(
            argbPixels = pixels,
            srcWidth = 2,
            srcHeight = 2,
            dstWidth = 2,
            dstHeight = 2
        )
        assertEquals(12, out.size)
        assertEquals(1f, out[0], 0.001f)
        assertEquals(0f, out[1], 0.001f)
        assertEquals(0f, out[2], 0.001f)
        assertEquals(0f, out[3], 0.001f)
        assertEquals(0f, out[4], 0.001f)
        assertEquals(1f, out[5], 0.001f)
    }

    @Test
    fun `validateModelFile enforces TFL3 magic header and computes SHA-256`() {
        val good = File.createTempFile("valid_model", ".tflite")
        val bad = File.createTempFile("bad_model", ".tflite")
        try {
            val goodBytes = ByteArray(2048)
            goodBytes[4] = 'T'.code.toByte()
            goodBytes[5] = 'F'.code.toByte()
            goodBytes[6] = 'L'.code.toByte()
            goodBytes[7] = '3'.code.toByte()
            good.writeBytes(goodBytes)

            val badBytes = ByteArray(2048)
            badBytes[4] = 'N'.code.toByte()
            bad.writeBytes(badBytes)

            val goodRes = VisionModelDecoders.validateModelFile(good)
            assertTrue(goodRes.valid)
            assertEquals(64, goodRes.sha256Hex.length)

            val badRes = VisionModelDecoders.validateModelFile(bad)
            assertFalse(badRes.valid)
        } finally {
            good.delete()
            bad.delete()
        }
    }

    @Test
    fun `guard preferences persists offline online hybrid vision config`() = runBlocking {
        val prefs = GuardPreferences(ApplicationProvider.getApplicationContext())
        val cfg = VisualShieldConfig(
            enabled = true,
            visionEngineMode = VisionEngineMode.OFFLINE_ONLY,
            modelProfile = LiteRtModelProfile.CLASSIFIER_NSFW,
            importedModelPath = "/data/user/0/test/active_nsfw.tflite",
            importedModelName = "nsfw_mobilenet_v2.tflite",
            importedModelSha256 = "abcdef0123456789",
            modelConfidenceThreshold = 0.65f,
            onlineCloudConsentGranted = true
        )
        prefs.saveVisualShieldConfig(cfg)
        val loaded = prefs.settingsFlow.first().visualShieldConfig
        assertEquals(VisionEngineMode.OFFLINE_ONLY, loaded.visionEngineMode)
        assertEquals(LiteRtModelProfile.CLASSIFIER_NSFW, loaded.modelProfile)
        assertEquals("nsfw_mobilenet_v2.tflite", loaded.importedModelName)
        assertEquals("abcdef0123456789", loaded.importedModelSha256)
        assertEquals(0.65f, loaded.modelConfidenceThreshold, 0.001f)
        assertTrue(loaded.onlineCloudConsentGranted)
    }

    @Test
    fun `open nsfw bgr preprocessing subtracts caffe means in bgr channel order`() {
        // Pure pixel: R=200, G=150, B=120
        val argb = (0xFF shl 24) or (200 shl 16) or (150 shl 8) or 120
        val pixels = IntArray(4) { argb }
        val tensor = VisionModelDecoders.preprocessArgbToOpenNsfwBgrFloat(
            argbPixels = pixels,
            srcWidth = 2,
            srcHeight = 2,
            dstSize = 2
        )
        assertEquals(2 * 2 * 3, tensor.size)
        assertEquals(120f - 104f, tensor[0], 0.001f) // B - 104
        assertEquals(150f - 117f, tensor[1], 0.001f) // G - 117
        assertEquals(200f - 123f, tensor[2], 0.001f) // R - 123
    }

    @Test
    fun `open nsfw decoder flags explicit frames accurately at threshold`() {
        val explicit = VisionModelDecoders.decodeOpenNsfwOutput(floatArrayOf(0.12f, 0.88f), confidenceThreshold = 0.55f)
        assertTrue(explicit.flagged)
        assertEquals("explicit_nsfw", explicit.topLabel)
        assertEquals(0.88f, explicit.topConfidence, 0.001f)

        val safe = VisionModelDecoders.decodeOpenNsfwOutput(floatArrayOf(0.82f, 0.18f), confidenceThreshold = 0.55f)
        assertFalse(safe.flagged)
        assertEquals("safe", safe.topLabel)
    }
}
