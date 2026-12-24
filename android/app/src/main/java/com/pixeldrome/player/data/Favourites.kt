package com.pixeldrome.player.data

import com.pixeldrome.player.data.subsonic.SubsonicRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * "Liked songs" (♥) — one optimistic source of truth for every UI surface.
 * Server truth comes from `starred`; local overrides win until refetched.
 */
class Favourites(private val settingsRepository: SettingsRepository) {

    /** liked + when the toggle happened (for "most recent first" ordering). */
    data class State(val liked: Boolean, val at: Long = System.currentTimeMillis())

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _overrides = MutableStateFlow<Map<String, State>>(emptyMap())
    val overrides: StateFlow<Map<String, State>> = _overrides.asStateFlow()

    fun isLiked(trackId: String, serverStarred: Boolean?): Boolean =
        _overrides.value[trackId]?.liked ?: (serverStarred == true)

    /** Optimistic like toggle. */
    fun toggle(trackId: String, currentlyLiked: Boolean) {
        val next = !currentlyLiked
        _overrides.update { it + (trackId to State(next)) }
        scope.launch {
            val repo = repository() ?: return@launch
            if (next) repo.starTrack(trackId) else repo.unstarTrack(trackId)
        }
    }

    /** Forces a server-state value (e.g. after refetch). */
    fun set(trackId: String, liked: Boolean) {
        _overrides.update { it + (trackId to State(liked)) }
    }

    /** Test/lifecycle reset — optimistic state must not leak between sessions. */
    fun clear() {
        _overrides.value = emptyMap()
    }

    private suspend fun repository(): SubsonicRepository? =
        settingsRepository.settings.first()?.let { SubsonicRepository(it) }
}
