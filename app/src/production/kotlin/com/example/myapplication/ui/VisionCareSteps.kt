package com.example.myapplication.ui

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.myapplication.R
import com.example.myapplication.data.EyeCheckRecord
import java.util.Random
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

internal data class CareAuroraPalette(
    val isDark: Boolean,
    val glassCard: Color,
    val border: Color,
    val accent: Color,
    val accentBright: Color,
    val onAccent: Color,
    val primaryText: Color,
    val mutedText: Color,
    val chipInactiveBg: Color,
    val guideBg: Color,
    val tileBg: Color,
    val tileBorder: Color,
    val iconBoxBg: Color,
    val activeBrush: Brush
)

@Composable
internal fun rememberCareAuroraPalette(): CareAuroraPalette {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val accent = cs.primary
    val accentBright = if (isDark) lerp(cs.primary, Color.White, 0.24f) else lerp(cs.primary, Color.White, 0.14f)
    return remember(cs, isDark) {
        CareAuroraPalette(
            isDark = isDark,
            glassCard = if (isDark) lerp(cs.background, cs.surfaceVariant, 0.54f).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.96f),
            border = if (isDark) lerp(cs.outlineVariant, cs.primary, 0.26f) else lerp(cs.outlineVariant, cs.primary, 0.30f),
            accent = accent,
            accentBright = accentBright,
            onAccent = cs.onPrimary,
            primaryText = cs.onSurface,
            mutedText = cs.onSurfaceVariant,
            chipInactiveBg = if (isDark) lerp(cs.background, cs.primaryContainer, 0.40f) else lerp(Color.White, cs.primaryContainer, 0.65f),
            guideBg = if (isDark) lerp(cs.background, cs.surface, 0.58f) else lerp(Color.White, cs.primaryContainer, 0.35f),
            tileBg = if (isDark) lerp(cs.surface, cs.surfaceVariant, 0.55f) else lerp(Color.White, cs.surfaceVariant, 0.55f),
            tileBorder = if (isDark) lerp(cs.outlineVariant, cs.primary, 0.22f) else lerp(cs.outlineVariant, cs.primary, 0.28f),
            iconBoxBg = if (isDark) cs.primaryContainer.copy(alpha = 0.58f) else cs.primaryContainer.copy(alpha = 0.72f),
            activeBrush = Brush.horizontalGradient(listOf(accent, accentBright))
        )
    }
}

@Composable
internal fun CareAuroraBackgroundBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.luminance() < 0.5f
    val topGlow = cs.primary
    val bgBrush = remember(cs, isDark) {
        Brush.verticalGradient(
            listOf(
                lerp(cs.background, cs.primaryContainer, if (isDark) 0.28f else 0.45f),
                cs.background,
                cs.background
            )
        )
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(topGlow.copy(alpha = if (isDark) 0.18f else 0.13f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.14f),
                    radius = size.width * 0.78f
                ),
                radius = size.width * 0.78f,
                center = Offset(size.width * 0.5f, size.height * 0.14f)
            )
        }
        content()
    }
}

