package com.pixeldrome.player.playback

import com.pixeldrome.player.data.subsonic.Child
import com.pixeldrome.player.data.subsonic.SubsonicRepository

/**
 * Maps Subsonic tracks to playback queue items with resolved stream/art URLs.
 * Shared by album playback and search playback.
 */
fun SubsonicRepository.queueItems(
    songs: List<Child>,
    fallbackArtist: String? = null,
    fallbackAlbum: String? = null,
): List<QueueItem> = songs.map { song ->
    QueueItem(
        id = song.id,
        title = song.title ?: "UNTITLED",
        artist = song.artist ?: fallbackArtist ?: "UNKNOWN",
        album = song.album ?: fallbackAlbum ?: "",
        artUrl = coverArtUrl(song.coverArt),
        streamUrl = streamUrl(song.id),
    )
}
