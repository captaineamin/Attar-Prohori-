package com.example.ap_hif.ive

import com.example.ap_hif.core.HifIntentCategory

/**
 * Represents a user-declared intention session stored strictly on-device.
 */
data class ActiveIntentSession(
    val id: String,
    val category: HifIntentCategory,
    val purposeNote: String,
    val startedAtMillis: Long,
    val expiresAtMillis: Long,
    val overrideUntilMillis: Long = 0L,
    val completed: Boolean = false
) {
    fun isExpired(nowMillis: Long): Boolean = nowMillis > expiresAtMillis
    fun isOverridden(nowMillis: Long): Boolean = overrideUntilMillis > nowMillis
    fun minutesPastExpiry(nowMillis: Long): Double =
        if (nowMillis > expiresAtMillis) (nowMillis - expiresAtMillis) / 60_000.0 else 0.0
    fun remainingMinutes(nowMillis: Long): Int =
        if (expiresAtMillis > nowMillis) ((expiresAtMillis - nowMillis) / 60_000L).toInt().coerceAtLeast(1) else 0
}

object IntentManager {
    const val DEFAULT_OVERRIDE_COOLDOWN_MINUTES = 15

    fun declareIntent(
        category: HifIntentCategory,
        purposeNote: String = "",
        durationMinutes: Int = category.defaultMinutes,
        nowMillis: Long
    ): ActiveIntentSession {
        val safeMinutes = durationMinutes.coerceIn(5, 240)
        val cleanNote = purposeNote.trim().take(120)
        return ActiveIntentSession(
            id = "intent_$nowMillis",
            category = category,
            purposeNote = cleanNote.ifBlank { category.labelEn },
            startedAtMillis = nowMillis,
            expiresAtMillis = nowMillis + safeMinutes * 60_000L
        )
    }

    /**
     * Unconditional User Override: never traps the user when an engine guesses wrong.
     */
    fun applyUserOverride(
        session: ActiveIntentSession?,
        cooldownMinutes: Int = DEFAULT_OVERRIDE_COOLDOWN_MINUTES,
        nowMillis: Long
    ): ActiveIntentSession? {
        if (session == null) return null
        val safeCooldown = cooldownMinutes.coerceIn(5, 60)
        return session.copy(overrideUntilMillis = nowMillis + safeCooldown * 60_000L)
    }

    fun markCompleted(session: ActiveIntentSession?): ActiveIntentSession? =
        session?.copy(completed = true)
}
