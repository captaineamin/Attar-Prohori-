package com.example.data.local

import com.example.engine.AdultFilterEngine
import com.example.engine.JournalCryptoEngine
import com.example.soldier.PrayerWaqt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

class GuardRepository(
    private val database: HikmatixDatabase,
    private val preferences: GuardPreferences
) {
    private val alarmDao = database.mathAlarmDao()
    private val quranDao = database.quranAyahDao()
    private val fiveHourLockDao = database.fiveHourLockDao()
    private val protectionEventDao = database.protectionEventDao()
    private val customFilterDao = database.customFilterDao()
    private val blockedAppDao = database.blockedAppDao()
    private val appUsageLogDao = database.appUsageLogDao()
    private val mathPracticeDao = database.mathPracticeDao()
    private val examCountdownDao = database.examCountdownDao()
    private val batchedNotificationDao = database.batchedNotificationDao()
    private val journalDao = database.journalDao()
    private val habitDao = database.habitDao()
    private val apicSnapshotDao = database.apicSnapshotDao()
    private val apicInterventionDao = database.apicInterventionDao()
    private val hifEnergySampleDao = database.hifEnergySampleDao()
    private val hifIntentSessionDao = database.hifIntentSessionDao()
    private val hifFeedbackEventDao = database.hifFeedbackEventDao()

    val settingsFlow: Flow<GuardSettingsState> = preferences.settingsFlow
    val alarmsFlow: Flow<List<MathAlarmEntity>> = alarmDao.observeAlarms()
    val ayahsFlow: Flow<List<QuranAyahEntity>> = quranDao.observeAllAyahs()
    val recentProtectionEventsFlow: Flow<List<ProtectionEventEntity>> =
        protectionEventDao.observeRecentEvents()
    val customFilterRulesFlow: Flow<List<CustomFilterRuleEntity>> =
        customFilterDao.observeAllRules()
    val blockedAppsFlow: Flow<List<BlockedAppEntity>> = blockedAppDao.observeAllBlockedRules()
    val mathRecordsFlow: Flow<List<MathPracticeRecordEntity>> = mathPracticeDao.observeRecords()
    val recentUsageLogsFlow: Flow<List<AppUsageLogEntity>> = appUsageLogDao.observeRecentLogs()
    val examCountdownsFlow: Flow<List<ExamCountdownEntity>> = examCountdownDao.observeAllExams()
    val batchedNotificationsFlow: Flow<List<BatchedNotificationEntity>> =
        batchedNotificationDao.observeRecentBatched()
    val journalEntriesFlow: Flow<List<JournalEntryEntity>> = journalDao.observeAll()
    val habitItemsFlow: Flow<List<HabitItemEntity>> = habitDao.observeAll()
    val apicSnapshotsFlow: Flow<List<ApicBehaviorSnapshotEntity>> =
        apicSnapshotDao.observeRecentSnapshots()
    val apicInterventionsFlow: Flow<List<ApicInterventionEntity>> =
        apicInterventionDao.observeRecentInterventions()
    val hifEnergySamplesFlow: Flow<List<HifEnergySampleEntity>> =
        hifEnergySampleDao.observeRecentSamples()
    val hifIntentSessionsFlow: Flow<List<HifIntentSessionEntity>> =
        hifIntentSessionDao.observeRecentSessions()
    val hifFeedbackEventsFlow: Flow<List<HifFeedbackEventEntity>> =
        hifFeedbackEventDao.observeRecentFeedback()

    val allFiveHourLocksFlow: Flow<List<FiveHourLockEntity>> =
        fiveHourLockDao.observeAllLocks()

    fun observeActiveFiveHourLocks(nowMillis: Long = System.currentTimeMillis()): Flow<List<FiveHourLockEntity>> =
        fiveHourLockDao.observeActiveLocks(nowMillis)

    fun observeUsageLogsForDate(dateKey: String): Flow<List<AppUsageLogEntity>> =
        appUsageLogDao.observeLogsForDate(dateKey)

    suspend fun ensureSeeded() {
        if (quranDao.count() == 0) {
            quranDao.insertAll(QuranSeedData.ayahs)
        }
        if (alarmDao.count() == 0) {
            alarmDao.upsertAlarm(
                MathAlarmEntity(
                    hour = 5,
                    minute = 30,
                    label = "Fajr & Morning Math",
                    isEnabled = false,
                    difficulty = MathDifficulty.EASY.name,
                    questionCount = 2,
                    gradualVolume = true,
                    snoozeLimit = 0
                )
            )
        }
    }

    suspend fun getSettingsSnapshot(): GuardSettingsState = preferences.getSnapshot()
    suspend fun setProtectionEnabled(enabled: Boolean) = preferences.setProtectionEnabled(enabled)
    suspend fun setBlockAllAdultWebsites(enabled: Boolean) = preferences.setBlockAllAdultWebsites(enabled)
    suspend fun setAdultBlurEnabled(enabled: Boolean) = preferences.setAdultBlurEnabled(enabled)
    suspend fun setVisualDetectionEnabled(enabled: Boolean) = preferences.setVisualDetectionEnabled(enabled)
    suspend fun setAntiTamperEnabled(enabled: Boolean) = preferences.setAntiTamperEnabled(enabled)
    suspend fun setCustomFilterFiveHourLock(enabled: Boolean) = preferences.setCustomFilterFiveHourLock(enabled)
    suspend fun setReelsBlockEnabled(enabled: Boolean) = preferences.setReelsBlockEnabled(enabled)
    suspend fun setReelsPlatformEnabled(platformFeatureKey: String, enabled: Boolean) =
        preferences.setReelsPlatformEnabled(platformFeatureKey, enabled)
    suspend fun setLanguage(lang: String) = preferences.setLanguage(lang)
    suspend fun setParentalRole(role: String) = preferences.setParentalRole(role)
    suspend fun setParentalPin(pinHash: String, pinSalt: String) = preferences.setParentalPin(pinHash, pinSalt)
    suspend fun clearParentalPin() = preferences.clearParentalPin()
    suspend fun setChildPairingInfo(
        pairingCode: String,
        linkedParentUid: String,
        linkedParentName: String
    ) = preferences.setChildPairingInfo(pairingCode, linkedParentUid, linkedParentName)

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
    ) = preferences.applyChildParentalPolicy(
        protectionLocked = protectionLocked,
        forcedShield = forcedShield,
        forcedReelsBlock = forcedReelsBlock,
        forcedYouTubeStudy = forcedYouTubeStudy,
        instantLocked = instantLocked,
        dailyLimitMinutes = dailyLimitMinutes,
        bedtimeEnabled = bedtimeEnabled,
        bedtimeStartMinute = bedtimeStartMinute,
        bedtimeEndMinute = bedtimeEndMinute,
        blockedDomains = blockedDomains
    )

    suspend fun resetParentalControl() = preferences.resetParentalControl()

    // v5.0 Institutional / Campus Control
    suspend fun setCampusIdentity(
        role: String,
        instId: String,
        instName: String,
        instType: String,
        classId: String,
        className: String,
        rollNumber: String
    ) = preferences.setCampusIdentity(role, instId, instName, instType, classId, className, rollNumber)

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
    ) = preferences.applyCampusPolicySnapshot(
        instId = instId,
        instName = instName,
        instType = instType,
        classId = classId,
        className = className,
        rollNumber = rollNumber,
        protectionLocked = protectionLocked,
        adultBlockForced = adultBlockForced,
        reelsBlockForced = reelsBlockForced,
        youtubeStudyForced = youtubeStudyForced,
        examLockActive = examLockActive,
        examLockUntilMillis = examLockUntilMillis,
        examLockLabel = examLockLabel,
        scheduleEnabled = scheduleEnabled,
        scheduleStartMinute = scheduleStartMinute,
        scheduleEndMinute = scheduleEndMinute,
        scheduleDays = scheduleDays,
        dailyLimitMinutes = dailyLimitMinutes,
        blockedDomains = blockedDomains,
        blockedPackages = blockedPackages,
        individualPaused = individualPaused,
        approvedExceptionUntilMillis = approvedExceptionUntilMillis,
        lastNoticeTitle = lastNoticeTitle,
        lastNoticeMessage = lastNoticeMessage,
        extendedPolicies = extendedPolicies
    )

    suspend fun clearCampusMode() = preferences.clearCampusMode()

    suspend fun startFocusSession(
        durationMinutes: Int,
        label: String,
        selectedPackages: List<Pair<String, String>> = emptyList(),
        lockInApp: Boolean = false
    ) {
        val now = System.currentTimeMillis()
        val elapsedNow = android.os.SystemClock.elapsedRealtime()
        val endMillis = now + durationMinutes.coerceAtLeast(1) * 60_000L
        blockedAppDao.clearAllFocusBlocks()
        selectedPackages.forEach { (pkg, name) ->
            val existing = blockedAppDao.getRule(pkg)
            val updated = (existing ?: BlockedAppEntity(packageName = pkg, appName = name))
                .copy(focusBlockActive = true)
            blockedAppDao.upsertRule(updated)
        }
        blockedAppDao.pruneEmptyRules(now)
        preferences.setFocusDigestPending(false)
        preferences.startFocusSession(
            endMillis = endMillis,
            label = label,
            lockInApp = lockInApp,
            durationMinutes = durationMinutes,
            startWallMillis = now,
            startElapsedMillis = elapsedNow
        )
    }

    suspend fun setFocusCustomImagePath(path: String) = preferences.setFocusCustomImagePath(path)
    suspend fun setFocusCustomAudio(uri: String, displayName: String) = preferences.setFocusCustomAudio(uri, displayName)
    suspend fun setFocusCustomNote(note: String) = preferences.setFocusCustomNote(note)
    suspend fun setFocusLockEnabled(enabled: Boolean) = preferences.setFocusLockEnabled(enabled)
    suspend fun setFocusDefaultDurationMinutes(minutes: Int) = preferences.setFocusDefaultDurationMinutes(minutes)
    suspend fun setFocusPomodoroConfig(enabled: Boolean, breakMinutes: Int) =
        preferences.setFocusPomodoroConfig(enabled, breakMinutes)
    suspend fun clearFocusAntiCheatWarning() = preferences.clearFocusAntiCheatWarning()
    suspend fun ensureFocusMaskedCodename(codename: String) = preferences.ensureFocusMaskedCodename(codename)
    suspend fun saveVisualShieldConfig(config: com.example.engine.VisualShieldConfig) =
        preferences.saveVisualShieldConfig(config)
    suspend fun incrementVisualShieldCounter(
        visualsBlurredDelta: Int = 0,
        sitesBlockedDelta: Int = 0,
        toxicSearchesDelta: Int = 0,
        shortsHiddenDelta: Int = 0
    ) = preferences.incrementVisualShieldCounter(
        visualsBlurredDelta = visualsBlurredDelta,
        sitesBlockedDelta = sitesBlockedDelta,
        toxicSearchesDelta = toxicSearchesDelta,
        shortsHiddenDelta = shortsHiddenDelta
    )
    suspend fun setBlockedWebCategory(categoryId: String, blocked: Boolean) =
        preferences.setBlockedWebCategory(categoryId, blocked)
    suspend fun saveRecurringSchedules(schedules: List<com.attarprohori.shared.RecurringBlockSchedule>) =
        preferences.saveRecurringSchedules(schedules)
    suspend fun saveEmergencyCodes(records: List<com.example.engine.EmergencyCodeRecord>) =
        preferences.saveEmergencyCodes(records)
    suspend fun redeemEmergencyCode(enteredCode: String): Boolean =
        preferences.redeemEmergencyCode(enteredCode)
    suspend fun setLaunchIntroEnabled(enabled: Boolean) = preferences.setLaunchIntroEnabled(enabled)

    suspend fun stopFocusSession() {
        val snapshot = getSettingsSnapshot()
        val nowWall = System.currentTimeMillis()
        val nowElapsed = android.os.SystemClock.elapsedRealtime()
        val check = com.example.engine.FocusLeaderboardEngine.validateMonotonicFocusElapsed(
            startWallMillis = snapshot.focusSessionStartWallMillis,
            startElapsedMillis = snapshot.focusSessionStartElapsedMillis,
            endWallMillis = nowWall,
            endElapsedMillis = nowElapsed,
            plannedDurationMinutes = snapshot.focusSessionDurationMinutes
        )
        val dayKey = com.example.engine.FocusLeaderboardEngine.currentDayKey(nowWall)
        val warning = if (check.cheatedDetected) check.reason else ""
        preferences.stopFocusSession(
            verifiedMinutesEarned = check.acceptedMinutes,
            dayKey = dayKey,
            antiCheatWarning = warning
        )
        blockedAppDao.clearAllFocusBlocks()
        blockedAppDao.pruneEmptyRules(nowWall)
        if (batchedNotificationDao.countBatched() > 0) {
            preferences.setFocusDigestPending(true)
        }
    }

    suspend fun markDailyChallengeCompleted(todayKey: String, yesterdayKey: String) =
        preferences.markDailyChallengeCompleted(todayKey, yesterdayKey)

    // Alarms
    suspend fun upsertAlarm(alarm: MathAlarmEntity): Int = alarmDao.upsertAlarm(alarm).toInt()
    suspend fun getAlarmById(id: Int): MathAlarmEntity? = alarmDao.getAlarmById(id)
    suspend fun getEnabledAlarms(): List<MathAlarmEntity> = alarmDao.getEnabledAlarms()
    suspend fun deleteAlarm(alarm: MathAlarmEntity) = alarmDao.deleteAlarm(alarm)

    // Custom Domains & Text Filters
    suspend fun addCustomFilterRule(rawPattern: String, type: FilterRuleType): Boolean {
        val cleaned = if (type == FilterRuleType.DOMAIN) {
            AdultFilterEngine.normalizeDomainInput(rawPattern)
        } else {
            rawPattern.trim().lowercase()
        }
        if (cleaned.length < 2) return false
        val existing = customFilterDao.findByPattern(cleaned, type.name)
        if (existing != null) {
            if (!existing.isEnabled) {
                customFilterDao.setEnabled(existing.id, true)
            }
            return true
        }
        customFilterDao.insertRule(
            CustomFilterRuleEntity(
                pattern = cleaned,
                ruleType = type.name,
                isEnabled = true
            )
        )
        return true
    }

    suspend fun toggleCustomFilterRule(id: Int, enabled: Boolean) {
        if (!enabled && preferences.getSnapshot().isFeatureTimeLocked(com.example.engine.FeatureLockKeys.CUSTOM_FILTERS)) {
            return
        }
        customFilterDao.setEnabled(id, enabled)
    }

    suspend fun deleteCustomFilterRule(id: Int) {
        if (preferences.getSnapshot().isFeatureTimeLocked(com.example.engine.FeatureLockKeys.CUSTOM_FILTERS)) {
            return
        }
        customFilterDao.deleteById(id)
    }

    suspend fun syncCustomFilterFromCloud(rawPattern: String, type: FilterRuleType, enabled: Boolean) {
        val cleaned = if (type == FilterRuleType.DOMAIN) {
            AdultFilterEngine.normalizeDomainInput(rawPattern)
        } else {
            rawPattern.trim().lowercase()
        }
        if (cleaned.length < 2) return
        val existing = customFilterDao.findByPattern(cleaned, type.name)
        if (existing != null) {
            if (existing.isEnabled != enabled) {
                customFilterDao.setEnabled(existing.id, enabled)
            }
        } else {
            customFilterDao.insertRule(
                CustomFilterRuleEntity(
                    pattern = cleaned,
                    ruleType = type.name,
                    isEnabled = enabled
                )
            )
        }
    }

    suspend fun getAllCustomFilterRulesSnapshot(): List<CustomFilterRuleEntity> =
        customFilterRulesFlow.first()

    suspend fun getActiveCustomFilters(): Pair<List<String>, List<String>> {
        val rules = customFilterDao.getEnabledRules()
        val domains = rules.filter { it.ruleType == FilterRuleType.DOMAIN.name }.map { it.pattern }
        val keywords = rules.filter { it.ruleType == FilterRuleType.KEYWORD.name }.map { it.pattern }
        return domains to keywords
    }

    // Quran & Protection
    suspend fun getRandomOrRotatingAyah(seedMillis: Long = System.currentTimeMillis()): QuranAyahEntity {
        val list = quranDao.getAllAyahs().ifEmpty {
            quranDao.insertAll(QuranSeedData.ayahs)
            QuranSeedData.ayahs
        }
        val idx = abs((seedMillis / 1000L).toInt()) % list.size
        return list[idx]
    }

    suspend fun triggerFiveHourLock(
        packageName: String,
        appName: String,
        matchedTerm: String
    ): Pair<FiveHourLockEntity, QuranAyahEntity> {
        val now = System.currentTimeMillis()
        val fiveHoursMillis = 5L * 60L * 60L * 1000L
        val ayah = getRandomOrRotatingAyah(now)
        val lock = FiveHourLockEntity(
            packageName = packageName,
            appName = appName,
            lockedAtMillis = now,
            unlockAtMillis = now + fiveHoursMillis,
            triggerKeyword = matchedTerm,
            ayahId = ayah.id
        )
        fiveHourLockDao.pruneExpired(now)
        fiveHourLockDao.upsertLock(lock)
        protectionEventDao.insertEvent(
            ProtectionEventEntity(
                packageName = packageName,
                appName = appName,
                matchedTerm = matchedTerm,
                ayahRef = ayah.surahRefEnglish,
                timestampMillis = now
            )
        )
        return lock to ayah
    }

    suspend fun logProtectionEvent(
        packageName: String,
        appName: String,
        matchedTerm: String,
        ayahRef: String
    ) {
        protectionEventDao.insertEvent(
            ProtectionEventEntity(
                packageName = packageName,
                appName = appName,
                matchedTerm = matchedTerm,
                ayahRef = ayahRef,
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun getActiveFiveHourLock(packageName: String): FiveHourLockEntity? {
        val now = System.currentTimeMillis()
        fiveHourLockDao.pruneExpired(now)
        return fiveHourLockDao.getActiveLockForPackage(packageName, now)
    }

    suspend fun upsertFiveHourLockFromCloud(lock: FiveHourLockEntity) {
        val now = System.currentTimeMillis()
        if (lock.unlockAtMillis <= now) return
        val existing = fiveHourLockDao.getActiveLockForPackage(lock.packageName, now)
        if (existing == null || lock.unlockAtMillis > existing.unlockAtMillis) {
            fiveHourLockDao.upsertLock(lock)
        }
    }

    suspend fun getAyahById(ayahId: Int): QuranAyahEntity {
        val all = quranDao.getAllAyahs().ifEmpty { QuranSeedData.ayahs }
        return all.firstOrNull { it.id == ayahId } ?: all.first()
    }

    // App Blocking & Schedules
    suspend fun upsertBlockedApp(rule: BlockedAppEntity) = blockedAppDao.upsertRule(rule)
    suspend fun getBlockedRule(packageName: String): BlockedAppEntity? = blockedAppDao.getRule(packageName)
    suspend fun getAllBlockedRules(): List<BlockedAppEntity> = blockedAppDao.getAllRules()
    suspend fun removeBlockedRule(packageName: String) = blockedAppDao.deleteRule(packageName)

    // Usage Logs
    suspend fun replaceUsageLogsForDate(dateKey: String, logs: List<AppUsageLogEntity>) {
        appUsageLogDao.clearDate(dateKey)
        logs.forEach { appUsageLogDao.insertLog(it) }
    }

    // Smart Study Lock & Log
    suspend fun updateStudyLockConfig(
        enabled: Boolean,
        targetMinutes: Int,
        allDay: Boolean,
        windowStartMinute: Int,
        windowEndMinute: Int,
        blockAllNonComm: Boolean
    ) = preferences.updateStudyLockConfig(
        enabled = enabled,
        targetMinutes = targetMinutes,
        allDay = allDay,
        windowStartMinute = windowStartMinute,
        windowEndMinute = windowEndMinute,
        blockAllNonComm = blockAllNonComm
    )

    suspend fun toggleAllowedCommunicationApp(packageName: String, allowed: Boolean) =
        preferences.toggleAllowedCommunicationApp(packageName, allowed)

    suspend fun recordStudyProgress(
        durationSeconds: Int,
        subject: String,
        source: String,
        appendLog: Boolean,
        logDurationSeconds: Int = durationSeconds
    ) = preferences.recordStudyProgress(
        durationSeconds = durationSeconds,
        subject = subject,
        source = source,
        appendLog = appendLog,
        logDurationSeconds = logDurationSeconds
    )

    suspend fun purgeKeyboardLocks(runtimeImePackages: Set<String>) {
        val locks = fiveHourLockDao.observeAllLocks().first()
        locks.forEach { lock ->
            if (lock.packageName in runtimeImePackages || AdultFilterEngine.isKeyboardPackage(lock.packageName)) {
                fiveHourLockDao.deleteLockByPackage(lock.packageName)
            }
        }
        val rules = blockedAppDao.getAllRules()
        rules.forEach { rule ->
            if (rule.packageName in runtimeImePackages || AdultFilterEngine.isKeyboardPackage(rule.packageName)) {
                blockedAppDao.deleteRule(rule.packageName)
            }
        }
    }

    // Math Practice
    suspend fun insertMathRecord(record: MathPracticeRecordEntity) = mathPracticeDao.insertRecord(record)

    // Admin-synced Entitlement & Global Config
    suspend fun applyCloudSubscriptionState(
        isPremium: Boolean,
        tier: String,
        expiresAtMillis: Long,
        suspended: Boolean,
        activeLicenseCode: String = ""
    ) = preferences.applyCloudSubscriptionState(isPremium, tier, expiresAtMillis, suspended, activeLicenseCode)

    suspend fun applyGlobalAppConfig(
        noticeTitle: String,
        noticeMessage: String,
        noticeActive: Boolean,
        domains: List<String>,
        keywords: List<String>,
        monthlyPriceBdt: Int = 99,
        yearlyPriceBdt: Int = 799,
        lifetimePriceBdt: Int = 1999,
        bkashNumber: String = "",
        nagadNumber: String = "",
        supportContact: String = "mstrotnakhatun24ph@gmail.com",
        focusModeEnabled: Boolean = true,
        focusLeaderboardEnabled: Boolean = true,
        focusLeaderboardDifficulty: String = "BALANCED",
        focusDailyTargetHours: Int = 4,
        focusChallengeTitle: String = "Daily Deep Study Sprint",
        focusLeaderboardCustomNames: String = ""
    ) = preferences.applyGlobalAppConfig(
        noticeTitle = noticeTitle,
        noticeMessage = noticeMessage,
        noticeActive = noticeActive,
        domains = domains,
        keywords = keywords,
        monthlyPriceBdt = monthlyPriceBdt,
        yearlyPriceBdt = yearlyPriceBdt,
        lifetimePriceBdt = lifetimePriceBdt,
        bkashNumber = bkashNumber,
        nagadNumber = nagadNumber,
        supportContact = supportContact,
        focusModeEnabled = focusModeEnabled,
        focusLeaderboardEnabled = focusLeaderboardEnabled,
        focusLeaderboardDifficulty = focusLeaderboardDifficulty,
        focusDailyTargetHours = focusDailyTargetHours,
        focusChallengeTitle = focusChallengeTitle,
        focusLeaderboardCustomNames = focusLeaderboardCustomNames
    )

    suspend fun dismissGlobalNotice(signature: String) = preferences.dismissGlobalNotice(signature)

    suspend fun startWakeUpVerification(
        alarmId: Int,
        isTestRing: Boolean,
        soundId: String,
        customUri: String?,
        initialStage: String = GuardSettingsState.WAKEUP_STAGE_MATH
    ) = preferences.startWakeUpVerification(alarmId, isTestRing, soundId, customUri, initialStage)

    suspend fun advanceWakeUpToQr() = preferences.advanceWakeUpToQr()

    suspend fun clearWakeUpVerification() = preferences.clearWakeUpVerification()

    // SOLDIER Prayer Accountability
    suspend fun setSoldierEnabled(enabled: Boolean): Boolean = preferences.setSoldierEnabled(enabled)

    suspend fun activateSoldierStrictLock(durationDays: Int): Long =
        preferences.activateSoldierStrictLock(durationDays)

    suspend fun setSoldierCustomLockMode(mode: String) = preferences.setSoldierCustomLockMode(mode)

    suspend fun startSoldierCustomTimer(durationMinutes: Int, label: String) =
        preferences.startSoldierCustomTimer(durationMinutes, label)

    suspend fun stopSoldierCustomTimer() = preferences.stopSoldierCustomTimer()

    suspend fun updateSoldierSchedule(
        enabled: Boolean,
        startMinute: Int,
        endMinute: Int,
        activeDays: Set<String>
    ) = preferences.updateSoldierSchedule(enabled, startMinute, endMinute, activeDays)

    suspend fun markMotivationDismissed(motivationId: String) =
        preferences.markMotivationDismissed(motivationId)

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
    ) = preferences.updateSoldierLocationAndMadhab(
        locationMode = locationMode,
        city = city,
        country = country,
        countryCode = countryCode,
        latitude = latitude,
        longitude = longitude,
        timezoneId = timezoneId,
        methodId = methodId,
        madhab = madhab
    )

    suspend fun recordSoldierScheduleSynced(year: Int, source: String, syncedAtMillis: Long) =
        preferences.recordSoldierScheduleSynced(year, source, syncedAtMillis)

    suspend fun markSoldierPrayerCompleted(
        targetDateKey: String,
        waqtName: String,
        yesterdayDateKey: String
    ) = preferences.markSoldierPrayerCompleted(targetDateKey, waqtName, yesterdayDateKey)

    // v2.0 Unbreakable Study Plan, Onboarding Profile, Night Curfew & YouTube Study Mode
    suspend fun lockStudyPlan(
        tier: StudyPlanTier,
        targetMinutes: Int,
        allDay: Boolean,
        windowStartMinute: Int,
        windowEndMinute: Int,
        blockAllNonComm: Boolean
    ): Boolean = preferences.lockStudyPlan(
        tier = tier,
        targetMinutes = targetMinutes,
        allDay = allDay,
        windowStartMinute = windowStartMinute,
        windowEndMinute = windowEndMinute,
        blockAllNonComm = blockAllNonComm
    )

    suspend fun saveUserProfileOnboarding(
        religion: AppReligion,
        countryCode: String,
        countryName: String,
        studyGroup: String,
        completed: Boolean = true
    ) = preferences.saveUserProfileOnboarding(
        religion = religion,
        countryCode = countryCode,
        countryName = countryName,
        studyGroup = studyGroup,
        completed = completed
    )

    suspend fun updateNightCurfewConfig(
        enabled: Boolean,
        startMinute: Int,
        endMinute: Int
    ) = preferences.updateNightCurfewConfig(enabled, startMinute, endMinute)

    suspend fun updateYouTubeStudyConfig(
        enabled: Boolean,
        blockShorts: Boolean
    ) = preferences.updateYouTubeStudyConfig(enabled, blockShorts)

    suspend fun setYouTubeAllowedChannel(channelName: String, allowed: Boolean) =
        preferences.setYouTubeAllowedChannel(channelName, allowed)

    // v3.0 Exam Countdowns, Batched Notifications, Setup Guide & Clean Streak
    suspend fun upsertExamCountdown(exam: ExamCountdownEntity): Long = examCountdownDao.upsertExam(exam)
    suspend fun deleteExamCountdown(id: Int) = examCountdownDao.deleteExamById(id)

    suspend fun insertBatchedNotification(item: BatchedNotificationEntity) {
        batchedNotificationDao.insertBatched(item)
        preferences.setFocusDigestPending(true)
    }

    suspend fun clearBatchedNotifications() {
        batchedNotificationDao.clearAllBatched()
        preferences.setFocusDigestPending(false)
    }

    suspend fun setActivationGuideCompleted(completed: Boolean) =
        preferences.setActivationGuideCompleted(completed)

    suspend fun evaluateDailyCleanStreak(
        todayKey: String,
        yesterdayKey: String,
        hasAdultViolationToday: Boolean
    ) = preferences.evaluateDailyCleanStreak(todayKey, yesterdayKey, hasAdultViolationToday)

    suspend fun setFocusDigestPending(pending: Boolean) =
        preferences.setFocusDigestPending(pending)

    // v4.0 Strict Mode, Feature Time-Locks, Website Allowlist, Focus Theme & Prayer Silence
    suspend fun activateStrictMode(
        days: Int,
        blockUninstall: Boolean,
        blockSplitScreen: Boolean,
        blockFloatingWindow: Boolean,
        lockPrivateDns: Boolean
    ) = preferences.activateStrictMode(
        days = days,
        blockUninstall = blockUninstall,
        blockSplitScreen = blockSplitScreen,
        blockFloatingWindow = blockFloatingWindow,
        lockPrivateDns = lockPrivateDns
    )

    suspend fun lockFeatureForDuration(featureKey: String, durationMinutes: Int) =
        preferences.lockFeatureForDuration(featureKey, durationMinutes)

    suspend fun setWebsiteFilterMode(mode: AdultFilterEngine.WebsiteFilterMode) =
        preferences.setWebsiteFilterMode(mode)

    suspend fun setAllowedWebsite(rawDomain: String, allowed: Boolean) =
        preferences.setAllowedWebsite(rawDomain, allowed)

    suspend fun setFocusTheme(themeId: String) =
        preferences.setFocusTheme(themeId)

    suspend fun setPrayerSilenceEnabled(enabled: Boolean) =
        preferences.setPrayerSilenceEnabled(enabled)

    suspend fun setPrayerSilenceWaqtEnabled(waqt: PrayerWaqt, enabled: Boolean) =
        preferences.setPrayerSilenceWaqtEnabled(waqt, enabled)

    suspend fun setPrayerSilenceDurationMinutes(durationMin: Int) =
        preferences.setPrayerSilenceDurationMinutes(durationMin)

    suspend fun setPrayerSilenceWaqtOffsets(
        waqt: PrayerWaqt,
        startOffsetMinutes: Int,
        durationMinutes: Int
    ) = preferences.setPrayerSilenceWaqtOffsets(waqt, startOffsetMinutes, durationMinutes)

    suspend fun savePrayerSilencePreviousFilter(filter: Int) =
        preferences.savePrayerSilencePreviousFilter(filter)

    // 100% Offline Wellbeing, Journal, Habits, Sacred Counters & Encrypted Backup
    suspend fun setLocalVpnEnabled(enabled: Boolean) = preferences.setLocalVpnEnabled(enabled)
    suspend fun setLocalVpnBlockGambling(enabled: Boolean) = preferences.setLocalVpnBlockGambling(enabled)
    suspend fun updateDetoxVeilConfig(
        enabled: Boolean,
        scheduled: Boolean,
        startMinute: Int,
        endMinute: Int,
        intensity: Float
    ) = preferences.updateDetoxVeilConfig(enabled, scheduled, startMinute, endMinute, intensity)

    suspend fun setPostureGuardEnabled(enabled: Boolean) = preferences.setPostureGuardEnabled(enabled)
    suspend fun setBreathingFrictionEnabled(enabled: Boolean) = preferences.setBreathingFrictionEnabled(enabled)
    suspend fun incrementTasbih() = preferences.incrementTasbih()
    suspend fun resetTasbih() = preferences.resetTasbih()
    suspend fun setTasbihTarget(target: Int) = preferences.setTasbihTarget(target)
    suspend fun updateKhatamProgress(pagesRead: Int, targetDays: Int) =
        preferences.updateKhatamProgress(pagesRead, targetDays)

    suspend fun updateSabbathConfig(
        enabled: Boolean,
        dayOfWeek: Int,
        startMinute: Int,
        endMinute: Int
    ) = preferences.updateSabbathConfig(enabled, dayOfWeek, startMinute, endMinute)

    suspend fun setMindfulLoopEnabled(enabled: Boolean) = preferences.setMindfulLoopEnabled(enabled)
    suspend fun updateMindfulLoopConfig(
        sensitivityCode: String,
        cooldownMinutes: Int,
        lateNightBoost: Boolean
    ) = preferences.updateMindfulLoopConfig(sensitivityCode, cooldownMinutes, lateNightBoost)

    suspend fun setMindfulLoopCooldownUntil(untilMillis: Long) =
        preferences.setMindfulLoopCooldownUntil(untilMillis)

    suspend fun recordMindfulLoopMetrics(
        addPickup: Int = 0,
        addGhostCheck: Int = 0,
        addNoNotifCheck: Int = 0,
        addTriggeredLoop: Int = 0,
        addBlockedLoop: Int = 0,
        addMinutesSaved: Int = 0,
        riskScore: Int = 0,
        recordHabitHour: Int = -1
    ) = preferences.recordMindfulLoopMetrics(
        addPickup = addPickup,
        addGhostCheck = addGhostCheck,
        addNoNotifCheck = addNoNotifCheck,
        addTriggeredLoop = addTriggeredLoop,
        addBlockedLoop = addBlockedLoop,
        addMinutesSaved = addMinutesSaved,
        riskScore = riskScore,
        recordHabitHour = recordHabitHour
    )

    suspend fun resetMindfulLoopDailyStats() = preferences.resetMindfulLoopDailyStats()

    // APIC v1.0 offline-only persistence with automatic 30-day data retention
    suspend fun recordApicSnapshot(output: com.example.intelligence.ApicDecisionOutput) {
        val now = output.evaluatedAtMillis
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date(now))
        apicSnapshotDao.insertSnapshot(
            ApicBehaviorSnapshotEntity(
                dateKey = dateKey,
                timestampMillis = now,
                digitalCompulsionIndex = output.mathScores.digitalCompulsionIndex,
                adaptiveRiskScore = output.mathScores.adaptiveRiskScore,
                controlLevel = output.controlLevel.level,
                unlockFrequencyScore = output.mathScores.unlockFrequencyScore,
                repetitiveUsageScore = output.mathScores.repetitiveUsageScore,
                sessionDurationScore = output.mathScores.sessionDurationScore,
                focusInterruptionScore = output.mathScores.focusInterruptionScore,
                notificationFatigueScore = output.notificationFatigueScore,
                habitImprovementScore = output.mathScores.habitImprovementScore,
                confidence = output.confidence,
                primarySignalCode = output.primarySignalCode
            )
        )
        val thirtyDaysAgo = now - 30L * 24L * 60L * 60L * 1000L
        apicSnapshotDao.pruneOlderThan(thirtyDaysAgo)
    }

    suspend fun recordApicIntervention(
        packageName: String,
        appName: String,
        output: com.example.intelligence.ApicDecisionOutput,
        complied: Boolean = false
    ): Long {
        val id = apicInterventionDao.insertIntervention(
            ApicInterventionEntity(
                timestampMillis = output.evaluatedAtMillis,
                packageName = packageName.take(120),
                appName = appName.take(80),
                controlLevel = output.controlLevel.level,
                primarySignalCode = output.primarySignalCode,
                recommendedAction = output.recommendedAction.code,
                reasonEn = output.reasonEn.take(240),
                reasonBn = output.reasonBn.take(240),
                riskBefore = output.mathScores.adaptiveRiskScore,
                complied = complied
            )
        )
        val thirtyDaysAgo = output.evaluatedAtMillis - 30L * 24L * 60L * 60L * 1000L
        apicInterventionDao.pruneOlderThan(thirtyDaysAgo)
        return id
    }

    suspend fun updateApicInterventionOutcome(id: Long, complied: Boolean, riskAfter: Int) {
        if (id > 0L) {
            apicInterventionDao.updateOutcome(id, complied, riskAfter.coerceIn(0, 100))
        }
    }

    suspend fun clearAllApicLocalData() {
        apicSnapshotDao.clearAll()
        apicInterventionDao.clearAll()
        com.example.intelligence.ApicRuntime.resetLocalState()
    }

    // AP-HIF Phase 2 offline-only research storage with automatic 30-day retention
    suspend fun recordHifEnergySample(snapshot: com.example.ap_hif.integration.HifCoordinatorSnapshot) {
        val now = snapshot.evaluatedAtMillis
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date(now))
        val raw = snapshot.aes.computation.rawScore
        val rawState = when {
            raw >= 75.0 -> "FOCUS_READY"
            raw >= 55.0 -> "ATTENTION_STABLE"
            raw >= 35.0 -> "ATTENTION_DECLINING"
            else -> "RECOVERY_RECOMMENDED"
        }
        hifEnergySampleDao.insertSample(
            HifEnergySampleEntity(
                dateKey = dateKey,
                timestampMillis = now,
                aeScore = snapshot.aes.computation.displayScore,
                rawScore = raw,
                recoveryBonus = snapshot.aes.computation.recoveryBonus,
                stateCode = snapshot.aes.state.code,
                rawStateCode = rawState,
                factorU = snapshot.aes.factors.continuousUsageLoadU,
                factorS = snapshot.aes.factors.appSwitchingVolatilityS,
                factorF = snapshot.aes.factors.focusConsistencyDeficitF,
                factorD = snapshot.aes.factors.distractionScrollDensityD,
                confidence = snapshot.aes.factors.confidence,
                selfReportedFocus = snapshot.aes.factors.selfReportedFocusRating
            )
        )
        val thirtyDaysAgo = now - 30L * 24L * 60L * 60L * 1000L
        hifEnergySampleDao.pruneOlderThan(thirtyDaysAgo)
    }

    suspend fun upsertHifIntentSession(
        session: com.example.ap_hif.ive.ActiveIntentSession,
        driftScore: Int,
        stateCode: String
    ) {
        hifIntentSessionDao.upsertSession(
            HifIntentSessionEntity(
                sessionId = session.id,
                categoryCode = session.category.code,
                purposeNote = session.purposeNote.take(120),
                startedAtMillis = session.startedAtMillis,
                expiresAtMillis = session.expiresAtMillis,
                overrideUntilMillis = session.overrideUntilMillis,
                completed = session.completed,
                finalDriftScore = driftScore.coerceIn(0, 100),
                finalStateCode = stateCode.take(32)
            )
        )
        val thirtyDaysAgo = System.currentTimeMillis() - 30L * 24L * 60L * 60L * 1000L
        hifIntentSessionDao.pruneOlderThan(thirtyDaysAgo)
    }

    suspend fun recordHifFeedbackEvent(
        engine: String,
        feedbackType: String,
        note: String = "",
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        hifFeedbackEventDao.insertFeedback(
            HifFeedbackEventEntity(
                timestampMillis = timestampMillis,
                engine = engine.take(16),
                feedbackType = feedbackType.take(24),
                note = note.take(160)
            )
        )
        val thirtyDaysAgo = timestampMillis - 30L * 24L * 60L * 60L * 1000L
        hifFeedbackEventDao.pruneOlderThan(thirtyDaysAgo)
    }

    suspend fun clearAllHifRoomData() {
        hifEnergySampleDao.clearAll()
        hifIntentSessionDao.clearAll()
        hifFeedbackEventDao.clearAll()
    }

    suspend fun addJournalEntry(title: String, body: String, mood: String) {
        val cleanBody = body.trim()
        if (cleanBody.isEmpty()) return
        journalDao.upsert(
            JournalEntryEntity(
                title = title.trim().ifEmpty { "Daily Reflection" }.take(80),
                body = cleanBody.take(4000),
                mood = mood.trim().ifEmpty { "Calm" }.take(24),
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteJournalEntry(id: Int) = journalDao.deleteById(id)

    suspend fun addHabitItem(name: String, category: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        habitDao.upsert(
            HabitItemEntity(
                name = clean.take(60),
                category = category.trim().ifEmpty { "Discipline" }.take(30)
            )
        )
    }

    suspend fun toggleHabitCompletedToday(habit: HabitItemEntity) {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val todayKey = fmt.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterdayKey = fmt.format(cal.time)

        val updated = computeToggledHabit(
            habit = habit,
            todayKey = todayKey,
            yesterdayKey = yesterdayKey
        )
        habitDao.upsert(updated)
    }

    suspend fun deleteHabitItem(id: Int) = habitDao.deleteById(id)

    suspend fun exportEncryptedBackup(password: String): ByteArray {
        val snap = preferences.getSnapshot()
        val journals = journalDao.getAll().map {
            JournalCryptoEngine.JournalBackupRecord(it.title, it.body, it.mood, it.createdAtMillis)
        }
        val habits = habitDao.getAll().map {
            JournalCryptoEngine.HabitBackupRecord(it.name, it.category, it.streakDays, it.lastCompletedDateKey)
        }
        val domains = customFilterDao.getEnabledRules()
            .filter { it.ruleType == FilterRuleType.DOMAIN.name }
            .map { it.pattern }
        val payload = JournalCryptoEngine.BackupPayload(
            exportedAtMillis = System.currentTimeMillis(),
            religion = snap.religion,
            tasbihTotal = snap.tasbihTotalAllTime,
            khatamPagesRead = snap.khatamPagesRead,
            khatamTargetDays = snap.khatamTargetDays,
            customDomains = domains,
            journals = journals,
            habits = habits
        )
        val json = JournalCryptoEngine.serializePayload(payload)
        return JournalCryptoEngine.encryptBackup(json, password)
    }

    suspend fun importEncryptedBackup(encryptedBytes: ByteArray, password: String): String {
        val json = JournalCryptoEngine.decryptBackup(encryptedBytes, password)
        val payload = JournalCryptoEngine.deserializePayload(json)

        val existingJournals = journalDao.getAll().map { it.createdAtMillis to it.title }.toSet()
        var addedJournals = 0
        payload.journals.forEach { rec ->
            if ((rec.createdAtMillis to rec.title) !in existingJournals && rec.body.isNotBlank()) {
                journalDao.upsert(
                    JournalEntryEntity(
                        title = rec.title.ifBlank { "Restored Reflection" },
                        body = rec.body,
                        mood = rec.mood.ifBlank { "Calm" },
                        createdAtMillis = rec.createdAtMillis
                    )
                )
                addedJournals++
            }
        }

        val existingHabits = habitDao.getAll().map { it.name.lowercase(Locale.US) }.toSet()
        var addedHabits = 0
        payload.habits.forEach { h ->
            if (h.name.isNotBlank() && h.name.lowercase(Locale.US) !in existingHabits) {
                habitDao.upsert(
                    HabitItemEntity(
                        name = h.name,
                        category = h.category.ifBlank { "Discipline" },
                        streakDays = h.streakDays.coerceAtLeast(0),
                        lastCompletedDateKey = h.lastCompletedDateKey
                    )
                )
                addedHabits++
            }
        }

        payload.customDomains.forEach { domain ->
            addCustomFilterRule(domain, FilterRuleType.DOMAIN)
        }
        preferences.applyOfflineBackupPrefs(
            tasbihTotal = payload.tasbihTotal,
            khatamPagesRead = payload.khatamPagesRead,
            khatamTargetDays = payload.khatamTargetDays
        )
        return "Restored $addedJournals journal(s), $addedHabits habit(s), ${payload.customDomains.size} domain(s)."
    }

    companion object {
        fun computeToggledHabit(
            habit: HabitItemEntity,
            todayKey: String,
            yesterdayKey: String
        ): HabitItemEntity {
            return if (habit.lastCompletedDateKey == todayKey) {
                val dec = (habit.streakDays - 1).coerceAtLeast(0)
                habit.copy(
                    streakDays = dec,
                    lastCompletedDateKey = if (dec > 0) yesterdayKey else ""
                )
            } else {
                val nextStreak = if (habit.lastCompletedDateKey == yesterdayKey) {
                    habit.streakDays.coerceAtLeast(0) + 1
                } else {
                    1
                }
                habit.copy(
                    streakDays = nextStreak,
                    lastCompletedDateKey = todayKey
                )
            }
        }
    }
}
