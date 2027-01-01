package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguagePreferences
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.LocalIsAppRtl
import com.example.i18n.LocalizationEngine
import com.example.i18n.Phase1LanguagePacks
import com.example.ui.components.BreathingAmbientBackdrop
import com.example.ui.components.FrostedGlassNavBar
import com.example.ui.components.FrostedNavItem
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.alarm.AlarmScheduler
import com.example.alarm.AlarmService
import com.example.alarm.WakeUpSessionGuard
import com.example.data.remote.AdminConfig
import com.example.data.remote.AdminRepository
import com.example.data.remote.FirebaseSyncRepository
import com.example.campus.InstitutionViewModel
import com.example.parental.ParentalControlViewModel
import com.example.ui.AdminDashboardUiState
import com.example.ui.AdminViewModel
import com.example.ui.CloudSyncUiState
import com.example.ui.CloudSyncViewModel
import com.example.ui.MainViewModel
import com.example.ui.Routes
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.GoogleSignInHelper
import com.example.ui.auth.OnboardingScreen
import com.example.data.local.HopeLocalStore
import com.example.data.local.MotivationMediaCacheManager
import kotlinx.coroutines.launch
import com.example.hope.HopeUserPreferences
import com.example.ui.components.EmotionalCheckInOverlay
import com.example.ui.components.MotivationPopupOverlay
import com.example.ui.components.WarriorLaunchIntro
import com.example.ui.screens.ActivationGuideScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AlarmScreen
import com.example.ui.screens.CampusControlScreen
import com.example.ui.screens.FocusSanctuaryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HopeCenterScreen
import com.example.audio.SoundscapeEngine
import com.example.audio.SoundscapePreset
import com.example.ui.screens.ApHifDashboardScreen
import com.example.ui.screens.ApicDashboardScreen
import com.example.ui.screens.MindfulLoopScreen
import com.example.ui.screens.NightCurfewScreen
import com.example.ui.screens.OfflineShieldScreen
import com.example.ui.screens.ParentalControlScreen
import com.example.ui.screens.PrayerSilenceScreen
import com.example.ui.screens.ProtectionScreen
import com.example.ui.screens.SacredToolsScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SoldierScreen
import com.example.ui.screens.StudyLockScreen
import com.example.ui.screens.UsageReportScreen
import com.example.ui.screens.WeeklyReportScreen
import com.example.ui.screens.YouTubeStudyScreen
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EmeraldLightBg
import com.example.ui.theme.GoldCrest
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.HikmatixGuardTheme
import com.example.ui.theme.HikmatixThemeMode
import com.example.ui.theme.HikmatixThemePreferences
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.SurfaceWhite
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private var pendingSubRouteState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase operations
        runCatching { com.example.security.configureAppCheck(this, intent) }
        runCatching { (application as? HikmatixApp)?.ensureUnlockedStorageInitialized() }
        val initialMode = runCatching { HikmatixThemePreferences.init(this) }
            .getOrDefault(HikmatixThemeMode.DARK)
        val initialLang = runCatching { AppLanguagePreferences.init(this) }
            .getOrDefault("en")
        pendingSubRouteState = sanitizeStartRoute(intent.getStringExtra(EXTRA_START_ROUTE))
        val darkBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        runCatching { enableEdgeToEdge(statusBarStyle = darkBarStyle, navigationBarStyle = darkBarStyle) }

        setContent {
            val themeMode by HikmatixThemePreferences.modeFlow.collectAsStateWithLifecycle(initialValue = initialMode)
            val activeLanguage by AppLanguagePreferences.languageFlow.collectAsStateWithLifecycle(initialValue = initialLang)
            val appStrings = remember(activeLanguage) { LocalizationEngine.resolveStrings(activeLanguage) }
            val isRtl = remember(activeLanguage) { LocalizationEngine.isRtl(activeLanguage) }
            val scriptTypography = remember(activeLanguage) { LocalizationEngine.typographyForLanguage(activeLanguage) }
            val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            val resolvedIsDark = themeMode == HikmatixThemeMode.DARK
            var isColdIntroVisible by rememberSaveable {
                mutableStateOf(pendingSubRouteState.isNullOrBlank())
            }
            LaunchedEffect(resolvedIsDark, isColdIntroVisible) {
                val style = if (resolvedIsDark || isColdIntroVisible) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            CompositionLocalProvider(
                LocalAppLanguage provides activeLanguage,
                LocalAppStrings provides appStrings,
                LocalIsAppRtl provides isRtl,
                LocalLayoutDirection provides layoutDirection
            ) {
                HikmatixGuardTheme(themeMode = themeMode, typography = scriptTypography) {
                    HikmatixAuthRoot(
                        initialSubRoute = pendingSubRouteState,
                        onSubRouteConsumed = { pendingSubRouteState = null },
                        themeMode = themeMode,
                        onSelectThemeMode = { mode -> HikmatixThemePreferences.setMode(this@MainActivity, mode) },
                        showColdIntro = isColdIntroVisible,
                        onColdIntroFinished = { isColdIntroVisible = false }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val nextRoute = sanitizeStartRoute(intent.getStringExtra(EXTRA_START_ROUTE))
        if (nextRoute != null) {
            pendingSubRouteState = nextRoute
        }
    }

    companion object {
        const val EXTRA_START_ROUTE = "extra_start_route"

        private val ALLOWED_EXTERNAL_START_ROUTES = setOf(
            Routes.USAGE_REPORT,
            Routes.SCHEDULE,
            Routes.SETTINGS,
            Routes.ALARM,
            Routes.PROTECTION,
            Routes.APP_BLOCK,
            Routes.STUDY_LOCK,
            Routes.FOCUS_MODE,
            Routes.PRAYER_SILENCE,
            Routes.SOLDIER,
            Routes.NIGHT_CURFEW,
            Routes.YOUTUBE_STUDY,
            Routes.PARENTAL_CONTROL,
            Routes.CAMPUS_CONTROL,
            Routes.HOPE_CENTER,
            Routes.ACTIVATION_GUIDE,
            Routes.WEEKLY_REPORT,
            Routes.OFFLINE_SHIELD,
            Routes.SACRED_TOOLS,
            Routes.MINDFUL_LOOP,
            Routes.APIC_DASHBOARD,
            Routes.AP_HIF_HUB,
            Routes.OMNISHIELD_XDR,
            Routes.EXAM_OS,
            Routes.SENTINEL_SHIELD_PRO,
            Routes.UNSTOPPABLE_SOUL
        )

        internal fun sanitizeStartRoute(rawRoute: String?): String? {
            val cleaned = rawRoute?.trim().orEmpty()
            return cleaned.takeIf { it in ALLOWED_EXTERNAL_START_ROUTES }
        }
    }
}

private data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun HikmatixAuthRoot(
    initialSubRoute: String? = null,
    onSubRouteConsumed: () -> Unit = {},
    themeMode: HikmatixThemeMode = HikmatixThemeMode.DARK,
    onSelectThemeMode: (HikmatixThemeMode) -> Unit = {},
    showColdIntro: Boolean = false,
    onColdIntroFinished: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val firebaseAuth = remember(context) {
        runCatching {
            if (com.google.firebase.FirebaseApp.getApps(context.applicationContext).isEmpty()) {
                com.google.firebase.FirebaseApp.initializeApp(context.applicationContext)
            }
            if (com.google.firebase.FirebaseApp.getApps(context.applicationContext).isEmpty()) {
                null
            } else {
                Firebase.auth
            }
        }.getOrNull()
    }

    var currentUser by remember(firebaseAuth) {
        mutableStateOf<FirebaseUser?>(runCatching { firebaseAuth?.currentUser }.getOrNull())
    }
    var isSigningOut by remember { mutableStateOf(false) }

    DisposableEffect(firebaseAuth) {
        val auth = firebaseAuth
        if (auth == null) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { nextAuth ->
                currentUser = runCatching { nextAuth.currentUser }.getOrNull()
            }
            runCatching { auth.addAuthStateListener(listener) }
            onDispose { runCatching { auth.removeAuthStateListener(listener) } }
        }
    }

    var localIntroDone by rememberSaveable { mutableStateOf(!initialSubRoute.isNullOrBlank()) }
    val coldIntroVisible = showColdIntro && !localIntroDone

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (themeMode == HikmatixThemeMode.DARK || coldIntroVisible) {
                    com.example.ui.theme.TacticalCyberSanctuary.ObsidianBg
                } else {
                    MaterialTheme.colorScheme.background
                }
            )
    ) {
        var storageReady by remember {
            mutableStateOf((context.applicationContext as? HikmatixApp)?.ensureUnlockedStorageInitialized() ?: false)
        }
        val activeUser = if (isSigningOut) null else currentUser
        if (activeUser == null) {
            AuthScreen(
                onAuthSuccess = {
                    isSigningOut = false
                    storageReady = (context.applicationContext as? HikmatixApp)?.ensureUnlockedStorageInitialized() ?: false
                    currentUser = runCatching {
                        (firebaseAuth ?: GoogleSignInHelper.safeAuth(context))?.currentUser
                    }.getOrNull()
                },
                onAuthSuccessWithUser = { user ->
                    isSigningOut = false
                    storageReady = (context.applicationContext as? HikmatixApp)?.ensureUnlockedStorageInitialized() ?: false
                    currentUser = user
                }
            )
        } else if (!storageReady) {
            LaunchedEffect(activeUser.uid) {
                storageReady = (context.applicationContext as? HikmatixApp)?.ensureUnlockedStorageInitialized() ?: false
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(com.example.ui.theme.TacticalCyberSanctuary.ObsidianBg),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    androidx.compose.material3.CircularProgressIndicator(
                        color = com.example.ui.theme.TacticalCyberSanctuary.ElectricCyan
                    )
                    Text(
                        text = "Unlocking secure storage…",
                        style = MaterialTheme.typography.titleMedium,
                        color = androidx.compose.ui.graphics.Color.White
                    )
                    Text(
                        text = "Please unlock your device to finish opening SOLDIER.",
                        style = MaterialTheme.typography.bodySmall,
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f)
                    )
                    androidx.compose.material3.Button(
                        onClick = {
                            storageReady = (context.applicationContext as? HikmatixApp)?.ensureUnlockedStorageInitialized() ?: false
                        },
                        modifier = Modifier.testTag("storage_unlock_retry_button")
                    ) {
                        Text("Retry")
                    }
                }
            }
        } else {
            HikmatixMainApp(
                currentUser = activeUser,
                initialSubRoute = initialSubRoute,
                onSubRouteConsumed = onSubRouteConsumed,
                themeMode = themeMode,
                onSelectThemeMode = onSelectThemeMode,
                onSignOut = {
                    GoogleSignInHelper.signOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        beforeFirebaseSignOut = {
                            SoundscapeEngine.stop()
                            isSigningOut = true
                            delay(80L)
                        },
                        onSignOutComplete = {
                            isSigningOut = false
                        }
                    )
                }
            )
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = coldIntroVisible,
            enter = androidx.compose.animation.EnterTransition.None,
            exit = androidx.compose.animation.fadeOut(
                animationSpec = androidx.compose.animation.core.tween(durationMillis = 460)
            ) + androidx.compose.animation.scaleOut(
                targetScale = 1.05f,
                animationSpec = androidx.compose.animation.core.tween(durationMillis = 460)
            )
        ) {
            WarriorLaunchIntro(
                onFinished = {
                    localIntroDone = true
                    onColdIntroFinished()
                }
            )
        }
    }
}

