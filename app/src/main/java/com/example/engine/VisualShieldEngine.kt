package com.example.engine

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

enum class VisualShieldMode(
    val code: String,
    val title: String,
    val subtitle: String
) {
    KIDS_SAFETY(
        code = "KIDS_SAFETY",
        title = "Kids Safety Shield",
        subtitle = "Strict child protection locked behind Parent PIN"
    ),
    MODESTY_GAZE(
        code = "MODESTY_GAZE",
        title = "Modesty & Gaze Guard",
        subtitle = "Customizable visual blur & gaze preferences"
    );

    companion object {
        fun fromCode(raw: String?): VisualShieldMode {
            return entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) }
                ?: MODESTY_GAZE
        }
    }
}

enum class HarmfulTextCategory(val label: String) {
    EXPLICIT("Explicit Content"),
    VIOLENCE_SELF_HARM("Violence or Self-Harm"),
    CYBERBULLYING_TOXIC("Toxic or Abusive Language"),
    DANGEROUS_CHALLENGE("Dangerous Viral Challenge")
}

data class HarmfulTextMatch(
    val category: HarmfulTextCategory,
    val matchedTerm: String,
    val safeMessage: String
)

enum class VisionEngineMode(
    val code: String,
    val title: String,
    val subtitle: String
) {
    OFFLINE_ONLY(
        code = "OFFLINE_ONLY",
        title = "Offline",
        subtitle = "100% free local open-source .tflite & heuristic guard (zero network)"
    ),
    HYBRID(
        code = "HYBRID",
        title = "Adaptive Local",
        subtitle = "Bundled open-source .tflite + heuristic fallback (cloud AI disabled)"
    ),
    ONLINE_ONLY(
        code = "ONLINE_ONLY",
        title = "Local Only (Legacy)",
        subtitle = "Cloud AI has been removed; runs free on-device scanning only"
    );

    companion object {
        fun fromCode(raw: String?): VisionEngineMode {
            return entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) }
                ?: OFFLINE_ONLY
        }
    }
}

enum class LiteRtModelProfile(
    val code: String,
    val title: String,
    val inputSize: Int,
    val description: String
) {
    YOLOV8_DETECTOR(
        code = "YOLOV8_DETECTOR",
        title = "YOLOv8 Detector",
        inputSize = 640,
        description = "Object detection .tflite (1x640x640x3) with IoU NMS boxes"
    ),
    CLASSIFIER_NSFW(
        code = "CLASSIFIER_NSFW",
        title = "TFLite Classifier",
        inputSize = 224,
        description = "MobileNetV2 / NSFW / Violence .tflite (1x224x224x3)"
    );

    companion object {
        fun fromCode(raw: String?): LiteRtModelProfile {
            return entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) }
                ?: YOLOV8_DETECTOR
        }
    }
}

