package com.pixeldrome.player.data.subsonic

import java.security.MessageDigest

/**
 * Subsonic token authentication:
 *   salt  = random string
 *   token = md5(password + salt)
 * sent as query params on every request: u, t, s, v, c, f.
 */
object SubsonicAuth {

    const val API_VERSION = "1.16.1"
    const val CLIENT_NAME = "PixelDrome"

    private const val SALT_CHARS = "abcdefghijklmnopqrstuvwxyz0123456789"

    fun newSalt(length: Int = 12): String = buildString(length) {
        repeat(length) { append(SALT_CHARS.random()) }
    }

    fun token(password: String, salt: String): String = (password + salt).md5()

    /** Auth query params for one request (fresh salt each call). */
    fun authParams(username: String, password: String): Map<String, String> {
        val salt = newSalt()
        return mapOf(
            "u" to username,
            "t" to token(password, salt),
            "s" to salt,
            "v" to API_VERSION,
            "c" to CLIENT_NAME,
            "f" to "json",
        )
    }
}

fun String.md5(): String =
    MessageDigest.getInstance("MD5")
        .digest(toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
