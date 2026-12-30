package com.pixeldrome.player.ui.screens

import android.app.Application
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pixeldrome.player.PixelDromeApp
import com.pixeldrome.player.R
import com.pixeldrome.player.data.local.LocalMusicRepository
import com.pixeldrome.player.data.subsonic.Child
import com.pixeldrome.player.playback.PlayerRepository
import com.pixeldrome.player.playback.QueueItem
import com.pixeldrome.player.playback.qualityLabel
import com.pixeldrome.player.ui.components.NowPlayingBar
import com.pixeldrome.player.ui.components.PixelButton
import com.pixeldrome.player.ui.components.PixelEmptyState
import com.pixeldrome.player.ui.components.PixelTab
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelCyan
import com.pixeldrome.player.ui.theme.PixelSurfaceAlt
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class LocalView { TRACKS, ALBUMS, ARTISTS }

class LocalViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = (app as PixelDromeApp).container.localMusic
    private val settings = (app as PixelDromeApp).container.settingsRepository

    /** The permission this API band needs (lazy-asked on screen entry). */
    val permission: String = repo.permission

    val granted = MutableStateFlow(repo.hasPermission())
    val tracks = MutableStateFlow<List<Child>>(emptyList())
    val albums = MutableStateFlow<List<LocalMusicRepository.LocalAlbum>>(emptyList())
    val artists = MutableStateFlow<List<LocalMusicRepository.LocalArtist>>(emptyList())

    fun onPermissionResult(isGranted: Boolean) {
        granted.value = isGranted
        if (isGranted) refresh()
    }

    /** Ask-once bookkeeping — the prompt must never nag (privacy default). */
    suspend fun permissionAskedOnce(): Boolean = settings.localPermissionAsked.first()

    fun markPermissionAsked() {
        viewModelScope.launch { settings.markLocalPermissionAsked() }
    }

    fun refresh() {
        if (!repo.hasPermission()) {
            granted.value = false
            return
        }
        granted.value = true
        viewModelScope.launch {
            tracks.value = repo.tracks()
            albums.value = repo.albums()
            artists.value = repo.artists()
        }
    }

    fun play(list: List<Child>, index: Int) {
        if (list.isEmpty()) return
        val items = list.map { it.toQueueItem() }
        viewModelScope.launch {
            PlayerRepository.play(getApplication(), items, index.coerceIn(items.indices))
        }
    }

    fun playAll() = play(tracks.value, 0)

    /** Queue inserts (M15) — the row's 3-dot menu. Never replaces the queue. */
    fun playNext(song: Child) = insertSong(song, next = true)

    fun addToQueue(song: Child) = insertSong(song, next = false)

    private fun insertSong(song: Child, next: Boolean) {
        val item = song.toQueueItem()
        if (next) PlayerRepository.playNext(getApplication(), listOf(item))
        else PlayerRepository.addToQueue(getApplication(), listOf(item))
    }

    private fun Child.toQueueItem() = QueueItem(
        id = id,
        title = title ?: "UNTITLED",
        artist = artist ?: "UNKNOWN",
        album = album ?: "",
        artUrl = coverArt ?: "",
        streamUrl = repo.contentUri(id).orEmpty(),
        quality = qualityLabel(suffix, bitRate),
    )
}

