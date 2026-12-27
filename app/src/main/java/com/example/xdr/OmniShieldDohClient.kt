package com.example.xdr

import java.net.HttpURLConnection
import java.net.URL

/**
 * Real RFC 8484 DNS-over-HTTPS (DoH) wire-format client using Cloudflare Family & Quad9.
 * Uses HTTPS POST with `application/dns-message` so DNS lookups are encrypted against Wi-Fi MITM.
 */
object OmniShieldDohClient {

    private val DOH_ENDPOINTS = listOf(
        "https://1.1.1.3/dns-query",       // Cloudflare Family (malware + adult filtered over HTTPS)
        "https://dns.quad9.net/dns-query"  // Quad9 Threat-Blocking DoH
    )

    private const val MAX_DNS_RESPONSE_BYTES = 4096

    fun resolveWireQuery(dnsQueryPayload: ByteArray): ByteArray? {
        if (dnsQueryPayload.size < 12) return null
        for (endpoint in DOH_ENDPOINTS) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 2500
                    readTimeout = 3000
                    setRequestProperty("Content-Type", "application/dns-message")
                    setRequestProperty("Accept", "application/dns-message")
                    setRequestProperty("User-Agent", "SOLDIER-OmniShield-DoH/4.1")
                }
                conn.outputStream.use { out ->
                    out.write(dnsQueryPayload)
                    out.flush()
                }
                if (conn.responseCode == 200) {
                    val bytes = conn.inputStream.use { input ->
                        val buffer = ByteArray(MAX_DNS_RESPONSE_BYTES)
                        var total = 0
                        while (total < buffer.size) {
                            val read = input.read(buffer, total, buffer.size - total)
                            if (read <= 0) break
                            total += read
                        }
                        if (total >= 12) buffer.copyOf(total) else null
                    }
                    if (bytes != null) return bytes
                }
            } catch (_: Exception) {
                // Fall through to next DoH provider.
            } finally {
                runCatching { conn?.disconnect() }
            }
        }
        return null
    }
}
