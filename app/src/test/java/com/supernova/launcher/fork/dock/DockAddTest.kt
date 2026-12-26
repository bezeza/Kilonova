package com.supernova.launcher.fork.dock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DockAddTest {

    @Test
    fun theFirstFreePlaceIsTaken() {
        assertEquals(0, DockAdd.freeRank(emptySet(), 3))
        assertEquals(1, DockAdd.freeRank(setOf(0, 2), 3))
        assertNull(DockAdd.freeRank(setOf(0, 1, 2), 3))
    }
}
