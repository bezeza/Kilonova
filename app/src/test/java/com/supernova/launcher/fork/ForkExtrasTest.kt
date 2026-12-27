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
    fun theDateLookSitsBeforeThePictureOnlyWhenChosen() {
        val dated = ForkExtras(dateLook = 2, dockPicture = "rain")
        assertEquals("002rain", dated.encode())
        assertEquals(dated, ForkExtras.decode(dated.encode()))
        assertEquals(ForkExtras(dockPicture = "rain"), ForkExtras.decode("00rain"))
    }
}
