package com.pixeldrome.player.playback

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Shared playback cache — the local-cache + download-while-playing feature.
 *
 * Streamed tracks land in an LRU cache (app-private, [MAX_BYTES] cap) as they
 * play, so replays come from disk: no re-streaming, and playback survives the
 * network dropping mid-album. [downloadWhilePlaying] finishes the *whole* track
 * in the background even when the listener skips around.
 *
 * The cache key is the track id (never the stream URL — Subsonic auth tokens
 * rotate and must not invalidate the cache). Offline files (`file://`) bypass
 * the cache entirely — they are already local (see [OfflineStore]).
 *
 * [TrackAnalyzer] reads through the same cache, so the visualizer's "extra
 * download" disappears once a track has played.
 */
object PlaybackCache {

    const val MAX_BYTES: Long = 512L * 1024 * 1024 // LRU cap: 512 MB

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefetchJobs = ConcurrentHashMap<String, Job>()

    private var cache: SimpleCache? = null
    private var cacheDataSourceFactory: CacheDataSource.Factory? = null
    private var routingFactory: SchemeRoutingFactory? = null

    fun init(context: Context) {
        if (cache != null) return
        val app = context.applicationContext
        val simpleCache = SimpleCache(
            File(app.cacheDir, "media"),
            LeastRecentlyUsedCacheEvictor(MAX_BYTES),
            StandaloneDatabaseProvider(app),
        )
        val base = DefaultDataSource.Factory(app, DefaultHttpDataSource.Factory())
        val cacheDs = CacheDataSource.Factory()
            .setCache(simpleCache)
            .setUpstreamDataSourceFactory(base)
        cache = simpleCache
        cacheDataSourceFactory = cacheDs
        routingFactory = SchemeRoutingFactory(cacheDs, base)
    }

    /**
     * Data-source factory for [androidx.media3.exoplayer.ExoPlayer]: http(s)
     * streams read/write the cache, local files go straight through.
     */
    fun mediaDataSourceFactory(): DataSource.Factory =
        routingFactory ?: DefaultHttpDataSource.Factory()

    /** True when the track is fully present in the cache (no network needed). */
    fun isCached(trackId: String): Boolean {
        val c = cache ?: return false
        val length = c.getContentMetadata(trackId)
            .get(ContentMetadata.KEY_CONTENT_LENGTH, C.LENGTH_UNSET.toLong())
        return length != C.LENGTH_UNSET.toLong() && c.isCached(trackId, 0, length)
    }

    /** Bytes currently held by the cache. */
    val usedBytes: Long
        get() = cache?.cacheSpace ?: 0L

    /** Evicts everything (the settings screen's CLEAR CACHE). */
    fun clear() {
        val c = cache ?: return
        c.keys.toList().forEach { key -> runCatching { c.removeResource(key) } }
    }

    /**
     * Download-while-playing: fills the rest of [trackId] into the cache in the
     * background while playback streams. No-op for local files and tracks that
     * are already cached; re-arming the same track cancels the stale job.
     */
    fun downloadWhilePlaying(trackId: String, streamUrl: String) {
        val factory = cacheDataSourceFactory ?: return
        if (isLocalScheme(Uri.parse(streamUrl).scheme)) return
        if (isCached(trackId)) return
        prefetchJobs[trackId]?.cancel()
        prefetchJobs[trackId] = scope.launch {
            runCatching {
                val spec = DataSpec.Builder().setUri(streamUrl).setKey(trackId).build()
                CacheWriter(factory.createDataSource(), spec, null, null).cache()
            }
        }
    }

    /**
     * Copies a track to [target], reading through the cache (a cache miss also
     * fills the cache). Used by [TrackAnalyzer]; local when the track played.
     */
    suspend fun copyToFile(trackId: String, streamUrl: String, target: File) =
        withContext(Dispatchers.IO) {
            val factory = cacheDataSourceFactory
                ?: error("PlaybackCache not initialised")
            val dataSource = factory.createDataSource()
            val spec = DataSpec.Builder().setUri(streamUrl).setKey(trackId).build()
            try {
                dataSource.open(spec)
                target.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val read = dataSource.read(buf, 0, buf.size)
                        if (read == C.RESULT_END_OF_INPUT) break
                        out.write(buf, 0, read)
                    }
                }
            } finally {
                runCatching { dataSource.close() }
            }
        }

    /** Local files are already on-device — caching them is pure waste. */
    internal fun isLocalScheme(scheme: String?): Boolean =
        scheme == "file" || scheme == "content"
}

/**
 * Routes by URI scheme: cache-backed for streams, plain for local files.
 * (One [DataSource] instance serves one open; the delegate picks per request.)
 */
internal class SchemeRoutingFactory(
    private val cacheFactory: DataSource.Factory,
    private val plainFactory: DataSource.Factory,
) : DataSource.Factory {
    override fun createDataSource(): DataSource = SchemeRoutingDataSource(
        cacheFactory.createDataSource(),
        plainFactory.createDataSource(),
    )
}

internal class SchemeRoutingDataSource(
    private val cached: DataSource,
    private val plain: DataSource,
) : DataSource {

    private var delegate: DataSource? = null

    override fun open(dataSpec: DataSpec): Long {
        val chosen =
            if (PlaybackCache.isLocalScheme(dataSpec.uri.scheme)) plain else cached
        delegate = chosen
        return chosen.open(dataSpec)
    }

    override fun addTransferListener(transferListener: androidx.media3.datasource.TransferListener) {
        cached.addTransferListener(transferListener)
        plain.addTransferListener(transferListener)
    }

    override fun getUri(): Uri? = delegate?.uri

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        (delegate ?: error("DataSource not opened")).read(buffer, offset, length)

    override fun getResponseHeaders(): Map<String, List<String>> =
        delegate?.responseHeaders ?: emptyMap()

    override fun close() {
        delegate?.close()
    }
}
