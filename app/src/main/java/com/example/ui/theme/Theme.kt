package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.preferences.AppThemeMode

private val ChronoXDarkColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = OnElectricViolet,
    primaryContainer = DeepRoyalPurple,
    onPrimaryContainer = SoftLavender,
    secondary = MutedLavender,
    onSecondary = OnElectricViolet,
    secondaryContainer = ObsidianSurfaceContainerHigh,
    onSecondaryContainer = SoftLavender,
    tertiary = CyanPulse,
    onTertiary = OnCyanPulse,
    tertiaryContainer = Color(0xFF103444),
    onTertiaryContainer = Color(0xFFCFFAFE),
    background = ObsidianBackground,
    onBackground = SoftLavender,
    surface = ObsidianSurface,
    onSurface = SoftLavender,
    surfaceVariant = ObsidianSurfaceContainer,
    onSurfaceVariant = DuskSlate,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSurfaceContainerLow,
    surfaceContainer = ObsidianSurfaceContainer,
    surfaceContainerHigh = ObsidianSurfaceContainerHigh,
    surfaceContainerHighest = ObsidianSurfaceContainerHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = CoralAlert,
    onError = OnCoralAlert
)

private val ChronoXLightColorScheme = lightColorScheme(
    primary = RoyalAmethyst,
    onPrimary = OnRoyalAmethyst,
    primaryContainer = LightLavenderContainer,
    onPrimaryContainer = DeepIndigoInk,
    secondary = LightSlateText,
    onSecondary = Color.White,
    secondaryContainer = PearlSurfaceContainer,
    onSecondaryContainer = DeepIndigoInk,
    tertiary = DeepCyan,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCFFAFE),
    onTertiaryContainer = Color(0xFF083344),
    background = PearlBackground,
    onBackground = DeepIndigoInk,
    surface = PearlSurface,
    onSurface = DeepIndigoInk,
    surfaceVariant = PearlSurfaceContainer,
    onSurfaceVariant = LightSlateText,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = PearlSurfaceContainerLow,
    surfaceContainer = PearlSurfaceContainer,
    surfaceContainerHigh = PearlSurfaceContainerHigh,
    surfaceContainerHighest = PearlSurfaceContainerHighest,
    outline = PearlOutline,
    outlineVariant = PearlOutlineVariant,
    error = CrimsonAlert,
    onError = Color.White
)

val ChronoXShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ChronoXTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) ChronoXDarkColorScheme else ChronoXLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ChronoXTypography,
        shapes = ChronoXShapes,
        content = content
    )
}
