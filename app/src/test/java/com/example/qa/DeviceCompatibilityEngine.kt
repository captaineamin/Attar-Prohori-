package com.example.qa

import java.io.File

/**
 * Checks Gradle SDK boundaries, API compatibility flags, and defines the CI
 * emulator matrix (transparently marking unexecuted live API levels NOT_TESTED).
 */
object DeviceCompatibilityEngine {

    fun buildDefaultMatrix(executedApiLevels: Set<Int> = emptySet()): List<DeviceMatrixEntry> = listOf(
        DeviceMatrixEntry(
            apiLevel = 24,
            androidVersion = "Android 7.0 (minSdk)",
            role = "Minimum supported OS / PBKDF2 fallback verification",
            status = if (24 in executedApiLevels) QaStatus.PASS else QaStatus.NOT_TESTED,
            notes = if (24 in executedApiLevels) "Verified in CI emulator matrix." else "Queued for GitHub Actions emulator matrix."
        ),
        DeviceMatrixEntry(
            apiLevel = 29,
            androidVersion = "Android 10",
            role = "Scoped storage, dark mode & background restrictions",
            status = if (29 in executedApiLevels) QaStatus.PASS else QaStatus.NOT_TESTED,
            notes = if (29 in executedApiLevels) "Verified in CI emulator matrix." else "Queued for GitHub Actions emulator matrix."
        ),
        DeviceMatrixEntry(
            apiLevel = 34,
            androidVersion = "Android 14",
            role = "Foreground service types, exact alarms & POST_NOTIFICATIONS",
            status = if (34 in executedApiLevels) QaStatus.PASS else QaStatus.NOT_TESTED,
            notes = if (34 in executedApiLevels) "Verified in CI emulator matrix." else "Queued for GitHub Actions emulator matrix."
        ),
        DeviceMatrixEntry(
            apiLevel = 36,
            androidVersion = "Android 16 (targetSdk)",
            role = "Robolectric SDK target & latest edge-to-edge behavior",
            status = if (36 in executedApiLevels) QaStatus.PASS else QaStatus.NOT_TESTED,
            notes = "Robolectric JVM tests executed on SDK 36; live emulator pending CI KVM run."
        )
    )

    fun evaluate(rootDir: File): QaEngineReport {
        val gradle = File(rootDir, "app/build.gradle.kts").takeIf { it.exists() }?.readText().orEmpty()
        val manifest = File(rootDir, "app/src/main/AndroidManifest.xml").takeIf { it.exists() }?.readText().orEmpty()
        val ktFiles = File(rootDir, "app/src/main/java").walkTopDown().filter { it.extension == "kt" }.toList()

        val minSdk = Regex("""minSdk\s*=\s*(\d+)""").find(gradle)?.groupValues?.get(1)?.toIntOrNull()
        val targetSdk = Regex("""targetSdk\s*=\s*(\d+)""").find(gradle)?.groupValues?.get(1)?.toIntOrNull()
        val hasOptionalCamera = manifest.contains("android.hardware.camera.any") && manifest.contains("""android:required="false"""")
        val missingImmutable = ktFiles.flatMap { f ->
            val lines = f.readLines()
            lines.mapIndexedNotNull { i, l ->
                if (l.contains("PendingIntent.get")) {
                    val window = lines.subList(i, minOf(lines.size, i + 7)).joinToString(" ")
                    if (!window.contains("FLAG_IMMUTABLE") && !window.contains("FLAG_MUTABLE")) {
                        "${f.name}:${i + 1}"
                    } else null
                } else null
            }
        }

        val checks = listOf(
            QaCheckResult(
                id = "dev_sdk_alignment",
                title = "SDK Version Bounds (minSdk 24 / targetSdk 36)",
                category = QaCategory.DEVICE,
                status = if (minSdk == 24 && targetSdk != null && targetSdk >= 35) QaStatus.PASS else QaStatus.FAIL,
                severity = QaSeverity.HIGH,
                evidence = "minSdk=$minSdk, targetSdk=$targetSdk"
            ),
            QaCheckResult(
                id = "dev_optional_camera_feature",
                title = "Optional Camera Hardware Declaration",
                category = QaCategory.DEVICE,
                status = if (hasOptionalCamera) QaStatus.PASS else QaStatus.FAIL,
                severity = QaSeverity.MEDIUM,
                evidence = "android.hardware.camera.any required=false: $hasOptionalCamera",
                remediation = "Mark camera hardware optional so devices without cameras can install Attar Prohori."
            ),
            QaCheckResult(
                id = "dev_pending_intent_immutability",
                title = "PendingIntent API 31+ Mutability Flag",
                category = QaCategory.DEVICE,
                status = if (missingImmutable.isEmpty()) QaStatus.PASS else QaStatus.FAIL,
                severity = QaSeverity.HIGH,
                evidence = if (missingImmutable.isEmpty()) "All PendingIntent.get* calls declare explicit mutability." else missingImmutable.joinToString(", ")
            ),
            QaCheckResult(
                id = "dev_live_oem_matrix",
                title = "Live Device / Emulator API Matrix (24, 29, 34, 36)",
                category = QaCategory.DEVICE,
                status = QaStatus.NOT_TESTED,
                severity = QaSeverity.MEDIUM,
                evidence = "Requires physical devices or GitHub Actions KVM emulator run (not available in local cloud container).",
                requiredForRelease = false,
                remediation = "Execute .github/workflows/quality-gate.yml emulator matrix and manual OEM battery tests."
            )
        )
        return QaEngineReport("DeviceCompatibilityEngine", QaCategory.DEVICE, checks)
    }
}
