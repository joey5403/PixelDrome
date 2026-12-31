package com.pixeldrome.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pixeldrome.player.R
import com.pixeldrome.player.ui.arcadeMessage
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pixeldrome.player.playback.PlayerRepository
import com.pixeldrome.player.playback.RepeatMode
import com.pixeldrome.player.playback.SleepTimer
import com.pixeldrome.player.PixelDromeApp
import com.pixeldrome.player.data.local.LocalLyrics
import com.pixeldrome.player.data.local.LocalMusicRepository
import com.pixeldrome.player.data.subsonic.SubsonicRepository
import com.pixeldrome.player.ui.components.PixelButton
import com.pixeldrome.player.ui.components.PixelProgress
import com.pixeldrome.player.ui.components.PixelImage
import com.pixeldrome.player.ui.components.PixelTab
import com.pixeldrome.player.ui.components.PixelVisualizer
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelAmberDark
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelCyan
import com.pixeldrome.player.ui.theme.PixelLime
import com.pixeldrome.player.ui.theme.PixelOutline
import com.pixeldrome.player.ui.theme.PixelSurface
import com.pixeldrome.player.ui.theme.PixelSurfaceAlt
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim
import android.app.Application
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun NowPlayingScreen(onBack: () -> Unit, onQueueClick: () -> Unit) {
    val context = LocalContext.current
    val view by PlayerRepository.viewState.collectAsState()
    val sleepMinutes by SleepTimer.minutes.collectAsState()
    val lyricsViewModel: LyricsViewModel = viewModel()
    var showLyrics by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        PlayerRepository.connect(context.applicationContext)
    }
    LaunchedEffect(view.trackId) {
        lyricsViewModel.load(view.trackId.orEmpty(), view.artist, view.title)
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
        Modifier
            .widthIn(max = com.pixeldrome.player.ui.MAX_CONTENT_WIDTH_DP.dp)
            .fillMaxWidth()
            .background(PixelBg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // --- Header ---
        Row(Modifier.fillMaxWidth().graphicsLayer(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.back),
                style = MaterialTheme.typography.labelLarge,
                color = PixelTextDim,
                modifier = Modifier
                    .clickable(onClick = onBack)
                    .padding(vertical = 8.dp),
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (view.isPlaying) stringResource(R.string.now_playing) else stringResource(R.string.paused),
                style = MaterialTheme.typography.titleMedium,
                color = if (view.isPlaying) PixelLime else PixelTextDim,
            )
            Spacer(Modifier.width(8.dp))
            // Playback-cache mark (▣ = stored block): the track is fully on disk.
            CacheMark()
            val favourites = (context.applicationContext as com.pixeldrome.player.PixelDromeApp)
                .container.favourites
            val likedMap by favourites.overrides.collectAsState()
            // Effective heart state: local override wins, else the server's
            // `starred` (this badge used to read overrides only — server-liked
            // tracks rendered empty).
            val likedNow = likedMap[view.trackId]?.liked ?: view.starred
            com.pixeldrome.player.ui.components.LikeButton(
                trackId = view.trackId ?: "none",
                liked = likedNow,
                onToggle = {
                    if (view.trackId != null) {
                        com.pixeldrome.player.playback.UiSounds.play("coin")
                        favourites.toggle(view.trackId!!, likedNow)
                    }
                },
            )
        }

        Spacer(Modifier.height(16.dp))

        // --- Cover art / scrolling lyrics: tap the area to switch. ONE shared
        // frame in both modes (full content width × 280dp max — the aspect-ratio
        // chain resolves to width×280 whenever content is wider than 280dp), so
        // toggling lyrics never reflows the screen. ---
        Box(Modifier.padding(end = 8.dp, bottom = 8.dp)) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset(x = 8.dp, y = 8.dp)
                    .background(PixelAmberDark)
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .aspectRatio(1f, matchHeightConstraintsFirst = true)
                    .background(PixelSurfaceAlt)
                    .border(2.dp, PixelOutline)
                    .testTag("cover_area")
                    .clickable { showLyrics = !showLyrics }
            ) {
                if (showLyrics) {
                    LyricsPanel(
                        lines = lyricsViewModel.lines,
                        synced = lyricsViewModel.synced,
                        loading = lyricsViewModel.loading,
                    )
                } else {
                    PixelImage(
                        model = view.artUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // --- Title / artist ---
        Text(
            modifier = Modifier.graphicsLayer(),
            text = view.title.ifEmpty { stringResource(R.string.no_track) },
            style = MaterialTheme.typography.headlineSmall,
            color = PixelText,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            modifier = Modifier.graphicsLayer(),
            text = listOf(view.artist, view.album)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
                .ifEmpty { stringResource(R.string.insert_coin) },
            style = MaterialTheme.typography.bodyLarge,
            color = PixelTextDim,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        // --- Quality badge (codec · bitrate) ---
        view.quality?.let { quality ->
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .border(2.dp, PixelOutline)
                    .background(PixelSurfaceAlt)
                    .testTag("quality_badge")
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .graphicsLayer()
            ) {
                Text(
                    text = quality,
                    style = MaterialTheme.typography.labelLarge,
                    color = PixelLime,
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // --- Visualizer ---
        PixelVisualizer(
            active = view.isPlaying,
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp),
        )

        Spacer(Modifier.height(16.dp))

        // --- Timer + seek bar: the screen's per-tick scope (M14) ---
        ProgressBlock()

        Spacer(Modifier.height(24.dp))

        // --- Transport ---
        Row(
            Modifier.graphicsLayer(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PixelButton(text = stringResource(R.string.prev), onClick = PlayerRepository::previous)
            PixelButton(
                text = if (view.isPlaying) stringResource(R.string.pause) else stringResource(R.string.play),
                color = if (view.isPlaying) PixelCyan else PixelAmber,
                shadowColor = PixelAmberDark,
                onClick = PlayerRepository::togglePlayPause,
            )
            PixelButton(text = stringResource(R.string.next), onClick = PlayerRepository::next)
        }

        Spacer(Modifier.height(16.dp))

        // --- Mode toggles: shuffle / repeat / sleep / lyrics / queue ---
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()).graphicsLayer(),
        ) {
            PixelTab(
                text = stringResource(R.string.shuf),
                selected = view.shuffle,
                testTag = "btn_shuffle",
                onClick = PlayerRepository::toggleShuffle,
            )
            PixelTab(
                text = if (view.repeatMode == RepeatMode.ONE) stringResource(R.string.rpt1) else stringResource(R.string.rpt),
                selected = view.repeatMode != RepeatMode.OFF,
                testTag = "btn_repeat",
                onClick = PlayerRepository::cycleRepeatMode,
            )
            PixelTab(
                text = if (sleepMinutes != null) stringResource(R.string.sleep_min, sleepMinutes!!) else stringResource(R.string.sleep_off),
                selected = sleepMinutes != null,
                testTag = "btn_sleep",
                onClick = SleepTimer::cycle,
            )
            PixelTab(
                text = stringResource(R.string.queue),
                selected = false,
                testTag = "btn_queue",
                onClick = onQueueClick,
            )
        }


        Spacer(Modifier.height(24.dp))
        Text(
            modifier = Modifier.graphicsLayer(),
            text = stringResource(R.string.footer),
            style = MaterialTheme.typography.bodyMedium,
            color = PixelOutline,
            textAlign = TextAlign.Center,
        )
    }
    }
}

private fun formatMillis(ms: Long): String {
    val total = (ms / 1000).toInt().coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}

/* --------------------------------- progress ------------------------------- */

/**
 * ▣ = the track is fully cached on disk. Reads the ticking progress only so
 * the mark appears the moment download-while-playing fills the cache — the
 * header's single per-tick consumer, isolated in its own tiny scope (M14).
 */
@Composable
private fun CacheMark() {
    val view by PlayerRepository.viewState.collectAsState()
    val tick by PlayerRepository.progress.collectAsState()
    val cached = remember(view.trackId, tick.positionMs) {
        view.trackId?.let {
            com.pixeldrome.player.playback.PlaybackCache.isCached(it)
        } == true
    }
    if (cached) {
        Text(
            text = "▣",
            style = MaterialTheme.typography.titleMedium,
            color = PixelLime,
            modifier = Modifier
                .padding(end = 4.dp)
                .testTag("cache_mark"),
        )
    }
}

/**
 * Timer + seek bar — everything that follows the playback position lives in
 * this one scope (M14), so a 500ms tick recomposes this block and nothing
 * else on the screen.
 */
@Composable
private fun ProgressBlock() {
    val p by PlayerRepository.progress.collectAsState()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = formatMillis(p.positionMs),
            style = MaterialTheme.typography.displaySmall,
            color = PixelAmber,
        )
        Text(
            text = "-" + formatMillis((p.durationMs - p.positionMs).coerceAtLeast(0)),
            style = MaterialTheme.typography.displaySmall,
            color = PixelTextDim,
        )
    }

    Spacer(Modifier.height(8.dp))

    PixelProgress(
        progress = if (p.durationMs > 0) p.positionMs.toFloat() / p.durationMs else 0f,
        onSeek = PlayerRepository::seekTo,
        modifier = Modifier.fillMaxWidth(),
    )
}

