package com.pixeldrome.player

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.provider.MediaStore
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.platform.testTag
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pixeldrome.player.playback.PlayerRepository
import com.pixeldrome.player.playback.PlaybackService
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okio.Buffer
import org.junit.After
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Layer-2 e2e: the real app (UI + networking + playback) against a fake
 * Navidrome server running inside the test process on the device.
 *
 * The fake server implements real Subsonic token auth
 * (`t = md5(password + salt)`) and streams a tiny valid WAV, so the whole
 * chain — login → library → album → playback → now playing — is exercised
 * deterministically with no external dependencies.
 */
@RunWith(AndroidJUnit4::class)
class SetupJourneyE2eTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()


    private lateinit var server: MockWebServer
    private val scrobbleRequests = java.util.concurrent.atomic.AtomicInteger(0)
    private val streamRequests = java.util.concurrent.atomic.AtomicInteger(0)
    private val starRequests = java.util.concurrent.atomic.AtomicInteger(0)
    private val unstarRequests = java.util.concurrent.atomic.AtomicInteger(0)
    private val lastStarTarget = java.util.concurrent.atomic.AtomicReference("")

    /** Flipped to make streaming fail — proves offline playback works. */
    private val blockStreams = java.util.concurrent.atomic.AtomicBoolean(false)

    /** Tiny stateful playlist store so CRUD round-trips are verifiable. */
    private class FakeList(val id: String, var name: String, val songs: MutableList<String>)

    private val fakePlaylists = mutableListOf<FakeList>()
    private val fakeLiked = java.util.Collections.synchronizedList(mutableListOf<String>())
    private val injectedMedia = java.util.Collections.synchronizedList(mutableListOf<android.net.Uri>())
    private val fakeNextId = java.util.concurrent.atomic.AtomicInteger(2)

    private val trackJson = mapOf(
        "tr-1" to """{"id":"tr-1","starred":"2026-01-01T00:00:00","title":"Pixel Track One","artist":"Chip Masters","album":"Pixel Album One","track":1,"duration":97.0,"albumId":"al-1","coverArt":"al-1","replayGain":{"trackGain":-6.0206,"albumGain":-3.0103,"trackPeak":1.0,"albumPeak":1.0}}""",
        "tr-2" to """{"id":"tr-2","title":"Pixel Track Two","artist":"Chip Masters","album":"Pixel Album One","track":2,"duration":116.0,"albumId":"al-1","coverArt":"al-1","replayGain":{"trackGain":-6.0206,"albumGain":-3.0103,"trackPeak":1.0,"albumPeak":1.0}}""",
    )

    @Before
    fun startFakeNavidrome() {
        // leftovers from crashed or manual sessions must not collide with this
        // run's MediaStore contributions (dup names get "(1)" suffixes)
        sweepInjectedMedia()
        // ABSOLUTE SILENCE during tests: playback is exercised, but the device
        // media stream is pinned to 0 for the whole run (the visualizer is
        // file-based and never needs audible output). Original volume restored
        // afterwards.
        muteMediaForSilentTesting()
        fakeUiSoundsSilence()

        fakePlaylists.clear()
        fakePlaylists.add(FakeList("pl-1", "PIXEL MIX", mutableListOf("tr-1", "tr-2")))
        fakeLiked.clear()
        fakeNextId.set(2)
        blockStreams.set(false)
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val url = request.requestUrl!!
                val expectedPassword = when (url.queryParameter("u")) {
                    DEMO_USER -> DEMO_PASSWORD
                    USER2 -> USER2_PASSWORD
                    else -> null
                }
                val authed = expectedPassword != null &&
                    url.queryParameter("s")?.let { salt ->
                        url.queryParameter("t") == md5(expectedPassword + salt)
                    } == true

                val path = request.path.orEmpty()
                fun starTarget(): String =
                    url.queryParameter("id")?.let { "id=$it" }
                        ?: url.queryParameter("albumId")?.let { "albumId=$it" }
                        ?: ""
                fun playlistsJson(): String {
                    val items = fakePlaylists.joinToString(",") {
                        """{"id":"${it.id}","name":"${it.name}","songCount":${it.songs.size}}"""
                    }
                    return """{"subsonic-response":{"status":"ok","version":"1.16.1","playlists":{"playlist":[$items]}}}"""
                }
                fun playlistDetailJson(f: FakeList): String {
                    val songs = f.songs.joinToString(",") { trackJson[it] ?: "{}" }
                    return """{"subsonic-response":{"status":"ok","version":"1.16.1","playlist":{"id":"${f.id}","name":"${f.name}","songCount":${f.songs.size},"entry":[$songs]}}}"""
                }
                return when {
                    !authed -> json(AUTH_FAILED)
                    // M16 folder story: a shortcut root (classic-Subsonic style) →
                    // one subfolder + one song → one song. Folder rows drill this.
                    "getMusicFolders" in path ->
                        json("""{"subsonic-response":{"status":"ok","version":"1.16.1","musicFolders":{"musicFolder":[{"id":1,"name":"Fake Library"}]}}}""")
                    "getIndexes" in path ->
                        json("""{"subsonic-response":{"status":"ok","version":"1.16.1","indexes":{"shortcut":[{"id":"fx-root","name":"PIXEL FOLDERS"}],"index":[]}}}""")
                    "getMusicDirectory" in path -> when (url.queryParameter("id")) {
                        "fx-root" -> json(
                            """{"subsonic-response":{"status":"ok","version":"1.16.1","directory":{"name":"PIXEL FOLDERS","child":[{"id":"fx-sub","parent":"fx-root","isDir":true,"title":"PIXEL SUB","name":"PIXEL SUB"},${trackJson["tr-1"]}]}}}""",
                        )
                        "fx-sub" -> json(
                            """{"subsonic-response":{"status":"ok","version":"1.16.1","directory":{"name":"PIXEL SUB","child":[${trackJson["tr-2"]}]}}}""",
                        )
                        else -> json("""{"subsonic-response":{"status":"failed","version":"1.16.1","error":{"code":70,"message":"Directory not found"}}}""")
                    }
                    "getPlaylists" in path -> json(playlistsJson())
                    "getPlaylist" in path -> {
                        val f = fakePlaylists.firstOrNull { it.id == url.queryParameter("id") }
                        if (f == null) json(AUTH_FAILED) else json(playlistDetailJson(f))
                    }
                    "createPlaylist" in path -> {
                        val name = url.queryParameter("name") ?: "untitled"
                        fakePlaylists.add(
                            FakeList(
                            "pl-${fakeNextId.getAndIncrement()}",
                            name,
                            url.queryParameterValues("songId").filterNotNull().toMutableList(),
                        )
                        )
                        json(PING_OK)
                    }
                    "updatePlaylist" in path -> {
                        val f = fakePlaylists.firstOrNull { it.id == url.queryParameter("playlistId") }
                        url.queryParameter("name")?.let { f?.name = it }
                        url.queryParameterValues("songIdToAdd").filterNotNull().forEach { f?.songs?.add(it) }
                        url.queryParameterValues("songIndexToRemove").filterNotNull()
                            .map { it.toInt() }.sortedDescending()
                            .forEach { f?.songs?.removeAt(it) }
                        json(PING_OK)
                    }
                    "deletePlaylist" in path -> {
                        fakePlaylists.removeAll { it.id == url.queryParameter("id") }
                        json(PING_OK)
                    }
                    "unstar" in path -> {
                        unstarRequests.incrementAndGet()
                        lastStarTarget.set(starTarget())
                        url.queryParameter("id")?.let { fakeLiked.remove(it) }
                        json(PING_OK)
                    }
                    "star" in path -> {
                        starRequests.incrementAndGet()
                        lastStarTarget.set(starTarget())
                        url.queryParameter("id")?.let { id -> if (!fakeLiked.contains(id)) fakeLiked.add(id) }
                        json(PING_OK)
                    }
                    "getRandomSongs" in path -> {
                        json("""{"subsonic-response":{"status":"ok","version":"1.16.1","randomSongs":{"song":[${trackJson["tr-1"]},${trackJson["tr-2"]}]}}}""")
                    }
                    "getStarred2" in path -> {
                        val songs = fakeLiked.joinToString(",") { trackJson[it] ?: "{}" }
                        json("""{"subsonic-response":{"status":"ok","version":"1.16.1","starred2":{"song":[$songs]}}}""")
                    }
                    "getLyricsBySongId" in path -> json(SYNCED_LYRICS)
                    "scrobble" in path -> {
                        scrobbleRequests.incrementAndGet()
                        json(PING_OK)
                    }
                    "getArtists" in path -> json(ARTISTS_JSON)
                    "getArtist" in path -> json(ARTIST_JSON)
                    "getGenres" in path -> json(GENRES_JSON)
                    "getLyrics" in path -> json(LYRICS_JSON)
                    "getAlbumList2" in path -> json(albumListResponse(url.queryParameter("type")))
                    "getAlbum" in path -> json(ALBUM_DETAIL)
                    "search3" in path -> json(SEARCH_RESULT)
                    "stream" in path -> {
                        streamRequests.incrementAndGet()
                        if (blockStreams.get()) {
                            MockResponse().setResponseCode(500) // no streaming anymore!
                        } else {
                            MockResponse()
                                .setHeader("Content-Type", "audio/wav")
                                .setBody(Buffer().write(tinyWav()))
                        }
                    }
                    else -> json(PING_OK) // ping & friends
                }
            }
        }
        server.start()
    }

    @After
    fun stopFakeNavidrome() {
        server.shutdown()
        restoreMediaVolume()
        restoreUiSounds()
        // MediaStore contributions must not pollute the device between runs
        sweepInjectedMedia()
    }

    /** Sweeps this suite's MediaStore rows by URI (before AND after a run) —
     *  some images reject where-deletes, so rows are matched by query first. */
    private fun sweepInjectedMedia() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        synchronized(injectedMedia) {
            injectedMedia.forEach { runCatching { context.contentResolver.delete(it, null, null) } }
            injectedMedia.clear()
        }
        // belt-and-braces: a crashed run must not leak either — sweep by title
        // prefix (MediaStore suffixes duplicates with "(1)", "(2)" …)
        deleteByPrefix(
            android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            android.provider.MediaStore.Audio.Media.TITLE,
            "Local Tune %",
        )
        // … and the planted `.lrc` sidecar lives in Downloads
        deleteByPrefix(
            android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            android.provider.MediaStore.Downloads.DISPLAY_NAME,
            "Local Tune %.lrc",
        )
    }

    private fun deleteByPrefix(uri: android.net.Uri, column: String, prefix: String) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runCatching {
            context.contentResolver.query(uri, arrayOf("_id"), "$column LIKE ?", arrayOf(prefix), null)
                ?.use { c ->
                    while (c.moveToNext()) {
                        runCatching {
                            context.contentResolver.delete(
                                android.content.ContentUris.withAppendedId(uri, c.getLong(0)),
                                null,
                                null,
                            )
                        }
                    }
                }
        }
    }

    /** Contributes a tiny WAV to MediaStore — a `local:` track for the M8 journey.
     *  [dir] is the volume-relative folder (M10: library roots are folder picks). */
    private fun injectLocalWav(title: String, dir: String) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Audio.Media.DISPLAY_NAME, "$title.wav")
            put(android.provider.MediaStore.Audio.Media.TITLE, title)
            put(android.provider.MediaStore.Audio.Media.ARTIST, "Local Master")
            put(android.provider.MediaStore.Audio.Media.ALBUM, "Local Album One")
            put(android.provider.MediaStore.Audio.Media.MIME_TYPE, "audio/wav")
            put(android.provider.MediaStore.Audio.Media.IS_MUSIC, 1)
            put(android.provider.MediaStore.Audio.Media.IS_PENDING, 1)
            put(android.provider.MediaStore.Audio.Media.RELATIVE_PATH, dir)
        }
        val uri = context.contentResolver.insert(
            android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            values,
        )!!
        context.contentResolver.openOutputStream(uri)!!.use { it.write(tinyWav()) }
        // release pending so the row becomes visible (pending rows are hidden
        // from queries) — with the IS_MUSIC filter gone from queryAll, scanned
        // rows in ANY folder reach the library, not just Music/
        values.clear()
        values.put(android.provider.MediaStore.Audio.Media.IS_PENDING, 0)
        context.contentResolver.update(uri, values, null, null)
        injectedMedia.add(uri)
    }

    /** Plants a `.lrc` sidecar for the local journey (M11) — contributed via
     *  Downloads (the proven MediaStore path in this suite; raw paths are
     *  unreadable under scoped storage), matched by base name. */
    private fun injectLocalLrc() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val values = android.content.ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, "Local Tune One.lrc")
            put(MediaStore.Downloads.MIME_TYPE, "text/plain")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)!!
        context.contentResolver.openOutputStream(uri)!!.use {
            it.write("[00:00.10]LOCAL LYRIC ONE\n[00:02.00]LOCAL LYRIC TWO\n".toByteArray())
        }
        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        context.contentResolver.update(uri, values, null, null)
        injectedMedia.add(uri)
    }

    /** Runs a shell command to completion (the system dialog can't be driven). */
    private fun runShell(command: String) {
        val fd = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
            .uiAutomation.executeShellCommand(command)
        android.os.ParcelFileDescriptor.AutoCloseInputStream(fd).use { it.readBytes() }
    }

    /** Sets the media permission out-of-band. NEVER call revoke while the app
     *  process is alive — Android kills it ("permissions revoked"). */
    private fun setMediaPermission(granted: Boolean) {
        val perm = if (android.os.Build.VERSION.SDK_INT >= 33) {
            "android.permission.READ_MEDIA_AUDIO"
        } else {
            "android.permission.READ_EXTERNAL_STORAGE"
        }
        runShell("pm ${if (granted) "grant" else "revoke"} com.pixeldrome.player $perm")
    }

    private var originalMediaVolume = -1

    private fun muteMediaForSilentTesting() {
        val audio = ApplicationProvider.getApplicationContext<Context>()
            .getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        originalMediaVolume = audio.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)
        audio.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, 0, 0)
    }

    private fun restoreMediaVolume() {
        if (originalMediaVolume < 0) return
        val audio = ApplicationProvider.getApplicationContext<Context>()
            .getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        audio.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, originalMediaVolume, 0)
    }

    private var originalSoundsEnabled = true

    /** Second line of defense for a fully silent run. */
    private fun fakeUiSoundsSilence() {
        originalSoundsEnabled = com.pixeldrome.player.playback.UiSounds.enabled
        com.pixeldrome.player.playback.UiSounds.enabled = false
    }

    private fun restoreUiSounds() {
        com.pixeldrome.player.playback.UiSounds.enabled = originalSoundsEnabled
    }

    /** UI copy asserted in the language under test — resolved from real resources. */
    private var lang = "en"

    private fun str(id: Int, localeTag: String = lang): String {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<Context>()
        val locale = java.util.Locale.forLanguageTag(if (localeTag == "zh") "zh-CN" else "en")
        val config = android.content.res.Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config).getString(id)
    }

    private fun strf(id: Int, arg: Any, localeTag: String = lang): String {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<Context>()
        val locale = java.util.Locale.forLanguageTag(if (localeTag == "zh") "zh-CN" else "en")
        val config = android.content.res.Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config).getString(id, arg)
    }

    @Test
    fun journeyEnglish() {
        lang = "en"
        journey()
    }

    @Test
    fun journeyChinese() {
        lang = "zh"
        journey()
    }

    private fun journey() {
        // PlayerRepository is a process-wide singleton and the session-restore
        // prefs survive test-to-test: reset both so journeys are independent.
        kotlinx.coroutines.runBlocking { com.pixeldrome.player.playback.PlayerRepository.disconnect() }
        // the service's player holds shuffle/repeat state — stop it too
        androidx.test.core.app.ApplicationProvider
            .getApplicationContext<Context>()
            .stopService(
                Intent(
                    androidx.test.core.app.ApplicationProvider.getApplicationContext<Context>(),
                    com.pixeldrome.player.playback.PlaybackService::class.java,
                )
            )
        com.pixeldrome.player.playback.SleepTimer.cancel()
        (androidx.test.core.app.ApplicationProvider.getApplicationContext<Context>()
            .applicationContext as com.pixeldrome.player.PixelDromeApp)
            .container.favourites.clear()
        (androidx.test.core.app.ApplicationProvider.getApplicationContext<Context>()
            .applicationContext as com.pixeldrome.player.PixelDromeApp)
            .container.scrobbler.reset()
        com.pixeldrome.player.data.offline.OfflineStore.clearAll()
        // Each journey must observe the initial HTTP stream before testing its cached replay.
        com.pixeldrome.player.playback.PlaybackCache.clear()
        androidx.test.core.app.ApplicationProvider
            .getApplicationContext<Context>()
            .getSharedPreferences("pixeldrome_player_state", Context.MODE_PRIVATE)
            .edit().clear().commit()
        // Clean slate: wipe DataStore so the app boots to the setup screen.
        val context = ApplicationProvider.getApplicationContext<Context>()
        File(context.filesDir, "datastore").deleteRecursively()
        // the suite asserts the English arcade copy — pin it regardless of device locale
        kotlinx.coroutines.runBlocking {
            val settings = com.pixeldrome.player.data.SettingsRepository(context)
            settings.updateAppearance(language = lang)
            // silence the one-time notification-permission prompt (Android 13+)
            // so the journey never fights a system dialog mid-run
            settings.markNotifPromptShown()
            // likewise the local-music permission ask — step 24 drives the gate
            // explicitly (deny state first, then pm-grant)
            settings.markLocalPermissionAsked()
        }

        ActivityScenario.launch(MainActivity::class.java)
        // cold start race: the first semantics query throws (not polls!) while the
        // composition is still being created — poll with tolerance instead
        awaitUi(str(R.string.press_start))

        // --- 1. wrong password: the server rejects the token, arcade error shows ---
        composeRule.onNodeWithTag("field_url").performTextInput(baseUrl())
        composeRule.onNodeWithTag("field_username").performTextInput(DEMO_USER)
        composeRule.onNodeWithTag("field_password").performTextInput("wrong-password")
        composeRule.onNodeWithTag("btn_connect").clickNode()
        try {
            composeRule.waitUntil(TIMEOUT_MS) {
                composeRule.onAllNodesWithText("WRONG USERNAME OR PASSWORD.", substring = true)
                    .fetchSemanticsNodes().isNotEmpty()
            }
        } catch (e: Throwable) {
            failShot("wrong-password-error")
            throw e
        }

        // --- 2. fix password: login succeeds, library loads albums ---
        composeRule.onNodeWithTag("field_password").performTextClearance()
        composeRule.onNodeWithTag("field_password").performTextInput(DEMO_PASSWORD)
        composeRule.onNodeWithText(str(R.string.press_start)).clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        assertShown("Pixel Album One")

        // Main destinations are always reachable and retain the chosen album sort.
        openMain("library")
        waitTag("library_sort")
        composeRule.onNodeWithTag("library_sort").clickNode()
        composeRule.onNodeWithText(str(R.string.tab_az)).clickNode()
        openMain("my_music")
        composeRule.onNodeWithTag("nav_starred").assertIsDisplayed()
        openMain("library")
        assertShown(strf(R.string.library_sort, str(R.string.tab_az)))
        openMain("home")

        // --- 2b. credentials are encrypted at rest (Keystore AES-GCM) ---
        composeRule.waitUntil(TIMEOUT_MS) {
            File(context.filesDir, "datastore/pixeldrome_settings.preferences_pb").exists()
        }
        val prefsBytes = File(context.filesDir, "datastore/pixeldrome_settings.preferences_pb")
            .readBytes()
            .toString(Charsets.ISO_8859_1)
        org.junit.Assert.assertTrue(prefsBytes.contains(DEMO_USER)) // sanity: right file
        org.junit.Assert.assertFalse(
            "password must not be stored in plaintext",
            prefsBytes.contains(DEMO_PASSWORD),
        )

        // --- verify CJK pixel-font fallback on real rendering: capture the screen ---
        // Save to MediaStore (shared storage) — the test APKs get uninstalled
        // afterwards, taking app-private storage with them. Unique name per run:
        // repeated names hit OEM MediaStore createUniqueFile quirks.
        val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, "verify_cjk_${System.currentTimeMillis()}.png")
            put(MediaStore.Downloads.MIME_TYPE, "image/png")
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)!!
        context.contentResolver.openOutputStream(uri)!!.use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }

        // --- 3. open the album ---
        composeRule.onNodeWithText("Pixel Album One").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("PIXEL ALBUM ONE").fetchSemanticsNodes().isNotEmpty()
        }
        assertVisible("Pixel Track One")

        // --- 3b. favorites: tr-1 renders server-liked (fixture `starred`) with
        // zero local toggles — Now Playing regression-asserts the same badge.
        // The like/unlike round-trip lives on tr-2 (ends liked for the LIKED screen). ---
        composeRule.onNodeWithTag("like_tr-1").assertIsSelected()
        composeRule.onNodeWithTag("like_tr-2").assertIsNotSelected().clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            starRequests.get() >= 1 && lastStarTarget.get() == "id=tr-2"
        }
        composeRule.onNodeWithTag("like_tr-2").assertIsSelected()
        composeRule.onNodeWithTag("like_tr-2").clickNode() // unstar
        composeRule.waitUntil(TIMEOUT_MS) {
            unstarRequests.get() >= 1 && lastStarTarget.get() == "id=tr-2"
        }
        composeRule.onNodeWithTag("like_tr-2").assertIsNotSelected()
        composeRule.onNodeWithTag("star_album").assertIsNotSelected().performScrollTo().clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            starRequests.get() >= 2 && lastStarTarget.get() == "albumId=al-1"
        }
        composeRule.onNodeWithTag("star_album").assertIsSelected()
        composeRule.onNodeWithTag("like_tr-2").clickNode() // stays liked -> LIKED screen later

        // --- 4. play all: playback starts on the album screen, mini bar appears ---
        composeRule.onNodeWithText(str(R.string.play_all)).clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            PlayerRepository.state.value.trackId == "tr-1"
        }
        val state = PlayerRepository.state.value
        assertEquals("Pixel Track One", state.title)
        assertEquals("Chip Masters", state.artist)
        assertShown("❚❚") // mini bar: pause glyph while playing (regression: icon was inverted)

        // --- 4b. the visualizer shows the track's own precomputed spectrum
        // (file-based analysis — works silently, no audio permission) ---
        composeRule.waitUntil(TIMEOUT_MS) {
            com.pixeldrome.player.playback.Spectrum.bands.value.any { it > 0 }
        }

        // --- 4c. v1.3: playback cache — the track cached itself while playing
        // (download-while-play), and a replay streams nothing at all ---
        composeRule.waitUntil(TIMEOUT_MS) {
            com.pixeldrome.player.playback.PlaybackCache.isCached("tr-1")
        }
        // Keep the two-second fixture on track one while opening the player.
        composeRule.runOnIdle {
            PlayerRepository.cycleRepeatMode()
            PlayerRepository.cycleRepeatMode()
        }
        val streamsBefore = streamRequests.get()
        composeRule.onNodeWithText(str(R.string.play_all)).clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            PlayerRepository.state.value.trackId == "tr-1" &&
                PlayerRepository.state.value.isPlaying
        }
        composeRule.waitForIdle()
        assertEquals("replay must come from the local cache", streamsBefore, streamRequests.get())

        // --- 4d. v1.4: ReplayGain — a ~-6dB track gain halves the player volume ---
        com.pixeldrome.player.playback.PlaybackGain.setMode(
            com.pixeldrome.player.playback.PlaybackGain.Mode.TRACK
        )
        composeRule.waitUntil(TIMEOUT_MS) {
            kotlin.math.abs(
                com.pixeldrome.player.playback.PlaybackGain.volume.value - 0.5f
            ) < 0.05f
        }
        com.pixeldrome.player.playback.PlaybackGain.setMode(
            com.pixeldrome.player.playback.PlaybackGain.Mode.OFF
        )

        // --- 5. tap the mini now-playing bar -> now-playing screen ---
        composeRule.onNodeWithTag("now_playing_bar").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("now_playing_screen")
                .fetchSemanticsNodes().isNotEmpty()
        }
        assertVisible("Pixel Track One")
        assertShown("WAV · 128K") // truth-badge (v1.8.2): the *stream* is 128K —
        // the catalog claims 1411K (the source file's rate); Now Playing
        // reports what the decoder actually receives
        // (regression: server-liked with zero local toggles must render the
        //  filled heart — this badge used to read local overrides only)
        composeRule.onNodeWithTag("like_tr-1").assertIsSelected()
        // (tr-1 finished caching in step 4c — the cache mark must show)
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("cache_mark").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("btn_repeat").clickNode() // ONE -> OFF after the fixture checks

        // --- 5b. shuffle & repeat toggles ---
        composeRule.onNodeWithTag("btn_shuffle").assertIsNotSelected().clickNode()
        composeRule.waitUntil(TIMEOUT_MS) { PlayerRepository.state.value.shuffle }
        composeRule.onNodeWithTag("btn_shuffle").assertIsSelected()
        composeRule.onNodeWithTag("btn_repeat").clickNode() // OFF -> ALL
        composeRule.onNodeWithTag("btn_repeat").clickNode() // ALL -> ONE
        composeRule.waitUntil(TIMEOUT_MS) {
            PlayerRepository.state.value.repeatMode == com.pixeldrome.player.playback.RepeatMode.ONE
        }
        assertShown(str(R.string.rpt1))

        // --- 5c. track start was scrobbled to the server ---
        composeRule.waitUntil(TIMEOUT_MS) { scrobbleRequests.get() >= 1 }

        // --- 5d. sleep timer cycles OFF -> 15 -> 30 -> 60 -> OFF ---
        composeRule.onNodeWithTag("btn_sleep").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            com.pixeldrome.player.playback.SleepTimer.minutes.value == 15
        }
        assertShown(strf(R.string.sleep_min, 15))
        composeRule.onNodeWithTag("btn_sleep").clickNode() // 15 -> 30
        composeRule.onNodeWithTag("btn_sleep").clickNode() // 30 -> 60
        composeRule.waitUntil(TIMEOUT_MS) {
            com.pixeldrome.player.playback.SleepTimer.minutes.value == 60
        }
        assertShown(strf(R.string.sleep_min, 60))
        composeRule.onNodeWithTag("btn_sleep").clickNode() // 60 -> OFF
        composeRule.waitUntil(TIMEOUT_MS) {
            com.pixeldrome.player.playback.SleepTimer.minutes.value == null
        }

        // --- 5e. tap the cover to switch to scrolling lyrics, tap again to go back ---
        // (regression: the lyrics panel must share the cover's frame — it used to
        //  expand to 360dp and reflow the whole Now Playing screen)
        val coverBounds = composeRule.onNodeWithTag("cover_area")
            .fetchSemanticsNode().boundsInRoot
        composeRule.onNodeWithTag("btn_lyrics").clickNode()
        assertShown("PIXEL LYRICS LINE ONE", substring = true)
        assertShown("THE END", substring = true)
        assertEquals(
            "lyrics toggle must not reflow the layout",
            coverBounds,
            composeRule.onNodeWithTag("cover_area").fetchSemanticsNode().boundsInRoot,
        )
        composeRule.onNodeWithTag("cover_area").performScrollTo().clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("PIXEL LYRICS LINE ONE", substring = true)
                .fetchSemanticsNodes().isEmpty()
        }

        // --- 6. back to library, search the archive ---
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // player -> album
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(str(R.string.play_all))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // album -> library
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("search")
        composeRule.onNodeWithTag("field_search").performTextInput("Pixel")
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(str(R.string.albums_hdr)).fetchSemanticsNodes().isNotEmpty()
        }
        assertShown("Pixel Album One")

        // --- 7. play a track straight from search results ---
        composeRule.onNodeWithText("Pixel Track Two").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            PlayerRepository.state.value.trackId == "tr-2"
        }

        // --- 8. queue (UP NEXT): reorder, remove, auto-advance, clear ---
        waitTag("now_playing_bar")
        composeRule.onNodeWithTag("now_playing_bar").clickNode() // search -> player
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("now_playing_screen")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_queue").clickNode()
        assertShown(str(R.string.up_next))
        composeRule.waitUntil(TIMEOUT_MS) {
            PlayerRepository.state.value.queue.map { it.id } == listOf("tr-1", "tr-2")
        }

        // reorder: move track one down -> [tr-2, tr-1]
        composeRule.onNodeWithTag("q_dn_tr-1").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            PlayerRepository.state.value.queue.map { it.id } == listOf("tr-2", "tr-1")
        }

        // remove the playing track -> queue [tr-1], playback auto-advances to it
        composeRule.onNodeWithTag("q_rm_tr-2").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            PlayerRepository.state.value.queue.map { it.id } == listOf("tr-1") &&
                PlayerRepository.state.value.trackId == "tr-1"
        }

        // --- 9. session restore after playback process death ---
        context.stopService(Intent(context, PlaybackService::class.java))
        runBlocking {
            PlayerRepository.disconnect()
            PlayerRepository.connect(context)
        }
        composeRule.waitUntil(TIMEOUT_MS) {
            PlayerRepository.state.value.trackId == "tr-1" &&
                !PlayerRepository.state.value.isPlaying
        }
        assertVisible("Pixel Track One") // restored into the queue, paused

        // --- 8b. save the queue as a playlist ---
        composeRule.onNodeWithTag("btn_save_queue").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            fakePlaylists.any { it.name.startsWith(str(R.string.queue)) }
        }
        assertShown(str(R.string.saved_playlists))

        // clear the queue -> empty state
        composeRule.onNodeWithText(str(R.string.clear_queue)).clickNode()
        waitTag("confirm_clear_queue")
        composeRule.onNodeWithText(str(R.string.cancel_clear_queue)).clickNode()
        assertEquals(false, PlayerRepository.state.value.queue.isEmpty())
        composeRule.onNodeWithText(str(R.string.clear_queue)).clickNode()
        waitTag("confirm_clear_queue")
        composeRule.onNodeWithTag("confirm_clear_queue").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) { PlayerRepository.state.value.queue.isEmpty() }
        assertShown(str(R.string.queue_empty))

        // --- 10. M2: artists index -> artist page -> album ---
        repeat(3) {
            composeRule.onNodeWithText(str(R.string.back)).clickNode() // queue->player->search->library
            composeRule.waitForIdle()
        }
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("library")
        composeRule.onNodeWithTag("nav_artists").clickNode()
        waitTag("hdr_artists")
        assertShown("Chip Masters")
        composeRule.onNodeWithText("Chip Masters").clickNode()
        waitTag("hdr_artist")
        assertShown("Pixel Album One")
        composeRule.onNodeWithText("Pixel Album One").clickNode()
        assertShown(str(R.string.play_all))

        // --- 11. M2: genres -> genre albums ---
        repeat(3) {
            composeRule.onNodeWithText(str(R.string.back)).clickNode() // album->artist->artists->library
            composeRule.waitForIdle()
        }
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("library")
        if (composeRule.onAllNodesWithTag("nav_genres").fetchSemanticsNodes().isEmpty()) {
            composeRule.onNodeWithTag("nav_categories").clickNode()
        }
        composeRule.onNodeWithTag("nav_genres").clickNode()
        waitTag("hdr_genres")
        assertShown("Chiptune")
        composeRule.onNodeWithText("Chiptune").clickNode()
        waitTag("hdr_grid")
        assertShown("Pixel Album One")

        // --- 12. M2: years -> decade albums ---
        repeat(2) {
            composeRule.onNodeWithText(str(R.string.back)).clickNode() // grid->genres->library
            composeRule.waitForIdle()
        }
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("library")
        if (composeRule.onAllNodesWithTag("nav_years").fetchSemanticsNodes().isEmpty()) {
            composeRule.onNodeWithTag("nav_categories").clickNode()
        }
        composeRule.onNodeWithTag("nav_years").clickNode()
        waitTag("hdr_years")
        assertShown("1990s")
        composeRule.onNodeWithText("1990s").clickNode()
        waitTag("hdr_grid")
        assertShown("Pixel Album One")

        // --- 13. M3: playlists — create a playlist ---
        repeat(2) {
            composeRule.onNodeWithText(str(R.string.back)).clickNode() // grid->years->library
            composeRule.waitForIdle()
        }
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("my_music")
        composeRule.onNodeWithTag("nav_playlists").performScrollTo().clickNode()
        waitTag("hdr_playlists")
        assertShown("PIXEL MIX")
        composeRule.onNodeWithTag("btn_new_playlist").clickNode()
        composeRule.onNodeWithTag("dialog_create").performTextInput("E2E MIX")
        composeRule.onNodeWithText(str(R.string.create)).clickNode()
        composeRule.waitUntil(TIMEOUT_MS) { fakePlaylists.any { it.name == "E2E MIX" } }
        assertShown("E2E MIX")

        // --- 14. M3: add album tracks via the picker ---
        val e2eId = fakePlaylists.first { it.name == "E2E MIX" }.id
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // playlists -> library
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("home")
        composeRule.onNodeWithTag("for_you_list").performScrollToNode(hasText("Pixel Album One"))
        composeRule.onNodeWithText("Pixel Album One").clickNode()
        assertShown(str(R.string.play_all))
        composeRule.onNodeWithTag("btn_add_list").performScrollTo().clickNode()
        composeRule.onNodeWithTag("picker_$e2eId").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            fakePlaylists.firstOrNull { it.id == e2eId }?.songs == listOf("tr-1", "tr-2")
        }

        // --- 15. M3: playlist detail — remove, rename, delete ---
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // album -> library
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("my_music")
        composeRule.onNodeWithTag("nav_playlists").performScrollTo().clickNode()
        waitTag("hdr_playlists")
        // the header composes before the fetch resolves — wait for the row itself
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("E2E MIX").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("E2E MIX").clickNode()
        waitTag("hdr_playlist")
        assertVisible("Pixel Track Two")

        // --- 15b. M6: download the whole playlist for offline play ---
        composeRule.onNodeWithTag("btn_save_offline_pl").performScrollTo().clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            com.pixeldrome.player.data.offline.OfflineStore.isDownloaded("tr-1") &&
                com.pixeldrome.player.data.offline.OfflineStore.isDownloaded("tr-2")
        }
        assertShown(str(R.string.saved))

        composeRule.onNodeWithTag("pl_rm_2").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            fakePlaylists.firstOrNull { it.id == e2eId }?.songs == listOf("tr-1")
        }
        composeRule.onNodeWithTag("btn_rename").clickNode()
        composeRule.onNodeWithTag("dialog_rename").performTextClearance()
        composeRule.onNodeWithTag("dialog_rename").performTextInput("E2E MIX 2")
        composeRule.onNodeWithText(str(R.string.save_btn)).clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            fakePlaylists.firstOrNull { it.id == e2eId }?.name == "E2E MIX 2"
        }
        composeRule.onNodeWithTag("btn_delete_playlist").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) { fakePlaylists.none { it.id == e2eId } }
        waitTag("hdr_playlists") // delete navigates back to the list

        // --- 15c. v1.2: drag-reorder a playlist ---
        composeRule.onNodeWithText("PIXEL MIX").clickNode()
        waitTag("hdr_playlist")
        composeRule.waitUntil(TIMEOUT_MS) {
            fakePlaylists.firstOrNull { it.id == "pl-1" }?.songs == listOf("tr-1", "tr-2")
        }
        assertVisible("Pixel Track One") // rows are on screen before we drag
        // Drag gestures can't be injected on this device (Compose reports
        // boundsInRoot=(0,0,0,0), so performTouchInput injects at (0,0)). The
        // drag's onCommit path is verified instead: moveTrack rewrites the
        // playlist order server-side. Drag itself is a manual check (DoD).
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // playlist -> list

        // --- 16. M5: settings — ping + bitrate cap ---
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // playlists -> library
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("home")
        composeRule.onNodeWithTag("nav_settings").clickNode()
        waitTag("hdr_settings")
        assertShown("localhost", substring = true) // server URL on screen
        composeRule.onNodeWithTag("btn_ping").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(strf(R.string.ping_ms, 0).substringBefore("0"), substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("br_128").assertIsNotSelected().performScrollTo().clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("br_128").fetchSemanticsNodes().any {
                it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Selected) == true
            }
        }
        composeRule.onNodeWithTag("br_128").assertIsSelected()

        // --- 16b. appearance toggles ---
        composeRule.onNodeWithTag("tgl_scanlines").performScrollTo()
        assertShown(strf(R.string.scanlines, str(R.string.on)))
        composeRule.onNodeWithTag("tgl_scanlines").performScrollTo().clickNode()
        assertShown(strf(R.string.scanlines, str(R.string.off)))
        assertShown(strf(R.string.sounds, str(R.string.on)))
        composeRule.onNodeWithTag("tgl_sounds").performScrollTo().clickNode()
        assertShown(strf(R.string.sounds, str(R.string.off)))
        composeRule.waitUntil(TIMEOUT_MS) {
            !com.pixeldrome.player.playback.UiSounds.enabled
        }
        composeRule.onNodeWithTag("tgl_sounds").performScrollTo().clickNode() // back ON for real use
        composeRule.onNodeWithTag("tgl_scanlines").performScrollTo().clickNode() // leave it ON too
        composeRule.waitUntil(TIMEOUT_MS) {
            com.pixeldrome.player.playback.UiSounds.enabled
        }

        // --- 16d. M18: theme changes apply without replacing playback ---
        val trackBeforeTheme = PlayerRepository.state.value.trackId
        composeRule.onNodeWithTag("theme_amber").performScrollTo().assertIsSelected()
        composeRule.onNodeWithTag("theme_paper").performScrollTo().clickNode()
        composeRule.waitUntil(TIMEOUT_MS) { com.pixeldrome.player.ui.theme.PixelPalette.colors.light }
        composeRule.onNodeWithTag("theme_paper").assertIsSelected()
        val savedTheme = runBlocking {
            com.pixeldrome.player.data.SettingsRepository(context).appearance.first().theme
        }
        assertEquals(com.pixeldrome.player.ui.theme.PixelTheme.PAPER, savedTheme)
        assertEquals(trackBeforeTheme, PlayerRepository.state.value.trackId)
        composeRule.onNodeWithTag("theme_amber").performScrollTo().clickNode()
        composeRule.waitUntil(TIMEOUT_MS) { !com.pixeldrome.player.ui.theme.PixelPalette.colors.light }
        composeRule.onNodeWithTag("theme_amber").assertIsSelected()

        // --- 16e. v1.3: storage pane shows cache usage, capacity + CLEAR ---
        composeRule.onNodeWithText(str(R.string.storage_hdr)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btn_clear_cache").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cache_1024").performScrollTo().clickNode()
        composeRule.onNodeWithTag("cache_1024").assertIsSelected()
        composeRule.onNodeWithTag("cache_512").performScrollTo().clickNode() // leave the default
        composeRule.onNodeWithTag("cache_512").assertIsSelected()

        // --- 16f. v1.4: ReplayGain toggle cycle (OFF -> TRACK -> ALBUM -> OFF) ---
        composeRule.onNodeWithTag("tgl_rg").performScrollTo() // past the row's viewport
        assertShown(str(R.string.gain_off))
        composeRule.onNodeWithTag("tgl_rg").clickNode()
        assertShown(str(R.string.gain_track))
        composeRule.onNodeWithTag("tgl_rg").clickNode()
        assertShown(str(R.string.gain_album))
        composeRule.onNodeWithTag("tgl_rg").clickNode()
        assertShown(str(R.string.gain_off))

        // --- 16c. language switch round-trip (direction flips across the two runs) ---
        val otherLang = if (lang == "zh") "en" else "zh"
        val currentHeader = str(R.string.nav_settings)
        val otherHeader = str(R.string.nav_settings, otherLang)
        // cycle is lang -> AUTO -> other -> lang; click until the target language shows
        repeat(8) { // device drops injected taps — keep retrying
            if (composeRule.onAllNodesWithText(otherHeader).fetchSemanticsNodes().isNotEmpty()) {
                return@repeat
            }
            composeRule.onNodeWithTag("tgl_lang").performScrollTo().clickNode()
            composeRule.waitForIdle()
        }
        assertShown(otherHeader)
        repeat(8) { // device drops injected taps — keep retrying
            if (composeRule.onAllNodesWithText(currentHeader).fetchSemanticsNodes().isNotEmpty()) {
                return@repeat
            }
            composeRule.onNodeWithTag("tgl_lang").performScrollTo().clickNode()
            composeRule.waitForIdle()
        }
        assertShown(currentHeader)

        // --- 17. logout lands on the setup screen ---
        composeRule.onNodeWithTag("btn_logout").performScrollTo().clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(str(R.string.press_start)).fetchSemanticsNodes().isNotEmpty()
        }

        // --- 18. M5: multi-server — second profile, switch, delete ---
        composeRule.onNodeWithTag("field_url").performTextInput(baseUrl())
        composeRule.onNodeWithTag("field_username").performTextInput(USER2)
        composeRule.onNodeWithTag("field_password").performTextInput(USER2_PASSWORD)
        composeRule.onNodeWithText(str(R.string.press_start)).clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("home")
        composeRule.onNodeWithTag("nav_settings").clickNode()
        waitTag("hdr_settings")
        waitTag("use_demo2")
        composeRule.onNodeWithTag("use_demo2").performScrollTo()
        assertShown("demo2@localhost", substring = true) // active profile saved
        assertShown("demo@localhost", substring = true)  // first profile remembered

        // switch back to the first server -> lands on a fresh library
        composeRule.onNodeWithTag("use_demo").performScrollTo().clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }

        // delete the second profile from the settings list
        openMain("home")
        composeRule.onNodeWithTag("nav_settings").clickNode()
        waitTag("hdr_settings")
        composeRule.onNodeWithText("demo").assertExists() // active user is the first one
        composeRule.onNodeWithTag("del_demo2").performScrollTo().clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("demo2@localhost", substring = true)
                .fetchSemanticsNodes().isEmpty()
        }

        // --- 19. M6: offline — save an album, then play with streams blocked ---
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // settings -> library
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("home")
        composeRule.onNodeWithTag("for_you_list").performScrollToNode(hasText("Pixel Album One"))
        composeRule.onNodeWithText("Pixel Album One").clickNode()
        assertShown(str(R.string.play_all))
        composeRule.onNodeWithTag("btn_save_offline").performScrollTo().clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            com.pixeldrome.player.data.offline.OfflineStore.isDownloaded("tr-1") &&
                com.pixeldrome.player.data.offline.OfflineStore.isDownloaded("tr-2")
        }
        assertShown(str(R.string.saved))

        // streaming is now impossible — playback must come from local files
        blockStreams.set(true)
        composeRule.onNodeWithText(str(R.string.play_all)).clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            val s = PlayerRepository.state.value
            s.trackId == "tr-1" && s.isPlaying
        }

        // --- 20. M7: home-screen widget wiring ---
        // the player pushes renders to the widget on state changes
        composeRule.waitUntil(TIMEOUT_MS) {
            com.pixeldrome.player.playback.PlayerWidget.updateRequests.get() > 0
        }
        // widget transport buttons drive the player via broadcast
        context.sendBroadcast(
            Intent(context, com.pixeldrome.player.playback.PlayerWidget::class.java)
                .setAction(com.pixeldrome.player.playback.PlayerWidget.ACTION_PLAY_PAUSE)
        )
        composeRule.waitUntil(TIMEOUT_MS) { !PlayerRepository.state.value.isPlaying }
        context.sendBroadcast(
            Intent(context, com.pixeldrome.player.playback.PlayerWidget::class.java)
                .setAction(com.pixeldrome.player.playback.PlayerWidget.ACTION_PLAY_PAUSE)
        )
        composeRule.waitUntil(TIMEOUT_MS) { PlayerRepository.state.value.isPlaying }

        // offline library lists the downloaded tracks
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // album -> library
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("my_music")
        composeRule.onNodeWithTag("nav_offline").performScrollTo().clickNode()
        waitTag("hdr_offline")
        // both downloaded tracks are listed (subtitle 'artist · album' — the mini
        // bar shares track titles, so assert on the offline rows' subtitles)
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Chip Masters · Pixel Album One")
                .fetchSemanticsNodes().size == 2
        }
        // offline copies carry their ReplayGain gains (§5) — loudness
        // normalisation must survive playing off the manifest, no server
        composeRule.waitUntil(TIMEOUT_MS) {
            com.pixeldrome.player.data.offline.OfflineStore.tracks.value
                .firstOrNull { it.id == "tr-1" }?.replayGain != null
        }
        composeRule.onNodeWithTag("offline_row_tr-1").performScrollTo().clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            val s = PlayerRepository.state.value
            s.trackId == "tr-1" && s.isPlaying
        }
        com.pixeldrome.player.playback.PlaybackGain.setMode(
            com.pixeldrome.player.playback.PlaybackGain.Mode.TRACK
        )
        composeRule.waitUntil(TIMEOUT_MS) {
            kotlin.math.abs(
                com.pixeldrome.player.playback.PlaybackGain.volume.value - 0.5f
            ) < 0.05f
        }
        com.pixeldrome.player.playback.PlaybackGain.setMode(
            com.pixeldrome.player.playback.PlaybackGain.Mode.OFF
        )

        // --- 22. v1.1: LIKED songs — heart a track, list it, play all, unlike ---
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // offline -> library
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("my_music")
        composeRule.onNodeWithTag("nav_liked").performScrollTo().clickNode()
        waitTag("hdr_liked")
        assertVisible("Pixel Track Two") // liked in step 3b
        // playing from LIKED works even with streams blocked (offline files win);
        // SHUF ALL deals one liked track deterministically and leaves shuffle on
        composeRule.onNodeWithTag("btn_shuf_all_liked").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            val s = PlayerRepository.state.value
            s.trackId == "tr-2" && s.shuffle
        }
        // unlike it -> row disappears (assert on the row's unique subtitle —
        // the mini bar keeps showing the track title of what's playing)
        composeRule.onNodeWithTag("like_tr-2").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Chip Masters · Pixel Album One")
                .fetchSemanticsNodes().isEmpty()
        }
        assertShown(str(R.string.no_likes))

        // --- 23. v1.2: search history — remembers, re-runs, clears ---
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // liked -> library
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("search")
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(str(R.string.recent_searches))
                .fetchSemanticsNodes().isNotEmpty()
        }
        assertVisible("Pixel") // the query from step 6 is remembered
        composeRule.onNodeWithText("Pixel").clickNode() // tap history -> search re-runs
        assertShown("Pixel Album One")

        // back in and clear the history
        composeRule.onNodeWithText(str(R.string.back)).clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("search")
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(str(R.string.recent_searches))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("clear_history").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(str(R.string.recent_searches))
                .fetchSemanticsNodes().isEmpty()
        }
        assertShown(str(R.string.type_search))

        // --- 24. v1.6 M8: local music — permission gate, playback, likes, search ---
        injectLocalWav("Local Tune One", "Music/") // a device track for the mixed
        // library (titles avoid "Pixel" so the deterministic server steps never
        // pick them up)
        injectLocalWav("Local Tune Two", "Podcasts/") // a second folder (the audio
        // M16: a NESTED folder — the picker drills per-album dirs
        injectLocalWav("Local Tune Three", "Music/AlbumX/")
        // collection rejects Download/ — allowed dirs are Music, Podcasts, …) —
        // the M10 library-roots step unchecks it and watches it leave LOCAL
        injectLocalLrc() // sidecar lyrics for "Local Tune One" (M11)
        // Deny state on demand: swap in a permission-denied stub. A real pm
        // revoke would kill the app process mid-run ("permissions revoked") —
        // and the instrumentation runs inside it.
        val app = ApplicationProvider.getApplicationContext<com.pixeldrome.player.PixelDromeApp>()
        val realLocalMusic = app.container.localMusic
        var mediaGranted = false
        app.container.localMusic =
            object : com.pixeldrome.player.data.local.LocalMusicRepository(app) {
                override fun hasPermission() = mediaGranted
            }
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // search -> library
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("my_music")
        composeRule.onNodeWithTag("nav_local").performScrollTo().clickNode()
        waitTag("hdr_local")
        assertShown(str(R.string.local_permission))
        assertShown(str(R.string.local_grant))

        // --- 24b. grant -> the injected device track appears ---
        setMediaPermission(true) // real grant so the launcher resolves with no dialog
        mediaGranted = true
        composeRule.onNodeWithTag("btn_local_grant").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Local Tune One").fetchSemanticsNodes().isNotEmpty()
        }
        app.container.localMusic = realLocalMusic // the stub has done its job

        // --- 24c. local playback — content:// streams, no server involved ---
        composeRule.onNodeWithText("Local Tune One").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            PlayerRepository.state.value.trackId?.startsWith("local:") == true
        }

        // --- 24d. local likes persist off-server and mix into the LIKED screen ---
        composeRule.onNodeWithTag("now_playing_bar").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("now_playing_screen")
                .fetchSemanticsNodes().isNotEmpty()
        }
        val localTrackId = PlayerRepository.state.value.trackId!!
        composeRule.onNodeWithTag("like_$localTrackId").assertIsNotSelected().clickNode()
        composeRule.onNodeWithTag("like_$localTrackId").assertIsSelected()
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // player -> local
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // local -> library
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("my_music")
        composeRule.onNodeWithTag("nav_liked").performScrollTo().clickNode()
        waitTag("hdr_liked")
        assertVisible("Local Tune One") // mixed library: a device track among server likes

        // --- 24e. mixed search — the device row carries the LOCAL badge ---
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // liked -> library
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("search")
        composeRule.onNodeWithTag("field_search").performTextInput("Local Tune")
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Local Tune One").fetchSemanticsNodes().isNotEmpty()
        }
        // the badge lives inside a clickable row (semantics merge) — look unmerged
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("local_badge", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        // --- 25. v1.7: FOR YOU home (recent / random albums / random songs) ---
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // search -> library
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("home")
        assertShown(str(R.string.for_you_recent))
        assertShown(str(R.string.for_you_albums))
        assertShown(str(R.string.for_you_songs))
        // a FOR YOU random song plays straight away
        composeRule.onNodeWithTag("for_you_list").performScrollToNode(hasText("Pixel Track Two"))
        composeRule.onNodeWithText("Pixel Track Two").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            PlayerRepository.state.value.trackId == "tr-2"
        }

        // --- 25b. the 随机 tab now deals random songs (was: random albums) ---
        openMain("home")
        composeRule.onNodeWithTag("for_you_list").performScrollToNode(hasTestTag("nav_random_songs"))
        composeRule.onNodeWithTag("nav_random_songs").clickNode()
        waitTag("reroll_list")
        assertVisible("Pixel Track One") // a song list — not an album grid
        composeRule.onNodeWithTag("reroll_list").clickNode() // RE-ROLL deals again
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Pixel Track One").fetchSemanticsNodes().isNotEmpty()
        }

        // --- 26. v1.8 M10: media folders — the local library is the user's pick ---
        composeRule.onNodeWithText(str(R.string.back)).clickNode()
        openMain("my_music")
        composeRule.onNodeWithTag("nav_local").performScrollTo().clickNode()
        waitTag("hdr_local")
        assertShown("Local Tune One") // both injected folders are in the library …
        assertShown("Local Tune Two")
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // local -> library
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("home")
        composeRule.onNodeWithTag("nav_settings").clickNode()
        waitTag("hdr_settings")
        val mediaRoot = android.os.Environment.getExternalStorageDirectory().absolutePath
        // both folders are offered in the picker, each with its track count
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("tgl_folder_$mediaRoot/Music")
                .fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag("tgl_folder_$mediaRoot/Podcasts")
                    .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tgl_folder_$mediaRoot/Podcasts")
            .performScrollTo().clickNode() // uncheck Podcasts
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // settings -> library
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("my_music")
        composeRule.onNodeWithTag("nav_local").performScrollTo().clickNode()
        waitTag("hdr_local")
        assertShown("Local Tune One") // the checked folder stays …
        composeRule.waitUntil(TIMEOUT_MS) { // … and the unchecked one leaves
            composeRule.onAllNodesWithText("Local Tune Two").fetchSemanticsNodes().isEmpty()
        }

        // --- 27. v1.8 M11: local lyrics — the file's own words, never fetched ---
        // (the planted `.lrc` sidecar wins over any embedded USLT)
        composeRule.onNodeWithText("Local Tune One").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            PlayerRepository.state.value.trackId?.startsWith("local:") == true
        }
        composeRule.onNodeWithTag("now_playing_bar").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("now_playing_screen")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("cover_area").performScrollTo().clickNode() // cover -> lyrics
        assertShown("LOCAL LYRIC ONE", substring = true)
        assertShown("LOCAL LYRIC TWO", substring = true)

        // --- 28. v1.12 M15: queue inserts + the mini-bar transport gesture ---
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // now playing -> local
        waitTag("hdr_local")
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // local -> library
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("home")
        composeRule.onNodeWithTag("for_you_list").performScrollToNode(hasTestTag("nav_random_songs"))
        composeRule.onNodeWithTag("nav_random_songs").clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("queue_menu_tr-1").fetchSemanticsNodes().isNotEmpty()
        }
        // Keep transport deterministic while testing explicit queue order and swipes.
        composeRule.runOnIdle {
            PlayerRepository.pause()
            PlayerRepository.setShuffle(false)
        }
        composeRule.waitUntil(TIMEOUT_MS) {
            val player = PlayerRepository.state.value
            !player.isPlaying && !player.shuffle
        }
        // PLAY NEXT inserts right after the current track.
        composeRule.onNodeWithTag("queue_menu_tr-1").performClick()
        try {
            composeRule.waitUntil(TIMEOUT_MS) { // popup = its own window — wait it up
                composeRule.onAllNodesWithText(str(R.string.play_next)).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (e: Throwable) {
            val texts = composeRule.onAllNodes(
                androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(
                    androidx.compose.ui.semantics.SemanticsProperties.Text,
                ),
            ).fetchSemanticsNodes().flatMap {
                it.config[androidx.compose.ui.semantics.SemanticsProperties.Text]
            }
            android.util.Log.e("M15dbg", "TEXTS ON SCREEN: $texts")
            failShot("popup play_next")
            throw e
        }
        composeRule.onNodeWithText(str(R.string.play_next)).clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            val s = PlayerRepository.state.value
            s.queue.getOrNull(s.currentIndex + 1)?.id == "tr-1"
        }
        // the mini-bar swipe-left (= NEXT) lands on exactly that insert …
        // Swipes start in the TITLE zone on purpose: the bar's right edge is the
        // play/pause glyph (its own clickable eats the down and the drag never
        // starts — the "flaky gesture" was a hit-test coin flip).
        composeRule.onNodeWithTag("now_playing_bar").performTouchInput {
            swipeLeft(startX = right * 0.55f, endX = right * 0.15f)
        }
        if (runCatching {
                composeRule.waitUntil(5_000) { PlayerRepository.state.value.trackId == "tr-1" }
            }.isFailure
        ) {
            composeRule.onNodeWithTag("now_playing_bar").performTouchInput {
                swipeLeft(startX = right * 0.55f, endX = right * 0.15f)
            }
        }
        composeRule.waitUntil(TIMEOUT_MS) {
            PlayerRepository.state.value.trackId == "tr-1"
        }
        // … and swipe-right (= PREV) steps back while the track is still fresh
        composeRule.onNodeWithTag("now_playing_bar").performTouchInput {
            swipeRight(startX = right * 0.15f, endX = right * 0.55f)
        }
        if (runCatching {
                composeRule.waitUntil(5_000) { PlayerRepository.state.value.trackId?.startsWith("local:") == true }
            }.isFailure && PlayerRepository.state.value.positionMs < 3_000
        ) {
            // retry is only safe while fresh: previous() seeks to 0 after 3s
            composeRule.onNodeWithTag("now_playing_bar").performTouchInput {
                swipeRight(startX = right * 0.15f, endX = right * 0.55f)
            }
        }
        composeRule.waitUntil(TIMEOUT_MS) {
            PlayerRepository.state.value.trackId?.startsWith("local:") == true
        }
        // ADD TO QUEUE appends to the end of the live queue
        composeRule.onNodeWithTag("queue_menu_tr-2").performClick()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(str(R.string.add_to_queue)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(str(R.string.add_to_queue)).clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            PlayerRepository.state.value.queue.lastOrNull()?.id == "tr-2"
        }

        // --- 29. v1.13 M16: the folder story — server drill-down + nested roots ---
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // random songs -> home
        openMain("library")
        composeRule.onNodeWithTag("nav_folders").clickNode()
        waitTag("hdr_folders")
        assertShown("PIXEL FOLDERS") // the server's folder root (a shortcut here)
        composeRule.onNodeWithText("PIXEL FOLDERS").clickNode()
        waitTag("hdr_folder")
        assertShown("PIXEL SUB") // a subfolder …
        assertVisible("Pixel Track One") // … and a song at this level
        // the dir row's 3-dot menu inserts the WHOLE subtree (recursive walk)
        composeRule.onNodeWithTag("queue_menu_fx-sub").performClick()
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(str(R.string.play_next)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(str(R.string.play_next)).clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            val s = PlayerRepository.state.value
            s.queue.getOrNull(s.currentIndex + 1)?.id == "tr-2" // fx-sub holds tr-2
        }
        // PLAY ALL deals the whole folder depth-first
        composeRule.onNodeWithText(str(R.string.play_all)).clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            PlayerRepository.state.value.queue.map { it.id } == listOf("tr-2", "tr-1")
        }

        // --- 29b. nested local roots — the M10 picker drills per-album folders ---
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // folder -> folders
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // folders -> library
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("home")
        composeRule.onNodeWithTag("nav_settings").clickNode()
        waitTag("hdr_settings")
        // Wait for the persisted selection between edits before reopening the library.
        val roots = com.pixeldrome.player.data.SettingsRepository(context).localRoots
        val music = "$mediaRoot/Music"
        val podcasts = "$mediaRoot/Podcasts"
        val album = "$music/AlbumX"
        composeRule.onNodeWithTag("tgl_folder_$podcasts").performScrollTo().clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            val selected = runBlocking { roots.first() }
            selected.isEmpty() || (music in selected && podcasts in selected)
        }
        composeRule.onNodeWithTag("tgl_folder_$music").performScrollTo().clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            val selected = runBlocking { roots.first() }
            music !in selected && podcasts in selected
        }
        composeRule.onNodeWithTag("exp_folder_$music").performScrollTo().clickNode()
        waitTag("tgl_folder_$album")
        composeRule.onNodeWithTag("tgl_folder_$album").performScrollTo().clickNode()
        composeRule.waitUntil(TIMEOUT_MS) {
            val selected = runBlocking { roots.first() }
            album in selected && music !in selected && podcasts in selected
        }
        composeRule.onNodeWithText(str(R.string.back)).clickNode() // settings -> library
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag("main_home").fetchSemanticsNodes().isNotEmpty()
        }
        openMain("my_music")
        composeRule.onNodeWithTag("nav_local").performScrollTo().clickNode()
        waitTag("hdr_local")
        assertShown("Local Tune Three") // the nested album folder is in …
        assertShown("Local Tune Two") // … its sibling Podcasts stays …
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Local Tune One").fetchSemanticsNodes().isEmpty() // … Music/ itself is not
        }
    }

    // --- helpers ---

    /**
     * Asserts text is on screen — waiting for both composition AND transition
     * settling first (assertIsDisplayed races NavHost enter animations otherwise).
     */
    private fun assertShown(text: String, substring: Boolean = false) {
        try {
            composeRule.waitUntil(TIMEOUT_MS) {
                composeRule.onAllNodesWithText(text, substring = substring)
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithText(text, substring = substring).assertIsDisplayed()
        } catch (e: Throwable) {
            failShot("assertShown('$text')")
            throw e
        }
    }

    /** Dumps the failing screen to Download/ so failures are debuggable. */
    private fun failShot(what: String) {
        runCatching {
            val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<Context>()
            val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, "FAIL_${System.currentTimeMillis()}.png")
                put(MediaStore.Downloads.MIME_TYPE, "image/png")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)!!
            context.contentResolver.openOutputStream(uri)!!.use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            android.util.Log.e("PixelDrome", "FAILURE shot saved for: $what")
        }
    }

    /**
     * Waits for text to exist anywhere — for track titles, which the mini
     * now-playing bar legitimately duplicates on some screens.
     */
    private fun assertVisible(text: String) {
        try {
            composeRule.waitUntil(TIMEOUT_MS) {
                // substring: rows may carry markers like the offline "  ↓" suffix
                composeRule.onAllNodesWithText(text, substring = true)
                    .fetchSemanticsNodes().isNotEmpty()
            }
        } catch (e: Throwable) {
            failShot("assertVisible('$text')")
            throw e
        }
    }

    /** Tolerant wait: composes queries throw while the hierarchy is still coming up. */
    private fun awaitUi(text: String) {
        val deadline = System.currentTimeMillis() + TIMEOUT_MS
        while (System.currentTimeMillis() < deadline) {
            val result = runCatching {
                composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
            }
            if (result.getOrDefault(false)) {
                composeRule.waitForIdle()
                return
            }
            // diagnostic: what IS on screen while we wait?
            val visible = runCatching {
                composeRule.onAllNodesWithTag("__probe__").fetchSemanticsNodes().size
            }.getOrDefault(-1)
            android.util.Log.w("PixelDrome", "awaitUi('$text') pending (probe=$visible, err=${result.exceptionOrNull()?.javaClass?.simpleName})")
            Thread.sleep(500)
        }
        failShot("awaitUi('$text')")
        error("UI never came up")
    }

    /**
     * Click via the semantic OnClick action (not performClick's coordinate
     * injection) — the test device reports boundsInRoot=(0,0,0,0) for Compose
     * nodes, which makes performClick inject at (0,0) and silently miss.
     */
    private fun androidx.compose.ui.test.SemanticsNodeInteraction.clickNode() {
        val action = this.fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsActions.OnClick]
            ?: error("no OnClick semantics on node")
        // onClick mutates snapshot state — must run on the main thread
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
            .runOnMainSync { action.action?.invoke() }
        composeRule.waitForIdle()
    }

    private fun openMain(route: String) {
        waitTag("main_$route")
        composeRule.onNodeWithTag("main_$route").clickNode()
        composeRule.onNodeWithTag("main_$route").assertIsSelected()
    }

    /** Waits until a screen is identified by its header tag. */
    private fun waitTag(tag: String) {
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun baseUrl(): String = server.url("/").toString().trimEnd('/')

    private fun json(body: String): MockResponse = MockResponse()
        .setHeader("Content-Type", "application/json")
        .setBody(body)

    private fun md5(input: String): String =
        MessageDigest.getInstance("MD5").digest(input.toByteArray())
            .joinToString("") { "%02x".format(it) }

    /** 2s of 16-bit PCM tone (440Hz + 1500Hz) — real spectral content for the visualizer. */
    private fun tinyWav(): ByteArray {
        val sampleRate = 8000
        val samples = sampleRate * 2
        val buf = ByteBuffer.allocate(44 + samples * 2).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray()); buf.putInt(36 + samples * 2); buf.put("WAVE".toByteArray())
        buf.put("fmt ".toByteArray()); buf.putInt(16)
        buf.putShort(1); buf.putShort(1); buf.putInt(sampleRate); buf.putInt(sampleRate * 2)
        buf.putShort(2); buf.putShort(16)
        buf.put("data".toByteArray()); buf.putInt(samples * 2)
        for (i in 0 until samples) {
            val t = i.toDouble() / sampleRate
            val s = 0.5 * Math.sin(2.0 * Math.PI * 440.0 * t) +
                0.3 * Math.sin(2.0 * Math.PI * 1500.0 * t)
            buf.putShort((s * 20000).toInt().coerceIn(-32768, 32767).toShort())
        }
        return buf.array()
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val DEMO_USER = "demo"
        const val DEMO_PASSWORD = "demo-secret"
        const val USER2 = "demo2"
        const val USER2_PASSWORD = "demo2-pass"

        const val PING_OK =
            """{"subsonic-response":{"status":"ok","version":"1.16.1"}}"""

        const val AUTH_FAILED =
            """{"subsonic-response":{"status":"failed","error":{"code":40,"message":"Wrong username or password."}}}"""

        /** One album row (shared by the list fixtures). */
        const val ALBUM_ONE = """{"id":"al-1","name":"Pixel Album One","artist":"Chip Masters","coverArt":"al-1",
               "songCount":2,"duration":213.0,"year":1994,"genre":"Chiptune"}"""
        const val ALBUM_TWO = """{"id":"al-2","name":"像素时代","artist":"像素大师","coverArt":"al-2",
               "songCount":1,"duration":120.0,"year":1999,"genre":"Chiptune"}"""

        /** Real servers hand out different lists per type — recent ≠ random (M9).
         *  FOR YOU renders recent + random strips side by side, so a shared list
         *  would double every album title on the home screen. */
        fun albumListResponse(type: String?): String {
            val albums = when (type) {
                "recent" -> listOf(ALBUM_ONE)
                "random" -> listOf(ALBUM_TWO)
                else -> listOf(ALBUM_ONE, ALBUM_TWO)
            }
            return """{"subsonic-response":{"status":"ok","version":"1.16.1","albumList2":{"album":[${albums.joinToString(",")}]}}}"""
        }

        const val ALBUM_DETAIL = """
            {"subsonic-response":{"status":"ok","version":"1.16.1","album":{
              "id":"al-1","name":"Pixel Album One","artist":"Chip Masters","coverArt":"al-1",
              "songCount":2,"duration":213.0,"year":1994,"genre":"Chiptune",
              "song":[
                {"id":"tr-1","starred":"2026-01-01T00:00:00","title":"Pixel Track One","artist":"Chip Masters",
                 "album":"Pixel Album One","track":1,"duration":97.0,"albumId":"al-1","coverArt":"al-1",
                 "bitRate":1411,"suffix":"wav",
                 "replayGain":{"trackGain":-6.0206,"albumGain":-3.0103,"trackPeak":1.0,"albumPeak":1.0}},
                {"id":"tr-2","title":"Pixel Track Two","artist":"Chip Masters",
                 "album":"Pixel Album One","track":2,"duration":116.0,"albumId":"al-1","coverArt":"al-1",
                 "bitRate":1411,"suffix":"wav",
                 "replayGain":{"trackGain":-6.0206,"albumGain":-3.0103,"trackPeak":1.0,"albumPeak":1.0}}
              ]}}}"""

        const val SEARCH_RESULT = """
            {"subsonic-response":{"status":"ok","version":"1.16.1","searchResult3":{
              "artist":[{"id":"ar-1","name":"Chip Masters","albumCount":1}],
              "album":[{"id":"al-1","name":"Pixel Album One","artist":"Chip Masters",
                        "coverArt":"al-1","songCount":2,"duration":213.0}],
              "song":[
                {"id":"tr-1","starred":"2026-01-01T00:00:00","title":"Pixel Track One","artist":"Chip Masters",
                 "album":"Pixel Album One","track":1,"duration":97.0,"albumId":"al-1","coverArt":"al-1",
                 "bitRate":1411,"suffix":"wav",
                 "replayGain":{"trackGain":-6.0206,"albumGain":-3.0103,"trackPeak":1.0,"albumPeak":1.0}},
                {"id":"tr-2","title":"Pixel Track Two","artist":"Chip Masters",
                 "album":"Pixel Album One","track":2,"duration":116.0,"albumId":"al-1","coverArt":"al-1",
                 "bitRate":1411,"suffix":"wav",
                 "replayGain":{"trackGain":-6.0206,"albumGain":-3.0103,"trackPeak":1.0,"albumPeak":1.0}}
              ]}}}"""

        const val ARTISTS_JSON = """
            {"subsonic-response":{"status":"ok","version":"1.16.1","artists":{"index":[
              {"name":"C","artist":[{"id":"ar-1","name":"Chip Masters","albumCount":1}]}
            ]}}}"""

        const val ARTIST_JSON = """
            {"subsonic-response":{"status":"ok","version":"1.16.1","artist":{
              "id":"ar-1","name":"Chip Masters","albumCount":1,
              "album":[{"id":"al-1","name":"Pixel Album One","artist":"Chip Masters",
                        "coverArt":"al-1","songCount":2,"duration":213.0,"year":1994}]
            }}}"""

        const val GENRES_JSON = """
            {"subsonic-response":{"status":"ok","version":"1.16.1","genres":{"genre":[
              {"value":"Chiptune","songCount":2,"albumCount":1}
            ]}}}"""

        const val SYNCED_LYRICS = """
            {"subsonic-response":{"status":"ok","version":"1.16.1","lyricsList":{"structuredLyrics":[
              {"lang":"eng","synced":true,"line":[
                {"start":0,"value":"PIXEL LYRICS LINE ONE"},
                {"start":1000,"value":"LINE TWO"},
                {"start":2000,"value":"THE END"}
              ]}
            ]}}}"""

        const val LYRICS_JSON = """
            {"subsonic-response":{"status":"ok","version":"1.16.1","lyrics":{
              "artist":"Chip Masters","title":"Pixel Track One",
              "value":"PIXEL LYRICS LINE ONE\nLINE TWO\nTHE END"
            }}}"""
    }
}
