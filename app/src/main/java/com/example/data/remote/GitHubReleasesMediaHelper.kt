package com.example.data.remote

import com.example.security.SafeUrlValidator
import java.net.URI
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Zero-cost motivation media helper backed by public GitHub Releases.
 *
 * Uses no API keys and incurs $0 Firebase Storage cost:
 * - Images (.jpg/.jpeg/.png/.webp), Audio (.mp3/.m4a/.ogg/.wav), Video (.mp4/.webm),
 *   and optional `motivations.json` manifests are hosted as GitHub Release assets.
 * - Strictly blocks executable extensions (.apk/.aab/.dex/.jar/.so) to remain Play-policy safe.
 * - Reuses [SafeUrlValidator] for HTTPS-only, SSRF-safe, redirect-validated connections.
 */
object GitHubReleasesMediaHelper {

    const val DEFAULT_OWNER = "captaineamin"
    const val DEFAULT_REPO = "Attar-Prohori-"

    private const val MAX_JSON_RESPONSE_BYTES = 1024 * 1024 // 1 MB
    private val safeSlugRegex = Regex("""^[A-Za-z0-9._-]+$""")

    private val imageExtensions = setOf(".jpg", ".jpeg", ".png", ".webp")
    private val audioExtensions = setOf(".mp3", ".m4a", ".ogg", ".wav")
    private val videoExtensions = setOf(".mp4", ".webm")
    private val jsonExtensions = setOf(".json")

