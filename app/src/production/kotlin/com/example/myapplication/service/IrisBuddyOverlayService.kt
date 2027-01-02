package com.example.myapplication.service

import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.ServiceInfo
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Build
import android.os.CountDownTimer
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.myapplication.MainActivity
import com.example.myapplication.R
import com.example.myapplication.data.GlobalCheerManager
import com.example.myapplication.data.LanguageManager
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.data.ScreenTimeManager
import com.example.myapplication.data.repository.EyeBatteryRepository
import com.example.myapplication.session.AppLocalization
import com.example.myapplication.session.CompletionRecord
import com.example.myapplication.session.EyeFatigueStatus
import com.example.myapplication.session.FileCompletionStorage
import com.example.myapplication.ui.buildLumiCheerRequestBody
import com.example.myapplication.ui.buildLumiSnowflakeCardBody
import java.net.URLEncoder
import java.time.LocalDate
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Dust Lumi Outing Companion Service (먼지 루미 외출 모드 v3.0)
 * - Strictly opt-in (user turns ON via Lumi Studio, Settings, or Quick Settings Tile).
 * - Displays an unobtrusive 28dp translucent dust/firefly Lumi orb near the screen edge
 *   while watching video, reading, or gaming apps (YouTube, Netflix, Webtoon, Kindle, etc.).
 * - Auto-hides inside IrisFit itself, banking/payment apps, camera, and when the screen is off.
 * - Tapping the dust orb expands Lumi's cute 3D-clay face mini-card with an in-place 20s
 *   eye-relaxation ring (no need to leave the current app!), full gym jump, or 1h snooze.
 */
class IrisBuddyOverlayService : Service() {

    companion object {
        const val ACTION_START = "com.irisfit.action.LUMI_OUTING_START"
        const val ACTION_STOP = "com.irisfit.action.LUMI_OUTING_STOP"
        private const val CHANNEL_ID = "irisfit_lumi_outing_channel"
        private const val NOTIF_ID = 3042
        private const val POLL_INTERVAL_MS = 2500L
        private const val SNOOZE_MS = 60L * 60L * 1000L

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val VIDEO_READING_PACKAGES = setOf(
            "com.google.android.youtube",
            "com.google.android.apps.youtube.kids",
            "com.netflix.mediaclient",
            "com.disney.disneyplus",
            "com.amazon.avod.thirdpartyclient",
            "com.nhn.android.webtoon",
            "com.naver.webtoon",
            "com.kakao.page",
            "com.kakao.webtoon",
            "com.amazon.kindle",
            "com.ridi.books",
            "com.millie.millie",
            "com.instagram.android",
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill",
            "tv.twitch.android.app",
            "com.chzzk.android",
            "kr.co.nowcom.mobile.afreeca",
            "com.android.chrome",
            "com.sec.android.app.sbrowser",
            "com.nhn.android.search"
        )

        private val SENSITIVE_EXCLUSIONS = listOf(
            "bank", "pay", "card", "wallet", "kakaopay", "toss", "samsungpay",
            "camera", "dialer", "incallui", "launcher", "trebuchet", "systemui", "settings"
        )

        fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

        fun openOverlayPermissionSettings(context: Context) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }

        fun start(context: Context): Boolean {
            if (!com.example.myapplication.data.RemoteAppConfigManager.config.value.enableOutingMode) return false
            if (!canDrawOverlays(context)) return false
            val prefs = PreferencesManager(context)
            prefs.isLumiOutingEnabled = true
            prefs.lastBuddyDismissTimeEpoch = 0L // Explicit user start clears any prior snooze
            val intent = Intent(context, IrisBuddyOverlayService::class.java).setAction(ACTION_START)
            ContextCompat.startForegroundService(context, intent)
            return true
        }

