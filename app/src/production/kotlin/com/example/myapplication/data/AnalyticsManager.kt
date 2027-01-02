package com.example.myapplication.data

import android.util.Log
import com.google.firebase.crashlytics.FirebaseCrashlytics

object AnalyticsManager {
    private const val TAG = "IrisFitAnalytics"

    private val recentEventTimestamps = java.util.concurrent.ConcurrentHashMap<String, Long>()

    fun logEvent(eventName: String, params: Map<String, Any> = emptyMap()) {
        if (eventName.isBlank()) return
        val safeParams = try { params.toMap() } catch (e: Exception) { emptyMap() }
        val now = System.currentTimeMillis()
        val lastTime = recentEventTimestamps[eventName] ?: 0L
        if (eventName.contains("cheer", ignoreCase = true) && now - lastTime < 300L) {
            Log.w(TAG, "Duplicate event blocked by debounce guard: $eventName")
            return
        }
        recentEventTimestamps[eventName] = now
        Log.d(TAG, "Analytics Event: $eventName | Params: $params")
    }

    fun recordException(throwable: Throwable?) {
        if (throwable == null) return
        Log.e(TAG, "Crashlytics Exception Captured: ${throwable.localizedMessage}", throwable)
        try {
            FirebaseCrashlytics.getInstance().recordException(throwable)
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseCrashlytics not initialized yet: ${e.message}")
        }
    }

    fun setCustomKey(key: String, value: String) {
        try {
            FirebaseCrashlytics.getInstance().setCustomKey(key, value)
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseCrashlytics setCustomKey failed: ${e.message}")
        }
    }

    fun log(message: String) {
        Log.i(TAG, message)
        try {
            FirebaseCrashlytics.getInstance().log(message)
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseCrashlytics log failed: ${e.message}")
        }
    }
}
