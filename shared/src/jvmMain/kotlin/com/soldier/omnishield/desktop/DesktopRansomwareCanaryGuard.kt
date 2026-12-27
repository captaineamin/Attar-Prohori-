package com.soldier.omnishield.desktop

import com.soldier.omnishield.core.RansomwareCanarySpec
import com.soldier.omnishield.core.Sha256MalwareAnalyzer
import java.io.File
import java.nio.file.Files
import java.nio.file.Path

/**
 * Real Desktop Ransomware Canary Trap Guard monitoring hidden sentinel files
 * inside user Documents & Desktop folders via SHA-256 baseline comparison.
 */
class DesktopRansomwareCanaryGuard(
    private val targetDirs: List<Path> = defaultTargetDirs()
) {
    fun deploy(): RansomwareCanarySpec.CanaryAuditResult {
        for (dir in targetDirs) {
            Files.createDirectories(dir)
            for (entry in RansomwareCanarySpec.CANARY_FILES) {
                val file = dir.resolve(entry.fileName)
                Files.writeString(file, entry.seedContent, Charsets.UTF_8)
            }
        }
        return audit()
    }

    fun audit(): RansomwareCanarySpec.CanaryAuditResult {
        val observed = HashMap<String, String?>()
        var foundAnyDir = false
        for (dir in targetDirs) {
            if (!Files.exists(dir)) continue
            foundAnyDir = true
            for (entry in RansomwareCanarySpec.CANARY_FILES) {
                val file = dir.resolve(entry.fileName)
                val existing = observed[entry.fileName]
                val hash = if (Files.isRegularFile(file)) {
                    runCatching {
                        val bytes = Files.readAllBytes(file)
                        Sha256MalwareAnalyzer.sha256Hex(bytes)
                    }.getOrNull()
                } else {
                    null
                }
                // Preserve a tampered/missing state if any monitored folder failed check.
                if (existing == null && !observed.containsKey(entry.fileName)) {
                    observed[entry.fileName] = hash
                } else if (hash == null || hash != RansomwareCanarySpec.expectedSha256(entry)) {
                    observed[entry.fileName] = hash
                }
            }
        }
        return if (!foundAnyDir) {
            RansomwareCanarySpec.evaluate(emptyMap())
        } else {
            RansomwareCanarySpec.evaluate(observed)
        }
    }

    companion object {
        fun defaultTargetDirs(): List<Path> {
            val home = System.getProperty("user.home")
            return listOf(
                File(home, "Documents/.omnishield_canary").toPath(),
                File(home, "Desktop/.omnishield_canary").toPath()
            )
        }
    }
}
