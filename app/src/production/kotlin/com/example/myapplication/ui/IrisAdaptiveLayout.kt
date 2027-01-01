package com.example.myapplication.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.repository.UserPreferencesRepository
import com.example.myapplication.session.AppLocalization
import kotlinx.coroutines.launch

/**
 * Adaptive screen metrics across Galaxy Z Fold Cover (< 360dp), S-Series phones,
 * and Galaxy Z Fold Unfolded / Tablets (>= 600dp).
 *
 * Per DES-UI-ADAPTIVE-01:
 * - Unfolded devices keep a single-column layout centered at 520.dp to preserve
 *   consistent phone-like proportions with generous side margins.
 * - Bottom NavigationBar is used consistently across all form factors (including >= 600.dp).
 */
enum class IrisScreenSizeClass {
    NARROW,       // < 360dp (e.g., Galaxy Z Fold cover display, compact phones)
    STANDARD,     // 360dp .. 419dp (e.g., Galaxy S24 / S26 / S26+)
    LARGE_PHONE,  // 420dp .. 599dp (e.g., Galaxy S26 Ultra)
    EXPANDED      // >= 600dp (e.g., Galaxy Z Fold unfolded, Tablets)
}

data class IrisAdaptiveMetrics(
    val widthDp: Dp,
    val sizeClass: IrisScreenSizeClass
) {
    val horizontalPadding: Dp
        get() = when (sizeClass) {
            IrisScreenSizeClass.NARROW -> 14.dp
            IrisScreenSizeClass.STANDARD -> 18.dp
            IrisScreenSizeClass.LARGE_PHONE -> 20.dp
            IrisScreenSizeClass.EXPANDED -> 22.dp
        }

    val verticalPadding: Dp
        get() = when (sizeClass) {
            IrisScreenSizeClass.NARROW -> 14.dp
            IrisScreenSizeClass.STANDARD -> 18.dp
            IrisScreenSizeClass.LARGE_PHONE -> 20.dp
            IrisScreenSizeClass.EXPANDED -> 22.dp
        }

    val sectionSpacing: Dp
        get() = when (sizeClass) {
            IrisScreenSizeClass.NARROW -> 12.dp
            IrisScreenSizeClass.STANDARD -> 15.dp
            IrisScreenSizeClass.LARGE_PHONE -> 16.dp
            IrisScreenSizeClass.EXPANDED -> 18.dp
        }

    /** Bottom NavigationBar is enforced across all form factors for consistent tab placement. */
    val useNavigationRail: Boolean
        get() = false

    /** Single-column layout is enforced across all form factors for uniform look & feel. */
    val isTwoPane: Boolean
        get() = false

    val contentMaxWidth: Dp
        get() = 520.dp

    val rxGridColumns: Int
        get() = if (widthDp >= 500.dp) 2 else 1

    val iconGridColumns: Int
        get() = when {
            widthDp >= 720.dp -> 3
            widthDp >= 340.dp -> 2
            else -> 1
        }

    val cardGridColumns: Int
        get() = if (widthDp >= 600.dp) 2 else 1

    val maxButtonWidth: Dp
        get() = if (sizeClass == IrisScreenSizeClass.EXPANDED) 480.dp else Dp.Unspecified

    val scrollMoreFadeHeight: Dp
        get() = 52.dp

    val isNarrow: Boolean
        get() = sizeClass == IrisScreenSizeClass.NARROW

    val isExpanded: Boolean
        get() = sizeClass == IrisScreenSizeClass.EXPANDED
}

fun computeAdaptiveMetrics(widthDp: Dp): IrisAdaptiveMetrics {
    val sizeClass = when {
        widthDp < 360.dp -> IrisScreenSizeClass.NARROW
        widthDp < 420.dp -> IrisScreenSizeClass.STANDARD
        widthDp < 600.dp -> IrisScreenSizeClass.LARGE_PHONE
        else -> IrisScreenSizeClass.EXPANDED
    }
    return IrisAdaptiveMetrics(widthDp = widthDp, sizeClass = sizeClass)
}

@Composable
fun rememberScrollMoreLabel(): String {
    val selectedLang by UserPreferencesRepository.selectedLanguage.collectAsState()
    return remember(selectedLang) { AppLocalization.get(selectedLang, "scroll_more_hint") }
}

/**
 * Shared scroll affordance: bottom gradient fade + clickable "▼ More" pill
 * shown only while [scrollState] can still scroll forward.
 */
