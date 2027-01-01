package com.example.myapplication.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.session.GuidedSessionViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val TRAJ_TWO_PI = 6.2831855f

internal data class TrainingProgramSpec(
    val index: Int,
    @DrawableRes val iconRes: Int,
    val title: String,
    val tag: String,
    val liveCue: String,
    val whenText: String,
    val howText: String,
    val benefitText: String,
    val locked: Boolean = false,
    val recommended: Boolean = false
)

@Composable
internal fun LumiTrainingInfoDialog(
    program: TrainingProgramSpec,
    tr: (String) -> String,
    onDismiss: () -> Unit
) {
    val palette = rememberCareAuroraPalette()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (palette.isDark) Color(0xFF10191C) else Color.White,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.lumi_origin_profile_3d),
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, palette.accent.copy(alpha = 0.55f), CircleShape),
                    contentScale = ContentScale.Crop
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = program.title,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.primaryText,
                        maxLines = 2
                    )
                    Text(
                        text = program.tag,
                        fontSize = 11.5.sp,
                        color = palette.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                TrainingInfoSection(tr("train_info_when"), program.whenText, palette)
                TrainingInfoSection(tr("train_info_how"), program.howText, palette)
                TrainingInfoSection(tr("train_info_benefit"), program.benefitText, palette, highlight = true)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = tr("btn_close"),
                    fontWeight = FontWeight.Bold,
                    color = palette.accent
                )
            }
        }
    )
}

@Composable
private fun TrainingInfoSection(
    title: String,
    body: String,
    palette: CareAuroraPalette,
    highlight: Boolean = false
) {
    Surface(
        color = if (highlight) palette.iconBoxBg else palette.guideBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (highlight) palette.accent.copy(alpha = 0.35f) else palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (palette.isDark) palette.accentBright else palette.accent
            )
            Text(
                text = body,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = palette.primaryText
            )
        }
    }
}

/**
 * Airy, visual-first training setup screen:
 *   Zone 1: Top Mode Switcher (자가점검 / 원근조절 / 시선추적)
 *   Zone 2: Section header + borderless 8-card grid (only this grid scrolls internally).
 *           Each card carries a luminous Canvas mini-trajectory cue instead of a boxed icon or
 *           a repeated per-card speech-bubble button; the single top-right "설명" chip still
 *           opens the detail dialog for the currently selected mode.
 *   Zone 3: Collapsible single-line settings summary chip (collapsed by default) that expands
 *           into the full 움직임 폭 / 훈련 시간 / 방향 chip rows.
 *   Zone 4: Pinned Bottom CTA Button
 */
