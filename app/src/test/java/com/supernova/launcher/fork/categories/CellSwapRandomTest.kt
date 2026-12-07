package com.supernova.launcher.fork.categories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

// Many mosaics at random: whatever is dragged anywhere, no tile is lost, resized, outside or over another.
class CellSwapRandomTest {

    private val sizes = listOf(1 to 1, 2 to 1, 2 to 2, 4 to 1, 4 to 2, 2 to 4, 4 to 4)

    private fun mosaic(random: Random): List<Placed> {
        var out = emptyList<Placed>()
        repeat(random.nextInt(1, 10)) { index ->
            val (w, h) = sizes[random.nextInt(sizes.size)]
            val col = random.nextInt(0, CellGrid.COLUMNS - w + 1)
            val tile = Placed("t$index", col, random.nextInt(0, 12), w, h)
            if (out.none { CellGrid.overlaps(it, tile) }) out = out + tile
        }
        return out
    }

    @Test
    fun aDragNeverLosesResizesOrOverlapsATile() {
        val random = Random(1)
        repeat(20_000) {
            val items = mosaic(random)
            val id = items[random.nextInt(items.size)].id
            val col = random.nextInt(-2, 6)
            val row = random.nextInt(-2, 20)
            val out = CellSwap.drop(items, id, col, row)
            val what = "$id to $col,$row in $items gave $out"
            assertEquals(what, items.map { Triple(it.id, it.w, it.h) }.toSet(),
                out.map { Triple(it.id, it.w, it.h) }.toSet())
            assertTrue(what, out.all { it.col >= 0 && it.right <= CellGrid.COLUMNS && it.row >= 0 })
            out.forEachIndexed { i, a ->
                out.drop(i + 1).forEach { b -> assertTrue(what, !CellGrid.overlaps(a, b)) }
            }
        }
    }

    @Test
    fun aTilePutBackWhereItWasChangesNothing() {
        val random = Random(2)
        repeat(5_000) {
            val items = mosaic(random).sortedWith(compareBy({ it.row }, { it.col }))
            val tile = items[random.nextInt(items.size)]
            assertEquals(items, CellSwap.drop(items, tile.id, tile.col, tile.row))
        }
    }
}