@Composable
internal fun LumiInfoChipButton(
    label: String,
    palette: CareAuroraPalette,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = palette.iconBoxBg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ChatBubbleOutline,
                contentDescription = label,
                tint = palette.accent,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (palette.isDark) palette.accentBright else palette.accent,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun LumiEasyInfoDialog(
    title: String,
    whatText: String,
    howText: String,
    prevText: String,
    tr: (String) -> String,
    onDismiss: () -> Unit
) {
    val palette = rememberCareAuroraPalette()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (palette.isDark) Color(0xFF10201C) else Color.White,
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
                Text(
                    text = title,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.primaryText,
                    maxLines = 2
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = palette.guideBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = tr("care_info_what_label"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.accent
                        )
                        Text(
                            text = whatText,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = palette.primaryText
                        )
                    }
                }
                Surface(
                    color = palette.guideBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = tr("care_info_how_label"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.accent
                        )
                        Text(
                            text = howText,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = palette.primaryText
                        )
                    }
                }
                Surface(
                    color = palette.iconBoxBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = tr("care_info_prev_label"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (palette.isDark) palette.accentBright else palette.accent
                        )
                        Text(
                            text = prevText,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            color = palette.primaryText
                        )
                    }
                }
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
internal fun LumiCareHistoryDialog(
    records: List<EyeCheckRecord>,
    tr: (String) -> String,
    onDismiss: () -> Unit
) {
    val palette = rememberCareAuroraPalette()
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp),
            shape = RoundedCornerShape(22.dp),
            color = if (palette.isDark) Color(0xFF10201C) else Color.White,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.lumi_origin_profile_3d),
                            contentDescription = null,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Text(
                            text = tr("care_history_title"),
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.primaryText
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr("btn_close"),
                            tint = palette.mutedText
                        )
                    }
                }

                if (records.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tr("care_history_empty"),
                            fontSize = 13.sp,
                            color = palette.mutedText,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        items(records) { rec ->
                            val snap = rec.snapshot
                            Surface(
                                color = palette.guideBg,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = rec.dateLabel,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.accent
                                        )
                                        Text(
                                            text = "${rec.score} / ${rec.maxScore}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.primaryText
                                        )
                                    }
                                    if (snap != null) {
                                        Text(
                                            text = "${tr("care_step1_short")} ${snap.rightClarity}/${snap.leftClarity} · " +
                                                "${tr("care_step2_short")} ${statusChipWord(snap.lineStatus, tr)} · " +
                                                "${tr("care_step3_short")} ${statusChipWord(snap.gridStatus, tr)}",
                                            fontSize = 11.5.sp,
                                            color = palette.mutedText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${tr("care_step4_short")} ${statusChipWord(snap.contrastStatus, tr)} · " +
                                                "${tr("care_step5_short")} ${statusChipWord(snap.colorStatus, tr)} · " +
                                                "${tr("care_step6_short")} ${statusChipWord(snap.blinkStatus, tr)}",
                                            fontSize = 11.5.sp,
                                            color = palette.mutedText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else if (rec.note.isNotBlank()) {
                                        Text(
                                            text = rec.note,
                                            fontSize = 11.5.sp,
                                            color = palette.mutedText,
                                            maxLines = 2,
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
}

private fun statusChipWord(status: String, tr: (String) -> String): String = when (status) {
    "care" -> tr("care_status_care_short")
    "skipped" -> tr("care_trend_skipped")
    else -> tr("care_status_good_short")
}

@Composable
private fun CareStepHeader(
    icon: ImageVector,
    title: String,
    palette: CareAuroraPalette,
    infoLabel: String,
    onInfoClick: () -> Unit
) {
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
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.iconBoxBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(6.dp))
        LumiInfoChipButton(label = infoLabel, palette = palette, onClick = onInfoClick)
    }
}

@Composable
private fun CareSubChipRow(
    labels: List<String>,
    selectedIndex: Int,
    completedFlags: List<Boolean>,
    palette: CareAuroraPalette,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        labels.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            val done = completedFlags.getOrElse(idx) { false }
            val text = (if (done) "✓ " else "") + label
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .then(
                        if (selected) {
                            Modifier.background(palette.activeBrush)
                        } else {
                            Modifier
                                .background(palette.chipInactiveBg)
                                .border(
                                    1.dp,
                                    if (done) palette.accent.copy(alpha = 0.55f) else palette.border,
                                    RoundedCornerShape(17.dp)
                                )
                        }
                    )
                    .clickable { onSelect(idx) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = if (selected) palette.onAccent else if (done) (if (palette.isDark) palette.accentBright else palette.accent) else palette.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun CareOneLineGuide(text: String, palette: CareAuroraPalette) {
    Surface(
        color = palette.guideBg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 16.sp,
            color = palette.mutedText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
internal fun EyeSideStepBanner(
    eyeStep: Int,
    rightStr: String,
    leftStr: String,
    coverText: String,
    taskText: String,
    isDark: Boolean,
    mutedText: Color,
    modifier: Modifier = Modifier
) {
    val isRightActive = eyeStep == 0
    val activeEyeColor = if (isRightActive) Color(0xFF0EA5E9) else Color(0xFF8B5CF6)
    val rightColor = Color(0xFF0EA5E9)
    val leftColor = Color(0xFF8B5CF6)
    Surface(
        color = activeEyeColor.copy(alpha = if (isDark) 0.16f else 0.10f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, activeEyeColor.copy(alpha = if (isDark) 0.45f else 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(9.dp),
                    color = if (isRightActive) rightColor else Color.Transparent,
                    border = BorderStroke(1.dp, if (isRightActive) rightColor else rightColor.copy(alpha = 0.28f))
                ) {
                    Text(
                        text = "1. $rightStr",
                        fontSize = 11.5.sp,
                        fontWeight = if (isRightActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (isRightActive) Color.White else mutedText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 5.dp, horizontal = 6.dp)
                    )
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(9.dp),
                    color = if (!isRightActive) leftColor else Color.Transparent,
                    border = BorderStroke(1.dp, if (!isRightActive) leftColor else leftColor.copy(alpha = 0.28f))
                ) {
                    Text(
                        text = "2. $leftStr",
                        fontSize = 11.5.sp,
                        fontWeight = if (!isRightActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (!isRightActive) Color.White else mutedText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 5.dp, horizontal = 6.dp)
                    )
                }
            }
            Text(
                text = "$coverText · $taskText",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 16.sp,
                color = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CareChoiceGrid2x2(
    choices: List<String>,
    palette: CareAuroraPalette,
    onPick: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.chunked(2).forEachIndexed { rowIdx, rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEachIndexed { colIdx, label ->
                    val idx = rowIdx * 2 + colIdx
                    Surface(
                        onClick = { onPick(idx) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = palette.tileBg,
                        border = BorderStroke(1.dp, palette.tileBorder)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primaryText,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                lineHeight = 15.sp,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CareSubSummaryPanel(
    entries: List<Pair<String, String>>,
    remainingLabels: List<Pair<Int, String>>,
    palette: CareAuroraPalette,
    tr: (String) -> String,
    onTestOther: (Int) -> Unit,
    onNextStep: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = tr("care_sub_done_title"),
                fontSize = 15.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.primaryText
            )
            entries.forEach { (name, result) ->
                Surface(
                    color = palette.iconBoxBg,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "✓ $name",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (palette.isDark) palette.accentBright else palette.accent
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = result,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (remainingLabels.isNotEmpty()) {
                Text(
                    text = tr("care_sub_done_more"),
                    fontSize = 11.sp,
                    color = palette.mutedText,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    remainingLabels.take(3).forEach { (idx, label) ->
                        Surface(
                            onClick = { onTestOther(idx) },
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f))
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = tr("care_sub_also_fmt").format(label),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (palette.isDark) palette.accentBright else palette.accent,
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
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(palette.activeBrush)
                .clickable(onClick = onNextStep),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${tr("next_exam")} →",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.onAccent
            )
        }
    }
}

// ============================================================================================
// STEP 02: 선 번짐 · 방향 균형 (시계 방향 선 / 부채꼴 선 / 가로·세로 선) — 100% 동일 선 굵기
// ============================================================================================

@Composable
internal fun LineBalanceCareStepScreen(
    tr: (String) -> String,
    prevHint: String,
    modifier: Modifier = Modifier,
    onNext: (status: String, detail: String) -> Unit
) {
    val palette = rememberCareAuroraPalette()
    var chartIdx by rememberSaveable { mutableIntStateOf(0) } // 0: Clock, 1: Fan, 2: Cross
    var eyeStep by rememberSaveable { mutableIntStateOf(0) } // 0: Right, 1: Left
    var rightAns by rememberSaveable { mutableIntStateOf(-1) }
    var runDone by rememberSaveable { mutableStateOf(false) }
    var showInfo by rememberSaveable { mutableStateOf(false) }

    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var previousEyeStep by remember { mutableIntStateOf(eyeStep) }
    LaunchedEffect(eyeStep) {
        if (previousEyeStep == 0 && eyeStep == 1) {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
        }
        previousEyeStep = eyeStep
    }

    // Packed "rIdx|lIdx"
    var resClock by rememberSaveable { mutableStateOf("") }
    var resFan by rememberSaveable { mutableStateOf("") }
    var resCross by rememberSaveable { mutableStateOf("") }

    val rightStr = tr("exam_right_eye")
    val leftStr = tr("exam_left_eye")
    val chipLabels = listOf(tr("line_type_clock"), tr("line_type_fan"), tr("line_type_cross"))
    val answers = listOf(
        tr("line_ans_even"),
        tr("line_ans_vert"),
        tr("line_ans_horiz"),
        tr("line_ans_diag_blur")
    )

    fun packedAt(i: Int): String = when (i) {
        0 -> resClock
        1 -> resFan
        else -> resCross
    }

    fun startChart(i: Int) {
        chartIdx = i
        eyeStep = 0
        rightAns = -1
        runDone = false
    }

    fun handleChip(i: Int) {
        if (i == chartIdx) {
            if (runDone) startChart(i)
            return
        }
        if (packedAt(i).isNotEmpty()) {
            chartIdx = i
            runDone = true
        } else {
            startChart(i)
        }
    }

    fun pickAnswer(ansIdx: Int) {
        if (eyeStep == 0) {
            rightAns = ansIdx
            eyeStep = 1
        } else {
            val packed = "${rightAns.coerceAtLeast(0)}|$ansIdx"
            when (chartIdx) {
                0 -> resClock = packed
                1 -> resFan = packed
                else -> resCross = packed
            }
            runDone = true
        }
    }

    fun buildResult(): Pair<String, String> {
        val all = (0..2).mapNotNull { i ->
            val p = packedAt(i)
            if (p.isEmpty()) null else Triple(i, p.split("|")[0].toIntOrNull() ?: 0, p.split("|").getOrNull(1)?.toIntOrNull() ?: 0)
        }
        if (all.isEmpty()) return "good" to tr("line_ans_even")
        val hasCare = all.any { it.second != 0 || it.third != 0 }
        val status = if (hasCare) "care" else "good"
        val summary = all.joinToString(" · ") { (idx, r, l) ->
            "${chipLabels[idx]} ${if (r == 0 && l == 0) tr("care_status_good_short") else tr("care_status_care_short")}"
        }
        return status to summary
    }

    @Composable
    fun ChartCanvasBox(boxModifier: Modifier) {
        Surface(
            modifier = boxModifier,
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            border = BorderStroke(1.4.dp, palette.accent.copy(alpha = 0.35f))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                val strokePx = (minOf(size.width, size.height) * 0.011f).coerceIn(2.2f, 4.2f)
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = minOf(size.width, size.height) * 0.40f
                val ink = Color(0xFF0A0F0E)

                when (chartIdx) {
                    0 -> {
                        // Authentic Clock Dial: 6 axes (30 deg), 3 strictly equal-width parallel lines + 1..12 numerals
                        val parallelGap = strokePx * 3.1f
                        val textPaint = android.graphics.Paint().apply {
                            color = ink.toArgb()
                            textAlign = android.graphics.Paint.Align.CENTER
                            isAntiAlias = true
                            textSize = (minOf(size.width, size.height) * 0.072f).coerceIn(24f, 42f)
                            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                        }
                        for (axis in 0 until 6) {
                            val angleRad = Math.toRadians(axis * 30.0)
                            val ux = cos(angleRad).toFloat()
                            val uy = sin(angleRad).toFloat()
                            val px = -uy
                            val py = ux
                            for (offsetIdx in -1..1) {
                                val ox = px * offsetIdx * parallelGap
                                val oy = py * offsetIdx * parallelGap
                                drawLine(
                                    color = ink,
                                    start = Offset(center.x - ux * radius * 0.88f + ox, center.y - uy * radius * 0.88f + oy),
                                    end = Offset(center.x + ux * radius * 0.88f + ox, center.y + uy * radius * 0.88f + oy),
                                    strokeWidth = strokePx,
                                    cap = StrokeCap.Butt
                                )
                            }
                        }
                        drawCircle(color = Color.White, radius = radius * 0.25f, center = center)
                        drawCircle(color = ink, radius = strokePx * 1.4f, center = center)
                        val labelR = radius * 1.07f
                        drawIntoCanvas { c ->
                            for (h in 1..12) {
                                val rad = Math.toRadians(h * 30.0 - 90.0)
                                val tx = center.x + (cos(rad) * labelR).toFloat()
                                val ty = center.y + (sin(rad) * labelR).toFloat() + textPaint.textSize * 0.34f
                                c.nativeCanvas.drawText(h.toString(), tx, ty, textPaint)
                            }
                        }
                    }
                    1 -> {
                        // Sunburst Fan (0..180 deg, 10 deg spacing, 19 strictly uniform lines)
                        val fanCenter = Offset(size.width / 2f, size.height * 0.78f)
                        val fanRadius = minOf(size.width * 0.42f, size.height * 0.62f)
                        val textPaint = android.graphics.Paint().apply {
                            color = Color(0xFF475569).toArgb()
                            textAlign = android.graphics.Paint.Align.CENTER
                            isAntiAlias = true
                            textSize = (minOf(size.width, size.height) * 0.052f).coerceIn(18f, 30f)
                            typeface = android.graphics.Typeface.DEFAULT_BOLD
                        }
                        for (deg in 0..180 step 10) {
                            val rad = Math.toRadians(deg.toDouble())
                            val ex = fanCenter.x + (cos(rad) * fanRadius).toFloat()
                            val ey = fanCenter.y - (sin(rad) * fanRadius).toFloat()
                            drawLine(
                                color = ink,
                                start = fanCenter,
                                end = Offset(ex, ey),
                                strokeWidth = strokePx,
                                cap = StrokeCap.Butt
                            )
                        }
                        drawCircle(color = Color.White, radius = fanRadius * 0.16f, center = fanCenter)
                        drawCircle(color = ink, radius = strokePx * 1.5f, center = fanCenter)
                        drawIntoCanvas { c ->
                            listOf(0, 45, 90, 135, 180).forEach { deg ->
                                val rad = Math.toRadians(deg.toDouble())
                                val lx = fanCenter.x + (cos(rad) * fanRadius * 1.13f).toFloat()
                                val ly = fanCenter.y - (sin(rad) * fanRadius * 1.12f).toFloat() + textPaint.textSize * 0.30f
                                c.nativeCanvas.drawText("${deg}°", lx, ly, textPaint)
                            }
                        }
                    }
                    else -> {
                        // Cross-Grid (5 vertical x 5 horizontal equal-width parallel lines inside circle)
                        val half = radius * 0.80f
                        val gap = (half * 2f) / 4f
                        drawCircle(
                            color = Color(0xFFCBD5E1),
                            radius = radius * 0.96f,
                            center = center,
                            style = Stroke(width = strokePx * 0.7f)
                        )
                        for (i in 0..4) {
                            val offset = -half + i * gap
                            drawLine(
                                color = ink,
                                start = Offset(center.x + offset, center.y - half),
                                end = Offset(center.x + offset, center.y + half),
                                strokeWidth = strokePx * 1.15f
                            )
                            drawLine(
                                color = ink,
                                start = Offset(center.x - half, center.y + offset),
                                end = Offset(center.x + half, center.y + offset),
                                strokeWidth = strokePx * 1.15f
                            )
                        }
                        drawCircle(color = Color(0xFF059669), radius = strokePx * 1.2f, center = center)
                    }
                }
            }
        }
    }

    val cover = if (eyeStep == 0) tr("acuity_cover_left") else tr("acuity_cover_right")
    val entries = (0..2).mapNotNull { i ->
        val p = packedAt(i)
        if (p.isEmpty()) null else {
            val parts = p.split("|")
            val r = parts[0].toIntOrNull() ?: 0
            val l = parts.getOrNull(1)?.toIntOrNull() ?: 0
            chipLabels[i] to "$rightStr ${if (r == 0) tr("care_status_good_short") else tr("care_status_care_short")} · $leftStr ${if (l == 0) tr("care_status_good_short") else tr("care_status_care_short")}"
        }
    }
    val remaining = (0..2).filter { packedAt(it).isEmpty() }.map { it to chipLabels[it] }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompactHeight = maxHeight < 460.dp
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(24.dp),
            color = palette.glassCard,
            border = BorderStroke(1.dp, palette.border)
        ) {
            if (isCompactHeight && !runDone) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(0.48f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CareStepHeader(Icons.Rounded.Tune, tr("care_step2_title_fmt").format(if (eyeStep == 0) rightStr else leftStr), palette, tr("care_info_btn")) { showInfo = true }
                        CareSubChipRow(chipLabels, chartIdx, (0..2).map { packedAt(it).isNotEmpty() }, palette, ::handleChip)
                        ChartCanvasBox(Modifier.fillMaxWidth().weight(1f))
                    }
                    Column(
                        modifier = Modifier.weight(0.52f).fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        EyeSideStepBanner(
                            eyeStep = eyeStep,
                            rightStr = rightStr,
                            leftStr = leftStr,
                            coverText = cover,
                            taskText = tr("line_guide_one_line"),
                            isDark = palette.isDark,
                            mutedText = palette.mutedText
                        )
                        CareChoiceGrid2x2(answers, palette, ::pickAnswer)
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CareStepHeader(Icons.Rounded.Tune, tr("care_step2_title_fmt").format(if (eyeStep == 0) rightStr else leftStr), palette, tr("care_info_btn")) { showInfo = true }
                    CareSubChipRow(chipLabels, chartIdx, (0..2).map { packedAt(it).isNotEmpty() }, palette, ::handleChip)
                    if (runDone) {
                        CareSubSummaryPanel(
                            entries = entries,
                            remainingLabels = remaining,
                            palette = palette,
                            tr = tr,
                            onTestOther = ::startChart,
                            onNextStep = {
                                val (st, dt) = buildResult()
                                onNext(st, dt)
                            },
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        )
                    } else {
                        EyeSideStepBanner(
                            eyeStep = eyeStep,
                            rightStr = rightStr,
                            leftStr = leftStr,
                            coverText = cover,
                            taskText = tr("line_guide_one_line"),
                            isDark = palette.isDark,
                            mutedText = palette.mutedText
                        )
                        ChartCanvasBox(Modifier.fillMaxWidth().weight(1f))
                        CareChoiceGrid2x2(answers, palette, ::pickAnswer)
                    }
                }
            }
        }
    }

    if (showInfo) {
        val whatKey = listOf("care_info_s2_clock_what", "care_info_s2_fan_what", "care_info_s2_cross_what")[chartIdx]
        val howKey = listOf("care_info_s2_clock_how", "care_info_s2_fan_how", "care_info_s2_cross_how")[chartIdx]
        LumiEasyInfoDialog(
            title = chipLabels[chartIdx],
            whatText = tr(whatKey),
            howText = tr(howKey),
            prevText = prevHint,
            tr = tr,
            onDismiss = { showInfo = false }
        )
    }
}

// ============================================================================================
// STEP 03: 바둑판 선 반듯함 (정통 20x20 4종: 흰색 기본 / 검은 대각선 / 가운데 촘촘 / 빨간 격자)
// ============================================================================================

@Composable
internal fun AmslerGridCareStepScreen(
    tr: (String) -> String,
    prevHint: String,
    modifier: Modifier = Modifier,
    onNext: (status: String, detail: String) -> Unit
) {
    val palette = rememberCareAuroraPalette()
    var chartIdx by rememberSaveable { mutableIntStateOf(0) } // 0: White, 1: Dark X, 2: Fine Center, 3: Red
    var eyeStep by rememberSaveable { mutableIntStateOf(0) } // 0: Right, 1: Left
    var rightAns by rememberSaveable { mutableIntStateOf(-1) }
    var runDone by rememberSaveable { mutableStateOf(false) }
    var showInfo by rememberSaveable { mutableStateOf(false) }

    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var previousEyeStep by remember { mutableIntStateOf(eyeStep) }
    LaunchedEffect(eyeStep) {
        if (previousEyeStep == 0 && eyeStep == 1) {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
        }
        previousEyeStep = eyeStep
    }

    var res0 by rememberSaveable { mutableStateOf("") }
    var res1 by rememberSaveable { mutableStateOf("") }
    var res2 by rememberSaveable { mutableStateOf("") }
    var res3 by rememberSaveable { mutableStateOf("") }

    val rightStr = tr("exam_right_eye")
    val leftStr = tr("exam_left_eye")
    val chipLabels = listOf(
        tr("grid_type_white"),
        tr("grid_type_dark"),
        tr("grid_type_fine"),
        tr("grid_type_red")
    )
    val answers = listOf(
        tr("grid_ans_straight"),
        tr("grid_ans_wavy"),
        tr("grid_ans_missing"),
        tr("grid_ans_center_dim")
    )

    fun packedAt(i: Int): String = when (i) {
        0 -> res0
        1 -> res1
        2 -> res2
        else -> res3
    }

    fun startChart(i: Int) {
        chartIdx = i
        eyeStep = 0
        rightAns = -1
        runDone = false
    }

    fun handleChip(i: Int) {
        if (i == chartIdx) {
            if (runDone) startChart(i)
            return
        }
        if (packedAt(i).isNotEmpty()) {
            chartIdx = i
            runDone = true
        } else {
            startChart(i)
        }
    }

    fun pickAnswer(ansIdx: Int) {
        if (eyeStep == 0) {
            rightAns = ansIdx
            eyeStep = 1
        } else {
            val packed = "${rightAns.coerceAtLeast(0)}|$ansIdx"
            when (chartIdx) {
                0 -> res0 = packed
                1 -> res1 = packed
                2 -> res2 = packed
                else -> res3 = packed
            }
            runDone = true
        }
    }

    fun buildResult(): Pair<String, String> {
        val all = (0..3).mapNotNull { i ->
            val p = packedAt(i)
            if (p.isEmpty()) null else Triple(i, p.split("|")[0].toIntOrNull() ?: 0, p.split("|").getOrNull(1)?.toIntOrNull() ?: 0)
        }
        if (all.isEmpty()) return "good" to tr("grid_ans_straight")
        val hasCare = all.any { it.second != 0 || it.third != 0 }
        val status = if (hasCare) "care" else "good"
        val summary = all.joinToString(" · ") { (idx, r, l) ->
            "${chipLabels[idx]} ${if (r == 0 && l == 0) tr("care_status_good_short") else tr("care_status_care_short")}"
        }
        return status to summary
    }

    @Composable
    fun GridCanvasBox(boxModifier: Modifier) {
        val bg = if (chartIdx == 1 || chartIdx == 3) Color(0xFF070B0A) else Color.White
        val lineColor = when (chartIdx) {
            1 -> Color(0xFFF8FAFC)
            3 -> Color(0xFFEF4444)
            else -> Color(0xFF111827)
        }
        val dotColor = when (chartIdx) {
            1 -> Color(0xFF83ECCB)
            3 -> Color(0xFFFF6B6B)
            else -> Color(0xFFDC2626)
        }
        Surface(
            modifier = boxModifier,
            shape = RoundedCornerShape(18.dp),
            color = bg,
            border = BorderStroke(1.4.dp, palette.accent.copy(alpha = 0.35f))
        ) {
            Box(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxHeight().aspectRatio(1f)) {
                    val cells = 20
                    val step = size.width / cells
                    val baseStroke = (size.width * 0.0045f).coerceIn(1.2f, 2.2f)
                    val outerStroke = baseStroke * 1.9f

                    for (i in 0..cells) {
                        val pos = i * step
                        val w = if (i == 0 || i == cells) outerStroke else baseStroke
                        drawLine(lineColor, Offset(pos, 0f), Offset(pos, size.height), strokeWidth = w)
                        drawLine(lineColor, Offset(0f, pos), Offset(size.width, pos), strokeWidth = w)
                    }

                    // Chart 2: Dark X-Guide corner diagonals
                    if (chartIdx == 1) {
                        val diagColor = Color(0xFF94A3B8).copy(alpha = 0.85f)
                        drawLine(diagColor, Offset(0f, 0f), Offset(size.width, size.height), strokeWidth = baseStroke * 1.35f)
                        drawLine(diagColor, Offset(size.width, 0f), Offset(0f, size.height), strokeWidth = baseStroke * 1.35f)
                    }

                    // Chart 7: Fine Central 8x8 macular subdivision (0.5 cell intervals)
                    if (chartIdx == 2) {
                        val start = 6 * step
                        val end = 14 * step
                        val halfStep = step / 2f
                        var pos = start + halfStep
                        while (pos < end) {
                            drawLine(lineColor.copy(alpha = 0.72f), Offset(pos, start), Offset(pos, end), strokeWidth = baseStroke * 0.8f)
                            drawLine(lineColor.copy(alpha = 0.72f), Offset(start, pos), Offset(end, pos), strokeWidth = baseStroke * 0.8f)
                            pos += step
                        }
                    }

                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(dotColor, radius = (size.width * 0.022f).coerceIn(5f, 9f), center = center)
                    drawCircle(bg, radius = (size.width * 0.007f).coerceIn(1.8f, 3f), center = center)
                }
            }
        }
    }

    val cover = if (eyeStep == 0) tr("acuity_cover_left") else tr("acuity_cover_right")
    val entries = (0..3).mapNotNull { i ->
        val p = packedAt(i)
        if (p.isEmpty()) null else {
            val parts = p.split("|")
            val r = parts[0].toIntOrNull() ?: 0
            val l = parts.getOrNull(1)?.toIntOrNull() ?: 0
            chipLabels[i] to "$rightStr ${if (r == 0) tr("care_status_good_short") else tr("care_status_care_short")} · $leftStr ${if (l == 0) tr("care_status_good_short") else tr("care_status_care_short")}"
        }
    }
    val remaining = (0..3).filter { packedAt(it).isEmpty() }.map { it to chipLabels[it] }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompactHeight = maxHeight < 460.dp
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(24.dp),
            color = palette.glassCard,
            border = BorderStroke(1.dp, palette.border)
        ) {
            if (isCompactHeight && !runDone) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(0.50f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CareStepHeader(Icons.Rounded.GridOn, tr("care_step3_title_fmt").format(if (eyeStep == 0) rightStr else leftStr), palette, tr("care_info_btn")) { showInfo = true }
                        CareSubChipRow(chipLabels, chartIdx, (0..3).map { packedAt(it).isNotEmpty() }, palette, ::handleChip)
                        GridCanvasBox(Modifier.fillMaxWidth().weight(1f))
                    }
                    Column(
                        modifier = Modifier.weight(0.50f).fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        EyeSideStepBanner(
                            eyeStep = eyeStep,
                            rightStr = rightStr,
                            leftStr = leftStr,
                            coverText = cover,
                            taskText = tr("grid_guide_one_line"),
                            isDark = palette.isDark,
                            mutedText = palette.mutedText
                        )
                        CareChoiceGrid2x2(answers, palette, ::pickAnswer)
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CareStepHeader(Icons.Rounded.GridOn, tr("care_step3_title_fmt").format(if (eyeStep == 0) rightStr else leftStr), palette, tr("care_info_btn")) { showInfo = true }
                    CareSubChipRow(chipLabels, chartIdx, (0..3).map { packedAt(it).isNotEmpty() }, palette, ::handleChip)
                    if (runDone) {
                        CareSubSummaryPanel(
                            entries = entries,
                            remainingLabels = remaining,
                            palette = palette,
                            tr = tr,
                            onTestOther = ::startChart,
                            onNextStep = {
                                val (st, dt) = buildResult()
                                onNext(st, dt)
                            },
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        )
                    } else {
                        EyeSideStepBanner(
                            eyeStep = eyeStep,
                            rightStr = rightStr,
                            leftStr = leftStr,
                            coverText = cover,
                            taskText = tr("grid_guide_one_line"),
                            isDark = palette.isDark,
                            mutedText = palette.mutedText
                        )
                        GridCanvasBox(Modifier.fillMaxWidth().weight(1f))
                        CareChoiceGrid2x2(answers, palette, ::pickAnswer)
                    }
                }
            }
        }
    }

    if (showInfo) {
        val whatKey = listOf("care_info_s3_white_what", "care_info_s3_dark_what", "care_info_s3_fine_what", "care_info_s3_red_what")[chartIdx]
        val howKey = listOf("care_info_s3_white_how", "care_info_s3_dark_how", "care_info_s3_fine_how", "care_info_s3_red_how")[chartIdx]
        LumiEasyInfoDialog(
            title = chipLabels[chartIdx],
            whatText = tr(whatKey),
            howText = tr(howKey),
            prevText = prevHint,
            tr = tr,
            onDismiss = { showInfo = false }
        )
    }
}

// ============================================================================================
// STEP 04: 흐린 글자 · 초점 편안함 (밝은 바탕 / 어두운 밤 바탕 / 빨강·초록 초점)
// ============================================================================================

@Composable
internal fun ContrastFocusCareStepScreen(
    tr: (String) -> String,
    prevHint: String,
    modifier: Modifier = Modifier,
    onNext: (status: String, detail: String) -> Unit
) {
    val palette = rememberCareAuroraPalette()
    var chartIdx by rememberSaveable { mutableIntStateOf(0) } // 0: Day, 1: Night, 2: Red-Green
    var runDone by rememberSaveable { mutableStateOf(false) }
    var showInfo by rememberSaveable { mutableStateOf(false) }

    var resDay by rememberSaveable { mutableIntStateOf(-1) }
    var resNight by rememberSaveable { mutableIntStateOf(-1) }
    var resRg by rememberSaveable { mutableIntStateOf(-1) }

    val chipLabels = listOf(
        tr("contrast_type_day"),
        tr("contrast_type_night"),
        tr("contrast_type_rg")
    )
    val ladderChoices = listOf(
        tr("contrast_ans_lvl4"),
        tr("contrast_ans_lvl3"),
        tr("contrast_ans_lvl2"),
        tr("contrast_ans_blur")
    )
    val rgChoices = listOf(
        tr("rg_ans_equal"),
        tr("rg_ans_red"),
        tr("rg_ans_green"),
        tr("rg_ans_blur")
    )

    fun ansAt(i: Int): Int = when (i) {
        0 -> resDay
        1 -> resNight
        else -> resRg
    }

    fun handleChip(i: Int) {
        if (i == chartIdx) {
            if (runDone) runDone = false
            return
        }
        chartIdx = i
        runDone = ansAt(i) >= 0
    }

    fun pickAnswer(ansIdx: Int) {
        when (chartIdx) {
            0 -> resDay = ansIdx
            1 -> resNight = ansIdx
            else -> resRg = ansIdx
        }
        runDone = true
    }

    fun buildResult(): Pair<String, String> {
        val entries = (0..2).mapNotNull { i ->
            val v = ansAt(i)
            if (v < 0) null else i to v
        }
        if (entries.isEmpty()) return "good" to tr("contrast_ans_lvl4")
        val hasCare = entries.any { (idx, v) -> if (idx == 2) v == 3 || v == 1 || v == 2 else v >= 2 }
        val status = if (hasCare) "care" else "good"
        val detail = entries.joinToString(" · ") { (idx, v) ->
            val label = if (idx == 2) rgChoices[v] else ladderChoices[v]
            "${chipLabels[idx]} $label"
        }
        return status to detail
    }

    @Composable
    fun ContrastVisualBox(boxModifier: Modifier) {
        if (chartIdx == 2) {
            // Optician-style Red & Green focus balance chart
            Row(
                modifier = boxModifier
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.4.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            ) {
                listOf(Color(0xFFDC2626), Color(0xFF16A34A)).forEach { bgColor ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(bgColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Canvas(Modifier.size(46.dp)) {
                                drawCircle(Color.Black, size.minDimension * 0.44f, style = Stroke(width = 6f))
                                drawCircle(Color.Black, size.minDimension * 0.22f, style = Stroke(width = 5f))
                                drawCircle(Color.Black, size.minDimension * 0.06f)
                            }
                            Text(
                                text = "8  5",
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.Black,
                                letterSpacing = 2.sp
                            )
                        }
                    }
                }
            }
        } else {
            val isNight = chartIdx == 1
            val bg = if (isNight) Color(0xFF0A1014) else Color.White
            val fg = if (isNight) Color(0xFFF8FAFC) else Color(0xFF0A0F0E)
            val rows = if (isNight) {
                listOf(
                    "100%" to ("H  K  N  O" to 0.92f),
                    "32%" to ("R  S  Z  V" to 0.34f),
                    "12%" to ("C  D  H  N" to 0.14f),
                    "5%" to ("E  S  D  N" to 0.07f)
                )
            } else {
                listOf(
                    "100%" to ("H  K  N  O" to 0.95f),
                    "35%" to ("R  S  Z  V" to 0.36f),
                    "12%" to ("C  D  H  N" to 0.14f),
                    "4%" to ("E  S  D  N" to 0.06f)
                )
            }
            Surface(
                modifier = boxModifier,
                shape = RoundedCornerShape(18.dp),
                color = bg,
                border = BorderStroke(1.4.dp, palette.accent.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    rows.forEachIndexed { idx, (pct, spec) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}. $pct",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isNight) Color(0xFF64748B) else Color(0xFF64748B)
                            )
                            Text(
                                text = spec.first,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 4.sp,
                                color = fg.copy(alpha = spec.second),
                                maxLines = 1
                            )
                            Spacer(Modifier.width(24.dp))
                        }
                    }
                }
            }
        }
    }

    val activeChoices = if (chartIdx == 2) rgChoices else ladderChoices
    val guide = if (chartIdx == 2) tr("contrast_guide_rg") else tr("contrast_guide_ladder")
    val doneEntries = (0..2).mapNotNull { i ->
        val v = ansAt(i)
        if (v < 0) null else chipLabels[i] to (if (i == 2) rgChoices[v] else ladderChoices[v])
    }
    val remaining = (0..2).filter { ansAt(it) < 0 }.map { it to chipLabels[it] }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompactHeight = maxHeight < 460.dp
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(24.dp),
            color = palette.glassCard,
            border = BorderStroke(1.dp, palette.border)
        ) {
            if (isCompactHeight && !runDone) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(0.50f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CareStepHeader(Icons.Rounded.Visibility, tr("care_step4_title"), palette, tr("care_info_btn")) { showInfo = true }
                        CareSubChipRow(chipLabels, chartIdx, (0..2).map { ansAt(it) >= 0 }, palette, ::handleChip)
                        ContrastVisualBox(Modifier.fillMaxWidth().weight(1f))
                    }
                    Column(
                        modifier = Modifier.weight(0.50f).fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        CareOneLineGuide(guide, palette)
                        CareChoiceGrid2x2(activeChoices, palette, ::pickAnswer)
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CareStepHeader(Icons.Rounded.Visibility, tr("care_step4_title"), palette, tr("care_info_btn")) { showInfo = true }
                    CareSubChipRow(chipLabels, chartIdx, (0..2).map { ansAt(it) >= 0 }, palette, ::handleChip)
                    if (runDone) {
                        CareSubSummaryPanel(
                            entries = doneEntries,
                            remainingLabels = remaining,
                            palette = palette,
                            tr = tr,
                            onTestOther = { idx ->
                                chartIdx = idx
                                runDone = false
                            },
                            onNextStep = {
                                val (st, dt) = buildResult()
                                onNext(st, dt)
                            },
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        )
                    } else {
                        CareOneLineGuide(guide, palette)
                        ContrastVisualBox(Modifier.fillMaxWidth().weight(1f))
                        CareChoiceGrid2x2(activeChoices, palette, ::pickAnswer)
                    }
                }
            }
        }
    }

    if (showInfo) {
        val whatKey = listOf("care_info_s4_day_what", "care_info_s4_night_what", "care_info_s4_rg_what")[chartIdx]
        val howKey = listOf("care_info_s4_day_how", "care_info_s4_night_how", "care_info_s4_rg_how")[chartIdx]
        LumiEasyInfoDialog(
            title = chipLabels[chartIdx],
            whatText = tr(whatKey),
            howText = tr(howKey),
            prevText = prevHint,
            tr = tr,
            onDismiss = { showInfo = false }
        )
    }
}

