package com.example.reports

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.BatchedNotificationEntity
import com.example.data.local.ExamCountdownEntity
import com.example.data.local.GuardSettingsState
import com.example.data.local.MathPracticeRecordEntity
import com.example.data.local.ProtectionEventEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MilestoneBadge(
    val id: String,
    val title: String,
    val subtitle: String,
    val requiredDays: Int,
    val unlocked: Boolean,
    val progressFraction: Float
)

data class WeeklyInsightSummary(
    val generatedDateLabel: String,
    val cleanStreakDays: Int,
    val focusStreakDays: Int,
    val effectiveStreakDays: Int,
    val totalStudyMinutesThisWeek: Int,
    val totalStudyHoursAllTime: Float,
    val blocksPreventedThisWeek: Int,
    val batchedAlertsHeldThisWeek: Int,
    val mathQuestionsSolvedThisWeek: Int,
    val estimatedHoursReclaimed: Float,
    val upcomingExamTitle: String,
    val upcomingExamDaysLeft: Int?,
    val badges: List<MilestoneBadge>,
    val nextMilestone: MilestoneBadge?
)

object MilestoneEngine {

    private data class BadgeSpec(
        val id: String,
        val title: String,
        val subtitle: String,
        val days: Int
    )

    private val badgeSpecs = listOf(
        BadgeSpec("iron_will", "Iron Will", "7 consecutive days clean & disciplined", 7),
        BadgeSpec("emerald_guardian", "Emerald Guardian", "30 days of steadfast focus", 30),
        BadgeSpec("golden_discipline", "Golden Discipline", "90 days free from distraction", 90),
        BadgeSpec("steadfast_master", "Steadfast Master", "365 days of Attar Prohori mastery", 365)
    )

    fun computeMilestones(effectiveStreakDays: Int): List<MilestoneBadge> {
        val days = effectiveStreakDays.coerceAtLeast(0)
        return badgeSpecs.map { spec ->
            MilestoneBadge(
                id = spec.id,
                title = spec.title,
                subtitle = spec.subtitle,
                requiredDays = spec.days,
                unlocked = days >= spec.days,
                progressFraction = (days.toFloat() / spec.days.toFloat()).coerceIn(0f, 1f)
            )
        }
    }

    fun buildWeeklySummary(
        settings: GuardSettingsState,
        events: List<ProtectionEventEntity>,
        mathRecords: List<MathPracticeRecordEntity>,
        batchedNotifications: List<BatchedNotificationEntity>,
        exams: List<ExamCountdownEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): WeeklyInsightSummary {
        val sevenDaysAgo = nowMillis - 7L * 24L * 60L * 60L * 1000L
        val blocksWeek = events.count { it.timestampMillis >= sevenDaysAgo }
        val batchedWeek = batchedNotifications.count { it.receivedAtMillis >= sevenDaysAgo }
        val mathSolvedWeek = mathRecords
            .filter { it.timestampMillis >= sevenDaysAgo }
            .sumOf { it.correctCount.coerceAtLeast(0) }

        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val validDateKeys = HashSet<String>(7)
        for (i in 0..6) {
            validDateKeys.add(dateFormat.format(Date(nowMillis - i * 24L * 60L * 60L * 1000L)))
        }
        val studySecFromLogs = settings.studyLogs
            .filter { it.dateKey in validDateKeys }
            .sumOf { it.durationSeconds.coerceAtLeast(0) }
        val studySec = maxOf(studySecFromLogs, settings.todayStudySeconds)
        val studyMinWeek = studySec / 60

        // Reclaimed time heuristic: 12 min saved per adult/distraction block + 2 min per batched alert + study time
        val savedMinutes = blocksWeek * 12 + batchedWeek * 2 + studyMinWeek
        val reclaimedHours = (savedMinutes / 60f)

        val effectiveStreak = maxOf(settings.cleanStreakDays, settings.dailyChallengeStreak)
        val badges = computeMilestones(effectiveStreak)
        val nextBadge = badges.firstOrNull { !it.unlocked }

        val nearestExam = exams.filter { it.examDateMillis >= nowMillis - 86_400_000L }
            .minByOrNull { it.examDateMillis }
        val examDaysLeft = nearestExam?.let {
            ((it.examDateMillis - nowMillis) / (24L * 60L * 60L * 1000L)).toInt().coerceAtLeast(0)
        }

        val generatedStr = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date(nowMillis))
        return WeeklyInsightSummary(
            generatedDateLabel = generatedStr,
            cleanStreakDays = settings.cleanStreakDays,
            focusStreakDays = settings.dailyChallengeStreak,
            effectiveStreakDays = effectiveStreak,
            totalStudyMinutesThisWeek = studyMinWeek,
            totalStudyHoursAllTime = settings.totalStudySecondsAllTime / 3600f,
            blocksPreventedThisWeek = blocksWeek,
            batchedAlertsHeldThisWeek = batchedWeek,
            mathQuestionsSolvedThisWeek = mathSolvedWeek,
            estimatedHoursReclaimed = reclaimedHours,
            upcomingExamTitle = nearestExam?.title.orEmpty(),
            upcomingExamDaysLeft = examDaysLeft,
            badges = badges,
            nextMilestone = nextBadge
        )
    }
}

