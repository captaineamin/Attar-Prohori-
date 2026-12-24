package com.example.intelligence

import kotlin.math.tanh

/**
 * ENGINE C: OFFLINE COGNITIVE INTELLIGENCE (OCI)
 *
 * Implements:
 *   13. NFI — Notification Fatigue Intelligence
 *   14. FPI — Focus Protection Intelligence
 *   15. EAI — Emergency-Aware Intelligence
 *
 * Runs strictly on-device with zero external network calls.
 */
object OfflineCognitiveEngine {

    data class NfiResult(
        val fatigueScore: Float,
        val shouldSuggestBatching: Boolean,
        val summary: String
    )

    data class FpiResult(
        val protectedModeActive: Boolean,
        val activeContextLabel: String,
        val restoreRequiredWhenEnded: Boolean
    )

    data class EaiResult(
        val isEmergencyOrEssential: Boolean,
        val reason: String
    )

    private val emergencyTokens = listOf(
        "dialer", "telecom", "incallui", "emergency", "contacts",
        "phone", "clock", "alarm", "maps", "messaging", "mms",
        "inputmethod", "keyboard", "honeyboard", "gboard", "swiftkey",
        "com.android.systemui", "com.android.settings"
    )

    /**
     * 13. NFI — Notification Fatigue Intelligence
     */
    fun analyzeNotificationFatigue(
        input: ApicTelemetryInput,
        thresholds: ApicThresholds = ApicThresholds()
    ): NfiResult {
        val t = thresholds.sanitized()
        val burstNorm = tanh((input.notificationsLast10Min / t.notificationsPer10mRef).toDouble()).toFloat() * 100f
        val repeatNorm = tanh((input.repeatedSameSenderAlerts10m / 4.0)).toFloat() * 100f
        val fatigue = (burstNorm * 0.65f + repeatNorm * 0.35f).coerceIn(0f, 100f)
        val suggest = fatigue >= 60f || input.repeatedSameSenderAlerts10m >= 3
        val summary = when {
            fatigue >= 75f -> "High alert fatigue (${input.notificationsLast10Min} in 10m)"
            fatigue >= 50f -> "Moderate alert interruptions"
            else -> "Low notification load"
        }
        return NfiResult(
            fatigueScore = fatigue,
            shouldSuggestBatching = suggest,
            summary = summary
        )
    }

    /**
     * 14. FPI — Focus Protection Intelligence
     */
    fun evaluateFocusProtection(input: ApicTelemetryInput): FpiResult {
        val label = when {
            input.prayerWindowActive -> "Prayer / Quiet Window"
            input.studyLockActive -> "Study Lock"
            input.focusSessionActive -> "Focus Session"
            input.nightCurfewActive -> "Night Curfew"
            else -> "Standard Mode"
        }
        val active = input.prayerWindowActive ||
            input.studyLockActive ||
            input.focusSessionActive ||
            input.nightCurfewActive
        return FpiResult(
            protectedModeActive = active,
            activeContextLabel = label,
            restoreRequiredWhenEnded = active
        )
    }

    /**
     * 15. EAI — Emergency-Aware Intelligence
     * Guarantees safety-critical apps & calls are NEVER blocked by APIC.
     */
    fun evaluateEmergencySafety(input: ApicTelemetryInput): EaiResult {
        if (input.isEmergencyOrSystemCall) {
            return EaiResult(true, "Active emergency or system call")
        }
        val pkg = input.packageName.trim()
        if (pkg.isNotEmpty() && pkg == input.ownPackageName) {
            return EaiResult(true, "Attar Prohori self-access")
        }
        val lower = pkg.lowercase()
        val matched = emergencyTokens.firstOrNull { lower.contains(it) }
        return if (matched != null) {
            EaiResult(true, "Essential system/safety app ($matched)")
        } else {
            EaiResult(false, "Standard app eligible for adaptive care")
        }
    }
}
