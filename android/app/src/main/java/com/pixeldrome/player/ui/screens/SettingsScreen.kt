package com.pixeldrome.player.ui.screens

import android.app.Application
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pixeldrome.player.R
import com.pixeldrome.player.ui.arcadeMessage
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
import com.pixeldrome.player.data.local.LocalMusicRepository
import com.pixeldrome.player.data.subsonic.SubsonicRepository
import com.pixeldrome.player.playback.PlaybackCache
import com.pixeldrome.player.playback.PlayerRepository
import com.pixeldrome.player.ui.components.PixelButton
import com.pixeldrome.player.ui.components.PixelEmptyState
import com.pixeldrome.player.ui.components.PixelSectionHeader
import com.pixeldrome.player.ui.components.PixelTab
import com.pixeldrome.player.ui.theme.PixelTheme
import com.pixeldrome.player.ui.theme.PixelSurface
import com.pixeldrome.player.ui.theme.monetPixelColors
import com.pixeldrome.player.ui.theme.presetColors
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelLime
import com.pixeldrome.player.ui.theme.PixelMagenta
import com.pixeldrome.player.ui.theme.PixelOutline
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    private val localMusic = (app as PixelDromeApp).container.localMusic

    var uiState: SettingsUiState by mutableStateOf(SettingsUiState.Loading)
        private set
    var appearance: Appearance by mutableStateOf(Appearance())
        private set
    var profiles: List<ServerProfile> by mutableStateOf(emptyList())
        private set
    var cacheUsedBytes by mutableStateOf(0L)
        private set
    var cacheMaxMb by mutableStateOf(512)
        private set
    /** Media folders for the library picker (M10) — empty without permission. */
    var folders: List<LocalMusicRepository.LibraryFolder> by mutableStateOf(emptyList())
        private set
    var localRoots by mutableStateOf<Set<String>>(emptySet())
        private set
    var localPermission by mutableStateOf(false)
        private set

    init {
        load()
        viewModelScope.launch {
            cacheUsedBytes = withContext(Dispatchers.IO) { PlaybackCache.usedBytes }
        }
        viewModelScope.launch {
            settingsRepository.cacheMaxMb.collect { cacheMaxMb = it }
        }
        viewModelScope.launch {
            settingsRepository.appearance.collect { appearance = it }
        }
        viewModelScope.launch {
            settingsRepository.profiles.collect { profiles = it }
        }
        viewModelScope.launch {
            settingsRepository.localRoots.collect { localRoots = it }
        }
        viewModelScope.launch {
            localPermission = localMusic.hasPermission()
            if (localPermission) {
                folders = withContext(Dispatchers.IO) { localMusic.folders() }
            }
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

    /** Included folders — empty selection means every folder (the default).
     *  Nested picks are covered by their ancestors (M16: roots are a set of
     *  subtrees, matched at any depth). */
    fun isIncluded(path: String): Boolean =
        localRoots.isEmpty() || localRoots.any { it == path || path.startsWith("$it/") }

    /** Expanded folders in the picker's drill-down (M16). */
    var expandedPaths: Set<String> by mutableStateOf(emptySet())

    fun toggleExpand(path: String) {
        expandedPaths = if (path in expandedPaths) expandedPaths - path else expandedPaths + path
    }

    /** The picker tree flattened to what's visible — folder → depth (M16). */
    fun visibleFolders(): List<Pair<LocalMusicRepository.LibraryFolder, Int>> {
        val out = mutableListOf<Pair<LocalMusicRepository.LibraryFolder, Int>>()
        fun walk(nodes: List<LocalMusicRepository.LibraryFolder>, depth: Int) {
            for (node in nodes) {
                out.add(node to depth)
                if (node.path in expandedPaths) walk(node.children, depth + 1)
            }
        }
        walk(folders, 0)
        return out
    }

    private fun childrenOf(path: String): List<String> {
        fun find(nodes: List<LocalMusicRepository.LibraryFolder>): List<LocalMusicRepository.LibraryFolder> =
            nodes.firstOrNull { it.path == path }?.children ?: nodes.flatMap { find(it.children) }
        return find(folders).map { it.path }
    }

    fun toggleFolder(path: String) {
        val all = folders.map { it.path }.toSet() // top-level — "all picked" == default
        val current = localRoots.ifEmpty { all }
        val covered = current.any { it == path || path.startsWith("$it/") }
        val next = if (covered) {
            // unchecking a covered folder splits its covering roots (M16)
            LocalMusicRepository.excludeFrom(current, path, ::childrenOf)
        } else {
            current + path
        }
        if (next.isEmpty()) return // the cabinet keeps at least one folder
        val store = if (all.all { it in next }) emptySet() else next // "all picked" == default
        localRoots = store // optimistic
        viewModelScope.launch { settingsRepository.setLocalRoots(store) }
    }

    fun toggleScanlines() {
        val next = !appearance.scanlines
        appearance = appearance.copy(scanlines = next) // optimistic
        viewModelScope.launch { settingsRepository.updateAppearance(scanlines = next) }
    }

    fun toggleLanguage() {
        val next = when (appearance.language) {
            "" -> "en"
            "en" -> "zh"
            else -> ""
        }
        appearance = appearance.copy(language = next) // optimistic
        viewModelScope.launch { settingsRepository.updateAppearance(language = next) }
    }

    fun selectTheme(theme: PixelTheme) {
        viewModelScope.launch { settingsRepository.updateAppearance(theme = theme) }
    }

    fun toggleReplayGain() {
        val next = when (appearance.replayGain) {
            "" -> "track"
            "track" -> "album"
            else -> ""
        }
        appearance = appearance.copy(replayGain = next) // optimistic
        viewModelScope.launch { settingsRepository.updateAppearance(replayGain = next) }
    }

    fun toggleSounds() {
        val next = !appearance.sounds
        appearance = appearance.copy(sounds = next) // optimistic
        com.pixeldrome.player.playback.UiSounds.enabled = next
        viewModelScope.launch { settingsRepository.updateAppearance(sounds = next) }
    }

    fun clearCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { PlaybackCache.clear() }
            cacheUsedBytes = 0L
        }
    }

    fun updateCacheMaxMb(mb: Int) {
        cacheMaxMb = mb // optimistic
        viewModelScope.launch { settingsRepository.updateCacheMaxMb(mb) }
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
    0 to R.string.br_auto,
    96 to R.string.br_96,
    128 to R.string.br_128,
    192 to R.string.br_192,
    320 to R.string.br_320,
)

