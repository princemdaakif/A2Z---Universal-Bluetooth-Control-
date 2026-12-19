package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MatteDarkColorScheme = darkColorScheme(
    primary = AccentTeal,
    onPrimary = AccentTealText,
    primaryContainer = AccentTealDim,
    onPrimaryContainer = AccentTeal,
    secondary = SecondarySlate,
    onSecondary = TextPrimary,
    secondaryContainer = SecondarySlateContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = AccentTeal,
    onTertiary = AccentTealText,
    background = MatteBackground,
    onBackground = TextPrimary,
    surface = MatteSurface,
    onSurface = TextPrimary,
    surfaceVariant = MatteSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = MatteBackground,
    surfaceContainerLow = MatteSurfaceNav,
    surfaceContainer = MatteSurface,
    surfaceContainerHigh = MatteSurfaceElevated,
    surfaceContainerHighest = MatteSurfaceElevated,
    outline = MatteDivider,
    outlineVariant = MatteDivider,
    error = StatusError,
    onError = MatteBackground,
    errorContainer = StatusErrorContainer,
    onErrorContainer = StatusError
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun A2ZAudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MatteDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}

@Composable
fun ERDControlTheme(content: @Composable () -> Unit) = A2ZAudioTheme(content)
