package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.engine.AdultFilterEngine
import com.example.engine.FeatureLockKeys
import com.example.engine.StrictLockPolicyEngine
import com.example.soldier.PrayerMadhab
import com.example.soldier.PrayerTimeEngine
import com.example.soldier.PrayerWaqt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.guardDataStore by preferencesDataStore(name = "hikmatix_guard_prefs")

data class StudyLogEntry(
    val id: Long,
    val dateKey: String,
    val timestampMillis: Long,
    val durationSeconds: Int,
    val subject: String,
    val source: String
)

data class GuardSettingsState(
    val protectionEnabled: Boolean = true,
    val blockAllAdultWebsites: Boolean = true,
    val adultBlurEnabled: Boolean = true,
    val visualDetectionEnabled: Boolean = true,
    val antiTamperEnabled: Boolean = true,
    val customFilterFiveHourLock: Boolean = false,
    val focusSessionEndMillis: Long = 0L,
    val focusSessionLabel: String = "",
    val language: String = "en",
    val dailyChallengeDateKey: String = "",
    val dailyChallengeStreak: Int = 0,
    // Smart Study Lock & Log settings
    val studyLockEnabled: Boolean = false,
    val studyDailyTargetMinutes: Int = 60,
    val studyScheduleAllDay: Boolean = true,
    val studyWindowStartMinute: Int = 18 * 60,
    val studyWindowEndMinute: Int = 22 * 60,
    val studyBlockAllNonCommApps: Boolean = true,
    val todayStudyDateKey: String = "",
    val todayStudySeconds: Int = 0,
    val totalStudySecondsAllTime: Int = 0,
    val allowedCommPackages: Set<String> = AdultFilterEngine.defaultCommunicationPackages,
    val studyLogs: List<StudyLogEntry> = emptyList(),
    // Admin-synced entitlement & global rules
    val isPremium: Boolean = false,
    val subscriptionTier: String = "FREE",
    val subscriptionExpiresAtMillis: Long = 0L,
    val accountSuspended: Boolean = false,
    val activeLicenseCode: String = "",
    val globalBlockedDomains: Set<String> = emptySet(),
    val globalBlockedKeywords: Set<String> = emptySet(),
    val globalNoticeTitle: String = "",
    val globalNoticeMessage: String = "",
    val globalNoticeActive: Boolean = false,
    val dismissedNoticeSignature: String = "",
    val monthlyPriceBdt: Int = 0,
    val yearlyPriceBdt: Int = 0,
    val lifetimePriceBdt: Int = 0,
    val bkashNumber: String = "",
    val nagadNumber: String = "",
    val supportContact: String = "yeaminunstoppable@gmail.com",
    // Persistent Wake-Up Verification State (survives app kill & reboot until QR verification finishes)
    val pendingWakeUpAlarmId: Int = -1,
    val pendingWakeUpStage: String = WAKEUP_STAGE_NONE,
    val pendingWakeUpIsTestRing: Boolean = false,
    val pendingWakeUpSoundId: String = "dawn_chime",
    val pendingWakeUpCustomUri: String = "",
    // SOLDIER Prayer-First Accountability & 1-Year Madhab Timetable
    val soldierEnabled: Boolean = false,
    val soldierActivatedAtMillis: Long = 0L,
    val soldierLocationMode: String = "MANUAL",
    val soldierCity: String = "Dhaka",
    val soldierCountry: String = "Bangladesh",
    val soldierCountryCode: String = "BD",
    val soldierLatitude: Double = 23.8103,
    val soldierLongitude: Double = 90.4125,
    val soldierTimezoneId: String = "Asia/Dhaka",
    val soldierMethodId: Int = 1,
    val soldierMadhab: String = PrayerMadhab.HANAFI.name,
    val soldierScheduleYear: Int = 0,
    val soldierScheduleSource: String = "",
    val soldierLastSyncMillis: Long = 0L,
    val soldierCompletedDateKey: String = "",
    val soldierCompletedPrayers: Set<String> = emptySet(),
    val soldierPrevDateKey: String = "",
    val soldierPrevIshaCompleted: Boolean = false,
    // v5.1 SOLDIER Custom Timer & Daily Schedule Lock (offline-enforced)
    val soldierCustomLockMode: String = "PRAYER",
    val soldierCustomTimerEndMillis: Long = 0L,
    val soldierCustomTimerLabel: String = "",
    val soldierScheduleEnabled: Boolean = false,
    val soldierScheduleStartMinute: Int = 21 * 60,
    val soldierScheduleEndMinute: Int = 23 * 60,
    val soldierScheduleActiveDays: Set<String> = setOf("1", "2", "3", "4", "5", "6", "7"),
    // v5.2 SOLDIER Unbreakable Strict Mode Lock (1..365 days; cannot disable until expiry)
    val soldierStrictLockedUntilMillis: Long = 0L,
    val soldierStrictSelectedDays: Int = 7,
    // v5.1 Admin Motivation Popup local read/dismiss tracking
    val dismissedMotivationIds: Set<String> = emptySet(),
    // v2.0 Profile, Onboarding & Country/Class Cohort
    val religion: String = AppReligion.ISLAM.name,
    val countryCode: String = "BD",
    val countryName: String = "Bangladesh",
    val studyGroup: String = "General Focus",
    val onboardingCompleted: Boolean = false,
    // v2.0 Unbreakable Study Lock Plan (7-Day / Monthly / Yearly)
    val studyPlanTier: String = StudyPlanTier.NONE.name,
    val studyPlanLockedUntilMillis: Long = 0L,
    // v2.0 Night Curfew (Communication-Only)
    val nightCurfewEnabled: Boolean = false,
    val nightCurfewStartMinute: Int = 22 * 60 + 30,
    val nightCurfewEndMinute: Int = 5 * 60 + 30,
    // v2.0 YouTube Study Mode
    val youtubeStudyModeEnabled: Boolean = false,
    val youtubeBlockShorts: Boolean = true,
    val youtubeAllowedChannels: Set<String> = CountryStudyCatalog.defaultAcademicYouTubeChannels,
    // v2.5 Dedicated Reels & Shorts Blocker
    val reelsBlockEnabled: Boolean = false,
    // v2.1 Dedicated Parental Control (Parent vs Child Modes)
    val parentalRole: String = "NONE",
    val parentalPinHash: String = "",
    val parentalPinSalt: String = "",
    val linkedParentUid: String = "",
    val linkedParentName: String = "",
    val childPairingCode: String = "",
    val childProtectionLocked: Boolean = false,
    val childForcedShield: Boolean = false,
    val childForcedReelsBlock: Boolean = false,
    val childForcedYouTubeStudy: Boolean = false,
    val childInstantLocked: Boolean = false,
    val childDailyLimitMinutes: Int = 0,
    val childBedtimeEnabled: Boolean = false,
    val childBedtimeStartMinute: Int = 21 * 60 + 30,
    val childBedtimeEndMinute: Int = 6 * 60,
    val childBlockedDomains: Set<String> = emptySet(),
    // v3.0 Setup Guide, Clean Streak & Notification Batching Digest
    val activationGuideCompleted: Boolean = false,
    val cleanStreakDays: Int = 0,
    val cleanStreakLastDateKey: String = "",
    val focusDigestPending: Boolean = false,
    // v4.0 Multi-Day Strict Mode & Per-Feature Time-Locks
    val strictModeUnlockAtMillis: Long = 0L,
    val strictBlockUninstall: Boolean = false,
    val strictBlockSplitScreen: Boolean = false,
    val strictBlockFloatingWindow: Boolean = false,
    val strictLockPrivateDns: Boolean = false,
    val featureLockUntilMillis: Map<String, Long> = emptyMap(),
    // v4.0 Website Allowlist Mode ("Only allow these" vs "Block these")
    val websiteFilterMode: String = AdultFilterEngine.WebsiteFilterMode.BLOCKLIST.name,
    val allowedWebsites: Set<String> = emptySet(),
    // v4.0 Per-Platform Reels Toggles
    val reelsBlockInstagram: Boolean = false,
    val reelsBlockFacebook: Boolean = false,
    val reelsBlockYoutubeShorts: Boolean = false,
    val reelsBlockTikTok: Boolean = false,
    // v4.0 Focus Sanctuary Theme & v4.2 Custom Focus Experience
    val focusThemeId: String = "EMERALD",
    val focusCustomImagePath: String = "",
    val focusCustomAudioUri: String = "",
    val focusCustomAudioName: String = "",
    val focusCustomNote: String = "",
    val focusLockEnabled: Boolean = true,
    val focusSessionDurationMinutes: Int = 25,
    val focusSessionStartWallMillis: Long = 0L,
    val focusSessionStartElapsedMillis: Long = 0L,
    val focusPomodoroEnabled: Boolean = false,
    val focusPomodoroBreakMinutes: Int = 5,
    val focusDailyDateKey: String = "",
    val focusDailyMinutes: Int = 0,
    val focusTotalSessions: Int = 0,
    val focusAntiCheatWarning: String = "",
    val focusMaskedCodename: String = "",
    val focusModeEnabled: Boolean = true,
    val focusLeaderboardEnabled: Boolean = true,
    val focusLeaderboardDifficulty: String = "BALANCED",
    val focusDailyTargetHours: Int = 4,
    val focusChallengeTitle: String = "Daily Deep Study Sprint",
    val focusLeaderboardCustomNames: String = "",
    val visualShieldConfig: com.example.engine.VisualShieldConfig = com.example.engine.VisualShieldConfig(),
    val launchIntroEnabled: Boolean = true,
    // v4.0 Standalone Auto-Silent Prayer Times (DND Scheduler)
    val prayerSilenceEnabled: Boolean = false,
    val prayerSilenceWaqts: Set<String> = DEFAULT_PRAYER_SILENCE_WAQTS,
    val prayerSilenceDurationMin: Int = 25,
    val prayerSilenceStartOffsets: Map<String, Int> = emptyMap(),
    val prayerSilenceWaqtDurations: Map<String, Int> = emptyMap(),
    val prayerSilencePreviousFilter: Int = -1,
    // v4.0 Offline Suite (Local VPN DNS, Detox Veil, Posture Guard, Breathing Friction, Tasbih, Khatam, Sabbath)
    val localVpnEnabled: Boolean = false,
    val localVpnBlockGambling: Boolean = true,
    val localVpnBlockedCount: Int = 0,
    val localVpnLastBlockedDomain: String = "",
    val detoxVeilEnabled: Boolean = false,
    val detoxVeilScheduled: Boolean = false,
    val detoxVeilStartMinute: Int = 22 * 60,
    val detoxVeilEndMinute: Int = 6 * 60,
    val detoxVeilIntensity: Float = 0.45f,
    val postureGuardEnabled: Boolean = false,
    val breathingFrictionEnabled: Boolean = false,
    val tasbihCount: Int = 0,
    val tasbihTarget: Int = 33,
    val tasbihTotalAllTime: Int = 0,
    val khatamPagesRead: Int = 0,
    val khatamTargetDays: Int = 30,
    val sabbathSilentEnabled: Boolean = false,
    val sabbathDayOfWeek: Int = java.util.Calendar.SUNDAY,
    val sabbathStartMinute: Int = 8 * 60,
    val sabbathEndMinute: Int = 20 * 60,
    // v4.1 Mindful Loop Guard (Compulsive Phone-Checking & Mindless Tap Prevention Algorithm)
    val mindfulLoopEnabled: Boolean = false,
    val mindfulLoopSensitivity: String = "BALANCED",
    val mindfulLoopCooldownMinutes: Int = 2,
    val mindfulLoopLateNightBoost: Boolean = true,
    val mindfulLoopDailyPickups: Int = 0,
    val mindfulLoopDailyGhostChecks: Int = 0,
    val mindfulLoopDailyBlockedLoops: Int = 0,
    val mindfulLoopDailyTriggeredLoops: Int = 0,
    val mindfulLoopDailyNoNotifChecks: Int = 0,
    val mindfulLoopDailyMinutesSaved: Int = 0,
    val mindfulLoopDailyPeakRisk: Int = 0,
    val mindfulLoopHourlyHabitHistogram: String = "",
    val mindfulLoopDayKey: String = "",
    val mindfulLoopCooldownUntilMillis: Long = 0L,
    // v5.0 Institutional / Campus Control Mode (Schools, Colleges, Madrasas, Coaching Centers)
    val campusRole: String = "NONE",
    val campusInstId: String = "",
    val campusInstName: String = "",
    val campusInstType: String = "SCHOOL",
    val campusClassId: String = "",
    val campusClassName: String = "",
    val campusRollNumber: String = "",
    val campusProtectionLocked: Boolean = false,
    val campusAdultBlockForced: Boolean = false,
    val campusReelsBlockForced: Boolean = false,
    val campusYoutubeStudyForced: Boolean = false,
    val campusExamLockActive: Boolean = false,
    val campusExamLockUntilMillis: Long = 0L,
    val campusExamLockLabel: String = "",
    val campusScheduleEnabled: Boolean = false,
    val campusScheduleStartMinute: Int = 9 * 60,
    val campusScheduleEndMinute: Int = 14 * 60,
    val campusScheduleDays: Set<Int> = setOf(1, 2, 3, 4, 5),
    val campusDailyLimitMinutes: Int = 0,
    val campusBlockedDomains: Set<String> = emptySet(),
    val campusBlockedPackages: Set<String> = emptySet(),
    val campusIndividualPaused: Boolean = false,
    val campusApprovedExceptionUntilMillis: Long = 0L,
    val campusLastNoticeTitle: String = "",
    val campusLastNoticeMessage: String = "",
    val campusExtendedPoliciesJson: String = "",
    // v5.5 Competitor-Parity Suite (Website Categories, Recurring Block Schedules, Emergency Codes)
    val blockedWebCategories: Set<String> = emptySet(),
    val recurringSchedulesJson: String = "",
    val emergencyCodesJson: String = ""
) {
    fun parsedCampusExtendedPolicies(): com.example.campus.CampusExtendedPolicies =
        com.example.campus.CampusExtendedPolicies.fromJsonString(campusExtendedPoliciesJson)

    fun parsedRecurringSchedules(): List<com.attarprohori.shared.RecurringBlockSchedule> =
        RecurringScheduleCodec.decode(recurringSchedulesJson)

    fun parsedEmergencyCodes(): List<com.example.engine.EmergencyCodeRecord> =
        EmergencyCodeCodec.decode(emergencyCodesJson)

    val expandedBlockedCategoryDomains: Set<String>
        get() = com.attarprohori.shared.WebsiteCategoryCatalog.expandDomainsForCategories(blockedWebCategories)

    val resolvedReligion: AppReligion
        get() = AppReligion.fromCode(religion)

    val isSoldierAllowedForUser: Boolean
        get() = resolvedReligion.supportsSoldierPrayer

    val resolvedStudyPlanTier: StudyPlanTier
        get() = StudyPlanTier.fromCode(studyPlanTier)

    val resolvedWebsiteFilterMode: AdultFilterEngine.WebsiteFilterMode
        get() = AdultFilterEngine.WebsiteFilterMode.fromCode(websiteFilterMode)

    val isChildModeActive: Boolean
        get() = parentalRole == "CHILD"

    val isParentModeActive: Boolean
        get() = parentalRole == "PARENT"

    val hasParentalPin: Boolean
        get() = parentalPinSalt.isNotEmpty() && com.example.parental.ParentalPinHelper.isStoredHashFormat(parentalPinHash)

    val isChildProtectionLocked: Boolean
        get() = isChildModeActive && childProtectionLocked

    val isChildShieldEnforced: Boolean
        get() = isChildModeActive && childForcedShield

    fun isStrictModeActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return StrictLockPolicyEngine.isLocked(strictModeUnlockAtMillis, nowMillis)
    }

    fun isSoldierStrictLocked(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return StrictLockPolicyEngine.isLocked(soldierStrictLockedUntilMillis, nowMillis)
    }

    fun isEffectiveSoldierEnabled(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return soldierEnabled || isSoldierStrictLocked(nowMillis)
    }

    val isCampusStudentActive: Boolean
        get() = campusRole == "STUDENT" && campusInstId.isNotBlank()

    val isCampusProtectionLocked: Boolean
        get() = isCampusStudentActive && campusProtectionLocked

    val isCampusShieldEnforced: Boolean
        get() = isCampusStudentActive && campusAdultBlockForced

    fun isStrictUninstallLocked(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return isChildProtectionLocked || isCampusProtectionLocked || (isStrictModeActive(nowMillis) && strictBlockUninstall)
    }

    fun isStrictSplitScreenLocked(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return isStrictModeActive(nowMillis) && strictBlockSplitScreen
    }

    fun isStrictFloatingWindowLocked(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return isStrictModeActive(nowMillis) && strictBlockFloatingWindow
    }

    fun isStrictPrivateDnsLocked(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return isStrictModeActive(nowMillis) && strictLockPrivateDns
    }

    fun featureLockUntil(featureKey: String): Long = featureLockUntilMillis[featureKey] ?: 0L

    fun isFeatureTimeLocked(featureKey: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return isStrictModeActive(nowMillis) || StrictLockPolicyEngine.isLocked(featureLockUntil(featureKey), nowMillis)
    }

    val effectiveProtectionEnabled: Boolean
        get() = protectionEnabled || isChildShieldEnforced || isCampusShieldEnforced || isStrictModeActive()

    val effectiveBlockAllAdultWebsites: Boolean
        get() = blockAllAdultWebsites || isChildShieldEnforced || isCampusShieldEnforced || isStrictModeActive()

    val effectiveVisualDetectionEnabled: Boolean
        get() = visualDetectionEnabled || isChildShieldEnforced || isCampusShieldEnforced || isStrictModeActive()

    val effectiveAdultBlurEnabled: Boolean
        get() = adultBlurEnabled || isChildShieldEnforced || isCampusShieldEnforced || isStrictModeActive()

    val effectiveAntiTamperEnabled: Boolean
        get() = antiTamperEnabled || isStrictUninstallLocked()

    val effectiveReelsBlockInstagram: Boolean
        get() = reelsBlockInstagram || (isChildModeActive && childForcedReelsBlock) || (isCampusStudentActive && campusReelsBlockForced)

    val effectiveReelsBlockFacebook: Boolean
        get() = reelsBlockFacebook || (isChildModeActive && childForcedReelsBlock) || (isCampusStudentActive && campusReelsBlockForced)

    val effectiveReelsBlockYoutubeShorts: Boolean
        get() = reelsBlockYoutubeShorts || (isChildModeActive && childForcedReelsBlock) || (isCampusStudentActive && campusReelsBlockForced)

    val effectiveReelsBlockTikTok: Boolean
        get() = reelsBlockTikTok || (isChildModeActive && childForcedReelsBlock) || (isCampusStudentActive && campusReelsBlockForced)

    val effectiveReelsBlockEnabled: Boolean
        get() = reelsBlockEnabled ||
            effectiveReelsBlockInstagram ||
            effectiveReelsBlockFacebook ||
            effectiveReelsBlockYoutubeShorts ||
            effectiveReelsBlockTikTok ||
            (isChildModeActive && childForcedReelsBlock) ||
            (isCampusStudentActive && campusReelsBlockForced)

    val effectiveYouTubeStudyModeEnabled: Boolean
        get() = youtubeStudyModeEnabled || (isChildModeActive && childForcedYouTubeStudy) || (isCampusStudentActive && campusYoutubeStudyForced)

    fun isPrayerWaqtSilenceEnabled(waqt: PrayerWaqt): Boolean {
        return prayerSilenceEnabled && waqt.name in prayerSilenceWaqts
    }

    fun getPrayerSilenceStartOffsetMinutes(waqt: PrayerWaqt): Int {
        return (prayerSilenceStartOffsets[waqt.name] ?: 0).coerceIn(0, 90)
    }

    fun getPrayerSilenceDurationMinutes(waqt: PrayerWaqt): Int {
        return (prayerSilenceWaqtDurations[waqt.name] ?: prayerSilenceDurationMin).coerceIn(0, 240)
    }

    fun isStudyPlanLocked(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val tier = resolvedStudyPlanTier
        return tier != StudyPlanTier.NONE && studyPlanLockedUntilMillis > nowMillis
    }

    fun hasActivePro(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (accountSuspended || !isPremium) return false
        if (subscriptionTier == "FREE") return false
        if (subscriptionTier == "LIFETIME" || subscriptionExpiresAtMillis == 0L) return true
        return subscriptionExpiresAtMillis > nowMillis
    }

    /**
     * All features are unlocked in the current edition unless the account is suspended.
     * Kept separate from [hasActivePro] so subscription-tier checks remain testable.
     */
    fun hasUnlockedFeatureAccess(): Boolean = !accountSuspended

    fun isWakeUpVerificationActive(): Boolean {
        return pendingWakeUpStage == WAKEUP_STAGE_MATH ||
            pendingWakeUpStage == WAKEUP_STAGE_QR ||
            pendingWakeUpStage == WAKEUP_STAGE_SIMPLE
    }

    companion object {
        const val WAKEUP_STAGE_NONE = "NONE"
        const val WAKEUP_STAGE_MATH = "MATH"
        const val WAKEUP_STAGE_QR = "QR"
        const val WAKEUP_STAGE_SIMPLE = "SIMPLE"
        val DEFAULT_PRAYER_SILENCE_WAQTS: Set<String> = setOf(
            PrayerWaqt.FAJR.name,
            PrayerWaqt.DHUHR.name,
            PrayerWaqt.ASR.name,
            PrayerWaqt.MAGHRIB.name,
            PrayerWaqt.ISHA.name
        )
    }
}

