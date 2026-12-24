package com.pixeldrome.player.playback

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** A track's precomputed spectrum: one 16-band bar frame per 100ms. */
class BarMap(val frames: List<IntArray>)

/**
 * Computes the visualizer's bar map straight from the audio file — the classic
 * way (Winamp-style): decode the track, FFT window by window, cache the result.
 * No runtime audio capture, no RECORD_AUDIO permission.
 *
 * Cost: the track is downloaded once more for analysis (LAN servers don't
 * care; a shared playback cache removes it entirely when offline support lands).
 */
object TrackAnalyzer {

    private const val BANDS = Spectrum.BANDS
    private const val FFT_SIZE = 256
    private const val FRAME_HZ = 10 // one bar frame per 100ms
    private const val DECAY = 0.82f

    private val http = OkHttpClient()
    private val memoryCache = ConcurrentHashMap<String, BarMap>()
    private lateinit var cacheDir: File

    fun init(context: Context) {
        cacheDir = File(context.cacheDir, "spectrum").apply { mkdirs() }
    }

    /** Suspend until the bar map is ready (memory → disk → download+decode). */
    suspend fun analyze(trackId: String, streamUrl: String): BarMap? {
        memoryCache[trackId]?.let { return it }
        val key = md5(trackId)
        val barsFile = File(cacheDir, "$key.bars")
        if (barsFile.exists()) {
            loadBars(barsFile)?.let {
                memoryCache[trackId] = it
                return it
            }
        }
        return runCatching {
            // prefer the offline copy when present — no extra download
            val audioFile = com.pixeldrome.player.data.offline.OfflineStore.audioFile(trackId)
                .takeIf { it.exists() }
                ?: File(cacheDir, "$key.audio").also { cache ->
                    if (!cache.exists() || cache.length() == 0L) download(streamUrl, cache)
                }
            val map = analyzeFile(audioFile)
            saveBars(barsFile, map)
            memoryCache[trackId] = map
            map
        }.getOrNull()
    }

    /* ----------------------------- download ----------------------------- */

    private fun download(url: String, target: File) {
        val response = http.newCall(Request.Builder().url(url).build()).execute()
        response.use {
            if (!it.isSuccessful) error("download failed: ${it.code}")
            val body = it.body ?: error("empty body")
            target.outputStream().use { out -> body.byteStream().copyTo(out) }
        }
    }

    /* ------------------------------ decode ------------------------------ */

    private fun analyzeFile(file: File): BarMap {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(file.absolutePath)
            val trackIndex = (0 until extractor.trackCount).firstOrNull { i ->
                extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)
                    ?.startsWith("audio/") == true
            } ?: return BarMap(emptyList())
            extractor.selectTrack(trackIndex)
            val format = extractor.getTrackFormat(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME)!!
            val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            val hop = (sampleRate / FRAME_HZ).coerceAtLeast(1)

