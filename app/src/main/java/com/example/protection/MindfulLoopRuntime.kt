package com.example.protection

import com.example.engine.MindfulLoopGuardEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * Thread-safe in-memory real-time tracker connecting GuardAccessibilityService,
 * GuardNotificationListenerService, and the Smart Impulse Control (SIC) dashboard.
 */
object MindfulLoopRuntime {

    private val lock = Any()
    private var window = MindfulLoopGuardEngine.BehaviorWindow()
    private var lastInterventionMillis: Long = 0L
    private var lastTapPersistMillis: Long = 0L
    private val bypassUntilByPkg = ConcurrentHashMap<String, Long>()

    private val _evaluationFlow = MutableStateFlow(
        MindfulLoopGuardEngine.evaluate(window, System.currentTimeMillis())
    )
    val evaluationFlow: StateFlow<MindfulLoopGuardEngine.Evaluation> = _evaluationFlow.asStateFlow()

    private val _cooldownUntilFlow = MutableStateFlow(0L)
    val cooldownUntilFlow: StateFlow<Long> = _cooldownUntilFlow.asStateFlow()

    private val _lastInterventionAtFlow = MutableStateFlow(0L)
    val lastInterventionAtFlow: StateFlow<Long> = _lastInterventionAtFlow.asStateFlow()

