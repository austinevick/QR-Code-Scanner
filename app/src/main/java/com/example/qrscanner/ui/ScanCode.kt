package com.example.qrscanner.ui


import android.graphics.Rect
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.view.PreviewView
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.LifecycleCameraController
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toComposeRect
import androidx.compose.ui.viewinterop.AndroidView
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.common.Barcode
import kotlinx.coroutines.delay


@Composable
fun ScanCode(
    onQrCodeDetected: (String) -> Unit, // Callback to handle detected QR/barcode
    modifier: Modifier = Modifier
) {
    // State to hold the detected barcode value
    var barcode by remember { mutableStateOf<String?>(null) }

    // Get the current context and lifecycle owner for camera operations
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // State to track if a QR/barcode has been detected
    var qrCodeDetected by remember { mutableStateOf(false) }

    // State to hold the bounding rectangle of the detected barcode
    var boundingRect by remember { mutableStateOf<Rect?>(null) }

    // Initialize the camera controller with the current context
    val cameraController = remember {
        LifecycleCameraController(context)
    }

    // AndroidView to integrate the camera preview and barcode scanning
    AndroidView(
        modifier = modifier.fillMaxSize(), // Make the view take up the entire screen
        factory = { ctx ->
            PreviewView(ctx).apply {
                // Configure barcode scanning options for supported formats
                val options = BarcodeScannerOptions.Builder()
                    .setBarcodeFormats(
                        Barcode.FORMAT_QR_CODE,
                        Barcode.FORMAT_CODABAR,
                        Barcode.FORMAT_CODE_93,
                        Barcode.FORMAT_CODE_39,
                        Barcode.FORMAT_CODE_128,
                        Barcode.FORMAT_EAN_8,
                        Barcode.FORMAT_EAN_13,
                        Barcode.FORMAT_AZTEC
                    )
                    .build()

                // Initialize the barcode scanner client with the configured options
                val barcodeScanner = BarcodeScanning.getClient(options)

                // Set up the image analysis analyzer for barcode detection
                cameraController.setImageAnalysisAnalyzer(
                    ContextCompat.getMainExecutor(ctx), // Use the main executor
                    MlKitAnalyzer(
                        listOf(barcodeScanner), // Pass the barcode scanner
                        ImageAnalysis.COORDINATE_SYSTEM_VIEW_REFERENCED, // Use view-referenced coordinates
                        ContextCompat.getMainExecutor(ctx) // Use the main executor
                    ) { result: MlKitAnalyzer.Result? ->
                        // Process the barcode scanning results
                        val barcodeResults = result?.getValue(barcodeScanner)
                        if (!barcodeResults.isNullOrEmpty()) {
                            // Update the barcode state with the first detected barcode
                            barcode = barcodeResults.first().rawValue

                            // Update the state to indicate a barcode has been detected
                            qrCodeDetected = true

                            // Update the bounding rectangle of the detected barcode
                            boundingRect = barcodeResults.first().boundingBox

                            // Log the bounding box for debugging purposes
                            Log.d(
                                "Looking for Barcode ",
                                barcodeResults.first().boundingBox.toString()
                            )
                        }
                    }
                )

                // Bind the camera controller to the lifecycle owner
                cameraController.bindToLifecycle(lifecycleOwner)

                // Set the camera controller for the PreviewView
                this.controller = cameraController
            }
        }
    )

    // If a QR/barcode has been detected, trigger the callback
    if (qrCodeDetected) {
        LaunchedEffect(Unit) {
            // Delay for a short duration to allow recomposition
            delay(2000) // Adjust delay as needed

            // Call the callback with the detected barcode value
            onQrCodeDetected(barcode ?: "")
        }

        // Draw a rectangle around the detected barcode
        DrawRectangle(rect = boundingRect)
    }
        CustomScannerUI()

}

@Composable
fun CustomScannerUI() {
    // 1. Create the infinite transition for the laser line
    val infiniteTransition = rememberInfiniteTransition(label = "LaserTransition")

    // 2. Define the vertical animation (from 0.0 to 1.0)
    val lineProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "LaserAnimation"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val scannerSize = size.width * 0.7f
        val left = (size.width - scannerSize) / 2
        val top = (size.height - scannerSize) / 2

        // Draw the white border around the hole
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(left, top),
            size = Size(scannerSize, scannerSize),
            cornerRadius = CornerRadius(24f),
            style = Stroke(width = 4f)
        )

        // Calculate current Y position of the laser based on progress
        val currentLaserY = top + (scannerSize * lineProgress)

        // Draw the animated red laser line (clipped to stay inside the hole)
        drawLine(
            color = Color.Red,
            start = Offset(left + 10f, currentLaserY),
            end = Offset(left + scannerSize - 10f, currentLaserY),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )



        // Optional: Laser Glow
        drawRect(
            color = Color.Red.copy(alpha = 0.3f),
            topLeft = Offset(left, currentLaserY - 5f),
            size = Size(scannerSize, 10f)
        )

    }
}


@Composable
fun DrawRectangle(rect: Rect?) {
    // Convert the Android Rect to a Compose Rect
    val composeRect = rect?.toComposeRect()

    // Draw the rectangle on a Canvas if the rect is not null
    composeRect?.let {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                color = Color.Red,
                topLeft = Offset(it.left, it.top), // Set the top-left position
                size = Size(it.width, it.height), // Set the size of the rectangle
                style = Stroke(width = 5f) // Use a stroke style with a width of 5f
            )
        }
    }
}