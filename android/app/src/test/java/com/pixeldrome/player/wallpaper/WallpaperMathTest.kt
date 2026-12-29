package com.pixeldrome.player.wallpaper

import org.junit.Assert.assertEquals
import org.junit.Test

/** Pixel bar geometry for the spectrum wallpaper (M13) — quantized, any canvas. */
class WallpaperMathTest {

    @Test
    fun barWidthDividesTheCanvas() {
        assertEquals(60, WallpaperMath.barWidth(960, 16))
        assertEquals(1, WallpaperMath.barWidth(10, 16)) // never zero
    }

    @Test
    fun barHeightSnapsToThePixelGrid() {
        // 202px canvas, max level 15: level 15 -> raw 202 snaps down to 200 (25×8)
        assertEquals(200, WallpaperMath.barHeight(15, 202))
        // level 1 -> raw 13 -> one grid step, never paper-thin
        assertEquals(8, WallpaperMath.barHeight(1, 202))
    }

    @Test
    fun silenceDrawsNothing() {
        assertEquals(0, WallpaperMath.barHeight(0, 200))
        assertEquals(0, WallpaperMath.barHeight(10, 0))
    }

    @Test
    fun levelsScaleMonotonically() {
        val heights = (0..15).map { WallpaperMath.barHeight(it, 480) }
        assertEquals(heights.sorted(), heights)
    }
}
