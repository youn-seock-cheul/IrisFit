package com.example.myapplication.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.myapplication.R
import com.example.myapplication.data.AppFontScaleManager
import com.example.myapplication.data.AppFontScaleStep

private val CardShape = RoundedCornerShape(20.dp)
private val IconBoxShape = RoundedCornerShape(12.dp)
private val ButtonShape = RoundedCornerShape(14.dp)

data class IrisButtonTextResolution(
    val displayText: String,
    val fontSizeSp: Float,
    val maxLines: Int,
    val usedShortText: Boolean,
    val wrappedTwoLines: Boolean
)

/**
 * Pure 3-tier adaptive button text resolver:
 * 1) Prefer full [text] on 1 line at [baseFontSizeSp].
 * 2) If it overflows measured width and [shortText] is supplied, swap to [shortText] on 1 line.
 * 3) If still overflowing:
 *    - When [allowFontShrink] is false (user enlarged font scale for accessibility), do NOT shrink
 *      font size; wrap to 2 lines at [baseFontSizeSp].
 *    - When [allowFontShrink] is true, step down by 0.5sp down to [minFontSizeSp] (12.sp) for a
 *      1-line fit; if still overflowing at [minFontSizeSp], wrap to 2 lines as safety net.
 */
fun resolveAdaptiveButtonText(
    text: String,
    shortText: String?,
    baseFontSizeSp: Float,
    minFontSizeSp: Float = 12f,
    allowFontShrink: Boolean,
    preferredMaxLines: Int = 1,
    fitsInSingleLine: (candidate: String, fontSizeSp: Float) -> Boolean
): IrisButtonTextResolution {
    val safeBase = baseFontSizeSp.coerceAtLeast(1f)
    val safeMin = minFontSizeSp.coerceAtMost(safeBase)
    val safetyLines = preferredMaxLines.coerceAtLeast(2)

    if (fitsInSingleLine(text, safeBase)) {
        return IrisButtonTextResolution(
            displayText = text,
            fontSizeSp = safeBase,
            maxLines = preferredMaxLines,
            usedShortText = false,
            wrappedTwoLines = false
        )
    }

    val candidate = shortText?.takeIf { it.isNotBlank() && it != text }
    if (candidate != null && fitsInSingleLine(candidate, safeBase)) {
        return IrisButtonTextResolution(
            displayText = candidate,
            fontSizeSp = safeBase,
            maxLines = preferredMaxLines,
            usedShortText = true,
            wrappedTwoLines = false
        )
    }

    val resolvedText = candidate ?: text
    val usedShort = candidate != null
    if (!allowFontShrink) {
        return IrisButtonTextResolution(
            displayText = resolvedText,
            fontSizeSp = safeBase,
            maxLines = safetyLines,
            usedShortText = usedShort,
            wrappedTwoLines = true
        )
    }

    var currentSp = safeBase - 0.5f
    while (currentSp > safeMin + 0.01f) {
        if (fitsInSingleLine(resolvedText, currentSp)) {
            return IrisButtonTextResolution(
                displayText = resolvedText,
                fontSizeSp = currentSp,
                maxLines = preferredMaxLines,
                usedShortText = usedShort,
                wrappedTwoLines = false
            )
        }
        currentSp -= 0.5f
    }

    if (fitsInSingleLine(resolvedText, safeMin)) {
        return IrisButtonTextResolution(
            displayText = resolvedText,
            fontSizeSp = safeMin,
            maxLines = preferredMaxLines,
            usedShortText = usedShort,
            wrappedTwoLines = false
        )
    }

    return IrisButtonTextResolution(
        displayText = resolvedText,
        fontSizeSp = safeMin,
        maxLines = safetyLines,
        usedShortText = usedShort,
        wrappedTwoLines = true
    )
}

