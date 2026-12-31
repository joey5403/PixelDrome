package com.pixeldrome.player

import android.app.Application
import android.content.Context
import com.pixeldrome.player.data.Favourites
import com.pixeldrome.player.data.Scrobbler
import com.pixeldrome.player.data.SearchHistory
import com.pixeldrome.player.data.SettingsRepository
import com.pixeldrome.player.playback.PlaybackCache
import com.pixeldrome.player.playback.PlayerRepository
import com.pixeldrome.player.playback.PlayerWidget
import com.pixeldrome.player.ui.theme.PixelPalette
import com.pixeldrome.player.ui.theme.PixelTheme
import com.pixeldrome.player.ui.theme.monetPixelColors
import com.pixeldrome.player.ui.theme.presetColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import com.pixeldrome.player.data.local.LocalMusicRepository
import com.pixeldrome.player.data.offline.OfflineStore
import com.pixeldrome.player.playback.TrackAnalyzer
import com.pixeldrome.player.playback.UiSounds

/** Tiny hand-rolled DI container. */
class AppContainer(context: Context) {
    val settingsRepository: SettingsRepository = SettingsRepository(context)
    val scrobbler: Scrobbler = Scrobbler(settingsRepository)
    val favourites: Favourites = Favourites(settingsRepository)
    val searchHistory: SearchHistory = SearchHistory(context)
    // var: the e2e journey swaps a permission-denied stub (see LocalMusicRepository)
    // roots: the user-picked media folders drive every local query (M10)
    var localMusic: LocalMusicRepository = LocalMusicRepository(context, roots = {
        settingsRepository.localRoots.first()
    })
}

class PixelDromeApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Scrobble at the playback layer so every track start is reported.
        PlayerRepository.onTrackStarted = { trackId -> container.scrobbler.scrobble(trackId) }
        PlaybackCache.init(this)
        // apply the persisted cache capacity (and follow later changes)
        kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO
        ).launch {
            container.settingsRepository.cacheMaxMb.collect { PlaybackCache.setMaxMb(it) }
        }
        // ReplayGain mode: persisted preference drives the playback layer
        kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO
        ).launch {
            container.settingsRepository.appearance.collect {
                com.pixeldrome.player.playback.PlaybackGain.setMode(
                    com.pixeldrome.player.playback.PlaybackGain.modeOf(it.replayGain)
                )
            }
        }
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).launch {
            container.settingsRepository.appearance.map { it.theme }.distinctUntilChanged().collect { theme ->
                PixelPalette.colors = if (theme == PixelTheme.SYSTEM) {
                    monetPixelColors(this@PixelDromeApp) ?: theme.presetColors()
                } else {
                    theme.presetColors()
                }
                PlayerWidget.requestUpdate(this@PixelDromeApp)
            }
        }
        TrackAnalyzer.init(this)
        OfflineStore.init(this)
        UiSounds.init(this)
    }
}
