package com.example.myapplication

import com.example.myapplication.data.IrisChimePlayer
import com.example.myapplication.data.ProfileAvatarManager
import com.example.myapplication.data.SnowmanCollectionItem
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileAndChimeTest {

    @Test
    fun profileAvatar_defaultLumiOnly_locksAll12UntilCollected() {
        val emptyUnlocked = ProfileAvatarManager.unlockedZodiacIds(emptyList())
        assertEquals(setOf(0, 101, 102, 103, 104), emptyUnlocked)
        assertEquals(0, ProfileAvatarManager.resolveEffectiveZodiacId(1, emptyUnlocked))
        assertEquals(0, ProfileAvatarManager.resolveEffectiveZodiacId(7, emptyUnlocked))

        val collected = listOf(
            SnowmanCollectionItem(no = 1, themeId = 5, themeTitleKey = "snowman_theme_05_title", completedAtStr = "2026-12-16", friendsList = listOf("A")),
            SnowmanCollectionItem(no = 2, themeId = 12, themeTitleKey = "snowman_theme_12_title", completedAtStr = "2026-12-16", friendsList = listOf("B"))
        )
        val unlocked = ProfileAvatarManager.unlockedZodiacIds(collected)
        assertTrue(5 in unlocked)
        assertTrue(12 in unlocked)
        assertFalse(4 in unlocked)
        assertEquals(5, ProfileAvatarManager.resolveEffectiveZodiacId(5, unlocked))
        assertEquals(0, ProfileAvatarManager.resolveEffectiveZodiacId(4, unlocked))
    }

    @Test
    fun windChime_allFourChimes_synthesizeNonSilentSmoothWaveforms() {
        val buffers = listOf(
            IrisChimePlayer.generateStartChime(),
            IrisChimePlayer.generateLookFarChime(),
            IrisChimePlayer.generateLookNearChime(),
            IrisChimePlayer.generateCompleteChime()
        )
        buffers.forEach { pcm ->
            assertTrue("Buffer must be non-empty", pcm.size > 20_000)
            val peak = pcm.maxOf { abs(it.toInt()) }
            assertTrue("Chime peak should be clearly audible ($peak)", peak in 4_000..32_000)
            assertTrue("Chime tail must fade cleanly near zero", abs(pcm.last().toInt()) < 100)
        }
    }
}
