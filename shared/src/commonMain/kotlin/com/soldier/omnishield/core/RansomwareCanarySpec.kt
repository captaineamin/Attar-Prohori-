package com.soldier.omnishield.core

/**
 * Shared Ransomware Canary Trap specification for Android & Desktop.
 * Places hidden sentinel files and compares their real SHA-256 baselines
 * to detect unauthorized encryption, modification, or deletion without root.
 */
object RansomwareCanarySpec {

    data class CanaryFileEntry(
        val fileName: String,
        val seedContent: String
    )

    enum class CanaryStatus { INTACT, MODIFIED, MISSING, UNINITIALIZED }

    data class CanaryAuditResult(
        val status: CanaryStatus,
        val affectedFiles: List<String>,
        val summary: String
    ) {
        val triggerAlertAndKillSwitch: Boolean
            get() = status == CanaryStatus.MODIFIED || status == CanaryStatus.MISSING
    }

    val CANARY_FILES: List<CanaryFileEntry> = listOf(
        CanaryFileEntry(
            fileName = ".soldier_canary_01.txt",
            seedContent = "SOLDIER-OMNISHIELD-CANARY-V1:DO-NOT-MODIFY:01"
        ),
        CanaryFileEntry(
            fileName = ".soldier_canary_02.dat",
            seedContent = "SOLDIER-OMNISHIELD-CANARY-V1:DO-NOT-MODIFY:02"
        ),
        CanaryFileEntry(
            fileName = ".soldier_canary_03.doc",
            seedContent = "SOLDIER-OMNISHIELD-CANARY-V1:DO-NOT-MODIFY:03"
        )
    )

    fun expectedSha256(entry: CanaryFileEntry): String =
        Sha256MalwareAnalyzer.sha256Hex(entry.seedContent)

    fun evaluate(observedHashes: Map<String, String?>): CanaryAuditResult {
        if (observedHashes.isEmpty()) {
            return CanaryAuditResult(
                status = CanaryStatus.UNINITIALIZED,
                affectedFiles = emptyList(),
                summary = "Canary traps have not been deployed yet."
            )
        }
        val modified = mutableListOf<String>()
        val missing = mutableListOf<String>()
        for (entry in CANARY_FILES) {
            val actual = observedHashes[entry.fileName]?.lowercase()
            when {
                actual == null -> missing.add(entry.fileName)
                actual != expectedSha256(entry) -> modified.add(entry.fileName)
            }
        }
        return when {
            modified.isNotEmpty() -> CanaryAuditResult(
                status = CanaryStatus.MODIFIED,
                affectedFiles = modified,
                summary = "CRITICAL: ${modified.size} canary file(s) altered! Possible ransomware encryption."
            )
            missing.isNotEmpty() -> CanaryAuditResult(
                status = CanaryStatus.MISSING,
                affectedFiles = missing,
                summary = "WARNING: ${missing.size} canary file(s) removed or renamed externally."
            )
            else -> CanaryAuditResult(
                status = CanaryStatus.INTACT,
                affectedFiles = emptyList(),
                summary = "All ${CANARY_FILES.size} hidden canary traps match their SHA-256 baseline."
            )
        }
    }
}
