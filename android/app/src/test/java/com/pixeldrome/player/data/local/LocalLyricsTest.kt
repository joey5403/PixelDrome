package com.pixeldrome.player.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Local lyrics (M11) — `.lrc` parsing and ID3v2 `USLT` extraction, both pure
 * byte/text math so the journey only has to prove the wiring.
 */
class LocalLyricsTest {

    /* --------------------------------- .lrc --------------------------------- */

    @Test
    fun lrcSyncedLines() {
        val data = LocalLyrics.parseLrc("[00:12.34]Line one\n[00:20]Line two\n")!!
        assertTrue(data.synced)
        assertEquals(listOf(12_340L to "Line one", 20_000L to "Line two"), data.lines)
    }

    @Test
    fun lrcFractionWidths() {
        val data = LocalLyrics.parseLrc("[00:01.5]a\n[00:02.50]b\n[00:03.500]c\n")!!
        assertEquals(listOf(1_500L to "a", 2_500L to "b", 3_500L to "c"), data.lines)
    }

    @Test
    fun lrcMultiStampSortsByTime() {
        val data = LocalLyrics.parseLrc("[00:50.00][00:10.00]Chorus\n[00:05.00]Verse\n")!!
        assertEquals(
            listOf(5_000L to "Verse", 10_000L to "Chorus", 50_000L to "Chorus"),
            data.lines,
        )
    }

    @Test
    fun lrcMetadataTagsAreDropped() {
        val data = LocalLyrics.parseLrc("[ar:Chip Masters]\n[ti:Pixel Song]\n[00:01.00]Hi\n")!!
        assertEquals(listOf(1_000L to "Hi"), data.lines)
    }

    @Test
    fun lrcPlainTextFallback() {
        val data = LocalLyrics.parseLrc("just text\nmore lines\n")!!
        assertFalse(data.synced)
        assertEquals(listOf(null to "just text", null to "more lines"), data.lines)
    }

    @Test
    fun lrcBlankHasNoLyrics() {
        assertNull(LocalLyrics.parseLrc("  \n\n"))
        assertNull(LocalLyrics.parseLrc("[ar:nothing else]"))
    }

    /* -------------------------------- ID3 USLT ------------------------------- */

    @Test
    fun usltUtf8WithoutDescriptor() {
        val tag = id3v23(frame23("USLT", usltFrame(3, byteArrayOf(0), "HELLO\nWORLD".toByteArray())))
        assertEquals("HELLO\nWORLD", LocalLyrics.usltText(tag))
    }

    @Test
    fun usltLatin1WithDescriptor() {
        val body = usltFrame(
            0,
            "desc".toByteArray() + byteArrayOf(0),
            byteArrayOf(0x63, 0x61, 0x66, 0xE9.toByte()), // "café"
        )
        assertEquals("café", LocalLyrics.usltText(id3v23(frame23("USLT", body))))
    }

    @Test
    fun usltUtf16BomWithEmptyDescriptor() {
        val text = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + "HELLO".toByteArray(Charsets.UTF_16LE)
        val body = usltFrame(1, byteArrayOf(0, 0), text)
        assertEquals("HELLO", LocalLyrics.usltText(id3v23(frame23("USLT", body))))
    }

    @Test
    fun usltV24SyncsafeFrameSize() {
        val body = usltFrame(3, byteArrayOf(0), "V24".toByteArray())
        val frame = "USLT".toByteArray() + syncsafe(body.size) + byteArrayOf(0, 0) + body
        assertEquals("V24", LocalLyrics.usltText(id3v2("4", frame)))
    }

    @Test
    fun usltV22UltFrame() {
        val body = usltFrame(3, byteArrayOf(0), "V22".toByteArray())
        val frame = "ULT".toByteArray() + be24(body.size) + body
        assertEquals("V22", LocalLyrics.usltText(id3v2("2", frame)))
    }

    @Test
    fun usltSkipsOtherFrames() {
        val title = frame23("TIT2", byteArrayOf(3) + "Pixel Song".toByteArray())
        val lyric = frame23("USLT", usltFrame(3, byteArrayOf(0), "AFTER TAGS".toByteArray()))
        assertEquals("AFTER TAGS", LocalLyrics.usltText(id3v23(title + lyric)))
    }

    @Test
    fun usltAbsentReturnsNull() {
        assertNull(LocalLyrics.usltText(id3v23(frame23("TIT2", byteArrayOf(3) + "x".toByteArray()))))
        assertNull(LocalLyrics.usltText("not an mp3 at all".toByteArray()))
        assertNull(LocalLyrics.usltText(ByteArray(4)))
    }

    /* ----------------------- FLAC Vorbis comments (v1.9) -------------------- */

