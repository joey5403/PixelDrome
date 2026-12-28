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

/** Codec name of the *stream* the decoder receives — truth-badge (v1.8.2). */
fun streamCodecName(contentType: String?, sampleMimeType: String?): String? {
    val mime = (contentType ?: sampleMimeType)
        ?.substringBefore(';')?.trim()?.lowercase() ?: return null
    return when (mime) {
        "audio/mpeg", "audio/mp3" -> "MP3"
        "audio/flac", "audio/x-flac" -> "FLAC"
        "audio/ogg", "audio/vorbis", "audio/x-vorbis" -> "OGG"
        "audio/opus", "audio/x-opus" -> "OPUS"
        "audio/mp4", "audio/aac", "audio/aacp", "audio/x-aac" -> "AAC"
        "audio/wav", "audio/x-wav", "audio/wave", "audio/vnd.wave" -> "WAV"
        else -> null
    }
}

/**
 * Truth-badge for Now Playing: codec + bitrate of what the decoder actually
 * receives — a transcoded stream (DSD→FLAC, capped quality) differs from the
 * catalog metadata the badge used to show. The rate comes from the stream's
 * Format when known, else Content-Length ÷ duration; [fallback] (the catalog
 * label) survives when the stream can't be named.
 */
fun streamQualityLabel(
    contentType: String?,
    sampleMimeType: String?,
    formatBitrate: Int,
    contentLength: Long?,
    durationMs: Long,
    fallback: String?,
): String? {
    val codec = streamCodecName(contentType, sampleMimeType) ?: return fallback
    val kbps = when {
        formatBitrate > 0 -> formatBitrate / 1000
        contentLength != null && contentLength > 0 && durationMs > 0 ->
            (contentLength * 8 / durationMs).toInt() // bytes*8/ms = kbit/s
        else -> null
    }
    return if (kbps != null && kbps > 0) "$codec · ${kbps}K" else codec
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
