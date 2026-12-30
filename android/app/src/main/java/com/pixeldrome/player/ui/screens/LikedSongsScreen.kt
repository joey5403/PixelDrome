package com.pixeldrome.player.ui.screens

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pixeldrome.player.PixelDromeApp
import com.pixeldrome.player.R
import com.pixeldrome.player.data.local.LocalMusicRepository
import com.pixeldrome.player.data.subsonic.Child
import com.pixeldrome.player.data.subsonic.SubsonicRepository
import com.pixeldrome.player.playback.PlayerRepository
import com.pixeldrome.player.playback.QueueItem
import com.pixeldrome.player.playback.UiSounds
import com.pixeldrome.player.ui.components.LikeButton
import com.pixeldrome.player.ui.components.NowPlayingBar
import com.pixeldrome.player.ui.components.PixelButton
import com.pixeldrome.player.ui.components.PixelEmptyState
import com.pixeldrome.player.ui.components.PixelHeart
import com.pixeldrome.player.ui.components.RowQueueMenu
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelSurfaceAlt
import com.pixeldrome.player.ui.theme.PixelLime
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface LikedUiState {
    data object Loading : LikedUiState
    data class Content(val songs: List<Child>) : LikedUiState
    data class Error(val message: String) : LikedUiState
}

class LikedViewModel(app: Application) : AndroidViewModel(app) {

    private val settingsRepository = (app as PixelDromeApp).container.settingsRepository
    private val favourites = (app as PixelDromeApp).container.favourites
    private val localMusic = (app as PixelDromeApp).container.localMusic

    var uiState: LikedUiState by mutableStateOf(LikedUiState.Loading)
        private set

    init {
        refresh()
    }

    fun refresh() {
        uiState = LikedUiState.Loading
        viewModelScope.launch {
            val local = localLikedSongs()
            val settings = settingsRepository.settings.first() ?: run {
                uiState = LikedUiState.Error("NOT CONNECTED")
                return@launch
            }
            SubsonicRepository(settings).likedSongs()
                .onSuccess { songs -> uiState = LikedUiState.Content(sortByLikeTime(songs + local)) }
                .onFailure { uiState = LikedUiState.Error(it.message ?: "LOAD FAILED") }
        }
    }

    /** `local:` likes resolve to their MediaStore rows — no server lists them (M8). */
    private suspend fun localLikedSongs(): List<Child> =
        favourites.overrides.value.entries
            .filter { (id, st) -> st.liked && LocalMusicRepository.isLocal(id) }
            .mapNotNull { (id, _) -> localMusic.resolve(id) }

    /** Most recent likes first: fresh local toggles win, then server star time desc. */
    private fun sortByLikeTime(songs: List<Child>): List<Child> {
        val overrides = favourites.overrides.value
        return songs
            .filter { favourites.isLiked(it.id, it.starred != null) }
            .sortedWith(
                compareByDescending<Child> { overrides[it.id]?.at ?: 0L }
                    .thenByDescending { it.starred.orEmpty() },
            )
    }

    /** Queue inserts (M15) — the row's 3-dot menu. Never replaces the queue. */
    fun playNext(song: Child) = insertSong(song, next = true)

    fun addToQueue(song: Child) = insertSong(song, next = false)

