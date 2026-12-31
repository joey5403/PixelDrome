package com.pixeldrome.player.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.core.content.edit
import com.google.common.util.concurrent.MoreExecutors
import com.pixeldrome.player.data.subsonic.ReplayGain
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class RepeatMode { OFF, ALL, ONE }

/** Position/duration — the only fields that change per tick (M14). */
data class PlayerProgress(val positionMs: Long, val durationMs: Long)

/** One entry of the playback queue. */
data class QueueTrack(val id: String, val title: String, val artist: String)

/** Immutable snapshot of playback for the UI. */
data class PlayerUiState(
    val connected: Boolean = false,
    val trackId: String? = null,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artUrl: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val queue: List<QueueTrack> = emptyList(),
    val currentIndex: Int = -1,
    /** Quality badge text ("FLAC · 1411K"), null when unknowable. */
    val quality: String? = null,
    /** Server heart truth (Subsonic `starred`); Favourites local overrides win. */
    val starred: Boolean = false,
)

/** One queued track with resolved stream + artwork URLs. */
data class QueueItem(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val artUrl: String,
    val streamUrl: String,
    /** Quality badge text ("FLAC · 1411K"), null when unknowable. */
    val quality: String? = null,
    /** OpenSubsonic loudness normalisation tags, null when untagged. */
    val replayGain: ReplayGain? = null,
    /** Server heart truth (Subsonic `starred` present on the source row). */
    val starred: Boolean = false,
)

/**
 * UI-side handle on the [MediaController] connected to [PlaybackService],
 * exposing playback state as a [StateFlow]. Main-thread API.
 */
object PlayerRepository {

    /**
     * Position tick. 100ms is the visualizer's own frame cadence
     * ([com.pixeldrome.player.playback.Spectrum.FRAME_MS]) — at the old 500ms
     * the pixel bars crawled at 2fps instead of their designed 10 (M14).
     * The per-tick surface is small now: [progress] + [viewState] masking
     * keeps the churn inside the progress scopes.
     */
    private const val POSITION_TICK_MS = 100L
    private const val PERSIST_THROTTLE_MS = 5_000L
    private const val PREFS_NAME = "pixeldrome_player_state"
    private const val KEY_ID = "id"
    private const val KEY_TITLE = "title"
    private const val KEY_ARTIST = "artist"
    private const val KEY_ALBUM = "album"
    private const val KEY_ART = "art"
    private const val KEY_URI = "uri"
    private const val KEY_POSITION = "position"
    private const val KEY_QUALITY = "quality"
    private const val KEY_STARRED = "starred"
    private const val KEY_GAINS = "gains"

    private var controller: MediaController? = null
    private var appContext: Context? = null
    private var lastPersistAt = 0L
    private var lastWidgetTrackId: String? = null
    private var lastWidgetPlaying = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    /**
     * Track-change-only view of the state (M14). The full [PlayerUiState]
     * changes on every position tick (500ms) — screens that only highlight the
     * playing row must subscribe to THIS instead, or their whole content
     * (every visible row included) recomposes twice a second while music plays.
     */
    val currentTrackId: StateFlow<String?> = _state
        .map { it.trackId }
        .distinctUntilChanged()
        .stateIn(scope, SharingStarted.Eagerly, _state.value.trackId)

    /**
     * Progress-only view (M14): position/duration — emitting at SECOND
     * granularity (M17). The timer counts seconds and the seek bar snaps
     * between segments (docs/DESIGN.md): ten emissions a second bought
     * nothing visible and cost ~9% CPU in redraws (measured). The visualizer
     * keeps its designed 10fps — it samples the tick internally, not this flow.
     */
    val progress: StateFlow<PlayerProgress> = _state
        .map { PlayerProgress(it.positionMs, it.durationMs) }
        .distinctUntilChanged { a, b ->
            a.positionMs / 1000 == b.positionMs / 1000 && a.durationMs == b.durationMs
        }
        .stateIn(scope, SharingStarted.Eagerly, PlayerProgress(0, 0))

    /**
     * Everything EXCEPT the position tick (M14) — emits only on real changes
     * (the ticking positionMs is masked out before comparison). Without the
     * split, every 500ms tick recomposed whole screens; measured on the
     * reference device that was 68-80% janky frames on Now Playing. Never
     * read positionMs/durationMs from this — use [progress].
     */
    val viewState: StateFlow<PlayerUiState> = _state
        .map { it.copy(positionMs = 0L) }
        .distinctUntilChanged()
        .stateIn(scope, SharingStarted.Eagerly, _state.value.copy(positionMs = 0L))

