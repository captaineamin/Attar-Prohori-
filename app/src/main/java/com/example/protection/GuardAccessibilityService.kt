package com.example.protection

import android.accessibilityservice.AccessibilityService
import android.app.ActivityOptions
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.PowerManager
import android.util.Log
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import android.view.inputmethod.InputMethodManager
import com.example.HikmatixApp
import com.example.alarm.AlarmRingActivity
import com.example.alarm.AlarmScheduler
import com.example.alarm.AlarmService
import com.example.alarm.WakeUpSessionGuard
import com.example.data.local.BlockedAppEntity
import com.example.data.local.FilterRuleType
import com.example.data.local.FiveHourLockEntity
import com.example.data.local.GuardSettingsState
import com.example.data.local.QuranAyahEntity
import com.example.data.remote.AdminConfig
import com.example.engine.AdultFilterEngine
import com.example.engine.MindfulLoopGuardEngine
import com.example.engine.VisualContentDetector
import com.example.engine.WellbeingDetoxEngine
import com.example.engine.YouTubeGuardAction
import com.example.engine.YouTubeNodeSnapshot
import com.example.engine.YouTubeStudyGuardEngine
import com.example.parental.ParentalPolicyEvaluator
import com.example.soldier.AnnualPrayerSchedule
import com.example.soldier.PrayerMadhab
import com.example.soldier.PrayerTimeEngine
import com.example.soldier.SoldierEvaluation
import com.example.soldier.SoldierScheduleStore
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

class GuardAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val enforcementMutex = Mutex()
    private lateinit var overlayManager: GuardOverlayManager
    private var watcherJob: Job? = null
    private val cachesStarted = AtomicBoolean(false)

    // In-memory snapshots so AccessibilityEvent checks run in < 0.1ms with zero SQLite lag
    @Volatile
    private var cachedSettings = GuardSettingsState()

    @Volatile
    private var cachedCustomDomains: List<String> = emptyList()

    @Volatile
    private var cachedCustomKeywords: List<String> = emptyList()

    @Volatile
    private var overlayDismissedCooldownUntil: Long = 0L

    private val cachedFiveHourLocks = ConcurrentHashMap<String, FiveHourLockEntity>()
    private val cachedBlockedRules = ConcurrentHashMap<String, BlockedAppEntity>()
    private val lastContentScanByPkg = ConcurrentHashMap<String, Long>()
    private val lastTriggerByPkg = ConcurrentHashMap<String, Long>()
    private val lastOverlayShownByPkg = ConcurrentHashMap<String, Long>()
    private val lastVisualScanByPkg = ConcurrentHashMap<String, Long>()
    private val visualHitStreakByPkg = ConcurrentHashMap<String, Int>()
    private val usageMinutesCache = ConcurrentHashMap<String, Pair<Int, Long>>()
    private val visualScanInFlight = AtomicBoolean(false)

    @Volatile
    private var cachedTodayTotalScreenMinutesPair: Pair<Int, Long> = 0 to 0L

    private val dateKeyFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }

    @Volatile
    private var cachedImePackages: Set<String> = emptySet()

    @Volatile
    private var cachedIsAdmin: Boolean = false

    @Volatile
    private var lastWakeUpSnapBackMillis: Long = 0L

    @Volatile
    private var lastFocusSnapBackMillis: Long = 0L

    @Volatile
    private var lastYouTubeRedirectMillis: Long = 0L

    private val youTubeStudySession = YouTubeStudyGuardEngine.SessionTracker()
    private val youTubeShortsOnlySession = YouTubeStudyGuardEngine.SessionTracker()

    @Volatile
    private var lastWindowLockTriggerMillis: Long = 0L

    @Volatile
    private var cachedSoldierSchedule: AnnualPrayerSchedule? = null

    private val breathBypassUntilByPkg = ConcurrentHashMap<String, Long>()

    @Volatile
    private var lastBreathPromptMillis: Long = 0L

    @Volatile
    private var lastScreenInteractiveState: Boolean = true

    @Volatile
    private var lastTrackedLoopPkg: String = ""

    @Volatile
    private var postureSensorRegistered: Boolean = false

    @Volatile
    private var lastPostureMag: Float = 9.81f

    @Volatile
    private var emaPostureDelta: Float = 0f

    @Volatile
    private var badPostureSinceMillis: Long = 0L

    @Volatile
    private var lastPostureBannerMillis: Long = 0L

    private val postureSensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
            val s = cachedSettings
            if (!s.postureGuardEnabled) return
            val ax = event.values[0]
            val ay = event.values[1]
            val az = event.values[2]
            val mag = kotlin.math.sqrt(ax * ax + ay * ay + az * az)
            val delta = kotlin.math.abs(mag - lastPostureMag)
            lastPostureMag = mag
            emaPostureDelta = emaPostureDelta * 0.72f + delta * 0.28f

            val eval = WellbeingDetoxEngine.evaluatePosture(ax, ay, az, emaPostureDelta)
            val now = System.currentTimeMillis()
            if (eval.status == WellbeingDetoxEngine.PostureStatus.UPRIGHT_HEALTHY) {
                badPostureSinceMillis = 0L
                return
            }
            if (badPostureSinceMillis == 0L) {
                badPostureSinceMillis = now
                return
            }
            if (now - badPostureSinceMillis >= 4000L && now - lastPostureBannerMillis >= 60_000L) {
                val fg = resolveForegroundAppPackage()
                if (fg != null && !isKeyboardOrSystemPackage(fg) && !isLauncherPackage(fg) && !overlayManager.hasActiveOverlay()) {
                    lastPostureBannerMillis = now
                    badPostureSinceMillis = 0L
                    overlayManager.showPostureWarningBanner(eval.message)
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val wakeUpPermissionControllerPackages = setOf(
        "com.google.android.permissioncontroller",
        "com.android.permissioncontroller"
    )

    private val wakeUpPowerMenuKeywords = listOf(
        "power off",
        "restart",
        "reboot",
        "shut down",
        "emergency call",
        "lockdown",
        "পাওয়ার অফ",
        "রিস্টার্ট",
        "শাট ডাউন"
    )

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        cachedIsAdmin = AdminConfig.isAdminUser(user?.email, user?.isEmailVerified == true)
    }

    private val tamperWatchPackages = setOf(
        "com.android.settings",
        "com.google.android.packageinstaller",
        "com.android.packageinstaller",
        "com.google.android.permissioncontroller",
        "com.android.permissioncontroller",
        "com.android.vending",
        "com.miui.securitycenter",
        "com.coloros.safecenter",
        "com.oplus.safecenter",
        "com.vivo.permissionmanager",
        "com.iqoo.secure",
        "com.samsung.android.lool",
        "com.samsung.android.sm"
    )

    private val coreCommunicationAlwaysOpen = setOf(
        "com.android.dialer",
        "com.google.android.dialer",
        "com.samsung.android.dialer",
        "com.miui.dialer",
        "com.android.incallui",
        "com.android.server.telecom",
        "com.android.phone",
        "com.android.providers.telephony",
        "com.android.contacts",
        "com.google.android.contacts",
        "com.samsung.android.app.contacts",
        "com.android.mms",
        "com.google.android.apps.messaging",
        "com.samsung.android.messaging"
    )

    private val focusLockExemptPickers = setOf(
        "com.google.android.documentsui",
        "com.android.documentsui",
        "com.google.android.providers.media.module",
        "com.android.providers.media.module",
        "com.google.android.photopicker",
        "com.android.emergency",
        "com.google.android.emergency"
    )

    private val ignoredSystemPackages = setOf(
        "com.android.systemui",
        "com.google.android.inputmethod.latin",
        "com.samsung.android.honeyboard",
        "com.touchtype.swiftkey",
        "com.baidu.input",
        "com.ridmik.keyboard",
        "com.miui.inputmethod",
        "com.xiaomi.inputmethod",
        "com.sohu.inputmethod.sogou.xiaomi",
        "com.iflytek.inputmethod.miui",
        "com.emoji.keyboard.touchpal",
        "com.kikaoem.xiaomi.qisiemoji.inputmethod",
        "com.android.inputmethod.latin",
        "com.android.launcher",
        "com.android.launcher3",
        "com.google.android.apps.nexuslauncher",
        "com.sec.android.app.launcher",
        "com.miui.home",
        "com.oppo.launcher",
        "com.bbk.launcher2"
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        overlayManager = GuardOverlayManager(this)
        val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        cachedIsAdmin = AdminConfig.isAdminUser(currentUser?.email, currentUser?.isEmailVerified == true)
        try {
            Firebase.auth.addAuthStateListener(authStateListener)
        } catch (_: Exception) {
        }
        refreshInstalledKeyboards()
        ensureStorageAndStartObservers()
        startForegroundWatcher()
    }

    private fun ensureStorageAndStartObservers(): Boolean {
        val app = applicationContext as? HikmatixApp ?: return false
        if (!app.ensureUnlockedStorageInitialized()) return false
        if (cachesStarted.compareAndSet(false, true)) {
            val repo = app.repository
            serviceScope.launch {
                runCatching { repo.purgeKeyboardLocks(cachedImePackages) }
                    .onFailure { Log.w("GuardAccessibility", "Failed to purge keyboard locks", it) }
            }
            observeRepositoryCaches()
        }
        return true
    }

    private fun refreshInstalledKeyboards() {
        try {
            val imm = getSystemService(InputMethodManager::class.java)
            val enabled = imm?.enabledInputMethodList?.mapNotNull { it.packageName } ?: emptyList()
            val all = imm?.inputMethodList?.mapNotNull { it.packageName } ?: emptyList()
            cachedImePackages = (enabled + all).filter { it.isNotBlank() }.toSet()
        } catch (_: Exception) {
        }
    }

    private fun isKeyboardOrSystemPackage(pkg: String?): Boolean {
        if (pkg.isNullOrBlank()) return true
        if (pkg == packageName) return true
        if (pkg in ignoredSystemPackages) return true
        if (pkg in cachedImePackages) return true
        if (AdultFilterEngine.isKeyboardPackage(pkg)) return true
        return false
    }

    private fun observeRepositoryCaches() {
        val app = applicationContext as? HikmatixApp ?: return
        if (!app.ensureUnlockedStorageInitialized()) return
        val repo = app.repository

        serviceScope.launch {
            repo.settingsFlow.collectLatest { settings ->
                cachedSettings = settings
                MindfulLoopRuntime.syncPersistedCooldown(settings.mindfulLoopCooldownUntilMillis)
                if (settings.isSoldierAllowedForUser && settings.isEffectiveSoldierEnabled()) {
                    val loaded = SoldierScheduleStore.load(this@GuardAccessibilityService)
                    val yearNow = PrayerTimeEngine.currentYear()
                    val selectedMadhab = PrayerMadhab.fromName(settings.soldierMadhab)
                    val effMethod = PrayerTimeEngine.effectiveMethodId(settings.soldierMethodId, selectedMadhab)
                    cachedSoldierSchedule = if (
                        loaded != null &&
                        loaded.year == yearNow &&
                        loaded.madhab == selectedMadhab &&
                        loaded.methodId == effMethod &&
                        loaded.city.equals(settings.soldierCity, ignoreCase = true)
                    ) {
                        loaded
                    } else {
                        PrayerTimeEngine.calculateAnnualScheduleOffline(
                            year = yearNow,
                            city = settings.soldierCity,
                            country = settings.soldierCountry,
                            countryCode = settings.soldierCountryCode,
                            latitude = settings.soldierLatitude,
                            longitude = settings.soldierLongitude,
                            timezoneId = settings.soldierTimezoneId,
                            methodId = settings.soldierMethodId,
                            madhab = selectedMadhab
                        )
                    }
                }
            }
        }
        serviceScope.launch {
            combine(repo.customFilterRulesFlow, repo.settingsFlow) { rules, settings ->
                val localDomains = rules.filter {
                    it.isEnabled && it.ruleType == FilterRuleType.DOMAIN.name
                }.map { it.pattern }
                val localKeywords = rules.filter {
                    it.isEnabled && it.ruleType == FilterRuleType.KEYWORD.name
                }.map { it.pattern }
                val parentalDomains = if (settings.isChildModeActive) {
                    settings.childBlockedDomains
                } else {
                    emptySet()
                }
                val campusDomains = if (settings.isCampusStudentActive) {
                    settings.campusBlockedDomains
                } else {
                    emptySet()
                }
                val mergedDomains = (localDomains + settings.globalBlockedDomains + parentalDomains + campusDomains).distinct()
                val mergedKeywords = (localKeywords + settings.globalBlockedKeywords).distinct()
                mergedDomains to mergedKeywords
            }.collectLatest { (domains, keywords) ->
                cachedCustomDomains = domains
                cachedCustomKeywords = keywords
            }
        }
        serviceScope.launch {
            repo.allFiveHourLocksFlow.collectLatest { locks ->
                val now = System.currentTimeMillis()
                val valid = locks.filter { it.unlockAtMillis > now }
                cachedFiveHourLocks.keys.retainAll(valid.map { it.packageName }.toSet())
                valid.forEach { cachedFiveHourLocks[it.packageName] = it }
            }
        }
        serviceScope.launch {
            repo.blockedAppsFlow.collectLatest { rules ->
                val mapKeys = rules.map { it.packageName }.toSet()
                cachedBlockedRules.keys.retainAll(mapKeys)
                rules.forEach { cachedBlockedRules[it.packageName] = it }
            }
        }
    }

    private fun startForegroundWatcher() {
        watcherJob?.cancel()
        watcherJob = serviceScope.launch {
            var tick = 0
            while (isActive) {
                val activeFastPkg = resolveForegroundAppPackage()
                val loopDelayMs = if (activeFastPkg != null && activeFastPkg in tamperWatchPackages) 200L else 900L
                delay(loopDelayMs)
                tick++
                if (!cachesStarted.get()) {
                    ensureStorageAndStartObservers()
                }
                if (tick % 15 == 0) {
                    refreshInstalledKeyboards()
                }
                val settings = cachedSettings
                val nowLoop = System.currentTimeMillis()
                val pm = getSystemService(PowerManager::class.java)
                val isInteractive = pm?.isInteractive != false
                if (settings.mindfulLoopEnabled) {
                    val sens = MindfulLoopGuardEngine.Sensitivity.fromCode(settings.mindfulLoopSensitivity)
                    val habitHist = MindfulLoopGuardEngine.parseHourlyHistogram(settings.mindfulLoopHourlyHabitHistogram)
                    if (isInteractive && !lastScreenInteractiveState) {
                        val (eval, unprompted) = MindfulLoopRuntime.onScreenWake(
                            nowMillis = nowLoop,
                            sensitivity = sens,
                            lateNightBoost = settings.mindfulLoopLateNightBoost,
                            hourlyHabitCounts = habitHist,
                            baseCooldownMinutes = settings.mindfulLoopCooldownMinutes
                        )
                        val hourNow = Calendar.getInstance().apply { timeInMillis = nowLoop }.get(Calendar.HOUR_OF_DAY)
                        serviceScope.launch(Dispatchers.IO) {
                            (application as? HikmatixApp)
                                ?.takeIf { it.ensureUnlockedStorageInitialized() }
                                ?.repository?.recordMindfulLoopMetrics(
                                addPickup = 1,
                                addNoNotifCheck = if (unprompted) 1 else 0,
                                riskScore = eval.riskScore,
                                recordHabitHour = if (unprompted) hourNow else -1
                            )
                        }
                    } else if (!isInteractive && lastScreenInteractiveState) {
                        val (eval, isGhost) = MindfulLoopRuntime.onScreenOff(
                            nowMillis = nowLoop,
                            sensitivity = sens,
                            lateNightBoost = settings.mindfulLoopLateNightBoost,
                            hourlyHabitCounts = habitHist,
                            baseCooldownMinutes = settings.mindfulLoopCooldownMinutes
                        )
                        if (isGhost) {
                            val hourNow = Calendar.getInstance().apply { timeInMillis = nowLoop }.get(Calendar.HOUR_OF_DAY)
                            serviceScope.launch(Dispatchers.IO) {
                                (application as? HikmatixApp)
                                    ?.takeIf { it.ensureUnlockedStorageInitialized() }
                                    ?.repository?.recordMindfulLoopMetrics(
                                    addGhostCheck = 1,
                                    riskScore = eval.riskScore,
                                    recordHabitHour = hourNow
                                )
                            }
                        }
                    } else if (tick % 4 == 0) {
                        MindfulLoopRuntime.refresh(
                            nowMillis = nowLoop,
                            sensitivity = sens,
                            lateNightBoost = settings.mindfulLoopLateNightBoost,
                            hourlyHabitCounts = habitHist,
                            baseCooldownMinutes = settings.mindfulLoopCooldownMinutes
                        )
                    }
                }
                lastScreenInteractiveState = isInteractive
                if (!isInteractive) {
                    updatePostureSensorRegistration(enabled = false)
                    overlayManager.updateDetoxVeil(active = false)
                    continue
                }
                updatePostureSensorRegistration(enabled = settings.postureGuardEnabled)
                val veilActive = settings.detoxVeilEnabled &&
                    activeFastPkg != packageName &&
                    WellbeingDetoxEngine.isWithinDetoxSchedule(
                        alwaysOn = !settings.detoxVeilScheduled,
                        scheduledEnabled = settings.detoxVeilScheduled,
                        startMinute = settings.detoxVeilStartMinute,
                        endMinute = settings.detoxVeilEndMinute,
                        nowMillis = nowLoop
                    )
                overlayManager.updateDetoxVeil(active = veilActive, intensity = settings.detoxVeilIntensity)

                if (overlayManager.hasActiveOverlay()) continue
                if (nowLoop < overlayDismissedCooldownUntil) continue
                if (settings.isWakeUpVerificationActive() &&
                    !WakeUpSessionGuard.isRecentlyDismissed(this@GuardAccessibilityService, settings.pendingWakeUpAlarmId)
                ) {
                    val fgPkg = resolveAnyNonImeForegroundPackage()
                    if (fgPkg != null && fgPkg != packageName) {
                        val allowCameraPerm = !PermissionHelper.isCameraGranted(this@GuardAccessibilityService) &&
                            fgPkg in wakeUpPermissionControllerPackages
                        if (!allowCameraPerm) {
                            snapBackToAlarmVerification(dismissShade = fgPkg == "com.android.systemui")
                            continue
                        }
                    }
                }

                if (settings.focusLockEnabled && settings.focusSessionEndMillis > nowLoop) {
                    val fgPkg = resolveAnyNonImeForegroundPackage()
                    if (fgPkg != null &&
                        fgPkg != packageName &&
                        fgPkg != "com.android.systemui" &&
                        fgPkg != "android" &&
                        fgPkg !in coreCommunicationAlwaysOpen &&
                        fgPkg !in focusLockExemptPickers &&
                        fgPkg !in wakeUpPermissionControllerPackages
                    ) {
                        snapBackToFocusSession()
                        continue
                    }
                }

                val activeWindowPkg = resolveForegroundAppPackage() ?: continue
                if (isKeyboardOrSystemPackage(activeWindowPkg)) continue
                val tamperText = if (activeWindowPkg in tamperWatchPackages) {
                    collectVisibleScreenText(event = null, targetPackage = activeWindowPkg)
                } else {
                    null
                }
                val inputAndUrlText = collectActiveInputAndUrlText(event = null, targetPackage = activeWindowPkg)
                val blockedByTextOrRule = enforcementMutex.withLock {
                    checkPackageEnforcements(activeWindowPkg, tamperText, inputAndUrlText)
                }
                if (!blockedByTextOrRule) {
                    maybeScheduleVisualScan(activeWindowPkg)
                }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!cachesStarted.get()) {
            ensureStorageAndStartObservers()
        }
        val now = System.currentTimeMillis()
        val eventPkg = event.packageName?.toString()
        val isImeEvent = try {
            event.source?.window?.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD
        } catch (_: Exception) {
            false
        }

        if (eventPkg == packageName && !isImeEvent) {
            if (!overlayManager.isMandatoryLockActive() &&
                event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
                overlayManager.hasActiveOverlay()
            ) {
                overlayManager.dismiss()
            }
            if (!overlayManager.hasActiveOverlay()) {
                lastOverlayShownByPkg.clear()
            }
            return
        }

        // Strict Wake-Up Verification lock: intercept power menu, quick settings, launcher & other apps
        if (cachedSettings.isWakeUpVerificationActive() &&
            !WakeUpSessionGuard.isRecentlyDismissed(this, cachedSettings.pendingWakeUpAlarmId) &&
            !isImeEvent &&
            eventPkg != null &&
            eventPkg != packageName
        ) {
            val allowPermDialog = !PermissionHelper.isCameraGranted(this) &&
                eventPkg in wakeUpPermissionControllerPackages
            val eventText = collectEventAndRootBriefText(event).lowercase()
            val isPowerDialog = wakeUpPowerMenuKeywords.any { it in eventText }
            val isScreenPinPrompt = eventPkg == "com.android.systemui" &&
                ("to unpin" in eventText || "app is pinned" in eventText || "pin app" in eventText)
            if (!allowPermDialog && !isScreenPinPrompt) {
                if (isPowerDialog || eventPkg == "com.android.systemui" || eventPkg == "android" || !isKeyboardOrSystemPackage(eventPkg) || isLauncherPackage(eventPkg)) {
                    snapBackToAlarmVerification(
                        dismissShade = eventPkg == "com.android.systemui" || isPowerDialog
                    )
                    return
                }
            }
        }

        // Stay-in-App Focus Lock: gently bring user back to Focus Mode until timer ends or Emergency Unlock.
        if (cachedSettings.focusLockEnabled &&
            cachedSettings.focusSessionEndMillis > now &&
            !isImeEvent &&
            eventPkg != null &&
            eventPkg != packageName &&
            eventPkg != "com.android.systemui" &&
            eventPkg != "android" &&
            eventPkg !in coreCommunicationAlwaysOpen &&
            eventPkg !in focusLockExemptPickers &&
            eventPkg !in wakeUpPermissionControllerPackages
        ) {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                snapBackToFocusSession()
                return
            }
        }

        val pkg = when {
            !isImeEvent && eventPkg != null && !isKeyboardOrSystemPackage(eventPkg) -> eventPkg
            else -> resolveForegroundAppPackage()
        } ?: return

        if (isKeyboardOrSystemPackage(pkg)) return

        // Privacy-safe Smart Impulse Control (SIC) signal collection
        val mlSettings = cachedSettings
        if (mlSettings.mindfulLoopEnabled &&
            !MindfulLoopGuardEngine.isAlwaysExemptPackage(pkg, packageName) &&
            !isImeEvent
        ) {
            val sens = MindfulLoopGuardEngine.Sensitivity.fromCode(mlSettings.mindfulLoopSensitivity)
            val lateBoost = mlSettings.mindfulLoopLateNightBoost
            val habitHist = MindfulLoopGuardEngine.parseHourlyHistogram(mlSettings.mindfulLoopHourlyHabitHistogram)
            when (event.eventType) {
                AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                    if (pkg != lastTrackedLoopPkg) {
                        lastTrackedLoopPkg = pkg
                        MindfulLoopRuntime.onAppSwitch(
                            packageName = pkg,
                            ownPackageName = packageName,
                            nowMillis = now,
                            sensitivity = sens,
                            lateNightBoost = lateBoost,
                            hourlyHabitCounts = habitHist,
                            baseCooldownMinutes = mlSettings.mindfulLoopCooldownMinutes
                        )
                    }
                }
                AccessibilityEvent.TYPE_VIEW_CLICKED -> {
                    MindfulLoopRuntime.onInteraction(
                        isScroll = false,
                        nowMillis = now,
                        sensitivity = sens,
                        lateNightBoost = lateBoost,
                        hourlyHabitCounts = habitHist,
                        baseCooldownMinutes = mlSettings.mindfulLoopCooldownMinutes
                    )
                }
                AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                    MindfulLoopRuntime.onInteraction(
                        isScroll = true,
                        nowMillis = now,
                        sensitivity = sens,
                        lateNightBoost = lateBoost,
                        hourlyHabitCounts = habitHist,
                        baseCooldownMinutes = mlSettings.mindfulLoopCooldownMinutes
                    )
                }
            }
        }

        // Do not tear down or re-scan while overlay shield is already blocking the screen
        if (overlayManager.hasActiveOverlay() || now < overlayDismissedCooldownUntil) return

        val isTamperWatch = pkg in tamperWatchPackages

        // Synchronous fast-path interception on Settings / Installer / Private DNS so user cannot beat lock with rapid taps
        if (isTamperWatch) {
            val settings = cachedSettings
            val hasAuthority = settings.hasUnlockedFeatureAccess() || cachedIsAdmin || settings.isChildModeActive ||
                settings.isCampusStudentActive || settings.isStrictModeActive(now)
            val tamperGuardActive = settings.effectiveAntiTamperEnabled || settings.isStrictUninstallLocked(now)
            val privateDnsLocked = settings.isStrictPrivateDnsLocked(now)
            if (hasAuthority && (tamperGuardActive || privateDnsLocked)) {
                val quickTamperText = collectVisibleScreenText(
                    event = if (isImeEvent) null else event,
                    targetPackage = pkg
                )
                val match = evaluateTamperText(
                    pkg = pkg,
                    tamperText = quickTamperText,
                    tamperGuardActive = tamperGuardActive,
                    privateDnsLocked = privateDnsLocked
                )
                if (match != null) {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    performGlobalAction(GLOBAL_ACTION_HOME)
                    val prevTrigger = lastTriggerByPkg[pkg] ?: 0L
                    if (now - prevTrigger > 450L) {
                        lastTriggerByPkg[pkg] = now
                        serviceScope.launch {
                            val app = applicationContext as? HikmatixApp ?: return@launch
                            if (!app.ensureUnlockedStorageInitialized()) return@launch
                            val repo = app.repository
                            val ayah = repo.getRandomOrRotatingAyah(now)
                            repo.logProtectionEvent(
                                packageName = pkg,
                                appName = if (match == "dns") "Private DNS Lock" else "Uninstall Lock",
                                matchedTerm = if (match == "dns") "Private DNS Modification Blocked" else "Uninstall Attempt Blocked",
                                ayahRef = "Strict Lock"
                            )
                            triggerShieldDisplay(
                                targetPkg = pkg,
                                mode = GuardLockActivity.MODE_ANTI_REMOVAL,
                                appName = "SOLDIER",
                                unlockAtMillis = if (settings.isStrictModeActive(now)) settings.strictModeUnlockAtMillis else 0L,
                                ayah = ayah,
                                reason = if (match == "dns") {
                                    "Strict Lock keeps Private DNS (family.adguard-dns.com) active until your timer expires."
                                } else {
                                    "Uninstall Lock & Strict Lock keep your active protections secure."
                                },
                                pressBackFirst = false
                            )
                        }
                    }
                    return
                }
            }
        }

        // Throttle rapid scroll/content-change events ONLY for non-security apps (keeps Settings/Installer 0ms responsive)
        if (!isTamperWatch && (
                event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ||
                    event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED
                )
        ) {
            val prevScan = lastContentScanByPkg[pkg] ?: 0L
            if (now - prevScan < 220L) {
                val activeLock = cachedFiveHourLocks[pkg]
                if ((cachedSettings.hasUnlockedFeatureAccess() || cachedIsAdmin) && activeLock != null && activeLock.unlockAtMillis > now) {
                    serviceScope.launch {
                        enforcementMutex.withLock {
                            if (!overlayManager.hasActiveOverlay()) {
                                enforceExistingFiveHourLock(pkg, activeLock)
                            }
                        }
                    }
                }
                return
            }
            lastContentScanByPkg[pkg] = now
        }

        val safeEvent = if (isImeEvent || (eventPkg != null && isKeyboardOrSystemPackage(eventPkg))) null else event
        val tamperText = if (isTamperWatch) {
            collectVisibleScreenText(event = safeEvent, targetPackage = pkg)
        } else {
            null
        }
        val inputAndUrlText = collectActiveInputAndUrlText(event = safeEvent, targetPackage = pkg)
        serviceScope.launch {
            val handled = enforcementMutex.withLock {
                if (overlayManager.hasActiveOverlay() || System.currentTimeMillis() < overlayDismissedCooldownUntil) {
                    true
                } else {
                    checkPackageEnforcements(pkg, tamperText, inputAndUrlText)
                }
            }
            if (!handled) {
                maybeScheduleVisualScan(pkg)
            }
        }
    }

    private fun resolveForegroundAppPackage(): String? {
        val activeRoot = rootInActiveWindow
        val activeWindowIsIme = try {
            activeRoot?.window?.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD
        } catch (_: Exception) {
            false
        }
        val rootPkg = activeRoot?.packageName?.toString()
        if (!activeWindowIsIme && !rootPkg.isNullOrBlank() && !isKeyboardOrSystemPackage(rootPkg)) {
            return rootPkg
        }
        val appWindow = windows?.firstOrNull { win ->
            win.type == AccessibilityWindowInfo.TYPE_APPLICATION &&
                !isKeyboardOrSystemPackage(win.root?.packageName?.toString())
        }
        return appWindow?.root?.packageName?.toString()
    }

    private fun collectVisibleScreenText(event: AccessibilityEvent?, targetPackage: String): String {
        val collected = LinkedHashSet<String>()
        event?.text?.forEach { cs ->
            val s = cs?.toString()?.trim()
            if (!s.isNullOrBlank()) collected.add(s)
        }
        event?.contentDescription?.toString()?.trim()?.takeIf { it.isNotBlank() }?.let {
            collected.add(it)
        }
        event?.source?.let { src ->
            collectPriorityUrlText(src, collected, depth = 0)
            collectNodeText(src, collected, depth = 0)
        }

        var activeWindowId = -1
        rootInActiveWindow?.let { root ->
            activeWindowId = root.windowId
            val isIme = try {
                root.window?.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD
            } catch (_: Exception) {
                false
            }
            val rootPkg = root.packageName?.toString()
            if (!isIme && (rootPkg == targetPackage || !isKeyboardOrSystemPackage(rootPkg))) {
                collectPriorityUrlText(root, collected, depth = 0)
                collectNodeText(root, collected, depth = 0)
            }
        }

        // Scan remaining interactive app windows (captures browser URL bars even when IME keyboard is focused)
        windows?.forEach { win ->
            if (win.type == AccessibilityWindowInfo.TYPE_APPLICATION && win.id != activeWindowId) {
                val root = win.root ?: return@forEach
                val winPkg = root.packageName?.toString()
                if (!isKeyboardOrSystemPackage(winPkg) && (winPkg == targetPackage || winPkg in tamperWatchPackages)) {
                    collectPriorityUrlText(root, collected, depth = 0)
                    collectNodeText(root, collected, depth = 0)
                }
            }
        }
        return collected.joinToString(" | ")
    }

    private fun collectActiveInputAndUrlText(event: AccessibilityEvent?, targetPackage: String): String {
        val collected = LinkedHashSet<String>()
        if (event != null && !event.isPassword) {
            val src = event.source
            val isActiveTypingEvent = event.eventType == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED ||
                event.eventType == AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED
            val isEditableOrFocusedSource = src?.let { it.isEditable || it.isFocused } == true
            if (isActiveTypingEvent || isEditableOrFocusedSource) {
                event.text.forEach { cs ->
                    val s = cs?.toString()?.trim()
                    if (!s.isNullOrBlank()) collected.add(s)
                }
            }
            if (src != null) {
                collectPriorityUrlText(src, collected, depth = 0)
            }
        }

        var activeWindowId = -1
        rootInActiveWindow?.let { root ->
            activeWindowId = root.windowId
            val isIme = try {
                root.window?.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD
            } catch (_: Exception) {
                false
            }
            val rootPkg = root.packageName?.toString()
            if (!isIme && (rootPkg == targetPackage || !isKeyboardOrSystemPackage(rootPkg))) {
                collectPriorityUrlText(root, collected, depth = 0)
            }
        }

        windows?.forEach { win ->
            if (win.type == AccessibilityWindowInfo.TYPE_APPLICATION && win.id != activeWindowId) {
                val root = win.root ?: return@forEach
                val winPkg = root.packageName?.toString()
                if (!isKeyboardOrSystemPackage(winPkg) && winPkg == targetPackage) {
                    collectPriorityUrlText(root, collected, depth = 0)
                }
            }
        }
        return collected.joinToString(" | ")
    }

    private suspend fun enforceSplitOrFloatingLockIfNeeded(
        pkg: String,
        settings: GuardSettingsState,
        now: Long
    ): Boolean {
        val lockSplit = settings.isStrictSplitScreenLocked(now)
        val lockFloating = settings.isStrictFloatingWindowLocked(now)
        if (!lockSplit && !lockFloating) return false
        if (pkg == packageName || pkg in wakeUpPermissionControllerPackages) return false

        val winList = windows ?: return false
        val appPackages = LinkedHashSet<String>()
        var hasSplitDivider = false
        var hasFloatingBounds = false

        val dm = resources.displayMetrics
        val screenW = dm.widthPixels.coerceAtLeast(1)
        val screenH = dm.heightPixels.coerceAtLeast(1)
        val bounds = Rect()

        for (win in winList) {
            if (win.type == AccessibilityWindowInfo.TYPE_SPLIT_SCREEN_DIVIDER) {
                hasSplitDivider = true
                continue
            }
            if (win.type != AccessibilityWindowInfo.TYPE_APPLICATION) continue
            val winPkg = win.root?.packageName?.toString() ?: continue
            if (isKeyboardOrSystemPackage(winPkg) || winPkg in wakeUpPermissionControllerPackages) continue
            appPackages.add(winPkg)

            if (lockFloating && winPkg == pkg && pkg !in tamperWatchPackages) {
                win.getBoundsInScreen(bounds)
                val wRatio = bounds.width().toFloat() / screenW.toFloat()
                val hRatio = bounds.height().toFloat() / screenH.toFloat()
                if (bounds.width() > 0 && bounds.height() > 0 && (wRatio < 0.85f || hRatio < 0.68f)) {
                    hasFloatingBounds = true
                }
            }
        }

        val splitViolation = lockSplit && (hasSplitDivider || appPackages.size > 1)
        val floatingViolation = lockFloating && hasFloatingBounds
        if (!splitViolation && !floatingViolation) return false

        if (now - lastWindowLockTriggerMillis > 2000L) {
            lastWindowLockTriggerMillis = now
            val reason = if (splitViolation) {
                "Strict Mode blocked Split-Screen multi-window view to keep focus shields unbreakable."
            } else {
                "Strict Mode blocked Floating / PiP window bypass."
            }
            val app = (applicationContext as? HikmatixApp)?.takeIf { it.ensureUnlockedStorageInitialized() }
            val ayah = app?.repository?.getRandomOrRotatingAyah(now)
            app?.repository?.logProtectionEvent(
                packageName = pkg,
                appName = "Strict Mode",
                matchedTerm = if (splitViolation) "Split-Screen Blocked" else "Floating Window Blocked",
                ayahRef = ayah?.surahRefEnglish ?: "Strict Mode"
            )
            if (ayah != null) {
                triggerShieldDisplay(
                    targetPkg = pkg,
                    mode = GuardLockActivity.MODE_ANTI_REMOVAL,
                    appName = "Strict Mode",
                    unlockAtMillis = settings.strictModeUnlockAtMillis,
                    ayah = ayah,
                    reason = reason,
                    pressBackFirst = true
                )
            } else {
                serviceScope.launch(Dispatchers.Main) {
                    performGlobalAction(GLOBAL_ACTION_HOME)
                }
            }
        }
        return true
    }

    private suspend fun checkPackageEnforcements(
        pkg: String,
        tamperText: String?,
        inputAndUrlText: String?
    ): Boolean {
        if (isKeyboardOrSystemPackage(pkg)) return false
        val app = applicationContext as? HikmatixApp ?: return false
        if (!app.ensureUnlockedStorageInitialized()) return false
        val repo = app.repository
        val settings = cachedSettings
        val now = System.currentTimeMillis()

        // Offline Sabbath Silent Window (communication-only quiet window)
        if (pkg !in tamperWatchPackages &&
            pkg !in wakeUpPermissionControllerPackages &&
            !AdultFilterEngine.isNightCurfewAllowedPackage(
                packageName = pkg,
                allowedCommPackages = settings.allowedCommPackages + coreCommunicationAlwaysOpen,
                ownPackageName = packageName
            ) &&
            WellbeingDetoxEngine.isWithinSabbathWindow(
                enabled = settings.sabbathSilentEnabled,
                targetDayOfWeek = settings.sabbathDayOfWeek,
                startMinute = settings.sabbathStartMinute,
                endMinute = settings.sabbathEndMinute,
                nowMillis = now
            )
        ) {
            val appName = UsageStatsHelper.resolveAppName(this@GuardAccessibilityService, pkg)
            val ayah = repo.getAyahById(7)
            triggerShieldDisplay(
                targetPkg = pkg,
                mode = GuardLockActivity.MODE_NIGHT_CURFEW,
                appName = appName,
                unlockAtMillis = 0L,
                ayah = ayah,
                reason = "Sabbath Silent Mode is active. Phone, SMS & essential communication remain open.",
                pressBackFirst = false
            )
            return true
        }

        val hasChildAuthority = settings.isChildModeActive || settings.isCampusStudentActive
        val hasAuthority = settings.hasUnlockedFeatureAccess() || cachedIsAdmin || hasChildAuthority ||
            settings.isStrictModeActive(now)

        if (hasAuthority) {
            // 0. Strict Mode Split-Screen & Floating Window Lockdown
            if (enforceSplitOrFloatingLockIfNeeded(pkg, settings, now)) {
                return true
            }

        // 1. Uninstall & Private DNS Lock on Settings, Package Installers, and Play Store
        val tamperGuardActive = settings.effectiveAntiTamperEnabled || settings.isStrictUninstallLocked(now)
        val privateDnsLocked = settings.isStrictPrivateDnsLocked(now)
        if ((tamperGuardActive || privateDnsLocked) && pkg in tamperWatchPackages) {
            val match = evaluateTamperText(
                pkg = pkg,
                tamperText = tamperText,
                tamperGuardActive = tamperGuardActive,
                privateDnsLocked = privateDnsLocked
            )
            if (match != null) {
                val prevTrigger = lastTriggerByPkg[pkg] ?: 0L
                if (now - prevTrigger > 450L) {
                    lastTriggerByPkg[pkg] = now
                    repo.logProtectionEvent(
                        packageName = pkg,
                        appName = if (match == "dns") "Private DNS Lock" else "Uninstall Lock",
                        matchedTerm = if (match == "dns") "Private DNS Modification Blocked" else "Uninstall Attempt Blocked",
                        ayahRef = "Strict Lock"
                    )
                }
                val ayah = repo.getRandomOrRotatingAyah(now)
                triggerShieldDisplay(
                    targetPkg = pkg,
                    mode = GuardLockActivity.MODE_ANTI_REMOVAL,
                    appName = "SOLDIER",
                    unlockAtMillis = if (settings.isStrictModeActive(now)) settings.strictModeUnlockAtMillis else 0L,
                    ayah = ayah,
                    reason = if (match == "dns") {
                        "Strict Lock keeps Private DNS (family.adguard-dns.com) active until your timer expires."
                    } else {
                        "Uninstall Lock & Strict Lock keep your active protections secure."
                    },
                    pressBackFirst = true
                )
                return true
            }
        }

        // 2. Active 5-Hour Porn/Content Lock ONLY for this specific package (30-second mandatory wait)
        val activeFiveHour = cachedFiveHourLocks[pkg]?.takeIf { it.unlockAtMillis > now }
            ?: repo.getActiveFiveHourLock(pkg)?.also { cachedFiveHourLocks[pkg] = it }
        if (activeFiveHour != null) {
            enforceExistingFiveHourLock(pkg, activeFiveHour)
            return true
        }

        // 2b. Dedicated Child Protected Mode Policy Enforcement (Instant Pause, Bedtime Curfew, Daily Limit)
        val childLockReason = evaluateChildModeLockReason(pkg, settings, now)
        if (childLockReason != null) {
            val appName = UsageStatsHelper.resolveAppName(this@GuardAccessibilityService, pkg)
            val prevTrigger = lastTriggerByPkg[pkg] ?: 0L
            if (now - prevTrigger > 2500L) {
                lastTriggerByPkg[pkg] = now
                repo.logProtectionEvent(
                    packageName = pkg,
                    appName = appName,
                    matchedTerm = "Parental Control Lock",
                    ayahRef = "Parent Controller"
                )
            }
            val ayah = repo.getAyahById(7)
            triggerShieldDisplay(
                targetPkg = pkg,
                mode = GuardLockActivity.MODE_PARENTAL_LOCK,
                appName = appName,
                unlockAtMillis = 0L,
                ayah = ayah,
                reason = childLockReason,
                pressBackFirst = false
            )
            return true
        }

        // 2c. Institutional / Campus Control Enforcement (Exam Lock, Class Schedule, Campus Apps, Daily Limit)
        val campusLockReason = evaluateCampusLockReason(pkg, settings, now)
        if (campusLockReason != null) {
            val appName = UsageStatsHelper.resolveAppName(this@GuardAccessibilityService, pkg)
            val prevTrigger = lastTriggerByPkg[pkg] ?: 0L
            if (now - prevTrigger > 2500L) {
                lastTriggerByPkg[pkg] = now
                repo.logProtectionEvent(
                    packageName = pkg,
                    appName = appName,
                    matchedTerm = "Campus Control Lock",
                    ayahRef = settings.campusInstName.ifBlank { "Institution" }
                )
            }
            val unlockAt = if (settings.campusExamLockActive && settings.campusExamLockUntilMillis > now) {
                settings.campusExamLockUntilMillis
            } else {
                0L
            }
            val ayah = repo.getAyahById(7)
            triggerShieldDisplay(
                targetPkg = pkg,
                mode = GuardLockActivity.MODE_CAMPUS_LOCK,
                appName = appName,
                unlockAtMillis = unlockAt,
                ayah = ayah,
                reason = campusLockReason,
                pressBackFirst = false
            )
            return true
        }

        // 3. App Block / Temporary Block / Focus Session / Daily Schedule Limit (30-second mandatory wait)
        val rule = cachedBlockedRules[pkg]
        val focusActive = settings.focusSessionEndMillis > now
        if (rule != null && isAppRuleBlockingNow(rule, focusActive, now)) {
            val reason = when {
                rule.isAlwaysBlocked -> "${rule.appName} is permanently blocked by your App Block rules."
                rule.tempBlockUntilMillis > now -> "${rule.appName} is currently under a temporary focus block."
                rule.focusBlockActive && focusActive -> "Focus Session is active (${settings.focusSessionLabel})."
                else -> "${rule.appName} has reached its daily usage limit (${rule.dailyLimitMinutes} min)."
            }
            val until = when {
                rule.tempBlockUntilMillis > now -> rule.tempBlockUntilMillis
                rule.focusBlockActive && focusActive -> settings.focusSessionEndMillis
                else -> 0L
            }
            val ayah = repo.getAyahById(7)
            triggerShieldDisplay(
                targetPkg = pkg,
                mode = GuardLockActivity.MODE_APP_BLOCK,
                appName = rule.appName,
                unlockAtMillis = until,
                ayah = ayah,
                reason = reason,
                pressBackFirst = false
            )
            return true
        }

        // 3a. Named Recurring Block Schedules (e.g. Deep Sleep 10:00 PM -> 6:00 AM, Sun..Sat)
        val recurringSchedules = settings.parsedRecurringSchedules()
        if (recurringSchedules.isNotEmpty() && pkg !in coreCommunicationAlwaysOpen && pkg !in settings.allowedCommPackages) {
            val cal = Calendar.getInstance().apply { timeInMillis = now }
            val dayZeroSun = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
            val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val hitSchedule = recurringSchedules.firstOrNull { sched ->
                sched.isActiveAt(dayZeroSun, minuteOfDay) && sched.blocksPackage(pkg)
            }
            if (hitSchedule != null) {
                val appName = UsageStatsHelper.resolveAppName(this@GuardAccessibilityService, pkg)
                val fromStr = com.attarprohori.shared.RecurringBlockSchedule.formatTime12h(hitSchedule.startMinuteOfDay)
                val toStr = com.attarprohori.shared.RecurringBlockSchedule.formatTime12h(hitSchedule.endMinuteOfDay)
                val ayah = repo.getAyahById(7)
                triggerShieldDisplay(
                    targetPkg = pkg,
                    mode = GuardLockActivity.MODE_APP_BLOCK,
                    appName = appName,
                    unlockAtMillis = 0L,
                    ayah = ayah,
                    reason = "${hitSchedule.name} schedule is active ($fromStr – $toStr · ${hitSchedule.daysSummary}). $appName is paused.",
                    pressBackFirst = false
                )
                return true
            }
        }

        // 3b. Smart Study Lock (Blocks Social Media & non-communication apps until daily study goal is completed)
        if (isStudyLockBlocking(pkg, settings, now)) {
            val appName = UsageStatsHelper.resolveAppName(this@GuardAccessibilityService, pkg)
            val todayKey = currentDateKey(now)
            val studiedSec = if (settings.todayStudyDateKey == todayKey) settings.todayStudySeconds else 0
            val targetSec = settings.studyDailyTargetMinutes.coerceAtLeast(5) * 60
            val remMin = ((targetSec - studiedSec + 59) / 60).coerceAtLeast(1)
            val ayah = repo.getAyahById(7)
            triggerShieldDisplay(
                targetPkg = pkg,
                mode = GuardLockActivity.MODE_STUDY_LOCK,
                appName = appName,
                unlockAtMillis = 0L,
                ayah = ayah,
                reason = "$remMin min left to finish today's study target. $appName is locked while only essential communication stays open.",
                pressBackFirst = false
            )
            return true
        }

        // 3c. SOLDIER Prayer Lock (Islam only: miss a prayer -> lock all except Communication, Photos, Camera)
        val soldierEval = evaluateSoldierLockIfBlocking(pkg, settings, now)
        if (soldierEval != null) {
            val appName = UsageStatsHelper.resolveAppName(this@GuardAccessibilityService, pkg)
            val missedEn = soldierEval.missedWaqt?.displayName ?: "Prayer"
            val nextEn = soldierEval.targetWaqtToScan.displayName
            val ayah = repo.getAyahById(7)
            triggerShieldDisplay(
                targetPkg = pkg,
                mode = GuardLockActivity.MODE_SOLDIER_PRAYER,
                appName = appName,
                unlockAtMillis = soldierEval.nextTransitionMillis.takeIf { it > now } ?: 0L,
                ayah = ayah,
                reason = "$missedEn prayer window was missed. Only Communication, Photos & Camera remain open until you offer $nextEn and scan your Prayer QR.",
                pressBackFirst = false
            )
            return true
        }

        // 3d. Night Curfew Lock (User-configured bedtime -> morning unlock: ONLY Communication stays open)
        if (isNightCurfewBlocking(pkg, settings, now)) {
            val appName = UsageStatsHelper.resolveAppName(this@GuardAccessibilityService, pkg)
            val ayah = repo.getAyahById(7)
            triggerShieldDisplay(
                targetPkg = pkg,
                mode = GuardLockActivity.MODE_NIGHT_CURFEW,
                appName = appName,
                unlockAtMillis = 0L,
                ayah = ayah,
                reason = "Night Curfew is active. Only Phone, SMS & essential communication apps stay open until morning.",
                pressBackFirst = false
            )
            return true
        }

        // 3e. YouTube Study Mode (Browse freely; silently back out from non-study videos & Shorts preserving scroll position)
        if (settings.effectiveYouTubeStudyModeEnabled &&
            AdultFilterEngine.isYouTubePackage(pkg)
        ) {
            val ytSnapshots = collectYouTubeNodeSnapshots(pkg)
            val decision = youTubeStudySession.evaluate(
                nodes = ytSnapshots,
                blockShorts = settings.youtubeBlockShorts,
                allowedChannels = settings.youtubeAllowedChannels,
                nowMillis = now,
                enforceChannelWhitelist = true
            )
            when (decision.action) {
                YouTubeGuardAction.SILENT_BACK_OUT -> {
                    val prevTrigger = lastTriggerByPkg[pkg] ?: 0L
                    if (now - prevTrigger > 1400L) {
                        lastTriggerByPkg[pkg] = now
                        val ayah = repo.getAyahById(7)
                        repo.logProtectionEvent(
                            packageName = pkg,
                            appName = "YouTube Study Mode",
                            matchedTerm = "Back-out: ${decision.reason.take(40)}",
                            ayahRef = ayah.surahRefEnglish
                        )
                    }
                    silentBackOutYouTube(pkg, dismissMiniPlayer = false)
                    return true
                }
                YouTubeGuardAction.DISMISS_MINI_PLAYER -> {
                    silentBackOutYouTube(pkg, dismissMiniPlayer = true)
                    return true
                }
                YouTubeGuardAction.ALLOW_WAIT_LOADING -> {
                    // Grace window while YouTube finishes binding channel metadata; avoid premature bounce.
                    return false
                }
                YouTubeGuardAction.ALLOW -> {
                    // Feed scrolling, search typing, channel browsing, or allowed study lecture playback.
                }
            }
        }

        // 3f. Dedicated Reels & Shorts Blocker (Instagram Reels, Facebook Reels, YouTube Shorts, TikTok)
        if (settings.effectiveReelsBlockEnabled &&
            (settings.hasUnlockedFeatureAccess() || cachedIsAdmin || settings.isChildModeActive || settings.isCampusStudentActive || settings.isStrictModeActive(now)) &&
            AdultFilterEngine.isReelsHostPackage(pkg)
        ) {
            if (AdultFilterEngine.isYouTubePackage(pkg)) {
                val alreadyCheckedShortsInStudyMode =
                    settings.effectiveYouTubeStudyModeEnabled && settings.youtubeBlockShorts
                if (settings.effectiveReelsBlockYoutubeShorts && !alreadyCheckedShortsInStudyMode) {
                    val ytSnapshots = collectYouTubeNodeSnapshots(pkg)
                    val decision = youTubeShortsOnlySession.evaluate(
                        nodes = ytSnapshots,
                        blockShorts = true,
                        allowedChannels = settings.youtubeAllowedChannels,
                        nowMillis = now,
                        enforceChannelWhitelist = false
                    )
                    if (decision.action == YouTubeGuardAction.SILENT_BACK_OUT) {
                        val prevTrigger = lastTriggerByPkg[pkg] ?: 0L
                        if (now - prevTrigger > 1400L) {
                            lastTriggerByPkg[pkg] = now
                            val ayah = repo.getRandomOrRotatingAyah(now)
                            repo.logProtectionEvent(
                                packageName = pkg,
                                appName = "YouTube Shorts",
                                matchedTerm = "Short-Video Guard",
                                ayahRef = ayah.surahRefEnglish
                            )
                        }
                        silentBackOutYouTube(pkg, dismissMiniPlayer = false)
                        return true
                    }
                }
            } else {
                val (viewIds, texts, _) = collectYouTubeInspectionData(pkg)
                val reelsVerdict = AdultFilterEngine.evaluateReelsNodes(
                    packageName = pkg,
                    viewIds = viewIds,
                    texts = texts,
                    blockInstagram = settings.effectiveReelsBlockInstagram,
                    blockFacebook = settings.effectiveReelsBlockFacebook,
                    blockYoutubeShorts = settings.effectiveReelsBlockYoutubeShorts,
                    blockTikTok = settings.effectiveReelsBlockTikTok
                )
                if (reelsVerdict.isBlocked) {
                    val prevTrigger = lastTriggerByPkg[pkg] ?: 0L
                    if (now - prevTrigger > 1600L) {
                        lastTriggerByPkg[pkg] = now
                        val ayah = repo.getRandomOrRotatingAyah(now)
                        repo.logProtectionEvent(
                            packageName = pkg,
                            appName = reelsVerdict.platformName,
                            matchedTerm = "Short-Video Guard",
                            ayahRef = ayah.surahRefEnglish
                        )
                        triggerShieldDisplay(
                            targetPkg = pkg,
                            mode = GuardLockActivity.MODE_REELS_BLOCK,
                            appName = reelsVerdict.platformName,
                            unlockAtMillis = 0L,
                            ayah = ayah,
                            reason = reelsVerdict.reason,
                            pressBackFirst = true
                        )
                    }
                    return true
                }
            }
        }

        // 3g. Website Allowlist Mode ("Only allow these" inside browsers)
        if (settings.effectiveProtectionEnabled &&
            AdultFilterEngine.isBrowserPackage(pkg) &&
            settings.resolvedWebsiteFilterMode == AdultFilterEngine.WebsiteFilterMode.ALLOWLIST &&
            !inputAndUrlText.isNullOrBlank() &&
            pkg !in tamperWatchPackages
        ) {
            val allowVerdict = AdultFilterEngine.evaluateWebsiteAllowlist(
                urlOrHostText = inputAndUrlText,
                allowedDomains = settings.allowedWebsites
            )
            if (allowVerdict.isBlocked) {
                val prevTrigger = lastTriggerByPkg[pkg] ?: 0L
                if (now - prevTrigger > 1800L) {
                    lastTriggerByPkg[pkg] = now
                    val appName = UsageStatsHelper.resolveAppName(this@GuardAccessibilityService, pkg)
                    val ayah = repo.getRandomOrRotatingAyah(now)
                    repo.logProtectionEvent(
                        packageName = pkg,
                        appName = appName,
                        matchedTerm = "Allowlist Blocked: ${allowVerdict.matchedTerm.removePrefix("allowlist:")}",
                        ayahRef = ayah.surahRefEnglish
                    )
                    triggerShieldDisplay(
                        targetPkg = pkg,
                        mode = GuardLockActivity.MODE_CUSTOM_FILTER,
                        appName = appName,
                        unlockAtMillis = 0L,
                        ayah = ayah,
                        reason = "Blocked by Website Allowlist (${allowVerdict.matchedTerm.removePrefix("allowlist:")})",
                        pressBackFirst = true
                    )
                }
                return true
            }
        }

        // 4. Universal Content & Pornography Detection (Active Input + Browser URL/Search Only):
        //    - YouTube & Social Media: Blur Screen Shield Only (NO 5-hour lock, NO 30s trap)
        //    - Websites/Browsers, File Managers & Video Players: Full Block (5-hour lock + Surah An-Nur)
        if (settings.effectiveProtectionEnabled && !inputAndUrlText.isNullOrBlank() && pkg !in tamperWatchPackages) {
            val detection = AdultFilterEngine.evaluate(
                rawText = inputAndUrlText,
                customDomains = cachedCustomDomains,
                customKeywords = cachedCustomKeywords,
                includeBuiltinAdult = settings.effectiveBlockAllAdultWebsites
            )
            if (detection.isBlocked) {
                val prevTrigger = lastTriggerByPkg[pkg] ?: 0L
                if (now - prevTrigger > 1800L) {
                    lastTriggerByPkg[pkg] = now
                    val appName = UsageStatsHelper.resolveAppName(this@GuardAccessibilityService, pkg)
                    val useBlurOnly = AdultFilterEngine.isSocialOrYouTubeApp(pkg) ||
                        AdultFilterEngine.isDefaultCommunicationApp(pkg)

                    if (detection.category == AdultFilterEngine.MatchCategory.ADULT) {
                        if (useBlurOnly) {
                            val ayah = repo.getRandomOrRotatingAyah(now)
                            repo.logProtectionEvent(pkg, appName, "Blur Shield: ${detection.matchedTerm}", ayah.surahRefEnglish)
                            if (settings.effectiveAdultBlurEnabled) {
                                triggerShieldDisplay(
                                    targetPkg = pkg,
                                    mode = GuardLockActivity.MODE_ADULT_BLUR,
                                    appName = appName,
                                    unlockAtMillis = 0L,
                                    ayah = ayah,
                                    reason = "Explicit content detected on $appName — screen veiled behind Blur Shield.",
                                    pressBackFirst = true
                                )
                            }
                        } else {
                            val (lock, ayah) = repo.triggerFiveHourLock(pkg, appName, detection.matchedTerm)
                            cachedFiveHourLocks[pkg] = lock
                            triggerShieldDisplay(
                                targetPkg = pkg,
                                mode = GuardLockActivity.MODE_EXPLICIT_SHIELD,
                                appName = appName,
                                unlockAtMillis = lock.unlockAtMillis,
                                ayah = ayah,
                                reason = "Explicit content detected on $appName — Safe Web Shield paused access for 5 hours.",
                                pressBackFirst = true
                            )
                        }
                    } else if (settings.customFilterFiveHourLock && !useBlurOnly) {
                        val (lock, ayah) = repo.triggerFiveHourLock(pkg, appName, detection.matchedTerm)
                        cachedFiveHourLocks[pkg] = lock
                        triggerShieldDisplay(
                            targetPkg = pkg,
                            mode = GuardLockActivity.MODE_FIVE_HOUR,
                            appName = appName,
                            unlockAtMillis = lock.unlockAtMillis,
                            ayah = ayah,
                            reason = "Custom filter (${detection.matchedTerm}) triggered a 5-hour lock on $appName.",
                            pressBackFirst = true
                        )
                    } else {
                        val ayah = repo.getRandomOrRotatingAyah(now)
                        val label = if (detection.category == AdultFilterEngine.MatchCategory.CUSTOM_DOMAIN) {
                            "Blocked Website: ${detection.matchedTerm}"
                        } else {
                            "Blocked Text: ${detection.matchedTerm}"
                        }
                        repo.logProtectionEvent(pkg, appName, label, ayah.surahRefEnglish)
                        triggerShieldDisplay(
                            targetPkg = pkg,
                            mode = GuardLockActivity.MODE_CUSTOM_FILTER,
                            appName = appName,
                            unlockAtMillis = 0L,
                            ayah = ayah,
                            reason = label,
                            pressBackFirst = true
                        )
                    }
                }
                return true
            }
        }
        } // end hasAuthority

        // Offline 4-7-8 Breathing Impulse Friction Gate (for distracting social/video/browser apps)
        if (settings.breathingFrictionEnabled &&
            pkg !in tamperWatchPackages &&
            (AdultFilterEngine.isSocialOrYouTubeApp(pkg) || AdultFilterEngine.isBrowserPackage(pkg))
        ) {
            val bypassUntil = breathBypassUntilByPkg[pkg] ?: 0L
            if (now >= bypassUntil && now - lastBreathPromptMillis >= 3000L && !overlayManager.hasActiveOverlay()) {
                lastBreathPromptMillis = now
                val appName = UsageStatsHelper.resolveAppName(this@GuardAccessibilityService, pkg)
                val shown = overlayManager.showBreathingFrictionOverlay(
                    appName = appName,
                    onContinueAnyway = {
                        breathBypassUntilByPkg[pkg] = System.currentTimeMillis() + 15L * 60_000L
                    },
                    onGoHome = {
                        overlayDismissedCooldownUntil = System.currentTimeMillis() + 1200L
                        performGlobalAction(GLOBAL_ACTION_HOME)
                    }
                )
                if (shown) return true
            }
        }

        // Smart Impulse Control (SIC) — adaptive intervention (only on distracting/non-essential apps!)
        val sicCategory = MindfulLoopGuardEngine.classifyAppCategory(pkg, packageName)
        if (settings.mindfulLoopEnabled &&
            pkg !in tamperWatchPackages &&
            sicCategory != MindfulLoopGuardEngine.AppCategory.EXEMPT_ESSENTIAL &&
            sicCategory != MindfulLoopGuardEngine.AppCategory.PRODUCTIVE &&
            !MindfulLoopRuntime.isPackageBypassed(pkg, now) &&
            !overlayManager.hasActiveOverlay()
        ) {
            val sens = MindfulLoopGuardEngine.Sensitivity.fromCode(settings.mindfulLoopSensitivity)
            val habitHist = MindfulLoopGuardEngine.parseHourlyHistogram(settings.mindfulLoopHourlyHabitHistogram)
            val eval = MindfulLoopRuntime.refresh(
                nowMillis = now,
                sensitivity = sens,
                lateNightBoost = settings.mindfulLoopLateNightBoost,
                hourlyHabitCounts = habitHist,
                currentPackageName = pkg,
                ownPackageName = packageName,
                baseCooldownMinutes = settings.mindfulLoopCooldownMinutes
            )
            val cooldownActive = MindfulLoopRuntime.cooldownUntilFlow.value > now && sicCategory.isDistracting
            val shouldIntervene = cooldownActive ||
                (eval.tier.shouldShowOverlay && MindfulLoopRuntime.canTriggerIntervention(now))
            if (shouldIntervene) {
                val repoRef = (application as? HikmatixApp)
                    ?.takeIf { it.ensureUnlockedStorageInitialized() }
                    ?.repository
                val effectiveTier = if (cooldownActive) MindfulLoopGuardEngine.InterventionTier.COOLDOWN else eval.tier
                val appName = UsageStatsHelper.resolveAppName(this@GuardAccessibilityService, pkg)
                val apicEval = com.example.intelligence.ApicRuntime.evaluateNow(
                    input = com.example.intelligence.ApicTelemetryInput(
                        nowMillis = now,
                        packageName = pkg,
                        ownPackageName = packageName,
                        userConfiguredStrictAllowed = settings.isStrictModeActive(now),
                        focusSessionActive = settings.focusSessionEndMillis > now,
                        studyLockActive = settings.studyLockEnabled,
                        prayerWindowActive = settings.prayerSilenceEnabled,
                        nightCurfewActive = settings.nightCurfewEnabled,
                        focusSessionMinutesElapsed = if (settings.focusSessionEndMillis > now) eval.continuousDistractingMinutes else 0,
                        unlocksLast10Min = eval.pickupsLast10Min,
                        unlocksLastHour = eval.pickupsLastHour,
                        sameAppLaunchesLast5Min = eval.maxSameAppOpens5Min,
                        rapidSwitchesLast10Min = eval.rapidSwitchesLast5Min,
                        pingPongLoopsLast5Min = eval.pingPongLoopsLast5Min,
                        continuousSessionMinutes = eval.continuousDistractingMinutes,
                        unpromptedChecksLast30Min = eval.noNotifChecksLast30Min,
                        ghostChecksLast30Min = eval.ghostChecksLast30Min,
                        notificationArrivedRecently = com.example.intelligence.ApicRuntime.wasNotificationRecent(now),
                        triggeredInterventionsToday = settings.mindfulLoopDailyTriggeredLoops,
                        resistedInterventionsToday = settings.mindfulLoopDailyBlockedLoops,
                        sensitivityMultiplier = sens.multiplier,
                        isLateNight = eval.circadianMultiplier > 1.05f,
                        missingSignalCount = if (PermissionHelper.isUsageStatsGranted(this@GuardAccessibilityService)) 0 else 1
                    ),
                    minDebounceMs = 0L
                )
                val shown = overlayManager.showMindfulLoopOverlay(
                    appName = appName,
                    tierLevel = effectiveTier.level,
                    tierLabelBn = effectiveTier.labelBn,
                    riskScore = if (cooldownActive) maxOf(eval.riskScore, 85) else eval.riskScore,
                    pickups10m = eval.pickupsLast10Min,
                    ghostChecks30m = eval.noNotifChecksLast30Min,
                    pauseSeconds = effectiveTier.pauseSeconds.coerceAtLeast(10),
                    cooldownMinutes = eval.suggestedCooldownMinutes,
                    dominantTriggerBn = if (cooldownActive) "সক্রিয় স্মার্ট কুল-ডাউন চলছে" else apicEval.reasonBn,
                    onGoHome = {
                        overlayDismissedCooldownUntil = System.currentTimeMillis() + 1200L
                        com.example.intelligence.ApicRuntime.recordOutcome(
                            com.example.intelligence.ApicInterventionOutcome(
                                triggeredAtMillis = now,
                                level = apicEval.controlLevel,
                                complied = true,
                                riskBefore = apicEval.mathScores.adaptiveRiskScore,
                                riskAfter = (apicEval.mathScores.adaptiveRiskScore - 15).coerceAtLeast(0)
                            )
                        )
                        serviceScope.launch(Dispatchers.IO) {
                            repoRef?.recordMindfulLoopMetrics(addBlockedLoop = 1, addMinutesSaved = 4, riskScore = eval.riskScore)
                            repoRef?.recordApicIntervention(pkg, appName, apicEval, complied = true)
                        }
                        performGlobalAction(GLOBAL_ACTION_HOME)
                    },
                    onIntentionSelected = { intent ->
                        if (!intent.allowSession) {
                            overlayDismissedCooldownUntil = System.currentTimeMillis() + 1200L
                            com.example.intelligence.ApicRuntime.recordOutcome(
                                com.example.intelligence.ApicInterventionOutcome(
                                    triggeredAtMillis = now,
                                    level = apicEval.controlLevel,
                                    complied = true,
                                    riskBefore = apicEval.mathScores.adaptiveRiskScore,
                                    riskAfter = (apicEval.mathScores.adaptiveRiskScore - 18).coerceAtLeast(0)
                                )
                            )
                            serviceScope.launch(Dispatchers.IO) {
                                repoRef?.recordMindfulLoopMetrics(addBlockedLoop = 1, addMinutesSaved = 5, riskScore = eval.riskScore)
                                repoRef?.recordApicIntervention(pkg, appName, apicEval, complied = true)
                            }
                            performGlobalAction(GLOBAL_ACTION_HOME)
                        } else {
                            MindfulLoopRuntime.grantPackageBypass(pkg, intent.bonusMinutes)
                            serviceScope.launch(Dispatchers.IO) {
                                repoRef?.recordApicIntervention(pkg, appName, apicEval, complied = false)
                            }
                        }
                    },
                    onStartCooldown = { mins ->
                        val until = MindfulLoopRuntime.startCooldown(mins)
                        overlayDismissedCooldownUntil = System.currentTimeMillis() + 1200L
                        serviceScope.launch(Dispatchers.IO) {
                            repoRef?.setMindfulLoopCooldownUntil(until)
                            repoRef?.recordMindfulLoopMetrics(addBlockedLoop = 1, addMinutesSaved = mins, riskScore = eval.riskScore)
                            repoRef?.recordApicIntervention(pkg, appName, apicEval, complied = true)
                        }
                        performGlobalAction(GLOBAL_ACTION_HOME)
                    },
                    onAllowBypass = { mins ->
                        MindfulLoopRuntime.grantPackageBypass(pkg, mins)
                    }
                )
                if (shown) {
                    MindfulLoopRuntime.markInterventionShown(now)
                    serviceScope.launch(Dispatchers.IO) {
                        repoRef?.recordMindfulLoopMetrics(addTriggeredLoop = 1, riskScore = eval.riskScore)
                        repoRef?.recordApicSnapshot(apicEval)
                    }
                    return true
                }
            }
        }
        return false
    }

    private fun evaluateChildModeLockReason(
        pkg: String,
        settings: GuardSettingsState,
        nowMillis: Long
    ): String? {
        if (!settings.isChildModeActive) return null
        if (isKeyboardOrSystemPackage(pkg) || pkg in wakeUpPermissionControllerPackages) return null
        if (pkg in tamperWatchPackages) return null
        if (pkg in coreCommunicationAlwaysOpen || pkg in settings.allowedCommPackages) return null

        if (settings.childInstantLocked) {
            return "Phone paused remotely by Parent Controller. Only essential calls & messages stay open."
        }

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        if (ParentalPolicyEvaluator.isWithinBedtime(
                enabled = settings.childBedtimeEnabled,
                startMinute = settings.childBedtimeStartMinute,
                endMinute = settings.childBedtimeEndMinute,
                currentMinuteOfDay = minuteOfDay
            )
        ) {
            val startStr = ParentalPolicyEvaluator.formatMinutesOfDay(settings.childBedtimeStartMinute)
            val endStr = ParentalPolicyEvaluator.formatMinutesOfDay(settings.childBedtimeEndMinute)
            return "Child Bedtime Curfew is active ($startStr – $endStr). Only essential communication stays open."
        }

        if (settings.childDailyLimitMinutes > 0) {
            val cached = cachedTodayTotalScreenMinutesPair
            val totalMins = if (nowMillis - cached.second < 30_000L) {
                cached.first
            } else {
                val sum = UsageStatsHelper.getUsageForDay(this@GuardAccessibilityService, dayOffset = 0)
                    .filter { it.packageName != packageName && it.packageName !in coreCommunicationAlwaysOpen }
                    .sumOf { it.durationMinutes }
                cachedTodayTotalScreenMinutesPair = sum to nowMillis
                sum
            }
            if (ParentalPolicyEvaluator.isDailyLimitExceeded(settings.childDailyLimitMinutes, totalMins)) {
                return "Daily screen-time limit (${settings.childDailyLimitMinutes}m) reached on child device ($totalMins m used today)."
            }
        }
        return null
    }

    private fun evaluateCampusLockReason(
        pkg: String,
        settings: GuardSettingsState,
        nowMillis: Long
    ): String? {
        if (!settings.isCampusStudentActive) return null
        if (isKeyboardOrSystemPackage(pkg) || pkg in wakeUpPermissionControllerPackages) return null
        if (pkg in tamperWatchPackages) return null

        val alwaysExempt = coreCommunicationAlwaysOpen + settings.allowedCommPackages + packageName
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        val totalMins = if (settings.campusDailyLimitMinutes > 0) {
            val cached = cachedTodayTotalScreenMinutesPair
            if (nowMillis - cached.second < 30_000L) {
                cached.first
            } else {
                val sum = UsageStatsHelper.getUsageForDay(this@GuardAccessibilityService, dayOffset = 0)
                    .filter { it.packageName != packageName && it.packageName !in coreCommunicationAlwaysOpen }
                    .sumOf { it.durationMinutes }
                cachedTodayTotalScreenMinutesPair = sum to nowMillis
                sum
            }
        } else {
            0
        }

        val effective = com.example.campus.EffectiveCampusPolicy(
            instId = settings.campusInstId,
            instName = settings.campusInstName,
            instType = settings.campusInstType,
            classId = settings.campusClassId,
            className = settings.campusClassName,
            protectionLocked = settings.campusProtectionLocked,
            adultBlockForced = settings.campusAdultBlockForced,
            reelsBlockForced = settings.campusReelsBlockForced,
            youtubeStudyForced = settings.campusYoutubeStudyForced,
            examLockActive = settings.campusExamLockActive,
            examLockUntilMillis = settings.campusExamLockUntilMillis,
            examLockLabel = settings.campusExamLockLabel,
            scheduleEnabled = settings.campusScheduleEnabled,
            scheduleStartMinute = settings.campusScheduleStartMinute,
            scheduleEndMinute = settings.campusScheduleEndMinute,
            scheduleDays = settings.campusScheduleDays,
            dailyLimitMinutes = settings.campusDailyLimitMinutes,
            blockedDomains = settings.campusBlockedDomains,
            blockedAppPackages = settings.campusBlockedPackages,
            individualPaused = settings.campusIndividualPaused,
            approvedExceptionUntilMillis = settings.campusApprovedExceptionUntilMillis
        )
        return com.example.campus.InstitutionPolicyEngine.evaluateCampusLockReason(
            pkg = pkg,
            policy = effective,
            todayNonCommScreenMinutes = totalMins,
            nowMillis = nowMillis,
            dayOfWeek = dayOfWeek,
            minuteOfDay = minuteOfDay,
            alwaysExemptPackages = alwaysExempt
        )
    }

    private fun currentDateKey(nowMillis: Long): String {
        val fmt = dateKeyFormatter.get() ?: SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date(nowMillis))
    }

    private fun isStudyLockBlocking(pkg: String, settings: GuardSettingsState, nowMillis: Long): Boolean {
        if (!settings.studyLockEnabled) return false
        if (!settings.hasUnlockedFeatureAccess() && !cachedIsAdmin) return false
        if (isKeyboardOrSystemPackage(pkg) || pkg in tamperWatchPackages) return false
        if (pkg in coreCommunicationAlwaysOpen || pkg in settings.allowedCommPackages) return false

        // Check active study schedule window
        if (!settings.studyScheduleAllDay) {
            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val start = settings.studyWindowStartMinute.coerceIn(0, 1439)
            val end = settings.studyWindowEndMinute.coerceIn(0, 1439)
            val inWindow = when {
                start == end -> true
                start < end -> minuteOfDay in start until end
                else -> minuteOfDay >= start || minuteOfDay < end
            }
            if (!inWindow) return false
        }

        // Check if daily study target is already completed today
        val todayKey = currentDateKey(nowMillis)
        val studiedSeconds = if (settings.todayStudyDateKey == todayKey) settings.todayStudySeconds else 0
        val targetSeconds = settings.studyDailyTargetMinutes.coerceAtLeast(5) * 60
        if (studiedSeconds >= targetSeconds) return false

        // Social media & YouTube are always blocked when study goal is incomplete;
        // if "block all non-communication apps" is enabled, other non-comm apps are also locked.
        return AdultFilterEngine.isSocialOrYouTubeApp(pkg) || settings.studyBlockAllNonCommApps
    }

    private fun isNightCurfewBlocking(
        pkg: String,
        settings: GuardSettingsState,
        nowMillis: Long
    ): Boolean {
        if (!settings.nightCurfewEnabled) return false
        if (!settings.hasUnlockedFeatureAccess() && !cachedIsAdmin) return false
        if (isKeyboardOrSystemPackage(pkg) || pkg in wakeUpPermissionControllerPackages) return false
        if (
            AdultFilterEngine.isNightCurfewAllowedPackage(
                packageName = pkg,
                allowedCommPackages = settings.allowedCommPackages + coreCommunicationAlwaysOpen,
                ownPackageName = packageName
            )
        ) {
            return false
        }
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return AdultFilterEngine.isWithinNightCurfewWindow(
            nowMinuteOfDay = minuteOfDay,
            startMinute = settings.nightCurfewStartMinute,
            endMinute = settings.nightCurfewEndMinute
        )
    }

    private fun collectYouTubeInspectionData(targetPkg: String): Triple<List<String>, List<String>, Boolean> {
        val viewIds = ArrayList<String>(64)
        val texts = ArrayList<String>(64)
        var isSearchActive = false

        fun walk(node: AccessibilityNodeInfo, depth: Int) {
            if (depth > 14 || viewIds.size >= 150) return
            val resId = node.viewIdResourceName
            if (!resId.isNullOrBlank()) {
                viewIds.add(resId)
                val lowerId = resId.lowercase()
                if (lowerId.contains("search") && (node.isFocused || node.isEditable)) {
                    isSearchActive = true
                }
            }
            if (node.isEditable && node.isFocused) {
                isSearchActive = true
            }
            node.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let {
                if (texts.size < 150) texts.add(it)
            }
            node.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let {
                if (texts.size < 150) texts.add(it)
            }
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                walk(child, depth + 1)
                @Suppress("DEPRECATION")
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    child.recycle()
                }
                if (viewIds.size >= 150) break
            }
        }

        rootInActiveWindow?.let { root ->
            if (root.packageName?.toString() == targetPkg) {
                walk(root, 0)
            }
        }
        windows?.forEach { win ->
            if (win.type == AccessibilityWindowInfo.TYPE_APPLICATION) {
                val root = win.root ?: return@forEach
                if (root.packageName?.toString() == targetPkg) {
                    walk(root, 0)
                }
            }
        }
        return Triple(viewIds, texts, isSearchActive)
    }

    /**
     * Deep-walks YouTube's Litho Accessibility tree (up to depth 24, 280 nodes) and computes
     * density-independent spatial proximity to any Subscribe/Subscribed button so owner channel
     * names are captured reliably without scanning suggested feed cards or comments.
     */
    private fun collectYouTubeNodeSnapshots(targetPkg: String): List<YouTubeNodeSnapshot> {
        data class RawNodeEntry(
            val viewId: String,
            val text: String,
            val contentDesc: String,
            val isEditable: Boolean,
            val isFocused: Boolean,
            val isClickable: Boolean,
            val bounds: Rect,
            val isSubscribe: Boolean
        )

        val rawEntries = ArrayList<RawNodeEntry>(120)
        val visitedRoots = HashSet<Int>()

        fun walk(node: AccessibilityNodeInfo, depth: Int) {
            if (depth > 24 || rawEntries.size >= 280) return
            val resId = node.viewIdResourceName.orEmpty()
            val text = node.text?.toString()?.trim().orEmpty()
            val desc = node.contentDescription?.toString()?.trim().orEmpty()
            val isEditable = node.isEditable
            val isFocused = node.isFocused
            val isClickable = node.isClickable

            val shouldCapture = resId.isNotBlank() || text.isNotEmpty() || desc.isNotEmpty() || (isEditable && isFocused)
            if (shouldCapture) {
                val rect = Rect()
                runCatching { node.getBoundsInScreen(rect) }
                rawEntries.add(
                    RawNodeEntry(
                        viewId = resId,
                        text = text,
                        contentDesc = desc,
                        isEditable = isEditable,
                        isFocused = isFocused,
                        isClickable = isClickable,
                        bounds = rect,
                        isSubscribe = YouTubeStudyGuardEngine.isSubscribeButtonNode(text, desc)
                    )
                )
            }
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                walk(child, depth + 1)
                @Suppress("DEPRECATION")
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    child.recycle()
                }
                if (rawEntries.size >= 280) break
            }
        }

        rootInActiveWindow?.let { root ->
            if (root.packageName?.toString() == targetPkg && visitedRoots.add(root.windowId)) {
                walk(root, 0)
            }
        }
        windows?.forEach { win ->
            if (win.type == AccessibilityWindowInfo.TYPE_APPLICATION) {
                val root = win.root ?: return@forEach
                if (root.packageName?.toString() == targetPkg && visitedRoots.add(root.windowId)) {
                    walk(root, 0)
                }
            }
        }

        val subscribeBoxes = rawEntries.filter { it.isSubscribe && it.bounds.height() > 0 && it.bounds.width() > 0 }
            .map { it.bounds }

        return rawEntries.map { entry ->
            val nearSubscribe = if (subscribeBoxes.isNotEmpty() && !entry.isSubscribe && (entry.text.isNotEmpty() || entry.contentDesc.isNotEmpty())) {
                val cy = entry.bounds.centerY()
                entry.bounds.height() > 0 && subscribeBoxes.any { sub ->
                    val tolerance = (sub.height() * 2.5f).toInt().coerceIn(84, 260)
                    val verticallyClose = kotlin.math.abs(cy - sub.centerY()) <= tolerance
                    val horizontallyPlausible = entry.bounds.left <= sub.right + 64
                    verticallyClose && horizontallyPlausible
                }
            } else {
                false
            }
            YouTubeNodeSnapshot(
                viewId = entry.viewId,
                text = entry.text,
                contentDesc = entry.contentDesc,
                isEditable = entry.isEditable,
                isFocused = entry.isFocused,
                isClickable = entry.isClickable,
                isNearSubscribeButton = nearSubscribe
            )
        }
    }

    /**
     * Silently steps back from a disallowed YouTube video or Short with ZERO popups/overlays.
     * Deliberately calls GLOBAL_ACTION_BACK instead of clicking the Home tab so the user
     * returns to the exact scroll position where they clicked the video.
     * If YouTube minimized the video into a docked mini-player, silently dismisses the mini-player
     * without pressing Back a second time.
     */
    private fun silentBackOutYouTube(targetPkg: String, dismissMiniPlayer: Boolean) {
        val now = System.currentTimeMillis()
        if (!dismissMiniPlayer && now - lastYouTubeRedirectMillis < YouTubeStudyGuardEngine.BACK_OUT_COOLDOWN_MS) return
        if (!dismissMiniPlayer) {
            lastYouTubeRedirectMillis = now
        }

        serviceScope.launch(Dispatchers.Main) {
            val activePkg = rootInActiveWindow?.packageName?.toString()
            if (activePkg != null && activePkg != targetPkg) {
                return@launch
            }
            if (dismissMiniPlayer) {
                val root = rootInActiveWindow?.takeIf { it.packageName?.toString() == targetPkg }
                if (root != null) {
                    findAndClickMiniPlayerCloseNode(root, depth = 0)
                }
            } else {
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
        }
    }

    private fun findAndClickMiniPlayerCloseNode(node: AccessibilityNodeInfo, depth: Int): Boolean {
        if (depth > 18) return false
        val resId = node.viewIdResourceName.orEmpty()
        val txt = node.text?.toString().orEmpty()
        val desc = node.contentDescription?.toString().orEmpty()
        if (YouTubeStudyGuardEngine.isMiniPlayerCloseNode(resId, txt, desc)) {
            if (node.isClickable && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return true
            }
            var parent = node.parent
            var hops = 0
            while (parent != null && hops < 3) {
                if (parent.isClickable && parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    return true
                }
                parent = parent.parent
                hops++
            }
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val hit = findAndClickMiniPlayerCloseNode(child, depth + 1)
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                child.recycle()
            }
            if (hit) return true
        }
        return false
    }

    private fun evaluateSoldierLockIfBlocking(
        pkg: String,
        settings: GuardSettingsState,
        nowMillis: Long
    ): SoldierEvaluation? {
        if (!settings.isSoldierAllowedForUser) return null
        if (!settings.isEffectiveSoldierEnabled(nowMillis)) return null
        if (!settings.hasUnlockedFeatureAccess() && !cachedIsAdmin) return null
        if (isKeyboardOrSystemPackage(pkg) || pkg in wakeUpPermissionControllerPackages) return null
        if (
            AdultFilterEngine.isSoldierAllowedPackage(
                packageName = pkg,
                allowedCommPackages = settings.allowedCommPackages + coreCommunicationAlwaysOpen,
                ownPackageName = packageName
            )
        ) {
            return null
        }

        val selectedMadhab = PrayerMadhab.fromName(settings.soldierMadhab)
        val schedule = cachedSoldierSchedule ?: PrayerTimeEngine.calculateAnnualScheduleOffline(
            year = PrayerTimeEngine.currentYear(),
            city = settings.soldierCity,
            country = settings.soldierCountry,
            countryCode = settings.soldierCountryCode,
            latitude = settings.soldierLatitude,
            longitude = settings.soldierLongitude,
            timezoneId = settings.soldierTimezoneId,
            methodId = settings.soldierMethodId,
            madhab = selectedMadhab
        ).also { cachedSoldierSchedule = it }

        val eval = PrayerTimeEngine.evaluateSoldierState(
            nowMillis = nowMillis,
            schedule = schedule,
            soldierEnabled = true,
            soldierActivatedAtMillis = settings.soldierActivatedAtMillis,
            completedDateKey = settings.soldierCompletedDateKey,
            completedPrayersRaw = settings.soldierCompletedPrayers,
            prevDateKey = settings.soldierPrevDateKey,
            prevIshaCompleted = settings.soldierPrevIshaCompleted
        )
        return if (eval.isLocked) eval else null
    }

    /**
     * Captures lightweight screen frames on Android 11+ inside browsers, social, and video apps
     * to detect explicit visual images or video frames entirely on-device.
     */
    private fun maybeScheduleVisualScan(pkg: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val settings = cachedSettings
        val now = System.currentTimeMillis()
        if (!settings.hasUnlockedFeatureAccess() && !cachedIsAdmin && !settings.isChildShieldEnforced &&
            !settings.isCampusShieldEnforced && !settings.isStrictModeActive(now)
        ) return
        if (!settings.effectiveProtectionEnabled || !settings.effectiveVisualDetectionEnabled) return
        if (overlayManager.hasActiveOverlay()) return
        if (isKeyboardOrSystemPackage(pkg) || pkg in tamperWatchPackages) return
        if (!VisualContentDetector.isVisualScanTargetApp(pkg)) return

        if (now < overlayDismissedCooldownUntil) return
        if (cachedFiveHourLocks[pkg]?.unlockAtMillis?.let { it > now } == true) return
        val prevVisual = lastVisualScanByPkg[pkg] ?: 0L
        if (now - prevVisual < 1700L) return
        if (!visualScanInFlight.compareAndSet(false, true)) return
        lastVisualScanByPkg[pkg] = now

        try {
            takeScreenshot(
                Display.DEFAULT_DISPLAY,
                mainExecutor,
                object : TakeScreenshotCallback {
                    override fun onSuccess(screenshot: ScreenshotResult) {
                        serviceScope.launch(Dispatchers.Default) {
                            var wrappedBitmap: Bitmap? = null
                            try {
                                val buffer = screenshot.hardwareBuffer
                                try {
                                    wrappedBitmap = Bitmap.wrapHardwareBuffer(buffer, screenshot.colorSpace)
                                } finally {
                                    buffer.close()
                                }
                                val bitmap = wrappedBitmap ?: return@launch
                                val vsConfig = settings.visualShieldConfig
                                val result = if (vsConfig.enabled) {
                                    val scan = com.example.engine.LiteRtVisionRuntime
                                        .getInstance(this@GuardAccessibilityService)
                                        .analyzeBitmap(bitmap, vsConfig)
                                    VisualContentDetector.VisualAnalysisResult(
                                        isSuspicious = scan.flagged,
                                        isHighConfidence = scan.highConfidence,
                                        skinRatio = scan.confidence,
                                        centralSkinRatio = scan.confidence,
                                        maxClusterRatio = if (scan.flagged) scan.confidence else 0f
                                    )
                                } else {
                                    VisualContentDetector.analyzeBitmap(bitmap)
                                }
                                if (result.isSuspicious) {
                                    val streak = (visualHitStreakByPkg[pkg] ?: 0) + 1
                                    visualHitStreakByPkg[pkg] = streak
                                    // Trigger immediately on high confidence OR after 2 consecutive frames (video/image)
                                    if (result.isHighConfidence || streak >= 2) {
                                        visualHitStreakByPkg[pkg] = 0
                                        triggerVisualFiveHourLock(pkg, result)
                                    }
                                } else {
                                    visualHitStreakByPkg[pkg] = 0
                                }
                            } catch (e: Exception) {
                                Log.w("GuardAccessibility", "Visual scan failed for $pkg", e)
                            } finally {
                                wrappedBitmap?.recycle()
                                visualScanInFlight.set(false)
                            }
                        }
                    }

                    override fun onFailure(errorCode: Int) {
                        visualScanInFlight.set(false)
                    }
                }
            )
        } catch (_: Exception) {
            visualScanInFlight.set(false)
        }
    }

    private suspend fun triggerVisualFiveHourLock(
        pkg: String,
        result: VisualContentDetector.VisualAnalysisResult
    ) {
        if (isKeyboardOrSystemPackage(pkg)) return
        val app = applicationContext as? HikmatixApp ?: return
        if (!app.ensureUnlockedStorageInitialized()) return
        val repo = app.repository
        val now = System.currentTimeMillis()
        val prevTrigger = lastTriggerByPkg[pkg] ?: 0L
        if (now - prevTrigger <= 1800L) return
        lastTriggerByPkg[pkg] = now

        val appName = UsageStatsHelper.resolveAppName(this@GuardAccessibilityService, pkg)
        val pct = (result.centralSkinRatio * 100f).toInt()
        val useBlurOnly = AdultFilterEngine.isSocialOrYouTubeApp(pkg) ||
            AdultFilterEngine.isDefaultCommunicationApp(pkg)

        if (useBlurOnly) {
            val ayah = repo.getRandomOrRotatingAyah(now)
            repo.logProtectionEvent(
                packageName = pkg,
                appName = appName,
                matchedTerm = "Visual Blur Shield (${pct}%)",
                ayahRef = ayah.surahRefEnglish
            )
            repo.incrementVisualShieldCounter(visualsBlurredDelta = 1)
            if (cachedSettings.effectiveAdultBlurEnabled) {
                triggerShieldDisplay(
                    targetPkg = pkg,
                    mode = GuardLockActivity.MODE_ADULT_BLUR,
                    appName = appName,
                    unlockAtMillis = 0L,
                    ayah = ayah,
                    reason = "Explicit visual content detected on $appName — screen veiled behind Blur Shield.",
                    pressBackFirst = true
                )
            }
        } else {
            val (lock, ayah) = repo.triggerFiveHourLock(
                packageName = pkg,
                appName = appName,
                matchedTerm = "Visual Privacy Shield (${pct}%)"
            )
            cachedFiveHourLocks[pkg] = lock
            triggerShieldDisplay(
                targetPkg = pkg,
                mode = GuardLockActivity.MODE_EXPLICIT_SHIELD,
                appName = appName,
                unlockAtMillis = lock.unlockAtMillis,
                ayah = ayah,
                reason = "Explicit visual content detected on $appName — Safe Web Shield paused access for 5 hours.",
                pressBackFirst = true
            )
        }
    }

    private suspend fun enforceExistingFiveHourLock(pkg: String, lock: FiveHourLockEntity) {
        if (isKeyboardOrSystemPackage(pkg)) return
        val app = applicationContext as? HikmatixApp ?: return
        if (!app.ensureUnlockedStorageInitialized()) return
        val ayah = app.repository.getAyahById(lock.ayahId)
        triggerShieldDisplay(
            targetPkg = pkg,
            mode = GuardLockActivity.MODE_FIVE_HOUR,
            appName = lock.appName,
            unlockAtMillis = lock.unlockAtMillis,
            ayah = ayah,
            reason = "",
            pressBackFirst = false
        )
    }

    private fun evaluateTamperText(
        pkg: String,
        tamperText: String?,
        tamperGuardActive: Boolean,
        privateDnsLocked: Boolean
    ): String? {
        if (tamperText.isNullOrBlank()) return null
        val lower = tamperText.lowercase()
        val mentionsApp = lower.contains("soldier") ||
            lower.contains("সোলজার") ||
            lower.contains("attar") ||
            lower.contains("prohori") ||
            lower.contains("attar prohori") ||
            lower.contains("hikmatix")
        val dangerAction = lower.contains("uninstall") ||
            lower.contains("force stop") ||
            lower.contains("clear data") ||
            lower.contains("clear storage") ||
            lower.contains("deactivate") ||
            lower.contains("turn off") ||
            lower.contains("stop") ||
            lower.contains("revoke") ||
            lower.contains("use soldier") ||
            lower.contains("use attar") ||
            lower.contains("use hikmatix") ||
            lower.contains("device admin") ||
            lower.contains("remove") ||
            lower.contains("disable") ||
            lower.contains("আনইনস্টল") ||
            lower.contains("বন্ধ") ||
            lower.contains("নিষ্ক্রিয়") ||
            lower.contains("বাতিল") ||
            lower.contains("মুছে ফেলুন")

        val privateDnsTamper = privateDnsLocked &&
            pkg == "com.android.settings" &&
            lower.contains("private dns") &&
            (
                lower.contains("private dns provider hostname") ||
                    (lower.contains("automatic") && lower.contains("off")) ||
                    (lower.contains("off") && !lower.contains("family.adguard-dns.com")) ||
                    lower.contains("dns.google") ||
                    lower.contains("one.one.one.one")
                )

        return when {
            privateDnsTamper -> "dns"
            tamperGuardActive && mentionsApp && dangerAction -> "uninstall"
            else -> null
        }
    }

    private fun triggerShieldDisplay(
        targetPkg: String,
        mode: String,
        appName: String,
        unlockAtMillis: Long,
        ayah: QuranAyahEntity,
        reason: String,
        pressBackFirst: Boolean
    ) {
        if (isKeyboardOrSystemPackage(targetPkg)) return
        val now = System.currentTimeMillis()
        if (overlayManager.hasActiveOverlay()) return
        val minGapMs = if (mode == GuardLockActivity.MODE_ANTI_REMOVAL) 400L else 800L
        val prevShown = lastOverlayShownByPkg[targetPkg] ?: 0L
        if (now - prevShown < minGapMs) return
        lastOverlayShownByPkg[targetPkg] = now

        serviceScope.launch(Dispatchers.Main.immediate) {
            val activeReligion = cachedSettings.resolvedReligion
            val dismissCooldown = if (mode == GuardLockActivity.MODE_ANTI_REMOVAL) 600L else 1800L

            if (mode == GuardLockActivity.MODE_ANTI_REMOVAL) {
                performGlobalAction(GLOBAL_ACTION_BACK)
                performGlobalAction(GLOBAL_ACTION_HOME)
            }

            val showedOverlay = overlayManager.showShieldOverlay(
                mode = mode,
                appName = appName,
                unlockAtMillis = unlockAtMillis,
                ayah = ayah,
                reason = reason,
                religion = activeReligion,
                onGoHome = {
                    overlayDismissedCooldownUntil = System.currentTimeMillis() + dismissCooldown
                    performGlobalAction(GLOBAL_ACTION_HOME)
                },
                onOpenApp = {
                    overlayDismissedCooldownUntil = System.currentTimeMillis() + dismissCooldown
                },
                onOverlayFailed = {
                    launchLockActivity(mode, appName, unlockAtMillis, ayah.id, reason)
                }
            )

            if (pressBackFirst && mode != GuardLockActivity.MODE_ANTI_REMOVAL) {
                performGlobalAction(GLOBAL_ACTION_BACK)
                delay(120L)
            }
            if (showedOverlay) {
                if (mode != GuardLockActivity.MODE_ADULT_BLUR && mode != GuardLockActivity.MODE_ANTI_REMOVAL) {
                    performGlobalAction(GLOBAL_ACTION_HOME)
                }
            } else {
                launchLockActivity(mode, appName, unlockAtMillis, ayah.id, reason)
            }
        }
    }

    private fun isAppRuleBlockingNow(
        rule: BlockedAppEntity,
        focusActive: Boolean,
        nowMillis: Long
    ): Boolean {
        if (rule.isAlwaysBlocked) return true
        if (rule.tempBlockUntilMillis > nowMillis) return true
        if (rule.focusBlockActive && focusActive) return true

        if (rule.dailyLimitMinutes > 0) {
            val withinStart = rule.scheduleStartDateMillis == 0L || nowMillis >= rule.scheduleStartDateMillis
            val withinEnd = if (rule.scheduleEndDateMillis == 0L) {
                true
            } else {
                val cal = Calendar.getInstance().apply { timeInMillis = rule.scheduleEndDateMillis }
                val isMidnight = cal.get(Calendar.HOUR_OF_DAY) == 0 &&
                    cal.get(Calendar.MINUTE) == 0 &&
                    cal.get(Calendar.SECOND) == 0
                val effectiveEnd = if (isMidnight) rule.scheduleEndDateMillis + 86_399_999L else rule.scheduleEndDateMillis
                nowMillis <= effectiveEnd
            }
            if (withinStart && withinEnd) {
                val cachedUsage = usageMinutesCache[rule.packageName]
                val usedToday = if (cachedUsage != null && nowMillis - cachedUsage.second < 15_000L) {
                    cachedUsage.first
                } else {
                    UsageStatsHelper.getTodayMinutesForPackage(this, rule.packageName).also { mins ->
                        usageMinutesCache[rule.packageName] = mins to nowMillis
                    }
                }
                if (usedToday >= rule.dailyLimitMinutes) {
                    return true
                }
            }
        }
        return false
    }

    private fun collectPriorityUrlText(node: AccessibilityNodeInfo, out: MutableSet<String>, depth: Int) {
        if (depth > 10 || out.size >= 40) return
        if (!node.isPassword) {
            val cls = node.className?.toString().orEmpty()
            val resId = node.viewIdResourceName?.lowercase().orEmpty()
            if (cls.contains("EditText", ignoreCase = true) ||
                "url" in resId || "address" in resId || "omnibox" in resId || "search" in resId
            ) {
                node.text?.toString()?.trim()?.takeIf { it.isNotBlank() }?.let { out.add(it) }
                node.contentDescription?.toString()?.trim()?.takeIf { it.isNotBlank() }?.let { out.add(it) }
            }
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            collectPriorityUrlText(child, out, depth + 1)
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                child.recycle()
            }
            if (out.size >= 40) break
        }
    }

    private fun collectNodeText(node: AccessibilityNodeInfo, out: MutableSet<String>, depth: Int) {
        if (depth > 16 || out.size >= 200) return
        node.text?.toString()?.trim()?.takeIf { it.isNotBlank() }?.let { out.add(it) }
        node.contentDescription?.toString()?.trim()?.takeIf { it.isNotBlank() }?.let { out.add(it) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            node.hintText?.toString()?.trim()?.takeIf { it.isNotBlank() }?.let { out.add(it) }
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            collectNodeText(child, out, depth + 1)
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                child.recycle()
            }
            if (out.size >= 200) break
        }
    }

    private fun launchLockActivity(
        mode: String,
        appName: String,
        unlockAtMillis: Long,
        ayahId: Int,
        reason: String
    ) {
        val intent = Intent(this, GuardLockActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(GuardLockActivity.EXTRA_LOCK_MODE, mode)
            putExtra(GuardLockActivity.EXTRA_APP_NAME, appName)
            putExtra(GuardLockActivity.EXTRA_UNLOCK_AT_MILLIS, unlockAtMillis)
            putExtra(GuardLockActivity.EXTRA_AYAH_ID, ayahId)
            putExtra(GuardLockActivity.EXTRA_REASON, reason)
        }
        try {
            if (Build.VERSION.SDK_INT >= 36) {
                val opts = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS)
                startActivity(intent, opts.toBundle())
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                @Suppress("DEPRECATION")
                val opts = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                startActivity(intent, opts.toBundle())
            } else {
                startActivity(intent)
            }
        } catch (_: Exception) {
            try {
                startActivity(intent)
            } catch (_: Exception) {
            }
        }
    }

    private fun isLauncherPackage(pkg: String): Boolean {
        return pkg.contains("launcher", ignoreCase = true) ||
            pkg == "com.miui.home" ||
            pkg == "com.sec.android.app.launcher"
    }

    private fun resolveAnyNonImeForegroundPackage(): String? {
        val activeRoot = rootInActiveWindow
        val isIme = try {
            activeRoot?.window?.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD
        } catch (_: Exception) {
            false
        }
        val activePkg = activeRoot?.packageName?.toString()
        if (!isIme && !activePkg.isNullOrBlank() && activePkg !in cachedImePackages && !AdultFilterEngine.isKeyboardPackage(activePkg)) {
            return activePkg
        }
        val topWin = windows?.firstOrNull { win ->
            val wp = win.root?.packageName?.toString()
            win.type != AccessibilityWindowInfo.TYPE_INPUT_METHOD &&
                !wp.isNullOrBlank() &&
                wp !in cachedImePackages &&
                !AdultFilterEngine.isKeyboardPackage(wp)
        }
        return topWin?.root?.packageName?.toString()
    }

    private fun collectEventAndRootBriefText(event: AccessibilityEvent): String {
        val sb = StringBuilder()
        event.text.forEach { cs ->
            if (!cs.isNullOrBlank()) sb.append(cs).append(' ')
        }
        event.contentDescription?.let { sb.append(it).append(' ') }
        val root = rootInActiveWindow
        if (root != null) {
            val out = LinkedHashSet<String>()
            collectNodeText(root, out, depth = 0)
            out.take(25).forEach { sb.append(it).append(' ') }
        }
        return sb.toString()
    }

    private fun snapBackToFocusSession() {
        val now = System.currentTimeMillis()
        val settings = cachedSettings
        if (!settings.focusLockEnabled || settings.focusSessionEndMillis <= now) return
        if (now - lastFocusSnapBackMillis < 950L) return
        lastFocusSnapBackMillis = now

        serviceScope.launch(Dispatchers.Main) {
            val fresh = cachedSettings
            if (!fresh.focusLockEnabled || fresh.focusSessionEndMillis <= System.currentTimeMillis()) {
                return@launch
            }
            val focusIntent = Intent(this@GuardAccessibilityService, com.example.MainActivity::class.java).apply {
                putExtra(com.example.MainActivity.EXTRA_START_ROUTE, com.example.ui.Routes.FOCUS_MODE)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val opts = ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                    startActivity(focusIntent, opts.toBundle())
                } else {
                    startActivity(focusIntent)
                }
            }
        }
    }

    private fun snapBackToAlarmVerification(dismissShade: Boolean) {
        val initialSettings = cachedSettings
        if (!initialSettings.isWakeUpVerificationActive() ||
            WakeUpSessionGuard.isRecentlyDismissed(this, initialSettings.pendingWakeUpAlarmId)
        ) {
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastWakeUpSnapBackMillis < 280L) return
        lastWakeUpSnapBackMillis = now

        serviceScope.launch(Dispatchers.Main) {
            val settings = cachedSettings
            if (!settings.isWakeUpVerificationActive() ||
                WakeUpSessionGuard.isRecentlyDismissed(this@GuardAccessibilityService, settings.pendingWakeUpAlarmId)
            ) {
                return@launch
            }
            if (dismissShade && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching { performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE) }
            }
            runCatching { performGlobalAction(GLOBAL_ACTION_BACK) }

            val ringIntent = Intent(this@GuardAccessibilityService, AlarmRingActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, settings.pendingWakeUpAlarmId)
                putExtra(AlarmService.EXTRA_TEST_RING, settings.pendingWakeUpIsTestRing)
                putExtra(AlarmService.EXTRA_SOUND_ID, settings.pendingWakeUpSoundId)
                if (settings.pendingWakeUpCustomUri.isNotBlank()) {
                    putExtra(AlarmService.EXTRA_CUSTOM_AUDIO_URI, settings.pendingWakeUpCustomUri)
                }
            }
            try {
                if (Build.VERSION.SDK_INT >= 36) {
                    val opts = ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS)
                    startActivity(ringIntent, opts.toBundle())
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    @Suppress("DEPRECATION")
                    val opts = ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                    startActivity(ringIntent, opts.toBundle())
                } else {
                    startActivity(ringIntent)
                }
            } catch (_: Exception) {
                runCatching { startActivity(ringIntent) }
            }
        }
    }

    private fun updatePostureSensorRegistration(enabled: Boolean) {
        if (enabled && !postureSensorRegistered) {
            val sm = getSystemService(SensorManager::class.java) ?: return
            val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
            runCatching {
                sm.registerListener(postureSensorListener, accel, SensorManager.SENSOR_DELAY_NORMAL)
                postureSensorRegistered = true
            }
        } else if (!enabled && postureSensorRegistered) {
            val sm = getSystemService(SensorManager::class.java)
            runCatching { sm?.unregisterListener(postureSensorListener) }
            postureSensorRegistered = false
            badPostureSinceMillis = 0L
        }
    }

    override fun onInterrupt() {
        updatePostureSensorRegistration(enabled = false)
        watcherJob?.cancel()
        if (::overlayManager.isInitialized) {
            overlayManager.destroyAll()
        }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        updatePostureSensorRegistration(enabled = false)
        watcherJob?.cancel()
        if (::overlayManager.isInitialized) {
            overlayManager.destroyAll()
        }
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        updatePostureSensorRegistration(enabled = false)
        try {
            Firebase.auth.removeAuthStateListener(authStateListener)
        } catch (_: Exception) {
        }
        watcherJob?.cancel()
        if (::overlayManager.isInitialized) {
            overlayManager.destroyAll()
        }
        serviceScope.cancel()
        super.onDestroy()
    }
}
