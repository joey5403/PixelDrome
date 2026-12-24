package com.pixeldrome.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.pixeldrome.player.playback.PlayerRepository
import com.pixeldrome.player.playback.RepeatMode
import com.pixeldrome.player.playback.SleepTimer
import com.pixeldrome.player.PixelDromeApp
import com.pixeldrome.player.data.subsonic.SubsonicRepository
import com.pixeldrome.player.ui.components.PixelButton
import com.pixeldrome.player.ui.components.PixelProgress
import com.pixeldrome.player.ui.components.PixelTab
import com.pixeldrome.player.ui.components.PixelVisualizer
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelAmberDark
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelCyan
import com.pixeldrome.player.ui.theme.PixelLime
import com.pixeldrome.player.ui.theme.PixelOutline
import com.pixeldrome.player.ui.theme.PixelSurface
import com.pixeldrome.player.ui.theme.PixelSurfaceAlt
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim
import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun NowPlayingScreen(onBack: () -> Unit, onQueueClick: () -> Unit) {
    val context = LocalContext.current
    val state by PlayerRepository.state.collectAsState()
    val sleepMinutes by SleepTimer.minutes.collectAsState()
    val lyricsViewModel: LyricsViewModel = viewModel()
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) com.pixeldrome.player.playback.Spectrum.onPermissionGranted() }

    LaunchedEffect(Unit) {
        PlayerRepository.connect(context.applicationContext)
        // The visualizer needs RECORD_AUDIO for on-device FFT; ask politely.
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(PixelBg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // --- Header ---
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "← BACK",
                style = MaterialTheme.typography.labelLarge,
                color = PixelTextDim,
                modifier = Modifier
                    .clickable(onClick = onBack)
                    .padding(vertical = 8.dp),
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (state.isPlaying) "▶ NOW PLAYING" else "❚❚ PAUSED",
                style = MaterialTheme.typography.titleMedium,
                color = if (state.isPlaying) PixelLime else PixelTextDim,
            )
        }

        Spacer(Modifier.height(16.dp))

        // --- Cover art (hard border + offset shadow, capped so the controls fit) ---
        Box(Modifier.padding(end = 8.dp, bottom = 8.dp)) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset(x = 8.dp, y = 8.dp)
                    .background(PixelAmberDark)
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .aspectRatio(1f, matchHeightConstraintsFirst = true)
                    .background(PixelSurfaceAlt)
                    .border(2.dp, PixelOutline)
            ) {
                AsyncImage(
                    model = state.artUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // --- Title / artist ---
        Text(
            text = state.title.ifEmpty { "NO TRACK LOADED" },
            style = MaterialTheme.typography.headlineSmall,
            color = PixelText,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = listOf(state.artist, state.album)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
                .ifEmpty { "INSERT COIN" },
            style = MaterialTheme.typography.bodyLarge,
            color = PixelTextDim,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(16.dp))

        // --- Visualizer ---
        PixelVisualizer(
            active = state.isPlaying,
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp),
        )

        Spacer(Modifier.height(16.dp))

        // --- Timer ---
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = formatMillis(state.positionMs),
                style = MaterialTheme.typography.displaySmall,
                color = PixelAmber,
            )
            Text(
                text = "-" + formatMillis((state.durationMs - state.positionMs).coerceAtLeast(0)),
                style = MaterialTheme.typography.displaySmall,
                color = PixelTextDim,
            )
        }

        Spacer(Modifier.height(8.dp))

        // --- Progress ---
        PixelProgress(
            progress = if (state.durationMs > 0) state.positionMs.toFloat() / state.durationMs else 0f,
            onSeek = PlayerRepository::seekTo,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(24.dp))

        // --- Transport ---
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PixelButton(text = "◀◀", onClick = PlayerRepository::previous)
            PixelButton(
                text = if (state.isPlaying) "❚❚" else "▶",
                color = if (state.isPlaying) PixelCyan else PixelAmber,
                shadowColor = PixelAmberDark,
                onClick = PlayerRepository::togglePlayPause,
            )
            PixelButton(text = "▶▶", onClick = PlayerRepository::next)
        }

        Spacer(Modifier.height(16.dp))

        // --- Mode toggles: shuffle / repeat / sleep / lyrics / queue ---
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            PixelTab(
                text = "SHUF",
                selected = state.shuffle,
                testTag = "btn_shuffle",
                onClick = PlayerRepository::toggleShuffle,
            )
            PixelTab(
                text = if (state.repeatMode == RepeatMode.ONE) "RPT1" else "RPT",
                selected = state.repeatMode != RepeatMode.OFF,
                testTag = "btn_repeat",
                onClick = PlayerRepository::cycleRepeatMode,
            )
            PixelTab(
                text = if (sleepMinutes != null) "Zz $sleepMinutes" else "Zz",
                selected = sleepMinutes != null,
                testTag = "btn_sleep",
                onClick = SleepTimer::cycle,
            )
            PixelTab(
                text = "LYRICS",
                selected = false,
                testTag = "btn_lyrics",
                onClick = { lyricsViewModel.open(state.artist, state.title) },
            )
            PixelTab(
                text = "QUEUE",
                selected = false,
                testTag = "btn_queue",
                onClick = onQueueClick,
            )
        }

        if (lyricsViewModel.showDialog) {
            LyricsDialog(
                title = state.title,
                text = lyricsViewModel.lyricsText,
                loading = lyricsViewModel.loading,
                onDismiss = { lyricsViewModel.showDialog = false },
            )
        }

        Spacer(Modifier.height(24.dp))
        Text(
            text = "PIXELDROME — MUSIC, ONE PIXEL AT A TIME.",
            style = MaterialTheme.typography.bodyMedium,
            color = PixelOutline,
            textAlign = TextAlign.Center,
        )
    }
}

private fun formatMillis(ms: Long): String {
    val total = (ms / 1000).toInt().coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}

/* --------------------------------- lyrics --------------------------------- */

class LyricsViewModel(app: Application) : AndroidViewModel(app) {

    private val settingsRepository = (app as PixelDromeApp).container.settingsRepository

    var showDialog: Boolean by mutableStateOf(false)
    var lyricsText: String? by mutableStateOf(null)
        private set
    var loading: Boolean by mutableStateOf(false)
        private set

    fun open(artist: String, title: String) {
        showDialog = true
        lyricsText = null
        loading = true
        viewModelScope.launch {
            val settings = settingsRepository.settings.first() ?: run {
                lyricsText = "NOT CONNECTED"
                loading = false
                return@launch
            }
            SubsonicRepository(settings).lyrics(artist, title)
                .onSuccess { lyricsText = it }
                .onFailure { lyricsText = "NO LYRICS FOUND" }
            loading = false
        }
    }
}

@Composable
private fun LyricsDialog(
    title: String,
    text: String?,
    loading: Boolean,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .height(420.dp)
                .background(PixelSurface)
                .border(2.dp, PixelOutline)
                .padding(24.dp),
        ) {
            Text(
                text = "LYRICS — ${(title.ifEmpty { "???" }).uppercase()}",
                style = MaterialTheme.typography.titleMedium,
                color = PixelAmber,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(16.dp))
            when {
                loading -> Text(
                    text = "LOADING...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PixelTextDim,
                )
                else -> Text(
                    text = text ?: "NO LYRICS FOUND",
                    style = MaterialTheme.typography.bodyLarge,
                    color = PixelText,
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                )
            }
            Spacer(Modifier.height(16.dp))
            PixelButton(text = "CLOSE", onClick = onDismiss, modifier = Modifier.testTag("btn_close_lyrics"))
        }
    }
}
