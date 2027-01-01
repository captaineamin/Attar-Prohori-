package com.example.ui

import android.app.Application
import android.content.Intent
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.HikmatixApp
import com.example.alarm.AlarmScheduler
import com.example.alarm.AlarmService
import com.example.alarm.WakeUpSessionGuard
import com.example.audio.SoundscapeEngine
import com.example.audio.SoundscapePreset
import com.example.audio.SoundscapeUiState
import com.example.data.local.AppReligion
import com.example.data.local.AppUsageLogEntity
import com.example.data.local.BatchedNotificationEntity
import com.example.data.local.BlockedAppEntity
import com.example.data.local.CustomFilterRuleEntity
import com.example.data.local.ExamCountdownEntity
import com.example.data.local.FilterRuleType
import com.example.data.local.FiveHourLockEntity
import com.example.data.local.GuardSettingsState
import com.example.data.local.HabitItemEntity
import com.example.data.local.JournalEntryEntity
import com.example.data.local.MathAlarmEntity
import com.example.data.local.MathPracticeRecordEntity
import com.example.data.local.ProtectionEventEntity
import com.example.data.local.QuranAyahEntity
import com.example.data.local.StudyPlanTier
import com.example.engine.AdultFilterEngine
import com.example.protection.AppDailyUsageSummary
import com.example.protection.GuardPermissionsStatus
import com.example.protection.InstalledAppInfo
import com.example.protection.LocalShieldVpnService
import com.example.protection.PermissionHelper
import com.example.protection.UsageStatsHelper
import com.example.widget.AttarFocusWidgetProvider
import com.example.soldier.AnnualPrayerSchedule
import com.example.soldier.LocationHelper
import com.example.soldier.PrayerMadhab
import com.example.soldier.PrayerSilenceScheduler
import com.example.soldier.PrayerTimeEngine
import com.example.soldier.PrayerWaqt
import com.example.soldier.SoldierEvaluation
import com.example.soldier.SoldierScheduleStore
import com.example.soldier.WorldCityPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as HikmatixApp
    private val repo = app.repository

    private val clockTicker = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(10_000L)
        }
    }

    val settings: StateFlow<GuardSettingsState> = repo.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        GuardSettingsState()
    )

    val alarms: StateFlow<List<MathAlarmEntity>> = repo.alarmsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val ayahs: StateFlow<List<QuranAyahEntity>> = repo.ayahsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val activeFiveHourLocks: StateFlow<List<FiveHourLockEntity>> =
        combine(repo.allFiveHourLocksFlow, clockTicker) { locks, now ->
            locks.filter { it.unlockAtMillis > now }
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val protectionEvents: StateFlow<List<ProtectionEventEntity>> =
        repo.recentProtectionEventsFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val customFilterRules: StateFlow<List<CustomFilterRuleEntity>> =
        repo.customFilterRulesFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val blockedApps: StateFlow<List<BlockedAppEntity>> = repo.blockedAppsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val mathRecords: StateFlow<List<MathPracticeRecordEntity>> = repo.mathRecordsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val examCountdowns: StateFlow<List<ExamCountdownEntity>> = repo.examCountdownsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val batchedNotifications: StateFlow<List<BatchedNotificationEntity>> =
        repo.batchedNotificationsFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val recentUsageLogs: StateFlow<List<AppUsageLogEntity>> =
        repo.recentUsageLogsFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val journalEntries: StateFlow<List<JournalEntryEntity>> =
        repo.journalEntriesFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val habitItems: StateFlow<List<HabitItemEntity>> =
        repo.habitItemsFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val apicSnapshots: StateFlow<List<com.example.data.local.ApicBehaviorSnapshotEntity>> =
        repo.apicSnapshotsFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val apicInterventions: StateFlow<List<com.example.data.local.ApicInterventionEntity>> =
        repo.apicInterventionsFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val hifEnergySamples: StateFlow<List<com.example.data.local.HifEnergySampleEntity>> =
        repo.hifEnergySamplesFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val hifIntentSessions: StateFlow<List<com.example.data.local.HifIntentSessionEntity>> =
        repo.hifIntentSessionsFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val hifFeedbackEvents: StateFlow<List<com.example.data.local.HifFeedbackEventEntity>> =
        repo.hifFeedbackEventsFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    @Volatile
    private var lastHifSamplePersistMillis: Long = 0L

    val soundscapeState: StateFlow<SoundscapeUiState> = SoundscapeEngine.state

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _todayUsage = MutableStateFlow<List<AppDailyUsageSummary>>(emptyList())
    val todayUsage: StateFlow<List<AppDailyUsageSummary>> = _todayUsage.asStateFlow()

    private val _weeklyTotals = MutableStateFlow<List<Pair<String, Int>>>(emptyList())
    val weeklyTotals: StateFlow<List<Pair<String, Int>>> = _weeklyTotals.asStateFlow()

    private val _permissions = MutableStateFlow(PermissionHelper.getStatus(application))
    val permissions: StateFlow<GuardPermissionsStatus> = _permissions.asStateFlow()

    private val _soldierSchedule = MutableStateFlow<AnnualPrayerSchedule?>(null)
    val soldierSchedule: StateFlow<AnnualPrayerSchedule?> = _soldierSchedule.asStateFlow()

    private val _soldierSyncing = MutableStateFlow(false)
    val soldierSyncing: StateFlow<Boolean> = _soldierSyncing.asStateFlow()

    private val _soldierSyncMessage = MutableStateFlow<String?>(null)
    val soldierSyncMessage: StateFlow<String?> = _soldierSyncMessage.asStateFlow()

    @Volatile
    private var lastUsageRefreshMillis: Long = 0L

    init {
        refreshInstalledApps()
        refreshSystemState()
        loadOrComputeSoldierSchedule()
        refreshDailyCleanStreak()
        com.example.ap_hif.integration.HifLocalStore.loadIntoCoordinator(app)
        refreshApHifEvaluation()
        viewModelScope.launch(Dispatchers.IO) {
            clockTicker.collect { now ->
                val s = repo.getSettingsSnapshot()
                var changed = false
                if (s.focusSessionEndMillis in 1..now) {
                    repo.stopFocusSession()
                    changed = true
                }
                if (changed) {
                    AttarFocusWidgetProvider.requestRefresh(app)
                }
            }
        }
    }

    fun refreshSystemState() {
        val prevUsageGranted = _permissions.value.usageStatsGranted
        val updated = PermissionHelper.getStatus(app)
        _permissions.value = updated
        refreshUsageStats(force = !prevUsageGranted && updated.usageStatsGranted)
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.getSettingsSnapshot().localVpnEnabled && !LocalShieldVpnService.isServiceRunning) {
                repo.setLocalVpnEnabled(false)
            }
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            _installedApps.value = UsageStatsHelper.getInstalledLaunchableApps(app)
        }
    }

    fun refreshUsageStats(force: Boolean = true) {
        val now = System.currentTimeMillis()
        if (!force && now - lastUsageRefreshMillis < 15_000L) return
        lastUsageRefreshMillis = now

        viewModelScope.launch(Dispatchers.IO) {
            val todayList = UsageStatsHelper.getUsageForDay(app, 0)
            _todayUsage.value = todayList
            val todayKey = UsageStatsHelper.getTodayDateKey()
            if (todayList.isNotEmpty()) {
                repo.replaceUsageLogsForDate(todayKey, UsageStatsHelper.toRoomLogs(todayKey, todayList))
            }
            _weeklyTotals.value = UsageStatsHelper.getWeeklyUsageBreakdown(app)
        }
    }

    // Global 15-Language Engine
    fun setLanguage(lang: String) {
        val normalized = com.example.i18n.AppLanguagePreferences.setLanguage(app, lang)
        viewModelScope.launch { repo.setLanguage(normalized) }
    }

    // Alarms
    fun saveAlarm(alarm: MathAlarmEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val sanitized = alarm.copy(snoozeLimit = 0)
            val id = repo.upsertAlarm(sanitized)
            val saved = sanitized.copy(id = if (sanitized.id == 0) id else sanitized.id)
            AlarmScheduler.scheduleAlarm(app, saved)
        }
    }

    fun toggleAlarm(alarm: MathAlarmEntity, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = alarm.copy(isEnabled = enabled)
            repo.upsertAlarm(updated)
            AlarmScheduler.scheduleAlarm(app, updated)
        }
    }

    fun deleteAlarm(alarm: MathAlarmEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            AlarmScheduler.cancelAlarm(app, alarm.id)
            repo.deleteAlarm(alarm)
        }
    }

    fun triggerTestAlarm(alarmId: Int) {
        WakeUpSessionGuard.clearDismissalForNewTrigger()
        val intent = Intent(app, AlarmService::class.java).apply {
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmService.EXTRA_TEST_RING, true)
            putExtra(AlarmService.EXTRA_NEW_TRIGGER, true)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                app.startForegroundService(intent)
            } else {
                app.startService(intent)
            }
        }.onFailure { err ->
            android.util.Log.w("MainViewModel", "Test alarm FGS start failed: ${err.javaClass.simpleName}")
        }
    }

    // Protection & Anti-Tamper
    fun setProtectionEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setProtectionEnabled(enabled)
            AttarFocusWidgetProvider.requestRefresh(app)
        }
    }

    fun setBlockAllAdultWebsites(enabled: Boolean) {
        viewModelScope.launch { repo.setBlockAllAdultWebsites(enabled) }
    }

    fun setAdultBlurEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setAdultBlurEnabled(enabled) }
    }

    fun setVisualDetectionEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setVisualDetectionEnabled(enabled) }
    }

    fun setAntiTamperEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setAntiTamperEnabled(enabled) }
    }

    fun setCustomFilterFiveHourLock(enabled: Boolean) {
        viewModelScope.launch { repo.setCustomFilterFiveHourLock(enabled) }
    }

    fun setReelsBlockEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setReelsBlockEnabled(enabled) }
    }

    fun setReelsPlatformEnabled(platformFeatureKey: String, enabled: Boolean) {
        viewModelScope.launch { repo.setReelsPlatformEnabled(platformFeatureKey, enabled) }
    }

    fun activateStrictMode(
        days: Int,
        blockUninstall: Boolean,
        blockSplitScreen: Boolean,
        blockFloatingWindow: Boolean,
        lockPrivateDns: Boolean
    ) {
        viewModelScope.launch {
            repo.activateStrictMode(
                days = days,
                blockUninstall = blockUninstall,
                blockSplitScreen = blockSplitScreen,
                blockFloatingWindow = blockFloatingWindow,
                lockPrivateDns = lockPrivateDns
            )
            AttarFocusWidgetProvider.requestRefresh(app)
        }
    }

    fun lockFeatureForDuration(featureKey: String, durationMinutes: Int) {
        viewModelScope.launch {
            repo.lockFeatureForDuration(featureKey, durationMinutes)
            AttarFocusWidgetProvider.requestRefresh(app)
        }
    }

    fun setWebsiteFilterMode(mode: AdultFilterEngine.WebsiteFilterMode) {
        viewModelScope.launch { repo.setWebsiteFilterMode(mode) }
    }

    fun setAllowedWebsite(domain: String, allowed: Boolean) {
        viewModelScope.launch { repo.setAllowedWebsite(domain, allowed) }
    }

    fun setFocusTheme(themeId: String) {
        viewModelScope.launch { repo.setFocusTheme(themeId) }
    }

    fun setPrayerSilenceEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setPrayerSilenceEnabled(enabled)
            runCatching { PrayerSilenceScheduler.scheduleNext(app) }
        }
    }

    fun setPrayerSilenceWaqtEnabled(waqt: PrayerWaqt, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setPrayerSilenceWaqtEnabled(waqt, enabled)
            runCatching { PrayerSilenceScheduler.scheduleNext(app) }
        }
    }

    fun setPrayerSilenceDurationMinutes(durationMin: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setPrayerSilenceDurationMinutes(durationMin)
            runCatching { PrayerSilenceScheduler.scheduleNext(app) }
        }
    }

    fun setPrayerSilenceWaqtOffsets(
        waqt: PrayerWaqt,
        startOffsetMinutes: Int,
        durationMinutes: Int
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setPrayerSilenceWaqtOffsets(waqt, startOffsetMinutes, durationMinutes)
            runCatching { PrayerSilenceScheduler.scheduleNext(app) }
        }
    }

    // Custom Domain & Text Filters
    fun addCustomFilterRule(pattern: String, type: FilterRuleType) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.addCustomFilterRule(pattern, type)
        }
    }

    fun toggleCustomFilterRule(id: Int, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.toggleCustomFilterRule(id, enabled)
        }
    }

    fun deleteCustomFilterRule(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteCustomFilterRule(id)
        }
    }

    // App Block & Schedules
    fun toggleAlwaysBlock(packageName: String, appName: String, blocked: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repo.getBlockedRule(packageName)
            val updated = (existing ?: BlockedAppEntity(packageName = packageName, appName = appName))
                .copy(isAlwaysBlocked = blocked)
            saveOrPruneRule(updated)
        }
    }

    fun setTemporaryBlock(packageName: String, appName: String, durationMinutes: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repo.getBlockedRule(packageName)
            val until = if (durationMinutes > 0) {
                System.currentTimeMillis() + durationMinutes * 60_000L
            } else {
                0L
            }
            val updated = (existing ?: BlockedAppEntity(packageName = packageName, appName = appName))
                .copy(tempBlockUntilMillis = until)
            saveOrPruneRule(updated)
        }
    }

    fun setScheduleRule(
        packageName: String,
        appName: String,
        dailyLimitMinutes: Int,
        startDateMillis: Long,
        endDateMillis: Long
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repo.getBlockedRule(packageName)
            val updated = (existing ?: BlockedAppEntity(packageName = packageName, appName = appName))
                .copy(
                    dailyLimitMinutes = dailyLimitMinutes,
                    scheduleStartDateMillis = startDateMillis,
                    scheduleEndDateMillis = endDateMillis
                )
            saveOrPruneRule(updated)
        }
    }

    fun removeScheduleRule(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repo.getBlockedRule(packageName) ?: return@launch
            val updated = existing.copy(
                dailyLimitMinutes = 0,
                scheduleStartDateMillis = 0L,
                scheduleEndDateMillis = 0L
            )
            saveOrPruneRule(updated)
        }
    }

    fun startFocusSession(
        durationMinutes: Int,
        label: String,
        selectedPackages: List<Pair<String, String>> = emptyList(),
        lockInApp: Boolean = false
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.startFocusSession(durationMinutes, label, selectedPackages, lockInApp)
            AttarFocusWidgetProvider.requestRefresh(app)
        }
    }

    fun stopFocusSession() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.stopFocusSession()
            AttarFocusWidgetProvider.requestRefresh(app)
        }
    }

    fun setFocusCustomImagePath(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setFocusCustomImagePath(path)
        }
    }

    fun setFocusCustomAudio(uri: String, displayName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setFocusCustomAudio(uri, displayName)
        }
    }

    fun setFocusCustomNote(note: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setFocusCustomNote(note)
        }
    }

    fun setFocusPomodoroConfig(enabled: Boolean, breakMinutes: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setFocusPomodoroConfig(enabled, breakMinutes)
        }
    }

    fun clearFocusAntiCheatWarning() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.clearFocusAntiCheatWarning()
        }
    }

    fun ensureFocusMaskedCodename(seed: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val generated = com.example.engine.FocusLeaderboardEngine.generateMaskedCodename(seed)
            repo.ensureFocusMaskedCodename(generated)
        }
    }

    fun saveVisualShieldConfig(config: com.example.engine.VisualShieldConfig) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.saveVisualShieldConfig(config)
        }
    }

    fun recordVisualShieldCounter(
        visualsBlurredDelta: Int = 0,
        sitesBlockedDelta: Int = 0,
        toxicSearchesDelta: Int = 0,
        shortsHiddenDelta: Int = 0
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.incrementVisualShieldCounter(
                visualsBlurredDelta = visualsBlurredDelta,
                sitesBlockedDelta = sitesBlockedDelta,
                toxicSearchesDelta = toxicSearchesDelta,
                shortsHiddenDelta = shortsHiddenDelta
            )
        }
    }

    fun setBlockedWebCategory(categoryId: String, blocked: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setBlockedWebCategory(categoryId, blocked)
        }
    }

    fun saveRecurringSchedule(schedule: com.attarprohori.shared.RecurringBlockSchedule) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = repo.getSettingsSnapshot().parsedRecurringSchedules().toMutableList()
            val idx = current.indexOfFirst { it.id == schedule.id }
            if (idx >= 0) {
                current[idx] = schedule
            } else {
                current.add(schedule)
            }
            repo.saveRecurringSchedules(current)
        }
    }

    fun toggleRecurringSchedule(scheduleId: String, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = repo.getSettingsSnapshot().parsedRecurringSchedules().map { s ->
                if (s.id == scheduleId) s.copy(enabled = enabled) else s
            }
            repo.saveRecurringSchedules(updated)
        }
    }

    fun deleteRecurringSchedule(scheduleId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = repo.getSettingsSnapshot().parsedRecurringSchedules().filterNot { it.id == scheduleId }
            repo.saveRecurringSchedules(updated)
        }
    }

    fun generateEmergencyCodes(count: Int = 3, onGenerated: (List<com.example.engine.GeneratedEmergencyCode>) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val batch = com.example.engine.EmergencyCodeEngine.generateBatch(count = count)
            repo.saveEmergencyCodes(batch.map { it.record })
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                onGenerated(batch)
            }
        }
    }

    fun redeemEmergencyCode(enteredCode: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = repo.redeemEmergencyCode(enteredCode)
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                onResult(ok)
            }
        }
    }

    fun setFocusLockEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setFocusLockEnabled(enabled)
        }
    }

    fun setFocusDefaultDurationMinutes(minutes: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setFocusDefaultDurationMinutes(minutes)
        }
    }

    fun setLaunchIntroEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setLaunchIntroEnabled(enabled)
        }
    }

    private suspend fun saveOrPruneRule(rule: BlockedAppEntity) {
        val now = System.currentTimeMillis()
        val hasAnyRule = rule.isAlwaysBlocked ||
            rule.tempBlockUntilMillis > now ||
            rule.focusBlockActive ||
            rule.dailyLimitMinutes > 0
        if (hasAnyRule) {
            repo.upsertBlockedApp(rule)
        } else {
            repo.removeBlockedRule(rule.packageName)
        }
    }

    // Math Practice
    fun recordMathPractice(
        topic: String,
        difficulty: String,
        totalQuestions: Int,
        correctCount: Int,
        durationSeconds: Int,
        isDailyChallenge: Boolean
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.insertMathRecord(
                MathPracticeRecordEntity(
                    topic = topic,
                    difficulty = difficulty,
                    totalQuestions = totalQuestions,
                    correctCount = correctCount,
                    durationSeconds = durationSeconds,
                    isDailyChallenge = isDailyChallenge
                )
            )
            if (isDailyChallenge) {
                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val cal = Calendar.getInstance()
                val todayKey = fmt.format(cal.time)
                cal.add(Calendar.DAY_OF_YEAR, -1)
                val yesterdayKey = fmt.format(cal.time)
                repo.markDailyChallengeCompleted(todayKey, yesterdayKey)
            }
        }
    }

    // Smart Study Lock & Log
    fun updateStudyLockConfig(
        enabled: Boolean,
        targetMinutes: Int,
        allDay: Boolean,
        windowStartMinute: Int,
        windowEndMinute: Int,
        blockAllNonComm: Boolean
    ) {
        viewModelScope.launch {
            repo.updateStudyLockConfig(
                enabled = enabled,
                targetMinutes = targetMinutes,
                allDay = allDay,
                windowStartMinute = windowStartMinute,
                windowEndMinute = windowEndMinute,
                blockAllNonComm = blockAllNonComm
            )
        }
    }

    fun toggleAllowedCommunicationApp(packageName: String, allowed: Boolean) {
        viewModelScope.launch {
            repo.toggleAllowedCommunicationApp(packageName, allowed)
        }
    }

    fun recordStudyProgress(
        durationSeconds: Int,
        subject: String,
        source: String,
        appendLog: Boolean
    ) {
        viewModelScope.launch {
            repo.recordStudyProgress(durationSeconds, subject, source, appendLog)
            AttarFocusWidgetProvider.requestRefresh(app)
        }
    }

    // v3.0 Activation Guide, Exam Countdowns, Focus Digest & Offline Soundscape
    private fun refreshDailyCleanStreak() {
        viewModelScope.launch(Dispatchers.IO) {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance()
            val todayKey = fmt.format(cal.time)
            val dayStart = (cal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            cal.add(Calendar.DAY_OF_YEAR, -1)
            val yesterdayKey = fmt.format(cal.time)
            val hasViolationToday = protectionEvents.value.any { it.timestampMillis >= dayStart }
            repo.evaluateDailyCleanStreak(todayKey, yesterdayKey, hasViolationToday)
            AttarFocusWidgetProvider.requestRefresh(app)
        }
    }

    fun completeActivationGuide() {
        viewModelScope.launch {
            repo.setActivationGuideCompleted(true)
        }
    }

    fun addExamCountdown(title: String, subject: String, daysFromNow: Int) {
        addCountdownAndPin(title = title, category = subject, daysFromNow = daysFromNow, pinToWidget = true)
    }

    fun addCountdownAndPin(
        title: String,
        category: String,
        daysFromNow: Int,
        pinToWidget: Boolean = true,
        onSavedId: (Int) -> Unit = {}
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val cleanCategory = category.trim().ifEmpty { "Goal" }
        val safeDays = daysFromNow.coerceIn(1, 3650)
        val targetMillis = System.currentTimeMillis() + safeDays * 86_400_000L
        addCountdownAtDate(cleanTitle, cleanCategory, targetMillis, pinToWidget, onSavedId)
    }

    fun addCountdownAtDate(
        title: String,
        category: String,
        targetMillis: Long,
        pinToWidget: Boolean = true,
        onSavedId: (Int) -> Unit = {}
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val cleanCategory = category.trim().ifEmpty { "Goal" }
        val safeMillis = targetMillis.coerceAtLeast(System.currentTimeMillis() + 3_600_000L)
        viewModelScope.launch(Dispatchers.IO) {
            val realId = repo.upsertExamCountdown(
                ExamCountdownEntity(
                    title = cleanTitle.take(60),
                    subject = cleanCategory.take(40),
                    examDateMillis = safeMillis
                )
            ).toInt()
            if (pinToWidget && realId > 0) {
                com.example.widget.CountdownWidgetProvider.saveAndRefresh(
                    context = app,
                    id = realId,
                    title = cleanTitle.take(60),
                    category = cleanCategory.take(40),
                    targetMillis = safeMillis
                )
            }
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                onSavedId(realId)
            }
        }
    }

    fun deleteExamCountdown(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteExamCountdown(id)
            com.example.widget.CountdownWidgetProvider.refreshIfMatchesDeleted(app, id)
        }
    }

    fun clearBatchedNotifications() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.clearBatchedNotifications()
        }
    }

    fun dismissFocusDigest() {
        viewModelScope.launch {
            repo.setFocusDigestPending(false)
        }
    }

    fun selectSoundscape(preset: SoundscapePreset) {
        SoundscapeEngine.togglePreset(preset)
    }

    fun setSoundscapeVolume(volume: Float) {
        SoundscapeEngine.setVolume(volume)
    }

    // v2.0 Onboarding, Unbreakable Study Plan, Night Curfew & YouTube Study Mode
    fun saveUserProfileOnboarding(
        religion: AppReligion,
        countryCode: String,
        countryName: String,
        studyGroup: String
    ) {
        viewModelScope.launch {
            repo.saveUserProfileOnboarding(
                religion = religion,
                countryCode = countryCode,
                countryName = countryName,
                studyGroup = studyGroup,
                completed = true
            )
        }
    }

    fun lockStudyPlan(
        tier: StudyPlanTier,
        targetMinutes: Int,
        allDay: Boolean,
        windowStartMinute: Int,
        windowEndMinute: Int,
        blockAllNonComm: Boolean
    ) {
        viewModelScope.launch {
            repo.lockStudyPlan(
                tier = tier,
                targetMinutes = targetMinutes,
                allDay = allDay,
                windowStartMinute = windowStartMinute,
                windowEndMinute = windowEndMinute,
                blockAllNonComm = blockAllNonComm
            )
        }
    }

    fun updateNightCurfewConfig(
        enabled: Boolean,
        startMinute: Int,
        endMinute: Int
    ) {
        viewModelScope.launch {
            repo.updateNightCurfewConfig(enabled, startMinute, endMinute)
        }
    }

    fun updateYouTubeStudyConfig(
        enabled: Boolean,
        blockShorts: Boolean
    ) {
        viewModelScope.launch {
            repo.updateYouTubeStudyConfig(enabled, blockShorts)
        }
    }

    fun setYouTubeAllowedChannel(channelName: String, allowed: Boolean) {
        viewModelScope.launch {
            repo.setYouTubeAllowedChannel(channelName, allowed)
        }
    }

    fun dismissGlobalNotice(signature: String) {
        viewModelScope.launch {
            repo.dismissGlobalNotice(signature)
        }
    }

    // SOLDIER: 1-Year Madhab Prayer Timetable & QR Accountability
    private fun loadOrComputeSoldierSchedule() {
        viewModelScope.launch(Dispatchers.IO) {
            val s = repo.getSettingsSnapshot()
            val madhab = PrayerMadhab.fromName(s.soldierMadhab)
            val year = PrayerTimeEngine.currentYear()
            val effMethod = PrayerTimeEngine.effectiveMethodId(s.soldierMethodId, madhab)
            val cached = SoldierScheduleStore.load(app)
            if (
                cached != null &&
                cached.year == year &&
                cached.madhab == madhab &&
                cached.methodId == effMethod &&
                cached.city.equals(s.soldierCity, ignoreCase = true)
            ) {
                _soldierSchedule.value = cached
            } else {
                val offline = PrayerTimeEngine.calculateAnnualScheduleOffline(
                    year = year,
                    city = s.soldierCity,
                    country = s.soldierCountry,
                    countryCode = s.soldierCountryCode,
                    latitude = s.soldierLatitude,
                    longitude = s.soldierLongitude,
                    timezoneId = s.soldierTimezoneId,
                    methodId = s.soldierMethodId,
                    madhab = madhab
                )
                SoldierScheduleStore.save(app, offline)
                _soldierSchedule.value = offline
                if (s.soldierEnabled) {
                    ensureSoldierAnnualSchedule(forceApiRefresh = false)
                }
            }
        }
    }

    fun ensureSoldierAnnualSchedule(forceApiRefresh: Boolean = false) {
        if (_soldierSyncing.value && !forceApiRefresh) return
        viewModelScope.launch(Dispatchers.IO) {
            val s = repo.getSettingsSnapshot()
            val madhab = PrayerMadhab.fromName(s.soldierMadhab)
            val year = PrayerTimeEngine.currentYear()
            val effMethod = PrayerTimeEngine.effectiveMethodId(s.soldierMethodId, madhab)
            val existing = _soldierSchedule.value ?: SoldierScheduleStore.load(app)

            val alreadyMatchesApi = existing != null &&
                existing.year == year &&
                existing.madhab == madhab &&
                existing.methodId == effMethod &&
                existing.city.equals(s.soldierCity, ignoreCase = true) &&
                existing.source == PrayerTimeEngine.SOURCE_ALADHAN_API &&
                existing.days.size >= 360

            if (alreadyMatchesApi && !forceApiRefresh) {
                _soldierSchedule.value = existing
                return@launch
            }

            // Immediately publish offline 365/366-day schedule so UI never blocks
            val instantOffline = PrayerTimeEngine.calculateAnnualScheduleOffline(
                year = year,
                city = s.soldierCity,
                country = s.soldierCountry,
                countryCode = s.soldierCountryCode,
                latitude = s.soldierLatitude,
                longitude = s.soldierLongitude,
                timezoneId = s.soldierTimezoneId,
                methodId = s.soldierMethodId,
                madhab = madhab
            )
            _soldierSchedule.value = instantOffline
            SoldierScheduleStore.save(app, instantOffline)

            _soldierSyncing.value = true
            try {
                val fetched = PrayerTimeEngine.fetchOrCalculateAnnualSchedule(
                    year = year,
                    city = s.soldierCity,
                    country = s.soldierCountry,
                    countryCode = s.soldierCountryCode,
                    latitude = s.soldierLatitude,
                    longitude = s.soldierLongitude,
                    timezoneId = s.soldierTimezoneId,
                    methodId = s.soldierMethodId,
                    madhab = madhab
                )
                SoldierScheduleStore.save(app, fetched)
                _soldierSchedule.value = fetched
                val now = System.currentTimeMillis()
                repo.recordSoldierScheduleSynced(fetched.year, fetched.source, now)
                if (repo.getSettingsSnapshot().prayerSilenceEnabled) {
                    runCatching { PrayerSilenceScheduler.scheduleNext(app) }
                }
                _soldierSyncMessage.value = if (fetched.source == PrayerTimeEngine.SOURCE_ALADHAN_API) {
                    "Full ${fetched.year} schedule (${fetched.days.size} days, ${fetched.madhab.displayName}) synced for ${fetched.city}."
                } else {
                    "Offline ${fetched.year} astronomical schedule ready (${fetched.days.size} days, ${fetched.madhab.displayName})."
                }
            } finally {
                _soldierSyncing.value = false
            }
        }
    }

    fun toggleSoldierEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val applied = repo.setSoldierEnabled(enabled)
            if (!applied) {
                _soldierSyncMessage.value = "SOLDIER Strict Mode is locked and cannot be turned off until expiry."
                return@launch
            }
            if (enabled) {
                ensureSoldierAnnualSchedule(forceApiRefresh = false)
            }
        }
    }

    fun activateSoldierStrictLock(durationDays: Int) {
        val safeDays = durationDays.coerceIn(
            PrayerTimeEngine.MIN_STRICT_DAYS,
            PrayerTimeEngine.MAX_STRICT_DAYS
        )
        viewModelScope.launch {
            val unlockAt = repo.activateSoldierStrictLock(safeDays)
            ensureSoldierAnnualSchedule(forceApiRefresh = false)
            val dateLabel = java.text.SimpleDateFormat("MMM d, yyyy • h:mm a", java.util.Locale.US)
                .format(java.util.Date(unlockAt))
            _soldierSyncMessage.value = "Strict Mode locked until $dateLabel. Cannot be disabled early."
        }
    }

    fun markMotivationDismissed(motivationId: String) {
        viewModelScope.launch {
            repo.markMotivationDismissed(motivationId)
        }
    }

    fun updateSoldierMadhab(madhab: PrayerMadhab) {
        viewModelScope.launch(Dispatchers.IO) {
            val s = repo.getSettingsSnapshot()
            repo.updateSoldierLocationAndMadhab(
                locationMode = s.soldierLocationMode,
                city = s.soldierCity,
                country = s.soldierCountry,
                countryCode = s.soldierCountryCode,
                latitude = s.soldierLatitude,
                longitude = s.soldierLongitude,
                timezoneId = s.soldierTimezoneId,
                methodId = s.soldierMethodId,
                madhab = madhab.name
            )
            ensureSoldierAnnualSchedule(forceApiRefresh = true)
        }
    }

    fun updateSoldierMethod(methodId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val s = repo.getSettingsSnapshot()
            repo.updateSoldierLocationAndMadhab(
                locationMode = s.soldierLocationMode,
                city = s.soldierCity,
                country = s.soldierCountry,
                countryCode = s.soldierCountryCode,
                latitude = s.soldierLatitude,
                longitude = s.soldierLongitude,
                timezoneId = s.soldierTimezoneId,
                methodId = methodId,
                madhab = s.soldierMadhab
            )
            ensureSoldierAnnualSchedule(forceApiRefresh = true)
        }
    }

    fun selectSoldierWorldCity(preset: WorldCityPreset) {
        viewModelScope.launch(Dispatchers.IO) {
            val s = repo.getSettingsSnapshot()
            repo.updateSoldierLocationAndMadhab(
                locationMode = "MANUAL",
                city = preset.city,
                country = preset.country,
                countryCode = preset.countryCode,
                latitude = preset.latitude,
                longitude = preset.longitude,
                timezoneId = preset.timezoneId,
                methodId = preset.recommendedMethodId,
                madhab = s.soldierMadhab
            )
            ensureSoldierAnnualSchedule(forceApiRefresh = true)
        }
    }

    fun saveSoldierCustomCity(city: String, country: String, methodId: Int) {
        val cleanCity = city.trim()
        val cleanCountry = country.trim()
        if (cleanCity.isEmpty() || cleanCountry.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val s = repo.getSettingsSnapshot()
            val year = PrayerTimeEngine.currentYear()
            val madhab = PrayerMadhab.fromName(s.soldierMadhab)
            _soldierSyncing.value = true
            try {
                // Attempt direct city fetch so AlAdhan resolves accurate coordinates & timezone
                val fetched = PrayerTimeEngine.fetchOrCalculateAnnualSchedule(
                    year = year,
                    city = cleanCity,
                    country = cleanCountry,
                    countryCode = "",
                    latitude = 0.0,
                    longitude = 0.0,
                    timezoneId = s.soldierTimezoneId,
                    methodId = methodId,
                    madhab = madhab
                )
                repo.updateSoldierLocationAndMadhab(
                    locationMode = "MANUAL",
                    city = cleanCity,
                    country = cleanCountry,
                    countryCode = "",
                    latitude = fetched.latitude,
                    longitude = fetched.longitude,
                    timezoneId = fetched.timezoneId,
                    methodId = methodId,
                    madhab = madhab.name
                )
                SoldierScheduleStore.save(app, fetched)
                _soldierSchedule.value = fetched
                repo.recordSoldierScheduleSynced(fetched.year, fetched.source, System.currentTimeMillis())
                _soldierSyncMessage.value = "Updated 1-year schedule for $cleanCity, $cleanCountry."
            } finally {
                _soldierSyncing.value = false
            }
        }
    }

    fun autoDetectSoldierLocation() {
        viewModelScope.launch(Dispatchers.IO) {
            _soldierSyncing.value = true
            try {
                val detected = LocationHelper.detectCoarseLocation(app)
                if (detected == null) {
                    _soldierSyncMessage.value = "Could not detect location automatically. Please pick your city manually."
                    return@launch
                }
                val s = repo.getSettingsSnapshot()
                val recMethod = PrayerTimeEngine.recommendedMethodForCountry(detected.countryCode)
                repo.updateSoldierLocationAndMadhab(
                    locationMode = "AUTO",
                    city = detected.city,
                    country = detected.country,
                    countryCode = detected.countryCode,
                    latitude = detected.latitude,
                    longitude = detected.longitude,
                    timezoneId = detected.timezoneId,
                    methodId = recMethod,
                    madhab = s.soldierMadhab
                )
                _soldierSyncing.value = false
                ensureSoldierAnnualSchedule(forceApiRefresh = true)
            } finally {
                _soldierSyncing.value = false
            }
        }
    }

    fun markSoldierPrayerScanned(evaluation: SoldierEvaluation) {
        viewModelScope.launch(Dispatchers.IO) {
            val tz = _soldierSchedule.value?.resolveTimeZone() ?: java.util.TimeZone.getDefault()
            val yCal = Calendar.getInstance(tz).apply {
                add(Calendar.DAY_OF_MONTH, -1)
            }
            val yesterdayKey = PrayerTimeEngine.formatDateKey(yCal)
            repo.markSoldierPrayerCompleted(
                targetDateKey = evaluation.scanTargetDateKey,
                waqtName = evaluation.targetWaqtToScan.name,
                yesterdayDateKey = yesterdayKey
            )
            _soldierSyncMessage.value = "${evaluation.targetWaqtToScan.displayName} verified! Phone stays unlocked until ${evaluation.nextWaqtName}."
        }
    }

    fun clearSoldierSyncMessage() {
        _soldierSyncMessage.value = null
    }

    // 100% Offline Wellbeing, Journal, Habits, Sacred Counters & Encrypted Backup
    fun setLocalVpnEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setLocalVpnEnabled(enabled)
        }
    }

    fun setLocalVpnBlockGambling(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setLocalVpnBlockGambling(enabled)
        }
    }

    fun updateDetoxVeilConfig(
        enabled: Boolean,
        scheduled: Boolean,
        startMinute: Int,
        endMinute: Int,
        intensity: Float
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.updateDetoxVeilConfig(enabled, scheduled, startMinute, endMinute, intensity)
        }
    }

    fun setPostureGuardEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setPostureGuardEnabled(enabled)
        }
    }

    fun setBreathingFrictionEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setBreathingFrictionEnabled(enabled)
        }
    }

    fun setMindfulLoopEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setMindfulLoopEnabled(enabled)
            if (!enabled) {
                com.example.protection.MindfulLoopRuntime.syncPersistedCooldown(0L)
            }
        }
    }

    fun updateMindfulLoopConfig(
        sensitivityCode: String,
        cooldownMinutes: Int,
        lateNightBoost: Boolean
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.updateMindfulLoopConfig(sensitivityCode, cooldownMinutes, lateNightBoost)
        }
    }

    fun resetMindfulLoopStats() {
        viewModelScope.launch(Dispatchers.IO) {
            com.example.protection.MindfulLoopRuntime.resetLiveWindow()
            repo.resetMindfulLoopDailyStats()
        }
    }

    fun startMindfulCooldownNow(durationMinutes: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val until = com.example.protection.MindfulLoopRuntime.startCooldown(durationMinutes)
            repo.setMindfulLoopCooldownUntil(until)
            repo.recordMindfulLoopMetrics(addBlockedLoop = 1, addMinutesSaved = durationMinutes.coerceIn(1, 15))
        }
    }

    fun clearMindfulCooldownNow() {
        viewModelScope.launch(Dispatchers.IO) {
            com.example.protection.MindfulLoopRuntime.syncPersistedCooldown(0L)
            repo.setMindfulLoopCooldownUntil(0L)
        }
    }

    fun refreshApicEvaluation(persistSnapshot: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val s = repo.getSettingsSnapshot()
            val now = System.currentTimeMillis()
            val eval = com.example.protection.MindfulLoopRuntime.evaluationFlow.value
            val sens = com.example.engine.MindfulLoopGuardEngine.Sensitivity.fromCode(s.mindfulLoopSensitivity)
            val totalScreenMin = _todayUsage.value.sumOf { it.durationMinutes }
            val cal = Calendar.getInstance().apply { timeInMillis = now }
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val isLateNight = hour >= 23 || hour <= 4
            val missingSignals = listOf(
                _permissions.value.usageStatsGranted,
                _permissions.value.accessibilityEnabled,
                _permissions.value.notificationListenerEnabled
            ).count { !it }
            val apicOut = com.example.intelligence.ApicRuntime.evaluateNow(
                input = com.example.intelligence.ApicTelemetryInput(
                    nowMillis = now,
                    userConfiguredStrictAllowed = s.isStrictModeActive(now),
                    focusSessionActive = s.focusSessionEndMillis > now,
                    studyLockActive = s.studyLockEnabled,
                    prayerWindowActive = s.prayerSilenceEnabled,
                    nightCurfewActive = s.nightCurfewEnabled,
                    todayScreenMinutes = totalScreenMin,
                    personalDailyLimitMinutes = (s.studyDailyTargetMinutes * 3).coerceIn(120, 480),
                    unlocksLast10Min = eval.pickupsLast10Min,
                    unlocksLastHour = eval.pickupsLastHour,
                    sameAppLaunchesLast5Min = eval.maxSameAppOpens5Min,
                    rapidSwitchesLast10Min = eval.rapidSwitchesLast5Min,
                    pingPongLoopsLast5Min = eval.pingPongLoopsLast5Min,
                    continuousSessionMinutes = eval.continuousDistractingMinutes,
                    unpromptedChecksLast30Min = eval.noNotifChecksLast30Min,
                    ghostChecksLast30Min = eval.ghostChecksLast30Min,
                    triggeredInterventionsToday = s.mindfulLoopDailyTriggeredLoops,
                    resistedInterventionsToday = s.mindfulLoopDailyBlockedLoops,
                    sensitivityMultiplier = sens.multiplier,
                    isLateNight = isLateNight,
                    missingSignalCount = missingSignals
                ),
                minDebounceMs = 0L
            )
            if (persistSnapshot) {
                repo.recordApicSnapshot(apicOut)
            }
        }
    }

    fun clearApicLocalData() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.clearAllApicLocalData()
        }
    }

    fun refreshApHifEvaluation(forcePersist: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val s = repo.getSettingsSnapshot()
            val now = System.currentTimeMillis()
            val eval = com.example.protection.MindfulLoopRuntime.evaluationFlow.value
            val apic = com.example.intelligence.ApicRuntime.decisionFlow.value
            val totalScreenMin = _todayUsage.value.sumOf { it.durationMinutes }
            val missingSignals = listOf(
                _permissions.value.usageStatsGranted,
                _permissions.value.accessibilityEnabled,
                _permissions.value.notificationListenerEnabled
            ).count { !it }
            val focusMinToday = (s.todayStudySeconds / 60).coerceAtLeast(0)
            val snap = com.example.ap_hif.integration.HIFCoordinator.evaluate(
                com.example.ap_hif.core.HifTelemetryInput(
                    nowMillis = now,
                    continuousSessionMinutes = eval.continuousDistractingMinutes,
                    todayScreenMinutes = totalScreenMin,
                    dailyScreenLimitMinutes = (s.studyDailyTargetMinutes * 3).coerceIn(120, 480),
                    appSwitchesLast10Min = eval.rapidSwitchesLast5Min * 2,
                    unlocksLast10Min = eval.pickupsLast10Min,
                    focusInterruptionsLastSession = eval.pingPongLoopsLast5Min,
                    focusStreakMinutesToday = focusMinToday,
                    focusTargetMinutesToday = s.studyDailyTargetMinutes.coerceAtLeast(30),
                    minutesSinceLastBreak = eval.continuousDistractingMinutes,
                    recentBreakDurationMinutes = 0,
                    scrollingLoopEventsLast10Min = eval.pingPongLoopsLast5Min,
                    repeatedSameAppLaunches5Min = eval.maxSameAppOpens5Min,
                    notificationsLast10Min = 0,
                    missingSensorCount = missingSignals,
                    apicControlLevelCode = apic.controlLevel.code,
                    apicCompulsionIndex = apic.mathScores.digitalCompulsionIndex
                )
            )
            if (forcePersist || now - lastHifSamplePersistMillis >= 60_000L) {
                lastHifSamplePersistMillis = now
                repo.recordHifEnergySample(snap)
            }
        }
    }

    fun declareHifIntent(
        category: com.example.ap_hif.core.HifIntentCategory,
        purposeNote: String,
        durationMinutes: Int
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val snap = com.example.ap_hif.integration.HIFCoordinator.declareIntent(category, purposeNote, durationMinutes)
            com.example.ap_hif.integration.HifLocalStore.persistFromCoordinator(app)
            snap.ive.activeSession?.let {
                repo.upsertHifIntentSession(it, snap.ive.driftScore, snap.ive.state.code)
            }
        }
    }

    fun overrideHifIntent() {
        viewModelScope.launch(Dispatchers.IO) {
            val snap = com.example.ap_hif.integration.HIFCoordinator.overrideIntent()
            com.example.ap_hif.integration.HifLocalStore.persistFromCoordinator(app)
            snap.ive.activeSession?.let {
                repo.upsertHifIntentSession(it, snap.ive.driftScore, snap.ive.state.code)
            }
            repo.recordHifFeedbackEvent("IVE", "OVERRIDE", "User override cooldown")
        }
    }

    fun completeHifIntent() {
        viewModelScope.launch(Dispatchers.IO) {
            val snap = com.example.ap_hif.integration.HIFCoordinator.completeIntent()
            com.example.ap_hif.integration.HifLocalStore.persistFromCoordinator(app)
            snap.ive.activeSession?.let {
                repo.upsertHifIntentSession(it, snap.ive.driftScore, snap.ive.state.code)
            }
            repo.recordHifFeedbackEvent("IVE", "COMPLETED", "User completed intent")
        }
    }

    fun clearHifIntent() {
        viewModelScope.launch(Dispatchers.IO) {
            com.example.ap_hif.integration.HIFCoordinator.clearIntent()
            com.example.ap_hif.integration.HifLocalStore.persistFromCoordinator(app)
        }
    }

    fun updateHifSelfReport(rating: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val snap = com.example.ap_hif.integration.HIFCoordinator.updateSelfReportedFocus(rating)
            com.example.ap_hif.integration.HifLocalStore.persistFromCoordinator(app)
            lastHifSamplePersistMillis = snap.evaluatedAtMillis
            repo.recordHifEnergySample(snap)
        }
    }

    fun updateHifScenario(config: com.example.ap_hif.fcx.FcxScenarioConfig) {
        viewModelScope.launch(Dispatchers.IO) {
            com.example.ap_hif.integration.HIFCoordinator.updateScenario(config)
            com.example.ap_hif.integration.HifLocalStore.persistFromCoordinator(app)
        }
    }

    fun recordHifFeedback(engine: String, feedbackType: String) {
        viewModelScope.launch(Dispatchers.IO) {
            com.example.ap_hif.integration.HIFCoordinator.recordFeedback(engine, feedbackType)
            com.example.ap_hif.integration.HifLocalStore.persistFromCoordinator(app)
            repo.recordHifFeedbackEvent(engine, feedbackType)
        }
    }

    fun resetHifLocalData() {
        viewModelScope.launch(Dispatchers.IO) {
            com.example.ap_hif.integration.HifLocalStore.clearAll(app)
            repo.clearAllHifRoomData()
            lastHifSamplePersistMillis = 0L
            refreshApHifEvaluation(forcePersist = false)
        }
    }

    fun incrementTasbih() {
        viewModelScope.launch(Dispatchers.IO) { repo.incrementTasbih() }
    }

    fun resetTasbih() {
        viewModelScope.launch(Dispatchers.IO) { repo.resetTasbih() }
    }

    fun setTasbihTarget(target: Int) {
        viewModelScope.launch(Dispatchers.IO) { repo.setTasbihTarget(target) }
    }

    fun updateKhatamProgress(pagesRead: Int, targetDays: Int) {
        viewModelScope.launch(Dispatchers.IO) { repo.updateKhatamProgress(pagesRead, targetDays) }
    }

    fun updateSabbathConfig(
        enabled: Boolean,
        dayOfWeek: Int,
        startMinute: Int,
        endMinute: Int
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.updateSabbathConfig(enabled, dayOfWeek, startMinute, endMinute)
        }
    }

    fun addJournalEntry(title: String, body: String, mood: String) {
        viewModelScope.launch(Dispatchers.IO) { repo.addJournalEntry(title, body, mood) }
    }

    fun deleteJournalEntry(id: Int) {
        viewModelScope.launch(Dispatchers.IO) { repo.deleteJournalEntry(id) }
    }

    fun addHabitItem(name: String, category: String) {
        viewModelScope.launch(Dispatchers.IO) { repo.addHabitItem(name, category) }
    }

    fun toggleHabitCompletedToday(habit: HabitItemEntity) {
        viewModelScope.launch(Dispatchers.IO) { repo.toggleHabitCompletedToday(habit) }
    }

    fun deleteHabitItem(id: Int) {
        viewModelScope.launch(Dispatchers.IO) { repo.deleteHabitItem(id) }
    }

    fun strikeSingingBowl(volume: Float = 0.7f) {
        SoundscapeEngine.playSingingBowlStrike(volume)
    }

    suspend fun buildEncryptedBackupBytes(password: String): ByteArray {
        return kotlinx.coroutines.withContext(Dispatchers.IO) {
            repo.exportEncryptedBackup(password)
        }
    }

    suspend fun restoreEncryptedBackupBytes(bytes: ByteArray, password: String): Result<String> {
        return kotlinx.coroutines.withContext(Dispatchers.IO) {
            runCatching { repo.importEncryptedBackup(bytes, password) }
        }
    }
}
