package com.pixeldrome.player.data.subsonic

import com.pixeldrome.player.data.ServerSettings
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/** Subsonic REST endpoints (JSON). Base path: `<server>/rest/`. */
interface SubsonicService {

    @GET("ping")
    suspend fun ping(): Envelope

    @GET("getAlbumList2")
    suspend fun getAlbumList2(
        @Query("type") type: String,
        @Query("size") size: Int,
        @Query("offset") offset: Int,
        @Query("genre") genre: String? = null,
        @Query("from") from: Int? = null,
        @Query("to") to: Int? = null,
    ): Envelope

    @GET("getRandomSongs")
    suspend fun getRandomSongs(@Query("size") size: Int): Envelope

    @GET("getArtists")
    suspend fun getArtists(): Envelope

    @GET("getArtist")
    suspend fun getArtist(@Query("id") id: String): Envelope

    @GET("getGenres")
    suspend fun getGenres(): Envelope

    @GET("getMusicFolders")
    suspend fun getMusicFolders(): Envelope

    @GET("getIndexes")
    suspend fun getIndexes(): Envelope

    @GET("getMusicDirectory")
    suspend fun getMusicDirectory(@Query("id") id: String): Envelope

    @GET("getPlaylists")
    suspend fun getPlaylists(): Envelope

    @GET("getPlaylist")
    suspend fun getPlaylist(@Query("id") id: String): Envelope

    @GET("createPlaylist")
    suspend fun createPlaylist(
        @Query("name") name: String,
        @Query("songId") songIds: List<String>? = null,
    ): Envelope

    @GET("updatePlaylist")
    suspend fun updatePlaylist(
        @Query("playlistId") playlistId: String,
        @Query("name") name: String? = null,
        @Query("songIdToAdd") songIdToAdd: List<String>? = null,
        @Query("songIndexToRemove") songIndexToRemove: List<Int>? = null,
    ): Envelope

    @GET("deletePlaylist")
    suspend fun deletePlaylist(@Query("id") id: String): Envelope

    @GET("getStarred2")
    suspend fun getStarred2(): Envelope

    @GET("getLyricsBySongId")
    suspend fun getLyricsBySongId(@Query("id") id: String): Envelope

    @GET("getLyrics")
    suspend fun getLyrics(
        @Query("artist") artist: String? = null,
        @Query("title") title: String? = null,
    ): Envelope

    @GET("getAlbum")
    suspend fun getAlbum(@Query("id") id: String): Envelope

    @GET("search3")
    suspend fun search3(
        @Query("query") query: String,
        @Query("artistCount") artistCount: Int = 0,
        @Query("albumCount") albumCount: Int = 10,
        @Query("songCount") songCount: Int = 30,
    ): Envelope

    @GET("scrobble")
    suspend fun scrobble(
        @Query("id") id: String,
        @Query("submission") submission: Boolean,
    ): Envelope

    @GET("star")
    suspend fun star(
        @Query("id") id: String? = null,
        @Query("albumId") albumId: String? = null,
        @Query("artistId") artistId: String? = null,
    ): Envelope

    @GET("unstar")
    suspend fun unstar(
        @Query("id") id: String? = null,
        @Query("albumId") albumId: String? = null,
        @Query("artistId") artistId: String? = null,
    ): Envelope
}

object SubsonicClient {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
        explicitNulls = false
    }

    fun create(settings: ServerSettings): SubsonicService {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                // Append salted-MD5 auth params to every request
                val builder = chain.request().url.newBuilder()
                SubsonicAuth.authParams(settings.username, settings.password)
                    .forEach { (key, value) -> builder.addQueryParameter(key, value) }
                chain.proceed(chain.request().newBuilder().url(builder.build()).build())
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(settings.restUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(SubsonicService::class.java)
    }
}
