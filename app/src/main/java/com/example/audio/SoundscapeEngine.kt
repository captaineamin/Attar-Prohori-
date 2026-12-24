package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class SoundscapePreset(
    val id: String,
    val label: String,
    val subtitle: String
) {
    NONE("none", "Off", "Silent mode"),
    RAIN("rain", "Gentle Rain", "Soft ambient rainfall"),
    BROWN_NOISE("brown", "Deep Brown", "Warm low-frequency focus"),
    WHITE_NOISE("white", "Crisp White", "Clean distraction masking"),
    ALPHA_HUM("alpha", "Alpha Focus", "Calm 10Hz binaural drone"),
    SACRED_SERENITY("serenity", "Sacred Serenity", "Warm harmonic sanctuary pad"),
    SINGING_BOWL("singing_bowl", "Singing Bowl", "Harmonic Tibetan meditation bell")
}

data class SoundscapeUiState(
    val activePreset: SoundscapePreset = SoundscapePreset.NONE,
    val volume: Float = 0.45f,
    val isPlaying: Boolean = false
)

/**
 * 20-Year Zero-External-Asset Offline Procedural Study Soundscape Engine.
 * Synthesizes infinite stereo-compatible PCM 16-bit audio buffers cleanly in pure Kotlin DSP.
 */
object SoundscapeEngine {
    const val SAMPLE_RATE = 22050
    private const val CHUNK_SAMPLES = 2048

    private val _state = MutableStateFlow(SoundscapeUiState())
    val state: StateFlow<SoundscapeUiState> = _state.asStateFlow()

    @Volatile
    private var workerThread: Thread? = null

    @Volatile
    private var stopRequested = false

    @Volatile
    private var currentPreset: SoundscapePreset = SoundscapePreset.NONE

    @Volatile
    private var currentVolume: Float = 0.45f

    fun togglePreset(preset: SoundscapePreset) {
        if (preset == SoundscapePreset.NONE || currentPreset == preset) {
            stop()
        } else {
            start(preset)
        }
    }

    @Synchronized
    fun start(preset: SoundscapePreset) {
        if (preset == SoundscapePreset.NONE) {
            stop()
            return
        }
        currentPreset = preset
        _state.value = _state.value.copy(
            activePreset = preset,
            isPlaying = true
        )

        if (workerThread?.isAlive == true) {
            return
        }

        stopRequested = false
        val thread = Thread {
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(CHUNK_SAMPLES * 2)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()
                val rng = Random(System.currentTimeMillis())
                var phaseSample = 0L
                val filterState = FilterState()

                while (!stopRequested && currentPreset != SoundscapePreset.NONE) {
                    val pcm = generateSamples(
                        preset = currentPreset,
                        count = CHUNK_SAMPLES,
                        phaseStartSample = phaseSample,
                        volume = currentVolume,
                        rng = rng,
                        filterState = filterState
                    )
                    phaseSample += CHUNK_SAMPLES
                    val written = track.write(pcm, 0, pcm.size)
                    if (written < 0) break
                }
            } catch (_: Throwable) {
                // Safe guard if device audio hardware is unavailable (e.g., headless unit test)
            } finally {
                try {
                    track?.pause()
                    track?.flush()
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }.apply {
            name = "AttarSoundscapeDSP"
            isDaemon = true
        }
        workerThread = thread
        thread.start()
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0.05f, 1.0f)
        currentVolume = clamped
        _state.value = _state.value.copy(volume = clamped)
    }

    @Synchronized
    fun stop() {
        stopRequested = true
        currentPreset = SoundscapePreset.NONE
        _state.value = _state.value.copy(
            activePreset = SoundscapePreset.NONE,
            isPlaying = false
        )
        workerThread?.interrupt()
        workerThread = null
    }

    data class FilterState(
        var brownLast: Float = 0f,
        var rainLowPass: Float = 0f,
        var rainDropEnv: Float = 0f
    )

