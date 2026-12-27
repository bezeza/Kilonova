package com.supernova.launcher.fork.dock

import org.junit.Assert.assertEquals
import org.junit.Test

class DockIslandsTest {

    @Test
    fun cutsBetweenTheGroups() {
        assertEquals(emptyList<Int>(), DockIslands.cuts(4, 1))
        assertEquals(emptyList<Int>(), DockIslands.cuts(1, 3))
        assertEquals(listOf(2), DockIslands.cuts(4, 2))
        assertEquals(listOf(2), DockIslands.cuts(5, 2))
        assertEquals(listOf(1, 3), DockIslands.cuts(4, 3))
        assertEquals(listOf(1), DockIslands.cuts(2, 3))
    }
}
