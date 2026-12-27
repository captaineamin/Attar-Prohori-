package com.soldier.omnishield.desktop

import com.soldier.omnishield.core.Sha256MalwareAnalyzer
import java.io.File
import java.nio.file.FileSystems
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardWatchEventKinds
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Real Desktop (Windows/macOS/Linux) Downloads Folder Malware Watchdog using Java NIO WatchService.
 * Computes real SHA-256 digests via :shared Sha256MalwareAnalyzer and quarantines malicious files
 * to `~/.omnishield/quarantine`.
 */
class DesktopDownloadsWatchdog(
    private val downloadsDir: Path = defaultDownloadsDir(),
    private val quarantineDir: Path = defaultQuarantineDir(),
    private val knownMaliciousHashes: () -> Set<String> = { emptySet() },
    private val onAlert: (Sha256MalwareAnalyzer.FileScanReport, Path?) -> Unit
) {
    private val running = AtomicBoolean(false)
    private var worker: Thread? = null

    fun start() {
        if (!running.compareAndSet(false, true)) return
        if (!Files.exists(downloadsDir)) return
        worker = Thread({
            FileSystems.getDefault().newWatchService().use { watcher ->
                downloadsDir.register(
                    watcher,
                    StandardWatchEventKinds.ENTRY_CREATE,
                    StandardWatchEventKinds.ENTRY_MODIFY
                )
                while (running.get()) {
                    val key = try {
                        watcher.take()
                    } catch (_: InterruptedException) {
                        break
                    }
                    for (event in key.pollEvents()) {
                        val rel = event.context() as? Path ?: continue
                        val target = downloadsDir.resolve(rel)
                        if (Files.isRegularFile(target)) {
                            inspectAndQuarantineIfMalicious(target)
                        }
                    }
                    if (!key.reset()) break
                }
            }
        }, "omnishield-downloads-watchdog").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running.set(false)
        worker?.interrupt()
        worker = null
    }

    fun inspectAndQuarantineIfMalicious(filePath: Path): Sha256MalwareAnalyzer.FileScanReport {
        val digester = Sha256MalwareAnalyzer.StreamingSha256()
        val buf = ByteArray(16_384)
        var size = 0L
        Files.newInputStream(filePath).use { input ->
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digester.update(buf, 0, read)
                size += read
            }
        }
        val report = Sha256MalwareAnalyzer.analyzeFile(
            fileName = filePath.fileName.toString(),
            sizeBytes = size,
            sha256Hex = digester.digestHex(),
            knownMaliciousHashes = knownMaliciousHashes()
        )
        val quarantinedPath = if (report.verdict == Sha256MalwareAnalyzer.FileVerdict.MALICIOUS) {
            Files.createDirectories(quarantineDir)
            val dest = quarantineDir.resolve("${System.currentTimeMillis()}_${filePath.fileName}")
            runCatching {
                Files.move(filePath, dest, StandardCopyOption.REPLACE_EXISTING)
                dest
            }.getOrNull()
        } else {
            null
        }
        if (report.verdict != Sha256MalwareAnalyzer.FileVerdict.CLEAN) {
            onAlert(report, quarantinedPath)
        }
        return report
    }

    companion object {
        fun defaultDownloadsDir(): Path =
            File(System.getProperty("user.home"), "Downloads").toPath()

        fun defaultQuarantineDir(): Path =
            File(System.getProperty("user.home"), ".omnishield/quarantine").toPath()
    }
}
