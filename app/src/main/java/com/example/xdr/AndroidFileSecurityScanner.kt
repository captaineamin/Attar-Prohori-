package com.example.xdr

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import com.soldier.omnishield.core.RansomwareCanarySpec
import com.soldier.omnishield.core.Sha256MalwareAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Real Android file SHA-256 malware scanner (uses zero-permission SAF URIs — Play Policy safe)
 * and real Ransomware Canary Trap deployer/auditor inside app-owned Documents storage.
 */
object AndroidFileSecurityScanner {

    private const val CANARY_DIR_NAME = ".soldier_canary"
    private const val MAX_SCAN_BYTES = 128L * 1024L * 1024L // 128 MB cap

    suspend fun scanContentUri(
        context: Context,
        uri: Uri,
        knownMaliciousHashes: Set<String> = emptySet()
    ): Result<Sha256MalwareAnalyzer.FileScanReport> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var displayName = "selected_file"
            var reportedSize = 0L
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                            displayName = cursor.getString(nameIdx).orEmpty().ifBlank { displayName }
                        }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            reportedSize = cursor.getLong(sizeIdx)
                        }
                    }
                }

            val digester = Sha256MalwareAnalyzer.StreamingSha256()
            var totalBytes = 0L
            val buf = ByteArray(16_384)
            resolver.openInputStream(uri)?.use { stream ->
                while (totalBytes < MAX_SCAN_BYTES) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    digester.update(buf, 0, read)
                    totalBytes += read
                }
            } ?: error("Unable to open selected file stream.")

            val hex = digester.digestHex()
            val finalSize = if (reportedSize > 0L) reportedSize else totalBytes
            Sha256MalwareAnalyzer.analyzeFile(
                fileName = displayName,
                sizeBytes = finalSize,
                sha256Hex = hex,
                knownMaliciousHashes = knownMaliciousHashes
            )
        }
    }

    private fun canaryDirectory(context: Context): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
        return File(base, CANARY_DIR_NAME)
    }

    suspend fun deployCanaryTraps(context: Context): RansomwareCanarySpec.CanaryAuditResult =
        withContext(Dispatchers.IO) {
            val dir = canaryDirectory(context)
            if (!dir.exists()) dir.mkdirs()
            for (entry in RansomwareCanarySpec.CANARY_FILES) {
                val f = File(dir, entry.fileName)
                f.writeText(entry.seedContent, Charsets.UTF_8)
            }
            auditCanaryTraps(context)
        }

    suspend fun auditCanaryTraps(context: Context): RansomwareCanarySpec.CanaryAuditResult =
        withContext(Dispatchers.IO) {
            val dir = canaryDirectory(context)
            if (!dir.exists()) {
                return@withContext RansomwareCanarySpec.evaluate(emptyMap())
            }
            val observed = HashMap<String, String?>()
            var anyPresent = false
            for (entry in RansomwareCanarySpec.CANARY_FILES) {
                val f = File(dir, entry.fileName)
                if (!f.exists() || !f.isFile) {
                    observed[entry.fileName] = null
                } else {
                    anyPresent = true
                    val digester = Sha256MalwareAnalyzer.StreamingSha256()
                    runCatching {
                        f.inputStream().use { input ->
                            val buf = ByteArray(4096)
                            while (true) {
                                val r = input.read(buf)
                                if (r <= 0) break
                                digester.update(buf, 0, r)
                            }
                        }
                        observed[entry.fileName] = digester.digestHex()
                    }.onFailure {
                        observed[entry.fileName] = null
                    }
                }
            }
            if (!anyPresent && observed.values.all { it == null }) {
                RansomwareCanarySpec.evaluate(emptyMap())
            } else {
                RansomwareCanarySpec.evaluate(observed)
            }
        }
}
