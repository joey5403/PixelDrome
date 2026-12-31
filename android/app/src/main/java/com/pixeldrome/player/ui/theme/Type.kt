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
 *   - pixel_display.ttf (display font): a MERGED font — Press Start 2P (Latin)
 *     + Fusion Pixel 12px zh_hans (CJK, SIL OFL) stitched into one typeface,
 *     so screen titles and section headers keep pixel glyphs for Chinese
 *     instead of falling back to the system sans.
 *   - pixel_body.ttf (body font): a MERGED font — VT323 (Latin) + Fusion Pixel
 *     12px zh_hans (CJK, SIL OFL) stitched into one typeface, so Latin keeps
 *     the CRT-terminal look while Chinese/Japanese falls through to pixel
 *     glyphs instead of the system sans. See scripts/build-fonts.sh to rebuild.
 *
 * Sizes on the 12px pixel grid: 24sp = 2×, 18sp = 1.5× — integer-ish scales
 * keep the pixel edges crisp.
 */
val PixelDisplayFont: FontFamily = FontFamily(Font(R.font.pixel_display))
val PixelBodyFont: FontFamily = FontFamily(Font(R.font.pixel_body))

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
    // Section headers
    titleMedium = TextStyle(
        fontFamily = PixelBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    // Track names
    bodyLarge = TextStyle(
        fontFamily = PixelBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    // Meta / captions
    bodyMedium = TextStyle(
        fontFamily = PixelBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    // Buttons and tabs use the narrower body glyphs at a readable size
    labelLarge = TextStyle(
        fontFamily = PixelBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
)
