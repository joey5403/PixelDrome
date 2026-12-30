package com.pixeldrome.player.ui.screens

import android.app.Application
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pixeldrome.player.PixelDromeApp
import com.pixeldrome.player.data.subsonic.Playlist
import com.pixeldrome.player.data.subsonic.SubsonicRepository
import com.pixeldrome.player.data.subsonic.Child
import com.pixeldrome.player.playback.PlayerRepository
import com.pixeldrome.player.playback.queueItems
import com.pixeldrome.player.ui.components.PixelButton
import com.pixeldrome.player.ui.components.PixelEmptyState
import com.pixeldrome.player.ui.components.PixelTextField
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelLime
import com.pixeldrome.player.ui.theme.PixelMagenta
import com.pixeldrome.player.ui.theme.PixelOutline
import com.pixeldrome.player.ui.theme.PixelSurface
import com.pixeldrome.player.ui.theme.PixelSurfaceAlt
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/* ------------------------------- pixel dialog ------------------------------ */

/** Arcade-style modal with a single text field (create / rename). */
@Composable
fun PixelNameDialog(
    title: String,
    initial: String = "",
    confirmLabel: String = stringResource(R.string.ok),
    testTag: String = "dialog_name",
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember(initial) { mutableStateOf(initial) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(PixelSurface)
                .border(2.dp, PixelOutline)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = PixelAmber,
            )
            PixelTextField(
                value = value,
                onValueChange = { value = it },
                label = stringResource(R.string.name_label),
                testTag = testTag,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                PixelButton(text = confirmLabel, onClick = { onConfirm(value.trim()) })
                PixelButton(text = stringResource(R.string.cancel), onClick = onDismiss)
            }
        }
    }
}

/* ----------------------------- playlists screen ---------------------------- */

sealed interface PlaylistsUiState {
    data object Loading : PlaylistsUiState
    data class Content(val playlists: List<Playlist>) : PlaylistsUiState
    data class Error(val message: String) : PlaylistsUiState
}

class PlaylistsViewModel(app: Application) : AndroidViewModel(app) {

    private val settingsRepository = (app as PixelDromeApp).container.settingsRepository
    private var repository: SubsonicRepository? = null

    var uiState: PlaylistsUiState by mutableStateOf(PlaylistsUiState.Loading)
        private set
    var showCreateDialog: Boolean by mutableStateOf(false)

    init {
        refresh()
    }

    fun refresh() {
        uiState = PlaylistsUiState.Loading
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: run {
                uiState = PlaylistsUiState.Error("NOT CONNECTED")
                return@launch
            }
            val repo = repository ?: SubsonicRepository(settings).also { repository = it }
            repo.playlists()
                .onSuccess { uiState = PlaylistsUiState.Content(it) }
                .onFailure { uiState = PlaylistsUiState.Error(it.message ?: "LOAD FAILED") }
        }
    }

    fun create(name: String) {
        showCreateDialog = false
        if (name.isBlank()) return
        viewModelScope.launch {
            val repo = repository ?: return@launch
            repo.createPlaylist(name, emptyList()).onSuccess { refresh() }
        }
    }
}

@Composable
fun PlaylistsScreen(
    onBack: () -> Unit,
    onPlaylistClick: (String) -> Unit,
    onNowPlayingClick: () -> Unit,
    viewModel: PlaylistsViewModel = viewModel(),
) {
    val state = viewModel.uiState

    Box(
        Modifier
            .fillMaxSize()
            .background(PixelBg)
            .statusBarsPadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            BrowseHeader(title = stringResource(R.string.playlists_hdr), onBack = onBack, testTag = "hdr_playlists")

            Row(Modifier.padding(horizontal = 16.dp)) {
                PixelButton(
                    text = stringResource(R.string.new_playlist),
                    onClick = { viewModel.showCreateDialog = true },
                    btnTag = "btn_new_playlist",
                )
            }

            when (state) {
                is PlaylistsUiState.Loading -> PixelEmptyState(stringResource(R.string.loading_rom))
                is PlaylistsUiState.Error -> PixelEmptyState(stringResource(R.string.game_over, arcadeMessage(state.message)))
                is PlaylistsUiState.Content -> {
                    if (state.playlists.isEmpty()) {
                        PixelEmptyState("NO PLAYLISTS — CREATE ONE")
                    } else {
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
                        ) {
                            items(state.playlists, key = { it.id }) { playlist ->
                                PlaylistRow(playlist = playlist, onClick = { onPlaylistClick(playlist.id) })
                            }
                        }
                    }
                }
            }
        }

        if (viewModel.showCreateDialog) {
            PixelNameDialog(
                title = stringResource(R.string.new_playlist_title),
                confirmLabel = stringResource(R.string.create),
                testTag = "dialog_create",
                onConfirm = viewModel::create,
                onDismiss = { viewModel.showCreateDialog = false },
            )
        }

        com.pixeldrome.player.ui.components.NowPlayingBar(
            onOpen = onNowPlayingClick,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(8.dp),
        )
    }
}

