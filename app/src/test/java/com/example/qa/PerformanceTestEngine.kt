package com.example.qa

import com.example.engine.AdultFilterEngine
import com.example.parental.ParentalPinHelper
import com.example.soldier.PrayerMadhab
import com.example.soldier.PrayerTimeEngine
import java.io.File
import kotlin.math.roundToLong

/**
 * Runs deterministic JVM micro-benchmarks on core logic engines and tracks
 * regression budgets against qa/benchmark_baseline.json. Device-only metrics
 * (cold/warm startup, UI frame rendering, battery, background service overhead)
 * are explicitly reported NOT_TESTED until executed on real hardware/emulator.
 */
object PerformanceTestEngine {

    private fun measureAvgMs(warmupRuns: Int = 2, measuredRuns: Int = 5, block: () -> Unit): Pair<Double, Long> {
        repeat(warmupRuns) { block() }
        val runtime = Runtime.getRuntime()
        val beforeMem = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
        val durations = mutableListOf<Double>()
        repeat(measuredRuns) {
            val start = System.nanoTime()
            block()
            val end = System.nanoTime()
            durations += (end - start) / 1_000_000.0
        }
        val afterMem = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
        val avgMs = durations.average()
        val deltaKb = ((afterMem - beforeMem) / 1024L).coerceAtLeast(0L)
        return ((avgMs * 100.0).roundToLong() / 100.0) to deltaKb
    }

