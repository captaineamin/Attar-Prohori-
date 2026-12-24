package com.example.ap_hif.fcx

import com.example.ap_hif.core.clamp

data class FcxScenarioConfig(
    val distractionReductionPercent: Double = 30.0,
    val dailyFocusGainMinutes: Double = 25.0,
    val annualGoalHours: Double = 300.0
)

/**
 * High-level scenario runner supporting interactive what-if exploration
 * ("What if I cut distractions by 25% and add 20 min focus/day?").
 */
object ScenarioEngine {
    fun runScenario(
        baseline: FcxBaselineHabit,
        config: FcxScenarioConfig = FcxScenarioConfig()
    ): FcxSimulationReport {
        val safeReduction = clamp(config.distractionReductionPercent, 5.0, 65.0)
        val safeFocusGain = clamp(config.dailyFocusGainMinutes, 0.0, 120.0)
        val safeGoal = clamp(config.annualGoalHours, 20.0, 2000.0)

        val points = ForecastModel.simulateHorizons(
            baseline = baseline,
            distractionReductionPercent = safeReduction,
            dailyFocusGainMinutes = safeFocusGain
        )
        return SimulationReportBuilder.build(
            baseline = baseline,
            config = FcxScenarioConfig(safeReduction, safeFocusGain, safeGoal),
            points = points
        )
    }
}
