package com.pixeldrome.player.playback

import com.pixeldrome.player.data.subsonic.Child
import com.pixeldrome.player.data.subsonic.SubsonicRepository

/** "FLAC · 1411K" — the Now Playing quality badge; null when unknowable. */
fun qualityLabel(suffix: String?, bitRate: Int?): String? {
    val fmt = suffix?.trim()?.uppercase().orEmpty()
    val rate = bitRate?.takeIf { it > 0 }?.let { "${it}K" }
    return when {
        fmt.isNotEmpty() && rate != null -> "$fmt · $rate"
        fmt.isNotEmpty() -> fmt
        else -> rate
    }
}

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
        streamUrl = streamUrl(song.id, suffix = song.suffix),
        quality = qualityLabel(song.suffix, song.bitRate),
        replayGain = song.replayGain,
        starred = song.starred != null,
    )
}
