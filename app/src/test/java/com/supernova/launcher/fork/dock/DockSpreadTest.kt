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

    @Test
    fun aSpreadDockTakesTheWholeRowLessItsMargins() {
        // A 1080p TV box: the dock no longer stops at 1.35 x 1080 = 1458px.
        assertEquals(1920, DockSpread.rowWidth(window = 1920, sideMargin = 0))
        assertEquals(1890, DockSpread.rowWidth(window = 1920, sideMargin = 15))
    }

    @Test
    fun aSpreadDockNeverGoesBelowOnePixel() {
        assertEquals(1, DockSpread.rowWidth(window = 10, sideMargin = 20))
    }
}
