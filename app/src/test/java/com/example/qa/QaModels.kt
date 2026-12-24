package com.example.qa

import java.io.File

enum class QaStatus {
    PASS,
    FAIL,
    BLOCKED,
    NOT_TESTED
}

enum class QaSeverity {
    CRITICAL,
    HIGH,
    MEDIUM,
    LOW,
    INFO
}

enum class QaCategory {
    FEATURE,
    SECURITY,
    UI_UX,
    PERFORMANCE,
    REGRESSION,
    DEVICE,
    RELEASE_BUILD
}

data class QaCheckResult(
    val id: String,
    val title: String,
    val category: QaCategory,
    val status: QaStatus,
    val severity: QaSeverity,
    val evidence: String,
    val requiredForRelease: Boolean = true,
    val remediation: String = ""
)

data class QaEngineReport(
    val engineName: String,
    val category: QaCategory,
    val checks: List<QaCheckResult>
) {
    val passedCount: Int get() = checks.count { it.status == QaStatus.PASS }
    val failedCount: Int get() = checks.count { it.status == QaStatus.FAIL }
    val blockedCount: Int get() = checks.count { it.status == QaStatus.BLOCKED }
    val notTestedCount: Int get() = checks.count { it.status == QaStatus.NOT_TESTED }
    val overallStatus: QaStatus
        get() = when {
            checks.any { it.status == QaStatus.FAIL } -> QaStatus.FAIL
            checks.any { it.status == QaStatus.BLOCKED } -> QaStatus.BLOCKED
            checks.all { it.status == QaStatus.NOT_TESTED } -> QaStatus.NOT_TESTED
            checks.any { it.status == QaStatus.NOT_TESTED } -> QaStatus.PASS
            else -> QaStatus.PASS
        }
}

data class RegressionFeatureSpec(
    val featureId: String,
    val featureName: String,
    val critical: Boolean,
    val testClassNames: List<String>,
    val description: String
)

data class RegressionFeatureResult(
    val spec: RegressionFeatureSpec,
    val status: QaStatus,
    val totalTests: Int,
    val passedTests: Int,
    val failedTests: Int,
    val skippedTests: Int,
    val evidence: String
)

data class BenchmarkMetric(
    val id: String,
    val name: String,
    val scope: String, // "JVM" or "DEVICE"
    val valueMs: Double?,
    val budgetMs: Double?,
    val memoryDeltaKb: Long?,
    val status: QaStatus,
    val notes: String
)

data class DeviceMatrixEntry(
    val apiLevel: Int,
    val androidVersion: String,
    val role: String,
    val status: QaStatus,
    val notes: String
)

data class ReleaseExceptionRecord(
    val id: String,
    val checkId: String,
    val approvedByEmail: String,
    val reason: String,
    val riskSummary: String,
    val approvedAtMillis: Long,
    val expiresAtMillis: Long
)

enum class ReleaseReadiness {
    READY,
    READY_WITH_EXCEPTIONS,
    BLOCKED
}

data class ReleaseGateDecision(
    val readiness: ReleaseReadiness,
    val blockingReasons: List<String>,
    val appliedExceptions: List<ReleaseExceptionRecord>,
    val rejectedExceptions: List<String>,
    val criticalSecurityFailures: Int,
    val criticalFunctionalFailures: Int,
    val coreRegressionFailures: Int,
    val releaseBuildFailures: Int,
    val requiredPrivacyFailures: Int
)

data class QualityGateReport(
    val schemaVersion: Int = 1,
    val appVersionName: String,
    val appVersionCode: Int,
    val auditTimestampIso: String,
    val buildStatus: QaStatus,
    val regressionStatus: QaStatus,
    val engines: List<QaEngineReport>,
    val regressionFeatures: List<RegressionFeatureResult>,
    val benchmarks: List<BenchmarkMetric>,
    val deviceMatrix: List<DeviceMatrixEntry>,
    val decision: ReleaseGateDecision
) {
    private val allChecks: List<QaCheckResult> get() = engines.flatMap { it.checks }
    val totalCases: Int get() = allChecks.size
    val passedCases: Int get() = allChecks.count { it.status == QaStatus.PASS }
    val failedCases: Int get() = allChecks.count { it.status == QaStatus.FAIL }
    val blockedCases: Int get() = allChecks.count { it.status == QaStatus.BLOCKED }
    val notTestedCases: Int get() = allChecks.count { it.status == QaStatus.NOT_TESTED }
    val openBugs: Int get() = allChecks.count { it.status == QaStatus.FAIL }
    val criticalSecurityVulns: Int
        get() = allChecks.count {
            it.category == QaCategory.SECURITY &&
                it.status == QaStatus.FAIL &&
                it.severity == QaSeverity.CRITICAL
        }
}

object QaWorkspaceLocator {
    fun resolveProjectRoot(): File {
        val candidates = listOf(
            File(".").absoluteFile,
            File("..").absoluteFile,
            File("../..").absoluteFile
        )
        return candidates.firstOrNull { dir ->
            File(dir, "settings.gradle.kts").exists() &&
                File(dir, "app/src/main/AndroidManifest.xml").exists()
        } ?: error("Unable to locate Attar Prohori project root from ${File(".").absolutePath}")
    }
}
