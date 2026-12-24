package com.pixeldrome.player.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Appearance toggles (scanline overlay, UI sounds). */
data class Appearance(
    val scanlines: Boolean = true,
    val sounds: Boolean = true,
)

/** Connected Navidrome / Subsonic server. */
data class ServerSettings(
    val baseUrl: String,
    val username: String,
    val password: String,
    /** Stream bitrate cap in kbps; 0 = auto (direct play). */
    val maxBitRate: Int = 0,
) {
    /** Normalized REST endpoint, always ending in `/rest/`. */
    val restUrl: String
        get() = baseUrl.trimEnd('/') + "/rest/"
}

private val Context.settingsDataStore by preferencesDataStore(name = "pixeldrome_settings")

/**
 * Persists server credentials (Preferences DataStore).
 * TODO: move password to EncryptedSharedPreferences / Android Keystore.
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val BASE_URL = stringPreferencesKey("base_url")
        val USERNAME = stringPreferencesKey("username")
        val PASSWORD = stringPreferencesKey("password")
        val MAX_BIT_RATE = stringPreferencesKey("max_bit_rate")
        val SCANLINES = stringPreferencesKey("scanlines")
        val SOUNDS = stringPreferencesKey("sounds")
    }

    val appearance: Flow<Appearance> = context.settingsDataStore.data.map { prefs ->
        Appearance(
            scanlines = prefs[Keys.SCANLINES]?.toBoolean() ?: true,
            sounds = prefs[Keys.SOUNDS]?.toBoolean() ?: true,
        )
    }

    suspend fun updateAppearance(scanlines: Boolean? = null, sounds: Boolean? = null) {
        context.settingsDataStore.edit { prefs ->
            scanlines?.let { prefs[Keys.SCANLINES] = it.toString() }
            sounds?.let { prefs[Keys.SOUNDS] = it.toString() }
        }
    }

    val settings: Flow<ServerSettings?> = context.settingsDataStore.data.map { prefs ->
        val baseUrl = prefs[Keys.BASE_URL]
        val username = prefs[Keys.USERNAME]
        if (baseUrl.isNullOrBlank() || username.isNullOrBlank()) {
            null
        } else {
            ServerSettings(
                baseUrl = baseUrl,
                username = username,
                password = prefs[Keys.PASSWORD]?.let { Crypto.decrypt(it) }.orEmpty(),
                maxBitRate = prefs[Keys.MAX_BIT_RATE]?.toIntOrNull() ?: 0,
            )
        }
    }

    suspend fun save(settings: ServerSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.BASE_URL] = settings.baseUrl
            prefs[Keys.USERNAME] = settings.username
            prefs[Keys.PASSWORD] = Crypto.encrypt(settings.password)
            prefs[Keys.MAX_BIT_RATE] = settings.maxBitRate.toString()
        }
    }

    suspend fun updateMaxBitrate(kbps: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.MAX_BIT_RATE] = kbps.toString()
        }
    }

    suspend fun clear() {
        context.settingsDataStore.edit { it.clear() }
    }
}
