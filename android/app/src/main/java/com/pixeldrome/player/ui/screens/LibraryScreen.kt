package com.pixeldrome.player.ui.screens

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.res.stringResource
import com.pixeldrome.player.R
import com.pixeldrome.player.ui.arcadeMessage
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pixeldrome.player.PixelDromeApp
import com.pixeldrome.player.data.subsonic.Album
import com.pixeldrome.player.data.subsonic.Child
import com.pixeldrome.player.data.subsonic.SubsonicRepository
import com.pixeldrome.player.playback.PlayerRepository
import com.pixeldrome.player.playback.queueItems
import com.pixeldrome.player.ui.components.AlbumCard
import com.pixeldrome.player.ui.components.AlbumGrid
import com.pixeldrome.player.ui.components.NowPlayingBar
import com.pixeldrome.player.ui.components.PixelButton
import com.pixeldrome.player.ui.components.PixelEmptyState
import com.pixeldrome.player.ui.components.PixelTab
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelCyan
import com.pixeldrome.player.ui.theme.PixelSurface
import com.pixeldrome.player.ui.theme.PixelSurfaceAlt
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Library view types mapped to Subsonic AlbumListType values. */
data class LibraryTab(val labelRes: Int, val type: String)

private val libraryTabs = listOf(
    LibraryTab(R.string.tab_for_you, "for_you"),
    LibraryTab(R.string.tab_recent, "recent"),
    LibraryTab(R.string.tab_newest, "newest"),
    LibraryTab(R.string.tab_az, "alphabeticalByName"),
    LibraryTab(R.string.tab_hot, "frequent"),
    LibraryTab(R.string.tab_random, "random"),
    LibraryTab(R.string.tab_starred, "starred"),
)

sealed interface LibraryUiState {
    data object Loading : LibraryUiState
    data class Content(val albums: List<Album>) : LibraryUiState
    /** FOR YOU: recommendation strips (recent / random albums / random songs). */
    data class ForYou(
        val recent: List<Album>,
        val randomAlbums: List<Album>,
        val randomSongs: List<Child>,
    ) : LibraryUiState
    /** Song-list view — the 随机 tab shows random songs since v1.7. */
    data class Songs(val songs: List<Child>) : LibraryUiState
    data class Error(val message: String) : LibraryUiState
}

class LibraryViewModel(app: Application) : AndroidViewModel(app) {

    private val settingsRepository = (app as PixelDromeApp).container.settingsRepository
    private var repository: SubsonicRepository? = null

    var uiState: LibraryUiState by mutableStateOf(LibraryUiState.Loading)
        private set
    var selectedTab: LibraryTab by mutableStateOf(libraryTabs.first())
        private set

    init {
        refresh()
    }

    fun selectTab(tab: LibraryTab) {
        if (tab == selectedTab) return
        selectedTab = tab
        com.pixeldrome.player.playback.UiSounds.play("click")
        refresh()
    }

