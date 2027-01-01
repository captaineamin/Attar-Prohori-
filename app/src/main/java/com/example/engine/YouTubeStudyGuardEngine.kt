package com.example.engine

import java.util.Locale

enum class YouTubeScreenState {
    BROWSING_FEED,
    SEARCH_INPUT,
    SHORTS_PLAYER,
    VIDEO_WATCH_LOADING,
    VIDEO_WATCH_PLAYING
}

enum class YouTubeGuardAction {
    ALLOW,
    ALLOW_WAIT_LOADING,
    SILENT_BACK_OUT,
    DISMISS_MINI_PLAYER
}

data class YouTubeNodeSnapshot(
    val viewId: String = "",
    val text: String = "",
    val contentDesc: String = "",
    val isEditable: Boolean = false,
    val isFocused: Boolean = false,
    val isClickable: Boolean = false,
    val isNearSubscribeButton: Boolean = false
)

data class YouTubeGuardDecision(
    val action: YouTubeGuardAction,
    val state: YouTubeScreenState,
    val matchedChannel: String? = null,
    val detectedOwnerCandidates: List<String> = emptyList(),
    val reason: String = "",
    val watchEvidenceScore: Int = 0
)

/**
 * Pure-Kotlin YouTube Study Mode detection & silent back-out state machine.
 *
 * Core algorithm design:
 * 1. Browsing Safety: Home/Search/Subscriptions/Channel feeds are ALWAYS allowed to scroll freely.
 *    Persistent container IDs like `watch_while` or `player_fragment` are never treated as watch pages.
 * 2. Active Watch Scoring: Combines positive watch-player/metadata evidence against bottom-navigation
 *    (`pivot_bar`) and channel-tab negative signals so channel profile browsing stays smooth.
 * 3. 3-Tier Owner Extraction: Reads only dedicated owner IDs, accessibility owner/subscriber labels,
 *    and nodes structurally adjacent to the Subscribe button — never suggested feeds or comments.
 * 4. Loading Grace Window: Gives YouTube up to 1.8s to bind channel metadata before backing out,
 *    preventing false bounces on allowed study videos.
 * 5. Silent Back-Out + Mini-Player Guard: Uses a single debounced back action to preserve exact
 *    scroll position with zero popups/overlays, and silently dismisses a collapsed mini-player.
 */
object YouTubeStudyGuardEngine {

    const val CHANNEL_LOAD_GRACE_MS = 2200L
    const val BACK_OUT_COOLDOWN_MS = 1400L
    const val MINI_PLAYER_DISMISS_WINDOW_MS = 2800L

    private val shortsStrongPlayerViewIdTokens = listOf(
        "reel_player_page_container",
        "reel_progress_bar",
        "reel_time_bar",
        "shorts_player_view",
        "reel_player_overlay"
    )

    private val shortsAmbientViewIdTokens = listOf(
        "reel_recycler",
        "reel_player",
        "reel_watch",
        "shorts_player",
        "shorts_video"
    )

    private val collapsePlayerViewIdTokens = listOf(
        "player_collapse_button",
        "player_minimize_button"
    )

    private val watchMetadataViewIdTokens = listOf(
        "watch_metadata",
        "video_metadata",
        "owner_text",
        "channel_name",
        "video_owner",
        "owner_container",
        "channel_title",
        "creator_name",
        "metapanel_owner",
        "comments_entry_point",
        "engagement_panel",
        "watch_panel"
    )

    private val watchStrongViewIdTokens = listOf(
        "watch_metadata",
        "video_metadata",
        "owner_text",
        "channel_name",
        "video_owner",
        "owner_container",
        "channel_title",
        "creator_name",
        "metapanel_owner",
        "watch_player",
        "player_collapse_button",
        "player_minimize_button",
        "player_control_play_pause",
        "time_bar_current_time",
        "time_bar_total_time",
        "fullscreen_button",
        "comments_entry_point",
        "engagement_panel",
        "watch_panel",
        "player_overlays",
        "youtube_controls_overlay"
    )

