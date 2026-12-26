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
}