    fun refresh() {
        uiState = LibraryUiState.Loading
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            if (settings == null) {
                uiState = LibraryUiState.Error("NOT CONNECTED — RESTART THE CABINET")
                return@launch
            }
            val repo = repository ?: SubsonicRepository(settings).also { repository = it }
            when (selectedTab.type) {
                "for_you" -> {
                    val recent = repo.albumList("recent").getOrDefault(emptyList())
                    val randomAlbums = repo.albumList("random").getOrDefault(emptyList())
                    val randomSongs = repo.randomSongs().getOrDefault(emptyList())
                    uiState = LibraryUiState.ForYou(recent, randomAlbums, randomSongs)
                }
                "random" -> repo.randomSongs()
                    .onSuccess { songs -> uiState = LibraryUiState.Songs(songs) }
                    .onFailure { uiState = LibraryUiState.Error(it.message ?: "CONNECTION FAILED") }
                else -> repo.albumList(selectedTab.type)
                    .onSuccess { albums -> uiState = LibraryUiState.Content(albums) }
                    .onFailure { uiState = LibraryUiState.Error(it.message ?: "CONNECTION FAILED") }
            }
        }
    }

    /** RE-ROLL — random endpoints deal fresh picks on every call. */
    fun reroll() {
        com.pixeldrome.player.playback.UiSounds.play("coin")
        refresh()
    }

    fun playSongs(songs: List<Child>, index: Int) {
        if (songs.isEmpty()) return
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: return@launch
            val repo = repository ?: SubsonicRepository(settings).also { repository = it }
            com.pixeldrome.player.playback.UiSounds.play("blip")
            PlayerRepository.play(getApplication(), repo.queueItems(songs), index)
        }
    }

    /** Queue inserts (M15) — the row's 3-dot menu. Never replaces the queue. */
    fun playNext(song: Child) = insertSong(song, next = true)

    fun addToQueue(song: Child) = insertSong(song, next = false)

    private fun insertSong(song: Child, next: Boolean) {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: return@launch
            val repo = repository ?: SubsonicRepository(settings).also { repository = it }
            com.pixeldrome.player.playback.UiSounds.play("blip")
            val queue = repo.queueItems(listOf(song))
            if (next) PlayerRepository.playNext(getApplication(), queue)
            else PlayerRepository.addToQueue(getApplication(), queue)
        }
    }

    fun coverArtUrl(album: Album): String =
        repository?.coverArtUrl(album.coverArt).orEmpty()
}

