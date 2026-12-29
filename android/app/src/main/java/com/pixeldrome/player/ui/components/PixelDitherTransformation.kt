package com.pixeldrome.player.ui.components

import android.graphics.Bitmap
import coil.size.Size
import coil.transform.Transformation
import kotlin.math.roundToInt

/**
 * Bayer 4×4 ordered dithering down to a 4-level-per-channel palette —
 * the signature "pixelated cover art" effect (docs/DESIGN.md).
 *
 * Flat extremes (0/255) survive the dither untouched, so pure pixel-art
 * covers stay clean while photographic covers get retro banding.
 *
 * The per-pixel work is LUT lookups (M14): the float quantisation is
 * precomputed per Bayer cell + channel value, so a cover decode costs three
 * array reads per pixel instead of nine float ops — output is bit-identical.
 */
class PixelDitherTransformation : Transformation {

    override val cacheKey: String = "pixeldrome-dither-v1"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val w = input.width
        val h = input.height
        if (w == 0 || h == 0) return input
        val out = input.copy(Bitmap.Config.ARGB_8888, true)
        val pixels = IntArray(w * h)
        out.getPixels(pixels, 0, w, 0, 0, w, h)
        for (y in 0 until h) {
            val row = y * w
            val cell = (y % 4) * 4 // Bayer row offset — LUTS is one flat table per cell
            for (x in 0 until w) {
                val c = pixels[row + x]
                val lut = LUTS[cell + x % 4]
                val r = (c shr 16).and(0xFF)
                val g = (c shr 8).and(0xFF)
                val b = c.and(0xFF)
                val rgb = (lut[r] shl 16) or (lut[g] shl 8) or lut[b]
                pixels[row + x] = OPAQUE or rgb
            }
        }
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private companion object {
        const val LEVELS = 4
        const val DITHER_STRENGTH = 4f // threshold amplitude ±30
        const val OPAQUE = -0x1000000 // 0xFF000000 — dither drops source alpha
        val BAYER = arrayOf(
            intArrayOf(0, 8, 2, 10),
            intArrayOf(12, 4, 14, 6),
            intArrayOf(3, 11, 1, 9),
            intArrayOf(15, 7, 13, 5),
        )

        /**
         * quantize(v + threshold) for every Bayer cell × channel value.
         * Exactly the old float math, just evaluated once instead of per pixel.
         */
        val LUTS: Array<IntArray> = Array(16) { i ->
            val threshold = (BAYER[i / 4][i % 4] - 7.5f) * DITHER_STRENGTH
            IntArray(256) { v -> quantize(v + threshold) }
        }

        private fun quantize(value: Float): Int {
            val v = value.coerceIn(0f, 255f)
            val step = 255f / (LEVELS - 1)
            return ((v / step).roundToInt() * step).roundToInt().coerceIn(0, 255)
        }
    }
}
