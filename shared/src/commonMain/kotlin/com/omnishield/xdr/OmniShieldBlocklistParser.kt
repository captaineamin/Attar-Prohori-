package com.omnishield.xdr.bridge

/**
 * Pure Kotlin parser & fast matcher for public threat/ad/malware blocklists.
 * Supports:
 * - Standard hosts files (`0.0.0.0 example.com`, `127.0.0.1 example.com # comment`)
 * - Plain domain lists (`example.com`)
 * - Adblock/DNS rules (`||example.com^`)
 * Strictly validates domain labels and caps parsed entries to guard against malformed feeds.
 */
object OmniShieldBlocklistParser {

    data class ThreatFeedSource(
        val id: String,
        val name: String,
        val url: String,
        val license: String,
        val description: String
    )

    val PUBLIC_FEEDS: List<ThreatFeedSource> = listOf(
        ThreatFeedSource(
            id = "stevenblack_hosts",
            name = "StevenBlack Unified Hosts",
            url = "https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts",
            license = "MIT",
            description = "Unified adware & malware hosts blocklist."
        ),
        ThreatFeedSource(
            id = "urlhaus_hostfile",
            name = "Abuse.ch URLhaus Malware",
            url = "https://urlhaus.abuse.ch/downloads/hostfile/",
            license = "CC0",
            description = "Active malware distribution hosts feed."
        )
    )

    private val excludedDomains = setOf(
        "localhost",
        "localhost.localdomain",
        "local",
        "broadcasthost",
        "ip6-localhost",
        "ip6-loopback",
        "ip6-localnet",
        "ip6-mcastprefix",
        "ip6-allnodes",
        "ip6-allrouters",
        "ip6-allhosts",
        "0.0.0.0"
    )

    private val domainRegex = Regex("^(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,63}$")

    fun parseLines(
        lines: Sequence<String>,
        maxEntries: Int = 50_000
    ): Set<String> {
        val safeMax = maxEntries.coerceIn(1, 200_000)
        val result = LinkedHashSet<String>()
        for (rawLine in lines) {
            if (result.size >= safeMax) break
            val domain = extractValidDomain(rawLine) ?: continue
            result.add(domain)
        }
        return result
    }

    fun parseText(text: String, maxEntries: Int = 50_000): Set<String> =
        parseLines(text.lineSequence(), maxEntries = maxEntries)

    fun extractValidDomain(rawLine: String): String? {
        if (rawLine.length > 512) return null
        val noComment = rawLine.substringBefore('#').substringBefore('!').trim()
        if (noComment.isEmpty()) return null

        val candidate = when {
            noComment.startsWith("||") && noComment.contains('^') -> {
                noComment.removePrefix("||").substringBefore('^').substringBefore('/')
            }
            noComment.startsWith("0.0.0.0 ") ||
                noComment.startsWith("0.0.0.0\t") ||
                noComment.startsWith("127.0.0.1 ") ||
                noComment.startsWith("127.0.0.1\t") ||
                noComment.startsWith("::1 ") ||
                noComment.startsWith("::1\t") -> {
                noComment.split(Regex("\\s+")).getOrNull(1).orEmpty()
            }
            noComment.startsWith("@@") || noComment.startsWith('[') || noComment.contains(' ') -> return null
            else -> noComment
        }.trim().trimEnd('.').lowercase()

        if (candidate.length < 4 || candidate.length > 253) return null
        if (candidate in excludedDomains) return null
        if (candidate.endsWith(".local") || candidate.endsWith(".localhost")) return null
        if (!domainRegex.matches(candidate)) return null
        return candidate
    }

    /**
     * Checks exact domain or any parent suffix in O(label_depth) time.
     * Example: `tracker.sub.bad.com` matches `bad.com`.
     */
    fun matchesDomain(domain: String, blockedDomains: Set<String>): Boolean {
        if (blockedDomains.isEmpty()) return false
        var current = domain.trim().trimEnd('.').lowercase()
        if (current.isEmpty()) return false
        while (true) {
            if (current in blockedDomains) return true
            val dotIdx = current.indexOf('.')
            if (dotIdx <= 0 || dotIdx == current.lastIndex) break
            current = current.substring(dotIdx + 1)
        }
        return false
    }
}
