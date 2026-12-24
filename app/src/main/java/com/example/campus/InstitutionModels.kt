package com.example.campus

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.SecureRandom
import java.util.Calendar
import java.util.Locale

enum class InstitutionType(
    val code: String,
    val labelEn: String,
    val labelBn: String
) {
    SCHOOL("SCHOOL", "School", "স্কুল"),
    COLLEGE("COLLEGE", "College", "কলেজ"),
    MADRASA("MADRASA", "Madrasa", "মাদ্রাসা"),
    COACHING("COACHING", "Coaching Center", "কোচিং সেন্টার"),
    UNIVERSITY("UNIVERSITY", "University", "বিশ্ববিদ্যালয়"),
    OTHER("OTHER", "Other Institution", "অন্যান্য প্রতিষ্ঠান");

    companion object {
        fun fromCode(raw: String?): InstitutionType {
            return entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: SCHOOL
        }
    }
}

enum class CampusRole(val code: String) {
    NONE("NONE"),
    INSTITUTION_ADMIN("INSTITUTION_ADMIN"),
    TEACHER("TEACHER"),
    STUDENT("STUDENT");

    val isStaff: Boolean
        get() = this == INSTITUTION_ADMIN || this == TEACHER

    companion object {
        fun fromCode(raw: String?): CampusRole {
            return entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: NONE
        }
    }
}

enum class NoticePriority(val code: String, val labelEn: String) {
    NORMAL("NORMAL", "Notice"),
    EXAM("EXAM", "Exam Alert"),
    URGENT("URGENT", "Urgent");

    companion object {
        fun fromCode(raw: String?): NoticePriority {
            return entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: NORMAL
        }
    }
}

enum class ExceptionStatus(val code: String) {
    PENDING("PENDING"),
    APPROVED("APPROVED"),
    REJECTED("REJECTED");

    companion object {
        fun fromCode(raw: String?): ExceptionStatus {
            return entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: PENDING
        }
    }
}

