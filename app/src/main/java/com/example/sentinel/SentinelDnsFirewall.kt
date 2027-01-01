package com.example.sentinel

import java.util.Locale

enum class DnsAction { ALLOW, BLOCK }

data class DnsVerdict(
    val domain: String,
    val action: DnsAction,
    val reasonCode: String,
    val matchedRule: String? = null
)

/**
 * Fast reversed-label Trie + HashSet DNS Sinkhole & Per-App Quarantine engine.
 * Pure Kotlin (zero network/Android dependencies), matching the Sentinel Shield Pro spec.
 * Checks exact matches, parent domain wildcard rules, and per-app quarantine status in O(labels).
 */
class SentinelDnsFirewall(
    initialBlockedDomains: Set<String> = DEFAULT_BLOCKED_DOMAINS,
    initialAllowedDomains: Set<String> = emptySet()
) {
    private class TrieNode {
        val children = HashMap<String, TrieNode>()
        var isBlockedEnd: Boolean = false
        var ruleLabel: String? = null
    }

    private val root = TrieNode()
    private val exactBlocked = HashSet<String>()
    private val allowList = HashSet<String>()
    private val quarantinedApps = HashSet<String>()
    private var totalBlockedCount: Long = 0L

    init {
        initialBlockedDomains.forEach { addBlockedDomain(it, "THREAT_LIST") }
        initialAllowedDomains.forEach { addAllowedDomain(it) }
    }

    @Synchronized
    fun addBlockedDomain(domain: String, reason: String = "CUSTOM_BLOCK") {
        val clean = normalizeDomain(domain) ?: return
        exactBlocked.add(clean)
        val labels = clean.split('.').asReversed()
        var cur = root
        for (label in labels) {
            cur = cur.children.getOrPut(label) { TrieNode() }
        }
        cur.isBlockedEnd = true
        cur.ruleLabel = reason
    }

    @Synchronized
    fun removeBlockedDomain(domain: String) {
        val clean = normalizeDomain(domain) ?: return
        exactBlocked.remove(clean)
        val labels = clean.split('.').asReversed()
        var cur: TrieNode? = root
        for (label in labels) {
            cur = cur?.children?.get(label) ?: return
        }
        cur?.isBlockedEnd = false
        cur?.ruleLabel = null
    }

    @Synchronized
    fun addAllowedDomain(domain: String) {
        normalizeDomain(domain)?.let { allowList.add(it) }
    }

    @Synchronized
    fun setAppQuarantined(packageName: String, quarantined: Boolean) {
        val clean = packageName.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return
        if (quarantined) quarantinedApps.add(clean) else quarantinedApps.remove(clean)
    }

    @Synchronized
    fun isAppQuarantined(packageName: String): Boolean =
        packageName.trim().lowercase(Locale.ROOT) in quarantinedApps

    @Synchronized
    fun quarantinedPackages(): Set<String> = quarantinedApps.toSet()

    @Synchronized
    fun blockedCount(): Long = totalBlockedCount

    @Synchronized
    fun blockedRuleCount(): Int = exactBlocked.size

    @Synchronized
    fun checkDomain(rawDomain: String, sourceAppId: String? = null, lockdownActive: Boolean = false): DnsVerdict {
        val clean = normalizeDomain(rawDomain)
            ?: return DnsVerdict(rawDomain, DnsAction.ALLOW, "INVALID_OR_EMPTY")

        if (!sourceAppId.isNullOrBlank() && isAppQuarantined(sourceAppId)) {
            totalBlockedCount++
            return DnsVerdict(clean, DnsAction.BLOCK, "APP_QUARANTINED", sourceAppId)
        }

        if (clean in allowList) {
            return DnsVerdict(clean, DnsAction.ALLOW, "ALLOWLISTED", clean)
        }

        val labels = clean.split('.').asReversed()
        var cur: TrieNode? = root
        val matchedParts = mutableListOf<String>()
        for (label in labels) {
            cur = cur?.children?.get(label) ?: break
            matchedParts.add(label)
            if (cur.isBlockedEnd) {
                totalBlockedCount++
                val ruleDomain = matchedParts.asReversed().joinToString(".")
                return DnsVerdict(
                    domain = clean,
                    action = DnsAction.BLOCK,
                    reasonCode = cur.ruleLabel ?: "BLOCKED_DOMAIN",
                    matchedRule = ruleDomain
                )
            }
        }

        // Strict heuristics when Lockdown Shield is ON
        if (lockdownActive && SUSPICIOUS_LOCKDOWN_TLDS.any { clean.endsWith(it) }) {
            totalBlockedCount++
            return DnsVerdict(clean, DnsAction.BLOCK, "LOCKDOWN_HIGH_RISK_TLD", clean.substringAfterLast('.'))
        }

        return DnsVerdict(clean, DnsAction.ALLOW, "CLEAN")
    }

    private fun normalizeDomain(raw: String): String? {
        val cleaned = raw.trim()
            .lowercase(Locale.ROOT)
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringBefore(':')
            .trim('.')
        return cleaned.takeIf {
            it.isNotEmpty() &&
                it.contains('.') &&
                !it.contains(' ') &&
                !it.contains("..") &&
                it.all { ch -> ch.code in 0x21..0x7E }
        }
    }

    companion object {
        val SUSPICIOUS_LOCKDOWN_TLDS = setOf(".zip", ".mov", ".click", ".gq", ".tk", ".ml", ".cf", ".xyz")

        val DEFAULT_BLOCKED_DOMAINS = setOf(
            "malware-test.invalid",
            "phishing-check.invalid",
            "doubleclick.net",
            "googlesyndication.com",
            "adservice.google.com",
            "tracking.example.invalid",
            "analytics.tiktok.com",
            "pixel.facebook.com",
            "coinhive.com",
            "cryptoloot.pro",
            "free-gift-login.xyz",
            "verify-bank-secure.tk",
            "spyware-c2.invalid"
        )
    }
}
