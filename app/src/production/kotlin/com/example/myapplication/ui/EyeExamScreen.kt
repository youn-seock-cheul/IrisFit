package com.example.myapplication.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.data.CareTrend
import com.example.myapplication.data.EyeCareSnapshot
import com.example.myapplication.data.EyeCheckHistoryStore
import com.example.myapplication.data.EyeCheckRecord
import com.example.myapplication.session.GuidedSessionViewModel
import com.example.myapplication.session.RingDirection
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * IrisFit 6-Step Everyday-Language Eye Care Suite with Lumi Speech-Bubble Guides,
 * Lumi Care Memory (history & trend badges), and Option A Release-Safe Hybrid Blink Check.
 */
@Composable
fun EyeExamScreen(
    sessionModel: GuidedSessionViewModel,
    onNavigateToGym: () -> Unit = {},
    onNavigateToPursuit: () -> Unit = {},
    onBack: () -> Unit
) {
    val tr: (String) -> String = sessionModel::tr
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        EyeCheckHistoryStore.init(context)
    }
    val historyRecords by EyeCheckHistoryStore.records.collectAsState()
    var showHistoryDialog by rememberSaveable { mutableStateOf(false) }

    var currentPhase by rememberSaveable { mutableIntStateOf(0) } // 0: Intro, 1: 6-Step Care Flow, 2: Report
    var currentAssessmentIndex by rememberSaveable { mutableIntStateOf(0) } // 0..5

    // Session state
    var rightClarityShort by rememberSaveable { mutableStateOf("1.0") }
    var leftClarityShort by rememberSaveable { mutableStateOf("1.0") }
    var clarityDetail by rememberSaveable { mutableStateOf("") }
    var lineStatus by rememberSaveable { mutableStateOf("good") }
    var lineDetail by rememberSaveable { mutableStateOf("") }
    var gridStatus by rememberSaveable { mutableStateOf("good") }
    var gridDetail by rememberSaveable { mutableStateOf("") }
    var contrastStatus by rememberSaveable { mutableStateOf("good") }
    var contrastDetail by rememberSaveable { mutableStateOf("") }
    var colorStatus by rememberSaveable { mutableStateOf("good") }
    var colorDetail by rememberSaveable { mutableStateOf("") }
    var blinkStatus by rememberSaveable { mutableStateOf("skipped") }
    var blinkDetail by rememberSaveable { mutableStateOf("") }
    var hasRecordedSession by rememberSaveable { mutableStateOf(false) }
    var previousSnapshotRecord by remember { mutableStateOf<EyeCheckRecord?>(null) }

    val latestSnapRecord = remember(historyRecords) {
        historyRecords.firstOrNull { it.snapshot != null }
    }

    LaunchedEffect(currentPhase) {
        if (currentPhase == 2 && !hasRecordedSession) {
            val snapshot = EyeCareSnapshot(
                rightClarity = rightClarityShort,
                leftClarity = leftClarityShort,
                clarityDetail = clarityDetail.ifBlank { "${tr("exam_right_eye")} $rightClarityShort · ${tr("exam_left_eye")} $leftClarityShort" },
                lineStatus = lineStatus,
                lineDetail = lineDetail.ifBlank { tr("care_status_good_short") },
                gridStatus = gridStatus,
                gridDetail = gridDetail.ifBlank { tr("care_status_good_short") },
                contrastStatus = contrastStatus,
                contrastDetail = contrastDetail.ifBlank { tr("care_status_good_short") },
                colorStatus = colorStatus,
                colorDetail = colorDetail.ifBlank { tr("care_status_good_short") },
                blinkStatus = blinkStatus,
                blinkDetail = blinkDetail.ifBlank { tr("blink_res_skipped") }
            )
            EyeCheckHistoryStore.recordComprehensiveCareCheck(context = context, snapshot = snapshot)
            sessionModel.recordCareRestCredit(20)
            previousSnapshotRecord = EyeCheckHistoryStore.previousComprehensiveRecord(context, skipLatest = true)
            hasRecordedSession = true
        }
    }

    // Focus Mode pager state is hoisted so both the header back arrow and the system
    // back gesture can step backward one exam page at a time.
    val totalSteps = 6
    val safePage = currentAssessmentIndex.coerceIn(0, totalSteps - 1)
    val pagerState = rememberPagerState(initialPage = safePage, pageCount = { totalSteps })
    val coroutineScope = rememberCoroutineScope()

    // Snap the pager to the selected step whenever the 6-step flow is (re)entered.
    LaunchedEffect(currentPhase) {
        if (currentPhase == 1) {
            pagerState.scrollToPage(currentAssessmentIndex.coerceIn(0, totalSteps - 1))
        }
    }

    // Unified back behavior: step back through the 6-step flow one page at a time,
    // then return to the exam intro, and finally leave the exam screen.
    val handleExamBack: () -> Unit = {
        when {
            currentPhase == 1 -> {
                val previousPage = pagerState.currentPage - 1
                if (previousPage >= 0) {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(previousPage)
                    }
                } else {
                    currentPhase = 0
                }
            }
            currentPhase > 0 -> currentPhase = 0
            else -> onBack()
        }
    }

    BackHandler(onBack = handleExamBack)

    Scaffold(
        topBar = {
            // Focus Mode hides the stacked IrisTopBar during the active 6-step exam.
            if (currentPhase != 1) {
                IrisTopBar(tr("gym_exam_title"), tr("gym_back"), handleExamBack)
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (currentPhase == 1) {
            val stepHeaders = listOf(
                tr("care_step1_header"),
                tr("care_step2_header"),
                tr("care_step3_header"),
                tr("care_step4_header"),
                tr("care_step5_header"),
                tr("care_step6_header")
            )
            val prevHint = EyeCheckHistoryStore.stepPreviousHint(currentAssessmentIndex, latestSnapRecord, tr)

            // Focus Mode pager: grab and swipe left/right between the 6 check steps.
            // User swipe (pager) -> selected step
            LaunchedEffect(pagerState.currentPage) {
                val page = pagerState.currentPage
                if (page != currentAssessmentIndex) currentAssessmentIndex = page
            }
            // Step completion button (selected step) -> animate pager to the new step
            LaunchedEffect(currentAssessmentIndex) {
                val target = currentAssessmentIndex.coerceIn(0, totalSteps - 1)
                if (pagerState.currentPage != target && !pagerState.isScrollInProgress) {
                    pagerState.animateScrollToPage(target)
                }
            }

            val currentHeader = stepHeaders.getOrElse(safePage) { stepHeaders[0] }
            val currentTitle = currentHeader.substringAfter("·", currentHeader).trim().ifBlank { currentHeader }
            // Read inside the header only, so the swipe offset refreshes just the 3dp line.
            val progress: () -> Float = {
                val continuousPage = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                    .coerceIn(0f, (totalSteps - 1).toFloat())
                (continuousPage + 1f) / totalSteps
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(padding)
            ) {
                val isLandscape = maxHeight < 500.dp

                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = if (isLandscape) 820.dp else 520.dp)
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FocusExamHeader(
                        title = currentTitle,
                        stepNumber = safePage + 1,
                        stepCount = totalSteps,
                        progress = progress,
                        backLabel = tr("gym_back"),
                        onBack = handleExamBack
                    )

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        beyondViewportPageCount = 1
                    ) { page ->
                        val stepModifier = Modifier.fillMaxSize()
                        when (page) {
                            0 -> VisualAcuity3DAssessmentScreen(
                                tr = tr,
                                prevHint = prevHint,
                                modifier = stepModifier,
                                onNext = { lDetail, rDetail ->
                                    leftClarityShort = EyeCheckHistoryStore.parseLeadingAcuityValue(lDetail)?.toString() ?: "0.2"
                                    rightClarityShort = EyeCheckHistoryStore.parseLeadingAcuityValue(rDetail)?.toString() ?: "0.2"
                                    clarityDetail = "$rDetail · $lDetail"
                                    currentAssessmentIndex = 1
                                }
                            )
                            1 -> LineBalanceCareStepScreen(
                                tr = tr,
                                prevHint = prevHint,
                                modifier = stepModifier,
                                onNext = { status, detail ->
                                    lineStatus = status
                                    lineDetail = detail
                                    currentAssessmentIndex = 2
                                }
                            )
                            2 -> AmslerGridCareStepScreen(
                                tr = tr,
                                prevHint = prevHint,
                                modifier = stepModifier,
                                onNext = { status, detail ->
                                    gridStatus = status
                                    gridDetail = detail
                                    currentAssessmentIndex = 3
                                }
                            )
                            3 -> ContrastFocusCareStepScreen(
                                tr = tr,
                                prevHint = prevHint,
                                modifier = stepModifier,
                                onNext = { status, detail ->
                                    contrastStatus = status
                                    contrastDetail = detail
                                    currentAssessmentIndex = 4
                                }
                            )
                            4 -> ColorPlateCareStepScreen(
                                tr = tr,
                                prevHint = prevHint,
                                modifier = stepModifier,
                                onNext = { status, detail ->
                                    colorStatus = status
                                    colorDetail = detail
                                    currentAssessmentIndex = 5
                                }
                            )
                            else -> BlinkDrynessCareStepScreen(
                                tr = tr,
                                prevHint = prevHint,
                                modifier = stepModifier,
                                onComplete = { status, detail ->
                                    blinkStatus = status
                                    blinkDetail = detail
                                    currentPhase = 2
                                }
                            )
                        }
                    }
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
                        VisionIntroScreen(
                            tr = tr,
                            latestRecord = latestSnapRecord,
                            hasHistory = historyRecords.isNotEmpty(),
                            onOpenHistory = { showHistoryDialog = true },
                            onStart = {
                                hasRecordedSession = false
                                currentAssessmentIndex = 0
                                currentPhase = 1
                            },
                            onJumpStep = { idx ->
                                hasRecordedSession = false
                                currentAssessmentIndex = idx
                                currentPhase = 1
                            }
                        )
                    }
                    else -> VisionReportScreen(
                        tr = tr,
                        snapshot = EyeCareSnapshot(
                            rightClarity = rightClarityShort,
                            leftClarity = leftClarityShort,
                            clarityDetail = clarityDetail.ifBlank { "${tr("exam_right_eye")} $rightClarityShort · ${tr("exam_left_eye")} $leftClarityShort" },
                            lineStatus = lineStatus,
                            lineDetail = lineDetail.ifBlank { tr("care_status_good_short") },
                            gridStatus = gridStatus,
                            gridDetail = gridDetail.ifBlank { tr("care_status_good_short") },
                            contrastStatus = contrastStatus,
                            contrastDetail = contrastDetail.ifBlank { tr("care_status_good_short") },
                            colorStatus = colorStatus,
                            colorDetail = colorDetail.ifBlank { tr("care_status_good_short") },
                            blinkStatus = blinkStatus,
                            blinkDetail = blinkDetail.ifBlank { tr("blink_res_skipped") }
                        ),
                        previousSnapshot = previousSnapshotRecord?.snapshot,
                        onOpenHistory = { showHistoryDialog = true },
                        onRestart = {
                            hasRecordedSession = false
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

    if (showHistoryDialog) {
        LumiCareHistoryDialog(
            records = historyRecords,
            tr = tr,
            onDismiss = { showHistoryDialog = false }
        )
    }
}

/**
 * Ultra-slim Focus Mode top bar shown only during the active 6-step self-check:
 * a single back arrow, the concise current step title, a clean "N / 6" counter,
 * and one thin 3dp progress line right beneath.
 */
@Composable
private fun FocusExamHeader(
    title: String,
    stepNumber: Int,
    stepCount: Int,
    progress: () -> Float,
    backLabel: String,
    onBack: () -> Unit
) {
    val palette = rememberCareAuroraPalette()
    val progressFraction = progress().coerceIn(0f, 1f)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_ms_arrow_back),
                    contentDescription = backLabel,
                    tint = palette.primaryText,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "$stepNumber / $stepCount",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp,
                color = if (palette.isDark) palette.accentBright else palette.accent,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(palette.border.copy(alpha = if (palette.isDark) 0.45f else 0.55f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progressFraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.horizontalGradient(listOf(palette.accent, palette.accentBright)))
            )
        }
    }
}

