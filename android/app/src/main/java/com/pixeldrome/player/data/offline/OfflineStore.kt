package com.pixeldrome.player.data.offline

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import com.pixeldrome.player.data.subsonic.ReplayGain

/** A locally stored track (metadata kept for the offline list UI). */
@Serializable
data class OfflineTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: String? = null,
    val coverArt: String? = null,
    val duration: Double? = null,
    /** Loudness metadata (§5) — offline copies keep their gains, no server needed. */
    val replayGain: ReplayGain? = null,
)

/**
 * On-device track storage for offline playback. Audio lives in app-private
 * storage (survives cache clears), with a JSON manifest for browsing.
 */
object OfflineStore {

    private val json = Json { ignoreUnknownKeys = true }
    private val http = OkHttpClient()
    private lateinit var root: File
    private lateinit var manifest: File

    private val _tracks = MutableStateFlow<List<OfflineTrack>>(emptyList())
    val tracks: StateFlow<List<OfflineTrack>> = _tracks.asStateFlow()

    fun init(context: Context) {
        root = File(context.filesDir, "offline").apply { mkdirs() }
        manifest = File(root, "manifest.json")
        _tracks.value = loadManifest()
    }

    fun isDownloaded(trackId: String): Boolean = audioFile(trackId).exists()

    fun localUri(trackId: String): String? =
        audioFile(trackId).takeIf { it.exists() }?.let { Uri.fromFile(it).toString() }

    fun audioFile(trackId: String): File = File(root, "${md5(trackId)}.audio")

    /** Downloads (or reuses) a track. Returns true when the file is present. */
    suspend fun download(track: OfflineTrack, streamUrl: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                if (isDownloaded(track.id)) {
                    remember(track)
                    return@runCatching true
                }
                val tmp = File(root, "${md5(track.id)}.tmp")
                http.newCall(Request.Builder().url(streamUrl).build()).execute().use { response ->
                    if (!response.isSuccessful) return@runCatching false
                    val body = response.body ?: return@runCatching false
                    tmp.outputStream().use { out -> body.byteStream().copyTo(out) }
                }
                if (!tmp.renameTo(audioFile(track.id))) return@runCatching false
                remember(track)
                true
            }.getOrDefault(false)
        }

    /** Test/lifecycle reset — downloads must not leak between sessions. */
    fun clearAll() {
        runCatching { root.listFiles()?.forEach { it.delete() } }
        _tracks.value = emptyList()
    }

    fun delete(trackId: String) {
        audioFile(trackId).delete()
        _tracks.update { list -> list.filterNot { it.id == trackId } }
        saveManifest()
    }

    private fun remember(track: OfflineTrack) {
        _tracks.update { list -> (list.filterNot { it.id == track.id } + track).sortedBy { it.title } }
        saveManifest()
    }

    private fun loadManifest(): List<OfflineTrack> = runCatching {
        json.decodeFromString<List<OfflineTrack>>(manifest.readText())
    }.getOrDefault(emptyList()).filter { isDownloaded(it.id) }

    private fun saveManifest() {
        runCatching { manifest.writeText(json.encodeToString(_tracks.value)) }
    }

    private fun md5(input: String): String =
        MessageDigest.getInstance("MD5").digest(input.toByteArray())
            .joinToString("") { "%02x".format(it) }
}
