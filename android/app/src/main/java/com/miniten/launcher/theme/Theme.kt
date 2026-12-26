package com.miniten.launcher.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ForestDarkColorScheme = darkColorScheme(
    primary = MinitenColors.EmeraldPrimary,
    onPrimary = MinitenColors.ForestObsidian,
    primaryContainer = MinitenColors.EmeraldDeep,
    onPrimaryContainer = MinitenColors.TextPrimary,
    secondary = MinitenColors.GrassHighlight,
    onSecondary = MinitenColors.ForestObsidian,
    background = MinitenColors.ForestObsidian,
    onBackground = MinitenColors.TextPrimary,
    surface = MinitenColors.ForestSurface,
    onSurface = MinitenColors.TextPrimary,
    surfaceVariant = MinitenColors.ForestElevated,
    onSurfaceVariant = MinitenColors.TextSecondary,
    outline = MinitenColors.ForestBorder,
    error = MinitenColors.CoralDanger
)

private val MinitenShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp)
)

@Composable
fun MinitenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ForestDarkColorScheme,
        typography = MinitenTypography,
        shapes = MinitenShapes,
        content = content
    )
}
