package com.example.qa

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class QaCheckSnapshot(
    val id: String,
    val title: String,
    val category: String,
    val status: String,
    val severity: String,
    val evidence: String,
    val requiredForRelease: Boolean,
    val remediation: String
)

data class QaEngineSnapshot(
    val engineName: String,
    val category: String,
    val status: String,
    val passed: Int,
    val failed: Int,
    val blocked: Int,
    val notTested: Int,
    val checks: List<QaCheckSnapshot>
)

data class QaBenchmarkSnapshot(
    val id: String,
    val name: String,
    val scope: String,
    val valueMs: Double?,
    val budgetMs: Double?,
    val memoryDeltaKb: Long?,
    val status: String,
    val notes: String
)

data class QaDeviceMatrixSnapshot(
    val apiLevel: Int,
    val androidVersion: String,
    val role: String,
    val status: String,
    val notes: String
)

data class QaHistoryEntrySnapshot(
    val auditTimestampIso: String,
    val appVersionName: String,
    val appVersionCode: Int,
    val releaseReadiness: String,
    val passedCases: Int,
    val failedCases: Int,
    val notTestedCases: Int,
    val criticalSecurityVulns: Int,
    val junitPassed: Int,
    val junitTotal: Int
)

data class QaSnapshot(
    val appVersionName: String,
    val appVersionCode: Int,
    val auditTimestampIso: String,
    val buildStatus: String,
    val regressionStatus: String,
    val totalCases: Int,
    val passedCases: Int,
    val failedCases: Int,
    val blockedCases: Int,
    val notTestedCases: Int,
    val openBugs: Int,
    val criticalSecurityVulns: Int,
    val releaseReadiness: String,
    val blockingReasons: List<String>,
    val junitPassed: Int,
    val junitTotal: Int,
    val junitSuites: Int,
    val junitFailures: Int,
    val lintStatus: String,
    val engines: List<QaEngineSnapshot>,
    val benchmarks: List<QaBenchmarkSnapshot>,
    val deviceMatrix: List<QaDeviceMatrixSnapshot>,
    val history: List<QaHistoryEntrySnapshot>
)

object QualityReportLoader {
    private const val ASSET_NAME = "qa_latest_report.json"

    fun loadLatest(context: Context): QaSnapshot? {
        return try {
            val raw = context.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseJson(raw)
        } catch (_: Exception) {
            null
        }
    }

    internal fun parseJson(raw: String): QaSnapshot {
        val root = JSONObject(raw)
        val junitObj = root.optJSONObject("junitTotals")
        val lintObj = root.optJSONObject("lintSummary")
        val lintStatus = when {
            lintObj == null -> "NOT_TESTED"
            lintObj.optInt("errors", -1) < 0 -> "NOT_TESTED"
            lintObj.optInt("errors", 0) == 0 -> "PASS (${lintObj.optInt("warnings", 0)} warn)"
            else -> "FAIL (${lintObj.optInt("errors", 0)} err)"
        }

        val reasons = buildList {
            val arr = root.optJSONArray("blockingReasons") ?: JSONArray()
            for (i in 0 until arr.length()) add(arr.optString(i))
        }

        val engines = buildList {
            val arr = root.optJSONArray("engines") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val e = arr.optJSONObject(i) ?: continue
                val checks = buildList {
                    val ca = e.optJSONArray("checks") ?: JSONArray()
                    for (j in 0 until ca.length()) {
                        val c = ca.optJSONObject(j) ?: continue
                        add(
                            QaCheckSnapshot(
                                id = c.optString("id"),
                                title = c.optString("title"),
                                category = c.optString("category"),
                                status = c.optString("status"),
                                severity = c.optString("severity"),
                                evidence = c.optString("evidence"),
                                requiredForRelease = c.optBoolean("requiredForRelease", false),
                                remediation = c.optString("remediation")
                            )
                        )
                    }
                }
                add(
                    QaEngineSnapshot(
                        engineName = e.optString("engineName"),
                        category = e.optString("category"),
                        status = e.optString("status"),
                        passed = e.optInt("passed"),
                        failed = e.optInt("failed"),
                        blocked = e.optInt("blocked"),
                        notTested = e.optInt("notTested"),
                        checks = checks
                    )
                )
            }
        }

