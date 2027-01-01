package com.example.intelligence

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * Thread-safe, offline-only in-memory runtime bridge connecting Android system
 * services (Accessibility, Notification Listener) and Compose dashboards.
 *
 * Includes rolling risk-trend sparkline history, velocity classification
 * ("RISING" / "FALLING" / "STEADY"), clock-jump safe pruning, and live
 * notification-recency bridging for Unnecessary Launch Identification (ULI).
 */
object ApicRuntime {

    private val lock = Any()
    private var baseline = ApicPersonalBaseline()
    private var currentLevel: ApicControlLevel = ApicControlLevel.NORMAL
    private var levelEnteredAtMillis: Long = 0L
    private var lastNotificationCountTimestamps = ArrayDeque<Long>()
    private var lastAnyNotificationMillis: Long = 0L
    private val senderAlertTimestamps = ConcurrentHashMap<String, ArrayDeque<Long>>()
    private val recentOutcomes = ArrayDeque<ApicInterventionOutcome>()
    private val riskHistory = ArrayDeque<Float>()
    private var lastEvaluationAtMillis: Long = 0L
    private var lastEvaluatedPackage: String = ""

    private val _decisionFlow = MutableStateFlow(
        ApicDecisionEngine.evaluate(
            ApicTelemetryInput(nowMillis = System.currentTimeMillis())
        )
    )
    val decisionFlow: StateFlow<ApicDecisionOutput> = _decisionFlow.asStateFlow()

    private val _riskTrendFlow = MutableStateFlow<List<Float>>(emptyList())
    val riskTrendFlow: StateFlow<List<Float>> = _riskTrendFlow.asStateFlow()

    private val _riskVelocityFlow = MutableStateFlow("STEADY")
    val riskVelocityFlow: StateFlow<String> = _riskVelocityFlow.asStateFlow()

    fun recordNotification(packageKey: String, nowMillis: Long = System.currentTimeMillis()) {
        val cutoff = nowMillis - 10L * 60_000L
        synchronized(lock) {
            if (nowMillis > lastAnyNotificationMillis) {
                lastAnyNotificationMillis = nowMillis
            }
            lastNotificationCountTimestamps.addLast(nowMillis)
            pruneDeque(lastNotificationCountTimestamps, cutoff, nowMillis, maxSize = 120)

            if (packageKey.isNotBlank()) {
                val q = senderAlertTimestamps.getOrPut(packageKey) { ArrayDeque() }
                q.addLast(nowMillis)
                pruneDeque(q, cutoff, nowMillis, maxSize = 40)
                if (senderAlertTimestamps.size > 50) {
                    senderAlertTimestamps.entries.removeIf {
                        it.value.isEmpty() || it.value.last() < cutoff || it.value.last() > nowMillis
                    }
                }
            }
        }
    }

    fun wasNotificationRecent(nowMillis: Long, windowMs: Long = 90_000L): Boolean {
        synchronized(lock) {
            return lastAnyNotificationMillis in 1L..nowMillis && (nowMillis - lastAnyNotificationMillis) <= windowMs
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
            pruneDeque(lastNotificationCountTimestamps, cutoff, input.nowMillis, maxSize = 120)
            val notifCount10m = maxOf(input.notificationsLast10Min, lastNotificationCountTimestamps.size)
            val maxRepeatAlerts = senderAlertTimestamps.values.maxOfOrNull { q ->
                pruneDeque(q, cutoff, input.nowMillis, maxSize = 40)
                q.size
            } ?: 0
            val notifRecent = input.notificationArrivedRecently ||
                (lastAnyNotificationMillis in 1L..input.nowMillis && (input.nowMillis - lastAnyNotificationMillis) <= 90_000L)

            val enriched = input.copy(
                notificationArrivedRecently = notifRecent,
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

            // Update rolling risk sparkline & velocity trend
            val normRisk = (output.mathScores.adaptiveRiskScore / 100f).coerceIn(0f, 1f)
            riskHistory.addLast(normRisk)
            while (riskHistory.size > 12) {
                riskHistory.removeFirst()
            }
            _riskTrendFlow.value = riskHistory.toList()
            _riskVelocityFlow.value = computeVelocity(riskHistory)

            _decisionFlow.value = output
            return output
        }
    }

    private fun pruneDeque(q: ArrayDeque<Long>, cutoff: Long, nowMillis: Long, maxSize: Int) {
        while (q.isNotEmpty() && (q.first() < cutoff || q.first() > nowMillis)) {
            q.removeFirst()
        }
        while (q.size > maxSize) {
            q.removeFirst()
        }
    }

    private fun computeVelocity(samples: Collection<Float>): String {
        if (samples.size < 4) return "STEADY"
        val list = samples.toList()
        val half = list.size / 2
        val olderAvg = list.subList(0, half).average().toFloat()
        val recentAvg = list.subList(half, list.size).average().toFloat()
        val delta = recentAvg - olderAvg
        return when {
            delta >= 0.08f -> "RISING"
            delta <= -0.08f -> "COOLING"
            else -> "STEADY"
        }
    }

    fun resetLocalState() {
        synchronized(lock) {
            baseline = ApicPersonalBaseline()
            currentLevel = ApicControlLevel.NORMAL
            levelEnteredAtMillis = 0L
            lastNotificationCountTimestamps.clear()
            lastAnyNotificationMillis = 0L
            senderAlertTimestamps.clear()
            recentOutcomes.clear()
            riskHistory.clear()
            lastEvaluationAtMillis = 0L
            lastEvaluatedPackage = ""
            _riskTrendFlow.value = emptyList()
            _riskVelocityFlow.value = "STEADY"
            _decisionFlow.value = ApicDecisionEngine.evaluate(
                ApicTelemetryInput(nowMillis = System.currentTimeMillis())
            )
        }
    }
}
