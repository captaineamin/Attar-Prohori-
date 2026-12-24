package com.example.qa

import com.example.data.remote.AdminConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Permanent Quality Gate verification suite executed on every Gradle test run.
 * Runs all 7 modular engines, verifies the Release Gate cannot be bypassed for
 * critical security issues, and emits a real JSON audit artifact to
 * app/build/reports/qa/quality_gate_report.json.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QualityGatePipelineTest {

    @Test
    fun `quality gate executes all 7 engines and enforces zero critical failures`() {
        val rootDir = QaWorkspaceLocator.resolveProjectRoot()
        val featureReport = FeatureTestEngine.evaluate(rootDir)
        val securityReport = SecurityAuditEngine.evaluate(rootDir)
        val uiUxReport = UIUXVerificationEngine.evaluate(rootDir)
        val (perfReport, benchmarks) = PerformanceTestEngine.runBenchmarks(rootDir)
        val (regressionReport, regressionFeatures) = RegressionTestEngine.evaluate(rootDir)
        val deviceReport = DeviceCompatibilityEngine.evaluate(rootDir)
        val deviceMatrix = DeviceCompatibilityEngine.buildDefaultMatrix()

        val engines = listOf(
            featureReport,
            securityReport,
            uiUxReport,
            perfReport,
            regressionReport,
            deviceReport
        )

        val decision = ReleaseGateController.evaluate(
            engines = engines,
            buildStatus = QaStatus.PASS
        )

        val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val report = QualityGateReport(
            appVersionName = "4.0",
            appVersionCode = 21,
            auditTimestampIso = isoFmt.format(Date()),
            buildStatus = QaStatus.PASS,
            regressionStatus = regressionReport.overallStatus,
            engines = engines,
            regressionFeatures = regressionFeatures,
            benchmarks = benchmarks,
            deviceMatrix = deviceMatrix,
            decision = decision
        )

        val outFile = File(rootDir, "app/build/reports/qa/quality_gate_report.json")
        outFile.parentFile?.mkdirs()
        outFile.writeText(QaJsonWriter.writeReport(report))

        assertTrue("Expected zero critical security failures but got: ${decision.blockingReasons}", decision.criticalSecurityFailures == 0)
        assertTrue("Expected zero critical functional failures but got: ${decision.blockingReasons}", decision.criticalFunctionalFailures == 0)
        assertTrue("Expected zero required privacy failures but got: ${decision.blockingReasons}", decision.requiredPrivacyFailures == 0)
        assertTrue("Release gate blocked unexpectedly: ${decision.blockingReasons}", decision.readiness != ReleaseReadiness.BLOCKED)
    }

    @Test
    fun `release gate never allows exception to bypass critical security vulnerability`() {
        val fakeCriticalSecurityReport = QaEngineReport(
            engineName = "SecurityAuditEngine",
            category = QaCategory.SECURITY,
            checks = listOf(
                QaCheckResult(
                    id = "sec_hardcoded_secrets",
                    title = "Hardcoded Secret Detected",
                    category = QaCategory.SECURITY,
                    status = QaStatus.FAIL,
                    severity = QaSeverity.CRITICAL,
                    evidence = "Simulated unit test check"
                )
            )
        )
        val attemptedBypass = ReleaseExceptionRecord(
            id = "ex_test_1",
            checkId = "sec_hardcoded_secrets",
            approvedByEmail = AdminConfig.ADMIN_EMAIL,
            reason = "Attempting temporary waiver during unit test",
            riskSummary = "Critical key exposure risk",
            approvedAtMillis = System.currentTimeMillis(),
            expiresAtMillis = System.currentTimeMillis() + 86_400_000L
        )
        val decision = ReleaseGateController.evaluate(
            engines = listOf(fakeCriticalSecurityReport),
            buildStatus = QaStatus.PASS,
            exceptions = listOf(attemptedBypass)
        )
        assertEquals(ReleaseReadiness.BLOCKED, decision.readiness)
        assertEquals(1, decision.criticalSecurityFailures)
        assertTrue(decision.appliedExceptions.isEmpty())
        assertTrue(decision.rejectedExceptions.any { it.contains("REFUSED") })
    }

    @Test
    fun `release gate permits documented owner exception only for non-critical required check`() {
        val fakeHighPrivacyReport = QaEngineReport(
            engineName = "SecurityAuditEngine",
            category = QaCategory.SECURITY,
            checks = listOf(
                QaCheckResult(
                    id = "sec_backup_policy",
                    title = "Backup Exclusion Reminder",
                    category = QaCategory.SECURITY,
                    status = QaStatus.FAIL,
                    severity = QaSeverity.HIGH,
                    evidence = "Simulated unit test check",
                    requiredForRelease = true
                )
            )
        )
        val validOwnerException = ReleaseExceptionRecord(
            id = "ex_test_2",
            checkId = "sec_backup_policy",
            approvedByEmail = AdminConfig.ADMIN_EMAIL,
            reason = "Temporary staging verification build waiver",
            riskSummary = "Low risk on internal QA device only",
            approvedAtMillis = System.currentTimeMillis(),
            expiresAtMillis = System.currentTimeMillis() + 86_400_000L
        )
        val unauthorizedException = validOwnerException.copy(
            id = "ex_test_3",
            approvedByEmail = "random.user@example.com"
        )

        val blocked = ReleaseGateController.evaluate(
            engines = listOf(fakeHighPrivacyReport),
            buildStatus = QaStatus.PASS,
            exceptions = listOf(unauthorizedException)
        )
        assertEquals(ReleaseReadiness.BLOCKED, blocked.readiness)

        val allowed = ReleaseGateController.evaluate(
            engines = listOf(fakeHighPrivacyReport),
            buildStatus = QaStatus.PASS,
            exceptions = listOf(validOwnerException)
        )
        assertEquals(ReleaseReadiness.READY_WITH_EXCEPTIONS, allowed.readiness)
        assertEquals(1, allowed.appliedExceptions.size)
    }
}

