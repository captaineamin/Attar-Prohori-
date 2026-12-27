package com.omnishield.xdr.bridge

import com.soldier.omnishield.core.AntiPhishingEngine
import com.soldier.omnishield.core.Sha256MalwareAnalyzer

/**
 * Pure Kotlin 4-stage OmniShield XDR packet/domain policy engine, behavioral anomaly
 * scorer, ransomware velocity heuristic, and SHA-256 threat hash matcher.
 * Shared across Android, iOS, Windows, macOS, and Linux KMP targets.
 */
object OmniShieldPolicyEngine {

    private val malwareAndPhishingTokens = listOf(
        "malware", "phish", "ransom", "botnet", "trojan", "keylog",
        "stealer", "exfil", "cryptojack", "doubleclick", "adservice"
    )

    private val distractingAndShortVideoDomains = listOf(
        "tiktok.com", "instagram.com", "facebook.com", "fb.com", "x.com",
        "twitter.com", "snapchat.com", "reddit.com", "twitch.tv",
        "youtube.com/shorts", "youtu.be", "9gag.com", "netflix.com"
    )

    private val bankingAllowedSuffixes = listOf(
        ".gov", ".edu", ".bank", "google.com", "gstatic.com", "apple.com",
        "microsoft.com", "visa.com", "mastercard.com", "bkash.com", "nagad.com.bd"
    )

    private val highRiskPorts = setOf(22, 23, 445, 3389, 4444, 5555, 6667, 8081)

    private val knownUtilityAppTokens = listOf("calculator", "flashlight", "clock", "notes", "compass")

    val PLATFORM_BRIDGE_MATRIX: List<PlatformBridgeSpec> = listOf(
        PlatformBridgeSpec(
            platform = "Android",
            nativeApi = "VpnService (DoH) + SAF SHA-256 + Canary Traps",
            implementationLanguage = "Kotlin (Active)",
            enforcementStatus = "Real on-device DNS-over-HTTPS, anti-phishing, file scanner & integrity audit active",
            isActiveHere = true
        ),
        PlatformBridgeSpec(
            platform = "Desktop (Win / macOS / Linux)",
            nativeApi = "WatchService + Local 127.0.0.1 Proxy + Port Scanner",
            implementationLanguage = "Kotlin JVM (:shared)",
            enforcementStatus = "Compiled & verified via GitHub Actions matrix",
            isActiveHere = false
        ),
        PlatformBridgeSpec(
            platform = "iOS (KMP Framework)",
            nativeApi = "NEDNSSettingsManager / NEPacketTunnelProvider bridge",
            implementationLanguage = "Kotlin/Native (:shared iosMain)",
            enforcementStatus = "Unsigned framework compiled on macOS CI (Apple entitlement needed for device VPN)",
            isActiveHere = false
        )
    )

