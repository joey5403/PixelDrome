package com.pixeldrome.player.ui.screens

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pixeldrome.player.R
import com.pixeldrome.player.data.SettingsRepository
import com.pixeldrome.player.data.subsonic.Child
import com.pixeldrome.player.data.subsonic.IndexEntry
import com.pixeldrome.player.data.subsonic.SubsonicRepository
import com.pixeldrome.player.playback.PlayerRepository
import com.pixeldrome.player.playback.UiSounds
import com.pixeldrome.player.playback.queueItems
import com.pixeldrome.player.ui.components.PixelButton
import com.pixeldrome.player.ui.components.PixelEmptyState
import com.pixeldrome.player.ui.components.NowPlayingBar
import com.pixeldrome.player.ui.components.RowQueueMenu
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelLime
import com.pixeldrome.player.ui.theme.PixelSurfaceAlt
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The folder tree (M16). What a "folder" is depends on the server: Navidrome
 * serves its ID3 tree (artist → album → songs), classic Subsonic/Airsonic
 * serve the real filesystem tree — the client just drills whatever
 * `getIndexes` / `getMusicDirectory` hand it.
 */

sealed interface FolderRootsUiState {
    data object Loading : FolderRootsUiState
    data class Error(val message: String) : FolderRootsUiState
    data class Content(val entries: List<IndexEntry>) : FolderRootsUiState
}

class FolderRootsViewModel(app: Application) : AndroidViewModel(app) {
    private val settingsRepository = (app as com.pixeldrome.player.PixelDromeApp)
        .container.settingsRepository
    private var repository: SubsonicRepository? = null

    var uiState: FolderRootsUiState by mutableStateOf(FolderRootsUiState.Loading)
        private set

    init {
        refresh()
    }

    fun refresh() {
        uiState = FolderRootsUiState.Loading
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: run {
                uiState = FolderRootsUiState.Error("NO SERVER")
                return@launch
            }
            val repo = repository ?: SubsonicRepository(settings).also { repository = it }
            repo.folderRoots()
                .onSuccess { uiState = FolderRootsUiState.Content(it) }
                .onFailure { uiState = FolderRootsUiState.Error(it.message ?: "LOAD FAILED") }
        }
    }
}