    private val ownerViewIdTokens = listOf(
        "channel_name",
        "owner_text",
        "video_owner",
        "owner_container",
        "channel_title",
        "creator_name",
        "metapanel_owner"
    )

    private val miniPlayerViewIdTokens = listOf(
        "floaty_bar",
        "mini_player",
        "miniplayer",
        "watch_while_mini"
    )

    private val bottomNavViewIdTokens = listOf(
        "pivot_bar",
        "bottom_navigation",
        "navigation_bar"
    )

    // Primary YouTube bottom-tab labels that do NOT appear together on an active watch page
    private val primaryHomeTabLabels = setOf(
        "home", "হোম", "होम"
    )
    private val primaryBottomExclusiveTabLabels = setOf(
        "subscriptions", "library", "you", "create",
        "সাবস্ক্রিপশন", "লাইব্রেরি", "আপনি", "তৈরি করুন",
        "সদস্যতা", "आप", "लाइब्रेरी", "সাবস্ক্রাইব করা"
    )
    private val primaryShortsTabLabels = setOf(
        "shorts", "শর্টস", "शॉर्ट्स"
    )

    private val miniPlayerCloseLabels = listOf(
        "close miniplayer",
        "dismiss miniplayer",
        "close mini player",
        "মিনিপ্লেয়ার বন্ধ করুন",
        "মিনি-প্লেয়ার বন্ধ করুন",
        "मिनीप्लेयर बंद करें"
    )

    private val collapsePlayerLabels = listOf(
        "minimize player",
        "collapse player",
        "প্লেয়ার ছোট করুন",
        "प्लेयर छोटा करें"
    )

    private val watchPlayerControlLabels = listOf(
        "minimize player",
        "collapse player",
        "enter fullscreen",
        "exit fullscreen",
        "video player",
        "seek slider",
        "pause video",
        "play video",
        "auto-play is",
        "autoplay is",
        "playback speed",
        "video quality",
        "skip ad",
        "প্লেয়ার ছোট করুন",
        "পূর্ণস্ক্রিন",
        "ভিডিও প্লেয়ার",
        "ভিডিও বিরাম দিন",
        "प्लेयर छोटा करें",
        "फ़ुलस्क्रीन"
    )

    private val subscribeLabels = setOf(
        "subscribe",
        "subscribed",
        "subscribe to",
        "সাবস্ক্রাইব",
        "সাবস্ক্রাইব করুন",
        "সাবস্ক্রাইব করেছেন",
        "সাবস্ক্রাইবড",
        "सदस्यता लें",
        "सब्सक्राइब"
    )

    private val nonOwnerActionWords = setOf(
        "subscribe", "subscribed", "unsubscribe", "join", "share", "like", "dislike",
        "download", "save", "clip", "thanks", "remix", "report", "more", "home",
        "shorts", "subscriptions", "library", "you", "videos", "playlists", "community",
        "about", "live", "podcasts", "store", "membership", "comments", "comment",
        "create", "search", "notifications", "cast", "skip", "ad", "sponsored",
        "সাবস্ক্রাইব", "সাবস্ক্রাইব করুন", "সাবস্ক্রাইব করেছেন", "শেয়ার", "লাইক",
        "ডাউনলোড", "সংরক্ষণ", "মন্তব্য", "হোম", "ভিডিও", "প্লেলিস্ট", "শর্টস",
        "সাবস্ক্রাইব করা", "লাইব্রেরি", "আপনি"
    )

    private val channelProfileTabLabels = setOf(
        "videos", "playlists", "community", "releases", "podcasts", "channels", "about",
        "ভিডিও", "প্লেলিস্ট", "কমিউনিটি", "সম্পর্কে"
    )

    private val goToChannelPrefixes = listOf(
        "go to channel:",
        "go to channel ",
        "visit channel:",
        "visit channel ",
        "uploaded by ",
        "channel:",
        "চ্যানেলে যান:",
        "চ্যানেলে যান ",
        "চ্যানেল:",
        "चैनल पर जाएं:",
        "चैनल:"
    )