        fun stop(context: Context) {
            PreferencesManager(context).isLumiOutingEnabled = false
            val intent = Intent(context, IrisBuddyOverlayService::class.java).setAction(ACTION_STOP)
            runCatching { context.stopService(intent) }
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var dustView: LumiDustOrbView? = null
    private var dustParams: WindowManager.LayoutParams? = null
    private var panelView: View? = null
    private var panelParams: WindowManager.LayoutParams? = null

    private var screenInteractive = true
    private var miniTimer: CountDownTimer? = null
    private var lastKnownForegroundPkg: String? = null
    private var isVisibleNow = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenInteractive = false
                    mainHandler.removeCallbacks(pollRunnable)
                    hideAllOverlays()
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    screenInteractive = true
                    scheduleNextPoll(400L)
                }
            }
        }
    }

    private val pollRunnable = object : Runnable {
        override fun run() {
            if (!screenInteractive) return
            evaluateVisibility()
            scheduleNextPoll(POLL_INTERVAL_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as? WindowManager
        _isRunning.value = true

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP || !canDrawOverlays(this)) {
            PreferencesManager(this).isLumiOutingEnabled = false
            stopSelf()
            return START_NOT_STICKY
        }

        startAsSpecialUseForeground()
        evaluateVisibility()
        scheduleNextPoll(POLL_INTERVAL_MS)
        return START_STICKY
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(pollRunnable)
        miniTimer?.cancel()
        miniTimer = null
        hideAllOverlays()
        runCatching { unregisterReceiver(screenReceiver) }
        _isRunning.value = false
        super.onDestroy()
    }

    private fun tr(key: String): String {
        val lang = AppLocalization.resolveEffectiveLang(LanguageManager.effectiveLanguage(this))
        return AppLocalization.get(lang, key)
    }

    private fun startAsSpecialUseForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            tr("lumi_outing_notif_channel"),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            setShowBadge(false)
            description = tr("lumi_outing_notif_body")
        }
        nm.createNotificationChannel(channel)

        val openAppIntent = PendingIntent.getActivity(
            this,
            3041,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            3042,
            Intent(this, IrisBuddyOverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_irisfit)
            .setContentTitle(tr("lumi_outing_notif_title"))
            .setContentText(tr("lumi_outing_notif_body"))
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openAppIntent)
            .addAction(0, tr("lumi_outing_stop_btn"), stopIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun scheduleNextPoll(delayMs: Long) {
        mainHandler.removeCallbacks(pollRunnable)
        mainHandler.postDelayed(pollRunnable, delayMs)
    }

    private fun evaluateVisibility() {
        if (!canDrawOverlays(this)) {
            stopSelf()
            return
        }
        val prefs = PreferencesManager(this)
        if (!prefs.isLumiOutingEnabled) {
            stopSelf()
            return
        }

        // Respect 1-hour user snooze
        val snoozedAt = prefs.lastBuddyDismissTimeEpoch
        if (snoozedAt > 0L && (System.currentTimeMillis() - snoozedAt) < SNOOZE_MS) {
            hideAllOverlays()
            return
        }

        val shouldShow = shouldShowForCurrentApp(prefs.isOutingVideoReadingOnly)
        if (shouldShow) {
            if (!isVisibleNow && panelView == null) {
                showDustOrb()
            }
        } else {
            // Keep panel open if user is actively doing the 20s mini break; otherwise hide cleanly
            if (miniTimer == null) {
                hideAllOverlays()
            }
        }
    }

    private fun shouldShowForCurrentApp(videoReadingOnly: Boolean): Boolean {
        if (!ScreenTimeManager.hasUsageStatsPermission(this)) {
            // Graceful fallback when Usage Access isn't granted yet so users can still use Dust Lumi manually
            return true
        }
        val fgPkg = detectForegroundPackage() ?: lastKnownForegroundPkg
        if (fgPkg.isNullOrBlank()) {
            return !videoReadingOnly
        }
        lastKnownForegroundPkg = fgPkg

        // Always hide inside IrisFit itself or sensitive apps (banking, camera, launcher, settings)
        if (fgPkg == packageName) return false
        val lower = fgPkg.lowercase()
        if (SENSITIVE_EXCLUSIONS.any { lower.contains(it) }) return false

        if (!videoReadingOnly) return true
        if (fgPkg in VIDEO_READING_PACKAGES) return true

        return runCatching {
            val info = packageManager.getApplicationInfo(fgPkg, 0)
            info.category == ApplicationInfo.CATEGORY_VIDEO ||
                info.category == ApplicationInfo.CATEGORY_GAME ||
                info.category == ApplicationInfo.CATEGORY_NEWS
        }.getOrDefault(false)
    }

    private fun detectForegroundPackage(): String? {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val end = System.currentTimeMillis()
        val start = end - 12_000L
        var latestPkg: String? = null
        var latestTs = 0L
        runCatching {
            val events = usm.queryEvents(start, end)
            val ev = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(ev)
                if (ev.eventType == UsageEvents.Event.ACTIVITY_RESUMED && ev.timeStamp >= latestTs) {
                    latestTs = ev.timeStamp
                    latestPkg = ev.packageName
                }
            }
        }
        return latestPkg
    }

    private fun dp(value: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics).toInt()

    private fun showDustOrb() {
        if (dustView != null) return
        val wm = windowManager ?: return
        val orbSize = dp(34f)
        val metrics = resources.displayMetrics

        val params = WindowManager.LayoutParams(
            orbSize,
            orbSize,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = metrics.widthPixels - orbSize - dp(8f)
            y = (metrics.heightPixels * 0.36f).toInt()
        }

        val orb = LumiDustOrbView(this).apply {
            alpha = 0.46f
        }
        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        orb.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    orb.alpha = 0.94f
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > dp(6f) || abs(dy) > dp(6f)) moved = true
                    params.x = (startX + dx).coerceIn(0, metrics.widthPixels - orbSize)
                    params.y = (startY + dy).coerceIn(dp(48f), metrics.heightPixels - orbSize - dp(64f))
                    runCatching { wm.updateViewLayout(orb, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    orb.animate().alpha(0.46f).setDuration(300L).start()
                    if (!moved) {
                        expandLumiFacePanel(params.y)
                    } else {
                        // Snap neatly to nearest left/right screen edge so video center stays 100% clear
                        val targetX = if (params.x + orbSize / 2 < metrics.widthPixels / 2) {
                            dp(6f)
                        } else {
                            metrics.widthPixels - orbSize - dp(6f)
                        }
                        params.x = targetX
                        runCatching { wm.updateViewLayout(orb, params) }
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    orb.animate().alpha(0.46f).setDuration(300L).start()
                    true
                }
                else -> false
            }
        }

        runCatching {
            wm.addView(orb, params)
            dustView = orb
            dustParams = params
            isVisibleNow = true
        }
    }

    private fun expandLumiFacePanel(anchorY: Int) {
        removeDustOrb()
        removePanel()
        val wm = windowManager ?: return
        val metrics = resources.displayMetrics
        val cardWidth = min(metrics.widthPixels - dp(32f), dp(276f))

        val params = WindowManager.LayoutParams(
            cardWidth,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = anchorY.coerceIn(dp(64f), (metrics.heightPixels * 0.48f).toInt())
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14f), dp(12f), dp(14f), dp(6f))
            background = GradientDrawable().apply {
                cornerRadius = dp(22f).toFloat()
                setColor(Color.parseColor("#F0151C28"))
                setStroke(dp(1.2f), Color.parseColor("#6610B981"))
            }
            elevation = dp(10f).toFloat()
        }

        // Top Row: User's Profile Character Avatar + Title + Collapse "×"
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val zodiacId = PreferencesManager(this).selectedProfileZodiacId
        val isMoodSticker = zodiacId in 101..104
        val avatarResId = getProfileAvatarDrawableRes(zodiacId)
        val avatarIv = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(48f), dp(48f))
            setImageResource(avatarResId)
            scaleType = if (isMoodSticker) ImageView.ScaleType.FIT_CENTER else ImageView.ScaleType.CENTER_CROP
            if (isMoodSticker) {
                setPadding(dp(3f), dp(3f), dp(3f), dp(3f))
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#2610B981"))
                setStroke(dp(1.5f), Color.parseColor("#10B981"))
            }
            clipToOutline = true
        }
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(10f)
            }
        }
        val titleTv = TextView(this).apply {
            text = tr("lumi_outing_panel_title")
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTypeface(null, Typeface.BOLD)
        }
        val subTv = TextView(this).apply {
            text = tr("lumi_outing_panel_sub")
            setTextColor(Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
        }
        titleCol.addView(titleTv)
        titleCol.addView(subTv)

        val closeTv = TextView(this).apply {
            text = "✕"
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setPadding(dp(10f), dp(6f), dp(6f), dp(6f))
            setOnClickListener {
                miniTimer?.cancel()
                miniTimer = null
                removePanel()
                showDustOrb()
            }
        }
        headerRow.addView(avatarIv)
        headerRow.addView(titleCol)
        headerRow.addView(closeTv)
        container.addView(headerRow)

        // In-place 20s Mini Eye-Relaxation Countdown Banner (hidden until tapped)
        val miniCueTv = TextView(this).apply {
            visibility = View.GONE
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#6EE7B7"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(10f), dp(12f), dp(10f), dp(12f))
            background = GradientDrawable().apply {
                cornerRadius = dp(14f).toFloat()
                setColor(Color.parseColor("#2610B981"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10f) }
        }
        container.addView(miniCueTv)

        // Hero CTA: the ONLY filled button — 20s Mini Eye Break right here (no app switch needed!)
        val miniBreakBtn = createHeroCta(tr("lumi_outing_mini_break_btn")).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(46f)
            ).apply { topMargin = dp(10f) }
            setOnClickListener {
                startInPlace20sMiniBreak(miniCueTv, this, avatarIv)
            }
        }
        container.addView(miniBreakBtn)

        // 5-Icon Borderless Dock: 자가점검 · 원근 · 시선 · 눈송이 · 응원 (soft tinted circle + short label)
        val dockRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10f) }
        }
        val openMainScreen: (String) -> Unit = { targetScreen ->
            miniTimer?.cancel()
            miniTimer = null
            removePanel()
            val launch = Intent(this@IrisBuddyOverlayService, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra("target_screen", targetScreen)
            }
            runCatching { startActivity(launch) }
        }
        fun addDockItem(iconRes: Int, labelKey: String, tintHex: String, onClick: () -> Unit) {
            val tint = Color.parseColor(tintHex)
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                isClickable = true
                isFocusable = true
                setPadding(dp(2f), dp(2f), dp(2f), dp(2f))
                background = createSoftRippleDrawable(cornerDp = 14f, rippleArgb = Color.argb(38, 255, 255, 255))
            }
            val icon = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(40f), dp(40f))
                setImageResource(iconRes)
                imageTintList = ColorStateList.valueOf(tint)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                setPadding(dp(9f), dp(9f), dp(9f), dp(9f))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.argb(40, Color.red(tint), Color.green(tint), Color.blue(tint)))
                }
            }
            val label = TextView(this).apply {
                text = tr(labelKey)
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor("#CBD5E1"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL))
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                includeFontPadding = false
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(4f) }
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            item.contentDescription = label.text
            item.addView(icon)
            item.addView(label)
            item.setOnClickListener { onClick() }
            dockRow.addView(item)
        }
        addDockItem(R.drawable.ic_ms_ophthalmology, "lumi_dock_check", "#34D399") { openMainScreen("exam") }
        addDockItem(R.drawable.ic_ms_center_focus_strong, "lumi_dock_focus", "#38BDF8") { openMainScreen("gym") }
        addDockItem(R.drawable.ic_ms_target, "lumi_dock_track", "#A78BFA") { openMainScreen("pursuit") }
        addDockItem(R.drawable.ic_ms_snowflake, "lumi_dock_snowflake", "#2DD4BF") { shareLumiSnowflakeCardFromOverlay() }
        addDockItem(R.drawable.ic_ms_favorite, "lumi_dock_cheer", "#FB923C") { shareLumiCheerRequestFromOverlay() }
        container.addView(dockRow)

        // Subtle hairline divider between dock and footer text links
        val divider = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                max(1, dp(0.5f))
            ).apply { topMargin = dp(10f) }
            setBackgroundColor(Color.parseColor("#18FFFFFF"))
        }
        container.addView(divider)

        // Quiet footer text links: 1h Snooze · Stop Outing Mode (no boxes, no borders)
        val footerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val snoozeLink = createFooterLink(tr("lumi_outing_snooze_btn"), Color.parseColor("#9CA3AF")) {
            miniTimer?.cancel()
            miniTimer = null
            PreferencesManager(this@IrisBuddyOverlayService).lastBuddyDismissTimeEpoch = System.currentTimeMillis()
            hideAllOverlays()
        }
        val footerSep = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(max(1, dp(0.5f)), dp(11f))
            setBackgroundColor(Color.parseColor("#26FFFFFF"))
        }
        val stopLink = createFooterLink(tr("lumi_outing_stop_btn"), Color.parseColor("#F87171")) {
            stop(this@IrisBuddyOverlayService)
        }
        footerRow.addView(snoozeLink)
        footerRow.addView(footerSep)
        footerRow.addView(stopLink)
        container.addView(footerRow)

        runCatching {
            wm.addView(container, params)
            panelView = container
            panelParams = params
            isVisibleNow = true
        }
    }

    /**
     * Safely reads today's saved eye battery snapshot (non-blocking). Returns -1 / UNMEASURED
     * when today has no measured snapshot yet, matching the floating quick menu fallback.
     */
    private fun readOverlayEyeBattery(): Pair<Int, EyeFatigueStatus> {
        val snapshot = runCatching { EyeBatteryRepository.readToday(this) }.getOrNull()
        val score = snapshot?.score?.takeIf { it in 0..100 } ?: -1
        return score to EyeFatigueStatus.fromScore(score)
    }

    /** Collapses the overlay card back to the floating dust orb so the share sheet stays clear. */
    private fun collapsePanelForShare() {
        miniTimer?.cancel()
        miniTimer = null
        removePanel()
        showDustOrb()
    }

    /**
     * ACTION_SEND share sheet from a Service context: the chooser MUST carry
     * FLAG_ACTIVITY_NEW_TASK because a Service has no Activity task.
     */
    private fun shareLumiTextFromOverlay(subject: String, body: String, chooserTitle: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        runCatching {
            val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(chooser)
        }.onFailure {
            Toast.makeText(this, tr("share_no_app_toast"), Toast.LENGTH_SHORT).show()
        }
    }

    /** 눈송이 카드 공유 — same body builder and link-share growth logic as the floating quick menu. */
    private fun shareLumiSnowflakeCardFromOverlay() {
        val prefs = PreferencesManager(this)
        val liveNick = GlobalCheerManager.myNicknameState.value
        val myNick = liveNick.ifBlank { prefs.userNickname.ifBlank { tr("cheer_default_user") } }
        val myHandle = GlobalCheerManager.getMyHandle(this)
        val cardMsg = tr("lumi_quick_snowflake_msg")
        val deepLink = "irisfit://cheer?from=${URLEncoder.encode(myNick, "UTF-8")}&msg=${URLEncoder.encode(cardMsg, "UTF-8")}"
        val body = buildLumiSnowflakeCardBody(
            shareBodyTemplate = tr("cheer_share_body_fmt"),
            myNick = myNick,
            snowflakeMessage = cardMsg,
            deepLink = deepLink,
            handleLine = myHandle.takeIf { it.isNotBlank() }?.let {
                tr("lumi_quick_card_handle_fmt").format(it)
            },
            downloadLabel = tr("share_download")
        )
        if (GlobalCheerManager.getRemainingCooldownSeconds(this) <= 0L) {
            GlobalCheerManager.advanceSnowmanOnLinkShare(this)
        }
        collapsePanelForShare()
        shareLumiTextFromOverlay(
            subject = tr("cheer_share_subject"),
            body = body,
            chooserTitle = tr("cheer_share_chooser")
        )
    }

    /** 1탭 응원 요청 — shares current eye battery % and status, or the unmeasured fallback line. */
    private fun shareLumiCheerRequestFromOverlay() {
        val (score, status) = readOverlayEyeBattery()
        val requestMsg = if (status == EyeFatigueStatus.UNMEASURED || score < 0) {
            tr("lumi_quick_cheer_request_msg_unmeasured")
        } else {
            tr("lumi_quick_cheer_request_msg_fmt").format(score, tr(status.labelKey))
        }
        val myHandle = GlobalCheerManager.getMyHandle(this)
        val body = buildLumiCheerRequestBody(
            requestMessage = requestMsg,
            howToLine = myHandle.takeIf { it.isNotBlank() }?.let {
                tr("lumi_quick_cheer_request_howto_fmt").format(it)
            },
            downloadLabel = tr("share_download")
        )
        collapsePanelForShare()
        shareLumiTextFromOverlay(
            subject = tr("lumi_quick_cheer_request_subject"),
            body = body,
            chooserTitle = tr("lumi_quick_cheer_request_chooser")
        )
    }

    private fun startInPlace20sMiniBreak(cueView: TextView, actionBtn: TextView, avatarIv: ImageView) {
        miniTimer?.cancel()
        cueView.visibility = View.VISIBLE
        actionBtn.isEnabled = false
        actionBtn.alpha = 0.6f
        avatarIv.animate().scaleX(1.1f).scaleY(1.1f).setDuration(600L).start()

        miniTimer = object : CountDownTimer(20_000L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val secLeft = ((millisUntilFinished + 999L) / 1000L).toInt().coerceAtLeast(1)
                val phaseKey = when {
                    secLeft > 12 -> "lumi_outing_cue_far_fmt"
                    secLeft > 6 -> "lumi_outing_cue_blink_fmt"
                    else -> "lumi_outing_cue_relax_fmt"
                }
                cueView.text = tr(phaseKey).format(secLeft)
            }

            override fun onFinish() {
                miniTimer = null
                avatarIv.animate().scaleX(1f).scaleY(1f).setDuration(400L).start()
                cueView.text = tr("lumi_outing_mini_done")
                actionBtn.isEnabled = true
                actionBtn.alpha = 1f
                vibrateSoftly()
                Thread {
                    runCatching {
                        FileCompletionStorage.repository(applicationContext).save(
                            CompletionRecord(
                                sessionId = UUID.randomUUID().toString(),
                                completedAtEpochMillis = System.currentTimeMillis(),
                                completedLocalDate = LocalDate.now().toString(),
                                routineId = "screen_rest",
                                routineVersion = 1,
                                plannedDurationSeconds = 20,
                                confirmation = "user_confirmed"
                            )
                        )
                    }
                }.start()
                mainHandler.postDelayed({
                    removePanel()
                    showDustOrb()
                }, 1800L)
            }
        }.start()
    }

    private fun vibrateSoftly() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(VibrationEffect.createOneShot(90L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    /** The single filled emerald hero CTA inside the roaming Lumi card. */
    private fun createHeroCta(label: String): TextView = TextView(this).apply {
        text = label
        gravity = Gravity.CENTER
        setTextColor(Color.parseColor("#081C15"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
        setTypeface(null, Typeface.BOLD)
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        val fill = GradientDrawable().apply {
            cornerRadius = dp(14f).toFloat()
            setColor(Color.parseColor("#10B981"))
        }
        val mask = GradientDrawable().apply {
            cornerRadius = dp(14f).toFloat()
            setColor(Color.WHITE)
        }
        background = RippleDrawable(ColorStateList.valueOf(Color.argb(48, 8, 28, 21)), fill, mask)
    }

    /** Calm borderless text link used in the card footer. */
    private fun createFooterLink(label: String, textColor: Int, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL))
            maxLines = 1
            includeFontPadding = false
            setPadding(dp(14f), dp(8f), dp(14f), dp(8f))
            background = createSoftRippleDrawable(cornerDp = 10f, rippleArgb = Color.argb(28, 255, 255, 255))
            setOnClickListener { onClick() }
        }

    /** Transparent rounded-rect ripple so borderless dock items and text links still feel tappable. */
    private fun createSoftRippleDrawable(cornerDp: Float, rippleArgb: Int): RippleDrawable {
        val mask = GradientDrawable().apply {
            cornerRadius = dp(cornerDp).toFloat()
            setColor(Color.WHITE)
        }
        return RippleDrawable(ColorStateList.valueOf(rippleArgb), null, mask)
    }

    private fun removeDustOrb() {
        dustView?.let { v ->
            v.stopAnim()
            runCatching { windowManager?.removeView(v) }
        }
        dustView = null
        dustParams = null
    }

    private fun removePanel() {
        panelView?.let { v ->
            runCatching { windowManager?.removeView(v) }
        }
        panelView = null
        panelParams = null
    }

    private fun hideAllOverlays() {
        removeDustOrb()
        removePanel()
        isVisibleNow = false
    }

    /**
     * Ultra-lightweight translucent Dust/Firefly Lumi Orb (drifts softly without blocking video!).
     */
    private class LumiDustOrbView(context: Context) : View(context) {
        private var pulse = 0f
        private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 2000L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener {
                pulse = it.animatedValue as Float
                invalidate()
            }
        }
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            animator.start()
        }

        fun stopAnim() {
            animator.cancel()
        }

        override fun onDraw(canvas: Canvas) {
            val cx = width * 0.5f
            val cy = height * 0.5f
            val r = min(width, height) * 0.34f

            // Soft translucent firefly glow halo
            paint.shader = RadialGradient(
                cx, cy, r * 1.48f,
                intArrayOf(
                    Color.argb((125 + pulse * 55).toInt(), 110, 231, 183),
                    Color.argb((40 + pulse * 30).toInt(), 56, 189, 248),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, r * 1.48f, paint)

            // Tiny pearl dust core with soft clay highlight
            paint.shader = RadialGradient(
                cx - r * 0.25f, cy - r * 0.25f, r * 1.1f,
                intArrayOf(Color.argb(235, 255, 255, 255), Color.argb(215, 167, 243, 208)),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, r * (0.72f + pulse * 0.08f), paint)

            // Tiny playful two dots (hinting Lumi is peeking inside the dust!)
            paint.shader = null
            paint.color = Color.argb(180, 46, 26, 22)
            val eyeR = r * 0.13f
            canvas.drawCircle(cx - r * 0.24f, cy + r * 0.02f, eyeR, paint)
            canvas.drawCircle(cx + r * 0.24f, cy + r * 0.02f, eyeR, paint)
        }
    }

    private fun getProfileAvatarDrawableRes(zodiacId: Int): Int {
        return when (zodiacId) {
            101 -> R.drawable.lumi_mood_1_optimal
            102 -> R.drawable.lumi_mood_2_caution
            103 -> R.drawable.lumi_mood_3_warning
            104 -> R.drawable.lumi_mood_4_danger
            1 -> R.drawable.snowman_zodiac_face_01
            2 -> R.drawable.snowman_zodiac_face_02
            3 -> R.drawable.snowman_zodiac_face_03
            4 -> R.drawable.snowman_zodiac_face_04
            5 -> R.drawable.snowman_zodiac_face_05
            6 -> R.drawable.snowman_zodiac_face_06
            7 -> R.drawable.snowman_zodiac_face_07
            8 -> R.drawable.snowman_zodiac_face_08
            9 -> R.drawable.snowman_zodiac_face_09
            10 -> R.drawable.snowman_zodiac_face_10
            11 -> R.drawable.snowman_zodiac_face_11
            12 -> R.drawable.snowman_zodiac_face_12
            else -> R.drawable.lumi_origin_profile_3d
        }
    }
}
