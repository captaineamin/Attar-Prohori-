package com.example.sentinel

import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlin.math.ln

enum class ThreatLevel { SAFE, CAUTION, HIGH_RISK }

data class LinkScanResult(
    val url: String,
    val level: ThreatLevel,
    val riskScore: Int,
    val findings: List<String>
)

data class HeuristicFileReport(
    val fileName: String,
    val detectedMagic: String,
    val entropy: Double,
    val riskScore: Int,
    val level: ThreatLevel,
    val findings: List<String>
)

/**
 * Module 2 — Zero-Click Link & File Byte-Pattern Heuristic Scanner.
 * Complements SHA-256 hash analysis with magic-byte masquerading detection,
 * Shannon entropy packing detection, suspicious script patterns, and URL risk checks.
 */
object SentinelFileHeuristicScanner {

    private val highRiskTlds = setOf(".zip", ".mov", ".tk", ".ml", ".gq", ".cf", ".click", ".top", ".xyz")
    private val phishingWords = listOf(
        "verify", "login", "secure-update", "wallet-sync", "account-suspended",
        "free-nitro", "prize-claim", "otp-confirm", "password-reset", "airdrop"
    )
    private val suspiciousScriptTokens = listOf(
        "powershell -enc", "invoke-expression", "frombase64string",
        "cmd.exe /c", "wscript.shell", "chmod +x /tmp", "curl -fssl",
        "wget -q", "base64 -d", "| sh", "| bash",
        "su -c", "pm install", "dexclassloader", "runtime.getruntime"
    )
    private val decoyDocumentExts = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
        "jpg", "jpeg", "png", "gif", "txt", "mp3", "mp4", "zip", "rar"
    )
    private val executableExts = setOf(
        "apk", "exe", "bat", "vbs", "ps1", "sh", "dmg", "scr", "com", "msi", "jar", "js"
    )
    private val bidiOverrideChars = setOf(
        '\u202A', '\u202B', '\u202C', '\u202D', '\u202E',
        '\u2066', '\u2067', '\u2068', '\u2069', '\u200E', '\u200F'
    )
    private val ipv4Regex = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")

    fun scanUrl(rawUrl: String): LinkScanResult {
        val cleaned = rawUrl.trim()
        if (cleaned.isEmpty()) {
            return LinkScanResult("", ThreatLevel.SAFE, 0, listOf("Enter a URL to inspect."))
        }
        val lower = cleaned.lowercase(Locale.ROOT)
        val findings = mutableListOf<String>()
        var score = 0

        if (lower.startsWith("http" + "://")) {
            score += 20
            findings.add("Unencrypted transport (not HTTPS).")
        }
        val afterScheme = if (lower.contains("://")) lower.substringAfter("://") else lower
        val authority = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        val hasUserInfo = authority.contains('@')
        val hostPart = authority.substringAfterLast('@').substringBefore(':')
        val pathPart = afterScheme.substringAfter('/', "").substringBefore('?').substringBefore('#')

        if (hostPart.contains("xn--")) {
            score += 35
            findings.add("Punycode homograph domain detected (possible brand spoof).")
        }
        if (ipv4Regex.matches(hostPart)) {
            score += 35
            findings.add("Raw IPv4 host URL instead of verified domain.")
        }
        if (hostPart.count { it == '.' } >= 4) {
            score += 20
            findings.add("Excessive subdomains typical of phishing redirects.")
        }
        if (hasUserInfo) {
            score += 30
            findings.add("Embedded '@' userinfo trick may hide real destination host.")
        }
        val tldHit = highRiskTlds.firstOrNull { hostPart.endsWith(it) }
        if (tldHit != null) {
            score += 22
            findings.add("High-risk TLD ($tldHit).")
        }
        val kwHits = phishingWords.filter { lower.contains(it) }
        if (kwHits.isNotEmpty()) {
            score += (kwHits.size * 15).coerceAtMost(40)
            findings.add("Phishing lure keywords: ${kwHits.joinToString(", ")}.")
        }
        val pathExt = pathPart.substringAfterLast('.', "")
        if (pathPart.contains('.') && pathExt in setOf("apk", "exe", "dmg", "scr", "msi", "bat", "ps1", "sh")) {
            score += 28
            findings.add("Direct executable installer download link (.$pathExt).")
        }

        val capped = score.coerceIn(0, 100)
        val level = when {
            capped >= 55 -> ThreatLevel.HIGH_RISK
            capped >= 25 -> ThreatLevel.CAUTION
            else -> ThreatLevel.SAFE
        }
        if (findings.isEmpty()) findings.add("No phishing or redirect anomalies detected.")
        return LinkScanResult(cleaned, level, capped, findings)
    }

    fun inspectSampleBytes(fileName: String, sample: ByteArray): HeuristicFileReport {
        val lowerName = fileName.lowercase(Locale.ROOT)
        val parts = lowerName.split('.')
        val ext = if (parts.size >= 2) parts.last() else ""
        val prevExt = if (parts.size >= 3) parts[parts.size - 2] else ""
        val findings = mutableListOf<String>()
        var score = 0

        if (fileName.any { it in bidiOverrideChars }) {
            score += 55
            findings.add("Unicode bidirectional override (RTLO) spoofing character detected in filename.")
        }
        if (fileName.contains("../") || fileName.contains("..\\") || fileName.contains('\u0000')) {
            score += 45
            findings.add("Unsafe path-traversal or null-byte sequence detected in filename.")
        }

        val magic = detectMagicType(sample)
        val isDocumentClaim = ext in setOf("pdf", "jpg", "jpeg", "png", "txt", "doc", "docx")
        val isExecutableMagic = magic in setOf("WINDOWS_PE_EXE", "LINUX_ELF", "MACHO_BIN", "ANDROID_DEX")

        if (isDocumentClaim && isExecutableMagic) {
            score += 65
            findings.add("Extension masquerading! '.$ext' file actually contains $magic binary header.")
        }
        if (ext in executableExts) {
            score += 25
            findings.add("Executable/installer file format (.$ext) — verify source before opening.")
        }
        if (prevExt in decoyDocumentExts && ext in executableExts) {
            score += 45
            findings.add("Double-extension deception pattern detected (.$prevExt.$ext).")
        }

        val entropy = shannonEntropy(sample)
        if (entropy >= 7.55 && sample.size >= 512 && ext !in setOf("jpg", "jpeg", "png", "zip", "pdf", "mp4", "mp3", "apk")) {
            score += 28
            findings.add("Very high byte entropy (${format2(entropy)} bits/byte) — possible packed/encrypted payload.")
        }

        val asciiPreview = String(sample.copyOfRange(0, sample.size.coerceAtMost(8192)), StandardCharsets.ISO_8859_1)
            .lowercase(Locale.ROOT)
        val scriptHits = suspiciousScriptTokens.filter { asciiPreview.contains(it) }
        if (scriptHits.isNotEmpty()) {
            score += 40
            findings.add("Suspicious script execution commands found: ${scriptHits.joinToString(", ")}.")
        }

        val capped = score.coerceIn(0, 100)
        val level = when {
            capped >= 55 -> ThreatLevel.HIGH_RISK
            capped >= 25 -> ThreatLevel.CAUTION
            else -> ThreatLevel.SAFE
        }
        if (findings.isEmpty()) findings.add("Header bytes and entropy look clean.")
        return HeuristicFileReport(fileName, magic, entropy, capped, level, findings)
    }

    internal fun detectMagicType(bytes: ByteArray): String {
        if (bytes.size < 4) return "SMALL_OR_UNKNOWN"
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        val b2 = bytes[2].toInt() and 0xFF
        val b3 = bytes[3].toInt() and 0xFF
        return when {
            b0 == 0x4D && b1 == 0x5A -> "WINDOWS_PE_EXE"
            b0 == 0x7F && b1 == 0x45 && b2 == 0x4C && b3 == 0x46 -> "LINUX_ELF"
            (b0 == 0xFE && b1 == 0xED && b2 == 0xFA && (b3 == 0xCE || b3 == 0xCF)) ||
                (b0 == 0xCF && b1 == 0xFA && b2 == 0xED && b3 == 0xFE) -> "MACHO_BIN"
            b0 == 0x64 && b1 == 0x65 && b2 == 0x78 && b3 == 0x0A -> "ANDROID_DEX"
            b0 == 0x25 && b1 == 0x50 && b2 == 0x44 && b3 == 0x46 -> "PDF_DOC"
            b0 == 0x50 && b1 == 0x4B && b2 == 0x03 && b3 == 0x04 -> "ZIP_OR_APK"
            b0 == 0xFF && b1 == 0xD8 && b2 == 0xFF -> "JPEG_IMAGE"
            b0 == 0x89 && b1 == 0x50 && b2 == 0x4E && b3 == 0x47 -> "PNG_IMAGE"
            else -> "BINARY_OTHER"
        }
    }

    fun shannonEntropy(bytes: ByteArray): Double {
        if (bytes.isEmpty()) return 0.0
        val counts = IntArray(256)
        for (b in bytes) counts[b.toInt() and 0xFF]++
        val n = bytes.size.toDouble()
        var entropy = 0.0
        for (c in counts) {
            if (c > 0) {
                val p = c.toDouble() / n
                entropy -= p * (ln(p) / ln(2.0))
            }
        }
        return entropy
    }

    private fun format2(v: Double): String = (kotlin.math.round(v * 100.0) / 100.0).toString()
}
