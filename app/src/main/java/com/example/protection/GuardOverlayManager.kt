package com.example.protection

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import com.example.MainActivity
import com.example.data.local.AppReligion
import com.example.data.local.QuranAyahEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Renders an immediate system-level TYPE_APPLICATION_OVERLAY shield directly on display.
 * - MODE_ADULT_BLUR: Instantly veils sensitive content with zero mandatory wait.
 * - All other shield modes (including Safe Web explicit content, Uninstall Lock, Study, Curfew,
 *   Short-Video Guard, and SOLDIER): Enforces a calm 20-second mindful reflection timer.
 */
class GuardOverlayManager(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val overlayScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var currentOverlay: View? = null

    @Volatile
    private var activeMode: String? = null

    @Volatile
    private var exitUnlocked: Boolean = false

    private var overlayJobs = mutableListOf<Job>()

    fun canShowOverlay(): Boolean = Settings.canDrawOverlays(context)
    fun hasActiveOverlay(): Boolean = currentOverlay != null
    fun isMandatoryLockActive(): Boolean = currentOverlay != null && !exitUnlocked

    fun showShieldOverlay(
        mode: String,
        appName: String,
        unlockAtMillis: Long,
        ayah: QuranAyahEntity,
        reason: String,
        religion: AppReligion = AppReligion.ISLAM,
        onGoHome: () -> Unit,
        onOpenApp: (() -> Unit)? = null,
        onOverlayFailed: (() -> Unit)? = null
    ): Boolean {
        if (!canShowOverlay()) return false
        val wm = context.getSystemService(WindowManager::class.java) ?: return false

        val renderBlock = Runnable {
            if (currentOverlay != null && !exitUnlocked) {
                return@Runnable
            }
            if (currentOverlay != null && activeMode == mode) {
                return@Runnable
            }

            removeOverlayOnMain(wm)

            val isExplicitShield = mode == GuardLockActivity.MODE_EXPLICIT_SHIELD ||
                mode == GuardLockActivity.MODE_PORN_SURAH
            val isBlurMode = mode == GuardLockActivity.MODE_ADULT_BLUR
            val isStudyLockMode = mode == GuardLockActivity.MODE_STUDY_LOCK
            val isSoldierLockMode = mode == GuardLockActivity.MODE_SOLDIER_PRAYER
            val isNightCurfewMode = mode == GuardLockActivity.MODE_NIGHT_CURFEW
            val isYouTubeStudyMode = mode == GuardLockActivity.MODE_YOUTUBE_DISTRACTION
            val isParentalLockMode = mode == GuardLockActivity.MODE_PARENTAL_LOCK
            val faithPassage = FaithContentEngine.passageForSeed(religion.name, System.currentTimeMillis() + ayah.id)
            exitUnlocked = isBlurMode
            activeMode = mode

            val accentHex = when (mode) {
                GuardLockActivity.MODE_ANTI_REMOVAL -> "#DC2626"
                GuardLockActivity.MODE_PARENTAL_LOCK -> "#DC2626"
                GuardLockActivity.MODE_SOLDIER_PRAYER -> "#DC2626"
                GuardLockActivity.MODE_ADULT_BLUR -> "#04523A"
                GuardLockActivity.MODE_STUDY_LOCK -> "#04523A"
                GuardLockActivity.MODE_NIGHT_CURFEW -> "#04523A"
                GuardLockActivity.MODE_YOUTUBE_DISTRACTION -> "#04523A"
                GuardLockActivity.MODE_REELS_BLOCK -> "#D97706"
                GuardLockActivity.MODE_EXPLICIT_SHIELD,
                GuardLockActivity.MODE_PORN_SURAH,
                GuardLockActivity.MODE_FIVE_HOUR -> "#04523A"
                GuardLockActivity.MODE_CUSTOM_FILTER -> "#04523A"
                else -> "#D97706"
            }
            val accentColor = Color.parseColor(accentHex)
            val softBgHex = when (mode) {
                GuardLockActivity.MODE_ANTI_REMOVAL,
                GuardLockActivity.MODE_PARENTAL_LOCK,
                GuardLockActivity.MODE_SOLDIER_PRAYER -> "#FEF2F2"
                GuardLockActivity.MODE_REELS_BLOCK -> "#FEF3C7"
                else -> "#ECFDF5"
            }

            fun dp(v: Int): Int = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                v.toFloat(),
                context.resources.displayMetrics
            ).toInt()

            val lockHintView = TextView(context).apply {
                text = if (isBlurMode) {
                    "Content veiled by Privacy Shield — return safely anytime."
                } else {
                    "Calm 20-second reflection timer active to protect your focus."
                }
                setTextColor(Color.parseColor(if (isBlurMode) "#04523A" else "#92400E"))
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(8), dp(12), dp(8))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(if (isBlurMode) "#ECFDF5" else "#FFFBEB"))
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), Color.parseColor(if (isBlurMode) "#A7F3D0" else "#FDE68A"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(14) }
            }

            // Intercept hardware/gesture Back key while reflection lock is active
            val rootHost = object : FrameLayout(context) {
                override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                    if (event.keyCode == KeyEvent.KEYCODE_BACK || event.keyCode == KeyEvent.KEYCODE_ESCAPE) {
                        if (!exitUnlocked) {
                            if (event.action == KeyEvent.ACTION_UP) {
                                lockHintView.text = "Please wait — exit unlocks once the 20-second reflection completes."
                            }
                            return true
                        } else if (event.action == KeyEvent.ACTION_UP) {
                            dismiss()
                            onGoHome()
                            return true
                        }
                    }
                    return super.dispatchKeyEvent(event)
                }
            }.apply {
                setBackgroundColor(Color.parseColor(if (isBlurMode) "#E6FFFFFF" else "#FFFFFFFF"))
                isFocusable = true
                isFocusableInTouchMode = true
            }

            val rootScroll = ScrollView(context).apply {
                isFillViewport = true
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            }

            val container = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(22), dp(48), dp(22), dp(36))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    setOnApplyWindowInsetsListener { v, insets ->
                        val bars = insets.getInsets(
                            WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                        )
                        v.setPadding(
                            dp(22) + bars.left,
                            maxOf(dp(28), bars.top + dp(16)),
                            dp(22) + bars.right,
                            maxOf(dp(28), bars.bottom + dp(16))
                        )
                        insets
                    }
                }
            }

            // Executive Status Pill
            val badge = TextView(context).apply {
                text = when {
                    isExplicitShield -> "SAFE WEB SHIELD • 20s RESET"
                    mode == GuardLockActivity.MODE_ADULT_BLUR -> "PRIVACY VEIL ACTIVE"
                    mode == GuardLockActivity.MODE_STUDY_LOCK -> "STUDY LOCK • 20s RESET"
                    mode == GuardLockActivity.MODE_SOLDIER_PRAYER -> "SOLDIER PRAYER LOCK"
                    mode == GuardLockActivity.MODE_NIGHT_CURFEW -> "NIGHT CURFEW • ESSENTIAL ONLY"
                    mode == GuardLockActivity.MODE_YOUTUBE_DISTRACTION -> "YOUTUBE STUDY MODE"
                    mode == GuardLockActivity.MODE_REELS_BLOCK -> "SHORT-VIDEO GUARD • 20s RESET"
                    mode == GuardLockActivity.MODE_ANTI_REMOVAL -> "UNINSTALL & SYSTEM LOCK"
                    mode == GuardLockActivity.MODE_PARENTAL_LOCK -> "FAMILY SHIELD • 20s RESET"
                    mode == GuardLockActivity.MODE_FIVE_HOUR -> "5-HOUR FOCUS SHIELD • 20s RESET"
                    mode == GuardLockActivity.MODE_CUSTOM_FILTER -> "DOMAIN GUARD • 20s RESET"
                    else -> "GUARD SHIELD • 20s RESET"
                }
                setTextColor(accentColor)
                textSize = 11.5f
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(14), dp(6), dp(14), dp(6))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(softBgHex))
                    cornerRadius = dp(20).toFloat()
                    setStroke(dp(1), accentColor)
                }
            }
            container.addView(badge)

            // Title
            val titleView = TextView(context).apply {
                text = when {
                    isExplicitShield -> "$appName — Safe Web Shield"
                    mode == GuardLockActivity.MODE_ADULT_BLUR -> "$appName — Privacy Veil Active"
                    mode == GuardLockActivity.MODE_STUDY_LOCK -> "$appName — Study Lock Active"
                    mode == GuardLockActivity.MODE_SOLDIER_PRAYER -> "$appName — Prayer Lock (SOLDIER)"
                    mode == GuardLockActivity.MODE_NIGHT_CURFEW -> "$appName — Night Curfew Active"
                    mode == GuardLockActivity.MODE_YOUTUBE_DISTRACTION -> "YouTube Study Mode Only"
                    mode == GuardLockActivity.MODE_REELS_BLOCK -> "$appName — Short-Video Paused"
                    mode == GuardLockActivity.MODE_ANTI_REMOVAL -> "System Action Protected"
                    mode == GuardLockActivity.MODE_PARENTAL_LOCK -> "$appName — Parent Lock Active"
                    mode == GuardLockActivity.MODE_FIVE_HOUR -> "$appName — 5-Hour Shield Active"
                    mode == GuardLockActivity.MODE_CUSTOM_FILTER -> "$appName — Domain Guarded"
                    else -> "$appName is Guarded"
                }
                setTextColor(Color.parseColor("#0F172A"))
                textSize = 22f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(0, dp(14), 0, dp(8))
            }
            container.addView(titleView)

            // Subtitle
            val subtitleView = TextView(context).apply {
                text = when {
                    isExplicitShield ->
                        "Safe Web Shield paused access on $appName for 5 hours. Take a calm 20-second pause."
                    mode == GuardLockActivity.MODE_ADULT_BLUR ->
                        "Sensitive content was veiled cleanly on $appName."
                    mode == GuardLockActivity.MODE_STUDY_LOCK ->
                        reason.ifBlank { "Complete your daily study target to unlock $appName." }
                    mode == GuardLockActivity.MODE_SOLDIER_PRAYER ->
                        reason.ifBlank { "Scan your Prayer QR to unlock apps until the next waqt. Phone, SMS & Camera stay open." }
                    mode == GuardLockActivity.MODE_NIGHT_CURFEW ->
                        reason.ifBlank { "Night Curfew is active. Only Phone, SMS & essential communication apps stay open." }
                    mode == GuardLockActivity.MODE_YOUTUBE_DISTRACTION ->
                        reason.ifBlank { "Shorts and non-study channels are paused during YouTube Study Mode." }
                    mode == GuardLockActivity.MODE_REELS_BLOCK ->
                        reason.ifBlank { "Short-video feeds are paused to protect your focus and attention." }
                    mode == GuardLockActivity.MODE_ANTI_REMOVAL ->
                        reason.ifBlank { "Uninstall Lock and Strict Lock keep your active protections secure." }
                    mode == GuardLockActivity.MODE_PARENTAL_LOCK ->
                        reason.ifBlank { "This app is restricted by Family Shield settings." }
                    mode == GuardLockActivity.MODE_FIVE_HOUR ->
                        "$appName is resting under a 5-hour focus cooldown."
                    mode == GuardLockActivity.MODE_CUSTOM_FILTER ->
                        "${reason.ifBlank { "Domain Guard rule matched" }} — access paused."
                    else -> reason.ifBlank { "$appName is paused by your active rule." }
                }
                setTextColor(Color.parseColor("#475569"))
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(14))
            }
            container.addView(subtitleView)
            container.addView(lockHintView)

            val homeBtn = Button(context)
            val appBtn = Button(context)

            fun applyLockedButtonAppearance(lockedLabel: String) {
                homeBtn.isEnabled = false
                homeBtn.alpha = 0.45f
                homeBtn.text = lockedLabel
                if (!isSoldierLockMode) {
                    appBtn.isEnabled = false
                    appBtn.alpha = 0.45f
                }
            }

            fun unlockButtons() {
                exitUnlocked = true
                lockHintView.text = "Reflection complete — you may return safely now."
                lockHintView.setTextColor(Color.parseColor("#04523A"))
                lockHintView.background = GradientDrawable().apply {
                    setColor(Color.parseColor("#ECFDF5"))
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), Color.parseColor("#6EE7B7"))
                }
                homeBtn.isEnabled = true
                homeBtn.alpha = 1.0f
                homeBtn.text = "Return Home"
                appBtn.isEnabled = true
                appBtn.alpha = 1.0f
            }

            if (isBlurMode) {
                homeBtn.isEnabled = true
                homeBtn.alpha = 1.0f
                homeBtn.text = "Return Home"
                appBtn.isEnabled = true
                appBtn.alpha = 1.0f
            } else {
                // Calm 20-second mindful reflection timer (replaces Surah An-Nur audio lock)
                val waitCard = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(dp(18), dp(16), dp(18), dp(16))
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#FFFFFF"))
                        cornerRadius = dp(20).toFloat()
                        setStroke(dp(1), Color.parseColor("#F59E0B"))
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(14) }
                }
                val waitTitle = TextView(context).apply {
                    text = "CALM REFLECTION RESET (20s)"
                    setTextColor(Color.parseColor("#B45309"))
                    textSize = 12.5f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                }
                val waitTimerText = TextView(context).apply {
                    text = String.format(Locale.US, "00:%02d", MANDATORY_WAIT_SECONDS)
                    setTextColor(Color.parseColor("#0F172A"))
                    textSize = 32f
                    typeface = Typeface.MONOSPACE
                    gravity = Gravity.CENTER
                    setPadding(0, dp(4), 0, dp(8))
                }
                val waitProgress = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
                    max = MANDATORY_WAIT_SECONDS
                    progress = 0
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(8)
                    )
                }
                waitCard.addView(waitTitle)
                waitCard.addView(waitTimerText)
                waitCard.addView(waitProgress)
                container.addView(waitCard)

                applyLockedButtonAppearance("Reset (${MANDATORY_WAIT_SECONDS}s)")

                val timerJob = overlayScope.launch {
                    for (rem in MANDATORY_WAIT_SECONDS downTo 1) {
                        waitTimerText.text = String.format(Locale.US, "00:%02d", rem)
                        waitProgress.progress = MANDATORY_WAIT_SECONDS - rem
                        applyLockedButtonAppearance("Reset (${rem}s)")
                        delay(1000L)
                    }
                    waitTimerText.text = "00:00"
                    waitProgress.progress = MANDATORY_WAIT_SECONDS
                    waitTitle.text = "REFLECTION COMPLETE"
                    waitTitle.setTextColor(Color.parseColor("#04523A"))
                    unlockButtons()
                }
                overlayJobs.add(timerJob)
            }

            if (unlockAtMillis > System.currentTimeMillis()) {
                val timerCard = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(18), dp(14), dp(18), dp(14))
                    background = GradientDrawable().apply {
                        setColor(Color.WHITE)
                        cornerRadius = dp(18).toFloat()
                        setStroke(dp(1), Color.parseColor("#A7F3D0"))
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(14) }
                }
                val timerLabel = TextView(context).apply {
                    text = if (isExplicitShield || mode == GuardLockActivity.MODE_FIVE_HOUR) {
                        "COOLDOWN REMAINING (5-HOUR SHIELD)"
                    } else {
                        "LOCK DURATION REMAINING"
                    }
                    setTextColor(Color.parseColor("#04523A"))
                    textSize = 11.5f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                }
                val timerText = TextView(context).apply {
                    setTextColor(Color.parseColor("#0F172A"))
                    textSize = 30f
                    typeface = Typeface.MONOSPACE
                    gravity = Gravity.CENTER
                    setPadding(0, dp(4), 0, 0)
                }
                timerCard.addView(timerLabel)
                timerCard.addView(timerText)
                container.addView(timerCard)

                val lockTickerJob = overlayScope.launch {
                    while (isActive) {
                        val remMs = (unlockAtMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                        val totalSec = remMs / 1000L
                        val h = totalSec / 3600L
                        val m = (totalSec % 3600L) / 60L
                        val s = totalSec % 60L
                        timerText.text = String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
                        if (remMs <= 0L) break
                        delay(1000L)
                    }
                }
                overlayJobs.add(lockTickerJob)
            }

            // Quiet Reflection Quote Card
            val reflectionCard = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(18), dp(18), dp(18), dp(18))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#F8FAFC"))
                    cornerRadius = dp(20).toFloat()
                    setStroke(dp(1), Color.parseColor("#E2E8F0"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(20) }
            }
            reflectionCard.addView(TextView(context).apply {
                text = "${religion.scriptureName.uppercase()} • ${faithPassage.category.uppercase()}"
                setTextColor(Color.parseColor("#04523A"))
                textSize = 11.5f
                typeface = Typeface.DEFAULT_BOLD
                setPadding(0, 0, 0, dp(8))
            })
            reflectionCard.addView(TextView(context).apply {
                text = "“${faithPassage.englishText}”"
                setTextColor(Color.parseColor("#0F172A"))
                textSize = 15.5f
                typeface = Typeface.DEFAULT_BOLD
                setLineSpacing(dp(4).toFloat(), 1.18f)
                setPadding(0, 0, 0, dp(10))
            })
            reflectionCard.addView(TextView(context).apply {
                text = faithPassage.reference
                setTextColor(Color.parseColor("#04523A"))
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.END
            })
            container.addView(reflectionCard)

            // Action Buttons Row
            val btnRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            homeBtn.apply {
                setTextColor(Color.WHITE)
                textSize = 13.5f
                typeface = Typeface.DEFAULT_BOLD
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#04523A"))
                    cornerRadius = dp(14).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(0, dp(52), 1f).apply {
                    marginEnd = dp(8)
                }
                setOnClickListener {
                    if (!exitUnlocked) return@setOnClickListener
                    dismiss()
                    onGoHome()
                }
            }

            appBtn.apply {
                text = when {
                    isSoldierLockMode -> "SCAN PRAYER QR"
                    isStudyLockMode -> "STUDY ROOM"
                    isNightCurfewMode -> "NIGHT CURFEW"
                    isYouTubeStudyMode -> "STUDY CHANNELS"
                    isParentalLockMode -> "FAMILY SHIELD"
                    else -> "OPEN SOLDIER"
                }
                setTextColor(Color.parseColor("#04523A"))
                textSize = 13.5f
                typeface = Typeface.DEFAULT_BOLD
                background = GradientDrawable().apply {
                    setColor(if (isSoldierLockMode) Color.parseColor("#ECFDF5") else Color.WHITE)
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), Color.parseColor(if (isSoldierLockMode) "#04523A" else "#CBD5E1"))
                }
                layoutParams = LinearLayout.LayoutParams(0, dp(52), 1f).apply {
                    marginStart = dp(8)
                }
                setOnClickListener {
                    if (!exitUnlocked && !isSoldierLockMode) return@setOnClickListener
                    dismiss()
                    onOpenApp?.invoke()
                    val i = Intent(context, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        when {
                            isSoldierLockMode -> putExtra(MainActivity.EXTRA_START_ROUTE, com.example.ui.Routes.SOLDIER)
                            isStudyLockMode -> putExtra(MainActivity.EXTRA_START_ROUTE, com.example.ui.Routes.STUDY_LOCK)
                            isNightCurfewMode -> putExtra(MainActivity.EXTRA_START_ROUTE, com.example.ui.Routes.NIGHT_CURFEW)
                            isYouTubeStudyMode -> putExtra(MainActivity.EXTRA_START_ROUTE, com.example.ui.Routes.YOUTUBE_STUDY)
                            isParentalLockMode -> putExtra(MainActivity.EXTRA_START_ROUTE, com.example.ui.Routes.PARENTAL_CONTROL)
                        }
                    }
                    context.startActivity(i)
                }
            }

            btnRow.addView(homeBtn)
            btnRow.addView(appBtn)
            container.addView(btnRow)

            rootScroll.addView(container)
            rootHost.addView(rootScroll)

            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            var windowFlags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            if (isBlurMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                windowFlags = windowFlags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                type,
                windowFlags,
                PixelFormat.TRANSLUCENT
            ).apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
                if (isBlurMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    blurBehindRadius = 64
                }
            }

            try {
                rootHost.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                    override fun onViewAttachedToWindow(v: View) = Unit
                    override fun onViewDetachedFromWindow(v: View) {
                        if (currentOverlay === rootHost) {
                            cancelAllOverlayJobs()
                            currentOverlay = null
                            activeMode = null
                            exitUnlocked = true
                        }
                    }
                })
                wm.addView(rootHost, params)
                currentOverlay = rootHost
                rootHost.requestFocus()
                rootHost.requestApplyInsets()
            } catch (_: Exception) {
                cancelAllOverlayJobs()
                currentOverlay = null
                activeMode = null
                exitUnlocked = true
                onOverlayFailed?.invoke()
            }
        }

        if (Looper.myLooper() == Looper.getMainLooper()) {
            renderBlock.run()
            return currentOverlay != null
        } else {
            mainHandler.post(renderBlock)
            return true
        }
    }

    private fun cancelAllOverlayJobs() {
        overlayJobs.forEach { it.cancel() }
        overlayJobs.clear()
    }

    private fun removeOverlayOnMain(
        wm: WindowManager? = context.getSystemService(WindowManager::class.java)
    ) {
        cancelAllOverlayJobs()
        val view = currentOverlay
        currentOverlay = null
        activeMode = null
        exitUnlocked = true
        if (view != null) {
            try {
                wm?.removeViewImmediate(view)
            } catch (_: Exception) {
            }
        }
    }

    @Volatile
    private var detoxVeilView: View? = null

    @Volatile
    private var postureBannerView: View? = null

    private var postureAutoDismissJob: Job? = null

    fun updateDetoxVeil(active: Boolean, intensity: Float = 0.45f) {
        val wm = context.getSystemService(WindowManager::class.java) ?: return
        val block = Runnable {
            if (!active || !canShowOverlay()) {
                detoxVeilView?.let { v ->
                    runCatching { wm.removeViewImmediate(v) }
                    detoxVeilView = null
                }
                return@Runnable
            }
            val alphaInt = (intensity.coerceIn(0.18f, 0.78f) * 255).toInt()
            val veilColor = Color.argb(alphaInt, 24, 28, 32)
            val existing = detoxVeilView
            if (existing != null) {
                existing.setBackgroundColor(veilColor)
                return@Runnable
            }
            val veil = View(context).apply {
                setBackgroundColor(veilColor)
            }
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
            val flags = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                type,
                flags,
                PixelFormat.TRANSLUCENT
            ).apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            runCatching {
                wm.addView(veil, params)
                detoxVeilView = veil
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) block.run() else mainHandler.post(block)
    }

    fun showPostureWarningBanner(message: String) {
        if (!canShowOverlay()) return
        val wm = context.getSystemService(WindowManager::class.java) ?: return
        val block = Runnable {
            postureBannerView?.let { v ->
                runCatching { wm.removeViewImmediate(v) }
                postureBannerView = null
            }
            postureAutoDismissJob?.cancel()

            fun dp(v: Int): Int = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                v.toFloat(),
                context.resources.displayMetrics
            ).toInt()

            val card = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(12), dp(16), dp(12))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#FFFFFF"))
                    cornerRadius = dp(18).toFloat()
                    setStroke(dp(1), Color.parseColor("#04523A"))
                }
                elevation = dp(6).toFloat()
            }
            val textCol = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            textCol.addView(TextView(context).apply {
                text = "POSTURE & EYE GUARD"
                setTextColor(Color.parseColor("#04523A"))
                textSize = 11f
                typeface = Typeface.DEFAULT_BOLD
            })
            textCol.addView(TextView(context).apply {
                text = message
                setTextColor(Color.parseColor("#0F172A"))
                textSize = 13f
            })
            val dismissBtn = TextView(context).apply {
                text = "OK"
                setTextColor(Color.parseColor("#04523A"))
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(12), dp(8), dp(8), dp(8))
                setOnClickListener {
                    postureBannerView?.let { v ->
                        runCatching { wm.removeViewImmediate(v) }
                        postureBannerView = null
                    }
                }
            }
            card.addView(textCol)
            card.addView(dismissBtn)

            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = dp(42)
            }
            runCatching {
                wm.addView(card, params)
                postureBannerView = card
                postureAutoDismissJob = overlayScope.launch {
                    delay(5500L)
                    postureBannerView?.let { v ->
                        runCatching { wm.removeViewImmediate(v) }
                        postureBannerView = null
                    }
                }
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) block.run() else mainHandler.post(block)
    }

    fun showBreathingFrictionOverlay(
        appName: String,
        onContinueAnyway: () -> Unit,
        onGoHome: () -> Unit
    ): Boolean {
        if (!canShowOverlay()) return false
        if (currentOverlay != null) return false
        val wm = context.getSystemService(WindowManager::class.java) ?: return false
        val renderBlock = Runnable {
            if (currentOverlay != null) return@Runnable
            removeOverlayOnMain(wm)
            exitUnlocked = true
            activeMode = "BREATH_FRICTION"

            fun dp(v: Int): Int = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                v.toFloat(),
                context.resources.displayMetrics
            ).toInt()

            val rootHost = object : FrameLayout(context) {
                override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                    if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                        dismiss()
                        onGoHome()
                        return true
                    }
                    return super.dispatchKeyEvent(event)
                }
            }.apply {
                setBackgroundColor(Color.parseColor("#F7FFFFFF"))
                isFocusableInTouchMode = true
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    setOnApplyWindowInsetsListener { v, insets ->
                        val sysBars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                        v.setPadding(sysBars.left, sysBars.top, sysBars.right, sysBars.bottom)
                        insets
                    }
                }
            }
            val container = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(24), dp(48), dp(24), dp(36))
            }
            container.addView(TextView(context).apply {
                text = "MINDFUL BREATHING PAUSE"
                setTextColor(Color.parseColor("#04523A"))
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            })
            container.addView(TextView(context).apply {
                text = "Before opening $appName"
                setTextColor(Color.parseColor("#0F172A"))
                textSize = 22f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(0, dp(10), 0, dp(6))
            })
            val phaseText = TextView(context).apply {
                text = "Inhale deeply (4s)"
                setTextColor(Color.parseColor("#04523A"))
                textSize = 20f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(0, dp(14), 0, dp(6))
            }
            val countText = TextView(context).apply {
                text = "10s"
                setTextColor(Color.parseColor("#0F172A"))
                textSize = 36f
                typeface = Typeface.MONOSPACE
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(12))
            }
            container.addView(phaseText)
            container.addView(countText)

            val continueBtn = Button(context).apply {
                text = "Wait 10s..."
                isEnabled = false
                alpha = 0.45f
                setTextColor(Color.parseColor("#04523A"))
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), Color.parseColor("#04523A"))
                }
                setOnClickListener {
                    dismiss()
                    onContinueAnyway()
                }
            }
            val homeBtn = Button(context).apply {
                text = "Stay Focused (Close $appName)"
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#04523A"))
                    cornerRadius = dp(14).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(52)
                ).apply { bottomMargin = dp(10) }
                setOnClickListener {
                    dismiss()
                    onGoHome()
                }
            }
            container.addView(homeBtn)
            container.addView(continueBtn, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(50)
            ))
            rootHost.addView(container, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ))

            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                type,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                PixelFormat.TRANSLUCENT
            ).apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }

            try {
                wm.addView(rootHost, params)
                currentOverlay = rootHost
                rootHost.requestFocus()
                rootHost.requestApplyInsets()
                val job = overlayScope.launch {
                    for (rem in 10 downTo 1) {
                        phaseText.text = when {
                            rem > 6 -> "Inhale slowly through your nose..."
                            rem > 2 -> "Hold calmly and observe the urge..."
                            else -> "Exhale gently and decide intentionally..."
                        }
                        countText.text = "${rem}s"
                        continueBtn.text = "Continue in ${rem}s"
                        delay(1000L)
                    }
                    phaseText.text = "Intention Check Complete"
                    countText.text = "0s"
                    continueBtn.text = "Open $appName Anyway"
                    continueBtn.isEnabled = true
                    continueBtn.alpha = 1.0f
                }
                overlayJobs.add(job)
            } catch (_: Exception) {
                cancelAllOverlayJobs()
                currentOverlay = null
                activeMode = null
                exitUnlocked = true
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            renderBlock.run()
            return currentOverlay != null
        } else {
            mainHandler.post(renderBlock)
            return true
        }
    }

    fun showMindfulLoopOverlay(
        appName: String,
        tierLevel: Int,
        tierLabelBn: String,
        riskScore: Int,
        pickups10m: Int,
        ghostChecks30m: Int,
        pauseSeconds: Int,
        cooldownMinutes: Int,
        dominantTriggerBn: String,
        onGoHome: () -> Unit,
        onIntentionSelected: (com.example.engine.MindfulLoopGuardEngine.UserIntention) -> Unit,
        onStartCooldown: (Int) -> Unit,
        onAllowBypass: (Int) -> Unit
    ): Boolean {
        if (!canShowOverlay()) return false
        if (currentOverlay != null) return false
        val wm = context.getSystemService(WindowManager::class.java) ?: return false
        val renderBlock = Runnable {
            if (currentOverlay != null) return@Runnable
            removeOverlayOnMain(wm)
            exitUnlocked = true
            activeMode = "MINDFUL_LOOP"

            fun dp(v: Int): Int = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                v.toFloat(),
                context.resources.displayMetrics
            ).toInt()

            val accentHex = when {
                tierLevel >= 4 -> "#B42318"
                tierLevel == 3 -> "#B54708"
                else -> "#04523A"
            }
            val accentColor = Color.parseColor(accentHex)
            val safePause = pauseSeconds.coerceIn(3, 25)

            val rootHost = object : FrameLayout(context) {
                override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                    if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                        dismiss()
                        onGoHome()
                        return true
                    }
                    return super.dispatchKeyEvent(event)
                }
            }.apply {
                setBackgroundColor(Color.parseColor("#F7F9F8"))
                isFocusableInTouchMode = true
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    setOnApplyWindowInsetsListener { v, insets ->
                        val sysBars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                        v.setPadding(sysBars.left, sysBars.top, sysBars.right, sysBars.bottom)
                        insets
                    }
                }
            }

            val container = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(24), dp(40), dp(24), dp(32))
            }

            container.addView(TextView(context).apply {
                text = "SMART IMPULSE CONTROL (SIC) • $tierLabelBn"
                setTextColor(accentColor)
                textSize = 11f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(dp(14), dp(6), dp(14), dp(6))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#EEF4F1"))
                    cornerRadius = dp(999).toFloat()
                    setStroke(dp(1), accentColor)
                }
            })

            container.addView(TextView(context).apply {
                text = "$riskScore / 100"
                setTextColor(accentColor)
                textSize = 42f
                typeface = Typeface.MONOSPACE
                gravity = Gravity.CENTER
                setPadding(0, dp(16), 0, dp(2))
            })

            container.addView(TextView(context).apply {
                text = "ফোন ব্যবহারের আগে একটু থামুন ($appName)"
                setTextColor(Color.parseColor("#0F172A"))
                textSize = 19f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(0, dp(2), 0, dp(6))
            })

            container.addView(TextView(context).apply {
                text = "গত ১০ মিনিটে $pickups10m বার আনলক • নোটিফিকেশন ছাড়া $ghostChecks30m বার চেক\nপ্রধান কারণ: $dominantTriggerBn"
                setTextColor(Color.parseColor("#475569"))
                textSize = 13f
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(14))
            })

            val countView = TextView(context).apply {
                text = "${safePause}s"
                setTextColor(Color.parseColor("#04523A"))
                textSize = 30f
                typeface = Typeface.MONOSPACE
                gravity = Gravity.CENTER
                setPadding(0, dp(4), 0, dp(14))
            }
            container.addView(countView)

            val homeBtn = Button(context).apply {
                text = "ফোন রেখে ফিরে যাও (Go Home)"
                setTextColor(Color.WHITE)
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#04523A"))
                    cornerRadius = dp(14).toFloat()
                }
                setOnClickListener {
                    dismiss()
                    onGoHome()
                }
            }
            container.addView(
                homeBtn,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(50)
                ).apply { bottomMargin = dp(10) }
            )

            val unlockedActions = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                visibility = View.GONE
            }

            if (tierLevel == 3) {
                unlockedActions.addView(TextView(context).apply {
                    text = "কেন এখন ফোন ব্যবহার করছেন? নির্বাচন করুন:"
                    setTextColor(Color.parseColor("#334155"))
                    textSize = 13f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setPadding(0, dp(6), 0, dp(8))
                })
                com.example.engine.MindfulLoopGuardEngine.UserIntention.entries.forEach { intent ->
                    val btn = Button(context).apply {
                        text = intent.labelBn
                        setTextColor(if (intent.allowSession) Color.parseColor("#04523A") else Color.parseColor("#B42318"))
                        textSize = 13f
                        typeface = Typeface.DEFAULT_BOLD
                        background = GradientDrawable().apply {
                            setColor(Color.WHITE)
                            cornerRadius = dp(12).toFloat()
                            setStroke(dp(1), if (intent.allowSession) Color.parseColor("#04523A") else Color.parseColor("#B42318"))
                        }
                        setOnClickListener {
                            dismiss()
                            onIntentionSelected(intent)
                        }
                    }
                    unlockedActions.addView(
                        btn,
                        LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            dp(48)
                        ).apply { bottomMargin = dp(8) }
                    )
                }
            } else if (tierLevel >= 4) {
                val cdBtn = Button(context).apply {
                    text = "$cooldownMinutes মিনিটের কুল-ডাউন শুরু করো"
                    setTextColor(Color.WHITE)
                    textSize = 13f
                    typeface = Typeface.DEFAULT_BOLD
                    background = GradientDrawable().apply {
                        setColor(accentColor)
                        cornerRadius = dp(12).toFloat()
                    }
                    setOnClickListener {
                        dismiss()
                        onStartCooldown(cooldownMinutes)
                    }
                }
                unlockedActions.addView(
                    cdBtn,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(48)
                    ).apply { bottomMargin = dp(8) }
                )
                val bypassBtn = Button(context).apply {
                    text = "জরুরি প্রয়োজনে ২ মিনিট ব্যবহার"
                    setTextColor(Color.parseColor("#475569"))
                    textSize = 12f
                    background = GradientDrawable().apply {
                        setColor(Color.WHITE)
                        cornerRadius = dp(12).toFloat()
                        setStroke(dp(1), Color.parseColor("#CBD5E1"))
                    }
                    setOnClickListener {
                        dismiss()
                        onAllowBypass(2)
                    }
                }
                unlockedActions.addView(
                    bypassBtn,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(48)
                    )
                )
            } else {
                val continueBtn = Button(context).apply {
                    text = "হ্যাঁ, জরুরি দরকার (৫ মিনিট)"
                    setTextColor(Color.parseColor("#04523A"))
                    textSize = 13f
                    typeface = Typeface.DEFAULT_BOLD
                    background = GradientDrawable().apply {
                        setColor(Color.WHITE)
                        cornerRadius = dp(12).toFloat()
                        setStroke(dp(1), Color.parseColor("#04523A"))
                    }
                    setOnClickListener {
                        dismiss()
                        onAllowBypass(5)
                    }
                }
                unlockedActions.addView(
                    continueBtn,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(48)
                    )
                )
            }

            container.addView(
                unlockedActions,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )

            rootHost.addView(
                container,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )

            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                PixelFormat.TRANSLUCENT
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }

            try {
                rootHost.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                    override fun onViewAttachedToWindow(v: View) = Unit
                    override fun onViewDetachedFromWindow(v: View) {
                        if (currentOverlay === rootHost) {
                            cancelAllOverlayJobs()
                            currentOverlay = null
                            activeMode = null
                            exitUnlocked = true
                        }
                    }
                })
                wm.addView(rootHost, lp)
                currentOverlay = rootHost
                rootHost.requestFocus()
                val job = overlayScope.launch {
                    for (rem in safePause downTo 1) {
                        countView.text = "${rem}s"
                        delay(1000L)
                    }
                    countView.text = "একটি দীর্ঘ শ্বাস নিন"
                    countView.textSize = 16f
                    unlockedActions.visibility = View.VISIBLE
                }
                overlayJobs.add(job)
            } catch (_: Exception) {
                cancelAllOverlayJobs()
                currentOverlay = null
                activeMode = null
                exitUnlocked = true
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            renderBlock.run()
            return currentOverlay != null
        } else {
            mainHandler.post(renderBlock)
            return true
        }
    }

    fun dismiss() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            removeOverlayOnMain()
        } else {
            mainHandler.post { removeOverlayOnMain() }
        }
    }

    fun destroyAll() {
        val block = Runnable {
            val wm = context.getSystemService(WindowManager::class.java)
            removeOverlayOnMain(wm)
            postureAutoDismissJob?.cancel()
            postureAutoDismissJob = null
            detoxVeilView?.let { v ->
                runCatching { wm?.removeViewImmediate(v) }
                detoxVeilView = null
            }
            postureBannerView?.let { v ->
                runCatching { wm?.removeViewImmediate(v) }
                postureBannerView = null
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block.run()
        } else {
            mainHandler.post(block)
        }
    }

    companion object {
        const val MANDATORY_WAIT_SECONDS = 20

        fun formatMediaDuration(ms: Long): String {
            val totalSec = (ms / 1000L).coerceAtLeast(0L)
            val mins = totalSec / 60L
            val secs = totalSec % 60L
            return String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }
}
