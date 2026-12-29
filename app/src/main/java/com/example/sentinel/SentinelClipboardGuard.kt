package com.example.sentinel

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build

data class ClipboardScanResult(
    val isSensitive: Boolean,
    val categories: List<String>,
    val previewMasked: String
)

/**
 * Module 4a — Clipboard Auto-Clear & Privacy Shield.
 * Detects copied secrets (passwords/tokens, OTPs, crypto wallet addresses, private keys, card numbers)
 * and clears Android ClipboardManager after a 30-second countdown.
 */
object SentinelClipboardGuard {

    private val btcRegex = Regex("""\b(bc1|[13])[a-zA-HJ-NP-Z0-9]{25,42}\b""")
    private val ethRegex = Regex("""\b0x[a-fA-F0-9]{40}\b""")
    private val apiTokenRegex = Regex("""\b(sk-[A-Za-z0-9]{20,}|ghp_[A-Za-z0-9]{20,}|AKIA[0-9A-Z]{16})\b""")
    private val cardRegex = Regex("""\b(?:\d[ -]*?){13,16}\b""")
    private val otpRegex = Regex("""\b\d{4,8}\b""")
    private val privateKeyMarker = "PRIVATE KEY"

    fun inspectText(text: String): ClipboardScanResult {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return ClipboardScanResult(false, emptyList(), "")

        val cats = mutableListOf<String>()
        if (trimmed.contains(privateKeyMarker, ignoreCase = true)) cats.add("Private Key")
        if (apiTokenRegex.containsMatchIn(trimmed)) cats.add("API Token")
        if (btcRegex.containsMatchIn(trimmed) || ethRegex.containsMatchIn(trimmed)) cats.add("Crypto Wallet")
        if (cardRegex.containsMatchIn(trimmed) && hasDigitCountInRange(trimmed, 13..16)) cats.add("Card Number")
        if (trimmed.length in 4..8 && otpRegex.matches(trimmed)) cats.add("OTP Code")
        if (trimmed.length in 10..64 && !trimmed.contains(' ') &&
            trimmed.any(Char::isUpperCase) && trimmed.any(Char::isDigit) && trimmed.any { !it.isLetterOrDigit() }
        ) {
            cats.add("Strong Password")
        }

        val masked = if (trimmed.length <= 4) "••••" else "${trimmed.take(2)}••••${trimmed.takeLast(2)}"
        return ClipboardScanResult(cats.isNotEmpty(), cats.distinct(), if (cats.isNotEmpty()) masked else "Non-sensitive text")
    }

    fun readCurrentClipboardText(context: Context): String {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return ""
        return runCatching {
            val clip = cm.primaryClip ?: return ""
            if (clip.itemCount == 0) "" else clip.getItemAt(0)?.text?.toString().orEmpty()
        }.getOrDefault("")
    }

    fun clearClipboardNow(context: Context): Boolean {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                cm.clearPrimaryClip()
            } else {
                cm.setPrimaryClip(ClipData.newPlainText("", ""))
            }
            true
        }.getOrDefault(false)
    }

    private fun hasDigitCountInRange(raw: String, range: IntRange): Boolean =
        raw.count(Char::isDigit) in range
}