@Composable
fun rememberAdaptiveButtonTextResolution(
    text: String,
    shortText: String?,
    availableWidthPx: Int,
    baseFontSize: TextUnit,
    textStyle: TextStyle,
    minFontSizeSp: Float = 12f,
    preferredMaxLines: Int = 1
): IrisButtonTextResolution {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val fontStep by AppFontScaleManager.currentStep.collectAsState()
    val allowFontShrink = fontStep == AppFontScaleStep.NORMAL && density.fontScale <= 1.05f
    val baseSp = if (baseFontSize.isSpecified) baseFontSize.value else 14f

    return remember(
        text,
        shortText,
        availableWidthPx,
        baseSp,
        textStyle,
        allowFontShrink,
        preferredMaxLines,
        density.density,
        density.fontScale
    ) {
        if (availableWidthPx <= 0) {
            IrisButtonTextResolution(
                displayText = text,
                fontSizeSp = baseSp,
                maxLines = preferredMaxLines,
                usedShortText = false,
                wrappedTwoLines = false
            )
        } else {
            val safeConstraints = Constraints(maxWidth = availableWidthPx.coerceAtLeast(1))
            resolveAdaptiveButtonText(
                text = text,
                shortText = shortText,
                baseFontSizeSp = baseSp,
                minFontSizeSp = minFontSizeSp,
                allowFontShrink = allowFontShrink,
                preferredMaxLines = preferredMaxLines
            ) { candidate, sp ->
                !textMeasurer.measure(
                    text = candidate,
                    style = textStyle.copy(fontSize = sp.sp),
                    maxLines = 1,
                    softWrap = true,
                    constraints = safeConstraints
                ).hasVisualOverflow
            }
        }
    }
}

/**
 * Reusable adaptive text label for any Material [Button], [OutlinedButton], or clickable tile.
 * Measures actual available width inside the button and executes the 3-tier resolution pipeline.
 */
@Composable
fun IrisAdaptiveButtonLabel(
    text: String,
    modifier: Modifier = Modifier,
    shortText: String? = null,
    baseFontSize: TextUnit = 14.sp,
    minFontSizeSp: Float = 12f,
    fontWeight: FontWeight = FontWeight.Bold,
    color: Color = Color.Unspecified,
    textAlign: TextAlign = TextAlign.Center,
    preferredMaxLines: Int = 1
) {
    val baseStyle = LocalTextStyle.current.copy(fontWeight = fontWeight)
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val resolution = rememberAdaptiveButtonTextResolution(
            text = text,
            shortText = shortText,
            availableWidthPx = constraints.maxWidth,
            baseFontSize = baseFontSize,
            textStyle = baseStyle,
            minFontSizeSp = minFontSizeSp,
            preferredMaxLines = preferredMaxLines
        )
        Text(
            text = resolution.displayText,
            fontWeight = fontWeight,
            color = color,
            fontSize = resolution.fontSizeSp.sp,
            lineHeight = (resolution.fontSizeSp + 2.5f).sp,
            maxLines = resolution.maxLines,
            softWrap = true,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign
        )
    }
}

@Composable
fun IrisScreenHeader(
    title: String,
    subtitle: String? = null,
    showProfileAvatar: Boolean = true
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (showProfileAvatar) {
            IrisProfileAvatarButton()
        }
    }
}

@Composable
fun IrisCard(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
    border: BorderStroke? = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val elevation = if (onClick != null) (if (isDark) 3.dp else 2.5.dp) else (if (isDark) 0.dp else 1.dp)
    val effectiveBorder = if (onClick != null) {
        BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.42f else 0.32f))
    } else {
        border
    }
    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = CardShape,
            color = color,
            border = effectiveBorder,
            shadowElevation = elevation,
            content = body
        )
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = CardShape,
            color = color,
            border = effectiveBorder,
            shadowElevation = elevation,
            content = body
        )
    }
}

@Composable
fun IrisIconBox(
    @DrawableRes icon: Int,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Box(
        modifier = Modifier.size(40.dp).background(container, IconBoxShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun IrisCardHeader(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    @DrawableRes badgeIcon: Int? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IrisIconBox(icon)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (badge != null) {
            IrisPill(badge, icon = badgeIcon)
        }
        trailing?.invoke()
    }
}

@Composable
fun IrisBodyText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun IrisPill(
    text: String,
    container: Color = MaterialTheme.colorScheme.surfaceVariant,
    content: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    @DrawableRes icon: Int? = null
) {
    Surface(color = container, shape = RoundedCornerShape(50)) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    painter = painterResource(id = icon),
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = content
            )
        }
    }
}

