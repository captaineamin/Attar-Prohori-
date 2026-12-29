package com.example.examos

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Zero-permission media/PDF helper for SOLDIER Exam OS:
 * - Imports gallery images selected via Android Photo Picker (PickVisualMedia)
 * - Imports PDF pages selected via SAF (OpenDocument) using Android PdfRenderer
 * - Renders scannable QR codes offline using bundled zxing-core
 * - Exports Merit List & Result Sheet PDFs via PdfDocument + FileProvider
 */
object ExamPdfHelper {

    fun importImageUri(
        context: Context,
        uri: Uri,
        examId: String,
        pageIndex: Int
    ): Result<ExamPage> = runCatching {
        val dir = File(context.filesDir, "exam_pages/$examId").apply { mkdirs() }
        val target = File(dir, "page_${pageIndex}_${UUID.randomUUID().toString().take(6)}.jpg")
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: error("Unable to read selected image.")

        val maxSide = 1440
        val ratio = minOf(1f, maxSide.toFloat() / maxOf(decoded.width, decoded.height).toFloat())
        val finalBmp = if (ratio < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * ratio).toInt().coerceAtLeast(1),
                (decoded.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            decoded
        }
        FileOutputStream(target).use { out ->
            finalBmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        val w = finalBmp.width
        val h = finalBmp.height
        if (finalBmp !== decoded) finalBmp.recycle()
        decoded.recycle()

        ExamPage(
            id = "${examId}_page_${pageIndex}_${System.currentTimeMillis()}",
            examId = examId,
            pageIndex = pageIndex,
            imagePath = target.absolutePath,
            widthPx = w,
            heightPx = h,
            sourceLabel = "Image Page ${pageIndex + 1}"
        )
    }

    fun importPdfUri(
        context: Context,
        uri: Uri,
        examId: String,
        startPageIndex: Int,
        maxPages: Int = 12
    ): Result<List<ExamPage>> = runCatching {
        val pfd = context.contentResolver.openFileDescriptor(uri, "r")
            ?: error("Unable to open selected PDF.")
        val pages = mutableListOf<ExamPage>()
        val dir = File(context.filesDir, "exam_pages/$examId").apply { mkdirs() }

        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                val count = renderer.pageCount.coerceAtMost(maxPages)
                for (i in 0 until count) {
                    renderer.openPage(i).use { pdfPage ->
                        val scale = minOf(2f, 1280f / maxOf(pdfPage.width, pdfPage.height).coerceAtLeast(1).toFloat())
                        val w = (pdfPage.width * scale).toInt().coerceAtLeast(320)
                        val h = (pdfPage.height * scale).toInt().coerceAtLeast(420)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        pdfPage.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                        val idx = startPageIndex + i
                        val target = File(dir, "pdf_p${idx}_${UUID.randomUUID().toString().take(5)}.jpg")
                        FileOutputStream(target).use { out ->
                            bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
                        }
                        bmp.recycle()
                        pages.add(
                            ExamPage(
                                id = "${examId}_page_${idx}_${System.currentTimeMillis()}",
                                examId = examId,
                                pageIndex = idx,
                                imagePath = target.absolutePath,
                                widthPx = w,
                                heightPx = h,
                                sourceLabel = "PDF Page ${i + 1}"
                            )
                        )
                    }
                }
            }
        }
        pages
    }

    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        return runCatching {
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.RGB_565)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bmp.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }
            bmp
        }.getOrNull()
    }

    fun exportMeritListPdf(
        context: Context,
        exam: ExamDefinition,
        meritList: List<MeritEntry>,
        totalQuestions: Int
    ): Result<File> = runCatching {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safeTitle = exam.title.replace(Regex("[^A-Za-z0-9_-]"), "_").take(28).ifBlank { "exam" }
        val file = File(reportsDir, "soldier_exam_${safeTitle}_${exam.joinCode}.pdf")

        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        var page = pdf.startPage(pageInfo)
        var canvas = page.canvas

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(6, 78, 59)
            textSize = 18f
            isFakeBoldText = true
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(60, 60, 60)
            textSize = 11f
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10.5f
            isFakeBoldText = true
        }
        val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(25, 25, 25)
            textSize = 10f
        }
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(6, 78, 59)
        }
        val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(240, 248, 244)
        }

        val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
        canvas.drawText("SOLDIER Exam OS — Offline Result Sheet", 36f, 48f, titlePaint)
        canvas.drawText("${exam.title}  •  ${exam.subject}  •  Class: ${exam.className.ifBlank { "General" }}", 36f, 70f, subtitlePaint)
        canvas.drawText("Code: ${exam.joinCode}  •  Questions: $totalQuestions  •  Duration: ${exam.durationMinutes} min  •  Neg: -${exam.negativeMarkPerWrong}", 36f, 86f, subtitlePaint)
        canvas.drawText("Generated Offline: $dateStr", 36f, 102f, subtitlePaint)

        fun drawTableHeader(yTop: Float) {
            canvas.drawRect(36f, yTop, pageWidth - 36f, yTop + 22f, barPaint)
            canvas.drawText("Rank", 44f, yTop + 15f, headerPaint)
            canvas.drawText("Student", 90f, yTop + 15f, headerPaint)
            canvas.drawText("Roll", 265f, yTop + 15f, headerPaint)
            canvas.drawText("Score", 335f, yTop + 15f, headerPaint)
            canvas.drawText("C / W", 405f, yTop + 15f, headerPaint)
            canvas.drawText("Time", 460f, yTop + 15f, headerPaint)
            canvas.drawText("Sw.", 518f, yTop + 15f, headerPaint)
        }

        var y = 122f
        drawTableHeader(y)
        y += 22f

        var pageNo = 1
        meritList.forEachIndexed { idx, entry ->
            if (y > pageHeight - 60f) {
                pdf.finishPage(page)
                pageNo++
                val nextInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNo).create()
                page = pdf.startPage(nextInfo)
                canvas = page.canvas
                y = 40f
                drawTableHeader(y)
                y += 22f
            }
            if (idx % 2 == 1) {
                canvas.drawRect(36f, y, pageWidth - 36f, y + 20f, zebraPaint)
            }
            val mm = entry.elapsedSeconds / 60L
            val ss = entry.elapsedSeconds % 60L
            canvas.drawText("#${entry.rank}", 44f, y + 14f, rowPaint)
            canvas.drawText(entry.studentName.take(26), 90f, y + 14f, rowPaint)
            canvas.drawText(entry.rollNumber.ifBlank { "-" }.take(10), 265f, y + 14f, rowPaint)
            canvas.drawText("${entry.score}/${entry.maxAutoMarks}", 335f, y + 14f, rowPaint)
            canvas.drawText("${entry.correctCount}/${entry.wrongCount}", 405f, y + 14f, rowPaint)
            canvas.drawText(String.format(Locale.US, "%02d:%02d", mm, ss), 460f, y + 14f, rowPaint)
            canvas.drawText("${entry.appSwitchCount}", 522f, y + 14f, rowPaint)
            y += 20f
        }

        if (meritList.isEmpty()) {
            canvas.drawText("No student submissions recorded yet.", 44f, y + 24f, rowPaint)
        }

        pdf.finishPage(page)
        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()
        file
    }

    fun sharePdfFile(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Offline Exam Result PDF"))
    }
}