private object QaJsonWriter {
    private fun esc(s: String): String = buildString {
        for (c in s) {
            when (c) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (c.code < 0x20) append("\\u%04x".format(c.code)) else append(c)
            }
        }
    }

    fun writeReport(r: QualityGateReport): String = buildString {
        append("{\n")
        append("""  "schemaVersion": ${r.schemaVersion},""").append('\n')
        append("""  "appVersionName": "${esc(r.appVersionName)}",""").append('\n')
        append("""  "appVersionCode": ${r.appVersionCode},""").append('\n')
        append("""  "auditTimestampIso": "${esc(r.auditTimestampIso)}",""").append('\n')
        append("""  "buildStatus": "${r.buildStatus.name}",""").append('\n')
        append("""  "regressionStatus": "${r.regressionStatus.name}",""").append('\n')
        append("""  "totalCases": ${r.totalCases},""").append('\n')
        append("""  "passedCases": ${r.passedCases},""").append('\n')
        append("""  "failedCases": ${r.failedCases},""").append('\n')
        append("""  "blockedCases": ${r.blockedCases},""").append('\n')
        append("""  "notTestedCases": ${r.notTestedCases},""").append('\n')
        append("""  "openBugs": ${r.openBugs},""").append('\n')
        append("""  "criticalSecurityVulns": ${r.criticalSecurityVulns},""").append('\n')
        append("""  "releaseReadiness": "${r.decision.readiness.name}",""").append('\n')
        append("""  "blockingReasons": [${r.decision.blockingReasons.joinToString(",") { "\"${esc(it)}\"" }}],""").append('\n')
        append("""  "engines": [""" + '\n')
        r.engines.forEachIndexed { eIdx, eng ->
            append("""    {"engineName": "${esc(eng.engineName)}", "category": "${eng.category.name}", "status": "${eng.overallStatus.name}", "passed": ${eng.passedCount}, "failed": ${eng.failedCount}, "blocked": ${eng.blockedCount}, "notTested": ${eng.notTestedCount}, "checks": [""")
            eng.checks.forEachIndexed { cIdx, c ->
                append("""{"id":"${esc(c.id)}","title":"${esc(c.title)}","category":"${c.category.name}","status":"${c.status.name}","severity":"${c.severity.name}","evidence":"${esc(c.evidence)}","requiredForRelease":${c.requiredForRelease},"remediation":"${esc(c.remediation)}"}""")
                if (cIdx < eng.checks.lastIndex) append(',')
            }
            append("]}")
            if (eIdx < r.engines.lastIndex) append(',')
            append('\n')
        }
        append("  ],\n")
        append("""  "benchmarks": [""" + '\n')
        r.benchmarks.forEachIndexed { i, b ->
            val v = b.valueMs?.toString() ?: "null"
            val bud = b.budgetMs?.toString() ?: "null"
            val mem = b.memoryDeltaKb?.toString() ?: "null"
            append("""    {"id":"${esc(b.id)}","name":"${esc(b.name)}","scope":"${b.scope}","valueMs":$v,"budgetMs":$bud,"memoryDeltaKb":$mem,"status":"${b.status.name}","notes":"${esc(b.notes)}"}""")
            if (i < r.benchmarks.lastIndex) append(',')
            append('\n')
        }
        append("  ],\n")
        append("""  "deviceMatrix": [""" + '\n')
        r.deviceMatrix.forEachIndexed { i, d ->
            append("""    {"apiLevel":${d.apiLevel},"androidVersion":"${esc(d.androidVersion)}","role":"${esc(d.role)}","status":"${d.status.name}","notes":"${esc(d.notes)}"}""")
            if (i < r.deviceMatrix.lastIndex) append(',')
            append('\n')
        }
        append("  ]\n")
        append("}\n")
    }
}
