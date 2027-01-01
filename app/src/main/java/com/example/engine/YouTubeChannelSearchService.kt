package com.example.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class YouTubeChannelResult(
    val title: String,
    val handleOrToken: String,
    val category: String,
    val subscriberCount: String = "",
    val isOfflineFallback: Boolean = false
)

data class YouTubeSearchOutcome(
    val results: List<YouTubeChannelResult>,
    val usedOfflineFallback: Boolean,
    val sourceLabel: String = if (usedOfflineFallback) "Offline Academic Catalog" else "Live YouTube Results"
)

object YouTubeChannelSearchService {

    private val pipedInstances = listOf(
        "https://pipedapi.kavin.rocks",
        "https://pipedapi.adminforge.de",
        "https://api.piped.private.coffee"
    )

    val studyBundles: List<Pair<String, List<String>>> = listOf(
        "STEM & Math" to listOf("Khan Academy", "3Blue1Brown", "Veritasium", "MIT OpenCourseWare"),
        "BD HSC / SSC" to listOf("10 Minute School", "Shikho", "Udvash Unmesh", "Fahad's Tutorial"),
        "Coding & CS" to listOf("freeCodeCamp.org", "CS50", "Anisul Islam", "Sumit Saha - Learn with Sumit"),
        "Quran & Islamic" to listOf("Bayyinah Institute", "Yaqeen Institute", "SeekersGuidance", "Omar Suleiman")
    )

    val offlineCatalog: List<YouTubeChannelResult> = listOf(
        YouTubeChannelResult("Khan Academy", "@khanacademy", "Math & Science", "8M+ subscribers", true),
        YouTubeChannelResult("3Blue1Brown", "@3blue1brown", "Advanced Math", "6M+ subscribers", true),
        YouTubeChannelResult("MIT OpenCourseWare", "@mitocw", "University Lectures", "5M+ subscribers", true),
        YouTubeChannelResult("Stanford Online", "@stanfordonline", "University Lectures", "2M+ subscribers", true),
        YouTubeChannelResult("TED-Ed", "@TEDEd", "Education & Curiosity", "20M+ subscribers", true),
        YouTubeChannelResult("Kurzgesagt", "@kurzgesagt", "Science & Explained", "23M+ subscribers", true),
        YouTubeChannelResult("Physics Wallah", "@PhysicsWallah", "Physics & Exam Prep", "12M+ subscribers", true),
        YouTubeChannelResult("The Organic Chemistry Tutor", "@TheOrganicChemistryTutor", "STEM", "8M+ subscribers", true),
        YouTubeChannelResult("StatQuest", "@statquest", "Statistics & ML", "1M+ subscribers", true),
        YouTubeChannelResult("CrashCourse", "@crashcourse", "History & Science", "15M+ subscribers", true),
        YouTubeChannelResult("Veritasium", "@veritasium", "Physics & Engineering", "16M+ subscribers", true),
        YouTubeChannelResult("MinutePhysics", "@minutephysics", "Physics", "5M+ subscribers", true),
        YouTubeChannelResult("freeCodeCamp.org", "@freecodecamp", "Programming", "9M+ subscribers", true),
        YouTubeChannelResult("CS50", "@cs50", "Computer Science", "2M+ subscribers", true),
        YouTubeChannelResult("CodeWithHarry", "@CodeWithHarry", "Programming", "6M+ subscribers", true),
        YouTubeChannelResult("Apna College", "@ApnaCollegeOfficial", "Coding & Placement", "6M+ subscribers", true),
        YouTubeChannelResult("Professor Leonard", "@ProfessorLeonard", "Calculus", "700K+ subscribers", true),
        YouTubeChannelResult("10 Minute School", "@10MinuteSchoolMain", "Academic & HSC/SSC", "4M+ subscribers", true),
        YouTubeChannelResult("Shikho", "@ShikhoBangladesh", "Academic & Board Prep", "1M+ subscribers", true),
        YouTubeChannelResult("Udvash Unmesh", "@UdvashUnmesh", "Admission & STEM", "1M+ subscribers", true),
        YouTubeChannelResult("ACS Future School", "@ACSFutureSchool", "Academic", "1M+ subscribers", true),
        YouTubeChannelResult("Bondi Pathshala", "@BondiPathshala", "SSC/HSC & Admission", "1M+ subscribers", true),
        YouTubeChannelResult("Onnorokom Pathshala", "@OnnorokomPathshala", "Bangla STEM", "1M+ subscribers", true),
        YouTubeChannelResult("HulkenStein HSC", "@HulkenStein", "HSC & Admission", "600K+ subscribers", true),
        YouTubeChannelResult("Anisul Islam", "@anisul-islam", "Bangla Programming", "500K+ subscribers", true),
        YouTubeChannelResult("Sumit Saha - Learn with Sumit", "@LearnwithSumit", "Web Development", "300K+ subscribers", true),
        YouTubeChannelResult("Fahad's Tutorial", "@FahadsTutorial", "Physics & SSC/HSC", "2M+ subscribers", true),
        YouTubeChannelResult("Bayyinah Institute", "@bayyinah", "Arabic & Quran", "1M+ subscribers", true),
        YouTubeChannelResult("Yaqeen Institute", "@yaqeeninstituteofficial", "Islamic Studies", "1M+ subscribers", true),
        YouTubeChannelResult("Omar Suleiman", "@omarsuleiman", "Islamic Reflections", "1M+ subscribers", true),
        YouTubeChannelResult("Mufti Menk", "@muftimenkofficial", "Islamic Guidance", "5M+ subscribers", true),
        YouTubeChannelResult("SeekersGuidance", "@SeekersGuidance", "Islamic Scholarship", "200K+ subscribers", true),
        YouTubeChannelResult("Muslim Central", "@MuslimCentral", "Islamic Lectures", "900K+ subscribers", true),
        YouTubeChannelResult("Ninja Nerd", "@NinjaNerdOfficial", "Medical Science", "3M+ subscribers", true),
        YouTubeChannelResult("Osmosis", "@osmosis", "Medical & Biology", "3M+ subscribers", true),
        YouTubeChannelResult("Unacademy", "@Unacademy", "Competitive Exams", "1M+ subscribers", true),
        YouTubeChannelResult("Numberphile", "@numberphile", "Mathematics", "4M+ subscribers", true),
        YouTubeChannelResult("Neso Academy", "@nesoacademy", "Engineering & CS", "2M+ subscribers", true)
    )

