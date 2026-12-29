package com.example.examos

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Zero-dependency, API 24+ authenticated exam package cryptography.
 * Uses AES-256-GCM encryption, HMAC-SHA256 signing, constant-time MAC verification,
 * SHA-256 integrity fingerprinting, and per-exam SecureRandom keys.
 */
object ExamPackageCrypto {

    private const val AES_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val IV_BYTES = 12
    private const val KEY_BYTES = 32
    private const val HMAC_ALGO = "HmacSHA256"
    private const val JOIN_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    private val secureRandom = SecureRandom()

    fun generateExamSecretHex(): String {
        val key = ByteArray(KEY_BYTES)
        secureRandom.nextBytes(key)
        return bytesToHex(key)
    }

    fun generateJoinCode(length: Int = 6): String {
        val safeLen = length.coerceIn(4, 10)
        return buildString(safeLen) {
            repeat(safeLen) {
                append(JOIN_CODE_ALPHABET[secureRandom.nextInt(JOIN_CODE_ALPHABET.length)])
            }
        }
    }

    fun deriveDeviceBindingToken(examId: String, deviceHint: String, secretHex: String): String {
        val material = "$examId|${deviceHint.trim().lowercase()}"
        val mac = computeHmac(deriveSubKey(hexToBytes(secretHex), "DEVICE_BIND"), material.toByteArray(StandardCharsets.UTF_8))
        return bytesToHex(mac).take(24)
    }

    fun sha256Hex(data: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(data.toByteArray(StandardCharsets.UTF_8))
        return bytesToHex(digest)
    }

