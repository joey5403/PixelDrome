package com.pixeldrome.player.ui.components

import android.graphics.Bitmap
import android.graphics.Color
import coil.size.Size
import coil.transform.Transformation
import kotlin.math.roundToInt

/**
 * Bayer 4×4 ordered dithering down to a 4-level-per-channel palette —
 * the signature "pixelated cover art" effect (docs/DESIGN.md).
 *
 * Flat extremes (0/255) survive the dither untouched, so pure pixel-art
 * covers stay clean while photographic covers get retro banding.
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
            for (x in 0 until w) {
                val i = y * w + x
                val c = pixels[i]
                val threshold = (BAYER[y and 3][x and 3] - 7.5f) * DITHER_STRENGTH
                pixels[i] = Color.rgb(
                    quantize(Color.red(c) + threshold),
                    quantize(Color.green(c) + threshold),
                    quantize(Color.blue(c) + threshold),
                )
            }
        }
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun quantize(value: Float): Int {
        val v = value.coerceIn(0f, 255f)
        val step = 255f / (LEVELS - 1)
        return ((v / step).roundToInt() * step).roundToInt().coerceIn(0, 255)
    }

    private companion object {
        const val LEVELS = 4
        const val DITHER_STRENGTH = 4f // threshold amplitude ±30
        val BAYER = arrayOf(
            intArrayOf(0, 8, 2, 10),
            intArrayOf(12, 4, 14, 6),
            intArrayOf(3, 11, 1, 9),
            intArrayOf(15, 7, 13, 5),
        )
    }
}
