package com.example.myapplication.service

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import com.example.myapplication.MainActivity
import com.example.myapplication.data.PreferencesManager
import java.time.LocalTime

class IrisBuddyOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showOverlay()
    }

    private fun showOverlay() {
        if (overlayView != null) return

        // 1. Anti-disturbance checks: Sleep hours (23:00 ~ 07:00) or DND cooldown
        val now = LocalTime.now()
        if (now.hour >= 23 || now.hour < 7) {
            stopSelf()
            return
        }

        val prefs = PreferencesManager(this)
        val lastDismissed = prefs.lastBuddyDismissTimeEpoch
        if (System.currentTimeMillis() - lastDismissed < 60 * 60 * 1000L) {
            stopSelf()
            return
        }

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 30
            y = 200
        }

        val textView = TextView(this).apply {
            text = "👁️ 눈 배터리 주의! 20초 스트레칭 할까요?"
            setTextColor(android.graphics.Color.WHITE)
            setBackgroundColor(android.graphics.Color.parseColor("#CC101216"))
            setPadding(32, 24, 32, 24)
            textSize = 13f
            setOnClickListener {
                val intent = Intent(this@IrisBuddyOverlayService, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    putExtra("target_screen", "gym")
                }
                startActivity(intent)
                removeOverlay()
            }
        }

        overlayView = textView
        try {
            windowManager?.addView(overlayView, params)
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun removeOverlay() {
        try {
            overlayView?.let { windowManager?.removeView(it) }
        } catch (_: Exception) {}
        overlayView = null
        stopSelf()
    }

    override fun onDestroy() {
        removeOverlay()
        super.onDestroy()
    }
}
