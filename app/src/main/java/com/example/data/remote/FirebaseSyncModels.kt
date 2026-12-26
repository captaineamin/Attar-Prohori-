package com.example.data.remote

import android.util.Log
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

object AdminConfig {
    const val ADMIN_EMAIL = "mstrotnakhatun24ph@gmail.com"
    const val GLOBAL_CONFIG_DOC_ID = "global"

    fun isAdminUser(email: String?, isEmailVerified: Boolean): Boolean {
        return isEmailVerified && !email.isNullOrBlank() && email.trim().equals(ADMIN_EMAIL, ignoreCase = true)
    }
}

enum class SubscriptionTier(val code: String) {
    FREE("FREE"),
    MONTHLY("MONTHLY"),
    YEARLY("YEARLY"),
    LIFETIME("LIFETIME");

    companion object {
        fun fromCode(raw: String?): SubscriptionTier {
            return entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: FREE
        }
    }
}

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e(
        "FirestoreError",
        "op=${operationType.value} path=${path ?: ""} err=${rootError.message ?: rootError.javaClass.simpleName}"
    )
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class UserGuardProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Attar Prohori User",
    val email: String = "",
    val language: String = "en",
    val protectionEnabled: Boolean = true,
    val adultBlurEnabled: Boolean = true,
    val antiTamperEnabled: Boolean = true,
    val customFilterFiveHourLock: Boolean = false,
    val dailyChallengeStreak: Int = 0,
    @get:PropertyName("isPremium") @PropertyName("isPremium") val isPremium: Boolean = false,
    val subscriptionTier: String = SubscriptionTier.FREE.code,
    val subscriptionExpiresAtMillis: Long = 0L,
    val accountSuspended: Boolean = false,
    val adminNote: String = "",
    val activeLicenseCode: String = "",
    val religion: String = "ISLAM",
    val countryCode: String = "BD",
    val countryName: String = "Bangladesh",
    val studyGroup: String = "General Focus",
    val onboardingCompleted: Boolean = false,
    val reelsBlockEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasActivePremium(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!isPremium) return false
        val tier = SubscriptionTier.fromCode(subscriptionTier)
        if (tier == SubscriptionTier.FREE) return false
        if (tier == SubscriptionTier.LIFETIME || subscriptionExpiresAtMillis == 0L) return true
        return subscriptionExpiresAtMillis > nowMillis
    }
}

