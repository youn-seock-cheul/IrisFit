package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.myapplication.R
import com.example.myapplication.data.DevicePose
import com.example.myapplication.data.EyeCheckHistoryStore
import com.example.myapplication.session.GuidedSessionViewModel
import com.example.myapplication.session.RingDirection

/**
 * 40cm Posture & 7-Stage Screen Clarity Self-Check Studio (Non-Medical Wellness Tool).
 * - Release build: camera-free 40cm ergonomic posture check + explicit manual confirmation + 7-stage clarity check.
 * - Debug build: optional live front-camera distance calibration + sensor posture fallback.
 * - Saves results cleanly to EyeCheckHistoryStore without invoking crash-prone workout sessions.
 */
@Composable
fun SmartDistanceEyeCheckDialog(
    sessionModel: GuidedSessionViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var testStage by rememberSaveable { mutableIntStateOf(0) } // 0: 40cm Setup, 1: 7-stage C-ring, 2: Summary
    var useCameraMode by rememberSaveable { mutableStateOf(isLiveCameraDistanceSupported) }
    var isFaceDetected by remember { mutableStateOf(false) }
    var liveDistanceCm by remember { mutableIntStateOf(0) }
    var manualDistanceConfirmed by rememberSaveable { mutableStateOf(false) }
    var showTooltip by rememberSaveable { mutableStateOf(false) }

    val currentPose = sessionModel.poseDetector.currentPose
    val isHandheldGood = currentPose == DevicePose.HAND_HELD_ACTIVE
    val isDistanceOptimal = if (useCameraMode && isLiveCameraDistanceSupported) {
        (isFaceDetected && liveDistanceCm in 35..45) || manualDistanceConfirmed
    } else {
        manualDistanceConfirmed
    }

    val totalLevels = 7
    val ringSizesDp = listOf(104.dp, 84.dp, 66.dp, 50.dp, 36.dp, 26.dp, 18.dp)
    var currentLevelIndex by rememberSaveable { mutableIntStateOf(0) }
    var targetDirectionName by rememberSaveable { mutableStateOf(RingDirection.entries.random().name) }
    val targetDirection = remember(targetDirectionName) { RingDirection.valueOf(targetDirectionName) }
    var correctCount by rememberSaveable { mutableIntStateOf(0) }

    fun nextNonRepeatingDirection(prev: RingDirection): RingDirection {
        val candidates = RingDirection.entries.filter { it != prev }
        return candidates.random()
    }

    fun submitDirection(selected: RingDirection) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (selected == targetDirection) {
            correctCount++
        }
        if (currentLevelIndex + 1 < totalLevels) {
            currentLevelIndex++
            targetDirectionName = nextNonRepeatingDirection(targetDirection).name
        } else {
            testStage = 2
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AppScaledDensity {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
                .heightIn(max = 680.dp)
                .wrapContentHeight(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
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
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ms_ophthalmology),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = sessionModel.tr("pro_toolkit_eye_check_title"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showTooltip = true }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                contentDescription = sessionModel.tr("clarity_tooltip_title"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(imageVector = Icons.Rounded.Close, contentDescription = sessionModel.tr("btn_close"))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {

                when (testStage) {
                    0 -> {
                        if (isLiveCameraDistanceSupported) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = useCameraMode,
                                    onClick = { useCameraMode = true },
                                    label = { Text(sessionModel.tr("smart_check_mode_camera"), fontSize = 11.5.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = !useCameraMode,
                                    onClick = { useCameraMode = false },
                                    label = { Text(sessionModel.tr("smart_check_mode_sensor"), fontSize = 11.5.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (useCameraMode && isLiveCameraDistanceSupported) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(240.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(
                                        width = 2.dp,
                                        color = if (isDistanceOptimal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(18.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                SmartCameraDistancePreview(
                                    permissionBtnLabel = sessionModel.tr("camera_exam_btn_allow"),
                                    onFaceDistance = { detected, cm ->
                                        isFaceDetected = detected
                                        liveDistanceCm = cm
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Text(
                                text = when {
                                    !isFaceDetected -> sessionModel.tr("camera_exam_status_no_face")
                                    liveDistanceCm < 35 -> sessionModel.tr("camera_exam_status_too_close")
                                    liveDistanceCm > 45 -> sessionModel.tr("camera_exam_status_too_far")
                                    else -> sessionModel.tr("camera_exam_status_optimal")
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDistanceOptimal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )

                            if (isFaceDetected) {
                                IrisPill(text = "${liveDistanceCm}cm")
                            }

                            TextButton(onClick = {
                                useCameraMode = false
                                manualDistanceConfirmed = true
                            }) {
                                Text(sessionModel.tr("smart_check_skip_camera"), fontSize = 12.sp)
                            }
                        } else {
                            // Camera-free ergonomic posture guide + explicit 40cm distance confirmation
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Straighten,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = "40cm",
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = sessionModel.tr("camera_exam_guide_sub"),
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 18.sp
                                    )
                                    IrisPill(
                                        text = when (currentPose) {
                                            DevicePose.HAND_HELD_ACTIVE -> sessionModel.tr("pose_hand_held_label")
                                            DevicePose.DEVICE_TILTED -> sessionModel.tr("pose_tilted_label")
                                            DevicePose.DEVICE_FLAT -> sessionModel.tr("pose_flat_label")
                                            DevicePose.DEVICE_FACE_DOWN -> sessionModel.tr("pose_face_down_label")
                                        }
                                    )
                                }
                            }

                            // Explicit manual 40cm distance confirmation checkbox
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { manualDistanceConfirmed = !manualDistanceConfirmed },
                                color = if (manualDistanceConfirmed) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (manualDistanceConfirmed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Checkbox(
                                        checked = manualDistanceConfirmed,
                                        onCheckedChange = { manualDistanceConfirmed = it }
                                    )
                                    Text(
                                        text = sessionModel.tr("clarity_confirm_40cm_checkbox"),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        val ringSize = ringSizesDp[currentLevelIndex]
                        Text(
                            text = sessionModel.tr("clarity_level_progress_fmt").format(currentLevelIndex + 1, totalLevels),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            val ringColor = MaterialTheme.colorScheme.onSurface
                            Canvas(modifier = Modifier.size(ringSize)) {
                                val strokePx = (size.minDimension * 0.20f).coerceAtLeast(2.5.dp.toPx())
                                val startAngle = when (targetDirection) {
                                    RingDirection.RIGHT -> 36f
                                    RingDirection.DOWN -> 126f
                                    RingDirection.LEFT -> 216f
                                    RingDirection.UP -> 306f
                                }
                                drawArc(
                                    color = ringColor,
                                    startAngle = startAngle,
                                    sweepAngle = 288f,
                                    useCenter = false,
                                    topLeft = Offset(strokePx / 2f, strokePx / 2f),
                                    size = Size(size.width - strokePx, size.height - strokePx),
                                    style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                )
                            }
                        }

                        Text(
                            text = sessionModel.tr("exam_ring_prompt"),
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalIconButton(
                                onClick = { submitDirection(RingDirection.UP) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = sessionModel.tr(RingDirection.UP.labelKey))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(44.dp)) {
                                FilledTonalIconButton(
                                    onClick = { submitDirection(RingDirection.LEFT) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = sessionModel.tr(RingDirection.LEFT.labelKey))
                                }
                                FilledTonalIconButton(
                                    onClick = { submitDirection(RingDirection.RIGHT) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = sessionModel.tr(RingDirection.RIGHT.labelKey))
                                }
                            }
                            FilledTonalIconButton(
                                onClick = { submitDirection(RingDirection.DOWN) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = sessionModel.tr(RingDirection.DOWN.labelKey))
                            }
                        }

                        TextButton(onClick = { testStage = 2 }) {
                            Text(sessionModel.tr("camera_exam_btn_see_here"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    else -> {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_ms_check_circle_fill),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = sessionModel.tr("clarity_result_title"),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = sessionModel.tr("clarity_result_level_fmt").format(correctCount, totalLevels),
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = sessionModel.tr("clarity_not_medical_badge"),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Text(
                            text = sessionModel.tr("camera_exam_result_disclaimer"),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        )

                        Button(
                            onClick = {
                                EyeCheckHistoryStore.recordClarityCheck(
                                    context = context,
                                    score = correctCount,
                                    maxScore = totalLevels,
                                    type = "clarity_40cm"
                                )
                                Toast.makeText(context, sessionModel.tr("clarity_check_saved_toast"), Toast.LENGTH_SHORT).show()
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(sessionModel.tr("camera_exam_btn_finish_ok"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
                }

                if (testStage == 0) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            testStage = 1
                            currentLevelIndex = 0
                            targetDirectionName = RingDirection.entries.random().name
                            correctCount = 0
                        },
                        enabled = isDistanceOptimal || (isHandheldGood && manualDistanceConfirmed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        IrisAdaptiveButtonLabel(
                            text = sessionModel.tr("camera_exam_btn_test_start"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        }
    }

    if (showTooltip) {
        ScaledAlertDialog(
            onDismissRequest = { showTooltip = false },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = sessionModel.tr("clarity_tooltip_title"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = sessionModel.tr("clarity_tooltip_body"),
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showTooltip = false }) {
                    Text(sessionModel.tr("btn_close"))
                }
            }
        )
    }
}