        val benchmarks = buildList {
            val arr = root.optJSONArray("benchmarks") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val b = arr.optJSONObject(i) ?: continue
                add(
                    QaBenchmarkSnapshot(
                        id = b.optString("id"),
                        name = b.optString("name"),
                        scope = b.optString("scope"),
                        valueMs = if (b.isNull("valueMs")) null else b.optDouble("valueMs"),
                        budgetMs = if (b.isNull("budgetMs")) null else b.optDouble("budgetMs"),
                        memoryDeltaKb = if (b.isNull("memoryDeltaKb")) null else b.optLong("memoryDeltaKb"),
                        status = b.optString("status"),
                        notes = b.optString("notes")
                    )
                )
            }
        }

        val matrix = buildList {
            val arr = root.optJSONArray("deviceMatrix") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val d = arr.optJSONObject(i) ?: continue
                add(
                    QaDeviceMatrixSnapshot(
                        apiLevel = d.optInt("apiLevel"),
                        androidVersion = d.optString("androidVersion"),
                        role = d.optString("role"),
                        status = d.optString("status"),
                        notes = d.optString("notes")
                    )
                )
            }
        }

        val history = buildList {
            val arr = root.optJSONArray("history") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val h = arr.optJSONObject(i) ?: continue
                add(
                    QaHistoryEntrySnapshot(
                        auditTimestampIso = h.optString("auditTimestampIso"),
                        appVersionName = h.optString("appVersionName"),
                        appVersionCode = h.optInt("appVersionCode"),
                        releaseReadiness = h.optString("releaseReadiness"),
                        passedCases = h.optInt("passedCases"),
                        failedCases = h.optInt("failedCases"),
                        notTestedCases = h.optInt("notTestedCases"),
                        criticalSecurityVulns = h.optInt("criticalSecurityVulns"),
                        junitPassed = h.optInt("junitPassed"),
                        junitTotal = h.optInt("junitTotal")
                    )
                )
            }
        }

        return QaSnapshot(
            appVersionName = root.optString("appVersionName"),
            appVersionCode = root.optInt("appVersionCode"),
            auditTimestampIso = root.optString("auditTimestampIso"),
            buildStatus = root.optString("buildStatus"),
            regressionStatus = root.optString("regressionStatus"),
            totalCases = root.optInt("totalCases"),
            passedCases = root.optInt("passedCases"),
            failedCases = root.optInt("failedCases"),
            blockedCases = root.optInt("blockedCases"),
            notTestedCases = root.optInt("notTestedCases"),
            openBugs = root.optInt("openBugs"),
            criticalSecurityVulns = root.optInt("criticalSecurityVulns"),
            releaseReadiness = root.optString("releaseReadiness"),
            blockingReasons = reasons,
            junitPassed = junitObj?.optInt("passed", 0) ?: 0,
            junitTotal = junitObj?.optInt("tests", 0) ?: 0,
            junitSuites = junitObj?.optInt("suites", 0) ?: 0,
            junitFailures = junitObj?.optInt("failures", 0) ?: 0,
            lintStatus = lintStatus,
            engines = engines,
            benchmarks = benchmarks,
            deviceMatrix = matrix,
            history = history
        )
    }

    fun toMarkdownReport(snapshot: QaSnapshot): String = buildString {
        appendLine("# Attar Prohori — Quality Control Center Report")
        appendLine("- Audit Date: ${snapshot.auditTimestampIso}")
        appendLine("- Version: v${snapshot.appVersionName} (code ${snapshot.appVersionCode})")
        appendLine("- Release Readiness: **${snapshot.releaseReadiness}**")
        appendLine("- Build: ${snapshot.buildStatus} | Regression: ${snapshot.regressionStatus} | Lint: ${snapshot.lintStatus}")
        appendLine("- Unit/Robolectric Tests: ${snapshot.junitPassed}/${snapshot.junitTotal} (${snapshot.junitSuites} suites, ${snapshot.junitFailures} failed)")
        appendLine("- Gate Checks: ${snapshot.passedCases} passed, ${snapshot.failedCases} failed, ${snapshot.blockedCases} blocked, ${snapshot.notTestedCases} not tested")
        appendLine("- Critical Security Vulnerabilities: ${snapshot.criticalSecurityVulns}")
        if (snapshot.blockingReasons.isNotEmpty()) {
            appendLine("\n## Blocking Reasons")
            snapshot.blockingReasons.forEach { appendLine("- $it") }
        }
        appendLine("\n## Engines")
        snapshot.engines.forEach { e ->
            appendLine("- ${e.engineName}: ${e.status} (${e.passed} pass / ${e.failed} fail / ${e.notTested} not tested)")
        }
        appendLine("\n## Benchmarks")
        snapshot.benchmarks.forEach { b ->
            val v = b.valueMs?.let { "${it}ms" } ?: "NOT TESTED"
            appendLine("- ${b.name} [${b.scope}]: $v (${b.status})")
        }
    }
}
