package com.pixeldrome.player.playback

import com.pixeldrome.player.data.subsonic.ReplayGain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** ReplayGain volume math: dB → linear multiplier, peak clipping, fallbacks. */
class PlaybackGainTest {

    private val tagged = ReplayGain(
        trackGain = -6.0206, albumGain = -3.0103, trackPeak = 0.9, albumPeak = 0.8,
    )

    @Test
    fun offIgnoresTags() {
        assertEquals(1f, PlaybackGain.volumeFor(PlaybackGain.Mode.OFF, tagged), 0.0001f)
    }

    @Test
    fun trackModeUsesTrackGain() {
        assertEquals(0.5f, PlaybackGain.volumeFor(PlaybackGain.Mode.TRACK, tagged), 0.001f)
    }

    @Test
    fun albumModeUsesAlbumGain() {
        assertEquals(0.708f, PlaybackGain.volumeFor(PlaybackGain.Mode.ALBUM, tagged), 0.005f)
    }

    @Test
    fun missingTrackGainFallsBackToAlbum() {
        val g = ReplayGain(albumGain = -3.0103)
        assertEquals(0.708f, PlaybackGain.volumeFor(PlaybackGain.Mode.TRACK, g), 0.005f)
    }

    @Test
    fun positiveGainsNeverBoostAboveUnity() {
        val g = ReplayGain(trackGain = 6.0)
        assertEquals(1f, PlaybackGain.volumeFor(PlaybackGain.Mode.TRACK, g), 0.0001f)
    }

    @Test
    fun hotPeaksArePulledBackToAvoidClipping() {
        // peak above full scale at 0dB gain → volume drops to 1/peak
        val g = ReplayGain(trackGain = 0.0, trackPeak = 2.0)
        assertEquals(0.5f, PlaybackGain.volumeFor(PlaybackGain.Mode.TRACK, g), 0.0001f)
    }

    @Test
    fun untaggedTrackStaysAtUnity() {
        assertEquals(1f, PlaybackGain.volumeFor(PlaybackGain.Mode.TRACK, null), 0.0001f)
    }

    @Test
    fun gainsSurviveStringRoundTrip() {
        assertEquals(tagged, PlaybackGain.gainsFromString(PlaybackGain.gainsToString(tagged)))
        assertNull(PlaybackGain.gainsFromString(null))
        assertNull(PlaybackGain.gainsFromString("|||"))
    }

    @Test
    fun modeParsing() {
        assertEquals(PlaybackGain.Mode.TRACK, PlaybackGain.modeOf("track"))
        assertEquals(PlaybackGain.Mode.ALBUM, PlaybackGain.modeOf("album"))
        assertEquals(PlaybackGain.Mode.OFF, PlaybackGain.modeOf(""))
        assertEquals(PlaybackGain.Mode.OFF, PlaybackGain.modeOf(null))
    }
}
