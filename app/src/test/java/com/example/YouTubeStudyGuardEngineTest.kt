package com.example

import com.example.engine.YouTubeChannelSearchService
import com.example.engine.YouTubeGuardAction
import com.example.engine.YouTubeNodeSnapshot
import com.example.engine.YouTubeScreenState
import com.example.engine.YouTubeStudyGuardEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeStudyGuardEngineTest {

    @Test
    fun homeFeedWithPersistentWatchWhileContainers_isAllowed() {
        val nodes = listOf(
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/watch_while_time_bar_view"),
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/player_fragment_container"),
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/pivot_bar"),
            YouTubeNodeSnapshot(text = "Home", contentDesc = "Home"),
            YouTubeNodeSnapshot(text = "Subscriptions", contentDesc = "Subscriptions"),
            YouTubeNodeSnapshot(text = "Funny Prank Compilation 2026"),
            YouTubeNodeSnapshot(text = "Random Gaming Channel")
        )
        val decision = YouTubeStudyGuardEngine.evaluateSnapshot(
            nodes = nodes,
            blockShorts = true,
            allowedChannels = setOf("Khan Academy")
        )
        assertEquals(YouTubeGuardAction.ALLOW, decision.action)
        assertEquals(YouTubeScreenState.BROWSING_FEED, decision.state)
    }

    @Test
    fun channelProfilePageWithSubscribeAndTabs_isAllowedToBrowse() {
        val nodes = listOf(
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/pivot_bar"),
            YouTubeNodeSnapshot(text = "Some Entertainment Channel"),
            YouTubeNodeSnapshot(text = "Subscribe", contentDesc = "Subscribe to Some Entertainment Channel"),
            YouTubeNodeSnapshot(text = "Videos"),
            YouTubeNodeSnapshot(text = "Shorts"),
            YouTubeNodeSnapshot(text = "Playlists")
        )
        val decision = YouTubeStudyGuardEngine.evaluateSnapshot(
            nodes = nodes,
            blockShorts = true,
            allowedChannels = setOf("Khan Academy")
        )
        assertEquals(YouTubeGuardAction.ALLOW, decision.action)
        assertEquals(YouTubeScreenState.BROWSING_FEED, decision.state)
    }

    @Test
    fun searchInputActive_isAlwaysAllowed() {
        val nodes = listOf(
            YouTubeNodeSnapshot(
                viewId = "com.google.android.youtube:id/search_edit_text",
                text = "10 minute school",
                isEditable = true,
                isFocused = true
            ),
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/reel_recycler")
        )
        val decision = YouTubeStudyGuardEngine.evaluateSnapshot(
            nodes = nodes,
            blockShorts = true,
            allowedChannels = emptySet()
        )
        assertEquals(YouTubeGuardAction.ALLOW, decision.action)
        assertEquals(YouTubeScreenState.SEARCH_INPUT, decision.state)
    }

    @Test
    fun shortsPlayer_triggersSilentBackOutWhenBlocked() {
        val nodes = listOf(
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/reel_player_page_container"),
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/reel_progress_bar")
        )
        val blocked = YouTubeStudyGuardEngine.evaluateSnapshot(
            nodes = nodes,
            blockShorts = true,
            allowedChannels = setOf("Khan Academy")
        )
        assertEquals(YouTubeGuardAction.SILENT_BACK_OUT, blocked.action)
        assertEquals(YouTubeScreenState.SHORTS_PLAYER, blocked.state)

        val allowedWhenDisabled = YouTubeStudyGuardEngine.evaluateSnapshot(
            nodes = nodes,
            blockShorts = false,
            allowedChannels = setOf("Khan Academy")
        )
        assertEquals(YouTubeGuardAction.ALLOW, allowedWhenDisabled.action)
    }

    @Test
    fun videoWatchLoading_waitsDuringGraceWindowThenSilentlyBacksOut() {
        val tracker = YouTubeStudyGuardEngine.SessionTracker()
        val loadingNodes = listOf(
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/player_collapse_button", contentDesc = "Minimize player"),
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/watch_metadata")
        )

        val atZero = tracker.evaluate(loadingNodes, blockShorts = true, allowedChannels = setOf("Khan Academy"), nowMillis = 10_000L)
        assertEquals(YouTubeGuardAction.ALLOW_WAIT_LOADING, atZero.action)
        assertEquals(YouTubeScreenState.VIDEO_WATCH_LOADING, atZero.state)

        val atOneSec = tracker.evaluate(loadingNodes, blockShorts = true, allowedChannels = setOf("Khan Academy"), nowMillis = 11_000L)
        assertEquals(YouTubeGuardAction.ALLOW_WAIT_LOADING, atOneSec.action)

        val afterGrace = tracker.evaluate(loadingNodes, blockShorts = true, allowedChannels = setOf("Khan Academy"), nowMillis = 12_700L)
        assertEquals(YouTubeGuardAction.SILENT_BACK_OUT, afterGrace.action)
    }

    @Test
    fun allowedChannel_matchedViaAllThreeTiers() {
        val allowed = setOf("10 Minute School", "@3Blue1Brown", "Khan Academy")

        // Tier 1: dedicated channel_name viewId
        val tier1 = YouTubeStudyGuardEngine.evaluateSnapshot(
            nodes = listOf(
                YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/watch_metadata"),
                YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/channel_name", text = "Khan Academy")
            ),
            blockShorts = true,
            allowedChannels = allowed
        )
        assertEquals(YouTubeGuardAction.ALLOW, tier1.action)
        assertEquals("Khan Academy", tier1.matchedChannel)

        // Tier 2: accessibility label ("Go to channel:" & subscriber count)
        val tier2a = YouTubeStudyGuardEngine.evaluateSnapshot(
            nodes = listOf(
                YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/player_collapse_button", contentDesc = "Minimize player"),
                YouTubeNodeSnapshot(contentDesc = "Go to channel: 10 Minute School")
            ),
            blockShorts = true,
            allowedChannels = allowed
        )
        assertEquals(YouTubeGuardAction.ALLOW, tier2a.action)

        val tier2b = YouTubeStudyGuardEngine.evaluateSnapshot(
            nodes = listOf(
                YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/player_collapse_button", contentDesc = "Minimize player"),
                YouTubeNodeSnapshot(contentDesc = "3Blue1Brown, 6.4M subscribers")
            ),
            blockShorts = true,
            allowedChannels = allowed
        )
        assertEquals(YouTubeGuardAction.ALLOW, tier2b.action)

        // Tier 3: node structurally adjacent to Subscribe button (Bengali supported)
        val tier3 = YouTubeStudyGuardEngine.evaluateSnapshot(
            nodes = listOf(
                YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/player_collapse_button", contentDesc = "প্লেয়ার ছোট করুন"),
                YouTubeNodeSnapshot(text = "সাবস্ক্রাইব", contentDesc = "সাবস্ক্রাইব করুন"),
                YouTubeNodeSnapshot(text = "10minuteschool", isNearSubscribeButton = true)
            ),
            blockShorts = true,
            allowedChannels = allowed
        )
        assertEquals(YouTubeGuardAction.ALLOW, tier3.action)
    }

    @Test
    fun disallowedVideo_notSpoofedByAllowedChannelInSuggestedFeed() {
        val nodes = listOf(
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/watch_metadata"),
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/player_collapse_button", contentDesc = "Minimize player"),
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/channel_name", text = "Viral Comedy Central"),
            YouTubeNodeSnapshot(text = "Subscribe"),
            // Suggested feed card lower on the screen mentions Khan Academy!
            YouTubeNodeSnapshot(text = "Khan Academy - Linear Algebra Lecture 1")
        )
        val decision = YouTubeStudyGuardEngine.evaluateSnapshot(
            nodes = nodes,
            blockShorts = true,
            allowedChannels = setOf("Khan Academy")
        )
        assertEquals(YouTubeGuardAction.SILENT_BACK_OUT, decision.action)
        assertEquals(YouTubeScreenState.VIDEO_WATCH_PLAYING, decision.state)
    }

    @Test
    fun shortToken_doesNotFalseMatchInsideLongerWord() {
        val nodes = listOf(
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/watch_metadata"),
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/channel_name", text = "Entertainment Daily")
        )
        val decision = YouTubeStudyGuardEngine.evaluateSnapshot(
            nodes = nodes,
            blockShorts = true,
            allowedChannels = setOf("ai")
        )
        assertEquals(YouTubeGuardAction.SILENT_BACK_OUT, decision.action)
    }

    @Test
    fun afterSilentBackOut_dockedMiniPlayerTriggersDismissInsteadOfSecondBack() {
        val tracker = YouTubeStudyGuardEngine.SessionTracker()
        val disallowedVideo = listOf(
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/watch_metadata"),
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/channel_name", text = "Gaming Shorts Live")
        )
        val first = tracker.evaluate(disallowedVideo, blockShorts = true, allowedChannels = setOf("Khan Academy"), nowMillis = 20_000L)
        assertEquals(YouTubeGuardAction.SILENT_BACK_OUT, first.action)

        val homeWithMiniPlayer = listOf(
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/pivot_bar"),
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/floaty_bar_controls_view"),
            YouTubeNodeSnapshot(contentDesc = "Close miniplayer")
        )
        val second = tracker.evaluate(homeWithMiniPlayer, blockShorts = true, allowedChannels = setOf("Khan Academy"), nowMillis = 20_500L)
        assertEquals(YouTubeGuardAction.DISMISS_MINI_PLAYER, second.action)

        // Once dismissed, normal browsing is immediately allowed again
        val homeClean = listOf(
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/pivot_bar"),
            YouTubeNodeSnapshot(contentDesc = "Home")
        )
        val third = tracker.evaluate(homeClean, blockShorts = true, allowedChannels = setOf("Khan Academy"), nowMillis = 21_000L)
        assertEquals(YouTubeGuardAction.ALLOW, third.action)
    }

    @Test
    fun youtubeChannelSearchParser_handlesSimpleTextRunsSubscribersAndUnicode() {
        val sampleHtml = """
            "channelRenderer":{"title":{"simpleText":"10 Minute School"},"canonicalBaseUrl":"/@10MinuteSchoolMain","subscriberCountText":{"simpleText":"4.2M subscribers"}},
            "channelRenderer":{"title":{"runs":[{"text":"3Blue1Brown"}]},"canonicalBaseUrl":"/@3blue1brown","subscriberCountText":{"simpleText":"6.4M subscribers"}},
            "channelRenderer":{"title":{"simpleText":"\u09B6\u09BF\u0995\u09CD\u09B7\u09BE \u0993 \u09AC\u09BF\u099C\u09CD\u099E\u09BE\u09A8"},"canonicalBaseUrl":"/@shikhabiggan","videoCountText":{"simpleText":"120 videos"}}
        """.trimIndent()

        val parsed = YouTubeChannelSearchService.parseYouTubeHtmlChannels(sampleHtml)
        assertEquals(3, parsed.size)
        assertEquals("10 Minute School", parsed[0].title)
        assertEquals("@10MinuteSchoolMain", parsed[0].handleOrToken)
        assertEquals("4.2M subscribers", parsed[0].subscriberCount)
        assertEquals("3Blue1Brown", parsed[1].title)
        assertEquals("@3blue1brown", parsed[1].handleOrToken)
        assertEquals("শিক্ষা ও বিজ্ঞান", parsed[2].title)
        assertFalse(parsed[0].isOfflineFallback)

        val pipedJson = """{"items":[{"url":"/channel/@mitocw","type":"channel","name":"MIT OpenCourseWare","subscribers":5200000}]}"""
        val pipedParsed = YouTubeChannelSearchService.parsePipedChannelsJson(pipedJson)
        assertEquals(1, pipedParsed.size)
        assertEquals("MIT OpenCourseWare", pipedParsed[0].title)
        assertEquals("@mitocw", pipedParsed[0].handleOrToken)
        assertTrue(pipedParsed[0].subscriberCount.contains("5.2M"))
    }

    @Test
    fun homeFeedInlineAutoplay_withObfuscatedPivotBar_isAllowed() {
        val nodes = listOf(
            YouTubeNodeSnapshot(text = "Home", contentDesc = "Home"),
            YouTubeNodeSnapshot(text = "Shorts", contentDesc = "Shorts"),
            YouTubeNodeSnapshot(text = "Subscriptions", contentDesc = "Subscriptions"),
            YouTubeNodeSnapshot(text = "You", contentDesc = "You"),
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/player_control_play_pause", contentDesc = "Pause video"),
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/time_bar_current_time", text = "0:12"),
            YouTubeNodeSnapshot(text = "Random Cooking Video")
        )
        val decision = YouTubeStudyGuardEngine.evaluateSnapshot(
            nodes = nodes,
            blockShorts = true,
            allowedChannels = setOf("Khan Academy")
        )
        assertEquals(YouTubeGuardAction.ALLOW, decision.action)
        assertEquals(YouTubeScreenState.BROWSING_FEED, decision.state)
    }

    @Test
    fun homeFeedShortsShelf_withBengaliBottomTabs_isAllowed() {
        val nodes = listOf(
            YouTubeNodeSnapshot(text = "হোম", contentDesc = "হোম"),
            YouTubeNodeSnapshot(text = "শর্টস", contentDesc = "শর্টস"),
            YouTubeNodeSnapshot(text = "সাবস্ক্রিপশন", contentDesc = "সাবস্ক্রিপশন"),
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/reel_recycler"),
            YouTubeNodeSnapshot(text = "Popular Shorts")
        )
        val decision = YouTubeStudyGuardEngine.evaluateSnapshot(
            nodes = nodes,
            blockShorts = true,
            allowedChannels = setOf("10 Minute School")
        )
        assertEquals(YouTubeGuardAction.ALLOW, decision.action)
        assertEquals(YouTubeScreenState.BROWSING_FEED, decision.state)
    }

    @Test
    fun fullScreenShortsPlayer_withoutBottomTabs_silentlyBacksOut() {
        val nodes = listOf(
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/reel_recycler"),
            YouTubeNodeSnapshot(text = "Funny dance")
        )
        val decision = YouTubeStudyGuardEngine.evaluateSnapshot(
            nodes = nodes,
            blockShorts = true,
            allowedChannels = setOf("10 Minute School")
        )
        assertEquals(YouTubeGuardAction.SILENT_BACK_OUT, decision.action)
        assertEquals(YouTubeScreenState.SHORTS_PLAYER, decision.state)
    }

    @Test
    fun allowedChannel_withBulletViewsMetadata_andZeroWidthChars_isAllowed() {
        val nodes = listOf(
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/player_collapse_button", contentDesc = "Minimize player"),
            YouTubeNodeSnapshot(contentDesc = "10\u200B Minute School • 2.4M views")
        )
        val decision = YouTubeStudyGuardEngine.evaluateSnapshot(
            nodes = nodes,
            blockShorts = true,
            allowedChannels = setOf("10 Minute School")
        )
        assertEquals(YouTubeGuardAction.ALLOW, decision.action)
        assertEquals(YouTubeScreenState.VIDEO_WATCH_PLAYING, decision.state)
    }

    @Test
    fun ambiguousPreviewWithoutCollapseOrMetadata_doesNotKickOut() {
        val nodes = listOf(
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/time_bar_current_time", text = "0:05"),
            YouTubeNodeSnapshot(text = "Random title preview")
        )
        val decision = YouTubeStudyGuardEngine.evaluateSnapshot(
            nodes = nodes,
            blockShorts = true,
            allowedChannels = setOf("Khan Academy"),
            elapsedInWatchMs = 5000L
        )
        assertEquals(YouTubeGuardAction.ALLOW, decision.action)
    }
}