class GuardPreferences(private val context: Context) {

    private object Keys {
        val PROTECTION_ENABLED = booleanPreferencesKey("protection_enabled")
        val BLOCK_ALL_ADULT_WEBSITES = booleanPreferencesKey("block_all_adult_websites")
        val ADULT_BLUR_ENABLED = booleanPreferencesKey("adult_blur_enabled")
        val VISUAL_DETECTION_ENABLED = booleanPreferencesKey("visual_detection_enabled")
        val ANTI_TAMPER_ENABLED = booleanPreferencesKey("anti_tamper_enabled")
        val CUSTOM_FILTER_FIVE_HOUR = booleanPreferencesKey("custom_filter_five_hour")
        val LEGACY_PERMANENT_ANTI_REMOVAL = booleanPreferencesKey("permanent_anti_removal")
        val FOCUS_SESSION_END_MILLIS = longPreferencesKey("focus_session_end_millis")
        val FOCUS_SESSION_LABEL = stringPreferencesKey("focus_session_label")
        val LANGUAGE = stringPreferencesKey("app_language")
        val DAILY_CHALLENGE_DATE = stringPreferencesKey("daily_challenge_date")
        val DAILY_CHALLENGE_STREAK = intPreferencesKey("daily_challenge_streak")

        // Smart Study Lock & Log keys
        val STUDY_LOCK_ENABLED = booleanPreferencesKey("study_lock_enabled")
        val STUDY_TARGET_MINUTES = intPreferencesKey("study_target_minutes")
        val STUDY_SCHEDULE_ALL_DAY = booleanPreferencesKey("study_schedule_all_day")
        val STUDY_WINDOW_START_MIN = intPreferencesKey("study_window_start_min")
        val STUDY_WINDOW_END_MIN = intPreferencesKey("study_window_end_min")
        val STUDY_BLOCK_ALL_NON_COMM = booleanPreferencesKey("study_block_all_non_comm")
        val TODAY_STUDY_DATE_KEY = stringPreferencesKey("today_study_date_key")
        val TODAY_STUDY_SECONDS = intPreferencesKey("today_study_seconds")
        val TOTAL_STUDY_SECONDS = intPreferencesKey("total_study_seconds_all_time")
        val ALLOWED_COMM_PACKAGES = stringSetPreferencesKey("allowed_comm_packages")
        val HAS_CUSTOM_COMM_LIST = booleanPreferencesKey("has_custom_comm_list")
        val STUDY_LOGS_JSON = stringPreferencesKey("study_logs_json")

        // Admin-synced entitlement & global rules keys
        val IS_PREMIUM = booleanPreferencesKey("cloud_is_premium")
        val SUBSCRIPTION_TIER = stringPreferencesKey("cloud_subscription_tier")
        val SUBSCRIPTION_EXPIRES_AT = longPreferencesKey("cloud_subscription_expires_at")
        val ACCOUNT_SUSPENDED = booleanPreferencesKey("cloud_account_suspended")
        val ACTIVE_LICENSE_CODE = stringPreferencesKey("cloud_active_license_code")
        val GLOBAL_BLOCKED_DOMAINS = stringSetPreferencesKey("global_blocked_domains")
        val GLOBAL_BLOCKED_KEYWORDS = stringSetPreferencesKey("global_blocked_keywords")
        val GLOBAL_NOTICE_TITLE = stringPreferencesKey("global_notice_title")
        val GLOBAL_NOTICE_MESSAGE = stringPreferencesKey("global_notice_message")
        val GLOBAL_NOTICE_ACTIVE = booleanPreferencesKey("global_notice_active")
        val DISMISSED_NOTICE_SIGNATURE = stringPreferencesKey("dismissed_notice_signature")
        val MONTHLY_PRICE_BDT = intPreferencesKey("global_monthly_price_bdt")
        val YEARLY_PRICE_BDT = intPreferencesKey("global_yearly_price_bdt")
        val LIFETIME_PRICE_BDT = intPreferencesKey("global_lifetime_price_bdt")
        val BKASH_NUMBER = stringPreferencesKey("global_bkash_number")
        val NAGAD_NUMBER = stringPreferencesKey("global_nagad_number")
        val SUPPORT_CONTACT = stringPreferencesKey("global_support_contact")

        // Persistent Wake-Up Verification keys
        val PENDING_WAKEUP_ALARM_ID = intPreferencesKey("pending_wakeup_alarm_id")
        val PENDING_WAKEUP_STAGE = stringPreferencesKey("pending_wakeup_stage")
        val PENDING_WAKEUP_IS_TEST_RING = booleanPreferencesKey("pending_wakeup_is_test_ring")
        val PENDING_WAKEUP_SOUND_ID = stringPreferencesKey("pending_wakeup_sound_id")
        val PENDING_WAKEUP_CUSTOM_URI = stringPreferencesKey("pending_wakeup_custom_uri")

        // SOLDIER Prayer Accountability & 1-Year Timetable keys
        val SOLDIER_ENABLED = booleanPreferencesKey("soldier_enabled")
        val SOLDIER_ACTIVATED_AT_MILLIS = longPreferencesKey("soldier_activated_at_millis")
        val SOLDIER_LOCATION_MODE = stringPreferencesKey("soldier_location_mode")
        val SOLDIER_CITY = stringPreferencesKey("soldier_city")
        val SOLDIER_COUNTRY = stringPreferencesKey("soldier_country")
        val SOLDIER_COUNTRY_CODE = stringPreferencesKey("soldier_country_code")
        val SOLDIER_LATITUDE = doublePreferencesKey("soldier_latitude")
        val SOLDIER_LONGITUDE = doublePreferencesKey("soldier_longitude")
        val SOLDIER_TIMEZONE_ID = stringPreferencesKey("soldier_timezone_id")
        val SOLDIER_METHOD_ID = intPreferencesKey("soldier_method_id")
        val SOLDIER_MADHAB = stringPreferencesKey("soldier_madhab")
        val SOLDIER_SCHEDULE_YEAR = intPreferencesKey("soldier_schedule_year")
        val SOLDIER_SCHEDULE_SOURCE = stringPreferencesKey("soldier_schedule_source")
        val SOLDIER_LAST_SYNC_MILLIS = longPreferencesKey("soldier_last_sync_millis")
        val SOLDIER_COMPLETED_DATE_KEY = stringPreferencesKey("soldier_completed_date_key")
        val SOLDIER_COMPLETED_PRAYERS = stringSetPreferencesKey("soldier_completed_prayers")
        val SOLDIER_PREV_DATE_KEY = stringPreferencesKey("soldier_prev_date_key")
        val SOLDIER_PREV_ISHA_COMPLETED = booleanPreferencesKey("soldier_prev_isha_completed")

        // v2.0 Onboarding, Study Plan Lock, Night Curfew & YouTube Study Mode keys
        val USER_RELIGION = stringPreferencesKey("v2_user_religion")
        val USER_COUNTRY_CODE = stringPreferencesKey("v2_user_country_code")
        val USER_COUNTRY_NAME = stringPreferencesKey("v2_user_country_name")
        val USER_STUDY_GROUP = stringPreferencesKey("v2_user_study_group")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("v2_onboarding_completed")
        val STUDY_PLAN_TIER = stringPreferencesKey("v2_study_plan_tier")
        val STUDY_PLAN_LOCKED_UNTIL = longPreferencesKey("v2_study_plan_locked_until")
        val NIGHT_CURFEW_ENABLED = booleanPreferencesKey("v2_night_curfew_enabled")
        val NIGHT_CURFEW_START_MIN = intPreferencesKey("v2_night_curfew_start_min")
        val NIGHT_CURFEW_END_MIN = intPreferencesKey("v2_night_curfew_end_min")
        val YOUTUBE_STUDY_MODE_ENABLED = booleanPreferencesKey("v2_youtube_study_mode_enabled")
        val YOUTUBE_BLOCK_SHORTS = booleanPreferencesKey("v2_youtube_block_shorts")
        val YOUTUBE_ALLOWED_CHANNELS = stringSetPreferencesKey("v2_youtube_allowed_channels")
        val HAS_CUSTOM_YOUTUBE_CHANNELS = booleanPreferencesKey("v2_has_custom_youtube_channels")
        val REELS_BLOCK_ENABLED = booleanPreferencesKey("v25_reels_block_enabled")

        // v2.1 Parental Control
        val PARENTAL_ROLE = stringPreferencesKey("v21_parental_role")
        val PARENTAL_PIN_HASH = stringPreferencesKey("v21_parental_pin_hash")
        val PARENTAL_PIN_SALT = stringPreferencesKey("v21_parental_pin_salt")
        val LINKED_PARENT_UID = stringPreferencesKey("v21_linked_parent_uid")
        val LINKED_PARENT_NAME = stringPreferencesKey("v21_linked_parent_name")
        val CHILD_PAIRING_CODE = stringPreferencesKey("v21_child_pairing_code")
        val CHILD_PROTECTION_LOCKED = booleanPreferencesKey("v21_child_protection_locked")
        val CHILD_FORCED_SHIELD = booleanPreferencesKey("v21_child_forced_shield")
        val CHILD_FORCED_REELS_BLOCK = booleanPreferencesKey("v21_child_forced_reels_block")
        val CHILD_FORCED_YOUTUBE_STUDY = booleanPreferencesKey("v21_child_forced_youtube_study")
        val CHILD_INSTANT_LOCKED = booleanPreferencesKey("v21_child_instant_locked")
        val CHILD_DAILY_LIMIT_MIN = intPreferencesKey("v21_child_daily_limit_min")
        val CHILD_BEDTIME_ENABLED = booleanPreferencesKey("v21_child_bedtime_enabled")
        val CHILD_BEDTIME_START_MIN = intPreferencesKey("v21_child_bedtime_start_min")
        val CHILD_BEDTIME_END_MIN = intPreferencesKey("v21_child_bedtime_end_min")
        val CHILD_BLOCKED_DOMAINS = stringSetPreferencesKey("v21_child_blocked_domains")

        // v3.0 Setup Guide, Clean Streak & Focus Digest
        val ACTIVATION_GUIDE_COMPLETED = booleanPreferencesKey("v30_activation_guide_completed")
        val CLEAN_STREAK_DAYS = intPreferencesKey("v30_clean_streak_days")
        val CLEAN_STREAK_LAST_DATE = stringPreferencesKey("v30_clean_streak_last_date")
        val FOCUS_DIGEST_PENDING = booleanPreferencesKey("v30_focus_digest_pending")

        // v4.0 Multi-Day Strict Mode, Feature Time-Locks, Website Allowlist, Per-Platform Reels, Focus Theme & Prayer Silence
        val STRICT_MODE_UNLOCK_AT = longPreferencesKey("v40_strict_mode_unlock_at")
        val STRICT_BLOCK_UNINSTALL = booleanPreferencesKey("v40_strict_block_uninstall")
        val STRICT_BLOCK_SPLIT_SCREEN = booleanPreferencesKey("v40_strict_block_split_screen")
        val STRICT_BLOCK_FLOATING_WINDOW = booleanPreferencesKey("v40_strict_block_floating_window")
        val STRICT_LOCK_PRIVATE_DNS = booleanPreferencesKey("v40_strict_lock_private_dns")
        val FEATURE_LOCKS_JSON = stringPreferencesKey("v40_feature_locks_json")
        val WEBSITE_FILTER_MODE = stringPreferencesKey("v40_website_filter_mode")
        val ALLOWED_WEBSITES = stringSetPreferencesKey("v40_allowed_websites")
        val HAS_PER_PLATFORM_REELS = booleanPreferencesKey("v40_has_per_platform_reels")
        val REELS_BLOCK_INSTAGRAM = booleanPreferencesKey("v40_reels_block_instagram")
        val REELS_BLOCK_FACEBOOK = booleanPreferencesKey("v40_reels_block_facebook")
        val REELS_BLOCK_YOUTUBE_SHORTS = booleanPreferencesKey("v40_reels_block_youtube_shorts")
        val REELS_BLOCK_TIKTOK = booleanPreferencesKey("v40_reels_block_tiktok")
        val FOCUS_THEME_ID = stringPreferencesKey("v40_focus_theme_id")
        val FOCUS_CUSTOM_IMAGE_PATH = stringPreferencesKey("v42_focus_custom_image_path")
        val FOCUS_CUSTOM_AUDIO_URI = stringPreferencesKey("v42_focus_custom_audio_uri")
        val FOCUS_CUSTOM_AUDIO_NAME = stringPreferencesKey("v42_focus_custom_audio_name")
        val FOCUS_CUSTOM_NOTE = stringPreferencesKey("v42_focus_custom_note")
        val FOCUS_LOCK_ENABLED = booleanPreferencesKey("v42_focus_lock_enabled")
        val FOCUS_SESSION_DURATION_MIN = intPreferencesKey("v42_focus_session_duration_min")
        val FOCUS_START_WALL_MS = longPreferencesKey("v53_focus_start_wall_ms")
        val FOCUS_START_ELAPSED_MS = longPreferencesKey("v53_focus_start_elapsed_ms")
        val FOCUS_POMODORO_ENABLED = booleanPreferencesKey("v53_focus_pomodoro_enabled")
        val FOCUS_POMODORO_BREAK_MIN = intPreferencesKey("v53_focus_pomodoro_break_min")
        val FOCUS_DAILY_DATE_KEY = stringPreferencesKey("v53_focus_daily_date_key")
        val FOCUS_DAILY_MINUTES = intPreferencesKey("v53_focus_daily_minutes")
        val FOCUS_TOTAL_SESSIONS = intPreferencesKey("v53_focus_total_sessions")
        val FOCUS_ANTI_CHEAT_WARNING = stringPreferencesKey("v53_focus_anti_cheat_warning")
        val FOCUS_MASKED_CODENAME = stringPreferencesKey("v53_focus_masked_codename")
        val FOCUS_REMOTE_ENABLED = booleanPreferencesKey("v53_focus_remote_enabled")
        val FOCUS_LEADERBOARD_ENABLED = booleanPreferencesKey("v53_focus_lb_enabled")
        val FOCUS_LEADERBOARD_DIFFICULTY = stringPreferencesKey("v53_focus_lb_difficulty")
        val FOCUS_DAILY_TARGET_HOURS = intPreferencesKey("v53_focus_daily_target_hours")
        val FOCUS_CHALLENGE_TITLE = stringPreferencesKey("v53_focus_challenge_title")
        val FOCUS_LEADERBOARD_CUSTOM_NAMES = stringPreferencesKey("v53_focus_lb_custom_names")
        val VISUAL_SHIELD_CONFIG_JSON = stringPreferencesKey("v54_visual_shield_config_json")
        val LAUNCH_INTRO_ENABLED = booleanPreferencesKey("v42_launch_intro_enabled")
        val PRAYER_SILENCE_ENABLED = booleanPreferencesKey("v40_prayer_silence_enabled")
        val PRAYER_SILENCE_WAQTS = stringSetPreferencesKey("v40_prayer_silence_waqts")
        val HAS_CUSTOM_PRAYER_SILENCE_WAQTS = booleanPreferencesKey("v40_has_custom_prayer_silence_waqts")
        val PRAYER_SILENCE_DURATION_MIN = intPreferencesKey("v40_prayer_silence_duration_min")
        val PRAYER_SILENCE_START_OFFSETS_JSON = stringPreferencesKey("v40_prayer_silence_start_offsets_json")
        val PRAYER_SILENCE_WAQT_DURATIONS_JSON = stringPreferencesKey("v40_prayer_silence_waqt_durations_json")
        val PRAYER_SILENCE_PREVIOUS_FILTER = intPreferencesKey("v40_prayer_silence_prev_filter")

