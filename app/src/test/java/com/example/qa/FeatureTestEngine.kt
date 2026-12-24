package com.example.qa

import java.io.File

/**
 * Verifies the inventory of implemented Attar Prohori core features against
 * actual Kotlin source files and permanent unit/Robolectric test suites.
 */
object FeatureTestEngine {

    val featureCatalog: List<RegressionFeatureSpec> = listOf(
        RegressionFeatureSpec(
            featureId = "smart_math_alarm",
            featureName = "Smart Math Alarm & QR Morning Alarm",
            critical = true,
            testClassNames = listOf("com.example.HikmatixEngineTest", "com.example.AutonomousFixesTest"),
            description = "Math equation verification, alarm scheduling, wake-up session persistence."
        ),
        RegressionFeatureSpec(
            featureId = "app_blocking",
            featureName = "App Blocking & Reels/Shorts Blocker",
            critical = true,
            testClassNames = listOf("com.example.V2FeaturesTest", "com.example.V40FeaturesTest"),
            description = "Foreground app blocking, Instagram/FB Reels, YT Shorts, TikTok guard."
        ),
        RegressionFeatureSpec(
            featureId = "study_lock",
            featureName = "Study Lock & Focus Mode",
            critical = true,
            testClassNames = listOf("com.example.V40FeaturesTest", "com.example.V30FeaturesTest"),
            description = "Stay-in-App Lock, countdown timer sanctuary, strict mode & time locks."
        ),
        RegressionFeatureSpec(
            featureId = "dns_guard",
            featureName = "DNS Guard & Adult Content Protection",
            critical = true,
            testClassNames = listOf("com.example.V21FeaturesTest", "com.example.V40EngineUnitTest", "com.example.OfflineSuiteEngineTest"),
            description = "AdGuard Family DNS validation, adult URL/allowlist filtering, offline shield."
        ),
        RegressionFeatureSpec(
            featureId = "fajr_soldier",
            featureName = "Fajr Guardian & SOLDIER Prayer Engine",
            critical = true,
            testClassNames = listOf("com.example.SoldierRobolectricTest", "com.example.V40FeaturesTest"),
            description = "Offline astronomical prayer calculation, waqt silence scheduling, Fajr tracking."
        ),
        RegressionFeatureSpec(
            featureId = "reading_room",
            featureName = "Reading Room & YouTube Study Guard",
            critical = false,
            testClassNames = listOf("com.example.V2FeaturesTest", "com.example.YouTubeStudyGuardEngineTest"),
            description = "Global country study catalog, reading groups, educational YouTube filtering."
        ),
        RegressionFeatureSpec(
            featureId = "motivation_hope",
            featureName = "Motivation System & Hope Center",
            critical = false,
            testClassNames = listOf("com.example.HopeCenterUnitTest", "com.example.V51UpdatesUnitTest"),
            description = "Safe HTTPS media links, dialer sanitization, mood check-in & campaigns."
        ),
        RegressionFeatureSpec(
            featureId = "usage_monitoring",
            featureName = "Usage Monitoring & Mindful Loop",
            critical = true,
            testClassNames = listOf("com.example.MindfulLoopGuardEngineTest", "com.example.ApicIntelligenceCoreTest"),
            description = "Daily screen time tracking, impulse loop detection, APIC telemetry."
        ),
        RegressionFeatureSpec(
            featureId = "premium_account",
            featureName = "Premium, Account & Admin Controls",
            critical = true,
            testClassNames = listOf("com.example.SafeUrlValidatorTest", "com.example.V51UpdatesUnitTest"),
            description = "Verified owner email gating, URL validation, safe commerce/license flows."
        ),
        RegressionFeatureSpec(
            featureId = "parental_campus",
            featureName = "Parental & Campus Control",
            critical = true,
            testClassNames = listOf("com.example.V21FeaturesTest", "com.example.InstitutionPolicyEngineTest"),
            description = "PBKDF2 PIN hashing, bedtime wrap, child protection locks, school exam locks."
        ),
        RegressionFeatureSpec(
            featureId = "ap_hif_research",
            featureName = "AP-HIF Human Intelligence Framework",
            critical = false,
            testClassNames = listOf("com.example.ApHifFrameworkTest"),
            description = "AES attention energy, IVE intent verification, FCX consequence simulator."
        )
    )

    fun evaluate(rootDir: File): QaEngineReport {
        val testSourceDir = File(rootDir, "app/src/test/java")
        val checks = featureCatalog.map { spec ->
            val missingSuites = spec.testClassNames.filter { fqn ->
                val rel = fqn.replace('.', '/') + ".kt"
                !File(testSourceDir, rel).exists()
            }
            if (missingSuites.isEmpty()) {
                QaCheckResult(
                    id = "feat_${spec.featureId}",
                    title = "${spec.featureName} — Test Suite Mapped",
                    category = QaCategory.FEATURE,
                    status = QaStatus.PASS,
                    severity = if (spec.critical) QaSeverity.CRITICAL else QaSeverity.MEDIUM,
                    evidence = "Mapped to ${spec.testClassNames.joinToString(", ") { it.substringAfterLast('.') }}",
                    requiredForRelease = spec.critical
                )
            } else {
                QaCheckResult(
                    id = "feat_${spec.featureId}",
                    title = "${spec.featureName} — Missing Test Suite",
                    category = QaCategory.FEATURE,
                    status = QaStatus.FAIL,
                    severity = if (spec.critical) QaSeverity.CRITICAL else QaSeverity.MEDIUM,
                    evidence = "Missing test files: ${missingSuites.joinToString(", ")}",
                    requiredForRelease = spec.critical,
                    remediation = "Restore or add automated test suite(s) for ${spec.featureName}."
                )
            }
        }
        return QaEngineReport("FeatureTestEngine", QaCategory.FEATURE, checks)
    }
}
