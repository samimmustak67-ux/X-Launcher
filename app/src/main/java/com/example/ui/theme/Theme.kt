package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val XLauncherDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ConsoleObsidian,
    primaryContainer = PlayStationDeepBlue,
    onPrimaryContainer = TextWhitePrimary,
    secondary = NeonViolet,
    onSecondary = TextWhitePrimary,
    secondaryContainer = ConsoleSurfaceElevated,
    onSecondaryContainer = TextWhiteSecondary,
    tertiary = PlayStationBlue,
    background = ConsoleObsidian,
    onBackground = TextWhitePrimary,
    surface = ConsoleSurfaceDark,
    onSurface = TextWhitePrimary,
    surfaceVariant = ConsoleSurfaceElevated,
    onSurfaceVariant = TextWhiteSecondary,
    outline = GlassWhiteMedium,
    outlineVariant = GlassWhiteLow
)

@Composable
fun XLauncherTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = XLauncherDarkColorScheme,
        typography = Typography,
        content = content
    )
}
