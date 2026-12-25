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
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.data.EyeCheckHistoryStore
import com.example.myapplication.session.GuidedSessionViewModel
import com.example.myapplication.session.RingDirection
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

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
        if (currentPhase == 1 && currentAssessmentIndex == 0) {
            // Strictly non-scrolling Aurora single screen for Step 1 Visual Acuity (C / Number / Animal)
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val bgBrush = if (isDark) {
                Brush.verticalGradient(listOf(Color(0xFF0A1614), Color(0xFF0B1715), Color(0xFF070E0D)))
            } else {
                Brush.verticalGradient(listOf(Color(0xFFE4F7EF), Color(0xFFF2FBF7), Color(0xFFE9F8F1)))
            }
            val bloomColor = if (isDark) Color(0xFF28B88E) else Color(0xFF059669)
            val accentColor = if (isDark) Color(0xFF83ECCB) else Color(0xFF059669)
            val accentEnd = if (isDark) Color(0xFF9AF4D7) else Color(0xFF10B981)
            val trackColor = if (isDark) Color(0xFF1A2D28) else Color(0xFFD2EFE2)
            val mutedColor = if (isDark) Color(0xFF9EB3AC) else Color(0xFF47635A)

            BoxWithConstraints(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .background(bgBrush)
            ) {
                val isLandscape = maxHeight < 500.dp
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(bloomColor.copy(alpha = if (isDark) 0.20f else 0.14f), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.14f),
                            radius = size.width * 0.78f
                        ),
                        radius = size.width * 0.78f,
                        center = Offset(size.width * 0.5f, size.height * 0.14f)
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = if (isLandscape) 780.dp else 520.dp)
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("acuity_step_header"),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                            Text(
                                text = "1 / 4",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = mutedColor
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(trackColor)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.25f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Brush.horizontalGradient(listOf(bloomColor, accentEnd)))
                            )
                        }
                    }

                    VisualAcuity3DAssessmentScreen(
                        tr = tr,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        onNext = { l, r ->
                            leftAcuity = l
                            rightAcuity = r
                            currentAssessmentIndex = 1
                        }
                    )
                }
            }
        } else {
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
                        initialLeftAcuity = leftAcuity,
                        initialRightAcuity = rightAcuity,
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
    initialLeftAcuity: String?,
    initialRightAcuity: String?,
    onAssessmentSelected: (Int) -> Unit,
    onCompleted: (String, String, String, String, String) -> Unit,
    onBackToIntro: () -> Unit
) {
    val defaultRight = tr("exam_right_eye")
    val defaultLeft = tr("exam_left_eye")
    var leftAcuity by rememberSaveable(initialLeftAcuity) { mutableStateOf(initialLeftAcuity ?: "1.0 ($defaultLeft)") }
    var rightAcuity by rememberSaveable(initialRightAcuity) { mutableStateOf(initialRightAcuity ?: "1.0 ($defaultRight)") }
    var astigmatism by rememberSaveable { mutableStateOf(tr("exam_no_astigmatism")) }
    var centralVision by rememberSaveable { mutableStateOf(tr("exam_no_distortion")) }
    var contrast by rememberSaveable { mutableStateOf(tr("exam_contrast_good")) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Sequential 4-step progress header (prevents skipping stages)
        val stepLabels = listOf(
            tr("acuity_step_header"),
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

private enum class AcuityOptotype { LANDOLT, NUMBER, ANIMAL }

private val AcuityNumbers = listOf(2, 3, 5, 6, 8, 9)
private val AcuityAnimalKeys = listOf(
    "acuity_animal_fish",
    "acuity_animal_butterfly",
    "acuity_animal_rabbit",
    "acuity_animal_bird",
    "acuity_animal_cat",
    "acuity_animal_turtle"
)
internal val AcuityStageSizesDp = listOf(102, 56, 32, 21, 15)
internal val AcuityStageTargets = listOf("0.4", "0.7", "1.0", "1.5", "2.0")

private fun acuityChoiceCount(type: AcuityOptotype): Int =
    if (type == AcuityOptotype.LANDOLT) RingDirection.entries.size else 6

internal fun acuityScoreFromMask(mask: Int): String {
    return when (Integer.bitCount(mask and 0b11111)) {
        5 -> "2.0"
        4 -> "1.5"
        3 -> "1.0"
        2 -> "0.7"
        1 -> "0.4"
        else -> "0.2"
    }
}

private fun DrawScope.drawAcuityAnimal(kind: Int, fgColor: Color, cutoutColor: Color) {
    val w = size.width
    val h = size.height
    when (kind) {
        0 -> { // fish
            val body = Path().apply {
                moveTo(w * 0.12f, h * 0.50f)
                cubicTo(w * 0.28f, h * 0.20f, w * 0.62f, h * 0.20f, w * 0.74f, h * 0.48f)
                lineTo(w * 0.92f, h * 0.28f)
                lineTo(w * 0.86f, h * 0.50f)
                lineTo(w * 0.92f, h * 0.72f)
                lineTo(w * 0.74f, h * 0.52f)
                cubicTo(w * 0.62f, h * 0.80f, w * 0.28f, h * 0.80f, w * 0.12f, h * 0.50f)
                close()
            }
            drawPath(body, fgColor)
            drawCircle(cutoutColor, w * 0.048f, Offset(w * 0.30f, h * 0.46f))
        }
        1 -> { // butterfly
            drawOval(fgColor, Offset(w * 0.10f, h * 0.18f), Size(w * 0.36f, h * 0.34f))
            drawOval(fgColor, Offset(w * 0.16f, h * 0.48f), Size(w * 0.30f, h * 0.30f))
            drawOval(fgColor, Offset(w * 0.54f, h * 0.18f), Size(w * 0.36f, h * 0.34f))
            drawOval(fgColor, Offset(w * 0.54f, h * 0.48f), Size(w * 0.30f, h * 0.30f))
            drawRoundRect(fgColor, Offset(w * 0.45f, h * 0.24f), Size(w * 0.10f, h * 0.52f), CornerRadius(w * 0.05f))
            drawLine(fgColor, Offset(w * 0.48f, h * 0.26f), Offset(w * 0.38f, h * 0.10f), w * 0.035f, StrokeCap.Round)
            drawLine(fgColor, Offset(w * 0.52f, h * 0.26f), Offset(w * 0.62f, h * 0.10f), w * 0.035f, StrokeCap.Round)
        }
        2 -> { // rabbit
            drawOval(fgColor, Offset(w * 0.28f, h * 0.06f), Size(w * 0.16f, h * 0.42f))
            drawOval(fgColor, Offset(w * 0.56f, h * 0.06f), Size(w * 0.16f, h * 0.42f))
            drawCircle(fgColor, w * 0.27f, Offset(w * 0.50f, h * 0.64f))
            drawCircle(cutoutColor, w * 0.044f, Offset(w * 0.40f, h * 0.60f))
            drawCircle(cutoutColor, w * 0.044f, Offset(w * 0.60f, h * 0.60f))
        }
        3 -> { // bird
            drawCircle(fgColor, w * 0.16f, Offset(w * 0.36f, h * 0.34f))
            drawOval(fgColor, Offset(w * 0.26f, h * 0.42f), Size(w * 0.46f, h * 0.34f))
            drawPath(
                Path().apply {
                    moveTo(w * 0.22f, h * 0.32f)
                    lineTo(w * 0.08f, h * 0.38f)
                    lineTo(w * 0.24f, h * 0.43f)
                    close()
                },
                fgColor
            )
            drawPath(
                Path().apply {
                    moveTo(w * 0.66f, h * 0.52f)
                    lineTo(w * 0.90f, h * 0.40f)
                    lineTo(w * 0.84f, h * 0.64f)
                    close()
                },
                fgColor
            )
            drawCircle(cutoutColor, w * 0.038f, Offset(w * 0.33f, h * 0.32f))
        }
        4 -> { // cat
            drawPath(
                Path().apply {
                    moveTo(w * 0.20f, h * 0.44f)
                    lineTo(w * 0.22f, h * 0.12f)
                    lineTo(w * 0.42f, h * 0.30f)
                    close()
                },
                fgColor
            )
            drawPath(
                Path().apply {
                    moveTo(w * 0.80f, h * 0.44f)
                    lineTo(w * 0.78f, h * 0.12f)
                    lineTo(w * 0.58f, h * 0.30f)
                    close()
                },
                fgColor
            )
            drawCircle(fgColor, w * 0.31f, Offset(w * 0.50f, h * 0.60f))
            drawCircle(cutoutColor, w * 0.044f, Offset(w * 0.39f, h * 0.56f))
            drawCircle(cutoutColor, w * 0.044f, Offset(w * 0.61f, h * 0.56f))
        }
        else -> { // turtle
            drawArc(fgColor, 180f, 180f, true, Offset(w * 0.16f, h * 0.22f), Size(w * 0.60f, h * 0.60f))
            drawRoundRect(fgColor, Offset(w * 0.16f, h * 0.50f), Size(w * 0.60f, h * 0.14f), CornerRadius(w * 0.04f))
            drawCircle(fgColor, w * 0.10f, Offset(w * 0.84f, h * 0.46f))
            drawRoundRect(fgColor, Offset(w * 0.24f, h * 0.62f), Size(w * 0.12f, h * 0.18f), CornerRadius(w * 0.04f))
            drawRoundRect(fgColor, Offset(w * 0.56f, h * 0.62f), Size(w * 0.12f, h * 0.18f), CornerRadius(w * 0.04f))
        }
    }
}

@Composable
private fun RowScope.AcuityAuroraChoiceTile(
    height: Dp,
    bgColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.weight(1f).height(height),
        shape = RoundedCornerShape(15.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center, content = content)
    }
}

@Composable
private fun VisualAcuity3DAssessmentScreen(
    tr: (String) -> String,
    modifier: Modifier = Modifier,
    onNext: (String, String) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassCardColor = if (isDark) Color(0xFF101D1A).copy(alpha = 0.90f) else Color.White.copy(alpha = 0.96f)
    val borderColor = if (isDark) Color(0xFF213831) else Color(0xFFCAE8DB)
    val accentColor = if (isDark) Color(0xFF83ECCB) else Color(0xFF059669)
    val accentBright = if (isDark) Color(0xFF9AF4D7) else Color(0xFF10B981)
    val onAccentColor = if (isDark) Color(0xFF062118) else Color.White
    val primaryText = if (isDark) Color(0xFFF3FAF7) else Color(0xFF0B221B)
    val mutedText = if (isDark) Color(0xFF9EB3AC) else Color(0xFF47635A)
    val chipInactiveBg = if (isDark) Color(0xFF142420) else Color(0xFFE6F6EF)
    val guideBannerBg = if (isDark) Color(0xFF0C1816) else Color(0xFFF2FBF7)
    val tileBg = if (isDark) Color(0xFF14221F) else Color(0xFFF4FBF8)
    val tileBorder = if (isDark) Color(0xFF213831) else Color(0xFFCAE8DB)
    val iconBoxBg = if (isDark) Color(0xFF152A22) else Color(0xFFE2F7EE)
    val dpadBg = if (isDark) Color(0xFF172D26) else Color(0xFFE6F7F0)
    val dpadBorder = if (isDark) accentColor.copy(alpha = 0.45f) else Color(0xFFA7DEC6)
    val activeChipBrush = if (isDark) {
        Brush.horizontalGradient(listOf(Color(0xFF7AEAC6), Color(0xFF9AF4D7)))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF059669), Color(0xFF10B981)))
    }

    var optotype by rememberSaveable { mutableStateOf(AcuityOptotype.LANDOLT) }
    var eyeStep by rememberSaveable { mutableIntStateOf(0) } // 0: Right Eye, 1: Left Eye
    var stage by rememberSaveable { mutableIntStateOf(0) } // 0..4 (0.4, 0.7, 1.0, 1.5, 2.0)
    var stageCorrectMask by rememberSaveable { mutableIntStateOf(0) }
    var rightPartial by rememberSaveable { mutableStateOf<String?>(null) }
    var target by rememberSaveable { mutableIntStateOf(0) }
    var runDone by rememberSaveable { mutableStateOf(false) }

    // Packed "right|left" per optotype ("" = unmeasured)
    var resLandolt by rememberSaveable { mutableStateOf("") }
    var resNumber by rememberSaveable { mutableStateOf("") }
    var resAnimal by rememberSaveable { mutableStateOf("") }

    val rightStr = tr("exam_right_eye")
    val leftStr = tr("exam_left_eye")
    val currentTargetAcuity = AcuityStageTargets[stage.coerceIn(0, AcuityStageTargets.lastIndex)]
    val cLabel = tr("acuity_type_c")
    val numLabel = tr("acuity_type_num")
    val animalLabel = tr("acuity_type_animal")

    fun packedFor(type: AcuityOptotype): String = when (type) {
        AcuityOptotype.LANDOLT -> resLandolt
        AcuityOptotype.NUMBER -> resNumber
        AcuityOptotype.ANIMAL -> resAnimal
    }

    fun labelFor(type: AcuityOptotype): String = when (type) {
        AcuityOptotype.LANDOLT -> cLabel
        AcuityOptotype.NUMBER -> numLabel
        AcuityOptotype.ANIMAL -> animalLabel
    }

    fun measuredEntries(): List<Pair<String, String>> = listOf(
        cLabel to resLandolt,
        numLabel to resNumber,
        animalLabel to resAnimal
    ).filter { it.second.isNotEmpty() }

    val hasAnyMeasured = resLandolt.isNotEmpty() || resNumber.isNotEmpty() || resAnimal.isNotEmpty()

    fun startRun(type: AcuityOptotype) {
        optotype = type
        eyeStep = 0
        stage = 0
        stageCorrectMask = 0
        rightPartial = null
        runDone = false
        target = Random.nextInt(acuityChoiceCount(type))
    }

    fun handleChipClick(type: AcuityOptotype) {
        val isCompleted = packedFor(type).isNotEmpty()
        if (type == optotype) {
            if (runDone) startRun(type)
            return
        }
        if (isCompleted) {
            optotype = type
            runDone = true
        } else {
            startRun(type)
        }
    }

    fun buildFinalAcuityPair(): Pair<String, String> {
        val entries = measuredEntries()
        return if (entries.isEmpty()) {
            "0.2 ($leftStr)" to "0.2 ($rightStr)"
        } else if (entries.size == 1) {
            val (name, packed) = entries[0]
            val parts = packed.split("|")
            val rScore = parts.getOrElse(0) { "0.2" }
            val lScore = parts.getOrElse(1) { "0.2" }
            "$lScore ($leftStr · $name)" to "$rScore ($rightStr · $name)"
        } else {
            val rightText = "$rightStr(${entries.joinToString("/") { "${it.first} ${it.second.split("|").getOrElse(0) { "0.2" }}" }})"
            val leftText = "$leftStr(${entries.joinToString("/") { "${it.first} ${it.second.split("|").getOrElse(1) { "0.2" }}" }})"
            leftText to rightText
        }
    }

    val handleAnswer = { answer: Int ->
        val updatedMask = if (answer == target) (stageCorrectMask or (1 shl stage)) else stageCorrectMask
        if (stage < AcuityStageTargets.lastIndex) {
            stageCorrectMask = updatedMask
            stage += 1
        } else {
            val measured = acuityScoreFromMask(updatedMask)
            if (eyeStep == 0) {
                rightPartial = measured
                eyeStep = 1
                stage = 0
                stageCorrectMask = 0
            } else {
                val packed = "${rightPartial ?: "0.2"}|$measured"
                when (optotype) {
                    AcuityOptotype.LANDOLT -> resLandolt = packed
                    AcuityOptotype.NUMBER -> resNumber = packed
                    AcuityOptotype.ANIMAL -> resAnimal = packed
                }
                runDone = true
            }
        }
        val count = acuityChoiceCount(optotype)
        var next = Random.nextInt(count)
        if (next == target) next = (next + 1) % count
        target = next
    }

    @Composable
    fun HeaderRow() {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconBoxBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = tr("acuity_card_title_fmt").format(if (eyeStep == 0) rightStr else leftStr),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!runDone) {
                Surface(
                    color = iconBoxBg,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "${tr("acuity_stage_badge_fmt").format(stage + 1)} · $currentTargetAcuity",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) accentBright else accentColor,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    @Composable
    fun OptotypeChipsRow() {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AcuityOptotype.entries.forEach { type ->
                val selected = optotype == type
                val done = packedFor(type).isNotEmpty()
                val text = (if (done) "✓ " else "") + labelFor(type)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .then(
                            if (selected) {
                                Modifier.background(activeChipBrush)
                            } else {
                                Modifier
                                    .background(chipInactiveBg)
                                    .border(1.dp, if (done) accentColor.copy(alpha = 0.55f) else borderColor, RoundedCornerShape(18.dp))
                            }
                        )
                        .clickable { handleChipClick(type) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = text,
                        fontSize = 12.5.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (selected) onAccentColor else if (done) (if (isDark) accentBright else accentColor) else mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }
        }
    }

    @Composable
    fun GuideBanner() {
        Surface(
            color = guideBannerBg,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            val cover = if (eyeStep == 0) tr("acuity_cover_left") else tr("acuity_cover_right")
            val task = when (optotype) {
                AcuityOptotype.LANDOLT -> tr("acuity_task_c")
                AcuityOptotype.NUMBER -> tr("acuity_task_num")
                AcuityOptotype.ANIMAL -> tr("acuity_task_animal")
            }
            Text(
                text = "$cover $task",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 16.sp,
                color = mutedText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }
    }

    @Composable
    fun OptotypeDisplayBox(boxModifier: Modifier) {
        val density = LocalDensity.current
        Surface(
            modifier = boxModifier,
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            border = BorderStroke(1.4.dp, accentColor.copy(alpha = 0.35f)),
            shadowElevation = 3.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize()
            ) {
                val rawDp = AcuityStageSizesDp[stage.coerceIn(0, AcuityStageSizesDp.lastIndex)].dp
                val clampedDp = minOf(rawDp, (maxHeight - 44.dp).coerceAtLeast(15.dp) * 0.82f, maxWidth * 0.72f)

                // Top HUD row: live target acuity pill + 5-step scale (0.4 · 0.7 · 1.0 · 1.5 · 2.0)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0xFFE6F7F0),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = tr("acuity_measuring_target_fmt").format(currentTargetAcuity),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF064E3B),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AcuityStageTargets.forEachIndexed { idx, label ->
                            if (idx == stage) {
                                Surface(
                                    color = Color(0xFF059669),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF94A3B8),
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 1.dp)
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (optotype) {
                        AcuityOptotype.LANDOLT -> {
                            val direction = RingDirection.entries[target.coerceIn(0, RingDirection.entries.lastIndex)]
                            Canvas(Modifier.size(clampedDp)) {
                                val stroke = size.width * 0.22f
                                drawArc(
                                    color = Color(0xFF0A0F0E),
                                    startAngle = direction.startAngle,
                                    sweepAngle = 270f,
                                    useCenter = false,
                                    topLeft = Offset(stroke / 2f, stroke / 2f),
                                    size = Size(size.width - stroke, size.height - stroke),
                                    style = Stroke(width = stroke, cap = StrokeCap.Butt)
                                )
                            }
                        }
                        AcuityOptotype.NUMBER -> {
                            val fontSp = with(density) { (clampedDp * 0.86f).toSp() }
                            Text(
                                text = AcuityNumbers[target.coerceIn(0, AcuityNumbers.lastIndex)].toString(),
                                fontSize = fontSp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF0A0F0E),
                                maxLines = 1
                            )
                        }
                        AcuityOptotype.ANIMAL -> {
                            Canvas(Modifier.size(clampedDp * 0.94f)) {
                                drawAcuityAnimal(
                                    kind = target.coerceIn(0, 5),
                                    fgColor = Color(0xFF0A0F0E),
                                    cutoutColor = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun AnswerControlsBlock() {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            when (optotype) {
                AcuityOptotype.LANDOLT -> {
                    @Composable
                    fun DirBtn(dir: RingDirection, icon: ImageVector, desc: String) {
                        Surface(
                            onClick = { handleAnswer(dir.ordinal) },
                            shape = CircleShape,
                            color = dpadBg,
                            border = BorderStroke(1.2.dp, dpadBorder),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = desc,
                                    tint = primaryText,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DirBtn(RingDirection.UP, Icons.Rounded.KeyboardArrowUp, tr("dir_up"))
                        Row(horizontalArrangement = Arrangement.spacedBy(56.dp)) {
                            DirBtn(RingDirection.LEFT, Icons.Rounded.KeyboardArrowLeft, tr("dir_left"))
                            DirBtn(RingDirection.RIGHT, Icons.Rounded.KeyboardArrowRight, tr("dir_right"))
                        }
                        DirBtn(RingDirection.DOWN, Icons.Rounded.KeyboardArrowDown, tr("dir_down"))
                    }
                }
                AcuityOptotype.NUMBER -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AcuityNumbers.chunked(3).forEachIndexed { rowIdx, rowNums ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowNums.forEachIndexed { colIdx, num ->
                                    val idx = rowIdx * 3 + colIdx
                                    AcuityAuroraChoiceTile(
                                        height = 52.dp,
                                        bgColor = tileBg,
                                        borderColor = tileBorder,
                                        onClick = { handleAnswer(idx) }
                                    ) {
                                        Text(
                                            text = num.toString(),
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = primaryText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                AcuityOptotype.ANIMAL -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AcuityAnimalKeys.chunked(3).forEachIndexed { rowIdx, rowKeys ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowKeys.forEachIndexed { colIdx, key ->
                                    val idx = rowIdx * 3 + colIdx
                                    AcuityAuroraChoiceTile(
                                        height = 68.dp,
                                        bgColor = tileBg,
                                        borderColor = tileBorder,
                                        onClick = { handleAnswer(idx) }
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Canvas(Modifier.size(28.dp)) {
                                                drawAcuityAnimal(
                                                    kind = idx,
                                                    fgColor = primaryText,
                                                    cutoutColor = tileBg
                                                )
                                            }
                                            Text(
                                                text = tr(key),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = primaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (hasAnyMeasured) {
                TextButton(
                    onClick = {
                        val (l, r) = buildFinalAcuityPair()
                        onNext(l, r)
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text(
                        text = "${tr("acuity_skip_to_next")} →",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        maxLines = 1
                    )
                }
            }
        }
    }

    @Composable
    fun CompletedSummaryBlock(summaryModifier: Modifier) {
        val entries = measuredEntries()
        val unmeasured = AcuityOptotype.entries.filter { packedFor(it).isEmpty() }

        Column(
            modifier = summaryModifier,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(42.dp)
                )
                Text(
                    text = tr("acuity_done_title"),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = primaryText,
                    textAlign = TextAlign.Center
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    entries.forEach { (name, packed) ->
                        val parts = packed.split("|")
                        val rScore = parts.getOrElse(0) { "0.2" }
                        val lScore = parts.getOrElse(1) { "0.2" }
                        Surface(
                            color = iconBoxBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "✓ $name",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) accentBright else accentColor
                                )
                                Text(
                                    text = "$rightStr $rScore · $leftStr $lScore",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = primaryText
                                )
                            }
                        }
                    }
                }
                Text(
                    text = tr("acuity_done_more"),
                    fontSize = 11.5.sp,
                    color = mutedText,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )
                if (unmeasured.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        unmeasured.forEach { other ->
                            Surface(
                                onClick = { startRun(other) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp),
                                shape = RoundedCornerShape(19.dp),
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                    Text(
                                        text = tr("acuity_measure_also_fmt").format(labelFor(other)),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) accentBright else accentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(activeChipBrush)
                    .clickable {
                        val (l, r) = buildFinalAcuityPair()
                        onNext(l, r)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${tr("next_exam")} →",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = onAccentColor,
                    maxLines = 1
                )
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompactHeight = maxHeight < 460.dp
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(24.dp),
            color = glassCardColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = if (isDark) 2.dp else 1.5.dp
        ) {
            if (isCompactHeight) {
                // Landscape 2-column layout (zero scrolling, crisp aspect ratio)
                if (runDone) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeaderRow()
                        OptotypeChipsRow()
                        CompletedSummaryBlock(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.46f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeaderRow()
                            OptotypeChipsRow()
                            OptotypeDisplayBox(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(0.54f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            GuideBanner()
                            AnswerControlsBlock()
                        }
                    }
                }
            } else {
                // Portrait non-scrolling single screen (white optotype canvas flexes with weight(1f))
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeaderRow()
                    OptotypeChipsRow()
                    if (runDone) {
                        CompletedSummaryBlock(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    } else {
                        GuideBanner()
                        OptotypeDisplayBox(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                        AnswerControlsBlock()
                    }
                }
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
                    interpretation = tr("acuity_report_interp")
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
