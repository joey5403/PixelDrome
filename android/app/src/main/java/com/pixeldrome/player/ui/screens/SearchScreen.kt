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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import com.pixeldrome.player.R
import com.pixeldrome.player.ui.arcadeMessage
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pixeldrome.player.PixelDromeApp
import com.pixeldrome.player.data.local.LocalMusicRepository
import com.pixeldrome.player.playback.QueueItem
import com.pixeldrome.player.data.subsonic.Album
import com.pixeldrome.player.data.subsonic.Artist
import com.pixeldrome.player.data.subsonic.Child
import com.pixeldrome.player.data.subsonic.SubsonicRepository
import com.pixeldrome.player.playback.PlayerRepository
import com.pixeldrome.player.playback.queueItems
import com.pixeldrome.player.ui.components.PixelButton
import com.pixeldrome.player.ui.components.PixelTab
import com.pixeldrome.player.ui.components.PixelEmptyState
import com.pixeldrome.player.ui.components.PixelImage
import com.pixeldrome.player.ui.components.PixelSectionHeader
import com.pixeldrome.player.ui.components.PixelTextField
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelCyan
import com.pixeldrome.player.ui.theme.PixelLime
import com.pixeldrome.player.ui.theme.PixelMagenta
import com.pixeldrome.player.ui.theme.PixelOutline
import com.pixeldrome.player.ui.theme.PixelSurfaceAlt
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface SearchUiState {
    data object Idle : SearchUiState
    data object Loading : SearchUiState
    data class Content(
        val artists: List<Artist>,
        val albums: List<Album>,
        val songs: List<Child>,
        val serverError: String? = null,
    ) : SearchUiState

    data class Error(val message: String) : SearchUiState
}

class SearchViewModel(app: Application) : AndroidViewModel(app) {

    private val settingsRepository = (app as PixelDromeApp).container.settingsRepository
    private val searchHistory = (app as PixelDromeApp).container.searchHistory
    private val localMusic = (app as PixelDromeApp).container.localMusic
    private var repository: SubsonicRepository? = null
    private var searchJob: Job? = null

    val history = searchHistory.queries

    var query: String by mutableStateOf("")
        private set
    var uiState: SearchUiState by mutableStateOf(SearchUiState.Idle)
        private set

    fun onQueryChange(value: String) {
        query = value
        searchJob?.cancel()
        if (value.isBlank()) {
            uiState = SearchUiState.Idle
            return
        }
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS) // let the player finish typing
            searchHistory.add(value)
            uiState = SearchUiState.Loading
            val repo = ensureRepository() ?: run {
                uiState = SearchUiState.Error("NOT CONNECTED")
                return@launch
            }
            repo.search(value.trim())
                .onSuccess { result ->
                    uiState = SearchUiState.Content(
                        artists = result.artist,
                        albums = result.album,
                        songs = result.song + localMatches(value.trim()),
                    )
                }
                .onFailure {
                    val local = localMatches(value.trim())
                    val message = it.message ?: "SEARCH FAILED"
                    uiState = if (local.isEmpty()) SearchUiState.Error(message)
                    else SearchUiState.Content(emptyList(), emptyList(), local, serverError = message)
                }
        }
    }

    fun onHistoryClick(query: String) {
        onQueryChange(query)
    }

    fun clearHistory() {
        searchHistory.clear()
    }

    fun remove(query: String) {
        searchHistory.remove(query)
    }

    /** Device tracks matching the query — the `local:` half of search (M8). */
    private suspend fun localMatches(query: String): List<Child> {
        if (!localMusic.hasPermission()) return emptyList()
        val q = query.lowercase()
        return localMusic.tracks().filter {
            it.title.orEmpty().lowercase().contains(q) ||
                it.artist.orEmpty().lowercase().contains(q) ||
                it.album.orEmpty().lowercase().contains(q)
        }
    }

    fun playSong(context: Context, songs: List<Child>, index: Int) {
        viewModelScope.launch {
            // fresh settings on every play so bitrate changes apply immediately
            val settings = settingsRepository.settings.first() ?: return@launch
            val repo = SubsonicRepository(settings).also { repository = it }
            com.pixeldrome.player.playback.UiSounds.play("blip")
            val items = songs.map { song ->
                if (LocalMusicRepository.isLocal(song.id)) localQueueItem(song)
                else repo.queueItems(listOf(song)).first()
            }
            PlayerRepository.play(context.applicationContext, items, index)
        }
    }

    /** Queue inserts (M15) — the row's 3-dot menu. Never replaces the queue. */
    fun playNextSong(context: Context, songs: List<Child>, index: Int) =
        insertSong(context, songs, index, next = true)

    fun addSongToQueue(context: Context, songs: List<Child>, index: Int) =
        insertSong(context, songs, index, next = false)

    private fun insertSong(context: Context, songs: List<Child>, index: Int, next: Boolean) {
        val song = songs.getOrNull(index) ?: return
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: return@launch
            val repo = SubsonicRepository(settings).also { repository = it }
            com.pixeldrome.player.playback.UiSounds.play("blip")
            val item = if (LocalMusicRepository.isLocal(song.id)) localQueueItem(song)
            else repo.queueItems(listOf(song)).first()
            if (next) PlayerRepository.playNext(context.applicationContext, listOf(item))
            else PlayerRepository.addToQueue(context.applicationContext, listOf(item))
        }
    }

    /** `local:` rows stream from MediaStore instead of the server. */
    private fun localQueueItem(song: Child) = QueueItem(
        id = song.id,
        title = song.title ?: "UNTITLED",
        artist = song.artist ?: "UNKNOWN",
        album = song.album ?: "",
        artUrl = song.coverArt.orEmpty(),
        streamUrl = localMusic.contentUri(song.id).orEmpty(),
        quality = com.pixeldrome.player.playback.qualityLabel(song.suffix, song.bitRate),
    )

    fun coverArtUrl(coverArtId: String?): String =
        repository?.coverArtUrl(coverArtId, size = 200).orEmpty()

    private suspend fun ensureRepository(): SubsonicRepository? {
        repository?.let { return it }
        val settings = settingsRepository.settings.first() ?: return null
        return SubsonicRepository(settings).also { repository = it }
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 350L
    }
}

