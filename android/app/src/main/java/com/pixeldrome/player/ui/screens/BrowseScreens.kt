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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pixeldrome.player.PixelDromeApp
import com.pixeldrome.player.data.subsonic.Album
import com.pixeldrome.player.data.subsonic.Genre
import com.pixeldrome.player.data.subsonic.SubsonicRepository
import com.pixeldrome.player.ui.components.AlbumGrid
import com.pixeldrome.player.ui.components.NowPlayingBar
import com.pixeldrome.player.ui.components.PixelEmptyState
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelSurfaceAlt
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/* --------------------------------- genres --------------------------------- */

sealed interface GenresUiState {
    data object Loading : GenresUiState
    data class Content(val genres: List<Genre>) : GenresUiState
    data class Error(val message: String) : GenresUiState
}

class GenresViewModel(app: Application) : AndroidViewModel(app) {

    private val settingsRepository = (app as PixelDromeApp).container.settingsRepository
    private var repository: SubsonicRepository? = null

    var uiState: GenresUiState by mutableStateOf(GenresUiState.Loading)
        private set

    init {
        refresh()
    }

    fun refresh() {
        uiState = GenresUiState.Loading
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: run {
                uiState = GenresUiState.Error("NOT CONNECTED")
                return@launch
            }
            val repo = repository ?: SubsonicRepository(settings).also { repository = it }
            repo.genres()
                .onSuccess { uiState = GenresUiState.Content(it) }
                .onFailure { uiState = GenresUiState.Error(it.message ?: "LOAD FAILED") }
        }
    }
}

@Composable
fun GenresScreen(
    onBack: () -> Unit,
    onGenreClick: (String) -> Unit,
    onNowPlayingClick: () -> Unit,
    viewModel: GenresViewModel = viewModel(),
) {
    val state = viewModel.uiState

    Box(
        Modifier
            .fillMaxSize()
            .background(PixelBg)
            .statusBarsPadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            BrowseHeader(title = stringResource(R.string.nav_genres), onBack = onBack, testTag = "hdr_genres")

            when (state) {
                is GenresUiState.Loading -> PixelEmptyState(stringResource(R.string.loading_rom))
                is GenresUiState.Error -> PixelEmptyState(stringResource(R.string.game_over, arcadeMessage(state.message)))
                is GenresUiState.Content -> {
                    if (state.genres.isEmpty()) {
                        PixelEmptyState("NO GENRES FOUND")
                    } else {
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 96.dp),
                        ) {
                            items(state.genres, key = { it.value ?: it.hashCode() }) { genre ->
                                GenreRow(genre = genre, onClick = { onGenreClick(genre.value ?: "") })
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
private fun GenreRow(genre: Genre, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .padding(end = 12.dp)
                .background(PixelSurfaceAlt)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                text = "♪",
                style = MaterialTheme.typography.titleMedium,
                color = PixelTextDim,
            )
        }
        Text(
            text = genre.value ?: "UNKNOWN",
            style = MaterialTheme.typography.bodyLarge,
            color = PixelText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(R.string.albums_count, genre.albumCount ?: 0),
            style = MaterialTheme.typography.bodyMedium,
            color = PixelTextDim,
        )
    }
}

/* ---------------------------------- years --------------------------------- */

/** Decade rows — `getAlbumList2?type=byYear&from=..&to=..`. */
@Composable
fun YearsScreen(
    onBack: () -> Unit,
    onDecadeClick: (Int) -> Unit,
    onNowPlayingClick: () -> Unit,
) {
    val decades = (CURRENT_DECADE downTo EARLIEST_DECADE step 10).toList()

    Box(
        Modifier
            .fillMaxSize()
            .background(PixelBg)
            .statusBarsPadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            BrowseHeader(title = stringResource(R.string.nav_years), onBack = onBack, testTag = "hdr_years")

            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp),
            ) {
                items(decades, key = { "decade-$it" }) { decade ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onDecadeClick(decade) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${decade}s",
                            style = MaterialTheme.typography.bodyLarge,
                            color = PixelText,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "$decade—${decade + 9}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PixelTextDim,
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

private const val CURRENT_DECADE = 2020
private const val EARLIEST_DECADE = 1950

/* ------------------------- album grid (genre / year) ------------------------ */

sealed interface AlbumGridUiState {
    data object Loading : AlbumGridUiState
    data class Content(val albums: List<Album>) : AlbumGridUiState
    data class Error(val message: String) : AlbumGridUiState
}

class AlbumGridViewModel(app: Application) : AndroidViewModel(app) {

    private val settingsRepository = (app as PixelDromeApp).container.settingsRepository
    private var repository: SubsonicRepository? = null

    var uiState: AlbumGridUiState by mutableStateOf(AlbumGridUiState.Loading)
        private set

    fun loadByGenre(genre: String) = load { it.albumList("byGenre", genre = genre) }

    fun loadByDecade(decade: Int) = load { it.albumList("byYear", from = decade, to = decade + 9) }

    private fun load(fetch: suspend (SubsonicRepository) -> Result<List<Album>>) {
        if (uiState is AlbumGridUiState.Content) return
        uiState = AlbumGridUiState.Loading
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: run {
                uiState = AlbumGridUiState.Error("NOT CONNECTED")
                return@launch
            }
            val repo = repository ?: SubsonicRepository(settings).also { repository = it }
            fetch(repo)
                .onSuccess { uiState = AlbumGridUiState.Content(it) }
                .onFailure { uiState = AlbumGridUiState.Error(it.message ?: "LOAD FAILED") }
        }
    }

    fun coverArtUrl(album: Album): String = repository?.coverArtUrl(album.coverArt).orEmpty()
}

@Composable
fun AlbumGridScreen(
    title: String,
    genre: String? = null,
    decade: Int? = null,
    onBack: () -> Unit,
    onAlbumClick: (String) -> Unit,
    onNowPlayingClick: () -> Unit,
    viewModel: AlbumGridViewModel = viewModel(),
) {
    LaunchedEffect(title) {
        if (genre != null) viewModel.loadByGenre(genre)
        if (decade != null) viewModel.loadByDecade(decade)
    }
    val state = viewModel.uiState

    Box(
        Modifier
            .fillMaxSize()
            .background(PixelBg)
            .statusBarsPadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            BrowseHeader(title = title.uppercase(), onBack = onBack, testTag = "hdr_grid")

            when (state) {
                is AlbumGridUiState.Loading -> PixelEmptyState(stringResource(R.string.loading_rom))
                is AlbumGridUiState.Error -> PixelEmptyState(stringResource(R.string.game_over, arcadeMessage(state.message)))
                is AlbumGridUiState.Content -> {
                    if (state.albums.isEmpty()) {
                        PixelEmptyState("NO ALBUMS FOUND")
                    } else {
                        AlbumGrid(
                            albums = state.albums,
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
