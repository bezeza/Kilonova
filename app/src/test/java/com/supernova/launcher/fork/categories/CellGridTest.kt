package com.supernova.launcher.fork.categories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// The mosaic's rules: where tiles stand, what a drop and a resize do to the others, holes, compacting.
class CellGridTest {

    private fun p(id: String, col: Int, row: Int, w: Int = 1, h: Int = 1) = Placed(id, col, row, w, h)

    private fun noOverlaps(items: List<Placed>) {
        for (i in items.indices) for (j in i + 1 until items.size) {
            assertFalse("${items[i]} overlaps ${items[j]}", CellGrid.overlaps(items[i], items[j]))
        }
    }

    @Test
    fun tilesSideBySideDoNotOverlapAndOnesOnTopOfEachOtherDo() {
        assertFalse(CellGrid.overlaps(p("a", 0, 0, 2, 2), p("b", 2, 0, 2, 2)))
        assertFalse(CellGrid.overlaps(p("a", 0, 0, 2, 2), p("b", 0, 2, 2, 2)))
        assertTrue(CellGrid.overlaps(p("a", 0, 0, 2, 2), p("b", 1, 1, 2, 2)))
    }

    private fun square(prefix: String, col: Int, row: Int) = listOf(
        p("${prefix}1", col, row), p("${prefix}2", col + 1, row),
        p("${prefix}3", col, row + 1), p("${prefix}4", col + 1, row + 1)
    )

    @Test
    fun fourSmallTilesInASquareAreABlockWhicheverOfThemYouAsk() {
        val items = square("s", 2, 0) + p("n", 0, 0, 2, 2)
        listOf("s1", "s2", "s3", "s4").forEach { id ->
            assertEquals(listOf("s1", "s2", "s3", "s4"), CellGrid.block(items, id).map { it.id })
        }
    }

    @Test
    fun aSmallTileWithoutAFullSquareIsNoBlockAndNeitherIsABigOne() {
        val items = listOf(p("a", 0, 0), p("b", 1, 0), p("c", 0, 1), p("n", 2, 0, 2, 2))
        assertTrue(CellGrid.block(items, "a").isEmpty())
        assertTrue(CellGrid.block(items, "n").isEmpty())
        assertTrue(CellGrid.block(items, "missing").isEmpty())
    }

    @Test
    fun aBlockDoesNotNeedToStandOnEvenCells() {
        val items = square("s", 1, 1)
        assertEquals(4, CellGrid.block(items, "s4").size)
    }

    @Test
    fun aBlockDroppedMovesAsOneAndPushesWhatIsInItsWay() {
        val items = square("s", 0, 0) + p("n", 2, 0, 2, 2) + p("m", 0, 2, 2, 2)
        val out = CellGrid.dropGroup(items, setOf("s1", "s2", "s3", "s4"), 0, 2)
        noOverlaps(out)
        assertEquals(p("s1", 0, 2), out.first { it.id == "s1" })
        assertEquals(p("s4", 1, 3), out.first { it.id == "s4" })
        assertEquals(p("m", 0, 4, 2, 2), out.first { it.id == "m" })
        assertEquals(p("n", 2, 0, 2, 2), out.first { it.id == "n" })
    }

    @Test
    fun aBlockIsKeptInsideTheGridWhenDroppedBeyondItsEdges() {
        val items = square("s", 0, 0)
        val right = CellGrid.dropGroup(items, setOf("s1", "s2", "s3", "s4"), 9, 0)
        assertEquals(2, right.minOf { it.col })
        assertEquals(3, right.maxOf { it.col })
        val left = CellGrid.dropGroup(square("s", 2, 0), setOf("s1", "s2", "s3", "s4"), -9, -9)
        assertEquals(0, left.minOf { it.col })
        assertEquals(0, left.minOf { it.row })
    }

