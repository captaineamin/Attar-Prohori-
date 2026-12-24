package com.example.alarm

import android.Manifest
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.protection.PermissionHelper
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.AlertRedSoft
import com.example.ui.theme.BorderLight
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.ProtectionCardBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceSoft
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Embedded 100% offline CameraX + ZXing QR code scanner used in both
 * AlarmRingActivity (Step 2 mandatory dismissal) and AlarmScreen (Test QR Scanner).
 */
@Composable
fun OfflineQrScannerView(
    modifier: Modifier = Modifier,
    expectedPayload: String = WakeUpQrEngine.UNIVERSAL_QR_PAYLOAD,
    permissionRationaleText: String = "Allow camera access so Attar Prohori can scan your printed Wake-Up QR poster completely offline.",
    wrongQrText: String = "Wrong QR code — scan your Attar Prohori Wake-Up Poster.",
    verifiedBannerText: String = "QR Verified! Alarm Cleared.",
    scannerHintText: String = "Point camera at your printed Attar Prohori QR Poster",
    onValidQrScanned: () -> Unit,
    onPermissionDialogActiveChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember { mutableStateOf(PermissionHelper.isCameraGranted(context)) }
    var torchEnabled by remember { mutableStateOf(false) }
    var hasFlashUnit by remember { mutableStateOf(false) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var wrongQrBanner by remember { mutableStateOf<String?>(null) }
    val wrongQrAtMillis = remember { AtomicLong(0L) }
    val verifiedGate = remember(expectedPayload) { AtomicBoolean(false) }
    var verifiedMatched by remember(expectedPayload) { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onPermissionDialogActiveChange(false)
        hasCameraPermission = granted || PermissionHelper.isCameraGranted(context)
    }

    LaunchedEffect(Unit) {
        hasCameraPermission = PermissionHelper.isCameraGranted(context)
        if (!hasCameraPermission) {
            onPermissionDialogActiveChange(true)
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (!hasCameraPermission) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, BorderLight)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_qr_scanner),
                    contentDescription = "Camera permission needed",
                    tint = NeonBlueSoft,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = "Camera Access Required for QR Verification",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = permissionRationaleText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = {
                        onPermissionDialogActiveChange(true)
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("grant_camera_qr_button")
                ) {
                    Text("Allow Camera Access", color = PureWhite, fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(lifecycleOwner, hasCameraPermission) {
        var isDisposed = false
        var activeProvider: ProcessCameraProvider? = null
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)

        cameraProviderFuture.addListener({
            try {
                val provider = cameraProviderFuture.get()
                if (isDisposed || analyzerExecutor.isShutdown) {
                    runCatching { provider.unbindAll() }
                    return@addListener
                }
                activeProvider = provider
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val resolutionSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(1280, 720),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    .build()
                val imageAnalysis = ImageAnalysis.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                imageAnalysis.setAnalyzer(analyzerExecutor) { imageProxy ->
                    try {
                        if (!verifiedGate.get()) {
                            val decoded = WakeUpQrEngine.decodeImageProxy(imageProxy)
                            if (decoded != null) {
                                if (decoded.trim() == expectedPayload) {
                                    if (verifiedGate.compareAndSet(false, true)) {
                                        mainExecutor.execute {
                                            verifiedMatched = true
                                            wrongQrBanner = null
                                            torchEnabled = false
                                            runCatching { cameraRef?.cameraControl?.enableTorch(false) }
                                            runCatching { activeProvider?.unbindAll() }
                                            onValidQrScanned()
                                        }
                                    }
                                } else {
                                    val now = System.currentTimeMillis()
                                    val prev = wrongQrAtMillis.get()
                                    if (now - prev > 1600L && wrongQrAtMillis.compareAndSet(prev, now)) {
                                        mainExecutor.execute {
                                            wrongQrBanner = wrongQrText
                                        }
                                    }
                                }
                            }
                        }
                    } finally {
                        imageProxy.close()
                    }
                }

                provider.unbindAll()
                val selector = when {
                    runCatching { provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) }.getOrDefault(false) ->
                        CameraSelector.DEFAULT_BACK_CAMERA
                    runCatching { provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) }.getOrDefault(false) ->
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    else -> provider.availableCameraInfos.firstOrNull()?.cameraSelector ?: CameraSelector.DEFAULT_BACK_CAMERA
                }
                val camera = provider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    imageAnalysis
                )
                cameraRef = camera
                hasFlashUnit = camera.cameraInfo.hasFlashUnit()
                cameraError = null
            } catch (e: Exception) {
                cameraError = e.localizedMessage ?: "Unable to open camera"
            }
        }, mainExecutor)

        onDispose {
            isDisposed = true
            runCatching { cameraRef?.cameraControl?.enableTorch(false) }
            runCatching { activeProvider?.unbindAll() }
            runCatching { analyzerExecutor.shutdown() }
            cameraRef = null
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0F172A))
        ) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            // Crisp scan reticle overlay
            val reticleColor = when {
                verifiedMatched -> GuardGreen
                wrongQrBanner != null -> AlertRed
                else -> NeonBlue
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val frameSize = size.minDimension * 0.64f
                val left = (size.width - frameSize) / 2f
                val top = (size.height - frameSize) / 2f
                val right = left + frameSize
                val bottom = top + frameSize
                val cornerLen = 30.dp.toPx()
                val stroke = 4.dp.toPx()

                // Dim outside reticle slightly
                val scrim = Color.Black.copy(alpha = 0.34f)
                drawRect(color = scrim, topLeft = Offset.Zero, size = androidx.compose.ui.geometry.Size(size.width, top))
                drawRect(color = scrim, topLeft = Offset(0f, bottom), size = androidx.compose.ui.geometry.Size(size.width, size.height - bottom))
                drawRect(color = scrim, topLeft = Offset(0f, top), size = androidx.compose.ui.geometry.Size(left, frameSize))
                drawRect(color = scrim, topLeft = Offset(right, top), size = androidx.compose.ui.geometry.Size(size.width - right, frameSize))

                // Top-left bracket
                drawLine(reticleColor, Offset(left, top + cornerLen), Offset(left, top), stroke, StrokeCap.Round)
                drawLine(reticleColor, Offset(left, top), Offset(left + cornerLen, top), stroke, StrokeCap.Round)
                // Top-right bracket
                drawLine(reticleColor, Offset(right - cornerLen, top), Offset(right, top), stroke, StrokeCap.Round)
                drawLine(reticleColor, Offset(right, top), Offset(right, top + cornerLen), stroke, StrokeCap.Round)
                // Bottom-left bracket
                drawLine(reticleColor, Offset(left, bottom - cornerLen), Offset(left, bottom), stroke, StrokeCap.Round)
                drawLine(reticleColor, Offset(left, bottom), Offset(left + cornerLen, bottom), stroke, StrokeCap.Round)
                // Bottom-right bracket
                drawLine(reticleColor, Offset(right - cornerLen, bottom), Offset(right, bottom), stroke, StrokeCap.Round)
                drawLine(reticleColor, Offset(right, bottom - cornerLen), Offset(right, bottom), stroke, StrokeCap.Round)
            }

            if (hasFlashUnit) {
                Surface(
                    onClick = {
                        val next = !torchEnabled
                        torchEnabled = next
                        runCatching { cameraRef?.cameraControl?.enableTorch(next) }
                    },
                    shape = CircleShape,
                    color = if (torchEnabled) NeonBlue else Color.Black.copy(alpha = 0.62f),
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp)
                        .size(48.dp)
                        .testTag("qr_torch_toggle_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_flashlight),
                            contentDescription = if (torchEnabled) "Turn off flashlight" else "Turn on flashlight",
                            tint = PureWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            if (verifiedMatched) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = ProtectionCardBg,
                    border = BorderStroke(1.5.dp, GuardGreen)
                ) {
                    Text(
                        text = verifiedBannerText,
                        color = GuardGreen,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                    )
                }
            }
        }

        AnimatedVisibility(visible = wrongQrBanner != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = AlertRedBg,
                border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.45f))
            ) {
                Text(
                    text = wrongQrBanner.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AlertRedSoft,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        AnimatedVisibility(visible = cameraError != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = SurfaceSoft,
                border = BorderStroke(1.dp, BorderLight)
            ) {
                Text(
                    text = cameraError.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AlertRedSoft,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_qr_scanner),
                contentDescription = null,
                tint = NeonBlueSoft,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = scannerHintText,
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