@Composable
private fun VisionIntroScreen(
    tr: (String) -> String,
    latestRecord: EyeCheckRecord?,
    hasHistory: Boolean,
    onOpenHistory: () -> Unit,
    onStart: () -> Unit,
    onJumpStep: (Int) -> Unit
) {
    val palette = rememberCareAuroraPalette()
    var isFaceDetected by rememberSaveable { mutableStateOf(false) }
    var realCameraDistanceCm by rememberSaveable { mutableIntStateOf(0) }
    val isDistanceOptimal = isFaceDetected && realCameraDistanceCm in 35..45
    val lumiBriefing = remember(latestRecord, tr) {
        EyeCheckHistoryStore.buildPreExamLumiBriefing(latestRecord, tr)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Unified airy hero card: Lumi's Eye Care Note + single-line 40cm distance tip
        val heroMint = lerp(palette.accent, Color(0xFF5FF2E4), 0.42f)
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.26f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                if (palette.isDark) lerp(palette.glassCard, palette.accent, 0.10f) else Color.White,
                                palette.glassCard
                            )
                        )
                    )
            ) {
                // Soft luminous halo behind Lumi avatar
                Canvas(modifier = Modifier.matchParentSize()) {
                    val haloRadius = size.width * 0.42f
                    val haloCenter = Offset(size.width * 0.12f, size.height * 0.26f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                heroMint.copy(alpha = if (palette.isDark) 0.16f else 0.11f),
                                Color.Transparent
                            ),
                            center = haloCenter,
                            radius = haloRadius
                        ),
                        radius = haloRadius,
                        center = haloCenter
                    )
                }
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.lumi_origin_profile_3d),
                            contentDescription = null,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, heroMint.copy(alpha = 0.75f), CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = tr("care_lumi_card_title"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (palette.isDark) palette.accentBright else palette.accent
                            )
                            Text(
                                text = lumiBriefing,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = palette.primaryText
                            )
                        }
                    }

                    if (!isLiveCameraDistanceSupported) {
                        // Subtle hairline divider instead of a second bordered box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color.Transparent,
                                            palette.accent.copy(alpha = 0.26f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = heroMint,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = tr("care_distance_40cm_title"),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (hasHistory) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                            Surface(
                                onClick = onOpenHistory,
                                shape = RoundedCornerShape(999.dp),
                                color = palette.accent.copy(alpha = if (palette.isDark) 0.18f else 0.09f),
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.24f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = tr("care_history_btn"),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (palette.isDark) palette.accentBright else palette.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isLiveCameraDistanceSupported) {
            val distanceAccentColor = when {
                !isFaceDetected -> MaterialTheme.colorScheme.outlineVariant
                isDistanceOptimal -> Color(0xFF00E676) // ~40cm (35..45cm): bright green
                realCameraDistanceCm < 35 -> Color(0xFFFF5252) // too close: coral red
                else -> Color(0xFFFFB300) // too far: amber
            }
            val lumOverlayTint = when {
                isDistanceOptimal -> Color(0xFF052E1C)
                realCameraDistanceCm < 35 -> Color(0xFF3B1117)
                else -> Color(0xFF362609)
            }
            Surface(
                color = if (isDistanceOptimal) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, if (isFaceDetected) distanceAccentColor.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                2.dp,
                                distanceAccentColor,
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
                                    .size(92.dp)
                                    .background(lumOverlayTint.copy(alpha = 0.60f), CircleShape)
                                    .border(3.dp, distanceAccentColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.lumi_origin_profile_3d),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(76.dp)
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
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isFaceDetected) distanceAccentColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = if (isFaceDetected) distanceAccentColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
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
                                color = if (isFaceDetected) distanceAccentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Airy pastel mint→cyan primary CTA (unified IrisFit CTA style, flat — no bevel/highlight overlay)
        val ctaStart = if (palette.isDark) Color(0xFF123A32) else Color(0xFFA7F3D0)
        val ctaEnd = if (palette.isDark) Color(0xFF0E3542) else Color(0xFFA5F3FC)
        val ctaTextColor = if (palette.isDark) Color(0xFFC7F9EC) else Color(0xFF065F46)
        val ctaIconColor = if (palette.isDark) Color(0xFF5EEAD4) else Color(0xFF059669)
        val ctaBorder = if (palette.isDark) {
            Color(0xFF5EEAD4).copy(alpha = 0.30f)
        } else {
            Color(0xFF059669).copy(alpha = 0.28f)
        }
        Surface(
            onClick = onStart,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, ctaBorder),
            shadowElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(ctaStart, ctaEnd)))
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_ms_arrow_forward),
                    contentDescription = null,
                    tint = ctaIconColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tr("care_start_6step_btn"),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ctaTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Direct 3x2 quick jump grid across all 6 care checks (luminous Canvas mini visuals)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = tr("care_quick_jump_label"),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = palette.mutedText,
                modifier = Modifier.padding(start = 2.dp)
            )
            val shortNames = listOf(
                tr("care_step1_short"),
                tr("care_step2_short"),
                tr("care_step3_short"),
                tr("care_step4_short"),
                tr("care_step5_short"),
                tr("care_step6_short")
            )
            shortNames.chunked(2).forEachIndexed { rowIdx, rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    rowItems.forEachIndexed { colIdx, label ->
                        val stepIdx = rowIdx * 2 + colIdx
                        Surface(
                            onClick = { onJumpStep(stepIdx) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 78.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = palette.tileBg,
                            border = BorderStroke(1.dp, palette.tileBorder.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                SelfCheckMiniVisual(
                                    step = stepIdx,
                                    palette = palette,
                                    modifier = Modifier.size(36.dp)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "%02d".format(stepIdx + 1),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.mutedText
                                    )
                                    Text(
                                        text = label,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.primaryText,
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
}

/* ---------------------------------------------------------------------------
 * Luminous mint/cyan Canvas mini visuals for the 6 quick-check step cards
 * ------------------------------------------------------------------------- */

@Composable
private fun SelfCheckMiniVisual(
    step: Int,
    palette: CareAuroraPalette,
    modifier: Modifier = Modifier
) {
    val mint = lerp(palette.accent, Color(0xFF5FF2E4), 0.42f)
    val cyan = lerp(palette.accent, Color(0xFF67E8F9), 0.52f)
    val stroke = if (palette.isDark) mint else lerp(palette.accent, mint, 0.55f)
    val accentDot = if (palette.isDark) cyan else lerp(palette.accent, Color(0xFF0E7490), 0.35f)
    val glow = stroke.copy(alpha = if (palette.isDark) 0.22f else 0.13f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val cx = w / 2f
        val cy = h / 2f
        val minSide = minOf(w, h)
        val width = 1.8.dp.toPx()

        // Soft luminous halo behind every mini icon
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    mint.copy(alpha = if (palette.isDark) 0.20f else 0.12f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = minSide * 0.62f
            ),
            radius = minSide * 0.62f,
            center = Offset(cx, cy)
        )

        when (step.coerceIn(0, 5)) {
            0 -> { // 01 또렷함 — crisp concentric acuity target ring
                selfCheckRing(Offset(cx, cy), minSide * 0.34f, stroke, glow, width)
                selfCheckRing(Offset(cx, cy), minSide * 0.21f, stroke.copy(alpha = 0.85f), Color.Transparent, width * 0.85f)
                selfCheckDot(Offset(cx, cy), minSide * 0.065f, accentDot, glow)
            }
            1 -> { // 02 선 번짐 — clean astigmatism radial fan
                val radius = minSide * 0.36f
                for (deg in listOf(0, 45, 90, 135)) {
                    val rad = deg * PI.toFloat() / 180f
                    val dx = radius * cos(rad)
                    val dy = radius * sin(rad)
                    val path = Path().apply {
                        moveTo(cx - dx, cy - dy)
                        lineTo(cx + dx, cy + dy)
                    }
                    val isKeyLine = deg == 90
                    selfCheckStroke(
                        path = path,
                        color = if (isKeyLine) accentDot else stroke.copy(alpha = if (deg % 90 == 0) 0.95f else 0.68f),
                        glow = if (isKeyLine) glow else Color.Transparent,
                        width = if (isKeyLine) width else width * 0.85f
                    )
                }
                selfCheckDot(Offset(cx, cy), minSide * 0.055f, accentDot, glow)
            }
            2 -> { // 03 바둑판 선 — tidy 3x3 Amsler mini grid
                val left = cx - minSide * 0.32f
                val right = cx + minSide * 0.32f
                val top = cy - minSide * 0.32f
                val bottom = cy + minSide * 0.32f
                val cell = (right - left) / 3f
                for (i in 0..3) {
                    val edge = i == 0 || i == 3
                    val lineX = left + cell * i
                    selfCheckStroke(
                        path = Path().apply { moveTo(lineX, top); lineTo(lineX, bottom) },
                        color = stroke.copy(alpha = if (edge) 0.95f else 0.72f),
                        glow = Color.Transparent,
                        width = width * 0.85f
                    )
                    val lineY = top + cell * i
                    selfCheckStroke(
                        path = Path().apply { moveTo(left, lineY); lineTo(right, lineY) },
                        color = stroke.copy(alpha = if (edge) 0.95f else 0.72f),
                        glow = Color.Transparent,
                        width = width * 0.85f
                    )
                }
                selfCheckDot(Offset(cx, cy), minSide * 0.06f, accentDot, glow)
            }
            3 -> { // 04 흐린 글자·초점 — soft-halo blur + sharp center focus
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            mint.copy(alpha = if (palette.isDark) 0.42f else 0.30f),
                            mint.copy(alpha = 0f)
                        ),
                        center = Offset(cx, cy),
                        radius = minSide * 0.40f
                    ),
                    radius = minSide * 0.40f,
                    center = Offset(cx, cy)
                )
                selfCheckRing(Offset(cx, cy), minSide * 0.24f, stroke.copy(alpha = 0.55f), Color.Transparent, width * 0.8f)
                selfCheckDot(Offset(cx, cy), minSide * 0.085f, accentDot, glow)
            }
            4 -> { // 05 색감 구분 — three harmonious color dots (mint / amber / coral)
                val dotRadius = minSide * 0.125f
                val topDot = Offset(cx, cy - minSide * 0.18f)
                val leftDot = Offset(cx - minSide * 0.20f, cy + minSide * 0.17f)
                val rightDot = Offset(cx + minSide * 0.20f, cy + minSide * 0.17f)
                selfCheckDot(topDot, dotRadius, Color(0xFF34D399), glow)
                selfCheckDot(leftDot, dotRadius, Color(0xFFFBBF24), glow)
                selfCheckDot(rightDot, dotRadius, Color(0xFFFB7185), glow)
            }
            else -> { // 06 깜빡임·건조 — soft curved eyelid blink arc
                val left = cx - minSide * 0.30f
                val right = cx + minSide * 0.30f
                val baseY = cy + minSide * 0.04f
                val upper = Path().apply {
                    moveTo(left, baseY)
                    selfCheckQuadToCubic(left, baseY, cx, cy - minSide * 0.42f, right, baseY)
                }
                val lower = Path().apply {
                    moveTo(left, baseY)
                    selfCheckQuadToCubic(left, baseY, cx, cy + minSide * 0.32f, right, baseY)
                }
                selfCheckStroke(upper, stroke, glow, width)
                selfCheckStroke(lower, stroke.copy(alpha = 0.72f), Color.Transparent, width * 0.85f)
                selfCheckDot(Offset(cx, cy + minSide * 0.02f), minSide * 0.06f, accentDot, glow)
            }
        }
    }
}

private fun DrawScope.selfCheckStroke(path: Path, color: Color, glow: Color, width: Float) {
    if (glow.alpha > 0f) {
        drawPath(
            path = path,
            color = glow,
            style = Stroke(width * 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.selfCheckRing(center: Offset, radius: Float, color: Color, glow: Color, width: Float) {
    if (glow.alpha > 0f) {
        drawCircle(color = glow, radius = radius, center = center, style = Stroke(width * 3.2f, cap = StrokeCap.Round))
    }
    drawCircle(color = color, radius = radius, center = center, style = Stroke(width, cap = StrokeCap.Round))
}

private fun DrawScope.selfCheckDot(center: Offset, radius: Float, color: Color, glow: Color) {
    if (glow.alpha > 0f) drawCircle(color = glow, radius = radius * 2.4f, center = center)
    drawCircle(color = color, radius = radius, center = center)
}

private fun Path.selfCheckQuadToCubic(x0: Float, y0: Float, cx: Float, cy: Float, x1: Float, y1: Float) {
    val c1x = x0 + 2f / 3f * (cx - x0)
    val c1y = y0 + 2f / 3f * (cy - y0)
    val c2x = x1 + 2f / 3f * (cx - x1)
    val c2y = y1 + 2f / 3f * (cy - y1)
    cubicTo(c1x, c1y, c2x, c2y, x1, y1)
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
    borderWidth: Dp = 1.dp,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.weight(1f).height(height),
        shape = RoundedCornerShape(15.dp),
        color = bgColor,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center, content = content)
    }
}

@Composable
private fun VisualAcuity3DAssessmentScreen(
    tr: (String) -> String,
    prevHint: String,
    modifier: Modifier = Modifier,
    onNext: (String, String) -> Unit
) {
    val palette = rememberCareAuroraPalette()
    val isDark = palette.isDark
    val glassCardColor = palette.glassCard
    val borderColor = palette.border
    val accentColor = palette.accent
    val accentBright = palette.accentBright
    val onAccentColor = palette.onAccent
    val primaryText = palette.primaryText
    val mutedText = palette.mutedText
    val chipInactiveBg = palette.chipInactiveBg
    val guideBannerBg = palette.guideBg
    val tileBg = palette.tileBg
    val tileBorder = palette.tileBorder
    val iconBoxBg = palette.iconBoxBg
    val dpadBg = palette.iconBoxBg
    val dpadBorder = palette.accent.copy(alpha = 0.45f)
    val activeChipBrush = palette.activeBrush

    var optotype by rememberSaveable { mutableStateOf(AcuityOptotype.LANDOLT) }
    var eyeStep by rememberSaveable { mutableIntStateOf(0) } // 0: Right Eye, 1: Left Eye
    var stage by rememberSaveable { mutableIntStateOf(0) } // 0..4 (0.4, 0.7, 1.0, 1.5, 2.0)
    var stageCorrectMask by rememberSaveable { mutableIntStateOf(0) }
    var rightPartial by rememberSaveable { mutableStateOf<String?>(null) }
    var target by rememberSaveable { mutableIntStateOf(0) }
    var runDone by rememberSaveable { mutableStateOf(false) }
    var showInfo by rememberSaveable { mutableStateOf(false) }
    var pendingSelectedIdx by remember { mutableIntStateOf(-1) }
    var pendingIsWrong by remember { mutableStateOf(false) }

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

    fun targetAnswerLabel(): String = when (optotype) {
        AcuityOptotype.LANDOLT -> when (RingDirection.entries[target.coerceIn(0, RingDirection.entries.lastIndex)]) {
            RingDirection.UP -> "↑ ${tr("dir_up")}"
            RingDirection.DOWN -> "↓ ${tr("dir_down")}"
            RingDirection.LEFT -> "← ${tr("dir_left")}"
            RingDirection.RIGHT -> "→ ${tr("dir_right")}"
        }
        AcuityOptotype.NUMBER -> AcuityNumbers[target.coerceIn(0, AcuityNumbers.lastIndex)].toString()
        AcuityOptotype.ANIMAL -> tr(AcuityAnimalKeys[target.coerceIn(0, AcuityAnimalKeys.lastIndex)])
    }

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
        pendingSelectedIdx = -1
        pendingIsWrong = false
        optotype = type
        eyeStep = 0
        stage = 0
        stageCorrectMask = 0
        rightPartial = null
        runDone = false
        target = Random.nextInt(acuityChoiceCount(type))
    }

    fun handleChipClick(type: AcuityOptotype) {
        pendingSelectedIdx = -1
        pendingIsWrong = false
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

    fun commitAdvance(answer: Int) {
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
        pendingSelectedIdx = -1
        pendingIsWrong = false
    }

    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var previousEyeStep by remember { mutableIntStateOf(eyeStep) }
    LaunchedEffect(eyeStep) {
        if (previousEyeStep == 0 && eyeStep == 1) {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
        }
        previousEyeStep = eyeStep
    }

    LaunchedEffect(pendingSelectedIdx) {
        if (pendingSelectedIdx >= 0) {
            kotlinx.coroutines.delay(if (pendingIsWrong) 680L else 230L)
            commitAdvance(pendingSelectedIdx)
        }
    }

    val handleAnswer = { answer: Int ->
        if (pendingSelectedIdx < 0) {
            pendingSelectedIdx = answer
            pendingIsWrong = (answer != target)
        }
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
                    text = tr("care_step1_title_fmt").format(if (eyeStep == 0) rightStr else leftStr),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (!runDone) {
                    Surface(
                        color = iconBoxBg,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "${tr("acuity_stage_badge_fmt").format(stage + 1)} · $currentTargetAcuity",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) accentBright else accentColor,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                LumiInfoChipButton(
                    label = tr("care_info_btn"),
                    palette = palette,
                    onClick = { showInfo = true }
                )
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
        val isRightActive = eyeStep == 0
        val activeEyeColor = if (isRightActive) Color(0xFF0EA5E9) else Color(0xFF8B5CF6)
        val bannerBg = if (isDark) {
            activeEyeColor.copy(alpha = 0.16f)
        } else {
            activeEyeColor.copy(alpha = 0.10f)
        }
        val cover = if (isRightActive) tr("acuity_cover_left") else tr("acuity_cover_right")
        val task = when (optotype) {
            AcuityOptotype.LANDOLT -> tr("acuity_task_c")
            AcuityOptotype.NUMBER -> tr("acuity_task_num")
            AcuityOptotype.ANIMAL -> tr("acuity_task_animal")
        }

        Surface(
            color = bannerBg,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, activeEyeColor.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 1. Right Eye Pill
                    val rightBg = when {
                        isRightActive -> Color(0xFF0EA5E9)
                        else -> Color(0xFF10B981).copy(alpha = if (isDark) 0.22f else 0.14f)
                    }
                    val rightContent = if (isRightActive) Color.White else Color(0xFF10B981)
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = rightBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isRightActive) Icons.Rounded.Visibility else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = rightContent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "1. $rightStr",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = rightContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // 2. Left Eye Pill
                    val leftBg = when {
                        !isRightActive -> Color(0xFF8B5CF6)
                        isDark -> Color.White.copy(alpha = 0.08f)
                        else -> Color.Black.copy(alpha = 0.06f)
                    }
                    val leftContent = if (!isRightActive) Color.White else mutedText
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = leftBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = leftContent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "2. $leftStr",
                                fontSize = 12.sp,
                                fontWeight = if (!isRightActive) FontWeight.Bold else FontWeight.Medium,
                                color = leftContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Text(
                    text = "$cover · $task",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 16.sp,
                    color = if (isDark) Color.White else activeEyeColor.copy(alpha = 0.95f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    @Composable
    fun OptotypeDisplayBox(boxModifier: Modifier) {
        val density = LocalDensity.current
        Surface(
            modifier = boxModifier,
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            border = when {
                pendingSelectedIdx < 0 -> BorderStroke(1.4.dp, accentColor.copy(alpha = 0.35f))
                pendingIsWrong -> BorderStroke(2.4.dp, Color(0xFFEF4444))
                else -> BorderStroke(2.2.dp, Color(0xFF10B981))
            },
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

                if (pendingSelectedIdx >= 0) {
                    Surface(
                        color = if (pendingIsWrong) Color(0xFFDC2626) else Color(0xFF059669),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = if (pendingIsWrong) {
                                tr("acuity_feedback_wrong_fmt").format(targetAnswerLabel())
                            } else {
                                tr("acuity_feedback_correct")
                            },
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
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
                        val idx = dir.ordinal
                        val isWrongTap = pendingSelectedIdx == idx && pendingIsWrong
                        val isCorrectTap = pendingSelectedIdx == idx && !pendingIsWrong
                        val isRevealCorrect = pendingSelectedIdx >= 0 && pendingIsWrong && idx == target
                        val btnBg = when {
                            isWrongTap -> Color(0xFFEF4444).copy(alpha = 0.24f)
                            isCorrectTap -> Color(0xFF10B981).copy(alpha = 0.22f)
                            isRevealCorrect -> Color(0xFF10B981).copy(alpha = 0.14f)
                            else -> dpadBg
                        }
                        val btnBorder = when {
                            isWrongTap -> BorderStroke(2.dp, Color(0xFFEF4444))
                            isCorrectTap || isRevealCorrect -> BorderStroke(2.dp, Color(0xFF10B981))
                            else -> BorderStroke(1.2.dp, dpadBorder)
                        }
                        Surface(
                            onClick = { handleAnswer(idx) },
                            shape = CircleShape,
                            color = btnBg,
                            border = btnBorder,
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
                                    val isWrongTap = pendingSelectedIdx == idx && pendingIsWrong
                                    val isCorrectTap = pendingSelectedIdx == idx && !pendingIsWrong
                                    val isRevealCorrect = pendingSelectedIdx >= 0 && pendingIsWrong && idx == target
                                    val cBg = when {
                                        isWrongTap -> Color(0xFFEF4444).copy(alpha = 0.24f)
                                        isCorrectTap -> Color(0xFF10B981).copy(alpha = 0.22f)
                                        isRevealCorrect -> Color(0xFF10B981).copy(alpha = 0.14f)
                                        else -> tileBg
                                    }
                                    val cBorder = when {
                                        isWrongTap -> Color(0xFFEF4444)
                                        isCorrectTap || isRevealCorrect -> Color(0xFF10B981)
                                        else -> tileBorder
                                    }
                                    val cWidth = if (isWrongTap || isCorrectTap || isRevealCorrect) 2.dp else 1.dp
                                    AcuityAuroraChoiceTile(
                                        height = 52.dp,
                                        bgColor = cBg,
                                        borderColor = cBorder,
                                        borderWidth = cWidth,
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
                                    val isWrongTap = pendingSelectedIdx == idx && pendingIsWrong
                                    val isCorrectTap = pendingSelectedIdx == idx && !pendingIsWrong
                                    val isRevealCorrect = pendingSelectedIdx >= 0 && pendingIsWrong && idx == target
                                    val cBg = when {
                                        isWrongTap -> Color(0xFFEF4444).copy(alpha = 0.24f)
                                        isCorrectTap -> Color(0xFF10B981).copy(alpha = 0.22f)
                                        isRevealCorrect -> Color(0xFF10B981).copy(alpha = 0.14f)
                                        else -> tileBg
                                    }
                                    val cBorder = when {
                                        isWrongTap -> Color(0xFFEF4444)
                                        isCorrectTap || isRevealCorrect -> Color(0xFF10B981)
                                        else -> tileBorder
                                    }
                                    val cWidth = if (isWrongTap || isCorrectTap || isRevealCorrect) 2.dp else 1.dp
                                    AcuityAuroraChoiceTile(
                                        height = 68.dp,
                                        bgColor = cBg,
                                        borderColor = cBorder,
                                        borderWidth = cWidth,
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
                                                    cutoutColor = cBg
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

    if (showInfo) {
        val whatKey = when (optotype) {
            AcuityOptotype.LANDOLT -> "care_info_s1_c_what"
            AcuityOptotype.NUMBER -> "care_info_s1_num_what"
            AcuityOptotype.ANIMAL -> "care_info_s1_animal_what"
        }
        val howKey = when (optotype) {
            AcuityOptotype.LANDOLT -> "care_info_s1_c_how"
            AcuityOptotype.NUMBER -> "care_info_s1_num_how"
            AcuityOptotype.ANIMAL -> "care_info_s1_animal_how"
        }
        LumiEasyInfoDialog(
            title = labelFor(optotype),
            whatText = tr(whatKey),
            howText = tr(howKey),
            prevText = prevHint,
            tr = tr,
            onDismiss = { showInfo = false }
        )
    }
}

@Composable
private fun VisionReportScreen(
    tr: (String) -> String,
    snapshot: EyeCareSnapshot,
    previousSnapshot: EyeCareSnapshot?,
    onOpenHistory: () -> Unit,
    onRestart: () -> Unit,
    onNavigateToGym: () -> Unit,
    onNavigateToPursuit: () -> Unit
) {
    val palette = rememberCareAuroraPalette()
    val rightVal = EyeCheckHistoryStore.parseLeadingAcuityValue(snapshot.rightClarity) ?: 0f
    val leftVal = EyeCheckHistoryStore.parseLeadingAcuityValue(snapshot.leftClarity) ?: 0f
    val needsAttention = rightVal < 0.7f || leftVal < 0.7f ||
        snapshot.lineStatus == "care" ||
        snapshot.gridStatus == "care" ||
        snapshot.contrastStatus == "care" ||
        snapshot.colorStatus == "care" ||
        snapshot.blinkStatus == "care"

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Lumi Care Summary Header
        Surface(
            color = if (needsAttention) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.42f) else Color(0xFF10B981).copy(alpha = 0.14f),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, if (needsAttention) MaterialTheme.colorScheme.error.copy(alpha = 0.45f) else Color(0xFF10B981).copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.lumi_origin_profile_3d),
                    contentDescription = null,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, palette.accent.copy(alpha = 0.55f), CircleShape),
                    contentScale = ContentScale.Crop
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = if (needsAttention) tr("care_report_care_title") else tr("care_report_good_title"),
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (needsAttention) MaterialTheme.colorScheme.error else Color(0xFF059669)
                    )
                    Text(
                        text = if (needsAttention) tr("care_report_care_sub") else tr("care_report_good_sub"),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        IrisCard {
            IrisCardHeader(
                icon = R.drawable.ic_ms_analytics,
                title = tr("report_title"),
                trailing = {
                    Surface(
                        onClick = onOpenHistory,
                        shape = RoundedCornerShape(999.dp),
                        color = palette.iconBoxBg,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = tr("care_history_btn"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (palette.isDark) palette.accentBright else palette.accent,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CareTrendReportRow(
                    label = "01 · ${tr("care_step1_short")}",
                    detail = snapshot.clarityDetail,
                    trend = EyeCheckHistoryStore.compareClarityTrend(snapshot.rightClarity, snapshot.leftClarity, previousSnapshot),
                    isSkipped = false,
                    tr = tr
                )
                CareTrendReportRow(
                    label = "02 · ${tr("care_step2_short")}",
                    detail = snapshot.lineDetail,
                    trend = EyeCheckHistoryStore.compareStatusTrend(snapshot.lineStatus, previousSnapshot?.lineStatus),
                    isSkipped = false,
                    tr = tr
                )
                CareTrendReportRow(
                    label = "03 · ${tr("care_step3_short")}",
                    detail = snapshot.gridDetail,
                    trend = EyeCheckHistoryStore.compareStatusTrend(snapshot.gridStatus, previousSnapshot?.gridStatus),
                    isSkipped = false,
                    tr = tr
                )
                CareTrendReportRow(
                    label = "04 · ${tr("care_step4_short")}",
                    detail = snapshot.contrastDetail,
                    trend = EyeCheckHistoryStore.compareStatusTrend(snapshot.contrastStatus, previousSnapshot?.contrastStatus),
                    isSkipped = false,
                    tr = tr
                )
                CareTrendReportRow(
                    label = "05 · ${tr("care_step5_short")}",
                    detail = snapshot.colorDetail,
                    trend = EyeCheckHistoryStore.compareStatusTrend(snapshot.colorStatus, previousSnapshot?.colorStatus),
                    isSkipped = false,
                    tr = tr
                )
                CareTrendReportRow(
                    label = "06 · ${tr("care_step6_short")}",
                    detail = snapshot.blinkDetail,
                    trend = EyeCheckHistoryStore.compareStatusTrend(snapshot.blinkStatus, previousSnapshot?.blinkStatus),
                    isSkipped = snapshot.blinkStatus == "skipped",
                    tr = tr
                )
            }
        }

        IrisInfoBanner(
            icon = R.drawable.ic_ms_lightbulb,
            title = tr("report_reliability_title"),
            text = tr("care_report_safety_easy")
        )

        IrisCard {
            IrisCardHeader(R.drawable.ic_ms_self_improvement, tr("report_coaching_title"))
            IrisBodyText(tr("report_coaching_sub"))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IrisPrimaryButton(text = tr("report_train_1"), icon = R.drawable.ic_ms_center_focus_strong, onClick = onNavigateToGym)
                IrisPrimaryButton(text = tr("care_report_pursuit_btn"), icon = R.drawable.ic_ms_all_inclusive, onClick = onNavigateToPursuit)
            }
        }

        IrisTonalButton(tr("restart_exam"), R.drawable.ic_ms_replay, onClick = onRestart)
    }
}

@Composable
private fun CareTrendReportRow(
    label: String,
    detail: String,
    trend: CareTrend,
    isSkipped: Boolean,
    tr: (String) -> String
) {
    val badgeText = when {
        isSkipped -> tr("care_trend_skipped")
        trend == CareTrend.IMPROVED -> tr("care_trend_improved")
        trend == CareTrend.NEEDS_REST -> tr("care_trend_rest")
        trend == CareTrend.FIRST -> tr("care_trend_first")
        else -> tr("care_trend_steady")
    }
    val badgeColor = when {
        isSkipped -> MaterialTheme.colorScheme.onSurfaceVariant
        trend == CareTrend.IMPROVED -> Color(0xFF059669)
        trend == CareTrend.NEEDS_REST -> Color(0xFFD97706)
        trend == CareTrend.FIRST -> MaterialTheme.colorScheme.primary
        else -> Color(0xFF0D9488)
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = badgeColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = detail,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
