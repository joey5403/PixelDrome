package com.pixeldrome.player.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Pixel visualizer state: 16 bands, each 0..15 discrete levels.
 *
 * Driven by the PRECOMPUTED spectrum of the playing file
 * ([TrackAnalyzer]) — classic player behavior: the bars show what the track
 * sounds like, independent of volume. Playback position picks the frame,
 * so seeks and loops stay in sync for free.
 */
object Spectrum {

    const val BANDS = 16
    private const val FRAME_MS = 100L

    private val _bands = MutableStateFlow(List(BANDS) { 0 })
    val bands: StateFlow<List<Int>> = _bands.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var frames: List<IntArray> = emptyList()
    private var lastFrameIndex = -1

    /** Kick off (or reuse) analysis for a track; bars appear when ready. */
    fun loadFor(trackId: String, streamUrl: String) {
        scope.launch {
            val map = TrackAnalyzer.analyze(trackId, streamUrl) ?: return@launch
            frames = map.frames
            lastFrameIndex = -1
        }
    }

    /** Position-driven frame lookup — call from the playback tick. */
    fun update(positionMs: Long) {
        if (frames.isEmpty()) return
        val index = (positionMs / FRAME_MS).toInt().coerceIn(0, frames.size - 1)
        if (index == lastFrameIndex) return
        lastFrameIndex = index
        _bands.value = frames[index].toList()
    }

    fun reset() {
        frames = emptyList()
        lastFrameIndex = -1
        _bands.value = List(BANDS) { 0 }
    }
}
