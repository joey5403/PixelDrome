package com.pixeldrome.player.data.local

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.pixeldrome.player.data.subsonic.Child
import com.pixeldrome.player.data.subsonic.SubsonicRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lyrics for `local:` tracks (roadmap M11) — the file's own words only, never
 * fetched (privacy default): a `.lrc` sidecar matched by base name wins, then
 * an embedded ID3v2 `USLT` frame.
 *
 * Scoped-storage note: sidecars can't be read by raw path — the `.lrc` is
 * found as its own MediaStore row and opened via `content://`. Rows the app
 * did not contribute may be unreadable on API 33+ (audio-only permission);
 * there the lookup degrades silently to embedded USLT.
 */
object LocalLyrics {

    /** Sidecar first (better formatting usually), embedded USLT second. */
    suspend fun lyrics(context: Context, track: Child, contentUri: String):
        SubsonicRepository.LyricsData? = withContext(Dispatchers.IO) {
        sidecar(context, track)?.let { return@withContext it }
        uslt(context, contentUri)
    }

    /* ------------------------------ .lrc sidecar ------------------------------ */

    private fun sidecar(context: Context, track: Child): SubsonicRepository.LyricsData? {
        val name = track.path?.substringAfterLast('/')?.substringBeforeLast('.')
            ?.takeIf { it.isNotBlank() } ?: return null
        return runCatching {
            val files = MediaStore.Files.getContentUri("external")
            // prefix match: contributed/Downloaded sidecars may carry an extra
            // extension ("x.lrc.txt" — MediaStore enforces mime↔extension)
            context.contentResolver.query(
                files,
                arrayOf(MediaStore.Files.FileColumns._ID),
                "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?",
                arrayOf("$name.lrc%"),
                null,
            )?.use { c ->
                if (!c.moveToFirst()) return@runCatching null
                val uri = ContentUris.withAppendedId(files, c.getLong(0))
                context.contentResolver.openInputStream(uri)?.use {
                    parseLrc(it.readBytes().decodeToString())
                }
            }
        }.getOrNull()
    }

    /**
     * LRC: `[mm:ss.xx]line` (several stamps per line allowed). Lines without
     * stamps fall back to plain lyrics; `[ar:…]`-style metadata is dropped.
     * Pure text math, JVM-tested.
     */
    internal fun parseLrc(text: String): SubsonicRepository.LyricsData? {
        val stamp = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
        val timed = mutableListOf<Pair<Long, String>>()
        val plain = mutableListOf<String>()
        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            val lyric = stamp.replace(line, "").trim()
            val stamps = stamp.findAll(line).toList()
            if (stamps.isEmpty()) {
                if (lyric.isNotEmpty() && !line.startsWith("[")) plain.add(lyric)
                continue
            }
            if (lyric.isEmpty()) continue
            for (m in stamps) {
                val (min, sec, frac) = m.destructured
                timed.add(
                    min.toLong() * 60_000 + sec.toLong() * 1000 + fracMillis(frac) to lyric,
                )
            }
        }
        if (timed.isNotEmpty()) {
            return SubsonicRepository.LyricsData(
                lines = timed.sortedBy { it.first }.map { it.first to it.second },
                synced = true,
            )
        }
        return plain.takeIf { it.isNotEmpty() }?.let {
            SubsonicRepository.LyricsData(lines = it.map { line -> null to line }, synced = false)
        }
    }

    /** "5" → 500ms, "50" → 500ms, "500" → 500ms (LRC fractions are decimal). */
    private fun fracMillis(frac: String): Long = when (frac.length) {
        0 -> 0L
        1 -> frac.toLong() * 100
        2 -> frac.toLong() * 10
        else -> frac.take(3).toLong()
    }

    /* --------------------------- embedded ID3 USLT --------------------------- */

    private fun uslt(context: Context, contentUri: String): SubsonicRepository.LyricsData? =
        runCatching {
            val bytes = context.contentResolver.openInputStream(Uri.parse(contentUri))
                ?.use { it.readBytes() } ?: return@runCatching null
            usltText(bytes)?.let { text ->
                val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }
                if (lines.isEmpty()) null
                else SubsonicRepository.LyricsData(
                    lines = lines.map { null to it },
                    synced = false,
                )
            }
        }.getOrNull()

    /**
     * ID3v2.2/2.3/2.4 `USLT` frame text (unsynced lyrics live in the tag).
     * Pure byte math, JVM-tested. Extended headers and unsynchronisation are
     * skipped in practice — USLT-carrying tags rarely use them.
     */
    internal fun usltText(bytes: ByteArray): String? {
        if (bytes.size < 10) return null
        if (bytes[0] != 'I'.code.toByte() || bytes[1] != 'D'.code.toByte() ||
            bytes[2] != '3'.code.toByte()
        ) return null
        val major = bytes[3].toInt() and 0xFF
        if (major !in 2..4) return null
        val tagEnd = minOf(10 + syncsafe(bytes, 6), bytes.size)
        var pos = 10
        while (pos < tagEnd) {
            val header = if (major == 2) 6 else 10
            if (pos + header > tagEnd) break
            val idLen = if (major == 2) 3 else 4
            val id = bytes.decodeToString(pos, pos + idLen)
            val size = when (major) {
                2 -> be24(bytes, pos + 3)
                4 -> syncsafe(bytes, pos + 4)
                else -> be32(bytes, pos + 4)
            }
            if (size <= 0) break
            if (id == "USLT" || id == "ULT") {
                return usltFrame(bytes.copyOfRange(pos + header, minOf(pos + header + size, tagEnd)))
            }
            pos += header + size
        }
        return null
    }

    /** One USLT frame body: encoding byte · language (3) · descriptor · text. */
    private fun usltFrame(frame: ByteArray): String? {
        if (frame.size < 5) return null
        val encoding = frame[0].toInt() and 0xFF
        val wide = encoding == 1 || encoding == 2 // UTF-16 terminators are 2 bytes
        var p = 4 // encoding + 3-byte language
        while (p + 1 < frame.size && !(frame[p] == 0.toByte() && (!wide || frame[p + 1] == 0.toByte()))) {
            p += if (wide) 2 else 1
        }
        p += if (wide) 2 else 1 // the descriptor terminator itself
        if (p >= frame.size) return null
        val text = frame.copyOfRange(p, frame.size)
        return when (encoding) {
            0 -> String(text, Charsets.ISO_8859_1)
            1 -> String(text, Charsets.UTF_16) // BOM-aware
            2 -> String(text, Charsets.UTF_16BE)
            else -> String(text, Charsets.UTF_8)
        }.trim().takeIf { it.isNotBlank() }
    }

    private fun syncsafe(b: ByteArray, at: Int): Int =
        ((b[at].toInt() and 0x7F) shl 21) or ((b[at + 1].toInt() and 0x7F) shl 14) or
            ((b[at + 2].toInt() and 0x7F) shl 7) or (b[at + 3].toInt() and 0x7F)

    private fun be32(b: ByteArray, at: Int): Int =
        ((b[at].toInt() and 0xFF) shl 24) or ((b[at + 1].toInt() and 0xFF) shl 16) or
            ((b[at + 2].toInt() and 0xFF) shl 8) or (b[at + 3].toInt() and 0xFF)

    private fun be24(b: ByteArray, at: Int): Int =
        ((b[at].toInt() and 0xFF) shl 16) or ((b[at + 1].toInt() and 0xFF) shl 8) or
            (b[at + 2].toInt() and 0xFF)
}