@Composable
fun IrisPrimaryButton(
    text: String,
    @DrawableRes icon: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shortText: String? = null,
    maxLines: Int = 1,
    fontSize: TextUnit = TextUnit.Unspecified
) {
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val widthDp = maxWidth
        val isNarrow = widthDp < 340.dp
        val isExpanded = widthDp >= 600.dp

        val horizontalPad = if (isNarrow) 10.dp else 16.dp
        val effectivePadding = PaddingValues(horizontal = horizontalPad, vertical = 8.dp)
        val iconSize = if (isNarrow) 16.dp else 18.dp
        val iconSpacer = if (isNarrow) 4.dp else 8.dp
        val baseFont = if (fontSize.isSpecified) fontSize else 14.5.sp
        val buttonMinHeight = if (isNarrow) 44.dp else 48.dp

        val maxButtonPx = with(density) {
            val capped = if (isExpanded) minOf(widthDp, 480.dp) else widthDp
            val reserved = (horizontalPad * 2) + if (icon != null) (iconSize + iconSpacer) else 0.dp
            (capped - reserved).coerceAtLeast(40.dp).roundToPx()
        }
        val resolution = rememberAdaptiveButtonTextResolution(
            text = text,
            shortText = shortText,
            availableWidthPx = maxButtonPx,
            baseFontSize = baseFont,
            textStyle = LocalTextStyle.current.copy(fontWeight = FontWeight.Bold),
            minFontSizeSp = 12f,
            preferredMaxLines = maxLines
        )

        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .widthIn(max = if (isExpanded) 480.dp else Dp.Unspecified)
                .fillMaxWidth()
                .heightIn(min = buttonMinHeight),
            shape = ButtonShape,
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 0.dp),
            contentPadding = effectivePadding
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        painterResource(icon),
                        contentDescription = null,
                        modifier = Modifier.size(iconSize)
                    )
                    Spacer(Modifier.width(iconSpacer))
                }
                Text(
                    text = resolution.displayText,
                    fontWeight = FontWeight.Bold,
                    fontSize = resolution.fontSizeSp.sp,
                    lineHeight = (resolution.fontSizeSp + 2.5f).sp,
                    maxLines = resolution.maxLines,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun IrisTonalButton(
    text: String,
    @DrawableRes icon: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shortText: String? = null,
    maxLines: Int = 1,
    fontSize: TextUnit = TextUnit.Unspecified
) {
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val widthDp = maxWidth
        val isNarrow = widthDp < 340.dp
        val isExpanded = widthDp >= 600.dp
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

        val horizontalPad = if (isNarrow) 10.dp else 14.dp
        val effectivePadding = PaddingValues(horizontal = horizontalPad, vertical = 8.dp)
        val iconSize = if (isNarrow) 16.dp else 18.dp
        val iconSpacer = if (isNarrow) 4.dp else 6.dp
        val baseFont = if (fontSize.isSpecified) fontSize else 14.sp
        val buttonMinHeight = if (isNarrow) 42.dp else 44.dp

        val maxButtonPx = with(density) {
            val capped = if (isExpanded) minOf(widthDp, 480.dp) else widthDp
            val reserved = (horizontalPad * 2) + if (icon != null) (iconSize + iconSpacer) else 0.dp
            (capped - reserved).coerceAtLeast(40.dp).roundToPx()
        }
        val resolution = rememberAdaptiveButtonTextResolution(
            text = text,
            shortText = shortText,
            availableWidthPx = maxButtonPx,
            baseFontSize = baseFont,
            textStyle = LocalTextStyle.current.copy(fontWeight = FontWeight.Bold),
            minFontSizeSp = 12f,
            preferredMaxLines = maxLines
        )

        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .widthIn(max = if (isExpanded) 480.dp else Dp.Unspecified)
                .fillMaxWidth()
                .heightIn(min = buttonMinHeight),
            shape = ButtonShape,
            border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.55f else 0.40f)),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.9f else 0.75f),
                contentColor = MaterialTheme.colorScheme.primary
            ),
            contentPadding = effectivePadding
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        painterResource(icon),
                        contentDescription = null,
                        modifier = Modifier.size(iconSize)
                    )
                    Spacer(Modifier.width(iconSpacer))
                }
                Text(
                    text = resolution.displayText,
                    fontWeight = FontWeight.Bold,
                    fontSize = resolution.fontSizeSp.sp,
                    lineHeight = (resolution.fontSizeSp + 2.5f).sp,
                    maxLines = resolution.maxLines,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Static Read-Only Info Banner:
 * Soft tonal container with NO border and NO elevation so it is unmistakably distinct from clickable buttons.
 */
@Composable
fun IrisInfoBanner(@DrawableRes icon: Int, title: String, text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        shape = CardShape
    ) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun IrisSectionLabel(text: String) {
    Text(
        text,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
fun IrisSettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(content = content)
    }
}

@Composable
fun IrisSettingsRow(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    destructive: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    val titleColor = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (destructive) {
            IrisIconBox(icon, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error)
        } else {
            IrisIconBox(icon)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = titleColor)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (trailing != null) trailing()
    }
}

