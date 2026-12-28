package com.pixeldrome.player.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okio.Buffer
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val PKG = "com.pixeldrome.player"

/**
 * M12: collects the baseline profile from the real journey — cold start →
 * login (on-device fake Navidrome) → browse → play — so release builds AOT-
 * compile the paths daily use actually touches. Generated on an API 34
 * emulator (collection needs 33+); startup itself is measured on the
 * reference device (see docs/ROADMAP.md M12).
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun startupJourney() {
        val server = fakeNavidrome()
        server.start()
        try {
            rule.collect(packageName = PKG, maxIterations = 5) {
                    // every iteration starts logged out — later iterations would
                    // otherwise boot straight into the library with no setup screen
                    device.executeShellCommand("pm clear $PKG")
                    pressHome()
                    startActivityAndWait() // cold start → CRT boot → setup screen
                    println("GENSTEP launched")
                    device.wait(Until.hasObject(By.text("PRESS START")), 20_000)
                    println("GENSTEP setup visible")

                    // login against the fake server (the three setup fields)
                    val fields = device.findObjects(By.clazz("android.widget.EditText"))
                    check(fields.size >= 3) { "setup fields not found (${fields.size})" }
                    fields[0].text = "http://127.0.0.1:${server.port}"
                    fields[1].text = "demo"
                    fields[2].text = "demo"
                    println("GENSTEP fields filled")
                    device.findObject(By.text("PRESS START")).click()
                    println("GENSTEP login clicked")
                    Thread.sleep(4_000)

                    // browse: the FOR YOU home renders — flings compile the lazy lists
                    val forYou = device.wait(Until.hasObject(By.text("FOR YOU")), 20_000)
                    check(forYou) { "FOR YOU never appeared; reqs=$seenRequests; UI=${device.textDump()}" }
                    device.findObject(By.scrollable(true))?.let {
                        it.fling(Direction.DOWN)
                        it.fling(Direction.UP)
                    }

                    // play: album card → detail → track — drives the Media3 pipeline
                    val album = device.wait(Until.findObject(By.text("Pixel Album One")), 20_000)
                    checkNotNull(album) { "album card not found; reqs=$seenRequests; UI=${device.textDump()}" }
                    album.click()
                    val track = device.wait(Until.findObject(By.text("Pixel Track One")), 20_000)
                    checkNotNull(track) { "track row not found" }
                    track.click()
                    device.wait(Until.hasObject(By.textContains("Chip Masters")), 10_000)
            }
        } finally {
            server.shutdown()
        }
    }
}


/** All visible text, for exception messages (the JUnit report carries it home). */
private fun androidx.test.uiautomator.UiDevice.textDump(): String = runCatching {
    findObjects(androidx.test.uiautomator.By.text(java.util.regex.Pattern.compile(".*")))
        .joinToString(" | ") { "${it.className}=${it.text}" }
}.getOrDefault("<dump failed>")

/* ---------------------- on-device fake Navidrome ---------------------- */

private val seenRequests = java.util.Collections.synchronizedList(mutableListOf<String>())

private fun fakeNavidrome(): MockWebServer {
    val server = MockWebServer()
    server.dispatcher = object : Dispatcher() {
        override fun dispatch(request: RecordedRequest): MockResponse {
            val path = request.path.orEmpty()
            seenRequests += path
            return when {
                "getAlbumList" in path -> json(ALBUM_LIST)
                "getAlbum?" in path -> json(ALBUM_DETAIL)
                "getRandomSongs" in path -> json(RANDOM_SONGS)
                "getCoverArt" in path -> MockResponse().setBody(Buffer().write(ByteArray(64)))
                "stream" in path -> MockResponse()
                    .setHeader("Content-Type", "audio/wav")
                    .setBody(Buffer().write(tinyWav()))
                else -> json()
            }
        }
    }
    return server
}

private fun json(body: String = ""): MockResponse = MockResponse()
    .setHeader("Content-Type", "application/json")
    .setBody(
        "{\"subsonic-response\":{\"status\":\"ok\",\"version\":\"1.16.1\"" +
            (if (body.isEmpty()) "" else ",$body") + "}}",
    )

private val SONGS = """
    {"id":"tr-1","title":"Pixel Track One","artist":"Chip Masters","album":"Pixel Album One","track":1,"duration":2.0,"albumId":"al-1","coverArt":"al-1","bitRate":1411,"suffix":"wav"},
    {"id":"tr-2","title":"Pixel Track Two","artist":"Chip Masters","album":"Pixel Album One","track":2,"duration":2.0,"albumId":"al-1","coverArt":"al-1","bitRate":1411,"suffix":"wav"}"""

private val ALBUM_LIST =
    """"albumList2":{"album":[{"id":"al-1","name":"Pixel Album One","artist":"Chip Masters","coverArt":"al-1","songCount":2,"duration":4}]}"""

private val RANDOM_SONGS = """"randomSongs":{"song":[$SONGS]}"""

private val ALBUM_DETAIL =
    """"album":{"id":"al-1","name":"Pixel Album One","artist":"Chip Masters","coverArt":"al-1","songCount":2,"duration":4,"song":[$SONGS]}"""

private fun tinyWav(): ByteArray {
    val sampleRate = 8000
    val samples = sampleRate / 2
    val buf = java.nio.ByteBuffer.allocate(44 + samples * 2)
        .order(java.nio.ByteOrder.LITTLE_ENDIAN)
    buf.put("RIFF".toByteArray()); buf.putInt(36 + samples * 2); buf.put("WAVE".toByteArray())
    buf.put("fmt ".toByteArray()); buf.putInt(16)
    buf.putShort(1); buf.putShort(1); buf.putInt(sampleRate); buf.putInt(sampleRate * 2)
    buf.putShort(2); buf.putShort(16)
    buf.put("data".toByteArray()); buf.putInt(samples * 2)
    repeat(samples) { buf.putShort(0) }
    return buf.array()
}