object WeeklyReportManager {

    private fun reportsDir(context: Context): File {
        val dir = File(context.cacheDir, "reports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun exportReportPdf(context: Context, summary: WeeklyInsightSummary): File {
        val file = File(reportsDir(context), "attar_prohori_weekly_report.pdf")
        val nativeWorked = runCatching {
            val doc = PdfDocument()
            try {
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = doc.startPage(pageInfo)
                drawReportCanvas(page.canvas, 595f, 842f, summary)
                doc.finishPage(page)
                FileOutputStream(file).use { out -> doc.writeTo(out) }
            } finally {
                runCatching { doc.close() }
            }
            file.exists() && file.length() > 100L
        }.getOrDefault(false)

        if (!nativeWorked) {
            writeFallbackPdfFromBitmap(file, summary)
        }
        return file
    }

    private fun writeFallbackPdfFromBitmap(file: File, summary: WeeklyInsightSummary) {
        val w = 595
        val h = 842
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawReportCanvas(canvas, w.toFloat(), h.toFloat(), summary)
        val jpegBytes = java.io.ByteArrayOutputStream().use { baos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, baos)
            baos.toByteArray()
        }
        bitmap.recycle()

        val offsets = mutableListOf<Int>()
        val baos = java.io.ByteArrayOutputStream()
        fun writeAscii(s: String) = baos.write(s.toByteArray(Charsets.US_ASCII))

        writeAscii("%PDF-1.4\n")
        offsets.add(baos.size())
        writeAscii("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
        offsets.add(baos.size())
        writeAscii("2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n")
        offsets.add(baos.size())
        writeAscii("3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $w $h] /Resources << /XObject << /Im0 4 0 R >> >> /Contents 5 0 R >>\nendobj\n")
        offsets.add(baos.size())
        writeAscii("4 0 obj\n<< /Type /XObject /Subtype /Image /Width $w /Height $h /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpegBytes.size} >>\nstream\n")
        baos.write(jpegBytes)
        writeAscii("\nendstream\nendobj\n")
        val contentStream = "q\n$w 0 0 $h 0 0 cm\n/Im0 Do\nQ\n"
        offsets.add(baos.size())
        writeAscii("5 0 obj\n<< /Length ${contentStream.length} >>\nstream\n$contentStream\nendstream\nendobj\n")

        val xrefStart = baos.size()
        writeAscii("xref\n0 ${offsets.size + 1}\n0000000000 65535 f \n")
        offsets.forEach { off ->
            writeAscii(String.format(Locale.US, "%010d 00000 n \n", off))
        }
        writeAscii("trailer\n<< /Size ${offsets.size + 1} /Root 1 0 R >>\nstartxref\n$xrefStart\n%%EOF\n")
        FileOutputStream(file).use { out -> out.write(baos.toByteArray()) }
    }

    fun exportReportPng(context: Context, summary: WeeklyInsightSummary): File {
        val file = File(reportsDir(context), "attar_prohori_progress_card.png")
        val bitmap = Bitmap.createBitmap(1080, 1520, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.save()
        canvas.scale(1080f / 595f, 1520f / 842f)
        drawReportCanvas(canvas, 595f, 842f, summary)
        canvas.restore()
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 95, out) }
        bitmap.recycle()
        return file
    }

