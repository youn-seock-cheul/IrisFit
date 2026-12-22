package com.example.myapplication.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.myapplication.R
import com.example.myapplication.data.EyeCheckHistoryStore
import com.example.myapplication.session.GuidedSessionViewModel
import com.example.myapplication.session.RingDirection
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
            bottomExtraPadding = 24.dp
        ) { _ ->
            when (currentPhase) {
                0 -> {
                    IrisTrainingModeSwitcher(
                        currentRoute = "exam",
                        sessionModel = sessionModel,
                        onSelectExam = {},
                        onSelectGym = onNavigateToGym,
                        onSelectPursuit = onNavigateToPursuit
                    )
                    VisionIntroScreen(tr = tr, onStart = { currentPhase = 1 })
                }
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
    var isFaceDetected by rememberSaveable { mutableStateOf(false) }
    var realCameraDistanceCm by rememberSaveable { mutableIntStateOf(0) }
    var showGuideDialog by rememberSaveable { mutableStateOf(false) }
    val isDistanceOptimal = isFaceDetected && realCameraDistanceCm in 35..45

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Compact header with optional (?) tooltip dialog instead of verbose wall of text
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("exam_sensor_title"),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tr("exam_sensor_sub"),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            IconButton(onClick = { showGuideDialog = true }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                    contentDescription = tr("exam_intro_banner_title"),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (isLiveCameraDistanceSupported) {
            Surface(
                color = if (isDistanceOptimal) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, if (isDistanceOptimal) Color(0xFF00E676) else MaterialTheme.colorScheme.outlineVariant),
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
                            .height(220.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                2.dp,
                                if (isDistanceOptimal) Color(0xFF00E676) else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        SmartCameraDistancePreview(
                            permissionBtnLabel = tr("exam_camera_permission_btn"),
                            onFaceDistance = { detected, distanceCm ->
                                isFaceDetected = detected
                                realCameraDistanceCm = distanceCm
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        if (isFaceDetected) {
                            Box(
                                modifier = Modifier
                                    .size(120.dp)
                                    .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                                    .border(2.5.dp, Color(0xFF00E676), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.lumi_origin_00),
                                    contentDescription = "AR Profile Character Mask",
                                    modifier = Modifier
                                        .size(102.dp)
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
                            color = if (isDistanceOptimal) Color(0xFF00E676) else MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Surface(
                            color = if (isDistanceOptimal) Color(0xFF00E676).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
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
                                color = if (isDistanceOptimal) Color(0xFF00E676) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        } else {
            IrisInfoBanner(
                icon = R.drawable.ic_ms_visibility,
                title = "40cm 기준 거리 안내",
                text = "스마트폰과 눈 사이를 약 40cm(팔을 가볍게 뻗은 거리)로 유지한 뒤 바로 시작해 주세요."
            )
        }

        // Start button placed immediately under calibration for zero-scroll quick start
        IrisPrimaryButton(
            text = if (!isLiveCameraDistanceSupported || isDistanceOptimal) {
                tr("exam_start_active")
            } else {
                tr("exam_start_inactive")
            },
            icon = R.drawable.ic_ms_arrow_forward,
            enabled = true,
            onClick = onStart
        )
    }

    if (showGuideDialog) {
        AlertDialog(
            onDismissRequest = { showGuideDialog = false },
            title = { Text(tr("exam_intro_banner_title"), fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IrisBodyText(tr("exam_intro_banner_text"))
                    Text(tr("exam_suite_title"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(tr("exam_suite_1"), fontSize = 12.sp)
                    Text(tr("exam_suite_2"), fontSize = 12.sp)
                    Text(tr("exam_suite_3"), fontSize = 12.sp)
                    Text(tr("exam_suite_4"), fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { showGuideDialog = false }) {
                    Text(tr("btn_close"), fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun IrisSelectableChoiceCard(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = text,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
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
    var leftAcuity by rememberSaveable { mutableStateOf("1.0 ($defaultLeft)") }
    var rightAcuity by rememberSaveable { mutableStateOf("1.0 ($defaultRight)") }
    var astigmatism by rememberSaveable { mutableStateOf(tr("exam_no_astigmatism")) }
    var centralVision by rememberSaveable { mutableStateOf(tr("exam_no_distortion")) }
    var contrast by rememberSaveable { mutableStateOf(tr("exam_contrast_good")) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Sequential 4-step progress header (prevents skipping stages)
        val stepLabels = listOf(
            "1/4 · 시력 선명도",
            "2/4 · 난시 균형",
            "3/4 · 중심 시야 격자",
            "4/4 · 저대비 시인성"
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stepLabels.getOrElse(assessmentIndex) { stepLabels[0] },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${assessmentIndex + 1} / 4",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LinearProgressIndicator(
                progress = { (assessmentIndex + 1) / 4f },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            )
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
    var correctInLevel by rememberSaveable { mutableIntStateOf(0) }
    var rightResult by rememberSaveable { mutableStateOf<String?>(null) }
    var direction by rememberSaveable { mutableStateOf(RingDirection.UP) }
    val sizes = listOf(130, 90, 60, 40, 26, 18)
    val acuityScale = listOf("0.2", "0.4", "0.6", "0.8", "1.0", "1.2")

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
        val updatedCorrect = correctInLevel + if (answer == direction) 1 else 0
        if (trial < 2) {
            correctInLevel = updatedCorrect
            trial++
        } else {
            val passedLevel = updatedCorrect >= 2
            if (passedLevel && level < sizes.lastIndex) {
                level++
                trial = 0
                correctInLevel = 0
            } else {
                val measuredAcuity = when {
                    passedLevel -> acuityScale[level]
                    level > 0 -> acuityScale[level - 1]
                    else -> "0.1"
                }
                if (eyeStep == 0) {
                    rightResult = "$measuredAcuity ($rightStr)"
                    eyeStep = 1
                    level = 0
                    trial = 0
                    correctInLevel = 0
                } else {
                    val leftResult = "$measuredAcuity ($leftStr)"
                    onNext(leftResult, rightResult ?: "0.1 ($rightStr)")
                }
            }
        }
        val candidates = RingDirection.entries.filter { it != direction }
        direction = candidates.random()
    }

    IrisCard {
        IrisCardHeader(R.drawable.ic_ms_visibility, "01. 시력 선명도 (${if (eyeStep == 0) rightStr else leftStr})")

        // Clear eye-covering instruction banner
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Visibility,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (eyeStep == 0) {
                        "왼쪽 눈을 손으로 가리고 오른쪽 눈으로만 뚫린 방향을 선택하세요."
                    } else {
                        "이제 오른쪽 눈을 손으로 가리고 왼쪽 눈으로만 뚫린 방향을 선택하세요."
                    },
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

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

        Text(
            text = "${tr("acuity_step_fmt").format(level + 1)} · ${trial + 1}/3",
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )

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

    IrisCard {
        IrisCardHeader(R.drawable.ic_ms_visibility, "02. 난시 방사선 균형 점검")
        IrisBodyText(tr("astig_prompt"))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(Color.White, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(185.dp)) {
                val center = Offset(size.width / 2, size.height / 2)
                repeat(12) { index ->
                    val angle = Math.toRadians(index * 15.0)
                    val dx = (size.width * 0.44f * cos(angle)).toFloat()
                    val dy = (size.height * 0.44f * sin(angle)).toFloat()
                    drawLine(
                        color = Color.Black,
                        start = Offset(center.x - dx, center.y - dy),
                        end = Offset(center.x + dx, center.y + dy),
                        strokeWidth = if (index % 3 == 0) 3.2f else 1.8f
                    )
                }
                drawCircle(Color.White, radius = 14f, center = center)
                drawCircle(Color.Black, radius = 4.5f, center = center)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                tr("astig_choice_1"),
                tr("astig_choice_2"),
                tr("astig_choice_3")
            ).forEach { choice ->
                IrisSelectableChoiceCard(
                    text = choice,
                    selected = response == choice,
                    onClick = { response = choice }
                )
            }
        }
        IrisPrimaryButton(text = tr("next_exam"), icon = R.drawable.ic_ms_arrow_forward, onClick = { onNext(response) })
    }
}

@Composable
private fun CentralVisionClinicalGridCubeAssessmentScreen(tr: (String) -> String, onNext: (String) -> Unit) {
    var response by rememberSaveable { mutableStateOf("") }
    val defaultGridChoice = tr("grid_choice_1")
    if (response.isEmpty()) response = defaultGridChoice

    IrisCard {
        IrisCardHeader(R.drawable.ic_ms_visibility, "03. 중심 시야 암슬러 격자 점검")
        IrisBodyText(tr("grid_prompt"))

        // Authentic static 10x10 Amsler Grid with central fixation point
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .background(Color.White, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(210.dp)) {
                val cells = 10
                val step = size.width / cells
                for (i in 0..cells) {
                    val pos = i * step
                    val stroke = if (i == 0 || i == cells) 3f else 1.4f
                    drawLine(Color.Black, Offset(pos, 0f), Offset(pos, size.height), strokeWidth = stroke)
                    drawLine(Color.Black, Offset(0f, pos), Offset(size.width, pos), strokeWidth = stroke)
                }
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(Color(0xFFDC3545), radius = 7.5f, center = center)
                drawCircle(Color.White, radius = 2.5f, center = center)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                tr("grid_choice_1"),
                tr("grid_choice_2"),
                tr("grid_choice_3")
            ).forEach { choice ->
                IrisSelectableChoiceCard(
                    text = choice,
                    selected = response == choice,
                    onClick = { response = choice }
                )
            }
        }
        IrisPrimaryButton(text = tr("next_exam"), icon = R.drawable.ic_ms_arrow_forward, onClick = { onNext(response) })
    }
}

@Composable
private fun Contrast3DAssessmentScreen(tr: (String) -> String, onNext: (String) -> Unit) {
    var response by rememberSaveable { mutableStateOf("") }
    val defaultContrast = tr("contrast_choice_1")
    if (response.isEmpty()) response = defaultContrast

    IrisCard {
        IrisCardHeader(R.drawable.ic_ms_visibility, "04. 다단계 저대비 시인성 점검")
        IrisBodyText(tr("contrast_prompt"))

        // Multi-level contrast ladder (100% -> 45% -> 18% -> 6%)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(16.dp))
                .padding(vertical = 14.dp, horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            listOf(
                "100%" to ("H  K  N  O" to 0.92f),
                "45%" to ("R  S  Z  V" to 0.45f),
                "18%" to ("C  D  H  N" to 0.18f),
                "6%" to ("E  S  D  N" to 0.08f)
            ).forEach { (pct, rowSpec) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pct,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF64748B)
                    )
                    Text(
                        text = rowSpec.first,
                        color = Color.Black.copy(alpha = rowSpec.second),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 4.sp
                    )
                    Spacer(modifier = Modifier.width(28.dp))
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                tr("contrast_choice_1"),
                tr("contrast_choice_2"),
                tr("contrast_choice_3")
            ).forEach { choice ->
                IrisSelectableChoiceCard(
                    text = choice,
                    selected = response == choice,
                    onClick = { response = choice }
                )
            }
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

    val hasAstigFlag = astigmatismResult != null && astigmatismResult != tr("astig_choice_1") && astigmatismResult != tr("exam_no_astigmatism")
    val hasGridFlag = centralVisionResult != null && centralVisionResult != tr("grid_choice_1") && centralVisionResult != tr("exam_no_distortion")
    val hasContrastFlag = contrastResult != null && contrastResult != tr("contrast_choice_1") && contrastResult != tr("exam_contrast_good")
    val needsAttention = hasAstigFlag || hasGridFlag || hasContrastFlag

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Overall Self-Check Interpretation Header
        Surface(
            color = if (needsAttention) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f) else Color(0xFF10B981).copy(alpha = 0.14f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, if (needsAttention) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else Color(0xFF10B981).copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (needsAttention) "자가 점검 결과: 주의 항목이 감지되었습니다" else "자가 점검 결과: 전반적으로 양호합니다",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (needsAttention) MaterialTheme.colorScheme.error else Color(0xFF059669)
                )
                Text(
                    text = if (needsAttention) {
                        "선명도나 격자 왜곡·대비 저하가 느껴진다면 화면 휴식 후 변화가 지속될 경우 안과 전문의 상담을 권장합니다."
                    } else {
                        "40cm 기준 근거리 선명도, 난시 균형, 중심 시야 격자, 저대비 시인성 모두 특이 소견 없이 안정적입니다."
                    },
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        IrisCard {
            IrisCardHeader(R.drawable.ic_ms_analytics, tr("report_title"))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
                ReportInterpretationItem(
                    label = "01. 근거리 선명도 (양안)",
                    value = "${rightAcuity ?: unmeasuredStr} · ${leftAcuity ?: unmeasuredStr}",
                    interpretation = "란돌트 C 6단계 측정 결과로, 양안 선명도 균형을 확인했습니다."
                )
                ReportInterpretationItem(
                    label = "02. 난시 방사선 균형",
                    value = astigmatismResult ?: unmeasuredStr,
                    interpretation = if (hasAstigFlag) "일부 방향의 선이 흐리거나 굵어 보일 수 있어 피로 누적 여부를 점검하세요." else "모든 방향의 선 굵기가 균일하게 인지됩니다."
                )
                ReportInterpretationItem(
                    label = "03. 중심 시야 암슬러 격자",
                    value = centralVisionResult ?: normalStr,
                    interpretation = if (hasGridFlag) "격자 선이 휘어 보이거나 끊겨 보인 항목이 선택되었습니다. 지속 시 안과 진료를 권장합니다." else "중심 시야 내 격자 왜곡이나 결손이 감지되지 않았습니다."
                )
                ReportInterpretationItem(
                    label = "04. 저대비 야간 시인성",
                    value = contrastResult ?: goodStr,
                    interpretation = if (hasContrastFlag) "어두운 배경에서의 문자 구분력이 낮아져 화면 밝기 조절과 휴식이 도움됩니다." else "낮은 명암 대비에서도 글자 윤곽이 선명하게 구분됩니다."
                )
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

@Composable
private fun ReportInterpretationItem(
    label: String,
    value: String,
    interpretation: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(interpretation, fontSize = 11.5.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