@Composable
fun FoldersScreen(
    onBack: () -> Unit,
    onOpenFolder: (String, String) -> Unit,
    onNowPlayingClick: () -> Unit,
    viewModel: FolderRootsViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
) {
    LaunchedEffect(Unit) { viewModel.refresh() }
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().background(PixelBg)) {
            BrowseHeader(
                title = stringResource(R.string.folders),
                onBack = onBack,
                testTag = "hdr_folders",
            )
            when (val state = viewModel.uiState) {
                FolderRootsUiState.Loading ->
                    PixelEmptyState(stringResource(R.string.loading))
                is FolderRootsUiState.Error ->
                    PixelEmptyState(stringResource(R.string.game_over, state.message))
                is FolderRootsUiState.Content -> {
                    if (state.entries.isEmpty()) {
                        PixelEmptyState(stringResource(R.string.folders_empty))
                    } else {
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
                        ) {
                            itemsIndexed(state.entries, key = { _, e -> e.id }) { _, entry ->
                                FolderRow(
                                    id = entry.id,
                                    name = entry.name ?: "UNTITLED",
                                    onClick = { onOpenFolder(entry.id, entry.name ?: "FOLDER") },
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

/* ------------------------------- detail ---------------------------------- */

data class FolderLine(
    val dir: IndexEntry? = null,
    val song: Child? = null,
)

sealed interface FolderUiState {
    data object Loading : FolderUiState
    data class Error(val message: String) : FolderUiState
    data class Content(val lines: List<FolderLine>) : FolderUiState
}

class FolderDetailViewModel(app: Application) : AndroidViewModel(app) {
    private val settingsRepository = (app as com.pixeldrome.player.PixelDromeApp)
        .container.settingsRepository
    private var repository: SubsonicRepository? = null

    var uiState: FolderUiState by mutableStateOf(FolderUiState.Loading)
        private set

    fun load(id: String) {
        uiState = FolderUiState.Loading
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: run {
                uiState = FolderUiState.Error("NO SERVER")
                return@launch
            }
            val repo = repository ?: SubsonicRepository(settings).also { repository = it }
            repo.directory(id)
                .onSuccess { dir ->
                    uiState = FolderUiState.Content(
                        dir.child.map { if (it.isDir == true) FolderLine(dir = it.toEntry()) else FolderLine(song = it) },
                    )
                }
                .onFailure { uiState = FolderUiState.Error(it.message ?: "LOAD FAILED") }
        }
    }

    private fun Child.toEntry() = IndexEntry(id = id, name = title, coverArt = coverArt)

    /** PLAY ALL / SHUF ALL — the whole subtree's songs, depth-first. */
    fun playFolder(context: android.content.Context, id: String, shuffled: Boolean) {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: return@launch
            val repo = repository ?: SubsonicRepository(settings).also { repository = it }
            repo.directorySongs(id).onSuccess { songs ->
                if (songs.isEmpty()) return@onSuccess
                val items = repo.queueItems(songs)
                UiSounds.play("blip")
                PlayerRepository.play(context.applicationContext, if (shuffled) items.shuffled() else items, 0)
                if (shuffled) PlayerRepository.setShuffle(true)
            }
        }
    }

    /** Folder-row queue moves (M15) — insert the subtree's songs, never replace. */
    fun insertFolder(context: android.content.Context, id: String, next: Boolean) {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: return@launch
            val repo = repository ?: SubsonicRepository(settings).also { repository = it }
            repo.directorySongs(id).onSuccess { songs ->
                if (songs.isEmpty()) return@onSuccess
                val items = repo.queueItems(songs)
                UiSounds.play("blip")
                if (next) PlayerRepository.playNext(context.applicationContext, items)
                else PlayerRepository.addToQueue(context.applicationContext, items)
            }
        }
    }

    /** Play the listing from a song index (server rows only). */
    fun playFrom(context: android.content.Context, songs: List<Child>, index: Int) {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: return@launch
            val repo = repository ?: SubsonicRepository(settings).also { repository = it }
            UiSounds.play("blip")
            PlayerRepository.play(context.applicationContext, repo.queueItems(songs), index)
        }
    }

    /** Song-row queue moves (M15). */
    fun insertSong(context: android.content.Context, song: Child, next: Boolean) {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: return@launch
            val repo = repository ?: SubsonicRepository(settings).also { repository = it }
            UiSounds.play("blip")
            val items = repo.queueItems(listOf(song))
            if (next) PlayerRepository.playNext(context.applicationContext, items)
            else PlayerRepository.addToQueue(context.applicationContext, items)
        }
    }

    fun coverArtUrl(id: String?): String? = repository?.coverArtUrl(id)
}

@Composable
fun FolderDetailScreen(
    folderId: String,
    folderName: String,
    onBack: () -> Unit,
    onOpenFolder: (String, String) -> Unit,
    onNowPlayingClick: () -> Unit,
    viewModel: FolderDetailViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
) {
    val context = LocalContext.current
    LaunchedEffect(folderId) { viewModel.load(folderId) }
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().background(PixelBg)) {
            BrowseHeader(title = folderName, onBack = onBack, testTag = "hdr_folder")
            Row(
                Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
            ) {
                PixelButton(
                    text = stringResource(R.string.play_all),
                    onClick = { viewModel.playFolder(context, folderId, shuffled = false) },
                )
                PixelButton(
                    text = stringResource(R.string.shuf),
                    onClick = { viewModel.playFolder(context, folderId, shuffled = true) },
                )
            }
            Spacer(Modifier.height(8.dp))
            when (val state = viewModel.uiState) {
                FolderUiState.Loading -> PixelEmptyState(stringResource(R.string.loading))
                is FolderUiState.Error -> PixelEmptyState(stringResource(R.string.game_over, state.message))
                is FolderUiState.Content -> {
                    if (state.lines.isEmpty()) {
                        PixelEmptyState(stringResource(R.string.folders_empty))
                    } else {
                        val songs = state.lines.mapNotNull { it.song }
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
                        ) {
                            itemsIndexed(state.lines, key = { i, l -> l.dir?.id ?: l.song?.id ?: "$i" }) { _, line ->
                                val dir = line.dir
                                val song = line.song
                                if (dir != null) {
                                    FolderRow(
                                        id = dir.id,
                                        name = dir.name ?: "UNTITLED",
                                        onClick = { onOpenFolder(dir.id, dir.name ?: "FOLDER") },
                                        onPlayNext = { viewModel.insertFolder(context, dir.id, next = true) },
                                        onAddToQueue = { viewModel.insertFolder(context, dir.id, next = false) },
                                    )
                                } else if (song != null) {
                                    FolderSongRow(
                                        song = song,
                                        onClick = { viewModel.playFrom(context, songs, songs.indexOf(song)) },
                                        onPlayNext = { viewModel.insertSong(context, song, next = true) },
                                        onAddToQueue = { viewModel.insertSong(context, song, next = false) },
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

/* --------------------------------- rows ---------------------------------- */

/** Directory row: ▸ + name + the queue menu (the subtree's songs, M15 style). */
@Composable
private fun FolderRow(
    id: String,
    name: String,
    onClick: () -> Unit,
    onPlayNext: (() -> Unit)? = null,
    onAddToQueue: (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(PixelBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "▸", // drill indicator — ASCII-ish glyph set (docs/DESIGN.md)
            style = MaterialTheme.typography.titleMedium,
            color = PixelAmber,
        )
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            color = PixelText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        )
        if (onPlayNext != null && onAddToQueue != null) {
            RowQueueMenu(
                trackId = id,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
            )
        }
    }
}

/** Song row inside a directory — play on tap, queue moves in the menu. */
@Composable
private fun FolderSongRow(
    song: Child,
    onClick: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(PixelBg)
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
        RowQueueMenu(
            trackId = song.id,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
        )
    }
}
