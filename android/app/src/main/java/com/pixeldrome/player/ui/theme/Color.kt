package com.pixeldrome.player.ui.theme

import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * The full PixelDrome palette. Tokens below read [PixelPalette.colors] —
 * snapshot state — so switching palette (pixel ⇄ system dynamic color)
 * recolors the whole UI with zero call-site changes. The pixel grid, borders
 * and type never change; only colors do (docs/DESIGN.md).
 */
data class PixelColors(
    // core (dark CRT)
    val bg: Color = Color(0xFF0D0E14),
    val surface: Color = Color(0xFF161822),
    val surfaceAlt: Color = Color(0xFF1E2130),
    val outline: Color = Color(0xFF2E3247),
    val text: Color = Color(0xFFEDEAF5),
    val textDim: Color = Color(0xFF8A87A0),
    // arcade accents
    val amber: Color = Color(0xFFFFB454),
    val amberDark: Color = Color(0xFF7A4E12),
    val amberInk: Color = Color(0xFF1A1200),
    val cyan: Color = Color(0xFF5CE1E6),
    val magenta: Color = Color(0xFFFF5C8A),
    val lime: Color = Color(0xFFB4F461),
    val red: Color = Color(0xFFE5484D),
)

/** Holds the active palette; change it to reskin the app instantly. */
object PixelPalette {
    var colors: PixelColors by mutableStateOf(PixelColors())
}

/** Material You (monet) palette mapped onto the pixel tokens — API 31+. */
fun monetPixelColors(context: android.content.Context): PixelColors? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val s = dynamicDarkColorScheme(context)
    return PixelColors(
        bg = s.background,
        surface = s.surface,
        surfaceAlt = s.surfaceVariant,
        outline = s.outline,
        text = s.onBackground,
        textDim = s.onSurfaceVariant,
        amber = s.primary,
        amberDark = s.primaryContainer,
        amberInk = s.onPrimary,
        cyan = s.secondary,
        magenta = s.error,
        lime = s.tertiary,
        red = s.error,
    )
}

// --- Core (dark UI) ---
val PixelBg: Color get() = PixelPalette.colors.bg
val PixelSurface: Color get() = PixelPalette.colors.surface
val PixelSurfaceAlt: Color get() = PixelPalette.colors.surfaceAlt
val PixelOutline: Color get() = PixelPalette.colors.outline
val PixelText: Color get() = PixelPalette.colors.text
val PixelTextDim: Color get() = PixelPalette.colors.textDim

// --- Arcade accents ---
val PixelAmber: Color get() = PixelPalette.colors.amber
val PixelAmberDark: Color get() = PixelPalette.colors.amberDark
val PixelAmberInk: Color get() = PixelPalette.colors.amberInk
val PixelCyan: Color get() = PixelPalette.colors.cyan
val PixelMagenta: Color get() = PixelPalette.colors.magenta
val PixelLime: Color get() = PixelPalette.colors.lime
val PixelRed: Color get() = PixelPalette.colors.red
