package com.pixeldrome.player.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The Now Playing quality badge ("FLAC · 1411K") formatting. */
class QualityLabelTest {

    @Test
    fun formatAndRate() {
        assertEquals("FLAC · 1411K", qualityLabel("flac", 1411))
    }

    @Test
    fun formatIsNormalised() {
        assertEquals("OGG", qualityLabel("  ogg ", null))
    }

    @Test
    fun rateOnly() {
        assertEquals("320K", qualityLabel(null, 320))
    }

    @Test
    fun zeroRateIsUnknown() {
        assertEquals("MP3", qualityLabel("mp3", 0))
    }

    @Test
    fun nothingKnowableHidesTheBadge() {
        assertNull(qualityLabel(null, null))
    }
}
