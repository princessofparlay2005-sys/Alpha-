package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorTokenHighest = androidx.compose.ui.graphics.Color(0xFF393244)

private val SacredDarkColorScheme = darkColorScheme(
    primary = TempleGold,
    onPrimary = OnTempleGold,
    primaryContainer = TempleGoldDark,
    onPrimaryContainer = TempleGoldBright,
    secondary = SkyTurquoise,
    onSecondary = OnSkyTurquoise,
    secondaryContainer = SkyTurquoiseDark,
    onSecondaryContainer = SkyTurquoiseBright,
    tertiary = EmberCrimson,
    onTertiary = OnEmberCrimson,
    tertiaryContainer = EmberCrimsonDark,
    onTertiaryContainer = EmberCrimsonSoft,
    background = ObsidianCanvas,
    onBackground = ParchmentWhite,
    surface = ObsidianSurface,
    onSurface = ParchmentWhite,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = ParchmentMuted,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianElevated,
    surfaceContainerHigh = ObsidianHigh,
    surfaceContainerHighest = ColorTokenHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSoft,
    error = EmberCrimson,
    onError = OnEmberCrimson,
    errorContainer = EmberCrimsonDark,
    onErrorContainer = EmberCrimsonSoft,
)

private val SacredShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SacredScalesTheme(
    content: @Composable () -> Unit,
) {
    // Sacred Scales commits to the atmospheric Obsidian Sanctum dark theme for maximum mythic immersion.
    MaterialTheme(
        colorScheme = SacredDarkColorScheme,
        typography = SacredScalesTypography,
        shapes = SacredShapes,
        content = content,
    )
}
