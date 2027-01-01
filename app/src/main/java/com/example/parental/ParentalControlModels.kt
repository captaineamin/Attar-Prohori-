package com.example.parental

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale

enum class ParentalRole(val code: String) {
    NONE("NONE"),
    PARENT("PARENT"),
    CHILD("CHILD");

    companion object {
        fun fromCode(raw: String?): ParentalRole {
            return entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: NONE
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ParentalLinkDoc(
    val childUid: String = "",
    val childName: String = "Child Phone",
    val parentUid: String = "",
    val parentName: String = "",
    val pairingCode: String = "",
    val protectionLocked: Boolean = true,
    val blockAdultWebsitesForced: Boolean = true,
    val reelsBlockForced: Boolean = true,
    val youtubeStudyForced: Boolean = false,
    val instantLockActive: Boolean = false,
    val dailyScreenLimitMinutes: Int = 0,
    val bedtimeEnabled: Boolean = false,
    val bedtimeStartMinute: Int = 21 * 60 + 30,
    val bedtimeEndMinute: Int = 6 * 60,
    val blockedDomains: List<String> = emptyList(),
    val childTodayScreenMinutes: Int = 0,
    val childBlockedAttempts: Int = 0,
    val childLastSyncAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object ParentalPolicyEvaluator {

    fun isWithinBedtime(
        enabled: Boolean,
        startMinute: Int,
        endMinute: Int,
        currentMinuteOfDay: Int
    ): Boolean {
        if (!enabled) return false
        val start = startMinute.coerceIn(0, 1439)
        val end = endMinute.coerceIn(0, 1439)
        val now = currentMinuteOfDay.coerceIn(0, 1439)
        if (start == end) return false
        return if (start < end) {
            now in start until end
        } else {
            // Overnight curfew (e.g. 21:30 .. 06:00)
            now >= start || now < end
        }
    }

    fun isDailyLimitExceeded(
        dailyLimitMinutes: Int,
        todayUsageMinutes: Int
    ): Boolean {
        return dailyLimitMinutes > 0 && todayUsageMinutes >= dailyLimitMinutes
    }

    fun formatMinutesOfDay(minuteOfDay: Int): String {
        val m = minuteOfDay.coerceIn(0, 1439)
        val hour24 = m / 60
        val min = m % 60
        val amPm = if (hour24 >= 12) "PM" else "AM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, min, amPm)
    }

    const val DEFAULT_PAIRING_CODE_TTL_MS: Long = 24L * 60L * 60L * 1000L

    fun isPairingCodeExpired(
        createdAtMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        ttlMillis: Long = DEFAULT_PAIRING_CODE_TTL_MS
    ): Boolean {
        if (createdAtMillis <= 0L || ttlMillis <= 0L) return true
        if (nowMillis < createdAtMillis) return false
        return (nowMillis - createdAtMillis) > ttlMillis
    }

    /**
     * Unified precedence evaluator: Instant Lock > Bedtime Curfew > Daily Screen Limit.
     * Exempt packages (dialer/emergency/own app) always bypass restrictions.
     */
    fun evaluateLockReason(
        pkg: String,
        doc: ParentalLinkDoc,
        currentMinuteOfDay: Int,
        alwaysExemptPackages: Set<String>
    ): String? {
        val normalized = pkg.trim().lowercase(Locale.US)
        val exemptNormalized = alwaysExemptPackages.map { it.trim().lowercase(Locale.US) }.toSet()
        if (normalized in exemptNormalized) return null
        if (doc.instantLockActive) {
            return "Paused instantly by ${doc.parentName.ifBlank { "Parent" }}. Emergency calls remain open."
        }
        if (isWithinBedtime(doc.bedtimeEnabled, doc.bedtimeStartMinute, doc.bedtimeEndMinute, currentMinuteOfDay)) {
            val start = formatMinutesOfDay(doc.bedtimeStartMinute)
            val end = formatMinutesOfDay(doc.bedtimeEndMinute)
            return "Bedtime Curfew ($start – $end) is active."
        }
        if (isDailyLimitExceeded(doc.dailyScreenLimitMinutes, doc.childTodayScreenMinutes)) {
            return "Daily screen limit (${doc.dailyScreenLimitMinutes}m) reached."
        }
        return null
    }
}
