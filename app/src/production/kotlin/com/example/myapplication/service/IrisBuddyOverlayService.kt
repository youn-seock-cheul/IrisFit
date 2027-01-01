package com.example.myapplication.service

import android.Manifest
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
import android.content.pm.PackageManager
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
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.CountDownTimer
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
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
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.myapplication.MainActivity
import com.example.myapplication.R
import com.example.myapplication.data.LanguageManager
import com.example.myapplication.data.PreferencesManager
import com.example.myapplication.data.ScreenTimeManager
import com.example.myapplication.data.WalkingStepTracker
import com.example.myapplication.session.AppLocalization
import com.example.myapplication.session.CompletionRecord
import com.example.myapplication.session.FileCompletionStorage
import java.time.LocalDate
import java.util.UUID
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
        private const val WALKING_EXPIRY_GRACE_MS = 50L
        private const val MIN_WALKING_EXPIRY_RECHECK_MS = 200L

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

        /**
         * Runtime permission required on Android 10+ to listen to the hardware step detector.
         * When it is missing the dust orb still works normally, just without the walking tint.
         */
        fun hasActivityRecognitionPermission(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACTIVITY_RECOGNITION
                ) == PackageManager.PERMISSION_GRANTED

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
    private var sensorManager: SensorManager? = null
    private var stepSensorRegistered = false
    private val walkingStepTracker = WalkingStepTracker()
    private var walkingNow = false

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
            // If ACTIVITY_RECOGNITION was just granted while the dust orb is showing, attach the
            // step detector on the next tick without making the user toggle Outing Mode again.
            if (dustView != null && !stepSensorRegistered) {
                startStepSensorIfPossible()
            }
            scheduleNextPoll(POLL_INTERVAL_MS)
        }
    }

    private val stepEventListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            if (event?.sensor?.type != Sensor.TYPE_STEP_DETECTOR) return
            val now = SystemClock.elapsedRealtime()
            val walking = walkingStepTracker.onStep(now)
            applyWalkingTint(walking)
            mainHandler.removeCallbacks(walkingExpiryRunnable)
            if (walking) {
                mainHandler.postDelayed(
                    walkingExpiryRunnable,
                    walkingStepTracker.remainingWalkingMs(now) + WALKING_EXPIRY_GRACE_MS
                )
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val walkingExpiryRunnable = object : Runnable {
        override fun run() {
            val now = SystemClock.elapsedRealtime()
            val walking = walkingStepTracker.isWalking(now)
            applyWalkingTint(walking)
            if (walking) {
                mainHandler.postDelayed(
                    this,
                    walkingStepTracker.remainingWalkingMs(now).coerceAtLeast(MIN_WALKING_EXPIRY_RECHECK_MS) +
                        WALKING_EXPIRY_GRACE_MS
                )
            }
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
        stopStepSensor()
        hideAllOverlays()
        runCatching { unregisterReceiver(screenReceiver) }
        _isRunning.value = false
        super.onDestroy()
    }

    private fun applyWalkingTint(walking: Boolean) {
        walkingNow = walking
        dustView?.setWalkingTint(walking)
    }

    /**
     * Registers the built-in hardware step detector while the dust orb is on screen.
     * Uses the Android framework sensor (no Play Services dependency, works offline) and only
     * registers when ACTIVITY_RECOGNITION is granted on Android 10+; any failure is swallowed so
     * the overlay never crashes or drains battery when the sensor/permission is unavailable.
     */
    private fun startStepSensorIfPossible(): Boolean {
        if (stepSensorRegistered) return true
        if (!hasActivityRecognitionPermission(this)) return false
        val manager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return false
        val detector = manager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) ?: return false
        val registered = runCatching {
            manager.registerListener(
                stepEventListener,
                detector,
                SensorManager.SENSOR_DELAY_NORMAL,
                mainHandler
            )
        }.getOrDefault(false)
        if (registered) {
            sensorManager = manager
            stepSensorRegistered = true
        }
        return registered
    }

    private fun stopStepSensor() {
        mainHandler.removeCallbacks(walkingExpiryRunnable)
        if (stepSensorRegistered) {
            runCatching { sensorManager?.unregisterListener(stepEventListener) }
        }
        sensorManager = null
        stepSensorRegistered = false
        walkingStepTracker.reset()
        walkingNow = false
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
            setWalkingTint(walkingNow, animate = false)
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
            startStepSensorIfPossible()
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
                startInPlace20sMiniBreak(miniCueTv, this, avatarIv)
            }
        }
        container.addView(miniBreakBtn)

        // Action 2: Compact 3-Chip Quick Launch Row (Checkup / Focus 8 / Stretch 8)
        val quickRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8f) }
        }
        val quickTargets = listOf(
            Triple("outing_chip_exam", "exam", "#5510B981"),
            Triple("outing_chip_focus", "gym", "#5538BDF8"),
            Triple("outing_chip_pursuit", "pursuit", "#55A78BFA")
        )
        quickTargets.forEachIndexed { idx, (labelKey, targetScreen, borderHex) ->
            val chip = createPillButton(
                label = tr(labelKey),
                bgColor = Color.parseColor("#1F2937"),
                textColor = Color.WHITE,
                borderColor = Color.parseColor(borderHex)
            ).apply {
                layoutParams = LinearLayout.LayoutParams(0, dp(36f), 1f).apply {
                    if (idx < quickTargets.lastIndex) marginEnd = dp(4f)
                }
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(dp(4f), 0, dp(4f), 0)
                setOnClickListener {
                    miniTimer?.cancel()
                    miniTimer = null
                    removePanel()
                    val launch = Intent(this@IrisBuddyOverlayService, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        putExtra("target_screen", targetScreen)
                    }
                    runCatching { startActivity(launch) }
                }
            }
            quickRow.addView(chip)
        }
        container.addView(quickRow)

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
        stopStepSensor()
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
     * While the user is walking and looking at the screen it cross-fades to a soft, still
     * translucent rosy-red tint (never an opaque red circle).
     */
    private class LumiDustOrbView(context: Context) : View(context) {
        private var pulse = 0f
        private var walkingTintOn = false
        private var tintProgress = 0f
        private var tintAnimator: ValueAnimator? = null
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
            tintAnimator?.cancel()
            tintAnimator = null
        }

        /**
         * Cross-fades between the calm mint dust and the walking rosy-red tint.
         * [animate] = false snaps immediately (used when the orb is re-created).
         */
        fun setWalkingTint(active: Boolean, animate: Boolean = true) {
            val target = if (active) 1f else 0f
            if (!animate) {
                walkingTintOn = active
                tintAnimator?.cancel()
                tintAnimator = null
                if (tintProgress != target) {
                    tintProgress = target
                    invalidate()
                }
                return
            }
            if (walkingTintOn == active) return
            walkingTintOn = active
            if (tintProgress == target) return
            tintAnimator?.cancel()
            tintAnimator = ValueAnimator.ofFloat(tintProgress, target).apply {
                // Warm up fairly quickly when walking starts, melt back gently once standing still.
                duration = if (active) WALK_TINT_FADE_IN_MS else WALK_TINT_FADE_OUT_MS
                interpolator = AccelerateDecelerateInterpolator()
                addUpdateListener {
                    tintProgress = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }

        private fun blendColor(from: Int, to: Int, fraction: Float): Int {
            if (fraction <= 0f) return from
            if (fraction >= 1f) return to
            fun mix(a: Int, b: Int): Int = (a + (b - a) * fraction).toInt().coerceIn(0, 255)
            return Color.argb(
                mix(Color.alpha(from), Color.alpha(to)),
                mix(Color.red(from), Color.red(to)),
                mix(Color.green(from), Color.green(to)),
                mix(Color.blue(from), Color.blue(to))
            )
        }

        override fun onDraw(canvas: Canvas) {
            val cx = width * 0.5f
            val cy = height * 0.5f
            val r = min(width, height) * 0.34f
            val tint = tintProgress

            // Soft translucent glow halo: calm mint normally, rosy red while walking & looking at
            // the screen. Alpha stays airy (view alpha 0.46 x halo alpha <= 0.69) so it reads as
            // tinted glass, never an opaque circle.
            val haloInner = blendColor(
                Color.argb((125 + pulse * 55).toInt(), 110, 231, 183),
                Color.argb((145 + pulse * 30).toInt(), 239, 68, 68),
                tint
            )
            val haloMid = blendColor(
                Color.argb((40 + pulse * 30).toInt(), 56, 189, 248),
                Color.argb((40 + pulse * 20).toInt(), 248, 113, 113),
                tint
            )
            paint.shader = RadialGradient(
                cx, cy, r * 1.48f,
                intArrayOf(
                    haloInner,
                    haloMid,
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, r * 1.48f, paint)

            // Tiny pearl dust core with soft clay highlight — only gently warmed toward rosy white.
            val coreInner = blendColor(
                Color.argb(235, 255, 255, 255),
                Color.argb(225, 255, 232, 232),
                tint
            )
            val coreOuter = blendColor(
                Color.argb(215, 167, 243, 208),
                Color.argb(195, 255, 205, 205),
                tint
            )
            paint.shader = RadialGradient(
                cx - r * 0.25f, cy - r * 0.25f, r * 1.1f,
                intArrayOf(coreInner, coreOuter),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, r * (0.72f + pulse * 0.08f), paint)

            // Tiny playful two dots (hinting Lumi is peeking inside the dust!) — warmed to deep rose.
            paint.shader = null
            paint.color = blendColor(
                Color.argb(180, 46, 26, 22),
                Color.argb(175, 136, 19, 19),
                tint
            )
            val eyeR = r * 0.13f
            canvas.drawCircle(cx - r * 0.24f, cy + r * 0.02f, eyeR, paint)
            canvas.drawCircle(cx + r * 0.24f, cy + r * 0.02f, eyeR, paint)
        }

        companion object {
            private const val WALK_TINT_FADE_IN_MS = 450L
            private const val WALK_TINT_FADE_OUT_MS = 900L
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
