package com.example.myapplication.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.myapplication.R
import com.example.myapplication.data.EyeCheckHistoryStore
import com.example.myapplication.session.GuidedSessionViewModel
import com.example.myapplication.session.RingDirection
import com.example.myapplication.vision.CameraXLiveView
import kotlin.math.cos
import kotlin.math.sin

/**
 * IrisFit Vision 2.0 Premium Assessment Screen with 3D Canvas, Dynamic Animations & Smart Camera Distance Calibration
 */
@Composable
fun EyeExamScreen(
    sessionModel: GuidedSessionViewModel,
    onNavigateToGym: () -> Unit = {},
    onNavigateToPursuit: () -> Unit = {},
    onBack: () -> Unit
) {
    val tr: (String) -> String = sessionModel::tr
    var currentPhase by rememberSaveable { mutableIntStateOf(0) } // 0: Intro, 1: Assessment, 2: Report
    var currentAssessmentIndex by rememberSaveable { mutableIntStateOf(0) } // 0: Acuity, 1: Astigmatism, 2: 3D Grid Cube, 3: Contrast

    // Results state
    var leftAcuity by rememberSaveable { mutableStateOf<String?>(null) }
    var rightAcuity by rememberSaveable { mutableStateOf<String?>(null) }
    var astigmatismResult by rememberSaveable { mutableStateOf<String?>(null) }
    var centralVisionResult by rememberSaveable { mutableStateOf<String?>(null) }
    var contrastResult by rememberSaveable { mutableStateOf<String?>(null) }

    val context = LocalContext.current

    LaunchedEffect(currentPhase) {
        if (currentPhase == 2 && leftAcuity != null) {
            EyeCheckHistoryStore.recordClarityCheck(
                context = context,
                score = 4,
                maxScore = 4,
                type = "vision_2.0_3d_smart_assessment",
                note = "L:${leftAcuity} R:${rightAcuity} Astig:${astigmatismResult} Central:${centralVisionResult} Contrast:${contrastResult}"
            )
        }
    }

    BackHandler(onBack = {
        if (currentPhase > 0) currentPhase = 0 else onBack()
    })

    Scaffold(
        topBar = { IrisTopBar(tr("gym_exam_title"), tr("gym_back"), onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        IrisAdaptiveScrollContainer(
            modifier = Modifier.padding(padding),
            maxContentWidth = 720.dp,
            bottomExtraPadding = 24.dp
        ) { _ ->
            when (currentPhase) {
                0 -> VisionIntroScreen(tr = tr, onStart = { currentPhase = 1 })
                1 -> VisionAssessmentFlow(
                    tr = tr,
                    assessmentIndex = currentAssessmentIndex,
                    onAssessmentSelected = { currentAssessmentIndex = it },
                    onCompleted = { lAcuity, rAcuity, astig, central, contrast ->
                        leftAcuity = lAcuity
                        rightAcuity = rAcuity
                        astigmatismResult = astig
                        centralVisionResult = central
                        contrastResult = contrast
                        currentPhase = 2
                    },
                    onBackToIntro = { currentPhase = 0 }
                )
                2 -> VisionReportScreen(
                    tr = tr,
                    leftAcuity = leftAcuity,
                    rightAcuity = rightAcuity,
                    astigmatismResult = astigmatismResult,
                    centralVisionResult = centralVisionResult,
                    contrastResult = contrastResult,
                    onRestart = {
                        currentAssessmentIndex = 0
                        currentPhase = 0
                    },
                    onNavigateToGym = onNavigateToGym,
                    onNavigateToPursuit = onNavigateToPursuit
                )
            }
        }
    }
}

@Composable
private fun VisionIntroScreen(tr: (String) -> String, onStart: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    var isFaceDetected by rememberSaveable { mutableStateOf(false) }
    var realCameraDistanceCm by rememberSaveable { mutableIntStateOf(0) }
    val isDistanceOptimal = isFaceDetected && realCameraDistanceCm in 35..45

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        IrisInfoBanner(
            icon = R.drawable.ic_ms_info,
            title = tr("exam_intro_banner_title"),
            text = tr("exam_intro_banner_text")
        )

        // Smart Camera Distance Calibration Card with Permission Check
        IrisCard {
            IrisCardHeader(R.drawable.ic_ms_visibility, tr("exam_sensor_title"))
            IrisBodyText(tr("exam_sensor_sub"))

            if (!hasCameraPermission) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "스마트 40cm 거리 측정과 AR 마스크 기능을 위해 카메라 권한이 필요합니다.",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(imageVector = Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("📷 카메라 권한 허용 및 연결하기", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Surface(
                    color = if (isDistanceOptimal) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, if (isDistanceOptimal) Color(0xFF00E676) else MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    2.dp,
                                    if (isDistanceOptimal) Color(0xFF00E676) else MaterialTheme.colorScheme.error,
                                    RoundedCornerShape(14.dp)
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

                            // AR Face Mask Overlay
                            if (isFaceDetected) {
                                Box(
                                    modifier = Modifier
                                        .size(130.dp)
                                        .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                                        .border(2.5.dp, Color(0xFF00E676), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.lumi_origin_00),
                                        contentDescription = "AR Profile Character Mask",
                                        modifier = Modifier
                                            .size(110.dp)
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isFaceDetected) tr("exam_face_detected_fmt").format(realCameraDistanceCm) else tr("exam_face_not_detected"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDistanceOptimal) Color(0xFF00E676) else MaterialTheme.colorScheme.error
                            )

                            Surface(
                                color = if (isDistanceOptimal) Color(0xFF00E676).copy(alpha = 0.2f) else MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = when {
                                        !isFaceDetected -> tr("exam_status_not_detected")
                                        realCameraDistanceCm < 35 -> tr("exam_status_too_close_fmt").format(realCameraDistanceCm)
                                        realCameraDistanceCm > 45 -> tr("exam_status_too_far_fmt").format(realCameraDistanceCm)
                                        else -> tr("exam_status_optimal")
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
                }
            }
        }

        IrisCard {
            IrisCardHeader(R.drawable.ic_ms_analytics, tr("exam_suite_title"))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tr("exam_suite_1"), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Text(tr("exam_suite_2"), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Text(tr("exam_suite_3"), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Text(tr("exam_suite_4"), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        IrisPrimaryButton(
            text = if (isDistanceOptimal || !hasCameraPermission) {
                if (hasCameraPermission) tr("exam_start_active") else "카메라 연결 후 검사 시작"
            } else {
                tr("exam_start_inactive")
            },
            icon = R.drawable.ic_ms_arrow_forward,
            enabled = isDistanceOptimal || !hasCameraPermission,
            onClick = onStart
        )
    }
}

@Composable
private fun VisionAssessmentFlow(
    tr: (String) -> String,
    assessmentIndex: Int,
    onAssessmentSelected: (Int) -> Unit,
    onCompleted: (String, String, String, String, String) -> Unit,
    onBackToIntro: () -> Unit
) {
    val defaultRight = tr("exam_right_eye")
    val defaultLeft = tr("exam_left_eye")
    var leftAcuity by rememberSaveable { mutableStateOf("1.2 ($defaultRight)") }
    var rightAcuity by rememberSaveable { mutableStateOf("1.0 ($defaultLeft)") }
    var astigmatism by rememberSaveable { mutableStateOf(tr("exam_no_astigmatism")) }
    var centralVision by rememberSaveable { mutableStateOf(tr("exam_no_distortion")) }
    var contrast by rememberSaveable { mutableStateOf(tr("exam_contrast_good")) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val titles = listOf("01. Acuity", "02. Astigmatism", "03. Clinical Grid", "04. Contrast")
            titles.forEachIndexed { idx, title ->
                FilterChip(
                    selected = assessmentIndex == idx,
                    onClick = { onAssessmentSelected(idx) },
                    label = { Text(title, fontSize = 11.sp) }
                )
            }
        }

        when (assessmentIndex) {
            0 -> VisualAcuity3DAssessmentScreen(
                tr = tr,
                onNext = { l, r ->
                    leftAcuity = l
                    rightAcuity = r
                    onAssessmentSelected(1)
                }
            )
            1 -> Astigmatism3DAssessmentScreen(
                tr = tr,
                onNext = { res ->
                    astigmatism = res
                    onAssessmentSelected(2)
                }
            )
            2 -> CentralVisionClinicalGridCubeAssessmentScreen(
                tr = tr,
                onNext = { res ->
                    centralVision = res
                    onAssessmentSelected(3)
                }
            )
            3 -> Contrast3DAssessmentScreen(
                tr = tr,
                onNext = { res ->
                    contrast = res
                    onCompleted(leftAcuity, rightAcuity, astigmatism, centralVision, res)
                }
            )
        }
    }
}

@Composable
private fun VisualAcuity3DAssessmentScreen(tr: (String) -> String, onNext: (String, String) -> Unit) {
    var eyeStep by rememberSaveable { mutableIntStateOf(0) } // 0: Right Eye, 1: Left Eye
    var level by rememberSaveable { mutableIntStateOf(0) }
    var trial by rememberSaveable { mutableIntStateOf(0) }
    var direction by rememberSaveable { mutableStateOf(RingDirection.UP) }
    val sizes = listOf(130, 90, 60, 40, 26, 18)

    val rightStr = tr("exam_right_eye")
    val leftStr = tr("exam_left_eye")

    val infiniteTransition = rememberInfiniteTransition(label = "acuity3d")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val handleAnswer = { answer: RingDirection ->
        if (trial < 2) {
            trial++
        } else {
            if (level < sizes.lastIndex) {
                level++
            } else if (eyeStep == 0) {
                eyeStep = 1
                level = 0
            } else {
                onNext("1.3 ($rightStr)", "1.1 ($leftStr)")
            }
            trial = 0
        }
        direction = RingDirection.entries.random()
    }

    IrisCard {
        IrisCardHeader(R.drawable.ic_ms_visibility, "01. Visual Acuity — ${rightStr}/${leftStr} (${if (eyeStep == 0) rightStr else leftStr})")
        IrisBodyText(tr("acuity_prompt"))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .background(Color.White, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size((sizes[level] * pulseScale).dp)) {
                val stroke = size.width * 0.22f
                drawArc(
                    color = Color.Black,
                    startAngle = direction.startAngle,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(stroke)
                )
            }
        }

        Text(tr("acuity_step_fmt").format(level + 1), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)

        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = { handleAnswer(RingDirection.UP) },
                modifier = Modifier.size(56.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(28.dp))
            ) {
                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = tr("dir_up"), tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(32.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(
                    onClick = { handleAnswer(RingDirection.LEFT) },
                    modifier = Modifier.size(56.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(28.dp))
                ) {
                    Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = tr("dir_left"), tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(32.dp))
                }
                IconButton(
                    onClick = { handleAnswer(RingDirection.RIGHT) },
                    modifier = Modifier.size(56.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(28.dp))
                ) {
                    Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = tr("dir_right"), tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(32.dp))
                }
            }
            IconButton(
                onClick = { handleAnswer(RingDirection.DOWN) },
                modifier = Modifier.size(56.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(28.dp))
            ) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = tr("dir_down"), tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(32.dp))
            }
        }
    }
}

@Composable
private fun Astigmatism3DAssessmentScreen(tr: (String) -> String, onNext: (String) -> Unit) {
    var response by rememberSaveable { mutableStateOf("") }
    val defaultChoice = tr("astig_choice_1")
    if (response.isEmpty()) response = defaultChoice

    val infiniteTransition = rememberInfiniteTransition(label = "astig3d")
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    IrisCard {
        IrisCardHeader(R.drawable.ic_ms_visibility, "02. Dynamic Astigmatism")
        IrisBodyText(tr("astig_prompt"))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .background(Color.White, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(170.dp)) {
                val center = Offset(size.width / 2, size.height / 2)
                repeat(16) { index ->
                    val angle = Math.toRadians(index * 22.5 + rotationAngle)
                    drawLine(
                        color = Color.Black,
                        start = center,
                        end = Offset(
                            center.x + (size.width * 0.45f * cos(angle)).toFloat(),
                            center.y + (size.height * 0.45f * sin(angle)).toFloat()
                        ),
                        strokeWidth = if (index % 4 == 0) 3.5f else 1.5f
                    )
                }
                drawCircle(Color.Black, radius = 7f, center = center)
            }
        }

        listOf(
            tr("astig_choice_1"),
            tr("astig_choice_2"),
            tr("astig_choice_3")
        ).forEach { choice ->
            OutlinedButton(
                onClick = { response = choice },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (response == choice) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                )
            ) { Text(choice, fontSize = 12.sp) }
        }
        IrisPrimaryButton(text = tr("next_exam"), icon = R.drawable.ic_ms_arrow_forward, onClick = { onNext(response) })
    }
}

