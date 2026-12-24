package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AppUsageLogEntity
import com.example.data.local.BatchedNotificationEntity
import com.example.data.local.ExamCountdownEntity
import com.example.data.local.GuardSettingsState
import com.example.data.local.MathPracticeRecordEntity
import com.example.data.local.ProtectionEventEntity
import com.example.reports.MilestoneEngine
import com.example.reports.ProductivityAnalyticsEngine
import com.example.reports.WeeklyReportManager
import com.example.ui.components.ProductivityAnalyticsDashboard
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldLightBg
import com.example.ui.theme.EmeraldRich
import com.example.ui.theme.GoldCream
import com.example.ui.theme.GoldCrest
import com.example.ui.theme.GoldSoftBg
import com.example.ui.theme.GoldWarm
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite
import java.util.Locale

@Composable
fun WeeklyReportScreen(
    settings: GuardSettingsState,
    protectionEvents: List<ProtectionEventEntity>,
    mathRecords: List<MathPracticeRecordEntity>,
    batchedNotifications: List<BatchedNotificationEntity>,
    exams: List<ExamCountdownEntity>,
    onBack: () -> Unit,
    recentUsageLogs: List<AppUsageLogEntity> = emptyList()
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    val summary = remember(settings, protectionEvents, mathRecords, batchedNotifications, exams) {
        MilestoneEngine.buildWeeklySummary(
            settings = settings,
            events = protectionEvents,
            mathRecords = mathRecords,
            batchedNotifications = batchedNotifications,
            exams = exams
        )
    }

    val thirtyDaySummary = remember(
        settings,
        protectionEvents,
        mathRecords,
        batchedNotifications,
        recentUsageLogs
    ) {
        ProductivityAnalyticsEngine.buildThirtyDayDashboard(
            settings = settings,
            events = protectionEvents,
            mathRecords = mathRecords,
            batchedNotifications = batchedNotifications,
            usageLogs = recentUsageLogs
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
    Column(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("weekly_report_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = InkPrimary)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Milestones & Weekly Report",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Generated ${summary.generatedDateLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
        }

        // Streak & Hero Summary Banner
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = DeepEmerald,
            shadowElevation = 3.dp
        ) {
            Column(
                modifier = Modifier.padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(GoldCrest.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = GoldCrest, modifier = Modifier.size(28.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${summary.effectiveStreakDays}-Day Clean & Focus Streak",
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                        val next = summary.nextMilestone
                        Text(
                            text = if (next != null) {
                                "${(next.requiredDays - summary.effectiveStreakDays).coerceAtLeast(0)} days to ${next.title} (${next.requiredDays}d)"
                            } else {
                                "All Steadfast Master milestones unlocked!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = GoldCream
                        )
                    }
                }

                val next = summary.nextMilestone
                if (next != null) {
                    LinearProgressIndicator(
                        progress = { next.progressFraction },
                        color = GoldCrest,
                        trackColor = EmeraldRich,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }

        // 4 Weekly Insight Tiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WeeklyStatTile(
                value = String.format(Locale.US, "%.1f hrs", summary.estimatedHoursReclaimed),
                label = "Time Reclaimed",
                modifier = Modifier.weight(1f)
            )
            WeeklyStatTile(
                value = "${summary.blocksPreventedThisWeek}",
                label = "Blocks Prevented",
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WeeklyStatTile(
                value = "${summary.totalStudyMinutesThisWeek} min",
                label = "Weekly Study Time",
                modifier = Modifier.weight(1f)
            )
            WeeklyStatTile(
                value = "${summary.batchedAlertsHeldThisWeek}",
                label = "Alerts Batched",
                modifier = Modifier.weight(1f)
            )
        }

        // Interactive 30-Day Productivity & Focus Streak Dashboard
        ProductivityAnalyticsDashboard(
            summary = thirtyDaySummary,
            studyTargetMinutes = settings.studyDailyTargetMinutes
        )

        // Export Actions (Zero Permission via FileProvider)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    runCatching {
                        val pdfFile = WeeklyReportManager.exportReportPdf(context, summary)
                        WeeklyReportManager.shareReportFile(
                            context = context,
                            file = pdfFile,
                            mimeType = "application/pdf",
                            chooserTitle = "Share Weekly PDF Report"
                        )
                    }.onFailure {
                        Toast.makeText(context, "Could not export PDF report", Toast.LENGTH_SHORT).show()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("export_weekly_pdf_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, tint = GoldCrest, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export PDF", color = PureWhite, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = {
                    runCatching {
                        val pngFile = WeeklyReportManager.exportReportPng(context, summary)
                        WeeklyReportManager.shareReportFile(
                            context = context,
                            file = pngFile,
                            mimeType = "image/png",
                            chooserTitle = "Share Progress Card Image"
                        )
                    }.onFailure {
                        Toast.makeText(context, "Could not export progress image", Toast.LENGTH_SHORT).show()
                    }
                },
                border = BorderStroke(1.dp, DeepEmerald),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("export_weekly_png_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share Image", color = DeepEmerald, fontWeight = FontWeight.Bold)
            }
        }

        // Milestones Showcase (7 / 30 / 90 / 365 days)
        Text(
            text = "Steadfast Streak Milestones",
            style = MaterialTheme.typography.titleMedium,
            color = InkPrimary,
            fontWeight = FontWeight.Bold
        )

        summary.badges.forEach { badge ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("milestone_card_${badge.requiredDays}"),
                shape = RoundedCornerShape(18.dp),
                color = if (badge.unlocked) EmeraldLightBg else SurfaceCard,
                border = BorderStroke(1.dp, if (badge.unlocked) DeepEmerald else BorderLight)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (badge.unlocked) DeepEmerald else SurfaceMuted),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (badge.unlocked) Icons.Rounded.Check else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (badge.unlocked) GoldCrest else InkMuted
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = badge.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (badge.unlocked) GoldCrest else SurfaceMuted
                            ) {
                                Text(
                                    text = if (badge.unlocked) "UNLOCKED" else "${badge.requiredDays} DAYS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (badge.unlocked) DeepEmerald else InkSecondary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = badge.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                        if (!badge.unlocked) {
                            LinearProgressIndicator(
                                progress = { badge.progressFraction },
                                color = GoldWarm,
                                trackColor = SurfaceMuted,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun WeeklyStatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = DeepEmerald,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}
