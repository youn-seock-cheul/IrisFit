package com.example.myapplication.widget

import com.example.myapplication.R
import com.example.myapplication.session.EyeFatigueStatus

/**
 * Visual style for one eye-battery state on the home-screen widget.
 *
 * [iconResId] is a 24dp Android VectorDrawable (`ic_widget_status_*`) drawn as crisp white
 * geometry instead of an OS emoji glyph, so the widget looks the same on every launcher and
 * never shows a bright yellow system emoji on the green/blue/amber/red/slate card.
 */
internal data class WidgetStatusVisual(
    val topColor: String,
    val bottomColor: String,
    val moodResId: Int,
    val iconResId: Int,
    val headlineKey: String
)

internal object WidgetStatusVisuals {
    fun forStatus(status: EyeFatigueStatus): WidgetStatusVisual = when (status) {
        EyeFatigueStatus.OPTIMAL -> WidgetStatusVisual(
            topColor = "#059669",
            bottomColor = "#34D399",
            moodResId = R.drawable.lumi_mood_1_optimal,
            iconResId = R.drawable.ic_widget_status_optimal,
            headlineKey = "widget_lumi_optimal"
        )
        EyeFatigueStatus.CAUTION -> WidgetStatusVisual(
            topColor = "#0284C7",
            bottomColor = "#38BDF8",
            moodResId = R.drawable.lumi_mood_2_caution,
            iconResId = R.drawable.ic_widget_status_caution,
            headlineKey = "widget_lumi_caution"
        )
        EyeFatigueStatus.WARNING -> WidgetStatusVisual(
            topColor = "#D97706",
            bottomColor = "#FBBF24",
            moodResId = R.drawable.lumi_mood_3_warning,
            iconResId = R.drawable.ic_widget_status_warning,
            headlineKey = "widget_lumi_warning"
        )
        EyeFatigueStatus.DANGER -> WidgetStatusVisual(
            topColor = "#DC2626",
            bottomColor = "#F87171",
            moodResId = R.drawable.lumi_mood_4_danger,
            iconResId = R.drawable.ic_widget_status_danger,
            headlineKey = "widget_lumi_danger"
        )
        EyeFatigueStatus.UNMEASURED -> WidgetStatusVisual(
            topColor = "#334155",
            bottomColor = "#64748B",
            moodResId = R.drawable.lumi_mood_2_caution,
            iconResId = R.drawable.ic_widget_status_unmeasured,
            headlineKey = "widget_lumi_unmeasured"
        )
    }
}