// ============================================================================================
// STEP 05: 색감 구분 컨디션 (도트 숫자 이시하라 플레이트 + 탭 방식 미니 D-15 색상 배열)
// ============================================================================================

internal val ColorPlatePool = listOf(2, 3, 4, 5, 6, 7, 8, 9, 12, 15)

internal data class PlateDot(val nx: Float, val ny: Float, val nr: Float, val isFigure: Boolean, val shadeIdx: Int)

private data class GlyphCircle(val cx: Float, val cy: Float, val r: Float)
private data class GlyphPolyline(val pts: List<Pair<Float, Float>>)

private val DigitCircles: Map<Char, List<GlyphCircle>> = mapOf(
    '6' to listOf(GlyphCircle(0.50f, 0.67f, 0.21f)),
    '8' to listOf(GlyphCircle(0.50f, 0.31f, 0.18f), GlyphCircle(0.50f, 0.68f, 0.21f)),
    '9' to listOf(GlyphCircle(0.50f, 0.33f, 0.21f))
)

private val DigitPolylines: Map<Char, List<GlyphPolyline>> = mapOf(
    '1' to listOf(
        GlyphPolyline(listOf(0.34f to 0.25f, 0.54f to 0.14f, 0.54f to 0.86f)),
        GlyphPolyline(listOf(0.32f to 0.86f, 0.76f to 0.86f))
    ),
    '2' to listOf(
        GlyphPolyline(
            listOf(
                0.28f to 0.28f, 0.38f to 0.15f, 0.62f to 0.15f, 0.72f to 0.28f,
                0.70f to 0.42f, 0.26f to 0.85f, 0.75f to 0.85f
            )
        )
    ),
    '3' to listOf(
        GlyphPolyline(
            listOf(
                0.28f to 0.20f, 0.44f to 0.14f, 0.65f to 0.17f, 0.72f to 0.30f,
                0.62f to 0.46f, 0.44f to 0.49f, 0.65f to 0.53f, 0.74f to 0.68f,
                0.66f to 0.83f, 0.44f to 0.86f, 0.27f to 0.80f
            )
        )
    ),
    '4' to listOf(
        GlyphPolyline(listOf(0.62f to 0.14f, 0.24f to 0.64f, 0.78f to 0.64f)),
        GlyphPolyline(listOf(0.62f to 0.14f, 0.62f to 0.86f))
    ),
    '5' to listOf(
        GlyphPolyline(
            listOf(
                0.72f to 0.15f, 0.30f to 0.15f, 0.28f to 0.46f, 0.50f to 0.44f,
                0.68f to 0.52f, 0.73f to 0.67f, 0.65f to 0.82f, 0.45f to 0.86f, 0.27f to 0.80f
            )
        )
    ),
    '6' to listOf(
        GlyphPolyline(listOf(0.64f to 0.14f, 0.42f to 0.28f, 0.30f to 0.48f, 0.29f to 0.67f))
    ),
    '7' to listOf(
        GlyphPolyline(listOf(0.25f to 0.15f, 0.75f to 0.15f, 0.42f to 0.86f))
    ),
    '9' to listOf(
        GlyphPolyline(listOf(0.71f to 0.33f, 0.70f to 0.52f, 0.58f to 0.72f, 0.38f to 0.86f))
    )
)