private val cacheOptions = listOf(
    512 to "512M",
    1024 to "1G",
    2048 to "2G",
    4096 to "4G",
)

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onSwitch: () -> Unit,
    viewModel: SettingsViewModel = viewModel(),
) {
    val state = viewModel.uiState

    Box(
        Modifier
            .fillMaxSize()
            .background(PixelBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            BrowseHeader(title = stringResource(R.string.nav_settings), onBack = onBack, testTag = "hdr_settings")

            val ui = state
            val pingText: String = (ui as? SettingsUiState.Content)?.pingText ?: "—"
            when (ui) {
                is SettingsUiState.Loading -> PixelEmptyState(stringResource(R.string.loading_rom))
                is SettingsUiState.Error -> PixelEmptyState(stringResource(R.string.game_over, arcadeMessage(ui.message)))
                is SettingsUiState.Content -> Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                ) {
                    PixelSectionHeader(stringResource(R.string.theme_heading))
                    ThemePicker(viewModel.appearance.theme, viewModel::selectTheme)
                    Spacer(Modifier.height(16.dp))
                    PixelSectionHeader(stringResource(R.string.appearance_hdr))
                    AppearanceOption(
                        stringResource(R.string.scanlines, stringResource(if (viewModel.appearance.scanlines) R.string.on else R.string.off)),
                        viewModel.appearance.scanlines, "tgl_scanlines", viewModel::toggleScanlines,
                    )
                    AppearanceOption(
                        stringResource(R.string.sounds, stringResource(if (viewModel.appearance.sounds) R.string.on else R.string.off)),
                        viewModel.appearance.sounds, "tgl_sounds", viewModel::toggleSounds,
                    )
                    AppearanceOption(
                        stringResource(when (viewModel.appearance.language) {
                            "en" -> R.string.language_english
                            "zh" -> R.string.language_chinese
                            else -> R.string.language_system
                        }),
                        viewModel.appearance.language.isNotEmpty(), "tgl_lang", viewModel::toggleLanguage,
                    )
                    Spacer(Modifier.height(16.dp))
                    PixelSectionHeader(stringResource(R.string.server_hdr))
                    SettingsRow(stringResource(R.string.url_label), ui.settings.baseUrl)
                    SettingsRow(stringResource(R.string.user_label), ui.settings.username)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        PixelButton(
                            text = stringResource(R.string.test_ping),
                            onClick = viewModel::testPing,
                            btnTag = "btn_ping",
                        )
                        val pingLocalized = arcadeMessage(pingText)
                        Text(
                            text = pingLocalized,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (pingText == "—") PixelTextDim else PixelLime,
                            modifier = Modifier.testTag("ping_result"),
                        )
                    }

                    if (viewModel.profiles.size > 1) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.saved_servers),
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
                                    color = if (profile.name == "${ui.settings.username}@" +
                                        (runCatching { java.net.URI(ui.settings.baseUrl).host }.getOrNull()
                                            ?: ui.settings.baseUrl)
                                    ) PixelLime else PixelText,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                PixelTab(
                                    text = stringResource(R.string.use),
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
                    PixelSectionHeader(stringResource(R.string.playback_hdr))
                    Text(
                        text = stringResource(R.string.bitrate_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = PixelTextDim,
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        bitrateOptions.forEach { (kbps, labelRes) ->
                            PixelTab(
                                text = stringResource(labelRes),
                                selected = ui.settings.maxBitRate == kbps,
                                testTag = "br_$kbps",
                                onClick = { viewModel.setBitrate(kbps) },
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    AppearanceOption(
                        stringResource(when (viewModel.appearance.replayGain) {
                            "track" -> R.string.gain_track
                            "album" -> R.string.gain_album
                            else -> R.string.gain_off
                        }),
                        viewModel.appearance.replayGain.isNotEmpty(), "tgl_rg", viewModel::toggleReplayGain,
                    )

                    Spacer(Modifier.height(16.dp))
                    PixelSectionHeader(stringResource(R.string.storage_hdr))
                    Text(
                        text = stringResource(
                            R.string.cache_usage,
                            (viewModel.cacheUsedBytes / (1024 * 1024)).toInt(),
                            viewModel.cacheMaxMb,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = PixelTextDim,
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        cacheOptions.forEach { (mb, label) ->
                            PixelTab(
                                text = label,
                                selected = viewModel.cacheMaxMb == mb,
                                testTag = "cache_$mb",
                                onClick = { viewModel.updateCacheMaxMb(mb) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    PixelButton(
                        text = stringResource(R.string.cache_clear),
                        color = PixelAmber,
                        shadowColor = PixelOutline,
                        textColor = PixelBg,
                        onClick = viewModel::clearCache,
                        btnTag = "btn_clear_cache",
                    )

                    Spacer(Modifier.height(16.dp))
                    PixelSectionHeader(stringResource(R.string.local_lib_hdr))
                    when {
                        !viewModel.localPermission -> Text(
                            text = stringResource(R.string.local_lib_none),
                            style = MaterialTheme.typography.bodyMedium,
                            color = PixelTextDim,
                        )
                        viewModel.folders.isEmpty() -> Text(
                            text = stringResource(R.string.nothing_local),
                            style = MaterialTheme.typography.bodyMedium,
                            color = PixelTextDim,
                        )
                        else -> {
                            Text(
                                text = stringResource(R.string.local_lib_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = PixelTextDim,
                            )
                            Spacer(Modifier.height(8.dp))
                            viewModel.visibleFolders().forEach { (folder, depth) ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (folder.children.isNotEmpty()) {
                                        Text(
                                            text = if (folder.path in viewModel.expandedPaths) "▾" else "▸",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = PixelAmber,
                                            modifier = Modifier
                                                .testTag("exp_folder_${folder.path}")
                                                .clickable { viewModel.toggleExpand(folder.path) }
                                                .padding(end = 6.dp),
                                        )
                                    } else {
                                        Spacer(Modifier.width(12.dp))
                                    }
                                    Column(
                                        Modifier
                                            .weight(1f)
                                            .padding(start = (16 * depth).dp)
                                    ) {
                                        Text(
                                            text = folder.path,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = PixelText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = stringResource(R.string.local_lib_tracks, folder.trackCount),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PixelTextDim,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    PixelTab(
                                        text = stringResource(
                                            if (viewModel.isIncluded(folder.path)) R.string.on else R.string.off
                                        ),
                                        selected = viewModel.isIncluded(folder.path),
                                        testTag = "tgl_folder_${folder.path}",
                                        onClick = { viewModel.toggleFolder(folder.path) },
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    PixelSectionHeader(stringResource(R.string.account_hdr))
                    PixelButton(
                        text = stringResource(R.string.logout),
                        color = PixelMagenta,
                        shadowColor = PixelOutline,
                        textColor = PixelBg,
                        onClick = { viewModel.logout(onLogout) },
                        btnTag = "btn_logout",
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        }

    }
}

@Composable
private fun AppearanceOption(label: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .background(PixelSurface)
            .border(1.dp, PixelOutline)
            .testTag(tag)
            .selectable(selected, role = Role.Switch, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, Modifier.weight(1f), color = PixelText, style = MaterialTheme.typography.bodyMedium)
        Text(if (selected) "■" else "□", color = if (selected) PixelAmber else PixelTextDim)
    }
}

@Composable
private fun ThemePicker(selected: PixelTheme, onSelect: (PixelTheme) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val themes = PixelTheme.entries.filter { it != PixelTheme.SYSTEM || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        themes.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { theme ->
                    val active = selected == theme
                    val colors = if (theme == PixelTheme.SYSTEM) monetPixelColors(context) ?: theme.presetColors()
                        else theme.presetColors()
                    val label = when (theme) {
                        PixelTheme.AMBER -> R.string.theme_amber
                        PixelTheme.OCEAN -> R.string.theme_ocean
                        PixelTheme.BERRY -> R.string.theme_berry
                        PixelTheme.GREEN -> R.string.theme_green
                        PixelTheme.PAPER -> R.string.theme_paper
                        PixelTheme.SYSTEM -> R.string.theme_system
                    }
                    Column(
                        Modifier.weight(1f)
                            .background(colors.surface)
                            .border(2.dp, if (active) colors.amber else colors.controlOutline)
                            .testTag("theme_${theme.key}")
                            .selectable(active, role = Role.RadioButton) { onSelect(theme) }
                            .heightIn(min = 64.dp)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(colors.amber, colors.cyan, colors.lime, colors.red).forEach { color ->
                                Box(Modifier.size(12.dp).background(color))
                            }
                            Spacer(Modifier.weight(1f))
                            if (active) Text("✓", color = colors.text)
                        }
                        Text(stringResource(label), color = colors.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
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
