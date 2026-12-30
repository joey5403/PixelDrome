package com.pixeldrome.player.data.subsonic

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Subsonic API JSON models (`f=json`).
 * Everything is nullable/lenient: Navidrome, Gonic and other Subsonic-compatible
 * servers differ slightly in which optional fields they emit.
 */

@Serializable
data class Envelope(
    @SerialName("subsonic-response") val response: SubsonicResponse,
)

@Serializable
data class SubsonicResponse(
    val status: String? = null,
    val version: String? = null,
    val error: ApiError? = null,
    val albumList2: AlbumList2? = null,
    val album: Album? = null,
    val artist: Artist? = null,
    val artists: ArtistsIndex? = null,
    val genres: Genres? = null,
    val playlists: Playlists? = null,
    val playlist: Playlist? = null,
    val lyrics: Lyrics? = null,
    val lyricsList: LyricsList? = null,
    @SerialName("starred2") val starred2: Starred2? = null,
    val searchResult3: SearchResult3? = null,
    val randomSongs: RandomSongs? = null,
    val musicFolders: MusicFolders? = null,
    val indexes: Indexes? = null,
    val directory: Directory? = null,
)

@Serializable
data class ApiError(
    val code: Int? = null,
    val message: String? = null,
)

@Serializable
data class AlbumList2(
    val album: List<Album> = emptyList(),
)

/** AlbumID3 — `name` is the display title. */
@Serializable
data class Album(
    val id: String,
    val name: String? = null,
    val artist: String? = null,
    val artistId: String? = null,
    val coverArt: String? = null,
    val songCount: Int? = null,
    val duration: Double? = null,
    val playCount: Int? = null,
    val created: String? = null,
    val year: Int? = null,
    val genre: String? = null,
    val displayArtist: String? = null,
    val starred: String? = null,
    val song: List<Child> = emptyList(),
)

/** ReplayGain loudness normalisation (OpenSubsonic extension), values in dB / linear peak. */
@Serializable
data class ReplayGain(
    val trackGain: Double? = null,
    val albumGain: Double? = null,
    val trackPeak: Double? = null,
    val albumPeak: Double? = null,
)

/** Child — a track (or directory entry). */
@Serializable
data class Child(
    val id: String,
    val parent: String? = null,
    @SerialName("isDir") val isDir: Boolean? = null,
    val title: String? = null,
    val album: String? = null,
    val artist: String? = null,
    val track: Int? = null,
    val discNumber: Int? = null,
    val year: Int? = null,
    val genre: String? = null,
    val coverArt: String? = null,
    val duration: Double? = null,
    val bitRate: Int? = null,
    val contentType: String? = null,
    val suffix: String? = null,
    val albumId: String? = null,
    val artistId: String? = null,
    val type: String? = null,
    val created: String? = null,
    val path: String? = null,
    val size: Double? = null,
    val playCount: Int? = null,
    val starred: String? = null,
    val replayGain: ReplayGain? = null,
)

@Serializable
data class SearchResult3(
    val artist: List<Artist> = emptyList(),
    val album: List<Album> = emptyList(),
    val song: List<Child> = emptyList(),
)

/** getArtists response — artists grouped by index letter. */
@Serializable
data class ArtistsIndex(
    val index: List<ArtistIndex> = emptyList(),
)

@Serializable
data class ArtistIndex(
    val name: String? = null,
    val artist: List<Artist> = emptyList(),
)

/** getGenres response. */
@Serializable
data class Genres(
    val genre: List<Genre> = emptyList(),
)

/** getMusicFolders response — the server's configured music folders. */
@Serializable
data class MusicFolders(
    val musicFolder: List<MusicFolder> = emptyList(),
)

@Serializable
data class MusicFolder(
    val id: Int,
    val name: String? = null,
)

/**
 * getIndexes response — the folder tree's roots. Navidrome serves its ID3
 * artists here (no shortcuts), classic Subsonic/Airsonic serve real folder
 * shortcuts; both are just directory entries to drill into (M16).
 */
@Serializable
data class Indexes(
    val shortcut: List<IndexEntry> = emptyList(),
    val index: List<IndexGroup> = emptyList(),
)

@Serializable
data class IndexGroup(
    val name: String? = null,
    @SerialName("artist") val entry: List<IndexEntry> = emptyList(),
)

@Serializable
data class IndexEntry(
    val id: String,
    val name: String? = null,
    val coverArt: String? = null,
)

/** getMusicDirectory response — one directory level (dirs + songs). */
@Serializable
data class Directory(
    val name: String? = null,
    val child: List<Child> = emptyList(),
)

@Serializable
data class Genre(
    val value: String? = null,
    val songCount: Int? = null,
    val albumCount: Int? = null,
)

/** getStarred2 response — everything the user has liked. */
@Serializable
data class RandomSongs(
    val song: List<Child> = emptyList(),
)

@Serializable
data class Starred2(
    val song: List<Child> = emptyList(),
    val album: List<Album> = emptyList(),
    val artist: List<Artist> = emptyList(),
)

/** getLyricsBySongId response (OpenSubsonic structured lyrics). */
@Serializable
data class LyricsList(
    @SerialName("structuredLyrics") val structured: List<StructuredLyrics> = emptyList(),
)

@Serializable
data class StructuredLyrics(
    val lang: String? = null,
    val synced: Boolean = false,
    val line: List<LyricLine> = emptyList(),
)

@Serializable
data class LyricLine(
    val start: Long? = null,
    val value: String = "",
)

/** getLyrics response (legacy Subsonic shape). */
@Serializable
data class Lyrics(
    val artist: String? = null,
    val title: String? = null,
    val value: String? = null,
)

/** getPlaylists / getPlaylist responses. */
@Serializable
data class Playlists(
    val playlist: List<Playlist> = emptyList(),
)

@Serializable
data class Playlist(
    val id: String,
    val name: String? = null,
    val owner: String? = null,
    val songCount: Int? = null,
    val duration: Double? = null,
    val created: String? = null,
    val changed: String? = null,
    /** Subsonic sends playlist tracks as `entry` (albums use `song`). */
    @SerialName("entry") val entry: List<Child> = emptyList(),
    /** Some servers use `song` instead — accepted as a fallback. */
    val song: List<Child> = emptyList(),
) {
    val tracks: List<Child> get() = if (entry.isNotEmpty()) entry else song
}

/** ArtistID3 */
@Serializable
data class Artist(
    val id: String,
    val name: String? = null,
    val coverArt: String? = null,
    val albumCount: Int? = null,
    val album: List<Album> = emptyList(),
)
