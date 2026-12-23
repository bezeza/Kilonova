package com.supernova.launcher.fork.dock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class DockBarInsetTest {

    @Test
    fun aGentleCornerNeedsNoRoom() {
        assertEquals(0f, DockJoin.barInset(36f, 28f, 8f), 0f)
        assertEquals(0f, DockJoin.barInset(0f, 28f, 8f), 0f)
    }

    // The bar's corner circle then touches the plate's from inside.
    @Test
    fun aRoundCornerLeavesTheBarJustInside() {
        val inset = DockJoin.barInset(60f, 28f, 8f)
        assertTrue(inset > 0f)
        assertEquals(60f - 28f, hypot(60f - (inset + 28f), 60f - (8f + 28f)), 0.01f)
    }
}
