package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Test

// The dock holds up to 15 icons with Big grid size on (a wide TV-box screen), 7 without.
class DockLimitTest {

    @Test
    fun theBigGridDockTakesFifteen() {
        assertEquals(15, GridLimits.DOCK_BIG)
        assertEquals(15, Pref.dockCount.clamped(15))
    }

    @Test
    fun aStoredCountAboveItIsHeldToFifteen() {
        assertEquals(15, Pref.dockCount.clamped(99))
    }

    @Test
    fun theNormalPickerStillStopsAtSeven() {
        assertEquals(7, GridLimits.DOCK)
    }

    @Test
    fun aCountBelowTheMinimumIsHeldToThree() {
        assertEquals(3, Pref.dockCount.clamped(1))
    }
}
