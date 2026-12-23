package com.pixeldrome.player.data.subsonic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Layer-1 unit tests: Subsonic token auth runs on the JVM, no device needed.
 */
class SubsonicAuthTest {

    @Test
    fun tokenIsMd5OfPasswordPlusSalt() {
        // md5("secret" + "abc123") — verified against md5sum
        assertEquals("f22ae4f5eacb35c993e910606a413410", SubsonicAuth.token("secret", "abc123"))
    }

    @Test
    fun tokenIsDeterministicPerSaltAndDiffersAcrossSalts() {
        assertEquals(SubsonicAuth.token("demo", "s4lt"), SubsonicAuth.token("demo", "s4lt"))
        assertNotEquals(SubsonicAuth.token("demo", "s4lt"), SubsonicAuth.token("demo", "s4lt2"))
    }

    @Test
    fun saltIsRandomAndCorrectLength() {
        val salt = SubsonicAuth.newSalt(12)
        assertEquals(12, salt.length)
        assertTrue(salt.all { it in 'a'..'z' || it in '0'..'9' })
    }

    @Test
    fun authParamsCarryProtocolFields() {
        val params = SubsonicAuth.authParams("demo", "demo")
        assertEquals("demo", params["u"])
        assertEquals(SubsonicAuth.API_VERSION, params["v"])
        assertEquals(SubsonicAuth.CLIENT_NAME, params["c"])
        assertEquals("json", params["f"])
        // token must verify against the salt it ships with
        assertEquals(SubsonicAuth.token("demo", params.getValue("s")), params["t"])
    }
}
