package com.pixeldrome.player.ui.screens

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pixeldrome.player.R
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pixeldrome.player.data.offline.OfflineStore
import com.pixeldrome.player.data.offline.OfflineTrack
import com.pixeldrome.player.playback.PlayerRepository
import com.pixeldrome.player.playback.QueueItem
import com.pixeldrome.player.ui.components.NowPlayingBar
import com.pixeldrome.player.ui.components.PixelButton
import com.pixeldrome.player.ui.components.PixelEmptyState
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelLime
import com.pixeldrome.player.ui.theme.PixelSurfaceAlt
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim
import kotlinx.coroutines.launch

class OfflineViewModel(app: Application) : AndroidViewModel(app) {

    val tracks = OfflineStore.tracks

    fun play(index: Int) {
        val list = tracks.value
        if (list.isEmpty()) return
        val items = list.map { it.toQueueItem() }
        viewModelScope.launch {
            PlayerRepository.play(getApplication(), items, index.coerceIn(items.indices))
        }
    }

    /** Queue inserts (M15) — the row's 3-dot menu. Never replaces the queue. */
    fun playNext(track: OfflineTrack) = insert(track, next = true)

    fun addToQueue(track: OfflineTrack) = insert(track, next = false)

    private fun insert(track: OfflineTrack, next: Boolean) {
        val item = track.toQueueItem()
        if (next) PlayerRepository.playNext(getApplication(), listOf(item))
        else PlayerRepository.addToQueue(getApplication(), listOf(item))
    }

    private fun OfflineTrack.toQueueItem() = QueueItem(
        id = id,
        title = title,
        artist = artist,
        album = album,
        artUrl = "",
        streamUrl = OfflineStore.localUri(id).orEmpty(),
        replayGain = replayGain, // offline copies carry their gains (§5)
    )
}

/** Everything stored on-device — plays with or without the server. */
@Composable
fun OfflineScreen(
    onBack: () -> Unit,
    onOpenLibrary: () -> Unit,
    onNowPlayingClick: () -> Unit,
    viewModel: OfflineViewModel = viewModel(),
) {
    val tracks by viewModel.tracks.collectAsState()
    val playingId by PlayerRepository.currentTrackId.collectAsState()

    Box(
        Modifier
            .fillMaxSize()
            .background(PixelBg)
            .statusBarsPadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            BrowseHeader(title = stringResource(R.string.nav_offline), onBack = onBack, testTag = "hdr_offline")

            if (tracks.isEmpty()) {
                PixelEmptyState(stringResource(R.string.nothing_offline))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    PixelButton(text = stringResource(R.string.offline_open_library), onClick = onOpenLibrary)
                }
            } else {
                Row(Modifier.padding(horizontal = 16.dp)) {
                    PixelButton(
                        text = stringResource(R.string.play_all),
                        onClick = { viewModel.play(0) },
                        btnTag = "btn_play_all_offline",
                    )
                }
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
                ) {
                    itemsIndexed(tracks) { index, track ->
                        OfflineRow(
                            track = track,
                            playing = track.id == playingId,
                            onClick = { viewModel.play(index) },
                            onPlayNext = { viewModel.playNext(track) },
                            onAddToQueue = { viewModel.addToQueue(track) },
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
private fun OfflineRow(
    track: OfflineTrack,
    playing: Boolean,
    onClick: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (playing) PixelSurfaceAlt else PixelBg)
            .testTag("offline_row_${track.id}")
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "↓",
            style = MaterialTheme.typography.titleMedium,
            color = PixelAmber,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (playing) PixelLime else PixelText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${track.artist} · ${track.album}",
                style = MaterialTheme.typography.bodyMedium,
                color = PixelTextDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        com.pixeldrome.player.ui.components.RowQueueMenu(trackId = track.id, 
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
        )
    }
}
