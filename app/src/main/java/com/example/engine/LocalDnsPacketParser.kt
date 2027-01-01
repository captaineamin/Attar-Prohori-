package com.example.engine

import java.util.Locale

/**
 * Pure-Kotlin IPv4 + UDP + DNS Packet Inspector & Synthetic Response Builder (Zero external deps).
 * Used by LocalShieldVpnService to block adult, gambling, and custom domains locally on-device.
 */
object LocalDnsPacketParser {

    data class ParsedDnsPacket(
        val ipHeaderLen: Int,
        val srcIp: ByteArray,
        val dstIp: ByteArray,
        val srcPort: Int,
        val dstPort: Int,
        val dnsPayload: ByteArray,
        val transactionId: Int,
        val queryDomain: String,
        val qType: Int
    )

    val builtInGamblingDomains: Set<String> = setOf(
        "1xbet.com", "1xbet.mobi", "melbet.com", "melbet.org", "mostbet.com",
        "bet365.com", "betway.com", "betfair.com", "bwin.com", "unibet.com",
        "888casino.com", "pokerstars.com", "draftkings.com", "fanduel.com",
        "stake.com", "roobet.com", "bc.game", "linebet.com", "parimatch.com",
        "22bet.com", "pin-up.casino", "jeetwin.com", "baji.live", "krikya.com",
        "mcwcasino.com", "babu88.com", "nagad88.com", "mega-casino.com"
    )

    val builtInTrackerAdDomains: Set<String> = setOf(
        "doubleclick.net", "popads.net", "popcash.net", "propellerads.com",
        "exoclick.com", "juicyads.com", "trafficjunky.com", "adsterra.com"
    )

    /** Strict SafeSearch / Restricted Mode VIP targets for network-level enforcement. */
    val safeSearchVipMap: Map<String, String> = mapOf(
        "google.com" to "216.239.38.120",
        "www.google.com" to "216.239.38.120",
        "bing.com" to "204.79.197.220",
        "www.bing.com" to "204.79.197.220",
        "youtube.com" to "216.239.38.120",
        "www.youtube.com" to "216.239.38.120",
        "m.youtube.com" to "216.239.38.120"
    )

    fun recommendedSafeSearchVip(domain: String): String? {
        val host = AdultFilterEngine.normalizeDomainInput(domain)
        return safeSearchVipMap[host]
    }

    fun isTrackerOrPredatoryAd(domain: String): Boolean {
        var probe = AdultFilterEngine.normalizeDomainInput(domain)
        while (probe.contains('.')) {
            if (probe in builtInTrackerAdDomains) return true
            val dot = probe.indexOf('.')
            if (dot < 0) break
            probe = probe.substring(dot + 1)
        }
        return false
    }

    fun parseIpv4UdpDnsQuery(packet: ByteArray, length: Int = packet.size): ParsedDnsPacket? {
        if (length < 28) return null
        val version = (packet[0].toInt() ushr 4) and 0x0F
        if (version != 4) return null
        val ihl = (packet[0].toInt() and 0x0F) * 4
        if (ihl < 20 || length < ihl + 8 + 12) return null

        val ipTotalLen = ((packet[2].toInt() and 0xFF) shl 8) or (packet[3].toInt() and 0xFF)
        val effectiveLen = if (ipTotalLen in (ihl + 8 + 12)..length) ipTotalLen else length

        val protocol = packet[9].toInt() and 0xFF
        if (protocol != 17) return null // UDP only

        val srcIp = packet.copyOfRange(12, 16)
        val dstIp = packet.copyOfRange(16, 20)

        val srcPort = ((packet[ihl].toInt() and 0xFF) shl 8) or (packet[ihl + 1].toInt() and 0xFF)
        val dstPort = ((packet[ihl + 2].toInt() and 0xFF) shl 8) or (packet[ihl + 3].toInt() and 0xFF)
        if (dstPort != 53) return null

        val udpLen = ((packet[ihl + 4].toInt() and 0xFF) shl 8) or (packet[ihl + 5].toInt() and 0xFF)
        if (udpLen < 20) return null
        val dnsStart = ihl + 8
        val dnsLen = minOf(effectiveLen - dnsStart, udpLen - 8)
        if (dnsLen < 12 || dnsLen > 1472) return null

        val dnsPayload = packet.copyOfRange(dnsStart, dnsStart + dnsLen)
        val flags = ((dnsPayload[2].toInt() and 0xFF) shl 8) or (dnsPayload[3].toInt() and 0xFF)
        // QR bit must be 0 (query) and opcode (bits 11..14) must be 0 (standard query)
        if ((flags and 0x8000) != 0) return null
        if ((flags and 0x7800) != 0) return null

        val qdCount = ((dnsPayload[4].toInt() and 0xFF) shl 8) or (dnsPayload[5].toInt() and 0xFF)
        if (qdCount < 1) return null

        val txId = ((dnsPayload[0].toInt() and 0xFF) shl 8) or (dnsPayload[1].toInt() and 0xFF)
        val (domain, nextOffset) = extractQName(dnsPayload, 12) ?: return null
        val qType = if (nextOffset + 2 <= dnsPayload.size) {
            ((dnsPayload[nextOffset].toInt() and 0xFF) shl 8) or (dnsPayload[nextOffset + 1].toInt() and 0xFF)
        } else {
            1
        }

        val normalizedDomain = domain.trim().trimEnd('.').lowercase(Locale.ROOT)
        if (normalizedDomain.isEmpty()) return null

        return ParsedDnsPacket(
            ipHeaderLen = ihl,
            srcIp = srcIp,
            dstIp = dstIp,
            srcPort = srcPort,
            dstPort = dstPort,
            dnsPayload = dnsPayload,
            transactionId = txId,
            queryDomain = normalizedDomain,
            qType = qType
        )
    }

