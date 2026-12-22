package com.example.myapplication.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.session.GuidedSessionViewModel

data class GymRxCardItem(
    val iconRes: Int,
    val titleKey: String,
    val descKey: String,
    val badgeKey: String,
    val badgeVector: ImageVector
)

/**
 * Minimalist Adaptive Mode Selector Grid:
 * - Crisp single-line rows that keep GymTab calm and inviting instead of cluttered.
 * - Clicking any mode jumps directly into its focused 1-mode clinical briefing screen.
 */
@Composable
fun GymRxModeGrid(
    sessionModel: GuidedSessionViewModel,
    rxModes: List<GymRxCardItem>,
    isUnlocked: Boolean,
    onNavigate: (Int) -> Unit,
    onOpenPaywall: () -> Unit,
    columns: Int = 1
) {
    val safeCols = columns.coerceIn(1, 2)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rxModes.chunked(safeCols).forEachIndexed { rowIndex, rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEachIndexed { colIndex, modeItem ->
                    val mode = rowIndex * safeCols + colIndex
                    val modeLocked = !isUnlocked && mode > 0
                    Surface(
                        onClick = {
                            if (!modeLocked) onNavigate(mode) else onOpenPaywall()
                        },
                        modifier = Modifier.weight(1f),
                        color = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else androidx.compose.ui.graphics.Color.White,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = 1.25.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.42f else 0.30f)
                        ),
                        shadowElevation = if (isDark) 2.dp else 1.5.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                shape = CircleShape,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(id = modeItem.iconRes),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = sessionModel.tr(modeItem.titleKey),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = sessionModel.tr(modeItem.badgeKey),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Icon(
                                painter = painterResource(id = if (modeLocked) R.drawable.ic_ms_lock else R.drawable.ic_ms_chevron_right),
                                contentDescription = null,
                                tint = if (modeLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                if (rowItems.size < safeCols) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Focused 1-Mode Clinical Briefing + Movement Range + Training Duration Customizer.
 * Shared by both Focus Shift and Smooth Pursuit screens so choosing 1 training mode
 * delivers an authoritative, distraction-free visual physiology setup instead of re-asking
 * to pick among 4 modes.
 */
data class IrisQuadrantOption(
    val index: Int,
    val iconRes: Int,
    val title: String,
    val tag: String,
    val targetAnatomy: String,
    val clinicalMechanism: String,
    val postureGuide: String,
    val locked: Boolean = false,
    val recommended: Boolean = false
)

/**
 * Standard 3-way quick switcher across Self-Check, Focus Shift, and Smooth Pursuit.
 */
@Composable
fun IrisTrainingModeSwitcher(
    currentRoute: String,
    sessionModel: GuidedSessionViewModel,
    onSelectExam: () -> Unit,
    onSelectGym: () -> Unit,
    onSelectPursuit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                Triple("exam", sessionModel.tr("switcher_exam"), onSelectExam),
                Triple("gym", sessionModel.tr("switcher_gym"), onSelectGym),
                Triple("pursuit", sessionModel.tr("switcher_pursuit"), onSelectPursuit)
            ).forEach { (route, label, onClick) ->
                val selected = currentRoute == route
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = !selected, onClick = onClick),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Standard IrisFit 2x2 Quadrant Training Selector + Progressive Disclosure (?) Tooltip + Compact Controls.
 */
@Composable
fun IrisTrainingQuadrantSetupSection(
    sessionModel: GuidedSessionViewModel,
    options: List<IrisQuadrantOption>,
    selectedIndex: Int,
    onSelectMode: (Int) -> Unit,
    selectedLevel: Int,
    onSelectLevel: (Int) -> Unit,
    selectedDurationSec: Int,
    onSelectDurationSec: (Int) -> Unit
) {
    var tooltipOption by remember { mutableStateOf<IrisQuadrantOption?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 2x2 Quadrant Mode Grid
        val rows = options.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { item ->
                        val isSelected = selectedIndex == item.index
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 104.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectMode(item.index) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.8.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(11.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Surface(
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                painter = painterResource(id = item.iconRes),
                                                contentDescription = null,
                                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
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
                                                tint = MaterialTheme.colorScheme.outline,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        } else if (item.recommended) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = sessionModel.tr("training_recommended_badge"),
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { tooltipOption = item },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                                contentDescription = sessionModel.tr("training_details_title"),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.padding(top = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.tag,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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

        // Compact Movement Range Selector (L1 / L2 / L3)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                sessionModel.tr("pursuit_level_1"),
                sessionModel.tr("pursuit_level_2"),
                sessionModel.tr("pursuit_level_3")
            ).forEachIndexed { idx, label ->
                FilterChip(
                    selected = selectedLevel == idx,
                    onClick = { onSelectLevel(idx) },
                    label = {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Compact Training Duration Selector (20s / 40s / 60s)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(20, 40, 60).forEach { sec ->
                FilterChip(
                    selected = selectedDurationSec == sec,
                    onClick = { onSelectDurationSec(sec) },
                    label = {
                        Text(
                            text = sessionModel.tr("pursuit_seconds_fmt").format(sec),
                            fontSize = 11.5.sp,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    tooltipOption?.let { detail ->
        AlertDialog(
            onDismissRequest = { tooltipOption = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(detail.title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClinicalFactRow(
                        icon = Icons.Rounded.Biotech,
                        label = sessionModel.tr("clinical_label_target"),
                        body = detail.targetAnatomy
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ClinicalFactRow(
                        icon = Icons.Rounded.AutoGraph,
                        label = sessionModel.tr("clinical_label_mechanism"),
                        body = detail.clinicalMechanism
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ClinicalFactRow(
                        icon = Icons.Rounded.Straighten,
                        label = sessionModel.tr("clinical_label_posture"),
                        body = detail.postureGuide
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { tooltipOption = null }) {
                    Text(sessionModel.tr("btn_close"), fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun ClinicalTrainingSetupSection(
    sessionModel: GuidedSessionViewModel,
    modeIconRes: Int,
    modeTitle: String,
    modeTag: String,
    targetAnatomy: String,
    clinicalMechanism: String,
    postureGuide: String,
    selectedLevel: Int,
    onSelectLevel: (Int) -> Unit,
    selectedDurationSec: Int,
    onSelectDurationSec: (Int) -> Unit
) {
    IrisTrainingQuadrantSetupSection(
        sessionModel = sessionModel,
        options = listOf(
            IrisQuadrantOption(
                index = 0,
                iconRes = modeIconRes,
                title = modeTitle,
                tag = modeTag,
                targetAnatomy = targetAnatomy,
                clinicalMechanism = clinicalMechanism,
                postureGuide = postureGuide
            )
        ),
        selectedIndex = 0,
        onSelectMode = {},
        selectedLevel = selectedLevel,
        onSelectLevel = onSelectLevel,
        selectedDurationSec = selectedDurationSec,
        onSelectDurationSec = onSelectDurationSec
    )
}

@Composable
private fun ClinicalFactRow(
    icon: ImageVector,
    label: String,
    body: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = body,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