        // v4.0 Offline Suite keys
        val LOCAL_VPN_ENABLED = booleanPreferencesKey("off_local_vpn_enabled")
        val LOCAL_VPN_BLOCK_GAMBLING = booleanPreferencesKey("off_local_vpn_block_gambling")
        val LOCAL_VPN_BLOCKED_COUNT = intPreferencesKey("off_local_vpn_blocked_count")
        val LOCAL_VPN_LAST_DOMAIN = stringPreferencesKey("off_local_vpn_last_domain")
        val DETOX_VEIL_ENABLED = booleanPreferencesKey("off_detox_veil_enabled")
        val DETOX_VEIL_SCHEDULED = booleanPreferencesKey("off_detox_veil_scheduled")
        val DETOX_VEIL_START_MIN = intPreferencesKey("off_detox_veil_start_min")
        val DETOX_VEIL_END_MIN = intPreferencesKey("off_detox_veil_end_min")
        val DETOX_VEIL_INTENSITY = floatPreferencesKey("off_detox_veil_intensity")
        val POSTURE_GUARD_ENABLED = booleanPreferencesKey("off_posture_guard_enabled")
        val BREATHING_FRICTION_ENABLED = booleanPreferencesKey("off_breathing_friction_enabled")
        val TASBIH_COUNT = intPreferencesKey("off_tasbih_count")
        val TASBIH_TARGET = intPreferencesKey("off_tasbih_target")
        val TASBIH_TOTAL_ALL_TIME = intPreferencesKey("off_tasbih_total_all_time")
        val KHATAM_PAGES_READ = intPreferencesKey("off_khatam_pages_read")
        val KHATAM_TARGET_DAYS = intPreferencesKey("off_khatam_target_days")
        val SABBATH_SILENT_ENABLED = booleanPreferencesKey("off_sabbath_silent_enabled")
        val SABBATH_DAY_OF_WEEK = intPreferencesKey("off_sabbath_day_of_week")
        val SABBATH_START_MIN = intPreferencesKey("off_sabbath_start_min")
        val SABBATH_END_MIN = intPreferencesKey("off_sabbath_end_min")
        // v4.1 Mindful Loop Guard keys
        val MINDFUL_LOOP_ENABLED = booleanPreferencesKey("mlg_enabled")
        val MINDFUL_LOOP_SENSITIVITY = stringPreferencesKey("mlg_sensitivity")
        val MINDFUL_LOOP_COOLDOWN_MIN = intPreferencesKey("mlg_cooldown_min")
        val MINDFUL_LOOP_LATE_NIGHT_BOOST = booleanPreferencesKey("mlg_late_night_boost")
        val MINDFUL_LOOP_DAILY_PICKUPS = intPreferencesKey("mlg_daily_pickups")
        val MINDFUL_LOOP_DAILY_GHOSTS = intPreferencesKey("mlg_daily_ghosts")
        val MINDFUL_LOOP_DAILY_BLOCKED = intPreferencesKey("mlg_daily_blocked")
        val MINDFUL_LOOP_DAILY_TRIGGERED = intPreferencesKey("mlg_daily_triggered")
        val MINDFUL_LOOP_DAILY_NO_NOTIF = intPreferencesKey("mlg_daily_no_notif")
        val MINDFUL_LOOP_DAILY_SAVED_MIN = intPreferencesKey("mlg_daily_saved_min")
        val MINDFUL_LOOP_DAILY_PEAK_RISK = intPreferencesKey("mlg_daily_peak_risk")
        val MINDFUL_LOOP_HOURLY_HISTOGRAM = stringPreferencesKey("mlg_hourly_histogram")
        val MINDFUL_LOOP_DAY_KEY = stringPreferencesKey("mlg_day_key")
        val MINDFUL_LOOP_COOLDOWN_UNTIL = longPreferencesKey("mlg_cooldown_until")
        // v5.0 Campus / Institution Control keys
        val CAMPUS_ROLE = stringPreferencesKey("v50_campus_role")
        val CAMPUS_INST_ID = stringPreferencesKey("v50_campus_inst_id")
        val CAMPUS_INST_NAME = stringPreferencesKey("v50_campus_inst_name")
        val CAMPUS_INST_TYPE = stringPreferencesKey("v50_campus_inst_type")
        val CAMPUS_CLASS_ID = stringPreferencesKey("v50_campus_class_id")
        val CAMPUS_CLASS_NAME = stringPreferencesKey("v50_campus_class_name")
        val CAMPUS_ROLL_NUMBER = stringPreferencesKey("v50_campus_roll_number")
        val CAMPUS_PROTECTION_LOCKED = booleanPreferencesKey("v50_campus_protection_locked")
        val CAMPUS_ADULT_BLOCK_FORCED = booleanPreferencesKey("v50_campus_adult_block_forced")
        val CAMPUS_REELS_BLOCK_FORCED = booleanPreferencesKey("v50_campus_reels_block_forced")
        val CAMPUS_YOUTUBE_STUDY_FORCED = booleanPreferencesKey("v50_campus_youtube_study_forced")
        val CAMPUS_EXAM_LOCK_ACTIVE = booleanPreferencesKey("v50_campus_exam_lock_active")
        val CAMPUS_EXAM_LOCK_UNTIL = longPreferencesKey("v50_campus_exam_lock_until")
        val CAMPUS_EXAM_LOCK_LABEL = stringPreferencesKey("v50_campus_exam_lock_label")
        val CAMPUS_SCHEDULE_ENABLED = booleanPreferencesKey("v50_campus_schedule_enabled")
        val CAMPUS_SCHEDULE_START_MIN = intPreferencesKey("v50_campus_schedule_start_min")
        val CAMPUS_SCHEDULE_END_MIN = intPreferencesKey("v50_campus_schedule_end_min")
        val CAMPUS_SCHEDULE_DAYS = stringPreferencesKey("v50_campus_schedule_days")
        val CAMPUS_DAILY_LIMIT_MIN = intPreferencesKey("v50_campus_daily_limit_min")
        val CAMPUS_BLOCKED_DOMAINS = stringSetPreferencesKey("v50_campus_blocked_domains")
        val CAMPUS_BLOCKED_PACKAGES = stringSetPreferencesKey("v50_campus_blocked_packages")
        val CAMPUS_INDIVIDUAL_PAUSED = booleanPreferencesKey("v50_campus_individual_paused")
        val CAMPUS_EXCEPTION_UNTIL = longPreferencesKey("v50_campus_exception_until")
        val CAMPUS_LAST_NOTICE_TITLE = stringPreferencesKey("v50_campus_last_notice_title")
        val CAMPUS_LAST_NOTICE_MSG = stringPreferencesKey("v50_campus_last_notice_msg")
        val CAMPUS_EXTENDED_POLICIES_JSON = stringPreferencesKey("v52_campus_extended_policies_json")
        // v5.5 Competitor-Parity Suite keys
        val BLOCKED_WEB_CATEGORIES = stringSetPreferencesKey("v55_blocked_web_categories")
        val RECURRING_SCHEDULES_JSON = stringPreferencesKey("v55_recurring_schedules_json")
        val EMERGENCY_CODES_JSON = stringPreferencesKey("v55_emergency_codes_json")
        // v5.1 Soldier Custom Timer / Schedule & Admin Motivation Dismiss tracking
        val SOLDIER_CUSTOM_LOCK_MODE = stringPreferencesKey("v51_soldier_custom_lock_mode")
        val SOLDIER_CUSTOM_TIMER_END = longPreferencesKey("v51_soldier_custom_timer_end")
        val SOLDIER_CUSTOM_TIMER_LABEL = stringPreferencesKey("v51_soldier_custom_timer_label")
        val SOLDIER_SCHEDULE_ENABLED = booleanPreferencesKey("v51_soldier_schedule_enabled")
        val SOLDIER_SCHEDULE_START_MIN = intPreferencesKey("v51_soldier_schedule_start_min")
        val SOLDIER_SCHEDULE_END_MIN = intPreferencesKey("v51_soldier_schedule_end_min")
        val SOLDIER_SCHEDULE_ACTIVE_DAYS = stringSetPreferencesKey("v51_soldier_schedule_active_days")
        val DISMISSED_MOTIVATION_IDS = stringSetPreferencesKey("v51_dismissed_motivation_ids")
        // v5.2 SOLDIER Unbreakable Strict Mode Lock (1..365 days)
        val SOLDIER_STRICT_LOCKED_UNTIL = longPreferencesKey("v52_soldier_strict_locked_until")
        val SOLDIER_STRICT_SELECTED_DAYS = intPreferencesKey("v52_soldier_strict_selected_days")
    }