@Composable
private fun PlaylistRow(playlist: Playlist, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // pixel list glyph
        Box(
            Modifier
                .width(48.dp)
                .height(48.dp)
                .background(PixelSurfaceAlt),
            contentAlignment = Alignment.Center,
        ) {
            Text("≡", style = MaterialTheme.typography.headlineSmall, color = PixelAmber)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = playlist.name ?: "UNTITLED",
                style = MaterialTheme.typography.bodyLarge,
                color = PixelText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.tracks_count, playlist.songCount ?: 0),
                style = MaterialTheme.typography.bodyMedium,
                color = PixelTextDim,
            )
        }
    }
}

/* --------------------------- playlist detail screen ------------------------ */

sealed interface PlaylistUiState {
    data object Loading : PlaylistUiState
    data class Content(val playlist: Playlist) : PlaylistUiState
    data class Error(val message: String) : PlaylistUiState
}

class PlaylistViewModel(app: Application) : AndroidViewModel(app) {

    private val settingsRepository = (app as PixelDromeApp).container.settingsRepository
    private var repository: SubsonicRepository? = null

    var uiState: PlaylistUiState by mutableStateOf(PlaylistUiState.Loading)
        private set
    var showRenameDialog: Boolean by mutableStateOf(false)
    var offlineState: String by mutableStateOf("") // "", "saving", "saved"

    fun load(playlistId: String) {
        if (uiState is PlaylistUiState.Content) return
        refresh(playlistId)
    }

