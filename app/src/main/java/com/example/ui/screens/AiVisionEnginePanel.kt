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
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.LiteRtModelProfile
import com.example.engine.LiteRtVisionRuntime
import com.example.engine.VisionModelDecoders
import com.example.engine.VisualShieldConfig
import com.example.i18n.LocalAppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 100% Free Open-Source On-Device Vision Engine panel.
 * Automatically loads the bundled Apache-2.0 `nsfw.tflite` model on-device (zero server cost,
 * zero API keys, zero cloud uploads) and allows optional custom `.tflite` import via SAF.
 */
@Composable
fun AiVisionEnginePanel(
    config: VisualShieldConfig,
    onSaveConfig: (VisualShieldConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val strings = LocalAppStrings.current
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
        } else {
            runtime.ensureBuiltinModelLoaded()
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
                            importedModelSha256 = ready.sha256Hex,
                            onlineCloudConsentGranted = false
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
            statusMessage = "Running 100% free local scan..."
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

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f)),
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
                    contentDescription = "Open-source vision shield",
                    tint = cs.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = strings.visionEngineTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
            }

            // Free Open-Source Guarantee Badge
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.primaryContainer,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.visionOpenSourceBadge,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = cs.onPrimaryContainer
                        )
                        Text(
                            text = strings.visionOpenSourceSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // Runtime Status & Custom .tflite Controls
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surfaceContainer,
                border = BorderStroke(1.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val stateLabel = when (val st = runtimeState) {
                        is LiteRtVisionRuntime.RuntimeState.Ready ->
                            "Active • ${st.modelName} (${st.accelerator})"
                        is LiteRtVisionRuntime.RuntimeState.Loading ->
                            "Loading ${st.modelName}..."
                        is LiteRtVisionRuntime.RuntimeState.Error ->
                            "Fallback Active (Heuristic) • ${st.message}"
                        LiteRtVisionRuntime.RuntimeState.HeuristicFallback ->
                            "Preparing bundled Open NSFW model..."
                    }
                    Text(
                        text = stateLabel,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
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
                                        runtime.ensureBuiltinModelLoaded()
                                        statusMessage = "Switched back to built-in Open NSFW model."
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("vs_remove_tflite_btn")
                            ) {
                                Text("Use Built-In")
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
                        Text(strings.visionTestScanBtn)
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
