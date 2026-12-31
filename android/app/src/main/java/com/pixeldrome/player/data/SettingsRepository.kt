package com.pixeldrome.player.data

import android.os.Build
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pixeldrome.player.data.subsonic.md5
import com.pixeldrome.player.ui.theme.PixelTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** A remembered server login (password stored encrypted). */
@kotlinx.serialization.Serializable
data class ServerProfile(
    val id: String,
    val name: String,
    val baseUrl: String,
    val username: String,
    val encryptedPassword: String,
    val maxBitRate: Int = 0,
)

/** Appearance toggles (scanline overlay, UI sounds). */
data class Appearance(
    val scanlines: Boolean = true,
    val sounds: Boolean = true,
    /** "" = follow system, "en", "zh" */
    val language: String = "",
    val theme: PixelTheme = PixelTheme.AMBER,
    /** ReplayGain mode: "" = off, "track", "album". */
    val replayGain: String = "",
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
 * Persists server credentials (Preferences DataStore) — passwords are
 * encrypted at rest via [Crypto] (Keystore AES-GCM) before they get here.
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val BASE_URL = stringPreferencesKey("base_url")
        val USERNAME = stringPreferencesKey("username")
        val PASSWORD = stringPreferencesKey("password")
        val MAX_BIT_RATE = stringPreferencesKey("max_bit_rate")
        val SCANLINES = stringPreferencesKey("scanlines")
        val SOUNDS = stringPreferencesKey("sounds")
        val PROFILES = stringPreferencesKey("profiles")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("pixel_theme")
        val DYNAMIC_COLOR = stringPreferencesKey("dynamic_color")
        val CACHE_MAX_MB = stringPreferencesKey("cache_max_mb")
        val REPLAY_GAIN = stringPreferencesKey("replay_gain")
        val NOTIF_PROMPT_SHOWN = stringPreferencesKey("notif_prompt_shown")
        val LOCAL_LIKES = stringPreferencesKey("local_likes")
        val LOCAL_PERM_ASKED = stringPreferencesKey("local_perm_asked")
        val LOCAL_ROOTS = stringPreferencesKey("local_roots")
    }

    private val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

    /** All remembered server logins. */
    val profiles: Flow<List<ServerProfile>> = context.settingsDataStore.data.map { prefs ->
        runCatching {
            json.decodeFromString(ListSerializer, prefs[Keys.PROFILES] ?: "[]")
        }.getOrDefault(emptyList())
    }

    /** Remembers (or updates) a login as a switchable profile. */
    suspend fun upsertProfile(settings: ServerSettings) {
        val id = "${settings.baseUrl}|${settings.username}".md5()
        val host = runCatching { java.net.URI(settings.baseUrl).host }.getOrNull() ?: settings.baseUrl
        val profile = ServerProfile(
            id = id,
            name = "${settings.username}@$host",
            baseUrl = settings.baseUrl,
            username = settings.username,
            encryptedPassword = Crypto.encrypt(settings.password),
            maxBitRate = settings.maxBitRate,
        )
        context.settingsDataStore.edit { prefs ->
            val current = decodeProfiles(prefs[Keys.PROFILES])
            prefs[Keys.PROFILES] = json.encodeToString(
                ListSerializer,
                current.filterNot { it.id == id } + profile,
            )
        }
    }

    /** Makes a remembered profile the active connection. */
    suspend fun activateProfile(id: String) {
        val profile = profiles.first().firstOrNull { it.id == id } ?: return
        save(
            ServerSettings(
                baseUrl = profile.baseUrl,
                username = profile.username,
                password = Crypto.decrypt(profile.encryptedPassword),
                maxBitRate = profile.maxBitRate,
            )
        )
    }

    suspend fun deleteProfile(id: String) {
        context.settingsDataStore.edit { prefs ->
            val current = decodeProfiles(prefs[Keys.PROFILES])
            prefs[Keys.PROFILES] = json.encodeToString(ListSerializer, current.filterNot { it.id == id })
        }
    }

    private fun decodeProfiles(raw: String?): List<ServerProfile> =
        runCatching { json.decodeFromString(ListSerializer, raw ?: "[]") }.getOrDefault(emptyList())

    val appearance: Flow<Appearance> = context.settingsDataStore.data.map { prefs ->
        val theme = PixelTheme.restore(
            prefs[Keys.THEME],
            prefs[Keys.DYNAMIC_COLOR].toBoolean(),
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        )
        Appearance(
            scanlines = prefs[Keys.SCANLINES]?.toBoolean() ?: (theme != PixelTheme.PAPER),
            sounds = prefs[Keys.SOUNDS]?.toBoolean() ?: true,
            language = prefs[Keys.LANGUAGE] ?: "",
            theme = theme,
            replayGain = prefs[Keys.REPLAY_GAIN] ?: "",
        )
    }

    suspend fun updateAppearance(
        scanlines: Boolean? = null,
        sounds: Boolean? = null,
        language: String? = null,
        theme: PixelTheme? = null,
        replayGain: String? = null,
    ) {
        context.settingsDataStore.edit { prefs ->
            scanlines?.let { prefs[Keys.SCANLINES] = it.toString() }
            sounds?.let { prefs[Keys.SOUNDS] = it.toString() }
            language?.let { prefs[Keys.LANGUAGE] = it }
            theme?.let { prefs[Keys.THEME] = it.key }
            replayGain?.let { prefs[Keys.REPLAY_GAIN] = it }
        }
    }

    /** True once the Android 13+ notification-permission prompt has been shown. */
    val notifPromptShown: Flow<Boolean> = context.settingsDataStore.data
        .map { prefs -> prefs[Keys.NOTIF_PROMPT_SHOWN]?.toBoolean() ?: false }

    suspend fun markNotifPromptShown() {
        context.settingsDataStore.edit { prefs -> prefs[Keys.NOTIF_PROMPT_SHOWN] = "true" }
    }

    /** True once the local-music media-permission prompt has been shown. */
    val localPermissionAsked: Flow<Boolean> = context.settingsDataStore.data
        .map { prefs -> prefs[Keys.LOCAL_PERM_ASKED]?.toBoolean() ?: false }

    suspend fun markLocalPermissionAsked() {
        context.settingsDataStore.edit { prefs -> prefs[Keys.LOCAL_PERM_ASKED] = "true" }
    }

    /**
     * Included local-library folders (M10) — MediaStore top-level dirs,
     * `'\n'`-joined (paths can't contain newlines). Empty = every folder
     * (the default); the UI normalizes "all picked" back to empty.
     */
    val localRoots: Flow<Set<String>> = context.settingsDataStore.data
        .map { prefs ->
            prefs[Keys.LOCAL_ROOTS]?.split('\n')?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
        }

    suspend fun setLocalRoots(roots: Set<String>) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LOCAL_ROOTS] = roots.sorted().joinToString("\n")
        }
    }

    /**
     * Persisted likes for `local:` tracks — there is no server to remember
     * them (roadmap M8). Encoded `id@millis,id@millis` (ids contain no `@`).
     */
    val localLikes: Flow<Map<String, Long>> = context.settingsDataStore.data
        .map { prefs -> decodeLocalLikes(prefs[Keys.LOCAL_LIKES]) }

    suspend fun setLocalLike(id: String, liked: Boolean, at: Long) {
        context.settingsDataStore.edit { prefs ->
            val next = decodeLocalLikes(prefs[Keys.LOCAL_LIKES]).toMutableMap()
            if (liked) next[id] = at else next.remove(id)
            prefs[Keys.LOCAL_LIKES] = next.entries.joinToString(",") { "${it.key}@${it.value}" }
        }
    }

    private fun decodeLocalLikes(raw: String?): Map<String, Long> =
        raw?.split(',')?.mapNotNull { entry ->
            val at = entry.substringAfterLast('@', "").toLongOrNull() ?: return@mapNotNull null
            entry.substringBeforeLast('@').takeIf { it.isNotBlank() }?.let { it to at }
        }?.toMap() ?: emptyMap()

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

    /** Playback cache capacity in MB (512–4096; default 512). */
    val cacheMaxMb: Flow<Int> = context.settingsDataStore.data.map { prefs ->
        prefs[Keys.CACHE_MAX_MB]?.toIntOrNull() ?: 512
    }

    suspend fun updateCacheMaxMb(mb: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.CACHE_MAX_MB] = mb.toString()
        }
    }

    /** Clears the ACTIVE connection only — remembered profiles survive logout. */
    suspend fun clear() {
        context.settingsDataStore.edit { prefs ->
            prefs.remove(Keys.BASE_URL)
            prefs.remove(Keys.USERNAME)
            prefs.remove(Keys.PASSWORD)
            prefs.remove(Keys.MAX_BIT_RATE)
        }
    }

    private val ListSerializer = kotlinx.serialization.builtins.ListSerializer(ServerProfile.serializer())
}
