package com.example.myapplication.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.session.GuidedSessionViewModel

// Signature Obsidian-Emerald (Dark) & Frosted Alabaster-Mint (Light) Aurora Training Tokens
private val TrainDarkBg = Color(0xFF070E0D)
private val TrainDarkBgMid = Color(0xFF0B1715)
private val TrainDarkGlass = Color(0xFF101D1A)
private val TrainDarkGlassSelected = Color(0xFF142A23)
private val TrainDarkBorder = Color(0xFF213831)
private val TrainMint = Color(0xFF83ECCB)
private val TrainMintBright = Color(0xFF9AF4D7)
private val TrainMintDeep = Color(0xFF28B88E)
private val TrainMintOnBtn = Color(0xFF062118)
private val TrainDarkTextPrimary = Color(0xFFF3FAF7)
private val TrainDarkTextMuted = Color(0xFF9EB3AC)

private val TrainLightBg = Color(0xFFF2FBF7)
private val TrainLightGlass = Color(0xFFFFFFFF)
private val TrainLightGlassSelected = Color(0xFFE7FAF2)
private val TrainLightBorder = Color(0xFFCAE8DB)
private val TrainLightAccent = Color(0xFF059669)
private val TrainLightTextPrimary = Color(0xFF0B221B)
private val TrainLightTextMuted = Color(0xFF47635A)

/**
 * Luminous Silk Aurora Backdrop matching the IrisFit onboarding & Home Eye Battery aesthetic
 * in both Dark (Obsidian-Emerald) and Light (Frosted Alabaster-Mint) modes.
 */
@Composable
fun IrisAuroraTrainingBackdrop(modifier: Modifier = Modifier) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (isDark) {
                    Brush.verticalGradient(listOf(Color(0xFF0A1614), TrainDarkBgMid, TrainDarkBg))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFFE4F7EF), TrainLightBg, Color(0xFFE9F8F1)))
                }
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val bloomColor = if (isDark) TrainMintDeep else TrainLightAccent
            val ribbonColor = if (isDark) TrainMint else TrainLightAccent

            // Top-center emerald aurora bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        bloomColor.copy(alpha = if (isDark) 0.22f else 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.50f, h * 0.14f),
                    radius = w * 0.80f
                ),
                radius = w * 0.80f,
                center = Offset(w * 0.50f, h * 0.14f)
            )
            // Soft lower-right aqua bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF38BDF8).copy(alpha = if (isDark) 0.09f else 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.88f, h * 0.78f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.88f, h * 0.78f)
            )
            // Silk ribbon 1
            val ribbon1 = Path().apply {
                moveTo(-w * 0.1f, h * 0.42f)
                cubicTo(w * 0.25f, h * 0.28f, w * 0.72f, h * 0.46f, w * 1.15f, h * 0.30f)
            }
            drawPath(
                path = ribbon1,
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        ribbonColor.copy(alpha = if (isDark) 0.12f else 0.14f),
                        Color(0xFF38BDF8).copy(alpha = if (isDark) 0.06f else 0.08f),
                        Color.Transparent
                    )
                ),
                style = Stroke(width = 42.dp.toPx(), cap = StrokeCap.Round)
            )
            // Silk ribbon 2
            val ribbon2 = Path().apply {
                moveTo(-w * 0.1f, h * 0.58f)
                cubicTo(w * 0.35f, h * 0.70f, w * 0.68f, h * 0.52f, w * 1.15f, h * 0.64f)
            }
            drawPath(
                path = ribbon2,
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        bloomColor.copy(alpha = if (isDark) 0.14f else 0.12f),
                        ribbonColor.copy(alpha = if (isDark) 0.08f else 0.10f),
                        Color.Transparent
                    )
                ),
                style = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Signature luminous mint-gradient pill CTA button for Eye Training screens.
 */
