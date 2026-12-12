package com.example.myapplication.data.repository

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * UserPreferences 데이터 레이어 싱글톤 어댑터 (UserPreferencesRepository)
 *
 * 담당 저장소 (100% 원위치 보존):
 * 1. "iris_fit_language_pref" (선택 언어)
 * 2. "break_reminder" (휴식 알림)
 * 3. "care_reminder" (케어 알림)
 * 4. "iris_session_timer_v1" (세션 타이머)
 */
object UserPreferencesRepository {

    private const val TAG = "UserPreferencesRepo"
    private const val PREF_LANG = "iris_fit_language_pref"
    private const val PREF_BREAK = "break_reminder"
    private const val PREF_CARE = "care_reminder"
    private const val PREF_SESSION = "iris_session_timer_v1"

    private val _selectedLanguage = MutableStateFlow("ko")
    val selectedLanguage: StateFlow<String> = _selectedLanguage.asStateFlow()

    fun init(context: Context) {
        RepositoryLock.withLock {
            val prefs = context.getSharedPreferences(PREF_LANG, Context.MODE_PRIVATE)
            val lang = prefs.getString("key_language", "ko") ?: "ko"
            _selectedLanguage.value = lang.ifEmpty { "ko" }
        }
    }

    suspend fun setLanguage(context: Context, langCode: String): Boolean = withContext(Dispatchers.IO) {
        RepositoryLock.withLock {
            val prefs = context.getSharedPreferences(PREF_LANG, Context.MODE_PRIVATE)
            var success = false
            var attempt = 0
            while (attempt < 3 && !success) {
                success = prefs.edit().putString("key_language", langCode).commit()
                if (!success) {
                    attempt++
                    try { Thread.sleep(50) } catch (_: Exception) {}
                }
            }
            if (success) {
                _selectedLanguage.value = langCode
            } else {
                Log.e(TAG, "Failed to commit language preference to disk after 3 attempts.")
            }
            success
        }
    }

    fun getSelectedLanguage(context: Context): String {
        return RepositoryLock.withLock {
            val prefs = context.getSharedPreferences(PREF_LANG, Context.MODE_PRIVATE)
            val lang = prefs.getString("key_language", "ko") ?: "ko"
            lang.ifEmpty { "ko" }
        }
    }
}
