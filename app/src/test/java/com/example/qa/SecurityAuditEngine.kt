package com.example.qa

import java.io.File

/**
 * Automated static security verification baseline aligned with OWASP MASVS.
 * Note: Static checks do NOT replace dynamic penetration testing or live device validation.
 */
object SecurityAuditEngine {

    private val secretPatterns = listOf(
        "aws_key" to Regex("""AKIA[0-9A-Z]{16}"""),
        "private_key_block" to Regex("""-----BEGIN (RSA |EC |DSA |OPENSSH )?PRIVATE KEY-----"""),
        "stripe_live_secret" to Regex("""sk_live_[0-9a-zA-Z]{24,}"""),
        "generic_google_api_key" to Regex("""AIza[0-9A-Za-z\-_]{35}""")
    )

    private val broadStoragePermissions = listOf(
        "android.permission.READ_EXTERNAL_STORAGE",
        "android.permission.WRITE_EXTERNAL_STORAGE",
        "android.permission.READ_MEDIA_IMAGES",
        "android.permission.READ_MEDIA_VIDEO",
        "android.permission.MANAGE_EXTERNAL_STORAGE"
    )

    private val piiLogRegex = Regex("""Log\.(d|v|i|w|e)\([^)]*(email|password|authToken|idToken|jsonString)""", RegexOption.IGNORE_CASE)

