package com.example.ap_hif.aes

import com.example.ap_hif.core.AttentionEnergyState

data class AesEvaluationResult(
    val factors: AttentionFactorVector,
    val computation: EnergyComputation,
    val state: AttentionEnergyState,
    val hysteresisApplied: Boolean,
    val recommendedBreakMinutes: Int,
    val recommendationEn: String,
    val recommendationBn: String
)

/**
 * Classifies Attention Energy into 4 states with hysteresis to prevent flapping,
 * and suggests practical screen-free recovery durations.
 */
object RecoveryEngine {
    private const val FOCUS_READY_ENTER = 75.0
    private const val STABLE_ENTER = 55.0
    private const val DECLINING_ENTER = 35.0
    private const val HYSTERESIS_BAND = 4.0

    fun evaluateState(
        factors: AttentionFactorVector,
        computation: EnergyComputation,
        previousState: AttentionEnergyState? = null
    ): AesEvaluationResult {
        val score = computation.smoothedScore
        val rawState = when {
            score >= FOCUS_READY_ENTER -> AttentionEnergyState.FOCUS_READY
            score >= STABLE_ENTER -> AttentionEnergyState.ATTENTION_STABLE
            score >= DECLINING_ENTER -> AttentionEnergyState.ATTENTION_DECLINING
            else -> AttentionEnergyState.RECOVERY_RECOMMENDED
        }

        val stabilizedState = if (previousState != null && previousState != rawState) {
            when (previousState) {
                AttentionEnergyState.FOCUS_READY ->
                    if (score >= FOCUS_READY_ENTER - HYSTERESIS_BAND) previousState else rawState
                AttentionEnergyState.ATTENTION_STABLE ->
                    if (score in (STABLE_ENTER - HYSTERESIS_BAND)..(FOCUS_READY_ENTER + HYSTERESIS_BAND)) previousState else rawState
                AttentionEnergyState.ATTENTION_DECLINING ->
                    if (score in (DECLINING_ENTER - HYSTERESIS_BAND)..(STABLE_ENTER + HYSTERESIS_BAND)) previousState else rawState
                AttentionEnergyState.RECOVERY_RECOMMENDED ->
                    if (score <= DECLINING_ENTER + HYSTERESIS_BAND) previousState else rawState
            }
        } else {
            rawState
        }

        val breakMinutes = when (stabilizedState) {
            AttentionEnergyState.FOCUS_READY -> 0
            AttentionEnergyState.ATTENTION_STABLE -> 5
            AttentionEnergyState.ATTENTION_DECLINING -> 8
            AttentionEnergyState.RECOVERY_RECOMMENDED -> 15
        }

        val (recEn, recBn) = when (stabilizedState) {
            AttentionEnergyState.FOCUS_READY ->
                "Good window for a 25–45 min focus session." to
                    "২৫–৪৫ মিনিটের গভীর ফোকাস সেশন শুরু করার ভালো সময়।"
            AttentionEnergyState.ATTENTION_STABLE ->
                "Maintain single-task pace and take a 5 min stretch soon." to
                    "একটি কাজে মনোযোগ ধরে রাখুন এবং কিছুক্ষণ পর ৫ মিনিট বিরতি নিন।"
            AttentionEnergyState.ATTENTION_DECLINING ->
                "Pause app switching and take an 8 min eye & walk break." to
                    "অ্যাপ পরিবর্তন কমিয়ে ৮ মিনিট চোখ ও শরীরকে বিশ্রাম দিন।"
            AttentionEnergyState.RECOVERY_RECOMMENDED ->
                "Step away from screens for 15 min: water, breathing, or a short walk." to
                    "১৫ মিনিট স্ক্রিন থেকে দূরে থাকুন—পানি পান করুন, শ্বাস নিন বা একটু হাঁটুন।"
        }

        return AesEvaluationResult(
            factors = factors,
            computation = computation,
            state = stabilizedState,
            hysteresisApplied = stabilizedState != rawState,
            recommendedBreakMinutes = breakMinutes,
            recommendationEn = recEn,
            recommendationBn = recBn
        )
    }
}
