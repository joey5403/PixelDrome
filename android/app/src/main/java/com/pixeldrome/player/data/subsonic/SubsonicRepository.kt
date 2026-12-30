package com.pixeldrome.player.data.subsonic

import com.pixeldrome.player.data.ServerSettings

class SubsonicException(message: String) : Exception(message)

/** Throws [SubsonicException] unless the response reports status=ok. */
private fun ensureOk(response: SubsonicResponse) {
    if (response.status != "ok") {
        throw SubsonicException(response.error?.message ?: "SERVER ERROR")
    }
}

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
        ensureOk(service.ping().response)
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
        ensureOk(response)
        response.albumList2?.album.orEmpty()
    }

    /** Random tracks — `getRandomSongs` (FOR YOU strip & the 随机 tab, which
     *  shows random songs rather than random albums since v1.7). */
    suspend fun randomSongs(size: Int = 50): Result<List<Child>> = apiRun {
        val response = service.getRandomSongs(size).response
        ensureOk(response)
        response.randomSongs?.song.orEmpty()
    }

    /** Artist index (grouped by letter) — `getArtists`. */
    suspend fun artists(): Result<List<ArtistIndex>> = apiRun {
        val response = service.getArtists().response
        ensureOk(response)
        response.artists?.index.orEmpty()
    }

    /** One artist with their albums — `getArtist`. */
    suspend fun artist(id: String): Result<Artist> = apiRun {
        val response = service.getArtist(id).response
        ensureOk(response)
        response.artist ?: throw SubsonicException("ARTIST NOT FOUND")
    }

    /**
     * Folder tree roots (M16) — `getIndexes`: shortcuts + index entries, both
     * just directory entries to drill into. Navidrome serves its ID3 artists
     * here; classic Subsonic/Airsonic serve real folder shortcuts.
     */
    suspend fun folderRoots(): Result<List<IndexEntry>> = apiRun {
        val response = service.getIndexes().response
        ensureOk(response)
        val idx = response.indexes ?: throw SubsonicException("NO FOLDER INDEX")
        idx.shortcut + idx.index.flatMap { it.entry }
    }

    /** One directory level — `getMusicDirectory` (dirs + songs). */
    suspend fun directory(id: String): Result<Directory> = apiRun {
        val response = service.getMusicDirectory(id).response
        ensureOk(response)
        response.directory ?: throw SubsonicException("DIRECTORY NOT FOUND")
    }

    /**
     * Every song under [id], depth-first — the queue source for "play a
     * folder" (M16). Bounded depth so a pathological server can't spin.
     */
    suspend fun directorySongs(id: String): Result<List<Child>> = apiRun {
        val songs = mutableListOf<Child>()
        suspend fun walk(dirId: String, depth: Int) {
            if (depth > 32) return
            val dir = directory(dirId).getOrNull() ?: return
            for (child in dir.child) {
                if (child.isDir == true) walk(child.id, depth + 1) else songs.add(child)
            }
        }
        walk(id, 0)
        songs
    }

    /** All genres — `getGenres`. */
    suspend fun genres(): Result<List<Genre>> = apiRun {
        val response = service.getGenres().response
        ensureOk(response)
        response.genres?.genre.orEmpty()
    }

    // --- playlists ---

    suspend fun playlists(): Result<List<Playlist>> = apiRun {
        val response = service.getPlaylists().response
        ensureOk(response)
        response.playlists?.playlist.orEmpty()
    }

    suspend fun playlist(id: String): Result<Playlist> = apiRun {
        val response = service.getPlaylist(id).response
        ensureOk(response)
        response.playlist ?: throw SubsonicException("PLAYLIST NOT FOUND")
    }

    /** Creates a playlist and returns its id (resolved via getPlaylists). */
    suspend fun createPlaylist(name: String, songIds: List<String>): Result<String> = apiRun {
        ensureOk(service.createPlaylist(name, songIds).response)
        service.getPlaylists().response.playlists?.playlist
            ?.firstOrNull { it.name == name }
            ?.id ?: throw SubsonicException("PLAYLIST NOT FOUND AFTER CREATE")
    }

    suspend fun renamePlaylist(playlistId: String, name: String): Result<Unit> = apiRun {
        ensureOk(service.updatePlaylist(playlistId, name = name).response)
    }

    suspend fun addToPlaylist(playlistId: String, songIds: List<String>): Result<Unit> = apiRun {
        ensureOk(service.updatePlaylist(playlistId, songIdToAdd = songIds).response)
    }

    suspend fun removeFromPlaylist(playlistId: String, indices: List<Int>): Result<Unit> = apiRun {
        ensureOk(service.updatePlaylist(playlistId, songIndexToRemove = indices).response)
    }

    suspend fun deletePlaylist(id: String): Result<Unit> = apiRun {
        ensureOk(service.deletePlaylist(id).response)
    }

    /** Everything the user has liked ("starred" in Subsonic terms). */
    suspend fun likedSongs(): Result<List<Child>> = apiRun {
        val response = service.getStarred2().response
        ensureOk(response)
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
        ensureOk(response)
        response.lyrics?.value?.takeIf { it.isNotBlank() }
            ?: throw SubsonicException("NO LYRICS FOUND")
    }

    /** Album detail incl. track list. */
    suspend fun album(id: String): Result<Album> = apiRun {
        val response = service.getAlbum(id).response
        ensureOk(response)
        response.album ?: throw SubsonicException("ALBUM NOT FOUND")
    }

    suspend fun search(query: String): Result<SearchResult3> = apiRun {
        val response = service.search3(query).response
        ensureOk(response)
        response.searchResult3 ?: SearchResult3()
    }

    suspend fun scrobble(id: String) {
        runCatching { service.scrobble(id, submission = true) }
    }

    // --- favorites ---

    suspend fun starTrack(id: String): Result<Unit> = apiRun {
        ensureOk(service.star(id = id).response)
    }

    suspend fun unstarTrack(id: String): Result<Unit> = apiRun {
        ensureOk(service.unstar(id = id).response)
    }

    suspend fun starAlbum(id: String): Result<Unit> = apiRun {
        ensureOk(service.star(albumId = id).response)
    }

    suspend fun unstarAlbum(id: String): Result<Unit> = apiRun {
        ensureOk(service.unstar(albumId = id).response)
    }

    // --- URL building for Coil / Media3 (auth params included) ---

    fun coverArtUrl(coverArtId: String?, size: Int = 480): String =
        "${settings.restUrl}getCoverArt?id=${coverArtId.orEmpty()}&size=$size&$authQuery"

    /** DSD-family sources Media3 can't decode raw (it ships no DSD decoder). */
    private val dsdSuffixes = setOf("dsf", "dff", "dsd")

    /**
     * maxBitRate = 0 is ORIGINAL quality — force `format=raw` so no server-side
     * transcode can slip in; capped values let the server pick its transcode
     * format (the cap is a ceiling, not a target).
     *
     * DSD exception (v1.8.1): raw DSF/DFF cannot be decoded by Media3, so
     * ORIGINAL asks for the server's lossless FLAC transcode instead — verified
     * against Navidrome (`format=flac` → `audio/flac`, its ffmpeg transcoder).
     */
    fun streamUrl(id: String, maxBitRate: Int = settings.maxBitRate, suffix: String? = null): String {
        val format = when {
            maxBitRate != 0 -> ""
            suffix?.lowercase() in dsdSuffixes -> "&format=flac"
            else -> "&format=raw"
        }
        // estimateContentLength: the response carries Content-Length so the
        // quality badge can report the stream's real bitrate (v1.8.2)
        return "${settings.restUrl}stream?id=$id&maxBitRate=$maxBitRate$format&estimateContentLength=true&$authQuery"
    }

    }

