package com.example.alarm

import android.app.ActivityOptions
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.net.toUri
import com.example.HikmatixApp
import com.example.R
import com.example.audio.SoundscapeEngine
import com.example.data.local.GuardSettingsState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class AlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var audioTrack: AudioTrack? = null
    private var playbackJob: Job? = null
    private var volumeJob: Job? = null
    private var volumeLockJob: Job? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    private val isStopping = AtomicBoolean(false)
    private val startSequence = AtomicInteger(0)
    private val audioLock = Any()

    override fun onCreate() {
        super.onCreate()
        activeInstance = this
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_ALARM) {
            val verifiedDismiss = intent.getBooleanExtra(EXTRA_VERIFIED_DISMISS, false)
            val stopAlarmId = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
            if (verifiedDismiss) {
                WakeUpSessionGuard.markVerifiedDismissed(applicationContext, stopAlarmId)
                stopAndSilenceImmediately()
                return START_NOT_STICKY
            }
            if (WakeUpSessionGuard.isRecentlyDismissed(applicationContext, stopAlarmId)) {
                stopAndSilenceImmediately()
                return START_NOT_STICKY
            }
            serviceScope.launch(Dispatchers.IO) {
                val app = applicationContext as? HikmatixApp
                val active = app?.repository?.getSettingsSnapshot()?.isWakeUpVerificationActive() == true
                if (!active || WakeUpSessionGuard.isRecentlyDismissed(applicationContext, stopAlarmId)) {
                    launch(Dispatchers.Main) {
                        stopAndSilenceImmediately()
                    }
                }
            }
            return START_NOT_STICKY
        }

        val alarmId = intent?.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1) ?: -1
        val isTestRing = intent?.getBooleanExtra(EXTRA_TEST_RING, false) ?: false
        val isNewTrigger = intent?.getBooleanExtra(EXTRA_NEW_TRIGGER, false) ?: false
        val overrideSoundId = intent?.getStringExtra(EXTRA_SOUND_ID)
        val overrideCustomUri = intent?.getStringExtra(EXTRA_CUSTOM_AUDIO_URI)

        if (isNewTrigger) {
            WakeUpSessionGuard.markWakeUpActive(applicationContext, alarmId)
            isStopping.set(false)
        }

        val ringIntent = Intent(this, AlarmRingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_TEST_RING, isTestRing)
            putExtra(EXTRA_NEW_TRIGGER, isNewTrigger)
            if (overrideSoundId != null) putExtra(EXTRA_SOUND_ID, overrideSoundId)
            if (overrideCustomUri != null) putExtra(EXTRA_CUSTOM_AUDIO_URI, overrideCustomUri)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            9001,
            ringIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, HikmatixApp.CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_stat_hikmatix)
            .setContentTitle("Attar Prohori • Smart Alarm")
            .setContentText("Tap to open your Smart Alarm and dismiss.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .build()

        // Always promote first so startForegroundService contracts are respected even if we stop immediately.
        acquireAlarmWakeLock()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Exception) {
            runCatching { startForeground(NOTIFICATION_ID, notification) }
        }

        if (!isNewTrigger && (isStopping.get() || WakeUpSessionGuard.isRecentlyDismissed(applicationContext, alarmId))) {
            stopAndSilenceImmediately()
            return START_NOT_STICKY
        }

        val seq = startSequence.incrementAndGet()
        isStopping.set(false)

        serviceScope.launch(Dispatchers.IO) {
            val app = applicationContext as? HikmatixApp
            val snapshot = app?.repository?.getSettingsSnapshot()

            // If OS sticky-restarted with null intent, only ring when verification is genuinely still pending.
            if (intent == null && (snapshot?.isWakeUpVerificationActive() != true ||
                    WakeUpSessionGuard.isRecentlyDismissed(applicationContext, snapshot.pendingWakeUpAlarmId))
            ) {
                launch(Dispatchers.Main) { stopAndSilenceImmediately() }
                return@launch
            }

            if (isStopping.get() || startSequence.get() != seq ||
                (!isNewTrigger && WakeUpSessionGuard.isRecentlyDismissed(applicationContext, alarmId))
            ) {
                launch(Dispatchers.Main) { stopAndSilenceImmediately() }
                return@launch
            }

            val resolvedAlarmId = if (alarmId > 0) alarmId else (snapshot?.pendingWakeUpAlarmId ?: -1)
            val alarm = if (resolvedAlarmId > 0) app?.repository?.getAlarmById(resolvedAlarmId) else null
            val gradual = alarm?.gradualVolume ?: true
            val soundId = overrideSoundId
                ?: alarm?.soundId
                ?: snapshot?.pendingWakeUpSoundId?.takeIf { it.isNotBlank() }
                ?: AlarmSoundEngine.TONE_DAWN_CHIME
            val customUri = overrideCustomUri
                ?: alarm?.customAudioUri
                ?: snapshot?.pendingWakeUpCustomUri?.takeIf { it.isNotBlank() }

            val needMath = alarm?.requireMath ?: true
            val needQr = alarm?.requireQrScan ?: true
            val initialStage = when {
                needMath -> GuardSettingsState.WAKEUP_STAGE_MATH
                needQr -> GuardSettingsState.WAKEUP_STAGE_QR
                else -> GuardSettingsState.WAKEUP_STAGE_SIMPLE
            }
            val updatedNotifText = when {
                needMath && needQr -> "Solve Math & scan QR Poster to dismiss alarm."
                needMath -> "Solve Math challenge to dismiss alarm."
                needQr -> "Scan QR Poster to dismiss alarm."
                else -> "Tap to dismiss your Smart Alarm."
            }
            runCatching {
                val updatedNotif = NotificationCompat.Builder(this@AlarmService, HikmatixApp.CHANNEL_ALARM)
                    .setSmallIcon(R.drawable.ic_stat_hikmatix)
                    .setContentTitle("Attar Prohori • Smart Alarm")
                    .setContentText(updatedNotifText)
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setOngoing(true)
                    .setAutoCancel(false)
                    .setFullScreenIntent(fullScreenPendingIntent, true)
                    .setContentIntent(fullScreenPendingIntent)
                    .build()
                getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, updatedNotif)
            }

            if (intent != null && !isStopping.get() && startSequence.get() == seq &&
                (isNewTrigger || !WakeUpSessionGuard.isRecentlyDismissed(applicationContext, resolvedAlarmId))
            ) {
                app?.repository?.startWakeUpVerification(
                    alarmId = resolvedAlarmId,
                    isTestRing = isTestRing,
                    soundId = soundId,
                    customUri = customUri,
                    initialStage = initialStage
                )
            }

            if (alarm != null && alarm.isEnabled && !isTestRing) {
                AlarmScheduler.scheduleAlarm(this@AlarmService, alarm, minDelayMillis = 65_000L)
            }

            launch(Dispatchers.Main) {
                if (isStopping.get() || startSequence.get() != seq ||
                    (!isNewTrigger && WakeUpSessionGuard.isRecentlyDismissed(applicationContext, resolvedAlarmId))
                ) {
                    stopAndSilenceImmediately()
                    return@launch
                }
                SoundscapeEngine.stop()
                startAudioAndVibration(soundId, customUri, gradual, seq)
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

        return START_STICKY
    }

    private fun stopAndSilenceImmediately() {
        isStopping.set(true)
        startSequence.incrementAndGet()
        stopAlarmPlayback()
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        runCatching {
            getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        }
        runCatching { stopSelf() }
    }

    private fun startAudioAndVibration(
        soundId: String,
        customAudioUri: String?,
        gradualVolume: Boolean,
        seq: Int
    ) {
        stopAlarmPlayback()
        if (isStopping.get() || startSequence.get() != seq) return
        startAlarmVolumeLock(gradualVolume)

        val mediaUri: Uri? = when {
            soundId == AlarmSoundEngine.TONE_CUSTOM_AUDIO && !customAudioUri.isNullOrBlank() ->
                customAudioUri.toUri()
            soundId == AlarmSoundEngine.TONE_SYSTEM_DEFAULT ->
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            else -> null
        }

        var startedMediaPlayer = false
        if (mediaUri != null && !isStopping.get() && startSequence.get() == seq) {
            try {
                val player = MediaPlayer().apply {
                    setDataSource(this@AlarmService, mediaUri)
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(
                                if (soundId == AlarmSoundEngine.TONE_CUSTOM_AUDIO) {
                                    AudioAttributes.CONTENT_TYPE_MUSIC
                                } else {
                                    AudioAttributes.CONTENT_TYPE_SONIFICATION
                                }
                            )
                            .build()
                    )
                    isLooping = true
                    val startVol = if (gradualVolume) 0.15f else 1.0f
                    setVolume(startVol, startVol)
                    setOnErrorListener { _, _, _ ->
                        if (!isStopping.get() && startSequence.get() == seq) {
                            startSynthesizedToneLoop(AlarmSoundEngine.TONE_DAWN_CHIME, gradualVolume, seq)
                        }
                        true
                    }
                    prepare()
                }
                synchronized(audioLock) {
                    if (isStopping.get() || startSequence.get() != seq) {
                        runCatching { player.release() }
                        return
                    }
                    player.start()
                    mediaPlayer = player
                }
                startedMediaPlayer = true
                if (gradualVolume) {
                    volumeJob = serviceScope.launch {
                        for (step in 1..20) {
                            delay(1250L)
                            if (isStopping.get() || startSequence.get() != seq) break
                            val vol = (0.15f + 0.85f * (step / 20f)).coerceIn(0.15f, 1.0f)
                            val ok = synchronized(audioLock) {
                                runCatching {
                                    mediaPlayer?.setVolume(vol, vol)
                                    mediaPlayer != null
                                }.getOrDefault(false)
                            }
                            if (!ok) break
                        }
                    }
                }
            } catch (_: Exception) {
                synchronized(audioLock) {
                    runCatching { mediaPlayer?.release() }
                    mediaPlayer = null
                }
                startedMediaPlayer = false
            }
        }

        if (!startedMediaPlayer && !isStopping.get() && startSequence.get() == seq) {
            val resolvedTone = if (soundId == AlarmSoundEngine.TONE_SYSTEM_DEFAULT ||
                soundId == AlarmSoundEngine.TONE_CUSTOM_AUDIO
            ) {
                AlarmSoundEngine.TONE_DAWN_CHIME
            } else {
                soundId
            }
            startSynthesizedToneLoop(resolvedTone, gradualVolume, seq)
        }

        if (isStopping.get() || startSequence.get() != seq) return
        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(VIBRATOR_SERVICE) as? Vibrator
            }
            val pattern = longArrayOf(0, 550, 350)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        } catch (_: Exception) {
        }
    }

    private fun startSynthesizedToneLoop(toneId: String, gradualVolume: Boolean, seq: Int) {
        playbackJob?.cancel()
        playbackJob = serviceScope.launch(Dispatchers.IO) {
            if (isStopping.get() || startSequence.get() != seq) return@launch
            val pcm = AlarmSoundEngine.synthesizeToneLoopPcm(toneId)
            val track = AlarmSoundEngine.createAlarmAudioTrack(22050, pcm.size * 2) ?: return@launch
            synchronized(audioLock) {
                if (isStopping.get() || startSequence.get() != seq) {
                    runCatching { track.release() }
                    return@launch
                }
                audioTrack = track
            }
            try {
                val startVol = if (gradualVolume) 0.15f else 1.0f
                track.setVolume(startVol)
                track.play()
                var loopIndex = 0
                while (isActive && !isStopping.get() && startSequence.get() == seq) {
                    if (gradualVolume) {
                        val vol = (0.15f + 0.85f * (loopIndex / 10f)).coerceIn(0.15f, 1.0f)
                        track.setVolume(vol)
                    }
                    val written = track.write(pcm, 0, pcm.size)
                    if (written < 0) break
                    loopIndex++
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun acquireAlarmWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) return
            val pm = getSystemService(PowerManager::class.java)
            wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AttarProhori:AlarmServiceWakeLock")
                ?.apply { acquire(10 * 60_000L) }
        }
    }

    private fun releaseAlarmWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    private fun startAlarmVolumeLock(gradualVolume: Boolean) {
        val audioManager = getSystemService(AudioManager::class.java) ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val focusReq = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .build()
                audioFocusRequest = focusReq
                audioManager.requestAudioFocus(focusReq)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    null,
                    AudioManager.STREAM_ALARM,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE
                )
            }
        }

        volumeLockJob?.cancel()
        volumeLockJob = serviceScope.launch {
            val startedAt = System.currentTimeMillis()
            while (isActive && !isStopping.get()) {
                runCatching {
                    val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
                    val targetMin = if (gradualVolume) {
                        val progress = ((System.currentTimeMillis() - startedAt) / 15_000f).coerceIn(0f, 1f)
                        val scaled = (maxVol * (0.65f + 0.35f * progress)).toInt()
                        scaled.coerceIn(1, maxVol)
                    } else {
                        maxVol
                    }
                    audioManager.adjustStreamVolume(AudioManager.STREAM_ALARM, AudioManager.ADJUST_UNMUTE, 0)
                    val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
                    if (currentVol != targetMin) {
                        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, targetMin, 0)
                    }
                }
                delay(350L)
            }
        }
    }

    private fun stopAlarmPlayback() {
        volumeLockJob?.cancel()
        volumeLockJob = null
        volumeJob?.cancel()
        volumeJob = null
        playbackJob?.cancel()
        playbackJob = null
        runCatching {
            val audioManager = getSystemService(AudioManager::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { audioManager?.abandonAudioFocusRequest(it) }
            }
        }
        audioFocusRequest = null
        synchronized(audioLock) {
            audioTrack?.let { track ->
                runCatching { track.pause() }
                runCatching { track.flush() }
                runCatching { track.stop() }
                runCatching { track.release() }
            }
            audioTrack = null
            mediaPlayer?.let { mp ->
                runCatching { mp.setOnErrorListener(null) }
                runCatching { if (mp.isPlaying) mp.stop() }
                runCatching { mp.release() }
            }
            mediaPlayer = null
        }
        runCatching { vibrator?.cancel() }
        vibrator = null
        releaseAlarmWakeLock()
    }

    override fun onDestroy() {
        isStopping.set(true)
        if (activeInstance === this) {
            activeInstance = null
        }
        stopAlarmPlayback()
        runCatching {
            getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP_ALARM = "com.example.alarm.STOP_ALARM"
        const val EXTRA_VERIFIED_DISMISS = "extra_verified_dismiss"
        const val EXTRA_TEST_RING = "extra_test_ring"
        const val EXTRA_NEW_TRIGGER = "extra_new_trigger"
        const val EXTRA_SOUND_ID = "extra_sound_id"
        const val EXTRA_CUSTOM_AUDIO_URI = "extra_custom_audio_uri"
        private const val NOTIFICATION_ID = 4001

        @Volatile
        private var activeInstance: AlarmService? = null

        fun stopNow(context: Context) {
            activeInstance?.stopAndSilenceImmediately()
            runCatching { context.stopService(Intent(context, AlarmService::class.java)) }
            runCatching {
                context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
            }
        }
    }
}