    @Test
    fun aTileDroppedOnFreeCellsMovesAndNothingElseDoes() {
        val items = listOf(p("a", 0, 0, 2, 2), p("b", 2, 0, 2, 2))
        val out = CellGrid.drop(items, "b", 2, 4)
        assertEquals(p("b", 2, 4, 2, 2), out.first { it.id == "b" })
        assertEquals(p("a", 0, 0, 2, 2), out.first { it.id == "a" })
    }

    @Test
    fun aTileDroppedOnAnotherPushesItDown() {
        val items = listOf(p("a", 0, 0, 2, 2), p("b", 2, 0, 2, 2), p("c", 0, 2, 2, 2))
        val out = CellGrid.drop(items, "c", 0, 0)
        assertEquals(p("c", 0, 0, 2, 2), out.first { it.id == "c" })
        assertEquals(p("a", 0, 2, 2, 2), out.first { it.id == "a" })
        assertEquals(p("b", 2, 0, 2, 2), out.first { it.id == "b" })
        noOverlaps(out)
    }

    @Test
    fun theTilesPushedDownPushOthersDownInTurn() {
        val items = listOf(p("a", 0, 0, 2, 2), p("b", 0, 2, 2, 2), p("c", 0, 4, 2, 2), p("d", 2, 0, 2, 2))
        val out = CellGrid.drop(items, "d", 0, 0)
        assertEquals(listOf(0, 2, 4, 6), listOf("d", "a", "b", "c").map { id -> out.first { it.id == id }.row })
        noOverlaps(out)
    }

    @Test
    fun aTileDraggedOntoOneOfItsSizeChangesPlacesWithIt() {
        val items = listOf(p("a", 0, 0, 2, 2), p("b", 2, 0, 2, 2), p("c", 0, 2, 2, 2))
        for ((col, row) in listOf(0 to 0, 0 to 1)) {
            val out = CellSwap.drop(items, "c", col, row)
            assertEquals(p("c", 0, 0, 2, 2), out.first { it.id == "c" })
            assertEquals(p("a", 0, 2, 2, 2), out.first { it.id == "a" })
            assertEquals(p("b", 2, 0, 2, 2), out.first { it.id == "b" })
            noOverlaps(out)
        }
    }

    @Test
    fun noSwapWithAnotherSizeOrTwoTilesOrACorner() {
        val sizes = listOf(p("w", 0, 0, 4, 2), p("a", 0, 2, 2, 2))
        assertEquals(CellGrid.drop(sizes, "a", 0, 0), CellSwap.drop(sizes, "a", 0, 0))
        val two = listOf(p("a", 0, 0, 2, 2), p("b", 2, 0, 2, 2), p("c", 0, 2, 2, 2))
        assertEquals(CellGrid.drop(two, "c", 1, 0), CellSwap.drop(two, "c", 1, 0))
        val corner = listOf(p("a", 0, 4, 2, 2), p("b", 2, 0, 2, 2))
        assertEquals(CellGrid.drop(corner, "b", 1, 3), CellSwap.drop(corner, "b", 1, 3))
    }

    @Test
    fun aTileLiftedBetweenTwoDoesNotThrowThemFarDown() {
        val items = listOf(p("a", 0, 0, 2, 2), p("b", 2, 0, 2, 2), p("c", 1, 2, 2, 2))
        for (row in 0..1) {
            val out = CellSwap.drop(items, "c", 1, row)
            assertEquals(listOf(0, 2, 2), listOf("c", "a", "b").map { id -> out.first { it.id == id }.row })
            noOverlaps(out)
        }
    }

    @Test
    fun aDroppedTileIsKeptInsideTheGrid() {
        val items = listOf(p("a", 0, 0, 2, 2))
        assertEquals(2, CellGrid.drop(items, "a", 3, 0).first().col)
        assertEquals(0, CellGrid.drop(items, "a", -5, -3).first().let { it.col + it.row })
    }

    @Test
    fun aWideTileDroppedInTheRightColumnIsPulledLeftToFit() {
        val items = listOf(p("w", 0, 0, 4, 2))
        assertEquals(0, CellGrid.drop(items, "w", 3, 1).first().col)
    }