    @Test
    fun flacVorbisUnsyncedLyrics() {
        val flac = flac(streamInfo(), vorbis("UNSYNCEDLYRICS" to "hello\nworld"))
        assertEquals("hello\nworld", LocalLyrics.flacVorbisLyrics(flac))
    }

    @Test
    fun flacVorbisPrefersPlainLyricsTag() {
        val flac = flac(streamInfo(), vorbis("UNSYNCEDLYRICS" to "other", "LYRICS" to "preferred"))
        assertEquals("preferred", LocalLyrics.flacVorbisLyrics(flac))
    }

    @Test
    fun flacVorbisBase64Variant() {
        val b64 = java.util.Base64.getEncoder().encodeToString("from base64".toByteArray())
        val flac = flac(streamInfo(), vorbis("LYRICS_BASE64" to b64))
        assertEquals("from base64", LocalLyrics.flacVorbisLyrics(flac))
    }

    @Test
    fun flacVorbisSkipsPictureBlocks() {
        val flac = flac(
            streamInfo(),
            block(6, ByteArray(64) { it.toByte() }), // PICTURE
            vorbis("LYRICS" to "late"),
        )
        assertEquals("late", LocalLyrics.flacVorbisLyrics(flac))
    }

    @Test
    fun flacWithoutLyricsIsNull() {
        assertNull(LocalLyrics.flacVorbisLyrics(flac(streamInfo(last = true))))
        assertNull(LocalLyrics.flacVorbisLyrics(flac(streamInfo(), vorbis("ARTIST" to "nobody"))))
        assertNull(LocalLyrics.flacVorbisLyrics("not a flac file".toByteArray()))
        assertNull(LocalLyrics.flacVorbisLyrics(byteArrayOf(0x66, 0x4C, 0x61, 0x43))) // truncated
        assertNull(LocalLyrics.flacVorbisLyrics(flac(streamInfo(), block(4, ByteArray(10))))) // junk block
    }

    /* ------------------------------- tag builders ---------------------------- */

    private fun usltFrame(encoding: Int, descriptor: ByteArray, text: ByteArray): ByteArray =
        byteArrayOf(encoding.toByte()) + "eng".toByteArray() + descriptor + text

    private fun id3v23(frames: ByteArray): ByteArray = id3v2("3", frames)

    private fun id3v2(major: String, frames: ByteArray): ByteArray =
        "ID3".toByteArray() + byteArrayOf(major.toInt().toByte(), 0, 0) + syncsafe(frames.size) + frames

    private fun frame23(id: String, body: ByteArray): ByteArray =
        id.toByteArray() + be32(body.size) + byteArrayOf(0, 0) + body

    private fun syncsafe(v: Int): ByteArray = byteArrayOf(
        ((v shr 21) and 0x7F).toByte(),
        ((v shr 14) and 0x7F).toByte(),
        ((v shr 7) and 0x7F).toByte(),
        (v and 0x7F).toByte(),
    )

    private fun be32(v: Int): ByteArray = byteArrayOf(
        (v shr 24).toByte(), (v shr 16).toByte(), (v shr 8).toByte(), v.toByte(),
    )

    private fun be24(v: Int): ByteArray =
        byteArrayOf((v shr 16).toByte(), (v shr 8).toByte(), v.toByte())

    /* ------------------------------ FLAC builders ---------------------------- */

    private fun block(type: Int, payload: ByteArray, last: Boolean = false): ByteArray {
        val header = byteArrayOf(
            ((if (last) 0x80 else 0) or type).toByte(),
            ((payload.size shr 16) and 0xFF).toByte(),
            ((payload.size shr 8) and 0xFF).toByte(),
            (payload.size and 0xFF).toByte(),
        )
        return header + payload
    }

    private fun streamInfo(last: Boolean = false): ByteArray = block(0, ByteArray(34), last)

    private fun vorbis(vararg entries: Pair<String, String>): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        fun u32(v: Int) = out.write(
            byteArrayOf(
                (v and 0xFF).toByte(), ((v shr 8) and 0xFF).toByte(),
                ((v shr 16) and 0xFF).toByte(), ((v shr 24) and 0xFF).toByte(),
            ),
        )
        val vendor = "PixelDromeTest".toByteArray()
        u32(vendor.size)
        out.write(vendor)
        u32(entries.size)
        entries.forEach { (k, v) ->
            val e = "$k=$v".toByteArray()
            u32(e.size)
            out.write(e)
        }
        return block(4, out.toByteArray())
    }

    private fun flac(vararg blocks: ByteArray): ByteArray =
        "fLaC".toByteArray() + blocks.fold(ByteArray(0)) { acc, b -> acc + b }
}
