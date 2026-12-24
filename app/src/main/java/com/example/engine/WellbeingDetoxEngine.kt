package com.example.engine

import java.util.Calendar
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * Pure-Kotlin Wellbeing, Posture Sensor, 4-7-8 Breathing Pacer & Sabbath Window Engine.
 * Zero network, zero dangerous permissions.
 */
object WellbeingDetoxEngine {

    enum class PostureStatus {
        UPRIGHT_HEALTHY,
        LYING_DOWN_WARNING,
        WALKING_SCROLL_WARNING
    }

    data class PostureEvaluation(
        val status: PostureStatus,
        val tiltDegreesFromHorizontal: Float,
        val magnitudeDelta: Float,
        val message: String
    )

    enum class BreathPhase(
        val label: String,
        val durationSec: Int,
        val instruction: String
    ) {
        INHALE("Inhale", 4, "Breathe in deeply through your nose for 4 seconds"),
        HOLD("Hold", 7, "Hold gently and let impulses pass for 7 seconds"),
        EXHALE("Exhale", 8, "Slowly exhale tension through your mouth for 8 seconds")
    }

    data class BreathState(
        val phase: BreathPhase,
        val phaseSecondRemaining: Int,
        val phaseProgress: Float,
        val completedCycles: Int
    )

    /**
     * Classifies accelerometer vector (m/s^2) into Upright vs Lying-Down vs Walking-Scroll.
     * Note: When phone rests flat over face/chest while lying in bed, |z| dominates and tilt from horizontal is small or phone is facing downward (z < -7.5).
     */
    fun evaluatePosture(
        ax: Float,
        ay: Float,
        az: Float,
        recentAccelDelta: Float = 0f
    ): PostureEvaluation {
        val g = sqrt(ax * ax + ay * ay + az * az).coerceAtLeast(0.01f)
        // Tilt angle relative to flat ground: sin(pitch) ~ sqrt(ax^2 + ay^2) / g
        val horizMag = sqrt(ax * ax + ay * ay)
        val tiltDeg = Math.toDegrees(atan2(horizMag.toDouble(), abs(az).toDouble())).toFloat()

        // Walking jitter (repeated step-impact delta > 2.3 m/s^2)
        if (recentAccelDelta >= 2.3f) {
            return PostureEvaluation(
                status = PostureStatus.WALKING_SCROLL_WARNING,
                tiltDegreesFromHorizontal = tiltDeg,
                magnitudeDelta = recentAccelDelta,
                message = "Walking while scrolling detected. Pause screen use to stay aware of your surroundings."
            )
        }

        // Lying down overhead or flat-on-chest reading posture:
        // Either screen facing down toward face while lying on back (az < -6.8f) or nearly flat (tiltDeg < 22f)
        if (az < -6.8f || (tiltDeg < 22.0f && g in 7.5f..12.5f)) {
            return PostureEvaluation(
                status = PostureStatus.LYING_DOWN_WARNING,
                tiltDegreesFromHorizontal = tiltDeg,
                magnitudeDelta = recentAccelDelta,
                message = "Lying-down scrolling strains eyes & sleep rhythm. Sit upright or rest for the night."
            )
        }

        return PostureEvaluation(
            status = PostureStatus.UPRIGHT_HEALTHY,
            tiltDegreesFromHorizontal = tiltDeg,
            magnitudeDelta = recentAccelDelta,
            message = "Healthy upright posture."
        )
    }

    /**
     * Pure deterministic 4-7-8 breathing cycle state from elapsed seconds (19s per cycle).
     */
    fun evaluateBreathCycle(elapsedSeconds: Int): BreathState {
        val safeSec = elapsedSeconds.coerceAtLeast(0)
        val cycleLen = 19
        val completed = safeSec / cycleLen
        val pos = safeSec % cycleLen
        return when {
            pos < 4 -> BreathState(
                phase = BreathPhase.INHALE,
                phaseSecondRemaining = 4 - pos,
                phaseProgress = (pos + 1) / 4f,
                completedCycles = completed
            )
            pos < 11 -> {
                val p = pos - 4
                BreathState(
                    phase = BreathPhase.HOLD,
                    phaseSecondRemaining = 7 - p,
                    phaseProgress = (p + 1) / 7f,
                    completedCycles = completed
                )
            }
            else -> {
                val p = pos - 11
                BreathState(
                    phase = BreathPhase.EXHALE,
                    phaseSecondRemaining = 8 - p,
                    phaseProgress = (p + 1) / 8f,
                    completedCycles = completed
                )
            }
        }
    }

    /**
     * Evaluates whether a weekly Sabbath / Quiet Detox window is active at a given timestamp.
     * dayOfWeek: Calendar.SUNDAY (1) .. Calendar.SATURDAY (7).
     */
    fun isWithinSabbathWindow(
        enabled: Boolean,
        targetDayOfWeek: Int,
        startMinute: Int,
        endMinute: Int,
        nowMillis: Long,
        timeZone: java.util.TimeZone = java.util.TimeZone.getDefault()
    ): Boolean {
        if (!enabled) return false
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        if (dow != targetDayOfWeek) return false
        val curMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val s = startMinute.coerceIn(0, 1439)
        val e = endMinute.coerceIn(0, 1439)
        return when {
            s == e -> true
            s < e -> curMin in s until e
            else -> curMin >= s || curMin < e
        }
    }

    fun isWithinDetoxSchedule(
        alwaysOn: Boolean,
        scheduledEnabled: Boolean,
        startMinute: Int,
        endMinute: Int,
        nowMillis: Long,
        timeZone: java.util.TimeZone = java.util.TimeZone.getDefault()
    ): Boolean {
        if (alwaysOn) return true
        if (!scheduledEnabled) return false
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val curMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val s = startMinute.coerceIn(0, 1439)
        val e = endMinute.coerceIn(0, 1439)
        return when {
            s == e -> true
            s < e -> curMin in s until e
            else -> curMin >= s || curMin < e
        }
    }
}
