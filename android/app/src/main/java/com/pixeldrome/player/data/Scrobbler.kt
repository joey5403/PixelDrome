package com.pixeldrome.player.data

import com.pixeldrome.player.data.subsonic.SubsonicRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Reports playback to the server (Subsonic `scrobble`).
 *
 * Wired to [com.pixeldrome.player.playback.PlayerRepository.onTrackStarted] at
 * the playback layer — not from UI screens — so tracks started from anywhere
 * (queue, notification, search) get reported. Fire-and-forget: failures never
 * block or disturb playback.
 */
class Scrobbler(private val settingsRepository: SettingsRepository) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var repository: SubsonicRepository? = null

    /** Drops the cached repository (used on logout / server switch). */
    fun reset() {
        repository = null
    }

    fun scrobble(trackId: String) {
        scope.launch {
            val repo = repository ?: settingsRepository.settings.first()
                ?.let { SubsonicRepository(it).also { created -> repository = created } }
                ?: return@launch
            runCatching { repo.scrobble(trackId) }
        }
    }
}
