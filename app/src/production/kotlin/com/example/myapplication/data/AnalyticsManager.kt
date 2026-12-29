package com.example.myapplication.data

import android.util.Log
import com.google.firebase.crashlytics.FirebaseCrashlytics

object AnalyticsManager {
    private const val TAG = "IrisFitAnalytics"

    fun logEvent(eventName: String, params: Map<String, Any> = emptyMap()) {
        Log.d(TAG, "Analytics Event: $eventName | Params: $params")
    }

    fun recordException(throwable: Throwable) {
        val msg = throwable.localizedMessage ?: ""
        if (msg.contains("delivery_pending", ignoreCase = true)) {
            Log.i(TAG, "CheerRelay delivery pending guarded: $msg")
            return
        }
        Log.e(TAG, "Crashlytics Exception Captured: $msg", throwable)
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