@Keep
@IgnoreExtraProperties
data class InstitutionDoc(
    val instId: String = "",
    val name: String = "",
    val type: String = InstitutionType.SCHOOL.code,
    val city: String = "",
    val joinCode: String = "",
    val teacherInviteCode: String = "",
    val adminUid: String = "",
    val adminName: String = "",
    val staffUids: List<String> = emptyList(),
    val studentCount: Int = 0,
    val protectionLocked: Boolean = true,
    val adultBlockForced: Boolean = true,
    val reelsBlockForced: Boolean = true,
    val youtubeStudyForced: Boolean = false,
    val examLockActive: Boolean = false,
    val examLockUntilMillis: Long = 0L,
    val examLockLabel: String = "",
    val classScheduleEnabled: Boolean = false,
    val classStartMinute: Int = 9 * 60,
    val classEndMinute: Int = 14 * 60,
    val classActiveDays: List<Int> = listOf(1, 2, 3, 4, 5), // Calendar.SUNDAY=1..SATURDAY=7
    val dailyLimitMinutes: Int = 0,
    val blockedDomains: List<String> = emptyList(),
    val allowedYouTubeChannels: List<String> = emptyList(),
    val blockedAppPackages: List<String> = emptyList(),
    val noticeTitle: String = "",
    val noticeMessage: String = "",
    val noticeUpdatedAtMillis: Long = 0L,
    val extendedPolicies: Map<String, Any> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InstitutionCodeDoc(
    val code: String = "",
    val instId: String = "",
    val instName: String = "",
    val instType: String = InstitutionType.SCHOOL.code,
    val role: String = CampusRole.STUDENT.code,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InstitutionClassDoc(
    val classId: String = "",
    val instId: String = "",
    val name: String = "",
    val classCode: String = "",
    val adminUid: String = "",
    val teacherUid: String = "",
    val teacherName: String = "",
    val staffUids: List<String> = emptyList(),
    val overrideExamLockActive: Boolean = false,
    val overrideExamLockUntilMillis: Long = 0L,
    val overrideScheduleEnabled: Boolean = false,
    val overrideStartMinute: Int = 9 * 60,
    val overrideEndMinute: Int = 14 * 60,
    val overrideBlockedDomains: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InstitutionStudentDoc(
    val studentUid: String = "",
    val instId: String = "",
    val adminUid: String = "",
    val staffUids: List<String> = emptyList(),
    val classId: String = "",
    val className: String = "General",
    val studentName: String = "",
    val rollNumber: String = "",
    val guardianConsentGiven: Boolean = false,
    val status: String = "ACTIVE", // ACTIVE, SUSPENDED, LEFT
    val todayScreenMinutes: Int = 0,
    val blockedAttempts: Int = 0,
    val accessibilityEnabled: Boolean = false,
    val lastSyncAtMillis: Long = 0L,
    val individualPaused: Boolean = false,
    val approvedExceptionUntilMillis: Long = 0L,
    val studentNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InstitutionNoticeDoc(
    val noticeId: String = "",
    val instId: String = "",
    val adminUid: String = "",
    val staffUids: List<String> = emptyList(),
    val title: String = "",
    val body: String = "",
    val targetClassId: String = "",
    val priority: String = NoticePriority.NORMAL.code,
    val authorUid: String = "",
    val authorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InstitutionExceptionDoc(
    val exceptionId: String = "",
    val instId: String = "",
    val adminUid: String = "",
    val staffUids: List<String> = emptyList(),
    val studentUid: String = "",
    val studentName: String = "",
    val rollNumber: String = "",
    val classId: String = "",
    val reason: String = "",
    val requestedMinutes: Int = 15,
    val status: String = ExceptionStatus.PENDING.code,
    val reviewedByUid: String = "",
    val reviewedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class EffectiveCampusPolicy(
    val instId: String = "",
    val instName: String = "",
    val instType: String = InstitutionType.SCHOOL.code,
    val classId: String = "",
    val className: String = "",
    val protectionLocked: Boolean = false,
    val adultBlockForced: Boolean = false,
    val reelsBlockForced: Boolean = false,
    val youtubeStudyForced: Boolean = false,
    val examLockActive: Boolean = false,
    val examLockUntilMillis: Long = 0L,
    val examLockLabel: String = "",
    val scheduleEnabled: Boolean = false,
    val scheduleStartMinute: Int = 9 * 60,
    val scheduleEndMinute: Int = 14 * 60,
    val scheduleDays: Set<Int> = setOf(1, 2, 3, 4, 5),
    val dailyLimitMinutes: Int = 0,
    val blockedDomains: Set<String> = emptySet(),
    val blockedAppPackages: Set<String> = emptySet(),
    val allowedYouTubeChannels: Set<String> = emptySet(),
    val individualPaused: Boolean = false,
    val approvedExceptionUntilMillis: Long = 0L,
    val noticeTitle: String = "",
    val noticeMessage: String = "",
    val extendedPolicies: CampusExtendedPolicies = CampusExtendedPolicies()
)

/**
 * Full Attar Prohori feature policy controllable from Campus Control.
 * Phone-only hardware features ([smartAlarmForced], [soldierPrayerForced]) are enforced
 * exclusively on handheld phones and hidden from wide tablet/desktop layouts.
 */
data class CampusExtendedPolicies(
    val dnsGuardForced: Boolean = false,
    val dnsPreset: String = "ADGUARD_FAMILY",
    val nightCurfewForced: Boolean = false,
    val focusModeForced: Boolean = false,
    val studyTargetMinutes: Int = 0,
    val mindfulLoopForced: Boolean = false,
    val focusDigestForced: Boolean = false,
    val strictAntiUninstallForced: Boolean = false,
    val strictSplitFloatingForced: Boolean = false,
    val offlineShieldForced: Boolean = false,
    val readingRoomEnabled: Boolean = true,
    val hopeCenterEnabled: Boolean = true,
    val apicInsightsEnabled: Boolean = true,
    // Phone-only hardware/mobile features
    val smartAlarmForced: Boolean = false,
    val soldierPrayerForced: Boolean = false
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "dnsGuardForced" to dnsGuardForced,
        "dnsPreset" to dnsPreset.ifBlank { "ADGUARD_FAMILY" },
        "nightCurfewForced" to nightCurfewForced,
        "focusModeForced" to focusModeForced,
        "studyTargetMinutes" to studyTargetMinutes.coerceIn(0, 480),
        "mindfulLoopForced" to mindfulLoopForced,
        "focusDigestForced" to focusDigestForced,
        "strictAntiUninstallForced" to strictAntiUninstallForced,
        "strictSplitFloatingForced" to strictSplitFloatingForced,
        "offlineShieldForced" to offlineShieldForced,
        "readingRoomEnabled" to readingRoomEnabled,
        "hopeCenterEnabled" to hopeCenterEnabled,
        "apicInsightsEnabled" to apicInsightsEnabled,
        "smartAlarmForced" to smartAlarmForced,
        "soldierPrayerForced" to soldierPrayerForced
    )

    fun toJsonString(): String {
        return org.json.JSONObject().apply {
            put("dnsGuardForced", dnsGuardForced)
            put("dnsPreset", dnsPreset.ifBlank { "ADGUARD_FAMILY" })
            put("nightCurfewForced", nightCurfewForced)
            put("focusModeForced", focusModeForced)
            put("studyTargetMinutes", studyTargetMinutes.coerceIn(0, 480))
            put("mindfulLoopForced", mindfulLoopForced)
            put("focusDigestForced", focusDigestForced)
            put("strictAntiUninstallForced", strictAntiUninstallForced)
            put("strictSplitFloatingForced", strictSplitFloatingForced)
            put("offlineShieldForced", offlineShieldForced)
            put("readingRoomEnabled", readingRoomEnabled)
            put("hopeCenterEnabled", hopeCenterEnabled)
            put("apicInsightsEnabled", apicInsightsEnabled)
            put("smartAlarmForced", smartAlarmForced)
            put("soldierPrayerForced", soldierPrayerForced)
        }.toString()
    }

    companion object {
        val VALID_DNS_PRESETS = listOf(
            "ADGUARD_FAMILY" to "AdGuard Family",
            "CLOUDFLARE_FAMILY" to "Cloudflare Family",
            "OPENDNS_FAMILY" to "OpenDNS Family",
            "CLEANBROWSING_FAMILY" to "CleanBrowsing"
        )

        fun fromMap(raw: Map<String, Any>?): CampusExtendedPolicies {
            if (raw.isNullOrEmpty()) return CampusExtendedPolicies()
            fun b(key: String, def: Boolean) = (raw[key] as? Boolean) ?: def
            fun i(key: String, def: Int) = (raw[key] as? Number)?.toInt() ?: def
            fun s(key: String, def: String) = (raw[key] as? String)?.takeIf { it.isNotBlank() } ?: def
            val preset = s("dnsPreset", "ADGUARD_FAMILY")
            val validPreset = if (VALID_DNS_PRESETS.any { it.first == preset }) preset else "ADGUARD_FAMILY"
            return CampusExtendedPolicies(
                dnsGuardForced = b("dnsGuardForced", false),
                dnsPreset = validPreset,
                nightCurfewForced = b("nightCurfewForced", false),
                focusModeForced = b("focusModeForced", false),
                studyTargetMinutes = i("studyTargetMinutes", 0).coerceIn(0, 480),
                mindfulLoopForced = b("mindfulLoopForced", false),
                focusDigestForced = b("focusDigestForced", false),
                strictAntiUninstallForced = b("strictAntiUninstallForced", false),
                strictSplitFloatingForced = b("strictSplitFloatingForced", false),
                offlineShieldForced = b("offlineShieldForced", false),
                readingRoomEnabled = b("readingRoomEnabled", true),
                hopeCenterEnabled = b("hopeCenterEnabled", true),
                apicInsightsEnabled = b("apicInsightsEnabled", true),
                smartAlarmForced = b("smartAlarmForced", false),
                soldierPrayerForced = b("soldierPrayerForced", false)
            )
        }

        fun fromJsonString(raw: String?): CampusExtendedPolicies {
            if (raw.isNullOrBlank()) return CampusExtendedPolicies()
            return try {
                val obj = org.json.JSONObject(raw)
                val map = buildMap<String, Any> {
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        put(k, obj.get(k))
                    }
                }
                fromMap(map)
            } catch (_: Throwable) {
                CampusExtendedPolicies()
            }
        }
    }
}

data class CampusModuleEntry(
    val route: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val isPhoneOnly: Boolean = false
)

object CampusControlRegistry {
    val ALL_MODULES: List<CampusModuleEntry> = listOf(
        // Protection & Web
        CampusModuleEntry("protection", "Protection & DNS Guard", "Adult filter, Safe Web & Reels guard", "Protection"),
        CampusModuleEntry("app_block", "App Block", "Block distracting & gaming apps", "Protection"),
        CampusModuleEntry("offline_shield", "Offline Shield Suite", "Local VPN DNS, Detox Veil & Posture", "Protection"),
        CampusModuleEntry("activation_guide", "7-Step Activation", "Accessibility, DNS & setup checks", "Protection"),
        // Focus & Study
        CampusModuleEntry("focus_mode", "Focus Sanctuary", "Deep focus sessions & soundscapes", "Study & Focus"),
        CampusModuleEntry("study_lock", "Study Lock", "Daily target, exam countdown & plan", "Study & Focus"),
        CampusModuleEntry("youtube_study", "YouTube Study Mode", "Academic channels & Shorts blocker", "Study & Focus"),
        CampusModuleEntry("night_curfew", "Night Curfew Lock", "Communication-only bedtime curfew", "Study & Focus"),
        CampusModuleEntry("mindful_loop", "Impulse Control (SIC)", "Stop mindless pickups & loops", "Study & Focus"),
        // Intelligence & Community
        CampusModuleEntry("apic_dashboard", "APIC Intelligence", "Focus & distraction analytics", "Insights & Care"),
        CampusModuleEntry("ap_hif_hub", "AP-HIF Lab", "Adaptive habit friction engine", "Insights & Care"),
        CampusModuleEntry("hope_center", "Hope & Motivation", "Daily reminders & reflection feed", "Insights & Care"),
        CampusModuleEntry("usage_report", "Usage Report", "Daily screen time & block metrics", "Insights & Care"),
        CampusModuleEntry("weekly_report", "Weekly Report", "Trend summary & progress", "Insights & Care"),
        CampusModuleEntry("schedule", "App Schedule", "Timed daily app rules", "Insights & Care"),
        CampusModuleEntry("parental_control", "Parent & Kids Control", "Family safety pairing & PIN", "Insights & Care"),
        CampusModuleEntry("sacred_tools", "Sacred Tools", "Tasbih, Khatam & quiet hours", "Insights & Care"),
        CampusModuleEntry("settings", "Settings & Sync", "Theme, backup & cloud account", "Insights & Care"),
        // Phone-Only Mobile Modules (hidden on wide desktop/tablet layouts)
        CampusModuleEntry("alarm", "Smart Math / QR Alarm", "Morning wake-up challenge", "Phone Only", isPhoneOnly = true),
        CampusModuleEntry("soldier", "SOLDIER Prayer Guard", "1–365 day strict prayer lock", "Phone Only", isPhoneOnly = true),
        CampusModuleEntry("prayer_silence", "Prayer Silence (DND)", "Auto-silent during waqt", "Phone Only", isPhoneOnly = true)
    )

    fun modulesForFormFactor(isWideDesktopOrTablet: Boolean): List<CampusModuleEntry> {
        return if (isWideDesktopOrTablet) {
            ALL_MODULES.filterNot { it.isPhoneOnly }
        } else {
            ALL_MODULES
        }
    }
}

data class CampusComplianceSummary(
    val totalStudents: Int = 0,
    val activeStudents: Int = 0,
    val onlineTodayCount: Int = 0,
    val shieldHealthyCount: Int = 0,
    val shieldHealthyPercent: Int = 0,
    val pausedCount: Int = 0,
    val pendingExceptionsCount: Int = 0,
    val totalBlockedAttempts: Int = 0,
    val averageScreenMinutes: Int = 0
)

data class AppPreset(
    val packageName: String,
    val displayName: String,
    val category: String
)

object InstitutionPolicyEngine {

    private val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val secureRandom = SecureRandom()

    val MAX_STAFF_UIDS = 40
    val MAX_BLOCKED_DOMAINS = 50
    val MAX_BLOCKED_PACKAGES = 40
    val MAX_ALLOWED_YOUTUBE_CHANNELS = 30

    /** Common distraction & gaming apps schools/colleges can toggle in one tap. */
    val CAMPUS_BLOCK_APP_PRESETS: List<AppPreset> = listOf(
        AppPreset("com.zhiliaoapp.musically", "TikTok", "Social"),
        AppPreset("com.ss.android.ugc.trill", "TikTok Lite", "Social"),
        AppPreset("com.instagram.android", "Instagram", "Social"),
        AppPreset("com.facebook.katana", "Facebook", "Social"),
        AppPreset("com.facebook.lite", "Facebook Lite", "Social"),
        AppPreset("com.snapchat.android", "Snapchat", "Social"),
        AppPreset("com.twitter.android", "X / Twitter", "Social"),
        AppPreset("com.dts.freefireth", "Free Fire", "Games"),
        AppPreset("com.dts.freefiremax", "Free Fire MAX", "Games"),
        AppPreset("com.tencent.ig", "PUBG Mobile", "Games"),
        AppPreset("com.activision.callofduty.shooter", "Call of Duty", "Games"),
        AppPreset("com.supercell.clashofclans", "Clash of Clans", "Games"),
        AppPreset("com.roblox.client", "Roblox", "Games"),
        AppPreset("com.netflix.mediaclient", "Netflix", "Video"),
        AppPreset("com.google.android.youtube", "YouTube", "Video")
    )

    val WEEKDAY_LABELS_SHORT: List<Pair<Int, String>> = listOf(
        Calendar.SUNDAY to "Sun",
        Calendar.MONDAY to "Mon",
        Calendar.TUESDAY to "Tue",
        Calendar.WEDNESDAY to "Wed",
        Calendar.THURSDAY to "Thu",
        Calendar.FRIDAY to "Fri",
        Calendar.SATURDAY to "Sat"
    )

    /** Standard Bangladesh school/college default week: Sun–Thu (Fri-Sat weekend). */
    val DEFAULT_SCHOOL_DAYS_BD: List<Int> = listOf(
        Calendar.SUNDAY,
        Calendar.MONDAY,
        Calendar.TUESDAY,
        Calendar.WEDNESDAY,
        Calendar.THURSDAY
    )

    fun generateCode(prefix: String, randomSuffixLength: Int = 5): String {
        val cleanPrefix = prefix.uppercase(Locale.US).filter { it in 'A'..'Z' || it in '0'..'9' }.take(4)
        val suffix = buildString(randomSuffixLength) {
            repeat(randomSuffixLength) {
                append(CODE_ALPHABET[secureRandom.nextInt(CODE_ALPHABET.length)])
            }
        }
        return "$cleanPrefix$suffix"
    }

    fun normalizeCode(raw: String): String {
        return raw.trim().uppercase(Locale.US).filter { it in 'A'..'Z' || it in '0'..'9' }.take(12)
    }

    fun isValidCode(code: String): Boolean {
        val c = normalizeCode(code)
        return c.length in 6..12 && c.all { it in 'A'..'Z' || it in '0'..'9' }
    }

    fun sanitizeDomain(raw: String): String {
        var cleaned = raw.trim().lowercase(Locale.US)
        cleaned = cleaned.removePrefix("https://").removePrefix("http://").removePrefix("www.")
        cleaned = cleaned.substringBefore('/').substringBefore('?').substringBefore('#').trim()
        return cleaned.take(80)
    }

    fun isValidDomain(raw: String): Boolean {
        val d = sanitizeDomain(raw)
        return d.length in 4..80 && d.contains('.') && !d.contains(' ')
    }

    fun sanitizePackageName(raw: String): String {
        return raw.trim().lowercase(Locale.US).take(120)
    }

    fun isValidPackageName(raw: String): Boolean {
        val p = sanitizePackageName(raw)
        return p.length in 5..120 && p.contains('.') && p.all { it in 'a'..'z' || it in '0'..'9' || it == '.' || it == '_' }
    }

    fun mergeEffectivePolicy(
        institution: InstitutionDoc,
        classDoc: InstitutionClassDoc?,
        studentDoc: InstitutionStudentDoc?
    ): EffectiveCampusPolicy {
        val classExamActive = classDoc != null && classDoc.overrideExamLockActive
        val effectiveExamActive = institution.examLockActive || classExamActive
        val effectiveExamUntil = when {
            institution.examLockActive && classExamActive -> maxOf(institution.examLockUntilMillis, classDoc.overrideExamLockUntilMillis)
            classExamActive -> classDoc.overrideExamLockUntilMillis
            else -> institution.examLockUntilMillis
        }
        val effectiveExamLabel = when {
            institution.examLockLabel.isNotBlank() -> institution.examLockLabel
            classExamActive && classDoc != null -> "Class Exam Lock (${classDoc.name})"
            else -> "Exam Focus Lock"
        }

        val useClassSchedule = classDoc != null && classDoc.overrideScheduleEnabled
        val scheduleEnabled = institution.classScheduleEnabled || useClassSchedule
        val startMin = if (useClassSchedule) classDoc.overrideStartMinute else institution.classStartMinute
        val endMin = if (useClassSchedule) classDoc.overrideEndMinute else institution.classEndMinute

        val mergedDomains = buildSet {
            institution.blockedDomains.forEach { if (isValidDomain(it)) add(sanitizeDomain(it)) }
            classDoc?.overrideBlockedDomains?.forEach { if (isValidDomain(it)) add(sanitizeDomain(it)) }
        }

        return EffectiveCampusPolicy(
            instId = institution.instId,
            instName = institution.name,
            instType = institution.type,
            classId = classDoc?.classId ?: studentDoc?.classId.orEmpty(),
            className = classDoc?.name ?: studentDoc?.className.orEmpty(),
            protectionLocked = institution.protectionLocked,
            adultBlockForced = institution.adultBlockForced,
            reelsBlockForced = institution.reelsBlockForced,
            youtubeStudyForced = institution.youtubeStudyForced,
            examLockActive = effectiveExamActive,
            examLockUntilMillis = effectiveExamUntil,
            examLockLabel = effectiveExamLabel,
            scheduleEnabled = scheduleEnabled,
            scheduleStartMinute = startMin.coerceIn(0, 1439),
            scheduleEndMinute = endMin.coerceIn(0, 1439),
            scheduleDays = institution.classActiveDays.filter { it in 1..7 }.toSet().ifEmpty { DEFAULT_SCHOOL_DAYS_BD.toSet() },
            dailyLimitMinutes = institution.dailyLimitMinutes.coerceIn(0, 720),
            blockedDomains = mergedDomains,
            blockedAppPackages = institution.blockedAppPackages.map { sanitizePackageName(it) }.filter { it.isNotBlank() }.toSet(),
            allowedYouTubeChannels = institution.allowedYouTubeChannels.map { it.trim() }.filter { it.isNotBlank() }.toSet(),
            individualPaused = studentDoc?.individualPaused == true,
            approvedExceptionUntilMillis = studentDoc?.approvedExceptionUntilMillis ?: 0L,
            noticeTitle = institution.noticeTitle,
            noticeMessage = institution.noticeMessage,
            extendedPolicies = CampusExtendedPolicies.fromMap(institution.extendedPolicies)
        )
    }

    fun isExamLockActiveNow(
        examLockActive: Boolean,
        examLockUntilMillis: Long,
        nowMillis: Long
    ): Boolean {
        if (!examLockActive) return false
        return examLockUntilMillis == 0L || examLockUntilMillis > nowMillis
    }

    fun isApprovedExceptionActive(
        approvedExceptionUntilMillis: Long,
        nowMillis: Long
    ): Boolean {
        return approvedExceptionUntilMillis > nowMillis
    }

    fun isWithinClassSchedule(
        enabled: Boolean,
        startMinute: Int,
        endMinute: Int,
        activeDays: Set<Int>,
        dayOfWeek: Int,
        minuteOfDay: Int
    ): Boolean {
        if (!enabled) return false
        val days = if (activeDays.isEmpty()) DEFAULT_SCHOOL_DAYS_BD.toSet() else activeDays
        if (dayOfWeek !in days) return false
        val start = startMinute.coerceIn(0, 1439)
        val end = endMinute.coerceIn(0, 1439)
        val now = minuteOfDay.coerceIn(0, 1439)
        if (start == end) return false
        return if (start < end) {
            now in start until end
        } else {
            now >= start || now < end
        }
    }

    /**
     * Returns human-readable lock reason if [pkg] must be blocked right now under Campus Policy,
     * or null when allowed. Always exempts emergency/dialer/contacts/SMS/own app/exempt packages.
     */
    fun evaluateCampusLockReason(
        pkg: String,
        policy: EffectiveCampusPolicy,
        todayNonCommScreenMinutes: Int,
        nowMillis: Long,
        dayOfWeek: Int,
        minuteOfDay: Int,
        alwaysExemptPackages: Set<String>
    ): String? {
        if (policy.instId.isBlank()) return null
        if (pkg in alwaysExemptPackages) return null
        // Approved student leave / emergency pass temporarily relaxes pause/schedule/exam/app limits
        // (adult & safety web shields remain active separately).
        if (isApprovedExceptionActive(policy.approvedExceptionUntilMillis, nowMillis)) {
            return null
        }

        val instLabel = policy.instName.ifBlank { "Your Institution" }

        if (policy.individualPaused) {
            return "Paused by $instLabel administrator. Phone calls & emergency services stay open."
        }

        if (isExamLockActiveNow(policy.examLockActive, policy.examLockUntilMillis, nowMillis)) {
            val label = policy.examLockLabel.ifBlank { "Exam Lock" }
            val remainStr = if (policy.examLockUntilMillis > nowMillis) {
                val mins = ((policy.examLockUntilMillis - nowMillis + 59_999L) / 60_000L).coerceAtLeast(1L)
                " (${formatDurationShort(mins.toInt())} left)"
            } else {
                ""
            }
            return "$label active by $instLabel$remainStr. Only emergency calls & messages remain open."
        }

        if (isWithinClassSchedule(
                enabled = policy.scheduleEnabled,
                startMinute = policy.scheduleStartMinute,
                endMinute = policy.scheduleEndMinute,
                activeDays = policy.scheduleDays,
                dayOfWeek = dayOfWeek,
                minuteOfDay = minuteOfDay
            )
        ) {
            val startStr = formatMinutesOfDay(policy.scheduleStartMinute)
            val endStr = formatMinutesOfDay(policy.scheduleEndMinute)
            return "Class Hours Mode ($startStr – $endStr) managed by $instLabel. Distracting apps are paused."
        }

        if (pkg.lowercase(Locale.US) in policy.blockedAppPackages) {
            return "Restricted on campus by $instLabel policy."
        }

        if (policy.dailyLimitMinutes > 0 && todayNonCommScreenMinutes >= policy.dailyLimitMinutes) {
            return "Daily campus screen-time limit (${policy.dailyLimitMinutes}m) reached ($todayNonCommScreenMinutes m used)."
        }

        return null
    }

    fun computeComplianceSummary(
        students: List<InstitutionStudentDoc>,
        pendingExceptions: List<InstitutionExceptionDoc>,
        nowMillis: Long
    ): CampusComplianceSummary {
        if (students.isEmpty()) {
            return CampusComplianceSummary(
                pendingExceptionsCount = pendingExceptions.count { it.status == ExceptionStatus.PENDING.code }
            )
        }
        val active = students.filter { it.status != "LEFT" }
        val dayMs = 24L * 60L * 60L * 1000L
        val onlineToday = active.count { it.lastSyncAtMillis > 0L && (nowMillis - it.lastSyncAtMillis) <= dayMs }
        val healthy = active.count { it.accessibilityEnabled }
        val paused = active.count { it.individualPaused }
        val blockedSum = active.sumOf { it.blockedAttempts.coerceAtLeast(0) }
        val avgScreen = if (active.isNotEmpty()) {
            active.sumOf { it.todayScreenMinutes.coerceAtLeast(0) } / active.size
        } else 0
        val healthyPct = if (active.isNotEmpty()) ((healthy * 100) / active.size) else 0
        return CampusComplianceSummary(
            totalStudents = students.size,
            activeStudents = active.size,
            onlineTodayCount = onlineToday,
            shieldHealthyCount = healthy,
            shieldHealthyPercent = healthyPct,
            pausedCount = paused,
            pendingExceptionsCount = pendingExceptions.count { it.status == ExceptionStatus.PENDING.code },
            totalBlockedAttempts = blockedSum,
            averageScreenMinutes = avgScreen
        )
    }

    fun formatMinutesOfDay(minuteOfDay: Int): String {
        val m = minuteOfDay.coerceIn(0, 1439)
        val hour24 = m / 60
        val min = m % 60
        val amPm = if (hour24 >= 12) "PM" else "AM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour12Safe(hour24)
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, min, amPm)
    }

    private fun hour12Safe(hour24: Int): Int = if (hour24 == 0) 12 else hour24

    fun formatDurationShort(totalMinutes: Int): String {
        val m = totalMinutes.coerceAtLeast(0)
        val h = m / 60
        val rem = m % 60
        return when {
            h > 0 && rem > 0 -> "${h}h ${rem}m"
            h > 0 -> "${h}h"
            else -> "${rem}m"
        }
    }

    fun formatDaysSummary(days: Collection<Int>): String {
        val sorted = days.filter { it in 1..7 }.distinct().sorted()
        if (sorted.size == 7) return "Every day"
        if (sorted.isEmpty()) return "None"
        return WEEKDAY_LABELS_SHORT.filter { it.first in sorted }.joinToString(", ") { it.second }
    }

    fun canStudentLeave(policy: EffectiveCampusPolicy, nowMillis: Long): Boolean {
        if (policy.protectionLocked) return false
        if (isExamLockActiveNow(policy.examLockActive, policy.examLockUntilMillis, nowMillis)) return false
        return true
    }

    fun serializeIntSet(values: Set<Int>): String = values.filter { it in 1..7 }.sorted().joinToString(",")

    fun parseIntSet(raw: String?): Set<Int> {
        if (raw.isNullOrBlank()) return DEFAULT_SCHOOL_DAYS_BD.toSet()
        return raw.split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.toSet()
            .ifEmpty { DEFAULT_SCHOOL_DAYS_BD.toSet() }
    }
}
