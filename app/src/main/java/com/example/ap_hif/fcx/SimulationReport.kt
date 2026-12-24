package com.example.ap_hif.fcx

import com.example.ap_hif.core.AP_HIF_PROBABILISTIC_DISCLAIMER_BN
import com.example.ap_hif.core.AP_HIF_PROBABILISTIC_DISCLAIMER_EN
import kotlin.math.roundToInt

data class FcxSimulationReport(
    val baseline: FcxBaselineHabit,
    val config: FcxScenarioConfig,
    val horizons: List<FcxHorizonPoint>,
    val annualReclaimedDaysEquivalent: Double,
    val currentPathAnnualGoalPercent: Int,
    val improvedPathAnnualGoalPercent: Int,
    val headlineEn: String,
    val headlineBn: String,
    val disclaimerEn: String = AP_HIF_PROBABILISTIC_DISCLAIMER_EN,
    val disclaimerBn: String = AP_HIF_PROBABILISTIC_DISCLAIMER_BN
)

object SimulationReportBuilder {
    fun build(
        baseline: FcxBaselineHabit,
        config: FcxScenarioConfig,
        points: List<FcxHorizonPoint>
    ): FcxSimulationReport {
        val yearPoint = points.firstOrNull { it.days == 365 } ?: points.lastOrNull()
        val reclaimedYear = yearPoint?.reclaimedHoursMid ?: 0.0
        val reclaimedDays = ((reclaimedYear / 24.0) * 10.0).roundToInt() / 10.0

        val curGoalPct = if (yearPoint != null && config.annualGoalHours > 0.0) {
            ((yearPoint.currentPathFocusHours / config.annualGoalHours) * 100.0).roundToInt().coerceIn(0, 200)
        } else 0
        val impGoalPct = if (yearPoint != null && config.annualGoalHours > 0.0) {
            ((yearPoint.improvedPathFocusHours / config.annualGoalHours) * 100.0).roundToInt().coerceIn(0, 200)
        } else 0

        val headlineEn = if (yearPoint != null) {
            "Estimated ${yearPoint.reclaimedHoursLow}–${yearPoint.reclaimedHoursHigh} hrs reclaimed over 365 days (~$reclaimedDays full days)."
        } else {
            "Insufficient data for simulation."
        }
        val headlineBn = if (yearPoint != null) {
            "৩৬৫ দিনে সম্ভাব্য ${yearPoint.reclaimedHoursLow}–${yearPoint.reclaimedHoursHigh} ঘণ্টা সময় সাশ্রয় হতে পারে (~$reclaimedDays পূর্ণ দিন)।"
        } else {
            "সিমুলেশনের জন্য পর্যাপ্ত তথ্য নেই।"
        }

        return FcxSimulationReport(
            baseline = baseline,
            config = config,
            horizons = points,
            annualReclaimedDaysEquivalent = reclaimedDays,
            currentPathAnnualGoalPercent = curGoalPct,
            improvedPathAnnualGoalPercent = impGoalPct,
            headlineEn = headlineEn,
            headlineBn = headlineBn
        )
    }
}
