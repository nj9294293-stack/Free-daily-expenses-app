package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class HisabExtendedColors(
    val cardBorder: Color,
    val headerSurface: Color,
    val mutedText: Color,
    val subtleSurface: Color,
    val emeraldSoft: Color,
    val emeraldStrong: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val isDark: Boolean
)

private val LightExtendedColors = HisabExtendedColors(
    cardBorder = Slate200,
    headerSurface = Color(0xEBF8FAFC),
    mutedText = Slate500,
    subtleSurface = Slate100,
    emeraldSoft = Emerald50,
    emeraldStrong = Emerald700,
    warning = Amber500,
    warningSoft = Amber100,
    danger = Rose500,
    dangerSoft = Rose100,
    heroStart = Emerald900,
    heroEnd = Color(0xFF046C4E),
    isDark = false
)

private val DarkExtendedColors = HisabExtendedColors(
    cardBorder = Color(0xFF1E293B),
    headerSurface = Color(0xEB0B1120),
    mutedText = Slate400,
    subtleSurface = Color(0xFF1E293B),
    emeraldSoft = Color(0xFF064E3B).copy(alpha = 0.45f),
    emeraldStrong = Emerald500,
    warning = Color(0xFFFBBF24),
    warningSoft = Amber900.copy(alpha = 0.45f),
    danger = Color(0xFFFB7185),
    dangerSoft = Rose900.copy(alpha = 0.45f),
    heroStart = Color(0xFF064E3B),
    heroEnd = Color(0xFF0F172A),
    isDark = true
)

val LocalHisabColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = Emerald600,
    onPrimary = Color.White,
    primaryContainer = Emerald100,
    onPrimaryContainer = Emerald900,
    secondary = Teal500,
    onSecondary = Color.White,
    secondaryContainer = Slate100,
    onSecondaryContainer = Slate800,
    tertiary = Sky500,
    onTertiary = Color.White,
    background = Slate50,
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Slate50,
    surfaceContainer = Slate100,
    surfaceContainerHigh = Color(0xFFE9EFF5),
    surfaceContainerHighest = Slate200,
    outline = Slate300,
    outlineVariant = Slate200,
    error = Rose500,
    onError = Color.White,
    errorContainer = Rose100,
    onErrorContainer = Rose900
)

private val DarkColorScheme = darkColorScheme(
    primary = Emerald500,
    onPrimary = Emerald950,
    primaryContainer = Color(0xFF065F46),
    onPrimaryContainer = Emerald100,
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Slate800,
    onSecondaryContainer = Slate200,
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF082F49),
    background = Color(0xFF0B1120),
    onBackground = Slate50,
    surface = Slate900,
    onSurface = Slate50,
    surfaceVariant = Slate800,
    onSurfaceVariant = Slate300,
    surfaceContainerLowest = Color(0xFF070C17),
    surfaceContainerLow = Slate900,
    surfaceContainer = Color(0xFF131D31),
    surfaceContainerHigh = Color(0xFF18243A),
    surfaceContainerHighest = Slate800,
    outline = Slate600,
    outlineVariant = Slate800,
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519),
    errorContainer = Rose900,
    onErrorContainer = Rose100
)

private val HisabShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HisabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalHisabColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = HisabShapes,
            content = content
        )
    }
}

object HisabThemeExtras {
    val colors: HisabExtendedColors
        @Composable
        get() = LocalHisabColors.current
}
