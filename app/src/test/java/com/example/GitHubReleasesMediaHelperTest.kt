package com.example

import com.example.data.remote.GitHubReleasesMediaHelper
import com.example.data.remote.GitHubReleasesMediaHelper.AssetKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GitHubReleasesMediaHelperTest {

    @Test
    fun classifiesAllowedMediaAndBlocksExecutables() {
        assertEquals(AssetKind.IMAGE, GitHubReleasesMediaHelper.classifyAssetKind("poster_01.webp"))
        assertEquals(AssetKind.IMAGE, GitHubReleasesMediaHelper.classifyAssetKind("https://github.com/u/r/releases/download/v1/banner.jpg?raw=1"))
        assertEquals(AssetKind.AUDIO, GitHubReleasesMediaHelper.classifyAssetKind("dawn_reminder.mp3"))
        assertEquals(AssetKind.VIDEO, GitHubReleasesMediaHelper.classifyAssetKind("focus_clip.mp4"))
        assertEquals(AssetKind.FEED_JSON, GitHubReleasesMediaHelper.classifyAssetKind("motivations.json"))
        assertEquals(AssetKind.UNSUPPORTED, GitHubReleasesMediaHelper.classifyAssetKind("SOLDIER.apk"))
        assertEquals(AssetKind.UNSUPPORTED, GitHubReleasesMediaHelper.classifyAssetKind("payload.dex"))
        assertEquals(AssetKind.UNSUPPORTED, GitHubReleasesMediaHelper.classifyAssetKind("script.sh"))
    }

    @Test
    fun detectsGitHubHostedMediaUrlsSafely() {
        assertTrue(
            GitHubReleasesMediaHelper.isGitHubHostedMediaUrl(
                "https://github.com/captaineamin/Attar-Prohori-/releases/download/motivation-v1/hope.mp3"
            )
        )
        assertTrue(
            GitHubReleasesMediaHelper.isGitHubHostedMediaUrl(
                "https://objects.githubusercontent.com/github-production-release-asset-123/poster.png"
            )
        )
        assertFalse(
            GitHubReleasesMediaHelper.isGitHubHostedMediaUrl(
                "http://github.com/captaineamin/Attar-Prohori-/releases/download/v1/hope.mp3"
            )
        )
        assertFalse(
            GitHubReleasesMediaHelper.isGitHubHostedMediaUrl(
                "https://github.com/captaineamin/Attar-Prohori-/releases/download/v1/SOLDIER.apk"
            )
        )
        assertFalse(
            GitHubReleasesMediaHelper.isGitHubHostedMediaUrl("https://evil.example.com/hope.mp3")
        )
    }

    @Test
    fun buildsReleaseAssetUrlAndRejectsPathTraversalOrExecutables() {
        val url = GitHubReleasesMediaHelper.buildReleaseAssetUrl(
            owner = "captaineamin",
            repo = "Attar-Prohori-",
            tag = "motivation-v1",
            fileName = "Morning Hope.mp3"
        )
        assertNotNull(url)
        assertEquals(
            "https://github.com/captaineamin/Attar-Prohori-/releases/download/motivation-v1/Morning%20Hope.mp3",
            url
        )
        assertNull(
            GitHubReleasesMediaHelper.buildReleaseAssetUrl("captaineamin", "Attar-Prohori-", "v1", "../secret.mp3")
        )
        assertNull(
            GitHubReleasesMediaHelper.buildReleaseAssetUrl("captaineamin", "Attar-Prohori-", "v1", "app.apk")
        )
    }

    @Test
    fun parsesReleaseAssetsJsonAndSkipsExecutables() {
        val sampleJson = """
            {
              "tag_name": "motivation-v1",
              "name": "Motivation Pack 1",
              "assets": [
                {
                  "name": "stay_strong.mp3",
                  "browser_download_url": "https://github.com/captaineamin/Attar-Prohori-/releases/download/motivation-v1/stay_strong.mp3",
                  "size": 204800,
                  "content_type": "audio/mpeg"
                },
                {
                  "name": "hero.jpg",
                  "browser_download_url": "https://github.com/captaineamin/Attar-Prohori-/releases/download/motivation-v1/hero.jpg",
                  "size": 102400,
                  "content_type": "image/jpeg"
                },
                {
                  "name": "SOLDIER.apk",
                  "browser_download_url": "https://github.com/captaineamin/Attar-Prohori-/releases/download/motivation-v1/SOLDIER.apk",
                  "size": 45000000,
                  "content_type": "application/vnd.android.package-archive"
                }
              ]
            }
        """.trimIndent()

        val result = GitHubReleasesMediaHelper.parseReleaseAssetsJson(sampleJson).getOrThrow()
        assertEquals("motivation-v1", result.tagName)
        assertEquals(2, result.assets.size)
        assertEquals(1, result.skippedExecutableCount)
        assertEquals(AssetKind.AUDIO, result.assets[0].kind)
        assertEquals("200 KB", result.assets[0].sizeLabel)
        assertEquals(AssetKind.IMAGE, result.assets[1].kind)
    }

    @Test
    fun parsesMotivationFeedJsonAndSanitizesUnsafeUrls() {
        val feedJson = """
            {
              "motivations": [
                {
                  "id": "m1",
                  "title": "Keep Going",
                  "message": "Small daily discipline beats occasional bursts.",
                  "imageUrl": "https://github.com/captaineamin/Attar-Prohori-/releases/download/motivation-v1/bg.png",
                  "audioUrl": "http://insecure.example.com/clip.mp3",
                  "videoUrl": "https://github.com/captaineamin/Attar-Prohori-/releases/download/motivation-v1/bad.apk"
                }
              ]
            }
        """.trimIndent()

        val docs = GitHubReleasesMediaHelper.parseMotivationFeedJson(feedJson)
        assertEquals(1, docs.size)
        assertEquals("https://github.com/captaineamin/Attar-Prohori-/releases/download/motivation-v1/bg.png", docs[0].imageUrl)
        assertEquals("", docs[0].audioUrl)
        assertEquals("", docs[0].videoUrl)
    }
}