    suspend fun searchChannels(query: String): YouTubeSearchOutcome = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) {
            return@withContext YouTubeSearchOutcome(
                results = offlineCatalog.take(10),
                usedOfflineFallback = true,
                sourceLabel = "Offline Academic Catalog"
            )
        }

        // Strategy 1: Direct YouTube channel search HTML (filtered to channels via sp=EgIQAg%3D%3D)
        val directResults = fetchYouTubeSearchHtml(clean)?.let { html ->
            parseYouTubeHtmlChannels(html)
        }.orEmpty()

        // Strategy 2: Piped JSON API fallback if direct YouTube HTML returned nothing (e.g., consent/bot gate)
        val liveResults = if (directResults.isNotEmpty()) {
            directResults
        } else {
            fetchPipedChannels(clean)
        }

        val offlineMatches = filterOfflineCatalog(clean)
        if (liveResults.isNotEmpty()) {
            val seen = liveResults.map { it.title.lowercase(Locale.US) }.toHashSet()
            val merged = liveResults + offlineMatches.filter {
                it.title.lowercase(Locale.US) !in seen
            }
            YouTubeSearchOutcome(
                results = merged.take(15),
                usedOfflineFallback = false,
                sourceLabel = "Live YouTube Results"
            )
        } else {
            YouTubeSearchOutcome(
                results = offlineMatches,
                usedOfflineFallback = true,
                sourceLabel = if (offlineMatches.isNotEmpty()) {
                    "Offline Academic Catalog (No Internet)"
                } else {
                    "Offline — You can add custom channel below"
                }
            )
        }
    }

    fun filterOfflineCatalog(query: String): List<YouTubeChannelResult> {
        val normalizedQuery = YouTubeStudyGuardEngine.normalizeChannelInput(query).lowercase(Locale.US)
        val tokens = normalizedQuery.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return offlineCatalog.take(10)
        return offlineCatalog.filter { entry ->
            val hay = "${entry.title} ${entry.handleOrToken} ${entry.category}".lowercase(Locale.US)
            val compactHay = hay.replace(Regex("[^\\p{L}\\p{N}]"), "")
            val compactQuery = normalizedQuery.replace(Regex("[^\\p{L}\\p{N}]"), "")
            (compactQuery.length >= 3 && compactHay.contains(compactQuery)) ||
                tokens.all { tok -> hay.contains(tok) } ||
                tokens.any { tok -> tok.length >= 3 && hay.contains(tok) }
        }
    }

    /**
     * Resilient parser for YouTube channelRenderer JSON fragments inside ytInitialData HTML.
     * Supports both `title.simpleText` and `title.runs[0].text`, `canonicalBaseUrl`,
     * `subscriberCountText`, and full `\uXXXX` Unicode unescaping (including Bengali channel names).
     */
    fun parseYouTubeHtmlChannels(html: String): List<YouTubeChannelResult> {
        if (html.isBlank()) return emptyList()
        val results = ArrayList<YouTubeChannelResult>(12)
        val seen = HashSet<String>()

        val chunks = html.split("\"channelRenderer\":")
        for (i in 1 until chunks.size) {
            val window = chunks[i].take(3500)

            val simpleTitle = Regex(""""title"\s*:\s*\{\s*"simpleText"\s*:\s*"((?:\\.|[^"\\])+)"""")
                .find(window)?.groupValues?.get(1)
            val runsTitle = Regex(""""title"\s*:\s*\{\s*"runs"\s*:\s*\[\s*\{\s*"text"\s*:\s*"((?:\\.|[^"\\])+)"""")
                .find(window)?.groupValues?.get(1)
            val rawTitle = unescapeJsonText(simpleTitle ?: runsTitle ?: "").trim()
            if (rawTitle.isBlank() || rawTitle.length > 70) continue

            val canonical = unescapeJsonText(
                Regex(""""canonicalBaseUrl"\s*:\s*"((?:\\.|[^"\\])+)"""")
                    .find(window)?.groupValues?.get(1)
                    ?: Regex(""""url"\s*:\s*"(/@[^"\\]+)"""")
                        .find(window)?.groupValues?.get(1)
                        .orEmpty()
            ).trim()

            val subSimple = Regex(""""(?:subscriberCountText|videoCountText)"\s*:\s*\{\s*"simpleText"\s*:\s*"((?:\\.|[^"\\])+)"""")
                .find(window)?.groupValues?.get(1)
            val subscriberCount = unescapeJsonText(subSimple.orEmpty()).trim()

            val handle = when {
                canonical.startsWith("/@") -> canonical.removePrefix("/").substringBefore("/")
                else -> rawTitle.lowercase(Locale.US)
            }

            val dedupKey = "${rawTitle.lowercase(Locale.US)}|${handle.lowercase(Locale.US)}"
            val titleKey = rawTitle.lowercase(Locale.US)
            if (seen.add(dedupKey) && seen.add(titleKey)) {
                results.add(
                    YouTubeChannelResult(
                        title = rawTitle,
                        handleOrToken = handle,
                        category = if (handle.startsWith("@")) handle else "YouTube Channel",
                        subscriberCount = subscriberCount,
                        isOfflineFallback = false
                    )
                )
            }
            if (results.size >= 15) break
        }
        return results
    }

    /**
     * Parses Piped API `/search?q=...&filter=channels` JSON response.
     */
    fun parsePipedChannelsJson(json: String): List<YouTubeChannelResult> {
        if (json.isBlank()) return emptyList()
        val results = ArrayList<YouTubeChannelResult>(12)
        val seen = HashSet<String>()
        val items = json.split("\"type\":\"channel\"")
        for (i in 0 until items.size - 1) {
            val tail = items[i].takeLast(600)
            val head = items[i + 1].take(800)
            val combined = tail + head
            val rawName = Regex(""""name"\s*:\s*"((?:\\.|[^"\\])+)"""").find(combined)?.groupValues?.get(1)
                ?: continue
            val name = unescapeJsonText(rawName).trim()
            if (name.isBlank() || name.length > 70) continue

            val rawUrl = Regex(""""url"\s*:\s*"((?:\\.|[^"\\])+)"""").find(combined)?.groupValues?.get(1).orEmpty()
            val cleanUrl = unescapeJsonText(rawUrl)
            val handle = if (cleanUrl.contains("/@")) {
                "@" + cleanUrl.substringAfter("/@").substringBefore("/")
            } else {
                name.lowercase(Locale.US)
            }

            val subsMatch = Regex(""""subscribers"\s*:\s*(-?\d+)""").find(combined)?.groupValues?.get(1)?.toLongOrNull()
            val subText = if (subsMatch != null && subsMatch > 0) formatSubscriberCount(subsMatch) else ""

            if (seen.add(name.lowercase(Locale.US))) {
                results.add(
                    YouTubeChannelResult(
                        title = name,
                        handleOrToken = handle,
                        category = if (handle.startsWith("@")) handle else "YouTube Channel",
                        subscriberCount = subText,
                        isOfflineFallback = false
                    )
                )
            }
            if (results.size >= 15) break
        }
        return results
    }

    private fun formatSubscriberCount(count: Long): String {
        return when {
            count >= 1_000_000L -> String.format(Locale.US, "%.1fM subscribers", count / 1_000_000.0)
            count >= 1_000L -> String.format(Locale.US, "%.0fK subscribers", count / 1_000.0)
            else -> "$count subscribers"
        }
    }

    private fun fetchYouTubeSearchHtml(query: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = URL("https://www.youtube.com/results?search_query=$encoded&sp=EgIQAg%3D%3D")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 4500
                readTimeout = 4500
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                )
                setRequestProperty("Accept-Language", "en-US,en;q=0.9,bn;q=0.8")
                setRequestProperty("Cookie", "CONSENT=YES+cb.20210328-17-p0.en+FX+999; SOCS=CAI")
            }
            if (conn.responseCode !in 200..299) return null
            readLimitedBody(conn, maxChars = 900_000)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    private fun fetchPipedChannels(query: String): List<YouTubeChannelResult> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        for (base in pipedInstances) {
            var conn: HttpURLConnection? = null
            try {
                val url = URL("$base/search?q=$encoded&filter=channels")
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = 3500
                    readTimeout = 3500
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "AttarProhori/4.0")
                }
                if (conn.responseCode in 200..299) {
                    val body = readLimitedBody(conn, maxChars = 250_000)
                    val parsed = parsePipedChannelsJson(body)
                    if (parsed.isNotEmpty()) return parsed
                }
            } catch (_: Exception) {
                // Try next mirror silently
            } finally {
                runCatching { conn?.disconnect() }
            }
        }
        return emptyList()
    }

    private fun readLimitedBody(conn: HttpURLConnection, maxChars: Int): String {
        return BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
            val sb = StringBuilder()
            val buf = CharArray(4096)
            var totalRead = 0
            var read = reader.read(buf)
            while (read != -1 && totalRead < maxChars) {
                sb.append(buf, 0, read)
                totalRead += read
                read = reader.read(buf)
            }
            sb.toString()
        }
    }

    fun unescapeJsonText(raw: String): String {
        if (!raw.contains('\\')) return raw
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '\\' && i + 1 < raw.length) {
                when (val next = raw[i + 1]) {
                    'u' -> {
                        if (i + 5 < raw.length) {
                            val hex = raw.substring(i + 2, i + 6)
                            val code = hex.toIntOrNull(16)
                            if (code != null) {
                                sb.append(code.toChar())
                                i += 6
                                continue
                            }
                        }
                        sb.append(next)
                        i += 2
                    }
                    '"' -> { sb.append('"'); i += 2 }
                    '\\' -> { sb.append('\\'); i += 2 }
                    '/' -> { sb.append('/'); i += 2 }
                    'n' -> { sb.append(' '); i += 2 }
                    't' -> { sb.append(' '); i += 2 }
                    else -> { sb.append(next); i += 2 }
                }
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }
}
