package com.pixeldrome.player.ui.screens

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.pixeldrome.player.data.Appearance
import com.pixeldrome.player.data.ServerProfile
import com.pixeldrome.player.data.ServerSettings
import com.pixeldrome.player.data.subsonic.SubsonicRepository
import com.pixeldrome.player.playback.PlayerRepository
import com.pixeldrome.player.ui.components.NowPlayingBar
import com.pixeldrome.player.ui.components.PixelButton
import com.pixeldrome.player.ui.components.PixelEmptyState
import com.pixeldrome.player.ui.components.PixelSectionHeader
import com.pixeldrome.player.ui.components.PixelTab
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelLime
import com.pixeldrome.player.ui.theme.PixelMagenta
import com.pixeldrome.player.ui.theme.PixelOutline
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface SettingsUiState {
    data object Loading : SettingsUiState
    data class Content(
        val settings: ServerSettings,
        val pingText: String? = null,
        val pinging: Boolean = false,
    ) : SettingsUiState

    data class Error(val message: String) : SettingsUiState
}

class SettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val settingsRepository = (app as PixelDromeApp).container.settingsRepository

    var uiState: SettingsUiState by mutableStateOf(SettingsUiState.Loading)
        private set
    var appearance: Appearance by mutableStateOf(Appearance())
        private set
    var profiles: List<ServerProfile> by mutableStateOf(emptyList())
        private set

    init {
        load()
        viewModelScope.launch {
            settingsRepository.appearance.collect { appearance = it }
        }
        viewModelScope.launch {
            settingsRepository.profiles.collect { profiles = it }
        }
    }

    fun useProfile(id: String, onSwitched: () -> Unit) {
        viewModelScope.launch {
            settingsRepository.activateProfile(id)
            load()
            onSwitched()
        }
    }

    fun deleteProfile(id: String) {
        viewModelScope.launch { settingsRepository.deleteProfile(id) }
    }

    fun toggleScanlines() {
        val next = !appearance.scanlines
        appearance = appearance.copy(scanlines = next) // optimistic
        viewModelScope.launch { settingsRepository.updateAppearance(scanlines = next) }
    }

    fun toggleSounds() {
        val next = !appearance.sounds
        appearance = appearance.copy(sounds = next) // optimistic
        com.pixeldrome.player.playback.UiSounds.enabled = next
        viewModelScope.launch { settingsRepository.updateAppearance(sounds = next) }
    }

    fun load() {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            uiState = if (settings == null) {
                SettingsUiState.Error("NOT CONNECTED")
            } else {
                SettingsUiState.Content(settings)
            }
        }
    }

    fun setBitrate(kbps: Int) {
        viewModelScope.launch {
            settingsRepository.updateMaxBitrate(kbps)
            load()
        }
    }

    fun testPing() {
        val current = (uiState as? SettingsUiState.Content)?.settings ?: return
        uiState = SettingsUiState.Content(current, pingText = "PINGING...", pinging = true)
        viewModelScope.launch {
            val start = System.currentTimeMillis()
            SubsonicRepository(current).ping()
                .onSuccess {
                    uiState = SettingsUiState.Content(
                        current,
                        pingText = "PING: ${System.currentTimeMillis() - start} MS",
                    )
                }
                .onFailure {
                    uiState = SettingsUiState.Content(current, pingText = "PING FAILED")
                }
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            PlayerRepository.disconnect()
            (getApplication() as PixelDromeApp).container.scrobbler.reset()
            settingsRepository.clear()
            onDone()
        }
    }
}

private val bitrateOptions = listOf(
    0 to "AUTO",
    96 to "96K",
    128 to "128K",
    192 to "192K",
    320 to "320K",
)

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onSwitch: () -> Unit,
    onNowPlayingClick: () -> Unit,
    viewModel: SettingsViewModel = viewModel(),
) {
    val state = viewModel.uiState

    Box(
        Modifier
            .fillMaxSize()
            .background(PixelBg)
            .statusBarsPadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            BrowseHeader(title = "SETTINGS", onBack = onBack, testTag = "hdr_settings")

            when (state) {
                is SettingsUiState.Loading -> PixelEmptyState("LOADING ROM...")
                is SettingsUiState.Error -> PixelEmptyState("GAME OVER — ${state.message}")
                is SettingsUiState.Content -> Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                ) {
                    PixelSectionHeader("SERVER")
                    SettingsRow("URL", state.settings.baseUrl)
                    SettingsRow("USER", state.settings.username)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        PixelButton(
                            text = "TEST PING",
                            onClick = viewModel::testPing,
                            modifier = Modifier.testTag("btn_ping"),
                        )
                        Text(
                            text = state.pingText ?: "—",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (state.pingText == null) PixelTextDim else PixelLime,
                            modifier = Modifier.testTag("ping_result"),
                        )
                    }

                    if (viewModel.profiles.size > 1) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "SAVED SERVERS",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PixelTextDim,
                        )
                        Spacer(Modifier.height(4.dp))
                        viewModel.profiles.forEach { profile ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (profile.name == "${state.settings.username}@" +
                                        (runCatching { java.net.URI(state.settings.baseUrl).host }.getOrNull()
                                            ?: state.settings.baseUrl)
                                    ) PixelLime else PixelText,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                PixelTab(
                                    text = "USE",
                                    selected = false,
                                    testTag = "use_${profile.username}",
                                    onClick = { viewModel.useProfile(profile.id, onSwitch) },
                                )
                                Spacer(Modifier.width(8.dp))
                                PixelTab(
                                    text = "✕",
                                    selected = false,
                                    testTag = "del_${profile.username}",
                                    onClick = { viewModel.deleteProfile(profile.id) },
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    PixelSectionHeader("PLAYBACK")
                    Text(
                        text = "STREAM BITRATE CAP",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PixelTextDim,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        bitrateOptions.forEach { (kbps, label) ->
                            PixelTab(
                                text = label,
                                selected = state.settings.maxBitRate == kbps,
                                testTag = "br_$kbps",
                                onClick = { viewModel.setBitrate(kbps) },
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    PixelSectionHeader("APPEARANCE")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PixelTab(
                            text = "SCANLINES: ${if (viewModel.appearance.scanlines) "ON" else "OFF"}",
                            selected = viewModel.appearance.scanlines,
                            testTag = "tgl_scanlines",
                            onClick = viewModel::toggleScanlines,
                        )
                        PixelTab(
                            text = "SOUNDS: ${if (viewModel.appearance.sounds) "ON" else "OFF"}",
                            selected = viewModel.appearance.sounds,
                            testTag = "tgl_sounds",
                            onClick = viewModel::toggleSounds,
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    PixelSectionHeader("ACCOUNT")
                    PixelButton(
                        text = "LOGOUT",
                        color = PixelMagenta,
                        shadowColor = PixelOutline,
                        textColor = PixelBg,
                        onClick = { viewModel.logout(onLogout) },
                        modifier = Modifier.testTag("btn_logout"),
                    )
                    Spacer(Modifier.height(24.dp))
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
private fun SettingsRow(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = PixelTextDim,
            modifier = Modifier.width(64.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = PixelText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
