package com.pixeldrome.player.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pixeldrome.player.R

/**
 * Localizes the arcade-style status codes that ViewModels carry around.
 * Dynamic server messages pass through untouched.
 */
@Composable
fun arcadeMessage(code: String): String = when (code) {
    "NOT CONNECTED" -> stringResource(R.string.not_connected)
    "LOAD FAILED" -> stringResource(R.string.load_failed)
    "SEARCH FAILED" -> stringResource(R.string.search_failed)
    "CONNECTION FAILED" -> stringResource(R.string.connection_failed)
    "NOTHING TO SAVE" -> stringResource(R.string.nothing_save)
    "SAVED TO PLAYLISTS!" -> stringResource(R.string.saved_playlists)
    "SAVE FAILED" -> stringResource(R.string.save_failed)
    "PINGING..." -> stringResource(R.string.pinging)
    "PING FAILED" -> stringResource(R.string.ping_failed)
    "NO LYRICS FOUND" -> stringResource(R.string.no_lyrics)
    else -> if (code.startsWith("PING: ") && code.endsWith(" MS")) {
        stringResource(R.string.ping_ms, code.removePrefix("PING: ").removeSuffix(" MS").toIntOrNull() ?: 0)
    } else code
}
