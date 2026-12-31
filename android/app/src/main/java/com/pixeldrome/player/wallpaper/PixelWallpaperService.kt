package com.pixeldrome.player.wallpaper

import android.graphics.Canvas
import android.graphics.Paint
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.toArgb
import com.pixeldrome.player.playback.PlayerRepository
import com.pixeldrome.player.playback.Spectrum
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelCyan
import com.pixeldrome.player.ui.theme.PixelOutline
import com.pixeldrome.player.ui.theme.PixelPalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * M13 — the 16-band pixel spectrum as a live wallpaper: what the cabinet is
 * playing, drawn on the launcher/lockscreen in the app's own palette.
 *
 * Battery is the design constraint (the reason this sat parked): the engine
 * draws only while visible, animates only while music plays (~10 fps, one
 * layer, no blur/gradient), and falls back to a single static frame when
 * idle. The wallpaper uses the active theme.
 */
class PixelWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = SpectrumEngine()

    private companion object {
        const val FRAME_MS = 100L
    }

    inner class SpectrumEngine : Engine() {

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        private val paint = Paint()
        private val handler = android.os.Handler(android.os.Looper.getMainLooper())
        private var visible = false
        private var ticking = false

        private val ticker = object : Runnable {
            override fun run() {
                if (!visible || !ticking) return
                draw()
                handler.postDelayed(this, FRAME_MS)
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(false)
            scope.launch {
                snapshotFlow { PixelPalette.colors }.collect {
                    if (visible && !ticking) draw()
                }
            }
            scope.launch {
                // viewState (M14): the engine only cares about isPlaying — the
                // ticking position must not wake it 2× a second.
                PlayerRepository.viewState.collect { state ->
                    if (!visible) return@collect
                    if (state.isPlaying) startTicker() else {
                        stopTicker()
                        draw() // one static frame for the idle cabinet
                    }
                }
            }
        }

        override fun onVisibilityChanged(v: Boolean) {
            super.onVisibilityChanged(v)
            visible = v
            if (v) {
                draw()
                if (PlayerRepository.state.value.isPlaying) startTicker()
            } else {
                stopTicker()
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            draw()
        }

        override fun onSurfaceRedrawNeeded(holder: SurfaceHolder) {
            super.onSurfaceRedrawNeeded(holder)
            draw()
        }

        override fun onDestroy() {
            stopTicker()
            scope.cancel()
            super.onDestroy()
        }

        private fun startTicker() {
            if (ticking) return
            ticking = true
            handler.post(ticker)
        }

        private fun stopTicker() {
            ticking = false
            handler.removeCallbacks(ticker)
        }

        private fun draw() {
            val holder = surfaceHolder ?: return
            val canvas: Canvas = try {
                holder.lockCanvas() ?: return
            } catch (_: IllegalStateException) {
                return
            }
            try {
                val bands = Spectrum.bands.value
                val step = WallpaperMath.barWidth(canvas.width, Spectrum.BANDS)
                canvas.drawColor(PixelBg.toArgb())
                paint.color = PixelOutline.toArgb()
                canvas.drawRect(0f, (canvas.height - 2).toFloat(), canvas.width.toFloat(), canvas.height.toFloat(), paint)
                bands.forEachIndexed { i, level ->
                    val height = WallpaperMath.barHeight(level, canvas.height)
                    if (height == 0) return@forEachIndexed
                    val left = i * step + 2
                    val right = left + step - 4
                    paint.color = (if (i % 2 == 0) PixelAmber else PixelCyan).toArgb()
                    canvas.drawRect(
                        left.toFloat(),
                        (canvas.height - height).toFloat(),
                        right.toFloat(),
                        canvas.height.toFloat(),
                        paint,
                    )
                }
            } finally {
                try {
                    holder.unlockCanvasAndPost(canvas)
                } catch (_: IllegalStateException) {
                }
            }
        }
    }
}
