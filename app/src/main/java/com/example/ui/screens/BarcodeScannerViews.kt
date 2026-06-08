package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.util.Size
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.ui.RetailViewModel
import com.google.zxing.*
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarcodeScannerDialog(
    onDismiss: () -> Unit,
    onBarcodeScanned: (String) -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasCameraPermission = granted
            if (!granted) {
                Toast.makeText(context, "Camera permission is required to scan barcodes.", Toast.LENGTH_LONG).show()
            }
        }
    )

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("barcode_scanner_dialog_surface"),
            color = Color.Black
        ) {
            if (hasCameraPermission) {
                BarcodeScannerContent(
                    onDismiss = onDismiss,
                    onBarcodeScanned = onBarcodeScanned
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "📷",
                        fontSize = 64.sp,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    Text(
                        text = "Camera Permission Required",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "This premium lookup feature accesses your device camera to match barcodes instantly. Please enable camera access.",
                        color = Color.LightGray,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { launcher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("btn_request_camera_permission")
                    ) {
                        Text("Grant Permission", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("btn_cancel_camera_permission")
                    ) {
                        Text("Cancel Lookup", color = Color.Gray)
                    }
                }
            }
        }
    }
}

@Composable
fun BarcodeScannerContent(
    onDismiss: () -> Unit,
    onBarcodeScanned: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isFlashlightOn by remember { mutableStateOf(false) }
    var showManualInput by remember { mutableStateOf(false) }
    var manualBarcodeText by remember { mutableStateOf("") }
    
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    val cameraExecutor: ExecutorService = remember { Executors.newSingleThreadExecutor() }
    val cameraProviderRef = remember { mutableStateOf<ProcessCameraProvider?>(null) }

    // Clean up Executor and unbind CameraX when Composable leaves the composition
    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
            try {
                cameraProviderRef.value?.unbindAll()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // Laser vertical translation animation
    val infiniteTransition = rememberInfiniteTransition(label = "laser_animation")
    val laserYOffsetProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_y_progress"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Live Camera Preview component using Interoperability
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }

                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    cameraProviderRef.value = cameraProvider

                    // Configure Preview
                    val preview = Preview.Builder().build().apply {
                        setSurfaceProvider(previewView.surfaceProvider)
                    }

                    // Configure Image Analyzer
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setTargetResolution(Size(1280, 720))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    var scanCooldownActive = false

                    imageAnalysis.setAnalyzer(cameraExecutor, { imageProxy ->
                        if (scanCooldownActive) {
                            imageProxy.close()
                            return@setAnalyzer
                        }

                        // Try to scan barcode in background thread
                        try {
                            val code = scanBarcodeFromImageProxy(imageProxy)
                            if (code != null) {
                                scanCooldownActive = true
                                // Trigger callback on Main UI Thread!
                                previewView.post {
                                    onBarcodeScanned(code)
                                }
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        } finally {
                            imageProxy.close()
                        }
                    })

                    try {
                        // Unbind all use cases before rebinding
                        cameraProvider.unbindAll()

                        // Bind use cases to lifecycle
                        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                        val joinedCamera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            imageAnalysis
                        )
                        activeCamera = joinedCamera
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }, ContextCompat.getMainExecutor(ctx))

                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Custom Draw Overlay framing visual target box and semi-dense backdrop shading
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Dimensions for our bounding camera reticle box
            val boxWidth = width * 0.75f
            val boxHeight = 220.dp.toPx()
            val left = (width - boxWidth) / 2
            val top = (height - boxHeight) / 2
            val right = left + boxWidth
            val bottom = top + boxHeight

            // Draw darkened surrounding backdrop masking
            drawRect(
                color = Color.Black.copy(alpha = 0.65f),
                size = size
            )

            // Punch a transparent hole in the middle (using BlendMode.Clear/SrcOut)
            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(left, top),
                size = androidx.compose.ui.geometry.Size(boxWidth, boxHeight),
                cornerRadius = CornerRadius(12.dp.toPx()),
                blendMode = BlendMode.Clear
            )

            // Draw the neon border targeting guidelines around the box
            drawRoundRect(
                color = Color(0xFF00E6FF),
                topLeft = Offset(left, top),
                size = androidx.compose.ui.geometry.Size(boxWidth, boxHeight),
                cornerRadius = CornerRadius(12.dp.toPx()),
                style = Stroke(width = 3.dp.toPx())
            )

            // Draw current anim laser line passing vertically
            val laserY = top + (boxHeight * laserYOffsetProgress)
            drawLine(
                color = Color.Red,
                start = Offset(left + 8.dp.toPx(), laserY),
                end = Offset(right - 8.dp.toPx(), laserY),
                strokeWidth = 2.dp.toPx()
            )
        }

        // 3. Header Action buttons / Overlay Details
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            // Close dialog & Torch buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(100))
                        .testTag("btn_close_scanner_dialog")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close scanner dialog",
                        tint = Color.White
                    )
                }

                Text(
                    text = "Inventory Scanner",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                IconButton(
                    onClick = {
                        val camera = activeCamera
                        if (camera != null && camera.cameraInfo.hasFlashUnit()) {
                            val nextState = !isFlashlightOn
                            camera.cameraControl.enableTorch(nextState)
                            isFlashlightOn = nextState
                        } else {
                            Toast.makeText(context, "Flashlight unavailable on this camera.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .background(
                            if (isFlashlightOn) Color.Yellow.copy(alpha = 0.3f)
                            else Color.White.copy(alpha = 0.2f),
                            RoundedCornerShape(100)
                        )
                        .testTag("btn_toggle_flashlight")
                ) {
                    Text(
                        text = "🔦",
                        fontSize = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Guidance indicator instructions below framing
            Text(
                text = "Center a product's barcode inside the frame.\nIt will be matched or loaded instantly.",
                color = Color.White,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            )

            // Switch to Manual Entry button or expand manual text field
            if (!showManualInput) {
                Button(
                    onClick = { showManualInput = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 16.dp)
                        .testTag("btn_manual_barcode_input")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("⌨️", fontSize = 16.sp)
                        Text("Enter Barcode Manually", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .testTag("card_manual_barcode_input")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Manual Entry Lookup",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        OutlinedTextField(
                            value = manualBarcodeText,
                            onValueChange = { manualBarcodeText = it },
                            placeholder = { Text("E.g. 890123456001", fontSize = 13.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Search
                            ),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    if (manualBarcodeText.isNotBlank()) {
                                        onBarcodeScanned(manualBarcodeText.trim())
                                    } else {
                                        Toast.makeText(context, "Please enter a valid barcode digit.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manual_barcode_text_field"),
                            shape = RoundedCornerShape(8.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { showManualInput = false },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Hide")
                            }

                            Button(
                                onClick = {
                                    if (manualBarcodeText.isNotBlank()) {
                                        onBarcodeScanned(manualBarcodeText.trim())
                                    } else {
                                        Toast.makeText(context, "Please enter a valid barcode", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1.5f)
                                    .testTag("btn_submit_manual_barcode")
                            ) {
                                Text("Lookup Code", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Helper analyzer that decodes a barcode from CameraX image data using ZXing
 */
@OptIn(markerClass = [ExperimentalGetImage::class])
private fun scanBarcodeFromImageProxy(imageProxy: ImageProxy): String? {
    try {
        val mediaImage = imageProxy.image ?: return null
        if (mediaImage.format != ImageFormat.YUV_420_888) {
            return null
        }

        // Get Luminance channel (Y plane)
        val planeY = mediaImage.planes[0]
        val yBuffer = planeY.buffer
        val yRowStride = planeY.rowStride
        val yPixelStride = planeY.pixelStride

        val width = imageProxy.width
        val height = imageProxy.height

        // Copy raw buffer Y plane data robustly with padding handling
        val bytes = ByteArray(yRowStride * height)
        val oldPos = yBuffer.position()
        val limit = yBuffer.limit()
        for (row in 0 until height) {
            val srcOffset = row * yRowStride
            if (srcOffset < limit) {
                yBuffer.position(srcOffset)
                val bytesToCopy = Math.min(yRowStride, limit - srcOffset)
                yBuffer.get(bytes, row * yRowStride, Math.min(bytesToCopy, bytes.size - (row * yRowStride)))
            }
        }
        try { yBuffer.position(oldPos) } catch(e: Exception) {}

        // Perfect format mapping for PlanarYUVLuminanceSource
        // If rowStride matches exactly width, we can pass directly.
        // Otherwise, we crop or construct a compliant source using the layout width of the Y channel row stride.
        val source = PlanarYUVLuminanceSource(
            bytes, yRowStride, height, 
            0, 0, width, height, false
        )

        val reader = MultiFormatReader().apply {
            val hints = mapOf<DecodeHintType, Any>(
                DecodeHintType.POSSIBLE_FORMATS to listOf(
                    BarcodeFormat.QR_CODE,
                    BarcodeFormat.EAN_13,
                    BarcodeFormat.EAN_8,
                    BarcodeFormat.UPC_A,
                    BarcodeFormat.UPC_E,
                    BarcodeFormat.CODE_128,
                    BarcodeFormat.CODE_39,
                    BarcodeFormat.CODE_93,
                    BarcodeFormat.ITF,
                    BarcodeFormat.CODABAR
                ),
                DecodeHintType.TRY_HARDER to true
            )
            setHints(hints)
        }

        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
        val result = reader.decodeWithState(binaryBitmap)
        return result.text
    } catch (e: Exception) {
        // Barcode not in view, or decodes fail, ignore
    }
    return null
}
