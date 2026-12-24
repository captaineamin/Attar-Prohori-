package com.example.alarm

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.camera.core.ImageProxy
import androidx.core.graphics.createBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * 100% offline QR generator and decoder for Attar Prohori Wake-Up Verification.
 * All users share a single universal checkpoint code so posters work across devices
 * and without internet connectivity.
 */
object WakeUpQrEngine {

    const val UNIVERSAL_QR_PAYLOAD = "ATTAR_PROHORI_WAKEUP_VERIFY_V1"
    const val SOLDIER_PRAYER_QR_PAYLOAD = "ATTAR_PROHORI_SOLDIER_PRAYER_V1"

    private val decodeHints: Map<DecodeHintType, Any> = mapOf(
        DecodeHintType.TRY_HARDER to true,
        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
        DecodeHintType.CHARACTER_SET to "UTF-8"
    )

    fun isValidWakeUpQr(rawPayload: String?): Boolean {
        return rawPayload?.trim() == UNIVERSAL_QR_PAYLOAD
    }

    fun isValidSoldierPrayerQr(rawPayload: String?): Boolean {
        return rawPayload?.trim() == SOLDIER_PRAYER_QR_PAYLOAD
    }

    /**
     * Generates a tight QR BitMatrix (size = 0 lets ZXing pick minimal module dimensions
     * for razor-sharp vector drawing in PDFs, or pass size > 0 for bitmap scaling).
     */
    fun generateQrBitMatrix(
        payload: String = UNIVERSAL_QR_PAYLOAD,
        size: Int = 0,
        marginModules: Int = 1
    ): BitMatrix {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
            EncodeHintType.MARGIN to marginModules,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        return QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, size, size, hints)
    }

    fun generateQrBitmap(
        payload: String = UNIVERSAL_QR_PAYLOAD,
        sizePx: Int = 512,
        darkColor: Int = AndroidColor.rgb(15, 23, 42),
        lightColor: Int = AndroidColor.WHITE
    ): Bitmap {
        val matrix = generateQrBitMatrix(payload = payload, size = sizePx, marginModules = 2)
        val w = matrix.width
        val h = matrix.height
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            val offset = y * w
            for (x in 0 until w) {
                pixels[offset + x] = if (matrix.get(x, y)) darkColor else lightColor
            }
        }
        return createBitmap(w, h).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    fun decodeImageProxy(imageProxy: ImageProxy): String? {
        val yBytes = extractYPlaneBytes(imageProxy) ?: return null
        return decodeYuvFrame(
            yBytes = yBytes,
            width = imageProxy.width,
            height = imageProxy.height,
            rotationDegrees = imageProxy.imageInfo.rotationDegrees
        )
    }

    fun decodeYuvFrame(
        yBytes: ByteArray,
        width: Int,
        height: Int,
        rotationDegrees: Int = 0
    ): String? {
        if (width <= 0 || height <= 0 || yBytes.size < width * height) return null
        val reader = QRCodeReader()
        val normalizedRotation = ((rotationDegrees % 360) + 360) % 360
        val orientationOrder = when (normalizedRotation) {
            90 -> listOf(90, 0, 270, 180)
            180 -> listOf(180, 0, 90, 270)
            270 -> listOf(270, 0, 90, 180)
            else -> listOf(0, 90, 270, 180)
        }

        for (deg in orientationOrder) {
            val (frameBytes, frameW, frameH) = when (deg) {
                90 -> Triple(rotate90Cw(yBytes, width, height), height, width)
                180 -> Triple(rotate180(yBytes, width, height), width, height)
                270 -> Triple(rotate270Cw(yBytes, width, height), height, width)
                else -> Triple(yBytes, width, height)
            }
            val source = PlanarYUVLuminanceSource(
                frameBytes,
                frameW,
                frameH,
                0,
                0,
                frameW,
                frameH,
                false
            )
            // 1. Primary: HybridBinarizer (best for uneven bedroom lighting & shadows)
            tryDecode(reader, BinaryBitmap(HybridBinarizer(source)))?.let { return it }
            // 2. Fallback: GlobalHistogramBinarizer (low contrast / dim lamps)
            tryDecode(reader, BinaryBitmap(GlobalHistogramBinarizer(source)))?.let { return it }
            // 3. Fallback: Inverted luminance (dark-mode phone screen posters)
            tryDecode(reader, BinaryBitmap(HybridBinarizer(source.invert())))?.let { return it }
        }

        return null
    }

    private fun rotate90Cw(src: ByteArray, width: Int, height: Int): ByteArray {
        val out = ByteArray(width * height)
        var idx = 0
        for (x in 0 until width) {
            for (y in height - 1 downTo 0) {
                out[idx++] = src[y * width + x]
            }
        }
        return out
    }

    private fun rotate180(src: ByteArray, width: Int, height: Int): ByteArray {
        val total = width * height
        val out = ByteArray(total)
        for (i in 0 until total) {
            out[i] = src[total - 1 - i]
        }
        return out
    }

    private fun rotate270Cw(src: ByteArray, width: Int, height: Int): ByteArray {
        val out = ByteArray(width * height)
        var idx = 0
        for (x in width - 1 downTo 0) {
            for (y in 0 until height) {
                out[idx++] = src[y * width + x]
            }
        }
        return out
    }

    private fun tryDecode(reader: QRCodeReader, bitmap: BinaryBitmap): String? {
        return try {
            reader.decode(bitmap, decodeHints)?.text
        } catch (_: NotFoundException) {
            null
        } catch (_: Exception) {
            null
        } finally {
            reader.reset()
        }
    }

    private fun extractYPlaneBytes(imageProxy: ImageProxy): ByteArray? {
        val planes = imageProxy.planes
        if (planes.isEmpty()) return null
        val yPlane = planes[0]
        val buffer = yPlane.buffer
        buffer.rewind()

        val width = imageProxy.width
        val height = imageProxy.height
        val rowStride = yPlane.rowStride
        val pixelStride = yPlane.pixelStride
        val output = ByteArray(width * height)

        if (pixelStride == 1 && rowStride == width) {
            val readCount = minOf(output.size, buffer.remaining())
            buffer.get(output, 0, readCount)
            return output
        }

        val rowBuffer = ByteArray(rowStride)
        for (row in 0 until height) {
            val remaining = buffer.remaining()
            if (remaining <= 0) break
            val toRead = minOf(rowStride, remaining)
            buffer.get(rowBuffer, 0, toRead)
            val destOffset = row * width
            if (pixelStride == 1) {
                val copyLen = minOf(width, toRead)
                System.arraycopy(rowBuffer, 0, output, destOffset, copyLen)
            } else {
                for (col in 0 until width) {
                    val srcIdx = col * pixelStride
                    if (srcIdx < toRead) {
                        output[destOffset + col] = rowBuffer[srcIdx]
                    }
                }
            }
        }
        return output
    }
}