    fun encryptPackage(
        examId: String,
        joinCode: String,
        plaintextPayload: String,
        secretHex: String,
        expiresAtMillis: Long,
        deviceHint: String = "OPEN_CLASSROOM"
    ): EncryptedExamEnvelope {
        val masterKey = hexToBytes(secretHex)
        require(masterKey.size == KEY_BYTES) { "Exam secret must be 256-bit (64 hex chars)." }

        val encKey = deriveSubKey(masterKey, "AES_GCM_ENC")
        val macKey = deriveSubKey(masterKey, "HMAC_SIGN")

        val iv = ByteArray(IV_BYTES)
        secureRandom.nextBytes(iv)

        val cipher = Cipher.getInstance(AES_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(encKey, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        val aad = "$examId|$joinCode|$expiresAtMillis".toByteArray(StandardCharsets.UTF_8)
        cipher.updateAAD(aad)
        val ciphertext = cipher.doFinal(plaintextPayload.toByteArray(StandardCharsets.UTF_8))

        val ivHex = bytesToHex(iv)
        val ciphertextHex = bytesToHex(ciphertext)
        val deviceToken = deriveDeviceBindingToken(examId, deviceHint, secretHex)
        val signingInput = "$examId|$joinCode|$expiresAtMillis|$deviceToken|$ivHex|$ciphertextHex"
        val hmacHex = bytesToHex(computeHmac(macKey, signingInput.toByteArray(StandardCharsets.UTF_8)))
        val fingerprint = sha256Hex(signingInput).take(16).uppercase()

        return EncryptedExamEnvelope(
            version = 1,
            examId = examId,
            joinCode = joinCode,
            ivHex = ivHex,
            ciphertextHex = ciphertextHex,
            hmacHex = hmacHex,
            sha256Fingerprint = fingerprint,
            expiresAtMillis = expiresAtMillis,
            deviceBindingToken = deviceToken
        )
    }

    fun decryptAndVerifyPackage(
        envelope: EncryptedExamEnvelope,
        secretHex: String,
        nowMillis: Long = System.currentTimeMillis(),
        expectedDeviceHint: String? = null
    ): Result<String> = runCatching {
        if (nowMillis > envelope.expiresAtMillis) {
            throw SecurityException("Exam package has expired.")
        }
        val masterKey = hexToBytes(secretHex)
        if (masterKey.size != KEY_BYTES) {
            throw SecurityException("Invalid exam secret length.")
        }
        val encKey = deriveSubKey(masterKey, "AES_GCM_ENC")
        val macKey = deriveSubKey(masterKey, "HMAC_SIGN")

        val signingInput = "${envelope.examId}|${envelope.joinCode}|${envelope.expiresAtMillis}|" +
            "${envelope.deviceBindingToken}|${envelope.ivHex}|${envelope.ciphertextHex}"
        val expectedMac = computeHmac(macKey, signingInput.toByteArray(StandardCharsets.UTF_8))
        val actualMac = hexToBytes(envelope.hmacHex)

        if (!MessageDigest.isEqual(expectedMac, actualMac)) {
            throw SecurityException("Exam package signature verification failed (tampered or wrong key).")
        }

        if (!expectedDeviceHint.isNullOrBlank()) {
            val expectedToken = deriveDeviceBindingToken(envelope.examId, expectedDeviceHint, secretHex)
            if (!MessageDigest.isEqual(
                    expectedToken.toByteArray(StandardCharsets.UTF_8),
                    envelope.deviceBindingToken.toByteArray(StandardCharsets.UTF_8)
                )
            ) {
                throw SecurityException("Device binding token mismatch.")
            }
        }

        val iv = hexToBytes(envelope.ivHex)
        val ciphertext = hexToBytes(envelope.ciphertextHex)
        val cipher = Cipher.getInstance(AES_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(encKey, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        val aad = "${envelope.examId}|${envelope.joinCode}|${envelope.expiresAtMillis}".toByteArray(StandardCharsets.UTF_8)
        cipher.updateAAD(aad)
        String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
    }

    fun envelopeToJson(envelope: EncryptedExamEnvelope): String {
        return buildFlatJson(
            listOf(
                "v" to envelope.version.toString(),
                "examId" to quoteJson(envelope.examId),
                "joinCode" to quoteJson(envelope.joinCode),
                "iv" to quoteJson(envelope.ivHex),
                "ct" to quoteJson(envelope.ciphertextHex),
                "mac" to quoteJson(envelope.hmacHex),
                "fp" to quoteJson(envelope.sha256Fingerprint),
                "exp" to envelope.expiresAtMillis.toString(),
                "dev" to quoteJson(envelope.deviceBindingToken)
            )
        )
    }

    fun envelopeFromJson(json: String): Result<EncryptedExamEnvelope> = runCatching {
        val map = parseFlatJson(json)
        EncryptedExamEnvelope(
            version = map["v"]?.toIntOrNull() ?: 1,
            examId = map.getValue("examId"),
            joinCode = map.getValue("joinCode"),
            ivHex = map.getValue("iv"),
            ciphertextHex = map.getValue("ct"),
            hmacHex = map.getValue("mac"),
            sha256Fingerprint = map["fp"].orEmpty(),
            expiresAtMillis = map.getValue("exp").toLong(),
            deviceBindingToken = map["dev"].orEmpty()
        )
    }

    fun buildQrPairingPayload(exam: ExamDefinition): String {
        return buildFlatJson(
            listOf(
                "t" to quoteJson("SOLDIER_EXAM_PAIR"),
                "id" to quoteJson(exam.id),
                "title" to quoteJson(exam.title),
                "subject" to quoteJson(exam.subject),
                "class" to quoteJson(exam.className),
                "code" to quoteJson(exam.joinCode),
                "dur" to exam.durationMinutes.toString(),
                "marks" to exam.totalMarks.toString(),
                "neg" to exam.negativeMarkPerWrong.toString(),
                "exp" to exam.expiresAtMillis.toString(),
                "key" to quoteJson(exam.examSecretHex)
            )
        )
    }

    fun parseQrPairingPayload(raw: String): Result<ExamDefinition> = runCatching {
        val map = parseFlatJson(raw)
        if (map["t"] != "SOLDIER_EXAM_PAIR") {
            throw IllegalArgumentException("Not a SOLDIER Exam OS pairing QR code.")
        }
        val secretHex = map.getValue("key")
        if (secretHex.length != 64) {
            throw IllegalArgumentException("Invalid pairing key.")
        }
        ExamDefinition(
            id = map.getValue("id"),
            title = map.getValue("title"),
            subject = map["subject"].orEmpty().ifBlank { "General" },
            className = map["class"].orEmpty(),
            teacherName = "Teacher Root",
            durationMinutes = (map["dur"]?.toIntOrNull() ?: 30).coerceAtLeast(1),
            totalMarks = (map["marks"]?.toDoubleOrNull() ?: 20.0).coerceAtLeast(1.0),
            negativeMarkPerWrong = (map["neg"]?.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
            displayMode = ExamDisplayMode.MIXED,
            status = ExamStatus.LIVE,
            joinCode = map.getValue("code"),
            examSecretHex = secretHex,
            expiresAtMillis = map.getValue("exp").toLong()
        )
    }

    private fun buildFlatJson(entries: List<Pair<String, String>>): String {
        return entries.joinToString(prefix = "{", postfix = "}", separator = ",") { (k, rawVal) ->
            "${quoteJson(k)}:$rawVal"
        }
    }

    private fun quoteJson(value: String): String = buildString(value.length + 2) {
        append('"')
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
        append('"')
    }

    private fun parseFlatJson(json: String): Map<String, String> {
        val out = linkedMapOf<String, String>()
        val s = json.trim()
        require(s.startsWith("{") && s.endsWith("}")) { "Invalid JSON object." }
        var i = 1
        val end = s.length - 1

        fun skipWs() {
            while (i < end && s[i].isWhitespace()) i++
        }

        fun readQuoted(): String {
            skipWs()
            require(i < end && s[i] == '"') { "Expected quoted string at $i." }
            i++
            val sb = StringBuilder()
            while (i < end) {
                val c = s[i++]
                if (c == '"') return sb.toString()
                if (c == '\\' && i < end) {
                    val esc = s[i++]
                    sb.append(
                        when (esc) {
                            '"' -> '"'
                            '\\' -> '\\'
                            'n' -> '\n'
                            'r' -> '\r'
                            't' -> '\t'
                            else -> esc
                        }
                    )
                } else {
                    sb.append(c)
                }
            }
            error("Unterminated string literal.")
        }

        while (i < end) {
            skipWs()
            if (i >= end) break
            if (s[i] == ',') {
                i++
                continue
            }
            val key = readQuoted()
            skipWs()
            require(i < end && s[i] == ':') { "Expected ':' after key $key." }
            i++
            skipWs()
            val value = if (i < end && s[i] == '"') {
                readQuoted()
            } else {
                val start = i
                while (i < end && s[i] != ',' && !s[i].isWhitespace()) i++
                s.substring(start, i)
            }
            out[key] = value
        }
        return out
    }

    private fun deriveSubKey(masterKey: ByteArray, label: String): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(masterKey)
        digest.update(label.toByteArray(StandardCharsets.UTF_8))
        return digest.digest()
    }

    private fun computeHmac(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance(HMAC_ALGO)
        mac.init(SecretKeySpec(key, HMAC_ALGO))
        return mac.doFinal(data)
    }

    fun bytesToHex(bytes: ByteArray): String {
        val hexChars = "0123456789abcdef"
        val out = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            out[i * 2] = hexChars[v ushr 4]
            out[i * 2 + 1] = hexChars[v and 0x0F]
        }
        return String(out)
    }

    fun hexToBytes(hex: String): ByteArray {
        val clean = hex.trim().lowercase()
        require(clean.length % 2 == 0) { "Hex string must have even length." }
        val out = ByteArray(clean.length / 2)
        for (i in out.indices) {
            val hi = clean[i * 2].digitToInt(16)
            val lo = clean[i * 2 + 1].digitToInt(16)
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }
}
