package com.example.ap_hif.aes

import com.example.ap_hif.core.HifCalibrationWeights
import com.example.ap_hif.core.clamp
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Raw normalized 0..100 risk/drain factors fed into the Attention Energy equation:
 *
 *   AE_raw = 100 - (0.35 * U + 0.25 * S + 0.20 * F + 0.20 * D)
 *
 * Experimental behavioral heuristic — NOT a medical or brain-energy metric.
 */
data class AttentionFactorVector(
    val continuousUsageLoadU: Double,      // U in [0, 100]
    val appSwitchingVolatilityS: Double,   // S in [0, 100]
    val focusConsistencyDeficitF: Double,  // F in [0, 100]
    val distractionScrollDensityD: Double, // D in [0, 100]
    val breakDurationMinutes: Int,
    val selfReportedFocusRating: Int?,     // optional 1..5
    val confidence: Double                 // [0.25, 1.0]
)

data class EnergyComputation(
    val rawScore: Double,
    val recoveryBonus: Double,
    val adjustedScore: Double,
    val smoothedScore: Double,
    val displayScore: Int,
    val weightsUsed: HifCalibrationWeights
)

object EnergyModel {
    private const val RECOVERY_MAX_BONUS = 22.0
    private const val RECOVERY_TAU_MINUTES = 18.0
    private const val SELF_REPORT_BLEND_BETA = 0.18
    private const val DEFAULT_EWMA_ALPHA = 0.35

    fun compute(
        factors: AttentionFactorVector,
        previousSmoothedScore: Double? = null,
        weights: HifCalibrationWeights = HifCalibrationWeights(),
        ewmaAlpha: Double = DEFAULT_EWMA_ALPHA
    ): EnergyComputation {
        val w = weights.normalized()
        val u = clamp(factors.continuousUsageLoadU)
        val s = clamp(factors.appSwitchingVolatilityS)
        val f = clamp(factors.focusConsistencyDeficitF)
        val d = clamp(factors.distractionScrollDensityD)

        val weightedDrain = (w.weightU * u) + (w.weightS * s) + (w.weightF * f) + (w.weightD * d)
        val rawScore = clamp(100.0 - weightedDrain)

        val breakMinutes = factors.breakDurationMinutes.coerceAtLeast(0).toDouble()
        val recoveryBonus = if (breakMinutes > 0.0) {
            RECOVERY_MAX_BONUS * (1.0 - exp(-breakMinutes / RECOVERY_TAU_MINUTES))
        } else {
            0.0
        }

        val withRecovery = clamp(rawScore + recoveryBonus)
        val selfReport = factors.selfReportedFocusRating?.coerceIn(1, 5)
        val adjustedScore = if (selfReport != null) {
            val sr100 = (selfReport - 1) * 25.0
            clamp((1.0 - SELF_REPORT_BLEND_BETA) * withRecovery + SELF_REPORT_BLEND_BETA * sr100)
        } else {
            withRecovery
        }

        val alpha = clamp(ewmaAlpha, 0.15, 1.0)
        val smoothedScore = if (previousSmoothedScore != null && !previousSmoothedScore.isNaN()) {
            clamp(alpha * adjustedScore + (1.0 - alpha) * clamp(previousSmoothedScore))
        } else {
            adjustedScore
        }

        return EnergyComputation(
            rawScore = rawScore,
            recoveryBonus = recoveryBonus,
            adjustedScore = adjustedScore,
            smoothedScore = smoothedScore,
            displayScore = smoothedScore.roundToInt(),
            weightsUsed = w
        )
    }

    /**
     * Gentle bounded calibration from explicit user feedback.
     * Never allows extreme runaway weights.
     */
    fun nudgeWeightsFromFalseAlarm(current: HifCalibrationWeights): HifCalibrationWeights =
        current.copy(
            weightS = current.weightS - 0.01,
            weightD = current.weightD - 0.01,
            weightF = current.weightF + 0.01,
            weightU = current.weightU + 0.01
        ).normalized()
}
