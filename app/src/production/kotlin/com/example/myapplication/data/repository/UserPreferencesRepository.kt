package com.example.myapplication.data.repository

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * UserPreferences repository adapter.
 * Empty string "" means "Auto-follow system language" so global non-Korean users
 * automatically see their own device language on first launch.
 */
object UserPreferencesRepository {

    private const val TAG = "UserPreferencesRepo"
    private const val PREF_LANG = "iris_fit_language_pref"

    private val _selectedLanguage = MutableStateFlow("")
    val selectedLanguage: StateFlow<String> = _selectedLanguage.asStateFlow()

    fun init(context: Context) {
        RepositoryLock.withLock {
            val prefs = context.getSharedPreferences(PREF_LANG, Context.MODE_PRIVATE)
            val lang = prefs.getString("key_language", "") ?: ""
            _selectedLanguage.value = lang
        }
    }

    fun saveSelectedLanguage(context: Context, langCode: String) {
        RepositoryLock.withLock {
            val clean = langCode.trim().lowercase()
            val prefs = context.getSharedPreferences(PREF_LANG, Context.MODE_PRIVATE)
            prefs.edit().putString("key_language", clean).apply()
            _selectedLanguage.value = clean
        }
    }

    suspend fun setLanguage(context: Context, langCode: String): Boolean = withContext(Dispatchers.IO) {
        RepositoryLock.withLock {
            val clean = langCode.trim().lowercase()
            val prefs = context.getSharedPreferences(PREF_LANG, Context.MODE_PRIVATE)
            var success = false
            var attempt = 0
            while (attempt < 3 && !success) {
                success = prefs.edit().putString("key_language", clean).commit()
                if (!success) {
                    attempt++
                    try { Thread.sleep(50) } catch (_: Exception) {}
                }
            }
            if (success) {
                _selectedLanguage.value = clean
            } else {
                Log.e(TAG, "Failed to commit language preference to disk after 3 attempts.")
            }
            success
        }
    }

    fun getSelectedLanguage(context: Context): String {
        return RepositoryLock.withLock {
            val prefs = context.getSharedPreferences(PREF_LANG, Context.MODE_PRIVATE)
            prefs.getString("key_language", "") ?: ""
        }
    }
}