@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onAlbumClick: (String) -> Unit,
    onArtistClick: (String) -> Unit,
    viewModel: SearchViewModel = viewModel(),
) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    fun finishInput() {
        focus.clearFocus()
        keyboard?.hide()
    }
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
                    text = stringResource(R.string.back),
                    style = MaterialTheme.typography.labelLarge,
                    color = PixelTextDim,
                    modifier = Modifier
                        .clickable(onClick = onBack)
                        .padding(vertical = 8.dp),
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.search),
                    style = MaterialTheme.typography.headlineSmall,
                    color = PixelAmber,
                )
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(48.dp)) // balances BACK so the title stays centered
            }

            PixelTextField(
                value = viewModel.query,
                onValueChange = viewModel::onQueryChange,
                label = stringResource(R.string.search_sources),
                testTag = "field_search",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )

            Spacer(Modifier.height(8.dp))

            when (val s = state) {
                is SearchUiState.Idle -> {
                    val history by viewModel.history.collectAsState()
                    if (history.isEmpty()) {
                        PixelEmptyState(stringResource(R.string.type_search))
                    } else {
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                        ) {
                            item {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    PixelSectionHeader(
                                        stringResource(R.string.recent_searches),
                                        Modifier.weight(1f),
                                    )
                                    Text(
                                        text = stringResource(R.string.clear),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PixelMagenta,
                                        modifier = Modifier
                                            .testTag("clear_history")
                                            .clickable { viewModel.clearHistory() }
                                            .padding(8.dp),
                                    )
                                }
                            }
                            items(history, key = { "hist-$it" }) { query ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.onHistoryClick(query) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = query,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = PixelText,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "✕",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PixelTextDim,
                                        modifier = Modifier
                                            .testTag("hist_del_$query")
                                            .clickable { viewModel.remove(query) }
                                            .padding(8.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                is SearchUiState.Loading -> PixelEmptyState(stringResource(R.string.searching))

                is SearchUiState.Error -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PixelEmptyState(stringResource(R.string.game_over, arcadeMessage(s.message)))
                    PixelButton(stringResource(R.string.press_start_retry), onClick = { viewModel.onQueryChange(viewModel.query) })
                }

                is SearchUiState.Content -> {
                    val hasResults = s.artists.isNotEmpty() || s.albums.isNotEmpty() || s.songs.isNotEmpty()
                    if (!hasResults) {
                        PixelEmptyState(stringResource(R.string.no_results))
                    } else {
                        SearchResults(
                            serverError = s.serverError,
                            onRetry = { viewModel.onQueryChange(viewModel.query) },
                            artists = s.artists,
                            albums = s.albums,
                            songs = s.songs,
                            coverArtUrl = viewModel::coverArtUrl,
                            playingTrackId = playingId,
                            onAlbumClick = {
                                finishInput()
                                onAlbumClick(it)
                            },
                            onArtistClick = {
                                finishInput()
                                onArtistClick(it)
                            },
                            onPlaySong = { index ->
                                finishInput()
                                viewModel.playSong(context, s.songs, index)
                            },
                            onPlayNextSong = { index -> viewModel.playNextSong(context, s.songs, index) },
                            onAddSongToQueue = { index -> viewModel.addSongToQueue(context, s.songs, index) },
                        )
                    }
                }
            }
        }


    }
}

