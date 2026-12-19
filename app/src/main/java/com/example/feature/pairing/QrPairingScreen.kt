package com.example.feature.pairing

import android.Manifest
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.common.FormatUtils
import com.example.core.designsystem.AirLinkBackground
import com.example.core.designsystem.AirLinkLogoBadge
import com.example.core.designsystem.AirLinkThemeTokens
import com.example.core.designsystem.AirLinkTopBar
import com.example.core.designsystem.ElectricBlue
import com.example.core.designsystem.GlowLavender
import com.example.core.designsystem.GradientPillButton
import com.example.core.designsystem.JetBrainsMono
import com.example.core.designsystem.SecondaryPillButton
import com.example.core.permissions.PermissionManager
import com.example.core.qr.QrCodeEngine
import com.example.domain.models.QrPairingPayload
import kotlinx.coroutines.delay
import java.util.concurrent.Executors

@Composable
fun QrPairingScreen(
    qrString: String?,
    qrPayload: QrPairingPayload?,
    validationError: String?,
    pendingMatch: Pair<QrPairingPayload, String>?,
    darkTheme: Boolean,
    onBack: () -> Unit,
    onRefreshQr: () -> Unit,
    onQrScanned: (String) -> Unit,
    onConfirmPairing: () -> Unit,
    onDismissMatch: () -> Unit
) {
    val context = LocalContext.current
    var scanMode by remember { mutableStateOf(false) }
    var hasCameraPerm by remember { mutableStateOf(PermissionManager.hasCameraPermission(context)) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPerm = granted
        if (granted) scanMode = true
    }

    LaunchedEffect(Unit) {
        if (qrString == null) onRefreshQr()
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
            if (qrPayload != null && qrPayload.expiresAtMillis <= nowMillis) {
                onRefreshQr()
            }
        }
    }

    val qrBitmap: Bitmap? = remember(qrString) {
        qrString?.let { runCatching { QrCodeEngine.generateQrBitmap(it, 720) }.getOrNull() }
    }

    val tokens = AirLinkThemeTokens.current
    AirLinkBackground(darkTheme = darkTheme) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AirLinkTopBar(
                title = "Connect with QR",
                onBack = onBack,
                trailing = {
                    if (!scanMode) {
                        IconButton(
                            onClick = onRefreshQr,
                            modifier = Modifier.testTag("qr_refresh_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate QR", tint = MaterialTheme.colorScheme.onBackground)
                        }
                    } else {
                        Spacer(Modifier.size(48.dp))
                    }
                }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val qrAnim = rememberInfiniteTransition(label = "qrAnim")
                val bracketAlpha by qrAnim.animateFloat(
                    initialValue = 0.65f,
                    targetValue = 1.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1600, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "bracketAlpha"
                )
                val scanLineY by qrAnim.animateFloat(
                    initialValue = 0.12f,
                    targetValue = 0.88f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(2000, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "scanLineY"
                )

                Box(
                    modifier = Modifier.size(282.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Pulsing glowing purple corner brackets matching reference
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val len = 36.dp.toPx()
                        val stroke = 5.5.dp.toPx()
                        val c = GlowLavender.copy(alpha = bracketAlpha)
                        drawLine(c, Offset(0f, len), Offset(0f, 12.dp.toPx()), stroke, StrokeCap.Round)
                        drawLine(c, Offset(12.dp.toPx(), 0f), Offset(len, 0f), stroke, StrokeCap.Round)
                        drawLine(c, Offset(size.width - len, 0f), Offset(size.width - 12.dp.toPx(), 0f), stroke, StrokeCap.Round)
                        drawLine(c, Offset(size.width, 12.dp.toPx()), Offset(size.width, len), stroke, StrokeCap.Round)
                        drawLine(c, Offset(0f, size.height - len), Offset(0f, size.height - 12.dp.toPx()), stroke, StrokeCap.Round)
                        drawLine(c, Offset(12.dp.toPx(), size.height), Offset(len, size.height), stroke, StrokeCap.Round)
                        drawLine(c, Offset(size.width - len, size.height), Offset(size.width - 12.dp.toPx(), size.height), stroke, StrokeCap.Round)
                        drawLine(c, Offset(size.width, size.height - len), Offset(size.width, size.height - 12.dp.toPx()), stroke, StrokeCap.Round)
                    }

                    AnimatedContent(
                        targetState = scanMode && hasCameraPerm,
                        transitionSpec = {
                            (fadeIn(tween(260)) + scaleIn(initialScale = 0.9f)) togetherWith
                                (fadeOut(tween(180)) + scaleOut(targetScale = 0.92f))
                        },
                        label = "qrModeSwitch"
                    ) { isScanner ->
                        if (isScanner) {
                            Box(
                                modifier = Modifier
                                    .size(240.dp)
                                    .clip(RoundedCornerShape(24.dp))
                            ) {
                                CameraQrScannerView(
                                    modifier = Modifier.fillMaxSize(),
                                    onQrDecoded = onQrScanned
                                )
                                // Animated laser scanline sweep
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val y = size.height * scanLineY
                                    drawLine(
                                        brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                            listOf(Color.Transparent, ElectricBlue, GlowLavender, Color.Transparent)
                                        ),
                                        start = Offset(12.dp.toPx(), y),
                                        end = Offset(size.width - 12.dp.toPx(), y),
                                        strokeWidth = 3.5.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        } else if (qrBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .size(240.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(Color.White)
                                    .padding(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "AirLink pairing QR code",
                                    modifier = Modifier.fillMaxSize()
                                )
                                AirLinkLogoBadge(size = 44.dp, floating = false)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))
                Text(
                    text = if (scanMode) "Point camera at AirLink QR" else "Scan to connect",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (scanMode) {
                        "Validates cryptographic signature, session key, and expiry before connecting."
                    } else {
                        "Let the other device scan this QR code with AirLink to start sharing."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                    textAlign = TextAlign.Center
                )

                if (!scanMode && qrPayload != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Expires in ${FormatUtils.countdownText(qrPayload.expiresAtMillis, nowMillis)} • Signed v${qrPayload.version}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                        color = tokens.statusSuccess
                    )
                    qrPayload.ipAddress?.let { ip ->
                        Text(
                            text = "Endpoint: $ip:${qrPayload.port}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = ElectricBlue
                        )
                    }
                }

                if (validationError != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = validationError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.statusDanger,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(28.dp))

                if (!scanMode) {
                    GradientPillButton(
                        text = "My QR Code",
                        leadingIcon = Icons.Rounded.QrCode2,
                        onClick = { scanMode = false },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "qr_my_code_button"
                    )
                    Spacer(Modifier.height(12.dp))
                    SecondaryPillButton(
                        text = "Scan QR Code",
                        leadingIcon = Icons.Rounded.CameraAlt,
                        onClick = {
                            if (hasCameraPerm) scanMode = true
                            else cameraPermLauncher.launch(Manifest.permission.CAMERA)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "qr_scan_button"
                    )
                } else {
                    SecondaryPillButton(
                        text = "Show My QR Code",
                        leadingIcon = Icons.Rounded.QrCode2,
                        onClick = { scanMode = false },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "qr_back_to_my_code_button"
                    )
                }
            }
        }
    }

    if (pendingMatch != null) {
        val (payload, sasCode) = pendingMatch
        AlertDialog(
            onDismissRequest = onDismissMatch,
            title = { Text("Confirm Pairing", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Connect securely with ${payload.deviceName}?")
                    Text(
                        text = "SAS Verification Code: $sasCode",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                        color = tokens.statusSuccess
                    )
                    Text(
                        text = "Confirm that both devices display the same 6-digit code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onConfirmPairing) {
                    Text("Pair & Connect")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissMatch) {
                    Text("Reject")
                }
            }
        )
    }
}

@Composable
private fun CameraQrScannerView(
    modifier: Modifier = Modifier,
    onQrDecoded: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val future = ProcessCameraProvider.getInstance(ctx)
            future.addListener({
                val provider = runCatching { future.get() }.getOrNull() ?: return@addListener
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also {
                        it.setAnalyzer(analysisExecutor, QrCodeEngine.ZxingQrAnalyzer { decoded ->
                            ContextCompat.getMainExecutor(ctx).execute {
                                onQrDecoded(decoded)
                            }
                        })
                    }
                runCatching {
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                    )
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
}