    /**
     * Validates an upstream DNS reply before injecting it back into the local TUN interface.
     * Enforces minimum/maximum packet bounds, QR=1 (response), and exact transaction ID match.
     */
    fun isValidDnsReply(expectedTxId: Int, reply: ByteArray, replyLen: Int = reply.size): Boolean {
        if (replyLen < 12 || replyLen > 1472 || replyLen > reply.size) return false
        val replyTxId = ((reply[0].toInt() and 0xFF) shl 8) or (reply[1].toInt() and 0xFF)
        if (replyTxId != (expectedTxId and 0xFFFF)) return false
        val flags = ((reply[2].toInt() and 0xFF) shl 8) or (reply[3].toInt() and 0xFF)
        return (flags and 0x8000) != 0
    }

    private fun extractQName(dns: ByteArray, startOffset: Int): Pair<String, Int>? {
        var idx = startOffset
        val sb = StringBuilder()
        var steps = 0
        while (idx < dns.size && steps < 64) {
            val len = dns[idx].toInt() and 0xFF
            idx++
            if (len == 0) {
                return if (sb.isEmpty() || sb.length > 253) null else sb.toString() to idx
            }
            // Reject compression pointers (0xC0) and reserved label types (0x40 / 0x80)
            if ((len and 0xC0) != 0) return null
            if (len > 63 || idx + len > dns.size) return null
            if (sb.isNotEmpty()) sb.append('.')
            if (sb.length + len > 253) return null
            for (k in 0 until len) {
                val raw = dns[idx + k].toInt() and 0xFF
                if (raw !in 0x21..0x7E) return null
                sb.append(raw.toChar())
            }
            idx += len
            steps++
        }
        return null
    }

    fun shouldBlockDomain(
        domain: String,
        blockAdult: Boolean,
        blockGambling: Boolean,
        customDomains: Set<String>,
        allowlistMode: Boolean,
        allowedWebsites: Set<String>
    ): Boolean {
        val host = AdultFilterEngine.normalizeDomainInput(domain.trim().trimEnd('.'))
        if (host.length < 3 || !host.contains('.')) return false

        if (allowlistMode && allowedWebsites.isNotEmpty()) {
            val normalizedAllowed = allowedWebsites.mapNotNull {
                val clean = AdultFilterEngine.normalizeDomainInput(it)
                if (clean.length >= 3) clean else null
            }.toSet()
            if (normalizedAllowed.isNotEmpty()) {
                var probe = host
                var isAllowed = false
                while (true) {
                    if (probe in normalizedAllowed) {
                        isAllowed = true
                        break
                    }
                    val dot = probe.indexOf('.')
                    if (dot < 0) break
                    probe = probe.substring(dot + 1)
                    if (!probe.contains('.')) break
                }
                if (!isAllowed && !host.endsWith(".arpa") && !host.endsWith(".local")) {
                    return true
                }
            }
        }

        if (blockGambling) {
            var probe = host
            while (true) {
                if (probe in builtInGamblingDomains) return true
                val dot = probe.indexOf('.')
                if (dot < 0) break
                probe = probe.substring(dot + 1)
                if (!probe.contains('.')) break
            }
        }

        val normalizedCustom = customDomains.mapNotNull {
            val clean = AdultFilterEngine.normalizeDomainInput(it)
            if (clean.length >= 3) clean else null
        }.toSet()

        return AdultFilterEngine.isPornDomainFast(
            rawHost = host,
            normalizedCustomDomains = normalizedCustom,
            includeBuiltinAdult = blockAdult
        )
    }

