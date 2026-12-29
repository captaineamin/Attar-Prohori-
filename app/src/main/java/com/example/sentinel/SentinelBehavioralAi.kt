package com.example.sentinel

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

enum class AnomalyAction {
    ALLOW,
    MONITOR,
    WARN_USER,
    QUARANTINE_NETWORK
}

data class TelemetryEvent(
    val appId: String,
    val timestampMillis: Long,
    val bytesUploaded: Long,
    val bytesDownloaded: Long,
    val destinationIpEntropy: Double,
    val isBackground: Boolean,
    val sensitiveApiFlag: Int = 0 // bitmask: 1=Camera, 2=Mic, 4=Location, 8=Accessibility, 16=Clipboard
)

data class AppBaselineStats(
    val appId: String,
    val sampleCount: Long = 0L,
    val meanUpload: Double = 0.0,
    val m2Upload: Double = 0.0,
    val meanDownload: Double = 0.0,
    val m2Download: Double = 0.0,
    val meanEntropy: Double = 1.5,
    val m2Entropy: Double = 0.0,
    val lastRiskScore: Int = 0,
    val lastSeenMillis: Long = 0L
) {
    val stdUpload: Double
        get() = if (sampleCount < 2L) max(meanUpload * 0.5, 50_000.0) else max(sqrt(m2Upload / (sampleCount - 1)), 25_000.0)
    val stdDownload: Double
        get() = if (sampleCount < 2L) max(meanDownload * 0.5, 100_000.0) else max(sqrt(m2Download / (sampleCount - 1)), 50_000.0)
    val stdEntropy: Double
        get() = if (sampleCount < 2L) 0.8 else max(sqrt(m2Entropy / (sampleCount - 1)), 0.35)
}

data class AnomalyVerdict(
    val appId: String,
    val riskScore: Int, // 0..100
    val action: AnomalyAction,
    val uploadZScore: Double,
    val entropyZScore: Double,
    val reasons: List<String>,
    val alertMessage: String
)

/**
 * Module 6 — On-Device Behavioral Anomaly Detection Engine (Zero-Day Guard).
 * Uses Welford's online 7-day rolling mean/variance baseline per app + lightweight
 * Isolation-Forest-style multi-factor scoring (0..100) with zero cloud calls.
 * Triggers immediate QUARANTINE_NETWORK whenever riskScore >= 80.
 */
