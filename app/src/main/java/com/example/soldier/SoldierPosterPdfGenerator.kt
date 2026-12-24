package com.example.soldier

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
import com.example.alarm.PosterExportResult
import com.example.alarm.WakeUpQrEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream

/**
 * Generates an English-only, print-ready A4 PDF (595 x 842 pt) SOLDIER Prayer Mat Verification poster
 * 100% offline with crisp vector QR modules, distinct from the bedside Wake-Up Alarm poster.
 */
object SoldierPosterPdfGenerator {

    const val POSTER_FILE_NAME = "Attar_Prohori_Prayer_QR_Poster.pdf"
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
                message = "Prayer Poster ready! Choose where to save or print."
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
        val parchmentBg = Color.rgb(255, 253, 247)      // #FFFDF7
        val parchmentCard = Color.rgb(253, 249, 238)    // #FDF9EE
        val emeraldDeep = Color.rgb(6, 78, 59)          // #064E3B
        val emeraldMid = Color.rgb(5, 150, 105)         // #059669
        val emeraldSoft = Color.rgb(236, 253, 245)      // #ECFDF5
        val antiqueGold = Color.rgb(180, 83, 9)         // #B45309
        val warmGold = Color.rgb(217, 119, 6)           // #D97706
        val goldSoft = Color.rgb(254, 243, 199)         // #FEF3C7
        val inkPrimary = Color.rgb(15, 23, 42)          // #0F172A
        val inkSecondary = Color.rgb(71, 85, 105)       // #475569

        // 1. Warm Ivory Parchment Canvas
        canvas.drawColor(parchmentBg)

