package com.pixeldrome.player.ui.screens

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import com.pixeldrome.player.data.subsonic.SubsonicRepository
import com.pixeldrome.player.ui.components.AlbumGrid
import com.pixeldrome.player.ui.components.NowPlayingBar
import com.pixeldrome.player.ui.components.PixelButton
import com.pixeldrome.player.ui.components.PixelEmptyState
import com.pixeldrome.player.ui.components.PixelTab
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelCyan
import com.pixeldrome.player.ui.theme.PixelSurface
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Library view types mapped to Subsonic AlbumListType values. */
data class LibraryTab(val labelRes: Int, val type: String)

private val libraryTabs = listOf(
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
    onArtistsClick: () -> Unit,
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