    private val subscriberCountRegex = Regex(
        """^(.+?)(?:,\s*|\s+|\s*[•·|]\s*)(\d[\d.,]*\s*[kKmMbBলক্ষকোটি]*\s*(?:subscribers?|সাবস্ক্রাইবার|सदस्य|सब्सक्राइबर).*)$""",
        RegexOption.IGNORE_CASE
    )

    private val bulletMetaRegex = Regex(
        """^([^•·|]{2,48})\s*[•·]\s*(?:\d[\d.,]*\s*[kKmMbB]?\s*(?:views?|watching|subscribers?|ভিউ|সাবস্ক্রাইবার).*)$""",
        RegexOption.IGNORE_CASE
    )

    private val pureSubscriberStatsRegex = Regex(
        """^\d[\d.,]*\s*[kKmMbB]?\s*(?:subscribers?|views?|videos?|সাবস্ক্রাইবার|ভিউ|ভিডিও).*$""",
        RegexOption.IGNORE_CASE
    )

    private val handleRegex = Regex("""@[A-Za-z0-9._-]{2,40}""")
    private val zeroWidthRegex = Regex("""[\u200B-\u200F\u202A-\u202E\uFEFF]""")
    private val nonAlnumUnicodeRegex = Regex("""[^\p{L}\p{N}]+""")
    private val urlPrefixRegex = Regex(
        """^https?://(?:www\.|m\.)?(?:youtube\.com|youtu\.be)/(?:@|c/|channel/|user/)?""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Stateful per-session tracker so loading grace window and mini-player cleanup work across ticks.
     */
    class SessionTracker {
        @Volatile
        private var watchEntryMillis: Long = 0L

        @Volatile
        private var lastBackOutMillis: Long = 0L

        @Volatile
        private var miniPlayerDismissUntilMillis: Long = 0L

        fun reset() {
            watchEntryMillis = 0L
            lastBackOutMillis = 0L
            miniPlayerDismissUntilMillis = 0L
        }

        fun evaluate(
            nodes: List<YouTubeNodeSnapshot>,
            blockShorts: Boolean,
            allowedChannels: Set<String>,
            nowMillis: Long,
            enforceChannelWhitelist: Boolean = true
        ): YouTubeGuardDecision {
            // Reset cleanly if device clock moved backwards
            if (lastBackOutMillis > nowMillis || watchEntryMillis > nowMillis) {
                reset()
            }
            val rawDecision = evaluateSnapshot(
                nodes = nodes,
                blockShorts = blockShorts,
                allowedChannels = allowedChannels,
                enforceChannelWhitelist = enforceChannelWhitelist,
                elapsedInWatchMs = if (watchEntryMillis > 0L) (nowMillis - watchEntryMillis).coerceAtLeast(0L) else 0L,
                expectingMiniPlayerDismiss = nowMillis < miniPlayerDismissUntilMillis
            )

            return when (rawDecision.action) {
                YouTubeGuardAction.ALLOW -> {
                    if (rawDecision.state != YouTubeScreenState.VIDEO_WATCH_PLAYING &&
                        rawDecision.state != YouTubeScreenState.VIDEO_WATCH_LOADING
                    ) {
                        watchEntryMillis = 0L
                    }
                    rawDecision
                }

                YouTubeGuardAction.ALLOW_WAIT_LOADING -> {
                    if (watchEntryMillis == 0L) {
                        watchEntryMillis = nowMillis
                    }
                    val elapsed = (nowMillis - watchEntryMillis).coerceAtLeast(0L)
                    if (elapsed >= CHANNEL_LOAD_GRACE_MS) {
                        if (nowMillis - lastBackOutMillis >= BACK_OUT_COOLDOWN_MS) {
                            lastBackOutMillis = nowMillis
                            miniPlayerDismissUntilMillis = nowMillis + MINI_PLAYER_DISMISS_WINDOW_MS
                            watchEntryMillis = 0L
                            rawDecision.copy(
                                action = YouTubeGuardAction.SILENT_BACK_OUT,
                                reason = rawDecision.reason.ifBlank {
                                    "Could not verify allowed study channel within grace window"
                                }
                            )
                        } else {
                            rawDecision.copy(action = YouTubeGuardAction.ALLOW_WAIT_LOADING)
                        }
                    } else {
                        rawDecision
                    }
                }

                YouTubeGuardAction.SILENT_BACK_OUT -> {
                    if (nowMillis - lastBackOutMillis < BACK_OUT_COOLDOWN_MS) {
                        return rawDecision.copy(
                            action = YouTubeGuardAction.ALLOW_WAIT_LOADING,
                            reason = "Back-out cooldown active"
                        )
                    }
                    lastBackOutMillis = nowMillis
                    miniPlayerDismissUntilMillis = nowMillis + MINI_PLAYER_DISMISS_WINDOW_MS
                    watchEntryMillis = 0L
                    rawDecision
                }

                YouTubeGuardAction.DISMISS_MINI_PLAYER -> {
                    miniPlayerDismissUntilMillis = 0L
                    watchEntryMillis = 0L
                    rawDecision
                }
            }
        }
    }

    /**
     * Stateless evaluation function suitable for direct unit testing.
     */
    fun evaluateSnapshot(
        nodes: List<YouTubeNodeSnapshot>,
        blockShorts: Boolean,
        allowedChannels: Set<String>,
        enforceChannelWhitelist: Boolean = true,
        elapsedInWatchMs: Long = 0L,
        expectingMiniPlayerDismiss: Boolean = false
    ): YouTubeGuardDecision {
        if (nodes.isEmpty()) {
            return YouTubeGuardDecision(
                action = YouTubeGuardAction.ALLOW,
                state = YouTubeScreenState.BROWSING_FEED
            )
        }

        // 1. Search bar typing is ALWAYS allowed so users can search for study channels.
        val isSearchInputActive = nodes.any { node ->
            val id = node.viewId.lowercase(Locale.US)
            (node.isEditable && node.isFocused) ||
                (id.contains("search_edit_text") && (node.isFocused || node.isEditable))
        }
        if (isSearchInputActive) {
            return YouTubeGuardDecision(
                action = YouTubeGuardAction.ALLOW,
                state = YouTubeScreenState.SEARCH_INPUT
            )
        }

        // 2. Detect bottom navigation bar via BOTH resource IDs AND visible primary tab labels
        //    so obfuscated Litho trees on the Home feed are NEVER mistaken for a video watch page.
        val hasBottomNavId = nodes.any { node ->
            val id = node.viewId.lowercase(Locale.US)
            bottomNavViewIdTokens.any { it in id }
        }
        var hasHomeTabLabel = false
        var exclusiveBottomTabCount = 0
        var hasShortsTabLabel = false
        val seenExclusiveTabs = HashSet<String>()

        for (node in nodes) {
            val t = cleanZeroWidth(node.text).trim().lowercase(Locale.US)
            val d = cleanZeroWidth(node.contentDesc).trim().lowercase(Locale.US)
            if (t in primaryHomeTabLabels || d in primaryHomeTabLabels) hasHomeTabLabel = true
            if (t in primaryShortsTabLabels || d in primaryShortsTabLabels) hasShortsTabLabel = true
            val matchExclusive = when {
                t in primaryBottomExclusiveTabLabels -> t
                d in primaryBottomExclusiveTabLabels -> d
                else -> null
            }
            if (matchExclusive != null && seenExclusiveTabs.add(matchExclusive)) {
                exclusiveBottomTabCount++
            }
        }
        val hasBottomNavByLabels = (hasHomeTabLabel && exclusiveBottomTabCount >= 1) ||
            exclusiveBottomTabCount >= 2 ||
            (hasHomeTabLabel && hasShortsTabLabel && exclusiveBottomTabCount >= 1)
        val hasBottomNavBar = hasBottomNavId || hasBottomNavByLabels

        // 3. Detect mini-player close affordance.
        val hasMiniPlayer = nodes.any { node ->
            val id = node.viewId.lowercase(Locale.US)
            val label = "${cleanZeroWidth(node.text)} ${cleanZeroWidth(node.contentDesc)}".lowercase(Locale.US)
            miniPlayerViewIdTokens.any { it in id } ||
                miniPlayerCloseLabels.any { it in label }
        }

        // 4. Inspect Watch-Page evidence vs browsing signals.
        var watchScore = 0
        var hasPlayerControlSignal = false
        var hasCollapsePlayerSignal = false
        var hasWatchMetadataPanel = false
        var hasSubscribeButton = false
        var channelTabHits = 0
        var hasStrongShortsId = false
        var hasAmbientShortsId = false
        val ownerCandidates = LinkedHashSet<String>()

        for (node in nodes) {
            val id = node.viewId.lowercase(Locale.US)
            val text = cleanZeroWidth(node.text).trim()
            val desc = cleanZeroWidth(node.contentDesc).trim()
            val lowerText = text.lowercase(Locale.US)
            val lowerDesc = desc.lowercase(Locale.US)

            if (miniPlayerViewIdTokens.any { it in id } ||
                miniPlayerCloseLabels.any { it in lowerDesc || it in lowerText }
            ) {
                continue
            }

            if (shortsStrongPlayerViewIdTokens.any { it in id }) {
                hasStrongShortsId = true
            }
            if (shortsAmbientViewIdTokens.any { it in id }) {
                hasAmbientShortsId = true
            }

            if (collapsePlayerViewIdTokens.any { it in id } ||
                collapsePlayerLabels.any { it in lowerDesc || it in lowerText }
            ) {
                hasCollapsePlayerSignal = true
                hasPlayerControlSignal = true
                watchScore += 4
            }

            if (watchMetadataViewIdTokens.any { it in id }) {
                hasWatchMetadataPanel = true
                watchScore += 3
            }

            if (watchStrongViewIdTokens.any { it in id }) {
                watchScore += 2
                if (id.contains("player_control") || id.contains("player_collapse") ||
                    id.contains("player_minimize") || id.contains("time_bar") ||
                    id.contains("fullscreen") || id.contains("watch_player")
                ) {
                    hasPlayerControlSignal = true
                }
            }

            if (watchPlayerControlLabels.any { it in lowerDesc || it in lowerText }) {
                watchScore += 2
                hasPlayerControlSignal = true
            }

            if (isSubscribeLabel(lowerText) || isSubscribeLabel(lowerDesc)) {
                hasSubscribeButton = true
            }

            if (lowerText in channelProfileTabLabels || lowerDesc in channelProfileTabLabels) {
                channelTabHits++
            }

            // Tier 1: Dedicated owner/channel resource IDs
            if (ownerViewIdTokens.any { it in id }) {
                extractCleanOwnerCandidate(text)?.let { ownerCandidates.add(it) }
                extractCleanOwnerCandidate(desc)?.let { ownerCandidates.add(it) }
            }

            // Tier 2: Accessibility owner / subscriber-count / bullet-meta patterns
            extractFromAccessibilityLabel(desc)?.let { ownerCandidates.add(it) }
            extractFromAccessibilityLabel(text)?.let { ownerCandidates.add(it) }

            // Tier 3: Nodes structurally adjacent to the Subscribe button
            if (node.isNearSubscribeButton) {
                extractCleanOwnerCandidate(text)?.let { ownerCandidates.add(it) }
                extractCleanOwnerCandidate(desc)?.let { ownerCandidates.add(it) }
            }
        }

        // 5. YouTube Shorts detection (NEVER fire on Home feed Shorts shelves!)
        if (blockShorts) {
            val isFullScreenShortsPlayer = hasStrongShortsId || (hasAmbientShortsId && !hasBottomNavBar)
            if (isFullScreenShortsPlayer) {
                return YouTubeGuardDecision(
                    action = YouTubeGuardAction.SILENT_BACK_OUT,
                    state = YouTubeScreenState.SHORTS_PLAYER,
                    reason = "YouTube Shorts silently closed"
                )
            }
        }

        if (hasSubscribeButton) {
            watchScore += 2
        }

        // Strong browsing penalties: bottom nav bar or channel profile tabs indicate browsing, NOT watching!
        // Inline autoplay previews on the Home feed emit player_control/time_bar WITHOUT collapse button or watch metadata.
        if (hasBottomNavBar && !hasCollapsePlayerSignal && !hasWatchMetadataPanel) {
            watchScore -= 6
        }
        if (channelTabHits >= 2 && !hasCollapsePlayerSignal) {
            watchScore -= 4
        }

        val hasDefinitiveWatchPage = hasCollapsePlayerSignal || hasWatchMetadataPanel
        val isActiveWatchPage = when {
            hasDefinitiveWatchPage && (!hasBottomNavBar || hasCollapsePlayerSignal) -> true
            !hasBottomNavBar && channelTabHits < 2 && (watchScore >= 4 || (hasPlayerControlSignal && hasSubscribeButton)) -> true
            else -> false
        }

        if (!isActiveWatchPage) {
            // If we just backed out of a disallowed video and YouTube minimized it to a docked mini-player,
            // silently dismiss the mini-player instead of pressing Back again (which would exit YouTube).
            if (expectingMiniPlayerDismiss && hasMiniPlayer) {
                return YouTubeGuardDecision(
                    action = YouTubeGuardAction.DISMISS_MINI_PLAYER,
                    state = YouTubeScreenState.BROWSING_FEED,
                    reason = "Dismissed collapsed mini-player",
                    watchEvidenceScore = watchScore
                )
            }
            return YouTubeGuardDecision(
                action = YouTubeGuardAction.ALLOW,
                state = YouTubeScreenState.BROWSING_FEED,
                watchEvidenceScore = watchScore
            )
        }

        if (!enforceChannelWhitelist) {
            return YouTubeGuardDecision(
                action = YouTubeGuardAction.ALLOW,
                state = YouTubeScreenState.VIDEO_WATCH_PLAYING,
                detectedOwnerCandidates = ownerCandidates.toList(),
                watchEvidenceScore = watchScore
            )
        }

        // 6. Match extracted owner candidates against user's allowed study channels.
        val compiledAllowed = compileAllowedChannels(allowedChannels)
        if (compiledAllowed.isEmpty()) {
            return YouTubeGuardDecision(
                action = YouTubeGuardAction.SILENT_BACK_OUT,
                state = YouTubeScreenState.VIDEO_WATCH_PLAYING,
                detectedOwnerCandidates = ownerCandidates.toList(),
                reason = "No study channels whitelisted",
                watchEvidenceScore = watchScore
            )
        }

        val candidatesList = ownerCandidates.toList()
        if (candidatesList.isEmpty()) {
            // Only kick out on missing channel metadata if we have DEFINITIVE full-screen watch evidence;
            // otherwise stay safe and ALLOW so users are never trapped or kicked off allowed study channels.
            if (!hasDefinitiveWatchPage) {
                return YouTubeGuardDecision(
                    action = YouTubeGuardAction.ALLOW,
                    state = YouTubeScreenState.BROWSING_FEED,
                    reason = "Ambiguous preview ignored to protect browsing",
                    watchEvidenceScore = watchScore
                )
            }
            return if (elapsedInWatchMs >= CHANNEL_LOAD_GRACE_MS) {
                YouTubeGuardDecision(
                    action = YouTubeGuardAction.SILENT_BACK_OUT,
                    state = YouTubeScreenState.VIDEO_WATCH_LOADING,
                    reason = "Channel could not be verified after loading grace period",
                    watchEvidenceScore = watchScore
                )
            } else {
                YouTubeGuardDecision(
                    action = YouTubeGuardAction.ALLOW_WAIT_LOADING,
                    state = YouTubeScreenState.VIDEO_WATCH_LOADING,
                    reason = "Waiting for video channel metadata",
                    watchEvidenceScore = watchScore
                )
            }
        }

        for (candidate in candidatesList) {
            val matched = findMatchingChannel(candidate, compiledAllowed)
            if (matched != null) {
                return YouTubeGuardDecision(
                    action = YouTubeGuardAction.ALLOW,
                    state = YouTubeScreenState.VIDEO_WATCH_PLAYING,
                    matchedChannel = matched,
                    detectedOwnerCandidates = candidatesList,
                    reason = "Allowed study channel: $matched",
                    watchEvidenceScore = watchScore
                )
            }
        }

        return YouTubeGuardDecision(
            action = YouTubeGuardAction.SILENT_BACK_OUT,
            state = YouTubeScreenState.VIDEO_WATCH_PLAYING,
            detectedOwnerCandidates = candidatesList,
            reason = "Channel not in Study whitelist (${candidatesList.first()})",
            watchEvidenceScore = watchScore
        )
    }

    /**
     * Normalizes a user-entered channel name, @handle, or YouTube URL for clean storage & matching.
     * Safely strips verification badges, "(Official)" suffixes, and avoids treating video watch URLs as channel names.
     */
    fun normalizeChannelInput(raw: String): String {
        val trimmed = cleanZeroWidth(raw).trim()
        if (trimmed.isEmpty()) return ""
        val lowerTrim = trimmed.lowercase(Locale.US)
        if (lowerTrim.contains("youtube.com/watch") || lowerTrim.contains("youtube.com/shorts")) {
            return ""
        }
        val withoutUrl = trimmed.replace(urlPrefixRegex, "")
            .substringBefore("?")
            .substringBefore("/")
            .trim()
        val strippedBadges = withoutUrl
            .removePrefix("@")
            .replace(Regex("""[✓✔☑️]+"""), "")
            .replace(Regex("""(?i)[,•·|\-–]\s*(?:verified|official artist channel|official channel|ভেরিফায়েড|যাচাইকৃত)\s*$"""), "")
            .replace(Regex("""(?i)\s*\((?:verified|official)\)\s*$"""), "")
            .trim()
        return strippedBadges
    }

    /**
     * Instant rule tester used by YouTubeStudyScreen so users can verify whether any
     * channel name or @handle will be allowed before opening YouTube.
     */
    fun testChannelAllowed(candidate: String, allowedChannels: Set<String>): String? {
        val compiled = compileAllowedChannels(allowedChannels)
        if (compiled.isEmpty()) return null
        return findMatchingChannel(candidate, compiled)
    }

    fun isMiniPlayerCloseNode(viewId: String, text: String, contentDesc: String): Boolean {
        val id = viewId.lowercase(Locale.US)
        val label = "${cleanZeroWidth(text).trim()} ${cleanZeroWidth(contentDesc).trim()}".lowercase(Locale.US)
        return miniPlayerCloseLabels.any { it in label } ||
            (id.contains("mini") && (id.contains("close") || id.contains("dismiss")))
    }

    fun isSubscribeButtonNode(text: String, contentDesc: String): Boolean {
        return isSubscribeLabel(cleanZeroWidth(text).trim().lowercase(Locale.US)) ||
            isSubscribeLabel(cleanZeroWidth(contentDesc).trim().lowercase(Locale.US))
    }

    private fun cleanZeroWidth(input: String): String = input.replace(zeroWidthRegex, "")

    private fun isSubscribeLabel(lower: String): Boolean {
        if (lower.isEmpty() || lower.length > 48) return false
        return subscribeLabels.any { label ->
            lower == label || lower.startsWith("$label ") || lower.startsWith("$label,")
        }
    }

    private data class CompiledChannel(
        val original: String,
        val compact: String,
        val words: List<String>
    )

    private fun compileAllowedChannels(allowedChannels: Set<String>): List<CompiledChannel> {
        return allowedChannels.mapNotNull { raw ->
            val cleaned = normalizeChannelInput(raw).lowercase(Locale.US)
            if (cleaned.length < 2) return@mapNotNull null
            val compact = cleaned.replace(nonAlnumUnicodeRegex, "")
            val words = cleaned.split(nonAlnumUnicodeRegex).filter { it.isNotEmpty() }
            if (compact.length < 2 || words.isEmpty()) null else CompiledChannel(raw, compact, words)
        }
    }

    private fun findMatchingChannel(candidate: String, compiled: List<CompiledChannel>): String? {
        val normCandidate = normalizeChannelInput(candidate).lowercase(Locale.US)
        if (normCandidate.length < 2) return null
        val candCompact = normCandidate.replace(nonAlnumUnicodeRegex, "")
        val candWords = normCandidate.split(nonAlnumUnicodeRegex).filter { it.isNotEmpty() }
        if (candCompact.length < 2 || candWords.isEmpty()) return null

        for (entry in compiled) {
            // Exact or compact alphanumeric match (handles "@3Blue1Brown" == "3Blue1Brown", "10minuteschool" == "10 Minute School").
            if (entry.compact.length >= 3 && candCompact == entry.compact) {
                return entry.original
            }
            // Safe full word-sequence boundary match (prevents "ai" matching "entertainment").
            if (entry.words.size <= candWords.size && containsWordSequence(candWords, entry.words)) {
                return entry.original
            }
            // Reverse check when YouTube displays the short exact channel name and user stored a longer suffix like "Khan Academy Official".
            if (candWords.size >= 2 && candWords.size < entry.words.size && containsWordSequence(entry.words, candWords)) {
                return entry.original
            }
        }
        return null
    }

    private fun containsWordSequence(haystack: List<String>, needle: List<String>): Boolean {
        if (needle.isEmpty() || needle.size > haystack.size) return false
        for (i in 0..(haystack.size - needle.size)) {
            var matched = true
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) {
                    matched = false
                    break
                }
            }
            if (matched) return true
        }
        return false
    }

    private fun extractFromAccessibilityLabel(raw: String): String? {
        val trimmed = cleanZeroWidth(raw).trim()
        if (trimmed.isEmpty() || trimmed.length > 96) return null
        val lower = trimmed.lowercase(Locale.US)

        for (prefix in goToChannelPrefixes) {
            if (lower.startsWith(prefix)) {
                val extracted = trimmed.substring(prefix.length)
                    .substringBefore(",")
                    .substringBefore(".")
                    .trim()
                return extractCleanOwnerCandidate(extracted)
            }
        }

        subscriberCountRegex.matchEntire(trimmed)?.let { match ->
            val name = match.groupValues[1].trim()
            return extractCleanOwnerCandidate(name)
        }

        bulletMetaRegex.matchEntire(trimmed)?.let { match ->
            val name = match.groupValues[1].trim()
            return extractCleanOwnerCandidate(name)
        }

        // Direct @handle token in short owner label (skip comments/long descriptions).
        if (trimmed.length <= 42 && !lower.contains("comment") && !lower.contains("replied")) {
            handleRegex.find(trimmed)?.value?.let { handle ->
                return handle
            }
        }

        return null
    }

    private fun extractCleanOwnerCandidate(raw: String): String? {
        val trimmed = cleanZeroWidth(raw).trim()
        if (trimmed.length < 2 || trimmed.length > 64) return null
        val lower = trimmed.lowercase(Locale.US)
        if (lower in nonOwnerActionWords) return null
        if (isSubscribeLabel(lower)) return null
        if (pureSubscriberStatsRegex.matches(trimmed)) return null
        // Skip timestamps / durations like "12:34" or "3 days ago"
        if (lower.all { it.isDigit() || it == ':' || it == '.' || it == ',' || it.isWhitespace() }) return null
        if (lower.endsWith(" ago") || lower.endsWith(" আগে")) return null
        return trimmed
    }
}
