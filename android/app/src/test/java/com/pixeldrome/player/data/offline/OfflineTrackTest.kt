package com.pixeldrome.player.data.offline

import com.pixeldrome.player.data.subsonic.ReplayGain
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Offline manifest keeps loudness metadata (§5) across a save/load round trip. */
class OfflineTrackTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun gainsSurviveTheManifest() {
        val track = OfflineTrack(
            id = "tr-1",
            title = "Pixel Track One",
            artist = "Chip Masters",
            album = "Pixel Album One",
            replayGain = ReplayGain(trackGain = -6.0206, albumGain = -3.0103, trackPeak = 1.0, albumPeak = 1.0),
        )
        val decoded = json.decodeFromString<OfflineTrack>(json.encodeToString(track))
        assertEquals(track, decoded)
    }

    @Test
    fun oldManifestsWithoutGainsStillLoad() {
        val decoded = json.decodeFromString<OfflineTrack>(
            """{"id":"x","title":"t","artist":"a","album":"b"}""",
        )
        assertNull(decoded.replayGain)
    }
}
