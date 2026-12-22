package com.supernova.launcher.fork.categories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Moving an app on a category's screen; strings stand in for apps.
class CategoryMoveTest {

    private val shown = listOf("big1", "big2", "a", "b", "c")
    private val bands = CategoryMove.bands(shown, listOf("big2", "big1"))

    @Test
    fun theLargeIconsAreABandOfTheirOwn() {
        assertEquals(listOf("big1", "big2"), bands.big)
        assertEquals(listOf("a", "b", "c"), bands.small)
        assertEquals(bands.small, bands.of("b"))
        assertNull(bands.of("gone"))
    }

    @Test
    fun anAppMovesWithinItsBand() {
        assertEquals(listOf("b", "a", "c"), CategoryMove.moved(bands.small, "b", CategoryMove.Step.START))
        assertEquals(listOf("b", "a", "c"), CategoryMove.moved(bands.small, "b", CategoryMove.Step.UP))
        assertEquals(listOf("a", "c", "b"), CategoryMove.moved(bands.small, "b", CategoryMove.Step.DOWN))
        assertEquals(listOf("a", "c", "b"), CategoryMove.moved(bands.small, "b", CategoryMove.Step.END))
    }

    @Test
    fun theEdgesStayWhereTheyAre() {
        assertEquals(bands.small, CategoryMove.moved(bands.small, "a", CategoryMove.Step.UP))
        assertEquals(bands.small, CategoryMove.moved(bands.small, "c", CategoryMove.Step.DOWN))
        assertFalse(CategoryMove.canGoUp(bands.small, "a"))
        assertTrue(CategoryMove.canGoDown(bands.small, "a"))
        assertFalse(CategoryMove.canGoDown(bands.small, "c"))
        assertNull(CategoryMove.moved(bands.small, "gone", CategoryMove.Step.UP))
    }

    @Test
    fun anAppNoLongerShownKeepsItsPlaceInTheStoredLargeList() {
        val moved = CategoryMove.moved(bands.big, "big1", CategoryMove.Step.DOWN)!!
        assertEquals(listOf("big2", "big1", "old"), CategoryMove.storedBig(listOf("big2", "big1", "old"), moved))
    }
}
