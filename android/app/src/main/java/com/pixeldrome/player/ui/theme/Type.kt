package com.pixeldrome.player.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Pixel typography — sizes on the 8px grid.
 *
 * TODO: drop the real pixel fonts into res/font and swap the families:
 *   - Press Start 2P  → PixelDisplayFont (headings, timers)
 *   - VT323           → PixelBodyFont (track names, meta)
 */
val PixelDisplayFont: FontFamily = FontFamily.Monospace
val PixelBodyFont: FontFamily = FontFamily.Monospace

val PixelTypography = Typography(
    // Big now-playing timer / hero numbers
    displaySmall = TextStyle(
        fontFamily = PixelDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
    ),
    // Screen titles
    headlineSmall = TextStyle(
        fontFamily = PixelDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 32.sp,
    ),
    // Section headers (ALL-CAPS)
    titleMedium = TextStyle(
        fontFamily = PixelDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 20.sp,
    ),
    // Body / track names
    bodyLarge = TextStyle(
        fontFamily = PixelBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    // Meta / caption
    bodyMedium = TextStyle(
        fontFamily = PixelBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    // Buttons, tabs
    labelLarge = TextStyle(
        fontFamily = PixelDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 20.sp,
    ),
)
