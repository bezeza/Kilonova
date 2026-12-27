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

    @Test
    fun anEmptySlotGetsNoIslandOfItsOwn() {
        val gapAtTheEnd = listOf(true, true, true, true, false)
        assertEquals(listOf(0..0, 1..2, 3..3), DockIslands.spans(gapAtTheEnd, 3))
        assertEquals(listOf(0..1, 2..3), DockIslands.spans(gapAtTheEnd, 2))
        assertEquals(listOf(0..0, 2..4), DockIslands.spans(listOf(true, false, true, false, true), 2))
        assertEquals(emptyList<IntRange>(), DockIslands.spans(listOf(false, false), 3))
    }
}
