package com.pixeldrome.player.ui.screens

import android.app.Application
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pixeldrome.player.R
import com.pixeldrome.player.ui.arcadeMessage
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.pixeldrome.player.PixelDromeApp
import com.pixeldrome.player.data.subsonic.Album
import com.pixeldrome.player.data.subsonic.Child
import com.pixeldrome.player.data.subsonic.SubsonicRepository
import com.pixeldrome.player.playback.PlayerRepository
import com.pixeldrome.player.playback.queueItems
import com.pixeldrome.player.ui.components.NowPlayingBar
import com.pixeldrome.player.ui.components.PixelImage
import com.pixeldrome.player.ui.components.PixelButton
import com.pixeldrome.player.ui.components.PixelEmptyState
import com.pixeldrome.player.ui.components.PixelTab
import com.pixeldrome.player.ui.screens.AddToPlaylistDialog
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelLime
import com.pixeldrome.player.ui.theme.PixelOutline
import com.pixeldrome.player.ui.theme.PixelSurfaceAlt
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim
import com.pixeldrome.player.ui.theme.PixelMagenta
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface AlbumUiState {
    data object Loading : AlbumUiState
    data class Content(val album: Album) : AlbumUiState
    data class Error(val message: String) : AlbumUiState
}

class AlbumViewModel(app: Application) : AndroidViewModel(app) {

    private val settingsRepository = (app as PixelDromeApp).container.settingsRepository
    private var repository: SubsonicRepository? = null

    var uiState: AlbumUiState by mutableStateOf(AlbumUiState.Loading)
        private set
    var albumStarred: Boolean by mutableStateOf(false)
        private set
    var showAddDialog: Boolean by mutableStateOf(false)
    var offlineState: String by mutableStateOf("") // "", "saving", "saved"
    var pickerPlaylists: List<com.pixeldrome.player.data.subsonic.Playlist> by mutableStateOf(emptyList())
        private set

    fun load(albumId: String) {
        if (uiState is AlbumUiState.Content) return
        uiState = AlbumUiState.Loading
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: run {
                uiState = AlbumUiState.Error("NOT CONNECTED")
                return@launch
            }
            val repo = repository ?: SubsonicRepository(settings).also { repository = it }
            repo.album(albumId)
                .onSuccess {
                    uiState = AlbumUiState.Content(it)
                    albumStarred = it.starred != null
                }
                .onFailure { uiState = AlbumUiState.Error(it.message ?: "LOAD FAILED") }
        }
    }

    fun toggleTrackStar(song: Child) {
        val favourites = (getApplication() as com.pixeldrome.player.PixelDromeApp).container.favourites
        com.pixeldrome.player.playback.UiSounds.play("coin")
        favourites.toggle(song.id, favourites.isLiked(song.id, song.starred != null))
    }

    fun toggleAlbumStar() {
        val album = (uiState as? AlbumUiState.Content)?.album ?: return
        val next = !albumStarred
        albumStarred = next // optimistic
        viewModelScope.launch {
            val repo = repository ?: return@launch
            if (next) repo.starAlbum(album.id) else repo.unstarAlbum(album.id)
        }
    }

    /** Downloads every track of the album for offline playback. */
    fun saveAlbumOffline() {
        val album = (uiState as? AlbumUiState.Content)?.album ?: return
        val repo = repository ?: return
        if (offlineState == "saving") return
        offlineState = "saving"
        viewModelScope.launch {
            album.song.forEach { song ->
                com.pixeldrome.player.data.offline.OfflineStore.download(
                    com.pixeldrome.player.data.offline.OfflineTrack(
                        id = song.id,
                        title = song.title ?: "UNTITLED",
                        artist = song.artist ?: album.artist ?: "UNKNOWN",
                        album = album.name ?: "",
                        albumId = album.id,
                        coverArt = song.coverArt ?: album.coverArt,
                        duration = song.duration,
                        replayGain = song.replayGain,
                    ),
                    streamUrl = repo.streamUrl(song.id, suffix = song.suffix),
                )
            }
            offlineState = if (album.song.all { com.pixeldrome.player.data.offline.OfflineStore.isDownloaded(it.id) }) {
                com.pixeldrome.player.playback.UiSounds.play("coin")
                "saved"
            } else {
                com.pixeldrome.player.playback.UiSounds.play("error")
                ""
            }
        }
    }

    fun openAddDialog() {
        showAddDialog = true
        viewModelScope.launch {
            val repo = repository ?: return@launch
            repo.playlists().onSuccess { pickerPlaylists = it }
        }
    }

    /** Adds the whole album to [playlistId], or creates a new playlist when null. */
    fun addAlbumToPlaylist(playlistId: String?) {
        val album = (uiState as? AlbumUiState.Content)?.album ?: return
        showAddDialog = false
        viewModelScope.launch {
            val repo = repository ?: return@launch
            val ids = album.song.map { it.id }
            if (playlistId == null) {
                repo.createPlaylist(album.name ?: "PLAYLIST", ids)
            } else {
                repo.addToPlaylist(playlistId, ids)
            }
        }
    }

    fun playFrom(context: Context, index: Int) {
        val album = (uiState as? AlbumUiState.Content)?.album ?: return
        viewModelScope.launch {
            // fresh settings on every play so bitrate changes apply immediately
            val settings = settingsRepository.settings.first() ?: return@launch
            val repo = SubsonicRepository(settings).also { repository = it }
            val queue = repo.queueItems(
                songs = album.song,
                fallbackArtist = album.artist,
                fallbackAlbum = album.name,
            )
            com.pixeldrome.player.playback.UiSounds.play("blip")
            PlayerRepository.play(context.applicationContext, queue, index)
        }
    }

    /** Queue inserts (M15) — the row's 3-dot menu. Never replaces the queue. */
    fun playNext(context: Context, song: Child) = insertSong(context, song, next = true)

    fun addToQueue(context: Context, song: Child) = insertSong(context, song, next = false)

    private fun insertSong(context: Context, song: Child, next: Boolean) {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: return@launch
            val repo = SubsonicRepository(settings).also { repository = it }
            val queue = repo.queueItems(
                songs = listOf(song),
                fallbackArtist = song.artist,
                fallbackAlbum = song.album,
            )
            com.pixeldrome.player.playback.UiSounds.play("blip")
            if (next) PlayerRepository.playNext(context.applicationContext, queue)
            else PlayerRepository.addToQueue(context.applicationContext, queue)
        }
    }

    fun coverArtUrl(album: Album): String =
        repository?.coverArtUrl(album.coverArt, size = 480).orEmpty()
}

