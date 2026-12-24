package com.pixeldrome.player.playback

import android.media.audiofx.Visualizer
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Live spectrum for the pixel visualizer: 16 bands, each quantized to 0..15
 * discrete levels (the stutter is intentional — see docs/DESIGN.md).
 *
 * Source: [android.media.audiofx.Visualizer] attached to the ExoPlayer audio
 * session (on-device FFT only — no audio is captured, stored or transmitted).
 */
object Spectrum {

    const val BANDS = 16

    private val _bands = MutableStateFlow(List(BANDS) { 0 })
    val bands: StateFlow<List<Int>> = _bands.asStateFlow()

    private var visualizer: Visualizer? = null
    private var lastSessionId: Int? = null
    private var lastPushMs = 0L
    private val smoothed = FloatArray(BANDS)

    /** Attaches the FFT tap to a playback audio session. Safe to call repeatedly. */
    fun attach(audioSessionId: Int) {
        if (audioSessionId <= 0) return // not set yet
        lastSessionId = audioSessionId
        if (visualizer != null) return
        try {
            val v = Visualizer(audioSessionId)
            v.enabled = false
            v.captureSize = Visualizer.getCaptureSizeRange()[1]
            v.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                override fun onWaveFormDataCapture(
                    visualizer: Visualizer,
                    waveform: ByteArray,
                    samplingRate: Int,
                ) = Unit

                override fun onFftDataCapture(
                    visualizer: Visualizer,
                    fft: ByteArray,
                    samplingRate: Int,
                ) {
                    onFft(fft, samplingRate)
                }
            }, (Visualizer.getMaxCaptureRate() / 2).coerceAtLeast(5000), false, true)
            v.enabled = true
            visualizer = v
        } catch (_: Exception) {
            // Device/route without capture support — visualizer stays idle.
        }
    }

    /** Call again after the RECORD_AUDIO permission is granted. */
    fun onPermissionGranted() {
        val session = lastSessionId
        if (session != null && visualizer == null) attach(session)
    }

    fun release() {
        runCatching {
            visualizer?.enabled = false
            visualizer?.release()
        }
        visualizer = null
    }

    private fun onFft(fft: ByteArray, samplingRate: Int) {
        val n = fft.size // layout: [0]=DC real, [1]=Nyquist real, then (real, imag) pairs
        val bins = n / 2
        if (bins < 4) return

        for (b in 0 until BANDS) {
            var peak = 0f
            val lo = bandEdges[b]
            val hi = bandEdges[b + 1].coerceAtMost(bins - 1)
            for (k in lo until hi) {
                val re = fft[2 * k].toInt()
                val im = fft[2 * k + 1].toInt()
                val mag = sqrt((re * re + im * im).toFloat())
                if (mag > peak) peak = mag
            }
            val norm = peak / 512f
            val db = 20f * log10(norm + 1e-6f)
            val target = ((db + 50f) / 50f * 15f).coerceIn(0f, 15f)
            smoothed[b] = if (target > smoothed[b]) target else smoothed[b] * DECAY
        }
        push(smoothed.map { it.toInt().coerceIn(0, 15) })
    }

    private fun push(values: List<Int>) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastPushMs < PUSH_INTERVAL_MS) return // ~12 fps on purpose
        lastPushMs = now
        _bands.value = values
    }

    /** Log-spaced band edges over FFT bins 1..(bins-1), scaled for capture 1024. */
    private val bandEdges = IntArray(BANDS + 1) { b ->
        when (b) {
            0 -> 1
            BANDS -> 512
            else -> 2.0.pow(9.0 * b / BANDS).toInt().coerceIn(2, 512)
        }
    }

    private fun Double.pow(x: Double) = Math.pow(this, x)

    private const val PUSH_INTERVAL_MS = 80L
    private const val DECAY = 0.82f
}