    fun refresh(playlistId: String, silent: Boolean = false) {
        if (!silent) uiState = PlaylistUiState.Loading
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: run {
                uiState = PlaylistUiState.Error("NOT CONNECTED")
                return@launch
            }
            val repo = repository ?: SubsonicRepository(settings).also { repository = it }
            repo.playlist(playlistId)
                .onSuccess { uiState = PlaylistUiState.Content(it) }
                .onFailure { if (!silent) uiState = PlaylistUiState.Error(it.message ?: "LOAD FAILED") }
        }
    }

    /** Queue inserts (M15) — the row's 3-dot menu. Never replaces the queue. */
    fun playNextFrom(context: Context, song: Child) = insertSong(context, song, next = true)

    fun addToQueueFrom(context: Context, song: Child) = insertSong(context, song, next = false)

    private fun insertSong(context: Context, song: Child, next: Boolean) {
        viewModelScope.launch {
            // fresh settings on every insert so bitrate changes apply immediately
            val settings = settingsRepository.settings.first() ?: return@launch
            val repo = SubsonicRepository(settings).also { repository = it }
            com.pixeldrome.player.playback.UiSounds.play("blip")
            val queue = repo.queueItems(listOf(song))
            if (next) PlayerRepository.playNext(context.applicationContext, queue)
            else PlayerRepository.addToQueue(context.applicationContext, queue)
        }
    }

    fun playFrom(context: Context, index: Int) {
        val playlist = (uiState as? PlaylistUiState.Content)?.playlist ?: return
        viewModelScope.launch {
            // fresh settings on every play so bitrate changes apply immediately
            val settings = settingsRepository.settings.first() ?: return@launch
            val repo = SubsonicRepository(settings).also { repository = it }
            val queue = repo.queueItems(playlist.tracks)
            PlayerRepository.play(context.applicationContext, queue, index)
        }
    }

    fun removeTrack(playlistId: String, index: Int) {
        val playlist = (uiState as? PlaylistUiState.Content)?.playlist ?: return
        // optimistic: drop the row locally, then refetch from the server
        uiState = PlaylistUiState.Content(playlist.copy(entry = playlist.tracks.filterIndexed { i, _ -> i != index }))
        viewModelScope.launch {
            val repo = repository ?: return@launch
            repo.removeFromPlaylist(playlistId, listOf(index)).onSuccess { refresh(playlistId, silent = true) }
        }
    }

    /** Downloads every track of the playlist for offline playback. */
    fun savePlaylistOffline() {
        val playlist = (uiState as? PlaylistUiState.Content)?.playlist ?: return
        val repo = repository ?: return
        if (offlineState == "saving") return
        offlineState = "saving"
        viewModelScope.launch {
            playlist.tracks.forEach { song ->
                com.pixeldrome.player.data.offline.OfflineStore.download(
                    com.pixeldrome.player.data.offline.OfflineTrack(
                        id = song.id,
                        title = song.title ?: "UNTITLED",
                        artist = song.artist ?: "UNKNOWN",
                        album = song.album ?: playlist.name ?: "",
                        coverArt = song.coverArt,
                        duration = song.duration,
                        replayGain = song.replayGain,
                    ),
                    streamUrl = repo.streamUrl(song.id, suffix = song.suffix),
                )
            }
            offlineState = if (playlist.tracks.all { com.pixeldrome.player.data.offline.OfflineStore.isDownloaded(it.id) }) {
                com.pixeldrome.player.playback.UiSounds.play("coin")
                "saved"
            } else {
                com.pixeldrome.player.playback.UiSounds.play("error")
                ""
            }
        }
    }

    /** Drag-reorder result: keep the new order locally, rewrite it server-side. */
    fun moveTrack(playlistId: String, order: List<com.pixeldrome.player.data.subsonic.Child>) {
        val playlist = (uiState as? PlaylistUiState.Content)?.playlist ?: return
        uiState = PlaylistUiState.Content(playlist.copy(entry = order)) // optimistic
        viewModelScope.launch {
            val repo = repository ?: return@launch
            val ids = order.map { it.id }
            // Subsonic reorders by rewrite: drop every index, then re-add in order
            repo.removeFromPlaylist(playlistId, (ids.indices).reversed().toList())
                .onSuccess {
                    repo.addToPlaylist(playlistId, ids)
                        .onSuccess { refresh(playlistId, silent = true) }
                }
        }
    }

    fun rename(playlistId: String, name: String) {
        showRenameDialog = false
        if (name.isBlank()) return
        viewModelScope.launch {
            val repo = repository ?: return@launch
            repo.renamePlaylist(playlistId, name).onSuccess { refresh(playlistId, silent = true) }
        }
    }

    fun delete(playlistId: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            val repo = repository ?: return@launch
            repo.deletePlaylist(playlistId).onSuccess { onDeleted() }
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    playlistId: String,
    onBack: () -> Unit,
    onNowPlayingClick: () -> Unit,
    viewModel: PlaylistViewModel = viewModel(),
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val playingId by PlayerRepository.currentTrackId.collectAsState()

    LaunchedEffect(playlistId) { viewModel.load(playlistId) }

    Box(
        Modifier
            .fillMaxSize()
            .background(PixelBg)
            .statusBarsPadding()
    ) {
        when (val state = viewModel.uiState) {
            is PlaylistUiState.Loading -> Column {
                BrowseHeader(title = stringResource(R.string.playlist_hdr), onBack = onBack, testTag = "hdr_playlist")
                PixelEmptyState(stringResource(R.string.loading_rom))
            }

            is PlaylistUiState.Error -> Column {
                BrowseHeader(title = stringResource(R.string.playlist_hdr), onBack = onBack, testTag = "hdr_playlist")
                PixelEmptyState(stringResource(R.string.game_over, arcadeMessage(state.message)))
            }

            is PlaylistUiState.Content -> {
                val playlist = state.playlist
                Column(Modifier.fillMaxSize()) {
                    BrowseHeader(
                        title = (playlist.name ?: stringResource(R.string.playlist_hdr)).uppercase(),
                        onBack = onBack,
                        testTag = "hdr_playlist",
                    )
                    Row(
                        Modifier
                            .padding(horizontal = 16.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PixelButton(
                            text = stringResource(R.string.play_all),
                            onClick = { viewModel.playFrom(context, 0) },
                        )
                        PixelButton(
                            text = stringResource(R.string.rename),
                            onClick = { viewModel.showRenameDialog = true },
                            btnTag = "btn_rename",
                        )
                        PixelButton(
                            text = stringResource(R.string.delete),
                            color = PixelMagenta,
                            shadowColor = PixelOutline,
                            textColor = PixelBg,
                            onClick = { viewModel.delete(playlistId) { onBack() } },
                            btnTag = "btn_delete_playlist",
                        )
                        PixelButton(
                            text = when {
                                viewModel.offlineState == "saving" -> stringResource(R.string.saving)
                                viewModel.offlineState == "saved" -> stringResource(R.string.saved)
                                else -> stringResource(R.string.save)
                            },
                            onClick = viewModel::savePlaylistOffline,
                            btnTag = "btn_save_offline_pl",
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    if (playlist.tracks.isEmpty()) {
                        PixelEmptyState(stringResource(R.string.empty_playlist))
                    } else {
                        val density = androidx.compose.ui.platform.LocalDensity.current
                        com.pixeldrome.player.ui.components.ReorderList(
                            items = playlist.tracks,
                            key = { it.id },
                            rowHeightPx = with(density) { 84.dp.toPx() },
                            modifier = Modifier.fillMaxSize(),
                            onCommit = { reordered ->
                                com.pixeldrome.player.playback.UiSounds.play("click")
                                viewModel.moveTrack(playlistId, reordered)
                            },
                        ) { song, index, dragging ->
                            PlaylistTrackRow(
                                index = index + 1,
                                trackId = song.id,
                                title = song.title ?: "UNTITLED",
                                artist = song.artist ?: "UNKNOWN",
                                playing = song.id == playingId,
                                dragging = dragging,
                                onPlay = { viewModel.playFrom(context, index) },
                                onRemove = { viewModel.removeTrack(playlistId, index) },
                                onPlayNext = { viewModel.playNextFrom(context, song) },
                                onAddToQueue = { viewModel.addToQueueFrom(context, song) },
                            )
                        }
                    }
                }
            }
        }

        if (viewModel.showRenameDialog) {
            val current = (viewModel.uiState as? PlaylistUiState.Content)?.playlist?.name.orEmpty()
            PixelNameDialog(
                title = stringResource(R.string.rename_playlist),
                initial = current,
                confirmLabel = stringResource(R.string.save_btn),
                testTag = "dialog_rename",
                onConfirm = { viewModel.rename(playlistId, it) },
                onDismiss = { viewModel.showRenameDialog = false },
            )
        }

        com.pixeldrome.player.ui.components.NowPlayingBar(
            onOpen = onNowPlayingClick,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(8.dp),
        )
    }
}

@Composable
private fun PlaylistTrackRow(
    index: Int,
    trackId: String,
    title: String,
    artist: String,
    playing: Boolean,
    dragging: Boolean = false,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(84.dp) // fixed row height = the reorder math unit
            .background(if (dragging) PixelSurfaceAlt else if (playing) PixelSurfaceAlt else PixelBg)
            .testTag("plrow_$index")
            .clickable(onClick = onPlay)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "≡",
            style = MaterialTheme.typography.titleMedium,
            color = if (dragging) PixelAmber else PixelOutline,
            modifier = Modifier.padding(end = 8.dp),
        )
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
                text = title +
                    if (com.pixeldrome.player.data.offline.OfflineStore.isDownloaded(trackId)) "  ↓" else "",
                style = MaterialTheme.typography.bodyLarge,
                color = if (playing) PixelLime else PixelText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = artist,
                style = MaterialTheme.typography.bodyMedium,
                color = PixelTextDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = "✕",
            style = MaterialTheme.typography.titleMedium,
            color = PixelMagenta,
            modifier = Modifier
                .testTag("pl_rm_$index")
                .clickable(onClick = onRemove)
                .padding(8.dp),
        )
        com.pixeldrome.player.ui.components.RowQueueMenu(trackId = trackId, 
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
        )
    }
}

/* --------------------------- add-to-playlist picker ------------------------ */

/** Modal picker: existing playlists + NEW PLAYLIST. */
@Composable
fun AddToPlaylistDialog(
    playlists: List<Playlist>,
    onPick: (String?) -> Unit, // null = create new
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(PixelSurface)
                .border(2.dp, PixelOutline)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.add_to_playlist),
                style = MaterialTheme.typography.titleMedium,
                color = PixelAmber,
            )
            PixelButton(
                text = stringResource(R.string.new_playlist),
                onClick = { onPick(null) },
                btnTag = "picker_new",
            )
            LazyColumn(Modifier.height(320.dp)) {
                items(playlists, key = { it.id }) { playlist ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .testTag("picker_${playlist.id}")
                            .clickable { onPick(playlist.id) }
                            .padding(vertical = 12.dp),
                    ) {
                        Text(
                            text = playlist.name ?: "UNTITLED",
                            style = MaterialTheme.typography.bodyLarge,
                            color = PixelText,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${playlist.songCount ?: 0}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PixelTextDim,
                        )
                    }
                }
            }
            PixelButton(text = stringResource(R.string.close), onClick = onDismiss)
        }
    }
}
