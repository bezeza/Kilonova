package com.supernova.launcher.fork.categories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoneSlotTest {

    private val layouts = listOf(
        TileSlots.small(), TileSlots.normal(0), TileSlots.normal(1), TileSlots.normal(2), TileSlots.normal(3),
        TileSlots.normal(CategoryOptions.ONE_AND_FIVE), TileSlots.double(), TileSlots.tall(), TileSlots.big(),
        TileSlots.half(), TileSlots.strip(4)
    )

    @Test
    fun theOneIconStandsInTheMiddleAndInsideTheTile() {
        for (slots in layouts) {
            val one = LoneSlot.of(slots)
            val width = TileSlots.contentWidth(slots)
            val top = TileSlots.nameShare(slots)
            val bottom = slots.maxOf { it.y + it.size }
            assertEquals(width / 2f, one.x + one.size / 2f, DELTA)
            assertEquals((top + bottom) / 2f, one.y + one.size / 2f, DELTA)
            assertTrue(one.x >= -DELTA && one.x + one.size <= width + DELTA)
            assertTrue(one.y >= top - DELTA && one.y + one.size <= bottom + DELTA)
        }
    }

    @Test
    fun itIsNeverSmallerThanTheLayoutsLargestIcon() {
        for (slots in layouts) {
            assertTrue(LoneSlot.of(slots).size >= slots.maxOf { it.size } - DELTA)
        }
    }

    @Test
    fun itIsLargeOnlyWhereTheLayoutHasLargeIcons() {
        for (slots in layouts) assertEquals(slots.any { it.large }, LoneSlot.of(slots).large)
    }

    private companion object {
        const val DELTA = 0.001f
    }
}
