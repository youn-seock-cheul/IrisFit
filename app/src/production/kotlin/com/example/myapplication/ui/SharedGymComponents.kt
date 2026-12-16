package com.example.myapplication.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Hero Mode Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(id = modeIconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = sessionModel.tr("clinical_protocol_badge"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = modeTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = modeTag,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2. Concise 3-Point Ophthalmic Physiology Card
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClinicalFactRow(
                    icon = Icons.Rounded.Biotech,
                    label = sessionModel.tr("clinical_label_target"),
                    body = targetAnatomy
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ClinicalFactRow(
                    icon = Icons.Rounded.AutoGraph,
                    label = sessionModel.tr("clinical_label_mechanism"),
                    body = clinicalMechanism
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ClinicalFactRow(
                    icon = Icons.Rounded.Straighten,
                    label = sessionModel.tr("clinical_label_posture"),
                    body = postureGuide
                )
            }
        }

        // 3. Movement Range Selector (L1 / L2 / L3)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = sessionModel.tr("pursuit_level_label"),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Training Duration Selector (20s / 40s / 60s)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = sessionModel.tr("pursuit_duration_label"),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(20, 40, 60).forEach { sec ->
                    FilterChip(
                        selected = selectedDurationSec == sec,
                        onClick = { onSelectDurationSec(sec) },
                        label = {
                            Text(
                                text = sessionModel.tr("pursuit_seconds_fmt").format(sec),
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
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
