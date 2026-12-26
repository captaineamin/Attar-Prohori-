package com.attarprohori.shared

/**
 * Pure Kotlin Multiplatform website category blocklist catalog shared across
 * Android, iOS, Windows, macOS, and Linux.
 */
data class WebsiteCategorySpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val domains: List<String>
)

object WebsiteCategoryCatalog {

    val ALL_CATEGORIES: List<WebsiteCategorySpec> = listOf(
        WebsiteCategorySpec(
            id = "social",
            title = "Social",
            subtitle = "Social media platforms",
            domains = listOf(
                "tiktok.com", "instagram.com", "twitter.com", "x.com",
                "reddit.com", "pinterest.com", "tumblr.com", "snapchat.com", "threads.net"
            )
        ),
        WebsiteCategorySpec(
            id = "meta",
            title = "Meta",
            subtitle = "Facebook, Instagram, Threads & Messenger",
            domains = listOf(
                "facebook.com", "fb.com", "fb.watch", "m.facebook.com",
                "instagram.com", "messenger.com", "threads.net", "meta.com"
            )
        ),
        WebsiteCategorySpec(
            id = "messaging",
            title = "Messaging",
            subtitle = "Chat & community apps on the web",
            domains = listOf(
                "web.whatsapp.com", "discord.com", "discordapp.com",
                "web.telegram.org", "t.me", "messenger.com", "web.snapchat.com"
            )
        ),
        WebsiteCategorySpec(
            id = "search_engines",
            title = "Search Engines",
            subtitle = "Unfiltered web search portals",
            domains = listOf(
                "google.com", "bing.com", "yahoo.com", "duckduckgo.com",
                "search.brave.com", "yandex.com", "baidu.com"
            )
        ),
        WebsiteCategorySpec(
            id = "news",
            title = "News",
            subtitle = "Breaking news & viral feed sites",
            domains = listOf(
                "bbc.com", "cnn.com", "nytimes.com", "theguardian.com",
                "prothomalo.com", "bdnews24.com", "foxnews.com", "aljazeera.com"
            )
        )
    )

    fun expandDomainsForCategories(selectedCategoryIds: Set<String>): Set<String> {
        if (selectedCategoryIds.isEmpty()) return emptySet()
        val normalized = selectedCategoryIds.map { it.trim().lowercase() }.toSet()
        val out = LinkedHashSet<String>()
        ALL_CATEGORIES.forEach { cat ->
            if (cat.id in normalized) {
                out.addAll(cat.domains)
            }
        }
        return out
    }

    fun categoryForId(id: String): WebsiteCategorySpec? {
        return ALL_CATEGORIES.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) }
    }
}
