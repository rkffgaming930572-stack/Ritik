package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ApertureDarkColorScheme = darkColorScheme(
    primary = TungstenAmber,
    onPrimary = ObsidianBlack,
    primaryContainer = TungstenAmberDim,
    onPrimaryContainer = TungstenAmber,
    secondary = Alabaster,
    onSecondary = ObsidianBlack,
    secondaryContainer = DarkroomElevated,
    onSecondaryContainer = Alabaster,
    tertiary = OpticalMint,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = Alabaster,
    surface = DarkroomSurface,
    onSurface = Alabaster,
    surfaceVariant = DarkroomElevated,
    onSurfaceVariant = AlabasterMuted,
    outline = DarkroomBorder,
    error = CinemaRed,
    onError = Alabaster,
)

private val ApertureShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun ApertureTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ApertureDarkColorScheme,
        typography = AppTypography,
        shapes = ApertureShapes,
        content = content,
    )
}