    /**
     * Stream-truth quality badges per track (v1.8.2): what the decoder actually
     * receives — these win over the catalog labels in the metadata, which
     * [publish] would otherwise copy back on every state tick. Main-thread only.
     */
    private val streamTruth = mutableMapOf<String, String>()

    /** Fired whenever a new track starts (trackId changes). Used for scrobbling. */
    var onTrackStarted: ((String) -> Unit)? = null

    private var progressJob: Job? = null

    private var cachedQueue: List<QueueTrack> = emptyList()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            publish(player, queueDirty = events.contains(Player.EVENT_TIMELINE_CHANGED))
            scheduleProgress(player.isPlaying)
        }
    }

    /** Connects (idempotent) and starts receiving playback state. */
    suspend fun connect(context: Context) {
        if (controller != null) return
        val app = context.applicationContext
        appContext = app
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        val connected = suspendCancellableCoroutine<MediaController> { cont ->
            future.addListener({
                try {
                    cont.resume(future.get())
                } catch (e: Exception) {
                    cont.resumeWithException(e)
                }
            }, MoreExecutors.directExecutor())
        }
        withContext(Dispatchers.Main) {
            controller = connected
            // MediaController is main-thread-only: route gain changes through
            // the main scope no matter which thread applies them (settings IO
            // flow, tests, …)
            PlaybackGain.volumeSink = { v -> scope.launch { connected.setVolume(v) } }
            connected.addListener(listener)
            publish(connected)
            restoreLastSession()
        }
    }

    /**
     * Drops the controller after persisting session state. Used on logout and
     * by tests that simulate playback process death.
     */
    suspend fun disconnect() {
        withContext(Dispatchers.Main) {
            persistState(force = true)
            progressJob?.cancel()
            progressJob = null
            PlaybackGain.volumeSink = null
            controller?.removeListener(listener)
            controller?.release()
            controller = null
            _state.update { PlayerUiState() }
            Spectrum.reset()
        }
    }

    /** Rebuilds the last track + position (paused) after a process death. */
    private fun restoreLastSession() {
        val ctx = appContext ?: return
        val c = controller ?: return
        if (c.mediaItemCount > 0) return
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val id = prefs.getString(KEY_ID, null) ?: return
        val uri = prefs.getString(KEY_URI, null) ?: return
        val item = MediaItem.Builder()
            .setMediaId(id)
            .setUri(uri)
            .setCustomCacheKey(id) // stable cache key — stream URLs carry rotating tokens
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(prefs.getString(KEY_TITLE, ""))
                    .setArtist(prefs.getString(KEY_ARTIST, ""))
                    .setAlbumTitle(prefs.getString(KEY_ALBUM, ""))
                    .setArtworkUri(prefs.getString(KEY_ART, null)?.let(Uri::parse))
                    .setExtras(android.os.Bundle().apply {
                        prefs.getString(KEY_QUALITY, null)?.let { putString(KEY_QUALITY, it) }
                        prefs.getString(KEY_GAINS, null)?.let { putString(KEY_GAINS, it) }
                        putBoolean(KEY_STARRED, prefs.getBoolean(KEY_STARRED, false))
                    })
                    .build()
            )
            .build()
        c.setMediaItem(item)
        c.prepare()
        c.seekTo(prefs.getLong(KEY_POSITION, 0L).coerceAtLeast(0L))
        c.playWhenReady = false
    }

    private fun persistState(force: Boolean = false) {
        val ctx = appContext ?: return
        val now = SystemClock.elapsedRealtime()
        if (!force && now - lastPersistAt < PERSIST_THROTTLE_MS) return
        val snapshot = _state.value
        val id = snapshot.trackId ?: return
        val uri = controller?.currentMediaItem?.localConfiguration?.uri?.toString() ?: return
        lastPersistAt = now
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_ID, id)
            putString(KEY_TITLE, snapshot.title)
            putString(KEY_ARTIST, snapshot.artist)
            putString(KEY_ALBUM, snapshot.album)
            putString(KEY_ART, snapshot.artUrl)
            putString(KEY_URI, uri)
            putLong(KEY_POSITION, snapshot.positionMs)
            putString(KEY_QUALITY, snapshot.quality)
            putBoolean(KEY_STARRED, snapshot.starred)
            putString(
                KEY_GAINS,
                controller?.currentMediaItem?.mediaMetadata?.extras?.getString(KEY_GAINS),
            )
        }
    }

    /** Replaces the queue and starts playback at [startIndex]. */
    suspend fun play(context: Context, items: List<QueueItem>, startIndex: Int) {
        if (items.isEmpty()) return
        connect(context)
        val mediaItems = buildMediaItems(items)
        controller?.apply {
            setMediaItems(mediaItems, startIndex.coerceIn(items.indices), 0L)
            prepare()
            play()
        }
    }

    /**
     * PLAY NEXT (M15): insert right after the current track. Never replaces
     * the live queue — with nothing loaded it just plays.
     */
    fun playNext(context: Context, items: List<QueueItem>) {
        scope.launch { insert(context, items, afterCurrent = true) }
    }

    /**
     * ADD TO QUEUE (M15): append to the end. Never replaces the live queue —
     * with nothing loaded it just plays.
     */
    fun addToQueue(context: Context, items: List<QueueItem>) {
        scope.launch { insert(context, items, afterCurrent = false) }
    }

    private suspend fun insert(context: Context, items: List<QueueItem>, afterCurrent: Boolean) {
        if (items.isEmpty()) return
        connect(context)
        val c = controller ?: return
        val mediaItems = buildMediaItems(items)
        if (c.mediaItemCount == 0) {
            c.setMediaItems(mediaItems, 0, 0L)
            c.prepare()
            c.play()
            return
        }
        // timeline change rebuilds the queue mirror on its own (M14)
        if (afterCurrent) c.addMediaItems(c.currentMediaItemIndex + 1, mediaItems)
        else c.addMediaItems(mediaItems)
    }

    private fun buildMediaItems(items: List<QueueItem>): List<MediaItem> = items.map { item ->
        // offline files win over streaming
        val uri = com.pixeldrome.player.data.offline.OfflineStore.localUri(item.id)
            ?: item.streamUrl
        MediaItem.Builder()
            .setMediaId(item.id)
            .setUri(uri)
            .setCustomCacheKey(item.id) // stable cache key — stream URLs carry rotating tokens
            .setRequestMetadata(
                MediaItem.RequestMetadata.Builder()
                    .setMediaUri(Uri.parse(uri))
                    .build()
            )
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(item.title)
                    .setArtist(item.artist)
                    .setAlbumTitle(item.album)
                    .setArtworkUri(Uri.parse(item.artUrl))
                    .setExtras(android.os.Bundle().apply {
                        item.quality?.let { putString(KEY_QUALITY, it) }
                        putString(KEY_GAINS, PlaybackGain.gainsToString(item.replayGain))
                        putBoolean(KEY_STARRED, item.starred)
                    })
                    .build()
            )
            .build()
    }

    fun togglePlayPause() {
        controller?.let { if (it.isPlaying) it.pause() else it.play() }
    }

    /**
     * Quality-badge truth (v1.8.2): codec + bitrate of the stream the decoder
     * actually receives — called from PlaybackService's analytics listener,
     * which sees the response headers and the extracted Format. Streams that
     * can't be named keep their catalog label (fallback), so local files and
     * odd containers stay unchanged.
     */
    fun onStreamInfo(
        mediaId: String,
        contentType: String?,
        sampleMimeType: String?,
        formatBitrate: Int,
        contentLength: Long?,
        durationMs: Long,
    ) {
        val current = _state.value
        if (mediaId != current.trackId) return // stale load from a previous track
        val label = streamQualityLabel(
            contentType, sampleMimeType, formatBitrate, contentLength,
            durationMs.takeIf { it > 0 } ?: current.durationMs, current.quality,
        ) ?: return
        if (label != current.quality) {
            streamTruth[mediaId] = label
            _state.update { it.copy(quality = label) }
        }
    }

    fun pause() {
        controller?.pause()
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        controller?.let {
            if (it.currentPosition > 3_000 || !it.hasPreviousMediaItem()) it.seekTo(0)
            else it.seekToPreviousMediaItem()
        }
    }

    /** [fraction] in 0f..1f. */
    fun seekTo(fraction: Float) {
        val duration = _state.value.durationMs
        if (duration > 0) controller?.seekTo((duration * fraction.coerceIn(0f, 1f)).toLong())
    }

    fun toggleShuffle() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    /** SHUF ALL: leave shuffle on after dealing the queue (v1.10). */
    fun setShuffle(enabled: Boolean) {
        controller?.let { it.shuffleModeEnabled = enabled }
    }

    /** Cycles OFF → ALL → ONE → OFF. */
    fun cycleRepeatMode() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    // --- queue management ---

    fun playAt(index: Int) {
        controller?.apply {
            seekToDefaultPosition(index)
            play()
        }
    }

    fun removeAt(index: Int) {
        controller?.removeMediaItem(index)
    }

    fun moveUp(index: Int) {
        if (index > 0) controller?.moveMediaItem(index, index - 1)
    }

    fun moveDown(index: Int) {
        controller?.let {
            if (index in 0 until it.mediaItemCount - 1) it.moveMediaItem(index, index + 1)
        }
    }

    fun clearQueue() {
        controller?.apply {
            stop()
            clearMediaItems()
        }
        appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.edit { clear() }
    }

    /**
     * [queueDirty] rebuilds the queue mirror — O(queue) allocations, so the
     * 500ms position tick passes false and only timeline changes pay it (M14).
     */
    private fun publish(player: Player, queueDirty: Boolean = true) {
        val item = player.currentMediaItem
        val metadata = item?.mediaMetadata
        val previousTrackId = _state.value.trackId
        val queue = if (queueDirty) {
            (0 until player.mediaItemCount).map { i ->
                val mediaItem = player.getMediaItemAt(i)
                QueueTrack(
                    id = mediaItem.mediaId,
                    title = mediaItem.mediaMetadata.title?.toString().orEmpty(),
                    artist = mediaItem.mediaMetadata.artist?.toString().orEmpty(),
                )
            }.also { cachedQueue = it }
        } else {
            cachedQueue
        }
        _state.update {
            it.copy(
                connected = true,
                trackId = item?.mediaId,
                title = metadata?.title?.toString().orEmpty(),
                artist = metadata?.artist?.toString().orEmpty(),
                album = metadata?.albumTitle?.toString().orEmpty(),
                artUrl = metadata?.artworkUri?.toString(),
                isPlaying = player.isPlaying,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = player.duration.takeIf { d -> d > 0 } ?: 0L,
                shuffle = player.shuffleModeEnabled,
                repeatMode = when (player.repeatMode) {
                    Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                    Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                    else -> RepeatMode.OFF
                },
                queue = queue,
                currentIndex = player.currentMediaItemIndex,
                quality = streamTruth[item?.mediaId] ?: metadata?.extras?.getString(KEY_QUALITY),
                starred = metadata?.extras?.getBoolean(KEY_STARRED) ?: false,
            )
        }
        // push a widget render when the visible state changes
        val snapshot = _state.value
        if (snapshot.trackId != lastWidgetTrackId || snapshot.isPlaying != lastWidgetPlaying) {
            lastWidgetTrackId = snapshot.trackId
            lastWidgetPlaying = snapshot.isPlaying
            appContext?.let { PlayerWidget.requestUpdate(it) }
        }

        val currentTrackId = _state.value.trackId
        val trackChanged = currentTrackId != null && currentTrackId != previousTrackId
        if (trackChanged) {
            persistState(force = true)
            // Only report actual playback (a restored paused session is not a play)
            if (player.playWhenReady) onTrackStarted?.invoke(currentTrackId)
            // ReplayGain: normalise loudness for the new track
            PlaybackGain.onTrackGain(
                PlaybackGain.gainsFromString(metadata?.extras?.getString(KEY_GAINS))
            )
            // Precompute the visualizer bars from the audio file (classic style)
            item?.localConfiguration?.uri?.toString()?.let { streamUrl ->
                Spectrum.loadFor(currentTrackId, streamUrl)
                // download-while-playing: finish caching the whole track in background
                PlaybackCache.downloadWhilePlaying(currentTrackId, streamUrl)
            }
        } else {
            persistState()
        }
        Spectrum.update(_state.value.positionMs)
    }

    /** Position ticks on a coarse cadence — pixel UIs snap anyway. */
    private fun scheduleProgress(playing: Boolean) {
        if (playing && progressJob?.isActive != true) {
            progressJob = scope.launch {
                while (isActive) {
                    controller?.let { publish(it, queueDirty = false) }
                    delay(POSITION_TICK_MS)
                }
            }
        } else if (!playing) {
            progressJob?.cancel()
            progressJob = null
        }
    }
}
