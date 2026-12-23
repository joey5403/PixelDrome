package com.pixeldrome.player.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Sleep timer: counts down, then pauses playback.
 * Cycles OFF → 15 → 30 → 60 → OFF via [cycle].
 */
object SleepTimer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val _minutes = MutableStateFlow<Int?>(null)
    val minutes: StateFlow<Int?> = _minutes.asStateFlow()

    private var job: Job? = null

    fun cycle() {
        when (_minutes.value) {
            null -> start(15)
            15 -> start(30)
            30 -> start(60)
            else -> cancel()
        }
    }

    fun start(minutes: Int) {
        job?.cancel()
        _minutes.value = minutes
        job = scope.launch {
            delay(minutes * 60_000L)
            PlayerRepository.pause()
            _minutes.value = null
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        _minutes.value = null
    }
}
