package com.pixeldrome.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val PixelColorScheme = darkColorScheme(
    primary = PixelAmber,
    onPrimary = PixelAmberInk,
    secondary = PixelCyan,
    onSecondary = PixelBg,
    tertiary = PixelMagenta,
    onTertiary = PixelBg,
    background = PixelBg,
    onBackground = PixelText,
    surface = PixelSurface,
    onSurface = PixelText,
    surfaceVariant = PixelSurfaceAlt,
    onSurfaceVariant = PixelTextDim,
    outline = PixelOutline,
    error = PixelMagenta,
    onError = PixelBg,
)

@Composable
fun PixelDromeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PixelColorScheme,
        typography = PixelTypography,
        content = content,
    )
}
