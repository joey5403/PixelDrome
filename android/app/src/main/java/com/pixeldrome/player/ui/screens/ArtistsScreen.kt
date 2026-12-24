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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pixeldrome.player.R
import com.pixeldrome.player.ui.arcadeMessage
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pixeldrome.player.PixelDromeApp
import com.pixeldrome.player.data.subsonic.Album
import com.pixeldrome.player.data.subsonic.Artist
import com.pixeldrome.player.data.subsonic.ArtistIndex
import com.pixeldrome.player.data.subsonic.SubsonicRepository
import com.pixeldrome.player.ui.components.AlbumGrid
import com.pixeldrome.player.ui.components.NowPlayingBar
import com.pixeldrome.player.ui.components.PixelButton
import com.pixeldrome.player.ui.components.PixelEmptyState
import com.pixeldrome.player.ui.components.PixelSectionHeader
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelSurfaceAlt
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/* ------------------------------ artists index ------------------------------ */

sealed interface ArtistsUiState {
    data object Loading : ArtistsUiState
    data class Content(val index: List<ArtistIndex>) : ArtistsUiState
    data class Error(val message: String) : ArtistsUiState
}

class ArtistsViewModel(app: Application) : AndroidViewModel(app) {

    private val settingsRepository = (app as PixelDromeApp).container.settingsRepository
    private var repository: SubsonicRepository? = null

    var uiState: ArtistsUiState by mutableStateOf(ArtistsUiState.Loading)
        private set

    init {
        refresh()
    }

    fun refresh() {
        uiState = ArtistsUiState.Loading
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: run {
                uiState = ArtistsUiState.Error("NOT CONNECTED")
                return@launch
            }
            val repo = repository ?: SubsonicRepository(settings).also { repository = it }
            repo.artists()
                .onSuccess { uiState = ArtistsUiState.Content(it) }
                .onFailure { uiState = ArtistsUiState.Error(it.message ?: "LOAD FAILED") }
        }
    }
}

@Composable
fun ArtistsScreen(
    onBack: () -> Unit,
    onArtistClick: (String) -> Unit,
    onNowPlayingClick: () -> Unit,
    viewModel: ArtistsViewModel = viewModel(),
) {
    val state = viewModel.uiState

    Box(
        Modifier
            .fillMaxSize()
            .background(PixelBg)
            .statusBarsPadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            BrowseHeader(title = stringResource(R.string.nav_artists), onBack = onBack, testTag = "hdr_artists")

            when (state) {
                is ArtistsUiState.Loading -> PixelEmptyState(stringResource(R.string.loading_rom))

                is ArtistsUiState.Error -> PixelEmptyState(stringResource(R.string.game_over, arcadeMessage(state.message)))

                is ArtistsUiState.Content -> {
                    if (state.index.isEmpty()) {
                        PixelEmptyState("NO ARTISTS FOUND")
                    } else {
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 96.dp),
                        ) {
                            state.index.forEach { group ->
                                item { PixelSectionHeader(group.name ?: "#", Modifier.padding(horizontal = 16.dp)) }
                                items(group.artist, key = { "artist-${it.id}" }) { artist ->
                                    ArtistRow(artist = artist, onClick = { onArtistClick(artist.id) })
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
private fun ArtistRow(artist: Artist, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // pixel avatar well (initials)
        Box(
            Modifier
                .width(48.dp)
                .height(48.dp)
                .background(PixelSurfaceAlt),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = (artist.name ?: "?").take(1).uppercase(),
                style = MaterialTheme.typography.headlineSmall,
                color = PixelAmber,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = artist.name ?: "UNKNOWN",
                style = MaterialTheme.typography.bodyLarge,
                color = PixelText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.albums_count, artist.albumCount ?: 0),
                style = MaterialTheme.typography.bodyMedium,
                color = PixelTextDim,
            )
        }
    }
}

/* ------------------------------ artist detail ------------------------------ */

sealed interface ArtistUiState {
    data object Loading : ArtistUiState
    data class Content(val artist: Artist) : ArtistUiState
    data class Error(val message: String) : ArtistUiState
}

class ArtistViewModel(app: Application) : AndroidViewModel(app) {

    private val settingsRepository = (app as PixelDromeApp).container.settingsRepository
    private var repository: SubsonicRepository? = null

    var uiState: ArtistUiState by mutableStateOf(ArtistUiState.Loading)
        private set

    fun load(artistId: String) {
        if (uiState is ArtistUiState.Content) return
        uiState = ArtistUiState.Loading
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: run {
                uiState = ArtistUiState.Error("NOT CONNECTED")
                return@launch
            }
            val repo = repository ?: SubsonicRepository(settings).also { repository = it }
            repo.artist(artistId)
                .onSuccess { uiState = ArtistUiState.Content(it) }
                .onFailure { uiState = ArtistUiState.Error(it.message ?: "LOAD FAILED") }
        }
    }

    fun coverArtUrl(album: Album): String =
        repository?.coverArtUrl(album.coverArt).orEmpty()
}

@Composable
fun ArtistDetailScreen(
    artistId: String,
    onBack: () -> Unit,
    onAlbumClick: (String) -> Unit,
    onNowPlayingClick: () -> Unit,
    viewModel: ArtistViewModel = viewModel(),
) {
    LaunchedEffect(artistId) { viewModel.load(artistId) }
    val state = viewModel.uiState

    Box(
        Modifier
            .fillMaxSize()
            .background(PixelBg)
            .statusBarsPadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            when (state) {
                is ArtistUiState.Loading -> {
                    BrowseHeader(title = stringResource(R.string.artist), onBack = onBack, testTag = "hdr_artist")
                    PixelEmptyState(stringResource(R.string.loading_rom))
                }

                is ArtistUiState.Error -> {
                    BrowseHeader(title = stringResource(R.string.artist), onBack = onBack, testTag = "hdr_artist")
                    PixelEmptyState(stringResource(R.string.game_over, arcadeMessage(state.message)))
                }

                is ArtistUiState.Content -> {
                    val artist = state.artist
                    BrowseHeader(
                        title = (artist.name ?: stringResource(R.string.artist)).uppercase(),
                        onBack = onBack,
                        testTag = "hdr_artist",
                    )
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.albums_count, artist.album.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = PixelTextDim,
                        )
                    }
                    if (artist.album.isEmpty()) {
                        PixelEmptyState("NO ALBUMS FOUND")
                    } else {
                        AlbumGrid(
                            albums = artist.album,
                            coverArtUrl = viewModel::coverArtUrl,
                            onAlbumClick = onAlbumClick,
                        )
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

/* ------------------------------ shared header ------------------------------ */

@Composable
fun BrowseHeader(title: String, onBack: () -> Unit, testTag: String = "hdr") {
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
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = PixelAmber,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag(testTag),
        )
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.width(48.dp))
    }
}
