package com.example.myapplication.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.example.myapplication.R

data class AppIconTheme(
    val index: Int,
    val aliasName: String,
    val title: String,
    val description: String,
    @param:DrawableRes val launcherIconRes: Int,
    @param:DrawableRes val backgroundRes: Int,
    @param:DrawableRes val foregroundRes: Int,
    val tierBadge: String = "BASE",
    val tierAccentHex: Long = 0xFF286452,
    val titleKey: String = "icon_theme_${index}_title",
    val descKey: String = "icon_theme_${index}_desc"
)

object DynamicIconManager {

    val iconThemes = listOf(
        AppIconTheme(
            index = 1,
            aliasName = "com.example.myapplication.MainActivityDefault",
            title = "오피셜 에메랄드",
            description = "시그니처 에메랄드 오라 엠블럼",
            launcherIconRes = R.drawable.ic_launcher_theme_1,
            backgroundRes = R.drawable.ic_launcher_irisfit_background,
            foregroundRes = R.drawable.ic_launcher_irisfit_foreground,
            tierBadge = "BASE",
            tierAccentHex = 0xFF286452
        ),
        AppIconTheme(
            index = 2,
            aliasName = "com.example.myapplication.MainActivityTired",
            title = "미드나잇 문",
            description = "달빛 실버 & 딥 네이비 엠블럼",
            launcherIconRes = R.drawable.ic_launcher_theme_2,
            backgroundRes = R.drawable.ic_launcher_bg_theme_2,
            foregroundRes = R.drawable.ic_launcher_foreground_2_tired,
            tierBadge = "CALM",
            tierAccentHex = 0xFF38BDF8
        ),
        AppIconTheme(
            index = 3,
            aliasName = "com.example.myapplication.MainActivityFire",
            title = "앰버 던",
            description = "선라이즈 앰버 & 웜 골드 엠블럼",
            launcherIconRes = R.drawable.ic_launcher_theme_3,
            backgroundRes = R.drawable.ic_launcher_bg_theme_3,
            foregroundRes = R.drawable.ic_launcher_foreground_3_fire,
            tierBadge = "WARM",
            tierAccentHex = 0xFFF59E0B
        ),
        AppIconTheme(
            index = 4,
            aliasName = "com.example.myapplication.MainActivityGold",
            title = "로즈 쿼츠",
            description = "벨벳 로즈 & 진주 엠블럼",
            launcherIconRes = R.drawable.ic_launcher_theme_4,
            backgroundRes = R.drawable.ic_launcher_bg_theme_4,
            foregroundRes = R.drawable.ic_launcher_foreground_4_gold,
            tierBadge = "CHIC",
            tierAccentHex = 0xFFEC4899
        ),
        AppIconTheme(
            index = 5,
            aliasName = "com.example.myapplication.MainActivityCyber",
            title = "옵시디언 24K 골드",
            description = "매트 블랙 & 24K 골드 베젤 에디션",
            launcherIconRes = R.drawable.ic_launcher_theme_5,
            backgroundRes = R.drawable.ic_launcher_bg_theme_5,
            foregroundRes = R.drawable.ic_launcher_foreground_5_cyber,
            tierBadge = "PRO",
            tierAccentHex = 0xFFEAB308
        ),
        AppIconTheme(
            index = 6,
            aliasName = "com.example.myapplication.MainActivityBlink",
            title = "사파이어 프리즘",
            description = "로열 사파이어 & 듀얼 아쿠아 오라",
            launcherIconRes = R.drawable.ic_launcher_theme_6,
            backgroundRes = R.drawable.ic_launcher_bg_theme_6,
            foregroundRes = R.drawable.ic_launcher_foreground_6_blink,
            tierBadge = "RARE",
            tierAccentHex = 0xFF2563EB
        ),
        AppIconTheme(
            index = 7,
            aliasName = "com.example.myapplication.MainActivityEmerald",
            title = "아메지스트 크리스탈",
            description = "로열 바이올렛 & 크리스탈 스파클",
            launcherIconRes = R.drawable.ic_launcher_theme_7,
            backgroundRes = R.drawable.ic_launcher_bg_theme_7,
            foregroundRes = R.drawable.ic_launcher_foreground_7_emerald,
            tierBadge = "RARE",
            tierAccentHex = 0xFF9333EA
        ),
        AppIconTheme(
            index = 8,
            aliasName = "com.example.myapplication.MainActivityAmethyst",
            title = "오로라 보레알리스",
            description = "극광 프리즘 3색 베젤 에디션",
            launcherIconRes = R.drawable.ic_launcher_theme_8,
            backgroundRes = R.drawable.ic_launcher_bg_theme_8,
            foregroundRes = R.drawable.ic_launcher_foreground_8_amethyst,
            tierBadge = "EPIC",
            tierAccentHex = 0xFF14B8A6
        ),
        AppIconTheme(
            index = 9,
            aliasName = "com.example.myapplication.MainActivityRuby",
            title = "루비 소버린",
            description = "황실 크림슨 & 로열 크라운 크레스트",
            launcherIconRes = R.drawable.ic_launcher_theme_9,
            backgroundRes = R.drawable.ic_launcher_bg_theme_9,
            foregroundRes = R.drawable.ic_launcher_foreground_9_ruby,
            tierBadge = "EPIC",
            tierAccentHex = 0xFFE11D48
        ),
        AppIconTheme(
            index = 10,
            aliasName = "com.example.myapplication.MainActivityGalaxy",
            title = "셀레스티얼 시리우스",
            description = "마스터 플라티넘-골드 천체 크로노미터",
            launcherIconRes = R.drawable.ic_launcher_theme_10,
            backgroundRes = R.drawable.ic_launcher_bg_theme_10,
            foregroundRes = R.drawable.ic_launcher_foreground_10_galaxy,
            tierBadge = "MASTER",
            tierAccentHex = 0xFFFACC15
        )
    )

