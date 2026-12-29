package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.engine.LocalDnsPacketParser
import com.example.engine.VisualShieldConfig
import com.example.engine.VisualShieldEngine
import com.example.engine.VisualShieldMode

/**
 * Integrated Safe Browser & Video Player with:
 * - On-device HTTPS + SafeSearch / Restricted Mode enforcement
 * - Real-time CSS/JS image & video Gaussian blur injection (zero cloud upload)
 * - Short-video shelf hiding (Shorts / Reels)
 * - Local harmful search query & adult/gambling/tracker domain blocking
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SafeBrowserScreen(
    config: VisualShieldConfig,
    customBlockedDomains: Set<String>,
    onSiteBlocked: () -> Unit,
    onToxicSearchBlocked: () -> Unit,
    onVisualBlurApplied: () -> Unit,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    var addressText by remember { mutableStateOf("https://www.google.com/?safe=active") }
    var blockedReason by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val blurScript = remember(config) {
        VisualShieldEngine.buildSafeBrowserBlurScript(
            blurImages = config.shouldBlurAllBrowserImages,
            blurVideos = config.shouldBlurBrowserVideos,
            hideShortFeeds = config.effectiveShortVideoHiding,
            blurPx = config.blurIntensityPx,
            allowTapToReveal = config.mode != VisualShieldMode.KIDS_SAFETY,
            mosaicPixelate = config.mosaicPixelateEnabled
        )
    }
    val currentConfig by rememberUpdatedState(config)
    val currentCustomBlocked by rememberUpdatedState(customBlockedDomains)
    val currentBlurScript by rememberUpdatedState(blurScript)
    val currentOnSiteBlocked by rememberUpdatedState(onSiteBlocked)
    val currentOnVisualBlurApplied by rememberUpdatedState(onVisualBlurApplied)

    fun navigateSafe(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return

        // Layer 3: On-device harmful search & cyberbullying filter
        val riskMatch = VisualShieldEngine.scanTextForRisk(
            rawText = trimmed,
            checkExplicit = config.effectiveExplicitBlur,
            checkViolenceSelfHarm = config.effectiveViolenceGuard,
            checkToxicAndChallenges = config.effectiveToxicTextFilter
        )
        if (riskMatch != null) {
            blockedReason = "${riskMatch.category.label}: ${riskMatch.safeMessage}"
            onToxicSearchBlocked()
            return
        }

        val targetUrl = VisualShieldEngine.enforceSafeSearchUrl(trimmed, config.effectiveSafeSearch)
        val host = VisualShieldEngine.extractHost(targetUrl)

        // Layer 2: Local adult / gambling / tracker DNS blocklist check
        val isBlockedHost = LocalDnsPacketParser.shouldBlockDomain(
            domain = host,
            blockAdult = config.effectiveExplicitBlur,
            blockGambling = config.effectiveGamblingAdDns,
            customDomains = customBlockedDomains,
            allowlistMode = false,
            allowedWebsites = emptySet()
        ) || (config.effectiveGamblingAdDns && LocalDnsPacketParser.isTrackerOrPredatoryAd(host))

        if (isBlockedHost) {
            blockedReason = "Blocked domain ($host) by active Visual Shield network policy."
            onSiteBlocked()
            return
        }

        val parsedTarget = runCatching { android.net.Uri.parse(targetUrl) }.getOrNull()
        val targetScheme = parsedTarget?.scheme?.lowercase().orEmpty()
        val normalizedTarget = if (targetScheme == "http" && parsedTarget != null) {
            parsedTarget.buildUpon().scheme("https").build().toString()
        } else {
            targetUrl
        }
        val normalizedScheme = runCatching { android.net.Uri.parse(normalizedTarget).scheme?.lowercase() }.getOrNull()
        if (normalizedScheme != "https") {
            blockedReason = "Only secure HTTPS pages are allowed in Safe Browser."
            onSiteBlocked()
            return
        }

        blockedReason = null
        addressText = normalizedTarget
        webViewRef?.loadUrl(normalizedTarget)
    }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onBack()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.stopLoading()
                webViewRef?.destroy()
            }
            webViewRef = null
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Safe Browser",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("safe_browser_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Address bar + safe bookmarks
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = addressText,
                        onValueChange = { addressText = it },
                        singleLine = true,
                        placeholder = { Text("Search safely or enter website...") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { navigateSafe(addressText) }),
                        trailingIcon = {
                            if (addressText.isNotBlank()) {
                                IconButton(onClick = { addressText = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear address")
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("safe_browser_url_input")
                    )
                    Button(
                        onClick = { navigateSafe(addressText) },
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("safe_browser_go_btn")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Go")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Safe Google" to "https://www.google.com/?safe=active",
                        "Wikipedia" to "https://en.wikipedia.org/wiki/Main_Page",
                        "Khan Academy" to "https://www.khanacademy.org",
                        "YouTube" to "https://m.youtube.com"
                    ).forEach { (label, url) ->
                        FilterChip(
                            selected = addressText.startsWith(url.substringBefore("?")),
                            onClick = { navigateSafe(url) },
                            label = { Text(label) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(
                    factory = {
                        @SuppressLint("SetJavaScriptEnabled")
                        WebView(context).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                                settings.safeBrowsingEnabled = true
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val url = request?.url?.toString().orEmpty()
                                    val scheme = request?.url?.scheme?.lowercase().orEmpty()
                                    if (scheme == "http") {
                                        val upgraded = request?.url?.buildUpon()?.scheme("https")?.build()?.toString()
                                        if (!upgraded.isNullOrBlank()) {
                                            view?.loadUrl(upgraded)
                                        }
                                        return true
                                    }
                                    if (scheme != "https") {
                                        blockedReason = "Blocked unsupported or unsafe link scheme ($scheme)."
                                        currentOnSiteBlocked()
                                        return true
                                    }
                                    val liveConfig = currentConfig
                                    val host = VisualShieldEngine.extractHost(url)
                                    val blocked = LocalDnsPacketParser.shouldBlockDomain(
                                        domain = host,
                                        blockAdult = liveConfig.effectiveExplicitBlur,
                                        blockGambling = liveConfig.effectiveGamblingAdDns,
                                        customDomains = currentCustomBlocked,
                                        allowlistMode = false,
                                        allowedWebsites = emptySet()
                                    ) || (liveConfig.effectiveGamblingAdDns && LocalDnsPacketParser.isTrackerOrPredatoryAd(host))
                                    if (blocked) {
                                        blockedReason = "Blocked navigation to $host"
                                        currentOnSiteBlocked()
                                        return true
                                    }
                                    if (liveConfig.effectiveShortVideoHiding && url.contains("/shorts/")) {
                                        blockedReason = "Short-video feed blocked by Visual Shield."
                                        return true
                                    }
                                    return false
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    if (!url.isNullOrBlank() && url != "about:blank") addressText = url
                                    view?.evaluateJavascript(currentBlurScript, null)
                                    if (currentConfig.shouldBlurAllBrowserImages) {
                                        currentOnVisualBlurApplied()
                                    }
                                }
                            }
                            loadUrl(addressText)
                            webViewRef = this
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                blockedReason?.let { reason ->
                    Surface(
                        color = cs.surface,
                        border = BorderStroke(1.dp, cs.error.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                            .testTag("safe_browser_blocked_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "Blocked by Safety Shield",
                                tint = cs.error,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Blocked by Visual Shield",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface
                            )
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Button(onClick = {
                                blockedReason = null
                                navigateSafe("https://www.google.com/?safe=active")
                            }) {
                                Text("Return to Safe Search")
                            }
                        }
                    }
                }
            }
        }
    }
}
