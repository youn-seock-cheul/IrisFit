package com.example.myapplication.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Adaptive screen metrics across Galaxy S26 / S26+ / S26 Ultra / Z Fold Cover & Unfolded / Tablets.
 */
enum class IrisScreenSizeClass {
    NARROW,       // < 360dp (e.g., Galaxy Z Fold cover display, compact phones)
    STANDARD,     // 360dp .. 419dp (e.g., Galaxy S26 / S26+)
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

    val useNavigationRail: Boolean
        get() = widthDp >= 600.dp

    // Only split into 2 side-by-side panes when post-rail content width is >= 760dp (Fold landscape / Tablet >= 840dp window),
    // guaranteeing each pane has >= 350dp width and preventing squished cards on Galaxy Z Fold unfolded portrait (~590dp post-rail).
    val isTwoPane: Boolean
        get() = widthDp >= 760.dp

    val contentMaxWidth: Dp
        get() = if (isTwoPane) 1040.dp else 640.dp

    val rxGridColumns: Int
        get() = if (widthDp >= 500.dp) 2 else 1

    val iconGridColumns: Int
        get() = when {
            widthDp >= 720.dp -> 3
            widthDp >= 340.dp -> 2
            else -> 1
        }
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
fun IrisAdaptiveScrollContainer(
    modifier: Modifier = Modifier,
    maxContentWidth: Dp? = null,
    bottomExtraPadding: Dp = 88.dp,
    content: @Composable ColumnScope.(IrisAdaptiveMetrics) -> Unit
) {
    val scrollState = rememberScrollState()
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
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
                    .fillMaxWidth()
                    .widthIn(max = cappedWidth)
                    .verticalScroll(scrollState)
                    .padding(
                        start = metrics.horizontalPadding,
                        end = metrics.horizontalPadding,
                        top = metrics.verticalPadding,
                        bottom = metrics.verticalPadding + bottomExtraPadding
                    ),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(metrics.sectionSpacing)
            ) {
                content(metrics)
            }
        }
    }
}
