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
}