@Composable
fun HikmatixMainApp(
    currentUser: FirebaseUser,
    initialSubRoute: String? = null,
    onSubRouteConsumed: () -> Unit = {},
    themeMode: HikmatixThemeMode = HikmatixThemeMode.DARK,
    onSelectThemeMode: (HikmatixThemeMode) -> Unit = {},
    onSignOut: () -> Unit = {},
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val app = context.applicationContext as HikmatixApp

    val uid = currentUser.uid
    val isAdmin = remember(currentUser.email, currentUser.isEmailVerified) {
        AdminConfig.isAdminUser(currentUser.email, currentUser.isEmailVerified)
    }

    val cloudViewModel: CloudSyncViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val db = FirebaseFirestore.getInstance(
                    app.getString(R.string.firestore_database_id)
                )
                CloudSyncViewModel(
                    cloudRepo = FirebaseSyncRepository(db),
                    localRepo = app.repository,
                    currentUserId = uid
                )
            }
        }
    )
    val syncState by cloudViewModel.syncState.collectAsStateWithLifecycle()

    val adminViewModel: AdminViewModel? = if (isAdmin) {
        viewModel(
            key = "admin_$uid",
            factory = viewModelFactory {
                initializer {
                    val db = FirebaseFirestore.getInstance(
                        app.getString(R.string.firestore_database_id)
                    )
                    AdminViewModel(AdminRepository(db))
                }
            }
        )
    } else {
        null
    }

    val activeMotivationsRepo = remember(uid) {
        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
        FirebaseSyncRepository(db)
    }
    val activeMotivationsFlow = remember(uid) { activeMotivationsRepo.observeActiveMotivations() }
    val activeMotivations by activeMotivationsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val hopeStore = remember(app) { HopeLocalStore(app) }
    val hopePrefs by hopeStore.stateFlow.collectAsStateWithLifecycle(initialValue = HopeUserPreferences())
    val hopeScope = rememberCoroutineScope()
    var showEmotionalCheckIn by remember { mutableStateOf(false) }
    var manualMotivationToShow by remember { mutableStateOf<com.example.data.remote.MotivationDoc?>(null) }
    val viewedMetricSentIds = remember { mutableSetOf<String>() }

    // Background offline cache pre-download for eligible Firebase media when user allows autoDownload
    LaunchedEffect(activeMotivations, hopePrefs.autoDownloadEnabled) {
        if (!hopePrefs.autoDownloadEnabled) return@LaunchedEffect
        activeMotivations.filter { it.autoDownload }.forEach { mot ->
            if (mot.imageUrl.startsWith("https://", true)) {
                MotivationMediaCacheManager.downloadIfNeeded(app, mot.imageUrl, isVideo = false)
            }
            if (mot.audioUrl.startsWith("https://", true)) {
                MotivationMediaCacheManager.downloadIfNeeded(app, mot.audioUrl, isVideo = false)
            }
            if (mot.videoUrl.startsWith("https://", true)) {
                MotivationMediaCacheManager.downloadIfNeeded(app, mot.videoUrl, isVideo = true)
            }
        }
    }

    val initialCloudProfileResolved by cloudViewModel.initialCloudProfileResolved.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    LaunchedEffect(settings.language) {
        if (AppLanguagePreferences.languageFlow.value != settings.language) {
            AppLanguagePreferences.setLanguage(app, settings.language)
        }
    }
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val ayahs by viewModel.ayahs.collectAsStateWithLifecycle()
    val activeFiveHourLocks by viewModel.activeFiveHourLocks.collectAsStateWithLifecycle()
    val protectionEvents by viewModel.protectionEvents.collectAsStateWithLifecycle()
    val customFilterRules by viewModel.customFilterRules.collectAsStateWithLifecycle()
    val blockedApps by viewModel.blockedApps.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val todayUsage by viewModel.todayUsage.collectAsStateWithLifecycle()
    val weeklyTotals by viewModel.weeklyTotals.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val mathRecords by viewModel.mathRecords.collectAsStateWithLifecycle()
    val examCountdowns by viewModel.examCountdowns.collectAsStateWithLifecycle()
    val batchedNotifications by viewModel.batchedNotifications.collectAsStateWithLifecycle()
    val recentUsageLogs by viewModel.recentUsageLogs.collectAsStateWithLifecycle()
    val apicSnapshots by viewModel.apicSnapshots.collectAsStateWithLifecycle()
    val apicInterventions by viewModel.apicInterventions.collectAsStateWithLifecycle()
    val hifEnergySamples by viewModel.hifEnergySamples.collectAsStateWithLifecycle()
    val hifIntentSessions by viewModel.hifIntentSessions.collectAsStateWithLifecycle()
    val hifFeedbackEvents by viewModel.hifFeedbackEvents.collectAsStateWithLifecycle()
    val soundscapeState by viewModel.soundscapeState.collectAsStateWithLifecycle()
    val soldierSchedule by viewModel.soldierSchedule.collectAsStateWithLifecycle()
    val soldierSyncing by viewModel.soldierSyncing.collectAsStateWithLifecycle()
    val soldierSyncMessage by viewModel.soldierSyncMessage.collectAsStateWithLifecycle()

    val parentalViewModel: ParentalControlViewModel = viewModel()
    val parentalUiState by parentalViewModel.uiState.collectAsStateWithLifecycle()

    val campusViewModel: InstitutionViewModel = viewModel(key = "campus_$uid")
    val campusUiState by campusViewModel.uiState.collectAsStateWithLifecycle()

    // Startup Contest Edition: all features unlocked without payment paywalls.
    val hasProAccess = true
    var onboardingGateTimeoutElapsed by remember { mutableStateOf(false) }

    LaunchedEffect(uid) {
        delay(1800L)
        onboardingGateTimeoutElapsed = true
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    var subRouteGateBypassed by remember(uid) { mutableStateOf(false) }
    val cloudGateReady = initialCloudProfileResolved || onboardingGateTimeoutElapsed
    val allowMainShell = subRouteGateBypassed || !initialSubRoute.isNullOrBlank()
    val entryStage = when {
        allowMainShell -> 3
        !settings.onboardingCompleted && !cloudGateReady -> 0
        cloudGateReady && !settings.onboardingCompleted -> 1
        settings.onboardingCompleted && !settings.activationGuideCompleted -> 2
        else -> 3
    }

    LaunchedEffect(entryStage, initialSubRoute) {
        if (entryStage == 3 && !initialSubRoute.isNullOrBlank()) {
            subRouteGateBypassed = true
            navController.navigate(initialSubRoute) {
                launchSingleTop = true
            }
            onSubRouteConsumed()
        }
    }

    LaunchedEffect(hasProAccess, settings.pendingWakeUpStage) {
        if (hasProAccess &&
            settings.isWakeUpVerificationActive() &&
            !WakeUpSessionGuard.isRecentlyDismissed(context, settings.pendingWakeUpAlarmId)
        ) {
            val resumeIntent = Intent(context, AlarmService::class.java).apply {
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, settings.pendingWakeUpAlarmId)
                putExtra(AlarmService.EXTRA_TEST_RING, settings.pendingWakeUpIsTestRing)
                putExtra(AlarmService.EXTRA_SOUND_ID, settings.pendingWakeUpSoundId)
                if (settings.pendingWakeUpCustomUri.isNotBlank()) {
                    putExtra(AlarmService.EXTRA_CUSTOM_AUDIO_URI, settings.pendingWakeUpCustomUri)
                }
            }
            runCatching { ContextCompat.startForegroundService(context, resumeIntent) }
        }
    }

    LaunchedEffect(hasProAccess, settings.soldierEnabled, settings.religion) {
        if (hasProAccess && settings.isSoldierAllowedForUser && settings.soldierEnabled) {
            viewModel.ensureSoldierAnnualSchedule(forceApiRefresh = false)
        }
    }

    LaunchedEffect(settings.isChildModeActive, uid) {
        if (settings.isChildModeActive && uid.isNotBlank()) {
            parentalViewModel.publishOrSyncChildTelemetry()
        }
    }

    LaunchedEffect(settings.isCampusStudentActive, uid) {
        if (settings.isCampusStudentActive && uid.isNotBlank()) {
            campusViewModel.publishOrSyncStudentTelemetry()
        }
    }

    DisposableEffect(lifecycleOwner, hasProAccess, settings.pendingWakeUpStage, settings.soldierEnabled, settings.religion) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemState()
                if (hasProAccess && settings.isSoldierAllowedForUser && settings.soldierEnabled) {
                    viewModel.ensureSoldierAnnualSchedule(forceApiRefresh = false)
                }
                if (hasProAccess &&
                    settings.isWakeUpVerificationActive() &&
                    !WakeUpSessionGuard.isRecentlyDismissed(context, settings.pendingWakeUpAlarmId)
                ) {
                    val resumeIntent = Intent(context, AlarmService::class.java).apply {
                        putExtra(AlarmScheduler.EXTRA_ALARM_ID, settings.pendingWakeUpAlarmId)
                        putExtra(AlarmService.EXTRA_TEST_RING, settings.pendingWakeUpIsTestRing)
                        putExtra(AlarmService.EXTRA_SOUND_ID, settings.pendingWakeUpSoundId)
                        if (settings.pendingWakeUpCustomUri.isNotBlank()) {
                            putExtra(AlarmService.EXTRA_CUSTOM_AUDIO_URI, settings.pendingWakeUpCustomUri)
                        }
                    }
                    runCatching { ContextCompat.startForegroundService(context, resumeIntent) }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    when (entryStage) {
        0 -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(androidx.compose.ui.graphics.Color(0xFF061B19))
                    .testTag("seamless_entry_gate")
            )
        }

            1 -> {
                // Streamlined 3-Step Onboarding: Faith -> Country (with flags) -> Language (LAST, 15 packs with flags)
                OnboardingScreen(
                    initialReligion = settings.resolvedReligion,
                    initialCountryCode = settings.countryCode,
                    initialStudyGroup = "",
                    initialLanguageCode = settings.language,
                    onLanguageSelected = viewModel::setLanguage,
                    onCompleteOnboarding = viewModel::saveUserProfileOnboarding
                )
            }

            2 -> {
                // 7-Step Animated Protection & Private DNS Activation Guide
                ActivationGuideScreen(
                    permissions = permissions,
                    isFirstTimeFlow = true,
                    onRefreshPermissions = viewModel::refreshSystemState,
                    onFinishSetup = viewModel::completeActivationGuide,
                    onSkipSetup = viewModel::completeActivationGuide
                )
            }

            else -> {
                val strings = LocalAppStrings.current
                val navItems = listOf(
                    BottomNavItem(Routes.HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
                    BottomNavItem(Routes.USAGE_REPORT, strings.navUsage, Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_usage"),
                    BottomNavItem(Routes.SCHEDULE, strings.navSchedule, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_schedule"),
                    BottomNavItem(Routes.SETTINGS, strings.navSettings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
                )

                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route ?: Routes.HOME
                val showTopLevelNav = currentRoute in navItems.map { it.route }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavRail = maxWidth >= 600.dp

        BreathingAmbientBackdrop(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = when {
                currentRoute == Routes.FOCUS_MODE -> WindowInsets(0, 0, 0, 0)
                showTopLevelNav && !useNavRail -> WindowInsets.statusBars
                else -> WindowInsets.safeDrawing
            },
            bottomBar = {
                if (showTopLevelNav && !useNavRail) {
                    FrostedGlassNavBar(
                        items = navItems.map { item ->
                            FrostedNavItem(
                                route = item.route,
                                label = item.label,
                                selectedIcon = item.selectedIcon,
                                unselectedIcon = item.unselectedIcon,
                                testTag = item.testTag
                            )
                        },
                        currentRoute = currentRoute,
                        onSelectRoute = { route ->
                            navController.navigate(route) {
                                popUpTo(Routes.HOME) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useNavRail) {
                    NavigationRail(
                        containerColor = SurfaceWhite,
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(item.route) {
                                            popUpTo(Routes.HOME) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = DeepEmerald,
                                    selectedTextColor = DeepEmerald,
                                    indicatorColor = EmeraldLightBg,
                                    unselectedIconColor = InkSecondary,
                                    unselectedTextColor = InkSecondary
                                ),
                                modifier = Modifier.testTag("${item.testTag}_rail")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    enterTransition = {
                        fadeIn(animationSpec = tween(280, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.94f, animationSpec = tween(320, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(
                                initialOffsetX = { fullWidth -> (fullWidth * 0.10f).toInt() },
                                animationSpec = tween(320, easing = FastOutSlowInEasing)
                            )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                            scaleOut(targetScale = 0.97f, animationSpec = tween(240, easing = FastOutSlowInEasing)) +
                            slideOutHorizontally(
                                targetOffsetX = { fullWidth -> -(fullWidth * 0.06f).toInt() },
                                animationSpec = tween(260, easing = FastOutSlowInEasing)
                            )
                    },
                    popEnterTransition = {
                        fadeIn(animationSpec = tween(260, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.96f, animationSpec = tween(300, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(
                                initialOffsetX = { fullWidth -> -(fullWidth * 0.08f).toInt() },
                                animationSpec = tween(300, easing = FastOutSlowInEasing)
                            )
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                            scaleOut(targetScale = 0.94f, animationSpec = tween(260, easing = FastOutSlowInEasing)) +
                            slideOutHorizontally(
                                targetOffsetX = { fullWidth -> (fullWidth * 0.10f).toInt() },
                                animationSpec = tween(260, easing = FastOutSlowInEasing)
                            )
                    }
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            settings = settings,
                            alarms = alarms,
                            activeFiveHourLocks = activeFiveHourLocks,
                            blockedApps = blockedApps,
                            protectionEvents = protectionEvents,
                            permissions = permissions,
                            exams = examCountdowns,
                            batchedNotifications = batchedNotifications,
                            userDisplayName = currentUser.displayName,
                            userEmail = currentUser.email,
                            isAdmin = isAdmin,
                            isProOrAdmin = hasProAccess,
                            themeMode = themeMode,
                            onSelectThemeMode = onSelectThemeMode,
                            onOpenAlarm = { navController.navigate(Routes.ALARM) },
                            onOpenProtection = { navController.navigate(Routes.PROTECTION) },
                            onOpenAppBlock = { navController.navigate(Routes.APP_BLOCK) },
                            onOpenFocusMode = { navController.navigate(Routes.FOCUS_MODE) },
                            onOpenPrayerSilence = { navController.navigate(Routes.PRAYER_SILENCE) },
                            onOpenStudyLock = { navController.navigate(Routes.STUDY_LOCK) },
                            onOpenSoldier = { navController.navigate(Routes.SOLDIER) },
                            onOpenNightCurfew = { navController.navigate(Routes.NIGHT_CURFEW) },
                            onOpenYouTubeStudy = { navController.navigate(Routes.YOUTUBE_STUDY) },
                            onOpenParentalControl = { navController.navigate(Routes.PARENTAL_CONTROL) },
                            onOpenCampusControl = { navController.navigate(Routes.CAMPUS_CONTROL) },
                            onOpenHopeCenter = { navController.navigate(Routes.HOPE_CENTER) },
                            onOpenUnstoppableSoul = { navController.navigate(Routes.UNSTOPPABLE_SOUL) },
                            onOpenActivationGuide = { navController.navigate(Routes.ACTIVATION_GUIDE) },
                            onOpenWeeklyReport = { navController.navigate(Routes.WEEKLY_REPORT) },
                            onOpenOfflineShield = { navController.navigate(Routes.OFFLINE_SHIELD) },
                            onOpenSacredTools = { navController.navigate(Routes.SACRED_TOOLS) },
                            onOpenMindfulLoop = { navController.navigate(Routes.MINDFUL_LOOP) },
                            onOpenApicDashboard = { navController.navigate(Routes.APIC_DASHBOARD) },
                            onOpenApHifHub = { navController.navigate(Routes.AP_HIF_HUB) },
                            onOpenVisualShield = { navController.navigate(Routes.VISUAL_SHIELD) },
                            onOpenOmniShieldXdr = { navController.navigate(Routes.OMNISHIELD_XDR) },
                            onOpenExamOs = { navController.navigate(Routes.EXAM_OS) },
                            onOpenSentinelShieldPro = { navController.navigate(Routes.SENTINEL_SHIELD_PRO) },
                            onClearBatchedNotifications = viewModel::clearBatchedNotifications,
                            onDismissFocusDigest = viewModel::dismissFocusDigest,
                            onOpenUsageReport = {
                                navController.navigate(Routes.USAGE_REPORT) {
                                    popUpTo(Routes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenSchedule = {
                                navController.navigate(Routes.SCHEDULE) {
                                    popUpTo(Routes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenSettings = {
                                navController.navigate(Routes.SETTINGS) {
                                    popUpTo(Routes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenAdminPanel = { navController.navigate(Routes.ADMIN_PANEL) },
                            onSignOut = onSignOut,
                            onDismissNotice = viewModel::dismissGlobalNotice
                        )
                    }

                    val navigateHomeFromTab = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }

                    composable(Routes.USAGE_REPORT) {
                        if (settings.accountSuspended && !isAdmin) {
                            SuspendedAccountNotice(
                                language = settings.language,
                                onBack = navigateHomeFromTab
                            )
                        } else {
                            UsageReportScreen(
                                language = settings.language,
                                todayUsage = todayUsage,
                                weeklyTotals = weeklyTotals,
                                blockedRules = blockedApps,
                                permissions = permissions,
                                onRefresh = { viewModel.refreshSystemState() },
                                settings = settings,
                                protectionEvents = protectionEvents,
                                mathRecords = mathRecords,
                                batchedNotifications = batchedNotifications,
                                recentUsageLogs = recentUsageLogs
                            )
                        }
                    }

                    composable(Routes.SCHEDULE) {
                        if (settings.accountSuspended && !isAdmin) {
                            SuspendedAccountNotice(
                                language = settings.language,
                                onBack = navigateHomeFromTab
                            )
                        } else {
                            ScheduleScreen(
                                language = settings.language,
                                installedApps = installedApps,
                                blockedRules = blockedApps,
                                onSaveSchedule = viewModel::setScheduleRule,
                                onDeleteSchedule = viewModel::removeScheduleRule,
                                recurringSchedules = settings.parsedRecurringSchedules(),
                                onSaveRecurringSchedule = viewModel::saveRecurringSchedule,
                                onToggleRecurringSchedule = viewModel::toggleRecurringSchedule,
                                onDeleteRecurringSchedule = viewModel::deleteRecurringSchedule
                            )
                        }
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            permissions = permissions,
                            syncState = syncState,
                            userDisplayName = currentUser.displayName,
                            userEmail = currentUser.email,
                            isAdmin = isAdmin,
                            themeMode = themeMode,
                            onSelectThemeMode = onSelectThemeMode,
                            onSelectLanguage = viewModel::setLanguage,
                            onOpenAdminPanel = { navController.navigate(Routes.ADMIN_PANEL) },
                            onOpenActivationGuide = { navController.navigate(Routes.ACTIVATION_GUIDE) },
                            onSignOut = onSignOut,
                            onToggleVisualDetection = { enabled ->
                                if (!(settings.accountSuspended && !isAdmin)) {
                                    viewModel.setVisualDetectionEnabled(enabled)
                                }
                            },
                            onRefreshPermissions = viewModel::refreshSystemState
                        )
                    }

                    composable(Routes.ADMIN_PANEL) {
                        if (isAdmin && adminViewModel != null) {
                            val adminUiState by adminViewModel.dashboardState.collectAsStateWithLifecycle()
                            val adminBusy by adminViewModel.isBusy.collectAsStateWithLifecycle()
                            val adminStatusMsg by adminViewModel.statusMessage.collectAsStateWithLifecycle()
                            CompositionLocalProvider(
                                LocalLayoutDirection provides LayoutDirection.Ltr,
                                LocalAppLanguage provides "en",
                                LocalAppStrings provides Phase1LanguagePacks.English,
                                LocalIsAppRtl provides false
                            ) {
                                AdminDashboardScreen(
                                    language = "en",
                                    adminEmail = currentUser.email ?: AdminConfig.ADMIN_EMAIL,
                                    uiState = adminUiState,
                                    isBusy = adminBusy,
                                    statusMessage = adminStatusMsg,
                                    onDismissStatus = adminViewModel::clearStatusMessage,
                                    onUpdateUserEntitlement = adminViewModel::updateUserEntitlement,
                                    onPublishNotice = adminViewModel::publishGlobalNotice,
                                    onAddGlobalRule = adminViewModel::addGlobalBlockedItem,
                                    onRemoveGlobalRule = adminViewModel::removeGlobalBlockedItem,
                                    onSaveMotivation = adminViewModel::saveMotivationCampaign,
                                    onToggleMotivationActive = adminViewModel::toggleMotivationActive,
                                    onDeleteMotivation = adminViewModel::deleteMotivation,
                                    onSaveRemoteConfig = adminViewModel::saveRemoteSystemConfig,
                                    onUpdateSupportTicket = adminViewModel::updateSupportTicket,
                                    onDeleteSupportTicket = adminViewModel::deleteSupportTicket,
                                    onOpenParentalControl = { navController.navigate(Routes.PARENTAL_CONTROL) },
                                    onOpenCampusControl = { navController.navigate(Routes.CAMPUS_CONTROL) },
                                    onOpenApHifHub = { navController.navigate(Routes.AP_HIF_HUB) },
                                    onOpenUnstoppableSoulAdmin = { navController.navigate(Routes.UNSTOPPABLE_SOUL_ADMIN) },
                                    onRecordQaException = adminViewModel::recordQaException,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        } else {
                            LaunchedEffect(Unit) {
                                navController.popBackStack()
                            }
                        }
                    }

                    composable(Routes.ALARM) {
                        if (settings.accountSuspended && !isAdmin) {
                            SuspendedAccountNotice(
                                language = settings.language,
                                onBack = { navController.popBackStack() }
                            )
                        } else {
                            AlarmScreen(
                                language = settings.language,
                                alarms = alarms,
                                permissions = permissions,
                                onSaveAlarm = viewModel::saveAlarm,
                                onToggleAlarm = viewModel::toggleAlarm,
                                onDeleteAlarm = viewModel::deleteAlarm,
                                onTestRing = viewModel::triggerTestAlarm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(Routes.PROTECTION) {
                        if (settings.accountSuspended && !isAdmin) {
                            SuspendedAccountNotice(
                                language = settings.language,
                                onBack = { navController.popBackStack() }
                            )
                        } else {
                            ProtectionScreen(
                                settings = settings,
                                ayahs = ayahs,
                                activeFiveHourLocks = activeFiveHourLocks,
                                recentEvents = protectionEvents,
                                customFilterRules = customFilterRules,
                                permissions = permissions,
                                syncState = syncState,
                                installedApps = installedApps,
                                blockedRules = blockedApps,
                                initialSection = null,
                                onToggleProtection = viewModel::setProtectionEnabled,
                                onToggleBlockAllAdultWebsites = viewModel::setBlockAllAdultWebsites,
                                onToggleVisualDetection = viewModel::setVisualDetectionEnabled,
                                onToggleBlur = viewModel::setAdultBlurEnabled,
                                onToggleAntiTamper = viewModel::setAntiTamperEnabled,
                                onToggleReelsBlock = viewModel::setReelsBlockEnabled,
                                onToggleReelsPlatform = viewModel::setReelsPlatformEnabled,
                                onToggleCustomFiveHourLock = viewModel::setCustomFilterFiveHourLock,
                                onActivateStrictMode = viewModel::activateStrictMode,
                                onLockFeatureDuration = viewModel::lockFeatureForDuration,
                                onSetWebsiteFilterMode = viewModel::setWebsiteFilterMode,
                                onSetAllowedWebsite = viewModel::setAllowedWebsite,
                                onToggleWebCategory = viewModel::setBlockedWebCategory,
                                onAddCustomFilterRule = viewModel::addCustomFilterRule,
                                onToggleCustomFilterRule = viewModel::toggleCustomFilterRule,
                                onDeleteCustomFilterRule = viewModel::deleteCustomFilterRule,
                                onToggleAlwaysBlock = viewModel::toggleAlwaysBlock,
                                onSetTempBlock = viewModel::setTemporaryBlock,
                                onStartFocusSession = { d, l, pkgs -> viewModel.startFocusSession(d, l, pkgs, false) },
                                onStopFocusSession = viewModel::stopFocusSession,
                                onRefreshPermissions = viewModel::refreshSystemState,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(Routes.NIGHT_CURFEW) {
                        if (settings.accountSuspended && !isAdmin) {
                            SuspendedAccountNotice(
                                language = settings.language,
                                onBack = { navController.popBackStack() }
                            )
                        } else {
                            NightCurfewScreen(
                                settings = settings,
                                permissions = permissions,
                                onUpdateCurfew = viewModel::updateNightCurfewConfig,
                                onLockFeatureDuration = viewModel::lockFeatureForDuration,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(Routes.YOUTUBE_STUDY) {
                        if (settings.accountSuspended && !isAdmin) {
                            SuspendedAccountNotice(
                                language = settings.language,
                                onBack = { navController.popBackStack() }
                            )
                        } else {
                            YouTubeStudyScreen(
                                settings = settings,
                                permissions = permissions,
                                onUpdateConfig = viewModel::updateYouTubeStudyConfig,
                                onSetAllowedChannel = viewModel::setYouTubeAllowedChannel,
                                onLockFeatureDuration = viewModel::lockFeatureForDuration,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(Routes.APP_BLOCK) {
                        if (settings.accountSuspended && !isAdmin) {
                            SuspendedAccountNotice(
                                language = settings.language,
                                onBack = { navController.popBackStack() }
                            )
                        } else {
                            ProtectionScreen(
                                settings = settings,
                                ayahs = ayahs,
                                activeFiveHourLocks = activeFiveHourLocks,
                                recentEvents = protectionEvents,
                                customFilterRules = customFilterRules,
                                permissions = permissions,
                                syncState = syncState,
                                installedApps = installedApps,
                                blockedRules = blockedApps,
                                initialSection = "app_block",
                                onToggleProtection = viewModel::setProtectionEnabled,
                                onToggleBlockAllAdultWebsites = viewModel::setBlockAllAdultWebsites,
                                onToggleVisualDetection = viewModel::setVisualDetectionEnabled,
                                onToggleBlur = viewModel::setAdultBlurEnabled,
                                onToggleAntiTamper = viewModel::setAntiTamperEnabled,
                                onToggleReelsBlock = viewModel::setReelsBlockEnabled,
                                onToggleReelsPlatform = viewModel::setReelsPlatformEnabled,
                                onToggleCustomFiveHourLock = viewModel::setCustomFilterFiveHourLock,
                                onActivateStrictMode = viewModel::activateStrictMode,
                                onLockFeatureDuration = viewModel::lockFeatureForDuration,
                                onSetWebsiteFilterMode = viewModel::setWebsiteFilterMode,
                                onSetAllowedWebsite = viewModel::setAllowedWebsite,
                                onToggleWebCategory = viewModel::setBlockedWebCategory,
                                onAddCustomFilterRule = viewModel::addCustomFilterRule,
                                onToggleCustomFilterRule = viewModel::toggleCustomFilterRule,
                                onDeleteCustomFilterRule = viewModel::deleteCustomFilterRule,
                                onToggleAlwaysBlock = viewModel::toggleAlwaysBlock,
                                onSetTempBlock = viewModel::setTemporaryBlock,
                                onStartFocusSession = { d, l, pkgs -> viewModel.startFocusSession(d, l, pkgs, false) },
                                onStopFocusSession = viewModel::stopFocusSession,
                                onRefreshPermissions = viewModel::refreshSystemState,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(Routes.FOCUS_MODE) {
                        if (settings.accountSuspended && !isAdmin) {
                            SuspendedAccountNotice(
                                language = settings.language,
                                onBack = { navController.popBackStack() }
                            )
                        } else {
                            FocusSanctuaryScreen(
                                settings = settings,
                                onStartFocusSession = viewModel::startFocusSession,
                                onStopFocusSession = viewModel::stopFocusSession,
                                onSaveCustomImagePath = viewModel::setFocusCustomImagePath,
                                onSaveCustomAudio = viewModel::setFocusCustomAudio,
                                onSaveCustomNote = viewModel::setFocusCustomNote,
                                onToggleFocusLock = viewModel::setFocusLockEnabled,
                                onSavePomodoroConfig = viewModel::setFocusPomodoroConfig,
                                onDismissAntiCheatWarning = viewModel::clearFocusAntiCheatWarning,
                                onEnsureMaskedCodename = viewModel::ensureFocusMaskedCodename,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(Routes.PRAYER_SILENCE) {
                        if (settings.accountSuspended && !isAdmin) {
                            SuspendedAccountNotice(
                                language = settings.language,
                                onBack = { navController.popBackStack() }
                            )
                        } else {
                            PrayerSilenceScreen(
                                settings = settings,
                                schedule = soldierSchedule,
                                permissions = permissions,
                                onTogglePrayerSilence = viewModel::setPrayerSilenceEnabled,
                                onToggleWaqtSilence = viewModel::setPrayerSilenceWaqtEnabled,
                                onSetGlobalDuration = viewModel::setPrayerSilenceDurationMinutes,
                                onUpdateWaqtOffsets = viewModel::setPrayerSilenceWaqtOffsets,
                                onSelectMadhab = viewModel::updateSoldierMadhab,
                                onSelectMethod = viewModel::updateSoldierMethod,
                                onSelectWorldCity = viewModel::selectSoldierWorldCity,
                                onSaveCustomCity = viewModel::saveSoldierCustomCity,
                                onAutoDetectLocation = viewModel::autoDetectSoldierLocation,
                                onSyncFullYear = { viewModel.ensureSoldierAnnualSchedule(forceApiRefresh = true) },
                                onLockFeatureDuration = viewModel::lockFeatureForDuration,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(Routes.STUDY_LOCK) {
                        if (settings.accountSuspended && !isAdmin) {
                            SuspendedAccountNotice(
                                language = settings.language,
                                onBack = { navController.popBackStack() }
                            )
                        } else {
                            StudyLockScreen(
                                settings = settings,
                                installedApps = installedApps,
                                permissions = permissions,
                                onUpdateConfig = viewModel::updateStudyLockConfig,
                                onLockStudyPlan = viewModel::lockStudyPlan,
                                onToggleCommApp = viewModel::toggleAllowedCommunicationApp,
                                onOpenFocusMode = { navController.navigate(Routes.FOCUS_MODE) },
                                exams = examCountdowns,
                                soundscapeState = soundscapeState,
                                onAddExam = viewModel::addExamCountdown,
                                onDeleteExam = viewModel::deleteExamCountdown,
                                onSelectSoundscape = viewModel::selectSoundscape,
                                onSoundscapeVolumeChange = viewModel::setSoundscapeVolume,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(Routes.SOLDIER) {
                        if (settings.accountSuspended && !isAdmin) {
                            SuspendedAccountNotice(
                                language = settings.language,
                                onBack = { navController.popBackStack() }
                            )
                        } else {
                            SoldierScreen(
                                settings = settings,
                                schedule = soldierSchedule,
                                isSyncing = soldierSyncing,
                                syncMessage = soldierSyncMessage,
                                permissions = permissions,
                                onToggleEnabled = viewModel::toggleSoldierEnabled,
                                onSelectMadhab = viewModel::updateSoldierMadhab,
                                onSelectMethod = viewModel::updateSoldierMethod,
                                onSelectWorldCity = viewModel::selectSoldierWorldCity,
                                onSaveCustomCity = viewModel::saveSoldierCustomCity,
                                onAutoDetectLocation = viewModel::autoDetectSoldierLocation,
                                onSyncFullYear = { viewModel.ensureSoldierAnnualSchedule(forceApiRefresh = true) },
                                onPrayerQrScanned = viewModel::markSoldierPrayerScanned,
                                onDismissSyncMessage = viewModel::clearSoldierSyncMessage,
                                onActivateStrictLock = viewModel::activateSoldierStrictLock,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(Routes.PARENTAL_CONTROL) {
                        if (settings.accountSuspended && !isAdmin) {
                            SuspendedAccountNotice(
                                language = settings.language,
                                onBack = { navController.popBackStack() }
                            )
                        } else {
                            ParentalControlScreen(
                                settings = settings,
                                uiState = parentalUiState,
                                onSelectParentMode = parentalViewModel::selectRoleAsParent,
                                onActivateChildMode = parentalViewModel::activateChildMode,
                                onPairChildByCode = parentalViewModel::pairChildWithCode,
                                onSelectChild = parentalViewModel::selectChild,
                                onPushParentPolicy = parentalViewModel::pushParentPolicy,
                                onUnlinkChild = parentalViewModel::unlinkChild,
                                onSwitchBackFromParent = parentalViewModel::switchBackFromParentMode,
                                onVerifyChildPin = parentalViewModel::verifyChildPinAndUnlock,
                                onLockChildSession = parentalViewModel::lockChildSessionAgain,
                                onRegeneratePairingCode = parentalViewModel::regenerateChildPairingCode,
                                onUpdateLocalChildPolicy = parentalViewModel::updateLocalChildPolicy,
                                onExitChildModeWithPin = parentalViewModel::exitChildModeWithPinVerification,
                                onSyncChildTelemetryNow = parentalViewModel::publishOrSyncChildTelemetry,
                                onClearMessages = parentalViewModel::clearMessages,
                                onBack = { navController.popBackStack() },
                                blockedApps = blockedApps,
                                onToggleReelsPlatform = viewModel::setReelsPlatformEnabled,
                                onToggleAppAlwaysBlock = viewModel::toggleAlwaysBlock,
                                onToggleWebCategory = viewModel::setBlockedWebCategory,
                                onGenerateEmergencyCodes = viewModel::generateEmergencyCodes,
                                onRedeemEmergencyCode = viewModel::redeemEmergencyCode
                            )
                        }
                    }

                    composable(Routes.CAMPUS_CONTROL) {
                        if (settings.accountSuspended && !isAdmin) {
                            SuspendedAccountNotice(
                                language = settings.language,
                                onBack = { navController.popBackStack() }
                            )
                        } else {
                            CampusControlScreen(
                                settings = settings,
                                uiState = campusUiState,
                                onCreateInstitution = campusViewModel::createInstitution,
                                onLookupCode = campusViewModel::lookupCampusCode,
                                onJoinAsTeacher = campusViewModel::joinAsTeacher,
                                onEnrollAsStudent = campusViewModel::enrollAsStudent,
                                onActivateExistingStaff = campusViewModel::activateExistingStaffInstitution,
                                onSetExamLock = campusViewModel::setExamLock,
                                onSyncStaffAccess = campusViewModel::syncStaffAccess,
                                onUpdatePolicy = campusViewModel::updateGlobalPolicy,
                                onCreateClass = campusViewModel::createClass,
                                onToggleClassExamLock = campusViewModel::toggleClassExamLock,
                                onDeleteClass = campusViewModel::deleteClass,
                                onToggleStudentPause = campusViewModel::toggleStudentPause,
                                onRemoveStudent = campusViewModel::removeStudent,
                                onBroadcastNotice = campusViewModel::broadcastNotice,
                                onDeleteNotice = campusViewModel::deleteNotice,
                                onSubmitException = campusViewModel::submitExceptionRequest,
                                onReviewException = campusViewModel::reviewException,
                                onSyncTelemetry = campusViewModel::publishOrSyncStudentTelemetry,
                                onLeaveCampusMode = campusViewModel::leaveOrExitCampusRole,
                                onClearMessages = campusViewModel::clearMessages,
                                onOpenRoute = { target ->
                                    val allowed = com.example.campus.CampusControlRegistry.ALL_MODULES.any { it.route == target }
                                    if (allowed) navController.navigate(target)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(Routes.HOPE_CENTER) {
                        HopeCenterScreen(
                            language = settings.language,
                            hopePrefs = hopePrefs,
                            motivations = activeMotivations,
                            onBack = { navController.popBackStack() },
                            onOpenCheckIn = { showEmotionalCheckIn = true },
                            onOpenMotivation = { mot -> manualMotivationToShow = mot },
                            onToggleSaveMotivation = { id ->
                                hopeScope.launch {
                                    val wasSaved = id in hopePrefs.savedMotivationIds
                                    hopeStore.toggleSaved(id)
                                    if (!wasSaved) activeMotivationsRepo.incrementMotivationMetric(id, "savedCount")
                                }
                            },
                            onToggleListenLater = { id ->
                                hopeScope.launch { hopeStore.toggleListenLater(id) }
                            },
                            onCalmSessionCompleted = {
                                hopeScope.launch { hopeStore.incrementCalmSessions() }
                            },
                            onStartChallenge = { days, goal ->
                                hopeScope.launch { hopeStore.startComebackChallenge(days, goal) }
                            },
                            onToggleChallengeDay = { day ->
                                hopeScope.launch { hopeStore.toggleChallengeDay(day) }
                            },
                            onResetChallenge = {
                                hopeScope.launch { hopeStore.resetComebackChallenge() }
                            },
                            onAddSmallWin = { title ->
                                hopeScope.launch { hopeStore.addSmallWin(title) }
                            },
                            onDeleteSmallWin = { id ->
                                hopeScope.launch { hopeStore.deleteSmallWin(id) }
                            },
                            onAddJournalEntry = { mood, note ->
                                hopeScope.launch { hopeStore.addJournalEntry(mood, note) }
                            },
                            onDeleteJournalEntry = { id ->
                                hopeScope.launch { hopeStore.deleteJournalEntry(id) }
                            },
                            onAddFutureLetter = { title, msg, targetMillis ->
                                hopeScope.launch { hopeStore.addFutureSelfLetter(title, msg, targetMillis) }
                            },
                            onDeleteFutureLetter = { id ->
                                hopeScope.launch { hopeStore.deleteFutureSelfLetter(id) }
                            },
                            onAddTrustedContact = { name, rel, phone ->
                                hopeScope.launch { hopeStore.addTrustedContact(name, rel, phone) }
                            },
                            onDeleteTrustedContact = { id ->
                                hopeScope.launch { hopeStore.deleteTrustedContact(id) }
                            },
                            onSetAutoDownload = { enabled ->
                                hopeScope.launch { hopeStore.setAutoDownload(enabled) }
                            },
                            onSetCheckInEnabled = { enabled ->
                                hopeScope.launch { hopeStore.setCheckInEnabled(enabled) }
                            },
                            onSetDisplayMode = { mode ->
                                hopeScope.launch { hopeStore.setDisplayMode(mode) }
                            },
                            onSubmitSupportTicket = { category, subject, message, onDone ->
                                hopeScope.launch {
                                    val res = activeMotivationsRepo.submitSupportTicket(
                                        userName = currentUser.displayName?.takeIf { it.isNotBlank() } ?: "SOLDIER User",
                                        userEmail = currentUser.email.orEmpty(),
                                        category = category,
                                        subject = subject,
                                        message = message
                                    )
                                    onDone(res)
                                }
                            }
                        )
                    }

                    composable(Routes.ACTIVATION_GUIDE) {
                        ActivationGuideScreen(
                            permissions = permissions,
                            isFirstTimeFlow = false,
                            onRefreshPermissions = viewModel::refreshSystemState,
                            onFinishSetup = {
                                viewModel.completeActivationGuide()
                                navController.popBackStack()
                            },
                            onSkipSetup = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.WEEKLY_REPORT) {
                        WeeklyReportScreen(
                            settings = settings,
                            protectionEvents = protectionEvents,
                            mathRecords = mathRecords,
                            batchedNotifications = batchedNotifications,
                            exams = examCountdowns,
                            recentUsageLogs = recentUsageLogs,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.OFFLINE_SHIELD) {
                        OfflineShieldScreen(
                            settings = settings,
                            onSetLocalVpnEnabled = viewModel::setLocalVpnEnabled,
                            onSetLocalVpnBlockGambling = viewModel::setLocalVpnBlockGambling,
                            onUpdateDetoxVeil = viewModel::updateDetoxVeilConfig,
                            onSetPostureGuardEnabled = viewModel::setPostureGuardEnabled,
                            onSetBreathingFrictionEnabled = viewModel::setBreathingFrictionEnabled,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.SACRED_TOOLS) {
                        SacredToolsScreen(
                            settings = settings,
                            soundscapeState = soundscapeState,
                            onIncrementTasbih = viewModel::incrementTasbih,
                            onResetTasbih = viewModel::resetTasbih,
                            onSetTasbihTarget = viewModel::setTasbihTarget,
                            onUpdateKhatamProgress = viewModel::updateKhatamProgress,
                            onUpdateSabbathConfig = viewModel::updateSabbathConfig,
                            onToggleSingingBowlAmbient = { viewModel.selectSoundscape(SoundscapePreset.SINGING_BOWL) },
                            onStrikeBowl = { viewModel.strikeSingingBowl(0.75f) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.MINDFUL_LOOP) {
                        MindfulLoopScreen(
                            settings = settings,
                            onSetEnabled = viewModel::setMindfulLoopEnabled,
                            onUpdateConfig = viewModel::updateMindfulLoopConfig,
                            onStartCooldownNow = viewModel::startMindfulCooldownNow,
                            onClearCooldownNow = viewModel::clearMindfulCooldownNow,
                            onResetStats = viewModel::resetMindfulLoopStats,
                            onOpenFocusMode = {
                                navController.navigate(Routes.FOCUS_MODE) {
                                    launchSingleTop = true
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.APIC_DASHBOARD) {
                        ApicDashboardScreen(
                            snapshots = apicSnapshots,
                            interventions = apicInterventions,
                            onRefreshEvaluation = viewModel::refreshApicEvaluation,
                            onClearApicData = viewModel::clearApicLocalData,
                            onOpenFocusMode = {
                                navController.navigate(Routes.FOCUS_MODE) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenMindfulLoop = {
                                navController.navigate(Routes.MINDFUL_LOOP) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenApHifHub = {
                                navController.navigate(Routes.AP_HIF_HUB) {
                                    launchSingleTop = true
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.AP_HIF_HUB) {
                        ApHifDashboardScreen(
                            samples = hifEnergySamples,
                            sessions = hifIntentSessions,
                            feedbackEvents = hifFeedbackEvents,
                            onRefreshEvaluation = viewModel::refreshApHifEvaluation,
                            onDeclareIntent = viewModel::declareHifIntent,
                            onOverrideIntent = viewModel::overrideHifIntent,
                            onCompleteIntent = viewModel::completeHifIntent,
                            onClearIntent = viewModel::clearHifIntent,
                            onSelfReportFocus = viewModel::updateHifSelfReport,
                            onUpdateScenario = viewModel::updateHifScenario,
                            onRecordFeedback = viewModel::recordHifFeedback,
                            onResetLocalData = viewModel::resetHifLocalData,
                            onOpenFocusMode = {
                                navController.navigate(Routes.FOCUS_MODE) {
                                    launchSingleTop = true
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.VISUAL_SHIELD) {
                        com.example.ui.screens.VisualShieldScreen(
                            config = settings.visualShieldConfig,
                            permissions = permissions,
                            onSaveConfig = viewModel::saveVisualShieldConfig,
                            onOpenSafeBrowser = { navController.navigate(Routes.SAFE_BROWSER) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.SAFE_BROWSER) {
                        com.example.ui.screens.SafeBrowserScreen(
                            config = settings.visualShieldConfig,
                            customBlockedDomains = settings.globalBlockedDomains + settings.expandedBlockedCategoryDomains,
                            onSiteBlocked = {
                                viewModel.recordVisualShieldCounter(sitesBlockedDelta = 1)
                            },
                            onToxicSearchBlocked = {
                                viewModel.recordVisualShieldCounter(toxicSearchesDelta = 1)
                            },
                            onVisualBlurApplied = {
                                viewModel.recordVisualShieldCounter(visualsBlurredDelta = 1)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.OMNISHIELD_XDR) {
                        val targetSec = (settings.studyDailyTargetMinutes.coerceAtLeast(1) * 60).toFloat()
                        val focusProg = (settings.todayStudySeconds.toFloat() / targetSec).coerceIn(0f, 1f)
                        com.example.ui.screens.OmniShieldXdrScreen(
                            dailyFocusProgress = focusProg,
                            customBlockedDomains = settings.globalBlockedDomains + settings.expandedBlockedCategoryDomains,
                            onOpenFocusMode = { navController.navigate(Routes.FOCUS_MODE) },
                            onOpenStudyLock = { navController.navigate(Routes.STUDY_LOCK) },
                            onOpenProtection = { navController.navigate(Routes.PROTECTION) },
                            onOpenAppBlock = { navController.navigate(Routes.APP_BLOCK) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.EXAM_OS) {
                        com.example.examos.ui.ExamOsRoute(
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.SENTINEL_SHIELD_PRO) {
                        com.example.sentinel.ui.SentinelShieldProScreen(
                            customBlockedDomains = settings.globalBlockedDomains + settings.expandedBlockedCategoryDomains,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.UNSTOPPABLE_SOUL) {
                        val soulCtx = LocalContext.current
                        val soulVm: com.example.soul.SoulViewModel = viewModel(
                            key = "soul_${currentUser.uid}",
                            factory = viewModelFactory {
                                initializer {
                                    com.example.soul.SoulViewModel.create(
                                        context = soulCtx,
                                        userId = currentUser.uid,
                                        isAdmin = isAdmin
                                    )
                                }
                            }
                        )
                        val soulState by soulVm.uiState.collectAsStateWithLifecycle()
                        com.example.soul.ui.UnstoppableSoulScreen(
                            language = settings.language,
                            isAdmin = isAdmin,
                            uiState = soulState,
                            onToggleLesson = soulVm::toggleLessonComplete,
                            onSaveReflection = soulVm::saveReflectionNote,
                            onSubmitScholarApplication = { payload, onDone ->
                                soulVm.submitScholarApplication(
                                    name = payload.name,
                                    title = payload.title,
                                    credentials = payload.credentials,
                                    bio = payload.bio,
                                    countryCode = payload.countryCode,
                                    countryName = payload.countryName,
                                    division = payload.division,
                                    district = payload.district,
                                    upazila = payload.upazila,
                                    unionName = payload.unionName,
                                    address = payload.address,
                                    phoneNumber = payload.phoneNumber,
                                    whatsappNumber = payload.whatsappNumber,
                                    publicContactConsent = payload.publicContactConsent,
                                    languages = payload.languages,
                                    domains = payload.domains,
                                    modes = payload.modes,
                                    availability = payload.availability,
                                    contactHint = payload.contactHint,
                                    assignedUid = "",
                                    verifyImmediatelyAsAdmin = false,
                                    onDone = onDone
                                )
                            },
                            onDismissStatus = soulVm::clearStatus,
                            onOpenAdminPanel = {
                                if (isAdmin) navController.navigate(Routes.UNSTOPPABLE_SOUL_ADMIN)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.UNSTOPPABLE_SOUL_ADMIN) {
                        if (isAdmin) {
                            val soulCtx = LocalContext.current
                            val soulVm: com.example.soul.SoulViewModel = viewModel(
                                key = "soul_${currentUser.uid}",
                                factory = viewModelFactory {
                                    initializer {
                                        com.example.soul.SoulViewModel.create(
                                            context = soulCtx,
                                            userId = currentUser.uid,
                                            isAdmin = true
                                        )
                                    }
                                }
                            )
                            val soulState by soulVm.uiState.collectAsStateWithLifecycle()
                            com.example.soul.ui.UnstoppableSoulAdminScreen(
                                uiState = soulState,
                                onCreateVerifiedScholar = { payload, onDone ->
                                    soulVm.submitScholarApplication(
                                        name = payload.name,
                                        title = payload.title,
                                        credentials = payload.credentials,
                                        bio = payload.bio,
                                        countryCode = payload.countryCode,
                                        countryName = payload.countryName,
                                        division = payload.division,
                                        district = payload.district,
                                        upazila = payload.upazila,
                                        unionName = payload.unionName,
                                        address = payload.address,
                                        phoneNumber = payload.phoneNumber,
                                        whatsappNumber = payload.whatsappNumber,
                                        publicContactConsent = payload.publicContactConsent,
                                        languages = payload.languages,
                                        domains = payload.domains,
                                        modes = payload.modes,
                                        availability = payload.availability,
                                        contactHint = payload.contactHint,
                                        assignedUid = "",
                                        verifyImmediatelyAsAdmin = true,
                                        onDone = onDone
                                    )
                                },
                                onEditScholar = { scholarId, payload, onDone ->
                                    soulVm.adminUpdateScholarDetails(
                                        scholarId = scholarId,
                                        name = payload.name,
                                        title = payload.title,
                                        credentials = payload.credentials,
                                        bio = payload.bio,
                                        countryCode = payload.countryCode,
                                        countryName = payload.countryName,
                                        division = payload.division,
                                        district = payload.district,
                                        upazila = payload.upazila,
                                        unionName = payload.unionName,
                                        address = payload.address,
                                        phoneNumber = payload.phoneNumber,
                                        whatsappNumber = payload.whatsappNumber,
                                        publicContactConsent = payload.publicContactConsent,
                                        languages = payload.languages,
                                        domains = payload.domains,
                                        modes = payload.modes,
                                        availability = payload.availability,
                                        contactHint = payload.contactHint,
                                        assignedUid = "",
                                        onDone = onDone
                                    )
                                },
                                onUpdateScholarStatus = soulVm::adminUpdateScholarStatus,
                                onDeleteScholar = soulVm::adminDeleteScholar,
                                onSaveCourse = { payload, onDone ->
                                    soulVm.adminSaveCourse(
                                        existingCourseId = payload.existingCourseId,
                                        domain = payload.domain,
                                        titleEn = payload.titleEn,
                                        titleBn = payload.titleBn,
                                        summaryEn = payload.summaryEn,
                                        summaryBn = payload.summaryBn,
                                        level = payload.level,
                                        estimatedMinutes = payload.estimatedMinutes,
                                        youtubeUrl = payload.youtubeUrl,
                                        lessons = payload.lessons,
                                        active = payload.active,
                                        onDone = onDone
                                    )
                                },
                                onToggleCourseActive = soulVm::adminToggleCourseActive,
                                onDeleteCourse = soulVm::adminDeleteCourse,
                                onSaveLiveClass = { payload, onDone ->
                                    soulVm.adminSaveLiveClass(
                                        existingClassId = payload.existingClassId,
                                        domain = payload.domain,
                                        titleEn = payload.titleEn,
                                        titleBn = payload.titleBn,
                                        descriptionEn = payload.descriptionEn,
                                        descriptionBn = payload.descriptionBn,
                                        instructorName = payload.instructorName,
                                        scholarId = payload.scholarId,
                                        scheduledAtMillis = payload.scheduledAtMillis,
                                        durationMinutes = payload.durationMinutes,
                                        status = payload.status,
                                        joinUrl = payload.joinUrl,
                                        replayYoutubeUrl = payload.replayYoutubeUrl,
                                        active = payload.active,
                                        onDone = onDone
                                    )
                                },
                                onUpdateLiveClassStatus = soulVm::adminUpdateLiveClassStatus,
                                onDeleteLiveClass = soulVm::adminDeleteLiveClass,
                                onDismissStatus = soulVm::clearStatus,
                                onBack = { navController.popBackStack() }
                            )
                        } else {
                            LaunchedEffect(Unit) {
                                navController.popBackStack()
                            }
                        }
                    }
                }
            }
                }
            }
        }
        }
        if (showEmotionalCheckIn) {
            EmotionalCheckInOverlay(
                language = settings.language,
                onSelectMood = { mood ->
                    showEmotionalCheckIn = false
                    hopeScope.launch { hopeStore.recordEmotionalCheckIn(mood.code) }
                    val matched = activeMotivations.firstOrNull {
                        it.active && it.category.equals(mood.matchedCategory, ignoreCase = true)
                    }
                    manualMotivationToShow = matched ?: com.example.data.remote.MotivationDoc(
                        id = "mood_${mood.code}",
                        title = if (settings.language.startsWith("bn", true)) mood.labelBn else mood.labelEn,
                        message = if (settings.language.startsWith("bn", true)) mood.encouragementBn else mood.encouragementEn,
                        sourceRef = "SOLDIER • Hope & Support",
                        category = mood.matchedCategory,
                        requireViewSeconds = 0,
                        speakMessageAloud = true,
                        requireConsentPlay = true
                    )
                },
                onDismiss = { showEmotionalCheckIn = false }
            )
        } else if (manualMotivationToShow != null) {
            manualMotivationToShow?.let { mot ->
            LaunchedEffect(mot.id) {
                if (!mot.id.startsWith("mood_") && viewedMetricSentIds.add(mot.id)) {
                    activeMotivationsRepo.incrementMotivationMetric(mot.id, "viewCount")
                }
            }
            MotivationPopupOverlay(
                motivation = mot,
                isPreview = false,
                forceFloating = hopePrefs.interventionDisplayMode == "FLOATING",
                isSaved = mot.id in hopePrefs.savedMotivationIds,
                isListenLater = mot.id in hopePrefs.listenLaterIds,
                onToggleSave = if (!mot.id.startsWith("mood_")) {
                    {
                        hopeScope.launch {
                            val wasSaved = mot.id in hopePrefs.savedMotivationIds
                            hopeStore.toggleSaved(mot.id)
                            if (!wasSaved) activeMotivationsRepo.incrementMotivationMetric(mot.id, "savedCount")
                        }
                    }
                } else null,
                onListenLater = if (!mot.id.startsWith("mood_")) {
                    { hopeScope.launch { hopeStore.toggleListenLater(mot.id) } }
                } else null,
                onMediaStarted = if (!mot.id.startsWith("mood_")) {
                    { hopeScope.launch { activeMotivationsRepo.incrementMotivationMetric(mot.id, "listenCount") } }
                } else null,
                onDismiss = {
                    if (!mot.id.startsWith("mood_")) {
                        hopeScope.launch { activeMotivationsRepo.incrementMotivationMetric(mot.id, "dismissCount") }
                    }
                    manualMotivationToShow = null
                }
            )
            }
        } else if (settings.onboardingCompleted && !isAdmin && hopePrefs.interventionDisplayMode != "OFF") {
            val todayPrefix = remember {
                java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
            }
            val nowMs = System.currentTimeMillis()
            val nextMotivation = remember(
                activeMotivations,
                settings.religion,
                settings.countryCode,
                settings.language,
                settings.dismissedMotivationIds,
                hopePrefs.dailyDisplayCounts,
                uid
            ) {
                activeMotivations.firstOrNull { mot ->
                    val shownToday = hopePrefs.dailyDisplayCounts["$todayPrefix|${mot.id}"] ?: 0
                    mot.id.isNotBlank() &&
                        mot.id !in settings.dismissedMotivationIds &&
                        mot.isEligibleNow(
                            nowMillis = nowMs,
                            userReligionCode = settings.religion,
                            userCountryCode = settings.countryCode,
                            userLanguage = settings.language,
                            userId = uid,
                            activeTrigger = "ANY",
                            displayedTodayCount = shownToday
                        )
                }
            }
            if (nextMotivation != null) {
                LaunchedEffect(nextMotivation.id) {
                    if (viewedMetricSentIds.add(nextMotivation.id)) {
                        activeMotivationsRepo.incrementMotivationMetric(nextMotivation.id, "viewCount")
                    }
                }
                MotivationPopupOverlay(
                    motivation = nextMotivation,
                    isPreview = false,
                    forceFloating = hopePrefs.interventionDisplayMode == "FLOATING",
                    isSaved = nextMotivation.id in hopePrefs.savedMotivationIds,
                    isListenLater = nextMotivation.id in hopePrefs.listenLaterIds,
                    onToggleSave = {
                        hopeScope.launch {
                            val wasSaved = nextMotivation.id in hopePrefs.savedMotivationIds
                            hopeStore.toggleSaved(nextMotivation.id)
                            if (!wasSaved) activeMotivationsRepo.incrementMotivationMetric(nextMotivation.id, "savedCount")
                        }
                    },
                    onListenLater = {
                        hopeScope.launch {
                            hopeStore.toggleListenLater(nextMotivation.id)
                            hopeStore.recordMotivationDisplayedToday(nextMotivation.id)
                            viewModel.markMotivationDismissed(nextMotivation.id)
                        }
                    },
                    onMediaStarted = {
                        hopeScope.launch { activeMotivationsRepo.incrementMotivationMetric(nextMotivation.id, "listenCount") }
                    },
                    onDismiss = {
                        hopeScope.launch {
                            hopeStore.recordMotivationDisplayedToday(nextMotivation.id)
                            activeMotivationsRepo.incrementMotivationMetric(nextMotivation.id, "dismissCount")
                        }
                        viewModel.markMotivationDismissed(nextMotivation.id)
                    }
                )
            }
        }
    }
}
}

@Composable
private fun SuspendedAccountNotice(
    language: String,
    onBack: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Surface(
            shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
            color = SurfaceSoft,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                com.example.ui.theme.AlertRed.copy(alpha = 0.45f)
            )
        ) {
            androidx.compose.foundation.layout.Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Account Access Suspended",
                    style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                    color = com.example.ui.theme.AlertRed
                )
                Text(
                    text = "Your account access has been temporarily suspended by the administrator. Please contact support.",
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
                if (onBack != null) {
                    androidx.compose.material3.OutlinedButton(onClick = onBack) {
                        Text("Go Back")
                    }
                }
            }
        }
    }
}
