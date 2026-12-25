package com.supernova.launcher.fork.categories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// The icons of a home tile on a grid with tall cells.
class HomeSlotsTest {

    private fun normal(large: Int = 3) = CategoryOptions(size = CategorySize.NORMAL, large = large)

    @Test
    fun aTallCardGetsMoreRowsAndASquareOneKeepsItsLayout() {
        assertEquals(4 to 6, HomeSlots.grid(normal(), 2, 500, 800))
        assertNull(HomeSlots.grid(normal(), 2, 500, 500))
        assertNull(HomeSlots.grid(normal(), 2, 500, 560))
        assertNull(HomeSlots.grid(CategoryOptions(size = CategorySize.SMALL), 1, 200, 600))
        assertNull(HomeSlots.grid(CategoryOptions(size = CategorySize.TALL), 2, 500, 1000))
    }

    @Test
    fun theLargeIconsStandOnTopAndEveryOtherCellLaunches() {
        val slots = HomeSlots.of(4, 6, 1, 10)
        assertEquals("one large and the twenty other cells", 21, TileSlots.largeCount(slots))
        assertEquals(0, TileSlots.miniCount(slots))
        assertEquals(2f / 6f, slots.first().size, 0.001f)
        assertEquals(4f / 6f, TileSlots.contentWidth(slots), 0.001f)
    }

    @Test
    fun appsLeftOverGetACornerInTheLastCell() {
        val slots = HomeSlots.of(4, 6, 0, 40)
        assertEquals(23, TileSlots.largeCount(slots))
        assertEquals(4, TileSlots.miniCount(slots))
        val corner = slots.last()
        assertEquals(1f, corner.y + corner.size, 0.001f)
        assertEquals(4f / 6f, corner.x + corner.size, 0.001f)
    }

    @Test
    fun noSlotsLieOverOneAnother() {
        for (large in 0..3) {
            val slots = HomeSlots.of(4, 5, large, 99)
            slots.forEachIndexed { index, a ->
                slots.drop(index + 1).forEach { b ->
                    val apart = a.x + a.size <= b.x + 0.001f || b.x + b.size <= a.x + 0.001f ||
                        a.y + a.size <= b.y + 0.001f || b.y + b.size <= a.y + 0.001f
                    assertTrue("large=$large", apart)
                }
            }
        }
    }

    @Test
    fun onlyAsManyLargeIconsAsHaveRoom() {
        assertEquals("one row has no room for two by two", 4, TileSlots.largeCount(HomeSlots.of(4, 1, 3, 4)))
        assertEquals(1f / 1f, HomeSlots.of(4, 1, 3, 4).first().size, 0.001f)
        assertEquals(2 + 4, TileSlots.largeCount(HomeSlots.of(4, 3, 3, 4)))
    }

    @Test
    fun cellsOfItsOwnAlwaysTakeTheGrid() {
        assertEquals(6 to 6, HomeSlots.grid(normal(), 3, 600, 600, own = true))
        assertEquals(6 to 1, HomeSlots.grid(normal(), 3, 900, 100, own = true))
    }

    @Test
    fun aSmallTileOfThreeShowsOneLargeOverTwoAllLaunching() {
        val slots = HomeSlots.small(3, 300, 390)
        assertEquals(3, TileSlots.largeCount(slots))
        assertEquals(2f / 3f, slots.first().size, 0.001f)
        assertEquals(1f, slots.maxOf { it.y + it.size }, 0.001f)
    }

    @Test
    fun aSmallTileOfManyTakesAsManyRowsOfMiniaturesAsItHolds() {
        assertEquals(4, HomeSlots.small(9, 300, 300).size)
        assertEquals(6, HomeSlots.small(9, 300, 520).size)
        assertEquals(4, HomeSlots.small(0, 0, 0).size)
    }

    @Test
    fun aStripOfMoreIconsThanCellsKeepsItsRowOfThatMany() {
        val six = CategoryOptions(size = CategorySize.STRIP, large = CategoryOptions.STRIP_SIX)
        assertNull("six icons on four cells", HomeSlots.grid(six, 4, 800, 300))
        assertEquals(6, TileSlots.largeCount(TileSlots.of(six)))
        val five = CategoryOptions(size = CategorySize.STRIP, large = 5)
        assertNull(HomeSlots.grid(five, 4, 800, 300))
        val four = CategoryOptions(size = CategorySize.STRIP, large = 4)
        assertEquals(8 to 3, HomeSlots.grid(four, 4, 800, 300))
    }

    @Test
    fun aBigTileWithLargeIconsKeepsTheDrawersPicture() {
        val wide = CategoryOptions(size = CategorySize.WIDE, large = CategoryOptions.BIG_BASE + 1)
        assertNull(HomeSlots.grid(wide, 4, 800, 600))
        assertEquals(8 to 6, HomeSlots.grid(CategoryOptions(size = CategorySize.WIDE), 4, 800, 600))
    }

    @Test
    fun aBigTileShrinksItsGridToItsAppsSoTheIconsGrow() {
        // A five-cell-wide tile, ten half cells across and thirteen down: forty apps, no large ones, take seven rows
        // of six rather than four rows of ten at the top.
        assertEquals(6 to 7, HomeSlots.fit(10 to 13, 5, 0, 40))
        // Nine apps would fit three across, but an icon is at most a home cell: five across, in the top two rows.
        assertEquals(5 to 6, HomeSlots.fit(10 to 13, 5, 0, 9))
        // More apps than the grid holds keep the grid, and the corner of small ones.
        assertEquals(10 to 13, HomeSlots.fit(10 to 13, 5, 0, 200))
        // No apps yet (the Frequent tile) keeps it too.
        assertEquals(10 to 13, HomeSlots.fit(10 to 13, 5, 0, 0))
    }

    @Test
    fun largeIconsTakeFourCellsWhenTheGridShrinks() {
        val (cols, rows) = HomeSlots.fit(10 to 13, 5, 2, 20)
        val slots = HomeSlots.of(cols, rows, 2, 20)
        assertTrue(slots.size >= 20)
        assertEquals(2, slots.count { it.size > 1f / rows + 0.001f })
    }
}
