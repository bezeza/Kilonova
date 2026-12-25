package com.supernova.launcher.fork

import org.junit.Assert.assertEquals
import org.junit.Test

class ForkExtrasTest {

    @Test
    fun theSwitchesComeBackAsStored() {
        assertEquals(ForkExtras(), ForkExtras.decode(""))
        val some = ForkExtras(noPackPlates = false, compactRecents = true)
        assertEquals(some, ForkExtras.decode(some.encode()))
    }
}
