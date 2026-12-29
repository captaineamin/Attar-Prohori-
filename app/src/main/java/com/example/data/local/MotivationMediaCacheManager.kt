package com.example.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Offline-first local media cache for SOLDIER Hope & Motivation Center.
 * Downloads safe HTTPS images, audio, and videos (including zero-cost
 * GitHub Releases assets) into app-private storage so previously fetched
 * content works seamlessly offline. Never downloads executable files.
 */
object MotivationMediaCacheManager {
    private const val CACHE_DIR_NAME = "hope_media_cache"
    private const val MAX_IMAGE_OR_AUDIO_BYTES = 10L * 1024L * 1024L // 10 MB
    private const val MAX_VIDEO_BYTES = 30L * 1024L * 1024L // 30 MB
    private const val MAX_TOTAL_CACHE_BYTES = 120L * 1024L * 1024L // 120 MB

    private val blockedExtensions = setOf(
        ".apk", ".aab", ".dex", ".jar", ".so", ".exe", ".sh", ".bat", ".js", ".html"
    )

    private fun cacheDir(context: Context): File =
        File(context.filesDir, CACHE_DIR_NAME).apply { if (!exists()) mkdirs() }

    private fun isBlockedExecutableUrl(url: String): Boolean {
        val path = runCatching { URL(url).path.lowercase() }.getOrDefault("")
        return blockedExtensions.any { path.endsWith(it) }
    }

    private fun safeExtension(url: String, isVideo: Boolean): String {
        val path = runCatching { URL(url).path.lowercase() }.getOrDefault("")
        return when {
            path.endsWith(".mp4") -> ".mp4"
            path.endsWith(".webm") -> ".webm"
            path.endsWith(".mp3") -> ".mp3"
            path.endsWith(".m4a") -> ".m4a"
            path.endsWith(".ogg") -> ".ogg"
            path.endsWith(".wav") -> ".wav"
            path.endsWith(".png") -> ".png"
            path.endsWith(".webp") -> ".webp"
            path.endsWith(".jpg") || path.endsWith(".jpeg") -> ".jpg"
            isVideo -> ".mp4"
            else -> ".bin"
        }
    }

    private fun fileNameFor(url: String, isVideo: Boolean): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(url.trim().toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(24)
        return "hope_$digest${safeExtension(url, isVideo)}"
    }

    fun getCachedFile(context: Context, rawUrl: String, isVideo: Boolean = false): File? {
        val clean = rawUrl.trim()
        if (!clean.startsWith("https://", ignoreCase = true)) return null
        if (isBlockedExecutableUrl(clean)) return null
        val target = File(cacheDir(context), fileNameFor(clean, isVideo))
        return if (target.exists() && target.length() > 0L) target else null
    }

    fun getCachedUri(context: Context, rawUrl: String, isVideo: Boolean = false): Uri? =
        getCachedFile(context, rawUrl, isVideo)?.let { Uri.fromFile(it) }

    suspend fun downloadIfNeeded(
        context: Context,
        rawUrl: String,
        isVideo: Boolean = false
    ): Result<File> = withContext(Dispatchers.IO) {
        val clean = rawUrl.trim()
        if (!com.example.security.SafeUrlValidator.isSafeHttpsUrl(clean) || isBlockedExecutableUrl(clean)) {
            return@withContext Result.failure(IllegalArgumentException("Only safe public HTTPS media URLs can be cached."))
        }
        val dir = cacheDir(context)
        val target = File(dir, fileNameFor(clean, isVideo))
        if (target.exists() && target.length() > 0L) {
            target.setLastModified(System.currentTimeMillis())
            return@withContext Result.success(target)
        }
        val maxBytes = if (isVideo) MAX_VIDEO_BYTES else MAX_IMAGE_OR_AUDIO_BYTES
        val temp = File(dir, "${target.name}.tmp")
        var conn: HttpURLConnection? = null
        try {
            trimCacheIfNeeded(dir, maxBytes)
            conn = com.example.security.SafeUrlValidator.openSafeHttpsConnection(
                rawUrl = clean,
                connectTimeoutMs = 8000,
                readTimeoutMs = 20000
            ) ?: return@withContext Result.failure(SecurityException("Blocked unsafe or unreachable URL."))
            if (conn.responseCode !in 200..299) {
                return@withContext Result.failure(IllegalStateException("HTTP ${conn.responseCode}"))
            }
            val declaredLength = conn.contentLengthLong
            if (declaredLength > maxBytes) {
                return@withContext Result.failure(IllegalStateException("Media exceeds cache limit."))
            }
            var total = 0L
            conn.inputStream.use { input ->
                FileOutputStream(temp).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > maxBytes) {
                            throw IllegalStateException("Media exceeds cache limit.")
                        }
                        output.write(buf, 0, read)
                    }
                    output.flush()
                }
            }
            if (total <= 0L) {
                temp.delete()
                return@withContext Result.failure(IllegalStateException("Empty media file."))
            }
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            Result.success(target)
        } catch (e: Exception) {
            temp.delete()
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    private fun trimCacheIfNeeded(dir: File, incomingBytes: Long) {
        val files = dir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") } ?: return
        var total = files.sumOf { it.length() }
        if (total + incomingBytes <= MAX_TOTAL_CACHE_BYTES) return
        val sorted = files.sortedBy { it.lastModified() }
        for (f in sorted) {
            if (total + incomingBytes <= MAX_TOTAL_CACHE_BYTES) break
            val len = f.length()
            if (f.delete()) total -= len
        }
    }

    fun getCacheSizeBytes(context: Context): Long {
        val dir = cacheDir(context)
        return dir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
    }

    fun getCacheFileCount(context: Context): Int {
        val dir = cacheDir(context)
        return dir.listFiles()?.count { it.isFile && !it.name.endsWith(".tmp") } ?: 0
    }

    fun clearCache(context: Context): Boolean {
        val dir = cacheDir(context)
        return dir.listFiles()?.all { it.delete() } ?: true
    }
}
