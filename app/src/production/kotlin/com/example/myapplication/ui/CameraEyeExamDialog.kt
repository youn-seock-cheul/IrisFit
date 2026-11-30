package com.example.myapplication.ui

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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

    // 카메라 권한 상태 및 런처
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
        if (!isGranted) {
            Toast.makeText(context, sessionModel.tr("camera_exam_perm_desc"), Toast.LENGTH_SHORT).show()
        }
    }

    // 다크 대화상자 열릴 때 카메라 권한 자동 요청
    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // 테스트 진행 단계: 0 = 전면 카메라 거리 Calibration, 1 = 반응형 시표 테스트, 2 = 최종 결과 리포트
    var testStage by remember { mutableIntStateOf(0) }

    // 카메라 하드웨어 실제 연결 상태
    var isCameraHardwareConnected by remember { mutableStateOf(false) }

    // 실제 ML Kit 전면 카메라 얼굴/눈 측정 센서 연산 결과
    var isFaceDetected by remember { mutableStateOf(false) }
    var realCameraDistanceCm by remember { mutableIntStateOf(0) }

    val isDistanceOptimal = isFaceDetected && realCameraDistanceCm in 35..45

    // 시표 테스트 10단계 (지수 0.0부터 2.0까지 정밀 조정)
    val levels = listOf(0.0f, 0.1f, 0.2f, 0.4f, 0.6f, 0.8f, 1.0f, 1.2f, 1.5f, 2.0f)
    // 10단계별 직관적으로 차이나는 대형~극소형 시표 폰트 크기 매핑 (sp)
    val optotypeFontSizesSp = listOf(
        125.sp, // Level 1 (0.0): 극대형 C
        105.sp, // Level 2 (0.1): 대형 C
        88.sp,  // Level 3 (0.2)
        72.sp,  // Level 4 (0.4)
        58.sp,  // Level 5 (0.6)
        46.sp,  // Level 6 (0.8)
        36.sp,  // Level 7 (1.0)
        28.sp,  // Level 8 (1.2)
        20.sp,  // Level 9 (1.5)
        14.sp   // Level 10 (2.0): 극소형 C
    )

    var currentLevelIndex by remember { mutableIntStateOf(0) }
    var currentTargetDirection by remember { mutableStateOf(OptotypeDirection.entries.random()) }
    var correctCount by remember { mutableIntStateOf(0) }

    fun handleAnswer(selected: OptotypeDirection) {
        if (selected == currentTargetDirection) {
            correctCount++
        }
        if (currentLevelIndex + 1 < levels.size) {
            currentLevelIndex++
            currentTargetDirection = OptotypeDirection.entries.random()
        } else {
            testStage = 2 // 10단계 모두 완료 시 안전하게 결과 리포트(Stage 2)로 이동!
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_ms_visibility),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Text(sessionModel.tr("camera_exam_dialog_title"), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (testStage) {
                    // STAGE 0: 실제 전면 카메라 프레임 구동 & ML Kit 거리 연산 Calibration
                    0 -> {
                        if (!hasCameraPermission) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = sessionModel.tr("camera_exam_perm_title"),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = sessionModel.tr("camera_exam_perm_desc"),
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text(sessionModel.tr("camera_exam_perm_btn"), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            Surface(
                                color = if (isDistanceOptimal) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(2.dp, if (isDistanceOptimal) Color(0xFF00E676) else MaterialTheme.colorScheme.error),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // 🎥 카메라 하드웨어 실시간 연결 상태 배지
                                    Surface(
                                        color = if (isCameraHardwareConnected) Color(0xFF00E676).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(20.dp),
                                        border = BorderStroke(1.dp, if (isCameraHardwareConnected) Color(0xFF00E676) else MaterialTheme.colorScheme.outline)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .background(if (isCameraHardwareConnected) Color(0xFF00E676) else Color(0xFFFF9800), CircleShape)
                                            )
                                            Text(
                                                text = if (isCameraHardwareConnected) sessionModel.tr("camera_exam_status_connected") else sessionModel.tr("camera_exam_status_preparing"),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isCameraHardwareConnected) Color(0xFF00E676) else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    // 실제 전면 카메라 Live 캡처 뷰어 (원형 화상 뷰어)
                                    Box(
                                        modifier = Modifier
                                            .size(120.dp)
                                            .clip(CircleShape)
                                            .border(
                                                2.5.dp,
                                                if (isDistanceOptimal) Color(0xFF00E676) else MaterialTheme.colorScheme.error,
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CameraXLiveView(
                                            lifecycleOwner = lifecycleOwner,
                                            onCameraStatus = { connected ->
                                                isCameraHardwareConnected = connected
                                            },
                                            onFaceResult = { detected, distanceCm ->
                                                isFaceDetected = detected
                                                realCameraDistanceCm = distanceCm
                                            }
                                        )
                                    }

                                    // 40cm 거리 수치 텍스트 대형화 (36.sp)
                                    Text(
                                        text = if (isFaceDetected) "${realCameraDistanceCm}cm" else sessionModel.tr("camera_exam_face_not_detected"),
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isDistanceOptimal) Color(0xFF00E676) else MaterialTheme.colorScheme.error
                                    )

                                    Surface(
                                        color = if (isDistanceOptimal) Color(0xFF00E676).copy(alpha = 0.2f) else MaterialTheme.colorScheme.errorContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = when {
                                                !isCameraHardwareConnected -> sessionModel.tr("camera_exam_status_preparing")
                                                !isFaceDetected -> sessionModel.tr("camera_exam_face_prompt")
                                                realCameraDistanceCm < 35 -> sessionModel.tr("camera_exam_too_close").format(realCameraDistanceCm)
                                                realCameraDistanceCm > 45 -> sessionModel.tr("camera_exam_too_far").format(realCameraDistanceCm)
                                                else -> sessionModel.tr("camera_exam_distance_optimal")
                                            },
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isDistanceOptimal) Color(0xFF00E676) else MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            // 정품 안드로이드 벡터 아이콘(ic_ms_lightbulb) 연동 지문 안내
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_ms_lightbulb),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = sessionModel.tr("camera_exam_guide_note"),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // STAGE 1: 작아지는 10단계 반응형 Landolt C 시표 방향 맞추기 (0.0 ~ 2.0 지수)
                    1 -> {
                        val currentAcuity = levels[currentLevelIndex]
                        val baseFontSize = optotypeFontSizesSp[currentLevelIndex]
                        val acuityTextStr = String.format("%.1f", currentAcuity)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = sessionModel.tr("camera_exam_stage_level_fmt").format(currentLevelIndex + 1, levels.size, acuityTextStr),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            // Landolt C Optotype Ring Display
                            Box(
                                modifier = Modifier
                                    .size(140.dp)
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

                            // 40cm 거리에 대응하는 대형 시표 안내 지문 문구 (14.5.sp ExtraBold)
                            Text(
                                text = sessionModel.tr("camera_exam_optotype_instruction"),
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )

                            // 4-Direction Answer Arrow Buttons (Android Vector Icons)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = { handleAnswer(OptotypeDirection.UP) },
                                    shape = CircleShape,
                                    modifier = Modifier.size(46.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(painter = painterResource(id = R.drawable.ic_ms_play_arrow), contentDescription = "위", modifier = Modifier.rotate(270f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                                    Button(
                                        onClick = { handleAnswer(OptotypeDirection.LEFT) },
                                        shape = CircleShape,
                                        modifier = Modifier.size(46.dp),
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Icon(painter = painterResource(id = R.drawable.ic_ms_arrow_back), contentDescription = "왼쪽")
                                    }
                                    Button(
                                        onClick = { handleAnswer(OptotypeDirection.RIGHT) },
                                        shape = CircleShape,
                                        modifier = Modifier.size(46.dp),
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Icon(painter = painterResource(id = R.drawable.ic_ms_arrow_forward), contentDescription = "오른쪽")
                                    }
                                }
                                Button(
                                    onClick = { handleAnswer(OptotypeDirection.DOWN) },
                                    shape = CircleShape,
                                    modifier = Modifier.size(46.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(painter = painterResource(id = R.drawable.ic_ms_play_arrow), contentDescription = "아래", modifier = Modifier.rotate(90f))
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // 🎯 시표가 너무 작아 안 보일 때 언제든 누르는 대형 하이라이트 버튼 (52.dp 높이!)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.weight(1f).height(52.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Text(sessionModel.tr("camera_exam_btn_cancel"), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                }
                                Button(
                                    onClick = { testStage = 2 },
                                    modifier = Modifier.weight(1.3f).height(52.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Text(sessionModel.tr("camera_exam_btn_see_here"), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                }
                            }
                        }
                    }

                    // STAGE 2: 최종 자가 확인 리포트 [프리미엄 카드 디자인 적용]
                    2 -> {
                        val estimatedAcuity = if (correctCount > 0) levels[(correctCount - 1).coerceIn(0, levels.size - 1)] else 0.0f
                        val acuityTextStr = String.format("%.1f", estimatedAcuity)

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_ms_emoji_events),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }

                                Text(
                                    text = sessionModel.tr("camera_exam_result_title"),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                Text(
                                    text = sessionModel.tr("camera_exam_result_acuity_fmt").format(acuityTextStr),
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Surface(
                                    color = Color(0xFF00E676).copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = sessionModel.tr("camera_exam_result_score_fmt").format(correctCount, levels.size),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF00E676),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }

                                Text(
                                    text = sessionModel.tr("camera_exam_result_disclaimer"),
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (testStage) {
                0 -> {
                    Button(
                        onClick = { testStage = 1 },
                        enabled = isDistanceOptimal,
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text(sessionModel.tr("camera_exam_btn_test_start"), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    }
                }
                2 -> {
                    Button(
                        onClick = {
                            Toast.makeText(context, "🎉 카메라 자가 검사 완료! 눈 배터리 +10% 충전되었습니다.", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text(sessionModel.tr("camera_exam_btn_finish_ok"), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    }
                }
            }
        },
        dismissButton = {
            if (testStage == 0) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text(sessionModel.tr("camera_exam_btn_close"), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
            }
        }
    )
}

/**
 * CameraX 실제 전면 카메라 Live 캡처 & ML Kit 얼굴 센서 거리 계산 뷰어
 */
@Composable
private fun CameraXLiveView(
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
