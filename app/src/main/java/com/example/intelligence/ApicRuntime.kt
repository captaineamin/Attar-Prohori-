package com.example.intelligence

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * Thread-safe, offline-only in-memory runtime bridge connecting Android system
 * services (Accessibility, Notification Listener) and Compose dashboards.
 *
 * Uses bounded memory & debounced evaluation so battery impact stays negligible.
 */
object ApicRuntime {

    private val lock = Any()
    private var baseline = ApicPersonalBaseline()
    private var currentLevel: ApicControlLevel = ApicControlLevel.NORMAL
    private var levelEnteredAtMillis: Long = 0L
    private var lastNotificationCountTimestamps = ArrayDeque<Long>()
    private val senderAlertTimestamps = ConcurrentHashMap<String, ArrayDeque<Long>>()
    private val recentOutcomes = ArrayDeque<ApicInterventionOutcome>()
    private var lastEvaluationAtMillis: Long = 0L
    private var lastEvaluatedPackage: String = ""

    private val _decisionFlow = MutableStateFlow(
        ApicDecisionEngine.evaluate(
            ApicTelemetryInput(nowMillis = System.currentTimeMillis())
        )
    )
    val decisionFlow: StateFlow<ApicDecisionOutput> = _decisionFlow.asStateFlow()

    fun recordNotification(packageKey: String, nowMillis: Long = System.currentTimeMillis()) {
        val cutoff = nowMillis - 10L * 60_000L
        synchronized(lock) {
            lastNotificationCountTimestamps.addLast(nowMillis)
            while (lastNotificationCountTimestamps.isNotEmpty() && lastNotificationCountTimestamps.first() < cutoff) {
                lastNotificationCountTimestamps.removeFirst()
            }
            while (lastNotificationCountTimestamps.size > 120) {
                lastNotificationCountTimestamps.removeFirst()
            }
            if (packageKey.isNotBlank()) {
                val q = senderAlertTimestamps.getOrPut(packageKey) { ArrayDeque() }
                q.addLast(nowMillis)
                while (q.isNotEmpty() && q.first() < cutoff) {
                    q.removeFirst()
                }
                while (q.size > 40) {
                    q.removeFirst()
                }
                if (senderAlertTimestamps.size > 50) {
                    senderAlertTimestamps.entries.removeIf { it.value.isEmpty() || it.value.last() < cutoff }
                }
            }
        }
    }

    fun recordOutcome(outcome: ApicInterventionOutcome) {
        synchronized(lock) {
            recentOutcomes.addLast(outcome)
            while (recentOutcomes.size > 20) {
                recentOutcomes.removeFirst()
            }
        }
    }

    fun loadBaseline(saved: ApicPersonalBaseline) {
        synchronized(lock) {
            baseline = saved
        }
    }

    fun getBaselineSnapshot(): ApicPersonalBaseline = synchronized(lock) { baseline }

    fun evaluateNow(
        input: ApicTelemetryInput,
        thresholds: ApicThresholds = ApicThresholds(),
        minDebounceMs: Long = 500L
    ): ApicDecisionOutput {
        synchronized(lock) {
            if (minDebounceMs > 0L &&
                input.packageName == lastEvaluatedPackage &&
                input.nowMillis - lastEvaluationAtMillis in 0 until minDebounceMs
            ) {
                return _decisionFlow.value
            }
            val cutoff = input.nowMillis - 10L * 60_000L
            while (lastNotificationCountTimestamps.isNotEmpty() && lastNotificationCountTimestamps.first() < cutoff) {
                lastNotificationCountTimestamps.removeFirst()
            }
            val notifCount10m = maxOf(input.notificationsLast10Min, lastNotificationCountTimestamps.size)
            val maxRepeatAlerts = senderAlertTimestamps.values.maxOfOrNull { q ->
                while (q.isNotEmpty() && q.first() < cutoff) q.removeFirst()
                q.size
            } ?: 0

            val enriched = input.copy(
                notificationsLast10Min = notifCount10m,
                repeatedSameSenderAlerts10m = maxOf(input.repeatedSameSenderAlerts10m, maxRepeatAlerts),
                recentOutcomes = recentOutcomes.toList(),
                previousLevel = currentLevel,
                previousLevelEnteredAtMillis = levelEnteredAtMillis,
                baseline = baseline
            )
            val output = ApicDecisionEngine.evaluate(enriched, thresholds)
            if (output.controlLevel != currentLevel) {
                currentLevel = output.controlLevel
                levelEnteredAtMillis = input.nowMillis
            }
            baseline = output.updatedBaseline
            lastEvaluationAtMillis = input.nowMillis
            lastEvaluatedPackage = input.packageName
            _decisionFlow.value = output
            return output
        }
    }

    fun resetLocalState() {
        synchronized(lock) {
            baseline = ApicPersonalBaseline()
            currentLevel = ApicControlLevel.NORMAL
            levelEnteredAtMillis = 0L
            lastNotificationCountTimestamps.clear()
            senderAlertTimestamps.clear()
            recentOutcomes.clear()
            lastEvaluationAtMillis = 0L
            lastEvaluatedPackage = ""
            _decisionFlow.value = ApicDecisionEngine.evaluate(
                ApicTelemetryInput(nowMillis = System.currentTimeMillis())
            )
        }
    }
}