    @Test
    fun droppingAnUnknownTileChangesNothing() {
        val items = listOf(p("a", 0, 0))
        assertEquals(items, CellGrid.drop(items, "zzz", 1, 1))
    }

    @Test
    fun aTileMadeBiggerPushesTheOnesItNowCoversDown() {
        val items = listOf(p("a", 0, 0, 2, 2), p("b", 2, 0, 2, 2), p("c", 0, 2, 2, 2))
        val out = CellGrid.resize(items, "a", Footprint(4, 2))
        assertEquals(p("a", 0, 0, 4, 2), out.first { it.id == "a" })
        assertEquals(p("b", 2, 2, 2, 2), out.first { it.id == "b" })
        // c is not under what a covers now, and b went down beside it, not onto it.
        assertEquals(p("c", 0, 2, 2, 2), out.first { it.id == "c" })
        noOverlaps(out)
    }

    @Test
    fun aTileMadeSmallerLeavesAHoleAndNothingMoves() {
        val items = listOf(p("a", 0, 0, 2, 2), p("b", 2, 0, 2, 2), p("c", 0, 2, 2, 2))
        val out = CellGrid.resize(items, "a", Footprint(1, 1))
        assertEquals(p("a", 0, 0, 1, 1), out.first { it.id == "a" })
        assertEquals(p("c", 0, 2, 2, 2), out.first { it.id == "c" })
    }

    @Test
    fun aTileMadeWideAtTheRightIsPulledLeft() {
        val out = CellGrid.resize(listOf(p("a", 2, 0, 2, 2)), "a", Footprint(4, 2))
        assertEquals(p("a", 0, 0, 4, 2), out.first())
    }

    @Test
    fun compactingPullsTilesUpInTheirColumnsAndClosesTheHoles() {
        val items = listOf(p("a", 0, 0, 2, 2), p("b", 0, 5, 2, 2), p("c", 2, 3, 2, 2))
        val out = CellGrid.compact(items)
        assertEquals(p("b", 0, 2, 2, 2), out.first { it.id == "b" })
        assertEquals(p("c", 2, 0, 2, 2), out.first { it.id == "c" })
        noOverlaps(out)
    }

    @Test
    fun compactingWhatHasNoHolesChangesNothing() {
        val items = listOf(p("a", 0, 0, 2, 2), p("b", 2, 0, 2, 2), p("c", 0, 2, 4, 2))
        assertEquals(items, CellGrid.compact(items))
    }

    @Test
    fun theFirstFreeCellIsFoundRowAfterRowLeftToRight() {
        val items = listOf(p("a", 0, 0, 2, 2), p("b", 3, 0))
        assertEquals(2 to 0, CellGrid.firstFree(items, Footprint(1, 1)))
        assertEquals(2 to 1, CellGrid.firstFree(items, Footprint(2, 2)))
        assertEquals(0 to 2, CellGrid.firstFree(items, Footprint(4, 1)))
    }

    @Test
    fun theOrderIsReadingOrder() {
        val items = listOf(p("c", 0, 2), p("b", 2, 0), p("a", 0, 0), p("d", 1, 2))
        assertEquals(listOf("a", "b", "c", "d"), CellGrid.order(items))
    }

    @Test
    fun tilesWithCellsStandInThemAndAnUnplacedOneTakesTheFirstFreeCell() {
        val entries = listOf(
            Entry("a", CategorySize.NORMAL, 0, 4),
            Entry("b", CategorySize.SMALL, 3, 0),
            Entry("n", CategorySize.NORMAL)
        )
        val out = CellGrid.arrange(entries)
        assertEquals(p("a", 0, 4, 2, 2), out.first { it.id == "a" })
        assertEquals(p("b", 3, 0), out.first { it.id == "b" })
        assertEquals(p("n", 0, 0, 2, 2), out.first { it.id == "n" })
        noOverlaps(out)
    }

