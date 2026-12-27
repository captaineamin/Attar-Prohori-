package com.example.xdr

import android.content.Context
import com.omnishield.xdr.bridge.OmniShieldBlocklistParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentLinkedDeque
import java.util.concurrent.atomic.AtomicLong

data class OmniShieldFeedStatus(
    val syncedDomainCount: Int = 0,
    val lastSyncedAtMillis: Long = 0L,
    val lastSourceName: String = "Not synced yet",
    val isSyncing: Boolean = false,
    val lastError: String? = null
)

data class OmniShieldLiveTelemetry(
    val evaluatedDnsCount: Long = 0L,
    val blockedDnsCount: Long = 0L,
    val lastBlockedDomain: String = "",
    val lastBlockedReason: String = "",
    val recentBlockedEntries: List<String> = emptyList()
)

/**
 * Real HTTPS public threat-feed downloader + on-device cache + live DNS telemetry bridge.
 * Feeds parsed blocklist domains directly into LocalShieldVpnService with O(label_depth) lookup.
 */
object OmniShieldFeedSyncManager {

    private const val CACHE_FILE_NAME = "omnishield_blocklist_cache.txt"
    private const val PREFS_NAME = "omnishield_xdr_feed_prefs"
    private const val KEY_LAST_SYNC = "last_sync_ms"
    private const val KEY_LAST_SOURCE = "last_source_name"
    private const val MAX_BYTES_PER_FEED = 8 * 1024 * 1024L // 8 MB safety cap
    private const val MAX_DOMAINS = 50_000
    private const val MAX_RECENT_BLOCKS = 12

    @Volatile
    private var activeBlocklist: Set<String> = emptySet()

    @Volatile
    private var cacheLoaded = false

    private val evaluatedCounter = AtomicLong(0L)
    private val blockedCounter = AtomicLong(0L)
    private val recentBlocked = ConcurrentLinkedDeque<String>()

    private val _feedStatus = MutableStateFlow(OmniShieldFeedStatus())
    val feedStatus: StateFlow<OmniShieldFeedStatus> = _feedStatus.asStateFlow()

    private val _liveTelemetry = MutableStateFlow(OmniShieldLiveTelemetry())
    val liveTelemetry: StateFlow<OmniShieldLiveTelemetry> = _liveTelemetry.asStateFlow()

    fun ensureCacheLoaded(context: Context) {
        if (cacheLoaded) return
        synchronized(this) {
            if (cacheLoaded) return
            val appCtx = context.applicationContext
            val file = File(appCtx.filesDir, CACHE_FILE_NAME)
            val loaded = if (file.exists() && file.canRead()) {
                runCatching {
                    file.bufferedReader().useLines { lines ->
                        OmniShieldBlocklistParser.parseLines(lines, maxEntries = MAX_DOMAINS)
                    }
                }.getOrDefault(emptySet())
            } else {
                emptySet()
            }
            activeBlocklist = loaded
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            _feedStatus.value = OmniShieldFeedStatus(
                syncedDomainCount = loaded.size,
                lastSyncedAtMillis = prefs.getLong(KEY_LAST_SYNC, 0L),
                lastSourceName = prefs.getString(KEY_LAST_SOURCE, "Not synced yet").orEmpty()
                    .ifBlank { "Not synced yet" }
            )
            cacheLoaded = true
        }
    }

    fun isBlockedByThreatFeed(domain: String): Boolean =
        OmniShieldBlocklistParser.matchesDomain(domain, activeBlocklist)

    fun currentSyncedDomains(): Set<String> = activeBlocklist

    fun recordDnsEvaluated() {
        val total = evaluatedCounter.incrementAndGet()
        if (total <= 10L || total % 5L == 0L) {
            val prev = _liveTelemetry.value
            _liveTelemetry.value = prev.copy(
                evaluatedDnsCount = total,
                blockedDnsCount = blockedCounter.get()
            )
        }
    }

