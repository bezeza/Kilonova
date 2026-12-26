package com.supernova.launcher.fork.categories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// A big home tile's apps spread over its whole card.
class HomeSpreadTest {

    private fun spread(apps: Int, width: Int, height: Int, big: Int = 0, label: Int = 0) =
        HomeSpread.of(apps, big, width, height, minCell = 110, maxCell = 400, labelPx = label)

    @Test
    fun fortyAppsOnATallCardTakeTheBiggestIcons() {
        // His «Ігри» on a phone: five across and eight down, not six across with the foot empty.
        val layout = spread(40, 870, 1440)!!
        assertEquals(5 to 8, layout.cols to layout.rows)
        assertEquals(40, layout.slots.size)
        assertEquals(174f / 1440f, layout.slots.first().size, 0.001f)
    }

    @Test
    fun theRoomLeftIsSharedBetweenTheRows() {
        val layout = spread(40, 870, 1440)!!
        val first = layout.slots.first()
        val last = layout.slots.last()
        val above = first.y
        val below = 1f - (last.y + last.size)
        assertEquals("as much room over the first row as under the last", above, below, 0.002f)
    }

    @Test
    fun namesShowWhereTheRowsHaveRoomForThem() {
        assertNotNull(spread(12, 870, 1440, label = 40)!!.labelWidth)
        assertNull("icons too small once names take their room", spread(40, 870, 1180, label = 200)!!.labelWidth)
        assertNull("no line, no names", spread(12, 870, 1440)!!.labelWidth)
    }

    @Test
    fun aFewAppsAreNoBiggerThanAHomeCell() {
        val layout = spread(2, 870, 1440)!!
        assertEquals(400f / 1440f, layout.slots.first().size, 0.001f)
    }

    @Test
    fun tooManyAppsEndInACornerOfSmallOnes() {
        val layout = spread(200, 870, 1440)!!
        assertEquals(7 to 13, layout.cols to layout.rows)
        assertEquals(4, TileSlots.miniCount(layout.slots))
        assertEquals(7 * 13 - 1, TileSlots.largeCount(layout.slots))
    }

    @Test
    fun bigIconsTakeFourCellsAndNothingLiesOverAnother() {
        val layout = spread(20, 870, 1440, big = 3)!!
        val slots = layout.slots
        slots.forEachIndexed { index, a ->
            slots.drop(index + 1).forEach { b ->
                val apart = a.x + a.size <= b.x + 0.001f || b.x + b.size <= a.x + 0.001f ||
                    a.y + a.size <= b.y + 0.001f || b.y + b.size <= a.y + 0.001f
                assertTrue(apart)
            }
        }
        assertTrue(slots.first().size > slots.last().size * 1.5f)
    }

    @Test
    fun aNarrowCardAskedForBigIconsStillShowsItsApps() {
        // Room for two across and two down: an icon of two by two cells would be all the card.
        val slots = spread(9, 300, 300, big = 3)!!.slots
        assertEquals(3, TileSlots.largeCount(slots))
        assertEquals(4, TileSlots.miniCount(slots))
    }

    @Test
    fun threeAppsOnATallCardStandTwoOverOneInTheMiddle() {
        val layout = spread(3, 380, 600, label = 45)!!
        assertEquals(2 to 2, layout.cols to layout.rows)
        val last = layout.slots.last()
        assertEquals(380f / 600f / 2, last.x + last.size / 2, 0.001f)
        assertNotNull(layout.labelWidth)
    }

    @Test
    fun iconsGiveUpSomeSizeForTheirNames() {
        val named = spread(7, 360, 580, label = 45)!!
        assertNotNull(named.labelWidth)
    }

    @Test
    fun aLoneRowIsLeftForTheCardToCentre() {
        assertEquals(0f, spread(2, 870, 300)!!.slots.first().x, 0.001f)
    }

    @Test
    fun noAppsKeepTheOldGrid() {
        assertNull(spread(0, 870, 1440))
    }
}