/** Device music (MediaStore) — the `local:` half of the mixed library (M8). */
@Composable
fun LocalScreen(
    onBack: () -> Unit,
    onNowPlayingClick: () -> Unit,
    viewModel: LocalViewModel = viewModel(),
) {
    var view by remember { mutableStateOf(LocalView.TRACKS) }
    val granted by viewModel.granted.collectAsState()
    val tracks by viewModel.tracks.collectAsState()
    val albums by viewModel.albums.collectAsState()
    val artists by viewModel.artists.collectAsState()
    val playingId by PlayerRepository.currentTrackId.collectAsState()

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { viewModel.onPermissionResult(it) }

    // Lazy ask: the permission prompt fires only on entering LOCAL (privacy
    // default), and only once ever — denial lands on an in-page grant screen,
    // never a crash and never a nag.
    LaunchedEffect(Unit) {
        when {
            granted -> viewModel.refresh()
            !viewModel.permissionAskedOnce() -> {
                viewModel.markPermissionAsked()
                launcher.launch(viewModel.permission)
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(PixelBg)
            .statusBarsPadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            BrowseHeader(title = stringResource(R.string.nav_local), onBack = onBack, testTag = "hdr_local")

            Row(
                Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PixelTab(
                    text = stringResource(R.string.tracks_hdr),
                    selected = view == LocalView.TRACKS,
                    testTag = "local_view_tracks",
                    onClick = { view = LocalView.TRACKS },
                )
                PixelTab(
                    text = stringResource(R.string.albums_hdr),
                    selected = view == LocalView.ALBUMS,
                    testTag = "local_view_albums",
                    onClick = { view = LocalView.ALBUMS },
                )
                PixelTab(
                    text = stringResource(R.string.artists_hdr),
                    selected = view == LocalView.ARTISTS,
                    testTag = "local_view_artists",
                    onClick = { view = LocalView.ARTISTS },
                )
            }

            if (granted) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    PixelButton(
                        text = stringResource(R.string.play_all),
                        onClick = { viewModel.playAll() },
                        btnTag = "btn_play_all_local",
                    )
                }
            }

            when {
                !granted -> {
                    Column(
                        Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        PixelEmptyState(stringResource(R.string.local_permission))
                        PixelButton(
                            text = stringResource(R.string.local_grant),
                            onClick = { launcher.launch(viewModel.permission) },
                            btnTag = "btn_local_grant",
                        )
                    }
                }
                tracks.isEmpty() -> PixelEmptyState(stringResource(R.string.nothing_local))
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
                ) {
                    when (view) {
                        LocalView.TRACKS -> itemsIndexed(tracks, key = { _, s -> s.id }) { index, song ->
                            LocalRow(
                                song = song,
                                playing = song.id == playingId,
                                onClick = { viewModel.play(tracks, index) },
                                onPlayNext = { viewModel.playNext(song) },
                                onAddToQueue = { viewModel.addToQueue(song) },
                            )
                        }
                        LocalView.ALBUMS -> albums.forEach { album ->
                            item(key = "album:${album.artist}:${album.name}") {
                                SectionHeader("${album.name} — ${album.artist}")
                            }
                            itemsIndexed(album.songs, key = { _, s -> s.id }) { index, song ->
                                LocalRow(
                                    song = song,
                                    playing = song.id == playingId,
                                    onClick = { viewModel.play(album.songs, index) },
                                    onPlayNext = { viewModel.playNext(song) },
                                    onAddToQueue = { viewModel.addToQueue(song) },
                                )
                            }
                        }
                        LocalView.ARTISTS -> artists.forEach { artist ->
                            item(key = "artist:${artist.name}") {
                                SectionHeader(artist.name)
                            }
                            artist.albums.forEach { album ->
                                item(key = "album:${artist.name}:${album.name}") {
                                    SectionHeader("· ${album.name}")
                                }
                                itemsIndexed(album.songs, key = { _, s -> s.id }) { index, song ->
                                    LocalRow(
                                        song = song,
                                        playing = song.id == playingId,
                                        onClick = { viewModel.play(album.songs, index) },
                                        onPlayNext = { viewModel.playNext(song) },
                                        onAddToQueue = { viewModel.addToQueue(song) },
                                    )
                                }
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
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = PixelCyan,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun LocalRow(
    song: Child,
    playing: Boolean,
    onClick: () -> Unit,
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
        Text(
            text = "●", // ● = on-device (approved ASCII-style glyph set)
            style = MaterialTheme.typography.titleMedium,
            color = PixelCyan,
        )
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
            Text(
                text = song.title ?: "UNTITLED",
                style = MaterialTheme.typography.bodyMedium,
                color = PixelText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${song.artist ?: "UNKNOWN"} · ${song.album ?: ""}",
                style = MaterialTheme.typography.bodySmall,
                color = PixelTextDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = formatDuration(song.duration),
            style = MaterialTheme.typography.bodyMedium,
            color = PixelTextDim,
        )
        com.pixeldrome.player.ui.components.RowQueueMenu(trackId = song.id, 
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
        )
    }
}
