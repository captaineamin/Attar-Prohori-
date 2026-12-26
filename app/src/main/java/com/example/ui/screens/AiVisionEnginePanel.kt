package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.LiteRtModelProfile
import com.example.engine.LiteRtVisionRuntime
import com.example.engine.VisionEngineMode
import com.example.engine.VisionModelDecoders
import com.example.engine.VisualShieldConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Offline LiteRT 2.3.0 (YOLOv8 / TFLite Classifier) + Online Hybrid AI Engine panel.
 * Uses zero-permission SAF (`OpenDocument`) for `.tflite` import and Android Photo Picker
 * (`PickVisualMedia`) for on-device test scanning.
 */
@Composable
fun AiVisionEnginePanel(
    config: VisualShieldConfig,
    onSaveConfig: (VisualShieldConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val runtime = remember(context) { LiteRtVisionRuntime.getInstance(context) }
    val runtimeState by runtime.state.collectAsStateWithLifecycle()

    var statusMessage by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }
    var lastScanResult by remember { mutableStateOf<VisionModelDecoders.VisionScanResult?>(null) }

    LaunchedEffect(config.importedModelPath, config.modelProfile) {
        if (config.importedModelPath.isNotBlank()) {
            runtime.loadModel(
                filePath = config.importedModelPath,
                modelName = config.importedModelName.ifBlank { "custom.tflite" },
                profile = config.modelProfile
            )
        }
    }

    val modelPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isBusy = true
            statusMessage = "Validating .tflite FlatBuffer & SHA-256..."
            val importResult = runtime.importModelFromUri(uri)
            importResult.onSuccess { info ->
                val loadResult = runtime.loadModel(info.filePath, info.displayName, config.modelProfile)
                loadResult.onSuccess { ready ->
                    onSaveConfig(
                        config.copy(
                            importedModelPath = ready.modelPath,
                            importedModelName = ready.modelName,
                            importedModelSha256 = ready.sha256Hex
                        )
                    )
                    statusMessage = "Loaded ${ready.modelName} on ${ready.accelerator}."
                }.onFailure { err ->
                    statusMessage = err.localizedMessage ?: "Model failed LiteRT compilation."
                }
            }.onFailure { err ->
                statusMessage = err.localizedMessage ?: "Invalid .tflite file."
            }
            isBusy = false
        }
    }

    val photoScanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isBusy = true
            statusMessage = "Running local AI vision scan..."
            val scanOutcome = withContext(Dispatchers.IO) {
                decodeBitmapFromUri(context, uri)?.let { bmp ->
                    try {
                        runtime.analyzeBitmap(bmp, config)
                    } finally {
                        bmp.recycle()
                    }
                }
            }
            if (scanOutcome != null) {
                lastScanResult = scanOutcome
                statusMessage = "${scanOutcome.source}: ${scanOutcome.summary}"
            } else {
                statusMessage = "Could not decode selected image."
            }
            isBusy = false
        }
    }

    val onlineAvailability = remember(runtime.onlineProvider) {
        runtime.onlineProvider.availability()
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("visual_shield_ai_engine_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "AI engine mode",
                    tint = cs.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "AI Vision Engine (Offline & Online)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
            }

            // 3-Way Offline / Hybrid / Online Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VisionEngineMode.entries.forEach { mode ->
                    FilterChip(
                        selected = config.visionEngineMode == mode,
                        onClick = { onSaveConfig(config.copy(visionEngineMode = mode)) },
                        label = { Text(mode.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("vs_engine_mode_${mode.code.lowercase()}")
                    )
                }
            }
            Text(
                text = config.visionEngineMode.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )

            // Offline LiteRT / YOLOv8 Model Section
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val stateLabel = when (val st = runtimeState) {
                        is LiteRtVisionRuntime.RuntimeState.Ready ->
                            "LiteRT Ready • ${st.modelName} (${st.accelerator})"
                        is LiteRtVisionRuntime.RuntimeState.Loading ->
                            "Loading ${st.modelName}..."
                        is LiteRtVisionRuntime.RuntimeState.Error ->
                            "Model Error: ${st.message}"
                        LiteRtVisionRuntime.RuntimeState.HeuristicFallback ->
                            "Active Fallback: On-Device Heuristic (Import .tflite for YOLOv8/NSFW)"
                    }
                    Text(
                        text = "Offline LiteRT Runtime (Play Services)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    Text(
                        text = stateLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (runtimeState is LiteRtVisionRuntime.RuntimeState.Ready) cs.primary else cs.onSurfaceVariant
                    )
                    if (config.importedModelSha256.isNotBlank()) {
                        Text(
                            text = "SHA-256: ${config.importedModelSha256.take(16)}...",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LiteRtModelProfile.entries.forEach { profile ->
                            FilterChip(
                                selected = config.modelProfile == profile,
                                onClick = { onSaveConfig(config.copy(modelProfile = profile)) },
                                label = {
                                    Text(
                                        text = if (profile == LiteRtModelProfile.YOLOV8_DETECTOR) "YOLOv8" else "Classifier",
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("vs_model_profile_${profile.code.lowercase()}")
                            )
                        }
                    }

                    val pctThreshold = (config.modelConfidenceThreshold * 100f).toInt()
                    Text(
                        text = "Detection Threshold: $pctThreshold%",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.primary
                    )
                    Slider(
                        value = config.modelConfidenceThreshold.coerceIn(0.20f, 0.95f),
                        onValueChange = { onSaveConfig(config.copy(modelConfidenceThreshold = it.coerceIn(0.20f, 0.95f))) },
                        valueRange = 0.20f..0.95f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { modelPickerLauncher.launch(arrayOf("*/*")) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("vs_import_tflite_btn")
                        ) {
                            Text("Import .tflite", maxLines = 1)
                        }
                        if (config.importedModelPath.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        runtime.removeActiveModel()
                                        onSaveConfig(
                                            config.copy(
                                                importedModelPath = "",
                                                importedModelName = "",
                                                importedModelSha256 = ""
                                            )
                                        )
                                        statusMessage = "Removed custom model; heuristic fallback active."
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("vs_remove_tflite_btn")
                            ) {
                                Text("Remove")
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            photoScanLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("vs_test_photo_scan_btn")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Test Scan Photo Locally")
                    }
                }
            }

            // Online Cloud AI Verification Section
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val onlineReady = onlineAvailability is VisionModelDecoders.OnlineVisionAvailability.Available
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (onlineReady) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                            contentDescription = "Online cloud AI status",
                            tint = if (onlineReady) cs.primary else cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (onlineReady) "Online Cloud AI Ready" else "Online Cloud AI Pending Setup",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                    }
                    Text(
                        text = when (onlineAvailability) {
                            VisionModelDecoders.OnlineVisionAvailability.Available ->
                                "Firebase AI Logic vision verification is enabled for Hybrid/Online modes."
                            is VisionModelDecoders.OnlineVisionAvailability.PendingSetup ->
                                onlineAvailability.reason
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Allow Cloud Verification (Opt-In)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onSurface
                            )
                            Text(
                                text = "Sends downscaled thumbnail only when uncertain",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.onlineCloudConsentGranted,
                            onCheckedChange = { onSaveConfig(config.copy(onlineCloudConsentGranted = it)) },
                            modifier = Modifier.testTag("vs_online_consent_switch")
                        )
                    }
                }
            }

            if (isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            if (statusMessage.isNotBlank()) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (lastScanResult?.flagged == true) cs.error else cs.primary
                )
            }
        }
    }
}

private fun decodeBitmapFromUri(context: android.content.Context, uri: Uri): Bitmap? {
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setTargetSampleSize(2)
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }
    }.getOrNull()
}
