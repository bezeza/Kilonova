package com.supernova.launcher.fork.categories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WobbleTest {

    @Test
    fun aBiggerTileTurnsLess() {
        assertTrue(Wobble.angle(1000, 4f) < Wobble.angle(500, 4f))
    }

    @Test
    fun aTinyTileTurnsNoMoreThanTheLimit() {
        assertEquals(1.3f, Wobble.angle(50, 4f), 0.001f)
    }

    @Test
    fun aTileNotMeasuredYetStandsStill() {
        assertEquals(0f, Wobble.angle(0, 4f), 0f)
    }
}