    @Test
    fun cellsThatClashAreSettledNotKept() {
        val entries = listOf(Entry("a", CategorySize.NORMAL, 0, 0), Entry("b", CategorySize.NORMAL, 1, 1))
        noOverlaps(CellGrid.arrange(entries))
    }

    @Test
    fun cellsOutsideTheGridAreBroughtInside() {
        val out = CellGrid.arrange(listOf(Entry("a", CategorySize.WIDE, 3, 1)))
        assertEquals(p("a", 0, 1, 4, 2), out.first())
    }

    @Test
    fun onAWideScreenTheTilesStandInReadingOrderWhateverCellsWereKept() {
        val entries = listOf(
            Entry("b", CategorySize.NORMAL, 2, 0),
            Entry("a", CategorySize.NORMAL, 0, 0),
            Entry("c", CategorySize.NORMAL, 0, 2)
        )
        val out = CellGrid.arrange(entries, columns = 6)
        val cells = listOf("a", "b", "c").map { id -> out.first { it.id == id }.let { it.col to it.row } }
        assertEquals(listOf(0 to 0, 2 to 0, 4 to 0), cells)
    }

    @Test
    fun tilesMoveUpIntoWhatAnEmptiedOneLeft() {
        val gone = listOf(Placed("gone", 0, 0, 2, 2))
        val beside = Placed("beside", 2, 0, 2, 2)
        val below = Placed("below", 0, 2, 2, 2)
        val lower = Placed("lower", 0, 4, 2, 2)
        val out = CellGrid.closeUp(listOf(beside, below, lower), gone)
        assertEquals(listOf(beside, below.copy(row = 0), lower.copy(row = 2)), out)
    }

    @Test
    fun tilesMoveUpUnderAFrequentTileThatIsStillEmpty() {
        val own = CategoryOptions(size = CategorySize.LARGE, col = 0, row = 0)
        val rest = CellGrid.leftBelow("frequent", own, own.shownFor(empty = true, note = true))
        val tiles = listOf(Placed("frequent", 0, 0, 4, 1), Placed("a", 0, 4, 2, 2), Placed("b", 2, 4, 2, 2))
        val out = CellGrid.closeUp(tiles, listOfNotNull(rest))
        assertEquals(listOf(tiles[0], tiles[1].copy(row = 1), tiles[2].copy(row = 1)), out)
        assertEquals(null, CellGrid.leftBelow("frequent", own, own))
    }

    @Test
    fun emptyCellsLeftOnPurposeStay() {
        val tiles = listOf(Placed("a", 2, 0, 2, 2), Placed("b", 0, 3, 4, 2))
        assertEquals(tiles, CellGrid.closeUp(tiles, emptyList()))
        // Only the emptied tile's two rows close; the row left empty under it stays.
        val out = CellGrid.closeUp(listOf(Placed("b", 0, 3, 4, 2)), listOf(Placed("gone", 0, 0, 4, 2)))
        assertEquals(listOf(Placed("b", 0, 3, 4, 2)), out)
    }

    @Test
    fun aWideGridKeepsTheCellsTilesWerePutInThere() {
        val entries = listOf(
            Entry("a", CategorySize.NORMAL, 4, 0),
            Entry("b", CategorySize.STRIP, 0, 2)
        )
        val out = CellGrid.arrange(entries, columns = 6).associateBy { it.id }
        assertEquals(4 to 0, out.getValue("a").col to out.getValue("a").row)
        assertEquals(0 to 2, out.getValue("b").col to out.getValue("b").row)
    }

    @Test
    fun theThinFrequentTileRunsTheWholeWidthOfAWideGrid() {
        val a = com.supernova.launcher.fork.frequent.FrequentTile.ID
        val entries = listOf(Entry(a, CategorySize.STRIP), Entry("b", CategorySize.NORMAL))
        assertEquals(6, CellGrid.arrange(entries, columns = 6).first { it.id == a }.w)
        assertEquals(4, CellGrid.arrange(entries).first { it.id == a }.w)
    }
}
