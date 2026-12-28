package com.pixeldrome.player.data.subsonic

import com.pixeldrome.player.data.ServerSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubsonicRepositoryTest {

    private fun repo(maxBitRate: Int = 0) = SubsonicRepository(
        ServerSettings(
            baseUrl = "https://music.example.com/", // trailing slash on purpose
            username = "demo",
            password = "demo",
            maxBitRate = maxBitRate,
        )
    )

    @Test
    fun streamUrlCarriesConfiguredBitrateAndAuth() {
        val url = repo(maxBitRate = 128).streamUrl("tr-1")
        assertTrue(url.startsWith("https://music.example.com/rest/stream?id=tr-1&maxBitRate=128"))
        assertTrue(url.contains("u=demo"))
        assertTrue(url.contains("t="))
        assertTrue(url.contains("s="))
    }

    @Test
    fun autoBitrateStreamsUnlimited() {
        val url = repo().streamUrl("tr-1")
        assertTrue(url.contains("maxBitRate=0"))
    }

    @Test
    fun originalQualityForcesRawFormat() {
        // maxBitRate=0 must mean the untouched original: format=raw keeps any
        // server-side transcode config out of the way
        val url = repo(maxBitRate = 0).streamUrl("tr-1")
        assertTrue(url.contains("maxBitRate=0&format=raw"))
    }

    @Test
    fun cappedQualityLeavesTranscodeFormatToTheServer() {
        val url = repo(maxBitRate = 320).streamUrl("tr-1")
        assertFalse(url.contains("format="))
    }

    @Test
    fun dsdOriginalQualityAsksForFlacTranscode() {
        // Media3 ships no DSD decoder: raw DSF dies silently. The server's
        // lossless FLAC transcode plays (verified against Navidrome).
        val url = repo(maxBitRate = 0).streamUrl("tr-1", suffix = "dsf")
        assertTrue(url.contains("maxBitRate=0&format=flac"))
    }

    @Test
    fun dsdFamilyIsCaseInsensitiveAndCoversDff() {
        assertTrue(repo().streamUrl("t", suffix = "DSF").contains("format=flac"))
        assertTrue(repo().streamUrl("t", suffix = "dff").contains("format=flac"))
        assertFalse(repo().streamUrl("t", suffix = "flac").contains("format=flac"))
        assertFalse(repo().streamUrl("t", suffix = null).contains("format=flac"))
    }

    @Test
    fun cappedQualityStillTranscodesDsdServerSide() {
        // a bitrate cap already forces a server-side transcode — don't override
        // the server's format choice, just never hand it raw DSD at ORIGINAL
        val url = repo(maxBitRate = 128).streamUrl("tr-1", suffix = "dsf")
        assertFalse(url.contains("format=flac"))
    }

    @Test
    fun coverArtUrlsAreStableAcrossCalls() {
        // Regression: URLs used to mint a fresh salt per call, which broke
        // Coil caching and starved the main thread during playback.
        val r = repo()
        assertEquals(r.coverArtUrl("al-1"), r.coverArtUrl("al-1"))
    }

    @Test
    fun restUrlIsNormalized() {
        assertEquals("https://music.example.com/rest/", repo().settings.restUrl)
    }
}
