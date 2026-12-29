package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.util.Base64
import android.util.LruCache
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.example.data.local.MotivationMediaCacheManager
import com.example.data.remote.MotivationDoc
import com.example.hope.EmotionalMood
import com.example.ui.theme.AmberGold
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

object MotivationImageLoader {
    private val cache = object : LruCache<String, Bitmap>(16 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    suspend fun loadBitmap(rawUrl: String, context: Context? = null): Bitmap? = withContext(Dispatchers.IO) {
        val clean = rawUrl.trim()
        if (clean.isEmpty()) return@withContext null
        val cacheKey = clean.take(64) + "_" + clean.length
        cache.get(cacheKey)?.let { return@withContext it }

        val bmp = try {
            if (clean.startsWith("data:image", ignoreCase = true) && clean.contains("base64,")) {
                val b64 = clean.substringAfter("base64,")
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } else if (clean.startsWith("https://", ignoreCase = true)) {
                val cached = context?.let { MotivationMediaCacheManager.getCachedFile(it, clean, isVideo = false) }
                if (cached != null) {
                    BitmapFactory.decodeFile(cached.absolutePath)
                } else if (com.example.security.SafeUrlValidator.isSafeHttpsUrl(clean)) {
                    val conn = com.example.security.SafeUrlValidator.openSafeHttpsConnection(
                        rawUrl = clean,
                        connectTimeoutMs = 6000,
                        readTimeoutMs = 8000
                    ) ?: return@withContext null
                    try {
                        if (conn.responseCode in 200..299) {
                            conn.inputStream.use { input -> BitmapFactory.decodeStream(input) }
                        } else null
                    } finally {
                        conn.disconnect()
                    }
                } else null
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
        if (bmp != null) cache.put(cacheKey, bmp)
        bmp
    }

    /**
     * Compresses a user-selected gallery image into a small inline Base64 JPEG data URI
     * (max ~135KB raw JPEG -> ~180KB Base64) so it stores directly in Firestore with
     * zero Firebase Storage cost.
     */
    suspend fun encodeUriToCompactDataUri(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@withContext Result.failure(IllegalStateException("Could not open photo."))
                val original = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                    ?: return@withContext Result.failure(IllegalStateException("Unsupported image format."))

                val maxSide = 720
                val scale = minOf(
                    1f,
                    maxSide.toFloat() / maxOf(original.width, original.height).toFloat()
                )
                val scaled = if (scale < 0.99f) {
                    Bitmap.createScaledBitmap(
                        original,
                        (original.width * scale).toInt().coerceAtLeast(1),
                        (original.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    original
                }

                var quality = 70
                var compressed: ByteArray
                val out = ByteArrayOutputStream()
                do {
                    out.reset()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    compressed = out.toByteArray()
                    quality -= 10
                } while (compressed.size > 140_000 && quality >= 25)

                if (scaled !== original) original.recycle()
                scaled.recycle()

                if (compressed.size > 155_000) {
                    return@withContext Result.failure(
                        IllegalStateException("Image too large. Choose a simpler photo or paste an HTTPS URL.")
                    )
                }
                val b64 = Base64.encodeToString(compressed, Base64.NO_WRAP)
                Result.success("data:image/jpeg;base64,$b64")
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}

private fun parseAccentColor(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(com.example.security.SafeUrlValidator.sanitizeAccentHex(hex)))
}.getOrDefault(GuardGreen)

/**
 * Consent-First Smart Motivation Intervention Display.
 * Supports FULLSCREEN modal and FLOATING overlay modes, offline cached image/audio/video,
 * Pause/Play/Listen Later/Save/Close controls, and never auto-plays audio/video without consent.
 */
@Composable
fun MotivationPopupOverlay(
    motivation: MotivationDoc,
    isPreview: Boolean = false,
    forceFloating: Boolean = false,
    isSaved: Boolean = false,
    isListenLater: Boolean = false,
    onToggleSave: (() -> Unit)? = null,
    onListenLater: (() -> Unit)? = null,
    onMediaStarted: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = remember(motivation.accentHex) { parseAccentColor(motivation.accentHex) }
    val isFloating = forceFloating || motivation.displayMode.equals("FLOATING", ignoreCase = true)

    val totalSeconds = if (isFloating) 0 else motivation.requireViewSeconds.coerceIn(0, 120)
    var remainingSeconds by remember(motivation.id, totalSeconds) { mutableIntStateOf(totalSeconds) }
    var isMuted by remember(motivation.id) { mutableStateOf(false) }
    var loadedBitmap by remember(motivation.imageUrl) { mutableStateOf<Bitmap?>(null) }

    val hasVideo = com.example.security.SafeUrlValidator.isSafeHttpsUrl(motivation.videoUrl)
    val hasAudioUrl = com.example.security.SafeUrlValidator.isSafeHttpsUrl(motivation.audioUrl)
    val hasVoiceReadout = motivation.speakMessageAloud && motivation.resolvedMessage().isNotBlank()
    val hasAnyMedia = hasVideo || hasAudioUrl || hasVoiceReadout

    // Consent-first: NEVER force-start audio/video when requireConsentPlay is true
    var userApprovedPlay by remember(motivation.id) { mutableStateOf(!motivation.requireConsentPlay && !isPreview && false) }
    var isPlaying by remember(motivation.id) { mutableStateOf(false) }
    var cachedVideoUri by remember(motivation.videoUrl) { mutableStateOf<Uri?>(null) }
    var cachedAudioPath by remember(motivation.audioUrl) { mutableStateOf<String?>(null) }
    var cacheNote by remember(motivation.id) { mutableStateOf<String?>(null) }

    // Block back-press only during mandatory fullscreen countdown
    BackHandler(enabled = true) {
        if (remainingSeconds <= 0 || isPreview || isFloating) {
            onDismiss()
        }
    }

    LaunchedEffect(motivation.imageUrl) {
        loadedBitmap = if (motivation.imageUrl.isNotBlank()) {
            MotivationImageLoader.loadBitmap(motivation.imageUrl, context)
        } else {
            null
        }
    }

    LaunchedEffect(motivation.id, motivation.videoUrl, motivation.audioUrl, motivation.autoDownload) {
        if (motivation.autoDownload) {
            if (hasVideo) {
                val existing = MotivationMediaCacheManager.getCachedUri(context, motivation.videoUrl, isVideo = true)
                if (existing != null) {
                    cachedVideoUri = existing
                    cacheNote = "Offline copy ready"
                } else if (!isPreview) {
                    scope.launch {
                        MotivationMediaCacheManager.downloadIfNeeded(context, motivation.videoUrl, isVideo = true)
                            .onSuccess {
                                cachedVideoUri = Uri.fromFile(it)
                                cacheNote = "Downloaded offline"
                            }
                    }
                }
            }
            if (hasAudioUrl) {
                val existing = MotivationMediaCacheManager.getCachedFile(context, motivation.audioUrl, isVideo = false)
                if (existing != null) {
                    cachedAudioPath = existing.absolutePath
                    cacheNote = "Offline audio ready"
                } else if (!isPreview) {
                    scope.launch {
                        MotivationMediaCacheManager.downloadIfNeeded(context, motivation.audioUrl, isVideo = false)
                            .onSuccess {
                                cachedAudioPath = it.absolutePath
                                cacheNote = "Audio saved offline"
                            }
                    }
                }
            }
        }
    }

    LaunchedEffect(motivation.id, totalSeconds) {
        remainingSeconds = totalSeconds
        while (remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
        }
    }

    // Consent-first Audio / Chime / TTS Engine
    DisposableEffect(motivation.id, isMuted, userApprovedPlay, isPlaying, cachedAudioPath) {
        var mediaPlayer: MediaPlayer? = null
        var tts: TextToSpeech? = null
        var toneGen: ToneGenerator? = null

        if (!isMuted && userApprovedPlay && isPlaying) {
            val preset = motivation.soundPreset.uppercase(Locale.US)
            if (preset != "NONE" && !hasVideo) {
                try {
                    val toneType = when (preset) {
                        "GENTLE" -> ToneGenerator.TONE_PROP_ACK
                        "BELL" -> ToneGenerator.TONE_PROP_BEEP2
                        else -> ToneGenerator.TONE_PROP_BEEP
                    }
                    toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 48).apply {
                        startTone(toneType, 220)
                    }
                } catch (_: Exception) {
                }
            }

            if (hasAudioUrl && !hasVideo) {
                try {
                    val src = cachedAudioPath ?: motivation.audioUrl.trim()
                    mediaPlayer = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .build()
                        )
                        setDataSource(src)
                        setOnPreparedListener { mp -> mp.start() }
                        setOnCompletionListener { isPlaying = false }
                        setOnErrorListener { _, _, _ -> isPlaying = false; true }
                        prepareAsync()
                    }
                } catch (_: Exception) {
                    isPlaying = false
                }
            } else if (hasVoiceReadout && !hasVideo) {
                try {
                    val spoken = "${motivation.title}. ${motivation.resolvedMessage()}"
                    tts = TextToSpeech(context) { status ->
                        if (status == TextToSpeech.SUCCESS) {
                            val lang = if (spoken.any { it in '\u0980'..'\u09FF' }) {
                                Locale("bn", "BD")
                            } else {
                                Locale.US
                            }
                            tts?.language = lang
                            tts?.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, "mot_${motivation.id}")
                        }
                    }
                } catch (_: Exception) {
                }
            }
        }

        onDispose {
            try { mediaPlayer?.stop(); mediaPlayer?.release() } catch (_: Exception) {}
            try { tts?.stop(); tts?.shutdown() } catch (_: Exception) {}
            try { toneGen?.release() } catch (_: Exception) {}
        }
    }

    val progressTarget = if (totalSeconds <= 0) 1f else {
        ((totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    }
    val smoothProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 850, easing = LinearEasing),
        label = "motivation_countdown_ring"
    )
    val canDismiss = remainingSeconds <= 0 || isPreview || isFloating

    if (isFloating) {
        // Compact Floating Overlay Banner anchored cleanly at bottom-center
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(98f)
                .padding(horizontal = 16.dp, vertical = 28.dp)
                .testTag("motivation_floating_overlay"),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xF50E171D),
                border = BorderStroke(1.2.dp, accent.copy(alpha = 0.7f)),
                shadowElevation = 16.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                            Text(
                                text = motivation.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = Color.White.copy(alpha = 0.85f))
                        }
                    }

                    Text(
                        text = motivation.resolvedMessage(),
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = Color(0xFFD6E4E8),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasAnyMedia) {
                            Button(
                                onClick = {
                                    if (!userApprovedPlay) {
                                        userApprovedPlay = true
                                        isPlaying = true
                                        onMediaStarted?.invoke()
                                    } else {
                                        isPlaying = !isPlaying
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF061611)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isPlaying) "Pause" else "Listen", fontWeight = FontWeight.Bold)
                            }
                        }
                        if (onListenLater != null) {
                            OutlinedButton(
                                onClick = onListenLater,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isListenLater) "Queued" else "Later", color = Color.White)
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                            Text("Close", color = accent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        return
    }

    // Full-Screen Motivation Intervention Interface
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(99f)
            .background(Color(0xEB05090D))
            .padding(horizontal = 20.dp, vertical = 24.dp)
            .testTag("motivation_popup_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .heightIn(max = 720.dp),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF0E171D),
            border = BorderStroke(
                1.5.dp,
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.8f), AmberGold.copy(alpha = 0.6f), accent.copy(alpha = 0.4f))
                )
            ),
            shadowElevation = 20.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Hero Media Area (Video after consent, Image, or Gradient Banner)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(
                            when {
                                hasVideo && userApprovedPlay && isPlaying -> 230.dp
                                loadedBitmap != null -> 220.dp
                                else -> 132.dp
                            }
                        )
                        .background(
                            Brush.verticalGradient(listOf(accent.copy(alpha = 0.4f), Color(0xFF0E171D)))
                        )
                ) {
                    if (hasVideo && userApprovedPlay && isPlaying) {
                        val videoUri = remember(cachedVideoUri, motivation.videoUrl) {
                            cachedVideoUri ?: Uri.parse(motivation.videoUrl.trim())
                        }
                        var activeVideoView by remember { mutableStateOf<VideoView?>(null) }
                        DisposableEffect(videoUri) {
                            onDispose {
                                runCatching { activeVideoView?.stopPlayback() }
                                activeVideoView = null
                            }
                        }
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    activeVideoView = this
                                    val ctrl = MediaController(ctx)
                                    ctrl.setAnchorView(this)
                                    setMediaController(ctrl)
                                    setVideoURI(videoUri)
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = false
                                        if (isMuted) mp.setVolume(0f, 0f)
                                        start()
                                    }
                                    setOnErrorListener { _, _, _ ->
                                        isPlaying = false
                                        cacheNote = "Video could not be played"
                                        true
                                    }
                                    setOnCompletionListener { isPlaying = false }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        val bmp = loadedBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = motivation.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent, Color(0xFF0E171D))
                                        )
                                    )
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = accent.copy(alpha = 0.95f),
                                modifier = Modifier
                                    .size(54.dp)
                                    .align(Alignment.Center)
                            )
                        }
                    }

                    // Top bar badges + Mute + Save + Countdown Ring
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = when {
                                    isPreview -> "PREVIEW"
                                    motivation.campaignName.isNotBlank() -> motivation.campaignName.uppercase(Locale.US).take(16)
                                    motivation.category.isNotBlank() -> motivation.category.replace("_", " ").uppercase(Locale.US)
                                    else -> "HOPE & MOTIVATION"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp
                                ),
                                color = accent,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onToggleSave != null) {
                                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                                    IconButton(
                                        onClick = onToggleSave,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = if (isSaved) Icons.Rounded.Star else Icons.Rounded.FavoriteBorder,
                                            contentDescription = if (isSaved) "Remove saved" else "Save",
                                            tint = if (isSaved) AmberGold else Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                                IconButton(
                                    onClick = { isMuted = !isMuted },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.GraphicEq,
                                        contentDescription = if (isMuted) "Unmute" else "Mute",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawArc(
                                        color = Color.White.copy(alpha = 0.2f),
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = if (canDismiss) accent else AmberGold,
                                        startAngle = -90f,
                                        sweepAngle = smoothProgress * 360f,
                                        useCenter = false,
                                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                                if (canDismiss) {
                                    IconButton(
                                        onClick = onDismiss,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("motivation_close_icon")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Close Motivation",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "${remainingSeconds}s",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = AmberGold
                                    )
                                }
                            }
                        }
                    }
                }

                // Body Copy & Consent-First Media Controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = motivation.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = motivation.resolvedMessage(),
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp),
                        color = Color(0xFFD6E4E8),
                        textAlign = TextAlign.Center
                    )

                    val src = motivation.resolvedSource()
                    if (src.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "— $src",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFE6FFF5),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Consent-first playback panel (never auto-plays without tap)
                    if (hasAnyMedia) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF15232B),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.09f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when {
                                            hasVideo -> "Motivational Video"
                                            hasAudioUrl -> "Voice / Audio Message"
                                            else -> "Voice Readout (TTS)"
                                        },
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = cacheNote ?: if (!isPlaying) "Tap Play when you're ready" else "Playing now • Tap to pause",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF9CB4BD)
                                    )
                                }
                                Button(
                                    onClick = {
                                        if (!userApprovedPlay) {
                                            userApprovedPlay = true
                                            isPlaying = true
                                            onMediaStarted?.invoke()
                                        } else {
                                            isPlaying = !isPlaying
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF061611)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Stop" else "Play",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isPlaying) "Pause" else "Play", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (onListenLater != null) {
                            OutlinedButton(
                                onClick = onListenLater,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isListenLater) "Saved Later" else "Later", color = Color.White, maxLines = 1)
                            }
                        }

                        Button(
                            enabled = canDismiss,
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = Color(0xFF061611),
                                disabledContainerColor = Color(0xFF1F2E35),
                                disabledContentColor = Color(0xFF91A6AD)
                            ),
                            modifier = Modifier
                                .weight(1.5f)
                                .height(50.dp)
                                .testTag("motivation_dismiss_button")
                        ) {
                            if (!canDismiss) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reflect ${remainingSeconds}s", fontWeight = FontWeight.Bold, maxLines = 1)
                            } else {
                                Text(
                                    text = if (isPreview) "Close Preview" else "Continue",
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Gentle, privacy-first Emotional Check-In prompt ("তোমার কি মন খারাপ?").
 * Never diagnoses mental health from usage — always lets the user choose how they feel.
 */
@Composable
fun EmotionalCheckInOverlay(
    language: String,
    onSelectMood: (EmotionalMood) -> Unit,
    onDismiss: () -> Unit
) {
    val isBn = language.startsWith("bn", ignoreCase = true)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(97f)
            .background(Color(0xDD060B0F))
            .padding(20.dp)
            .testTag("emotional_checkin_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF0E181E),
            border = BorderStroke(1.2.dp, GuardGreen.copy(alpha = 0.55f)),
            shadowElevation = 18.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBn) "তোমার কি মন খারাপ?" else "How is your heart today?",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Text(
                    text = if (isBn) {
                        "এটি শুধু তোমার নিজের অনুভূতি জানার একটি শান্ত জায়গা। তোমার উত্তর সম্পূর্ণ ব্যক্তিগত।"
                    } else {
                        "SOLDIER never guesses your mood from phone usage. Choose what fits best right now — 100% private."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFA7BEC7)
                )

                EmotionalMood.entries.forEach { mood ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectMood(mood) }
                            .testTag("checkin_mood_${mood.code}"),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF15252E),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(text = mood.emoji, fontSize = 22.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) mood.labelBn else mood.labelEn,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = if (isBn) mood.labelEn else mood.labelBn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF93ACB6)
                                )
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = GuardGreen)
                        }
                    }
                }
            }
        }
    }
}
