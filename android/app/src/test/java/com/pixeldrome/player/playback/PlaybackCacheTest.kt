package com.pixeldrome.player.playback

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Cache routing: local files bypass the playback cache, streams use it. */
class PlaybackCacheTest {

    @Test
    fun localSchemesBypassTheCache() {
        assertTrue(PlaybackCache.isLocalScheme("file"))
        assertTrue(PlaybackCache.isLocalScheme("content"))
    }

    @Test
    fun streamSchemesUseTheCache() {
        assertFalse(PlaybackCache.isLocalScheme("http"))
        assertFalse(PlaybackCache.isLocalScheme("https"))
        assertFalse(PlaybackCache.isLocalScheme(null))
    }
}
