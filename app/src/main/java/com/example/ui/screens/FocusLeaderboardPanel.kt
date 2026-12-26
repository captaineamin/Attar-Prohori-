package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.FocusLeaderboardEngine
import com.example.engine.FocusLeaderboardSnapshot

private val LbGold = Color(0xFFFFCF70)
private val LbAmber = Color(0xFFF5B041)
private val LbEmerald = Color(0xFF34D399)
private val LbGlass = Color(0xC70A121F)
private val LbGlassBorder = Color(0x38F5B041)
private val LbTextPrimary = Color(0xFFF8FAFC)
private val LbTextMuted = Color(0xFFB7C4D4)
private val LbDanger = Color(0xFFEF5350)

@Composable
internal fun FocusAntiCheatBanner(
    warning: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .testTag("focus_anti_cheat_warning_banner"),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xD92A0F12),
        border = BorderStroke(1.dp, LbDanger.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = "Anti-cheat warning",
                tint = LbDanger,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = warning,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = LbTextPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss warning",
                    tint = LbTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun FocusLeaderboardPanel(
    snapshot: FocusLeaderboardSnapshot,
    totalSessions: Int,
    modifier: Modifier = Modifier
) {
    val progress = (snapshot.userMinutes.toFloat() / snapshot.dailyTargetMinutes.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .testTag("focus_leaderboard_panel"),
        shape = RoundedCornerShape(24.dp),
        color = LbGlass,
        border = BorderStroke(1.dp, LbGlassBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = LbGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = snapshot.challengeTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = LbTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = buildString {
                            append(if (snapshot.isCampusPrivateBoard) "Campus Private Board" else "Global Zero-Cost Board")
                            append(" • ")
                            append(snapshot.difficulty.label)
                            if (snapshot.dynamicScaled) append(" • Auto-Scaled")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = LbTextMuted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0x3334D399),
                    border = BorderStroke(1.dp, LbEmerald.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "Rank #${snapshot.userRank}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = LbEmerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Masked privacy profile + daily target progress
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0x1EFFFFFF),
                border = BorderStroke(1.dp, Color(0x26FFFFFF))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Masked identity",
                                tint = LbGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Your masked ID: ${snapshot.userCodename}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = LbGold
                            )
                        }
                        Text(
                            text = "${FocusLeaderboardEngine.formatMinutesCompact(snapshot.userMinutes)} / ${FocusLeaderboardEngine.formatMinutesCompact(snapshot.dailyTargetMinutes)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LbTextPrimary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = LbAmber,
                        trackColor = Color(0x2AFFFFFF),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "$totalSessions verified session(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = LbTextMuted
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = LbEmerald,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Anti-Cheat Stopwatch",
                                style = MaterialTheme.typography.labelSmall,
                                color = LbEmerald
                            )
                        }
                    }
                }
            }

            // Ranked rows
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                snapshot.entries.forEach { entry ->
                    val rowBg = when {
                        entry.isCurrentUser -> Color(0x33F5B041)
                        entry.rank == 1 -> Color(0x24FFCF70)
                        else -> Color(0x14FFFFFF)
                    }
                    val rowBorder = when {
                        entry.isCurrentUser -> LbAmber.copy(alpha = 0.7f)
                        entry.rank == 1 -> LbGold.copy(alpha = 0.45f)
                        else -> Color(0x1AFFFFFF)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = rowBg,
                        border = BorderStroke(1.dp, rowBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (entry.rank) {
                                            1 -> LbGold
                                            2 -> Color(0xFFCBD5E1)
                                            3 -> Color(0xFFD99B66)
                                            else -> Color(0x29FFFFFF)
                                        }
                                    )
                            ) {
                                Text(
                                    text = "${entry.rank}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (entry.rank <= 3) Color(0xFF0A101B) else LbTextPrimary
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (entry.isCurrentUser) "${entry.codename} (You)" else entry.codename,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (entry.isCurrentUser) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (entry.isCurrentUser) LbGold else LbTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = entry.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (entry.isCurrentUser) LbEmerald else LbTextMuted
                                )
                            }
                            Text(
                                text = FocusLeaderboardEngine.formatMinutesCompact(entry.focusMinutes),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (entry.isCurrentUser) LbGold else LbTextPrimary
                            )
                        }
                    }
                }
            }

            Text(
                text = "Runs locally using seeded ranking so real identity stays masked and server cost stays near zero.",
                style = MaterialTheme.typography.labelSmall,
                color = LbTextMuted
            )
        }
    }
}
