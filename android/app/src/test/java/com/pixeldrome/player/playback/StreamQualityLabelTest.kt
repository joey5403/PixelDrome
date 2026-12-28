package com.pixeldrome.player.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The Now Playing truth-badge (v1.8.2): what the decoder receives, not the
 * catalog metadata — transcoded streams (DSD→FLAC, capped quality) prove the
 * difference.
 */
class StreamQualityLabelTest {

    @Test
    fun transcodedDsdShowsTheStreamCodecNotTheFile() {
        // DSF → FLAC transcode: the badge says FLAC (what plays), never DSF
        assertEquals(
            "FLAC",
            streamQualityLabel("audio/flac", "audio/flac", -1, null, 0, "DSF · 5645K"),
        )
    }

    @Test
    fun formatBitrateWinsWhenKnown() {
        assertEquals(
            "FLAC · 937K",
            streamQualityLabel(null, "audio/flac", 937_000, null, 0, null),
        )
    }

    @Test
    fun contentLengthEstimatesTheRateWhenFormatHasNone() {
        // 16000 bytes over 500 ms = 256 kbit/s
        assertEquals(
            "MP3 · 256K",
            streamQualityLabel("audio/mpeg", null, -1, 16_000L, 500, null),
        )
    }

    @Test
    fun unnameableStreamsKeepTheCatalogLabel() {
        // bare PCM with no container hint — the catalog name survives
        assertEquals(
            "WAV · 1411K",
            streamQualityLabel(null, "audio/raw", -1, null, 0, "WAV · 1411K"),
        )
    }

    @Test
    fun contentTypePrefersContainerTruth() {
        // the response header wins over the extractor's codec guess
        assertEquals(
            "OGG",
            streamQualityLabel("audio/ogg", "audio/vorbis", -1, null, 0, null),
        )
    }

    @Test
    fun unknownCodecFallsBack() {
        assertNull(streamQualityLabel(null, "video/mp4", -1, null, 0, null))
        assertEquals(
            "DSF · 5645K",
            streamQualityLabel(null, "audio/x-dsd", -1, null, 0, "DSF · 5645K"),
        )
    }
}