    /**
     * Pure JVM-testable PCM 16-bit procedural synthesizer (works offline without any audio asset).
     */
    fun generateSamples(
        preset: SoundscapePreset,
        count: Int,
        phaseStartSample: Long = 0L,
        volume: Float = 0.5f,
        rng: Random = Random(42),
        filterState: FilterState = FilterState()
    ): ShortArray {
        val out = ShortArray(count)
        if (preset == SoundscapePreset.NONE || count <= 0) return out
        val gain = volume.coerceIn(0f, 1f) * 0.42f

        for (i in 0 until count) {
            val white = rng.nextFloat() * 2f - 1f
            val sampleFloat = when (preset) {
                SoundscapePreset.WHITE_NOISE -> white * 0.48f
                SoundscapePreset.BROWN_NOISE -> {
                    filterState.brownLast = (filterState.brownLast + 0.025f * white) / 1.025f
                    (filterState.brownLast * 3.1f).coerceIn(-0.95f, 0.95f)
                }
                SoundscapePreset.RAIN -> {
                    filterState.rainLowPass = filterState.rainLowPass * 0.84f + white * 0.16f
                    if (rng.nextInt(900) == 0) {
                        filterState.rainDropEnv = 0.45f
                    } else {
                        filterState.rainDropEnv *= 0.992f
                    }
                    val bed = filterState.rainLowPass * 1.45f + white * 0.14f
                    val dropTone = sin(2.0 * PI * 980.0 * (phaseStartSample + i) / SAMPLE_RATE).toFloat() * filterState.rainDropEnv
                    (bed + dropTone * 0.35f).coerceIn(-0.95f, 0.95f)
                }
                SoundscapePreset.ALPHA_HUM -> {
                    val t = (phaseStartSample + i).toDouble() / SAMPLE_RATE
                    val carrierLeft = sin(2.0 * PI * 180.0 * t)
                    val carrierRight = sin(2.0 * PI * 190.0 * t) // 10 Hz Alpha beat modulation
                    val subWarmth = sin(2.0 * PI * 90.0 * t) * 0.35
                    filterState.brownLast = (filterState.brownLast + 0.018f * white) / 1.018f
                    val harmonic = ((carrierLeft + carrierRight) * 0.28 + subWarmth).toFloat()
                    (harmonic + filterState.brownLast * 0.9f).coerceIn(-0.95f, 0.95f)
                }
                SoundscapePreset.SACRED_SERENITY -> {
                    val t = (phaseStartSample + i).toDouble() / SAMPLE_RATE
                    val swell = 0.55 + 0.45 * sin(2.0 * PI * 0.12 * t)
                    val fifthChord = (sin(2.0 * PI * 136.1 * t) * 0.38 +
                        sin(2.0 * PI * 204.15 * t) * 0.24 +
                        sin(2.0 * PI * 272.2 * t) * 0.14) * swell
                    filterState.rainLowPass = filterState.rainLowPass * 0.92f + white * 0.08f
                    (fifthChord.toFloat() + filterState.rainLowPass * 0.55f).coerceIn(-0.95f, 0.95f)
                }
                SoundscapePreset.SINGING_BOWL -> {
                    val tTotal = (phaseStartSample + i).toDouble() / SAMPLE_RATE
                    val cyclePeriod = 6.0
                    val tStrike = tTotal % cyclePeriod
                    val attack = (tStrike / 0.025).coerceIn(0.0, 1.0)
                    val f0 = 216.0
                    val h1 = sin(2.0 * PI * f0 * tStrike) * kotlin.math.exp(-tStrike * 0.55) * 0.52
                    val h2 = sin(2.0 * PI * (f0 * 2.756) * tStrike) * kotlin.math.exp(-tStrike * 1.15) * 0.26
                    val h3 = sin(2.0 * PI * (f0 * 5.404) * tStrike) * kotlin.math.exp(-tStrike * 2.1) * 0.14
                    val warmPad = sin(2.0 * PI * (f0 * 0.5) * tTotal) * 0.10
                    (((h1 + h2 + h3) * attack) + warmPad).toFloat().coerceIn(-0.95f, 0.95f)
                }
                SoundscapePreset.NONE -> 0f
            }

            val scaled = (sampleFloat * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = scaled.toShort()
        }
        return out
    }

    /**
     * Generates a single resonant Tibetan Singing Bowl chime PCM buffer (pure JVM-testable).
     */
    fun generateSingingBowlStrikeSamples(
        durationSeconds: Float = 2.6f,
        baseFreqHz: Double = 256.0,
        volume: Float = 0.7f
    ): ShortArray {
        val count = (SAMPLE_RATE * durationSeconds.coerceIn(0.4f, 6f)).toInt()
        val out = ShortArray(count)
        val gain = volume.coerceIn(0.05f, 1.0f) * 0.55f
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.018).coerceIn(0.0, 1.0)
            val s = (
                sin(2.0 * PI * baseFreqHz * t) * kotlin.math.exp(-t * 0.75) * 0.56 +
                    sin(2.0 * PI * (baseFreqHz * 2.756) * t) * kotlin.math.exp(-t * 1.45) * 0.28 +
                    sin(2.0 * PI * (baseFreqHz * 5.404) * t) * kotlin.math.exp(-t * 2.60) * 0.16
                ) * attack
            out[i] = (s * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }

    fun playSingingBowlStrike(volume: Float = currentVolume, baseFreqHz: Double = 256.0) {
        Thread {
            var track: AudioTrack? = null
            try {
                val samples = generateSingingBowlStrikeSamples(
                    durationSeconds = 2.5f,
                    baseFreqHz = baseFreqHz,
                    volume = volume
                )
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                Thread.sleep(2600L)
            } catch (_: Throwable) {
            } finally {
                runCatching {
                    track?.stop()
                    track?.release()
                }
            }
        }.apply {
            name = "AttarSingingBowl"
            isDaemon = true
            start()
        }
    }
}
