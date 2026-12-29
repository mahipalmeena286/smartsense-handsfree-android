package com.smartsense.handsfree.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.smartsense.handsfree.data.model.AppThemeMode

object SmartSenseColors {
    // Brand accents
    val NeonGreen = Color(0xFF18E076)
    val EmeraldDark = Color(0xFF0A8A49)
    val EmeraldMid = Color(0xFF10B862)
    val ElectricBlue = Color(0xFF1976FF)
    val DeepBlue = Color(0xFF0D4FD6)
    val VioletBright = Color(0xFF7244FF)
    val VioletDeep = Color(0xFF4C26CC)
    val CyanGlow = Color(0xFF28D6FF)
    val AmberWarn = Color(0xFFFFB52E)
    val CoralError = Color(0xFFFF5A5F)

    // Dark theme surfaces (inspired by SmartSense mockup)
    val DarkBg = Color(0xFF060D1E)
    val DarkSurface = Color(0xFF0D1B35)
    val DarkSurfaceElevated = Color(0xFF132547)
    val DarkBorder = Color(0xFF213866)
    val DarkTextPrimary = Color(0xFFF3F7FF)
    val DarkTextSecondary = Color(0xFF9FB2D6)

    // Light theme surfaces
    val LightBg = Color(0xFFF2F6FC)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceElevated = Color(0xFFE7EFFA)
    val LightBorder = Color(0xFFD0DEF2)
    val LightTextPrimary = Color(0xFF0C1A33)
    val LightTextSecondary = Color(0xFF4F6489)
}

private val DarkColorScheme = darkColorScheme(
    primary = SmartSenseColors.NeonGreen,
    onPrimary = Color(0xFF041C0F),
    secondary = SmartSenseColors.ElectricBlue,
    onSecondary = Color.White,
    tertiary = SmartSenseColors.VioletBright,
    onTertiary = Color.White,
    background = SmartSenseColors.DarkBg,
    onBackground = SmartSenseColors.DarkTextPrimary,
    surface = SmartSenseColors.DarkSurface,
    onSurface = SmartSenseColors.DarkTextPrimary,
    surfaceVariant = SmartSenseColors.DarkSurfaceElevated,
    onSurfaceVariant = SmartSenseColors.DarkTextSecondary,
    outline = SmartSenseColors.DarkBorder,
    error = SmartSenseColors.CoralError,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = SmartSenseColors.EmeraldMid,
    onPrimary = Color.White,
    secondary = SmartSenseColors.ElectricBlue,
    onSecondary = Color.White,
    tertiary = SmartSenseColors.VioletBright,
    onTertiary = Color.White,
    background = SmartSenseColors.LightBg,
    onBackground = SmartSenseColors.LightTextPrimary,
    surface = SmartSenseColors.LightSurface,
    onSurface = SmartSenseColors.LightTextPrimary,
    surfaceVariant = SmartSenseColors.LightSurfaceElevated,
    onSurfaceVariant = SmartSenseColors.LightTextSecondary,
    outline = SmartSenseColors.LightBorder,
    error = SmartSenseColors.CoralError,
    onError = Color.White
)

@Composable
fun SmartSenseTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = if (useDark) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colors,
        content = content
    )
}
