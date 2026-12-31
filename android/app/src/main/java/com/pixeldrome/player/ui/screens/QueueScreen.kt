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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pixeldrome.player.R
import com.pixeldrome.player.ui.arcadeMessage
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pixeldrome.player.PixelDromeApp
import com.pixeldrome.player.data.SettingsRepository
import com.pixeldrome.player.data.subsonic.SubsonicRepository
import com.pixeldrome.player.playback.PlayerRepository
import com.pixeldrome.player.playback.QueueTrack
import com.pixeldrome.player.ui.components.PixelButton
import com.pixeldrome.player.ui.components.PixelEmptyState
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelLime
import com.pixeldrome.player.ui.theme.PixelMagenta
import com.pixeldrome.player.ui.theme.PixelOutline
import com.pixeldrome.player.ui.theme.PixelSurfaceAlt
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** UP NEXT — the playback queue: jump to, reorder, remove, clear, save. */
@Composable
fun QueueScreen(onBack: () -> Unit, viewModel: QueueViewModel = viewModel()) {
    val view by PlayerRepository.viewState.collectAsState()
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    if (confirmClear && view.queue.isNotEmpty()) {
        val clearLabel = stringResource(R.string.clear_queue)
        val description = stringResource(R.string.confirm_clear_queue_count, view.queue.size)
        val cancelLabel = stringResource(R.string.cancel_clear_queue)
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            shape = RectangleShape,
            title = { Text(clearLabel) },
            text = { Text(description) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        PlayerRepository.clearQueue()
                    },
                    modifier = Modifier.testTag("confirm_clear_queue"),
                ) {
                    Text(clearLabel, color = PixelMagenta)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(cancelLabel)
                }
            },
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(PixelBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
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
                text = stringResource(R.string.up_next),
                style = MaterialTheme.typography.headlineSmall,
                color = PixelAmber,
            )
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(48.dp))
        }

        if (view.queue.isEmpty()) {
            PixelEmptyState(stringResource(R.string.queue_empty))
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                itemsIndexed(view.queue) { index, track ->
                    QueueRow(
                        index = index,
                        track = track,
                        current = index == view.currentIndex,
                        onPlay = { PlayerRepository.playAt(index) },
                        onUp = { PlayerRepository.moveUp(index) },
                        onDown = { PlayerRepository.moveDown(index) },
                        onRemove = { PlayerRepository.removeAt(index) },
                    )
                }
                item {
                    Spacer(Modifier.height(16.dp))
                    Row(
                        Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        val queueLabel = stringResource(R.string.queue)
                        PixelButton(
                            text = stringResource(R.string.save_queue),
                            onClick = {
                                viewModel.saveQueue(
                                    view.queue.map { it.id },
                                    name = "$queueLabel " +
                                        java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.US)
                                            .format(java.util.Date()),
                                )
                            },
                            btnTag = "btn_save_queue",
                        )
                        TextButton(onClick = { confirmClear = true }) {
                            Text(stringResource(R.string.clear_queue), color = PixelMagenta)
                        }
                    }
                    viewModel.savedMessage?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = arcadeMessage(it),
                            style = MaterialTheme.typography.titleMedium,
                            color = PixelLime,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueRow(
    index: Int,
    track: QueueTrack,
    current: Boolean,
    onPlay: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (current) PixelSurfaceAlt else PixelBg)
            .clickable(onClick = onPlay)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (current) {
            Box(
                Modifier
                    .width(4.dp)
                    .height(32.dp)
                    .background(PixelAmber)
            )
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = if (current) stringResource(R.string.play) else "%02d".format(index + 1),
            style = MaterialTheme.typography.titleMedium,
            color = if (current) PixelLime else PixelTextDim,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(32.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (current) PixelLime else PixelText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = PixelTextDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        QueueAction("▲", "q_up_${track.id}", enabled = index > 0, onClick = onUp)
        QueueAction("▼", "q_dn_${track.id}", enabled = true, onClick = onDown)
        QueueAction("✕", "q_rm_${track.id}", enabled = true, color = PixelMagenta, onClick = onRemove)
    }
}

@Composable
private fun QueueAction(
    glyph: String,
    tag: String,
    enabled: Boolean,
    color: Color = PixelText,
    onClick: () -> Unit,
) {
    Text(
        text = glyph,
        style = MaterialTheme.typography.titleMedium,
        color = if (enabled) color else PixelOutline,
        modifier = Modifier
            .testTag(tag)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(8.dp),
    )
}

/* ------------------------------- save queue ------------------------------- */

sealed interface QueueSaveState {
    data object Idle : QueueSaveState
    data object Saved : QueueSaveState
}

class QueueViewModel(app: Application) : AndroidViewModel(app) {

    private val settingsRepository = (app as PixelDromeApp).container.settingsRepository

    var savedMessage: String? by mutableStateOf(null)
        private set

    /** Saves the current queue as a new playlist; the name is built in the UI
     *  layer so it follows the language under test (not the system locale). */
    fun saveQueue(ids: List<String>, name: String) {
        if (ids.isEmpty()) {
            savedMessage = "NOTHING TO SAVE"
            return
        }
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: return@launch
            val repo = SubsonicRepository(settings)
            repo.createPlaylist(name, ids)
                .onSuccess { savedMessage = "SAVED TO PLAYLISTS!" }
                .onFailure { savedMessage = "SAVE FAILED" }
        }
    }
}