@Composable
fun AlbumDetailScreen(
    albumId: String,
    onBack: () -> Unit,
    onNowPlayingClick: () -> Unit,
    viewModel: AlbumViewModel = viewModel(),
) {
    val context = LocalContext.current
    val playingId by PlayerRepository.currentTrackId.collectAsState()
    val favourites = (context.applicationContext as com.pixeldrome.player.PixelDromeApp)
        .container.favourites
    val likedOverride by favourites.overrides.collectAsState()

    LaunchedEffect(albumId) { viewModel.load(albumId) }

    Box(
        Modifier
            .fillMaxSize()
            .background(PixelBg)
            .statusBarsPadding()
    ) {
        when (val state = viewModel.uiState) {
            is AlbumUiState.Loading -> Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.loading_rom), style = MaterialTheme.typography.titleMedium, color = PixelTextDim)
            }

            is AlbumUiState.Error -> Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                PixelEmptyState(stringResource(R.string.game_over, arcadeMessage(state.message)))
                Spacer(Modifier.height(8.dp))
                PixelButton(text = "BACK", onClick = onBack)
            }

            is AlbumUiState.Content -> AlbumDetailContent(
                album = state.album,
                coverUrl = viewModel.coverArtUrl(state.album),
                playingTrackId = playingId,
                likedOverride = likedOverride,
                albumStarred = viewModel.albumStarred,
                onBack = onBack,
                onPlayAll = { viewModel.playFrom(context, 0) },
                onPlayTrack = { viewModel.playFrom(context, it) },
                onPlayNext = { viewModel.playNext(context, it) },
                onAddToQueue = { viewModel.addToQueue(context, it) },
                onToggleStar = viewModel::toggleTrackStar,
                onToggleAlbumStar = viewModel::toggleAlbumStar,
                onAddToPlaylist = viewModel::openAddDialog,
                onSaveOffline = viewModel::saveAlbumOffline,
                offlineState = viewModel.offlineState,
            )
        }

        if (viewModel.showAddDialog) {
            AddToPlaylistDialog(
                playlists = viewModel.pickerPlaylists,
                onPick = viewModel::addAlbumToPlaylist,
                onDismiss = { viewModel.showAddDialog = false },
            )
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
private fun AlbumDetailContent(
    album: Album,
    coverUrl: String,
    playingTrackId: String?,
    likedOverride: Map<String, com.pixeldrome.player.data.Favourites.State>,
    albumStarred: Boolean,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onPlayTrack: (Int) -> Unit,
    onPlayNext: (Child) -> Unit,
    onAddToQueue: (Child) -> Unit,
    onToggleStar: (Child) -> Unit,
    onToggleAlbumStar: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onSaveOffline: () -> Unit,
    offlineState: String,
) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
    val wide = maxWidth >= 600.dp
    if (wide) {
        Row(Modifier.fillMaxSize()) {
            // left pane: cover + meta + actions (fixed width)
            Column(
                Modifier
                    .width(360.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                AlbumHeader(
                    album = album, coverUrl = coverUrl, onBack = onBack,
                    onPlayAll = onPlayAll, onToggleAlbumStar = onToggleAlbumStar,
                    onAddToPlaylist = onAddToPlaylist, onSaveOffline = onSaveOffline,
                    albumStarred = albumStarred, offlineState = offlineState,
                )
            }
            // right pane: tracks
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 96.dp),
            ) {
                itemsIndexed(album.song) { index, song ->
                    TrackRow(
                        index = index + 1, song = song, playing = song.id == playingTrackId,
                        starred = likedOverride[song.id]?.liked ?: (song.starred != null),
                        onClick = { onPlayTrack(index) }, onToggleStar = { onToggleStar(song) },
                        onPlayNext = { onPlayNext(song) }, onAddToQueue = { onAddToQueue(song) },
                    )
                }
            }
        }
    } else {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 96.dp),
        ) {
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    AlbumHeader(
                        album = album, coverUrl = coverUrl, onBack = onBack,
                        onPlayAll = onPlayAll, onToggleAlbumStar = onToggleAlbumStar,
                        onAddToPlaylist = onAddToPlaylist, onSaveOffline = onSaveOffline,
                        albumStarred = albumStarred, offlineState = offlineState,
                    )
                }
            }
            itemsIndexed(album.song) { index, song ->
                TrackRow(
                    index = index + 1, song = song, playing = song.id == playingTrackId,
                    starred = likedOverride[song.id]?.liked ?: (song.starred != null),
                    onClick = { onPlayTrack(index) }, onToggleStar = { onToggleStar(song) },
                    onPlayNext = { onPlayNext(song) }, onAddToQueue = { onAddToQueue(song) },
                )
            }
        }
    }

}
    }