@Composable
private fun SearchResults(
    serverError: String?,
    onRetry: () -> Unit,
    artists: List<Artist>,
    albums: List<Album>,
    songs: List<Child>,
    coverArtUrl: (String?) -> String,
    playingTrackId: String?,
    onAlbumClick: (String) -> Unit,
    onArtistClick: (String) -> Unit,
    onPlaySong: (Int) -> Unit,
    onPlayNextSong: (Int) -> Unit,
    onAddSongToQueue: (Int) -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        if (serverError != null) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.search_server_unavailable), Modifier.weight(1f), color = PixelTextDim)
                    PixelTab(stringResource(R.string.press_start_retry), false, onClick = onRetry)
                }
            }
        }
        if (songs.isNotEmpty()) {
            item { PixelSectionHeader(stringResource(R.string.tracks), Modifier.padding(horizontal = 16.dp)) }
            itemsIndexed(songs, key = { _, song -> "song-${song.id}" }) { index, song ->
                ResultRow(
                    title = song.title ?: "UNTITLED",
                    subtitle = song.artist ?: "UNKNOWN",
                    coverUrl = coverArtUrl(song.coverArt),
                    playing = song.id == playingTrackId,
                    badge = if (LocalMusicRepository.isLocal(song.id)) stringResource(R.string.nav_local) else null,
                    onClick = { onPlaySong(index) },
                    onPlayNext = { onPlayNextSong(index) },
                    onAddToQueue = { onAddSongToQueue(index) },
                    menuTrackId = song.id,
                )
            }
        }

        if (albums.isNotEmpty()) {
            item { PixelSectionHeader(stringResource(R.string.albums_hdr), Modifier.padding(horizontal = 16.dp)) }
            items(albums, key = { "album-${it.id}" }) { album ->
                ResultRow(
                    title = album.name ?: "UNTITLED",
                    subtitle = album.artist ?: "UNKNOWN ARTIST",
                    coverUrl = coverArtUrl(album.coverArt),
                    onClick = { onAlbumClick(album.id) },
                )
            }
        }

        if (artists.isNotEmpty()) {
            item { PixelSectionHeader(stringResource(R.string.nav_artists), Modifier.padding(horizontal = 16.dp)) }
            items(artists, key = { "artist-${it.id}" }) { artist ->
                ResultRow(
                    title = artist.name ?: "UNKNOWN",
                    subtitle = stringResource(R.string.albums_count, artist.albumCount ?: 0),
                    coverUrl = coverArtUrl(artist.coverArt),
                    onClick = { onArtistClick(artist.id) },
                )
            }
        }
    }
}

/** Pixel result row: 48px cover well + title/subtitle. */
@Composable
private fun ResultRow(
    title: String,
    subtitle: String,
    coverUrl: String,
    playing: Boolean = false,
    badge: String? = null,
    onClick: () -> Unit,
    onPlayNext: (() -> Unit)? = null,
    onAddToQueue: (() -> Unit)? = null,
    menuTrackId: String? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (playing) PixelSurfaceAlt else PixelBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (playing) {
            Box(
                Modifier
                    .width(4.dp)
                    .height(40.dp)
                    .background(PixelAmber)
            )
            Spacer(Modifier.width(8.dp))
        }
        Box(
            Modifier
                .size(48.dp)
                .background(PixelSurfaceAlt)
                .border(2.dp, PixelOutline)
        ) {
            PixelImage(
                model = coverUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (playing) PixelLime else PixelText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = PixelTextDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        badge?.let {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .testTag("local_badge")
                    .border(2.dp, PixelOutline)
                    .background(PixelSurfaceAlt)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = PixelCyan,
                )
            }
        }
        if (onPlayNext != null && onAddToQueue != null && menuTrackId != null) {
            com.pixeldrome.player.ui.components.RowQueueMenu(
                trackId = menuTrackId,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
            )
        }
    }
}
