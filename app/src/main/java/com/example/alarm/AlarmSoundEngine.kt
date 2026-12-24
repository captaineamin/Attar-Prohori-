package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import androidx.core.net.toUri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class AlarmToneOption(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val descriptionEn: String
)

object AlarmSoundEngine {

    const val TONE_DAWN_CHIME = "dawn_chime"
    const val TONE_CLASSIC_PULSE = "classic_pulse"
    const val TONE_CRYSTAL_BELL = "crystal_bell"
    const val TONE_HARP_RISE = "harp_rise"
    const val TONE_DEEP_GONG = "deep_gong"
    const val TONE_TACTICAL_SIREN = "tactical_siren"
    const val TONE_SYSTEM_DEFAULT = "system_default"
    const val TONE_CUSTOM_AUDIO = "custom_audio"

    val allTones: List<AlarmToneOption> = listOf(
        AlarmToneOption(TONE_DAWN_CHIME, "Dawn Chime", "ভোরের সুর", "Warm harmonic major chord chimes"),
        AlarmToneOption(TONE_CLASSIC_PULSE, "Classic Digital Pulse", "ক্লাসিক ডিজিটাল", "Crisp dual-tone wake-up beep"),
        AlarmToneOption(TONE_CRYSTAL_BELL, "Crystal Bell", "ক্রিস্টাল বেল", "Clear high-clarity bell resonance"),
        AlarmToneOption(TONE_HARP_RISE, "Gentle Harp Rise", "সফট হার্প", "Ascending peaceful arpeggio"),
        AlarmToneOption(TONE_DEEP_GONG, "Deep Focus Gong", "গভীর গং", "Rich meditative bronze bell"),
        AlarmToneOption(TONE_TACTICAL_SIREN, "Tactical Wake Alert", "স্ট্রং অ্যালার্ট", "High-energy rhythmic wake alert"),
        AlarmToneOption(TONE_SYSTEM_DEFAULT, "Phone Default Alarm", "ফোনের ডিফল্ট", "Device system alarm ringtone")
    )

    fun getToneName(toneId: String, lang: String, customAudioName: String? = null): String {
        if (toneId == TONE_CUSTOM_AUDIO) {
            return customAudioName?.takeIf { it.isNotBlank() } ?: "Device Audio"
        }
        val tone = allTones.firstOrNull { it.id == toneId } ?: allTones.first()
        return tone.nameEn
    }

