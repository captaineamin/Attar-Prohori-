package com.example.security

import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URL

/**
 * Security helper for validating user- or remote-supplied URLs, phone numbers,
 * and hex colors across SOLDIER.
 * Blocks cleartext HTTP, embedded credentials, loopback, private LAN, and
 * cloud-metadata addresses (preventing SSRF / unsafe redirect downgrades).
 */
object SafeUrlValidator {

    private const val MAX_REDIRECTS = 5

    fun isSafeHttpsUrl(rawUrl: String): Boolean {
        val clean = rawUrl.trim()
        if (clean.isEmpty() || clean.length > 2048) return false
        val uri = runCatching { URI(clean) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (!uri.userInfo.isNullOrEmpty()) return false
        val host = uri.host?.trim()?.lowercase() ?: return false
        if (host.isEmpty()) return false
        if (isDisallowedHostName(host)) return false
        return true
    }

    private fun isDisallowedHostName(host: String): Boolean {
        if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local")) return true
        if (host == "metadata.google.internal" || host == "169.254.169.254") return true
        // Literal IP check without blocking on DNS
        if (host.matches(Regex("""^\d{1,3}(\.\d{1,3}){3}$""")) || host.contains(":")) {
            val addr = runCatching { InetAddress.getByName(host) }.getOrNull() ?: return true
            if (isDisallowedAddress(addr)) return true
        }
        return false
    }

    private fun isDisallowedAddress(addr: InetAddress): Boolean {
        if (addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isLinkLocalAddress ||
            addr.isSiteLocalAddress || addr.isMulticastAddress
        ) return true
        val bytes = addr.address
        if (bytes.size == 4) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            // Block 0.0.0.0/8, 100.64.0.0/10 (CGNAT), 198.18.0.0/15
            if (b0 == 0) return true
            if (b0 == 100 && b1 in 64..127) return true
            if (b0 == 198 && (b1 == 18 || b1 == 19)) return true
        }
        return false
    }

    /**
     * Opens an HTTPS connection with manual redirect validation so redirects cannot
     * downgrade to HTTP or target loopback/private/metadata addresses.
     */
    fun openSafeHttpsConnection(
        rawUrl: String,
        connectTimeoutMs: Int = 7000,
        readTimeoutMs: Int = 15000,
        headers: Map<String, String> = emptyMap()
    ): HttpURLConnection? {
        var current = rawUrl.trim()
        repeat(MAX_REDIRECTS + 1) {
            if (!isSafeHttpsUrl(current)) return null
            val uri = runCatching { URI(current) }.getOrNull() ?: return null
            val host = uri.host ?: return null
            // Verify resolved IP addresses aren't private/loopback/link-local
            val resolved = runCatching { InetAddress.getAllByName(host) }.getOrNull() ?: return null
            if (resolved.isEmpty() || resolved.any { isDisallowedAddress(it) }) return null

            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "SOLDIER-Android/1.0")
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            val code = conn.responseCode
            if (code in 301..308 && code != 304) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) return null
                current = runCatching { URI(current).resolve(loc).toString() }.getOrNull() ?: return null
            } else {
                return conn
            }
        }
        return null
    }

    /**
     * Sanitizes user-supplied phone strings for safe use inside ACTION_DIAL tel: URIs.
     */
    fun sanitizePhoneForDialer(raw: String): String? {
        val cleaned = raw.trim().filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        if (cleaned.length !in 3..20) return null
        return cleaned
    }

    /**
     * Validates strict #RRGGBB hex colors so Color.parseColor cannot fail or misbehave.
     */
    fun sanitizeAccentHex(raw: String, fallback: String = "#10B981"): String {
        val trimmed = raw.trim()
        return if (trimmed.matches(Regex("^#[0-9A-Fa-f]{6}$"))) trimmed.uppercase() else fallback
    }
}