    fun recordDnsBlocked(domain: String, reason: String) {
        val blocked = blockedCounter.incrementAndGet()
        val evaluated = evaluatedCounter.get().coerceAtLeast(blocked)
        val entry = "$domain • $reason"
        recentBlocked.addFirst(entry)
        while (recentBlocked.size > MAX_RECENT_BLOCKS) {
            recentBlocked.pollLast()
        }
        _liveTelemetry.value = OmniShieldLiveTelemetry(
            evaluatedDnsCount = evaluated,
            blockedDnsCount = blocked,
            lastBlockedDomain = domain,
            lastBlockedReason = reason,
            recentBlockedEntries = recentBlocked.toList()
        )
    }

    fun clearLocalCache(context: Context) {
        val appCtx = context.applicationContext
        runCatching { File(appCtx.filesDir, CACHE_FILE_NAME).delete() }
        activeBlocklist = emptySet()
        evaluatedCounter.set(0L)
        blockedCounter.set(0L)
        recentBlocked.clear()
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        _feedStatus.value = OmniShieldFeedStatus(lastSourceName = "Cleared")
        _liveTelemetry.value = OmniShieldLiveTelemetry()
    }

    suspend fun syncFeed(
        context: Context,
        feed: OmniShieldBlocklistParser.ThreatFeedSource
    ): Result<OmniShieldFeedStatus> = withContext(Dispatchers.IO) {
        if (!feed.url.startsWith("https://")) {
            return@withContext Result.failure(IllegalArgumentException("Only HTTPS threat feeds are permitted."))
        }
        val appCtx = context.applicationContext
        _feedStatus.value = _feedStatus.value.copy(isSyncing = true, lastError = null)

        var conn: HttpURLConnection? = null
        try {
            val url = URL(feed.url)
            conn = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 10_000
                readTimeout = 15_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "SOLDIER-OmniShieldXDR/4.1")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                error("Feed returned HTTP $code")
            }

            val parsed = LinkedHashSet<String>()
            var bytesRead = 0L
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                var line = reader.readLine()
                while (line != null && parsed.size < MAX_DOMAINS && bytesRead < MAX_BYTES_PER_FEED) {
                    bytesRead += line.length + 1
                    val domain = OmniShieldBlocklistParser.extractValidDomain(line)
                    if (domain != null) {
                        parsed.add(domain)
                    }
                    line = reader.readLine()
                }
            }

            if (parsed.isEmpty()) {
                error("No valid domains parsed from feed.")
            }

            // Merge with existing cache up to cap so multiple feeds complement each other.
            val merged = LinkedHashSet<String>(parsed.size + activeBlocklist.size)
            merged.addAll(parsed)
            for (existing in activeBlocklist) {
                if (merged.size >= MAX_DOMAINS) break
                merged.add(existing)
            }

            val cacheFile = File(appCtx.filesDir, CACHE_FILE_NAME)
            val tmpFile = File(appCtx.filesDir, "$CACHE_FILE_NAME.tmp")
            tmpFile.bufferedWriter(Charsets.UTF_8).use { writer ->
                for (d in merged) {
                    writer.write(d)
                    writer.newLine()
                }
            }
            if (!tmpFile.renameTo(cacheFile)) {
                tmpFile.copyTo(cacheFile, overwrite = true)
                tmpFile.delete()
            }

            val now = System.currentTimeMillis()
            activeBlocklist = merged
            cacheLoaded = true
            appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_LAST_SYNC, now)
                .putString(KEY_LAST_SOURCE, feed.name)
                .apply()

            val updated = OmniShieldFeedStatus(
                syncedDomainCount = merged.size,
                lastSyncedAtMillis = now,
                lastSourceName = feed.name,
                isSyncing = false,
                lastError = null
            )
            _feedStatus.value = updated
            Result.success(updated)
        } catch (t: Throwable) {
            val msg = t.message?.take(120) ?: "Network error while syncing feed."
            _feedStatus.value = _feedStatus.value.copy(isSyncing = false, lastError = msg)
            Result.failure(t)
        } finally {
            runCatching { conn?.disconnect() }
        }
    }
}