    fun evaluatePacket(
        packet: NetworkPacketInfo,
        profile: SecurityProfile,
        anomalyGuardEnabled: Boolean = true,
        customBlockedDomains: Set<String> = emptySet()
    ): PacketEvaluationResult {
        val domain = packet.domain?.trim()?.lowercase().orEmpty()
        val appId = packet.sourceAppId.trim().lowercase()

        // Step 1: Fast-Path Blocklist & Anti-Phishing (punycode / typosquatting / suspicious TLD)
        if (domain.isNotEmpty()) {
            val hitCustom = AntiPhishingEngine.matchesSuffix(domain, customBlockedDomains)
            val hitToken = malwareAndPhishingTokens.any { domain.contains(it) }
            val phishing = AntiPhishingEngine.analyzeDomain(domain, customBlockedDomains)
            if (hitCustom || hitToken || phishing.shouldBlock) {
                return PacketEvaluationResult(
                    verdict = PacketVerdict.BLOCK,
                    stage = PipelineStage.FAST_PATH_BLOCKLIST,
                    riskScore = maxOf(phishing.score, if (hitCustom || hitToken) 0.94f else 0.7f),
                    reason = phishing.reasons.firstOrNull()
                        ?: if (hitCustom) "Matched user/global blocklist domain." else "Matched threat/ad/tracker token."
                )
            }
        }

        // Step 2: Context Profile & ZTNA Policy Check
        if (packet.destinationPort in highRiskPorts) {
            return PacketEvaluationResult(
                verdict = PacketVerdict.BLOCK,
                stage = PipelineStage.ZTNA_CONTEXT_POLICY,
                riskScore = 0.88f,
                reason = "Blocked outbound traffic to high-risk port ${packet.destinationPort}."
            )
        }

        if (profile == SecurityProfile.DEEP_WORK || profile == SecurityProfile.STUDY_CAMPUS) {
            val hitDistraction = distractingAndShortVideoDomains.any { d ->
                domain == d || domain.endsWith(".$d") || domain.contains(d)
            }
            if (hitDistraction) {
                return PacketEvaluationResult(
                    verdict = PacketVerdict.BLOCK,
                    stage = PipelineStage.ZTNA_CONTEXT_POLICY,
                    riskScore = 0.72f,
                    reason = "Blocked distracting/short-video domain under ${profile.label} profile."
                )
            }
        }

        if (profile == SecurityProfile.BANKING_LOCK) {
            val isSecureHttps = packet.destinationPort == 443
            val isTrustedHost = domain.isEmpty() || bankingAllowedSuffixes.any { suffix ->
                domain.endsWith(suffix) || domain == suffix.removePrefix(".")
            }
            if (!isSecureHttps || !isTrustedHost) {
                return PacketEvaluationResult(
                    verdict = PacketVerdict.BLOCK,
                    stage = PipelineStage.ZTNA_CONTEXT_POLICY,
                    riskScore = 0.81f,
                    reason = "Banking Lock restricted non-HTTPS or unapproved background traffic."
                )
            }
        }

        // Step 3: On-Device AI Behavioral Anomaly Engine
        if (anomalyGuardEnabled) {
            val score = computeAnomalyScore(packet)
            if (score > 0.85f) {
                return PacketEvaluationResult(
                    verdict = PacketVerdict.QUARANTINE,
                    stage = PipelineStage.AI_ANOMALY_SCORER,
                    riskScore = score,
                    reason = "High exfiltration/zero-day anomaly score (${((score * 100).toInt())}%). App flagged for quarantine."
                )
            }
            if (packet.destinationPort == 80 && packet.payloadSize > 32_768) {
                return PacketEvaluationResult(
                    verdict = PacketVerdict.BLOCK,
                    stage = PipelineStage.AI_ANOMALY_SCORER,
                    riskScore = 0.79f,
                    reason = "Large unencrypted HTTP outbound payload blocked (potential leak)."
                )
            }
            return PacketEvaluationResult(
                verdict = PacketVerdict.ALLOW,
                stage = PipelineStage.SAFE_DOH_FORWARD,
                riskScore = score,
                reason = "Passed all 4 stages • Routed safely (risk ${(score * 100).toInt()}%)."
            )
        }

        // Step 4: Safe Forward
        return PacketEvaluationResult(
            verdict = PacketVerdict.ALLOW,
            stage = PipelineStage.SAFE_DOH_FORWARD,
            riskScore = 0.08f,
            reason = "Passed blocklist and ZTNA checks."
        )
    }

    fun computeAnomalyScore(packet: NetworkPacketInfo): Float {
        var score = 0.05f
        val appId = packet.sourceAppId.lowercase()
        val domain = packet.domain?.lowercase().orEmpty()

        val isUtilityApp = knownUtilityAppTokens.any { appId.contains(it) }
        if (isUtilityApp && (packet.destinationIp.isNotBlank() || domain.isNotBlank())) {
            score += 0.58f
        }
        if (packet.payloadSize >= 65_536) {
            score += 0.25f
        } else if (packet.payloadSize >= 16_384) {
            score += 0.12f
        }
        if (packet.destinationPort != 443 && packet.destinationPort != 53 && packet.destinationPort != 853) {
            score += 0.20f
        }
        if (domain.isEmpty() && packet.destinationIp.isNotBlank()) {
            score += 0.14f
        }
        return score.coerceIn(0f, 1f)
    }

    fun evaluateRansomwareHeuristic(
        fileModifyTimestampsMs: List<Long>,
        windowMs: Long = 5_000L,
        threshold: Int = 10
    ): RansomwareCheckResult {
        if (fileModifyTimestampsMs.isEmpty()) {
            return RansomwareCheckResult(false, 0, "No suspicious file activity recorded.")
        }
        val sorted = fileModifyTimestampsMs.sorted()
        var maxInWindow = 0
        var left = 0
        for (right in sorted.indices) {
            while (sorted[right] - sorted[left] > windowMs) {
                left++
            }
            val count = right - left + 1
            if (count > maxInWindow) maxInWindow = count
        }
        val trigger = maxInWindow > threshold
        return RansomwareCheckResult(
            shouldKillProcess = trigger,
            eventsInWindow = maxInWindow,
            summary = if (trigger) {
                "Ransomware heuristic triggered ($maxInWindow rapid edits in ${windowMs / 1000}s)."
            } else {
                "File activity normal ($maxInWindow edits in ${windowMs / 1000}s window)."
            }
        )
    }

    fun isKnownMaliciousSha256(
        sha256Hex: String,
        verifiedMaliciousHashes: Set<String> = emptySet()
    ): Boolean {
        val clean = sha256Hex.trim().lowercase()
        if (clean.length != 64 || verifiedMaliciousHashes.isEmpty()) return false
        return clean in verifiedMaliciousHashes
    }

    fun sha256Hex(bytes: ByteArray): String = Sha256MalwareAnalyzer.sha256Hex(bytes)
}
