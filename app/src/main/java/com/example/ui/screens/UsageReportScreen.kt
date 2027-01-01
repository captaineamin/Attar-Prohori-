package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.HikmatixThemeState
import com.example.ui.theme.TacticalCyberSanctuary
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppUsageLogEntity
import com.example.data.local.BatchedNotificationEntity
import com.example.data.local.BlockedAppEntity
import com.example.data.local.GuardSettingsState
import com.example.data.local.MathPracticeRecordEntity
import com.example.data.local.ProtectionEventEntity
import com.example.protection.AppDailyUsageSummary
import com.example.protection.GuardPermissionsStatus
import com.example.protection.PermissionHelper
import com.example.ui.components.PermissionStatusRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedSoft
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BorderLight
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.GoldCrest
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleSoft
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceMuted
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite
import kotlin.math.roundToInt

/**
 * Redesigned high-tech Usage & Intelligence Analytics hub with animated Canvas
 * infographics, Bezier sparkline trend, donut breakdown, and real-time limit rings.
 */
@Composable
fun UsageReportScreen(
    @Suppress("UNUSED_PARAMETER") language: String,
    todayUsage: List<AppDailyUsageSummary>,
    weeklyTotals: List<Pair<String, Int>>,
    blockedRules: List<BlockedAppEntity>,
    permissions: GuardPermissionsStatus,
    onRefresh: () -> Unit,
    settings: GuardSettingsState = GuardSettingsState(),
    protectionEvents: List<ProtectionEventEntity> = emptyList(),
    mathRecords: List<MathPracticeRecordEntity> = emptyList(),
    batchedNotifications: List<BatchedNotificationEntity> = emptyList(),
    @Suppress("UNUSED_PARAMETER") recentUsageLogs: List<AppUsageLogEntity> = emptyList()
) {
    val context = LocalContext.current
    var filterTab by remember { mutableIntStateOf(0) } // 0=All, 1=Limited, 2=Most Opened
    var animateTrigger by remember { mutableStateOf(false) }

    LaunchedEffect(todayUsage, weeklyTotals) {
        animateTrigger = false
        animateTrigger = true
    }

    val totalTodayMinutes = remember(todayUsage) { todayUsage.sumOf { it.durationMinutes } }
    val totalLaunches = remember(todayUsage) { todayUsage.sumOf { it.launchCount } }
    val ruleMap = remember(blockedRules) { blockedRules.associateBy { it.packageName } }
    val limitedUsage = remember(todayUsage, ruleMap) {
        todayUsage.filter { (ruleMap[it.packageName]?.dailyLimitMinutes ?: 0) > 0 }
    }
    val limitedMinutes = remember(limitedUsage) { limitedUsage.sumOf { it.durationMinutes } }
    val avgMinutesPerOpen = if (totalLaunches > 0) (totalTodayMinutes.toFloat() / totalLaunches).roundToInt() else 0
    val studyTodayMin = (settings.todayStudySeconds / 60).coerceAtLeast(0)
    val studyTargetMin = settings.studyDailyTargetMinutes.coerceAtLeast(30)
    val shieldBlocksCount = protectionEvents.size
    val quietedNotifsCount = batchedNotifications.size

    // Live Focus Discipline Score (0..100) computed purely from real on-device signals
    val disciplineScore = remember(totalTodayMinutes, limitedMinutes, studyTodayMin, studyTargetMin, totalLaunches) {
        val screenPenalty = ((totalTodayMinutes - 120).coerceAtLeast(0) / 10).coerceAtMost(35)
        val launchPenalty = ((totalLaunches - 45).coerceAtLeast(0) / 8).coerceAtMost(15)
        val limitPenalty = ((limitedMinutes - 60).coerceAtLeast(0) / 6).coerceAtMost(20)
        val studyBonus = ((studyTodayMin.toFloat() / studyTargetMin.toFloat()) * 22f).roundToInt().coerceIn(0, 22)
        (82 - screenPenalty - launchPenalty - limitPenalty + studyBonus).coerceIn(12, 100)
    }

    val weeklyAvg = remember(weeklyTotals) {
        if (weeklyTotals.isEmpty()) 0 else weeklyTotals.sumOf { it.second } / weeklyTotals.size
    }
    val deltaFromAvg = totalTodayMinutes - weeklyAvg

    val topAppsForDonut = remember(todayUsage) {
        val sorted = todayUsage.sortedByDescending { it.durationMinutes }
        val top4 = sorted.take(4)
        val otherMin = sorted.drop(4).sumOf { it.durationMinutes }
        buildList {
            top4.forEach { add(it.appName to it.durationMinutes) }
            if (otherMin > 0) add("Others" to otherMin)
        }
    }

    val displayedApps = remember(todayUsage, filterTab, ruleMap) {
        when (filterTab) {
            1 -> todayUsage.filter { (ruleMap[it.packageName]?.dailyLimitMinutes ?: 0) > 0 }
                .sortedByDescending { it.durationMinutes }
            2 -> todayUsage.sortedByDescending { it.launchCount }
            else -> todayUsage.sortedByDescending { it.durationMinutes }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (HikmatixThemeState.isDark) Color.Transparent else SurfaceWhite),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            // Sleek Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(listOf(DeepEmerald, NeonBlue))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Usage Intelligence",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Live telemetry • Offline infographics",
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("refresh_usage_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Usage", tint = DeepEmerald)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!permissions.usageStatsGranted) {
                    item {
                        PermissionStatusRow(
                            title = "Usage Access Required",
                            description = "Enable Usage Access to unlock live screen-time infographics, trend curves, and app limits.",
                            isGranted = false,
                            buttonLabel = "Grant",
                            onGrantClick = { PermissionHelper.openUsageAccessSettings(context) },
                            testTag = "grant_usage_access_button"
                        )
                    }
                }

                // 1. HERO: Animated Discipline Gauge + Today's Telemetry
                item {
                    UsageHeroGaugeCard(
                        score = disciplineScore,
                        totalMinutes = totalTodayMinutes,
                        deltaFromAvg = deltaFromAvg,
                        totalLaunches = totalLaunches,
                        studyMinutes = studyTodayMin,
                        studyTargetMinutes = studyTargetMin,
                        animateTrigger = animateTrigger
                    )
                }

                // 2. 4-Tile Bento Infographic KPI Grid
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryBentoTile(
                            modifier = Modifier.weight(1f),
                            label = "AVG / OPEN",
                            value = "${avgMinutesPerOpen}m",
                            sub = "$totalLaunches launches",
                            icon = Icons.Rounded.Schedule,
                            accent = NeonBlueSoft
                        )
                        TelemetryBentoTile(
                            modifier = Modifier.weight(1f),
                            label = "LIMITED TIME",
                            value = formatUsageDuration(limitedMinutes),
                            sub = "${limitedUsage.size} guarded",
                            icon = Icons.Rounded.Tune,
                            accent = if (limitedMinutes > 60) AmberGold else GuardGreenSoft
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryBentoTile(
                            modifier = Modifier.weight(1f),
                            label = "SHIELD BLOCKS",
                            value = "$shieldBlocksCount",
                            sub = "${mathRecords.size} drills done",
                            icon = Icons.Rounded.Shield,
                            accent = DeepEmerald
                        )
                        TelemetryBentoTile(
                            modifier = Modifier.weight(1f),
                            label = "QUIETED ALERTS",
                            value = "$quietedNotifsCount",
                            sub = "Focus protected",
                            icon = Icons.Rounded.Snooze,
                            accent = NeonPurpleSoft
                        )
                    }
                }

                // 3. 7-Day Smooth Bezier Area Chart + Animated Bars
                if (weeklyTotals.isNotEmpty()) {
                    item {
                        WeeklyBezierInfographicCard(
                            weeklyTotals = weeklyTotals,
                            weeklyAvg = weeklyAvg,
                            animateTrigger = animateTrigger
                        )
                    }
                }

                // 4. App Distribution Donut Infographic
                if (topAppsForDonut.isNotEmpty() && totalTodayMinutes > 0) {
                    item {
                        AppDistributionDonutCard(
                            slices = topAppsForDonut,
                            totalMinutes = totalTodayMinutes,
                            animateTrigger = animateTrigger
                        )
                    }
                }

                // 5. Filter Chips + Live App Breakdown
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "APPS",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = DeepEmerald,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        listOf("All (${todayUsage.size})", "Limited (${limitedUsage.size})", "Most Opened")
                            .forEachIndexed { idx, label ->
                                FilterChip(
                                    selected = filterTab == idx,
                                    onClick = { filterTab = idx },
                                    label = { Text(label) }
                                )
                            }
                    }
                }

                if (displayedApps.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = SurfaceCard,
                            border = BorderStroke(1.dp, BorderLight)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = InkMuted)
                                Text(
                                    text = if (permissions.usageStatsGranted) {
                                        "No foreground app activity for this filter yet."
                                    } else {
                                        "Grant Usage Access above to populate live analytics."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkSecondary
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(displayedApps, key = { _, it -> it.packageName }) { index, item ->
                        val rule = ruleMap[item.packageName]
                        val limitMin = rule?.dailyLimitMinutes ?: 0
                        val shareFrac = if (totalTodayMinutes > 0) {
                            (item.durationMinutes.toFloat() / totalTodayMinutes.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        val limitFrac = if (limitMin > 0) {
                            (item.durationMinutes.toFloat() / limitMin.toFloat()).coerceIn(0f, 1f)
                        } else shareFrac

                        UsageAppRowCard(
                            rank = index + 1,
                            item = item,
                            sharePercent = (shareFrac * 100f).roundToInt(),
                            limitMinutes = limitMin,
                            progressRatio = limitFrac,
                            animateTrigger = animateTrigger
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageHeroGaugeCard(
    score: Int,
    totalMinutes: Int,
    deltaFromAvg: Int,
    totalLaunches: Int,
    studyMinutes: Int,
    studyTargetMinutes: Int,
    animateTrigger: Boolean
) {
    val animatedScore by animateIntAsState(
        targetValue = if (animateTrigger) score else 0,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "discipline_score"
    )
    val gaugeSweep by animateFloatAsState(
        targetValue = if (animateTrigger) (score / 100f).coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "discipline_sweep"
    )
    val studyFrac by animateFloatAsState(
        targetValue = if (animateTrigger) (studyMinutes.toFloat() / studyTargetMinutes.toFloat()).coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
        label = "study_sweep"
    )

    val scoreColor = when {
        score >= 75 -> GuardGreen
        score >= 50 -> AmberGold
        else -> AlertRed
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = SurfaceCard,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(DeepEmerald.copy(alpha = 0.45f), NeonBlue.copy(alpha = 0.35f))
            )
        ),
        shadowElevation = 3.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(DeepEmerald.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(120f, 80f),
                        radius = 520f
                    )
                )
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Dual Concentric Animated Ring Gauge
                Box(
                    modifier = Modifier.size(132.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val outerStroke = 10.dp.toPx()
                        val innerStroke = 6.dp.toPx()
                        val insetOuter = outerStroke / 2f
                        val insetInner = outerStroke + 8.dp.toPx() + innerStroke / 2f

                        // Outer Track
                        drawArc(
                            color = SurfaceMuted,
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            topLeft = Offset(insetOuter, insetOuter),
                            size = Size(size.width - insetOuter * 2, size.height - insetOuter * 2),
                            style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                        )
                        // Outer Active Sweep (Discipline Score)
                        drawArc(
                            brush = Brush.sweepGradient(listOf(DeepEmerald, NeonBlue, scoreColor)),
                            startAngle = 135f,
                            sweepAngle = 270f * gaugeSweep,
                            useCenter = false,
                            topLeft = Offset(insetOuter, insetOuter),
                            size = Size(size.width - insetOuter * 2, size.height - insetOuter * 2),
                            style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                        )
                        // Inner Track (Study Progress)
                        drawArc(
                            color = SurfaceMuted.copy(alpha = 0.7f),
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            topLeft = Offset(insetInner, insetInner),
                            size = Size(size.width - insetInner * 2, size.height - insetInner * 2),
                            style = Stroke(width = innerStroke, cap = StrokeCap.Round)
                        )
                        // Inner Active Sweep
                        drawArc(
                            color = GoldCrest,
                            startAngle = 135f,
                            sweepAngle = 270f * studyFrac,
                            useCenter = false,
                            topLeft = Offset(insetInner, insetInner),
                            size = Size(size.width - insetInner * 2, size.height - insetInner * 2),
                            style = Stroke(width = innerStroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$animatedScore",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 32.sp
                            ),
                            color = InkPrimary
                        )
                        Text(
                            text = "INDEX",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = scoreColor
                        )
                    }
                }

                // Right Column Live Readouts
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "TODAY'S SCREEN TIME",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = DeepEmerald
                    )
                    Text(
                        text = formatUsageDuration(totalMinutes),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = InkPrimary
                    )
                    val deltaText = when {
                        deltaFromAvg > 0 -> "+${formatUsageDuration(deltaFromAvg)} vs 7d avg"
                        deltaFromAvg < 0 -> "-${formatUsageDuration(-deltaFromAvg)} vs 7d avg"
                        else -> "On par with 7d avg"
                    }
                    StatusPill(
                        text = deltaText,
                        color = if (deltaFromAvg <= 0) GuardGreenSoft else AmberGold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(GoldCrest)
                        )
                        Text(
                            text = "Study ${formatUsageDuration(studyMinutes)} / ${formatUsageDuration(studyTargetMinutes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = NeonBlueSoft, modifier = Modifier.size(14.dp))
                        Text(
                            text = "$totalLaunches unlocks/opens",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryBentoTile(
    modifier: Modifier,
    label: String,
    value: String,
    sub: String,
    icon: ImageVector,
    accent: Color
) {
    val isDarkGlass = HikmatixThemeState.isDark
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = if (isDarkGlass) TacticalCyberSanctuary.SlateGlass.copy(alpha = 0.80f) else SurfaceCard,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    accent.copy(alpha = if (isDarkGlass) 0.56f else 0.30f),
                    Color.White.copy(alpha = if (isDarkGlass) 0.08f else 0.25f),
                    accent.copy(alpha = 0.18f)
                )
            )
        ),
        shadowElevation = if (isDarkGlass) 5.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    ),
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = InkPrimary
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.bodySmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WeeklyBezierInfographicCard(
    weeklyTotals: List<Pair<String, Int>>,
    weeklyAvg: Int,
    animateTrigger: Boolean
) {
    val maxVal = (weeklyTotals.maxOfOrNull { it.second } ?: 60).coerceAtLeast(30)
    val animFrac by animateFloatAsState(
        targetValue = if (animateTrigger) 1f else 0f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "bezier_anim"
    )
    val gridColor = BorderLight

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(20.dp))
                    Text(
                        text = "7-Day Pulse Trend",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary
                    )
                }
                StatusPill(text = "Avg ${formatUsageDuration(weeklyAvg)}", color = NeonBlueSoft)
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
            ) {
                val h = size.height
                val w = size.width
                val padTop = 14.dp.toPx()
                val usableH = (h - padTop - 10.dp.toPx()).coerceAtLeast(10f)

                // Horizontal guide grid
                listOf(0f, 0.5f, 1f).forEach { f ->
                    val y = padTop + usableH * f
                    drawLine(
                        color = gridColor.copy(alpha = 0.6f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Avg reference line
                val avgY = padTop + usableH * (1f - (weeklyAvg.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f))
                drawLine(
                    color = GoldCrest.copy(alpha = 0.55f),
                    start = Offset(0f, avgY),
                    end = Offset(w, avgY),
                    strokeWidth = 1.5.dp.toPx()
                )

                val count = weeklyTotals.size.coerceAtLeast(1)
                val stepX = if (count <= 1) 0f else w / (count - 1)
                val barW = (w / count) * 0.34f

                val pts = weeklyTotals.mapIndexed { idx, (_, mins) ->
                    val x = if (count <= 1) w / 2f else idx * stepX
                    val ratio = ((mins.toFloat() / maxVal.toFloat()) * animFrac).coerceIn(0.02f, 1f)
                    val y = padTop + usableH * (1f - ratio)
                    Offset(x, y)
                }

                // Subtle translucent pillar bars under nodes
                pts.forEachIndexed { idx, p ->
                    val isToday = idx == pts.lastIndex
                    drawRoundRect(
                        color = (if (isToday) DeepEmerald else NeonBlue).copy(alpha = if (isToday) 0.22f else 0.10f),
                        topLeft = Offset((p.x - barW / 2f).coerceIn(0f, w - barW), p.y),
                        size = Size(barW, (h - p.y).coerceAtLeast(4f)),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }

                // Smooth Cubic Bezier Line + Gradient Area Fill
                if (pts.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        for (i in 0 until pts.lastIndex) {
                            val p0 = pts[i]
                            val p1 = pts[i + 1]
                            val cx = (p0.x + p1.x) / 2f
                            cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                        }
                    }
                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(pts.last().x, h)
                        lineTo(pts.first().x, h)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                DeepEmerald.copy(alpha = 0.28f),
                                NeonBlue.copy(alpha = 0.04f)
                            )
                        )
                    )
                    drawPath(
                        path = linePath,
                        brush = Brush.horizontalGradient(listOf(NeonBlue, DeepEmerald, GuardGreen)),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Glowing Nodes
                pts.forEachIndexed { idx, p ->
                    val isToday = idx == pts.lastIndex
                    drawCircle(
                        color = if (isToday) GuardGreen else NeonBlueSoft,
                        radius = if (isToday) 6.dp.toPx() else 4.dp.toPx(),
                        center = p
                    )
                    drawCircle(
                        color = Color.White,
                        radius = if (isToday) 2.5.dp.toPx() else 1.8.dp.toPx(),
                        center = p
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                weeklyTotals.forEachIndexed { idx, (day, mins) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = day,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (idx == weeklyTotals.lastIndex) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (idx == weeklyTotals.lastIndex) DeepEmerald else InkSecondary
                        )
                        Text(
                            text = "${mins}m",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp
                            ),
                            color = InkMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppDistributionDonutCard(
    slices: List<Pair<String, Int>>,
    totalMinutes: Int,
    animateTrigger: Boolean
) {
    val palette = listOf(DeepEmerald, NeonBlue, GoldCrest, NeonPurple, InkMuted)
    val animSweep by animateFloatAsState(
        targetValue = if (animateTrigger) 1f else 0f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "donut_anim"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "App Share Distribution",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = InkPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 16.dp.toPx()
                        val inset = stroke / 2f
                        var startAngle = -90f
                        slices.forEachIndexed { idx, (_, mins) ->
                            val frac = mins.toFloat() / totalMinutes.toFloat().coerceAtLeast(1f)
                            val sweep = frac * 360f * animSweep
                            if (sweep > 1f) {
                                drawArc(
                                    color = palette[idx % palette.size],
                                    startAngle = startAngle + 2f,
                                    sweepAngle = (sweep - 3f).coerceAtLeast(1f),
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - inset * 2, size.height - inset * 2),
                                    style = Stroke(width = stroke, cap = StrokeCap.Butt)
                                )
                            }
                            startAngle += sweep
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${slices.size}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = InkPrimary
                        )
                        Text(
                            text = "GROUPS",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = InkSecondary
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    slices.forEachIndexed { idx, (name, mins) ->
                        val pct = ((mins.toFloat() / totalMinutes.toFloat().coerceAtLeast(1f)) * 100f).roundToInt()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(palette[idx % palette.size])
                                )
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "$pct% • ${formatUsageDuration(mins)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = InkSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageAppRowCard(
    rank: Int,
    item: AppDailyUsageSummary,
    sharePercent: Int,
    limitMinutes: Int,
    progressRatio: Float,
    animateTrigger: Boolean
) {
    val animBar by animateFloatAsState(
        targetValue = if (animateTrigger) progressRatio else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "app_bar_$rank"
    )
    val overLimit = limitMinutes > 0 && item.durationMinutes >= limitMinutes
    val nearLimit = limitMinutes > 0 && !overLimit && (limitMinutes - item.durationMinutes) <= 10
    val barColor = when {
        overLimit -> AlertRedSoft
        nearLimit -> AmberGold
        limitMinutes > 0 -> GuardGreenSoft
        else -> NeonBlueSoft
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        border = BorderStroke(
            1.dp,
            when {
                overLimit -> AlertRedSoft.copy(alpha = 0.55f)
                nearLimit -> AmberGold.copy(alpha = 0.55f)
                else -> BorderLight
            }
        ),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = barColor
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.appName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.launchCount} opens • $sharePercent% of today",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatUsageDuration(item.durationMinutes),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = DeepEmerald
                    )
                    if (limitMinutes > 0) {
                        Text(
                            text = if (overLimit) "LIMIT HIT" else "of ${formatUsageDuration(limitMinutes)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = barColor
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(SurfaceMuted)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animBar.coerceIn(0.02f, 1f))
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(listOf(barColor.copy(alpha = 0.7f), barColor))
                        )
                )
            }
        }
    }
}

private fun formatUsageDuration(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}
