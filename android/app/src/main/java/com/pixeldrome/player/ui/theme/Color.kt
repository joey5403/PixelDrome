package com.pixeldrome.player.ui.theme

import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/** Semantic colors shared by Compose, the widget and the wallpaper. */
data class PixelColors(
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val outline: Color,
    val controlOutline: Color,
    val text: Color,
    val textDim: Color,
    val amber: Color,
    val amberInk: Color,
    val amberDark: Color,
    val cyan: Color,
    val lime: Color,
    val magenta: Color,
    val red: Color,
    val light: Boolean = false,
)

private val amber = PixelColors(
    bg = Color(0xFF0D0E14),
    surface = Color(0xFF171923),
    surfaceAlt = Color(0xFF222636),
    outline = Color(0xFF34384B),
    controlOutline = Color(0xFF747D99),
    text = Color(0xFFF5F3FC),
    textDim = Color(0xFFB1B4CA),
    amber = Color(0xFFFFB454),
    amberInk = Color(0xFF211405),
    amberDark = Color(0xFF804918),
    cyan = Color(0xFF5CE1E6),
    lime = Color(0xFFB4F461),
    magenta = Color(0xFFFF81A0),
    red = Color(0xFFFF6074),
)

fun PixelTheme.presetColors(): PixelColors = when (this) {
    PixelTheme.AMBER, PixelTheme.SYSTEM -> amber
    PixelTheme.OCEAN -> PixelColors(
        bg = Color(0xFF07151F),
        surface = Color(0xFF102330),
        surfaceAlt = Color(0xFF193447),
        outline = Color(0xFF24465B),
        controlOutline = Color(0xFF678DA4),
        text = Color(0xFFEAF8FF),
        textDim = Color(0xFFAAC8D7),
        amber = Color(0xFF65E1FF),
        amberInk = Color(0xFF032430),
        amberDark = Color(0xFF175F78),
        cyan = Color(0xFFBFA5FF),
        lime = Color(0xFF79F4BA),
        magenta = Color(0xFFFF9A88),
        red = Color(0xFFFF657E),
    )
    PixelTheme.BERRY -> PixelColors(
        bg = Color(0xFF1B1022),
        surface = Color(0xFF2A1832),
        surfaceAlt = Color(0xFF3D2545),
        outline = Color(0xFF53385C),
        controlOutline = Color(0xFF9875A4),
        text = Color(0xFFFFF0F9),
        textDim = Color(0xFFD5B6D9),
        amber = Color(0xFFFFA5D5),
        amberInk = Color(0xFF310F25),
        amberDark = Color(0xFF8C3968),
        cyan = Color(0xFF9FE4FF),
        lime = Color(0xFFC5F787),
        magenta = Color(0xFFFFB595),
        red = Color(0xFFFF647C),
    )
    PixelTheme.GREEN -> PixelColors(
        bg = Color(0xFF0B170F),
        surface = Color(0xFF15261B),
        surfaceAlt = Color(0xFF233923),
        outline = Color(0xFF385037),
        controlOutline = Color(0xFF76936C),
        text = Color(0xFFE7F7D4),
        textDim = Color(0xFFB5CDA8),
        amber = Color(0xFFB9ED75),
        amberInk = Color(0xFF13230E),
        amberDark = Color(0xFF4F7129),
        cyan = Color(0xFFF7D775),
        lime = Color(0xFF80F3CB),
        magenta = Color(0xFFFFA791),
        red = Color(0xFFFF737C),
    )
    PixelTheme.PAPER -> PixelColors(
        bg = Color(0xFFFAF3E2),
        surface = Color(0xFFFFFAF0),
        surfaceAlt = Color(0xFFEEE2CA),
        outline = Color(0xFFD7C9AE),
        controlOutline = Color(0xFF87775D),
        text = Color(0xFF241F23),
        textDim = Color(0xFF625749),
        amber = Color(0xFF89370F),
        amberInk = Color(0xFFFFF6E8),
        amberDark = Color(0xFFD69F60),
        cyan = Color(0xFF006977),
        lime = Color(0xFF246735),
        magenta = Color(0xFF942147),
        red = Color(0xFFBA2347),
        light = true,
    )
}

/** Holds the active palette; change it to reskin the app instantly. */
object PixelPalette {
    var colors: PixelColors by mutableStateOf(amber)
}

/** Material You (monet) palette mapped onto the pixel tokens — API 31+. */
fun monetPixelColors(context: android.content.Context): PixelColors? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val s = dynamicDarkColorScheme(context)
    return PixelColors(
        bg = s.background,
        surface = s.surface,
        surfaceAlt = s.surfaceVariant,
        outline = s.outlineVariant,
        controlOutline = s.outline,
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
val PixelControlOutline: Color get() = PixelPalette.colors.controlOutline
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
