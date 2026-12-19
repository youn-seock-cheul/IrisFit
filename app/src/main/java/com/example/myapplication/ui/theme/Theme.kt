package com.example.myapplication.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

private val IrisDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFFFFF), // 순수 흰색 (White Default)
    onPrimary = Color(0xFF101216),
    primaryContainer = Color(0xFF282E3A),
    onPrimaryContainer = Color(0xFFF1F5F9),
    secondary = Color(0xFFCBD5E1),
    onSecondary = Color(0xFF101216),
    secondaryContainer = Color(0xFF222732),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = IrisAccentDark,
    onTertiary = Color(0xFF442B12),
    tertiaryContainer = Color(0xFF604326),
    onTertiaryContainer = Color(0xFFFFDDBF),
    background = Color(0xFF101216),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF171A20),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF222732),
    onSurfaceVariant = Color(0xFFE2E8F0),
    outline = Color(0xFF384456),
    outlineVariant = Color(0xFF2B3442),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

private val IrisLightColorScheme = lightColorScheme(
    primary = IrisGreen,
    onPrimary = Color.White,
    primaryContainer = IrisGreenContainer,
    onPrimaryContainer = Color(0xFF123D31),
    secondary = IrisSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDFEAE3),
    onSecondaryContainer = Color(0xFF253A30),
    tertiary = IrisAccent,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF5E4D2),
    onTertiaryContainer = Color(0xFF38220C),
    background = IrisBackground,
    onBackground = IrisText,
    surface = IrisSurface,
    onSurface = IrisText,
    surfaceVariant = IrisSurfaceVariant,
    onSurfaceVariant = IrisTextVariant,
    outline = IrisOutline,
    outlineVariant = IrisOutlineVariant,
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

private data class TonePalette(
    val primary: Long, val primaryDark: Long,
    val container: Long, val containerDark: Long,
    val background: Long, val backgroundDark: Long,
    val variant: Long, val variantDark: Long
)

private val tonePalettes = mapOf(
    AppColorTone.WHITE to TonePalette(0xFF0F172A, 0xFFFFFFFF, 0xFFEAF0F7, 0xFF253042, 0xFFF2F5F9, 0xFF090C12, 0xFFE6ECF3, 0xFF222B3B),
    AppColorTone.GREEN to TonePalette(0xFF286452, 0xFF66D4B2, 0xFFDCEFE6, 0xFF1C4537, 0xFFF6F8F6, 0xFF0A0F0D, 0xFFEBF1ED, 0xFF203129),
    AppColorTone.BLUE to TonePalette(0xFF315F85, 0xFFA4CBEF, 0xFFDCEBF8, 0xFF234660, 0xFFF4F7FB, 0xFF0B111A, 0xFFE7EFF7, 0xFF233347),
    AppColorTone.LAVENDER to TonePalette(0xFF66558B, 0xFFD2C1F0, 0xFFEEE5FA, 0xFF43355D, 0xFFF8F6FB, 0xFF110E19, 0xFFEEE8F6, 0xFF2E253D),
    AppColorTone.PEACH to TonePalette(0xFF855336, 0xFFF2BC97, 0xFFFAE5D5, 0xFF543725, 0xFFFBF7F2, 0xFF150F0B, 0xFFF4EAE1, 0xFF34261E),
    AppColorTone.GRAY to TonePalette(0xFF52616B, 0xFFBBCBD5, 0xFFE3EAF0, 0xFF31414B, 0xFFF3F5F7, 0xFF0D1115, 0xFFE9EEF2, 0xFF263038)
)

fun irisColorScheme(tone: AppColorTone, dark: Boolean): ColorScheme {
    val base = if (dark) IrisDarkColorScheme else IrisLightColorScheme
    val palette = tonePalettes.getValue(tone)
    val primary = Color(if (dark) palette.primaryDark else palette.primary)
    val container = Color(if (dark) palette.containerDark else palette.container)
    val background = Color(if (dark) palette.backgroundDark else palette.background)
    val variant = Color(if (dark) palette.variantDark else palette.variant)
    val foreground = if (dark) Color(0xFFF1F5F9) else Color(0xFF1E242B)
    val onPrimary = if (dark) Color(0xFF111827) else Color.White
    val elevatedDarkSurface = lerp(background, variant, 0.65f)
    val darkOutlineVariant = lerp(variant, Color.White, 0.14f)
    val lightOutlineVariant = lerp(variant, primary, 0.14f)
    val themed = base.copy(
        primary = primary, onPrimary = onPrimary,
        primaryContainer = container, onPrimaryContainer = foreground,
        secondary = primary, onSecondary = onPrimary,
        secondaryContainer = container, onSecondaryContainer = foreground,
        tertiary = primary, onTertiary = onPrimary,
        tertiaryContainer = container, onTertiaryContainer = foreground,
        background = background, onBackground = foreground,
        surface = if (dark) elevatedDarkSurface else Color.White,
        onSurface = foreground,
        surfaceVariant = variant,
        onSurfaceVariant = if (dark) Color(0xFFCBD5E1) else Color(0xFF4B5563),
        outline = if (dark) Color(0xFF94A3B8) else Color(0xFF64748B),
        outlineVariant = if (dark) darkOutlineVariant else lightOutlineVariant,
        inverseSurface = foreground,
        inverseOnSurface = background,
        inversePrimary = Color(if (dark) palette.primary else palette.primaryDark)
    )
    return themed.copy(
        surfaceTint = themed.primary,
        surfaceBright = if (dark) themed.surfaceVariant else themed.surface,
        surfaceDim = if (dark) themed.background else themed.surfaceVariant,
        surfaceContainerLowest = themed.background,
        surfaceContainerLow = themed.surface,
        surfaceContainer = lerp(themed.surface, themed.surfaceVariant, 0.40f),
        surfaceContainerHigh = lerp(themed.surface, themed.surfaceVariant, 0.78f),
        surfaceContainerHighest = themed.surfaceVariant
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorTone: AppColorTone = AppColorTone.WHITE,
    content: @Composable () -> Unit
) {
    val colorScheme = irisColorScheme(colorTone, darkTheme)
    val view = LocalView.current
    if (!view.isInEditMode) {
        androidx.compose.runtime.SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            androidx.core.view.WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = com.example.myapplication.ui.theme.Typography,
        content = content
    )
}

@Composable
fun LegacyBatteryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) IrisDarkColorScheme else IrisLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        androidx.compose.runtime.SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            androidx.core.view.WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = com.example.myapplication.ui.theme.Typography,
        content = content
    )
}