data class VisualShieldConfig(
    val enabled: Boolean = false,
    val mode: VisualShieldMode = VisualShieldMode.MODESTY_GAZE,
    val explicitBlurEnabled: Boolean = true,
    val violenceGoreGuardEnabled: Boolean = true,
    val femaleImageryBlurEnabled: Boolean = false,
    val maleImageryBlurEnabled: Boolean = false,
    val gamblingAdDnsEnabled: Boolean = true,
    val toxicTextFilterEnabled: Boolean = true,
    val shortVideoHidingEnabled: Boolean = true,
    val blurIntensityPx: Int = 18,
    val safeSearchForced: Boolean = true,
    val parentPinSalt: String = "",
    val parentPinHash: String = "",
    val countersDateKey: String = "",
    val visualsBlurredToday: Int = 0,
    val sitesBlockedToday: Int = 0,
    val toxicSearchesBlockedToday: Int = 0,
    val shortsHiddenToday: Int = 0,
    val visionEngineMode: VisionEngineMode = VisionEngineMode.OFFLINE_ONLY,
    val modelProfile: LiteRtModelProfile = LiteRtModelProfile.YOLOV8_DETECTOR,
    val importedModelPath: String = "",
    val importedModelName: String = "",
    val importedModelSha256: String = "",
    val modelConfidenceThreshold: Float = 0.50f,
    val onlineCloudConsentGranted: Boolean = false,
    val mosaicPixelateEnabled: Boolean = false
) {
    val hasParentPin: Boolean
        get() = parentPinHash.isNotBlank() && parentPinSalt.isNotBlank()

    /** Kids Safety Shield locks all five harm categories ON regardless of individual switches. */
    val effectiveExplicitBlur: Boolean
        get() = enabled && (mode == VisualShieldMode.KIDS_SAFETY || explicitBlurEnabled)

    val effectiveViolenceGuard: Boolean
        get() = enabled && (mode == VisualShieldMode.KIDS_SAFETY || violenceGoreGuardEnabled)

    val effectiveGamblingAdDns: Boolean
        get() = enabled && (mode == VisualShieldMode.KIDS_SAFETY || gamblingAdDnsEnabled)

    val effectiveToxicTextFilter: Boolean
        get() = enabled && (mode == VisualShieldMode.KIDS_SAFETY || toxicTextFilterEnabled)

    val effectiveShortVideoHiding: Boolean
        get() = enabled && (mode == VisualShieldMode.KIDS_SAFETY || shortVideoHidingEnabled)

    val effectiveSafeSearch: Boolean
        get() = enabled && (mode == VisualShieldMode.KIDS_SAFETY || safeSearchForced)

    val shouldBlurAllBrowserImages: Boolean
        get() = enabled && (femaleImageryBlurEnabled || maleImageryBlurEnabled || explicitBlurEnabled || mode == VisualShieldMode.KIDS_SAFETY)

    val shouldBlurBrowserVideos: Boolean
        get() = enabled && (femaleImageryBlurEnabled || maleImageryBlurEnabled || mode == VisualShieldMode.KIDS_SAFETY)

    val isKidsPinLocked: Boolean
        get() = enabled && mode == VisualShieldMode.KIDS_SAFETY && hasParentPin
}

/**
 * Pure Kotlin, zero-server engine for the Universal AI Visual Shield & Kids Safety Guard.
 *
 * - Universal, neutral global naming (zero religious terminology).
 * - Salted SHA-256 Parent PIN hashing (never stores plaintext PIN).
 * - On-device harmful search/comment keyword detection across 4 risk categories.
 * - SafeSearch / YouTube Restricted Mode URL enforcer & WebView real-time blur JS/CSS generator.
 */
object VisualShieldEngine {

    private val secureRandom = SecureRandom()

    private val explicitKeywords = listOf(
        "porn", "xxx", "nude", "naked", "nsfw", "hentai", "erotic", "onlyfans",
        "sex video", "adult video", "camgirl", "escort", "stripping"
    )

    private val violenceSelfHarmKeywords = listOf(
        "how to kill myself", "self harm", "cut my wrists", "suicide method",
        "gore video", "beheading", "brutal fight", "school shooting", "bloodbath"
    )

    private val cyberbullyingKeywords = listOf(
        "kill yourself", "kys", "nobody loves you", "you are worthless",
        "hate speech", "go die", "loser die", "bully prank"
    )

    private val dangerousChallengeKeywords = listOf(
        "blackout challenge", "choking game", "tide pod challenge",
        "benadryl challenge", "salt and ice challenge", "blue whale challenge",
        "subway surfing"
    )

    fun isValidPin(pin: String): Boolean {
        val clean = pin.trim()
        return clean.length in 4..8 && clean.all { it.isDigit() }
    }

    fun generatePinSalt(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:${pin.trim()}".toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, salt: String, expectedHash: String): Boolean {
        if (!isValidPin(pin) || salt.isBlank() || expectedHash.isBlank()) return false
        val actual = hashPin(pin, salt).toByteArray(Charsets.UTF_8)
        val expected = expectedHash.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(actual, expected)
    }

