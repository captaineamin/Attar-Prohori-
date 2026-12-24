package com.example.engine

import org.json.JSONObject

object FeatureLockKeys {
    const val STRICT_SHIELD = "strict_shield"
    const val ADULT_WEBSITES = "adult_websites"
    const val CUSTOM_FILTERS = "custom_filters"
    const val REELS_INSTAGRAM = "reels_instagram"
    const val REELS_FACEBOOK = "reels_facebook"
    const val REELS_YOUTUBE_SHORTS = "reels_youtube_shorts"
    const val REELS_TIKTOK = "reels_tiktok"
    const val YOUTUBE_STUDY = "youtube_study"
    const val NIGHT_CURFEW = "night_curfew"
    const val STUDY_LOCK = "study_lock"
    const val FOCUS_MODE = "focus_mode"
    const val PRAYER_SILENCE = "prayer_silence"
    const val ANTI_TAMPER = "anti_tamper"
    const val VISUAL_DETECTION = "visual_detection"
}

data class TimeLockOption(
    val label: String,
    val durationMinutes: Int
) {
    val minutes: Int get() = durationMinutes
}

object StrictLockPolicyEngine {

    val defaultTimeLockOptions: List<TimeLockOption> = listOf(
        TimeLockOption("15m", 15),
        TimeLockOption("1h", 60),
        TimeLockOption("6h", 360),
        TimeLockOption("24h", 1440),
        TimeLockOption("3d", 3 * 1440),
        TimeLockOption("7d", 7 * 1440),
        TimeLockOption("30d", 30 * 1440)
    )

    val presets: List<TimeLockOption>
        get() = defaultTimeLockOptions

    fun isLocked(unlockAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return unlockAtMillis > nowMillis
    }

    fun formatRemainingShort(
        unlockAtMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): String = remainingDurationLabel(unlockAtMillis, nowMillis)

    fun canModifyFeature(
        featureKey: String,
        strictModeUnlockAtMillis: Long,
        featureLocks: Map<String, Long>,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (isLocked(strictModeUnlockAtMillis, nowMillis)) return false
        val featureUnlock = featureLocks[featureKey] ?: 0L
        return !isLocked(featureUnlock, nowMillis)
    }

    fun computeUnlockAtMillis(
        durationMinutes: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val safeMinutes = durationMinutes.coerceIn(1, 365 * 24 * 60)
        return nowMillis + safeMinutes.toLong() * 60_000L
    }

    fun computeStrictModeUnlockMillis(
        days: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val safeDays = days.coerceIn(1, 365)
        return nowMillis + safeDays.toLong() * 86_400_000L
    }

    fun remainingDaysCeil(
        unlockAtMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val remaining = unlockAtMillis - nowMillis
        if (remaining <= 0L) return 0
        return ((remaining + 86_399_999L) / 86_400_000L).toInt().coerceAtLeast(1)
    }

    fun remainingDurationLabel(
        unlockAtMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val remaining = unlockAtMillis - nowMillis
        if (remaining <= 0L) return "Unlocked"
        val totalMinutes = ((remaining + 59_999L) / 60_000L).coerceAtLeast(1L)
        val days = totalMinutes / (24L * 60L)
        val hours = (totalMinutes % (24L * 60L)) / 60L
        val mins = totalMinutes % 60L
        return when {
            days > 0L -> if (hours > 0L) "${days}d ${hours}h left" else "${days}d left"
            hours > 0L -> if (mins > 0L) "${hours}h ${mins}m left" else "${hours}h left"
            else -> "${mins}m left"
        }
    }

    fun parseFeatureLockMap(rawJson: String?): Map<String, Long> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(rawJson)
            val result = linkedMapOf<String, Long>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val until = obj.optLong(key, 0L)
                if (key.isNotBlank() && until > 0L) {
                    result[key] = until
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun serializeFeatureLockMap(
        map: Map<String, Long>,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val obj = JSONObject()
        map.forEach { (key, until) ->
            if (key.isNotBlank() && until > nowMillis) {
                obj.put(key, until)
            }
        }
        return obj.toString()
    }

    fun parseIntMap(rawJson: String?): Map<String, Int> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(rawJson)
            val result = linkedMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (key.isNotBlank()) {
                    result[key] = obj.optInt(key, 0)
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun serializeIntMap(map: Map<String, Int>): String {
        val obj = JSONObject()
        map.forEach { (key, value) ->
            if (key.isNotBlank()) {
                obj.put(key, value)
            }
        }
        return obj.toString()
    }
}
