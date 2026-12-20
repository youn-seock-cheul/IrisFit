package com.example.myapplication.data

import android.content.Context
import android.content.SharedPreferences

class PreferencesManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    var level: Int
        get() = prefs.getInt(KEY_LEVEL, 1)
        set(value) = prefs.edit().putInt(KEY_LEVEL, value).apply()

    var exp: Int
        get() = prefs.getInt(KEY_EXP, 0)
        set(value) = prefs.edit().putInt(KEY_EXP, value).apply()

    var isNotificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, value).apply()

    // 5-Point Calibration Offsets (Normalized differences)
    fun saveCalibrationData(
        centerX: Float, centerY: Float,
        topLeftX: Float, topLeftY: Float,
        topRightX: Float, topRightY: Float,
        bottomLeftX: Float, bottomLeftY: Float,
        bottomRightX: Float, bottomRightY: Float
    ) {
        prefs.edit()
            .putFloat(KEY_CALIB_CENTER_X, centerX)
            .putFloat(KEY_CALIB_CENTER_Y, centerY)
            .putFloat(KEY_CALIB_TL_X, topLeftX)
            .putFloat(KEY_CALIB_TL_Y, topLeftY)
            .putFloat(KEY_CALIB_TR_X, topRightX)
            .putFloat(KEY_CALIB_TR_Y, topRightY)
            .putFloat(KEY_CALIB_BL_X, bottomLeftX)
            .putFloat(KEY_CALIB_BL_Y, bottomLeftY)
            .putFloat(KEY_CALIB_BR_X, bottomRightX)
            .putFloat(KEY_CALIB_BR_Y, bottomRightY)
            .putBoolean(KEY_HAS_CALIBRATED, true)
            .apply()
    }

    val hasCalibrated: Boolean
        get() = prefs.getBoolean(KEY_HAS_CALIBRATED, false)

    // Ocular Capability Scores
    fun saveOcularCapabilityData(trackingSpeed: Int, accommodationDepth: Int, visualFieldRange: Int) {
        prefs.edit()
            .putInt(KEY_OCULAR_SPEED, trackingSpeed)
            .putInt(KEY_OCULAR_ACCOM, accommodationDepth)
            .putInt(KEY_OCULAR_FIELD, visualFieldRange)
            .apply()
    }

    val trackingSpeedScore: Int
        get() = prefs.getInt(KEY_OCULAR_SPEED, 85)

    val accommodationScore: Int
        get() = prefs.getInt(KEY_OCULAR_ACCOM, 90)

    val visualFieldScore: Int
        get() = prefs.getInt(KEY_OCULAR_FIELD, 92)

    var savedChatHistory: String
        get() = prefs.getString(KEY_CHAT_HISTORY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CHAT_HISTORY, value).apply()

    var selectedTrackModeIndex: Int
        get() = prefs.getInt(KEY_TRACK_MODE, 0)
        set(value) = prefs.edit().putInt(KEY_TRACK_MODE, value).apply()

    var isDmsEnabled: Boolean
        get() = prefs.getBoolean(KEY_IS_DMS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_IS_DMS_ENABLED, value).apply()

    var isEyeExerciseEnabled: Boolean
        get() = prefs.getBoolean(KEY_IS_EXERCISE_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_IS_EXERCISE_ENABLED, value).apply()

    fun getCalibrationCenter(): Pair<Float, Float> {
        return Pair(
            prefs.getFloat(KEY_CALIB_CENTER_X, 0.5f),
            prefs.getFloat(KEY_CALIB_CENTER_Y, 0.5f)
        )
    }

    companion object {
        private const val PREF_NAME = "eye_exercise_prefs"
        private const val KEY_LEVEL = "user_level"
        private const val KEY_EXP = "user_exp"
        private const val KEY_HAS_CALIBRATED = "has_calibrated"
        private const val KEY_NOTIFICATIONS_ENABLED = "key_notifications_enabled"

        private const val KEY_CALIB_CENTER_X = "calib_center_x"
        private const val KEY_CALIB_CENTER_Y = "calib_center_y"
        private const val KEY_CALIB_TL_X = "calib_tl_x"
        private const val KEY_CALIB_TL_Y = "calib_tl_y"
        private const val KEY_CALIB_TR_X = "calib_tr_x"
        private const val KEY_CALIB_TR_Y = "calib_tr_y"
        private const val KEY_CALIB_BL_X = "calib_bl_x"
        private const val KEY_CALIB_BL_Y = "calib_bl_y"
        private const val KEY_CALIB_BR_X = "calib_br_x"
        private const val KEY_CALIB_BR_Y = "calib_br_y"

        private const val KEY_OCULAR_SPEED = "ocular_speed"
        private const val KEY_OCULAR_ACCOM = "ocular_accom"
        private const val KEY_OCULAR_FIELD = "ocular_field"
        private const val KEY_CHAT_HISTORY = "chat_history"
        private const val KEY_TRACK_MODE = "track_mode_index"
        private const val KEY_IS_DMS_ENABLED = "is_dms_enabled"
        private const val KEY_IS_EXERCISE_ENABLED = "is_exercise_enabled"

        private const val KEY_USER_NICKNAME = "user_nickname"
        private const val KEY_USER_TAG_CODE = "user_tag_code"
        private const val KEY_IS_ONBOARDING_COMPLETED = "is_onboarding_completed"
        private const val KEY_SHARE_BATTERY = "key_share_battery"
        private const val KEY_USER_EMOJI = "user_emoji"
        private const val KEY_USER_GOAL = "user_goal"
        private const val KEY_USER_CHEER_COUNT = "user_cheer_count"
    }

    var userNickname: String
        get() = prefs.getString(KEY_USER_NICKNAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_USER_NICKNAME, value).apply()

    var userTagCode: String
        get() = prefs.getString(KEY_USER_TAG_CODE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_USER_TAG_CODE, value).apply()

    var isOnboardingCompleted: Boolean
        get() = prefs.getBoolean(KEY_IS_ONBOARDING_COMPLETED, false)
        set(value) = prefs.edit().putBoolean(KEY_IS_ONBOARDING_COMPLETED, value).apply()

    var shareBattery: Boolean
        get() = prefs.getBoolean(KEY_SHARE_BATTERY, true)
        set(value) = prefs.edit().putBoolean(KEY_SHARE_BATTERY, value).apply()

    var userEmoji: String
        get() = prefs.getString(KEY_USER_EMOJI, "") ?: ""
        set(value) = prefs.edit().putString(KEY_USER_EMOJI, value).apply()

    var userOneLineGoal: String
        get() = prefs.getString(KEY_USER_GOAL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_USER_GOAL, value).apply()

    var cheerCount: Int
        get() = prefs.getInt(KEY_USER_CHEER_COUNT, 42)
        set(value) = prefs.edit().putInt(KEY_USER_CHEER_COUNT, value).apply()

    var lastBuddyDismissTimeEpoch: Long
        get() = prefs.getLong("last_buddy_dismiss_time", 0L)
        set(value) = prefs.edit().putLong("last_buddy_dismiss_time", value).apply()

    var isTtsEnabled: Boolean
        get() = prefs.getBoolean("is_tts_enabled", true)
        set(value) = prefs.edit().putBoolean("is_tts_enabled", value).apply()

    var aiTone: String
        get() = prefs.getString("ai_tone", "friendly") ?: "friendly"
        set(value) = prefs.edit().putString("ai_tone", value).apply()

    // Persistent Storage Properties for Lumi AI Eye Coach (DES-IRISFIT-MASTER-04 / DES-AI-LUMI-03)
    // Default -1f anchors Lumi safely to the bottom-right FAB dock so it never covers top headers or card corners on Fold/Phone.
    var lumiPositionX: Float
        get() = prefs.getFloat("lumi_pos_x", -1f)
        set(value) = prefs.edit().putFloat("lumi_pos_x", value).apply()

    var lumiPositionY: Float
        get() = prefs.getFloat("lumi_pos_y", -1f)
        set(value) = prefs.edit().putFloat("lumi_pos_y", value).apply()

    var isLumiVoiceWakeUpEnabled: Boolean
        get() = prefs.getBoolean("is_lumi_voice_wake_up_enabled", true)
        set(value) = prefs.edit().putBoolean("is_lumi_voice_wake_up_enabled", value).apply()

    var lumiInteractionCount: Int
        get() = prefs.getInt("lumi_interaction_count", 0)
        set(value) = prefs.edit().putInt("lumi_interaction_count", value).apply()

    var lumiWorkoutCompletedCount: Int
        get() = prefs.getInt("lumi_workout_completed_count", 0)
        set(value) = prefs.edit().putInt("lumi_workout_completed_count", value).apply()

    var lumiIntimacyScore: Int
        get() = prefs.getInt("lumi_intimacy_score", 100)
        set(value) = prefs.edit().putInt("lumi_intimacy_score", value).apply()

    var lumiFirstMetTimestamp: Long
        get() {
            val time = prefs.getLong("lumi_first_met_time", 0L)
            if (time == 0L) {
                val now = System.currentTimeMillis()
                prefs.edit().putLong("lumi_first_met_time", now).apply()
                return now
            }
            return time
        }
        set(value) = prefs.edit().putLong("lumi_first_met_time", value).apply()

    var lastAppVersionCode: Int
        get() = prefs.getInt("last_app_version_code", 0)
        set(value) = prefs.edit().putInt("last_app_version_code", value).apply()

    var selectedAppIconIndex: Int
        get() = prefs.getInt("selected_app_icon_index", 1).coerceIn(1, 10)
        set(value) = prefs.edit().putInt("selected_app_icon_index", value.coerceIn(1, 10)).apply()

    var selectedProfileZodiacId: Int
        get() = prefs.getInt("selected_profile_zodiac_id", 0).coerceIn(0, 12)
        set(value) = prefs.edit().putInt("selected_profile_zodiac_id", value.coerceIn(0, 12)).apply()

    var lumiTtsVolume: Float
        get() = prefs.getFloat("lumi_tts_volume", 0.85f).coerceIn(0.0f, 1.0f)
        set(value) = prefs.edit().putFloat("lumi_tts_volume", value.coerceIn(0.0f, 1.0f)).apply()

    var isLumiOutingEnabled: Boolean
        get() = prefs.getBoolean("is_lumi_outing_enabled", false)
        set(value) = prefs.edit().putBoolean("is_lumi_outing_enabled", value).apply()

    var isOutingVideoReadingOnly: Boolean
        get() = prefs.getBoolean("is_outing_video_reading_only", true)
        set(value) = prefs.edit().putBoolean("is_outing_video_reading_only", value).apply()

    var customGeminiSystemPrompt: String
        get() = prefs.getString("custom_gemini_system_prompt", "") ?: ""
        set(value) = prefs.edit().putString("custom_gemini_system_prompt", value).apply()

    var chatRetentionDays: Int
        get() = prefs.getInt("chat_retention_days", 7)
        set(value) = prefs.edit().putInt("chat_retention_days", value).apply()

    var lastDailyLumiBriefingDate: String
        get() = prefs.getString("last_daily_lumi_briefing_date", "") ?: ""
        set(value) = prefs.edit().putString("last_daily_lumi_briefing_date", value).apply()

    /**
     * 앱 업데이트 감지 및 1회성 웰컴 이벤트 체크 (versionCode 상승 감지)
     */
    fun checkAndTriggerUpdateWelcome(currentVersionCode: Int): Boolean {
        val lastCode = lastAppVersionCode
        return if (lastCode in 1..<currentVersionCode) {
            lastAppVersionCode = currentVersionCode
            true // 업데이트 웰컴 이벤트 1회성 발생!
        } else {
            if (lastCode == 0) lastAppVersionCode = currentVersionCode
            false
        }
    }
}
