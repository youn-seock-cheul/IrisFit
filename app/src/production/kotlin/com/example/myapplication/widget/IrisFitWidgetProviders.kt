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
        val width = 800
        val height = if (index in listOf(1, 2, 3, 4)) 380 else 180
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply { isAntiAlias = true }

        val fatigue = EyeFatigueStatus.fromScore(score)
        val (topHex, bottomHex, moodResId, emoji, headlineKey) = when (fatigue) {
            EyeFatigueStatus.OPTIMAL -> listOf("#059669", "#34D399", R.drawable.lumi_mood_1_optimal, "✨", "widget_lumi_optimal")
            EyeFatigueStatus.CAUTION -> listOf("#0284C7", "#38BDF8", R.drawable.lumi_mood_2_caution, "👀", "widget_lumi_caution")
            EyeFatigueStatus.WARNING -> listOf("#D97706", "#FBBF24", R.drawable.lumi_mood_3_warning, "😪", "widget_lumi_warning")
            EyeFatigueStatus.DANGER -> listOf("#DC2626", "#F87171", R.drawable.lumi_mood_4_danger, "🔥", "widget_lumi_danger")
            EyeFatigueStatus.UNMEASURED -> listOf("#334155", "#64748B", R.drawable.lumi_mood_2_caution, "🔋", "widget_lumi_unmeasured")
        }

        val cardRect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val cardPath = android.graphics.Path().apply {
            addRoundRect(cardRect, 48f, 48f, android.graphics.Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(cardPath)

        // Vibrant 2-stop vertical gradient matching battery status
        paint.shader = android.graphics.LinearGradient(
            0f, 0f, width.toFloat() * 0.35f, height.toFloat(),
            Color.parseColor(topHex as String),
            Color.parseColor(bottomHex as String),
            android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawRect(cardRect, paint)
        paint.shader = null

        // Subtle luminous glow behind Lumi
        paint.shader = android.graphics.RadialGradient(
            width / 2f, height * 0.78f, 220f,
            Color.argb(65, 255, 255, 255),
            Color.TRANSPARENT,
            android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawCircle(width / 2f, height * 0.78f, 220f, paint)
        paint.shader = null

        // Top row: subtle brand pill (left) + today's rest/training pill (right)
        paint.color = Color.argb(180, 255, 255, 255)
        paint.textSize = 22f
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("IrisFit", 36f, 48f, paint)

        if (recordsSuccess) {
            paint.textAlign = Paint.Align.RIGHT
            paint.typeface = Typeface.DEFAULT
            paint.color = Color.argb(210, 255, 255, 255)
            val careText = "${AppLocalization.get(lang, "widget_rest_done")} $rests · ${AppLocalization.get(lang, "widget_training_done")} $games"
            canvas.drawText(careText, width - 36f, 48f, paint)
        }

        // Center Score + Emoji
        val scoreStr = if (score < 0) AppLocalization.get(lang, "not_measured") else "${score}%"
        paint.textAlign = Paint.Align.CENTER
        paint.color = Color.WHITE
        paint.textSize = if (score < 0) 40f else 56f
        paint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("$emoji $scoreStr", width / 2f, 106f, paint)

        // Playful 1-line headline
        paint.textSize = 26f
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.color = Color.argb(242, 255, 255, 255)
        canvas.drawText(AppLocalization.get(lang, headlineKey as String), width / 2f, 148f, paint)

        // Peeking 3D Lumi mascot anchored at bottom center
        val lumiBitmap = runCatching {
            android.graphics.BitmapFactory.decodeResource(context.resources, moodResId as Int)
        }.getOrNull()
        if (lumiBitmap != null) {
            val targetH = 222f
            val targetW = targetH * (lumiBitmap.width.toFloat() / lumiBitmap.height.coerceAtLeast(1).toFloat())
            val left = (width - targetW) / 2f
            val top = height - targetH
            val dstRect = RectF(left, top, left + targetW, height.toFloat())
            canvas.drawBitmap(lumiBitmap, null, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
            lumiBitmap.recycle()
        }

        canvas.restore()
        return bitmap
    }
}

class IrisFitWidget1Provider : BitmapWidgetProvider(R.layout.iris_fit_widget_1, 1)
