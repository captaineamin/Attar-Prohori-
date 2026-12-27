package com.soldier.omnishield.core

/**
 * Pure KMP Anti-Phishing, Punycode, Homoglyph & Typosquatting Detection Engine.
 * Runs identically across Android, Desktop (Windows/macOS/Linux), and iOS.
 */
object AntiPhishingEngine {

    enum class PhishingRiskLevel { SAFE, SUSPICIOUS, HIGH_RISK }

    data class PhishingAnalysisResult(
        val domain: String,
        val level: PhishingRiskLevel,
        val score: Float,
        val reasons: List<String>
    ) {
        val shouldBlock: Boolean get() = level == PhishingRiskLevel.HIGH_RISK
    }

    private val protectedBrands: Map<String, Set<String>> = mapOf(
        "google" to setOf("google.com", "google.com.bd", "googleapis.com", "gstatic.com", "youtube.com"),
        "apple" to setOf("apple.com", "icloud.com"),
        "microsoft" to setOf("microsoft.com", "live.com", "office.com", "outlook.com"),
        "paypal" to setOf("paypal.com"),
        "amazon" to setOf("amazon.com", "aws.amazon.com"),
        "facebook" to setOf("facebook.com", "fb.com", "meta.com"),
        "instagram" to setOf("instagram.com"),
        "binance" to setOf("binance.com"),
        "coinbase" to setOf("coinbase.com"),
        "metamask" to setOf("metamask.io"),
        "bkash" to setOf("bkash.com"),
        "nagad" to setOf("nagad.com.bd"),
        "chase" to setOf("chase.com"),
        "bankofamerica" to setOf("bankofamerica.com")
    )

    private val suspiciousTlds = setOf(
        "zip", "mov", "top", "click", "tk", "ml", "ga", "cf", "gq", "work", "support", "rest", "cam"
    )

    private val credentialKeywords = listOf(
        "login", "signin", "verify", "secure", "account", "update", "wallet",
        "password", "reset", "kyc", "claim", "airdrop", "support", "billing"
    )

    private val ipv4Regex = Regex("^(\\d{1,3}\\.){3}\\d{1,3}$")

    fun normalizeDomain(raw: String): String =
        raw.trim()
            .substringAfter("://")
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringBefore(':')
            .trimEnd('.')
            .lowercase()

    fun analyzeDomain(
        rawDomain: String,
        blockedDomains: Set<String> = emptySet(),
        blockedIps: Set<String> = emptySet()
    ): PhishingAnalysisResult {
        val domain = normalizeDomain(rawDomain)
        if (domain.isEmpty()) {
            return PhishingAnalysisResult("", PhishingRiskLevel.SAFE, 0f, emptyList())
        }

        val reasons = mutableListOf<String>()
        var score = 0f

        // 1. Direct IP threat lookup
        if (ipv4Regex.matches(domain)) {
            if (domain in blockedIps) {
                return PhishingAnalysisResult(
                    domain, PhishingRiskLevel.HIGH_RISK, 0.98f, listOf("Matched blocked malicious IP.")
                )
            }
            return PhishingAnalysisResult(domain, PhishingRiskLevel.SAFE, 0.05f, emptyList())
        }

        // 2. In-memory suffix threat list match
        if (matchesSuffix(domain, blockedDomains)) {
            return PhishingAnalysisResult(
                domain, PhishingRiskLevel.HIGH_RISK, 0.97f, listOf("Matched threat intelligence blocklist.")
            )
        }

        // 3. Punycode IDN spoofing check
        val labels = domain.split('.')
        if (labels.any { it.startsWith("xn--") }) {
            score += 0.65f
            reasons.add("Contains punycode IDN label (xn--) often used in lookalike spoofing.")
        }

        // 4. Official brand allow-bypass
        val isOfficialBrandDomain = protectedBrands.values.any { officialSet ->
            officialSet.any { domain == it || domain.endsWith(".$it") }
        }
        if (isOfficialBrandDomain) {
            return PhishingAnalysisResult(domain, PhishingRiskLevel.SAFE, 0.0f, emptyList())
        }

        // 5. Suspicious TLD + credential keyword heuristics
        val tld = labels.lastOrNull().orEmpty()
        val hasSuspiciousTld = tld in suspiciousTlds
        val matchedKeywords = credentialKeywords.filter { domain.contains(it) }
        if (hasSuspiciousTld) {
            score += 0.35f
            reasons.add("High-abuse top-level domain (.$tld).")
        }
        if (matchedKeywords.isNotEmpty() && hasSuspiciousTld) {
            score += 0.35f
            reasons.add("Credential keyword (${matchedKeywords.first()}) paired with high-risk TLD.")
        }

        // 6. Lookalike / typosquatting & brand impersonation detection
        val registrableLabel = if (labels.size >= 2) labels[labels.size - 2] else labels.first()
        val deLeetLabel = foldHomoglyphs(registrableLabel)

        for ((brand, _) in protectedBrands) {
            // Exact homoglyph clone on unofficial domain (e.g. paypa1.com, g00gle.com)
            if (deLeetLabel == brand) {
                score += 0.80f
                reasons.add("Homoglyph lookalike impersonating '$brand'.")
                break
            }
            // Exact brand embedded inside another domain (e.g. bkash-login.top, secure-paypal-verify.com)
            if (deLeetLabel.contains(brand)) {
                score += 0.55f
                reasons.add("Impersonates '$brand' inside an unofficial domain.")
                break
            }
            // Subdomain spoofing (e.g. paypal.com.evil.top)
            if (labels.dropLast(2).any { foldHomoglyphs(it) == brand }) {
                score += 0.55f
                reasons.add("Uses '$brand' as a deceptive subdomain.")
                break
            }
            // Typosquatting via Levenshtein distance <= 1 (or == 2 for longer brands)
            if (brand.length >= 5 && kotlin.math.abs(deLeetLabel.length - brand.length) <= 2) {
                val dist = levenshtein(deLeetLabel, brand)
                val maxDist = if (brand.length >= 8) 2 else 1
                if (dist in 1..maxDist) {
                    score += 0.65f
                    reasons.add("Typosquatting lookalike of '$brand' (edit distance $dist).")
                    break
                }
            }
        }

        val clamped = score.coerceIn(0f, 1f)
        val level = when {
            clamped >= 0.60f -> PhishingRiskLevel.HIGH_RISK
            clamped >= 0.35f -> PhishingRiskLevel.SUSPICIOUS
            else -> PhishingRiskLevel.SAFE
        }
        return PhishingAnalysisResult(domain, level, clamped, reasons)
    }

    fun matchesSuffix(domain: String, blockedDomains: Set<String>): Boolean {
        if (blockedDomains.isEmpty()) return false
        var current = normalizeDomain(domain)
        while (current.isNotEmpty()) {
            if (current in blockedDomains) return true
            val dot = current.indexOf('.')
            if (dot <= 0 || dot == current.lastIndex) break
            current = current.substring(dot + 1)
        }
        return false
    }

    private fun foldHomoglyphs(input: String): String = buildString(input.length) {
        for (ch in input) {
            append(
                when (ch) {
                    '0' -> 'o'
                    '1', '!' -> 'l'
                    '3' -> 'e'
                    '4', '@' -> 'a'
                    '5', '$' -> 's'
                    '7' -> 't'
                    '8' -> 'b'
                    else -> ch
                }
            )
        }
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(
                    curr[j - 1] + 1,
                    prev[j] + 1,
                    prev[j - 1] + cost
                )
            }
            for (j in 0..b.length) prev[j] = curr[j]
        }
        return prev[b.length]
    }
}
