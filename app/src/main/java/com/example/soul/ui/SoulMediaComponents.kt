package com.example.soul.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.soul.SoulMediaUtils
import com.example.ui.theme.AlertRed
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private object YouTubeThumbCache {
    private val cache = LruCache<String, ImageBitmap>(24)
    fun get(id: String): ImageBitmap? = cache.get(id)
    fun put(id: String, bmp: ImageBitmap) {
        cache.put(id, bmp)
    }
}

@Composable
internal fun YouTubeVideoCard(
    videoUrl: String,
    label: String,
    isBangla: Boolean,
    onPlayInApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val videoId = remember(videoUrl) { SoulMediaUtils.extractYouTubeVideoId(videoUrl) }
    var thumb by remember(videoId) { mutableStateOf(videoId?.let { YouTubeThumbCache.get(it) }) }

    LaunchedEffect(videoId) {
        if (videoId != null && thumb == null) {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL(SoulMediaUtils.buildYouTubeThumbnailUrl(videoId)).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 5000
                        readTimeout = 5000
                        doInput = true
                    }
                    conn.inputStream.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }.getOrNull()
            }
            if (loaded != null) {
                YouTubeThumbCache.put(videoId, loaded)
                thumb = loaded
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (videoId != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF111827), Color(0xFF064E3B))))
                        .clickable { onPlayInApp(videoId) },
                    contentAlignment = Alignment.Center
                ) {
                    if (thumb != null) {
                        Image(
                            bitmap = thumb!!,
                            contentDescription = label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.28f))
                    )
                    Surface(
                        shape = CircleShape,
                        color = AlertRed,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = if (isBangla) "ভিডিও চালান" else "Play video",
                                tint = PureWhite,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (videoId != null) {
                    Button(
                        onClick = { onPlayInApp(videoId) },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald, contentColor = PureWhite),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(if (isBangla) "অ্যাপে দেখুন" else "Watch Here")
                    }
                }
                OutlinedButton(
                    onClick = {
                        val target = videoId?.let { SoulMediaUtils.buildYouTubeWatchUrl(it) } ?: videoUrl
                        openExternalHttpsUrl(context, target, isBangla)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Text(if (isBangla) "YouTube-এ খুলুন" else "Open Link")
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun YouTubePlayerDialog(
    videoId: String,
    title: String,
    isBangla: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val embedUrl = remember(videoId) { SoulMediaUtils.buildYouTubeEmbedUrl(videoId) }
    val watchUrl = remember(videoId) { SoulMediaUtils.buildYouTubeWatchUrl(videoId) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF0A0F14),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title.ifBlank { if (isBangla) "কোর্স ভিডিও" else "Course Video" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close video", tint = PureWhite)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black)
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = false
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val url = request?.url ?: return true
                                        val host = url.host?.lowercase().orEmpty()
                                        val allowed = host.endsWith("youtube-nocookie.com") || host.endsWith("youtube.com") || host.endsWith("googlevideo.com")
                                        return if (allowed && url.scheme.equals("https", true)) {
                                            false
                                        } else {
                                            if (url.scheme.equals("https", true)) {
                                                openExternalHttpsUrl(ctx, url.toString(), isBangla)
                                            }
                                            true
                                        }
                                    }
                                }
                                loadUrl(embedUrl)
                            }
                        },
                        onRelease = { webView ->
                            webView.stopLoading()
                            webView.loadUrl("about:blank")
                            webView.destroy()
                        }
                    )
                }
                Text(
                    text = if (isBangla) {
                        "ভিডিও এখানে চালু না হলে নিচের বাটনে ট্যাপ করে সরাসরি YouTube অ্যাপে দেখুন।"
                    } else {
                        "If video embedding is restricted by the uploader, tap below to open it directly on YouTube."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = PureWhite.copy(alpha = 0.72f)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { openExternalHttpsUrl(context, watchUrl, isBangla) },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                    ) {
                        Text(if (isBangla) "YouTube অ্যাপে দেখুন" else "Open in YouTube", color = PureWhite)
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald, contentColor = PureWhite),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                    ) {
                        Text(if (isBangla) "বন্ধ করুন" else "Close")
                    }
                }
            }
        }
    }
}

internal fun openExternalDialer(context: Context, phoneRaw: String, isBangla: Boolean) {
    val uriStr = SoulMediaUtils.buildDialUri(phoneRaw)
    if (uriStr == null) {
        Toast.makeText(context, if (isBangla) "সঠিক ফোন নাম্বার নেই" else "No valid phone number available", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse(uriStr)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }.onFailure {
        Toast.makeText(context, if (isBangla) "ডায়ালার খোলা যায়নি" else "Could not open phone dialer", Toast.LENGTH_SHORT).show()
    }
}

internal fun openExternalSms(context: Context, phoneRaw: String, body: String, isBangla: Boolean) {
    val uriStr = SoulMediaUtils.buildSmsUri(phoneRaw)
    if (uriStr == null) {
        Toast.makeText(context, if (isBangla) "সঠিক নাম্বার নেই" else "No valid phone number available", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(uriStr)).apply {
            putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }.onFailure {
        Toast.makeText(context, if (isBangla) "মেসেজ অ্যাপ খোলা যায়নি" else "Could not open messaging app", Toast.LENGTH_SHORT).show()
    }
}

internal fun openExternalWhatsApp(context: Context, phoneRaw: String, prefillText: String, isBangla: Boolean) {
    val waUrl = SoulMediaUtils.buildWhatsAppUrl(phoneRaw, prefillText)
    if (waUrl == null) {
        Toast.makeText(context, if (isBangla) "সঠিক WhatsApp নাম্বার নেই" else "No valid WhatsApp number available", Toast.LENGTH_SHORT).show()
        return
    }
    openExternalHttpsUrl(context, waUrl, isBangla)
}

internal fun openExternalHttpsUrl(context: Context, rawUrl: String, isBangla: Boolean) {
    if (!SoulMediaUtils.isValidHttpsUrl(rawUrl)) {
        Toast.makeText(context, if (isBangla) "নিরাপদ https লিংক পাওয়া যায়নি" else "Invalid or non-HTTPS link", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl.trim())).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }.onFailure {
        Toast.makeText(context, if (isBangla) "লিংক খোলার মতো অ্যাপ পাওয়া যায়নি" else "No app available to open this link", Toast.LENGTH_SHORT).show()
    }
}