    /**
     * Synthesizes a valid IPv4 + UDP DNS NXDOMAIN (RCODE=3) response packet.
     */
    fun buildNxDomainResponsePacket(query: ParsedDnsPacket): ByteArray {
        val dnsResp = query.dnsPayload.copyOf()
        // QR = 1, Opcode = 0, AA = 0, TC = 0, RD = preserved, RA = 1, RCODE = 3 (NXDOMAIN)
        val rdBit = dnsResp[2].toInt() and 0x01
        dnsResp[2] = (0x80 or rdBit).toByte()
        dnsResp[3] = 0x83.toByte()
        // Zero ANCOUNT, NSCOUNT, ARCOUNT
        dnsResp[6] = 0; dnsResp[7] = 0
        dnsResp[8] = 0; dnsResp[9] = 0
        dnsResp[10] = 0; dnsResp[11] = 0
        return wrapDnsReplyInIpv4Udp(query, dnsResp)
    }

    fun wrapDnsReplyInIpv4Udp(query: ParsedDnsPacket, dnsReplyPayload: ByteArray): ByteArray {
        val ipHeaderLen = 20
        val udpLen = 8 + dnsReplyPayload.size
        val totalLen = ipHeaderLen + udpLen
        val out = ByteArray(totalLen)

        // IPv4 Header (swap src & dst)
        out[0] = 0x45.toByte() // v4, IHL=5 (20 bytes)
        out[1] = 0x00
        out[2] = ((totalLen ushr 8) and 0xFF).toByte()
        out[3] = (totalLen and 0xFF).toByte()
        out[4] = ((query.transactionId ushr 8) and 0xFF).toByte()
        out[5] = (query.transactionId and 0xFF).toByte()
        out[6] = 0x40.toByte() // Don't fragment
        out[7] = 0x00
        out[8] = 64.toByte()   // TTL
        out[9] = 17.toByte()   // UDP
        out[10] = 0; out[11] = 0
        System.arraycopy(query.dstIp, 0, out, 12, 4) // src = original dst (10.8.8.2)
        System.arraycopy(query.srcIp, 0, out, 16, 4) // dst = original src (10.8.8.1)

        val ipChecksum = computeChecksum(out, 0, ipHeaderLen)
        out[10] = ((ipChecksum ushr 8) and 0xFF).toByte()
        out[11] = (ipChecksum and 0xFF).toByte()

        // UDP Header (swap ports: src=53, dst=query.srcPort)
        out[20] = ((query.dstPort ushr 8) and 0xFF).toByte()
        out[21] = (query.dstPort and 0xFF).toByte()
        out[22] = ((query.srcPort ushr 8) and 0xFF).toByte()
        out[23] = (query.srcPort and 0xFF).toByte()
        out[24] = ((udpLen ushr 8) and 0xFF).toByte()
        out[25] = (udpLen and 0xFF).toByte()
        out[26] = 0; out[27] = 0 // checksum computed below

        System.arraycopy(dnsReplyPayload, 0, out, 28, dnsReplyPayload.size)

        val udpSum = computeUdpChecksum(out, 12, 16, 20, udpLen)
        out[26] = ((udpSum ushr 8) and 0xFF).toByte()
        out[27] = (udpSum and 0xFF).toByte()
        return out
    }

    private fun computeChecksum(buf: ByteArray, offset: Int, len: Int): Int {
        var sum = 0L
        var i = offset
        val end = offset + len
        while (i + 1 < end) {
            sum += ((buf[i].toInt() and 0xFF) shl 8) or (buf[i + 1].toInt() and 0xFF)
            i += 2
        }
        if (i < end) {
            sum += (buf[i].toInt() and 0xFF) shl 8
        }
        while ((sum ushr 16) != 0L) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        return (sum.inv() and 0xFFFF).toInt()
    }

    private fun computeUdpChecksum(
        packet: ByteArray,
        srcIpOffset: Int,
        dstIpOffset: Int,
        udpOffset: Int,
        udpLen: Int
    ): Int {
        var sum = 0L
        for (k in 0 until 4 step 2) {
            sum += ((packet[srcIpOffset + k].toInt() and 0xFF) shl 8) or (packet[srcIpOffset + k + 1].toInt() and 0xFF)
            sum += ((packet[dstIpOffset + k].toInt() and 0xFF) shl 8) or (packet[dstIpOffset + k + 1].toInt() and 0xFF)
        }
        sum += 17L // UDP protocol
        sum += udpLen.toLong()

        var i = udpOffset
        val end = udpOffset + udpLen
        while (i + 1 < end) {
            sum += ((packet[i].toInt() and 0xFF) shl 8) or (packet[i + 1].toInt() and 0xFF)
            i += 2
        }
        if (i < end) {
            sum += (packet[i].toInt() and 0xFF) shl 8
        }
        while ((sum ushr 16) != 0L) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        val res = (sum.inv() and 0xFFFF).toInt()
        return if (res == 0) 0xFFFF else res
    }
}
