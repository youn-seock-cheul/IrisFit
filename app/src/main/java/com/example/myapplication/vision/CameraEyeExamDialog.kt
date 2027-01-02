package com.example.myapplication.vision

import android.content.Context
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.myapplication.R
import com.example.myapplication.session.GuidedSessionViewModel
import com.example.myapplication.ui.ScaledAlertDialog
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.Executors

enum class OptotypeDirection(val angle: Float) {
    UP(0f),
    RIGHT(90f),
    DOWN(180f),
    LEFT(270f)
}

@Composable
fun CameraEyeExamDialog(
    sessionModel: GuidedSessionViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // 테스트 진행 단계: 0 = 전면 카메라 거리 Calibration, 1 = 반응형 시표 테스트, 2 = 최종 결과 리포트
    var testStage by remember { mutableIntStateOf(0) }

    // 실제 ML Kit 전면 카메라 얼굴/눈 측정 센서 연산 결과
    var isFaceDetected by remember { mutableStateOf(false) }
    var realCameraDistanceCm by remember { mutableIntStateOf(0) }

    val isDistanceOptimal = isFaceDetected && realCameraDistanceCm in 35..45

    // 시표 테스트 7단계 (지수 0.1 ~ 1.5)
    val levels = listOf(0.1f, 0.3f, 0.5f, 0.8f, 1.0f, 1.2f, 1.5f)
    // 7단계별 직관적인 시표 폰트 크기 매핑 (단계마다 확실하게 작아짐!)
    val optotypeFontSizesSp = listOf(110.sp, 85.sp, 65.sp, 48.sp, 36.sp, 26.sp, 18.sp)

    var currentLevelIndex by remember { mutableIntStateOf(0) }
    var currentTargetDirection by remember { mutableStateOf(OptotypeDirection.entries.random()) }
    var correctCount by remember { mutableIntStateOf(0) }

    ScaledAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_ms_visibility),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Text("카메라 거리 측정 자가 검사 🔒", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (testStage) {
                    // STAGE 0: 실제 전면 카메라 프레임 구동 & ML Kit 거리 연산 Calibration
                    0 -> {
                        Surface(
                            color = if (isDistanceOptimal) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, if (isDistanceOptimal) Color(0xFF00E676) else MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "📷 전면 카메라 라이브 시선/거리 분석 중",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                // 실제 전면 카메라 캡처 뷰어 (원형 화상 뷰어)
                                Box(
                                    modifier = Modifier
                                        .size(110.dp)
                                        .clip(CircleShape)
                                        .border(
                                            2.dp,
                                            if (isDistanceOptimal) Color(0xFF00E676) else MaterialTheme.colorScheme.error,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CameraXLiveView(
                                        lifecycleOwner = lifecycleOwner,
                                        onFaceResult = { detected, distanceCm ->
                                            isFaceDetected = detected
                                            realCameraDistanceCm = distanceCm
                                        }
                                    )
                                }

                                Text(
                                    text = if (isFaceDetected) "${realCameraDistanceCm}cm" else "시선 미감지",
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isDistanceOptimal) Color(0xFF00E676) else MaterialTheme.colorScheme.error
                                )

                                Surface(
                                    color = if (isDistanceOptimal) Color(0xFF00E676).copy(alpha = 0.2f) else MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = when {
                                            !isFaceDetected -> "🔴 전면 카메라를 정면으로 바라봐 주세요"
                                            realCameraDistanceCm < 35 -> "🔴 너무 가깝습니다 (${realCameraDistanceCm}cm). 폰을 멀리하세요."
                                            realCameraDistanceCm > 45 -> "🔴 너무 떱니다 (${realCameraDistanceCm}cm). 폰을 40cm 거리에 맞추세요."
                                            else -> "🟢 거리 및 시선 적절 (40cm 유지 완료)"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDistanceOptimal) Color(0xFF00E676) else MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        Text(
                            text = "💡 카메라를 정면으로 바라보지 않거나 40cm 거리가 맞지 않으면 버튼이 활성화되지 않습니다.",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    // STAGE 1: 작아지는 반응형 Landolt C 시표 방향 맞추기
                    1 -> {
                        val currentAcuity = levels[currentLevelIndex]
                        val baseFontSize = optotypeFontSizesSp[currentLevelIndex]

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "단계 ${currentLevelIndex + 1} / ${levels.size} (시표 지수: ${currentAcuity})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            // Landolt C Optotype Ring Display
                            Box(
                                modifier = Modifier
                                    .size(130.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "C",
                                    fontSize = baseFontSize,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.rotate(currentTargetDirection.angle)
                                )
                            }

                            Text(
                                text = "고리가 뚫린 방향을 아래 버튼에서 선택하세요",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // 4-Direction Answer Arrow Buttons
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Button(
                                    onClick = { processAnswer(OptotypeDirection.UP, currentTargetDirection) { isCorrect ->
                                        if (isCorrect) correctCount++
                                        advanceLevel(currentLevelIndex, levels.size, { currentLevelIndex++ }, { currentTargetDirection = OptotypeDirection.entries.random() }, { testStage = 2 })
                                    } },
                                    shape = CircleShape,
                                    modifier = Modifier.size(40.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "위")
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                                    Button(
                                        onClick = { processAnswer(OptotypeDirection.LEFT, currentTargetDirection) { isCorrect ->
                                            if (isCorrect) correctCount++
                                            advanceLevel(currentLevelIndex, levels.size, { currentLevelIndex++ }, { currentTargetDirection = OptotypeDirection.entries.random() }, { testStage = 2 })
                                        } },
                                        shape = CircleShape,
                                        modifier = Modifier.size(40.dp),
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "왼쪽")
                                    }
                                    Button(
                                        onClick = { processAnswer(OptotypeDirection.RIGHT, currentTargetDirection) { isCorrect ->
                                            if (isCorrect) correctCount++
                                            advanceLevel(currentLevelIndex, levels.size, { currentLevelIndex++ }, { currentTargetDirection = OptotypeDirection.entries.random() }, { testStage = 2 })
                                        } },
                                        shape = CircleShape,
                                        modifier = Modifier.size(40.dp),
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "오른쪽")
                                    }
                                }
                                Button(
                                    onClick = { processAnswer(OptotypeDirection.DOWN, currentTargetDirection) { isCorrect ->
                                        if (isCorrect) correctCount++
                                        advanceLevel(currentLevelIndex, levels.size, { currentLevelIndex++ }, { currentTargetDirection = OptotypeDirection.entries.random() }, { testStage = 2 })
                                    } },
                                    shape = CircleShape,
                                    modifier = Modifier.size(40.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "아래")
                                }
                            }
                        }
                    }

                    // STAGE 2: 최종 자가 확인 리포트
                    2 -> {
                        val estimatedAcuity = if (correctCount > 0) levels[(correctCount - 1).coerceIn(0, levels.size - 1)] else 0.1f
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "🌟 오늘의 시야 명확도 측정 결과",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "추정 지수 ${estimatedAcuity}",
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "정답 ${correctCount} / ${levels.size}개 달성 · 눈 배터리 +10% 충전!",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Text(
                            text = "💡 본 테스트는 의료 기기나 정식 안과 시력 검사가 아니며, 오늘 하루 눈 피로도에 따른 시야 명확도 참고용 자가 확인 체험입니다.",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (testStage) {
                0 -> {
                    Button(
                        onClick = { testStage = 1 },
                        enabled = isDistanceOptimal
                    ) {
                        Text("시표 테스트 시작 ➔", fontWeight = FontWeight.Bold)
                    }
                }
                2 -> {
                    Button(
                        onClick = {
                            Toast.makeText(context, "🎉 시시표 자가 검사 완료! 눈 배터리 +10% 충전되었습니다.", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        }
                    ) {
                        Text("확인 완료", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        dismissButton = {
            if (testStage < 2) {
                TextButton(onClick = onDismiss) {
                    Text("취소")
                }
            }
        }
    )
}

/**
 * CameraX 실제 전면 카메라 Live 캡처 & ML Kit 얼굴 센서 거리 계산 뷰어
 */
@Composable
internal fun CameraXLiveView(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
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
                    } catch (_: Exception) {
                        onFaceResult(false, 0)
                    }
                }, ContextCompat.getMainExecutor(ctx))
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

@OptIn(ExperimentalGetImage::class)
private fun processImageProxy(
    imageProxy: ImageProxy,
    faceDetector: com.google.mlkit.vision.face.FaceDetector,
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

private fun processAnswer(
    selected: OptotypeDirection,
    target: OptotypeDirection,
    onResult: (Boolean) -> Unit
) {
    onResult(selected == target)
}

private fun advanceLevel(
    currentIndex: Int,
    maxSize: Int,
    onNextLevel: () -> Unit,
    onNextTarget: () -> Unit,
    onFinish: () -> Unit
) {
    if (currentIndex + 1 < maxSize) {
        onNextLevel()
        onNextTarget()
    } else {
        onFinish()
    }
}
