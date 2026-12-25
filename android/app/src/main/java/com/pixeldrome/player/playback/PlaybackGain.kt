package com.pixeldrome.player.playback

import com.pixeldrome.player.data.subsonic.ReplayGain
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.pow

/**
 * ReplayGain (OpenSubsonic `replayGain` fields): normalizes perceived loudness
 * across tracks by scaling the player volume.
 *
 * - Positive gains never boost past 1.0 (no DSP headroom — standard practice
 *   for players without a preamp).
 * - Peaks never clip: when the scaled peak would exceed full scale, the volume
 *   is pulled back to 1/peak.
 * - TRACK mode prefers `trackGain`, ALBUM mode prefers `albumGain`; each falls
 *   back to the other when only one is tagged.
 */
object PlaybackGain {

    enum class Mode { OFF, TRACK, ALBUM }

    @Volatile
    var mode: Mode = Mode.OFF
        private set

    /** Applied volume multiplier — observable for tests/e2e. */
    private val _volume = MutableStateFlow(1f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    /** Set by PlayerRepository on connect: routes the multiplier to the player. */
    @Volatile
    var volumeSink: ((Float) -> Unit)? = null

    @Volatile
    private var current: ReplayGain? = null

    fun setMode(mode: Mode) {
        this.mode = mode
        apply()
    }

    fun onTrackGain(gain: ReplayGain?) {
        current = gain
        apply()
    }

    private fun apply() {
        val v = volumeFor(mode, current)
        _volume.value = v
        volumeSink?.invoke(v)
    }

    /** Pure math (unit-tested): tagged gain → linear volume multiplier. */
    internal fun volumeFor(mode: Mode, gain: ReplayGain?): Float {
        if (mode == Mode.OFF || gain == null) return 1f
        val db = when (mode) {
            Mode.TRACK -> gain.trackGain ?: gain.albumGain
            Mode.ALBUM -> gain.albumGain ?: gain.trackGain
            else -> null
        } ?: return 1f
        val peak = when (mode) {
            Mode.TRACK -> gain.trackPeak ?: gain.albumPeak
            Mode.ALBUM -> gain.albumPeak ?: gain.trackPeak
            else -> null
        }
        var v = 10.0.pow(db / 20.0)
        if (peak != null && peak > 0 && v * peak > 1.0) v = 1.0 / peak
        return v.coerceIn(0.0, 1.0).toFloat()
    }

    fun modeOf(persisted: String?): Mode = when (persisted) {
        "track" -> Mode.TRACK
        "album" -> Mode.ALBUM
        else -> Mode.OFF
    }

    fun persistValueOf(mode: Mode): String = when (mode) {
        Mode.TRACK -> "track"
        Mode.ALBUM -> "album"
        else -> ""
    }

    /* ------- string glue so gains survive process death with the session ------ */

    internal fun gainsToString(g: ReplayGain?): String =
        listOf(g?.trackGain, g?.albumGain, g?.trackPeak, g?.albumPeak)
            .joinToString("|") { it?.toString() ?: "" }

    internal fun gainsFromString(s: String?): ReplayGain? {
        if (s.isNullOrBlank()) return null
        val parts = s.split("|")
        if (parts.size != 4) return null
        val tg = parts[0].toDoubleOrNull()
        val ag = parts[1].toDoubleOrNull()
        val tp = parts[2].toDoubleOrNull()
        val ap = parts[3].toDoubleOrNull()
        if (tg == null && ag == null && tp == null && ap == null) return null
        return ReplayGain(tg, ag, tp, ap)
    }
}
