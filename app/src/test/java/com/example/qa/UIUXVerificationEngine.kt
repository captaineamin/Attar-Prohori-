package com.example.qa

import java.io.File

/**
 * Verifies Compose UI quality rules: testTag coverage, accessibility labels,
 * touch target guardrails, responsive layouts, and Play Policy app title rules.
 */
object UIUXVerificationEngine {

    fun evaluate(rootDir: File): QaEngineReport {
        val checks = mutableListOf<QaCheckResult>()
        val stringsFile = File(rootDir, "app/src/main/res/values/strings.xml")
        val stringsText = if (stringsFile.exists()) stringsFile.readText() else ""
        val screensDir = File(rootDir, "app/src/main/java/com/example/ui/screens")
        val screenFiles = if (screensDir.exists()) screensDir.walkTopDown().filter { it.extension == "kt" }.toList() else emptyList()

        // 1. Play Policy app_name validation (<= 30 chars, no buzzwords, no ALL CAPS)
        val appName = Regex("""<string\s+name="app_name">([^<]+)</string>""").find(stringsText)?.groupValues?.get(1)?.trim().orEmpty()
        val buzzwords = listOf("free", "best", "#1", "top")
        val hasBuzzword = buzzwords.any { appName.lowercase().contains(it) }
        val isAllCaps = appName.length > 3 && appName == appName.uppercase()
        checks += QaCheckResult(
            id = "ui_app_name_policy",
            title = "App Title Play Policy Compliance",
            category = QaCategory.UI_UX,
            status = if (appName.isNotBlank() && appName.length <= 30 && !hasBuzzword && !isAllCaps) QaStatus.PASS else QaStatus.FAIL,
            severity = QaSeverity.MEDIUM,
            evidence = "app_name=\"$appName\" (length=${appName.length}/30, buzzword=$hasBuzzword, allCaps=$isAllCaps)",
            remediation = "Keep app_name <= 30 characters without emojis, ALL CAPS, or promotional buzzwords."
        )

        // 2. TestTag coverage across UI screens
        val taggedScreens = screenFiles.count { it.readText().contains(".testTag(") }
        val coverageRatio = if (screenFiles.isEmpty()) 0.0 else taggedScreens.toDouble() / screenFiles.size
        checks += QaCheckResult(
            id = "ui_test_tag_coverage",
            title = "Compose TestTag Coverage Across Screens",
            category = QaCategory.UI_UX,
            status = if (coverageRatio >= 0.70) QaStatus.PASS else QaStatus.FAIL,
            severity = QaSeverity.LOW,
            evidence = "$taggedScreens / ${screenFiles.size} screen files declare testTag (${(coverageRatio * 100).toInt()}%).",
            requiredForRelease = false,
            remediation = "Add descriptive snake_case Modifier.testTag() identifiers to interactive controls."
        )

        // 3. Touch target size guard (<48.dp directly on IconButton)
        val undersizedIconButtons = screenFiles.flatMap { file ->
            val txt = file.readText()
            val matches = Regex("""IconButton\s*\([^)]*modifier\s*=\s*Modifier[^)]*\.size\(\s*(\d+)\.dp\s*\)""", RegexOption.DOT_MATCHES_ALL).findAll(txt)
            matches.mapNotNull { m ->
                val dp = m.groupValues[1].toIntOrNull() ?: return@mapNotNull null
                if (dp < 48) "${file.name}:${dp}dp" else null
            }.toList()
        }
        checks += QaCheckResult(
            id = "ui_touch_targets",
            title = "Minimum 48dp IconButton Touch Target Check",
            category = QaCategory.UI_UX,
            status = if (undersizedIconButtons.isEmpty()) QaStatus.PASS else QaStatus.FAIL,
            severity = QaSeverity.MEDIUM,
            evidence = if (undersizedIconButtons.isEmpty()) {
                "No undersized (<48dp) IconButton modifiers detected."
            } else {
                "Found undersized IconButtons: ${undersizedIconButtons.take(5).joinToString(", ")}"
            },
            requiredForRelease = false,
            remediation = "Reserve at least 48dp touch targets; size only the inner Icon composable."
        )

        // 4. Compact viewport resilience on FocusSanctuaryScreen
        val focusScreenText = File(screensDir, "FocusSanctuaryScreen.kt").takeIf { it.exists() }?.readText().orEmpty()
        val focusScrollable = focusScreenText.contains("verticalScroll(") && focusScreenText.contains("isCompactHeight")
        checks += QaCheckResult(
            id = "ui_focus_compact_viewport",
            title = "Focus Sanctuary Compact & Split-Screen Layout",
            category = QaCategory.UI_UX,
            status = if (focusScrollable) QaStatus.PASS else QaStatus.FAIL,
            severity = QaSeverity.MEDIUM,
            evidence = "verticalScroll + height-aware scaling present: $focusScrollable",
            remediation = "Ensure FocusSanctuaryScreen scales timer and scrolls vertically on compact heights."
        )

        // 5. Cold launch flash-free splash config check
        val v31Theme = File(rootDir, "app/src/main/res/values-v31/themes.xml").takeIf { it.exists() }?.readText().orEmpty()
        val flashFree = v31Theme.contains("windowSplashScreenAnimationDuration") &&
            (v31Theme.contains("#041B15") || v31Theme.contains("#05080E"))
        checks += QaCheckResult(
            id = "ui_launch_intro_theme",
            title = "Android 12+ Flash-Free Dark Launch Theme",
            category = QaCategory.UI_UX,
            status = if (flashFree) QaStatus.PASS else QaStatus.FAIL,
            severity = QaSeverity.LOW,
            evidence = "values-v31 dark splash configured: $flashFree",
            requiredForRelease = false,
            remediation = "Keep dark windowBackground and zero-duration transparent splash icon in values-v31/themes.xml."
        )

        return QaEngineReport("UIUXVerificationEngine", QaCategory.UI_UX, checks)
    }
}
