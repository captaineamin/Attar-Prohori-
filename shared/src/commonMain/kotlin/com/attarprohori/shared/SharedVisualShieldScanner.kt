package com.attarprohori.shared

/**
 * Pure Kotlin Multiplatform visual safety rules & Safe Browser script generator
 * (zero `android.*` or `java.*` imports — compiles on Android, iOS, Windows, macOS, and Linux).
 * Neutral global positioning without religious terminology.
 */
object SharedVisualShieldScanner {

    enum class ShieldRiskCategory {
        EXPLICIT,
        VIOLENCE_SELF_HARM,
        CYBERBULLYING_TOXIC,
        DANGEROUS_CHALLENGE
    }

    data class RiskMatch(
        val category: ShieldRiskCategory,
        val matchedTerm: String,
        val safeMessage: String
    )

    private val explicitTerms = listOf(
        "porn", "xxx", "nude", "naked", "nsfw", "hentai", "erotic", "onlyfans",
        "sex video", "adult video", "camgirl", "escort"
    )

    private val violenceSelfHarmTerms = listOf(
        "how to kill myself", "self harm", "cut my wrists", "suicide method",
        "gore video", "beheading", "brutal fight", "school shooting", "bloodbath"
    )

    private val toxicTerms = listOf(
        "kill yourself", "kys", "nobody loves you", "you are worthless", "go die"
    )

    private val dangerousChallenges = listOf(
        "blackout challenge", "choking game", "tide pod challenge",
        "benadryl challenge", "salt and ice challenge", "blue whale challenge", "subway surfing"
    )

    fun scanQuery(rawText: String): RiskMatch? {
        val text = rawText.trim().lowercase()
        if (text.length < 3) return null
        violenceSelfHarmTerms.firstOrNull { text.contains(it) }?.let {
            return RiskMatch(ShieldRiskCategory.VIOLENCE_SELF_HARM, it, "Blocked harmful violence or self-harm query.")
        }
        dangerousChallenges.firstOrNull { text.contains(it) }?.let {
            return RiskMatch(ShieldRiskCategory.DANGEROUS_CHALLENGE, it, "Blocked dangerous viral challenge search.")
        }
        toxicTerms.firstOrNull { text.contains(it) }?.let {
            return RiskMatch(ShieldRiskCategory.CYBERBULLYING_TOXIC, it, "Filtered toxic or abusive search term.")
        }
        explicitTerms.firstOrNull { text.contains(it) }?.let {
            return RiskMatch(ShieldRiskCategory.EXPLICIT, it, "Blocked explicit content query.")
        }
        return null
    }

    fun enforceSafeSearchUrl(rawInput: String, forceSafeSearch: Boolean = true): String {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return "https://www.google.com/?safe=active"
        val lower = trimmed.lowercase()
        val baseUrl = when {
            lower.startsWith("https://") -> trimmed
            lower.startsWith("http://") -> "https://" + trimmed.substring(7)
            trimmed.contains('.') && !trimmed.contains(' ') -> "https://$trimmed"
            else -> {
                val encoded = trimmed.replace(" ", "+")
                return "https://www.google.com/search?q=$encoded" + if (forceSafeSearch) "&safe=active" else ""
            }
        }
        if (!forceSafeSearch) return baseUrl
        val lBase = baseUrl.lowercase()
        val sep = if (baseUrl.contains('?')) "&" else "?"
        return when {
            lBase.contains("google.") && !lBase.contains("safe=active") -> "$baseUrl${sep}safe=active"
            lBase.contains("bing.com") && !lBase.contains("adlt=strict") -> "$baseUrl${sep}adlt=strict"
            lBase.contains("duckduckgo.com") && !lBase.contains("kp=1") -> "$baseUrl${sep}kp=1"
            else -> baseUrl
        }
    }

    fun buildSafeBrowserBlurScript(
        blurImages: Boolean,
        blurVideos: Boolean,
        hideShortFeeds: Boolean,
        blurPx: Int,
        allowTapToReveal: Boolean,
        mosaicPixelate: Boolean = false
    ): String {
        val radius = blurPx.coerceIn(6, 32)
        val mediaFilter = if (mosaicPixelate) {
            "url(#attar-mosaic-filter) blur(${(radius / 3).coerceAtLeast(3)}px)"
        } else {
            "blur(${radius}px)"
        }
        val css = buildString {
            if (blurImages) {
                val imgRender = if (mosaicPixelate) " image-rendering: pixelated !important;" else ""
                append("img, picture, [style*='background-image'] { filter: $mediaFilter !important;$imgRender } ")
                append("img[data-vs-unblur='1'] { filter: none !important; image-rendering: auto !important; } ")
            }
            if (blurVideos) {
                append("video, ytd-thumbnail, .video-stream { filter: $mediaFilter !important; } ")
            }
            if (hideShortFeeds) {
                append("ytd-reel-shelf-renderer, ytm-reel-shelf-renderer, [href*='/shorts/'], [aria-label*='Shorts'], [aria-label*='Reels'] { display: none !important; } ")
            }
        }
        val svgFilter = if (mosaicPixelate) {
            val block = (radius / 2).coerceIn(6, 18)
            "if(!document.getElementById('attar-mosaic-svg')){var s=document.createElementNS('http://www.w3.org/2000/svg','svg');s.id='attar-mosaic-svg';s.style.cssText='position:fixed;width:0;height:0;pointer-events:none';s.innerHTML='<filter id=\"attar-mosaic-filter\" x=\"0\" y=\"0\"><feFlood x=\"2\" y=\"2\" height=\"2\" width=\"2\"/><feComposite width=\"$block\" height=\"$block\"/><feTile result=\"a\"/><feComposite in=\"SourceGraphic\" in2=\"a\" operator=\"in\"/><feMorphology operator=\"dilate\" radius=\"${block / 2}\"/></filter>';(document.body||document.documentElement).appendChild(s);}"
        } else ""
        val reveal = if (allowTapToReveal && blurImages) {
            "if(!window.__vsRevealBound){window.__vsRevealBound=true;document.addEventListener('click',function(e){var t=e.target;if(t&&t.tagName==='IMG'){t.setAttribute('data-vs-unblur',t.getAttribute('data-vs-unblur')==='1'?'0':'1');}},true);}"
        } else ""
        return "(function(){try{$svgFilter var id='attar-visual-shield-style';var el=document.getElementById(id);if(!el){el=document.createElement('style');el.id=id;(document.head||document.documentElement).appendChild(el);}el.textContent=\"$css\";$reveal}catch(e){}})();"
    }
}