@Composable
internal fun AuroraFourZoneTrainingSetup(
    sessionModel: GuidedSessionViewModel,
    currentRoute: String,
    zone1Title: String,
    programs: List<TrainingProgramSpec>,
    selectedIndex: Int,
    onSelectMode: (Int) -> Unit,
    selectedLevel: Int,
    onSelectLevel: (Int) -> Unit,
    selectedDurationSec: Int,
    onSelectDurationSec: (Int) -> Unit,
    directionOptions: List<Pair<Int, String>>? = null,
    selectedDirection: Int = 0,
    onSelectDirection: ((Int) -> Unit)? = null,
    startLabel: String,
    startEnabled: Boolean,
    isCurrentUnlocked: Boolean,
    onStartClick: () -> Unit,
    onSelectExam: () -> Unit,
    onSelectGym: () -> Unit,
    onSelectPursuit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberCareAuroraPalette()
    val tr: (String) -> String = sessionModel::tr
    var infoProgram by remember { mutableStateOf<TrainingProgramSpec?>(null) }
    var settingsExpanded by remember { mutableStateOf(false) }
    val activeProgram = programs.getOrElse(selectedIndex) { programs.first() }

    @Composable
    fun Zone2GridSection(sectionModifier: Modifier) {
        Column(
            modifier = sectionModifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = zone1Title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                LumiInfoChipButton(
                    label = tr("care_info_btn"),
                    palette = palette,
                    onClick = { infoProgram = activeProgram }
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 2.dp)
            ) {
                items(programs, key = { it.index }) { item ->
                    val isSelected = item.index == selectedIndex
                    val cardColor = if (isSelected) {
                        lerp(palette.tileBg, palette.accent, if (palette.isDark) 0.14f else 0.09f)
                    } else {
                        palette.tileBg
                    }
                    Surface(
                        onClick = { onSelectMode(item.index) },
                        shape = RoundedCornerShape(18.dp),
                        color = cardColor,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) palette.accent else palette.tileBorder.copy(alpha = 0.50f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 96.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                TrainingMiniTrajectory(
                                    route = currentRoute,
                                    modeIndex = item.index,
                                    selected = isSelected,
                                    palette = palette,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(top = 4.dp)
                                )
                                if (item.recommended) {
                                    Surface(
                                        color = palette.accent.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.align(Alignment.TopStart)
                                    ) {
                                        Text(
                                            text = tr("train_today_pick"),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (palette.isDark) palette.accentBright else palette.accent,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "%02d".format(item.index + 1),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) palette.accent else palette.mutedText,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(start = 2.dp, top = 1.dp)
                                    )
                                }
                                if (item.locked) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = palette.mutedText,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(13.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(2.dp))

                            Text(
                                text = item.title,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.tag,
                                fontSize = 10.5.sp,
                                color = palette.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun Zone3SettingsChip() {
        val rangeLabel = when (selectedLevel) {
            0 -> tr("train_range_gentle")
            2 -> tr("train_range_wide")
            else -> tr("train_range_standard")
        }
        val durationLabel = tr("seconds_short_fmt").format(selectedDurationSec)
        val directionLabel = directionOptions?.firstOrNull { it.first == selectedDirection }?.second
        val summaryText = listOfNotNull(rangeLabel, durationLabel, directionLabel).joinToString(" · ")

        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                onClick = { settingsExpanded = !settingsExpanded },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.chipInactiveBg.copy(alpha = if (palette.isDark) 0.72f else 0.84f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (settingsExpanded) palette.accent.copy(alpha = 0.55f) else palette.border.copy(alpha = 0.50f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = tr("train_zone2_method"),
                        tint = if (settingsExpanded) palette.accent else palette.mutedText,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = summaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (settingsExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = palette.mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = settingsExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingChipRow(
                        label = tr("train_range_label"),
                        items = listOf(
                            0 to tr("train_range_gentle"),
                            1 to tr("train_range_standard"),
                            2 to tr("train_range_wide")
                        ),
                        selectedValue = selectedLevel,
                        palette = palette,
                        onSelect = onSelectLevel
                    )
                    SettingChipRow(
                        label = tr("train_time_label"),
                        items = listOf(
                            20 to tr("seconds_short_fmt").format(20),
                            40 to tr("seconds_short_fmt").format(40),
                            60 to tr("seconds_short_fmt").format(60)
                        ),
                        selectedValue = selectedDurationSec,
                        palette = palette,
                        onSelect = onSelectDurationSec
                    )
                    if (directionOptions != null && onSelectDirection != null) {
                        SettingChipRow(
                            label = tr("train_dir_label"),
                            items = directionOptions,
                            selectedValue = selectedDirection,
                            palette = palette,
                            onSelect = onSelectDirection
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun Zone4StartButton() {
        val enabledAlpha = if (startEnabled) 1f else 0.5f
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(25.dp))
                .then(
                    if (isCurrentUnlocked) Modifier.background(palette.activeBrush, alpha = enabledAlpha)
                    else Modifier.background(palette.iconBoxBg)
                )
                .border(
                    width = if (isCurrentUnlocked) 0.dp else 1.2.dp,
                    color = palette.accent.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(25.dp)
                )
                .clickable(enabled = startEnabled, onClick = onStartClick),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 14.dp)
            ) {
                Icon(
                    imageVector = if (isCurrentUnlocked) Icons.Rounded.PlayArrow else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (isCurrentUnlocked) palette.onAccent else palette.accent,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = startLabel,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isCurrentUnlocked) palette.onAccent else palette.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isCompactHeight = maxHeight < 480.dp
        if (isCompactHeight) {
            Row(
                modifier = Modifier
                    .widthIn(max = 820.dp)
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.56f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IrisTrainingModeSwitcher(
                        currentRoute = currentRoute,
                        sessionModel = sessionModel,
                        onSelectExam = onSelectExam,
                        onSelectGym = onSelectGym,
                        onSelectPursuit = onSelectPursuit
                    )
                    Zone2GridSection(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(0.44f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Zone3SettingsChip()
                    Spacer(Modifier.weight(1f))
                    Zone4StartButton()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IrisTrainingModeSwitcher(
                    currentRoute = currentRoute,
                    sessionModel = sessionModel,
                    onSelectExam = onSelectExam,
                    onSelectGym = onSelectGym,
                    onSelectPursuit = onSelectPursuit
                )
                Zone2GridSection(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
                Zone3SettingsChip()
                Zone4StartButton()
            }
        }
    }

    infoProgram?.let { spec ->
        LumiTrainingInfoDialog(
            program = spec,
            tr = tr,
            onDismiss = { infoProgram = null }
        )
    }
}

/* ---------------------------------------------------------------------------
 * Luminous mini trajectory visuals (one per exercise id, 8 per route)
 * ------------------------------------------------------------------------- */

@Composable
private fun TrainingMiniTrajectory(
    route: String,
    modeIndex: Int,
    selected: Boolean,
    palette: CareAuroraPalette,
    modifier: Modifier = Modifier
) {
    val mint = lerp(palette.accent, Color(0xFF5FF2E4), 0.42f)
    val core = if (selected) mint else palette.mutedText.copy(alpha = 0.46f)
    val glow = if (selected) mint.copy(alpha = if (palette.isDark) 0.24f else 0.16f) else Color.Transparent
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        if (selected) {
            val center = Offset(w / 2f, h / 2f)
            val haloRadius = w * 0.52f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        mint.copy(alpha = if (palette.isDark) 0.22f else 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = haloRadius
                ),
                radius = haloRadius,
                center = center
            )
        }
        val strokeWidth = if (selected) 2.3.dp.toPx() else 1.8.dp.toPx()
        drawTrainingTrajectory(route, modeIndex, core, glow, strokeWidth)
    }
}

private fun DrawScope.traceStroke(path: Path, color: Color, glow: Color, width: Float) {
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

private fun DrawScope.traceDot(center: Offset, radius: Float, color: Color, glow: Color) {
    if (glow.alpha > 0f) drawCircle(color = glow, radius = radius * 2.6f, center = center)
    drawCircle(color = color, radius = radius, center = center)
}

private fun DrawScope.traceLine(start: Offset, end: Offset, color: Color, glow: Color, width: Float) {
    val path = Path().apply {
        moveTo(start.x, start.y)
        lineTo(end.x, end.y)
    }
    traceStroke(path, color, glow, width)
}

/** Emulates a quadratic Bézier through an equivalent cubic segment (cubicTo API only). */
private fun Path.quadToCubic(x0: Float, y0: Float, cx: Float, cy: Float, x1: Float, y1: Float) {
    val c1x = x0 + 2f / 3f * (cx - x0)
    val c1y = y0 + 2f / 3f * (cy - y0)
    val c2x = x1 + 2f / 3f * (cx - x1)
    val c2y = y1 + 2f / 3f * (cy - y1)
    cubicTo(c1x, c1y, c2x, c2y, x1, y1)
}

private fun DrawScope.drawTrainingTrajectory(
    route: String,
    modeIndex: Int,
    stroke: Color,
    glow: Color,
    width: Float
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val idx = modeIndex.coerceIn(0, 7)

    if (route == "pursuit") {
        // 시선 추적 8종
        when (idx) {
            0 -> { // 가로 무한대 (∞)
                val path = Path()
                val rx = w * 0.33f
                val ry = h * 0.32f
                val steps = 72
                for (i in 0..steps) {
                    val t = i.toFloat() / steps * TRAJ_TWO_PI
                    val x = cx + rx * cos(t)
                    val y = cy + ry * sin(2f * t)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                traceStroke(path, stroke, glow, width)
            }
            1 -> { // 세로 8자 스트레칭
                val path = Path()
                val rx = w * 0.15f
                val ry = h * 0.38f
                val steps = 72
                for (i in 0..steps) {
                    val t = i.toFloat() / steps * TRAJ_TWO_PI
                    val x = cx + rx * sin(2f * t)
                    val y = cy + ry * sin(t)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                traceStroke(path, stroke, glow, width)
            }
            2 -> { // 양방향 큰 원 돌리기
                val radius = h * 0.36f
                if (glow.alpha > 0f) {
                    drawCircle(
                        color = glow,
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width * 3.2f, cap = StrokeCap.Round)
                    )
                }
                drawCircle(
                    color = stroke,
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width, cap = StrokeCap.Round)
                )
                traceDot(
                    Offset(cx + radius * 0.72f, cy - radius * 0.70f),
                    width * 0.95f,
                    stroke,
                    glow
                )
            }
            3 -> { // 편안한 S자 물결
                val path = Path()
                val left = w * 0.14f
                val right = w * 0.86f
                val amp = h * 0.28f
                val steps = 40
                for (i in 0..steps) {
                    val u = i.toFloat() / steps
                    val x = left + (right - left) * u
                    val y = cy - amp * cos(PI.toFloat() * u)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                traceStroke(path, stroke, glow, width)
            }
            4 -> { // 대각선 X자 스트레칭
                val lx = cx - w * 0.22f
                val rx = cx + w * 0.22f
                val ty = cy - h * 0.32f
                val by = cy + h * 0.32f
                traceStroke(Path().apply { moveTo(lx, ty); lineTo(rx, by) }, stroke, glow, width)
                traceStroke(Path().apply { moveTo(lx, by); lineTo(rx, ty) }, stroke, glow, width)
                traceDot(Offset(lx, ty), width * 0.8f, stroke, glow)
                traceDot(Offset(rx, by), width * 0.8f, stroke, glow)
                traceDot(Offset(lx, by), width * 0.8f, stroke, glow)
                traceDot(Offset(rx, ty), width * 0.8f, stroke, glow)
            }
            5 -> { // 달팽이 나선 확장
                val path = Path()
                val rxMax = h * 0.62f
                val ryMax = h * 0.42f
                val steps = 96
                val turns = 2.4f
                for (i in 0..steps) {
                    val u = i.toFloat() / steps
                    val t = u * turns * TRAJ_TWO_PI
                    val x = cx + rxMax * u * cos(t)
                    val y = cy + ryMax * u * sin(t)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                traceStroke(path, stroke, glow, width)
            }
            6 -> { // 4방향 포인트 점프
                val dx = w * 0.26f
                val dy = h * 0.30f
                traceDot(Offset(cx, cy - dy), width * 0.95f, stroke, glow)
                traceDot(Offset(cx + dx, cy), width * 0.95f, stroke, glow)
                traceDot(Offset(cx, cy + dy), width * 0.95f, stroke, glow)
                traceDot(Offset(cx - dx, cy), width * 0.95f, stroke, glow)
                traceDot(Offset(cx, cy), width * 0.55f, stroke, glow)
            }
            7 -> { // 마름모 끝점 머물기
                val top = Offset(cx, cy - h * 0.38f)
                val right = Offset(cx + w * 0.24f, cy)
                val bottom = Offset(cx, cy + h * 0.38f)
                val left = Offset(cx - w * 0.24f, cy)
                val path = Path().apply {
                    moveTo(top.x, top.y)
                    lineTo(right.x, right.y)
                    lineTo(bottom.x, bottom.y)
                    lineTo(left.x, left.y)
                    close()
                }
                traceStroke(path, stroke, glow, width * 0.85f)
                traceDot(top, width * 0.95f, stroke, glow)
                traceDot(right, width * 0.95f, stroke, glow)
                traceDot(bottom, width * 0.95f, stroke, glow)
                traceDot(left, width * 0.95f, stroke, glow)
            }
        }
    } else {
        // 원근 조절 8종
        when (idx) {
            0 -> { // 가까이·멀리 숨쉬기 — 집중 링
                drawCircle(
                    color = stroke.copy(alpha = stroke.alpha * 0.45f),
                    radius = h * 0.42f,
                    center = Offset(cx, cy),
                    style = Stroke(width * 0.8f, cap = StrokeCap.Round)
                )
                drawCircle(
                    color = stroke.copy(alpha = stroke.alpha * 0.75f),
                    radius = h * 0.27f,
                    center = Offset(cx, cy),
                    style = Stroke(width * 0.9f, cap = StrokeCap.Round)
                )
                drawCircle(
                    color = stroke,
                    radius = h * 0.12f,
                    center = Offset(cx, cy),
                    style = Stroke(width, cap = StrokeCap.Round)
                )
                traceDot(Offset(cx, cy), width * 0.9f, stroke, glow)
            }
            1 -> { // 촉촉 완전 깜빡임 — 눈꺼풀 아치
                val left = cx - w * 0.20f
                val right = cx + w * 0.20f
                val upper = Path().apply {
                    moveTo(left, cy)
                    quadToCubic(left, cy, cx, cy - h * 0.60f, right, cy)
                }
                val lower = Path().apply {
                    moveTo(right, cy)
                    quadToCubic(right, cy, cx, cy + h * 0.44f, left, cy)
                }
                traceStroke(upper, stroke, glow, width)
                traceStroke(lower, stroke, glow, width)
                traceDot(Offset(cx, cy), width * 0.9f, stroke, glow)
            }
            2 -> { // 잔잔한 물결 이완
                val left = w * 0.14f
                val right = w * 0.86f
                val amp = h * 0.11f
                for (line in 0..1) {
                    val baseY = cy - h * 0.10f + line * h * 0.23f
                    val path = Path()
                    val steps = 36
                    for (i in 0..steps) {
                        val u = i.toFloat() / steps
                        val x = left + (right - left) * u
                        val y = baseY + amp * sin(u * TRAJ_TWO_PI)
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    if (line == 0) {
                        traceStroke(path, stroke, glow, width)
                    } else {
                        traceStroke(path, stroke.copy(alpha = stroke.alpha * 0.65f), Color.Transparent, width * 0.85f)
                    }
                }
            }
            3 -> { // 좌우 번갈아 보기
                val leftDot = Offset(cx - w * 0.30f, cy)
                val rightDot = Offset(cx + w * 0.30f, cy)
                traceLine(
                    Offset(cx - w * 0.17f, cy),
                    Offset(cx + w * 0.17f, cy),
                    stroke.copy(alpha = stroke.alpha * 0.45f),
                    Color.Transparent,
                    width * 0.7f
                )
                val c = w * 0.035f
                traceStroke(
                    Path().apply {
                        moveTo(leftDot.x + c * 2.4f, cy - c)
                        lineTo(leftDot.x + c, cy)
                        lineTo(leftDot.x + c * 2.4f, cy + c)
                    },
                    stroke.copy(alpha = stroke.alpha * 0.8f),
                    glow,
                    width * 0.8f
                )
                traceStroke(
                    Path().apply {
                        moveTo(rightDot.x - c * 2.4f, cy - c)
                        lineTo(rightDot.x - c, cy)
                        lineTo(rightDot.x - c * 2.4f, cy + c)
                    },
                    stroke.copy(alpha = stroke.alpha * 0.8f),
                    glow,
                    width * 0.8f
                )
                traceDot(leftDot, width * 1.0f, stroke, glow)
                traceDot(rightDot, width * 1.0f, stroke, glow)
            }
            4 -> { // 두 눈 모으기·풀기 — 수렴 화살표
                val arrowLen = w * 0.20f
                val gap = w * 0.06f
                val head = h * 0.16f
                val leftStart = Offset(cx - gap - arrowLen, cy)
                val rightStart = Offset(cx + gap + arrowLen, cy)
                traceLine(Offset(leftStart.x, cy), Offset(cx - gap, cy), stroke, glow, width * 0.9f)
                traceStroke(
                    Path().apply {
                        moveTo(cx - gap - head, cy - head)
                        lineTo(cx - gap, cy)
                        lineTo(cx - gap - head, cy + head)
                    },
                    stroke,
                    glow,
                    width * 0.9f
                )
                traceLine(Offset(rightStart.x, cy), Offset(cx + gap, cy), stroke, glow, width * 0.9f)
                traceStroke(
                    Path().apply {
                        moveTo(cx + gap + head, cy - head)
                        lineTo(cx + gap, cy)
                        lineTo(cx + gap + head, cy + head)
                    },
                    stroke,
                    glow,
                    width * 0.9f
                )
                traceDot(Offset(cx, cy), width * 1.0f, stroke, glow)
                traceDot(leftStart, width * 0.7f, stroke.copy(alpha = stroke.alpha * 0.75f), Color.Transparent)
                traceDot(rightStart, width * 0.7f, stroke.copy(alpha = stroke.alpha * 0.75f), Color.Transparent)
            }
            5 -> { // 3단 계단 초점 전환 — 깊이 링 3단
                val ring1 = Offset(cx - w * 0.24f, cy)
                val ring2 = Offset(cx, cy)
                val ring3 = Offset(cx + w * 0.24f, cy)
                val r1 = h * 0.34f
                val r2 = h * 0.23f
                val r3 = h * 0.13f
                if (glow.alpha > 0f) {
                    drawCircle(color = glow, radius = r1, center = ring1, style = Stroke(width * 3.0f))
                }
                drawCircle(color = stroke, radius = r1, center = ring1, style = Stroke(width, cap = StrokeCap.Round))
                drawCircle(
                    color = stroke.copy(alpha = stroke.alpha * 0.80f),
                    radius = r2,
                    center = ring2,
                    style = Stroke(width * 0.9f, cap = StrokeCap.Round)
                )
                drawCircle(
                    color = stroke.copy(alpha = stroke.alpha * 0.65f),
                    radius = r3,
                    center = ring3,
                    style = Stroke(width * 0.8f, cap = StrokeCap.Round)
                )
                traceDot(ring3, width * 0.7f, stroke, glow)
            }
            6 -> { // 창밖 6m 먼 곳 휴식 — 수평선과 먼 해
                val horizonY = cy + h * 0.16f
                traceLine(
                    Offset(cx - w * 0.26f, horizonY),
                    Offset(cx + w * 0.26f, horizonY),
                    stroke.copy(alpha = stroke.alpha * 0.75f),
                    Color.Transparent,
                    width * 0.8f
                )
                val sunR = h * 0.14f
                val sunTopLeft = Offset(cx - sunR, horizonY - sunR)
                val sunSize = Size(sunR * 2f, sunR * 2f)
                if (glow.alpha > 0f) {
                    drawArc(
                        color = glow,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = sunTopLeft,
                        size = sunSize,
                        style = Stroke(width * 3.0f, cap = StrokeCap.Round)
                    )
                }
                drawArc(
                    color = stroke,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = sunTopLeft,
                    size = sunSize,
                    style = Stroke(width, cap = StrokeCap.Round)
                )
                traceDot(Offset(cx - w * 0.16f, horizonY - h * 0.22f), width * 0.8f, stroke, glow)
            }
            7 -> { // 따뜻한 눈 감기 휴식 — 감은 눈꺼풀과 속눈썹
                val left = cx - w * 0.18f
                val right = cx + w * 0.18f
                val p0y = cy - h * 0.04f
                val cyp = cy + h * 0.54f
                val lid = Path().apply {
                    moveTo(left, p0y)
                    quadToCubic(left, p0y, cx, cyp, right, p0y)
                }
                traceStroke(lid, stroke, glow, width)
                for (t in listOf(0.28f, 0.5f, 0.72f)) {
                    val mt = 1f - t
                    val bx = mt * mt * left + 2f * mt * t * cx + t * t * right
                    val by = mt * mt * p0y + 2f * mt * t * cyp + t * t * p0y
                    val lash = Path().apply {
                        moveTo(bx, by)
                        lineTo(bx + (t - 0.5f) * w * 0.09f, by + h * 0.13f)
                    }
                    traceStroke(lash, stroke.copy(alpha = stroke.alpha * 0.8f), Color.Transparent, width * 0.7f)
                }
            }
        }
    }
}

@Composable
private fun SettingChipRow(
    label: String,
    items: List<Pair<Int, String>>,
    selectedValue: Int,
    palette: CareAuroraPalette,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.mutedText,
            maxLines = 1,
            modifier = Modifier.widthIn(min = 54.dp)
        )
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEach { (value, text) ->
                val selected = value == selectedValue
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) palette.accent else palette.chipInactiveBg)
                        .border(
                            1.dp,
                            if (selected) palette.accent else palette.border,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelect(value) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = text,
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (selected) palette.onAccent else palette.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}
