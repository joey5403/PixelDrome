package com.pixeldrome.player.wallpaper

/**
 * Pixel bar geometry for the spectrum wallpaper (M13) — pure math, JVM-tested.
 * Everything is quantized: heights snap down to the [HEIGHT_STEP] pixel grid so
 * the picture stays crunchy at any screen size (8px grid per docs/DESIGN.md).
 */
object WallpaperMath {

    const val HEIGHT_STEP = 8

    /** Bar slot width for [bands] across the canvas; at least 1px. */
    fun barWidth(canvasWidth: Int, bands: Int): Int =
        (canvasWidth / bands.coerceAtLeast(1)).coerceAtLeast(1)

    /**
     * Bar height for one band level (0..[maxLevel]), snapped to the grid.
     * A lit band is never thinner than one grid step.
     */
    fun barHeight(level: Int, canvasHeight: Int, maxLevel: Int = 15): Int {
        if (level <= 0 || canvasHeight <= 0) return 0
        val raw = (canvasHeight.toLong() * level / maxLevel.coerceAtLeast(1)).toInt()
        return (raw / HEIGHT_STEP).coerceAtLeast(1) * HEIGHT_STEP
    }
}