@Composable
fun IrisRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 70.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
fun IrisChevron() {
    Icon(
        painterResource(R.drawable.ic_ms_chevron_right),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.outline,
        modifier = Modifier.size(22.dp)
    )
}

@Composable
fun IrisTrailingText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun IrisStatusDot(color: Color, size: Int = 10) {
    Box(modifier = Modifier.size(size.dp).background(color, RoundedCornerShape(50)))
}

@Composable
fun IrisTopBar(title: String, backLabel: String, onBack: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 10.dp)) {
                    Icon(painterResource(R.drawable.ic_ms_arrow_back), contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(backLabel, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    title,
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
fun IrisModeOption(
    @DrawableRes icon: Int,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = ButtonShape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                label,
                modifier = Modifier.weight(1f),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            if (selected) {
                Icon(
                    painterResource(R.drawable.ic_ms_check_circle_fill),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Applies the user's in-app font scale (100% / 115% / 130%) idempotently based on system
 * configuration fontScale. Wrap Dialog / ModalBottomSheet roots with this so separate Compose
 * windows (whose ProvideAndroidCompositionLocals resets LocalDensity) scale identically.
 */
@Composable
fun AppScaledDensity(content: @Composable () -> Unit) {
    val fontScaleStep by AppFontScaleManager.currentStep.collectAsState()
    val currentDensity = LocalDensity.current
    val systemFontScale = androidx.compose.ui.platform.LocalConfiguration.current.fontScale
    val scaledDensity = remember(currentDensity.density, systemFontScale, fontScaleStep) {
        androidx.compose.ui.unit.Density(
            density = currentDensity.density,
            fontScale = (systemFontScale * fontScaleStep.multiplier).coerceIn(0.85f, 1.85f)
        )
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides scaledDensity, content = content)
}

/**
 * Drop-in for [AlertDialog] that applies [AppScaledDensity] inside every dialog slot.
 * Compose's AlertDialog opens its own Android dialog window, whose composition locals reset
 * LocalDensity, so the user's in-app font scale (100% / 115% / 130%) would otherwise be lost.
 * Prefer this over calling [AlertDialog] directly.
 */
@Composable
fun ScaledAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    shape: Shape = AlertDialogDefaults.shape,
    containerColor: Color = AlertDialogDefaults.containerColor,
    iconContentColor: Color = AlertDialogDefaults.iconContentColor,
    titleContentColor: Color = AlertDialogDefaults.titleContentColor,
    textContentColor: Color = AlertDialogDefaults.textContentColor,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    properties: DialogProperties = DialogProperties()
) {
    val scaledDismissButton: (@Composable () -> Unit)? = if (dismissButton != null) {
        { AppScaledDensity(content = dismissButton) }
    } else null
    val scaledIcon: (@Composable () -> Unit)? = if (icon != null) {
        { AppScaledDensity(content = icon) }
    } else null
    val scaledTitle: (@Composable () -> Unit)? = if (title != null) {
        { AppScaledDensity(content = title) }
    } else null
    val scaledText: (@Composable () -> Unit)? = if (text != null) {
        { AppScaledDensity(content = text) }
    } else null

    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = { AppScaledDensity(content = confirmButton) },
        modifier = modifier,
        dismissButton = scaledDismissButton,
        icon = scaledIcon,
        title = scaledTitle,
        text = scaledText,
        shape = shape,
        containerColor = containerColor,
        iconContentColor = iconContentColor,
        titleContentColor = titleContentColor,
        textContentColor = textContentColor,
        tonalElevation = tonalElevation,
        properties = properties
    )
}