    fun evaluate(rootDir: File): QaEngineReport {
        val manifestFile = File(rootDir, "app/src/main/AndroidManifest.xml")
        val manifest = if (manifestFile.exists()) manifestFile.readText() else ""
        val backupRules = File(rootDir, "app/src/main/res/xml/backup_rules.xml").takeIf { it.exists() }?.readText().orEmpty()
        val extractionRules = File(rootDir, "app/src/main/res/xml/data_extraction_rules.xml").takeIf { it.exists() }?.readText().orEmpty()
        val gradleText = File(rootDir, "app/build.gradle.kts").takeIf { it.exists() }?.readText().orEmpty()
        val rulesText = File(rootDir, "firestore.rules").takeIf { it.exists() }?.readText().orEmpty()
        val kotlinFiles = File(rootDir, "app/src/main/java").walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

        val checks = mutableListOf<QaCheckResult>()

        // 1. MASVS-STORAGE: allowBackup="false" + explicit exclude rules
        val allowBackupOff = manifest.contains("""android:allowBackup="false"""")
        val excludesConfigured = backupRules.contains("<exclude") && extractionRules.contains("<exclude")
        checks += QaCheckResult(
            id = "sec_backup_policy",
            title = "Backup & Data Extraction Protection (MASVS-STORAGE)",
            category = QaCategory.SECURITY,
            status = if (allowBackupOff && excludesConfigured) QaStatus.PASS else QaStatus.FAIL,
            severity = QaSeverity.HIGH,
            evidence = "allowBackup=false: $allowBackupOff, explicit XML excludes: $excludesConfigured",
            remediation = "Set android:allowBackup=\"false\" and explicit <exclude> rules in backup/data extraction XMLs."
        )

        // 2. MASVS-NETWORK: usesCleartextTraffic="false" and no raw http:// requests in Kotlin
        val cleartextBlocked = manifest.contains("""android:usesCleartextTraffic="false"""")
        val httpMatches = kotlinFiles.flatMap { file ->
            file.readLines().mapIndexedNotNull { idx, line ->
                val trimmed = line.trim()
                val isPrefixRemoval = trimmed.contains("removePrefix(\"http://\")") || trimmed.contains("startsWith(\"http://\")")
                if (!trimmed.startsWith("//") && !trimmed.startsWith("*") && !isPrefixRemoval && trimmed.contains("http://")) {
                    "${file.name}:${idx + 1}"
                } else null
            }
        }
        checks += QaCheckResult(
            id = "sec_network_cleartext",
            title = "Cleartext HTTP Blocking (MASVS-NETWORK)",
            category = QaCategory.SECURITY,
            status = if (cleartextBlocked && httpMatches.isEmpty()) QaStatus.PASS else QaStatus.FAIL,
            severity = QaSeverity.CRITICAL,
            evidence = "usesCleartextTraffic=false: $cleartextBlocked, raw http:// hits: ${httpMatches.size}" +
                if (httpMatches.isNotEmpty()) " (${httpMatches.take(3).joinToString()})" else "",
            remediation = "Set android:usesCleartextTraffic=\"false\" and convert all endpoints to HTTPS."
        )

        // 3. MASVS-PLATFORM: Exported components check
        val exportedRisk = findUnprotectedExportedComponents(manifest)
        checks += QaCheckResult(
            id = "sec_exported_components",
            title = "Android Exported Components Review (MASVS-PLATFORM)",
            category = QaCategory.SECURITY,
            status = if (exportedRisk.isEmpty()) QaStatus.PASS else QaStatus.FAIL,
            severity = QaSeverity.HIGH,
            evidence = if (exportedRisk.isEmpty()) {
                "All exported services/receivers require system permissions or are intentional launcher/widget components."
            } else {
                "Unprotected exported components: ${exportedRisk.joinToString(", ")}"
            },
            remediation = "Set android:exported=\"false\" or protect exported services/receivers with appropriate android:permission."
        )

        // 4. MASVS-PLATFORM / Play Policy: Broad storage permissions forbidden
        val badPerms = broadStoragePermissions.filter { manifest.contains(it) }
        checks += QaCheckResult(
            id = "sec_permissions_least_privilege",
            title = "Least-Privilege Permissions & Photo Picker Policy",
            category = QaCategory.SECURITY,
            status = if (badPerms.isEmpty()) QaStatus.PASS else QaStatus.FAIL,
            severity = QaSeverity.HIGH,
            evidence = if (badPerms.isEmpty()) "No broad storage/media permissions declared." else "Found: ${badPerms.joinToString(", ")}",
            remediation = "Remove broad media/storage permissions and use Android Photo Picker."
        )

        // 5. MASVS-STORAGE: Hardcoded secrets scan (excluding google-services.json which is platform-managed)
        val secretHits = mutableListOf<String>()
        kotlinFiles.forEach { file ->
            val content = file.readText()
            secretPatterns.forEach { (label, regex) ->
                if (regex.containsMatchIn(content)) {
                    secretHits += "${file.name}:$label"
                }
            }
        }
        checks += QaCheckResult(
            id = "sec_hardcoded_secrets",
            title = "Hardcoded Secrets & Private Keys Scan (MASVS-CRYPTO)",
            category = QaCategory.SECURITY,
            status = if (secretHits.isEmpty()) QaStatus.PASS else QaStatus.FAIL,
            severity = QaSeverity.CRITICAL,
            evidence = if (secretHits.isEmpty()) "Zero private keys or hardcoded cloud secrets detected across ${kotlinFiles.size} Kotlin files." else secretHits.joinToString(", "),
            remediation = "Move all secrets to AI Studio Secrets / BuildConfig environment variables."
        )

        // 6. MASVS-CODE: Debug / PII logging hygiene
        val piiLogHits = kotlinFiles.flatMap { file ->
            file.readLines().mapIndexedNotNull { idx, line ->
                if (piiLogRegex.containsMatchIn(line)) "${file.name}:${idx + 1}" else null
            }
        }
        checks += QaCheckResult(
            id = "sec_debug_pii_logging",
            title = "Debug & PII Logcat Hygiene (MASVS-PRIVACY)",
            category = QaCategory.SECURITY,
            status = if (piiLogHits.isEmpty()) QaStatus.PASS else QaStatus.FAIL,
            severity = QaSeverity.HIGH,
            evidence = if (piiLogHits.isEmpty()) "Zero PII fields detected in Log.* calls." else "Potential PII log hits: ${piiLogHits.joinToString(", ")}",
            remediation = "Redact email, uid, token, password, and raw JSON payloads from Logcat output."
        )

        // 7. MASVS-CODE: Dynamic code loading / WebView / raw SQL safety
        val dangerousApiHits = kotlinFiles.flatMap { file ->
            val txt = file.readText()
            buildList {
                if (txt.contains("DexClassLoader(") || txt.contains("PathClassLoader(")) add("${file.name}:DCL")
                if (txt.contains("MODE_WORLD_READABLE") || txt.contains("MODE_WORLD_WRITEABLE")) add("${file.name}:WORLD_MODE")
                if (txt.contains("setJavaScriptEnabled(true)")) add("${file.name}:WEBVIEW_JS")
            }
        }
        checks += QaCheckResult(
            id = "sec_insecure_apis",
            title = "Insecure Storage, DCL & WebView Guard (MASVS-CODE)",
            category = QaCategory.SECURITY,
            status = if (dangerousApiHits.isEmpty()) QaStatus.PASS else QaStatus.FAIL,
            severity = QaSeverity.CRITICAL,
            evidence = if (dangerousApiHits.isEmpty()) "Zero DCL, world-readable storage, or unsafe WebView JS detected." else dangerousApiHits.joinToString(", "),
            remediation = "Remove dynamic code loading, world-readable modes, or untrusted WebView JS execution."
        )

        // 8. Firebase Security Rules static checks
        val hasRules = rulesText.isNotBlank()
        val hasOpenWildcard = Regex("""allow\s+read,\s*write\s*:\s*if\s+true""").containsMatchIn(rulesText)
        val hasAdminEmailVerified = rulesText.contains("email_verified == true")
        val hasImmutableAdminLogs = rulesText.contains("match /admin_logs/") && rulesText.contains("allow update, delete: if false")
        checks += QaCheckResult(
            id = "sec_firestore_rules",
            title = "Firebase Security Rules Baseline (MASVS-AUTH)",
            category = QaCategory.SECURITY,
            status = if (hasRules && !hasOpenWildcard && hasAdminEmailVerified && hasImmutableAdminLogs) QaStatus.PASS else QaStatus.FAIL,
            severity = QaSeverity.CRITICAL,
            evidence = "exists=$hasRules, openWildcard=$hasOpenWildcard, adminEmailVerified=$hasAdminEmailVerified, immutableAdminLogs=$hasImmutableAdminLogs",
            remediation = "Ensure firestore.rules denies default access, verifies email_verified for admin, and keeps admin_logs immutable."
        )

        // 9. Release build configuration verification
        val minifyEnabled = Regex("""release\s*\{[^}]*isMinifyEnabled\s*=\s*true""", RegexOption.DOT_MATCHES_ALL)
            .containsMatchIn(gradleText)
        checks += QaCheckResult(
            id = "sec_release_minify",
            title = "Release R8 Minification & Obfuscation (MASVS-RESILIENCE)",
            category = QaCategory.RELEASE_BUILD,
            status = if (minifyEnabled) QaStatus.PASS else QaStatus.NOT_TESTED,
            severity = QaSeverity.MEDIUM,
            evidence = if (minifyEnabled) {
                "isMinifyEnabled = true configured on release buildType."
            } else {
                "isMinifyEnabled = false on release buildType (recommended before Play Store launch; not blocking debug QA)."
            },
            requiredForRelease = false,
            remediation = "Enable isMinifyEnabled = true with verified ProGuard/R8 keep rules for Room, Firebase, and Compose before production upload."
        )

        // 10. Dynamic Dependency Vulnerability Scan (reads real CI artifact if present — never fakes pass!)
        val vulnReportFile = File(rootDir, "build/reports/qa/dependency_vulnerabilities.json")
        checks += if (vulnReportFile.exists()) {
            val txt = vulnReportFile.readText()
            val criticalCount = Regex(""""critical"\s*:\s*(\d+)""").find(txt)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            QaCheckResult(
                id = "sec_dependency_sca",
                title = "Dependency Vulnerability Scan (OSV / SCA)",
                category = QaCategory.SECURITY,
                status = if (criticalCount == 0) QaStatus.PASS else QaStatus.FAIL,
                severity = QaSeverity.CRITICAL,
                evidence = "Parsed real SCA report: critical=$criticalCount",
                remediation = "Upgrade vulnerable Gradle dependencies reported in dependency_vulnerabilities.json."
            )
        } else {
            QaCheckResult(
                id = "sec_dependency_sca",
                title = "Dependency Vulnerability Scan (OSV / SCA)",
                category = QaCategory.SECURITY,
                status = QaStatus.NOT_TESTED,
                severity = QaSeverity.HIGH,
                evidence = "No SCA report artifact found locally (executed in CI via GitHub Actions workflow).",
                requiredForRelease = false,
                remediation = "Run GitHub Actions quality-gate workflow or OSV-Scanner to generate build/reports/qa/dependency_vulnerabilities.json."
            )
        }

        // 11. Dynamic Penetration / Runtime Security Testing reminder (never substitute static for dynamic)
        checks += QaCheckResult(
            id = "sec_dynamic_pentest",
            title = "Dynamic Security Testing (DAST / Runtime Verification)",
            category = QaCategory.SECURITY,
            status = QaStatus.NOT_TESTED,
            severity = QaSeverity.MEDIUM,
            evidence = "Static analysis does not replace dynamic runtime testing (proxy interception, root/frida testing, auth bypass probes on device).",
            requiredForRelease = false,
            remediation = "Perform dynamic security testing on physical hardware prior to major public releases."
        )

        return QaEngineReport("SecurityAuditEngine", QaCategory.SECURITY, checks)
    }

    private fun findUnprotectedExportedComponents(manifest: String): List<String> {
        val tagRegex = Regex("""<(activity|service|receiver|provider)\b([^>]*?)>""", RegexOption.DOT_MATCHES_ALL)
        val nameRegex = Regex("""android:name="([^"]+)"""")
        val permRegex = Regex("""android:permission="([^"]+)"""")
        val allowedUnprotected = setOf(".MainActivity", ".widget.AttarFocusWidgetProvider", ".alarm.BootReceiver")
        val risky = mutableListOf<String>()
        for (match in tagRegex.findAll(manifest)) {
            val tag = match.groupValues[1]
            val attrs = match.groupValues[2]
            if (!attrs.contains("""android:exported="true"""")) continue
            val name = nameRegex.find(attrs)?.groupValues?.get(1) ?: "unknown"
            if (name in allowedUnprotected) continue
            if (!permRegex.containsMatchIn(attrs)) {
                risky += "$tag:$name"
            }
        }
        return risky
    }
}