    fun resolveDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    val name = cursor.getString(idx)?.trim()
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "Device Audio"
    }

    private var previewJob: Job? = null
    private var previewTrack: AudioTrack? = null
    private var previewPlayer: MediaPlayer? = null
    private var onPreviewStoppedCallback: (() -> Unit)? = null

    fun stopPreview(notifyCallback: Boolean = true) {
        val cb = onPreviewStoppedCallback
        onPreviewStoppedCallback = null
        previewJob?.cancel()
        previewJob = null
        try {
            previewTrack?.stop()
            previewTrack?.release()
        } catch (_: Exception) {
        }
        previewTrack = null
        try {
            previewPlayer?.stop()
            previewPlayer?.release()
        } catch (_: Exception) {
        }
        previewPlayer = null
        if (notifyCallback && cb != null) {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                cb()
            } else {
                Handler(Looper.getMainLooper()).post { cb() }
            }
        }
    }

    fun playPreview(
        context: Context,
        toneId: String,
        scope: CoroutineScope,
        customAudioUri: String? = null,
        onFinished: () -> Unit = {}
    ) {
        stopPreview(notifyCallback = false)
        onPreviewStoppedCallback = onFinished

        val mediaUri: Uri? = when {
            toneId == TONE_CUSTOM_AUDIO && !customAudioUri.isNullOrBlank() -> customAudioUri.toUri()
            toneId == TONE_SYSTEM_DEFAULT ->
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            else -> null
        }

        if (mediaUri != null) {
            try {
                previewPlayer = MediaPlayer().apply {
                    setDataSource(context, mediaUri)
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(
                                if (toneId == TONE_CUSTOM_AUDIO) {
                                    AudioAttributes.CONTENT_TYPE_MUSIC
                                } else {
                                    AudioAttributes.CONTENT_TYPE_SONIFICATION
                                }
                            )
                            .build()
                    )
                    setOnCompletionListener { stopPreview() }
                    setOnErrorListener { _, _, _ ->
                        stopPreview()
                        true
                    }
                    prepare()
                    start()
                }
                previewJob = scope.launch {
                    delay(if (toneId == TONE_CUSTOM_AUDIO) 5000L else 3500L)
                    stopPreview()
                }
                return
            } catch (_: Exception) {
                try {
                    previewPlayer?.release()
                } catch (_: Exception) {
                }
                previewPlayer = null
                // Fall back to synthesized Dawn Chime if URI cannot be opened
            }
        }

        val resolvedTone = if (toneId == TONE_CUSTOM_AUDIO || toneId == TONE_SYSTEM_DEFAULT) {
            TONE_DAWN_CHIME
        } else {
            toneId
        }
        previewJob = scope.launch(Dispatchers.IO) {
            val pcm = synthesizeToneLoopPcm(resolvedTone)
            val sampleRate = 22050
            val track = createAlarmAudioTrack(sampleRate, pcm.size * 2) ?: run {
                stopPreview()
                return@launch
            }
            previewTrack = track
            try {
                track.setVolume(0.85f)
                track.play()
                track.write(pcm, 0, pcm.size)
                delay(2800L)
            } catch (_: Exception) {
            } finally {
                if (previewTrack === track) {
                    stopPreview()
                }
            }
        }
    }

    fun createAlarmAudioTrack(sampleRate: Int = 22050, bufferBytes: Int): AudioTrack? {
        return try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val size = maxOf(minBuf, bufferBytes)
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(size)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Generates a clean 2.4-second loopable 16-bit mono PCM buffer at 22050 Hz.
     */
    fun synthesizeToneLoopPcm(toneId: String): ShortArray {
        val sampleRate = 22050
        val durationSec = 2.4
        val totalSamples = (sampleRate * durationSec).toInt()
        val out = ShortArray(totalSamples)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val sample = when (toneId) {
                TONE_CLASSIC_PULSE -> {
                    // 4 crisp double beeps inside 2.4s
                    val cycle = t % 0.6
                    val active = (cycle < 0.12) || (cycle in 0.18..0.30)
                    if (active) {
                        val env = sin(PI * ((cycle % 0.18) / 0.12).coerceIn(0.0, 1.0))
                        (0.65 * sin(2 * PI * 880.0 * t) + 0.35 * sin(2 * PI * 1760.0 * t)) * env
                    } else 0.0
                }
                TONE_CRYSTAL_BELL -> {
                    val noteIdx = (t / 0.6).toInt()
                    val localT = t % 0.6
                    val freqs = doubleArrayOf(783.99, 987.77, 1174.66, 1567.98)
                    val f = freqs[noteIdx % freqs.size]
                    val decay = exp(-5.5 * localT)
                    val attack = (localT / 0.012).coerceAtMost(1.0)
                    (0.7 * sin(2 * PI * f * localT) + 0.3 * sin(2 * PI * (f * 2.0) * localT)) * decay * attack
                }
                TONE_HARP_RISE -> {
                    val step = (t / 0.4).toInt()
                    val localT = t % 0.4
                    val freqs = doubleArrayOf(523.25, 659.25, 783.99, 987.77, 1046.50, 783.99)
                    val f = freqs[step % freqs.size]
                    val decay = exp(-4.8 * localT)
                    val attack = (localT / 0.015).coerceAtMost(1.0)
                    (0.75 * sin(2 * PI * f * localT) + 0.25 * sin(2 * PI * (f * 1.5) * localT)) * decay * attack
                }
                TONE_DEEP_GONG -> {
                    val localT = t % 2.4
                    val decay = exp(-1.6 * localT)
                    val attack = (localT / 0.03).coerceAtMost(1.0)
                    (0.6 * sin(2 * PI * 220.0 * localT) +
                        0.28 * sin(2 * PI * 330.0 * localT) +
                        0.15 * sin(2 * PI * 440.0 * localT)) * decay * attack
                }
                TONE_TACTICAL_SIREN -> {
                    val cycle = t % 0.8
                    val f = if (cycle < 0.4) 740.0 + 420.0 * (cycle / 0.4) else 1160.0 - 420.0 * ((cycle - 0.4) / 0.4)
                    val gate = if ((t % 0.4) < 0.34) 1.0 else 0.15
                    (0.75 * sin(2 * PI * f * t) + 0.25 * sin(2 * PI * (f * 1.5) * t)) * gate
                }
                else -> {
                    // TONE_DAWN_CHIME (default): warm Cmaj9 chime pattern
                    val step = (t / 0.6).toInt()
                    val localT = t % 0.6
                    val freqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
                    val f = freqs[step % freqs.size]
                    val decay = exp(-3.8 * localT)
                    val attack = (localT / 0.02).coerceAtMost(1.0)
                    (0.65 * sin(2 * PI * f * localT) +
                        0.25 * sin(2 * PI * (f * 2.0) * localT) +
                        0.15 * sin(2 * PI * 261.63 * localT)) * decay * attack
                }
            }
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.85).toInt().toShort()
        }
        return out
    }
}
