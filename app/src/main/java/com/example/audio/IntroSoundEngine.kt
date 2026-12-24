package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthesizes a 100% offline, lightweight international-grade sonic logo for
 * the Attar Prohori cold launch intro (~3.8s, 24kHz mono 16-bit PCM):
 *  - Layer 1 (0.00–1.05s): Velvet emerald sub-bass swell rising from A1 -> D2
 *  - Layer 2 (0.75–1.65s): Airy crystalline whoosh synced with orbital rings
 *  - Layer 3 (1.40–2.85s): Signature warm D-major-9th bell chime arpeggio
 *  - Layer 4 (2.30–3.75s): Soft shimmer harmonic tail resolving to silence
 */
object IntroSoundEngine {

    private const val SAMPLE_RATE = 24_000
    private const val DURATION_SECONDS = 3.8f

    fun synthesizeSamples(sampleRate: Int = SAMPLE_RATE): ShortArray {
        val totalSamples = (sampleRate * DURATION_SECONDS).toInt()
        val out = ShortArray(totalSamples)
        val rng = Random(2026)

        // Simple 1-pole low-pass state for smooth crystalline air whoosh
        var noiseLp = 0.0
        val twoPi = 2.0 * PI

        // Bell harmonic chord frequencies (D4, A4, E5, F#5, A5)
        data class ChimeNote(val freq: Double, val startSec: Double, val decay: Double, val amp: Double)
        val notes = listOf(
            ChimeNote(293.66, 1.38, 1.45, 0.24), // D4 warm foundation
            ChimeNote(440.00, 1.56, 1.30, 0.19), // A4 open fifth
            ChimeNote(587.33, 1.78, 1.15, 0.16), // D5 luminous octave
            ChimeNote(659.25, 2.02, 1.05, 0.12), // E5 modern 9th lift
            ChimeNote(739.99, 2.22, 0.95, 0.10), // F#5 royal warmth
            ChimeNote(880.00, 2.46, 0.85, 0.08)  // A5 airy crown shimmer
        )

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            var sample = 0.0

            // Layer 1: Deep velvet sub-bass swell (0.0 -> 1.55s)
            if (t < 1.95) {
                val env = when {
                    t < 0.72 -> (t / 0.72).let { it * it }
                    else -> exp(-(t - 0.72) * 2.4)
                }
                val freq = 55.0 + 18.42 * (t / 1.95).coerceIn(0.0, 1.0)
                val sub = sin(twoPi * freq * t) + 0.28 * sin(twoPi * freq * 2.0 * t)
                sample += sub * env * 0.22
            }

            // Layer 2: Soft sweeping crystalline whoosh (0.60 -> 1.75s)
            if (t in 0.55..1.85) {
                val u = (t - 0.55) / 1.30
                val whooshEnv = sin(PI * u).let { it * it }
                val white = rng.nextDouble() * 2.0 - 1.0
                val cutoff = 0.04 + 0.18 * sin(PI * u)
                noiseLp += cutoff * (white - noiseLp)
                val whistle = sin(twoPi * (320.0 + 480.0 * u) * t) * 0.035
                sample += (noiseLp * 0.16 + whistle) * whooshEnv
            }

            // Layer 3: Royal emerald bell chime arpeggio
            for (n in notes) {
                val dt = t - n.startSec
                if (dt >= 0.0 && dt < 2.2) {
                    val attack = (dt / 0.018).coerceAtMost(1.0)
                    val env = attack * exp(-dt * (2.6 / n.decay))
                    val tone = sin(twoPi * n.freq * dt) +
                        0.32 * sin(twoPi * n.freq * 2.0 * dt) * exp(-dt * 4.5) +
                        0.12 * sin(twoPi * n.freq * 3.01 * dt) * exp(-dt * 6.5)
                    sample += tone * env * n.amp
                }
            }

            // Layer 4: Subtle gentle shimmer resolution (2.1 -> 3.75s)
            if (t in 2.10..3.78) {
                val u = (t - 2.10) / 1.68
                val tailEnv = sin(PI * u) * 0.055
                val shimmer = sin(twoPi * 1174.66 * t) + 0.6 * sin(twoPi * 1318.51 * t)
                sample += shimmer * tailEnv
            }

            // Global smooth fade-out in final 0.28s to prevent pops
            if (t > DURATION_SECONDS - 0.28) {
                sample *= ((DURATION_SECONDS - t) / 0.28).coerceIn(0.0, 1.0)
            }

            // Soft limiter
            val clamped = sample.coerceIn(-0.92, 0.92)
            out[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    suspend fun playIntroSonicLogo(isMuted: () -> Boolean, onTrackReady: (AudioTrack?) -> Unit) {
        withContext(Dispatchers.Default) {
            var track: AudioTrack? = null
            try {
                if (isMuted()) return@withContext
                val pcm = synthesizeSamples(SAMPLE_RATE)
                val byteCount = pcm.size * 2
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(byteCount)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                if (track.state != AudioTrack.STATE_INITIALIZED) {
                    track.release()
                    return@withContext
                }
                track.write(pcm, 0, pcm.size)
                track.setVolume(if (isMuted()) 0f else 0.72f)
                onTrackReady(track)
                track.play()
            } catch (_: Throwable) {
                runCatching { track?.release() }
                onTrackReady(null)
            }
        }
    }
}
