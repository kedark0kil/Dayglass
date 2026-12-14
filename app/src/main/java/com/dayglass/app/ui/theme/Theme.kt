package com.dayglass.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.dayglass.app.data.model.ThemeMode
import com.dayglass.app.data.model.UiStyle

val LocalDayglassPalette = staticCompositionLocalOf { DarkDayglassPalette }

@Composable
fun DayglassTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    uiStyle: UiStyle = UiStyle.NEUMORPHISM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val palette = if (isDark) DarkNeumorphicPalette else LightNeumorphicPalette

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.accentPurple,
            secondary = palette.accentBlue,
            tertiary = palette.accentTeal,
            background = palette.backgroundBase,
            surface = palette.glassSurfaceElevated,
            surfaceVariant = palette.glassSurface,
            onPrimary = palette.textPrimary,
            onSecondary = palette.textPrimary,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.glassBorder,
            outlineVariant = palette.neuLightShadow,
            error = palette.statusDanger
        )
    } else {
        lightColorScheme(
            primary = palette.accentPurple,
            secondary = palette.accentBlue,
            tertiary = palette.accentTeal,
            background = palette.backgroundBase,
            surface = palette.glassSurfaceElevated,
            surfaceVariant = palette.glassSurface,
            onPrimary = androidx.compose.ui.graphics.Color.White,
            onSecondary = androidx.compose.ui.graphics.Color.White,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.neuDarkShadow,
            outlineVariant = palette.glassBorder,
            error = palette.statusDanger
        )
    }

    CompositionLocalProvider(LocalDayglassPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DayglassTypography,
            content = content
        )
    }
}
