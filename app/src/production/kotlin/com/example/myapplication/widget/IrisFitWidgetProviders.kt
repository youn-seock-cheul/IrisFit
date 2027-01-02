package com.example.myapplication.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Bundle
import android.widget.RemoteViews
import com.example.myapplication.MainActivity
import com.example.myapplication.R
import com.example.myapplication.data.LanguageManager
import com.example.myapplication.session.AppLocalization
import com.example.myapplication.session.EyeBatteryCalculator
import com.example.myapplication.session.EyeBatterySnapshotStore
import com.example.myapplication.session.EyeBatteryStats
import com.example.myapplication.session.EyeFatigueStatus
import com.example.myapplication.session.FileCompletionStorage
import java.time.LocalDate
import kotlin.math.roundToInt

open class BitmapWidgetProvider(private val layoutResId: Int, private val widgetIndex: Int) : AppWidgetProvider() {

    companion object {
        /** Refresh the first (today summary) widget after app data changes. */
        fun updateWidget1(context: Context) {
            updateProvider(context, IrisFitWidget1Provider::class.java) { IrisFitWidget1Provider() }
        }

        /** Refresh the only retained home-screen widget (Widget 1). */
        fun updateAll(context: Context) = updateWidget1(context)

        private fun <T : BitmapWidgetProvider> updateProvider(
            context: Context,
            providerClass: Class<T>,
            factory: () -> T
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, providerClass))
            val provider = factory()
            ids.forEach { id -> provider.updateSingleWidget(context, manager, id) }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle?) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateSingleWidget(context, appWidgetManager, appWidgetId)
    }

    internal fun updateSingleWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        try {
            val targetScreen = if (widgetIndex == 3) "gym" else "home"
            val intent = Intent(context, MainActivity::class.java).apply {
                putExtra("target_screen", targetScreen)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context, widgetIndex, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val views = RemoteViews(context.packageName, layoutResId)
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            val recordsResult = try {
                Pair(FileCompletionStorage.repository(context).records(), true)
            } catch (_: Exception) {
                Pair(emptyList(), false)
            }
            val records = recordsResult.first
            val recordsSuccess = recordsResult.second

            val today = LocalDate.now().toString()
            val rests = records.count { it.completedLocalDate == today && it.routineId == "screen_rest" }
            val miniGames = records.count { it.completedLocalDate == today && (it.routineId == "eye_gym" || it.routineId == "smooth_pursuit") }

            val snapshot = EyeBatterySnapshotStore.readToday(context)
            val stats = if (snapshot == null) EyeBatteryCalculator.calculateBattery(
                screenTimeMinutes = 0,
                restCount = rests,
                miniGameCount = miniGames,
                screenTimeMeasured = false
            ) else EyeBatteryStats(
                screenTimeMinutes = snapshot.screenTimeMinutes,
                screenTimeMeasured = true,
                restCount = rests,
                miniGameCount = miniGames,
                eyeHealthScore = snapshot.score,
                fatigueStatus = EyeFatigueStatus.fromScore(snapshot.score)
            )
            val selectedLang = LanguageManager.effectiveLanguage(context)
            val effectiveLang = AppLocalization.resolveEffectiveLang(selectedLang)

            val bitmap = renderMasterpieceWidgetBitmap(context, widgetIndex, stats.eyeHealthScore, rests, miniGames, effectiveLang, recordsSuccess)
            views.setImageViewBitmap(R.id.widget_image, bitmap)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun renderMasterpieceWidgetBitmap(
        context: Context,
        index: Int,
        score: Int,
        rests: Int,
        games: Int,
        lang: String,
        recordsSuccess: Boolean = true
    ): Bitmap {
        val logicalWidth = 560f
        val logicalHeight = 220f
        // Render up to 2x so the vector status icon and text stay crisp on high-density launchers.
        val renderScale = context.resources.displayMetrics.density.coerceIn(1f, 2f)
        val bitmapWidth = (logicalWidth * renderScale).roundToInt()
        val bitmapHeight = (logicalHeight * renderScale).roundToInt()
        val bitmap = Bitmap.createBitmap(bitmapWidth, bitmapHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(renderScale, renderScale)
        val paint = Paint().apply { isAntiAlias = true }

        val fatigue = EyeFatigueStatus.fromScore(score)
        val visual = WidgetStatusVisuals.forStatus(fatigue)

        val cardRect = RectF(0f, 0f, logicalWidth, logicalHeight)
        val cardPath = android.graphics.Path().apply {
            addRoundRect(cardRect, 36f, 36f, android.graphics.Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(cardPath)

        // Vibrant 2-stop gradient matching battery status
        paint.shader = android.graphics.LinearGradient(
            0f, 0f, logicalWidth, logicalHeight,
            Color.parseColor(visual.topColor),
            Color.parseColor(visual.bottomColor),
            android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawRect(cardRect, paint)
        paint.shader = null

        // Subtle luminous glow behind Lumi on the right
        paint.shader = android.graphics.RadialGradient(
            logicalWidth * 0.78f, logicalHeight * 0.68f, 145f,
            Color.argb(65, 255, 255, 255),
            Color.TRANSPARENT,
            android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawCircle(logicalWidth * 0.78f, logicalHeight * 0.68f, 145f, paint)
        paint.shader = null

        // Left side: Brand + Big Score + 1-line playful headline
        paint.textAlign = Paint.Align.LEFT
        paint.color = Color.argb(190, 255, 255, 255)
        paint.textSize = 20f
        paint.typeface = Typeface.DEFAULT_BOLD
        val careSuffix = if (recordsSuccess) " · ${rests}휴식 ${games}훈련" else ""
        canvas.drawText("IrisFit$careSuffix", 28f, 42f, paint)

        // Score row: draw the white VectorDrawable status icon instead of an OS emoji glyph.
        val scoreBaselineY = 112f
        val scoreStr = if (score < 0) AppLocalization.get(lang, "not_measured") else "${score}%"
        val iconSize = if (score < 0) 36f else 44f
        val iconGap = 10f
        val scoreX = 28f + iconSize + iconGap
        val baseScoreSize = if (score < 0) 34f else 52f
        paint.color = Color.WHITE
        paint.textSize = baseScoreSize
        paint.typeface = Typeface.DEFAULT_BOLD
        // Long "not measured" translations must never run under Lumi.
        val maxScoreWidth = logicalWidth * 0.56f - 12f - scoreX
        var scoreSize = baseScoreSize
        while (scoreSize > 20f && paint.measureText(scoreStr) > maxScoreWidth) {
            scoreSize -= 1f
            paint.textSize = scoreSize
        }

        val statusIcon = runCatching { context.getDrawable(visual.iconResId) }.getOrNull()
        if (statusIcon != null) {
            // Center the icon on the cap height of the score text.
            val iconCenterY = scoreBaselineY - scoreSize * 0.36f
            val iconTop = iconCenterY - iconSize / 2f
            statusIcon.setBounds(
                28f.roundToInt(),
                iconTop.roundToInt(),
                (28f + iconSize).roundToInt(),
                (iconTop + iconSize).roundToInt()
            )
            statusIcon.setTint(Color.WHITE)
            statusIcon.draw(canvas)
        }
        canvas.drawText(scoreStr, scoreX, scoreBaselineY, paint)

        paint.textSize = 22f
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.color = Color.argb(242, 255, 255, 255)
        val headline = AppLocalization.get(lang, visual.headlineKey)
        canvas.drawText(headline, 28f, 166f, paint)

        // Right side: Peeking 3D Lumi mascot anchored at bottom-right
        val lumiBitmap = runCatching {
            android.graphics.BitmapFactory.decodeResource(context.resources, visual.moodResId)
        }.getOrNull()
        if (lumiBitmap != null) {
            val targetH = 192f
            val targetW = targetH * (lumiBitmap.width.toFloat() / lumiBitmap.height.coerceAtLeast(1).toFloat())
            val rightMargin = 16f
            val left = (logicalWidth - targetW - rightMargin).coerceAtLeast(logicalWidth * 0.56f)
            val top = logicalHeight - targetH
            val dstRect = RectF(left, top, left + targetW, logicalHeight)
            canvas.drawBitmap(lumiBitmap, null, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
            lumiBitmap.recycle()
        }

        canvas.restore()
        return bitmap
    }
}

class IrisFitWidget1Provider : BitmapWidgetProvider(R.layout.iris_fit_widget_1, 1)
