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
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.myapplication.MainActivity
import com.example.myapplication.R
import com.example.myapplication.data.LanguageManager
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.data.ScreenTimeManager
import com.example.myapplication.session.AppLocalization
import kotlin.math.abs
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

        val orb = LumiDustOrbView(this)
        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        orb.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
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
            setPadding(dp(16f), dp(14f), dp(16f), dp(14f))
            background = GradientDrawable().apply {
                cornerRadius = dp(22f).toFloat()
                setColor(Color.parseColor("#F0151C28"))
                setStroke(dp(1.2f), Color.parseColor("#6610B981"))
            }
            elevation = dp(10f).toFloat()
        }

        // Top Row: Cute Clay Lumi Face + Title + Collapse "×"
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val lumiFace = LumiMiniFaceView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(48f), dp(48f))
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
        headerRow.addView(lumiFace)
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

        // Action 1: 20s Mini Eye Break RIGHT HERE (no app switch needed!)
        val miniBreakBtn = createPillButton(
            label = tr("lumi_outing_mini_break_btn"),
            bgColor = Color.parseColor("#10B981"),
            textColor = Color.parseColor("#081C15"),
            borderColor = null
        ).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(42f)
            ).apply { topMargin = dp(12f) }
            setOnClickListener {
                startInPlace20sMiniBreak(miniCueTv, this, lumiFace)
            }
        }
        container.addView(miniBreakBtn)

        // Action 2: Open Full IrisFit Gym Training
        val openGymBtn = createPillButton(
            label = tr("lumi_outing_open_gym_btn"),
            bgColor = Color.parseColor("#1F2937"),
            textColor = Color.WHITE,
            borderColor = Color.parseColor("#5538BDF8")
        ).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(38f)
            ).apply { topMargin = dp(8f) }
            setOnClickListener {
                miniTimer?.cancel()
                miniTimer = null
                removePanel()
                val launch = Intent(this@IrisBuddyOverlayService, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra("target_screen", "gym")
                }
                runCatching { startActivity(launch) }
            }
        }
        container.addView(openGymBtn)

        // Bottom Row: 1h Snooze + Stop Outing Mode
        val footerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8f) }
        }
        val snoozeBtn = createPillButton(
            label = tr("lumi_outing_snooze_btn"),
            bgColor = Color.TRANSPARENT,
            textColor = Color.parseColor("#CBD5E1"),
            borderColor = Color.parseColor("#475569")
        ).apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(34f), 1f).apply { marginEnd = dp(6f) }
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            setOnClickListener {
                miniTimer?.cancel()
                miniTimer = null
                PreferencesManager(this@IrisBuddyOverlayService).lastBuddyDismissTimeEpoch = System.currentTimeMillis()
                hideAllOverlays()
            }
        }
        val stopBtn = createPillButton(
            label = tr("lumi_outing_stop_btn"),
            bgColor = Color.TRANSPARENT,
            textColor = Color.parseColor("#FDA4AF"),
            borderColor = Color.parseColor("#55FB7185")
        ).apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(34f), 1f)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            setOnClickListener {
                stop(this@IrisBuddyOverlayService)
            }
        }
        footerRow.addView(snoozeBtn)
        footerRow.addView(stopBtn)
        container.addView(footerRow)

        runCatching {
            wm.addView(container, params)
            panelView = container
            panelParams = params
            isVisibleNow = true
        }
    }

    private fun startInPlace20sMiniBreak(cueView: TextView, actionBtn: TextView, lumiFace: LumiMiniFaceView) {
        miniTimer?.cancel()
        cueView.visibility = View.VISIBLE
        actionBtn.isEnabled = false
        actionBtn.alpha = 0.6f
        lumiFace.setHappyBlinking(true)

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
                lumiFace.setHappyBlinking(false)
                cueView.text = tr("lumi_outing_mini_done")
                actionBtn.isEnabled = true
                actionBtn.alpha = 1f
                vibrateSoftly()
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

    private fun createPillButton(
        label: String,
        bgColor: Int,
        textColor: Int,
        borderColor: Int?
    ): TextView = TextView(this).apply {
        text = label
        gravity = Gravity.CENTER
        setTextColor(textColor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
        setTypeface(null, Typeface.BOLD)
        background = GradientDrawable().apply {
            cornerRadius = dp(12f).toFloat()
            setColor(bgColor)
            if (borderColor != null) setStroke(dp(1.1f), borderColor)
        }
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

    /**
     * Compact 3D Clay Kawaii Lumi Face drawn directly on Canvas inside the expanded outing panel.
     */
    private class LumiMiniFaceView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var happyBlinking = false

        fun setHappyBlinking(enabled: Boolean) {
            happyBlinking = enabled
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            val cx = w * 0.5f
            val cy = h * 0.55f
            val r = min(w, h) * 0.36f

            // Plush ears
            paint.style = Paint.Style.FILL
            paint.shader = null
            paint.color = Color.parseColor("#ECFDF5")
            canvas.drawCircle(cx - r * 0.64f, cy - r * 0.64f, r * 0.30f, paint)
            canvas.drawCircle(cx + r * 0.64f, cy - r * 0.64f, r * 0.30f, paint)
            paint.color = Color.parseColor("#A7F3D0")
            canvas.drawCircle(cx - r * 0.64f, cy - r * 0.62f, r * 0.17f, paint)
            canvas.drawCircle(cx + r * 0.64f, cy - r * 0.62f, r * 0.17f, paint)

            // Marshmallow clay head
            paint.shader = RadialGradient(
                cx - r * 0.25f, cy - r * 0.30f, r * 1.45f,
                intArrayOf(Color.WHITE, Color.parseColor("#ECFDF5"), Color.parseColor("#A7F3D0")),
                floatArrayOf(0f, 0.62f, 1f),
                Shader.TileMode.CLAMP
            )
            val oval = RectF(cx - r * 1.04f, cy - r * 0.96f, cx + r * 1.04f, cy + r * 0.96f)
            canvas.drawOval(oval, paint)

            // Forehead emerald iris gem
            paint.shader = null
            paint.color = Color.parseColor("#FDE68A")
            canvas.drawCircle(cx, cy - r * 0.66f, r * 0.16f, paint)
            paint.color = Color.parseColor("#059669")
            canvas.drawCircle(cx, cy - r * 0.66f, r * 0.12f, paint)

            // Rosy cheeks
            paint.color = Color.argb(120, 251, 113, 133)
            canvas.drawCircle(cx - r * 0.56f, cy + r * 0.26f, r * 0.18f, paint)
            canvas.drawCircle(cx + r * 0.56f, cy + r * 0.26f, r * 0.18f, paint)

            // Glossy espresso eyes or smiling arcs
            val eyeY = cy + r * 0.02f
            val eyeDx = r * 0.38f
            val eyeR = r * 0.21f
            if (happyBlinking) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = r * 0.12f
                paint.strokeCap = Paint.Cap.ROUND
                paint.color = Color.parseColor("#2E1A16")
                val lp = Path().apply {
                    moveTo(cx - eyeDx - eyeR, eyeY + eyeR * 0.15f)
                    quadTo(cx - eyeDx, eyeY - eyeR * 0.9f, cx - eyeDx + eyeR, eyeY + eyeR * 0.15f)
                }
                val rp = Path().apply {
                    moveTo(cx + eyeDx - eyeR, eyeY + eyeR * 0.15f)
                    quadTo(cx + eyeDx, eyeY - eyeR * 0.9f, cx + eyeDx + eyeR, eyeY + eyeR * 0.15f)
                }
                canvas.drawPath(lp, paint)
                canvas.drawPath(rp, paint)
            } else {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#2E1A16")
                canvas.drawCircle(cx - eyeDx, eyeY, eyeR, paint)
                canvas.drawCircle(cx + eyeDx, eyeY, eyeR, paint)
                paint.color = Color.WHITE
                canvas.drawCircle(cx - eyeDx - eyeR * 0.3f, eyeY - eyeR * 0.3f, eyeR * 0.34f, paint)
                canvas.drawCircle(cx + eyeDx - eyeR * 0.3f, eyeY - eyeR * 0.3f, eyeR * 0.34f, paint)
            }

            // Cute cat-smile mouth
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = r * 0.10f
            paint.strokeCap = Paint.Cap.ROUND
            paint.color = Color.parseColor("#2E1A16")
            val mp = Path().apply {
                moveTo(cx - r * 0.18f, cy + r * 0.30f)
                quadTo(cx - r * 0.08f, cy + r * 0.44f, cx, cy + r * 0.32f)
                quadTo(cx + r * 0.08f, cy + r * 0.44f, cx + r * 0.18f, cy + r * 0.30f)
            }
            canvas.drawPath(mp, paint)

            // Put on big thin-wire smart glasses only while actively coaching the 20s mini break!
            if (happyBlinking) {
                val glassR = r * 0.375f
                val lensY = eyeY + r * 0.03f
                val leftLx = cx - r * 0.44f
                val rightLx = cx + r * 0.44f
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(32, 255, 255, 255)
                canvas.drawCircle(leftLx, lensY, glassR, paint)
                canvas.drawCircle(rightLx, lensY, glassR, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = r * 0.048f
                paint.color = Color.parseColor("#475569")
                canvas.drawCircle(leftLx, lensY, glassR, paint)
                canvas.drawCircle(rightLx, lensY, glassR, paint)
                val bp = Path().apply {
                    moveTo(leftLx + glassR, lensY - glassR * 0.06f)
                    quadTo(cx, lensY - glassR * 0.24f, rightLx - glassR, lensY - glassR * 0.06f)
                }
                canvas.drawPath(bp, paint)
            }
        }
    }
}
