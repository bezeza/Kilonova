package com.supernova.launcher.fork.categories

import org.junit.Assert.assertEquals
import org.junit.Test

// Where the tile of a category made from a long press on an empty place goes.
class NewCategorySpotTest {

    private val normal = Footprint(2, 2)

    private fun p(id: String, col: Int, row: Int, w: Int = 2, h: Int = 2) = Placed(id, col, row, w, h)

    @Test
    fun theCellHeldIsUsedWhenTheTileFitsThere() {
        assertEquals(2 to 0, NewCategorySpot.pick(listOf(p("a", 0, 0)), 2 to 0, normal))
    }

    @Test
    fun theColumnIsPulledLeftToStayInsideTheGrid() {
        assertEquals(2 to 0, NewCategorySpot.pick(emptyList(), 3 to 0, normal))
    }

    @Test
    fun aCellTooCloseToATileGoesToTheFirstFreePlace() {
        val items = listOf(p("a", 0, 0), p("b", 2, 0, 2, 1))
        assertEquals(2 to 1, NewCategorySpot.pick(items, 1 to 0, normal))
    }

    @Test
    fun noTileIsMoved() {
        val items = listOf(p("a", 0, 0), p("b", 2, 0))
        val spot = NewCategorySpot.pick(items, 0 to 0, normal)
        assertEquals(0 to 2, spot)
    }
}
