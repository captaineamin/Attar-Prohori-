package com.example.soul.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soul.LiveClassStatus
import com.example.soul.SoulDomain
import com.example.soul.SoulLiveClassDoc
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRed
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.PureWhite

@Composable
internal fun SoulLiveClassesTab(
    isBangla: Boolean,
    liveClasses: List<SoulLiveClassDoc>,
    onPlayYouTubeInApp: (videoId: String, title: String) -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var statusFilter by remember { mutableStateOf<LiveClassStatus?>(null) }

    val activeClasses = remember(liveClasses, statusFilter) {
        liveClasses
            .filter { it.active }
            .filter { statusFilter == null || it.resolvedStatus() == statusFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF0F172A), DeepEmerald)))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = if (isBangla) "YouTube Live / Meet / Zoom — লো-কস্ট স্ট্রিমিং" else "ZERO-HOSTING-COST LIVE CLASSES",
                        color = AlertRed
                    )
                    Text(
                        text = if (isBangla) "লাইভ ক্লাস ও রেকর্ডেড সেশন" else "Live Classes & Replay Archive",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = PureWhite
                    )
                    Text(
                        text = if (isBangla) {
                            "আলেম ও মেন্টরদের লাইভ সেশনে যোগ দিন অথবা শেষ হয়ে যাওয়া ক্লাসের YouTube রিপ্লে যেকোনো সময় দেখুন।"
                        } else {
                            "Join scheduled scholar sessions live via YouTube Live, Google Meet, or Zoom—and replay recorded talks anytime."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.88f)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text(if (isBangla) "সব ক্লাস" else "All") }
                )
                listOf(LiveClassStatus.LIVE, LiveClassStatus.UPCOMING, LiveClassStatus.ENDED).forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) null else st },
                        label = { Text(st.label(isBangla)) }
                    )
                }
            }
        }

        if (activeClasses.isEmpty()) {
            item {
                SoulEmptyCard(
                    icon = Icons.Rounded.DateRange,
                    title = if (isBangla) "এখনো কোনো লাইভ ক্লাস নির্ধারিত নেই" else "No Live Classes Scheduled Yet",
                    subtitle = if (isBangla) {
                        "Admin নতুন লাইভ ক্লাস বা YouTube Live শিডিউল করলে তা এখানে সাথে সাথে দেখা যাবে।"
                    } else {
                        "Upcoming live sessions and YouTube replays published by Admin will appear here immediately."
                    }
                )
            }
        } else {
            items(activeClasses, key = { it.resolvedClassId() }) { cls ->
                val status = cls.resolvedStatus()
                val sc = liveStatusColor(status)
                val isLive = status == LiveClassStatus.LIVE
                val replayUrl = cls.replayYoutubeUrl.trim()
                val joinUrl = cls.joinUrl.trim()

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surface,
                    border = BorderStroke(if (isLive) 2.dp else 1.dp, sc.copy(alpha = if (isLive) 0.75f else 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(text = status.label(isBangla), color = sc)
                            StatusPill(text = cls.resolvedDomain().shortLabel(isBangla), color = domainColor(cls.resolvedDomain()))
                        }
                        Text(
                            text = cls.title(isBangla),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        if (cls.description(isBangla).isNotBlank()) {
                            Text(
                                text = cls.description(isBangla),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = DeepEmerald, modifier = Modifier.size(16.dp))
                            Text(
                                text = cls.instructorName,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onSurface
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.DateRange, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${formatLiveSchedule(cls.scheduledAtMillis, isBangla)} • ${cls.durationMinutes} min",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }

                        if (status == LiveClassStatus.ENDED && replayUrl.isNotBlank()) {
                            YouTubeVideoCard(
                                videoUrl = replayUrl,
                                label = if (isBangla) "রেকর্ডেড রিপ্লে" else "Class Replay",
                                isBangla = isBangla,
                                onPlayInApp = { vid -> onPlayYouTubeInApp(vid, cls.title(isBangla)) }
                            )
                        } else if (isLive || status == LiveClassStatus.UPCOMING) {
                            val liveYtId = cls.joinVideoId()
                            if (liveYtId != null && isLive) {
                                YouTubeVideoCard(
                                    videoUrl = joinUrl,
                                    label = if (isBangla) "এখন লাইভ চলছে" else "LIVE STREAM",
                                    isBangla = isBangla,
                                    onPlayInApp = { vid -> onPlayYouTubeInApp(vid, cls.title(isBangla)) }
                                )
                            } else if (joinUrl.isNotBlank()) {
                                Button(
                                    onClick = { openExternalHttpsUrl(context, joinUrl, isBangla) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isLive) AlertRed else DeepEmerald,
                                        contentColor = PureWhite
                                    ),
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(
                                        text = if (isLive) {
                                            if (isBangla) "এখনই লাইভ ক্লাসে যোগ দিন" else "Join Live Class Now"
                                        } else {
                                            if (isBangla) "ক্লাসের লিংক খুলুন" else "Open Class Link"
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                Text(
                                    text = if (isBangla) "লাইভ লিংক ক্লাসের আগে যুক্ত করা হবে।" else "Join link will be posted shortly before start.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
