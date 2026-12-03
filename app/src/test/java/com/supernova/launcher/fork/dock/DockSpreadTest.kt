package com.supernova.launcher.fork.dock

import org.junit.Assert.assertEquals
import org.junit.Test

class DockSpreadTest {

    @Test
    fun emptySlotsStepAsideOnlyWhenSpreading() {
        val filled = listOf(true, false, true, false)
        assertEquals(filled, DockSpread.visible(filled, spread = true))
        assertEquals(listOf(true, true, true, true), DockSpread.visible(filled, spread = false))
    }

    @Test
    fun anEmptyDockKeepsItsSlots() {
        assertEquals(listOf(true, true), DockSpread.visible(listOf(false, false), spread = true))
    }
}
