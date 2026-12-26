package com.pixeldrome.player.data.local

import android.content.Context
import android.os.Build
import android.provider.MediaStore
import com.pixeldrome.player.data.subsonic.Child
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Device music (MediaStore) mapped into the Subsonic [Child] model as
 * `local:<mediaStoreId>` rows — the "mixed library" play (roadmap M8).
 *
 * Everything downstream (queue, likes, widget, notification, session
 * restore) reuses the server pipeline untouched: the ids namespaced with
 * [ID_PREFIX] can never collide with server track ids, and star/unstar calls
 * are guarded by [isLocal] so a local like never reaches the server.
 *
 * Open for tests: the e2e journey swaps a permission-denied stub through the
 * container to exercise the LOCAL gate deterministically (a real permission
 * *revoke* kills an Android process mid-run, which would take the
 * instrumentation down with it).
 */
open class LocalMusicRepository(private val context: Context) {

    /** One artist's worth of albums. */
    data class LocalArtist(val name: String, val albums: List<LocalAlbum>)

    /** One album (album + artist key) with its tracks in track order. */
    data class LocalAlbum(
        val name: String,
        val artist: String,
        val coverArt: String?,
        val songs: List<Child>,
    )

    companion object {
        const val ID_PREFIX = "local:"

        /** True for device tracks (`local:` ids) — never star these on the server. */
        fun isLocal(trackId: String): Boolean = trackId.startsWith(ID_PREFIX)

        fun mediaStoreId(trackId: String): Long? =
            trackId.removePrefix(ID_PREFIX).toLongOrNull()

        private val PROJECTION = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.ARTIST_ID,
        )

        /** MediaStore has no bitrate column below API 30 — derive it. */
        internal fun derivedBitRate(bytes: Long, durationMs: Long): Int? =
            if (bytes > 0 && durationMs > 0) (bytes * 8 / durationMs).toInt() else null

        /** Canonical album-art URI for a MediaStore album id. */
        private fun albumArtUri(albumId: Long): String =
            "content://media/external/audio/albumart/$albumId"
    }

    /** Media permission for this API band (lazy-asked on the LOCAL screen). */
    val permission: String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            android.Manifest.permission.READ_MEDIA_AUDIO
        } else {
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        }

    open fun hasPermission(): Boolean =
        context.checkSelfPermission(permission) == android.content.pm.PackageManager.PERMISSION_GRANTED

    /** Playback URI for a `local:` track id (Media3 speaks `content://`). */
    fun contentUri(trackId: String): String? =
        mediaStoreId(trackId)?.let {
            "${MediaStore.Audio.Media.EXTERNAL_CONTENT_URI}/$it"
        }

    /** All device music, newest first. */
    suspend fun tracks(): List<Child> = withContext(Dispatchers.IO) { queryAll() }

    /** Album-grouped view (album + artist as one key). */
    suspend fun albums(): List<LocalAlbum> = withContext(Dispatchers.IO) {
        queryAll()
            .groupBy { "${it.album}\u0000${it.artist}" }
            .values
            .map { songs ->
                LocalAlbum(
                    name = songs.first().album ?: "UNKNOWN",
                    artist = songs.first().artist ?: "UNKNOWN",
                    coverArt = songs.first().coverArt,
                    songs = songs.sortedBy { it.track ?: Int.MAX_VALUE },
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    /** Artist-grouped view. */
    suspend fun artists(): List<LocalArtist> = withContext(Dispatchers.IO) {
        albums()
            .groupBy { it.artist }
            .map { (name, list) -> LocalArtist(name, list) }
            .sortedBy { it.name.lowercase() }
    }

    /** Resolves a single `local:` id back to its row (LIKED screen needs this). */
    suspend fun resolve(trackId: String): Child? = withContext(Dispatchers.IO) {
        val id = mediaStoreId(trackId) ?: return@withContext null
        queryAll().firstOrNull { mediaStoreId(it.id) == id }
    }

    private fun queryAll(): List<Child> {
        if (!hasPermission()) return emptyList()
        val out = mutableListOf<Child>()
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            PROJECTION,
            "${MediaStore.Audio.Media.IS_MUSIC} = 1",
            null,
            "${MediaStore.Audio.Media.DATE_ADDED} DESC",
        )?.use { c ->
            val i = ColumnIndex(c)
            while (c.moveToNext()) out.add(i.toChild(c))
        }
        return out
    }

    /** Cursor column offsets resolved once per scan. */
    private class ColumnIndex(c: android.database.Cursor) {
        val id = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val title = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val album = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
        val artist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val track = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
        val year = c.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
        val duration = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val data = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
        val size = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
        val mime = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
        val albumId = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
        val artistId = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST_ID)

        fun toChild(c: android.database.Cursor): Child {
            val mediaId = c.getLong(id)
            val path = c.getString(data).orEmpty()
            val durationMs = c.getLong(duration)
            val bytes = c.getLong(size)
            return Child(
                id = "$ID_PREFIX$mediaId",
                title = c.getString(title)?.ifBlank { null } ?: path.substringAfterLast('/'),
                album = c.getString(album)?.ifBlank { null } ?: "UNKNOWN",
                artist = c.getString(artist)?.ifBlank { null } ?: "UNKNOWN",
                track = c.getInt(track).takeIf { it in 1..9999 },
                year = c.getInt(year).takeIf { it > 0 },
                coverArt = c.getLong(albumId).takeIf { it > 0 }?.let(::albumArtUri),
                duration = durationMs.takeIf { it > 0 }?.div(1000.0),
                bitRate = derivedBitRate(bytes, durationMs),
                contentType = c.getString(mime),
                suffix = path.substringAfterLast('.', "").ifBlank { null }?.lowercase(),
                albumId = "local-album:${c.getLong(albumId)}",
                artistId = "local-artist:${c.getLong(artistId)}",
                path = path,
                size = bytes.takeIf { it > 0 }?.toDouble(),
            )
        }
    }
}
