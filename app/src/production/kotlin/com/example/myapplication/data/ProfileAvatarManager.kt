package com.example.myapplication.data

import android.content.Context
import com.example.myapplication.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages the user's selected 3D Lumi / Lumi Friends partner avatar (Collection-Unlocked).
 * - No.00 Original 3D Lumi and 4 Lumi Mood styles (101..104) are unlocked from Day 1.
 * - All 12 Lumi Friends (No.01..12) start LOCKED and unlock automatically as they are collected in SnowmanGalleryManager.
 * - The selected partner powers BOTH the top-right profile avatar AND the living floating AI Coach!
 */
object ProfileAvatarManager {

    const val ORIGIN_LUMI_ID: Int = 0
    const val LUMI_MOOD_1: Int = 101
    const val LUMI_MOOD_2: Int = 102
    const val LUMI_MOOD_3: Int = 103
    const val LUMI_MOOD_4: Int = 104
    val MOOD_AVATAR_IDS: List<Int> = listOf(LUMI_MOOD_1, LUMI_MOOD_2, LUMI_MOOD_3, LUMI_MOOD_4)
    val STARTER_UNLOCKED_IDS: Set<Int> = setOf(
        ORIGIN_LUMI_ID,
        LUMI_MOOD_1,
        LUMI_MOOD_2,
        LUMI_MOOD_3,
        LUMI_MOOD_4
    )

    private val _selectedZodiacId = MutableStateFlow(ORIGIN_LUMI_ID)
    val selectedZodiacId: StateFlow<Int> = _selectedZodiacId.asStateFlow()

    @Volatile
    private var initialized = false

    fun sanitizeAvatarId(id: Int): Int = when {
        id == ORIGIN_LUMI_ID -> ORIGIN_LUMI_ID
        id in LUMI_MOOD_1..LUMI_MOOD_4 -> id
        id in 1..SnowmanGalleryManager.TOTAL_ZODIAC_THEMES -> id
        else -> ORIGIN_LUMI_ID
    }

    fun moodDrawableResOrNull(themeId: Int): Int? = when (themeId) {
        LUMI_MOOD_1 -> R.drawable.lumi_mood_1_optimal
        LUMI_MOOD_2 -> R.drawable.lumi_mood_2_caution
        LUMI_MOOD_3 -> R.drawable.lumi_mood_3_warning
        LUMI_MOOD_4 -> R.drawable.lumi_mood_4_danger
        else -> null
    }

    fun moodTitleKey(themeId: Int): String = when (themeId) {
        LUMI_MOOD_1 -> "lumi_mood_1_title"
        LUMI_MOOD_2 -> "lumi_mood_2_title"
        LUMI_MOOD_3 -> "lumi_mood_3_title"
        LUMI_MOOD_4 -> "lumi_mood_4_title"
        else -> "snowman_origin_lumi_title"
    }

    fun init(context: Context) {
        if (initialized) return
        val prefs = PreferencesManager(context.applicationContext)
        _selectedZodiacId.value = sanitizeAvatarId(prefs.selectedProfileZodiacId)
        initialized = true
    }

    fun unlockedZodiacIds(collected: List<SnowmanCollectionItem>): Set<Int> {
        val collectedIds = collected.map { SnowmanGalleryManager.normalizeThemeId(it.themeId) }
        return STARTER_UNLOCKED_IDS + collectedIds
    }

    fun resolveEffectiveZodiacId(selectedId: Int, unlockedIds: Set<Int>): Int {
        if (selectedId == ORIGIN_LUMI_ID || selectedId in LUMI_MOOD_1..LUMI_MOOD_4) return selectedId
        val normalized = SnowmanGalleryManager.normalizeThemeId(selectedId)
        return if (normalized in unlockedIds) normalized else ORIGIN_LUMI_ID
    }

    fun selectZodiac(context: Context, themeId: Int, unlockedIds: Set<Int>): Boolean {
        val target = when {
            themeId == ORIGIN_LUMI_ID || themeId in LUMI_MOOD_1..LUMI_MOOD_4 -> themeId
            else -> SnowmanGalleryManager.normalizeThemeId(themeId)
        }
        if (target !in unlockedIds) return false
        PreferencesManager(context.applicationContext).selectedProfileZodiacId = target
        _selectedZodiacId.value = target
        initialized = true
        return true
    }
}