    private fun todayDateKeyNow(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    private fun parseStudyLogs(rawJson: String?): List<StudyLogEntry> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(rawJson)
            val list = ArrayList<StudyLogEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(
                    StudyLogEntry(
                        id = obj.optLong("id", i.toLong()),
                        dateKey = obj.optString("dateKey", ""),
                        timestampMillis = obj.optLong("ts", 0L),
                        durationSeconds = obj.optInt("sec", 0),
                        subject = obj.optString("subject", "General Study"),
                        source = obj.optString("source", "Study Timer")
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializeStudyLogs(logs: List<StudyLogEntry>): String {
        val arr = JSONArray()
        logs.take(60).forEach { entry ->
            val obj = JSONObject()
            obj.put("id", entry.id)
            obj.put("dateKey", entry.dateKey)
            obj.put("ts", entry.timestampMillis)
            obj.put("sec", entry.durationSeconds)
            obj.put("subject", entry.subject)
            obj.put("source", entry.source)
            arr.put(obj)
        }
        return arr.toString()
    }

    val settingsFlow: Flow<GuardSettingsState> = context.guardDataStore.data.map { prefs ->
        val todayKey = todayDateKeyNow()
        val storedDateKey = prefs[Keys.TODAY_STUDY_DATE_KEY] ?: ""
        val effectiveTodaySec = if (storedDateKey == todayKey) {
            prefs[Keys.TODAY_STUDY_SECONDS] ?: 0
        } else {
            0
        }
        val hasCustomComm = prefs[Keys.HAS_CUSTOM_COMM_LIST] ?: false
        val commPackages = if (hasCustomComm) {
            prefs[Keys.ALLOWED_COMM_PACKAGES] ?: emptySet()
        } else {
            AdultFilterEngine.defaultCommunicationPackages
        }

        GuardSettingsState(
            protectionEnabled = prefs[Keys.PROTECTION_ENABLED] ?: true,
            blockAllAdultWebsites = prefs[Keys.BLOCK_ALL_ADULT_WEBSITES] ?: true,
            adultBlurEnabled = prefs[Keys.ADULT_BLUR_ENABLED] ?: true,
            visualDetectionEnabled = prefs[Keys.VISUAL_DETECTION_ENABLED] ?: true,
            antiTamperEnabled = prefs[Keys.ANTI_TAMPER_ENABLED] ?: true,
            customFilterFiveHourLock = prefs[Keys.CUSTOM_FILTER_FIVE_HOUR] ?: false,
            focusSessionEndMillis = prefs[Keys.FOCUS_SESSION_END_MILLIS] ?: 0L,
            focusSessionLabel = prefs[Keys.FOCUS_SESSION_LABEL] ?: "",
            language = com.attarprohori.shared.GlobalLanguageCatalog.normalizeCode(prefs[Keys.LANGUAGE]),
            dailyChallengeDateKey = prefs[Keys.DAILY_CHALLENGE_DATE] ?: "",
            dailyChallengeStreak = prefs[Keys.DAILY_CHALLENGE_STREAK] ?: 0,
            studyLockEnabled = prefs[Keys.STUDY_LOCK_ENABLED] ?: false,
            studyDailyTargetMinutes = (prefs[Keys.STUDY_TARGET_MINUTES] ?: 60).coerceIn(5, 720),
            studyScheduleAllDay = prefs[Keys.STUDY_SCHEDULE_ALL_DAY] ?: true,
            studyWindowStartMinute = prefs[Keys.STUDY_WINDOW_START_MIN] ?: (18 * 60),
            studyWindowEndMinute = prefs[Keys.STUDY_WINDOW_END_MIN] ?: (22 * 60),
            studyBlockAllNonCommApps = prefs[Keys.STUDY_BLOCK_ALL_NON_COMM] ?: true,
            todayStudyDateKey = todayKey,
            todayStudySeconds = effectiveTodaySec,
            totalStudySecondsAllTime = prefs[Keys.TOTAL_STUDY_SECONDS] ?: 0,
            allowedCommPackages = commPackages,
            studyLogs = parseStudyLogs(prefs[Keys.STUDY_LOGS_JSON]),
            isPremium = prefs[Keys.IS_PREMIUM] ?: false,
            subscriptionTier = prefs[Keys.SUBSCRIPTION_TIER] ?: "FREE",
            subscriptionExpiresAtMillis = prefs[Keys.SUBSCRIPTION_EXPIRES_AT] ?: 0L,
            accountSuspended = prefs[Keys.ACCOUNT_SUSPENDED] ?: false,
            activeLicenseCode = prefs[Keys.ACTIVE_LICENSE_CODE] ?: "",
            globalBlockedDomains = prefs[Keys.GLOBAL_BLOCKED_DOMAINS] ?: emptySet(),
            globalBlockedKeywords = prefs[Keys.GLOBAL_BLOCKED_KEYWORDS] ?: emptySet(),
            globalNoticeTitle = prefs[Keys.GLOBAL_NOTICE_TITLE] ?: "",
            globalNoticeMessage = prefs[Keys.GLOBAL_NOTICE_MESSAGE] ?: "",
            globalNoticeActive = prefs[Keys.GLOBAL_NOTICE_ACTIVE] ?: false,
            dismissedNoticeSignature = prefs[Keys.DISMISSED_NOTICE_SIGNATURE] ?: "",
            monthlyPriceBdt = prefs[Keys.MONTHLY_PRICE_BDT] ?: 0,
            yearlyPriceBdt = prefs[Keys.YEARLY_PRICE_BDT] ?: 0,
            lifetimePriceBdt = prefs[Keys.LIFETIME_PRICE_BDT] ?: 0,
            bkashNumber = prefs[Keys.BKASH_NUMBER] ?: "",
            nagadNumber = prefs[Keys.NAGAD_NUMBER] ?: "",
            supportContact = prefs[Keys.SUPPORT_CONTACT] ?: "yeaminunstoppable@gmail.com",
            pendingWakeUpAlarmId = prefs[Keys.PENDING_WAKEUP_ALARM_ID] ?: -1,
            pendingWakeUpStage = prefs[Keys.PENDING_WAKEUP_STAGE] ?: GuardSettingsState.WAKEUP_STAGE_NONE,
            pendingWakeUpIsTestRing = prefs[Keys.PENDING_WAKEUP_IS_TEST_RING] ?: false,
            pendingWakeUpSoundId = prefs[Keys.PENDING_WAKEUP_SOUND_ID] ?: "dawn_chime",
            pendingWakeUpCustomUri = prefs[Keys.PENDING_WAKEUP_CUSTOM_URI] ?: "",
            soldierEnabled = prefs[Keys.SOLDIER_ENABLED] ?: false,
            soldierActivatedAtMillis = prefs[Keys.SOLDIER_ACTIVATED_AT_MILLIS] ?: 0L,
            soldierLocationMode = prefs[Keys.SOLDIER_LOCATION_MODE] ?: "MANUAL",
            soldierCity = prefs[Keys.SOLDIER_CITY] ?: "Dhaka",
            soldierCountry = prefs[Keys.SOLDIER_COUNTRY] ?: "Bangladesh",
            soldierCountryCode = prefs[Keys.SOLDIER_COUNTRY_CODE] ?: "BD",
            soldierLatitude = prefs[Keys.SOLDIER_LATITUDE] ?: 23.8103,
            soldierLongitude = prefs[Keys.SOLDIER_LONGITUDE] ?: 90.4125,
            soldierTimezoneId = prefs[Keys.SOLDIER_TIMEZONE_ID] ?: "Asia/Dhaka",
            soldierMethodId = prefs[Keys.SOLDIER_METHOD_ID] ?: 1,
            soldierMadhab = prefs[Keys.SOLDIER_MADHAB] ?: PrayerMadhab.HANAFI.name,
            soldierScheduleYear = prefs[Keys.SOLDIER_SCHEDULE_YEAR] ?: 0,
            soldierScheduleSource = prefs[Keys.SOLDIER_SCHEDULE_SOURCE] ?: "",
            soldierLastSyncMillis = prefs[Keys.SOLDIER_LAST_SYNC_MILLIS] ?: 0L,
            soldierCompletedDateKey = prefs[Keys.SOLDIER_COMPLETED_DATE_KEY] ?: "",
            soldierCompletedPrayers = prefs[Keys.SOLDIER_COMPLETED_PRAYERS] ?: emptySet(),
            soldierPrevDateKey = prefs[Keys.SOLDIER_PREV_DATE_KEY] ?: "",
            soldierPrevIshaCompleted = prefs[Keys.SOLDIER_PREV_ISHA_COMPLETED] ?: false,
            soldierCustomLockMode = prefs[Keys.SOLDIER_CUSTOM_LOCK_MODE] ?: "PRAYER",
            soldierCustomTimerEndMillis = (prefs[Keys.SOLDIER_CUSTOM_TIMER_END] ?: 0L).coerceAtLeast(0L),
            soldierCustomTimerLabel = prefs[Keys.SOLDIER_CUSTOM_TIMER_LABEL] ?: "",
            soldierScheduleEnabled = prefs[Keys.SOLDIER_SCHEDULE_ENABLED] ?: false,
            soldierScheduleStartMinute = (prefs[Keys.SOLDIER_SCHEDULE_START_MIN] ?: (21 * 60)).coerceIn(0, 1439),
            soldierScheduleEndMinute = (prefs[Keys.SOLDIER_SCHEDULE_END_MIN] ?: (23 * 60)).coerceIn(0, 1439),
            soldierScheduleActiveDays = prefs[Keys.SOLDIER_SCHEDULE_ACTIVE_DAYS] ?: setOf("1", "2", "3", "4", "5", "6", "7"),
            soldierStrictLockedUntilMillis = (prefs[Keys.SOLDIER_STRICT_LOCKED_UNTIL] ?: 0L).coerceAtLeast(0L),
            soldierStrictSelectedDays = (prefs[Keys.SOLDIER_STRICT_SELECTED_DAYS] ?: 7)
                .coerceIn(PrayerTimeEngine.MIN_STRICT_DAYS, PrayerTimeEngine.MAX_STRICT_DAYS),
            dismissedMotivationIds = prefs[Keys.DISMISSED_MOTIVATION_IDS] ?: emptySet(),
            religion = AppReligion.fromCode(prefs[Keys.USER_RELIGION]).name,
            countryCode = prefs[Keys.USER_COUNTRY_CODE] ?: "BD",
            countryName = prefs[Keys.USER_COUNTRY_NAME] ?: "Bangladesh",
            studyGroup = prefs[Keys.USER_STUDY_GROUP] ?: "General Focus",
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            studyPlanTier = StudyPlanTier.fromCode(prefs[Keys.STUDY_PLAN_TIER]).name,
            studyPlanLockedUntilMillis = prefs[Keys.STUDY_PLAN_LOCKED_UNTIL] ?: 0L,
            nightCurfewEnabled = prefs[Keys.NIGHT_CURFEW_ENABLED] ?: false,
            nightCurfewStartMinute = (prefs[Keys.NIGHT_CURFEW_START_MIN] ?: (22 * 60 + 30)).coerceIn(0, 1439),
            nightCurfewEndMinute = (prefs[Keys.NIGHT_CURFEW_END_MIN] ?: (5 * 60 + 30)).coerceIn(0, 1439),
            youtubeStudyModeEnabled = prefs[Keys.YOUTUBE_STUDY_MODE_ENABLED] ?: false,
            youtubeBlockShorts = prefs[Keys.YOUTUBE_BLOCK_SHORTS] ?: true,
            youtubeAllowedChannels = if (prefs[Keys.HAS_CUSTOM_YOUTUBE_CHANNELS] == true) {
                prefs[Keys.YOUTUBE_ALLOWED_CHANNELS] ?: emptySet()
            } else {
                CountryStudyCatalog.defaultAcademicYouTubeChannels
            },
            reelsBlockEnabled = prefs[Keys.REELS_BLOCK_ENABLED] ?: false,
            parentalRole = prefs[Keys.PARENTAL_ROLE]?.takeIf { it == "PARENT" || it == "CHILD" } ?: "NONE",
            parentalPinHash = prefs[Keys.PARENTAL_PIN_HASH] ?: "",
            parentalPinSalt = prefs[Keys.PARENTAL_PIN_SALT] ?: "",
            linkedParentUid = prefs[Keys.LINKED_PARENT_UID] ?: "",
            linkedParentName = prefs[Keys.LINKED_PARENT_NAME] ?: "",
            childPairingCode = prefs[Keys.CHILD_PAIRING_CODE] ?: "",
            childProtectionLocked = prefs[Keys.CHILD_PROTECTION_LOCKED] ?: false,
            childForcedShield = prefs[Keys.CHILD_FORCED_SHIELD] ?: false,
            childForcedReelsBlock = prefs[Keys.CHILD_FORCED_REELS_BLOCK] ?: false,
            childForcedYouTubeStudy = prefs[Keys.CHILD_FORCED_YOUTUBE_STUDY] ?: false,
            childInstantLocked = prefs[Keys.CHILD_INSTANT_LOCKED] ?: false,
            childDailyLimitMinutes = (prefs[Keys.CHILD_DAILY_LIMIT_MIN] ?: 0).coerceIn(0, 720),
            childBedtimeEnabled = prefs[Keys.CHILD_BEDTIME_ENABLED] ?: false,
            childBedtimeStartMinute = (prefs[Keys.CHILD_BEDTIME_START_MIN] ?: (21 * 60 + 30)).coerceIn(0, 1439),
            childBedtimeEndMinute = (prefs[Keys.CHILD_BEDTIME_END_MIN] ?: (6 * 60)).coerceIn(0, 1439),
            childBlockedDomains = prefs[Keys.CHILD_BLOCKED_DOMAINS] ?: emptySet(),
            activationGuideCompleted = prefs[Keys.ACTIVATION_GUIDE_COMPLETED] ?: false,
            cleanStreakDays = (prefs[Keys.CLEAN_STREAK_DAYS] ?: 0).coerceAtLeast(0),
            cleanStreakLastDateKey = prefs[Keys.CLEAN_STREAK_LAST_DATE] ?: "",
            focusDigestPending = prefs[Keys.FOCUS_DIGEST_PENDING] ?: false,
            strictModeUnlockAtMillis = prefs[Keys.STRICT_MODE_UNLOCK_AT] ?: 0L,
            strictBlockUninstall = prefs[Keys.STRICT_BLOCK_UNINSTALL] ?: false,
            strictBlockSplitScreen = prefs[Keys.STRICT_BLOCK_SPLIT_SCREEN] ?: false,
            strictBlockFloatingWindow = prefs[Keys.STRICT_BLOCK_FLOATING_WINDOW] ?: false,
            strictLockPrivateDns = prefs[Keys.STRICT_LOCK_PRIVATE_DNS] ?: false,
            featureLockUntilMillis = StrictLockPolicyEngine.parseFeatureLockMap(prefs[Keys.FEATURE_LOCKS_JSON]),
            websiteFilterMode = AdultFilterEngine.WebsiteFilterMode.fromCode(prefs[Keys.WEBSITE_FILTER_MODE]).name,
            allowedWebsites = prefs[Keys.ALLOWED_WEBSITES] ?: emptySet(),
            reelsBlockInstagram = if (prefs[Keys.HAS_PER_PLATFORM_REELS] == true) {
                prefs[Keys.REELS_BLOCK_INSTAGRAM] ?: false
            } else {
                prefs[Keys.REELS_BLOCK_ENABLED] ?: false
            },
            reelsBlockFacebook = if (prefs[Keys.HAS_PER_PLATFORM_REELS] == true) {
                prefs[Keys.REELS_BLOCK_FACEBOOK] ?: false
            } else {
                prefs[Keys.REELS_BLOCK_ENABLED] ?: false
            },
            reelsBlockYoutubeShorts = if (prefs[Keys.HAS_PER_PLATFORM_REELS] == true) {
                prefs[Keys.REELS_BLOCK_YOUTUBE_SHORTS] ?: false
            } else {
                prefs[Keys.REELS_BLOCK_ENABLED] ?: false
            },
            reelsBlockTikTok = if (prefs[Keys.HAS_PER_PLATFORM_REELS] == true) {
                prefs[Keys.REELS_BLOCK_TIKTOK] ?: false
            } else {
                prefs[Keys.REELS_BLOCK_ENABLED] ?: false
            },
            focusThemeId = prefs[Keys.FOCUS_THEME_ID] ?: "EMERALD",
            focusCustomImagePath = prefs[Keys.FOCUS_CUSTOM_IMAGE_PATH] ?: "",
            focusCustomAudioUri = prefs[Keys.FOCUS_CUSTOM_AUDIO_URI] ?: "",
            focusCustomAudioName = prefs[Keys.FOCUS_CUSTOM_AUDIO_NAME] ?: "",
            focusCustomNote = prefs[Keys.FOCUS_CUSTOM_NOTE] ?: "",
            focusLockEnabled = prefs[Keys.FOCUS_LOCK_ENABLED] ?: true,
            focusSessionDurationMinutes = (prefs[Keys.FOCUS_SESSION_DURATION_MIN] ?: 25).coerceIn(1, 480),
            focusSessionStartWallMillis = prefs[Keys.FOCUS_START_WALL_MS] ?: 0L,
            focusSessionStartElapsedMillis = prefs[Keys.FOCUS_START_ELAPSED_MS] ?: 0L,
            focusPomodoroEnabled = prefs[Keys.FOCUS_POMODORO_ENABLED] ?: false,
            focusPomodoroBreakMinutes = (prefs[Keys.FOCUS_POMODORO_BREAK_MIN] ?: 5).coerceIn(1, 60),
            focusDailyDateKey = prefs[Keys.FOCUS_DAILY_DATE_KEY] ?: "",
            focusDailyMinutes = if (prefs[Keys.FOCUS_DAILY_DATE_KEY] == todayKey) {
                (prefs[Keys.FOCUS_DAILY_MINUTES] ?: 0).coerceIn(0, 1440)
            } else {
                0
            },
            focusTotalSessions = (prefs[Keys.FOCUS_TOTAL_SESSIONS] ?: 0).coerceAtLeast(0),
            focusAntiCheatWarning = prefs[Keys.FOCUS_ANTI_CHEAT_WARNING] ?: "",
            focusMaskedCodename = prefs[Keys.FOCUS_MASKED_CODENAME] ?: "",
            focusModeEnabled = prefs[Keys.FOCUS_REMOTE_ENABLED] ?: true,
            focusLeaderboardEnabled = prefs[Keys.FOCUS_LEADERBOARD_ENABLED] ?: true,
            focusLeaderboardDifficulty = prefs[Keys.FOCUS_LEADERBOARD_DIFFICULTY] ?: "BALANCED",
            focusDailyTargetHours = (prefs[Keys.FOCUS_DAILY_TARGET_HOURS] ?: 4).coerceIn(1, 12),
            focusChallengeTitle = (prefs[Keys.FOCUS_CHALLENGE_TITLE] ?: "Daily Deep Study Sprint")
                .ifBlank { "Daily Deep Study Sprint" },
            focusLeaderboardCustomNames = prefs[Keys.FOCUS_LEADERBOARD_CUSTOM_NAMES] ?: "",
            visualShieldConfig = parseVisualShieldConfig(prefs[Keys.VISUAL_SHIELD_CONFIG_JSON], todayKey),
            launchIntroEnabled = prefs[Keys.LAUNCH_INTRO_ENABLED] ?: true,
            prayerSilenceEnabled = prefs[Keys.PRAYER_SILENCE_ENABLED] ?: false,
            prayerSilenceWaqts = if (prefs[Keys.HAS_CUSTOM_PRAYER_SILENCE_WAQTS] == true) {
                prefs[Keys.PRAYER_SILENCE_WAQTS] ?: emptySet()
            } else {
                GuardSettingsState.DEFAULT_PRAYER_SILENCE_WAQTS
            },
            prayerSilenceDurationMin = (prefs[Keys.PRAYER_SILENCE_DURATION_MIN] ?: 25).coerceIn(0, 240),
            prayerSilenceStartOffsets = StrictLockPolicyEngine.parseIntMap(prefs[Keys.PRAYER_SILENCE_START_OFFSETS_JSON]),
            prayerSilenceWaqtDurations = StrictLockPolicyEngine.parseIntMap(prefs[Keys.PRAYER_SILENCE_WAQT_DURATIONS_JSON]),
            prayerSilencePreviousFilter = prefs[Keys.PRAYER_SILENCE_PREVIOUS_FILTER] ?: -1,
            localVpnEnabled = prefs[Keys.LOCAL_VPN_ENABLED] ?: false,
            localVpnBlockGambling = prefs[Keys.LOCAL_VPN_BLOCK_GAMBLING] ?: true,
            localVpnBlockedCount = (prefs[Keys.LOCAL_VPN_BLOCKED_COUNT] ?: 0).coerceAtLeast(0),
            localVpnLastBlockedDomain = prefs[Keys.LOCAL_VPN_LAST_DOMAIN] ?: "",
            detoxVeilEnabled = prefs[Keys.DETOX_VEIL_ENABLED] ?: false,
            detoxVeilScheduled = prefs[Keys.DETOX_VEIL_SCHEDULED] ?: false,
            detoxVeilStartMinute = (prefs[Keys.DETOX_VEIL_START_MIN] ?: (22 * 60)).coerceIn(0, 1439),
            detoxVeilEndMinute = (prefs[Keys.DETOX_VEIL_END_MIN] ?: (6 * 60)).coerceIn(0, 1439),
            detoxVeilIntensity = (prefs[Keys.DETOX_VEIL_INTENSITY] ?: 0.45f).coerceIn(0.18f, 0.78f),
            postureGuardEnabled = prefs[Keys.POSTURE_GUARD_ENABLED] ?: false,
            breathingFrictionEnabled = prefs[Keys.BREATHING_FRICTION_ENABLED] ?: false,
            tasbihCount = (prefs[Keys.TASBIH_COUNT] ?: 0).coerceAtLeast(0),
            tasbihTarget = (prefs[Keys.TASBIH_TARGET] ?: 33).coerceAtLeast(0),
            tasbihTotalAllTime = (prefs[Keys.TASBIH_TOTAL_ALL_TIME] ?: 0).coerceAtLeast(0),
            khatamPagesRead = (prefs[Keys.KHATAM_PAGES_READ] ?: 0).coerceIn(0, 604),
            khatamTargetDays = (prefs[Keys.KHATAM_TARGET_DAYS] ?: 30).coerceIn(1, 365),
            sabbathSilentEnabled = prefs[Keys.SABBATH_SILENT_ENABLED] ?: false,
            sabbathDayOfWeek = (prefs[Keys.SABBATH_DAY_OF_WEEK] ?: java.util.Calendar.SUNDAY).coerceIn(1, 7),
            sabbathStartMinute = (prefs[Keys.SABBATH_START_MIN] ?: (8 * 60)).coerceIn(0, 1439),
            sabbathEndMinute = (prefs[Keys.SABBATH_END_MIN] ?: (20 * 60)).coerceIn(0, 1439),
            mindfulLoopEnabled = prefs[Keys.MINDFUL_LOOP_ENABLED] ?: false,
            mindfulLoopSensitivity = prefs[Keys.MINDFUL_LOOP_SENSITIVITY] ?: "BALANCED",
            mindfulLoopCooldownMinutes = (prefs[Keys.MINDFUL_LOOP_COOLDOWN_MIN] ?: 2).coerceIn(1, 10),
            mindfulLoopLateNightBoost = prefs[Keys.MINDFUL_LOOP_LATE_NIGHT_BOOST] ?: true,
            mindfulLoopDailyPickups = if (prefs[Keys.MINDFUL_LOOP_DAY_KEY] == todayDateKeyNow()) {
                (prefs[Keys.MINDFUL_LOOP_DAILY_PICKUPS] ?: 0).coerceAtLeast(0)
            } else 0,
            mindfulLoopDailyGhostChecks = if (prefs[Keys.MINDFUL_LOOP_DAY_KEY] == todayDateKeyNow()) {
                (prefs[Keys.MINDFUL_LOOP_DAILY_GHOSTS] ?: 0).coerceAtLeast(0)
            } else 0,
            mindfulLoopDailyBlockedLoops = if (prefs[Keys.MINDFUL_LOOP_DAY_KEY] == todayDateKeyNow()) {
                (prefs[Keys.MINDFUL_LOOP_DAILY_BLOCKED] ?: 0).coerceAtLeast(0)
            } else 0,
            mindfulLoopDailyTriggeredLoops = if (prefs[Keys.MINDFUL_LOOP_DAY_KEY] == todayDateKeyNow()) {
                (prefs[Keys.MINDFUL_LOOP_DAILY_TRIGGERED] ?: 0).coerceAtLeast(0)
            } else 0,
            mindfulLoopDailyNoNotifChecks = if (prefs[Keys.MINDFUL_LOOP_DAY_KEY] == todayDateKeyNow()) {
                (prefs[Keys.MINDFUL_LOOP_DAILY_NO_NOTIF] ?: 0).coerceAtLeast(0)
            } else 0,
            mindfulLoopDailyMinutesSaved = if (prefs[Keys.MINDFUL_LOOP_DAY_KEY] == todayDateKeyNow()) {
                (prefs[Keys.MINDFUL_LOOP_DAILY_SAVED_MIN] ?: 0).coerceAtLeast(0)
            } else 0,
            mindfulLoopDailyPeakRisk = if (prefs[Keys.MINDFUL_LOOP_DAY_KEY] == todayDateKeyNow()) {
                (prefs[Keys.MINDFUL_LOOP_DAILY_PEAK_RISK] ?: 0).coerceIn(0, 100)
            } else 0,
            mindfulLoopHourlyHabitHistogram = prefs[Keys.MINDFUL_LOOP_HOURLY_HISTOGRAM] ?: "",
            mindfulLoopDayKey = prefs[Keys.MINDFUL_LOOP_DAY_KEY] ?: todayDateKeyNow(),
            mindfulLoopCooldownUntilMillis = (prefs[Keys.MINDFUL_LOOP_COOLDOWN_UNTIL] ?: 0L).coerceAtLeast(0L),
            campusRole = prefs[Keys.CAMPUS_ROLE] ?: "NONE",
            campusInstId = prefs[Keys.CAMPUS_INST_ID] ?: "",
            campusInstName = prefs[Keys.CAMPUS_INST_NAME] ?: "",
            campusInstType = prefs[Keys.CAMPUS_INST_TYPE] ?: "SCHOOL",
            campusClassId = prefs[Keys.CAMPUS_CLASS_ID] ?: "",
            campusClassName = prefs[Keys.CAMPUS_CLASS_NAME] ?: "",
            campusRollNumber = prefs[Keys.CAMPUS_ROLL_NUMBER] ?: "",
            campusProtectionLocked = prefs[Keys.CAMPUS_PROTECTION_LOCKED] ?: false,
            campusAdultBlockForced = prefs[Keys.CAMPUS_ADULT_BLOCK_FORCED] ?: false,
            campusReelsBlockForced = prefs[Keys.CAMPUS_REELS_BLOCK_FORCED] ?: false,
            campusYoutubeStudyForced = prefs[Keys.CAMPUS_YOUTUBE_STUDY_FORCED] ?: false,
            campusExamLockActive = prefs[Keys.CAMPUS_EXAM_LOCK_ACTIVE] ?: false,
            campusExamLockUntilMillis = prefs[Keys.CAMPUS_EXAM_LOCK_UNTIL] ?: 0L,
            campusExamLockLabel = prefs[Keys.CAMPUS_EXAM_LOCK_LABEL] ?: "",
            campusScheduleEnabled = prefs[Keys.CAMPUS_SCHEDULE_ENABLED] ?: false,
            campusScheduleStartMinute = (prefs[Keys.CAMPUS_SCHEDULE_START_MIN] ?: (9 * 60)).coerceIn(0, 1439),
            campusScheduleEndMinute = (prefs[Keys.CAMPUS_SCHEDULE_END_MIN] ?: (14 * 60)).coerceIn(0, 1439),
            campusScheduleDays = com.example.campus.InstitutionPolicyEngine.parseIntSet(prefs[Keys.CAMPUS_SCHEDULE_DAYS]),
            campusDailyLimitMinutes = (prefs[Keys.CAMPUS_DAILY_LIMIT_MIN] ?: 0).coerceIn(0, 720),
            campusBlockedDomains = prefs[Keys.CAMPUS_BLOCKED_DOMAINS] ?: emptySet(),
            campusBlockedPackages = prefs[Keys.CAMPUS_BLOCKED_PACKAGES] ?: emptySet(),
            campusIndividualPaused = prefs[Keys.CAMPUS_INDIVIDUAL_PAUSED] ?: false,
            campusApprovedExceptionUntilMillis = prefs[Keys.CAMPUS_EXCEPTION_UNTIL] ?: 0L,
            campusLastNoticeTitle = prefs[Keys.CAMPUS_LAST_NOTICE_TITLE] ?: "",
            campusLastNoticeMessage = prefs[Keys.CAMPUS_LAST_NOTICE_MSG] ?: "",
            campusExtendedPoliciesJson = prefs[Keys.CAMPUS_EXTENDED_POLICIES_JSON] ?: "",
            blockedWebCategories = prefs[Keys.BLOCKED_WEB_CATEGORIES] ?: emptySet(),
            recurringSchedulesJson = prefs[Keys.RECURRING_SCHEDULES_JSON] ?: "",
            emergencyCodesJson = prefs[Keys.EMERGENCY_CODES_JSON] ?: ""
        )
    }

    suspend fun getSnapshot(): GuardSettingsState = settingsFlow.first()

    private fun isFeatureLockedInPrefs(
        prefs: androidx.datastore.preferences.core.Preferences,
        featureKey: String,
        nowMillis: Long
    ): Boolean {
        val strictUntil = prefs[Keys.STRICT_MODE_UNLOCK_AT] ?: 0L
        val featureLocks = StrictLockPolicyEngine.parseFeatureLockMap(prefs[Keys.FEATURE_LOCKS_JSON])
        return !StrictLockPolicyEngine.canModifyFeature(featureKey, strictUntil, featureLocks, nowMillis)
    }

    suspend fun setProtectionEnabled(enabled: Boolean) {
        val now = System.currentTimeMillis()
        context.guardDataStore.edit { prefs ->
            prefs.remove(Keys.LEGACY_PERMANENT_ANTI_REMOVAL)
            val childLocked = (prefs[Keys.PARENTAL_ROLE] == "CHILD") && (prefs[Keys.CHILD_PROTECTION_LOCKED] ?: false)
            val timeLocked = isFeatureLockedInPrefs(prefs, FeatureLockKeys.STRICT_SHIELD, now)
            if ((!childLocked && !timeLocked) || enabled) {
                prefs[Keys.PROTECTION_ENABLED] = enabled
            }
        }
    }

    suspend fun setBlockAllAdultWebsites(enabled: Boolean) {
        val now = System.currentTimeMillis()
        context.guardDataStore.edit { prefs ->
            prefs.remove(Keys.LEGACY_PERMANENT_ANTI_REMOVAL)
            val childLocked = (prefs[Keys.PARENTAL_ROLE] == "CHILD") &&
                ((prefs[Keys.CHILD_PROTECTION_LOCKED] ?: false) || (prefs[Keys.CHILD_FORCED_SHIELD] ?: false))
            val timeLocked = isFeatureLockedInPrefs(prefs, FeatureLockKeys.ADULT_WEBSITES, now)
            if ((!childLocked && !timeLocked) || enabled) {
                prefs[Keys.BLOCK_ALL_ADULT_WEBSITES] = enabled
            }
        }
    }

    suspend fun setAdultBlurEnabled(enabled: Boolean) {
        val now = System.currentTimeMillis()
        context.guardDataStore.edit { prefs ->
            prefs.remove(Keys.LEGACY_PERMANENT_ANTI_REMOVAL)
            val childLocked = (prefs[Keys.PARENTAL_ROLE] == "CHILD") &&
                ((prefs[Keys.CHILD_PROTECTION_LOCKED] ?: false) || (prefs[Keys.CHILD_FORCED_SHIELD] ?: false))
            val strictLocked = StrictLockPolicyEngine.isLocked(prefs[Keys.STRICT_MODE_UNLOCK_AT] ?: 0L, now)
            if ((!childLocked && !strictLocked) || enabled) {
                prefs[Keys.ADULT_BLUR_ENABLED] = enabled
            }
        }
    }

    suspend fun setVisualDetectionEnabled(enabled: Boolean) {
        val now = System.currentTimeMillis()
        context.guardDataStore.edit { prefs ->
            prefs.remove(Keys.LEGACY_PERMANENT_ANTI_REMOVAL)
            val childLocked = (prefs[Keys.PARENTAL_ROLE] == "CHILD") && (prefs[Keys.CHILD_PROTECTION_LOCKED] ?: false)
            val timeLocked = isFeatureLockedInPrefs(prefs, FeatureLockKeys.VISUAL_DETECTION, now)
            if ((!childLocked && !timeLocked) || enabled) {
                prefs[Keys.VISUAL_DETECTION_ENABLED] = enabled
            }
        }
    }

    suspend fun setAntiTamperEnabled(enabled: Boolean) {
        val now = System.currentTimeMillis()
        context.guardDataStore.edit { prefs ->
            prefs.remove(Keys.LEGACY_PERMANENT_ANTI_REMOVAL)
            val childLocked = (prefs[Keys.PARENTAL_ROLE] == "CHILD") && (prefs[Keys.CHILD_PROTECTION_LOCKED] ?: false)
            val strictUntil = prefs[Keys.STRICT_MODE_UNLOCK_AT] ?: 0L
            val strictUninstallLocked = StrictLockPolicyEngine.isLocked(strictUntil, now) &&
                (prefs[Keys.STRICT_BLOCK_UNINSTALL] ?: false)
            val featureLocks = StrictLockPolicyEngine.parseFeatureLockMap(prefs[Keys.FEATURE_LOCKS_JSON])
            val featureLocked = StrictLockPolicyEngine.isLocked(featureLocks[FeatureLockKeys.ANTI_TAMPER] ?: 0L, now)
            if ((!childLocked && !strictUninstallLocked && !featureLocked) || enabled) {
                prefs[Keys.ANTI_TAMPER_ENABLED] = enabled
                if (enabled) {
                    prefs[Keys.PROTECTION_ENABLED] = true
                }
            }
        }
    }

    suspend fun setCustomFilterFiveHourLock(enabled: Boolean) {
        val now = System.currentTimeMillis()
        context.guardDataStore.edit { prefs ->
            val timeLocked = isFeatureLockedInPrefs(prefs, FeatureLockKeys.CUSTOM_FILTERS, now)
            if (!timeLocked || enabled) {
                prefs[Keys.CUSTOM_FILTER_FIVE_HOUR] = enabled
            }
        }
    }

    suspend fun setReelsBlockEnabled(enabled: Boolean) {
        val now = System.currentTimeMillis()
        context.guardDataStore.edit { prefs ->
            val childLocked = (prefs[Keys.PARENTAL_ROLE] == "CHILD") &&
                ((prefs[Keys.CHILD_PROTECTION_LOCKED] ?: false) || (prefs[Keys.CHILD_FORCED_REELS_BLOCK] ?: false))
            val strictLocked = StrictLockPolicyEngine.isLocked(prefs[Keys.STRICT_MODE_UNLOCK_AT] ?: 0L, now)
            if ((!childLocked && !strictLocked) || enabled) {
                prefs[Keys.HAS_PER_PLATFORM_REELS] = true
                if (enabled) {
                    prefs[Keys.REELS_BLOCK_INSTAGRAM] = true
                    prefs[Keys.REELS_BLOCK_FACEBOOK] = true
                    prefs[Keys.REELS_BLOCK_YOUTUBE_SHORTS] = true
                    prefs[Keys.REELS_BLOCK_TIKTOK] = true
                    prefs[Keys.REELS_BLOCK_ENABLED] = true
                } else {
                    if (!isFeatureLockedInPrefs(prefs, FeatureLockKeys.REELS_INSTAGRAM, now)) {
                        prefs[Keys.REELS_BLOCK_INSTAGRAM] = false
                    }
                    if (!isFeatureLockedInPrefs(prefs, FeatureLockKeys.REELS_FACEBOOK, now)) {
                        prefs[Keys.REELS_BLOCK_FACEBOOK] = false
                    }
                    if (!isFeatureLockedInPrefs(prefs, FeatureLockKeys.REELS_YOUTUBE_SHORTS, now)) {
                        prefs[Keys.REELS_BLOCK_YOUTUBE_SHORTS] = false
                    }
                    if (!isFeatureLockedInPrefs(prefs, FeatureLockKeys.REELS_TIKTOK, now)) {
                        prefs[Keys.REELS_BLOCK_TIKTOK] = false
                    }
                    val anyActive = (prefs[Keys.REELS_BLOCK_INSTAGRAM] ?: false) ||
                        (prefs[Keys.REELS_BLOCK_FACEBOOK] ?: false) ||
                        (prefs[Keys.REELS_BLOCK_YOUTUBE_SHORTS] ?: false) ||
                        (prefs[Keys.REELS_BLOCK_TIKTOK] ?: false)
                    prefs[Keys.REELS_BLOCK_ENABLED] = anyActive
                }
            }
        }
    }

    suspend fun setReelsPlatformEnabled(platformFeatureKey: String, enabled: Boolean) {
        val prefKey = when (platformFeatureKey) {
            FeatureLockKeys.REELS_INSTAGRAM -> Keys.REELS_BLOCK_INSTAGRAM
            FeatureLockKeys.REELS_FACEBOOK -> Keys.REELS_BLOCK_FACEBOOK
            FeatureLockKeys.REELS_YOUTUBE_SHORTS -> Keys.REELS_BLOCK_YOUTUBE_SHORTS
            FeatureLockKeys.REELS_TIKTOK -> Keys.REELS_BLOCK_TIKTOK
            else -> return
        }
        val now = System.currentTimeMillis()
        context.guardDataStore.edit { prefs ->
            val childLocked = (prefs[Keys.PARENTAL_ROLE] == "CHILD") &&
                ((prefs[Keys.CHILD_PROTECTION_LOCKED] ?: false) || (prefs[Keys.CHILD_FORCED_REELS_BLOCK] ?: false))
            val timeLocked = isFeatureLockedInPrefs(prefs, platformFeatureKey, now)
            if ((!childLocked && !timeLocked) || enabled) {
                val legacy = prefs[Keys.REELS_BLOCK_ENABLED] ?: false
                if (prefs[Keys.HAS_PER_PLATFORM_REELS] != true) {
                    prefs[Keys.REELS_BLOCK_INSTAGRAM] = legacy
                    prefs[Keys.REELS_BLOCK_FACEBOOK] = legacy
                    prefs[Keys.REELS_BLOCK_YOUTUBE_SHORTS] = legacy
                    prefs[Keys.REELS_BLOCK_TIKTOK] = legacy
                    prefs[Keys.HAS_PER_PLATFORM_REELS] = true
                }
                prefs[prefKey] = enabled
                val anyActive = (prefs[Keys.REELS_BLOCK_INSTAGRAM] ?: false) ||
                    (prefs[Keys.REELS_BLOCK_FACEBOOK] ?: false) ||
                    (prefs[Keys.REELS_BLOCK_YOUTUBE_SHORTS] ?: false) ||
                    (prefs[Keys.REELS_BLOCK_TIKTOK] ?: false)
                prefs[Keys.REELS_BLOCK_ENABLED] = anyActive
            }
        }
    }

    // Dedicated Parental Control (Parent Controller vs Child Protected Mode) mutations
    suspend fun setParentalRole(role: String) {
        val normalized = if (role == "PARENT" || role == "CHILD") role else "NONE"
        context.guardDataStore.edit { prefs ->
            prefs[Keys.PARENTAL_ROLE] = normalized
        }
    }

    suspend fun setParentalPin(pinHash: String, pinSalt: String) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.PARENTAL_PIN_HASH] = pinHash
            prefs[Keys.PARENTAL_PIN_SALT] = pinSalt
        }
    }