    fun shareReportFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Attar Prohori — Weekly Focus & Protection Report")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun drawReportCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        summary: WeeklyInsightSummary
    ) {
        val bgPaint = Paint().apply { color = Color.parseColor("#F8FAFC") }
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        // Deep Emerald Header Banner
        val headerPaint = Paint().apply { color = Color.parseColor("#04523A") }
        canvas.drawRoundRect(RectF(28f, 28f, width - 28f, 168f), 20f, 20f, headerPaint)

        val goldAccentPaint = Paint().apply { color = Color.parseColor("#F59E0B") }
        canvas.drawRoundRect(RectF(44f, 48f, 164f, 68f), 10f, 10f, goldAccentPaint)

        val badgeLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#04523A")
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("ATTAR PROHORI v3.0", 54f, 62f, badgeLabelPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("Weekly Progress & Shield Report", 44f, 106f, titlePaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D1FAE5")
            textSize = 12f
        }
        canvas.drawText("Generated ${summary.generatedDateLabel}  •  100% On-Device Privacy", 44f, 134f, subtitlePaint)

        // 4 Metric Cards (2x2 grid)
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        val metricValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#04523A")
            textSize = 28f
            typeface = Typeface.DEFAULT_BOLD
        }
        val metricLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 12f
        }

        val metrics = listOf(
            "${summary.effectiveStreakDays} Days" to "Clean & Focus Streak",
            String.format(Locale.US, "%.1f hrs", summary.estimatedHoursReclaimed) to "Hours Reclaimed This Week",
            "${summary.blocksPreventedThisWeek}" to "Distractions & Sites Blocked",
            "${summary.totalStudyMinutesThisWeek} min" to "Focused Study Logged"
        )

        val cardW = (width - 72f) / 2f
        val cardH = 98f
        metrics.forEachIndexed { idx, (value, label) ->
            val col = idx % 2
            val row = idx / 2
            val left = 28f + col * (cardW + 16f)
            val top = 192f + row * (cardH + 14f)
            val rect = RectF(left, top, left + cardW, top + cardH)
            canvas.drawRoundRect(rect, 14f, 14f, cardBgPaint)
            canvas.drawRoundRect(rect, 14f, 14f, borderPaint)
            canvas.drawText(value, left + 18f, top + 48f, metricValuePaint)
            canvas.drawText(label, left + 18f, top + 74f, metricLabelPaint)
        }

        // Extra Discipline Metrics Section
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("Discipline Highlights", 28f, 434f, sectionTitlePaint)

        val infoRect = RectF(28f, 448f, width - 28f, 558f)
        canvas.drawRoundRect(infoRect, 14f, 14f, cardBgPaint)
        canvas.drawRoundRect(infoRect, 14f, 14f, borderPaint)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 13f
        }
        canvas.drawText("• Batched Distracting Alerts Held Silently: ${summary.batchedAlertsHeldThisWeek}", 48f, 480f, linePaint)
        canvas.drawText("• Math Challenges Solved Correctly: ${summary.mathQuestionsSolvedThisWeek}", 48f, 506f, linePaint)
        val examLine = if (summary.upcomingExamTitle.isNotBlank() && summary.upcomingExamDaysLeft != null) {
            "• Next Exam Target: ${summary.upcomingExamTitle} (${summary.upcomingExamDaysLeft} days left)"
        } else {
            "• All-Time Verified Study Hours: ${String.format(Locale.US, "%.1f hrs", summary.totalStudyHoursAllTime)}"
        }
        canvas.drawText(examLine, 48f, 532f, linePaint)

        // Milestones Showcase
        canvas.drawText("Steadfast Milestones", 28f, 594f, sectionTitlePaint)
        summary.badges.forEachIndexed { i, badge ->
            val top = 608f + i * 50f
            val rowRect = RectF(28f, top, width - 28f, top + 42f)
            val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (badge.unlocked) Color.parseColor("#ECFDF5") else Color.WHITE
            }
            canvas.drawRoundRect(rowRect, 12f, 12f, rowPaint)
            canvas.drawRoundRect(rowRect, 12f, 12f, borderPaint)
            val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (badge.unlocked) Color.parseColor("#04523A") else Color.parseColor("#94A3B8")
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
            }
            val tag = if (badge.unlocked) "UNLOCKED" else "${badge.requiredDays} DAYS"
            canvas.drawText("${badge.title} — ${badge.subtitle}", 44f, top + 25f, linePaint)
            canvas.drawText(tag, width - 118f, top + 25f, statusPaint)
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 10f
        }
        canvas.drawText("Attar Prohori • Focus, Discipline & Digital Well-being", 28f, height - 24f, footerPaint)
    }
}
