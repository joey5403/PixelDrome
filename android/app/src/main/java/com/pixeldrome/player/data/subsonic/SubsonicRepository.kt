package com.pixeldrome.player.data.subsonic

import com.pixeldrome.player.data.ServerSettings

class SubsonicException(message: String) : Exception(message)

/**
 * High-level Subsonic API access. One instance per server session;
 * created from [ServerSettings] after login. Errors surface as
 * [SubsonicException] with an arcade-style message where possible.
 */
class SubsonicRepository(val settings: ServerSettings) {

    private val service = SubsonicClient.create(settings)

    /** Login / connection test. */
    suspend fun ping(): Result<Unit> = runCatching {
        check(service.ping().response)
    }

    /** Library views. [type] is a Subsonic AlbumListType: recent, newest, frequent… */
    suspend fun albumList(type: String, size: Int = 60): Result<List<Album>> = runCatching {
        val response = service.getAlbumList2(type, size, offset = 0).response
        check(response)
        response.albumList2?.album.orEmpty()
    }

    /** Album detail incl. track list. */
    suspend fun album(id: String): Result<Album> = runCatching {
        val response = service.getAlbum(id).response
        check(response)
        response.album ?: throw SubsonicException("ALBUM NOT FOUND")
    }

    suspend fun search(query: String): Result<SearchResult3> = runCatching {
        val response = service.search3(query).response
        check(response)
        response.searchResult3 ?: SearchResult3()
    }

    suspend fun scrobble(id: String) {
        runCatching { service.scrobble(id, submission = true) }
    }

    // --- URL building for Coil / Media3 (auth params included) ---

    fun coverArtUrl(coverArtId: String?, size: Int = 480): String =
        "${settings.restUrl}getCoverArt?id=${coverArtId.orEmpty()}&size=$size&${authQuery()}"

    fun streamUrl(id: String, maxBitRate: Int = 0): String =
        "${settings.restUrl}stream?id=$id&maxBitRate=$maxBitRate&${authQuery()}"

    private fun authQuery(): String {
        val salt = SubsonicAuth.newSalt()
        val token = SubsonicAuth.token(settings.password, salt)
        return "u=${settings.username}&t=$token&s=$salt" +
            "&c=${SubsonicAuth.CLIENT_NAME}&v=${SubsonicAuth.API_VERSION}"
    }

    /** Throws [SubsonicException] if the response carries an error. */
    private fun check(response: SubsonicResponse) {
        if (response.status != "ok") {
            throw SubsonicException(response.error?.message?.uppercase() ?: "SERVER ERROR")
        }
    }
}
