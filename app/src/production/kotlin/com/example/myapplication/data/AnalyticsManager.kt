package com.example.myapplication.data

import android.util.Log
import com.google.firebase.crashlytics.FirebaseCrashlytics

object AnalyticsManager {
    private const val TAG = "IrisFitAnalytics"

    fun logEvent(eventName: String, params: Map<String, Any> = emptyMap()) {
        Log.d(TAG, "Analytics Event: $eventName | Params: $params")
    }

    fun recordException(throwable: Throwable) {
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

    fun logFeedbackSubmitted(feedbackLength: Int, category: String = "general") {
        logEvent("feedback_submitted", mapOf("length" to feedbackLength, "category" to category))
    }

    fun logFeedbackValidationFailed(reason: String) {
        logEvent("feedback_validation_failed", mapOf("reason" to reason))
    }
}

object FeedbackValidator {
    const val MAX_LENGTH = 500

    fun validateAndSanitize(input: String): Result {
        val sanitized = input.trim()
        return when {
            sanitized.isBlank() -> Result.Error("empty")
            sanitized.length > MAX_LENGTH -> Result.Error("too_long")
            else -> Result.Success(sanitized)
        }
    }

    sealed class Result {
        data class Success(val text: String) : Result()
        data class Error(val reason: String) : Result()
    }
}
