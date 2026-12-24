package com.example.ap_hif.ive

import com.example.ap_hif.core.AppContextCategory
import com.example.ap_hif.core.IntentVerificationState
import com.example.ap_hif.core.clamp
import kotlin.math.roundToInt

data class IveEvaluationResult(
    val state: IntentVerificationState,
    val activeSession: ActiveIntentSession?,
    val resolvedAppCategory: AppContextCategory,
    val compatibilityScore: Double,
    val driftScore: Int,
    val gracePeriodActive: Boolean,
    val promptGentleCheck: Boolean,
    val messageEn: String,
    val messageBn: String
)

/**
 * Detects behavioral drift relative to the user's declared intent.
 * Enforces a 60-second grace window and respects explicit User Override immediately.
 */
object DriftDetector {
    private const val GRACE_SECONDS = 60L
    private const val DRIFT_WARNING_THRESHOLD = 42.0
    private const val INTERVENTION_THRESHOLD = 68.0

    fun evaluate(
        session: ActiveIntentSession?,
        attentionEnergyScore: Double,
        activePackageName: String,
        explicitAppCategory: AppContextCategory,
        isEmergencyOrCall: Boolean,
        offIntentMinutes: Double,
        nowMillis: Long
    ): IveEvaluationResult {
        val resolvedCategory = if (explicitAppCategory != AppContextCategory.UNKNOWN) {
            explicitAppCategory
        } else {
            ContextAnalyzer.classifyPackageHeuristic(activePackageName)
        }

        if (session == null) {
            return IveEvaluationResult(
                state = IntentVerificationState.UNDECLARED,
                activeSession = null,
                resolvedAppCategory = resolvedCategory,
                compatibilityScore = 1.0,
                driftScore = 0,
                gracePeriodActive = false,
                promptGentleCheck = false,
                messageEn = "Declare a short purpose before opening distraction-prone apps.",
                messageBn = "ফোন ব্যবহারের আগে ছোট একটি উদ্দেশ্য ঘোষণা করলে IVE সাহায্য করতে পারবে।"
            )
        }

        if (session.completed) {
            return IveEvaluationResult(
                state = IntentVerificationState.COMPLETED,
                activeSession = session,
                resolvedAppCategory = resolvedCategory,
                compatibilityScore = 1.0,
                driftScore = 0,
                gracePeriodActive = false,
                promptGentleCheck = false,
                messageEn = "Declared task completed. Take a breath or start your next goal.",
                messageBn = "ঘোষিত কাজ সম্পন্ন হয়েছে। একটু বিরতি নিন বা পরের লক্ষ্য শুরু করুন।"
            )
        }

        if (isEmergencyOrCall || resolvedCategory == AppContextCategory.EMERGENCY_SYSTEM) {
            return IveEvaluationResult(
                state = IntentVerificationState.ALIGNED,
                activeSession = session,
                resolvedAppCategory = resolvedCategory,
                compatibilityScore = 1.0,
                driftScore = 0,
                gracePeriodActive = false,
                promptGentleCheck = false,
                messageEn = "Emergency or system tool — always allowed without friction.",
                messageBn = "জরুরি কল বা সিস্টেম টুল — সবসময় বাধামুক্ত।"
            )
        }

        if (session.isOverridden(nowMillis)) {
            val minsLeft = ((session.overrideUntilMillis - nowMillis) / 60_000L).toInt().coerceAtLeast(1)
            return IveEvaluationResult(
                state = IntentVerificationState.USER_OVERRIDE,
                activeSession = session,
                resolvedAppCategory = resolvedCategory,
                compatibilityScore = 1.0,
                driftScore = 0,
                gracePeriodActive = false,
                promptGentleCheck = false,
                messageEn = "Override active for ~$minsLeft min. You remain in full control.",
                messageBn = "ওভাররাইড চালু আছে (~$minsLeft মিনিট)। নিয়ন্ত্রণ সম্পূর্ণ আপনার হাতে।"
            )
        }

        val compat = ContextAnalyzer.compatibilityScore(session.category, resolvedCategory, isEmergencyOrCall)
        val elapsedSec = ((nowMillis - session.startedAtMillis).coerceAtLeast(0L)) / 1000L
        val graceActive = elapsedSec < GRACE_SECONDS
        val overTtlMin = session.minutesPastExpiry(nowMillis)
        val offMin = offIntentMinutes.coerceAtLeast(0.0)
        val aeDeficitRatio = clamp(100.0 - attentionEnergyScore) / 100.0

        val driftRaw = 100.0 * (
            0.50 * (1.0 - compat) +
                0.25 * (offMin.coerceAtMost(10.0) / 10.0) +
                0.15 * (overTtlMin.coerceAtMost(15.0) / 15.0) +
                0.10 * aeDeficitRatio
            )
        val drift = clamp(driftRaw)

        val state = when {
            graceActive -> IntentVerificationState.DECLARED
            drift >= INTERVENTION_THRESHOLD -> IntentVerificationState.GENTLE_INTERVENTION
            drift >= DRIFT_WARNING_THRESHOLD -> IntentVerificationState.DRIFT_WARNING
            else -> IntentVerificationState.ALIGNED
        }

        val prompt = state == IntentVerificationState.GENTLE_INTERVENTION && !graceActive

        val (msgEn, msgBn) = when (state) {
            IntentVerificationState.DECLARED ->
                "Grace window active — quick setup or reply won't trigger nudges." to
                    "প্রথম ৬০ সেকেন্ড গ্রেস সময় চালু — কোনো অপ্রয়োজনীয় সতর্কতা আসবে না।"
            IntentVerificationState.ALIGNED ->
                "Activity aligns with '${session.purposeNote}'. Keep going." to
                    "আপনার ব্যবহার '${session.purposeNote}' লক্ষ্যের সাথে সামঞ্জস্যপূর্ণ।"
            IntentVerificationState.DRIFT_WARNING ->
                "Possible drift from '${session.purposeNote}'. Check if this matches your goal." to
                    "'${session.purposeNote}' থেকে একটু সরে যাওয়ার ইঙ্গিত দেখা যাচ্ছে।"
            IntentVerificationState.GENTLE_INTERVENTION ->
                "Time window or context drifted from '${session.purposeNote}'. Return or override anytime." to
                    "নির্ধারিত উদ্দেশ্য থেকে সরে এসেছেন। ফিরে যান অথবা চাইলে Override করুন।"
            else -> "" to ""
        }

        return IveEvaluationResult(
            state = state,
            activeSession = session,
            resolvedAppCategory = resolvedCategory,
            compatibilityScore = compat,
            driftScore = drift.roundToInt(),
            gracePeriodActive = graceActive,
            promptGentleCheck = prompt,
            messageEn = msgEn,
            messageBn = msgBn
        )
    }
}