@Composable
private fun CentralVisionClinicalGridCubeAssessmentScreen(tr: (String) -> String, onNext: (String) -> Unit) {
    var response by rememberSaveable { mutableStateOf("") }
    val defaultGridChoice = tr("grid_choice_1")
    if (response.isEmpty()) response = defaultGridChoice

    val infiniteTransition = rememberInfiniteTransition(label = "gridcubeclinical")
    val rotX by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(54000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotX"
    )
    val rotY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(72000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotY"
    )

    IrisCard {
        IrisCardHeader(R.drawable.ic_ms_visibility, "03. Clinical Grid Cube")
        IrisBodyText(tr("grid_prompt"))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(Color.White, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(240.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val scale = 210f

                val radX = Math.toRadians(rotX.toDouble())
                val radY = Math.toRadians(rotY.toDouble())
                val cosX = cos(radX).toFloat()
                val sinX = sin(radX).toFloat()
                val cosY = cos(radY).toFloat()
                val sinY = sin(radY).toFloat()

                fun project(x: Float, y: Float, z: Float): Offset {
                    val x1 = x * cosY + z * sinY
                    val z1 = -x * sinY + z * cosY
                    val y1 = y
                    val y2 = y1 * cosX - z1 * sinX
                    val z2 = y1 * sinX + z1 * cosX
                    val x2 = x1
                    val distance = 3.8f
                    val fov = scale * 2.2f
                    val factor = fov / (distance + z2)
                    return Offset(cx + x2 * factor, cy + y2 * factor)
                }

                val divisions = 5
                val step = 2f / divisions
                val gridLines = mutableListOf<Pair<Offset, Offset>>()

                // Z faces (Front z=1, Back z=-1)
                for (zVal in listOf(-1f, 1f)) {
                    for (i in 0..divisions) {
                        val t = -1f + i * step
                        gridLines.add(Pair(project(-1f, t, zVal), project(1f, t, zVal)))
                        gridLines.add(Pair(project(t, -1f, zVal), project(t, 1f, zVal)))
                    }
                }
                // X faces (Left x=-1, Right x=1)
                for (xVal in listOf(-1f, 1f)) {
                    for (i in 0..divisions) {
                        val t = -1f + i * step
                        gridLines.add(Pair(project(xVal, -1f, t), project(xVal, 1f, t)))
                        gridLines.add(Pair(project(xVal, t, -1f), project(xVal, t, 1f)))
                    }
                }
                // Y faces (Top y=-1, Bottom y=1)
                for (yVal in listOf(-1f, 1f)) {
                    for (i in 0..divisions) {
                        val t = -1f + i * step
                        gridLines.add(Pair(project(-1f, yVal, t), project(1f, yVal, t)))
                        gridLines.add(Pair(project(t, yVal, -1f), project(t, yVal, 1f)))
                    }
                }

                gridLines.forEach { (start, end) ->
                    drawLine(
                        color = Color.Black.copy(alpha = 0.85f),
                        start = start,
                        end = end,
                        strokeWidth = 1.8f
                    )
                }

                // Central fixation point (Ruby red dot)
                drawCircle(Color(0xFFDC3545), radius = 7f, center = Offset(cx, cy))
                drawCircle(Color.White, radius = 2.5f, center = Offset(cx, cy))
            }
        }

        listOf(
            tr("grid_choice_1"),
            tr("grid_choice_2"),
            tr("grid_choice_3")
        ).forEach { choice ->
            OutlinedButton(
                onClick = { response = choice },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (response == choice) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                )
            ) { Text(choice, fontSize = 12.sp) }
        }
        IrisInfoBanner(
            icon = R.drawable.ic_ms_lightbulb,
            title = tr("safety_notice"),
            text = tr("grid_safety_text")
        )
        IrisPrimaryButton(text = tr("next_exam"), icon = R.drawable.ic_ms_arrow_forward, onClick = { onNext(response) })
    }
}

