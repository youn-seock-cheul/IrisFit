package com.example.myapplication.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppFontScaleStep(
    val index: Int,
    val multiplier: Float,
    val percentLabel: String,
    val labelKey: String
) {
    NORMAL(0, 1.00f, "100%", "font_scale_normal"),
    LARGE(1, 1.15f, "115%", "font_scale_large"),
    EXTRA_LARGE(2, 1.30f, "130%", "font_scale_extra_large");

    companion object {
        fun fromIndex(index: Int): AppFontScaleStep =
            entries.firstOrNull { it.index == index } ?: NORMAL
    }
}

/**
 * App-Wide Instant Font Scale Controller (보통 100% · 크게 115% · 아주 크게 130%).
 * Shared cleanly by top-right 1-tap Aa/가 chips across all 5 tabs and Lumi AI Chat commands.
 */
object AppFontScaleManager {
    private const val PREF_NAME = "eye_exercise_prefs"
    private const val KEY_FONT_SCALE_STEP = "app_font_scale_step"

    private val _currentStep = MutableStateFlow(AppFontScaleStep.NORMAL)
    val currentStep: StateFlow<AppFontScaleStep> = _currentStep.asStateFlow()

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getInt(KEY_FONT_SCALE_STEP, 0)
        _currentStep.value = AppFontScaleStep.fromIndex(saved)
    }

    fun setStep(context: Context, step: AppFontScaleStep): AppFontScaleStep {
        _currentStep.value = step
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_FONT_SCALE_STEP, step.index)
            .apply()
        return step
    }

    fun cycleNext(context: Context): AppFontScaleStep {
        val nextIdx = (_currentStep.value.index + 1) % AppFontScaleStep.entries.size
        return setStep(context, AppFontScaleStep.fromIndex(nextIdx))
    }

    fun stepUp(context: Context): Pair<AppFontScaleStep, Boolean> {
        val cur = _currentStep.value
        val next = AppFontScaleStep.fromIndex((cur.index + 1).coerceAtMost(AppFontScaleStep.EXTRA_LARGE.index))
        setStep(context, next)
        return next to (next != cur)
    }

    fun stepDown(context: Context): Pair<AppFontScaleStep, Boolean> {
        val cur = _currentStep.value
        val next = AppFontScaleStep.fromIndex((cur.index - 1).coerceAtLeast(AppFontScaleStep.NORMAL.index))
        setStep(context, next)
        return next to (next != cur)
    }

    fun reset(context: Context) {
        setStep(context, AppFontScaleStep.NORMAL)
    }
}