    /**
     * Reads the actual currently-enabled launcher alias from PackageManager (including
     * COMPONENT_ENABLED_STATE_DEFAULT for MainActivityDefault) so the in-app Sanctuary
     * always matches the user's home screen icon 1:1.
     */
    fun getActiveIconIndex(context: Context): Int {
        val pm = context.packageManager
        for (theme in iconThemes) {
            try {
                val state = pm.getComponentEnabledSetting(ComponentName(context, theme.aliasName))
                if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                    return theme.index
                }
                if (theme.index == 1 && state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) {
                    return 1
                }
            } catch (_: Exception) {}
        }
        return PreferencesManager(context).selectedAppIconIndex
    }

    /**
     * Safe 2-phase launcher alias switch:
     * 1. Enables the target alias FIRST (preventing transient 0-icon launcher state).
     * 2. Disables ONLY currently enabled/default non-target aliases (avoiding 10 redundant broadcasts).
     */
    fun switchAppIcon(context: Context, targetThemeIndex: Int) {
        val pm = context.packageManager
        val selectedTheme = iconThemes.find { it.index == targetThemeIndex } ?: iconThemes[0]
        try {
            PreferencesManager(context).selectedAppIconIndex = selectedTheme.index
        } catch (_: Exception) {}

        // Phase 1: Enable target alias FIRST
        try {
            val targetComp = ComponentName(context, selectedTheme.aliasName)
            val currentState = pm.getComponentEnabledSetting(targetComp)
            if (currentState != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                pm.setComponentEnabledSetting(
                    targetComp,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            return
        }

        // Phase 2: Disable only previously active non-target aliases
        iconThemes.forEach { theme ->
            if (theme.index == selectedTheme.index) return@forEach
            try {
                val comp = ComponentName(context, theme.aliasName)
                val state = pm.getComponentEnabledSetting(comp)
                val isCurrentlyActive = state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                    (theme.index == 1 && state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
                if (isCurrentlyActive) {
                    pm.setComponentEnabledSetting(
                        comp,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