    fun runBenchmarks(rootDir: File): Pair<QaEngineReport, List<BenchmarkMetric>> {
        val baselineFile = File(rootDir, "qa/benchmark_baseline.json")
        val baselineText = if (baselineFile.exists()) baselineFile.readText() else ""
        fun budgetFor(id: String, defaultMs: Double): Double {
            val parsed = Regex(""""$id"\s*:\s*([0-9]+(?:\.[0-9]+)?)""").find(baselineText)?.groupValues?.get(1)?.toDoubleOrNull()
            return if (parsed != null) (parsed * 2.5).coerceAtLeast(defaultMs) else defaultMs
        }

        val metrics = mutableListOf<BenchmarkMetric>()

        // 1. Adult URL filtering (1,000 URL evaluations)
        val urls = listOf(
            "https://www.khanacademy.org/math",
            "https://en.wikipedia.org/wiki/Algorithms",
            "https://www.instagram.com/reels/abc",
            "https://example.com/study-notes",
            "https://www.youtube.com/watch?v=123"
        )
        val (filterMs, filterMem) = measureAvgMs {
            repeat(200) {
                for (u in urls) AdultFilterEngine.evaluateWebsiteAllowlist(u, setOf("khanacademy.org", "wikipedia.org"))
            }
        }
        val filterBudget = budgetFor("bench_url_filter_1000", 250.0)
        metrics += BenchmarkMetric(
            id = "bench_url_filter_1000",
            name = "URL Allowlist Filter (1,000 checks)",
            scope = "JVM",
            valueMs = filterMs,
            budgetMs = filterBudget,
            memoryDeltaKb = filterMem,
            status = if (filterMs <= filterBudget) QaStatus.PASS else QaStatus.FAIL,
            notes = "Measured locally on JVM (avg of 5 runs after 2 warmups)."
        )

        // 2. Reels node evaluation (1,000 checks)
        val (reelsMs, reelsMem) = measureAvgMs {
            repeat(1000) {
                AdultFilterEngine.evaluateReelsNodes(
                    packageName = "com.instagram.android",
                    viewIds = listOf("com.instagram.android:id/clips_viewer_view_pager"),
                    texts = listOf("Watch Reels")
                )
            }
        }
        val reelsBudget = budgetFor("bench_reels_eval_1000", 200.0)
        metrics += BenchmarkMetric(
            id = "bench_reels_eval_1000",
            name = "Reels Node Classifier (1,000 checks)",
            scope = "JVM",
            valueMs = reelsMs,
            budgetMs = reelsBudget,
            memoryDeltaKb = reelsMem,
            status = if (reelsMs <= reelsBudget) QaStatus.PASS else QaStatus.FAIL,
            notes = "Measured locally on JVM (avg of 5 runs after 2 warmups)."
        )

        // 3. Offline annual prayer time schedule (365 days)
        val (prayerMs, prayerMem) = measureAvgMs(warmupRuns = 1, measuredRuns = 3) {
            PrayerTimeEngine.calculateAnnualScheduleOffline(
                year = 2026,
                city = "Dhaka",
                country = "Bangladesh",
                countryCode = "BD",
                latitude = 23.8103,
                longitude = 90.4125,
                timezoneId = "Asia/Dhaka",
                methodId = 1,
                madhab = PrayerMadhab.HANAFI
            )
        }
        val prayerBudget = budgetFor("bench_prayer_annual_365", 1500.0)
        metrics += BenchmarkMetric(
            id = "bench_prayer_annual_365",
            name = "Offline Prayer Calendar (365 days)",
            scope = "JVM",
            valueMs = prayerMs,
            budgetMs = prayerBudget,
            memoryDeltaKb = prayerMem,
            status = if (prayerMs <= prayerBudget) QaStatus.PASS else QaStatus.FAIL,
            notes = "Astronomical offline calculation for Dhaka (avg of 3 runs)."
        )

        // 4. Parental PIN PBKDF2 hashing latency (100,000 iterations)
        val salt = ParentalPinHelper.generateSalt()
        val (pinMs, pinMem) = measureAvgMs(warmupRuns = 1, measuredRuns = 3) {
            ParentalPinHelper.hashPin("4829", salt)
        }
        val pinBudget = budgetFor("bench_parental_pbkdf2", 1500.0)
        metrics += BenchmarkMetric(
            id = "bench_parental_pbkdf2",
            name = "Parental PIN PBKDF2-SHA256 (100k iter)",
            scope = "JVM",
            valueMs = pinMs,
            budgetMs = pinBudget,
            memoryDeltaKb = pinMem,
            status = if (pinMs <= pinBudget) QaStatus.PASS else QaStatus.FAIL,
            notes = "Intentionally slow KDF budget balances brute-force resistance with UX latency."
        )

        // Device-only benchmarks (HONESTLY marked NOT_TESTED without hardware/Macrobenchmark)
        val deviceOnly = listOf(
            "bench_cold_startup" to "Cold App Startup (Macrobenchmark)",
            "bench_warm_startup" to "Warm App Startup (Macrobenchmark)",
            "bench_ui_frame_rendering" to "UI Rendering / Frame Jank (Perfetto)",
            "bench_memory_pss_device" to "On-Device Memory PSS / Leak Check",
            "bench_battery_drain" to "Battery Usage & Doze Impact (Battery Historian)",
            "bench_bg_service_overhead" to "Accessibility & VPN Service CPU Overhead"
        )
        deviceOnly.forEach { (id, label) ->
            metrics += BenchmarkMetric(
                id = id,
                name = label,
                scope = "DEVICE",
                valueMs = null,
                budgetMs = null,
                memoryDeltaKb = null,
                status = QaStatus.NOT_TESTED,
                notes = "Requires physical Android hardware or CI KVM emulator Macrobenchmark run."
            )
        }

        val checks = metrics.map { m ->
            QaCheckResult(
                id = m.id,
                title = m.name,
                category = QaCategory.PERFORMANCE,
                status = m.status,
                severity = if (m.scope == "JVM") QaSeverity.MEDIUM else QaSeverity.LOW,
                evidence = if (m.valueMs != null) {
                    "avg=${m.valueMs}ms (budget=${m.budgetMs}ms, heapDelta=${m.memoryDeltaKb}KB)"
                } else {
                    m.notes
                },
                requiredForRelease = false,
                remediation = if (m.status == QaStatus.FAIL) "Investigate regression against qa/benchmark_baseline.json." else ""
            )
        }

        return QaEngineReport("PerformanceTestEngine", QaCategory.PERFORMANCE, checks) to metrics
    }
}