private fun distToSegment(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
    val abx = bx - ax
    val aby = by - ay
    val apx = px - ax
    val apy = py - ay
    val lenSq = abx * abx + aby * aby
    val t = if (lenSq <= 1e-6f) 0f else ((apx * abx + apy * aby) / lenSq).coerceIn(0f, 1f)
    val cx = ax + t * abx
    val cy = ay + t * aby
    return kotlin.math.hypot(px - cx, py - cy)
}

private fun distToSingleDigit(ch: Char, px: Float, py: Float, left: Float, top: Float, width: Float, height: Float): Float {
    var best = Float.MAX_VALUE
    DigitCircles[ch]?.forEach { c ->
        val cx = left + c.cx * width
        val cy = top + c.cy * height
        val rx = c.r * width
        val ry = c.r * height
        val rAvg = (rx + ry) * 0.5f
        val d = kotlin.math.abs(kotlin.math.hypot(px - cx, py - cy) - rAvg)
        if (d < best) best = d
    }
    DigitPolylines[ch]?.forEach { poly ->
        for (i in 0 until poly.pts.lastIndex) {
            val (ax, ay) = poly.pts[i]
            val (bx, by) = poly.pts[i + 1]
            val d = distToSegment(
                px, py,
                left + ax * width, top + ay * height,
                left + bx * width, top + by * height
            )
            if (d < best) best = d
        }
    }
    return best
}

