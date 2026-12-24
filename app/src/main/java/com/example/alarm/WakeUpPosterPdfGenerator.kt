package com.example.alarm

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream

data class PosterExportResult(
    val shareUri: Uri,
    val savedToDownloads: Boolean,
    val message: String
)

/**
 * Generates an English-only, print-ready A4 PDF (595 x 842 pt) Wake-Up Verification poster
 * 100% offline with crisp vector QR modules and universal geometric styling.
 */
object WakeUpPosterPdfGenerator {

    const val POSTER_FILE_NAME = "Attar_Prohori_WakeUp_QR_Poster.pdf"
    private const val A4_WIDTH_PT = 595
    private const val A4_HEIGHT_PT = 842

    suspend fun exportPosterToDownloads(context: Context): PosterExportResult =
        withContext(Dispatchers.IO) {
            val pdfBytes = renderA4PosterPdfBytes()
            val cacheFile = writePosterCacheFile(context, pdfBytes)
            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cacheFile
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, POSTER_FILE_NAME)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (itemUri != null) {
                    try {
                        resolver.openOutputStream(itemUri)?.use { out ->
                            out.write(pdfBytes)
                            out.flush()
                        }
                        values.clear()
                        values.put(MediaStore.Downloads.IS_PENDING, 0)
                        resolver.update(itemUri, values, null, null)
                        return@withContext PosterExportResult(
                            shareUri = shareUri,
                            savedToDownloads = true,
                            message = "Saved to Downloads/$POSTER_FILE_NAME"
                        )
                    } catch (_: Exception) {
                        runCatching { resolver.delete(itemUri, null, null) }
                    }
                }
            }

            PosterExportResult(
                shareUri = shareUri,
                savedToDownloads = false,
                message = "Poster ready! Choose where to save or print."
            )
        }

    suspend fun writePosterToUri(context: Context, destinationUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val bytes = renderA4PosterPdfBytes()
                context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                    true
                } ?: false
            } catch (_: Exception) {
                false
            }
        }

    suspend fun createSharePosterUri(context: Context): Uri = withContext(Dispatchers.IO) {
        val pdfBytes = renderA4PosterPdfBytes()
        val cacheFile = writePosterCacheFile(context, pdfBytes)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
    }

    private fun writePosterCacheFile(context: Context, pdfBytes: ByteArray): File {
        val dir = File(context.cacheDir, "posters").apply { mkdirs() }
        val file = File(dir, POSTER_FILE_NAME)
        file.outputStream().use { out ->
            out.write(pdfBytes)
            out.flush()
        }
        return file
    }

    fun renderA4PosterPdfBytes(): ByteArray {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, 1).create()
        val page = document.startPage(pageInfo)
        drawA4PosterCanvas(page.canvas)
        document.finishPage(page)

        val out = ByteArrayOutputStream()
        writeDocument(document, out)
        document.close()
        return out.toByteArray()
    }

    private fun writeDocument(document: PdfDocument, out: OutputStream) {
        out.use { stream ->
            document.writeTo(stream)
            stream.flush()
        }
    }

    private fun drawA4PosterCanvas(canvas: Canvas) {
        val inkPrimary = Color.rgb(15, 23, 42)       // #0F172A
        val inkSecondary = Color.rgb(71, 85, 105)    // #475569
        val slateBorder = Color.rgb(203, 213, 225)   // #CBD5E1
        val softSurface = Color.rgb(248, 250, 252)   // #F8FAFC
        val cobaltBlue = Color.rgb(37, 99, 235)      // #2563EB
        val cobaltSoft = Color.rgb(239, 246, 255)    // #EFF6FF
        val guardGreen = Color.rgb(5, 150, 105)      // #059669
        val greenSoft = Color.rgb(236, 253, 245)     // #ECFDF5

        // Crisp paper background
        canvas.drawColor(Color.WHITE)

        // Outer structural margin frame + crisp inner discipline border
        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = slateBorder
            strokeWidth = 1.2f
        }
        canvas.drawRoundRect(RectF(24f, 24f, 571f, 818f), 16f, 16f, outerPaint)

        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = inkPrimary
            strokeWidth = 2.2f
        }
        canvas.drawRoundRect(RectF(32f, 32f, 563f, 810f), 12f, 12f, innerPaint)

        // Corner accent brackets
        val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = cobaltBlue
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
        }
        val bLen = 22f
        // Top-left
        canvas.drawLine(32f, 54f, 32f, 32f, cornerPaint)
        canvas.drawLine(32f, 32f, 32f + bLen, 32f, cornerPaint)
        // Top-right
        canvas.drawLine(563f - bLen, 32f, 563f, 32f, cornerPaint)
        canvas.drawLine(563f, 32f, 563f, 54f, cornerPaint)
        // Bottom-left
        canvas.drawLine(32f, 810f - bLen, 32f, 810f, cornerPaint)
        canvas.drawLine(32f, 810f, 32f + bLen, 810f, cornerPaint)
        // Bottom-right
        canvas.drawLine(563f - bLen, 810f, 563f, 810f, cornerPaint)
        canvas.drawLine(563f, 810f - bLen, 563f, 810f, cornerPaint)

        // Top Cobalt Banner Pill
        val bannerRect = RectF(56f, 54f, 539f, 92f)
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = cobaltBlue
        }
        canvas.drawRoundRect(bannerRect, 19f, 19f, bannerPaint)

        val bannerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.14f
        }
        canvas.drawText(
            "ATTAR PROHORI  •  WAKE-UP VERIFICATION POSTER",
            A4_WIDTH_PT / 2f,
            77.5f,
            bannerTextPaint
        )

        // Bold Main Title & Instruction Subtitle
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 31f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("SCAN TO DISMISS ALARM", A4_WIDTH_PT / 2f, 144f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Mount this poster away from your bed so you must walk here to stop the alarm.",
            A4_WIDTH_PT / 2f,
            170f,
            subPaint
        )

        // Central QR Container Card
        val cardRect = RectF(92f, 196f, 503f, 588f)
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = softSurface
        }
        canvas.drawRoundRect(cardRect, 20f, 20f, cardFillPaint)

        val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = inkPrimary
            strokeWidth = 2f
        }
        canvas.drawRoundRect(cardRect, 20f, 20f, cardStrokePaint)

        // Emerald checkpoint pill inside QR card
        val badgeRect = RectF(172f, 214f, 423f, 240f)
        val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = greenSoft
        }
        val badgeStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = guardGreen
            strokeWidth = 1.2f
        }
        canvas.drawRoundRect(badgeRect, 13f, 13f, badgeFill)
        canvas.drawRoundRect(badgeRect, 13f, 13f, badgeStroke)

        val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = guardGreen
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText("UNIVERSAL CHECKPOINT QR CODE", A4_WIDTH_PT / 2f, 231f, badgeText)

        // Pure White Quiet-Zone Box for QR Code
        val qrSizePt = 286f
        val qrLeft = (A4_WIDTH_PT - qrSizePt) / 2f
        val qrTop = 256f
        val qrBgRect = RectF(qrLeft - 12f, qrTop - 12f, qrLeft + qrSizePt + 12f, qrTop + qrSizePt + 12f)
        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.WHITE
        }
        canvas.drawRoundRect(qrBgRect, 12f, 12f, whiteFill)

        // Crisp Vector QR Modules directly on PDF Canvas (zero blur at any DPI)
        val matrix = WakeUpQrEngine.generateQrBitMatrix(
            payload = WakeUpQrEngine.UNIVERSAL_QR_PAYLOAD,
            size = 0,
            marginModules = 0
        )
        val cols = matrix.width
        val rows = matrix.height
        val cellW = qrSizePt / cols.toFloat()
        val cellH = qrSizePt / rows.toFloat()
        val modulePaint = Paint().apply {
            style = Paint.Style.FILL
            color = Color.BLACK
            isAntiAlias = false
        }
        for (r in 0 until rows) {
            val top = qrTop + r * cellH
            for (c in 0 until cols) {
                if (matrix.get(c, r)) {
                    val left = qrLeft + c * cellW
                    canvas.drawRect(left, top, left + cellW + 0.05f, top + cellH + 0.05f, modulePaint)
                }
            }
        }

        // Verification Code Caption under QR
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 11.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "CODE ID: ${WakeUpQrEngine.UNIVERSAL_QR_PAYLOAD}",
            A4_WIDTH_PT / 2f,
            572f,
            monoPaint
        )

        // Three-Step Protocol Row
        val stepTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 13.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val stepDescPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        val steps = listOf(
            Triple("1", "Solve Math", "Clear mental math gate"),
            Triple("2", "Walk Here", "Leave bed & reach poster"),
            Triple("3", "Scan QR", "Point camera to silence")
        )
        val stepColors = listOf(cobaltBlue, inkPrimary, guardGreen)
        val cardW = 152f
        val gap = 13.5f
        val startX = (A4_WIDTH_PT - (cardW * 3 + gap * 2)) / 2f
        val stepTop = 612f
        val stepBottom = 708f

        steps.forEachIndexed { idx, (num, heading, desc) ->
            val left = startX + idx * (cardW + gap)
            val right = left + cardW
            val centerX = (left + right) / 2f

            val sRect = RectF(left, stepTop, right, stepBottom)
            val sFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = if (idx == 0) cobaltSoft else if (idx == 2) greenSoft else softSurface
            }
            val sStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = slateBorder
                strokeWidth = 1.2f
            }
            canvas.drawRoundRect(sRect, 12f, 12f, sFill)
            canvas.drawRoundRect(sRect, 12f, 12f, sStroke)

            val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = stepColors[idx]
            }
            canvas.drawCircle(centerX, stepTop + 26f, 13f, circlePaint)

            val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(num, centerX, stepTop + 30.5f, numPaint)
            canvas.drawText(heading, centerX, stepTop + 58f, stepTitlePaint)
            canvas.drawText(desc, centerX, stepTop + 76f, stepDescPaint)
        }

        // Bottom Divider & Recommended Placement Guide
        val dividerPaint = Paint().apply {
            color = slateBorder
            strokeWidth = 1f
        }
        canvas.drawLine(56f, 730f, 539f, 730f, dividerPaint)

        val footerHead = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText("RECOMMENDED PLACEMENT", A4_WIDTH_PT / 2f, 754f, footerHead)

        val footerBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Study Desk  •  Bookshelf  •  Bedroom Door  •  Bathroom Mirror",
            A4_WIDTH_PT / 2f,
            773f,
            footerBody
        )

        val footerSmall = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cobaltBlue
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "100% OFFLINE VERIFICATION  •  NO INTERNET REQUIRED  •  WORKS ON ALL DEVICES",
            A4_WIDTH_PT / 2f,
            794f,
            footerSmall
        )
    }
}