        // 2. Triple Ornamental Islamic Border Frame
        val outerEmerald = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = emeraldDeep
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(20f, 20f, 575f, 822f), 14f, 14f, outerEmerald)

        val midGold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = warmGold
            strokeWidth = 1.5f
        }
        canvas.drawRoundRect(RectF(28f, 28f, 567f, 814f), 10f, 10f, midGold)

        val innerEmerald = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = emeraldMid
            strokeWidth = 0.9f
        }
        canvas.drawRoundRect(RectF(34f, 34f, 561f, 808f), 8f, 8f, innerEmerald)

        // 3. Four 8-Pointed Rub el Hizb Corner Rosettes
        drawRubElHizbStar(canvas, 44f, 44f, 14f, emeraldDeep, warmGold)
        drawRubElHizbStar(canvas, 551f, 44f, 14f, emeraldDeep, warmGold)
        drawRubElHizbStar(canvas, 44f, 798f, 14f, emeraldDeep, warmGold)
        drawRubElHizbStar(canvas, 551f, 798f, 14f, emeraldDeep, warmGold)

        // 4. Top Crescent & Star Medallion Crest
        val crestCx = A4_WIDTH_PT / 2f
        val crestCy = 66f
        val crestBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = emeraldDeep
        }
        val crestBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = warmGold
            strokeWidth = 2f
        }
        canvas.drawCircle(crestCx, crestCy, 22f, crestBgPaint)
        canvas.drawCircle(crestCx, crestCy, 22f, crestBorderPaint)

        // Golden Crescent inside medallion
        val goldFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = goldSoft
        }
        canvas.drawCircle(crestCx - 2f, crestCy, 11f, goldFill)
        canvas.drawCircle(crestCx + 3.5f, crestCy - 1.5f, 9.2f, crestBgPaint)
        // Tiny star dot beside crescent
        canvas.drawCircle(crestCx + 8f, crestCy - 3f, 2.2f, goldFill)

        // 5. Bismillah & Sacred Header Typography
        val bismillahPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = antiqueGold
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.16f
        }
        canvas.drawText("BISMILLAHIR RAHMANIR RAHIM", crestCx, 108f, bismillahPaint)

        val brandRibbon = RectF(112f, 118f, 483f, 142f)
        val ribbonFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = emeraldSoft
        }
        val ribbonStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = emeraldMid
            strokeWidth = 1f
        }
        canvas.drawRoundRect(brandRibbon, 12f, 12f, ribbonFill)
        canvas.drawRoundRect(brandRibbon, 12f, 12f, ribbonStroke)

        val ribbonText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = emeraldDeep
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.12f
        }
        canvas.drawText("ATTAR PROHORI  •  SOLDIER SALAH CHECKPOINT", crestCx, 134f, ribbonText)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 31f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("GUARD YOUR SALAH", crestCx, 178f, titlePaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = emeraldDeep
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText("SCAN AT YOUR PRAYER MAT TO UNLOCK", crestCx, 198f, subtitlePaint)

        val ayahPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 10.8f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "\"Indeed, prayer has been decreed upon the believers at specified times.\" — Qur'an 4:103",
            crestCx,
            218f,
            ayahPaint
        )

        // 6. Central Pointed Mihrab Arch QR Sanctuary
        val archLeft = 88f
        val archRight = 507f
        val archTop = 234f
        val archShoulderY = 304f
        val archBottom = 602f

        val mihrabPath = android.graphics.Path().apply {
            moveTo(archLeft, archBottom)
            lineTo(archLeft, archShoulderY)
            quadTo(archLeft, archTop + 26f, crestCx, archTop)
            quadTo(archRight, archTop + 26f, archRight, archShoulderY)
            lineTo(archRight, archBottom)
            close()
        }

        val mihrabFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = parchmentCard
        }
        val mihrabOuterStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = emeraldDeep
            strokeWidth = 2.4f
        }
        canvas.drawPath(mihrabPath, mihrabFill)
        canvas.drawPath(mihrabPath, mihrabOuterStroke)

        val innerMihrabPath = android.graphics.Path().apply {
            val inset = 8f
            moveTo(archLeft + inset, archBottom - inset)
            lineTo(archLeft + inset, archShoulderY + 4f)
            quadTo(archLeft + inset, archTop + 33f, crestCx, archTop + 9f)
            quadTo(archRight - inset, archTop + 33f, archRight - inset, archShoulderY + 4f)
            lineTo(archRight - inset, archBottom - inset)
            close()
        }
        val mihrabGoldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = warmGold
            strokeWidth = 1.2f
        }
        canvas.drawPath(innerMihrabPath, mihrabGoldStroke)

        // Badge inside Mihrab Crown
        val badgeRect = RectF(172f, 266f, 423f, 290f)
        val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = emeraldDeep
        }
        canvas.drawRoundRect(badgeRect, 12f, 12f, badgeFill)

        val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.09f
        }
        canvas.drawText("MUSALLA VERIFICATION QR", crestCx, 281.5f, badgeText)

        // Pure White QR Card inside Mihrab
        val qrSizePt = 258f
        val qrLeft = (A4_WIDTH_PT - qrSizePt) / 2f
        val qrTop = 304f
        val qrFrameRect = RectF(qrLeft - 12f, qrTop - 12f, qrLeft + qrSizePt + 12f, qrTop + qrSizePt + 12f)
        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.WHITE
        }
        val qrBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = emeraldMid
            strokeWidth = 1.4f
        }
        canvas.drawRoundRect(qrFrameRect, 10f, 10f, whiteFill)
        canvas.drawRoundRect(qrFrameRect, 10f, 10f, qrBorder)

        val matrix = WakeUpQrEngine.generateQrBitMatrix(
            payload = WakeUpQrEngine.SOLDIER_PRAYER_QR_PAYLOAD,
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

        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = antiqueGold
            textSize = 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "MUSALLA CODE: ${WakeUpQrEngine.SOLDIER_PRAYER_QR_PAYLOAD}",
            crestCx,
            589f,
            monoPaint
        )

        // 7. Three Clean Guided Steps
        val stepTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val stepDescPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        val steps = listOf(
            Triple("1", "Wudu & Salah", "Offer current prayer"),
            Triple("2", "Scan Musalla", "Verify at prayer mat"),
            Triple("3", "Guarded & Free", "Unlocked until next")
        )
        val stepColors = listOf(emeraldDeep, warmGold, emeraldMid)
        val cardW = 152f
        val gap = 13.5f
        val startX = (A4_WIDTH_PT - (cardW * 3 + gap * 2)) / 2f
        val stepTop = 620f
        val stepBottom = 710f

        steps.forEachIndexed { idx, (num, heading, desc) ->
            val left = startX + idx * (cardW + gap)
            val right = left + cardW
            val centerX = (left + right) / 2f

            val sRect = RectF(left, stepTop, right, stepBottom)
            val sFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = if (idx == 1) goldSoft.let { Color.rgb(255, 250, 235) } else emeraldSoft
            }
            val sStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = if (idx == 1) warmGold else emeraldMid
                strokeWidth = 1.1f
            }
            canvas.drawRoundRect(sRect, 12f, 12f, sFill)
            canvas.drawRoundRect(sRect, 12f, 12f, sStroke)

            val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = stepColors[idx]
            }
            canvas.drawCircle(centerX, stepTop + 24f, 12.5f, circlePaint)

            val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 12.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(num, centerX, stepTop + 28.5f, numPaint)
            canvas.drawText(heading, centerX, stepTop + 55f, stepTitlePaint)
            canvas.drawText(desc, centerX, stepTop + 73f, stepDescPaint)
        }

        // 8. Ornamental Gold Divider + Five Daily Prayers Bar
        val goldLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = warmGold
            strokeWidth = 1.1f
        }
        canvas.drawLine(58f, 732f, crestCx - 14f, 732f, goldLine)
        canvas.drawLine(crestCx + 14f, 732f, 537f, 732f, goldLine)
        drawRubElHizbStar(canvas, crestCx, 732f, 6f, warmGold, emeraldDeep)

        val footerHead = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = emeraldDeep
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.1f
        }
        canvas.drawText("DAILY FIVE PRAYERS ACCOUNTABILITY", crestCx, 756f, footerHead)

        val footerBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText(
            "FAJR   •   DHUHR   •   ASR   •   MAGHRIB   •   ISHA",
            crestCx,
            776f,
            footerBody
        )

        val footerSmall = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = antiqueGold
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "100% OFFLINE PRAYER MAT CHECKPOINT  •  KEEP NEAR YOUR MUSALLA",
            crestCx,
            797f,
            footerSmall
        )
    }

    private fun drawRubElHizbStar(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        strokeColor: Int,
        centerColor: Int
    ) {
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = strokeColor
            strokeWidth = 1.4f
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = centerColor
        }
        val half = radius * 0.72f
        val rect = RectF(cx - half, cy - half, cx + half, cy + half)
        canvas.drawRect(rect, strokePaint)
        canvas.save()
        canvas.rotate(45f, cx, cy)
        canvas.drawRect(rect, strokePaint)
        canvas.restore()
        canvas.drawCircle(cx, cy, radius * 0.24f, fillPaint)
    }
}