@Composable
private fun AlbumHeader(
    album: Album,
    coverUrl: String,
    albumStarred: Boolean,
    offlineState: String,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onToggleAlbumStar: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onSaveOffline: () -> Unit,
) {
    Text(
        text = stringResource(R.string.back),
        style = MaterialTheme.typography.labelLarge,
        color = PixelTextDim,
        modifier = Modifier
            .clickable(onClick = onBack)
            .padding(vertical = 8.dp),
    )
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(
            Modifier
                .size(128.dp)
                .background(PixelSurfaceAlt)
                .border(2.dp, PixelOutline)
        ) {
            PixelImage(
                model = coverUrl,
                contentDescription = album.name,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = (album.name ?: "UNTITLED").uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = PixelAmber,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = album.artist ?: stringResource(R.string.artist),
                style = MaterialTheme.typography.bodyLarge,
                color = PixelText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.album_track_count, album.songCount ?: album.song.size),
                style = MaterialTheme.typography.bodyMedium,
                color = PixelTextDim,
            )
        }
    }
    Spacer(Modifier.height(16.dp))
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.horizontalScroll(rememberScrollState()),
    ) {
        PixelButton(text = stringResource(R.string.play_all), onClick = onPlayAll)
        PixelTab(
            text = stringResource(R.string.star),
            selected = albumStarred,
            testTag = "star_album",
            onClick = onToggleAlbumStar,
        )
        PixelTab(
            text = stringResource(R.string.add_list),
            selected = false,
            testTag = "btn_add_list",
            onClick = onAddToPlaylist,
        )
        PixelTab(
            text = when (offlineState) {
                "saving" -> stringResource(R.string.saving)
                "saved" -> stringResource(R.string.saved)
                else -> stringResource(R.string.save)
            },
            selected = offlineState == "saved",
            testTag = "btn_save_offline",
            onClick = onSaveOffline,
        )
    }
}

@Composable
private fun TrackRow(
    index: Int,
    song: Child,
    playing: Boolean,
    starred: Boolean,
    onClick: () -> Unit,
    onToggleStar: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (playing) PixelSurfaceAlt else PixelBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // amber left edge when playing
        if (playing) {
            Box(
                Modifier
                    .width(4.dp)
                    .height(32.dp)
                    .background(PixelAmber)
            )
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = if (playing) stringResource(R.string.play) else "%02d".format(index),
            style = MaterialTheme.typography.titleMedium,
            color = if (playing) PixelLime else PixelTextDim,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(32.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = song.title ?: "UNTITLED",
                style = MaterialTheme.typography.bodyLarge,
                color = PixelText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            song.artist?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PixelTextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = formatDuration(song.duration),
            style = MaterialTheme.typography.bodyMedium,
            color = PixelTextDim,
        )
        Spacer(Modifier.width(8.dp))
        com.pixeldrome.player.ui.components.LikeButton(
            trackId = song.id,
            liked = starred,
            onToggle = { onToggleStar() },
        )
        com.pixeldrome.player.ui.components.RowQueueMenu(trackId = song.id, 
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
        )
    }
}

fun formatDuration(seconds: Double?): String {
    val total = (seconds ?: 0.0).toInt().coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}
