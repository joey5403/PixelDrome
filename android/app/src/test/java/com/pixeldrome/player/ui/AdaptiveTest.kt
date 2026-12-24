package com.pixeldrome.player.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class AdaptiveTest {

    @Test
    fun phonesGetTwoColumns() {
        assertEquals(2, albumGridColumns(360))
        assertEquals(2, albumGridColumns(411))
    }

    @Test
    fun tabletsGetMoreColumns() {
        assertEquals(3, albumGridColumns(533))
        assertEquals(5, albumGridColumns(800))
    }

    @Test
    fun columnCountIsCapped() {
        assertEquals(6, albumGridColumns(2000))
        assertEquals(2, albumGridColumns(0))
    }
}
