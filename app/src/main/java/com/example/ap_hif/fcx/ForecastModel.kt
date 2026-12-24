package com.example.ap_hif.fcx

import com.example.ap_hif.core.clamp
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

data class FcxBaselineHabit(
    val dailyDistractionMinutes: Double,
    val dailyFocusMinutes: Double,
    val currentAttentionEnergy: Double,
    val dataConfidence: Double = 0.65,
    val driftGrowthFactor: Double = 0.14
)

data class FcxHorizonPoint(
    val days: Int,
    val currentPathDistractionHours: Double,
    val improvedPathDistractionHours: Double,
    val reclaimedHoursMid: Double,
    val reclaimedHoursLow: Double,
    val reclaimedHoursHigh: Double,
    val currentPathFocusHours: Double,
    val improvedPathFocusHours: Double,
    val uncertaintyRatio: Double
)

/**
 * Discrete-time compounding habit simulator over 7, 30, 90, and 365 days.
 * Produces probability ranges rather than false deterministic certainty.
 */
object ForecastModel {
    val STANDARD_HORIZONS = listOf(7, 30, 90, 365)
    private const val ADAPTATION_TAU_DAYS = 21.0
    private const val MAX_DAILY_DISTRACTION_MIN = 480.0

    fun simulateHorizons(
        baseline: FcxBaselineHabit,
        distractionReductionPercent: Double,
        dailyFocusGainMinutes: Double,
        horizons: List<Int> = STANDARD_HORIZONS
    ): List<FcxHorizonPoint> {
        val d0 = clamp(baseline.dailyDistractionMinutes, 0.0, MAX_DAILY_DISTRACTION_MIN)
        val f0 = clamp(baseline.dailyFocusMinutes, 0.0, 480.0)
        val aeNorm = clamp(baseline.currentAttentionEnergy) / 100.0
        val conf = clamp(baseline.dataConfidence, 0.25, 1.0)
        val driftG = clamp(baseline.driftGrowthFactor, 0.0, 0.35)
        val reduction = clamp(distractionReductionPercent, 5.0, 65.0) / 100.0
        val focusGain = clamp(dailyFocusGainMinutes, 0.0, 120.0)

        return horizons.filter { it > 0 }.distinct().sorted().map { horizon ->
            var curDistMin = 0.0
            var impDistMin = 0.0
            var curFocusMin = 0.0
            var impFocusMin = 0.0

            for (day in 1..horizon) {
                val ramp = 1.0 - exp(-day.toDouble() / ADAPTATION_TAU_DAYS)
                val dailyCurDist = (d0 * (1.0 + driftG * ln(1.0 + day / 14.0)))
                    .coerceAtMost(MAX_DAILY_DISTRACTION_MIN)
                val dailyImpDist = (d0 * (1.0 - reduction * ramp)).coerceAtLeast(0.0)

                val curEfficiency = 0.65 + 0.35 * aeNorm
                val impEfficiency = (curEfficiency + 0.14 * ramp).coerceAtMost(1.0)

                curDistMin += dailyCurDist
                impDistMin += dailyImpDist
                curFocusMin += f0 * curEfficiency
                impFocusMin += (f0 + focusGain * ramp) * impEfficiency
            }

            val curDistH = curDistMin / 60.0
            val impDistH = impDistMin / 60.0
            val reclaimedMid = (curDistH - impDistH).coerceAtLeast(0.0)

            val uncertainty = (0.08 + 0.045 * ln(1.0 + horizon.toDouble()))
                .coerceAtMost(0.32) * (1.25 - 0.50 * conf)

            val reclaimedLow = (reclaimedMid * (1.0 - uncertainty)).coerceAtLeast(0.0)
            val reclaimedHigh = reclaimedMid * (1.0 + uncertainty)

            FcxHorizonPoint(
                days = horizon,
                currentPathDistractionHours = curDistH.round1(),
                improvedPathDistractionHours = impDistH.round1(),
                reclaimedHoursMid = reclaimedMid.round1(),
                reclaimedHoursLow = reclaimedLow.round1(),
                reclaimedHoursHigh = reclaimedHigh.round1(),
                currentPathFocusHours = (curFocusMin / 60.0).round1(),
                improvedPathFocusHours = (impFocusMin / 60.0).round1(),
                uncertaintyRatio = uncertainty
            )
        }
    }

    private fun Double.round1(): Double = (this * 10.0).roundToInt() / 10.0
}