    suspend fun clearParentalPin() {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.PARENTAL_PIN_HASH] = ""
            prefs[Keys.PARENTAL_PIN_SALT] = ""
        }
    }

    suspend fun setChildPairingInfo(
        pairingCode: String,
        linkedParentUid: String,
        linkedParentName: String
    ) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.CHILD_PAIRING_CODE] = pairingCode.trim().uppercase(Locale.US).take(12)
            prefs[Keys.LINKED_PARENT_UID] = linkedParentUid.trim().take(128)
            prefs[Keys.LINKED_PARENT_NAME] = linkedParentName.trim().take(80)
        }
    }

    suspend fun applyChildParentalPolicy(
        protectionLocked: Boolean,
        forcedShield: Boolean,
        forcedReelsBlock: Boolean,
        forcedYouTubeStudy: Boolean,
        instantLocked: Boolean,
        dailyLimitMinutes: Int,
        bedtimeEnabled: Boolean,
        bedtimeStartMinute: Int,
        bedtimeEndMinute: Int,
        blockedDomains: Set<String>
    ) {
        val normalizedDomains = blockedDomains
            .asSequence()
            .map { AdultFilterEngine.normalizeDomainInput(it) }
            .filter { it.length >= 3 }
            .take(50)
            .toSet()
        context.guardDataStore.edit { prefs ->
            prefs[Keys.CHILD_PROTECTION_LOCKED] = protectionLocked
            prefs[Keys.CHILD_FORCED_SHIELD] = forcedShield
            prefs[Keys.CHILD_FORCED_REELS_BLOCK] = forcedReelsBlock
            prefs[Keys.CHILD_FORCED_YOUTUBE_STUDY] = forcedYouTubeStudy
            prefs[Keys.CHILD_INSTANT_LOCKED] = instantLocked
            prefs[Keys.CHILD_DAILY_LIMIT_MIN] = dailyLimitMinutes.coerceIn(0, 720)
            prefs[Keys.CHILD_BEDTIME_ENABLED] = bedtimeEnabled
            prefs[Keys.CHILD_BEDTIME_START_MIN] = bedtimeStartMinute.coerceIn(0, 1439)
            prefs[Keys.CHILD_BEDTIME_END_MIN] = bedtimeEndMinute.coerceIn(0, 1439)
            prefs[Keys.CHILD_BLOCKED_DOMAINS] = normalizedDomains
            if (forcedShield) {
                prefs[Keys.PROTECTION_ENABLED] = true
                prefs[Keys.BLOCK_ALL_ADULT_WEBSITES] = true
                prefs[Keys.ANTI_TAMPER_ENABLED] = true
            }
            if (forcedReelsBlock) {
                prefs[Keys.REELS_BLOCK_ENABLED] = true
            }
            if (forcedYouTubeStudy) {
                prefs[Keys.YOUTUBE_STUDY_MODE_ENABLED] = true
            }
        }
    }

    suspend fun resetParentalControl() {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.PARENTAL_ROLE] = "NONE"
            prefs[Keys.PARENTAL_PIN_HASH] = ""
            prefs[Keys.PARENTAL_PIN_SALT] = ""
            prefs[Keys.LINKED_PARENT_UID] = ""
            prefs[Keys.LINKED_PARENT_NAME] = ""
            prefs[Keys.CHILD_PAIRING_CODE] = ""
            prefs[Keys.CHILD_PROTECTION_LOCKED] = false
            prefs[Keys.CHILD_FORCED_SHIELD] = false
            prefs[Keys.CHILD_FORCED_REELS_BLOCK] = false
            prefs[Keys.CHILD_FORCED_YOUTUBE_STUDY] = false
            prefs[Keys.CHILD_INSTANT_LOCKED] = false
            prefs[Keys.CHILD_DAILY_LIMIT_MIN] = 0
            prefs[Keys.CHILD_BEDTIME_ENABLED] = false
            prefs[Keys.CHILD_BLOCKED_DOMAINS] = emptySet()
        }
    }

    suspend fun startFocusSession(
        endMillis: Long,
        label: String,
        lockInApp: Boolean = false,
        durationMinutes: Int = 25,
        startWallMillis: Long = 0L,
        startElapsedMillis: Long = 0L
    ) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.FOCUS_SESSION_END_MILLIS] = endMillis
            prefs[Keys.FOCUS_SESSION_LABEL] = label
            prefs[Keys.FOCUS_LOCK_ENABLED] = lockInApp
            prefs[Keys.FOCUS_SESSION_DURATION_MIN] = durationMinutes.coerceIn(1, 480)
            prefs[Keys.FOCUS_START_WALL_MS] = startWallMillis.coerceAtLeast(0L)
            prefs[Keys.FOCUS_START_ELAPSED_MS] = startElapsedMillis.coerceAtLeast(0L)
            prefs[Keys.FOCUS_ANTI_CHEAT_WARNING] = ""
        }
    }

    suspend fun stopFocusSession(
        verifiedMinutesEarned: Int = 0,
        dayKey: String = "",
        antiCheatWarning: String = ""
    ) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.FOCUS_SESSION_END_MILLIS] = 0L
            prefs[Keys.FOCUS_SESSION_LABEL] = ""
            prefs[Keys.FOCUS_START_WALL_MS] = 0L
            prefs[Keys.FOCUS_START_ELAPSED_MS] = 0L
            if (antiCheatWarning.isNotBlank()) {
                prefs[Keys.FOCUS_ANTI_CHEAT_WARNING] = antiCheatWarning.take(220)
            }
            if (verifiedMinutesEarned > 0 && dayKey.isNotBlank()) {
                val prevKey = prefs[Keys.FOCUS_DAILY_DATE_KEY] ?: ""
                val prevMins = if (prevKey == dayKey) (prefs[Keys.FOCUS_DAILY_MINUTES] ?: 0) else 0
                prefs[Keys.FOCUS_DAILY_DATE_KEY] = dayKey
                prefs[Keys.FOCUS_DAILY_MINUTES] = (prevMins + verifiedMinutesEarned).coerceIn(0, 1440)
                prefs[Keys.FOCUS_TOTAL_SESSIONS] = (prefs[Keys.FOCUS_TOTAL_SESSIONS] ?: 0) + 1
            }
        }
    }

    suspend fun setFocusPomodoroConfig(enabled: Boolean, breakMinutes: Int) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.FOCUS_POMODORO_ENABLED] = enabled
            prefs[Keys.FOCUS_POMODORO_BREAK_MIN] = breakMinutes.coerceIn(1, 60)
        }
    }

    suspend fun clearFocusAntiCheatWarning() {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.FOCUS_ANTI_CHEAT_WARNING] = ""
        }
    }

    suspend fun ensureFocusMaskedCodename(codename: String) {
        val clean = codename.trim().take(24)
        if (clean.isBlank()) return
        context.guardDataStore.edit { prefs ->
            if ((prefs[Keys.FOCUS_MASKED_CODENAME] ?: "").isBlank()) {
                prefs[Keys.FOCUS_MASKED_CODENAME] = clean
            }
        }
    }

    suspend fun setFocusCustomImagePath(path: String) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.FOCUS_CUSTOM_IMAGE_PATH] = path
        }
    }

    suspend fun setFocusCustomAudio(uri: String, displayName: String) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.FOCUS_CUSTOM_AUDIO_URI] = uri
            prefs[Keys.FOCUS_CUSTOM_AUDIO_NAME] = displayName.take(80)
        }
    }

    suspend fun setFocusCustomNote(note: String) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.FOCUS_CUSTOM_NOTE] = note.take(300)
        }
    }

    suspend fun setFocusLockEnabled(enabled: Boolean) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.FOCUS_LOCK_ENABLED] = enabled
        }
    }

    suspend fun setFocusDefaultDurationMinutes(minutes: Int) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.FOCUS_SESSION_DURATION_MIN] = minutes.coerceIn(1, 480)
        }
    }

    suspend fun setLaunchIntroEnabled(enabled: Boolean) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.LAUNCH_INTRO_ENABLED] = enabled
        }
    }

    suspend fun setLanguage(languageCode: String) {
        val normalized = com.attarprohori.shared.GlobalLanguageCatalog.normalizeCode(languageCode)
        context.guardDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = normalized
        }
    }

    suspend fun markDailyChallengeCompleted(todayKey: String, yesterdayKey: String) {
        context.guardDataStore.edit { prefs ->
            val lastDate = prefs[Keys.DAILY_CHALLENGE_DATE] ?: ""
            if (lastDate == todayKey) return@edit
            val currentStreak = prefs[Keys.DAILY_CHALLENGE_STREAK] ?: 0
            val nextStreak = if (lastDate == yesterdayKey) currentStreak + 1 else 1
            prefs[Keys.DAILY_CHALLENGE_DATE] = todayKey
            prefs[Keys.DAILY_CHALLENGE_STREAK] = nextStreak
        }
    }

    // Smart Study Lock & Log mutations
    suspend fun updateStudyLockConfig(
        enabled: Boolean,
        targetMinutes: Int,
        allDay: Boolean,
        windowStartMinute: Int,
        windowEndMinute: Int,
        blockAllNonComm: Boolean
    ) {
        val now = System.currentTimeMillis()
        context.guardDataStore.edit { prefs ->
            val currentTier = StudyPlanTier.fromCode(prefs[Keys.STUDY_PLAN_TIER])
            val lockedUntil = prefs[Keys.STUDY_PLAN_LOCKED_UNTIL] ?: 0L
            val isPlanLocked = (currentTier != StudyPlanTier.NONE && lockedUntil > now) ||
                isFeatureLockedInPrefs(prefs, FeatureLockKeys.STUDY_LOCK, now)
            val existingTarget = (prefs[Keys.STUDY_TARGET_MINUTES] ?: 60).coerceIn(5, 720)

            prefs[Keys.STUDY_LOCK_ENABLED] = if (isPlanLocked) true else enabled
            prefs[Keys.STUDY_TARGET_MINUTES] = if (isPlanLocked) {
                maxOf(existingTarget, targetMinutes.coerceIn(5, 720))
            } else {
                targetMinutes.coerceIn(5, 720)
            }
            prefs[Keys.STUDY_SCHEDULE_ALL_DAY] = allDay
            prefs[Keys.STUDY_WINDOW_START_MIN] = windowStartMinute.coerceIn(0, 1439)
            prefs[Keys.STUDY_WINDOW_END_MIN] = windowEndMinute.coerceIn(0, 1439)
            prefs[Keys.STUDY_BLOCK_ALL_NON_COMM] = blockAllNonComm
        }
    }

    suspend fun lockStudyPlan(
        tier: StudyPlanTier,
        targetMinutes: Int,
        allDay: Boolean,
        windowStartMinute: Int,
        windowEndMinute: Int,
        blockAllNonComm: Boolean
    ): Boolean {
        if (tier == StudyPlanTier.NONE) return false
        val now = System.currentTimeMillis()
        var lockedSuccess = false
        context.guardDataStore.edit { prefs ->
            val existingTier = StudyPlanTier.fromCode(prefs[Keys.STUDY_PLAN_TIER])
            val existingUntil = prefs[Keys.STUDY_PLAN_LOCKED_UNTIL] ?: 0L
            if (existingTier != StudyPlanTier.NONE && existingUntil > now) {
                return@edit
            }
            val lockUntil = now + tier.durationDays * 24L * 60L * 60L * 1000L
            prefs[Keys.STUDY_PLAN_TIER] = tier.name
            prefs[Keys.STUDY_PLAN_LOCKED_UNTIL] = lockUntil
            prefs[Keys.STUDY_LOCK_ENABLED] = true
            prefs[Keys.STUDY_TARGET_MINUTES] = targetMinutes.coerceIn(15, 720)
            prefs[Keys.STUDY_SCHEDULE_ALL_DAY] = allDay
            prefs[Keys.STUDY_WINDOW_START_MIN] = windowStartMinute.coerceIn(0, 1439)
            prefs[Keys.STUDY_WINDOW_END_MIN] = windowEndMinute.coerceIn(0, 1439)
            prefs[Keys.STUDY_BLOCK_ALL_NON_COMM] = blockAllNonComm
            lockedSuccess = true
        }
        return lockedSuccess
    }

    suspend fun toggleAllowedCommunicationApp(packageName: String, allowed: Boolean) {
        context.guardDataStore.edit { prefs ->
            val current = if (prefs[Keys.HAS_CUSTOM_COMM_LIST] == true) {
                (prefs[Keys.ALLOWED_COMM_PACKAGES] ?: emptySet()).toMutableSet()
            } else {
                AdultFilterEngine.defaultCommunicationPackages.toMutableSet()
            }
            if (allowed) current.add(packageName) else current.remove(packageName)
            prefs[Keys.HAS_CUSTOM_COMM_LIST] = true
            prefs[Keys.ALLOWED_COMM_PACKAGES] = current
        }
    }

    suspend fun recordStudyProgress(
        durationSeconds: Int,
        subject: String,
        source: String,
        appendLog: Boolean,
        logDurationSeconds: Int = durationSeconds
    ) {
        val addSec = durationSeconds.coerceAtLeast(0)
        val entrySec = logDurationSeconds.coerceAtLeast(0)
        if (addSec == 0 && (!appendLog || entrySec == 0)) return
        val todayKey = todayDateKeyNow()
        val now = System.currentTimeMillis()
        context.guardDataStore.edit { prefs ->
            if (addSec > 0) {
                val storedDate = prefs[Keys.TODAY_STUDY_DATE_KEY] ?: ""
                val prevToday = if (storedDate == todayKey) (prefs[Keys.TODAY_STUDY_SECONDS] ?: 0) else 0
                prefs[Keys.TODAY_STUDY_DATE_KEY] = todayKey
                prefs[Keys.TODAY_STUDY_SECONDS] = prevToday + addSec
                prefs[Keys.TOTAL_STUDY_SECONDS] = (prefs[Keys.TOTAL_STUDY_SECONDS] ?: 0) + addSec
            }

            if (appendLog && entrySec > 0) {
                val existing = parseStudyLogs(prefs[Keys.STUDY_LOGS_JSON]).toMutableList()
                val newEntry = StudyLogEntry(
                    id = now,
                    dateKey = todayKey,
                    timestampMillis = now,
                    durationSeconds = entrySec,
                    subject = subject.trim().ifEmpty { "General Study" }.take(60),
                    source = source.trim().ifEmpty { "Study Session" }.take(40)
                )
                existing.add(0, newEntry)
                prefs[Keys.STUDY_LOGS_JSON] = serializeStudyLogs(existing)
            }
        }
    }

    suspend fun applyCloudSubscriptionState(
        isPremium: Boolean,
        tier: String,
        expiresAtMillis: Long,
        suspended: Boolean,
        activeLicenseCode: String = ""
    ) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.IS_PREMIUM] = isPremium
            prefs[Keys.SUBSCRIPTION_TIER] = tier
            prefs[Keys.SUBSCRIPTION_EXPIRES_AT] = expiresAtMillis.coerceAtLeast(0L)
            prefs[Keys.ACCOUNT_SUSPENDED] = suspended
            prefs[Keys.ACTIVE_LICENSE_CODE] = activeLicenseCode
        }
    }

    suspend fun applyGlobalAppConfig(
        noticeTitle: String,
        noticeMessage: String,
        noticeActive: Boolean,
        domains: List<String>,
        keywords: List<String>,
        monthlyPriceBdt: Int = 0,
        yearlyPriceBdt: Int = 0,
        lifetimePriceBdt: Int = 0,
        bkashNumber: String = "",
        nagadNumber: String = "",
        supportContact: String = "yeaminunstoppable@gmail.com",
        focusModeEnabled: Boolean = true,
        focusLeaderboardEnabled: Boolean = true,
        focusLeaderboardDifficulty: String = "BALANCED",
        focusDailyTargetHours: Int = 4,
        focusChallengeTitle: String = "Daily Deep Study Sprint",
        focusLeaderboardCustomNames: String = ""
    ) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.GLOBAL_NOTICE_TITLE] = noticeTitle.take(100)
            prefs[Keys.GLOBAL_NOTICE_MESSAGE] = noticeMessage.take(600)
            prefs[Keys.GLOBAL_NOTICE_ACTIVE] = noticeActive
            prefs[Keys.GLOBAL_BLOCKED_DOMAINS] = domains
                .asSequence()
                .map { AdultFilterEngine.normalizeDomainInput(it) }
                .filter { it.length >= 2 }
                .take(200)
                .toSet()
            prefs[Keys.GLOBAL_BLOCKED_KEYWORDS] = keywords
                .asSequence()
                .map { it.trim().lowercase() }
                .filter { it.length >= 2 }
                .take(200)
                .toSet()
            prefs[Keys.MONTHLY_PRICE_BDT] = monthlyPriceBdt.coerceIn(0, 100_000)
            prefs[Keys.YEARLY_PRICE_BDT] = yearlyPriceBdt.coerceIn(0, 500_000)
            prefs[Keys.LIFETIME_PRICE_BDT] = lifetimePriceBdt.coerceIn(0, 1_000_000)
            prefs[Keys.BKASH_NUMBER] = bkashNumber.trim().take(30)
            prefs[Keys.NAGAD_NUMBER] = nagadNumber.trim().take(30)
            prefs[Keys.SUPPORT_CONTACT] = supportContact.trim().ifEmpty { "yeaminunstoppable@gmail.com" }.take(120)
            prefs[Keys.FOCUS_REMOTE_ENABLED] = focusModeEnabled
            prefs[Keys.FOCUS_LEADERBOARD_ENABLED] = focusLeaderboardEnabled
            prefs[Keys.FOCUS_LEADERBOARD_DIFFICULTY] = focusLeaderboardDifficulty.trim().uppercase().ifBlank { "BALANCED" }
            prefs[Keys.FOCUS_DAILY_TARGET_HOURS] = focusDailyTargetHours.coerceIn(1, 12)
            prefs[Keys.FOCUS_CHALLENGE_TITLE] = focusChallengeTitle.trim().take(60).ifBlank { "Daily Deep Study Sprint" }
            prefs[Keys.FOCUS_LEADERBOARD_CUSTOM_NAMES] = focusLeaderboardCustomNames.trim().take(300)
        }
    }

    suspend fun dismissGlobalNotice(signature: String) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.DISMISSED_NOTICE_SIGNATURE] = signature
        }
    }

    suspend fun startWakeUpVerification(
        alarmId: Int,
        isTestRing: Boolean,
        soundId: String,
        customUri: String?,
        initialStage: String = GuardSettingsState.WAKEUP_STAGE_MATH
    ) {
        context.guardDataStore.edit { prefs ->
            val currentStage = prefs[Keys.PENDING_WAKEUP_STAGE] ?: GuardSettingsState.WAKEUP_STAGE_NONE
            val prevAlarmId = prefs[Keys.PENDING_WAKEUP_ALARM_ID] ?: -1
            val nextStage = if (currentStage == GuardSettingsState.WAKEUP_STAGE_QR && prevAlarmId == alarmId) {
                GuardSettingsState.WAKEUP_STAGE_QR
            } else {
                initialStage
            }
            prefs[Keys.PENDING_WAKEUP_ALARM_ID] = alarmId
            prefs[Keys.PENDING_WAKEUP_STAGE] = nextStage
            prefs[Keys.PENDING_WAKEUP_IS_TEST_RING] = isTestRing
            prefs[Keys.PENDING_WAKEUP_SOUND_ID] = soundId
            prefs[Keys.PENDING_WAKEUP_CUSTOM_URI] = customUri.orEmpty()
        }
    }

    suspend fun advanceWakeUpToQr() {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.PENDING_WAKEUP_STAGE] = GuardSettingsState.WAKEUP_STAGE_QR
        }
    }

    suspend fun clearWakeUpVerification() {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.PENDING_WAKEUP_ALARM_ID] = -1
            prefs[Keys.PENDING_WAKEUP_STAGE] = GuardSettingsState.WAKEUP_STAGE_NONE
            prefs[Keys.PENDING_WAKEUP_IS_TEST_RING] = false
            prefs[Keys.PENDING_WAKEUP_SOUND_ID] = "dawn_chime"
            prefs[Keys.PENDING_WAKEUP_CUSTOM_URI] = ""
        }
    }

    // SOLDIER Prayer Accountability mutations
    suspend fun setSoldierEnabled(enabled: Boolean): Boolean {
        val now = System.currentTimeMillis()
        var applied = true
        context.guardDataStore.edit { prefs ->
            val strictUntil = prefs[Keys.SOLDIER_STRICT_LOCKED_UNTIL] ?: 0L
            if (!enabled && StrictLockPolicyEngine.isLocked(strictUntil, now)) {
                applied = false
                prefs[Keys.SOLDIER_ENABLED] = true
                return@edit
            }
            val wasEnabled = prefs[Keys.SOLDIER_ENABLED] ?: false
            prefs[Keys.SOLDIER_ENABLED] = enabled
            if (enabled && !wasEnabled) {
                prefs[Keys.SOLDIER_ACTIVATED_AT_MILLIS] = now
            }
        }
        return applied
    }

    /**
     * Activates an unbreakable SOLDIER Strict Mode commitment for 1..365 days.
     * Monotonic: if a strict lock is already active, it can only be extended, never shortened or cleared.
     * Also clears legacy Custom Mission Timer and Scheduled Daily Lock preferences.
     */
    suspend fun activateSoldierStrictLock(durationDays: Int): Long {
        val safeDays = durationDays.coerceIn(PrayerTimeEngine.MIN_STRICT_DAYS, PrayerTimeEngine.MAX_STRICT_DAYS)
        val now = System.currentTimeMillis()
        var finalUnlockAt = 0L
        context.guardDataStore.edit { prefs ->
            val existingUntil = prefs[Keys.SOLDIER_STRICT_LOCKED_UNTIL] ?: 0L
            finalUnlockAt = PrayerTimeEngine.computeStrictUnlockAtMillis(
                nowMillis = now,
                existingUnlockAtMillis = existingUntil,
                durationDays = safeDays
            )
            val wasEnabled = prefs[Keys.SOLDIER_ENABLED] ?: false
            prefs[Keys.SOLDIER_STRICT_LOCKED_UNTIL] = finalUnlockAt
            prefs[Keys.SOLDIER_STRICT_SELECTED_DAYS] = safeDays
            prefs[Keys.SOLDIER_ENABLED] = true
            if (!wasEnabled) {
                prefs[Keys.SOLDIER_ACTIVATED_AT_MILLIS] = now
            }
            // Clear removed legacy modes so stale prefs cannot lock unexpectedly
            prefs[Keys.SOLDIER_CUSTOM_TIMER_END] = 0L
            prefs[Keys.SOLDIER_CUSTOM_TIMER_LABEL] = ""
            prefs[Keys.SOLDIER_SCHEDULE_ENABLED] = false
        }
        return finalUnlockAt
    }

    suspend fun updateSoldierLocationAndMadhab(
        locationMode: String,
        city: String,
        country: String,
        countryCode: String,
        latitude: Double,
        longitude: Double,
        timezoneId: String,
        methodId: Int,
        madhab: String
    ) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.SOLDIER_LOCATION_MODE] = locationMode
            prefs[Keys.SOLDIER_CITY] = city.trim().ifEmpty { "Dhaka" }
            prefs[Keys.SOLDIER_COUNTRY] = country.trim()
            prefs[Keys.SOLDIER_COUNTRY_CODE] = countryCode.trim().uppercase(Locale.US).ifEmpty { "BD" }
            prefs[Keys.SOLDIER_LATITUDE] = latitude
            prefs[Keys.SOLDIER_LONGITUDE] = longitude
            prefs[Keys.SOLDIER_TIMEZONE_ID] = timezoneId.ifBlank { "Asia/Dhaka" }
            prefs[Keys.SOLDIER_METHOD_ID] = methodId
            prefs[Keys.SOLDIER_MADHAB] = PrayerMadhab.fromName(madhab).name
        }
    }

    suspend fun recordSoldierScheduleSynced(year: Int, source: String, syncedAtMillis: Long) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.SOLDIER_SCHEDULE_YEAR] = year
            prefs[Keys.SOLDIER_SCHEDULE_SOURCE] = source
            prefs[Keys.SOLDIER_LAST_SYNC_MILLIS] = syncedAtMillis
        }
    }

    suspend fun markSoldierPrayerCompleted(
        targetDateKey: String,
        waqtName: String,
        yesterdayDateKey: String
    ) {
        context.guardDataStore.edit { prefs ->
            val storedDate = prefs[Keys.SOLDIER_COMPLETED_DATE_KEY] ?: ""
            val storedSet = prefs[Keys.SOLDIER_COMPLETED_PRAYERS] ?: emptySet()

            if (targetDateKey == yesterdayDateKey && targetDateKey != storedDate && waqtName == PrayerWaqt.ISHA.name) {
                prefs[Keys.SOLDIER_PREV_DATE_KEY] = targetDateKey
                prefs[Keys.SOLDIER_PREV_ISHA_COMPLETED] = true
                return@edit
            }

            if (storedDate != targetDateKey) {
                if (storedDate == yesterdayDateKey) {
                    prefs[Keys.SOLDIER_PREV_DATE_KEY] = storedDate
                    prefs[Keys.SOLDIER_PREV_ISHA_COMPLETED] = PrayerWaqt.ISHA.name in storedSet
                }
                prefs[Keys.SOLDIER_COMPLETED_DATE_KEY] = targetDateKey
                prefs[Keys.SOLDIER_COMPLETED_PRAYERS] = setOf(waqtName)
            } else {
                prefs[Keys.SOLDIER_COMPLETED_PRAYERS] = storedSet + waqtName
            }
        }
    }

    // v2.0 Onboarding, Religion, Country/Cohort, Night Curfew & YouTube Study mutations
    suspend fun saveUserProfileOnboarding(
        religion: AppReligion,
        countryCode: String,
        countryName: String,
        studyGroup: String,
        completed: Boolean = true
    ) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.USER_RELIGION] = religion.name
            prefs[Keys.USER_COUNTRY_CODE] = countryCode.trim().uppercase(Locale.US).ifEmpty { "BD" }
            prefs[Keys.USER_COUNTRY_NAME] = countryName.trim().ifEmpty { "Bangladesh" }
            prefs[Keys.USER_STUDY_GROUP] = studyGroup.trim().ifEmpty { "General Focus" }
            prefs[Keys.ONBOARDING_COMPLETED] = completed
            if (!religion.supportsSoldierPrayer) {
                val strictUntil = prefs[Keys.SOLDIER_STRICT_LOCKED_UNTIL] ?: 0L
                if (!StrictLockPolicyEngine.isLocked(strictUntil, System.currentTimeMillis())) {
                    prefs[Keys.SOLDIER_ENABLED] = false
                }
            }
        }
    }

    suspend fun updateNightCurfewConfig(
        enabled: Boolean,
        startMinute: Int,
        endMinute: Int
    ) {
        val now = System.currentTimeMillis()
        context.guardDataStore.edit { prefs ->
            val locked = isFeatureLockedInPrefs(prefs, FeatureLockKeys.NIGHT_CURFEW, now)
            if (locked) {
                prefs[Keys.NIGHT_CURFEW_ENABLED] = true
            } else {
                prefs[Keys.NIGHT_CURFEW_ENABLED] = enabled
                prefs[Keys.NIGHT_CURFEW_START_MIN] = startMinute.coerceIn(0, 1439)
                prefs[Keys.NIGHT_CURFEW_END_MIN] = endMinute.coerceIn(0, 1439)
            }
        }
    }

    suspend fun updateYouTubeStudyConfig(
        enabled: Boolean,
        blockShorts: Boolean
    ) {
        val now = System.currentTimeMillis()
        context.guardDataStore.edit { prefs ->
            val locked = isFeatureLockedInPrefs(prefs, FeatureLockKeys.YOUTUBE_STUDY, now) ||
                ((prefs[Keys.PARENTAL_ROLE] == "CHILD") && (prefs[Keys.CHILD_FORCED_YOUTUBE_STUDY] ?: false))
            if (locked) {
                prefs[Keys.YOUTUBE_STUDY_MODE_ENABLED] = true
                if (blockShorts) prefs[Keys.YOUTUBE_BLOCK_SHORTS] = true
            } else {
                prefs[Keys.YOUTUBE_STUDY_MODE_ENABLED] = enabled
                prefs[Keys.YOUTUBE_BLOCK_SHORTS] = blockShorts
            }
        }
    }

    suspend fun setYouTubeAllowedChannel(channelName: String, allowed: Boolean) {
        val cleaned = channelName.trim().lowercase(Locale.US).removePrefix("@").take(60)
        if (cleaned.length < 2) return
        context.guardDataStore.edit { prefs ->
            val current = if (prefs[Keys.HAS_CUSTOM_YOUTUBE_CHANNELS] == true) {
                (prefs[Keys.YOUTUBE_ALLOWED_CHANNELS] ?: emptySet()).toMutableSet()
            } else {
                CountryStudyCatalog.defaultAcademicYouTubeChannels.toMutableSet()
            }
            if (allowed) current.add(cleaned) else current.remove(cleaned)
            prefs[Keys.HAS_CUSTOM_YOUTUBE_CHANNELS] = true
            prefs[Keys.YOUTUBE_ALLOWED_CHANNELS] = current
        }
    }

    // v3.0 Setup Guide, Clean Streak & Focus Digest mutations
    suspend fun setActivationGuideCompleted(completed: Boolean) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.ACTIVATION_GUIDE_COMPLETED] = completed
        }
    }

    suspend fun evaluateDailyCleanStreak(
        todayKey: String,
        yesterdayKey: String,
        hasAdultViolationToday: Boolean
    ) {
        context.guardDataStore.edit { prefs ->
            if (hasAdultViolationToday) {
                prefs[Keys.CLEAN_STREAK_DAYS] = 0
                prefs[Keys.CLEAN_STREAK_LAST_DATE] = todayKey
                return@edit
            }
            val lastDate = prefs[Keys.CLEAN_STREAK_LAST_DATE] ?: ""
            if (lastDate == todayKey) return@edit
            val prevStreak = prefs[Keys.CLEAN_STREAK_DAYS] ?: 0
            val nextStreak = if (lastDate == yesterdayKey) prevStreak + 1 else maxOf(prevStreak, 1)
            prefs[Keys.CLEAN_STREAK_DAYS] = nextStreak
            prefs[Keys.CLEAN_STREAK_LAST_DATE] = todayKey
        }
    }

    suspend fun setFocusDigestPending(pending: Boolean) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.FOCUS_DIGEST_PENDING] = pending
        }
    }

    // v4.0 Multi-Day Strict Mode & Per-Feature Time-Lock mutations
    suspend fun activateStrictMode(
        days: Int,
        blockUninstall: Boolean,
        blockSplitScreen: Boolean,
        blockFloatingWindow: Boolean,
        lockPrivateDns: Boolean
    ) {
        val now = System.currentTimeMillis()
        val requestedUntil = StrictLockPolicyEngine.computeStrictModeUnlockMillis(days, now)
        context.guardDataStore.edit { prefs ->
            prefs.remove(Keys.LEGACY_PERMANENT_ANTI_REMOVAL)
            val currentUntil = prefs[Keys.STRICT_MODE_UNLOCK_AT] ?: 0L
            val keepUninstall = blockUninstall || (currentUntil > now && (prefs[Keys.STRICT_BLOCK_UNINSTALL] ?: false))
            prefs[Keys.STRICT_MODE_UNLOCK_AT] = maxOf(currentUntil, requestedUntil)
            prefs[Keys.STRICT_BLOCK_UNINSTALL] = keepUninstall
            prefs[Keys.STRICT_BLOCK_SPLIT_SCREEN] = blockSplitScreen || (currentUntil > now && (prefs[Keys.STRICT_BLOCK_SPLIT_SCREEN] ?: false))
            prefs[Keys.STRICT_BLOCK_FLOATING_WINDOW] = blockFloatingWindow || (currentUntil > now && (prefs[Keys.STRICT_BLOCK_FLOATING_WINDOW] ?: false))
            prefs[Keys.STRICT_LOCK_PRIVATE_DNS] = lockPrivateDns || (currentUntil > now && (prefs[Keys.STRICT_LOCK_PRIVATE_DNS] ?: false))
            prefs[Keys.PROTECTION_ENABLED] = true
            prefs[Keys.ANTI_TAMPER_ENABLED] = keepUninstall || (prefs[Keys.ANTI_TAMPER_ENABLED] ?: false)
            prefs[Keys.BLOCK_ALL_ADULT_WEBSITES] = true
            prefs[Keys.VISUAL_DETECTION_ENABLED] = true
            prefs[Keys.ADULT_BLUR_ENABLED] = true
        }
    }

    suspend fun lockFeatureForDuration(featureKey: String, durationMinutes: Int) {
        val now = System.currentTimeMillis()
        val requestedUntil = StrictLockPolicyEngine.computeUnlockAtMillis(durationMinutes, now)
        context.guardDataStore.edit { prefs ->
            prefs.remove(Keys.LEGACY_PERMANENT_ANTI_REMOVAL)
            val locks = StrictLockPolicyEngine.parseFeatureLockMap(prefs[Keys.FEATURE_LOCKS_JSON]).toMutableMap()
            val existing = locks[featureKey] ?: 0L
            locks[featureKey] = maxOf(existing, requestedUntil)
            prefs[Keys.FEATURE_LOCKS_JSON] = StrictLockPolicyEngine.serializeFeatureLockMap(locks, now)
            when (featureKey) {
                FeatureLockKeys.STRICT_SHIELD -> prefs[Keys.PROTECTION_ENABLED] = true
                FeatureLockKeys.ADULT_WEBSITES -> prefs[Keys.BLOCK_ALL_ADULT_WEBSITES] = true
                FeatureLockKeys.ANTI_TAMPER -> prefs[Keys.ANTI_TAMPER_ENABLED] = true
                FeatureLockKeys.VISUAL_DETECTION -> prefs[Keys.VISUAL_DETECTION_ENABLED] = true
                FeatureLockKeys.YOUTUBE_STUDY -> prefs[Keys.YOUTUBE_STUDY_MODE_ENABLED] = true
                FeatureLockKeys.NIGHT_CURFEW -> prefs[Keys.NIGHT_CURFEW_ENABLED] = true
                FeatureLockKeys.STUDY_LOCK -> prefs[Keys.STUDY_LOCK_ENABLED] = true
                FeatureLockKeys.PRAYER_SILENCE -> prefs[Keys.PRAYER_SILENCE_ENABLED] = true
                FeatureLockKeys.REELS_INSTAGRAM -> {
                    prefs[Keys.HAS_PER_PLATFORM_REELS] = true
                    prefs[Keys.REELS_BLOCK_INSTAGRAM] = true
                    prefs[Keys.REELS_BLOCK_ENABLED] = true
                }
                FeatureLockKeys.REELS_FACEBOOK -> {
                    prefs[Keys.HAS_PER_PLATFORM_REELS] = true
                    prefs[Keys.REELS_BLOCK_FACEBOOK] = true
                    prefs[Keys.REELS_BLOCK_ENABLED] = true
                }
                FeatureLockKeys.REELS_YOUTUBE_SHORTS -> {
                    prefs[Keys.HAS_PER_PLATFORM_REELS] = true
                    prefs[Keys.REELS_BLOCK_YOUTUBE_SHORTS] = true
                    prefs[Keys.REELS_BLOCK_ENABLED] = true
                }
                FeatureLockKeys.REELS_TIKTOK -> {
                    prefs[Keys.HAS_PER_PLATFORM_REELS] = true
                    prefs[Keys.REELS_BLOCK_TIKTOK] = true
                    prefs[Keys.REELS_BLOCK_ENABLED] = true
                }
            }
        }
    }

    @androidx.annotation.VisibleForTesting
    internal suspend fun resetLockStateForTesting() {
        context.guardDataStore.edit { prefs ->
            prefs.remove(Keys.STRICT_MODE_UNLOCK_AT)
            prefs.remove(Keys.STRICT_BLOCK_UNINSTALL)
            prefs.remove(Keys.STRICT_BLOCK_SPLIT_SCREEN)
            prefs.remove(Keys.STRICT_BLOCK_FLOATING_WINDOW)
            prefs.remove(Keys.STRICT_LOCK_PRIVATE_DNS)
            prefs.remove(Keys.FEATURE_LOCKS_JSON)
            prefs.remove(Keys.REELS_BLOCK_INSTAGRAM)
            prefs.remove(Keys.REELS_BLOCK_FACEBOOK)
            prefs.remove(Keys.REELS_BLOCK_YOUTUBE_SHORTS)
            prefs.remove(Keys.REELS_BLOCK_TIKTOK)
            prefs.remove(Keys.REELS_BLOCK_ENABLED)
            prefs.remove(Keys.HAS_PER_PLATFORM_REELS)
            prefs.remove(Keys.SOLDIER_STRICT_LOCKED_UNTIL)
            prefs.remove(Keys.SOLDIER_STRICT_SELECTED_DAYS)
            prefs.remove(Keys.SOLDIER_ENABLED)
        }
    }

    // v4.0 Website Allowlist Mode
    suspend fun setWebsiteFilterMode(mode: AdultFilterEngine.WebsiteFilterMode) {
        val now = System.currentTimeMillis()
        context.guardDataStore.edit { prefs ->
            val locked = isFeatureLockedInPrefs(prefs, FeatureLockKeys.CUSTOM_FILTERS, now)
            val currentMode = AdultFilterEngine.WebsiteFilterMode.fromCode(prefs[Keys.WEBSITE_FILTER_MODE])
            if (locked && currentMode == AdultFilterEngine.WebsiteFilterMode.ALLOWLIST &&
                mode == AdultFilterEngine.WebsiteFilterMode.BLOCKLIST
            ) {
                return@edit
            }
            prefs[Keys.WEBSITE_FILTER_MODE] = mode.name
        }
    }

    suspend fun setAllowedWebsite(rawDomain: String, allowed: Boolean) {
        val cleaned = AdultFilterEngine.normalizeDomainInput(rawDomain)
        if (cleaned.length < 3 || !cleaned.contains('.')) return
        val now = System.currentTimeMillis()
        context.guardDataStore.edit { prefs ->
            val locked = isFeatureLockedInPrefs(prefs, FeatureLockKeys.CUSTOM_FILTERS, now)
            if (locked && allowed) return@edit
            val current = (prefs[Keys.ALLOWED_WEBSITES] ?: emptySet()).toMutableSet()
            if (allowed) current.add(cleaned) else current.remove(cleaned)
            prefs[Keys.ALLOWED_WEBSITES] = current
        }
    }

    // v4.0 Focus Sanctuary Theme
    suspend fun setFocusTheme(themeId: String) {
        val normalized = when (themeId.uppercase(Locale.US)) {
            "MIDNIGHT", "AMBER", "EMERALD" -> themeId.uppercase(Locale.US)
            else -> "EMERALD"
        }
        context.guardDataStore.edit { prefs ->
            prefs[Keys.FOCUS_THEME_ID] = normalized
        }
    }

    // v4.0 Prayer Silence Config
    suspend fun setPrayerSilenceEnabled(enabled: Boolean) {
        val now = System.currentTimeMillis()
        context.guardDataStore.edit { prefs ->
            val locked = isFeatureLockedInPrefs(prefs, FeatureLockKeys.PRAYER_SILENCE, now)
            if (!locked || enabled) {
                prefs[Keys.PRAYER_SILENCE_ENABLED] = enabled
                if (prefs[Keys.HAS_CUSTOM_PRAYER_SILENCE_WAQTS] != true) {
                    prefs[Keys.HAS_CUSTOM_PRAYER_SILENCE_WAQTS] = true
                    prefs[Keys.PRAYER_SILENCE_WAQTS] = GuardSettingsState.DEFAULT_PRAYER_SILENCE_WAQTS
                }
            }
        }
    }

    suspend fun setPrayerSilenceWaqtEnabled(waqt: PrayerWaqt, enabled: Boolean) {
        val now = System.currentTimeMillis()
        context.guardDataStore.edit { prefs ->
            val locked = isFeatureLockedInPrefs(prefs, FeatureLockKeys.PRAYER_SILENCE, now)
            if (locked && !enabled) return@edit
            val current = if (prefs[Keys.HAS_CUSTOM_PRAYER_SILENCE_WAQTS] == true) {
                (prefs[Keys.PRAYER_SILENCE_WAQTS] ?: emptySet()).toMutableSet()
            } else {
                GuardSettingsState.DEFAULT_PRAYER_SILENCE_WAQTS.toMutableSet()
            }
            if (enabled) current.add(waqt.name) else current.remove(waqt.name)
            prefs[Keys.HAS_CUSTOM_PRAYER_SILENCE_WAQTS] = true
            prefs[Keys.PRAYER_SILENCE_WAQTS] = current
        }
    }

    suspend fun setPrayerSilenceDurationMinutes(durationMin: Int) {
        val safe = durationMin.coerceIn(0, 240)
        context.guardDataStore.edit { prefs ->
            prefs[Keys.PRAYER_SILENCE_DURATION_MIN] = safe
        }
    }

    suspend fun setPrayerSilenceWaqtOffsets(
        waqt: PrayerWaqt,
        startOffsetMinutes: Int,
        durationMinutes: Int
    ) {
        context.guardDataStore.edit { prefs ->
            val starts = StrictLockPolicyEngine.parseIntMap(prefs[Keys.PRAYER_SILENCE_START_OFFSETS_JSON]).toMutableMap()
            val durations = StrictLockPolicyEngine.parseIntMap(prefs[Keys.PRAYER_SILENCE_WAQT_DURATIONS_JSON]).toMutableMap()
            starts[waqt.name] = startOffsetMinutes.coerceIn(0, 90)
            durations[waqt.name] = durationMinutes.coerceIn(5, 240)
            prefs[Keys.PRAYER_SILENCE_START_OFFSETS_JSON] = StrictLockPolicyEngine.serializeIntMap(starts)
            prefs[Keys.PRAYER_SILENCE_WAQT_DURATIONS_JSON] = StrictLockPolicyEngine.serializeIntMap(durations)
        }
    }

    suspend fun savePrayerSilencePreviousFilter(filter: Int) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.PRAYER_SILENCE_PREVIOUS_FILTER] = filter
        }
    }

    // Offline Wellbeing, Detox, Tasbih, Khatam & Sabbath mutators
    suspend fun setLocalVpnEnabled(enabled: Boolean) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.LOCAL_VPN_ENABLED] = enabled
        }
    }

    suspend fun setLocalVpnBlockGambling(enabled: Boolean) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.LOCAL_VPN_BLOCK_GAMBLING] = enabled
        }
    }

    suspend fun recordLocalVpnBlocked(domain: String) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.LOCAL_VPN_BLOCKED_COUNT] = (prefs[Keys.LOCAL_VPN_BLOCKED_COUNT] ?: 0) + 1
            prefs[Keys.LOCAL_VPN_LAST_DOMAIN] = domain.take(80)
        }
    }

    suspend fun updateDetoxVeilConfig(
        enabled: Boolean,
        scheduled: Boolean,
        startMinute: Int,
        endMinute: Int,
        intensity: Float
    ) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.DETOX_VEIL_ENABLED] = enabled
            prefs[Keys.DETOX_VEIL_SCHEDULED] = scheduled
            prefs[Keys.DETOX_VEIL_START_MIN] = startMinute.coerceIn(0, 1439)
            prefs[Keys.DETOX_VEIL_END_MIN] = endMinute.coerceIn(0, 1439)
            prefs[Keys.DETOX_VEIL_INTENSITY] = intensity.coerceIn(0.18f, 0.78f)
        }
    }

    suspend fun setPostureGuardEnabled(enabled: Boolean) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.POSTURE_GUARD_ENABLED] = enabled
        }
    }

    suspend fun setBreathingFrictionEnabled(enabled: Boolean) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.BREATHING_FRICTION_ENABLED] = enabled
        }
    }

    suspend fun incrementTasbih() {
        context.guardDataStore.edit { prefs ->
            val target = (prefs[Keys.TASBIH_TARGET] ?: 33).coerceAtLeast(0)
            val prev = (prefs[Keys.TASBIH_COUNT] ?: 0).coerceAtLeast(0)
            val next = if (target > 0 && prev >= target) 1 else prev + 1
            prefs[Keys.TASBIH_COUNT] = next
            prefs[Keys.TASBIH_TOTAL_ALL_TIME] = (prefs[Keys.TASBIH_TOTAL_ALL_TIME] ?: 0) + 1
        }
    }

    suspend fun resetTasbih() {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.TASBIH_COUNT] = 0
        }
    }

    suspend fun setTasbihTarget(target: Int) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.TASBIH_TARGET] = target.coerceAtLeast(0)
            prefs[Keys.TASBIH_COUNT] = 0
        }
    }

    suspend fun updateKhatamProgress(pagesRead: Int, targetDays: Int) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.KHATAM_PAGES_READ] = pagesRead.coerceIn(0, 604)
            prefs[Keys.KHATAM_TARGET_DAYS] = targetDays.coerceIn(1, 365)
        }
    }

    suspend fun updateSabbathConfig(
        enabled: Boolean,
        dayOfWeek: Int,
        startMinute: Int,
        endMinute: Int
    ) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.SABBATH_SILENT_ENABLED] = enabled
            prefs[Keys.SABBATH_DAY_OF_WEEK] = dayOfWeek.coerceIn(1, 7)
            prefs[Keys.SABBATH_START_MIN] = startMinute.coerceIn(0, 1439)
            prefs[Keys.SABBATH_END_MIN] = endMinute.coerceIn(0, 1439)
        }
    }

    suspend fun applyOfflineBackupPrefs(
        tasbihTotal: Int,
        khatamPagesRead: Int,
        khatamTargetDays: Int
    ) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.TASBIH_TOTAL_ALL_TIME] = maxOf(prefs[Keys.TASBIH_TOTAL_ALL_TIME] ?: 0, tasbihTotal)
            prefs[Keys.KHATAM_PAGES_READ] = khatamPagesRead.coerceIn(0, 604)
            prefs[Keys.KHATAM_TARGET_DAYS] = khatamTargetDays.coerceIn(1, 365)
        }
    }

    suspend fun setMindfulLoopEnabled(enabled: Boolean) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.MINDFUL_LOOP_ENABLED] = enabled
            if (!enabled) {
                prefs[Keys.MINDFUL_LOOP_COOLDOWN_UNTIL] = 0L
            }
        }
    }

    suspend fun updateMindfulLoopConfig(
        sensitivityCode: String,
        cooldownMinutes: Int,
        lateNightBoost: Boolean
    ) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.MINDFUL_LOOP_SENSITIVITY] = sensitivityCode.uppercase(Locale.US)
            prefs[Keys.MINDFUL_LOOP_COOLDOWN_MIN] = cooldownMinutes.coerceIn(1, 10)
            prefs[Keys.MINDFUL_LOOP_LATE_NIGHT_BOOST] = lateNightBoost
        }
    }

    suspend fun setMindfulLoopCooldownUntil(untilMillis: Long) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.MINDFUL_LOOP_COOLDOWN_UNTIL] = untilMillis.coerceAtLeast(0L)
        }
    }

    suspend fun recordMindfulLoopMetrics(
        addPickup: Int = 0,
        addGhostCheck: Int = 0,
        addNoNotifCheck: Int = 0,
        addTriggeredLoop: Int = 0,
        addBlockedLoop: Int = 0,
        addMinutesSaved: Int = 0,
        riskScore: Int = 0,
        recordHabitHour: Int = -1
    ) {
        val today = todayDateKeyNow()
        context.guardDataStore.edit { prefs ->
            val storedDay = prefs[Keys.MINDFUL_LOOP_DAY_KEY]
            val isNewDay = storedDay != today
            val pickups = if (isNewDay) 0 else (prefs[Keys.MINDFUL_LOOP_DAILY_PICKUPS] ?: 0)
            val ghosts = if (isNewDay) 0 else (prefs[Keys.MINDFUL_LOOP_DAILY_GHOSTS] ?: 0)
            val noNotifs = if (isNewDay) 0 else (prefs[Keys.MINDFUL_LOOP_DAILY_NO_NOTIF] ?: 0)
            val triggered = if (isNewDay) 0 else (prefs[Keys.MINDFUL_LOOP_DAILY_TRIGGERED] ?: 0)
            val blocked = if (isNewDay) 0 else (prefs[Keys.MINDFUL_LOOP_DAILY_BLOCKED] ?: 0)
            val savedMin = if (isNewDay) 0 else (prefs[Keys.MINDFUL_LOOP_DAILY_SAVED_MIN] ?: 0)
            val peakRisk = if (isNewDay) 0 else (prefs[Keys.MINDFUL_LOOP_DAILY_PEAK_RISK] ?: 0)
            prefs[Keys.MINDFUL_LOOP_DAY_KEY] = today
            prefs[Keys.MINDFUL_LOOP_DAILY_PICKUPS] = (pickups + addPickup).coerceAtLeast(0)
            prefs[Keys.MINDFUL_LOOP_DAILY_GHOSTS] = (ghosts + addGhostCheck).coerceAtLeast(0)
            prefs[Keys.MINDFUL_LOOP_DAILY_NO_NOTIF] = (noNotifs + addNoNotifCheck).coerceAtLeast(0)
            prefs[Keys.MINDFUL_LOOP_DAILY_TRIGGERED] = (triggered + addTriggeredLoop).coerceAtLeast(0)
            prefs[Keys.MINDFUL_LOOP_DAILY_BLOCKED] = (blocked + addBlockedLoop).coerceAtLeast(0)
            prefs[Keys.MINDFUL_LOOP_DAILY_SAVED_MIN] = (savedMin + addMinutesSaved).coerceAtLeast(0)
            prefs[Keys.MINDFUL_LOOP_DAILY_PEAK_RISK] = maxOf(peakRisk, riskScore.coerceIn(0, 100))
            if (recordHabitHour in 0..23) {
                val hist = com.example.engine.MindfulLoopGuardEngine.parseHourlyHistogram(
                    prefs[Keys.MINDFUL_LOOP_HOURLY_HISTOGRAM]
                ).toMutableList()
                hist[recordHabitHour] = (hist[recordHabitHour] + 1).coerceAtMost(999)
                prefs[Keys.MINDFUL_LOOP_HOURLY_HISTOGRAM] =
                    com.example.engine.MindfulLoopGuardEngine.serializeHourlyHistogram(hist)
            }
        }
    }

    suspend fun resetMindfulLoopDailyStats() {
        val today = todayDateKeyNow()
        context.guardDataStore.edit { prefs ->
            prefs[Keys.MINDFUL_LOOP_DAY_KEY] = today
            prefs[Keys.MINDFUL_LOOP_DAILY_PICKUPS] = 0
            prefs[Keys.MINDFUL_LOOP_DAILY_GHOSTS] = 0
            prefs[Keys.MINDFUL_LOOP_DAILY_NO_NOTIF] = 0
            prefs[Keys.MINDFUL_LOOP_DAILY_TRIGGERED] = 0
            prefs[Keys.MINDFUL_LOOP_DAILY_BLOCKED] = 0
            prefs[Keys.MINDFUL_LOOP_DAILY_SAVED_MIN] = 0
            prefs[Keys.MINDFUL_LOOP_DAILY_PEAK_RISK] = 0
            prefs[Keys.MINDFUL_LOOP_COOLDOWN_UNTIL] = 0L
        }
    }

    // v5.0 Institutional / Campus Control mutators
    suspend fun setCampusIdentity(
        role: String,
        instId: String,
        instName: String,
        instType: String,
        classId: String,
        className: String,
        rollNumber: String
    ) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.CAMPUS_ROLE] = role
            prefs[Keys.CAMPUS_INST_ID] = instId.take(64)
            prefs[Keys.CAMPUS_INST_NAME] = instName.take(100)
            prefs[Keys.CAMPUS_INST_TYPE] = instType.take(24)
            prefs[Keys.CAMPUS_CLASS_ID] = classId.take(64)
            prefs[Keys.CAMPUS_CLASS_NAME] = className.take(60)
            prefs[Keys.CAMPUS_ROLL_NUMBER] = rollNumber.take(24)
        }
    }

    suspend fun applyCampusPolicySnapshot(
        instId: String,
        instName: String,
        instType: String,
        classId: String,
        className: String,
        rollNumber: String,
        protectionLocked: Boolean,
        adultBlockForced: Boolean,
        reelsBlockForced: Boolean,
        youtubeStudyForced: Boolean,
        examLockActive: Boolean,
        examLockUntilMillis: Long,
        examLockLabel: String,
        scheduleEnabled: Boolean,
        scheduleStartMinute: Int,
        scheduleEndMinute: Int,
        scheduleDays: Set<Int>,
        dailyLimitMinutes: Int,
        blockedDomains: Set<String>,
        blockedPackages: Set<String>,
        individualPaused: Boolean,
        approvedExceptionUntilMillis: Long,
        lastNoticeTitle: String,
        lastNoticeMessage: String,
        extendedPolicies: com.example.campus.CampusExtendedPolicies = com.example.campus.CampusExtendedPolicies()
    ) {
        val cleanDomains = blockedDomains
            .asSequence()
            .map { AdultFilterEngine.normalizeDomainInput(it) }
            .filter { it.length >= 3 }
            .take(50)
            .toSet()
        context.guardDataStore.edit { prefs ->
            prefs[Keys.CAMPUS_INST_ID] = instId.take(64)
            prefs[Keys.CAMPUS_INST_NAME] = instName.take(100)
            prefs[Keys.CAMPUS_INST_TYPE] = instType.take(24)
            prefs[Keys.CAMPUS_CLASS_ID] = classId.take(64)
            prefs[Keys.CAMPUS_CLASS_NAME] = className.take(60)
            prefs[Keys.CAMPUS_ROLL_NUMBER] = rollNumber.take(24)
            prefs[Keys.CAMPUS_PROTECTION_LOCKED] = protectionLocked
            prefs[Keys.CAMPUS_ADULT_BLOCK_FORCED] = adultBlockForced
            prefs[Keys.CAMPUS_REELS_BLOCK_FORCED] = reelsBlockForced
            prefs[Keys.CAMPUS_YOUTUBE_STUDY_FORCED] = youtubeStudyForced
            prefs[Keys.CAMPUS_EXAM_LOCK_ACTIVE] = examLockActive
            prefs[Keys.CAMPUS_EXAM_LOCK_UNTIL] = examLockUntilMillis.coerceAtLeast(0L)
            prefs[Keys.CAMPUS_EXAM_LOCK_LABEL] = examLockLabel.take(60)
            prefs[Keys.CAMPUS_SCHEDULE_ENABLED] = scheduleEnabled
            prefs[Keys.CAMPUS_SCHEDULE_START_MIN] = scheduleStartMinute.coerceIn(0, 1439)
            prefs[Keys.CAMPUS_SCHEDULE_END_MIN] = scheduleEndMinute.coerceIn(0, 1439)
            prefs[Keys.CAMPUS_SCHEDULE_DAYS] = com.example.campus.InstitutionPolicyEngine.serializeIntSet(scheduleDays)
            prefs[Keys.CAMPUS_DAILY_LIMIT_MIN] = dailyLimitMinutes.coerceIn(0, 720)
            prefs[Keys.CAMPUS_BLOCKED_DOMAINS] = cleanDomains
            prefs[Keys.CAMPUS_BLOCKED_PACKAGES] = blockedPackages.take(40).toSet()
            prefs[Keys.CAMPUS_INDIVIDUAL_PAUSED] = individualPaused
            prefs[Keys.CAMPUS_EXCEPTION_UNTIL] = approvedExceptionUntilMillis.coerceAtLeast(0L)
            prefs[Keys.CAMPUS_LAST_NOTICE_TITLE] = lastNoticeTitle.take(100)
            prefs[Keys.CAMPUS_LAST_NOTICE_MSG] = lastNoticeMessage.take(400)
            prefs[Keys.CAMPUS_EXTENDED_POLICIES_JSON] = extendedPolicies.toJsonString()
            if (adultBlockForced) {
                prefs[Keys.PROTECTION_ENABLED] = true
                prefs[Keys.BLOCK_ALL_ADULT_WEBSITES] = true
                prefs[Keys.ANTI_TAMPER_ENABLED] = true
            }
            if (reelsBlockForced) {
                prefs[Keys.REELS_BLOCK_ENABLED] = true
            }
            if (youtubeStudyForced) {
                prefs[Keys.YOUTUBE_STUDY_MODE_ENABLED] = true
            }
            if (extendedPolicies.nightCurfewForced) {
                prefs[Keys.NIGHT_CURFEW_ENABLED] = true
            }
            if (extendedPolicies.mindfulLoopForced) {
                prefs[Keys.MINDFUL_LOOP_ENABLED] = true
            }
            if (extendedPolicies.strictAntiUninstallForced) {
                prefs[Keys.STRICT_BLOCK_UNINSTALL] = true
            }
            if (extendedPolicies.strictSplitFloatingForced) {
                prefs[Keys.STRICT_BLOCK_SPLIT_SCREEN] = true
                prefs[Keys.STRICT_BLOCK_FLOATING_WINDOW] = true
            }
            if (extendedPolicies.offlineShieldForced) {
                prefs[Keys.LOCAL_VPN_ENABLED] = true
            }
        }
    }

    suspend fun clearCampusMode() {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.CAMPUS_ROLE] = "NONE"
            prefs[Keys.CAMPUS_INST_ID] = ""
            prefs[Keys.CAMPUS_INST_NAME] = ""
            prefs[Keys.CAMPUS_CLASS_ID] = ""
            prefs[Keys.CAMPUS_CLASS_NAME] = ""
            prefs[Keys.CAMPUS_ROLL_NUMBER] = ""
            prefs[Keys.CAMPUS_PROTECTION_LOCKED] = false
            prefs[Keys.CAMPUS_ADULT_BLOCK_FORCED] = false
            prefs[Keys.CAMPUS_REELS_BLOCK_FORCED] = false
            prefs[Keys.CAMPUS_YOUTUBE_STUDY_FORCED] = false
            prefs[Keys.CAMPUS_EXAM_LOCK_ACTIVE] = false
            prefs[Keys.CAMPUS_EXAM_LOCK_UNTIL] = 0L
            prefs[Keys.CAMPUS_EXAM_LOCK_LABEL] = ""
            prefs[Keys.CAMPUS_SCHEDULE_ENABLED] = false
            prefs[Keys.CAMPUS_DAILY_LIMIT_MIN] = 0
            prefs[Keys.CAMPUS_BLOCKED_DOMAINS] = emptySet()
            prefs[Keys.CAMPUS_BLOCKED_PACKAGES] = emptySet()
            prefs[Keys.CAMPUS_INDIVIDUAL_PAUSED] = false
            prefs[Keys.CAMPUS_EXCEPTION_UNTIL] = 0L
            prefs[Keys.CAMPUS_LAST_NOTICE_TITLE] = ""
            prefs[Keys.CAMPUS_LAST_NOTICE_MSG] = ""
            prefs[Keys.CAMPUS_EXTENDED_POLICIES_JSON] = ""
        }
    }

    suspend fun setSoldierCustomLockMode(mode: String) {
        val cleanMode = when (mode.trim().uppercase(Locale.US)) {
            "PRAYER", "TIMER", "SCHEDULE", "HYBRID" -> mode.trim().uppercase(Locale.US)
            else -> "PRAYER"
        }
        context.guardDataStore.edit { prefs ->
            prefs[Keys.SOLDIER_CUSTOM_LOCK_MODE] = cleanMode
        }
    }

    suspend fun startSoldierCustomTimer(durationMinutes: Int, label: String) {
        val mins = durationMinutes.coerceIn(1, 1440)
        val endMillis = System.currentTimeMillis() + mins * 60_000L
        context.guardDataStore.edit { prefs ->
            prefs[Keys.SOLDIER_CUSTOM_TIMER_END] = endMillis
            prefs[Keys.SOLDIER_CUSTOM_TIMER_LABEL] = label.trim().ifEmpty { "SOLDIER Mission" }.take(60)
        }
    }

    suspend fun stopSoldierCustomTimer() {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.SOLDIER_CUSTOM_TIMER_END] = 0L
            prefs[Keys.SOLDIER_CUSTOM_TIMER_LABEL] = ""
        }
    }

    suspend fun updateSoldierSchedule(
        enabled: Boolean,
        startMinute: Int,
        endMinute: Int,
        activeDays: Set<String>
    ) {
        val validDays = activeDays.filter { it in setOf("1", "2", "3", "4", "5", "6", "7") }.toSet()
        context.guardDataStore.edit { prefs ->
            prefs[Keys.SOLDIER_SCHEDULE_ENABLED] = enabled
            prefs[Keys.SOLDIER_SCHEDULE_START_MIN] = startMinute.coerceIn(0, 1439)
            prefs[Keys.SOLDIER_SCHEDULE_END_MIN] = endMinute.coerceIn(0, 1439)
            prefs[Keys.SOLDIER_SCHEDULE_ACTIVE_DAYS] = validDays.ifEmpty { setOf("1", "2", "3", "4", "5", "6", "7") }
        }
    }

    suspend fun markMotivationDismissed(motivationId: String) {
        val cleanId = motivationId.trim()
        if (cleanId.isEmpty()) return
        context.guardDataStore.edit { prefs ->
            val current = prefs[Keys.DISMISSED_MOTIVATION_IDS] ?: emptySet()
            val next = (current + cleanId).toList().takeLast(200).toSet()
            prefs[Keys.DISMISSED_MOTIVATION_IDS] = next
        }
    }

    suspend fun saveVisualShieldConfig(config: com.example.engine.VisualShieldConfig) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.VISUAL_SHIELD_CONFIG_JSON] = serializeVisualShieldConfig(config)
            if (config.enabled) {
                prefs[Keys.PROTECTION_ENABLED] = true
                prefs[Keys.VISUAL_DETECTION_ENABLED] = true
                if (config.effectiveExplicitBlur) {
                    prefs[Keys.ADULT_BLUR_ENABLED] = true
                }
                if (config.mode == com.example.engine.VisualShieldMode.KIDS_SAFETY) {
                    prefs[Keys.ADULT_BLUR_ENABLED] = true
                    prefs[Keys.REELS_BLOCK_ENABLED] = true
                    prefs[Keys.BLOCK_ALL_ADULT_WEBSITES] = true
                    prefs[Keys.LOCAL_VPN_BLOCK_GAMBLING] = true
                }
            }
        }
    }

    suspend fun incrementVisualShieldCounter(
        visualsBlurredDelta: Int = 0,
        sitesBlockedDelta: Int = 0,
        toxicSearchesDelta: Int = 0,
        shortsHiddenDelta: Int = 0
    ) {
        val today = todayDateKeyNow()
        context.guardDataStore.edit { prefs ->
            val current = parseVisualShieldConfig(prefs[Keys.VISUAL_SHIELD_CONFIG_JSON], today)
            val updated = current.copy(
                countersDateKey = today,
                visualsBlurredToday = (current.visualsBlurredToday + visualsBlurredDelta).coerceAtLeast(0),
                sitesBlockedToday = (current.sitesBlockedToday + sitesBlockedDelta).coerceAtLeast(0),
                toxicSearchesBlockedToday = (current.toxicSearchesBlockedToday + toxicSearchesDelta).coerceAtLeast(0),
                shortsHiddenToday = (current.shortsHiddenToday + shortsHiddenDelta).coerceAtLeast(0)
            )
            prefs[Keys.VISUAL_SHIELD_CONFIG_JSON] = serializeVisualShieldConfig(updated)
        }
    }

    private fun serializeVisualShieldConfig(cfg: com.example.engine.VisualShieldConfig): String {
        return org.json.JSONObject().apply {
            put("enabled", cfg.enabled)
            put("mode", cfg.mode.code)
            put("explicitBlur", cfg.explicitBlurEnabled)
            put("violenceGuard", cfg.violenceGoreGuardEnabled)
            put("femaleBlur", cfg.femaleImageryBlurEnabled)
            put("maleBlur", cfg.maleImageryBlurEnabled)
            put("gamblingDns", cfg.gamblingAdDnsEnabled)
            put("toxicFilter", cfg.toxicTextFilterEnabled)
            put("hideShorts", cfg.shortVideoHidingEnabled)
            put("blurPx", cfg.blurIntensityPx.coerceIn(6, 32))
            put("safeSearch", cfg.safeSearchForced)
            put("pinSalt", cfg.parentPinSalt)
            put("pinHash", cfg.parentPinHash)
            put("dateKey", cfg.countersDateKey)
            put("visualsBlurred", cfg.visualsBlurredToday.coerceAtLeast(0))
            put("sitesBlocked", cfg.sitesBlockedToday.coerceAtLeast(0))
            put("toxicBlocked", cfg.toxicSearchesBlockedToday.coerceAtLeast(0))
            put("shortsHidden", cfg.shortsHiddenToday.coerceAtLeast(0))
            put("engineMode", cfg.visionEngineMode.code)
            put("modelProfile", cfg.modelProfile.code)
            put("modelPath", cfg.importedModelPath)
            put("modelName", cfg.importedModelName)
            put("modelSha256", cfg.importedModelSha256)
            put("modelConfidence", cfg.modelConfidenceThreshold.coerceIn(0.20f, 0.95f).toDouble())
            put("onlineConsent", cfg.onlineCloudConsentGranted)
            put("mosaicPixelate", cfg.mosaicPixelateEnabled)
        }.toString()
    }

    private fun parseVisualShieldConfig(raw: String?, todayKey: String): com.example.engine.VisualShieldConfig {
        if (raw.isNullOrBlank()) return com.example.engine.VisualShieldConfig(countersDateKey = todayKey)
        return try {
            val obj = org.json.JSONObject(raw)
            val savedDate = obj.optString("dateKey", "")
            val sameDay = savedDate == todayKey
            com.example.engine.VisualShieldConfig(
                enabled = obj.optBoolean("enabled", false),
                mode = com.example.engine.VisualShieldMode.fromCode(obj.optString("mode", "MODESTY_GAZE")),
                explicitBlurEnabled = obj.optBoolean("explicitBlur", true),
                violenceGoreGuardEnabled = obj.optBoolean("violenceGuard", true),
                femaleImageryBlurEnabled = obj.optBoolean("femaleBlur", false),
                maleImageryBlurEnabled = obj.optBoolean("maleBlur", false),
                gamblingAdDnsEnabled = obj.optBoolean("gamblingDns", true),
                toxicTextFilterEnabled = obj.optBoolean("toxicFilter", true),
                shortVideoHidingEnabled = obj.optBoolean("hideShorts", true),
                blurIntensityPx = obj.optInt("blurPx", 18).coerceIn(6, 32),
                safeSearchForced = obj.optBoolean("safeSearch", true),
                parentPinSalt = obj.optString("pinSalt", ""),
                parentPinHash = obj.optString("pinHash", ""),
                countersDateKey = todayKey,
                visualsBlurredToday = if (sameDay) obj.optInt("visualsBlurred", 0).coerceAtLeast(0) else 0,
                sitesBlockedToday = if (sameDay) obj.optInt("sitesBlocked", 0).coerceAtLeast(0) else 0,
                toxicSearchesBlockedToday = if (sameDay) obj.optInt("toxicBlocked", 0).coerceAtLeast(0) else 0,
                shortsHiddenToday = if (sameDay) obj.optInt("shortsHidden", 0).coerceAtLeast(0) else 0,
                visionEngineMode = com.example.engine.VisionEngineMode.fromCode(obj.optString("engineMode", "HYBRID")),
                modelProfile = com.example.engine.LiteRtModelProfile.fromCode(obj.optString("modelProfile", "YOLOV8_DETECTOR")),
                importedModelPath = obj.optString("modelPath", ""),
                importedModelName = obj.optString("modelName", ""),
                importedModelSha256 = obj.optString("modelSha256", ""),
                modelConfidenceThreshold = obj.optDouble("modelConfidence", 0.50).toFloat().coerceIn(0.20f, 0.95f),
                onlineCloudConsentGranted = obj.optBoolean("onlineConsent", false),
                mosaicPixelateEnabled = obj.optBoolean("mosaicPixelate", false)
            )
        } catch (_: Throwable) {
            com.example.engine.VisualShieldConfig(countersDateKey = todayKey)
        }
    }

    suspend fun setBlockedWebCategory(categoryId: String, blocked: Boolean) {
        val clean = categoryId.trim().lowercase()
        if (clean.isEmpty()) return
        context.guardDataStore.edit { prefs ->
            val current = prefs[Keys.BLOCKED_WEB_CATEGORIES] ?: emptySet()
            prefs[Keys.BLOCKED_WEB_CATEGORIES] = if (blocked) current + clean else current - clean
        }
    }

    suspend fun saveRecurringSchedules(schedules: List<com.attarprohori.shared.RecurringBlockSchedule>) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.RECURRING_SCHEDULES_JSON] = RecurringScheduleCodec.encode(schedules)
        }
    }

    suspend fun saveEmergencyCodes(records: List<com.example.engine.EmergencyCodeRecord>) {
        context.guardDataStore.edit { prefs ->
            prefs[Keys.EMERGENCY_CODES_JSON] = EmergencyCodeCodec.encode(records)
        }
    }

    suspend fun redeemEmergencyCode(enteredCode: String): Boolean {
        var matched = false
        context.guardDataStore.edit { prefs ->
            val current = EmergencyCodeCodec.decode(prefs[Keys.EMERGENCY_CODES_JSON])
            val hitId = com.example.engine.EmergencyCodeEngine.findMatchingUnusedCodeId(enteredCode, current)
            if (hitId != null) {
                val updated = com.example.engine.EmergencyCodeEngine.markUsed(current, hitId)
                prefs[Keys.EMERGENCY_CODES_JSON] = EmergencyCodeCodec.encode(updated)
                matched = true
            }
        }
        return matched
    }
}

