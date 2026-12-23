package com.pixeldrome.player.ui.screens

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.pixeldrome.player.PixelDromeApp
import com.pixeldrome.player.data.subsonic.Album
import com.pixeldrome.player.data.subsonic.SubsonicRepository
import com.pixeldrome.player.ui.components.NowPlayingBar
import com.pixeldrome.player.ui.components.PixelButton
import com.pixeldrome.player.ui.components.PixelEmptyState
import com.pixeldrome.player.ui.components.PixelTab
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelAmberDark
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelCyan
import com.pixeldrome.player.ui.theme.PixelOutline
import com.pixeldrome.player.ui.theme.PixelSurface
import com.pixeldrome.player.ui.theme.PixelSurfaceAlt
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Library view types mapped to Subsonic AlbumListType values. */
data class LibraryTab(val label: String, val type: String)

private val libraryTabs = listOf(
    LibraryTab("RECENT", "recent"),
    LibraryTab("NEWEST", "newest"),
    LibraryTab("A–Z", "alphabeticalByName"),
    LibraryTab("HOT", "frequent"),
    LibraryTab("RANDOM", "random"),
    LibraryTab("STARRED", "starred"),
)

sealed interface LibraryUiState {
    data object Loading : LibraryUiState
    data class Content(val albums: List<Album>) : LibraryUiState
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
            repo.albumList(selectedTab.type)
                .onSuccess { albums -> uiState = LibraryUiState.Content(albums) }
                .onFailure {
                    uiState = LibraryUiState.Error(it.message ?: "CONNECTION FAILED")
                }
        }
    }

    fun coverArtUrl(album: Album): String =
        repository?.coverArtUrl(album.coverArt).orEmpty()
}

@Composable
fun LibraryScreen(
    onAlbumClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    onNowPlayingClick: () -> Unit,
    viewModel: LibraryViewModel = viewModel(),
) {
    val state = viewModel.uiState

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
                    text = "SEARCH",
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
                        text = tab.label,
                        selected = tab == viewModel.selectedTab,
                        onClick = { viewModel.selectTab(tab) },
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            when (state) {
                is LibraryUiState.Loading -> Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "LOADING ROM...",
                        style = MaterialTheme.typography.titleMedium,
                        color = PixelTextDim,
                    )
                }

                is LibraryUiState.Error -> Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    PixelEmptyState("GAME OVER — ${state.message}")
                    Spacer(Modifier.height(8.dp))
                    PixelButton(text = "PRESS START TO RETRY", onClick = viewModel::refresh)
                }

                is LibraryUiState.Content -> {
                    if (state.albums.isEmpty()) {
                        PixelEmptyState("NO ALBUMS FOUND — INSERT MUSIC")
                    } else {
                        AlbumGrid(
                            albums = state.albums,
                            coverArtUrl = { album ->
                                viewModel.coverArtUrl(album)
                            },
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

@Composable
private fun AlbumGrid(
    albums: List<Album>,
    coverArtUrl: (Album) -> String,
    onAlbumClick: (String) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(albums, key = { it.id }) { album ->
            AlbumCard(album = album, coverUrl = coverArtUrl(album), onClick = { onAlbumClick(album.id) })
        }
    }
}

/** Pixel album card: hard border, offset shadow, cover well. */
@Composable
private fun AlbumCard(album: Album, coverUrl: String, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick)) {
        Box(Modifier.padding(end = 4.dp, bottom = 4.dp)) {
            // sprite shadow block
            Box(
                Modifier
                    .matchParentSize()
                    .offset(x = 4.dp, y = 4.dp)
                    .background(PixelAmberDark)
            )
            Box(
                Modifier
                    .aspectRatio(1f)
                    .background(PixelSurfaceAlt)
                    .border(2.dp, PixelOutline)
            ) {
                AsyncImage(
                    model = coverUrl,
                    contentDescription = album.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = album.name ?: "UNTITLED",
            style = MaterialTheme.typography.bodyLarge,
            color = PixelText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = album.artist ?: "UNKNOWN ARTIST",
            style = MaterialTheme.typography.bodyMedium,
            color = PixelTextDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
