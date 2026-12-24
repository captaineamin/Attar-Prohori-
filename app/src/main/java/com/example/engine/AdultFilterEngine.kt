package com.example.engine

import java.util.concurrent.ConcurrentHashMap

object AdultFilterEngine {

    val supportedBrowsers: Set<String> = setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.chrome.canary",
        "com.sec.android.app.sbrowser",
        "org.mozilla.firefox",
        "org.mozilla.fenix",
        "org.mozilla.focus",
        "com.microsoft.emmx",
        "com.brave.browser",
        "com.opera.browser",
        "com.opera.gx",
        "com.opera.touch",
        "com.opera.mini.native",
        "com.UCMobile.intl",
        "com.uc.browser.en",
        "com.duckduckgo.mobile.android",
        "com.kiwibrowser.browser",
        "com.vivaldi.browser",
        "mark.via.gp",
        "com.mi.globalbrowser",
        "com.android.browser",
        "com.heytap.browser",
        "com.coloros.browser",
        "com.vivo.browser",
        "com.transsion.phoenix",
        "com.cloudmosa.puffinFree",
        "com.ecosia.android",
        "com.yandex.browser",
        "com.google.android.googlequicksearchbox",
        "org.torproject.torbrowser"
    )

    val socialAndYouTubeApps: Set<String> = setOf(
        "com.facebook.katana",
        "com.facebook.lite",
        "com.instagram.android",
        "com.instagram.lite",
        "com.instagram.barcelona",
        "com.zhiliaoapp.musically",
        "com.zhiliaoapp.musically.go",
        "com.ss.android.ugc.trill",
        "com.google.android.youtube",
        "com.google.android.apps.youtube.kids",
        "app.revanced.android.youtube",
        "com.vanced.android.youtube",
        "com.reddit.frontpage",
        "com.twitter.android",
        "com.twitter.android.lite",
        "com.snapchat.android",
        "com.pinterest",
        "com.discord",
        "video.like",
        "com.kwai.video"
    )

    val monitoredSocialApps: Set<String> = socialAndYouTubeApps

    val localVideoAndFileManagerApps: Set<String> = setOf(
        "com.android.documentsui",
        "com.google.android.documentsui",
        "com.google.android.apps.nbu.files",
        "com.mi.android.globalFileexplorer",
        "com.android.fileexplorer",
        "com.sec.android.app.myfiles",
        "com.coloros.filemanager",
        "com.oneplus.filemanager",
        "com.vivo.filemanager",
        "com.transsion.filemanager",
        "ru.zdevs.zarchiver",
        "ru.zdevs.zarchiver.pro",
        "pl.solidexplorer2",
        "com.estrongs.android.pop",
        "nextapp.fx",
        "com.alphainventor.filemanager",
        "com.cxinventor.file.explorer",
        "com.lonelycatgames.Xplore",
        "bin.mt.plus",
        "com.mxtech.videoplayer.ad",
        "com.mxtech.videoplayer.pro",
        "org.videolan.vlc",
        "com.miui.videoplayer",
        "com.miui.video",
        "com.samsung.android.video",
        "com.google.android.videos",
        "com.miui.gallery",
        "com.google.android.apps.photos",
        "com.sec.android.gallery3d",
        "com.simplemobiletools.gallery.pro",
        "com.playit.videoplayer"
    )

    val defaultCommunicationPackages: Set<String> = setOf(
        "com.android.dialer",
        "com.google.android.dialer",
        "com.samsung.android.dialer",
        "com.miui.dialer",
        "com.android.contacts",
        "com.google.android.contacts",
        "com.miui.contacts",
        "com.samsung.android.app.contacts",
        "com.android.incallui",
        "com.android.server.telecom",
        "com.google.android.apps.messaging",
        "com.android.mms",
        "com.samsung.android.messaging",
        "com.whatsapp",
        "com.whatsapp.w4b",
        "com.facebook.orca",
        "com.facebook.mlite",
        "org.telegram.messenger",
        "org.telegram.plus",
        "org.thunderdog.challegram",
        "com.imo.android.imoim",
        "com.viber.voip",
        "org.thoughtcrime.securesms",
        "com.google.android.apps.tachyon",
        "com.google.android.apps.meetings",
        "us.zoom.videomeetings"
    )

    val knownKeyboardPackages: Set<String> = setOf(
        "com.google.android.inputmethod.latin",
        "com.samsung.android.honeyboard",
        "com.touchtype.swiftkey",
        "com.baidu.input",
        "com.baidu.input_mi",
        "com.iflytek.inputmethod",
        "com.iflytek.inputmethod.miui",
        "com.sohu.inputmethod.sogou",
        "com.sohu.inputmethod.sogou.xiaomi",
        "com.miui.inputmethod",
        "com.xiaomi.inputmethod",
        "com.emoji.keyboard.touchpal",
        "com.kikaoem.qisiemoji.inputmethod",
        "com.ridmik.keyboard",
        "com.bijoy.keyboard",
        "com.syntellia.fleksy.keyboard",
        "org.dslul.openboard.inputmethod.latin",
        "org.fcitx.fcitx5.android",
        "com.anysoftkeyboard.anysoftkeyboard"
    )

    val photosAndGalleryPackages: Set<String> = setOf(
        "com.google.android.apps.photos",
        "com.google.android.apps.photosgo",
        "com.miui.gallery",
        "com.sec.android.gallery3d",
        "com.android.gallery",
        "com.android.gallery3d",
        "com.coloros.gallery3d",
        "com.oneplus.gallery",
        "com.oppo.gallery",
        "com.vivo.gallery",
        "com.huawei.photos",
        "com.hihonor.photos",
        "com.transsion.gallery",
        "com.simplemobiletools.gallery",
        "com.simplemobiletools.gallery.pro",
        "org.fossify.gallery",
        "com.motorola.MotGallery2",
        "com.asus.gallery"
    )

    val cameraApps: Set<String> = setOf(
        "com.android.camera",
        "com.android.camera2",
        "com.google.android.GoogleCamera",
        "com.sec.android.app.camera",
        "com.miui.camera",
        "com.oplus.camera",
        "com.oneplus.camera",
        "com.oppo.camera",
        "com.vivo.camera",
        "com.huawei.camera",
        "com.hihonor.camera",
        "com.transsion.camera",
        "com.motorola.camera",
        "com.motorola.camera3",
        "com.asus.camera",
        "com.sonyericsson.android.camera",
        "org.codeaurora.snapcam",
        "net.sourceforge.opencamera"
    )

    // DNS-over-HTTPS resolver endpoints managed alongside AdGuard Family Private DNS
    val dohBypassDomains: Set<String> = setOf(
        "dns.google",
        "dns.google.com",
        "8888.google",
        "cloudflare-dns.com",
        "one.one.one.one",
        "mozilla.cloudflare-dns.com",
        "chrome.cloudflare-dns.com",
        "dns.quad9.net",
        "dns9.quad9.net",
        "doh.opendns.com",
        "doh.familyshield.opendns.com",
        "dns.adguard.com",
        "dns.adguard-dns.com",
        "dns.nextdns.io",
        "doh.cleanbrowsing.org",
        "doh.dns.sb",
        "dns.switch.ch"
    )

    // Comprehensive built-in global & regional adult domains + mirrors (instant DNS/URL/host blocking)
    private val pornDomains: Set<String> = setOf(
        "pornhub.com", "pornhub.org", "pornhub.net", "pornhubselect.com", "thumbzilla.com",
        "xnxx.com", "xnxx.tv", "xnxx.es", "xnxx2.com", "xnxx3.com", "xnxx.dev", "xnxx.health",
        "xvideos.com", "xvideos2.com", "xvideos3.com", "xvideos.es", "xvideos.red", "xvideos-cdn.com",
        "xhamster.com", "xhamster.desi", "xhamster.one", "xhamster.live", "xhamster19.com",
        "xhamster20.com", "xhamster42.com", "xhamster43.com", "xhamsterlive.com",
        "redtube.com", "redtube.net", "youporn.com", "youporngay.com", "tube8.com", "xtube.com",
        "spankbang.com", "spankbang.party", "eporner.com", "hqporner.com", "txxx.com", "txxx.tube",
        "tnaflix.com", "empflix.com", "drtuber.com", "nuvid.com", "beeg.com", "4tube.com",
        "porntrex.com", "porndish.com", "pornone.com", "pornhat.com", "porn300.com", "porn00.org",
        "pornhd.com", "pornhd8k.net", "pornktube.com", "pornerbros.com", "porndoe.com", "pornplus.com",
        "porntube.com", "pornmd.com", "porn.com", "sex.com", "xxx.com", "ixxx.com", "fuq.com",
        "lubetube.com", "keezmovies.com", "extremetube.com", "hclips.com", "hdzog.com", "hotmovs.com",
        "pervclips.com", "slutload.com", "sunporno.com", "tubegalore.com", "upornia.com", "vporn.com",
        "youjizz.com", "zbporn.com", "motherless.com", "efukt.com", "heavy-r.com", "kaotic.com",
        "daftsex.com", "sxyprn.com", "xmegadrive.com", "perfectgirls.net", "3movs.com", "gotporn.com",
        "definebabe.com", "watchmygf.me", "homepornbay.com", "voyeurhit.com", "yespornplease.sexy",
        "spankwire.com", "fapvid.com", "alohatube.com", "vxxx.com", "pornipa.com", "porngo.com",
        "pornkai.com", "pornwild.com", "porn4days.blue", "porntop.com", "pornheed.com", "pornrox.com",
        "pornpics.com", "imagefap.com", "xozilla.com", "xfreehd.com", "hdtube.porn", "yourporn.sexy",
        "anyporn.com", "alotporn.com", "ok.xxx", "xxxbunker.com", "xxxfiles.com", "xxxymovies.com",
        "sexhd.pics", "sexvid.xxx", "sexu.com", "iceporn.com", "alphaporno.com", "analdin.com",
        "tubepornclassic.com", "bravotube.net", "bravoteens.com", "hdhole.com", "megatube.xxx",
        "nu-bay.com", "tiava.com", "madthumbs.com", "fux.com", "shameless.com", "pichunter.com",
        "brazzers.com", "bangbros.com", "realitykings.com", "naughtyamerica.com", "mofos.com",
        "teamskeet.com", "blacked.com", "blackedraw.com", "vixen.com", "tushy.com", "tushyraw.com",
        "deeper.com", "slayed.com", "twistys.com", "digitalplayground.com", "wicked.com", "vivid.com",
        "evilangel.com", "kink.com", "brazzersnetwork.com", "bang.com", "adulttime.com", "babes.com",
        "julesjordan.com", "hardx.com", "darkx.com", "eroticax.com", "lesbianx.com", "nubiles-porn.com",
        "fapello.com", "fappeningbook.com", "simpcity.su", "coomer.su", "coomer.party", "kemono.su",
        "kemono.party", "kemono.cr", "erome.com", "bunkr.si", "bunkr.ru", "bunkr.black", "bunkr.sk",
        "cyberdrop.me", "onlyfans.com", "fansly.com", "manyvids.com", "clips4sale.com", "iwantclips.com",
        "loyalfans.com", "fanvue.com", "justfor.fans", "admireme.vip",
        "chaturbate.com", "stripchat.com", "bongacams.com", "livejasmin.com", "cam4.com",
        "myfreecams.com", "camsoda.com", "flirt4free.com", "streamate.com", "imlive.com",
        "jerkmate.com", "camwhores.tv", "camwhores.video", "camwhoresbay.com", "rec-tube.com",
        "thothub.to", "thotsbay.com", "thotslife.com", "scrolller.com", "redgifs.com", "gfycat.porn",
        "rule34.xxx", "rule34.paheal.net", "rule34video.com", "rule34.xyz", "nhentai.net",
        "nhentai.to", "nhentai.xxx", "hanime.tv", "hentaihaven.xxx", "hentai.tv", "hentaigasm.com",
        "hentai2read.com", "hentaifox.com", "hentaimama.io", "hentaiplay.net", "fakku.net",
        "tsumino.com", "hitomi.la", "e-hentai.org", "exhentai.org", "gelbooru.com", "danbooru.donmai.us",
        "xbooru.com", "e621.net", "sankakucomplex.com", "luscious.net", "multporn.net",
        "hdporncomics.com", "8muses.com", "8muses.io", "imhentai.xxx", "asmhentai.com", "pururin.to",
        "missav.com", "missav.ws", "missav.ai", "javhd.com", "javmost.com", "javgg.net",
        "jable.tv", "supjav.com", "javlibrary.com", "avgle.com", "thisav.com", "javbangers.com",
        "javguru.com", "jav.guru", "javcl.com", "123av.com", "njav.tv",
        "desiporn.tube", "indianpornvideos.com", "indianpornvideos2.com", "masahub.cc", "masahub.net",
        "fsiblog.cc", "fsiblog5.com", "kamababa.desi", "kamababa2.com", "antarvasna.com",
        "antarvasna3.com", "banglasex.site", "banglasexvideos.com", "banglachoti.com", "chotigolpo.com",
        "desi49.com", "desixnxx2.com", "xnxxhindi.com", "desipapa.com", "viralmms.com", "auntymaza.com",
        "ullu.app", "kooku.app", "primexplay.com", "rabbitmovies.app",
        "literotica.com", "asstr.org", "sexstories.com", "nifty.org", "mcstories.com",
        "bdsmlr.com", "joyclub.de", "fetlife.com", "adultfriendfinder.com", "ashleymadison.com",
        "boyfriendtv.com", "gaymaletube.com", "men.com", "sean-cody.com", "czechvr.com",
        "sexbabylon.com", "vrbangers.com", "wankzvr.com", "naughtymag.com", "badoinkvr.com",
        "theporndude.com", "porngeek.com", "tblop.com", "nsfw.xxx", "xgroovy.com", "babeimpact.com"
    )

    // Unambiguous high-confidence adult brand / multi-word / URL-path terms (fast O(n) substring matching)
    private val directExplicitSubstrings: List<String> = listOf(
        "pornhub", "xvideos", "xnxx", "xhamster", "redtube", "youporn",
        "spankbang", "brazzers", "bangbros", "naughtyamerica", "onlyfans", "fansly",
        "chaturbate", "stripchat", "bongacams", "livejasmin", "myfreecams", "camsoda",
        "jerkmate", "hentai", "rule34", "nhentai", "hanime", "fakku", "e-hentai",
        "hitomi.la", "gelbooru", "danbooru", "xbooru", "pornography", "porntrex",
        "porndish", "pornhat", "pornhd", "porntube", "pornmd", "yespornplease",
        "sexvideo", "sex video", "xxx video", "porn video", "nude video", "naked girls",
        "hot sex", "adult video", "blue film", "bluefilm", "choti golpo", "bangla choti",
        "banglasex", "desiporn", "indianporn", "antarvasna", "kamababa", "masahub",
        "fsiblog", "motherless", "efukt", "fapello", "eporner", "tnaflix", "tube8",
        "hqporner", "4tube", "missav", "javhd", "javmost", "jable.tv", "simpcity",
        "coomer", "kemono", "erome", "manyvids", "clips4sale", "literotica", "thumbzilla",
        "sxyprn", "daftsex", "spankwire", "youjizz", "zbporn", "extremetube",
        "keezmovies", "lubetube", "slutload", "sunporno", "tubegalore", "upornia",
        "vporn", "drtuber", "empflix", "hclips", "hdzog", "hotmovs", "pervclips",
        "cam4", "fetlife", "bdsmlr", "blacked.com", "vixen.com", "tushy.com",
        "redgifs", "theporndude", "camwhores", "imagefap", "pornpics", "bunkr",
        "xgroovy", "imhentai", "8muses", "javlibrary", "desipapa", "viralmms",
        "/porn/", "/xxx/", "/xnxx/", "/xvideos/", "/xhamster/", "/hentai/", "/nsfw/",
        "/sex-video", "/nude-", "/adult-video", "/choti",
        "অশ্লীল", "সেক্স ভিডিও", "পর্ন", "পর্নোগ্রাফি", "ব্লু ফিল্ম", "নগ্ন ভিডিও", "চটি গল্প",
        "পর্ন সাইট", "এক্সএক্সএক্স", "চোদাচুদি", "সেক্স গল্প", "বাংলা চটি"
    )

    private val adultDomainSuffixes: List<String> = listOf(
        ".xxx", ".porn", ".sex", ".adult", ".cam", ".webcam", ".sexy"
    )

    private val compiledSuffixRegexes: List<Pair<String, Regex>> = adultDomainSuffixes.map { suffix ->
        suffix to Regex("[a-z0-9-]+${Regex.escape(suffix)}\\b")
    }

    // Ambiguous/short tokens that require strict word/host boundary regex (pre-compiled once)
    private val boundaryTokenTerms: List<String> = listOf(
        "xxx", "porn", "sex", "nsfw", "nude", "naked", "erotic", "escort",
        "milf", "bdsm", "beeg", "txxx", "xtube", "fuq", "boobs", "pussy",
        "cock", "dick", "blowjob", "handjob", "cumshot", "creampie", "threesome",
        "gangbang", "incest", "stepmom", "stepsis", "lesbian", "gayporn", "shemale",
        "fap", "tit", "tits", "nipple", "orgasm", "masturbate", "vagina", "penis",
        "hentai", "ecchi", "doujin", "choti", "mms"
    )

    private data class CompiledWordRule(
        val term: String,
        val regex: Regex
    )

    private val compiledBoundaryRules: List<CompiledWordRule> = boundaryTokenTerms.map { term ->
        val esc = Regex.escape(term)
        CompiledWordRule(
            term = term,
            regex = Regex("(^|[^a-z0-9])$esc([^a-z0-9]|$)|\\b${esc}\\.(com|net|org|tv|me|io|cc|ws|to|su|site|xyz|info)")
        )
    }

    private val rootDomainLabels: Set<String> by lazy {
        pornDomains.mapTo(HashSet()) { domain ->
            domain.substringBefore(".")
        }.apply {
            removeAll(setOf("sex", "porn", "xxx", "men", "vixen", "wicked", "vivid", "deeper", "kink", "bang", "babes", "ok", "scrolller"))
        }
    }

    private val compiledPornDomainSet: Set<String> by lazy {
        pornDomains.mapTo(HashSet()) { it.lowercase() }
    }

    private val hostExtractRegex = Regex("""(?:https?://)?(?:www\.|m\.|mobile\.)?([a-z0-9-]+(?:\.[a-z0-9-]+)+)""")

    // Cached custom regexes so scrolling accessibility events allocate zero Regex objects
    private val customDomainRegexCache = ConcurrentHashMap<String, Regex>()
    private val customKeywordRegexCache = ConcurrentHashMap<String, Regex>()

    enum class WebsiteFilterMode {
        BLOCKLIST,
        ALLOWLIST;

        companion object {
            fun fromCode(raw: String?): WebsiteFilterMode {
                return entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: BLOCKLIST
            }
        }
    }

    enum class MatchCategory {
        NONE,
        ADULT,
        CUSTOM_DOMAIN,
        CUSTOM_KEYWORD
    }

    data class DetectionResult(
        val isAdultDetected: Boolean,
        val matchedTerm: String = "",
        val category: MatchCategory = MatchCategory.NONE
    ) {
        val isBlocked: Boolean
            get() = category != MatchCategory.NONE
    }

    fun normalizeDomainInput(raw: String): String {
        var s = raw.trim().lowercase()
        s = s.removePrefix("https://").removePrefix("http://")
        s = s.removePrefix("www.").removePrefix("m.").removePrefix("mobile.")
        s = s.substringBefore("/").substringBefore("?").substringBefore("#").substringBefore(":").trim()
        return s
    }

    fun isDohBypassDomain(rawHost: String): Boolean {
        val host = normalizeDomainInput(rawHost)
        if (host.isEmpty()) return false
        var probe = host
        while (true) {
            if (probe in dohBypassDomains) return true
            val dot = probe.indexOf('.')
            if (dot < 0) break
            probe = probe.substring(dot + 1)
            if (!probe.contains('.')) break
        }
        return false
    }

    /**
     * Used by domain and URL filters (sub-millisecond).
     */
    fun isPornDomain(
        rawHost: String,
        customDomains: List<String> = emptyList(),
        includeBuiltinAdult: Boolean = true
    ): Boolean {
        val normalizedSet = if (customDomains.isEmpty()) {
            emptySet()
        } else {
            customDomains.mapNotNullTo(HashSet()) {
                val clean = normalizeDomainInput(it)
                if (clean.length >= 3) clean else null
            }
        }
        return isPornDomainFast(
            rawHost = rawHost,
            normalizedCustomDomains = normalizedSet,
            includeBuiltinAdult = includeBuiltinAdult
        )
    }

    fun isPornDomainFast(
        rawHost: String,
        normalizedCustomDomains: Set<String> = emptySet(),
        includeBuiltinAdult: Boolean = true
    ): Boolean {
        val host = normalizeDomainInput(rawHost)
        if (host.length < 4 || !host.contains('.')) return false

        if (includeBuiltinAdult) {
            for (suffix in adultDomainSuffixes) {
                if (host.endsWith(suffix)) return true
            }
        }

        // Exact or subdomain match against massive pornDomains set & pre-normalized custom domains
        var probe = host
        while (true) {
            if (includeBuiltinAdult && probe in compiledPornDomainSet) return true
            if (normalizedCustomDomains.isNotEmpty() && probe in normalizedCustomDomains) return true
            val dot = probe.indexOf('.')
            if (dot < 0) break
            probe = probe.substring(dot + 1)
            if (!probe.contains('.')) break
        }

        // Also catch obvious porn subdomains/keywords inside hostname (e.g., xxxvideos.something.net)
        if (includeBuiltinAdult) {
            for (sub in directExplicitSubstrings) {
                if (!sub.contains(' ') && !sub.startsWith("/") && host.contains(sub)) return true
            }
        }
        return false
    }

    fun evaluate(
        rawText: String?,
        customDomains: List<String> = emptyList(),
        customKeywords: List<String> = emptyList(),
        includeBuiltinAdult: Boolean = true
    ): DetectionResult {
        if (rawText.isNullOrBlank()) return DetectionResult(false)
        val normalized = rawText.lowercase().trim()
        if (normalized.length < 2) return DetectionResult(false)

        // 1. Check user's custom blocked domains/websites first (using cached Regex)
        for (rawDomain in customDomains) {
            val domain = normalizeDomainInput(rawDomain)
            if (domain.length < 3) continue
            if (normalized.contains(domain)) {
                val hostRegex = customDomainRegexCache.getOrPut(domain) {
                    Regex("(^|[^a-z0-9\\-])(https?://)?(www\\.|m\\.)?${Regex.escape(domain)}([^a-z0-9]|$)")
                }
                if (hostRegex.containsMatchIn(normalized) || normalized.contains(".$domain")) {
                    return DetectionResult(
                        isAdultDetected = false,
                        matchedTerm = domain,
                        category = MatchCategory.CUSTOM_DOMAIN
                    )
                }
            }
        }

        // 2. Check user's custom blocked text/keywords (using cached Regex)
        for (rawKeyword in customKeywords) {
            val kw = rawKeyword.trim().lowercase()
            if (kw.length < 2) continue
            if (kw.contains(" ") || kw.any { it.code > 127 }) {
                if (normalized.contains(kw)) {
                    return DetectionResult(
                        isAdultDetected = false,
                        matchedTerm = kw,
                        category = MatchCategory.CUSTOM_KEYWORD
                    )
                }
            } else if (normalized.contains(kw)) {
                val pattern = customKeywordRegexCache.getOrPut(kw) {
                    Regex("(^|[^a-z0-9])${Regex.escape(kw)}([^a-z0-9]|$)")
                }
                if (pattern.containsMatchIn(normalized)) {
                    return DetectionResult(
                        isAdultDetected = false,
                        matchedTerm = kw,
                        category = MatchCategory.CUSTOM_KEYWORD
                    )
                }
            }
        }

        // 3. Built-in global pornography filter (runs on pre-normalized text when All Adult Websites is enabled)
        if (!includeBuiltinAdult) return DetectionResult(false)
        val adult = analyzeNormalized(normalized)
        return if (adult.isAdultDetected) adult else DetectionResult(false)
    }

    /**
     * Evaluates browser URL/address text when WebsiteFilterMode.ALLOWLIST ("Only allow these") is enabled.
     * Returns a blocked DetectionResult if a valid external hostname is detected that is NOT in allowedDomains.
     */
    fun evaluateWebsiteAllowlist(
        urlOrHostText: String?,
        allowedDomains: Set<String>
    ): DetectionResult {
        if (urlOrHostText.isNullOrBlank()) return DetectionResult(false)
        val normalized = urlOrHostText.lowercase().trim()
        if (normalized.length < 4 || !normalized.contains('.')) return DetectionResult(false)
        if (normalized.startsWith("chrome://") ||
            normalized.startsWith("about:") ||
            normalized.startsWith("edge://") ||
            normalized.startsWith("brave://") ||
            normalized.contains("search or type") ||
            normalized.contains("search or enter")
        ) {
            return DetectionResult(false)
        }

        val normalizedAllowed = allowedDomains
            .asSequence()
            .map { normalizeDomainInput(it) }
            .filter { it.length >= 3 && it.contains('.') }
            .toSet()

        val hosts = hostExtractRegex.findAll(normalized)
        for (match in hosts) {
            val host = match.groupValues[1].trim()
            val tld = host.substringAfterLast('.', "")
            if (tld.length !in 2..12 || !tld.all { it in 'a'..'z' }) continue
            if (host == "localhost" || host.endsWith(".local")) continue

            var matchedAllowlist = false
            var probe = host
            while (true) {
                if (probe in normalizedAllowed) {
                    matchedAllowlist = true
                    break
                }
                val dot = probe.indexOf('.')
                if (dot < 0) break
                probe = probe.substring(dot + 1)
                if (!probe.contains('.')) break
            }
            if (!matchedAllowlist) {
                return DetectionResult(
                    isAdultDetected = false,
                    matchedTerm = "allowlist:$host",
                    category = MatchCategory.CUSTOM_DOMAIN
                )
            }
        }
        return DetectionResult(false)
    }

    fun analyzeText(rawText: String?): DetectionResult {
        if (rawText.isNullOrBlank()) return DetectionResult(false)
        val normalized = rawText.lowercase().trim()
        if (normalized.length < 3) return DetectionResult(false)
        return analyzeNormalized(normalized)
    }

    private fun analyzeNormalized(normalized: String): DetectionResult {
        // Fast TLD check
        for ((suffix, tldRegex) in compiledSuffixRegexes) {
            if (normalized.contains(suffix) && tldRegex.containsMatchIn(normalized)) {
                return DetectionResult(true, suffix, MatchCategory.ADULT)
            }
        }

        // Extract any hostnames present in text/URL bars & match against comprehensive domain set
        if (normalized.contains('.')) {
            val hosts = hostExtractRegex.findAll(normalized)
            for (match in hosts) {
                val host = match.groupValues[1]
                var probe = host
                while (true) {
                    if (probe in compiledPornDomainSet) {
                        return DetectionResult(true, probe, MatchCategory.ADULT)
                    }
                    val dot = probe.indexOf('.')
                    if (dot < 0) break
                    probe = probe.substring(dot + 1)
                    if (!probe.contains('.')) break
                }
            }
        }

        // Fast O(n) substring check for unambiguous porn brands/phrases/Bangla terms
        for (sub in directExplicitSubstrings) {
            if (normalized.contains(sub)) {
                return DetectionResult(true, sub, MatchCategory.ADULT)
            }
        }

        // Check major brand labels (e.g., "redtube", "livejasmin", "xhamster") even without TLD
        for (label in rootDomainLabels) {
            if (label.length >= 6 && normalized.contains(label)) {
                return DetectionResult(true, label, MatchCategory.ADULT)
            }
        }

        // Pre-compiled word-boundary checks for short explicit keywords
        for (rule in compiledBoundaryRules) {
            if (normalized.contains(rule.term) && rule.regex.containsMatchIn(normalized)) {
                return DetectionResult(true, rule.term, MatchCategory.ADULT)
            }
        }

        return DetectionResult(false)
    }

    fun isKeyboardPackage(packageName: String): Boolean {
        if (packageName in knownKeyboardPackages) return true
        val lower = packageName.lowercase()
        return lower.contains("inputmethod") ||
            lower.contains("keyboard") ||
            lower.contains("honeyboard") ||
            lower.contains("swiftkey") ||
            lower.contains("ridmik") ||
            lower.contains("iflytek") ||
            lower.contains("sogou") ||
            lower.endsWith(".ime") ||
            lower.contains(".ime.")
    }

    fun isSocialOrYouTubeApp(packageName: String): Boolean {
        if (isKeyboardPackage(packageName)) return false
        if (packageName in socialAndYouTubeApps) return true
        val lower = packageName.lowercase()
        return lower.contains("youtube") ||
            lower.contains("facebook.katana") ||
            lower.contains("facebook.lite") ||
            lower.contains("instagram") ||
            lower.contains("tiktok") ||
            lower.contains("musically") ||
            lower.contains("ugc.trill") ||
            lower.contains("reddit") ||
            lower.contains("twitter") ||
            lower.contains("snapchat") ||
            lower.contains("pinterest") ||
            lower.contains("kwai")
    }

    fun isBrowserPackage(packageName: String): Boolean {
        if (isKeyboardPackage(packageName)) return false
        if (packageName in supportedBrowsers) return true
        val lower = packageName.lowercase()
        return lower.contains("browser") ||
            lower.contains("chrome") ||
            lower.contains("firefox") ||
            lower.contains("opera") ||
            lower.contains("duckduckgo") ||
            lower.contains("brave") ||
            lower.contains("vivaldi")
    }

    fun isBrowserOrFileOrVideoApp(packageName: String): Boolean {
        if (isKeyboardPackage(packageName)) return false
        if (packageName in supportedBrowsers || packageName in localVideoAndFileManagerApps) return true
        val lower = packageName.lowercase()
        return lower.contains("browser") ||
            lower.contains("chrome") ||
            lower.contains("firefox") ||
            lower.contains("opera") ||
            lower.contains("webview") ||
            lower.contains("duckduckgo") ||
            lower.contains("brave") ||
            lower.contains("vivaldi") ||
            lower.contains("filemanager") ||
            lower.contains("fileexplorer") ||
            lower.contains("documentsui") ||
            lower.contains("zarchiver") ||
            lower.contains("solidexplorer") ||
            lower.contains("mxtech") ||
            lower.contains("videolan") ||
            lower.contains("videoplayer") ||
            lower.contains("miui.video") ||
            lower.contains("miui.gallery") ||
            lower.contains("globalfileexplorer")
    }

    fun isDefaultCommunicationApp(packageName: String): Boolean {
        if (packageName in defaultCommunicationPackages) return true
        val lower = packageName.lowercase()
        return lower.contains("dialer") ||
            lower.contains("telecom") ||
            lower.contains("incallui") ||
            lower.contains("contacts") ||
            lower.contains("messaging") ||
            lower.contains("whatsapp") ||
            lower.contains("telegram") ||
            lower.contains("facebook.orca") ||
            lower.contains("facebook.mlite")
    }

    fun isPhotosOrCameraApp(packageName: String): Boolean {
        if (packageName in photosAndGalleryPackages || packageName in cameraApps) return true
        if (isSocialOrYouTubeApp(packageName) || packageName in supportedBrowsers) return false
        val lower = packageName.lowercase()
        return lower.endsWith(".camera") ||
            lower.endsWith(".camera2") ||
            lower.contains(".camera.") ||
            lower.contains("googlecamera") ||
            lower.contains("opencamera") ||
            lower.contains("apps.photos") ||
            lower.endsWith(".gallery") ||
            lower.endsWith(".gallery3d") ||
            lower.contains("gallery3d") ||
            lower.contains("miui.gallery") ||
            lower.contains("motgallery")
    }

    fun isSoldierAllowedPackage(
        packageName: String,
        allowedCommPackages: Set<String> = defaultCommunicationPackages,
        ownPackageName: String = ""
    ): Boolean {
        if (packageName.isBlank()) return true
        if (ownPackageName.isNotBlank() && packageName == ownPackageName) return true
        if (isKeyboardPackage(packageName)) return true
        if (packageName in allowedCommPackages) return true
        if (isDefaultCommunicationApp(packageName)) return true
        if (isPhotosOrCameraApp(packageName)) return true
        return false
    }

    /**
     * Evaluates Night Curfew time window [startMinute, endMinute), supporting overnight wrap-around
     * (e.g., 22:30 -> 05:30).
     */
    fun isWithinNightCurfewWindow(
        nowMinuteOfDay: Int,
        startMinute: Int,
        endMinute: Int
    ): Boolean {
        if (startMinute == endMinute) return false
        return if (startMinute > endMinute) {
            nowMinuteOfDay >= startMinute || nowMinuteOfDay < endMinute
        } else {
            nowMinuteOfDay in startMinute until endMinute
        }
    }

    /**
     * During Night Curfew, ONLY core Communication apps (Dialer, SMS, Contacts, WhatsApp/Telegram/etc.),
     * keyboards, and Attar Prohori itself remain open. Photos, camera, browsers, social media, and games lock.
     */
    fun isNightCurfewAllowedPackage(
        packageName: String,
        allowedCommPackages: Set<String> = defaultCommunicationPackages,
        ownPackageName: String = ""
    ): Boolean {
        if (packageName.isBlank()) return true
        if (ownPackageName.isNotBlank() && packageName == ownPackageName) return true
        if (isKeyboardPackage(packageName)) return true
        if (packageName in allowedCommPackages) return true
        if (isDefaultCommunicationApp(packageName)) return true
        return false
    }

    private val youtubePackages: Set<String> = setOf(
        "com.google.android.youtube",
        "com.google.android.apps.youtube.kids",
        "app.revanced.android.youtube",
        "com.vanced.android.youtube"
    )

    fun isYouTubePackage(packageName: String): Boolean = packageName in youtubePackages

    data class YouTubeStudyVerdict(
        val isBlocked: Boolean,
        val reason: String = ""
    )

    /**
     * Evaluates visible Accessibility node resource IDs and texts inside the official YouTube app:
     * - Always blocks YouTube Shorts feeds/players when blockShorts = true.
     * - Allows typing/searching inside the search bar so students can look up study channels.
     * - On video watch/channel screens, blocks if no approved educational channel matches.
     */
    fun evaluateYouTubeNodes(
        viewIds: List<String>,
        texts: List<String>,
        isSearchInputActive: Boolean,
        blockShorts: Boolean,
        allowedChannels: Set<String>
    ): YouTubeStudyVerdict {
        val joinedIds = viewIds.joinToString(" ").lowercase()
        val normalizedTexts = texts.map { it.trim().lowercase() }.filter { it.isNotEmpty() }

        if (blockShorts) {
            val isShortsPlayer = joinedIds.contains("reel_recycler") ||
                joinedIds.contains("reel_player") ||
                joinedIds.contains("reel_watch") ||
                joinedIds.contains("shorts_player") ||
                joinedIds.contains("reel_progress_bar")
            if (isShortsPlayer) {
                return YouTubeStudyVerdict(
                    isBlocked = true,
                    reason = "YouTube Shorts blocked in Study Mode"
                )
            }
        }

        if (isSearchInputActive) {
            return YouTubeStudyVerdict(isBlocked = false)
        }

        val isWatchOrChannelScreen = joinedIds.contains("watch_while") ||
            joinedIds.contains("player_fragment") ||
            joinedIds.contains("video_metadata") ||
            joinedIds.contains("channel_name") ||
            joinedIds.contains("owner_text") ||
            joinedIds.contains("subscribe_button") ||
            joinedIds.contains("player_control")

        if (isWatchOrChannelScreen) {
            val cleanedAllowed = allowedChannels
                .map { it.trim().lowercase().removePrefix("@") }
                .filter { it.length >= 2 }

            if (cleanedAllowed.isEmpty()) {
                return YouTubeStudyVerdict(
                    isBlocked = true,
                    reason = "No approved YouTube study channels configured"
                )
            }

            val combined = normalizedTexts.joinToString(" | ")
            val isApproved = cleanedAllowed.any { channel ->
                combined.contains(channel)
            }
            if (!isApproved) {
                return YouTubeStudyVerdict(
                    isBlocked = true,
                    reason = "Non-study YouTube channel blocked"
                )
            }
        }

        return YouTubeStudyVerdict(isBlocked = false)
    }

    val reelsHostPackages: Set<String> = setOf(
        "com.instagram.android",
        "com.instagram.lite",
        "com.facebook.katana",
        "com.facebook.lite",
        "com.google.android.youtube",
        "app.revanced.android.youtube",
        "com.vanced.android.youtube",
        "com.zhiliaoapp.musically",
        "com.zhiliaoapp.musically.go",
        "com.ss.android.ugc.trill",
        "video.like",
        "com.kwai.video"
    )

    fun isReelsHostPackage(packageName: String): Boolean {
        if (isKeyboardPackage(packageName)) return false
        return packageName in reelsHostPackages
    }

    data class ReelsBlockVerdict(
        val isBlocked: Boolean,
        val platformName: String = "",
        val reason: String = ""
    )

    fun evaluateReelsNodes(
        packageName: String,
        viewIds: List<String>,
        texts: List<String>
    ): ReelsBlockVerdict = evaluateReelsNodes(
        packageName = packageName,
        viewIds = viewIds,
        texts = texts,
        blockInstagram = true,
        blockFacebook = true,
        blockYoutubeShorts = true,
        blockTikTok = true
    )

    /**
     * Detects short-form video feeds/players per enabled platform
     * (Instagram Reels, Facebook Reels, YouTube Shorts, TikTok)
     * from Accessibility resource IDs and node labels while leaving regular DMs/feeds intact.
     */
    fun evaluateReelsNodes(
        packageName: String,
        viewIds: List<String>,
        texts: List<String>,
        blockInstagram: Boolean,
        blockFacebook: Boolean,
        blockYoutubeShorts: Boolean,
        blockTikTok: Boolean
    ): ReelsBlockVerdict {
        if (!isReelsHostPackage(packageName)) return ReelsBlockVerdict(false)
        if (!blockInstagram && !blockFacebook && !blockYoutubeShorts && !blockTikTok) {
            return ReelsBlockVerdict(false)
        }
        val joinedIds = viewIds.joinToString(" ").lowercase()
        val normalizedTexts = texts.map { it.trim().lowercase() }
        val lowerPkg = packageName.lowercase()

        // TikTok / Likee / Kwai are exclusively short-form vertical feeds
        if (blockTikTok && (
            lowerPkg.contains("musically") ||
                lowerPkg.contains("ugc.trill") ||
                lowerPkg == "video.like" ||
                lowerPkg == "com.kwai.video"
            )
        ) {
            return ReelsBlockVerdict(
                isBlocked = true,
                platformName = "TikTok / Short Video",
                reason = "Short-form video feed paused by Short-Video Guard."
            )
        }

        // YouTube Shorts detection
        if (blockYoutubeShorts && isYouTubePackage(packageName)) {
            val isShorts = joinedIds.contains("reel_recycler") ||
                joinedIds.contains("reel_player") ||
                joinedIds.contains("reel_watch") ||
                joinedIds.contains("shorts_player") ||
                joinedIds.contains("reel_progress_bar") ||
                joinedIds.contains("shorts_pivot_button") ||
                normalizedTexts.any { it == "shorts" && (joinedIds.contains("reel") || joinedIds.contains("shorts")) }
            if (isShorts) {
                return ReelsBlockVerdict(
                    isBlocked = true,
                    platformName = "YouTube Shorts",
                    reason = "YouTube Shorts player is blocked while long-form videos & search stay open."
                )
            }
        }

        // Instagram Reels detection (clips_viewer / clips_video_container / reels_viewer / clips_tab selected)
        if (blockInstagram && lowerPkg.contains("instagram")) {
            val isIgReels = joinedIds.contains("clips_viewer") ||
                joinedIds.contains("clips_media") ||
                joinedIds.contains("clips_video") ||
                joinedIds.contains("reels_viewer") ||
                joinedIds.contains("clips_ufi") ||
                normalizedTexts.any { it.contains("watch reels") || (it == "reels" && joinedIds.contains("clips")) }
            if (isIgReels) {
                return ReelsBlockVerdict(
                    isBlocked = true,
                    platformName = "Instagram Reels",
                    reason = "Instagram Reels is blocked. Direct messages and regular posts stay open."
                )
            }
        }

        // Facebook Reels detection
        if (blockFacebook && lowerPkg.contains("facebook")) {
            val isFbReels = joinedIds.contains("reels_viewer") ||
                joinedIds.contains("fb_reels") ||
                joinedIds.contains("reels_video") ||
                joinedIds.contains("reel_player") ||
                normalizedTexts.any { it == "reels" && (joinedIds.contains("video") || joinedIds.contains("reel")) }
            if (isFbReels) {
                return ReelsBlockVerdict(
                    isBlocked = true,
                    platformName = "Facebook Reels",
                    reason = "Facebook Reels is blocked while Messenger and regular posts stay accessible."
                )
            }
        }

        return ReelsBlockVerdict(false)
    }

    fun isProtectedTargetApp(packageName: String): Boolean {
        if (isKeyboardPackage(packageName)) return false
        return isBrowserOrFileOrVideoApp(packageName) || isSocialOrYouTubeApp(packageName)
    }
}