object RecurringScheduleCodec {
    fun encode(schedules: List<com.attarprohori.shared.RecurringBlockSchedule>): String {
        val arr = org.json.JSONArray()
        schedules.forEach { s ->
            val obj = org.json.JSONObject().apply {
                put("id", s.id)
                put("name", s.name.trim().ifBlank { "Focus Block" })
                put("start", s.startMinuteOfDay.coerceIn(0, 1439))
                put("end", s.endMinuteOfDay.coerceIn(0, 1439))
                put("days", org.json.JSONArray(s.daysOfWeek.sorted()))
                put("group", s.appGroup.code)
                put("enabled", s.enabled)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decode(raw: String?): List<com.attarprohori.shared.RecurringBlockSchedule> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = org.json.JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val daysArr = obj.optJSONArray("days")
                    val days = if (daysArr != null) {
                        buildSet {
                            for (j in 0 until daysArr.length()) {
                                val d = daysArr.optInt(j, -1)
                                if (d in 0..6) add(d)
                            }
                        }
                    } else {
                        setOf(0, 1, 2, 3, 4, 5, 6)
                    }
                    add(
                        com.attarprohori.shared.RecurringBlockSchedule(
                            id = obj.optString("id", "sched_$i"),
                            name = obj.optString("name", "Deep Sleep"),
                            startMinuteOfDay = obj.optInt("start", 22 * 60).coerceIn(0, 1439),
                            endMinuteOfDay = obj.optInt("end", 6 * 60).coerceIn(0, 1439),
                            daysOfWeek = days,
                            appGroup = com.attarprohori.shared.ScheduleAppGroup.fromCode(obj.optString("group")),
                            enabled = obj.optBoolean("enabled", true)
                        )
                    )
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }
}

object EmergencyCodeCodec {
    fun encode(records: List<com.example.engine.EmergencyCodeRecord>): String {
        val arr = org.json.JSONArray()
        records.forEach { r ->
            val obj = org.json.JSONObject().apply {
                put("id", r.id)
                put("label", r.label)
                put("salt", r.salt)
                put("hash", r.codeHash)
                put("createdAt", r.createdAtMillis)
                put("used", r.used)
                put("usedAt", r.usedAtMillis)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decode(raw: String?): List<com.example.engine.EmergencyCodeRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = org.json.JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val salt = obj.optString("salt", "")
                    val hash = obj.optString("hash", "")
                    if (salt.isBlank() || hash.isBlank()) continue
                    add(
                        com.example.engine.EmergencyCodeRecord(
                            id = obj.optString("id", "em_$i"),
                            label = obj.optString("label", "Code #${i + 1}"),
                            salt = salt,
                            codeHash = hash,
                            createdAtMillis = obj.optLong("createdAt", 0L),
                            used = obj.optBoolean("used", false),
                            usedAtMillis = obj.optLong("usedAt", 0L)
                        )
                    )
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }
}