@Composable
fun LibraryScreen(
    onAlbumClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    onArtistsClick: () -> Unit,
    onFoldersClick: () -> Unit,
    onGenresClick: () -> Unit,
    onYearsClick: () -> Unit,
    onPlaylistsClick: () -> Unit,
    onOfflineClick: () -> Unit,
    onLocalClick: () -> Unit,
    onLikedClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onNowPlayingClick: () -> Unit,
    viewModel: LibraryViewModel = viewModel(),
) {
    val state = viewModel.uiState
    val playingId by PlayerRepository.currentTrackId.collectAsState()

    Box(
        Modifier
            .fillMaxSize()
            .background(PixelBg)
            .statusBarsPadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            // --- Header ---
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "PIXELDROME",
                    style = MaterialTheme.typography.headlineSmall,
                    color = PixelAmber,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.search),
                    style = MaterialTheme.typography.titleMedium,
                    color = PixelAmber,
                    modifier = Modifier
                        .clickable(onClick = onSearchClick)
                        .padding(8.dp),
                )
            }

            // --- Album list type tabs ---
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                libraryTabs.forEach { tab ->
                    PixelTab(
                        text = stringResource(tab.labelRes),
                        selected = tab == viewModel.selectedTab,
                        onClick = { viewModel.selectTab(tab) },
                    )
                }
            }

            // --- Browse: artists / genres / years / lists / settings ---
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PixelTab(
                    text = stringResource(R.string.liked_hdr),
                    selected = false,
                    testTag = "nav_liked",
                    onClick = onLikedClick,
                )
                PixelTab(
                    text = stringResource(R.string.nav_artists),
                    selected = false,
                    testTag = "nav_artists",
                    onClick = onArtistsClick,
                )
                PixelTab(
                    text = stringResource(R.string.folders),
                    selected = false,
                    testTag = "nav_folders",
                    onClick = onFoldersClick,
                )
                PixelTab(
                    text = stringResource(R.string.nav_genres),
                    selected = false,
                    testTag = "nav_genres",
                    onClick = onGenresClick,
                )
                PixelTab(
                    text = stringResource(R.string.nav_years),
                    selected = false,
                    testTag = "nav_years",
                    onClick = onYearsClick,
                )
                PixelTab(
                    text = stringResource(R.string.nav_lists),
                    selected = false,
                    testTag = "nav_playlists",
                    onClick = onPlaylistsClick,
                )
                PixelTab(
                    text = stringResource(R.string.nav_offline),
                    selected = false,
                    testTag = "nav_offline",
                    onClick = onOfflineClick,
                )
                PixelTab(
                    text = stringResource(R.string.nav_local),
                    selected = false,
                    testTag = "nav_local",
                    onClick = onLocalClick,
                )
                PixelTab(
                    text = stringResource(R.string.nav_settings),
                    selected = false,
                    testTag = "nav_settings",
                    onClick = onSettingsClick,
                )
            }

            Spacer(Modifier.height(8.dp))

            when (state) {
                is LibraryUiState.Loading -> Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.loading_rom),
                        style = MaterialTheme.typography.titleMedium,
                        color = PixelTextDim,
                    )
                }

                is LibraryUiState.Error -> Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    PixelEmptyState(stringResource(R.string.game_over, arcadeMessage(state.message)))
                    Spacer(Modifier.height(8.dp))
                    PixelButton(text = stringResource(R.string.press_start_retry), onClick = viewModel::refresh)
                }

                is LibraryUiState.Content -> {
                    if (state.albums.isEmpty()) {
                        PixelEmptyState(stringResource(R.string.no_albums))
                    } else {
                        AlbumGrid(
                            albums = state.albums,
                            coverArtUrl = { album -> viewModel.coverArtUrl(album) },
                            onAlbumClick = onAlbumClick,
                        )
                    }
                }

                is LibraryUiState.ForYou -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
                ) {
                    item { ForYouHeader(stringResource(R.string.for_you_recent)) }
                    item { AlbumStrip(state.recent, viewModel::coverArtUrl, onAlbumClick) }
                    item {
                        ForYouHeader(
                            stringResource(R.string.for_you_albums),
                            rerollTag = "reroll_albums",
                            onReroll = viewModel::reroll,
                        )
                    }
                    item { AlbumStrip(state.randomAlbums, viewModel::coverArtUrl, onAlbumClick) }
                    item {
                        ForYouHeader(
                            stringResource(R.string.for_you_songs),
                            rerollTag = "reroll_songs",
                            onReroll = viewModel::reroll,
                        )
                    }
                    itemsIndexed(state.randomSongs, key = { _, s -> s.id }) { index, song ->
                        SongRow(
                            song = song,
                            playing = song.id == playingId,
                            onClick = { viewModel.playSongs(state.randomSongs, index) },
                            onPlayNext = { viewModel.playNext(song) },
                            onAddToQueue = { viewModel.addToQueue(song) },
                        )
                    }
                }

                is LibraryUiState.Songs -> Column(Modifier.fillMaxSize()) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                        PixelTab(
                            text = stringResource(R.string.reroll),
                            selected = false,
                            testTag = "reroll_list",
                            onClick = viewModel::reroll,
                        )
                    }
                    if (state.songs.isEmpty()) {
                        PixelEmptyState(stringResource(R.string.no_songs))
                    } else {
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 96.dp),
                        ) {
                            itemsIndexed(state.songs, key = { _, s -> s.id }) { index, song ->
                                SongRow(
                                    song = song,
                                    playing = song.id == playingId,
                                    onClick = { viewModel.playSongs(state.songs, index) },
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
private fun ForYouHeader(title: String, rerollTag: String? = null, onReroll: (() -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = PixelCyan,
        )
        if (rerollTag != null && onReroll != null) {
            Spacer(Modifier.weight(1f))
            PixelTab(
                text = stringResource(R.string.reroll),
                selected = false,
                testTag = rerollTag,
                onClick = onReroll,
            )
        }
    }
}

@Composable
private fun AlbumStrip(
    albums: List<Album>,
    coverArtUrl: (Album) -> String,
    onAlbumClick: (String) -> Unit,
) {
    if (albums.isEmpty()) return
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(albums, key = { it.id }) { album ->
            AlbumCard(
                album = album,
                coverUrl = coverArtUrl(album),
                onClick = { onAlbumClick(album.id) },
                modifier = Modifier.width(132.dp),
            )
        }
    }
}

@Composable
private fun SongRow(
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
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "▶",
            style = MaterialTheme.typography.titleMedium,
            color = PixelAmber,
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
                text = song.artist ?: "UNKNOWN",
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
