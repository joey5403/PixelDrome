package com.pixeldrome.player.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pixeldrome.player.R

/**
 * Pixel typography — 16-bit arcade cabinet.
 *   - Press Start 2P (display font): square glyphs, very wide → keep sizes small
 *   - VT323 (body font): condensed CRT terminal face → needs larger sizes
 */
val PixelDisplayFont: FontFamily = FontFamily(Font(R.font.press_start_2p))
val PixelBodyFont: FontFamily = FontFamily(Font(R.font.vt323))

val PixelTypography = Typography(
    // Now-playing timers / hero numbers
    displaySmall = TextStyle(
        fontFamily = PixelDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 32.sp,
    ),
    // Screen titles (ALL-CAPS)
    headlineSmall = TextStyle(
        fontFamily = PixelDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    // Section headers (ALL-CAPS)
    titleMedium = TextStyle(
        fontFamily = PixelDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 9.sp,
        lineHeight = 16.sp,
    ),
    // Track names
    bodyLarge = TextStyle(
        fontFamily = PixelBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    // Meta / captions
    bodyMedium = TextStyle(
        fontFamily = PixelBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    // Buttons, tabs
    labelLarge = TextStyle(
        fontFamily = PixelDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 9.sp,
        lineHeight = 14.sp,
    ),
)