@Keep
@IgnoreExtraProperties
data class GlobalAppConfigDoc(
    @DocumentId val id: String = "",
    val noticeTitle: String = "",
    val noticeMessage: String = "",
    val noticeActive: Boolean = false,
    val globalBlockedDomains: List<String> = emptyList(),
    val globalBlockedKeywords: List<String> = emptyList(),
    val monthlyPriceBdt: Int = 99,
    val yearlyPriceBdt: Int = 799,
    val lifetimePriceBdt: Int = 1999,
    val bkashNumber: String = "",
    val nagadNumber: String = "",
    val supportContact: String = AdminConfig.ADMIN_EMAIL,
    // System Config, Intelligence & Owner Super Control (Remote Flags)
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "",
    val emergencyShutdown: Boolean = false,
    val minSupportedVersionCode: Int = 1,
    val featureRolloutPercent: Int = 100,
    val apicEnabled: Boolean = true,
    val sicEnabled: Boolean = true,
    val hopeCenterEnabled: Boolean = true,
    val globalCheckInEnabled: Boolean = true,
    val autoDownloadDefault: Boolean = true,
    val dnsProviderPreset: String = "ADGUARD_FAMILY",
    val privacyPolicyUrl: String = "",
    val termsUrl: String = "",
    // Focus Mode & Zero-Cost Leaderboard Remote Config
    val focusModeEnabled: Boolean = true,
    val focusLeaderboardEnabled: Boolean = true,
    val focusLeaderboardDifficulty: String = "BALANCED",
    val focusDailyTargetHours: Int = 4,
    val focusChallengeTitle: String = "Daily Deep Study Sprint",
    val focusLeaderboardCustomNames: String = "",
    val updatedByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminActivityLogDoc(
    @DocumentId val id: String = "",
    val action: String = "",
    val module: String = "SYSTEM",
    val targetId: String = "",
    val summary: String = "",
    val adminUid: String = "",
    val adminEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicketDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val category: String = "SUPPORT", // SUPPORT, BUG, FEATURE, COMPLAINT, DATA_EXPORT, DELETE_ACCOUNT
    val priority: String = "NORMAL", // LOW, NORMAL, HIGH, URGENT
    val subject: String = "",
    val message: String = "",
    val status: String = "OPEN", // OPEN, IN_PROGRESS, RESOLVED
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class PaymentMethod(val code: String, val label: String) {
    BKASH("BKASH", "bKash"),
    NAGAD("NAGAD", "Nagad");

    companion object {
        fun fromCode(raw: String?): PaymentMethod {
            return entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: BKASH
        }
    }
}

enum class PaymentRequestStatus(val code: String) {
    PENDING("PENDING"),
    APPROVED("APPROVED"),
    REJECTED("REJECTED");

    companion object {
        fun fromCode(raw: String?): PaymentRequestStatus {
            return entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: PENDING
        }
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentRequestDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val planTier: String = SubscriptionTier.MONTHLY.code,
    val amountBdt: Int = 99,
    val method: String = PaymentMethod.BKASH.code,
    val senderNumber: String = "",
    val trxId: String = "",
    val note: String = "",
    val status: String = PaymentRequestStatus.PENDING.code,
    val adminFeedback: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LicenseCodeDoc(
    @DocumentId val id: String = "",
    val code: String = "",
    val tier: String = SubscriptionTier.MONTHLY.code,
    val durationDays: Int = 30,
    val maxUses: Int = 1,
    val usedCount: Int = 0,
    val buyerLabel: String = "",
    val active: Boolean = true,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomFilterRuleDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val pattern: String = "",
    val ruleType: String = "DOMAIN",
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FiveHourLockDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val packageName: String = "",
    val appName: String = "",
    val unlockAtMillis: Long = 0L,
    val ayahId: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProtectionEventDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val packageName: String = "",
    val appName: String = "",
    val matchedTerm: String = "",
    val ayahRef: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MotivationDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val sourceRef: String = "",
    val quote: String = "",
    val authorOrSource: String = "",
    val targetCountry: String = "ALL",
    val targetReligion: String = "ALL",
    val targetLanguage: String = "ALL",
    val targetUserId: String = "",
    val imageUrl: String = "",
    val audioUrl: String = "",
    val videoUrl: String = "",
    val contentType: String = "QUOTE", // QUOTE, POSTER, AUDIO, VOICE, VIDEO, EXERCISE
    val campaignName: String = "",
    val accentHex: String = "#10B981",
    val displayMode: String = "FULLSCREEN", // FULLSCREEN, FLOATING
    val triggerType: String = "ANY", // ANY, SCHEDULED, DAILY_OPEN, SCROLL_FATIGUE, FOCUS_CANCEL, STUDY_END, INACTIVE_RETURN, EMOTIONAL_LOW
    val startAtMillis: Long = 0L,
    val endAtMillis: Long = 0L,
    val dailyStartMinute: Int = -1,
    val dailyEndMinute: Int = -1,
    val activeDaysMask: Int = 127,
    val maxDisplaysPerDay: Int = 1,
    val autoDownload: Boolean = true,
    val requireConsentPlay: Boolean = true,
    val speakMessageAloud: Boolean = true,
    val soundPreset: String = "CHIME",
    val requireViewSeconds: Int = 10,
    val category: String = "HOPE",
    val viewCount: Long = 0L,
    val listenCount: Long = 0L,
    val savedCount: Long = 0L,
    val dismissCount: Long = 0L,
    val active: Boolean = true,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedMessage(): String = message.ifBlank { quote }
    fun resolvedSource(): String = sourceRef.ifBlank { authorOrSource }.ifBlank { "Attar Prohori Team" }

    fun matchesUserReligion(userReligionCode: String): Boolean {
        val target = targetReligion.trim().uppercase()
        val user = userReligionCode.trim().uppercase()
        return when (target) {
            "", "ALL" -> true
            "MUSLIM", "ISLAM" -> user == "ISLAM"
            "NON_MUSLIM" -> user != "ISLAM"
            else -> target == user
        }
    }

    fun matchesCountry(userCountryCode: String): Boolean {
        val target = targetCountry.trim().uppercase()
        val user = userCountryCode.trim().uppercase()
        return target.isEmpty() || target == "ALL" || target == user
    }

    fun matchesLanguage(userLang: String): Boolean {
        val target = targetLanguage.trim().lowercase()
        val user = userLang.trim().lowercase()
        return target.isEmpty() || target == "all" || user.startsWith(target)
    }

    fun matchesTargetUser(uid: String): Boolean {
        val target = targetUserId.trim()
        return target.isEmpty() || target == uid.trim()
    }

    /**
     * Evaluates whether a Motivation item is inside its scheduled date/time range,
     * daily time window (supports overnight wrap-around), and active weekday mask.
     */
    fun isWithinSchedule(
        nowMillis: Long,
        minuteOfDay: Int? = null,
        calendarDayOfWeek: Int? = null
    ): Boolean {
        if (startAtMillis > 0L && nowMillis < startAtMillis) return false
        if (endAtMillis > 0L && nowMillis > endAtMillis) return false

        val cal = java.util.Calendar.getInstance().apply { timeInMillis = nowMillis }
        val dow = calendarDayOfWeek ?: cal.get(java.util.Calendar.DAY_OF_WEEK)
        if (activeDaysMask in 1..126 && !com.example.hope.HopeCatalog.isDayActive(activeDaysMask, dow)) {
            return false
        }

        if (dailyStartMinute in 0..1439 && dailyEndMinute in 0..1439 && dailyStartMinute != dailyEndMinute) {
            val min = minuteOfDay ?: (cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE))
            val inWindow = if (dailyStartMinute < dailyEndMinute) {
                min in dailyStartMinute..dailyEndMinute
            } else {
                // Overnight window (e.g., 22:00 to 06:00)
                min >= dailyStartMinute || min <= dailyEndMinute
            }
            if (!inWindow) return false
        }
        return true
    }

    fun scheduleStatusLabel(nowMillis: Long): String {
        if (!active) return "PAUSED"
        if (endAtMillis > 0L && nowMillis > endAtMillis) return "EXPIRED"
        if (startAtMillis > 0L && nowMillis < startAtMillis) return "SCHEDULED"
        return if (isWithinSchedule(nowMillis)) "LIVE" else "WAITING TIME"
    }

    fun isEligibleNow(
        nowMillis: Long,
        userReligionCode: String,
        userCountryCode: String = "BD",
        userLanguage: String = "bn",
        userId: String = "",
        activeTrigger: String = "ANY",
        displayedTodayCount: Int = 0,
        minuteOfDay: Int? = null,
        calendarDayOfWeek: Int? = null
    ): Boolean {
        if (!active) return false
        if (!matchesTargetUser(userId)) return false
        if (!matchesUserReligion(userReligionCode)) return false
        if (!matchesCountry(userCountryCode)) return false
        if (!matchesLanguage(userLanguage)) return false
        if (maxDisplaysPerDay > 0 && displayedTodayCount >= maxDisplaysPerDay) return false
        if (!isWithinSchedule(nowMillis, minuteOfDay, calendarDayOfWeek)) return false

        val trig = triggerType.trim().uppercase()
        val reqTrig = activeTrigger.trim().uppercase()
        if (trig.isNotEmpty() && trig != "ANY" && trig != "SCHEDULED" && reqTrig != "ANY" && trig != reqTrig) {
            return false
        }
        return true
    }
}
