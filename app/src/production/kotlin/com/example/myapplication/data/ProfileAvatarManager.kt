package com.example.myapplication.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages the user's selected 3D Lumi / Lumi Friends partner avatar (Option B: Collection-Unlocked).
 * - No.00 Original 3D Lumi + Starter 3 Lumi Friends (No.01..03) are unlocked from Day 1.
 * - Remaining 9 Lumi Friends (No.04..12) unlock automatically as they are collected in SnowmanGalleryManager.
 * - The selected partner powers BOTH the top-right profile avatar AND the living floating AI Coach!
 */
object ProfileAvatarManager {

    const val ORIGIN_LUMI_ID: Int = 0
    val STARTER_UNLOCKED_IDS: Set<Int> = setOf(ORIGIN_LUMI_ID, 1, 2, 3)

    private val _selectedZodiacId = MutableStateFlow(ORIGIN_LUMI_ID)
    val selectedZodiacId: StateFlow<Int> = _selectedZodiacId.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        val prefs = PreferencesManager(context.applicationContext)
        _selectedZodiacId.value = prefs.selectedProfileZodiacId.coerceIn(0, SnowmanGalleryManager.TOTAL_ZODIAC_THEMES)
        initialized = true
    }

    fun unlockedZodiacIds(collected: List<SnowmanCollectionItem>): Set<Int> {
        val collectedIds = collected.map { SnowmanGalleryManager.normalizeThemeId(it.themeId) }
        return STARTER_UNLOCKED_IDS + collectedIds
    }

    fun resolveEffectiveZodiacId(selectedId: Int, unlockedIds: Set<Int>): Int {
        if (selectedId == ORIGIN_LUMI_ID) return ORIGIN_LUMI_ID
        val normalized = SnowmanGalleryManager.normalizeThemeId(selectedId)
        return if (normalized in unlockedIds) normalized else ORIGIN_LUMI_ID
    }

    fun selectZodiac(context: Context, themeId: Int, unlockedIds: Set<Int>): Boolean {
        val target = if (themeId == ORIGIN_LUMI_ID) ORIGIN_LUMI_ID else SnowmanGalleryManager.normalizeThemeId(themeId)
        if (target !in unlockedIds) return false
        PreferencesManager(context.applicationContext).selectedProfileZodiacId = target
        _selectedZodiacId.value = target
        initialized = true
        return true
    }
}