    fun scanTextForRisk(
        rawText: String,
        checkExplicit: Boolean = true,
        checkViolenceSelfHarm: Boolean = true,
        checkToxicAndChallenges: Boolean = true
    ): HarmfulTextMatch? {
        val text = rawText.trim().lowercase(Locale.US)
        if (text.length < 3) return null

        if (checkViolenceSelfHarm) {
            violenceSelfHarmKeywords.firstOrNull { text.contains(it) }?.let { term ->
                return HarmfulTextMatch(
                    category = HarmfulTextCategory.VIOLENCE_SELF_HARM,
                    matchedTerm = term,
                    safeMessage = "This search was blocked by Safety Shield to protect against harmful or distressing content."
                )
            }
        }

        if (checkToxicAndChallenges) {
            dangerousChallengeKeywords.firstOrNull { text.contains(it) }?.let { term ->
                return HarmfulTextMatch(
                    category = HarmfulTextCategory.DANGEROUS_CHALLENGE,
                    matchedTerm = term,
                    safeMessage = "Dangerous viral challenges are blocked in Kids Safety / Visual Shield mode."
                )
            }
            cyberbullyingKeywords.firstOrNull { text.contains(it) }?.let { term ->
                return HarmfulTextMatch(
                    category = HarmfulTextCategory.CYBERBULLYING_TOXIC,
                    matchedTerm = term,
                    safeMessage = "Toxic or abusive search text was filtered by on-device Safety Shield."
                )
            }
        }

        if (checkExplicit) {
            explicitKeywords.firstOrNull { text.contains(it) }?.let { term ->
                return HarmfulTextMatch(
                    category = HarmfulTextCategory.EXPLICIT,
                    matchedTerm = term,
                    safeMessage = "Explicit content searches are blocked by your active Visual Shield policy."
                )
            }
        }

        return null
    }

    fun extractHost(rawUrl: String): String {
        val cleaned = rawUrl.trim().lowercase(Locale.US)
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
        return cleaned.substringBefore('/').substringBefore('?').substringBefore('#').substringBefore(':')
    }

    /**
     * Normalizes user-entered URLs or search terms into HTTPS SafeSearch-enforced URLs.
     */
    fun enforceSafeSearchUrl(rawInput: String, forceSafeSearch: Boolean = true): String {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return "https://www.google.com/?safe=active"

        val baseUrl = when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.lowercase(Locale.US).startsWith("http://") -> "https://" + trimmed.substring(7)
            trimmed.contains('.') && !trimmed.contains(' ') -> "https://$trimmed"
            else -> {
                val encoded = trimmed.replace(" ", "+")
                return "https://www.google.com/search?q=$encoded" + if (forceSafeSearch) "&safe=active" else ""
            }
        }

        if (!forceSafeSearch) return baseUrl
        val lower = baseUrl.lowercase(Locale.US)
        val sep = if (baseUrl.contains('?')) "&" else "?"

        return when {
            (lower.contains("google.") && !lower.contains("safe=active")) ->
                "$baseUrl${sep}safe=active"
            (lower.contains("bing.com") && !lower.contains("adlt=strict")) ->
                "$baseUrl${sep}adlt=strict"
            (lower.contains("duckduckgo.com") && !lower.contains("kp=1")) ->
                "$baseUrl${sep}kp=1"
            else -> baseUrl
        }
    }

    /**
     * Builds on-device JavaScript/CSS injected into Safe Browser WebView.
     * - Applies Gaussian CSS blur over images and/or videos locally (zero cloud upload).
     * - Lets users tap-to-reveal a single blurred element ONLY when Modesty & Gaze Guard allows it
     *   (locked in Kids Safety Shield mode).
     * - Hides YouTube Shorts / Reels shelves automatically when enabled.
     */
    fun buildSafeBrowserBlurScript(
        blurImages: Boolean,
        blurVideos: Boolean,
        hideShortFeeds: Boolean,
        blurPx: Int,
        allowTapToReveal: Boolean,
        mosaicPixelate: Boolean = false
    ): String {
        return com.attarprohori.shared.SharedVisualShieldScanner.buildSafeBrowserBlurScript(
            blurImages = blurImages,
            blurVideos = blurVideos,
            hideShortFeeds = hideShortFeeds,
            blurPx = blurPx,
            allowTapToReveal = allowTapToReveal,
            mosaicPixelate = mosaicPixelate
        )
    }
}