class SentinelBehavioralAi(
    private val quarantineThreshold: Int = 80,
    private val warnThreshold: Int = 55
) {
    private val baselines = HashMap<String, AppBaselineStats>()
    private val recentAlerts = ArrayDeque<AnomalyVerdict>()
    private val windowMillis = 7L * 24L * 3600_000L

    @Synchronized
    fun loadBaselines(items: List<AppBaselineStats>) {
        items.forEach { baselines[it.appId] = it }
    }

    @Synchronized
    fun exportBaselines(): List<AppBaselineStats> = baselines.values.toList()

    @Synchronized
    fun recentAlerts(): List<AnomalyVerdict> = recentAlerts.toList()

    @Synchronized
    fun evaluateAndLearn(event: TelemetryEvent): AnomalyVerdict {
        val current = baselines[event.appId]?.takeIf {
            event.timestampMillis - it.lastSeenMillis <= windowMillis || it.lastSeenMillis == 0L
        } ?: AppBaselineStats(appId = event.appId)

        val reasons = mutableListOf<String>()
        val up = event.bytesUploaded.coerceAtLeast(0L).toDouble()
        val down = event.bytesDownloaded.coerceAtLeast(0L).toDouble()
        val ent = event.destinationIpEntropy.coerceIn(0.0, 8.0)

        // Z-score deviations against app's learned 7-day baseline
        val upZ = if (current.sampleCount >= 3L) {
            max(0.0, (up - current.meanUpload) / current.stdUpload)
        } else {
            // Cold-start conservative threshold (1 MB+ unexpected background spike)
            if (event.isBackground && up >= 1_500_000.0) 4.5 else up / 1_000_000.0
        }
        val entZ = if (current.sampleCount >= 3L) {
            max(0.0, (ent - current.meanEntropy) / current.stdEntropy)
        } else {
            max(0.0, (ent - 2.2) / 0.8)
        }

        // Lightweight Isolation-Forest-style weighted risk fusion (0..100)
        var score = 0.0
        val upComponent = min(42.0, upZ * 9.5)
        score += upComponent
        if (upZ >= 2.5) reasons.add("Upload spike (${formatZ(upZ)}σ above baseline)")

        if (event.isBackground && up >= 500_000.0) {
            score += 22.0
            reasons.add("High background data exfiltration")
        } else if (event.isBackground && up >= 150_000.0) {
            score += 10.0
            reasons.add("Unusual background upload")
        }

        val entropyComponent = min(20.0, entZ * 5.5)
        score += entropyComponent
        if (entZ >= 2.0 || ent >= 4.2) {
            reasons.add("High destination IP entropy (${formatZ(ent)})")
        }

        val apiCount = Integer.bitCount(event.sensitiveApiFlag)
        if (apiCount > 0) {
            val apiBonus = when {
                event.isBackground && (event.sensitiveApiFlag and FLAG_ACCESSIBILITY != 0) -> 28.0
                event.isBackground && apiCount >= 2 -> 24.0
                event.isBackground -> 16.0
                apiCount >= 2 -> 10.0
                else -> 5.0
            }
            score += apiBonus
            reasons.add("Sensitive API access (${decodeApiFlags(event.sensitiveApiFlag)})")
        }

        // Asymmetric upload/download ratio indicates potential exfiltration / C2 beacon
        if (up > 250_000.0 && up > down * 4.0) {
            score += 14.0
            reasons.add("Upload dominates download (>4x exfiltration ratio)")
        }

        val finalScore = score.toInt().coerceIn(0, 100)
        val action = when {
            finalScore >= quarantineThreshold -> AnomalyAction.QUARANTINE_NETWORK
            finalScore >= warnThreshold -> AnomalyAction.WARN_USER
            finalScore >= 30 -> AnomalyAction.MONITOR
            else -> AnomalyAction.ALLOW
        }

        val alertMsg = when (action) {
            AnomalyAction.QUARANTINE_NETWORK ->
                "Critical anomaly ($finalScore/100) in ${event.appId}: network quarantined automatically."
            AnomalyAction.WARN_USER ->
                "Suspicious behavior ($finalScore/100) in ${event.appId}: review permissions & traffic."
            AnomalyAction.MONITOR ->
                "Minor drift ($finalScore/100) observed in ${event.appId}."
            AnomalyAction.ALLOW ->
                "Normal behavior ($finalScore/100) for ${event.appId}."
        }

        // Only fold non-quarantined events into rolling baseline to prevent poisoning!
        val updated = if (action != AnomalyAction.QUARANTINE_NETWORK) {
            updateWelford(current, up, down, ent, finalScore, event.timestampMillis)
        } else {
            current.copy(lastRiskScore = finalScore, lastSeenMillis = event.timestampMillis)
        }
        baselines[event.appId] = updated

        val verdict = AnomalyVerdict(
            appId = event.appId,
            riskScore = finalScore,
            action = action,
            uploadZScore = upZ,
            entropyZScore = entZ,
            reasons = reasons.ifEmpty { listOf("Within 7-day learned baseline") },
            alertMessage = alertMsg
        )

        if (action == AnomalyAction.QUARANTINE_NETWORK || action == AnomalyAction.WARN_USER) {
            recentAlerts.addFirst(verdict)
            while (recentAlerts.size > 25) recentAlerts.removeLast()
        }

        return verdict
    }

    private fun updateWelford(
        prev: AppBaselineStats,
        up: Double,
        down: Double,
        ent: Double,
        risk: Int,
        timestampMillis: Long
    ): AppBaselineStats {
        val n = prev.sampleCount + 1L
        val dUp = up - prev.meanUpload
        val meanUp = prev.meanUpload + dUp / n
        val m2Up = prev.m2Upload + dUp * (up - meanUp)

        val dDown = down - prev.meanDownload
        val meanDown = prev.meanDownload + dDown / n
        val m2Down = prev.m2Download + dDown * (down - meanDown)

        val dEnt = ent - prev.meanEntropy
        val meanEnt = prev.meanEntropy + dEnt / n
        val m2Ent = prev.m2Entropy + dEnt * (ent - meanEnt)

        return AppBaselineStats(
            appId = prev.appId,
            sampleCount = n,
            meanUpload = meanUp,
            m2Upload = max(0.0, m2Up),
            meanDownload = meanDown,
            m2Download = max(0.0, m2Down),
            meanEntropy = meanEnt,
            m2Entropy = max(0.0, m2Ent),
            lastRiskScore = risk,
            lastSeenMillis = timestampMillis
        )
    }

    private fun decodeApiFlags(flags: Int): String = buildList {
        if (flags and FLAG_CAMERA != 0) add("Camera")
        if (flags and FLAG_MIC != 0) add("Mic")
        if (flags and FLAG_LOCATION != 0) add("Location")
        if (flags and FLAG_ACCESSIBILITY != 0) add("Accessibility")
        if (flags and FLAG_CLIPBOARD != 0) add("Clipboard")
    }.joinToString(", ")

    private fun formatZ(v: Double): String {
        val rounded = kotlin.math.round(abs(v) * 10.0) / 10.0
        return rounded.toString()
    }

    companion object {
        const val FLAG_CAMERA = 1
        const val FLAG_MIC = 2
        const val FLAG_LOCATION = 4
        const val FLAG_ACCESSIBILITY = 8
        const val FLAG_CLIPBOARD = 16
    }
}
