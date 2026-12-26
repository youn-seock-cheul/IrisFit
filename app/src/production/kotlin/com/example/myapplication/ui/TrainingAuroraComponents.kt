package com.example.myapplication.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.session.GuidedSessionViewModel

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
                    painter = painterResource(id = R.drawable.onboarding_lumi_3d),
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
 * Strictly non-scrolling outer 4-zone training setup screen:
 *   Zone 1: Top Mode Switcher (자가점검 / 원근조절 / 시선추적)
 *   Zone 2: Middle Card (weight(1f)) — ONLY this 8-program card grid scrolls internally
 *   Zone 3: Method Settings Card (움직임 폭 / 훈련 시간)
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
    val activeProgram = programs.getOrElse(selectedIndex) { programs.first() }

    @Composable
    fun Zone2GridCard(cardModifier: Modifier) {
        Surface(
            modifier = cardModifier,
            shape = RoundedCornerShape(20.dp),
            color = palette.glassCard,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = zone1Title,
                        fontSize = 13.sp,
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 2.dp)
                ) {
                    items(programs, key = { it.index }) { item ->
                        val isSelected = item.index == selectedIndex
                        Surface(
                            onClick = { onSelectMode(item.index) },
                            shape = RoundedCornerShape(15.dp),
                            color = if (isSelected) palette.iconBoxBg else palette.tileBg,
                            border = BorderStroke(
                                width = if (isSelected) 1.7.dp else 1.dp,
                                color = if (isSelected) palette.accent else palette.tileBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 82.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSelected) palette.accent else palette.chipInactiveBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(id = item.iconRes),
                                                contentDescription = null,
                                                tint = if (isSelected) palette.onAccent else palette.accent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        if (item.recommended) {
                                            Surface(
                                                color = palette.accent.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(999.dp)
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
                                                color = palette.mutedText
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        if (item.locked) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = palette.mutedText,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .clickable { infoProgram = item },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                                contentDescription = tr("care_info_btn"),
                                                tint = palette.mutedText,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(6.dp))

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
        }
    }

    @Composable
    fun Zone3MethodCard() {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = palette.glassCard,
            border = BorderStroke(1.dp, palette.border)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = tr("train_zone2_method"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.primaryText
                )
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
                    Zone2GridCard(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(0.44f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Zone3MethodCard()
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
                Zone2GridCard(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
                Zone3MethodCard()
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