@Composable
fun IrisAuroraPrimaryCtaButton(
    text: String,
    iconRes: Int,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val gradient = if (isDark) {
        listOf(Color(0xFF7AEAC6), Color(0xFF9AF4D7), Color(0xFF72E5C0))
    } else {
        listOf(Color(0xFF059669), Color(0xFF10B981), Color(0xFF059669))
    }
    val contentColor = if (isDark) TrainMintOnBtn else Color.White

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(28.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        color = Color.Transparent,
        shadowElevation = if (enabled) 6.dp else 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(gradient)),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 18.dp)
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
                IrisAdaptiveButtonLabel(
                    text = text,
                    baseFontSize = 15.5.sp,
                    color = contentColor
                )
            }
        }
    }
}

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
    val accent = if (isDark) TrainMint else TrainLightAccent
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
                        color = if (isDark) TrainDarkGlass else TrainLightGlass,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = 1.2.dp,
                            color = accent.copy(alpha = if (isDark) 0.36f else 0.30f)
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
                                color = accent.copy(alpha = 0.14f),
                                shape = CircleShape,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(id = modeItem.iconRes),
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sessionModel.tr(modeItem.titleKey),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) TrainDarkTextPrimary else TrainLightTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = sessionModel.tr(modeItem.badgeKey),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isDark) TrainDarkTextMuted else TrainLightTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Icon(
                                painter = painterResource(id = if (modeLocked) R.drawable.ic_ms_lock else R.drawable.ic_ms_chevron_right),
                                contentDescription = null,
                                tint = if (modeLocked) accent else (if (isDark) TrainDarkTextMuted else TrainLightTextMuted),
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
 * Aurora Glass 3-way quick switcher across Self-Check, Focus Shift, and Smooth Pursuit.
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
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val containerBg = if (isDark) Color(0xFF0E1B18).copy(alpha = 0.92f) else Color(0xFFE3F5EC)
    val containerBorder = if (isDark) TrainDarkBorder else TrainLightBorder
    val activeBrush = if (isDark) {
        Brush.horizontalGradient(listOf(Color(0xFF7AEAC6), Color(0xFF9AF4D7)))
    } else {
        Brush.horizontalGradient(listOf(TrainLightAccent, Color(0xFF10B981)))
    }
    val activeText = if (isDark) TrainMintOnBtn else Color.White
    val inactiveText = if (isDark) TrainDarkTextMuted else TrainLightTextMuted

    Surface(
        color = containerBg,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, containerBorder),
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
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .then(
                            if (selected) Modifier.background(activeBrush) else Modifier
                        )
                        .clickable(enabled = !selected, onClick = onClick)
                        .padding(vertical = 10.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 12.5.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (selected) activeText else inactiveText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Aurora Glass 2x2 Quadrant Training Selector + Progressive Disclosure (?) Tooltip + Frosted Pill Controls.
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
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accent = if (isDark) TrainMint else TrainLightAccent
    val textPrimary = if (isDark) TrainDarkTextPrimary else TrainLightTextPrimary
    val textMuted = if (isDark) TrainDarkTextMuted else TrainLightTextMuted
    val glassUnselected = if (isDark) TrainDarkGlass.copy(alpha = 0.88f) else TrainLightGlass.copy(alpha = 0.94f)
    val glassSelected = if (isDark) TrainDarkGlassSelected else TrainLightGlassSelected
    val borderUnselected = if (isDark) TrainDarkBorder else TrainLightBorder

    var tooltipOption by remember { mutableStateOf<IrisQuadrantOption?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 2x2 Aurora Frosted Glass Quadrant Mode Grid
        val rows = options.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        val isSelected = selectedIndex == item.index
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 122.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onSelectMode(item.index) },
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) glassSelected else glassUnselected,
                            border = BorderStroke(
                                width = if (isSelected) 1.6.dp else 1.dp,
                                color = if (isSelected) accent else borderUnselected
                            ),
                            shadowElevation = if (isSelected) 5.dp else 1.dp
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                // Subtle emerald aurora corner glow on the selected quadrant card
                                if (isSelected) {
                                    Canvas(modifier = Modifier.matchParentSize()) {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    accent.copy(alpha = if (isDark) 0.22f else 0.14f),
                                                    Color.Transparent
                                                ),
                                                center = Offset(size.width * 0.22f, size.height * 0.18f),
                                                radius = size.width * 0.72f
                                            ),
                                            center = Offset(size.width * 0.22f, size.height * 0.18f),
                                            radius = size.width * 0.72f
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(13.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        // Glowing Mint Icon Tile
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (isSelected) {
                                                        Brush.linearGradient(
                                                            if (isDark) listOf(Color(0xFF7AEAC6), Color(0xFF9AF4D7))
                                                            else listOf(TrainLightAccent, Color(0xFF10B981))
                                                        )
                                                    } else {
                                                        Brush.linearGradient(
                                                            if (isDark) listOf(Color(0xFF162823), Color(0xFF162823))
                                                            else listOf(Color(0xFFE7F7F0), Color(0xFFE7F7F0))
                                                        )
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(id = item.iconRes),
                                                contentDescription = null,
                                                tint = if (isSelected) (if (isDark) TrainMintOnBtn else Color.White) else accent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (item.locked) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Lock,
                                                    contentDescription = null,
                                                    tint = textMuted,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            } else if (item.recommended) {
                                                Surface(
                                                    color = if (isDark) Color(0xFF152A22) else Color(0xFFD9F7EB),
                                                    shape = RoundedCornerShape(999.dp),
                                                    border = BorderStroke(0.9.dp, accent.copy(alpha = 0.50f))
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Star,
                                                            contentDescription = null,
                                                            tint = Color(0xFFFACC15),
                                                            modifier = Modifier.size(10.dp)
                                                        )
                                                        Text(
                                                            text = sessionModel.tr("training_recommended_badge"),
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isDark) Color(0xFFD5F9EC) else TrainLightAccent,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                            IconButton(
                                                onClick = { tooltipOption = item },
                                                modifier = Modifier.size(26.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                                    contentDescription = sessionModel.tr("training_details_title"),
                                                    tint = textMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = item.title,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.tag,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Frosted Glass Intensity Selector (L1 / L2 / L3)
        val levelLabels = listOf(
            sessionModel.tr("gym_level_1"),
            sessionModel.tr("gym_level_2"),
            sessionModel.tr("gym_level_3")
        )
        AuroraSegmentedPillRow(
            labels = levelLabels,
            selectedIndex = selectedLevel.coerceIn(0, 2),
            onSelect = onSelectLevel,
            isDark = isDark
        )

        // Frosted Glass Duration Selector (20s / 40s / 60s)
        val durations = listOf(20, 40, 60)
        AuroraSegmentedPillRow(
            labels = durations.map { sessionModel.tr("pursuit_seconds_fmt").format(it) },
            selectedIndex = durations.indexOf(selectedDurationSec).coerceAtLeast(0),
            onSelect = { idx -> onSelectDurationSec(durations[idx]) },
            isDark = isDark
        )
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
                        tint = accent,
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
private fun AuroraSegmentedPillRow(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    isDark: Boolean
) {
    val trayBg = if (isDark) TrainDarkGlass.copy(alpha = 0.84f) else TrainLightGlass.copy(alpha = 0.92f)
    val trayBorder = if (isDark) TrainDarkBorder else TrainLightBorder
    val accent = if (isDark) TrainMint else TrainLightAccent
    val selectedBg = if (isDark) Color(0xFF17332B) else Color(0xFFD8F7EA)
    val selectedText = if (isDark) TrainMintBright else TrainLightAccent
    val unselectedText = if (isDark) TrainDarkTextMuted else TrainLightTextMuted

    Surface(
        color = trayBg,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, trayBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            labels.forEachIndexed { idx, label ->
                val isSelected = idx == selectedIndex
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(idx) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) selectedBg else Color.Transparent,
                    border = if (isSelected) BorderStroke(1.2.dp, accent.copy(alpha = 0.72f)) else null
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (isSelected) selectedText else unselectedText,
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
