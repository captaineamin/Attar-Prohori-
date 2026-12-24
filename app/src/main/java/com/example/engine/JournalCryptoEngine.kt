package com.example.engine

import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Pure-Kotlin Zero-Cloud AES-256-GCM Backup Encryption + Khatam Progress + Offline Scripture Search.
 */
object JournalCryptoEngine {

    private const val HEADER_MAGIC = "ATTAR_BACKUP_V1:"
    private const val PBKDF2_ITERATIONS = 12_000
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val KEY_BITS = 256

    data class JournalBackupRecord(
        val title: String,
        val body: String,
        val mood: String,
        val createdAtMillis: Long
    )

    data class HabitBackupRecord(
        val name: String,
        val category: String,
        val streakDays: Int,
        val lastCompletedDateKey: String
    )

    data class BackupPayload(
        val exportedAtMillis: Long,
        val religion: String,
        val tasbihTotal: Int,
        val khatamPagesRead: Int,
        val khatamTargetDays: Int,
        val customDomains: List<String>,
        val journals: List<JournalBackupRecord>,
        val habits: List<HabitBackupRecord>
    )

    data class KhatamPlan(
        val totalPages: Int = 604,
        val pagesRead: Int,
        val remainingPages: Int,
        val targetDays: Int,
        val pagesPerDay: Double,
        val pagesPerPrayer: Double,
        val progressPercent: Int
    )

    fun computeKhatamPlan(pagesRead: Int, targetDays: Int): KhatamPlan {
        val total = 604
        val safeRead = pagesRead.coerceIn(0, total)
        val rem = (total - safeRead).coerceAtLeast(0)
        val safeDays = targetDays.coerceIn(1, 365)
        val perDay = rem.toDouble() / safeDays.toDouble()
        val perPrayer = perDay / 5.0
        val pct = ((safeRead * 100.0) / total).toInt().coerceIn(0, 100)
        return KhatamPlan(
            totalPages = total,
            pagesRead = safeRead,
            remainingPages = rem,
            targetDays = safeDays,
            pagesPerDay = perDay,
            pagesPerPrayer = perPrayer,
            progressPercent = pct
        )
    }

    fun serializePayload(payload: BackupPayload): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAtMillis", payload.exportedAtMillis)
        root.put("religion", payload.religion)
        root.put("tasbihTotal", payload.tasbihTotal)
        root.put("khatamPagesRead", payload.khatamPagesRead)
        root.put("khatamTargetDays", payload.khatamTargetDays)

        val domArr = JSONArray()
        payload.customDomains.forEach { domArr.put(it) }
        root.put("customDomains", domArr)

        val jArr = JSONArray()
        payload.journals.forEach { j ->
            jArr.put(
                JSONObject().apply {
                    put("title", j.title)
                    put("body", j.body)
                    put("mood", j.mood)
                    put("createdAtMillis", j.createdAtMillis)
                }
            )
        }
        root.put("journals", jArr)

        val hArr = JSONArray()
        payload.habits.forEach { h ->
            hArr.put(
                JSONObject().apply {
                    put("name", h.name)
                    put("category", h.category)
                    put("streakDays", h.streakDays)
                    put("lastCompletedDateKey", h.lastCompletedDateKey)
                }
            )
        }
        root.put("habits", hArr)
        return root.toString()
    }

    fun deserializePayload(rawJson: String): BackupPayload {
        val root = JSONObject(rawJson)
        val domArr = root.optJSONArray("customDomains") ?: JSONArray()
        val domains = (0 until domArr.length()).mapNotNull { domArr.optString(it).takeIf { s -> s.isNotBlank() } }

        val jArr = root.optJSONArray("journals") ?: JSONArray()
        val journals = (0 until jArr.length()).mapNotNull { idx ->
            val o = jArr.optJSONObject(idx) ?: return@mapNotNull null
            JournalBackupRecord(
                title = o.optString("title", ""),
                body = o.optString("body", ""),
                mood = o.optString("mood", "Calm"),
                createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
            )
        }

        val hArr = root.optJSONArray("habits") ?: JSONArray()
        val habits = (0 until hArr.length()).mapNotNull { idx ->
            val o = hArr.optJSONObject(idx) ?: return@mapNotNull null
            HabitBackupRecord(
                name = o.optString("name", ""),
                category = o.optString("category", "Discipline"),
                streakDays = o.optInt("streakDays", 0),
                lastCompletedDateKey = o.optString("lastCompletedDateKey", "")
            )
        }

        return BackupPayload(
            exportedAtMillis = root.optLong("exportedAtMillis", System.currentTimeMillis()),
            religion = root.optString("religion", "ISLAM"),
            tasbihTotal = root.optInt("tasbihTotal", 0),
            khatamPagesRead = root.optInt("khatamPagesRead", 0),
            khatamTargetDays = root.optInt("khatamTargetDays", 30),
            customDomains = domains,
            journals = journals,
            habits = habits
        )
    }

    fun encryptBackup(plainText: String, password: String): ByteArray {
        require(password.length >= 4) { "Password must be at least 4 characters." }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { rng.nextBytes(it) }
        val key = deriveAesKey(password, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))

        val header = HEADER_MAGIC.toByteArray(StandardCharsets.UTF_8)
        return header + salt + iv + ciphertext
    }

    fun decryptBackup(encryptedBytes: ByteArray, password: String): String {
        val header = HEADER_MAGIC.toByteArray(StandardCharsets.UTF_8)
        require(encryptedBytes.size > header.size + SALT_BYTES + IV_BYTES + 16) {
            "Invalid Attar backup file format."
        }
        val prefix = encryptedBytes.copyOfRange(0, header.size)
        require(prefix.contentEquals(header)) { "Unrecognized backup header." }

        val saltStart = header.size
        val ivStart = saltStart + SALT_BYTES
        val dataStart = ivStart + IV_BYTES
        val salt = encryptedBytes.copyOfRange(saltStart, ivStart)
        val iv = encryptedBytes.copyOfRange(ivStart, dataStart)
        val ciphertext = encryptedBytes.copyOfRange(dataStart, encryptedBytes.size)

        val key = deriveAesKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        val plain = cipher.doFinal(ciphertext)
        return String(plain, StandardCharsets.UTF_8)
    }

    private fun deriveAesKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val raw = factory.generateSecret(spec).encoded
        return SecretKeySpec(raw, "AES")
    }
}
