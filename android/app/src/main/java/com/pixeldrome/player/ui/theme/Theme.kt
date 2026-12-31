package com.pixeldrome.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
fun PixelDromeTheme(content: @Composable () -> Unit) {
    val colors = PixelPalette.colors
    val scheme = remember(colors) {
        val base = if (colors.light) lightColorScheme() else darkColorScheme()
        base.copy(
            primary = colors.amber,
            onPrimary = colors.amberInk,
            secondary = colors.cyan,
            onSecondary = colors.bg,
            tertiary = colors.lime,
            onTertiary = colors.bg,
            background = colors.bg,
            onBackground = colors.text,
            surface = colors.surface,
            onSurface = colors.text,
            surfaceVariant = colors.surfaceAlt,
            onSurfaceVariant = colors.textDim,
            surfaceContainer = colors.surface,
            surfaceContainerHigh = colors.surfaceAlt,
            surfaceContainerHighest = colors.surfaceAlt,
            outline = colors.controlOutline,
            outlineVariant = colors.outline,
            error = colors.magenta,
            onError = colors.bg,
        )
    }
    MaterialTheme(colorScheme = scheme, typography = PixelTypography, content = content)
}