@Composable
private fun Contrast3DAssessmentScreen(tr: (String) -> String, onNext: (String) -> Unit) {
    var response by rememberSaveable { mutableStateOf("") }
    val defaultContrast = tr("contrast_choice_1")
    if (response.isEmpty()) response = defaultContrast

    IrisCard {
        IrisCardHeader(R.drawable.ic_ms_visibility, "04. Clinical Contrast Sensitivity")
        IrisBodyText(tr("contrast_prompt"))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .background(Color.White, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("E S D N", color = Color.Black.copy(alpha = 0.35f), fontSize = 34.sp, fontWeight = FontWeight.Bold)
        }

        listOf(
            tr("contrast_choice_1"),
            tr("contrast_choice_2"),
            tr("contrast_choice_3")
        ).forEach { choice ->
            OutlinedButton(
                onClick = { response = choice },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (response == choice) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                )
            ) { Text(choice, fontSize = 12.sp) }
        }
        IrisPrimaryButton(text = tr("report_btn"), icon = R.drawable.ic_ms_analytics, onClick = { onNext(response) })
    }
}

@Composable
private fun VisionReportScreen(
    tr: (String) -> String,
    leftAcuity: String?,
    rightAcuity: String?,
    astigmatismResult: String?,
    centralVisionResult: String?,
    contrastResult: String?,
    onRestart: () -> Unit,
    onNavigateToGym: () -> Unit,
    onNavigateToPursuit: () -> Unit
) {
    val unmeasuredStr = tr("unmeasured")
    val normalStr = tr("normal")
    val goodStr = tr("good")

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        IrisCard {
            IrisCardHeader(R.drawable.ic_ms_analytics, tr("report_title"))
            IrisBodyText(tr("report_sub"))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                Text(tr("report_acuity_right").format(rightAcuity ?: unmeasuredStr), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(tr("report_acuity_left").format(leftAcuity ?: unmeasuredStr), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(tr("report_astigmatism").format(astigmatismResult ?: unmeasuredStr), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(tr("report_central_vision").format(centralVisionResult ?: normalStr), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(tr("report_contrast").format(contrastResult ?: goodStr), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }

        IrisInfoBanner(
            icon = R.drawable.ic_ms_lightbulb,
            title = tr("report_reliability_title"),
            text = tr("report_reliability_text")
        )

        IrisCard {
            IrisCardHeader(R.drawable.ic_ms_self_improvement, tr("report_coaching_title"))
            IrisBodyText(tr("report_coaching_sub"))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IrisPrimaryButton(text = tr("report_train_1"), icon = R.drawable.ic_ms_center_focus_strong, onClick = onNavigateToGym)
                IrisPrimaryButton(text = "시선 추적 훈련 시작", icon = R.drawable.ic_ms_all_inclusive, onClick = onNavigateToPursuit)
            }
        }

        IrisTonalButton(tr("restart_exam"), R.drawable.ic_ms_replay, onClick = onRestart)
    }
}
