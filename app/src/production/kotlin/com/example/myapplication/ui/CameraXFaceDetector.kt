package com.example.myapplication.ui

import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.Executors

/**
 * CameraX 실제 전면 카메라 Live 캡처 & ML Kit 얼굴 센서 거리 계산 뷰어
 */
@Composable
fun CameraXLiveView(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onCameraStatus: (isCameraConnected: Boolean) -> Unit,
    onFaceResult: (isFaceDetected: Boolean, distanceCm: Int) -> Unit
) {
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val options = remember {
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setMinFaceSize(0.15f)
            .build()
    }
    val faceDetector = remember { FaceDetection.getClient(options) }

    DisposableEffect(Unit) {
        onDispose {
            try {
                cameraExecutor.shutdown()
                faceDetector.close()
                onCameraStatus(false)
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
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(surfaceProvider)
                        }

                        val imageAnalysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()

                        imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                            processImageProxy(imageProxy, faceDetector, onFaceResult)
                        }

                        val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            imageAnalysis
                        )
                        onCameraStatus(true)
                    } catch (_: Exception) {
                        onCameraStatus(false)
                        onFaceResult(false, 0)
                    }
                }, ContextCompat.getMainExecutor(ctx))
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

@OptIn(ExperimentalGetImage::class)
fun processImageProxy(
    imageProxy: ImageProxy,
    faceDetector: FaceDetector,
    onFaceResult: (isFaceDetected: Boolean, distanceCm: Int) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        onFaceResult(false, 0)
        return
    }

    val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
    faceDetector.process(inputImage)
        .addOnSuccessListener { faces ->
            if (faces.isNotEmpty()) {
                val face = faces[0]
                val faceWidthPx = face.boundingBox.width()
                // ML Kit 카메라 바운딩 박스 크기로 실제 눈-화면 거리(cm) 역산
                // faceWidthPx가 커지면(예: 300px 이상) 가까움(20cm), 적정(180px) -> 40cm, 작으면(100px) -> 60cm
                val calculatedDistanceCm = (7200 / faceWidthPx.coerceAtLeast(50)).coerceIn(15, 80)
                onFaceResult(true, calculatedDistanceCm)
            } else {
                onFaceResult(false, 0)
            }
        }
        .addOnFailureListener {
            onFaceResult(false, 0)
        }
        .addOnCompleteListener {
            imageProxy.close()
        }
}