private fun signedDistanceToNumberStroke(text: String, nx: Float, ny: Float): Float {
    if (text.isEmpty()) return Float.MAX_VALUE
    return if (text.length == 1) {
        val strokeRadius = 0.058f
        distToSingleDigit(text[0], nx, ny, left = 0.24f, top = 0.17f, width = 0.52f, height = 0.66f) - strokeRadius
    } else {
        val strokeRadius = 0.046f
        val d0 = distToSingleDigit(text[0], nx, ny, left = 0.16f, top = 0.20f, width = 0.31f, height = 0.60f)
        val d1 = distToSingleDigit(text[1], nx, ny, left = 0.53f, top = 0.20f, width = 0.31f, height = 0.60f)
        minOf(d0, d1) - strokeRadius
    }
}

internal fun generatePseudoIsochromaticDots(target: Int, seed: Long): List<PlateDot> {
    val rng = Random(seed)
    val dots = mutableListOf<PlateDot>()
    val text = target.toString()
    val passes = listOf(
        Triple(0.016f, 0.023f, 2400),
        Triple(0.0115f, 0.016f, 3600),
        Triple(0.0082f, 0.0115f, 4500),
        Triple(0.0060f, 0.0082f, 4500)
    )
    val plateRadius = 0.455f
    val gap = 0.0028f

    for ((minR, maxR, attempts) in passes) {
        repeat(attempts) {
            val nr = minR + rng.nextFloat() * (maxR - minR)
            val nx = (0.5f - plateRadius + nr) + rng.nextFloat() * (2f * (plateRadius - nr))
            val ny = (0.5f - plateRadius + nr) + rng.nextFloat() * (2f * (plateRadius - nr))
            val dx = nx - 0.5f
            val dy = ny - 0.5f
            val maxCenter = plateRadius - nr
            if (dx * dx + dy * dy > maxCenter * maxCenter) return@repeat

            val signedDist = signedDistanceToNumberStroke(text, nx, ny)
            // Keep figure and background circles cleanly separated across the digit contour
            if (kotlin.math.abs(signedDist) < nr * 0.62f) return@repeat

            val overlaps = dots.any { d ->
                val ox = d.nx - nx
                val oy = d.ny - ny
                val minDist = d.nr + nr + gap
                ox * ox + oy * oy < minDist * minDist
            }
            if (overlaps) return@repeat

            dots.add(PlateDot(nx, ny, nr, signedDist < 0f, rng.nextInt(4)))
        }
    }
    return dots
}