    fun recordNotificationReceived(nowMillis: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            window = MindfulLoopGuardEngine.recordNotificationReceived(window, nowMillis)
        }
    }

    fun onScreenWake(
        nowMillis: Long,
        sensitivity: MindfulLoopGuardEngine.Sensitivity,
        lateNightBoost: Boolean,
        hourlyHabitCounts: List<Int> = emptyList(),
        baseCooldownMinutes: Int = 2
    ): Pair<MindfulLoopGuardEngine.Evaluation, Boolean> {
        return synchronized(lock) {
            val (next, unprompted) = MindfulLoopGuardEngine.recordPickup(window, nowMillis)
            window = next
            val eval = MindfulLoopGuardEngine.evaluate(
                window = window,
                nowMillis = nowMillis,
                sensitivity = sensitivity,
                lateNightBoostEnabled = lateNightBoost,
                hourlyHabitCounts = hourlyHabitCounts,
                baseCooldownMinutes = baseCooldownMinutes
            )
            _evaluationFlow.value = eval
            eval to unprompted
        }
    }

    fun onScreenOff(
        nowMillis: Long,
        sensitivity: MindfulLoopGuardEngine.Sensitivity,
        lateNightBoost: Boolean,
        hourlyHabitCounts: List<Int> = emptyList(),
        baseCooldownMinutes: Int = 2
    ): Pair<MindfulLoopGuardEngine.Evaluation, Boolean> {
        return synchronized(lock) {
            val (next, isGhost) = MindfulLoopGuardEngine.recordScreenOff(window, nowMillis)
            window = next
            val eval = MindfulLoopGuardEngine.evaluate(
                window = window,
                nowMillis = nowMillis,
                sensitivity = sensitivity,
                lateNightBoostEnabled = lateNightBoost,
                hourlyHabitCounts = hourlyHabitCounts,
                baseCooldownMinutes = baseCooldownMinutes
            )
            _evaluationFlow.value = eval
            eval to isGhost
        }
    }

    fun onAppSwitch(
        packageName: String,
        ownPackageName: String,
        nowMillis: Long,
        sensitivity: MindfulLoopGuardEngine.Sensitivity,
        lateNightBoost: Boolean,
        hourlyHabitCounts: List<Int> = emptyList(),
        baseCooldownMinutes: Int = 2
    ): MindfulLoopGuardEngine.Evaluation {
        return synchronized(lock) {
            window = MindfulLoopGuardEngine.recordAppSwitch(window, packageName, nowMillis, ownPackageName)
            val eval = MindfulLoopGuardEngine.evaluate(
                window = window,
                nowMillis = nowMillis,
                sensitivity = sensitivity,
                lateNightBoostEnabled = lateNightBoost,
                hourlyHabitCounts = hourlyHabitCounts,
                currentPackageName = packageName,
                ownPackageName = ownPackageName,
                baseCooldownMinutes = baseCooldownMinutes
            )
            _evaluationFlow.value = eval
            eval
        }
    }

    fun onInteraction(
        isScroll: Boolean,
        nowMillis: Long,
        sensitivity: MindfulLoopGuardEngine.Sensitivity,
        lateNightBoost: Boolean,
        hourlyHabitCounts: List<Int> = emptyList(),
        baseCooldownMinutes: Int = 2
    ): MindfulLoopGuardEngine.Evaluation? {
        return synchronized(lock) {
            window = MindfulLoopGuardEngine.recordInteraction(window, isScroll, nowMillis)
            if (nowMillis - lastTapPersistMillis < 600L) {
                return@synchronized null
            }
            lastTapPersistMillis = nowMillis
            val eval = MindfulLoopGuardEngine.evaluate(
                window = window,
                nowMillis = nowMillis,
                sensitivity = sensitivity,
                lateNightBoostEnabled = lateNightBoost,
                hourlyHabitCounts = hourlyHabitCounts,
                baseCooldownMinutes = baseCooldownMinutes
            )
            _evaluationFlow.value = eval
            eval
        }
    }

    fun refresh(
        nowMillis: Long,
        sensitivity: MindfulLoopGuardEngine.Sensitivity,
        lateNightBoost: Boolean,
        hourlyHabitCounts: List<Int> = emptyList(),
        currentPackageName: String = "",
        ownPackageName: String = "",
        baseCooldownMinutes: Int = 2
    ): MindfulLoopGuardEngine.Evaluation {
        return synchronized(lock) {
            window = MindfulLoopGuardEngine.pruneWindow(window, nowMillis)
            val eval = MindfulLoopGuardEngine.evaluate(
                window = window,
                nowMillis = nowMillis,
                sensitivity = sensitivity,
                lateNightBoostEnabled = lateNightBoost,
                hourlyHabitCounts = hourlyHabitCounts,
                currentPackageName = currentPackageName,
                ownPackageName = ownPackageName,
                baseCooldownMinutes = baseCooldownMinutes
            )
            _evaluationFlow.value = eval
            if (_cooldownUntilFlow.value in 1L..nowMillis) {
                _cooldownUntilFlow.value = 0L
            }
            eval
        }
    }

    fun grantPackageBypass(packageName: String, durationMinutes: Int, nowMillis: Long = System.currentTimeMillis()) {
        if (durationMinutes <= 0) return
        bypassUntilByPkg[packageName] = nowMillis + durationMinutes.toLong() * 60_000L
    }

    fun isPackageBypassed(packageName: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val until = bypassUntilByPkg[packageName] ?: return false
        if (nowMillis >= until) {
            bypassUntilByPkg.remove(packageName)
            return false
        }
        return true
    }

    fun canTriggerIntervention(nowMillis: Long, minGapMs: Long = 25_000L): Boolean {
        return nowMillis - lastInterventionMillis >= minGapMs
    }

    fun markInterventionShown(nowMillis: Long) {
        synchronized(lock) {
            window = MindfulLoopGuardEngine.recordInterventionTriggered(window, nowMillis)
        }
        lastInterventionMillis = nowMillis
        _lastInterventionAtFlow.value = nowMillis
    }

    fun startCooldown(durationMinutes: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        val until = nowMillis + durationMinutes.coerceIn(1, 30).toLong() * 60_000L
        _cooldownUntilFlow.value = until
        return until
    }

    fun syncPersistedCooldown(cooldownUntilMillis: Long, nowMillis: Long = System.currentTimeMillis()) {
        _cooldownUntilFlow.value = if (cooldownUntilMillis > nowMillis) cooldownUntilMillis else 0L
    }

    fun resetLiveWindow() {
        synchronized(lock) {
            window = MindfulLoopGuardEngine.BehaviorWindow()
            lastInterventionMillis = 0L
            bypassUntilByPkg.clear()
            _cooldownUntilFlow.value = 0L
            _evaluationFlow.value = MindfulLoopGuardEngine.evaluate(window, System.currentTimeMillis())
        }
    }
}
