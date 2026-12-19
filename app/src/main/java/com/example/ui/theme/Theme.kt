package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CyberDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = CyberVoidBlack,
    primaryContainer = CyberCardElevated,
    onPrimaryContainer = NeonCyan,
    secondary = ElectricPurple,
    onSecondary = CyberTextPrimary,
    secondaryContainer = ColorTokens.PurpleContainer,
    onSecondaryContainer = CyberTextPrimary,
    tertiary = CyberMagenta,
    onTertiary = CyberTextPrimary,
    background = CyberVoidBlack,
    onBackground = CyberTextPrimary,
    surface = CyberAmoledSurface,
    onSurface = CyberTextPrimary,
    surfaceVariant = CyberCardSurface,
    onSurfaceVariant = CyberTextSecondary,
    outline = CyberOutline,
    outlineVariant = ColorTokens.SubtleOutline,
    error = CyberCrimson,
    onError = CyberTextPrimary
)

private object ColorTokens {
    val PurpleContainer = androidx.compose.ui.graphics.Color(0xFF26103C)
    val SubtleOutline = androidx.compose.ui.graphics.Color(0xFF152038)
}

val CyberShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ERDControlTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CyberDarkColorScheme,
        typography = AppTypography,
        shapes = CyberShapes,
        content = content
    )
}