private fun parseArrangedCapsCsv(csv: String): List<Int> =
    if (csv.isBlank()) emptyList() else csv.split(',').mapNotNull { it.trim().toIntOrNull() }

@Composable
internal fun ColorPlateCareStepScreen(
    tr: (String) -> String,
    prevHint: String,
    modifier: Modifier = Modifier,
    onNext: (status: String, detail: String) -> Unit
) {
    val palette = rememberCareAuroraPalette()
    val sessionSeed = rememberSaveable { kotlin.random.Random.nextLong() }
    val sessionTargets = remember(sessionSeed) {
        ColorPlatePool.shuffled(Random(sessionSeed)).take(3)
    }
    val paletteOrder = remember(sessionSeed) {
        listOf(0, 1, 2).shuffled(Random(sessionSeed xor 0x5A5AL))
    }

    var plateIdx by rememberSaveable { mutableIntStateOf(0) }
    var correctCount by rememberSaveable { mutableIntStateOf(0) }
    var showInfo by rememberSaveable { mutableStateOf(false) }

    // Step 5 offers two tap-only modes: 0 = dot-number plates (default), 1 = mini D-15 color arrangement.
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var arrangeSeed by rememberSaveable { mutableStateOf(kotlin.random.Random.nextLong()) }
    var arrangeCsv by rememberSaveable { mutableStateOf("") }
    var arrangeChecked by rememberSaveable { mutableStateOf(false) }

    val arrangePool = remember(arrangeSeed) { ColorArrangementHelper.shuffledPool(arrangeSeed) }
    val arrangeList = remember(arrangeCsv) { parseArrangedCapsCsv(arrangeCsv) }
    val arrangeRemaining = remember(arrangePool, arrangeList) {
        ColorArrangementHelper.remainingPool(arrangePool, arrangeList)
    }
    val arrangeScore: ColorArrangementScore? = remember(arrangeChecked, arrangeCsv) {
        val placed = parseArrangedCapsCsv(arrangeCsv)
        if (arrangeChecked && ColorArrangementHelper.isComplete(placed)) ColorArrangementHelper.score(placed) else null
    }

    val safeIdx = plateIdx.coerceIn(0, sessionTargets.lastIndex)
    val target = sessionTargets[safeIdx]
    val dots = remember(target, sessionSeed, safeIdx) {
        generatePseudoIsochromaticDots(target, sessionSeed + safeIdx * 104729L)
    }
    val activePaletteId = paletteOrder[safeIdx]
    val figColors = remember(activePaletteId) {
        when (activePaletteId) {
            0 -> listOf(Color(0xFFEA580C), Color(0xFFF97316), Color(0xFFDC2626), Color(0xFFFB923C))
            1 -> listOf(Color(0xFFEF4444), Color(0xFFDC2626), Color(0xFFF97316), Color(0xFFE11D48))
            else -> listOf(Color(0xFFEA580C), Color(0xFFD97706), Color(0xFFF59E0B), Color(0xFFDC2626))
        }
    }
    val bgColors = remember(activePaletteId) {
        when (activePaletteId) {
            0 -> listOf(Color(0xFF0D9488), Color(0xFF14B8A6), Color(0xFF0F766E), Color(0xFF2DD4BF))
            1 -> listOf(Color(0xFF65A30D), Color(0xFF84CC16), Color(0xFF4D7C0F), Color(0xFFA3E635))
            else -> listOf(Color(0xFF059669), Color(0xFF10B981), Color(0xFF047857), Color(0xFF34D399))
        }
    }

    val choiceNumbers = remember(target, sessionSeed, safeIdx) {
        val distractors = ColorPlatePool
            .filter { it != target }
            .shuffled(Random(sessionSeed + safeIdx * 7919L))
            .take(4)
        (listOf(target) + distractors).sorted().map { it.toString() }
    }

    fun submitAnswer(label: String) {
        val nextCorrect = if (label == target.toString()) correctCount + 1 else correctCount
        if (plateIdx < sessionTargets.lastIndex) {
            correctCount = nextCorrect
            plateIdx += 1
        } else {
            val status = if (nextCorrect == sessionTargets.size) "good" else "care"
            val detail = if (nextCorrect == sessionTargets.size) {
                tr("color_result_good")
            } else {
                tr("color_result_care_fmt").format(nextCorrect)
            }
            onNext(status, detail)
        }
    }

    fun placeArrangedCap(cap: Int) {
        if (arrangeChecked) return
        val current = parseArrangedCapsCsv(arrangeCsv)
        if (current.size >= ColorArrangementHelper.CAP_COUNT) return
        if (current.contains(cap)) return
        arrangeCsv = (current + cap).joinToString(",")
    }

    fun removeArrangedCapAt(slot: Int) {
        val current = parseArrangedCapsCsv(arrangeCsv)
        if (slot !in current.indices) return
        arrangeCsv = current.filterIndexed { idx, _ -> idx != slot }.joinToString(",")
        arrangeChecked = false
    }

    fun resetArrangement() {
        arrangeSeed = kotlin.random.Random.nextLong()
        arrangeCsv = ""
        arrangeChecked = false
    }

    fun submitArrangement() {
        val score = arrangeScore ?: return
        val detail = when (score.tier) {
            ColorArrangementTier.STABLE -> tr("color_arrange_detail_stable")
            ColorArrangementTier.SOME_CONFUSION -> tr("color_arrange_detail_some_fmt").format(score.correctTransitions)
            ColorArrangementTier.RECHECK -> tr("color_arrange_detail_recheck_fmt").format(score.correctTransitions)
        }
        onNext(score.tier.status, detail)
    }

    @Composable
    fun PlateCanvasBox(boxModifier: Modifier) {
        Surface(
            modifier = boxModifier,
            shape = RoundedCornerShape(18.dp),
            color = if (palette.isDark) Color(0xFF0E1917) else Color(0xFFF8FAFC),
            border = BorderStroke(1.4.dp, palette.accent.copy(alpha = 0.35f))
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                val side = minOf(maxWidth, maxHeight)
                Box(modifier = Modifier.size(side)) {
                    Surface(
                        color = palette.iconBoxBg,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = tr("color_plate_badge_fmt").format(safeIdx + 1),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (palette.isDark) palette.accentBright else palette.accent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Canvas(modifier = Modifier.fillMaxSize().padding(top = 8.dp)) {
                        val s = minOf(size.width, size.height)
                        val ox = (size.width - s) / 2f
                        val oy = (size.height - s) / 2f
                        dots.forEach { d ->
                            val col = if (d.isFigure) figColors[d.shadeIdx % figColors.size] else bgColors[d.shadeIdx % bgColors.size]
                            drawCircle(
                                color = col,
                                radius = d.nr * s,
                                center = Offset(ox + d.nx * s, oy + d.ny * s)
                            )
                        }
                    }
                }
            }
        }
    }

    val tileLabels = choiceNumbers + tr("color_cant_see")

    @Composable
    fun PlateAnswerGrid() {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tileLabels.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { item ->
                        val isCantSee = item == tr("color_cant_see")
                        Surface(
                            onClick = { submitAnswer(item) },
                            modifier = Modifier.weight(1f).height(54.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.tileBg,
                            border = BorderStroke(1.dp, palette.tileBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = item,
                                    fontSize = if (isCantSee) 16.5.sp else 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isCantSee) {
                                        if (palette.isDark) Color(0xFFFDE68A) else palette.primaryText
                                    } else {
                                        palette.primaryText
                                    },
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

    @Composable
    fun ModeToggle() {
        Surface(
            color = palette.chipInactiveBg,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf(tr("color_tab_dots"), tr("color_tab_arrange")).forEachIndexed { idx, label ->
                    val selected = mode == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .then(if (selected) Modifier.background(palette.activeBrush) else Modifier)
                            .clickable { if (mode != idx) mode = idx },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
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

    @Composable
    fun ColorCap(argb: Int, capModifier: Modifier) {
        Canvas(modifier = capModifier) {
            val radius = size.minDimension / 2f
            drawCircle(color = Color(argb), radius = radius, center = center)
            drawCircle(
                color = Color.White.copy(alpha = 0.30f),
                radius = radius * 0.30f,
                center = Offset(center.x - radius * 0.32f, center.y - radius * 0.36f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = (radius - 1.2.dp.toPx()).coerceAtLeast(0f),
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
    }

    @Composable
    fun ArrangementSlotRow() {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ColorCap(ColorArrangementHelper.ANCHOR_ARGB, Modifier.size(26.dp))
                Text(
                    text = tr("color_arrange_anchor"),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.mutedText,
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (slot in 0 until ColorArrangementHelper.CAP_COUNT) {
                    val cap = arrangeList.getOrNull(slot)
                    Box(
                        modifier = Modifier.weight(1f).aspectRatio(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (cap != null) {
                            ColorCap(
                                argb = ColorArrangementHelper.REFERENCE_ARGB[cap],
                                capModifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .clickable { removeArrangedCapAt(slot) }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(palette.tileBg)
                                    .border(1.dp, palette.tileBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${slot + 1}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.mutedText.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun ArrangementPool(boxModifier: Modifier) {
        BoxWithConstraints(modifier = boxModifier, contentAlignment = Alignment.Center) {
            val gap = 10.dp
            val maxCell = minOf((maxWidth - gap * 3) / 4, (maxHeight - gap) / 2)
            val cell = maxCell.coerceIn(30.dp, 76.dp)
            Column(
                verticalArrangement = Arrangement.spacedBy(gap),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                for (row in 0 until 2) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(gap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (col in 0 until 4) {
                            val cap = arrangeRemaining.getOrNull(row * 4 + col)
                            if (cap != null) {
                                ColorCap(
                                    argb = ColorArrangementHelper.REFERENCE_ARGB[cap],
                                    capModifier = Modifier
                                        .size(cell)
                                        .clip(CircleShape)
                                        .clickable { placeArrangedCap(cap) }
                                )
                            } else {
                                Spacer(Modifier.size(cell))
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun ArrangementReferenceBlock() {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = tr("color_arrange_reference"),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = palette.mutedText
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.width(30.dp))
                for (cap in 0 until ColorArrangementHelper.CAP_COUNT) {
                    ColorCap(
                        argb = ColorArrangementHelper.REFERENCE_ARGB[cap],
                        capModifier = Modifier.weight(1f).aspectRatio(1f)
                    )
                }
            }
        }
    }

    @Composable
    fun ArrangementResultCard() {
        val score = arrangeScore
        if (score != null) {
            val title = when (score.tier) {
                ColorArrangementTier.STABLE -> tr("color_arrange_tier_stable")
                ColorArrangementTier.SOME_CONFUSION -> tr("color_arrange_tier_some")
                ColorArrangementTier.RECHECK -> tr("color_arrange_tier_recheck")
            }
            val note = when (score.tier) {
                ColorArrangementTier.STABLE -> tr("color_arrange_note_stable")
                ColorArrangementTier.SOME_CONFUSION -> tr("color_arrange_note_some")
                ColorArrangementTier.RECHECK -> tr("color_arrange_note_recheck")
            }
            val dotColor = when (score.tier) {
                ColorArrangementTier.STABLE -> Color(0xFF22C55E)
                ColorArrangementTier.SOME_CONFUSION -> Color(0xFFF59E0B)
                ColorArrangementTier.RECHECK -> Color(0xFFEF4444)
            }
            Surface(
                color = palette.guideBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                        Text(
                            text = title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = tr("color_arrange_score_fmt").format(score.correctTransitions, score.totalTransitions),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (palette.isDark) palette.accentBright else palette.accent,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = note,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = palette.mutedText
                    )
                }
            }
        }
    }

    @Composable
    fun ArrangementCheckButton() {
        val ready = arrangeList.size == ColorArrangementHelper.CAP_COUNT
        val base = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(24.dp))
        if (ready) {
            Box(
                modifier = base.background(palette.activeBrush).clickable { arrangeChecked = true },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tr("color_arrange_check"),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.onAccent
                )
            }
        } else {
            Box(
                modifier = base
                    .background(palette.chipInactiveBg)
                    .border(1.dp, palette.tileBorder, RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tr("color_arrange_check"),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.mutedText
                )
            }
        }
    }

    @Composable
    fun ArrangementDoneButtons() {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                onClick = { resetArrangement() },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(24.dp),
                color = palette.tileBg,
                border = BorderStroke(1.dp, palette.tileBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = tr("color_arrange_retry"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(palette.activeBrush)
                    .clickable { submitArrangement() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tr("color_arrange_next"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.onAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    val arrangeGuide = tr("color_arrange_guide")

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompactHeight = maxHeight < 460.dp
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(24.dp),
            color = palette.glassCard,
            border = BorderStroke(1.dp, palette.border)
        ) {
            if (isCompactHeight) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(0.48f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CareStepHeader(Icons.Rounded.Palette, tr("care_step5_title"), palette, tr("care_info_btn")) { showInfo = true }
                        ModeToggle()
                        if (mode == 0) {
                            PlateCanvasBox(Modifier.fillMaxWidth().weight(1f))
                        } else if (!arrangeChecked) {
                            ArrangementSlotRow()
                            if (arrangeRemaining.isNotEmpty()) {
                                ArrangementPool(Modifier.fillMaxWidth().weight(1f))
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        } else {
                            ArrangementSlotRow()
                            ArrangementReferenceBlock()
                        }
                    }
                    Column(
                        modifier = Modifier.weight(0.52f).fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (mode == 0) {
                            CareOneLineGuide(tr("color_guide_one_line"), palette)
                            PlateAnswerGrid()
                        } else if (!arrangeChecked) {
                            CareOneLineGuide(arrangeGuide, palette)
                            ArrangementCheckButton()
                        } else {
                            ArrangementResultCard()
                            ArrangementDoneButtons()
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CareStepHeader(Icons.Rounded.Palette, tr("care_step5_title"), palette, tr("care_info_btn")) { showInfo = true }
                    ModeToggle()
                    if (mode == 0) {
                        CareOneLineGuide(tr("color_guide_one_line"), palette)
                        PlateCanvasBox(Modifier.fillMaxWidth().weight(1f))
                        PlateAnswerGrid()
                    } else if (!arrangeChecked) {
                        CareOneLineGuide(arrangeGuide, palette)
                        ArrangementSlotRow()
                        if (arrangeRemaining.isNotEmpty()) {
                            ArrangementPool(Modifier.fillMaxWidth().weight(1f))
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        ArrangementCheckButton()
                    } else {
                        ArrangementSlotRow()
                        ArrangementReferenceBlock()
                        Spacer(Modifier.height(2.dp))
                        ArrangementResultCard()
                        Spacer(Modifier.weight(1f))
                        ArrangementDoneButtons()
                    }
                }
            }
        }
    }

    if (showInfo) {
        LumiEasyInfoDialog(
            title = tr("care_step5_title"),
            whatText = if (mode == 1) tr("care_info_s5_arrange_what") else tr("care_info_s5_color_what"),
            howText = if (mode == 1) tr("care_info_s5_arrange_how") else tr("care_info_s5_color_how"),
            prevText = prevHint,
            tr = tr,
            onDismiss = { showInfo = false }
        )
    }
}

// ============================================================================================
// STEP 06: 눈 깜빡임 · 건조도 체크 (Option A Hybrid: Debug Camera Auto + Release Timer + Skip)
// ============================================================================================

@Composable
internal fun BlinkDrynessCareStepScreen(
    tr: (String) -> String,
    prevHint: String,
    modifier: Modifier = Modifier,
    onComplete: (status: String, detail: String) -> Unit
) {
    val palette = rememberCareAuroraPalette()
    var useCamera by rememberSaveable { mutableStateOf(isLiveCameraDistanceSupported) }
    var isRunning by rememberSaveable { mutableStateOf(false) }
    var elapsedSec by rememberSaveable { mutableIntStateOf(0) }
    var blinkCount by rememberSaveable { mutableIntStateOf(0) }
    var isFaceDetected by rememberSaveable { mutableStateOf(false) }
    var isEyesOpen by rememberSaveable { mutableStateOf(true) }
    var distanceCm by rememberSaveable { mutableIntStateOf(0) }
    var showInfo by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isRunning, useCamera) {
        if (!isRunning) return@LaunchedEffect
        while (elapsedSec < 15) {
            delay(1000L)
            elapsedSec += 1
        }
        isRunning = false
        if (useCamera && isLiveCameraDistanceSupported) {
            val status = if (blinkCount >= 3) "good" else "care"
            val detail = if (blinkCount >= 3) {
                tr("blink_res_cam_good_fmt").format(blinkCount)
            } else {
                tr("blink_res_cam_care_fmt").format(blinkCount)
            }
            onComplete(status, detail)
        } else {
            onComplete("good", tr("blink_res_timer_good_fmt").format(15))
        }
    }

    fun startCheck() {
        elapsedSec = 0
        blinkCount = 0
        isRunning = true
    }

    fun finishEarlyDry() {
        isRunning = false
        val sec = elapsedSec.coerceAtLeast(1)
        val status = if (sec >= 10) "good" else "care"
        val detail = if (sec >= 10) {
            tr("blink_res_timer_good_fmt").format(sec)
        } else {
            tr("blink_res_timer_care_fmt").format(sec)
        }
        onComplete(status, detail)
    }

    val pulseTransition = rememberInfiniteTransition(label = "blink_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "pulse"
    )

    @Composable
    fun MeasurementBox(boxModifier: Modifier) {
        Surface(
            modifier = boxModifier,
            shape = RoundedCornerShape(18.dp),
            color = if (palette.isDark) Color(0xFF0A1412) else Color(0xFFF1FBF6),
            border = BorderStroke(1.4.dp, palette.accent.copy(alpha = 0.35f))
        ) {
            if (useCamera && isLiveCameraDistanceSupported) {
                Box(modifier = Modifier.fillMaxSize()) {
                    SmartEyeBlinkCameraPreview(
                        permissionBtnLabel = tr("exam_camera_permission_btn"),
                        onEyeMetrics = { detected, eyesOpen, blinkEvent, cm ->
                            isFaceDetected = detected
                            isEyesOpen = eyesOpen
                            distanceCm = cm
                            if (isRunning && blinkEvent) {
                                blinkCount += 1
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    // Top status pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.58f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = tr("blink_live_blinks_fmt").format(blinkCount),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF83ECCB),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            color = Color.Black.copy(alpha = 0.58f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = if (isRunning) tr("blink_live_sec_fmt").format(15 - elapsedSec) else (if (distanceCm > 0) "${distanceCm}cm" else "40cm"),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (isFaceDetected) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 10.dp)
                        ) {
                            Text(
                                text = if (isEyesOpen) tr("care_eyes_open_label") else tr("care_eyes_closed_label"),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isEyesOpen) Color.White else Color(0xFF83ECCB),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            } else {
                // Release-safe pulsing 15s comfort timer
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val scale = if (isRunning) pulse else 1f
                    Canvas(modifier = Modifier.size(154.dp)) {
                        val ringColor = if (isRunning) Color(0xFF10B981) else palette.border
                        drawCircle(
                            color = ringColor.copy(alpha = 0.16f),
                            radius = size.minDimension * 0.45f * scale
                        )
                        drawCircle(
                            color = ringColor.copy(alpha = 0.35f),
                            radius = size.minDimension * 0.42f,
                            style = Stroke(width = 10f)
                        )
                        val sweep = (elapsedSec / 15f) * 360f
                        drawArc(
                            color = Color(0xFF10B981),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            style = Stroke(width = 12f, cap = StrokeCap.Round),
                            topLeft = Offset(size.width * 0.08f, size.height * 0.08f),
                            size = Size(size.width * 0.84f, size.height * 0.84f)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (isRunning) Icons.Rounded.RemoveRedEye else Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tr("blink_live_sec_fmt").format(if (isRunning) 15 - elapsedSec else 15),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            color = palette.primaryText
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun ActionButtons() {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!isRunning) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(palette.activeBrush)
                        .clickable { startCheck() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tr("blink_btn_start_15s"),
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.onAccent
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFFEF4444).copy(alpha = 0.88f))
                        .clickable { finishEarlyDry() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tr("blink_btn_stop_dry"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }

            Surface(
                onClick = {
                    isRunning = false
                    onComplete("skipped", tr("blink_res_skipped"))
                },
                modifier = Modifier.fillMaxWidth().height(40.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, palette.border)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${tr("blink_skip_btn")} →",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.mutedText
                    )
                }
            }
        }
    }

    val guide = if (useCamera && isLiveCameraDistanceSupported) tr("blink_guide_camera") else tr("blink_guide_timer")

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompactHeight = maxHeight < 460.dp
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(24.dp),
            color = palette.glassCard,
            border = BorderStroke(1.dp, palette.border)
        ) {
            if (isCompactHeight) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(0.50f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CareStepHeader(Icons.Rounded.RemoveRedEye, tr("care_step6_title"), palette, tr("care_info_btn")) { showInfo = true }
                        MeasurementBox(Modifier.fillMaxWidth().weight(1f))
                    }
                    Column(
                        modifier = Modifier.weight(0.50f).fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (isLiveCameraDistanceSupported) {
                            CareSubChipRow(
                                labels = listOf(tr("blink_mode_camera"), tr("blink_mode_timer")),
                                selectedIndex = if (useCamera) 0 else 1,
                                completedFlags = listOf(false, false),
                                palette = palette
                            ) { idx ->
                                isRunning = false
                                elapsedSec = 0
                                useCamera = idx == 0
                            }
                        }
                        CareOneLineGuide(guide, palette)
                        ActionButtons()
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CareStepHeader(Icons.Rounded.RemoveRedEye, tr("care_step6_title"), palette, tr("care_info_btn")) { showInfo = true }
                    if (isLiveCameraDistanceSupported) {
                        CareSubChipRow(
                            labels = listOf(tr("blink_mode_camera"), tr("blink_mode_timer")),
                            selectedIndex = if (useCamera) 0 else 1,
                            completedFlags = listOf(false, false),
                            palette = palette
                        ) { idx ->
                            isRunning = false
                            elapsedSec = 0
                            useCamera = idx == 0
                        }
                    }
                    CareOneLineGuide(guide, palette)
                    MeasurementBox(Modifier.fillMaxWidth().weight(1f))
                    ActionButtons()
                }
            }
        }
    }

    if (showInfo) {
        LumiEasyInfoDialog(
            title = tr("care_step6_title"),
            whatText = tr("care_info_s6_blink_what"),
            howText = tr("care_info_s6_blink_how"),
            prevText = prevHint,
            tr = tr,
            onDismiss = { showInfo = false }
        )
    }
}
