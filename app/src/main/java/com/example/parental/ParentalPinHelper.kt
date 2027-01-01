package com.example.parental

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object ParentalPinHelper {

    private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private const val PBKDF2_SHA256_PREFIX = "pbkdf2"
    private const val PBKDF2_SHA1_PREFIX = "pbkdf2s1"
    private const val PBKDF2_ITERATIONS = 100_000
    private const val DERIVED_KEY_BITS = 256
    private val secureRandom = SecureRandom()

    fun isValidPinFormat(pin: String): Boolean {
        val trimmed = pin.trim()
        return trimmed.length in 4..8 && trimmed.all { it in '0'..'9' }
    }

    fun isStoredHashFormat(storedHash: String): Boolean {
        if (storedHash.length == 64 && storedHash.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
            return true
        }
        return storedHash.startsWith("$PBKDF2_SHA256_PREFIX$") ||
            storedHash.startsWith("$PBKDF2_SHA1_PREFIX$")
    }

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, salt: String): String {
        val trimmed = pin.trim()
        val saltBytes = salt.toByteArray(StandardCharsets.UTF_8)
        return try {
            val hex = derivePbkdf2Hex(trimmed, saltBytes, "PBKDF2WithHmacSHA256", PBKDF2_ITERATIONS)
            "$PBKDF2_SHA256_PREFIX$$PBKDF2_ITERATIONS$$hex"
        } catch (_: NoSuchAlgorithmException) {
            val hex = derivePbkdf2Hex(trimmed, saltBytes, "PBKDF2WithHmacSHA1", PBKDF2_ITERATIONS)
            "$PBKDF2_SHA1_PREFIX$$PBKDF2_ITERATIONS$$hex"
        }
    }

    fun verifyPin(pin: String, storedHash: String, storedSalt: String): Boolean {
        if (storedHash.isBlank() || storedSalt.isBlank() || !isValidPinFormat(pin)) {
            return false
        }
        val trimmed = pin.trim()
        val saltBytes = storedSalt.toByteArray(StandardCharsets.UTF_8)
        val candidate = when {
            storedHash.startsWith("$PBKDF2_SHA256_PREFIX$") -> {
                val parts = storedHash.split('$')
                if (parts.size != 3) return false
                val iterations = parts[1].toIntOrNull()?.takeIf { it in 10_000..500_000 } ?: return false
                val derived = try {
                    derivePbkdf2Hex(trimmed, saltBytes, "PBKDF2WithHmacSHA256", iterations)
                } catch (_: NoSuchAlgorithmException) {
                    return false
                }
                "$PBKDF2_SHA256_PREFIX$$iterations$$derived"
            }
            storedHash.startsWith("$PBKDF2_SHA1_PREFIX$") -> {
                val parts = storedHash.split('$')
                if (parts.size != 3) return false
                val iterations = parts[1].toIntOrNull()?.takeIf { it in 10_000..500_000 } ?: return false
                val derived = try {
                    derivePbkdf2Hex(trimmed, saltBytes, "PBKDF2WithHmacSHA1", iterations)
                } catch (_: NoSuchAlgorithmException) {
                    return false
                }
                "$PBKDF2_SHA1_PREFIX$$iterations$$derived"
            }
            storedHash.length == 64 -> legacySha256Hash(trimmed, storedSalt)
            else -> return false
        }
        return MessageDigest.isEqual(
            candidate.toByteArray(StandardCharsets.UTF_8),
            storedHash.toByteArray(StandardCharsets.UTF_8)
        )
    }

    private fun derivePbkdf2Hex(pin: String, saltBytes: ByteArray, algorithm: String, iterations: Int): String {
        val spec = PBEKeySpec(pin.toCharArray(), saltBytes, iterations, DERIVED_KEY_BITS)
        return try {
            val encoded = SecretKeyFactory.getInstance(algorithm).generateSecret(spec).encoded
            encoded.joinToString("") { "%02x".format(it) }
        } finally {
            spec.clearPassword()
        }
    }

    internal fun legacySha256Hash(pin: String, salt: String): String {
        val input = "$salt:${pin.trim()}".toByteArray(StandardCharsets.UTF_8)
        val digest = MessageDigest.getInstance("SHA-256").digest(input)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun generatePairingCode(length: Int = 8): String {
        val sb = StringBuilder(length)
        repeat(length) {
            sb.append(CODE_ALPHABET[secureRandom.nextInt(CODE_ALPHABET.length)])
        }
        return sb.toString()
    }
}

/**
 * Thread-safe progressive brute-force lockout tracker for 4–8 digit parental PINs.
 * - 1..4 failed attempts: allowed immediately
 * - 5..7 failed attempts: 30-second cooldown
 * - 8..9 failed attempts: 2-minute cooldown
 * - 10+ failed attempts: 15-minute cooldown
 */
class ParentalPinLockout {

    private var failedAttempts: Int = 0
    private var lockoutUntilMillis: Long = 0L

    @Synchronized
    fun isLockedOut(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return nowMillis < lockoutUntilMillis
    }

    @Synchronized
    fun remainingLockoutMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        return (lockoutUntilMillis - nowMillis).coerceAtLeast(0L)
    }

    @Synchronized
    fun currentFailedAttempts(): Int = failedAttempts

    @Synchronized
    fun recordFailure(nowMillis: Long = System.currentTimeMillis()): Long {
        failedAttempts++
        val cooldownMs = when {
            failedAttempts >= 10 -> 15L * 60L * 1000L
            failedAttempts >= 8 -> 2L * 60L * 1000L
            failedAttempts >= 5 -> 30L * 1000L
            else -> 0L
        }
        if (cooldownMs > 0L) {
            lockoutUntilMillis = nowMillis + cooldownMs
        }
        return cooldownMs
    }

    @Synchronized
    fun recordSuccess() {
        failedAttempts = 0
        lockoutUntilMillis = 0L
    }
}

