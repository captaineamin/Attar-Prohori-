package com.example.qa

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Parses real Gradle JUnit XML test reports and maps outcomes to the permanent
 * Attar Prohori regression catalog. Never fabricates passing counts when XML
 * results are missing.
 */
object RegressionTestEngine {

    private data class SuiteStats(
        val tests: Int,
        val failures: Int,
        val errors: Int,
        val skipped: Int
    )

    fun evaluate(rootDir: File): Pair<QaEngineReport, List<RegressionFeatureResult>> {
        val resultsDir = File(rootDir, "app/build/test-results/testDebugUnitTest")
        val xmlFiles = resultsDir.listFiles { f -> f.isFile && f.name.startsWith("TEST-") && f.name.endsWith(".xml") }
            ?.toList().orEmpty()

        val parsedSuites = mutableMapOf<String, SuiteStats>()
        val factory = DocumentBuilderFactory.newInstance().apply {
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            isXIncludeAware = false
            isExpandEntityReferences = false
        }
        xmlFiles.forEach { file ->
            runCatching {
                val doc = factory.newDocumentBuilder().parse(file).documentElement
                val name = doc.getAttribute("name")
                parsedSuites[name] = SuiteStats(
                    tests = doc.getAttribute("tests").toIntOrNull() ?: 0,
                    failures = doc.getAttribute("failures").toIntOrNull() ?: 0,
                    errors = doc.getAttribute("errors").toIntOrNull() ?: 0,
                    skipped = doc.getAttribute("skipped").toIntOrNull() ?: 0
                )
            }
        }

        val featureResults = FeatureTestEngine.featureCatalog.map { spec ->
            val matched = spec.testClassNames.mapNotNull { parsedSuites[it] }
            if (matched.isEmpty()) {
                RegressionFeatureResult(
                    spec = spec,
                    status = QaStatus.NOT_TESTED,
                    totalTests = 0,
                    passedTests = 0,
                    failedTests = 0,
                    skippedTests = 0,
                    evidence = "No prior JUnit XML found for ${spec.testClassNames.joinToString { it.substringAfterLast('.') }} (populated after Gradle test run)."
                )
            } else {
                val total = matched.sumOf { it.tests }
                val failed = matched.sumOf { it.failures + it.errors }
                val skipped = matched.sumOf { it.skipped }
                val passed = (total - failed - skipped).coerceAtLeast(0)
                RegressionFeatureResult(
                    spec = spec,
                    status = when {
                        failed > 0 -> QaStatus.FAIL
                        total == 0 -> QaStatus.NOT_TESTED
                        else -> QaStatus.PASS
                    },
                    totalTests = total,
                    passedTests = passed,
                    failedTests = failed,
                    skippedTests = skipped,
                    evidence = "$passed/$total passed, $failed failed, $skipped skipped across ${matched.size} suite(s)."
                )
            }
        }

        val checks = featureResults.map { res ->
            QaCheckResult(
                id = "reg_${res.spec.featureId}",
                title = "Regression: ${res.spec.featureName}",
                category = QaCategory.REGRESSION,
                status = res.status,
                severity = if (res.spec.critical) QaSeverity.CRITICAL else QaSeverity.MEDIUM,
                evidence = res.evidence,
                requiredForRelease = res.spec.critical,
                remediation = if (res.status == QaStatus.FAIL) "Fix failing tests in ${res.spec.testClassNames.joinToString()}." else ""
            )
        }

        return QaEngineReport("RegressionTestEngine", QaCategory.REGRESSION, checks) to featureResults
    }
}
