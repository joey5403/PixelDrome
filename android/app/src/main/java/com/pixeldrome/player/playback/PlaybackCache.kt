package com.pixeldrome.player.playback

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheEvictor
import androidx.media3.datasource.cache.CacheSpan
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.SimpleCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.TreeSet
import java.util.concurrent.ConcurrentHashMap

/**
 * Shared playback cache — the local-cache + download-while-playing feature.
 *
 * Streamed tracks land in an LRU cache (app-private, configurable capacity —
 * settings: 512MB–4GB) as they play, so replays come from disk: no
 * re-streaming, and playback survives the network dropping mid-album.
 * [downloadWhilePlaying] finishes the *whole* track in the background even
 * when the listener skips around.
 *
 * The cache key is the track id (never the stream URL — Subsonic auth tokens
 * rotate and must not invalidate the cache). Offline files (`file://`) bypass
 * the cache entirely — they are already local (see [OfflineStore]).
 *
 * [TrackAnalyzer] reads through the same cache, so the visualizer's "extra
 * download" disappears once a track has played.
 */
object PlaybackCache {

    const val DEFAULT_MAX_MB = 512
    private const val MB = 1024L * 1024L

    /** Configured LRU capacity in MB (kept in sync with the settings screen). */
    var maxMb: Int = DEFAULT_MAX_MB
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefetchJobs = ConcurrentHashMap<String, Job>()

    private var cache: SimpleCache? = null
    private var evictor: ResizableLruEvictor? = null
    private var cacheDataSourceFactory: CacheDataSource.Factory? = null
    private var routingFactory: SchemeRoutingFactory? = null

    fun init(context: Context) {
        if (cache != null) return
        val app = context.applicationContext
        val lru = ResizableLruEvictor(maxMb * MB)
        val simpleCache = SimpleCache(
            File(app.cacheDir, "media"),
            lru,
            StandaloneDatabaseProvider(app),
        )
        val base = DefaultDataSource.Factory(app, DefaultHttpDataSource.Factory())
        val cacheDs = CacheDataSource.Factory()
            .setCache(simpleCache)
            .setUpstreamDataSourceFactory(base)
        cache = simpleCache
        evictor = lru
        cacheDataSourceFactory = cacheDs
        routingFactory = SchemeRoutingFactory(cacheDs, base)
    }

    /** Applies a new capacity at runtime (evicts immediately when shrinking). */
    fun setMaxMb(mb: Int) {
        maxMb = mb
        evictor?.resize(mb * MB)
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
 * LRU evictor with a mutable cap — media3's LeastRecentlyUsedCacheEvictor fixes
 * maxBytes at construction, but the settings screen resizes at runtime. Logic
 * mirrors the media3 implementation (touched spans move to the back of the
 * queue); methods are synchronized because resize() races the cache's threads.
 */
internal class ResizableLruEvictor(maxBytes: Long) : CacheEvictor {

    @Volatile
    var maxBytes: Long = maxBytes
        private set

    private val leastRecentlyUsed = TreeSet<CacheSpan>(
        compareBy({ it.lastTouchTimestamp }, { it.key }, { it.position })
    )
    private var currentSize = 0L
    private var lastCache: Cache? = null

    @Synchronized
    override fun requiresCacheSpanTouches(): Boolean = true

    @Synchronized
    override fun onCacheInitialized() = Unit

    @Synchronized
    override fun onStartFile(cache: Cache, key: String, position: Long, length: Long) {
        lastCache = cache
        if (length != C.LENGTH_UNSET.toLong()) evictCache(cache, length)
    }

    @Synchronized
    override fun onSpanAdded(cache: Cache, span: CacheSpan) {
        lastCache = cache
        leastRecentlyUsed.add(span)
        currentSize += span.length
        evictCache(cache, 0)
    }

    @Synchronized
    override fun onSpanRemoved(cache: Cache, span: CacheSpan) {
        leastRecentlyUsed.remove(span)
        currentSize -= span.length
    }

    @Synchronized
    override fun onSpanTouched(cache: Cache, oldSpan: CacheSpan, newSpan: CacheSpan) {
        onSpanRemoved(cache, oldSpan)
        onSpanAdded(cache, newSpan)
    }

    @Synchronized
    fun resize(newMaxBytes: Long) {
        maxBytes = newMaxBytes
        lastCache?.let { evictCache(it, 0) }
    }

    private fun evictCache(cache: Cache, requiredLength: Long) {
        while (currentSize + requiredLength > maxBytes && leastRecentlyUsed.isNotEmpty()) {
            cache.removeSpan(leastRecentlyUsed.first())
        }
    }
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