    private fun insertSong(song: Child, next: Boolean) {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: return@launch
            val repo = SubsonicRepository(settings)
            UiSounds.play("blip")
            val local = LocalMusicRepository.isLocal(song.id)
            val item = QueueItem(
                id = song.id,
                title = song.title ?: "UNTITLED",
                artist = song.artist ?: "UNKNOWN",
                album = song.album ?: "",
                artUrl = if (local) song.coverArt.orEmpty() else repo.coverArtUrl(song.coverArt),
                streamUrl = if (local) localMusic.contentUri(song.id).orEmpty() else repo.streamUrl(song.id, suffix = song.suffix),
                quality = com.pixeldrome.player.playback.qualityLabel(song.suffix, song.bitRate),
                replayGain = song.replayGain,
                starred = true, // every row is liked by definition
            )
            if (next) PlayerRepository.playNext(getApplication(), listOf(item))
            else PlayerRepository.addToQueue(getApplication(), listOf(item))
        }
    }

    fun play(index: Int, shuffled: Boolean = false) {
        val songs = (uiState as? LikedUiState.Content)?.songs ?: return
        // SHUF ALL deals the likes in a fresh order and leaves shuffle on
        val ordered = if (shuffled) songs.shuffled() else songs
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: return@launch
            val repo = SubsonicRepository(settings)
            UiSounds.play("blip")
            PlayerRepository.play(
                getApplication(),
                ordered.map {
                    val local = LocalMusicRepository.isLocal(it.id)
                    QueueItem(
                        id = it.id,
                        title = it.title ?: "UNTITLED",
                        artist = it.artist ?: "UNKNOWN",
                        album = it.album ?: "",
                        artUrl = if (local) it.coverArt.orEmpty() else repo.coverArtUrl(it.coverArt),
                        streamUrl = if (local) localMusic.contentUri(it.id).orEmpty() else repo.streamUrl(it.id, suffix = it.suffix),
                        quality = com.pixeldrome.player.playback.qualityLabel(it.suffix, it.bitRate),
                        replayGain = it.replayGain,
                        starred = true, // every row is liked by definition
                    )
                },
                if (shuffled) 0 else index,
            )
            if (shuffled) PlayerRepository.setShuffle(true)
        }
    }
}

/** ♥ LIKED — every track the user has hearted, newest like first. */
@Composable
fun LikedScreen(
    onBack: () -> Unit,
    onNowPlayingClick: () -> Unit,
    viewModel: LikedViewModel = viewModel(),
) {
    val context = LocalContext.current
    val favourites = (context.applicationContext as PixelDromeApp).container.favourites
    val likedMap by favourites.overrides.collectAsState()
    val playingId by PlayerRepository.currentTrackId.collectAsState()
    val state = viewModel.uiState

    Box(
        Modifier
            .fillMaxSize()
            .background(PixelBg)
            .statusBarsPadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            BrowseHeader(title = stringResource(R.string.liked_hdr), onBack = onBack, testTag = "hdr_liked")

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                PixelButton(
                    text = stringResource(R.string.shuf_all_liked),
                    onClick = { viewModel.play(0, shuffled = true) },
                    btnTag = "btn_shuf_all_liked",
                )
                PixelHeart(liked = true, size = 28.dp)
            }

            when (state) {
                is LikedUiState.Loading -> PixelEmptyState("LOADING ROM...")
                is LikedUiState.Error -> PixelEmptyState("GAME OVER — ${state.message}")
                is LikedUiState.Content -> {
                    // optimistic unlike hides the row immediately
                    val visible = state.songs.filter {
                        likedMap[it.id]?.liked ?: (it.starred != null)
                    }
                    if (visible.isEmpty()) {
                        PixelEmptyState(stringResource(R.string.no_likes))
                    } else {
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
                        ) {
                            itemsIndexed(visible) { index, song ->
                                LikedRow(
                                    song = song,
                                    playing = song.id == playingId,
                                    onPlay = {
                                        // keep indices aligned with the visible list
                                        viewModel.play(visible.indexOf(song))
                                    },
                                    onUnlike = {
                                        UiSounds.play("coin")
                                        favourites.toggle(song.id, true)
                                    },
                                    onPlayNext = { viewModel.playNext(song) },
                                    onAddToQueue = { viewModel.addToQueue(song) },
                                )
                            }
                        }
                    }
                }
            }
        }

        NowPlayingBar(
            onOpen = onNowPlayingClick,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(8.dp),
        )
    }
}

@Composable
private fun LikedRow(
    song: Child,
    playing: Boolean,
    onPlay: () -> Unit,
    onUnlike: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (playing) PixelSurfaceAlt else PixelBg)
            .clickable(onClick = onPlay)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = song.title ?: "UNTITLED",
                style = MaterialTheme.typography.bodyLarge,
                color = if (playing) PixelLime else PixelText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${song.artist ?: "UNKNOWN"} · ${song.album ?: ""}",
                style = MaterialTheme.typography.bodyMedium,
                color = PixelTextDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        LikeButton(
            trackId = song.id,
            liked = true,
            onToggle = { onUnlike() },
        )
        RowQueueMenu(trackId = song.id, 
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
        )
    }
}
