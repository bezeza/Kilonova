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
    fun aSmallTileOnATallCellHasMoreMiniatures() {
        assertNull(HomeSlots.small(300, 300))
        val slots = HomeSlots.small(300, 520)!!
        assertEquals(6, slots.size)
        assertEquals(0, TileSlots.largeCount(slots))
        assertEquals(1f, slots.last().y + slots.last().size, 0.001f)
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
}