            val sink = FrameSink(hop)
            if (mime == MediaFormat.MIMETYPE_AUDIO_RAW) {
                readRawSamples(extractor, channels, sink)
            } else {
                decodeCompressed(extractor, mime, channels, sink)
            }
            return BarMap(sink.frames)
        } finally {
            extractor.release()
        }
    }

    /** WAV/PCM: sample data is already PCM, no decoder needed. */
    private fun readRawSamples(extractor: MediaExtractor, channels: Int, sink: FrameSink) {
        val buffer = ByteBuffer.allocate(64 * 1024).order(ByteOrder.nativeOrder())
        while (true) {
            buffer.clear()
            val size = extractor.readSampleData(buffer, 0)
            if (size < 0) break
            sink.feed(buffer, channels)
            extractor.advance()
        }
    }

    /** Compressed formats: MediaCodec decodes to 16-bit PCM. */
    private fun decodeCompressed(extractor: MediaExtractor, mime: String, channels: Int, sink: FrameSink) {
        val decoder = MediaCodec.createDecoderByType(mime)
        try {
            decoder.configure(extractor.getTrackFormat(extractor.sampleTrackIndex), null, null, 0)
            decoder.start()
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            while (!outputDone) {
                if (!inputDone) {
                    val inIndex = decoder.dequeueInputBuffer(10_000)
                    if (inIndex >= 0) {
                        val inBuf = decoder.getInputBuffer(inIndex)!!
                        inBuf.clear()
                        val size = extractor.readSampleData(inBuf, 0)
                        if (size < 0) {
                            decoder.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            decoder.queueInputBuffer(inIndex, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIndex = decoder.dequeueOutputBuffer(info, 10_000)
                if (outIndex >= 0) {
                    val outBuf = decoder.getOutputBuffer(outIndex)!!
                    sink.feed(outBuf, channels)
                    decoder.releaseOutputBuffer(outIndex, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                }
            }
        } finally {
            runCatching { decoder.stop() }
            decoder.release()
        }
    }

    /** Accumulates PCM into FFT frames (16 bands, quantized 0..15). */
    private class FrameSink(private val hop: Int) {
        val frames = mutableListOf<IntArray>()
        private val ring = FloatArray(FFT_SIZE)
        private val smoothed = FloatArray(BANDS)
        private var written = 0

        fun feed(buffer: ByteBuffer, channels: Int) {
            val shorts = buffer.duplicate().order(ByteOrder.nativeOrder()).asShortBuffer()
            while (shorts.remaining() >= channels) {
                var sum = 0f
                for (c in 0 until channels) sum += shorts.get().toInt()
                ring[written and (FFT_SIZE - 1)] = sum / (channels * 32768f)
                written++
                if (written % hop == 0 && written >= FFT_SIZE) {
                    frames += computeFrame()
                }
            }
        }

        private fun computeFrame(): IntArray {
            val re = FloatArray(FFT_SIZE)
            val im = FloatArray(FFT_SIZE)
            for (i in 0 until FFT_SIZE) {
                val sample = ring[(written - FFT_SIZE + i) and (FFT_SIZE - 1)]
                val hann = (0.5 - 0.5 * cos(2.0 * PI * i / (FFT_SIZE - 1))).toFloat()
                re[i] = sample * hann
            }
            fft(re, im)
            val out = IntArray(BANDS)
            for (b in 0 until BANDS) {
                var peak = 0f
                for (bin in bandEdges[b] until bandEdges[b + 1]) {
                    val mag = sqrt(re[bin] * re[bin] + im[bin] * im[bin])
                    if (mag > peak) peak = mag
                }
                val rms = peak / (FFT_SIZE / 4f)
                val db = 20f * log10(rms + 1e-6f)
                val target = ((db + 50f) / 50f * 15f).coerceIn(0f, 15f)
                smoothed[b] = if (target > smoothed[b]) target else smoothed[b] * DECAY
                out[b] = smoothed[b].toInt().coerceIn(0, 15)
            }
            return out
        }
    }

    /* --------------------------- bar persistence --------------------------- */

    private fun saveBars(file: File, map: BarMap) {
        runCatching {
            file.outputStream().use { out ->
                map.frames.forEach { frame ->
                    out.write(ByteArray(BANDS) { i -> frame[i].toByte() }) // 16 bytes per frame
                }
            }
        }
    }

    private fun loadBars(file: File): BarMap? = runCatching {
        val bytes = file.readBytes()
        if (bytes.isEmpty()) return@runCatching null
        BarMap(
            bytes.asList().chunked(BANDS)
                .filter { it.size == BANDS }
                .map { chunk -> IntArray(BANDS) { i -> chunk[i].toInt() and 0xFF } },
        )
    }.getOrNull()

    /* ------------------------------- helpers ------------------------------- */

    private val bandEdges = IntArray(BANDS + 1) { b ->
        when (b) {
            0 -> 1
            BANDS -> FFT_SIZE / 2
            else -> 2.0.pow(7.0 * b / BANDS).toInt().coerceIn(2, FFT_SIZE / 2)
        }
    }

    /** In-place iterative radix-2 FFT. */
    private fun fft(re: FloatArray, im: FloatArray) {
        val n = re.size
        var j = 0
        for (i in 0 until n) {
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
            var m = n shr 1
            while (m >= 1 && j >= m) {
                j -= m
                m = m shr 1
            }
            j += m
        }
        var len = 2
        while (len <= n) {
            val ang = -2.0 * PI / len
            val wRe = cos(ang).toFloat()
            val wIm = sin(ang).toFloat()
            var i = 0
            while (i < n) {
                var curRe = 1f
                var curIm = 0f
                for (k in 0 until len / 2) {
                    val tRe = re[i + k + len / 2] * curRe - im[i + k + len / 2] * curIm
                    val tIm = re[i + k + len / 2] * curIm + im[i + k + len / 2] * curRe
                    re[i + k + len / 2] = re[i + k] - tRe
                    im[i + k + len / 2] = im[i + k] - tIm
                    re[i + k] += tRe
                    im[i + k] += tIm
                    val nRe = curRe * wRe - curIm * wIm
                    curIm = curRe * wIm + curIm * wRe
                    curRe = nRe
                }
                i += len
            }
            len = len shl 1
        }
    }

    private fun md5(input: String): String =
        MessageDigest.getInstance("MD5").digest(input.toByteArray())
            .joinToString("") { "%02x".format(it) }
}
