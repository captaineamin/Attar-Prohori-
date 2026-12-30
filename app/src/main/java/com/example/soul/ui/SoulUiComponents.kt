package com.example.soul.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soul.LiveClassStatus
import com.example.soul.RequestStatus
import com.example.soul.RequestUrgency
import com.example.soul.ScholarStatus
import com.example.soul.SoulDomain
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberGold
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonPurple
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun domainIcon(domain: SoulDomain): ImageVector = when (domain) {
    SoulDomain.FAILURE_COMEBACK -> Icons.Rounded.BarChart
    SoulDomain.EMOTIONAL_RELATIONSHIP -> Icons.Rounded.Favorite
    SoulDomain.DEPRESSION_PURPOSE -> Icons.Rounded.WarningAmber
    SoulDomain.ADDICTION_RECOVERY -> Icons.Rounded.Shield
    SoulDomain.SPIRITUAL_MORAL -> Icons.Rounded.MenuBook
    SoulDomain.FINANCIAL_HALAL -> Icons.Rounded.School
    SoulDomain.PERSONAL_GROWTH -> Icons.Rounded.AutoAwesome
}

internal fun domainColor(domain: SoulDomain): Color = when (domain) {
    SoulDomain.FAILURE_COMEBACK -> NeonBlue
    SoulDomain.EMOTIONAL_RELATIONSHIP -> AlertRed
    SoulDomain.DEPRESSION_PURPOSE -> NeonPurple
    SoulDomain.ADDICTION_RECOVERY -> DeepEmerald
    SoulDomain.SPIRITUAL_MORAL -> GuardGreen
    SoulDomain.FINANCIAL_HALAL -> AmberGold
    SoulDomain.PERSONAL_GROWTH -> NeonBlue
}

internal fun scholarStatusColor(status: ScholarStatus): Color = when (status) {
    ScholarStatus.PENDING -> AmberGold
    ScholarStatus.VERIFIED -> GuardGreen
    ScholarStatus.SUSPENDED -> AlertRed
}

internal fun requestStatusColor(status: RequestStatus): Color = when (status) {
    RequestStatus.OPEN -> AmberGold
    RequestStatus.ASSIGNED -> NeonBlue
    RequestStatus.SCHEDULED -> NeonPurple
    RequestStatus.COMPLETED -> GuardGreen
    RequestStatus.CLOSED -> Color(0xFF64748B)
}

internal fun urgencyColor(urgency: RequestUrgency): Color = when (urgency) {
    RequestUrgency.NORMAL -> GuardGreen
    RequestUrgency.HIGH -> AmberGold
    RequestUrgency.CRISIS_REFERRAL -> AlertRed
}

internal fun liveStatusColor(status: LiveClassStatus): Color = when (status) {
    LiveClassStatus.LIVE -> AlertRed
    LiveClassStatus.UPCOMING -> DeepEmerald
    LiveClassStatus.ENDED -> NeonBlue
    LiveClassStatus.CANCELLED -> Color(0xFF64748B)
}

internal fun formatLiveSchedule(millis: Long, isBangla: Boolean): String {
    if (millis <= 0L) return if (isBangla) "সময় নির্ধারিত হয়নি" else "Time TBA"
    return runCatching {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(millis))
    }.getOrDefault(if (isBangla) "সময় নির্ধারিত হয়নি" else "Time TBA")
}

@Composable
internal fun SoulPrivacyPledgeBanner(isBangla: Boolean, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DeepEmerald.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = DeepEmerald,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isBangla) "গোপনীয়তা ও সম্মতি সুরক্ষা" else "Privacy & Explicit Consent Pledge",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
                Text(
                    text = if (isBangla) {
                        "আপনার কোনো ব্যক্তিগত সমস্যা আমাদের সার্ভারে জমা রাখা হয় না। শুধুমাত্র যাচাইকৃত ও সম্মতিপ্রাপ্ত আলেমদের নাম্বার দেখানো হয়—সরাসরি কল, SMS বা WhatsApp-এ যোগাযোগ করুন।"
                    } else {
                        "Your private concerns are never stored on our servers. Only Admin-verified scholars with public contact consent appear for direct Call, SMS & WhatsApp."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun SoulCrisisSupportBanner(isBangla: Boolean, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = AlertRed.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = AlertRed,
                    modifier = Modifier.size(20.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = if (isBangla) "গুরুতর মানসিক চাপ বা জরুরি সহায়তা" else "Responsible Mental Health & Crisis Support",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = AlertRed
                    )
                    Text(
                        text = if (isBangla) {
                            "ধর্মীয় ও জীবন-পরামর্শ কখনোই পেশাদার চিকিৎসকের বিকল্প নয়। অনিরাপদ বোধ করলে বা তীব্র হতাশায় থাকলে নিচের বাটনে সরাসরি কল করুন।"
                        } else {
                            "Faith mentoring complements—never replaces—licensed doctors or psychologists. Tap a helpline below if in immediate distress."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "999" to (if (isBangla) "জরুরি 999" else "Emergency 999"),
                    "16263" to (if (isBangla) "স্বাস্থ্য 16263" else "Health 16263"),
                    "01779554391" to (if (isBangla) "কান পেতে রই" else "Kaan Pete Roi")
                ).forEach { (number, label) ->
                    OutlinedButton(
                        onClick = { openExternalDialer(context, number, isBangla) },
                        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, tint = AlertRed, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AlertRed)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SoulMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun SoulEmptyCard(
    icon: ImageVector = Icons.Rounded.Groups,
    title: String,
    subtitle: String
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(34.dp))
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
    }
}
