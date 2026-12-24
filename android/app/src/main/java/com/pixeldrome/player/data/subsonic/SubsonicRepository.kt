package com.pixeldrome.player.data.subsonic

import com.pixeldrome.player.data.ServerSettings

class SubsonicException(message: String) : Exception(message)

/**
 * High-level Subsonic API access. One instance per server session;
 * created from [ServerSettings] after login. Errors surface as
 * [SubsonicException] with an arcade-style message where possible.
 */
class SubsonicRepository(val settings: ServerSettings) {

    /**
     * runCatching that never swallows silently — v1.0.1 taught us that empty
     * lists from a parsing failure are undebuggable without a log line.
     */
    private inline fun <T> apiRun(block: () -> T): Result<T> =
        runCatching(block).onFailure {
            android.util.Log.w("PixelDrome", "api failed: ${it.message}", it)
        }

    private val service = SubsonicClient.create(settings)

    /**
     * Stable auth query for URL building (cover art / stream).
     * The salt+token pair is fixed per session on purpose: stream and cover URLs
     * must stay byte-identical across calls so Coil/HTTP caches hit and UI
     * recomposition never refetches artwork.
     */
    private val authQuery: String = run {
        val salt = SubsonicAuth.newSalt()
        "u=${settings.username}&t=${SubsonicAuth.token(settings.password, salt)}&s=$salt" +
            "&c=${SubsonicAuth.CLIENT_NAME}&v=${SubsonicAuth.API_VERSION}"
    }

    /** Login / connection test. */
    suspend fun ping(): Result<Unit> = apiRun {
        check(service.ping().response)
    }

    /** Library views. [type] is a Subsonic AlbumListType: recent, newest, frequent… */
    suspend fun albumList(
        type: String,
        size: Int = 60,
        genre: String? = null,
        from: Int? = null,
        to: Int? = null,
    ): Result<List<Album>> = apiRun {
        val response = service.getAlbumList2(type, size, offset = 0, genre = genre, from = from, to = to).response
        check(response)
        response.albumList2?.album.orEmpty()
    }

    /** Artist index (grouped by letter) — `getArtists`. */
    suspend fun artists(): Result<List<ArtistIndex>> = apiRun {
        val response = service.getArtists().response
        check(response)
        response.artists?.index.orEmpty()
    }

    /** One artist with their albums — `getArtist`. */
    suspend fun artist(id: String): Result<Artist> = apiRun {
        val response = service.getArtist(id).response
        check(response)
        response.artist ?: throw SubsonicException("ARTIST NOT FOUND")
    }

    /** All genres — `getGenres`. */
    suspend fun genres(): Result<List<Genre>> = apiRun {
        val response = service.getGenres().response
        check(response)
        response.genres?.genre.orEmpty()
    }

    // --- playlists ---

    suspend fun playlists(): Result<List<Playlist>> = apiRun {
        val response = service.getPlaylists().response
        check(response)
        response.playlists?.playlist.orEmpty()
    }

    suspend fun playlist(id: String): Result<Playlist> = apiRun {
        val response = service.getPlaylist(id).response
        check(response)
        response.playlist ?: throw SubsonicException("PLAYLIST NOT FOUND")
    }

    /** Creates a playlist and returns its id (resolved via getPlaylists). */
    suspend fun createPlaylist(name: String, songIds: List<String>): Result<String> = apiRun {
        check(service.createPlaylist(name, songIds).response)
        service.getPlaylists().response.playlists?.playlist
            ?.firstOrNull { it.name == name }
            ?.id ?: throw SubsonicException("PLAYLIST NOT FOUND AFTER CREATE")
    }

    suspend fun renamePlaylist(playlistId: String, name: String): Result<Unit> = apiRun {
        check(service.updatePlaylist(playlistId, name = name).response)
    }

    suspend fun addToPlaylist(playlistId: String, songIds: List<String>): Result<Unit> = apiRun {
        check(service.updatePlaylist(playlistId, songIdToAdd = songIds).response)
    }

    suspend fun removeFromPlaylist(playlistId: String, indices: List<Int>): Result<Unit> = apiRun {
        check(service.updatePlaylist(playlistId, songIndexToRemove = indices).response)
    }

    suspend fun deletePlaylist(id: String): Result<Unit> = apiRun {
        check(service.deletePlaylist(id).response)
    }

    /** Everything the user has liked ("starred" in Subsonic terms). */
    suspend fun likedSongs(): Result<List<Child>> = apiRun {
        val response = service.getStarred2().response
        check(response)
        response.starred2?.song.orEmpty()
    }

    /** A lyric file: synced lines when the server provides timestamps. */
    data class LyricsData(val lines: List<Pair<Long?, String>>, val synced: Boolean)

    /** Synced lyrics (OpenSubsonic) with plain-text fallback. */
    suspend fun lyrics(trackId: String, artist: String?, title: String?): Result<LyricsData> =
        runCatching {
            val structured = apiRun {
                service.getLyricsBySongId(trackId).response.lyricsList?.structured
            }.getOrNull()
            val picked = structured?.firstOrNull { it.synced } ?: structured?.firstOrNull()
            if (picked != null && picked.line.isNotEmpty()) {
                return@runCatching LyricsData(
                    lines = picked.line.map { it.start to it.value },
                    synced = picked.synced,
                )
            }
            val plain = service.getLyrics(artist, title).response.lyrics?.value
                ?.takeIf { it.isNotBlank() } ?: throw SubsonicException("NO LYRICS FOUND")
            LyricsData(lines = plain.lines().map { null to it }, synced = false)
        }

    // --- lyrics ---

    suspend fun lyrics(artist: String?, title: String?): Result<String> = apiRun {
        val response = service.getLyrics(artist, title).response
        check(response)
        response.lyrics?.value?.takeIf { it.isNotBlank() }
            ?: throw SubsonicException("NO LYRICS FOUND")
    }

    /** Album detail incl. track list. */
    suspend fun album(id: String): Result<Album> = apiRun {
        val response = service.getAlbum(id).response
        check(response)
        response.album ?: throw SubsonicException("ALBUM NOT FOUND")
    }

    suspend fun search(query: String): Result<SearchResult3> = apiRun {
        val response = service.search3(query).response
        check(response)
        response.searchResult3 ?: SearchResult3()
    }

    suspend fun scrobble(id: String) {
        runCatching { service.scrobble(id, submission = true) }
    }

    // --- favorites ---

    suspend fun starTrack(id: String): Result<Unit> = apiRun {
        check(service.star(id = id).response)
    }

    suspend fun unstarTrack(id: String): Result<Unit> = apiRun {
        check(service.unstar(id = id).response)
    }

    suspend fun starAlbum(id: String): Result<Unit> = apiRun {
        check(service.star(albumId = id).response)
    }

    suspend fun unstarAlbum(id: String): Result<Unit> = apiRun {
        check(service.unstar(albumId = id).response)
    }

    // --- URL building for Coil / Media3 (auth params included) ---

    fun coverArtUrl(coverArtId: String?, size: Int = 480): String =
        "${settings.restUrl}getCoverArt?id=${coverArtId.orEmpty()}&size=$size&$authQuery"

    fun streamUrl(id: String, maxBitRate: Int = settings.maxBitRate): String =
        "${settings.restUrl}stream?id=$id&maxBitRate=$maxBitRate&$authQuery"

    /** Throws [SubsonicException] if the response carries an error. */
    private fun check(response: SubsonicResponse) {
        if (response.status != "ok") {
            throw SubsonicException(response.error?.message?.uppercase() ?: "SERVER ERROR")
        }
    }
}
