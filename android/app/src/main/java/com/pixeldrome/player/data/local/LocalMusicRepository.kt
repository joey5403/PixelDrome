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
 *
 * Library roots (M10): the library holds the folders the user picked — a set
 * of MediaStore top-level dirs ([roots], empty = every folder). The filter is
 * path math over the rows MediaStore already returns; there is no own index.
 * [resolve] deliberately bypasses it: likes, queue and session restore keep
 * working for tracks whose folder was unchecked afterwards.
 */
open class LocalMusicRepository(
    private val context: Context,
    /** Included library roots (MediaStore top-level folders); empty = all. */
    private val roots: suspend () -> Set<String> = { emptySet() },
) {

    /** One artist's worth of albums. */
    data class LocalArtist(val name: String, val albums: List<LocalAlbum>)

    /** A media folder offered for the library picker, with its track count
     *  and — since M16 — its nested subfolders (the picker drills). */
    data class LibraryFolder(
        val path: String,
        val trackCount: Int,
        val children: List<LibraryFolder> = emptyList(),
    )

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

        /**
         * The library root a device track belongs to — the first directory
         * below its storage volume (`/storage/emulated/0/Music/Sub/a.mp3` →
         * `/storage/emulated/0/Music`). Pure path math, JVM-tested.
         */
        internal fun topLevelRoot(path: String): String {
            val segments = path.split('/').filter { it.isNotEmpty() }
            if (segments.isEmpty()) return "/"
            val dirs = segments.dropLast(1) // the file name
            val volume = volumeSegments(segments)
            val kept = if (dirs.size > volume) dirs.take(volume + 1) else dirs
            return "/" + kept.joinToString("/")
        }

        /**
         * In-library check: every folder when [roots] is empty (the default);
         *  otherwise the track sits under one of the picked roots at ANY depth
         *  (M16: roots may be nested folders, not just top level).
         */
        internal fun inLibrary(path: String, roots: Set<String>): Boolean =
            roots.isEmpty() || roots.any { root ->
                root == "/" || path == root || path.startsWith("$root/")
            }

        /**
         * Remove [path] from the covered set (M16): a covering root splits into
         * its children so "the tree minus one folder" stays expressible with
         * include-only roots.
         */
        internal fun excludeFrom(
            roots: Set<String>,
            path: String,
            childrenOf: (String) -> List<String>,
        ): Set<String> {
            val out = mutableSetOf<String>()
            for (root in roots) {
                if (root == path) continue
                if (path.startsWith("$root/")) {
                    // root covers the excluded path — expand one level and recurse
                    for (child in childrenOf(root)) out.addAll(excludeFrom(setOf(child), path, childrenOf))
                } else {
                    out.add(root)
                }
            }
            return out
        }

        /**
         * System sound dirs are never in the library — they hold ringtones and
         * alarms, not music (M10). Matched on the root folder name.
         */
        internal fun isSystemSoundRoot(root: String): Boolean =
            root.substringAfterLast('/') in setOf("Alarms", "Notifications", "Ringtones")

        /** Segments making up the storage volume root of a `DATA` path. */
        private fun volumeSegments(segments: List<String>): Int = when {
            segments[0] == "storage" && segments.getOrNull(1) == "emulated" -> 3
            segments[0] == "storage" && segments.getOrNull(1) == "self" -> 3
            segments[0] == "mnt" && segments.getOrNull(1) == "media_rw" -> 3
            segments[0] == "storage" -> 2 // SD / OTG volume ids (/storage/ABCD-1234)
            segments[0] == "mnt" -> 2 // legacy mounts (/mnt/sdcard)
            else -> 1 // legacy /sdcard
        }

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

    /** In-library device music, newest first. */
    suspend fun tracks(): List<Child> = withContext(Dispatchers.IO) { queryAll() }

    /** Every folder holding device music, with counts — as a tree (M16: the
     *  picker drills nested folders, not just top level). */
    suspend fun folders(): List<LibraryFolder> = withContext(Dispatchers.IO) {
        // direct track count per containing dir…
        val direct = mutableMapOf<String, Int>()
        val roots = sortedSetOf<String>()
        val allDirs = mutableSetOf<String>()
        for (track in queryAll(withinRoots = false)) {
            val path = track.path.orEmpty()
            if (path.isEmpty()) continue
            val dir = path.substringBeforeLast('/')
            if (dir.isEmpty()) continue
            direct[dir] = (direct[dir] ?: 0) + 1
            // …and every ancestor up to its volume-aware root, so the tree
            // connects. topLevelRoot takes a FILE path — the dir is its parent.
            val root = topLevelRoot(path)
            roots.add(root)
            allDirs.add(root)
            var node = dir
            while (node.isNotEmpty() && node != root) {
                allDirs.add(node)
                node = node.substringBeforeLast('/')
            }
        }
        fun build(path: String): LibraryFolder {
            val children = allDirs
                .filter { it != path && it.substringBeforeLast('/') == path }
                .sorted()
                .map { build(it) }
            val total = (direct[path] ?: 0) + children.sumOf { it.trackCount }
            return LibraryFolder(path, total, children)
        }
        roots.map { build(it) }
    }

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

    /**
     * Resolves a single `local:` id back to its row (LIKED screen needs this).
     * Unfiltered on purpose — history survives an unchecked folder.
     */
    suspend fun resolve(trackId: String): Child? = withContext(Dispatchers.IO) {
        val id = mediaStoreId(trackId) ?: return@withContext null
        queryAll(withinRoots = false).firstOrNull { mediaStoreId(it.id) == id }
    }

    private suspend fun queryAll(withinRoots: Boolean = true): List<Child> {
        if (!hasPermission()) return emptyList()
        val allowed = if (withinRoots) roots() else emptySet()
        val out = mutableListOf<Child>()
        // No IS_MUSIC filter: on Android 10+ that column is directory-derived
        // (1 for Music/, 0 for everything else) and write-locked after scan —
        // it would silently lock the library to one folder and defeat the
        // user-picked media folders (M10). The audio collection already holds
        // audio rows only; system sound dirs are dropped in Kotlin instead.
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            PROJECTION,
            null,
            null,
            "${MediaStore.Audio.Media.DATE_ADDED} DESC",
        )?.use { c ->
            val i = ColumnIndex(c)
            while (c.moveToNext()) {
                val child = i.toChild(c)
                val root = topLevelRoot(child.path.orEmpty())
                if (!isSystemSoundRoot(root) && inLibrary(child.path.orEmpty(), allowed)) out.add(child)
            }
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