    private val allowedGitHubHosts = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "raw.githubusercontent.com"
    )

    enum class AssetKind {
        IMAGE,
        AUDIO,
        VIDEO,
        FEED_JSON,
        UNSUPPORTED
    }

    data class GitHubReleaseAsset(
        val name: String,
        val downloadUrl: String,
        val sizeBytes: Long,
        val contentType: String,
        val kind: AssetKind
    ) {
        val sizeLabel: String
            get() = when {
                sizeBytes >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f MB", sizeBytes / (1024.0 * 1024.0))
                sizeBytes >= 1024L -> "${sizeBytes / 1024L} KB"
                else -> "$sizeBytes B"
            }
    }

    data class GitHubReleaseSummary(
        val tagName: String,
        val releaseName: String,
        val assets: List<GitHubReleaseAsset>,
        val skippedExecutableCount: Int
    )

    fun classifyAssetKind(nameOrUrl: String): AssetKind {
        val cleanPath = runCatching {
            val uri = URI(nameOrUrl.trim())
            (uri.path ?: nameOrUrl).lowercase()
        }.getOrDefault(nameOrUrl.trim().lowercase())
            .substringBefore('?')
            .substringBefore('#')
        return when {
            imageExtensions.any { cleanPath.endsWith(it) } -> AssetKind.IMAGE
            audioExtensions.any { cleanPath.endsWith(it) } -> AssetKind.AUDIO
            videoExtensions.any { cleanPath.endsWith(it) } -> AssetKind.VIDEO
            jsonExtensions.any { cleanPath.endsWith(it) } -> AssetKind.FEED_JSON
            else -> AssetKind.UNSUPPORTED
        }
    }

    fun isGitHubHostedMediaUrl(rawUrl: String): Boolean {
        if (!SafeUrlValidator.isSafeHttpsUrl(rawUrl)) return false
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        val host = uri.host?.lowercase() ?: return false
        if (host !in allowedGitHubHosts) return false
        val path = uri.path?.lowercase().orEmpty()
        if (host == "github.com" && !path.contains("/releases/download/")) return false
        return classifyAssetKind(path) in setOf(AssetKind.IMAGE, AssetKind.AUDIO, AssetKind.VIDEO, AssetKind.FEED_JSON)
    }

    fun isSafeMediaAssetUrl(rawUrl: String): Boolean {
        if (!SafeUrlValidator.isSafeHttpsUrl(rawUrl)) return false
        return classifyAssetKind(rawUrl) != AssetKind.UNSUPPORTED
    }

    fun buildReleaseAssetUrl(
        owner: String,
        repo: String,
        tag: String,
        fileName: String
    ): String? {
        val cleanOwner = owner.trim()
        val cleanRepo = repo.trim()
        val cleanTag = tag.trim()
        val cleanFile = fileName.trim()
        if (!safeSlugRegex.matches(cleanOwner) ||
            !safeSlugRegex.matches(cleanRepo) ||
            !safeSlugRegex.matches(cleanTag) ||
            cleanFile.isEmpty() ||
            cleanFile.contains("..") ||
            cleanFile.contains("/") ||
            cleanFile.contains("\\")
        ) {
            return null
        }
        if (classifyAssetKind(cleanFile) == AssetKind.UNSUPPORTED) return null
        val encodedFile = URLEncoder.encode(cleanFile, Charsets.UTF_8.name()).replace("+", "%20")
        return "https://github.com/$cleanOwner/$cleanRepo/releases/download/$cleanTag/$encodedFile"
    }

    /**
     * Parses a GitHub Releases API JSON payload (from `/releases/latest` or `/releases/tags/{tag}`)
     * and returns only safe media assets (image, audio, video, or motivations JSON feed).
     */
    fun parseReleaseAssetsJson(rawJson: String): Result<GitHubReleaseSummary> = runCatching {
        val root = JSONObject(rawJson)
        val tag = root.optString("tag_name").trim().ifEmpty { "latest" }
        val title = root.optString("name").trim().ifEmpty { tag }
        val assetsArr = root.optJSONArray("assets") ?: JSONArray()
        val mediaAssets = mutableListOf<GitHubReleaseAsset>()
        var skipped = 0
        for (i in 0 until assetsArr.length()) {
            val obj = assetsArr.optJSONObject(i) ?: continue
            val name = obj.optString("name").trim()
            val url = obj.optString("browser_download_url").trim()
            val kind = classifyAssetKind(name.ifEmpty { url })
            if (kind == AssetKind.UNSUPPORTED || !SafeUrlValidator.isSafeHttpsUrl(url)) {
                skipped++
                continue
            }
            mediaAssets += GitHubReleaseAsset(
                name = name,
                downloadUrl = url,
                sizeBytes = obj.optLong("size", 0L).coerceAtLeast(0L),
                contentType = obj.optString("content_type").trim(),
                kind = kind
            )
        }
        GitHubReleaseSummary(
            tagName = tag,
            releaseName = title,
            assets = mediaAssets,
            skippedExecutableCount = skipped
        )
    }

    /**
     * Parses an optional zero-cost `motivations.json` manifest hosted in a GitHub Release.
     * Any item with an unsafe or non-media URL is sanitized out instead of crashing.
     */
    fun parseMotivationFeedJson(rawJson: String): List<MotivationDoc> = runCatching {
        val arr = when {
            rawJson.trimStart().startsWith("[") -> JSONArray(rawJson)
            else -> JSONObject(rawJson).optJSONArray("motivations") ?: JSONArray()
        }
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim().take(120)
                val message = obj.optString("message").trim().take(1000)
                if (title.length < 2 || message.length < 4) continue
                val rawImg = obj.optString("imageUrl").trim()
                val rawAudio = obj.optString("audioUrl").trim()
                val rawVideo = obj.optString("videoUrl").trim()
                val safeImg = rawImg.takeIf { it.isNotEmpty() && isSafeMediaAssetUrl(it) }.orEmpty()
                val safeAudio = rawAudio.takeIf { it.isNotEmpty() && classifyAssetKind(it) == AssetKind.AUDIO && SafeUrlValidator.isSafeHttpsUrl(it) }.orEmpty()
                val safeVideo = rawVideo.takeIf { it.isNotEmpty() && classifyAssetKind(it) == AssetKind.VIDEO && SafeUrlValidator.isSafeHttpsUrl(it) }.orEmpty()
                val id = obj.optString("id").trim().ifEmpty { "gh_mot_$i" }.take(80)
                add(
                    MotivationDoc(
                        id = id,
                        title = title,
                        message = message,
                        sourceRef = obj.optString("sourceRef").trim().ifEmpty { "SOLDIER • GitHub Releases" }.take(120),
                        targetCountry = obj.optString("targetCountry", "ALL").trim().uppercase().take(10),
                        targetReligion = obj.optString("targetReligion", "ALL").trim().uppercase().take(20),
                        targetLanguage = obj.optString("targetLanguage", "ALL").trim().lowercase().take(8),
                        imageUrl = safeImg,
                        audioUrl = safeAudio,
                        videoUrl = safeVideo,
                        contentType = obj.optString("contentType", "QUOTE").trim().uppercase().take(16),
                        campaignName = obj.optString("campaignName").trim().take(80),
                        accentHex = SafeUrlValidator.sanitizeAccentHex(obj.optString("accentHex", "#10B981")),
                        displayMode = if (obj.optString("displayMode").equals("FLOATING", true)) "FLOATING" else "FULLSCREEN",
                        triggerType = obj.optString("triggerType", "ANY").trim().uppercase().take(24),
                        category = obj.optString("category", "HOPE").trim().uppercase().take(32),
                        autoDownload = obj.optBoolean("autoDownload", true),
                        requireConsentPlay = obj.optBoolean("requireConsentPlay", true),
                        speakMessageAloud = obj.optBoolean("speakMessageAloud", true),
                        active = obj.optBoolean("active", true)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    /**
     * Fetches the asset list for a public GitHub Release (latest or a specific tag).
     * Requires zero tokens for public repositories.
     */
    suspend fun fetchReleaseAssets(
        owner: String = DEFAULT_OWNER,
        repo: String = DEFAULT_REPO,
        tag: String? = null
    ): Result<GitHubReleaseSummary> = withContext(Dispatchers.IO) {
        val cleanOwner = owner.trim()
        val cleanRepo = repo.trim()
        val cleanTag = tag?.trim().orEmpty()
        if (!safeSlugRegex.matches(cleanOwner) || !safeSlugRegex.matches(cleanRepo)) {
            return@withContext Result.failure(IllegalArgumentException("Enter a valid GitHub owner and repository name."))
        }
        val apiUrl = if (cleanTag.isEmpty() || cleanTag.equals("latest", ignoreCase = true)) {
            "https://api.github.com/repos/$cleanOwner/$cleanRepo/releases/latest"
        } else {
            if (!safeSlugRegex.matches(cleanTag)) {
                return@withContext Result.failure(IllegalArgumentException("Enter a valid release tag (letters, numbers, ., _, -)."))
            }
            "https://api.github.com/repos/$cleanOwner/$cleanRepo/releases/tags/$cleanTag"
        }

        val conn = SafeUrlValidator.openSafeHttpsConnection(
            rawUrl = apiUrl,
            connectTimeoutMs = 8000,
            readTimeoutMs = 15000,
            headers = mapOf("Accept" to "application/vnd.github+json")
        ) ?: return@withContext Result.failure(IllegalStateException("Could not reach GitHub API safely."))

        try {
            val code = conn.responseCode
            when (code) {
                in 200..299 -> {
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                        val sb = StringBuilder()
                        val buf = CharArray(4096)
                        var total = 0
                        while (true) {
                            val read = reader.read(buf)
                            if (read <= 0) break
                            total += read
                            if (total > MAX_JSON_RESPONSE_BYTES) {
                                return@withContext Result.failure(IllegalStateException("Release response exceeded 1 MB limit."))
                            }
                            sb.append(buf, 0, read)
                        }
                        sb.toString()
                    }
                    parseReleaseAssetsJson(body)
                }
                404 -> Result.failure(
                    IllegalStateException(
                        if (cleanTag.isEmpty()) "No published release found on $cleanOwner/$cleanRepo yet. Create a Release with your media files first."
                        else "Release tag '$cleanTag' was not found on $cleanOwner/$cleanRepo."
                    )
                )
                403, 429 -> Result.failure(
                    IllegalStateException("GitHub API rate limit reached (60/hr unauthenticated). Wait a minute or paste the direct release download URL.")
                )
                else -> Result.failure(IllegalStateException("GitHub API returned HTTP $code."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn.disconnect()
        }
    }
}
