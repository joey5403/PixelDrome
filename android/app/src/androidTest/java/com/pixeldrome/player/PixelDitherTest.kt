package com.pixeldrome.player

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.size.Size
import com.pixeldrome.player.ui.components.PixelDitherTransformation
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PixelDitherTest {

    private val transformation = PixelDitherTransformation()

    @Test
    fun quantizesEveryChannelToThePixelPalette() {
        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        for (y in 0 until 16) {
            for (x in 0 until 16) {
                bmp.setPixel(x, y, Color.rgb(x * 17, y * 17, (x + y) * 8))
            }
        }
        val out = runBlocking { transformation.transform(bmp, Size(16, 16)) }
        for (y in 0 until 16) {
            for (x in 0 until 16) {
                val c = out.getPixel(x, y)
                assertTrue("red not palette: ${Color.red(c)}", Color.red(c) in PALETTE)
                assertTrue("green not palette: ${Color.green(c)}", Color.green(c) in PALETTE)
                assertTrue("blue not palette: ${Color.blue(c)}", Color.blue(c) in PALETTE)
            }
        }
    }

    @Test
    fun flatExtremesSurviveDithering() {
        // Pure pixel-art colors must come out untouched.
        val red = Color.rgb(255, 0, 0)
        val bmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        for (y in 0 until 4) for (x in 0 until 4) bmp.setPixel(x, y, red)
        val out = runBlocking { transformation.transform(bmp, Size(4, 4)) }
        for (y in 0 until 4) for (x in 0 until 4) {
            assertEquals(red, out.getPixel(x, y))
        }
    }

    private companion object {
        val PALETTE = setOf(0, 85, 170, 255)
    }
}
