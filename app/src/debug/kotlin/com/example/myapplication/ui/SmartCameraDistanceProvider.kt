package com.example.myapplication.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraFront
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.Executors
import kotlin.math.roundToInt

const val isLiveCameraDistanceSupported: Boolean = true

@Composable
fun SmartCameraDistancePreview(
    permissionBtnLabel: String,
    onFaceDistance: (isFaceDetected: Boolean, distanceCm: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    if (!hasCameraPermission) {
        Column(
            modifier = modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraFront,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Button(
                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
            ) {
                Text(
                    text = permissionBtnLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val faceDetector = remember {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setMinFaceSize(0.15f)
            .build()
        FaceDetection.getClient(options)
    }
    val smoothedCm = remember { floatArrayOf(0f) }
    val cameraProviderRef = remember { arrayOfNulls<ProcessCameraProvider>(1) }
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

    DisposableEffect(Unit) {
        onDispose {
            try {
                cameraProviderRef[0]?.unbindAll()
                cameraProviderRef[0] = null
            } catch (_: Exception) {}
            try {
                cameraExecutor.shutdown()
                faceDetector.close()
            } catch (_: Exception) {}
        }
    }

    AndroidView(
        factory = { ctx ->
            PreviewView(ctx).apply {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        cameraProviderRef[0] = cameraProvider
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                            analyzeFaceDistance(imageProxy, faceDetector) { detected, rawCm ->
                                mainExecutor.execute {
                                    if (detected) {
                                        smoothedCm[0] = if (smoothedCm[0] <= 0f) rawCm.toFloat() else (smoothedCm[0] * 0.65f + rawCm * 0.35f)
                                        onFaceDistance(true, smoothedCm[0].roundToInt())
                                    } else {
                                        onFaceDistance(false, 0)
                                    }
                                }
                            }
                        }
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_FRONT_CAMERA,
                            preview,
                            analysis
                        )
                    } catch (_: Exception) {
                        mainExecutor.execute { onFaceDistance(false, 0) }
                    }
                }, mainExecutor)
            }
        },
        modifier = modifier.fillMaxSize()
    )
}

@OptIn(ExperimentalGetImage::class)
private fun analyzeFaceDistance(
    imageProxy: ImageProxy,
    faceDetector: FaceDetector,
    onResult: (Boolean, Int) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        onResult(false, 0)
        return
    }
    val frameShortEdge = minOf(imageProxy.width, imageProxy.height).coerceAtLeast(240).toFloat()
    val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
    faceDetector.process(inputImage)
        .addOnSuccessListener { faces ->
            if (faces.isNotEmpty()) {
                val faceRatio = (faces[0].boundingBox.width() / frameShortEdge).coerceAtLeast(0.08f)
                // Normalized focal-angle ratio estimate (typical ~60 deg front camera FOV, ~14.5cm face width)
                val cm = (14.5f / faceRatio).roundToInt().coerceIn(15, 80)
                onResult(true, cm)
            } else {
                onResult(false, 0)
            }
        }
        .addOnFailureListener { onResult(false, 0) }
        .addOnCompleteListener { imageProxy.close() }
}

/**
 * Debug-only front camera blink & eye-openness tracker for Step 06 (Option A Hybrid).
 * Excluded from Release builds by sourceSet + VerifyReleaseBoundary.
 */
@Composable
fun SmartEyeBlinkCameraPreview(
    permissionBtnLabel: String,
    onEyeMetrics: (isFaceDetected: Boolean, isEyesOpen: Boolean, blinkEvent: Boolean, distanceCm: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    if (!hasCameraPermission) {
        Column(
            modifier = modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraFront,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Button(
                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
            ) {
                Text(
                    text = permissionBtnLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val faceDetector = remember {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(0.15f)
            .build()
        FaceDetection.getClient(options)
    }
    val smoothedCm = remember { floatArrayOf(0f) }
    val wasEyeClosed = remember { booleanArrayOf(false) }
    val cameraProviderRef = remember { arrayOfNulls<ProcessCameraProvider>(1) }
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

    DisposableEffect(Unit) {
        onDispose {
            try {
                cameraProviderRef[0]?.unbindAll()
                cameraProviderRef[0] = null
            } catch (_: Exception) {}
            try {
                cameraExecutor.shutdown()
                faceDetector.close()
            } catch (_: Exception) {}
        }
    }

    AndroidView(
        factory = { ctx ->
            PreviewView(ctx).apply {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        cameraProviderRef[0] = cameraProvider
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                            analyzeEyeBlinkFrame(imageProxy, faceDetector, wasEyeClosed) { detected, isOpen, blinkEvent, rawCm ->
                                mainExecutor.execute {
                                    if (detected) {
                                        smoothedCm[0] = if (smoothedCm[0] <= 0f) rawCm.toFloat() else (smoothedCm[0] * 0.65f + rawCm * 0.35f)
                                        onEyeMetrics(true, isOpen, blinkEvent, smoothedCm[0].roundToInt())
                                    } else {
                                        onEyeMetrics(false, true, false, 0)
                                    }
                                }
                            }
                        }
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_FRONT_CAMERA,
                            preview,
                            analysis
                        )
                    } catch (_: Exception) {
                        mainExecutor.execute { onEyeMetrics(false, true, false, 0) }
                    }
                }, mainExecutor)
            }
        },
        modifier = modifier.fillMaxSize()
    )
}

@OptIn(ExperimentalGetImage::class)
private fun analyzeEyeBlinkFrame(
    imageProxy: ImageProxy,
    faceDetector: FaceDetector,
    wasEyeClosed: BooleanArray,
    onResult: (detected: Boolean, isEyesOpen: Boolean, blinkEvent: Boolean, distanceCm: Int) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        onResult(false, true, false, 0)
        return
    }
    val frameShortEdge = minOf(imageProxy.width, imageProxy.height).coerceAtLeast(240).toFloat()
    val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
    faceDetector.process(inputImage)
        .addOnSuccessListener { faces ->
            if (faces.isNotEmpty()) {
                val face = faces[0]
                val faceRatio = (face.boundingBox.width() / frameShortEdge).coerceAtLeast(0.08f)
                val cm = (14.5f / faceRatio).roundToInt().coerceIn(15, 80)
                val leftOpen = face.leftEyeOpenProbability ?: 0.6f
                val rightOpen = face.rightEyeOpenProbability ?: 0.6f
                val avgOpen = (leftOpen + rightOpen) / 2f
                var blinkEvent = false
                if (avgOpen < 0.28f) {
                    wasEyeClosed[0] = true
                } else if (avgOpen > 0.52f && wasEyeClosed[0]) {
                    wasEyeClosed[0] = false
                    blinkEvent = true
                }
                onResult(true, avgOpen >= 0.30f, blinkEvent, cm)
            } else {
                onResult(false, true, false, 0)
            }
        }
        .addOnFailureListener { onResult(false, true, false, 0) }
        .addOnCompleteListener { imageProxy.close() }
}