@Composable
fun BoxScope.IrisScrollMoreOverlay(
    scrollState: ScrollState,
    viewportHeightPx: Int,
    modifier: Modifier = Modifier,
    moreLabel: String = rememberScrollMoreLabel(),
    fadeColor: Color = MaterialTheme.colorScheme.background,
    bottomPadding: Dp = 12.dp,
    fadeHeight: Dp = 52.dp
) {
    val canScrollMore by remember(scrollState) {
        derivedStateOf { scrollState.maxValue > 0 && scrollState.value < scrollState.maxValue - 8 }
    }
    val scope = rememberCoroutineScope()

    AnimatedVisibility(
        visible = canScrollMore,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(fadeHeight + bottomPadding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, fadeColor.copy(alpha = 0.94f))
                    )
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            ScrollMorePill(
                label = moreLabel,
                modifier = Modifier.padding(bottom = bottomPadding),
                onClick = {
                    val delta = (viewportHeightPx * 0.65f).coerceAtLeast(240f)
                    scope.launch { scrollState.animateScrollBy(delta) }
                }
            )
        }
    }
}

/**
 * LazyColumn variant of [IrisScrollMoreOverlay] for chat / list screens.
 */
@Composable
fun BoxScope.IrisScrollMoreOverlay(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    moreLabel: String = rememberScrollMoreLabel(),
    fadeColor: Color = MaterialTheme.colorScheme.surface,
    bottomPadding: Dp = 8.dp,
    fadeHeight: Dp = 44.dp
) {
    val canScrollMore by remember(listState) {
        derivedStateOf { listState.canScrollForward }
    }
    val scope = rememberCoroutineScope()

    AnimatedVisibility(
        visible = canScrollMore,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(fadeHeight + bottomPadding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, fadeColor.copy(alpha = 0.92f))
                    )
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            ScrollMorePill(
                label = moreLabel,
                modifier = Modifier.padding(bottom = bottomPadding),
                onClick = {
                    val total = listState.layoutInfo.totalItemsCount
                    if (total > 0) {
                        val target = (listState.firstVisibleItemIndex + 2).coerceAtMost(total - 1)
                        scope.launch { listState.animateScrollToItem(target) }
                    }
                }
            )
        }
    }
}

@Composable
private fun ScrollMorePill(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        tonalElevation = 4.dp,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

/**
 * Convenience wrapper for dialogs/sheets/screens using a custom verticalScroll [scrollState].
 */
@Composable
fun IrisScrollMoreBox(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    fadeColor: Color = MaterialTheme.colorScheme.surface,
    bottomPadding: Dp = 8.dp,
    fadeHeight: Dp = 46.dp,
    contentAlignment: Alignment = Alignment.TopCenter,
    content: @Composable BoxScope.() -> Unit
) {
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    Box(
        modifier = modifier.onSizeChanged { viewportHeightPx = it.height },
        contentAlignment = contentAlignment
    ) {
        content()
        IrisScrollMoreOverlay(
            scrollState = scrollState,
            viewportHeightPx = viewportHeightPx,
            fadeColor = fadeColor,
            bottomPadding = bottomPadding,
            fadeHeight = fadeHeight
        )
    }
}

@Composable
fun IrisAdaptiveScrollContainer(
    modifier: Modifier = Modifier,
    maxContentWidth: Dp? = null,
    bottomExtraPadding: Dp = 88.dp,
    showScrollMoreAffordance: Boolean = true,
    inlineScrollMoreAffordance: Boolean = false,
    fadeColor: Color = MaterialTheme.colorScheme.background,
    content: @Composable ColumnScope.(IrisAdaptiveMetrics) -> Unit
) {
    val scrollState = rememberScrollState()
    val inlineScope = rememberCoroutineScope()
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    val canScrollInline by remember(scrollState) {
        derivedStateOf { scrollState.maxValue > 0 && scrollState.value < scrollState.maxValue - 8 }
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { viewportHeightPx = it.height },
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = computeAdaptiveMetrics(maxWidth)
        val cappedWidth = maxContentWidth ?: metrics.contentMaxWidth
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = cappedWidth)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(
                        start = metrics.horizontalPadding,
                        end = metrics.horizontalPadding,
                        top = metrics.verticalPadding,
                        bottom = metrics.verticalPadding + bottomExtraPadding
                    ),
                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
            ) {
                content(metrics)
                if (inlineScrollMoreAffordance) {
                    // Inline "더 보기" pill rendered below the content instead of floating over the last card.
                    AnimatedVisibility(
                        visible = canScrollInline,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        ScrollMorePill(
                            label = rememberScrollMoreLabel(),
                            onClick = {
                                val delta = (viewportHeightPx * 0.65f).coerceAtLeast(240f)
                                inlineScope.launch { scrollState.animateScrollBy(delta) }
                            }
                        )
                    }
                }
            }

            if (showScrollMoreAffordance && !inlineScrollMoreAffordance) {
                IrisScrollMoreOverlay(
                    scrollState = scrollState,
                    viewportHeightPx = viewportHeightPx,
                    fadeColor = fadeColor,
                    fadeHeight = metrics.scrollMoreFadeHeight
                )
            }
        }
    }
}
