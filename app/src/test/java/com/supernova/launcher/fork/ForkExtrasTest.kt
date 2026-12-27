package com.supernova.launcher.fork

import org.junit.Assert.assertEquals
import org.junit.Test

class ForkExtrasTest {

    @Test
    fun theSwitchesComeBackAsStored() {
        assertEquals(ForkExtras(), ForkExtras.decode(""))
        val some = ForkExtras(noPackPlates = false, compactRecents = true)
        assertEquals(some, ForkExtras.decode(some.encode()))
        val pictured = some.copy(dockPicture = "u1798000000000")
        assertEquals(pictured, ForkExtras.decode(pictured.encode()))
    }

    @Test
    fun theDateLooksSitBeforeThePicture() {
        val same = ForkExtras(dateLooks = listOf(2, 2, 2), dockPicture = "rain")
        assertEquals("002rain", same.encode())
        assertEquals(same, ForkExtras.decode(same.encode()))
        val apart = same.copy(dateLooks = listOf(0, 3, 1))
        assertEquals("00031rain", apart.encode())
        assertEquals(apart, ForkExtras.decode(apart.encode()))
        assertEquals(ForkExtras(dockPicture = "rain"), ForkExtras.decode("00rain"))
    }

    @Test
    fun theIslandsSitBeforeTheDateLooks() {
        val cut = ForkExtras(dockIslands = 3, dateLooks = listOf(2, 2, 2), dockPicture = "rain")
        assertEquals("00+32rain", cut.encode())
        assertEquals(cut, ForkExtras.decode(cut.encode()))
        assertEquals(ForkExtras(dockIslands = 2), ForkExtras.decode("00+2"))
    }
}
