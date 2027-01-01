package com.example.ap_hif.integration

import kotlin.math.sqrt

/**
 * Pure-Kotlin lightweight record shapes for evaluating real on-device research metrics
 * specified in Section 4 of the AP-HIF Research & Invention Specification.
 */
data class HifEnergyMetricPoint(
    val timestampMillis: Long,
    val aeScore: Int,
    val rawScore: Double,
    val stateCode: String,
    val rawStateCode: String,
    val confidence: Double,
    val selfReportedFocus: Int?
)

data class HifSessionMetricPoint(
    val completed: Boolean,
    val overridden: Boolean
)

data class HifFeedbackMetricPoint(
    val feedbackType: String // "HELPFUL", "FALSE_ALARM", "OVERRIDE", "COMPLETED"
)

data class HifResearchMetricsReport(
    val sampleCount: Int,
    val pairedSelfReportCount: Int,
    val spearmanRho: Double?,                // AE_t vs self-reported 1..5 focus
    val smoothedTransitionsPerHour: Double,  // With hysteresis + EWMA
    val rawTransitionsPerHour: Double,       // Ablation baseline (no hysteresis/EWMA)
    val flappingReductionPercent: Int,       // % reduction from smoothing/hysteresis
    val intentSessionCount: Int,
    val overrideRatePercent: Int,            // Target < 25%
    val completionRatePercent: Int,
    val helpfulFeedbackCount: Int,
    val falseAlarmCount: Int,
    val averageConfidencePercent: Int,
    val averageAeScore: Int
)

object HifEvaluationMetricsEngine {

    fun compute(
        samplesNewestFirst: List<HifEnergyMetricPoint>,
        sessions: List<HifSessionMetricPoint>,
        feedback: List<HifFeedbackMetricPoint>
    ): HifResearchMetricsReport {
        val samples = samplesNewestFirst.sortedBy { it.timestampMillis }
        val paired = samples.mapNotNull { s ->
            val focus = s.selfReportedFocus
            if (focus != null && focus in 1..5) s.aeScore.toDouble() to focus.toDouble() else null
        }
        val rho = if (paired.size >= 3) {
            spearmanCorrelation(
                x = paired.map { it.first },
                y = paired.map { it.second }
            )
        } else null

        val durationHours = if (samples.size >= 2) {
            ((samples.last().timestampMillis - samples.first().timestampMillis) / 3_600_000.0)
                .coerceAtLeast(1.0 / 6.0) // minimum 10 min window avoids absurd blow-up
        } else 1.0

        var smoothedTransitions = 0
        var rawTransitions = 0
        for (i in 1 until samples.size) {
            if (samples[i].stateCode != samples[i - 1].stateCode) smoothedTransitions++
            if (samples[i].rawStateCode != samples[i - 1].rawStateCode) rawTransitions++
        }

        val smoothedRate = if (samples.size >= 2) smoothedTransitions / durationHours else 0.0
        val rawRate = if (samples.size >= 2) rawTransitions / durationHours else 0.0
        val reductionPct = if (rawTransitions > 0) {
            (((rawTransitions - smoothedTransitions).toDouble() / rawTransitions) * 100.0)
                .toInt()
                .coerceIn(0, 100)
        } else 0

        val totalSessions = sessions.size
        val overrideCount = sessions.count { it.overridden }
        val completedCount = sessions.count { it.completed }
        val overrideRate = if (totalSessions > 0) ((overrideCount * 100.0) / totalSessions).toInt() else 0
        val completionRate = if (totalSessions > 0) ((completedCount * 100.0) / totalSessions).toInt() else 0

        val helpful = feedback.count { it.feedbackType == "HELPFUL" }
        val falseAlarm = feedback.count { it.feedbackType == "FALSE_ALARM" }

        val avgConf = if (samples.isNotEmpty()) {
            (samples.map { it.confidence }.average() * 100.0).toInt().coerceIn(0, 100)
        } else 0
        val avgAe = if (samples.isNotEmpty()) {
            samples.map { it.aeScore }.average().toInt().coerceIn(0, 100)
        } else 0

        return HifResearchMetricsReport(
            sampleCount = samples.size,
            pairedSelfReportCount = paired.size,
            spearmanRho = rho,
            smoothedTransitionsPerHour = smoothedRate,
            rawTransitionsPerHour = rawRate,
            flappingReductionPercent = reductionPct,
            intentSessionCount = totalSessions,
            overrideRatePercent = overrideRate,
            completionRatePercent = completionRate,
            helpfulFeedbackCount = helpful,
            falseAlarmCount = falseAlarm,
            averageConfidencePercent = avgConf,
            averageAeScore = avgAe
        )
    }

    /**
     * Exact Spearman rank-order correlation handling tied ranks via average rank.
     */
    internal fun spearmanCorrelation(x: List<Double>, y: List<Double>): Double? {
        if (x.size != y.size || x.size < 3) return null
        val rx = rankWithTies(x)
        val ry = rankWithTies(y)
        val meanX = rx.average()
        val meanY = ry.average()
        var num = 0.0
        var denX = 0.0
        var denY = 0.0
        for (i in rx.indices) {
            val dx = rx[i] - meanX
            val dy = ry[i] - meanY
            num += dx * dy
            denX += dx * dx
            denY += dy * dy
        }
        val den = sqrt(denX * denY)
        return if (den > 1e-9) (num / den).coerceIn(-1.0, 1.0) else null
    }

    private fun rankWithTies(values: List<Double>): DoubleArray {
        val indexed = values.mapIndexed { idx, v -> idx to v }.sortedBy { it.second }
        val ranks = DoubleArray(values.size)
        var i = 0
        while (i < indexed.size) {
            var j = i
            while (j + 1 < indexed.size && indexed[j + 1].second == indexed[i].second) {
                j++
            }
            val avgRank = (i + j) / 2.0 + 1.0
            for (k in i..j) {
                ranks[indexed[k].first] = avgRank
            }
            i = j + 1
        }
        return ranks
    }
}