/* --------------------------------- lyrics --------------------------------- */

/** Holds lyrics for the current track (synced when the server gives timestamps). */
class LyricsViewModel(app: Application) : AndroidViewModel(app) {

    private val settingsRepository = (app as PixelDromeApp).container.settingsRepository

    var lines: List<Pair<Long?, String>> by mutableStateOf(emptyList())
        private set
    var synced: Boolean by mutableStateOf(false)
        private set
    var loading: Boolean by mutableStateOf(false)
        private set

    fun load(trackId: String, artist: String, title: String) {
        if (trackId.isEmpty()) return
        loading = true
        viewModelScope.launch {
            // `local:` tracks sing from their own file (M11) — sidecar / USLT,
            // never the server
            if (LocalMusicRepository.isLocal(trackId)) {
                val local = (getApplication() as PixelDromeApp).container.localMusic
                val data = local.resolve(trackId)?.let { child ->
                    local.contentUri(trackId)?.let { uri ->
                        LocalLyrics.lyrics(getApplication(), child, uri)
                    }
                }
                lines = data?.lines.orEmpty()
                synced = data?.synced ?: false
                loading = false
                return@launch
            }
            val settings = settingsRepository.settings.first() ?: run {
                loading = false
                return@launch
            }
            SubsonicRepository(settings).lyrics(trackId, artist, title)
                .onSuccess {
                    lines = it.lines
                    synced = it.synced
                }
                .onFailure {
                    lines = emptyList()
                    synced = false
                }
            loading = false
        }
    }
}

/**
 * Scrolling lyrics living in the cover area (tap the cover to switch). The
 * panel shares the cover's frame, so the screen never reflows on toggle.
 * Synced lines follow the playback position and auto-scroll to center.
 */
@Composable
private fun LyricsPanel(
    lines: List<Pair<Long?, String>>,
    synced: Boolean,
    loading: Boolean,
) {
    when {
        loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.loading), color = PixelTextDim)
        }
        lines.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.no_lyrics),
                color = PixelTextDim,
                textAlign = TextAlign.Center,
            )
        }
        else -> {
            // Position-driven by design — this panel IS the sync. Collected in
            // its own scope so the tick stays out of the rest of the screen.
            val p by PlayerRepository.progress.collectAsState()
            val activeIndex = if (synced) {
                lines.indexOfLast { (it.first ?: 0L) <= p.positionMs }
            } else -1
            val listState = rememberLazyListState()
            LaunchedEffect(activeIndex) {
                if (activeIndex >= 0) {
                    listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
                }
            }
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(vertical = 96.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(lines) { index, (_, text) ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (index == activeIndex) PixelAmber else PixelTextDim,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}
