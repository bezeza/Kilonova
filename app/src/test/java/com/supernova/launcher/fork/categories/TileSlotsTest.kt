package com.supernova.launcher.fork.categories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Every tile layout has the icons it promises, inside the card and not on top of each other.
class TileSlotsTest {

    private val eps = 0.0001f

    private fun inside(slots: List<TileSlots.Slot>) = slots.all {
        it.x >= -eps && it.y >= -eps && it.x + it.size <= 1f + eps && it.y + it.size <= 1f + eps
    }

    private fun overlap(a: TileSlots.Slot, b: TileSlots.Slot): Boolean =
        a.x < b.x + b.size - eps && b.x < a.x + a.size - eps && a.y < b.y + b.size - eps && b.y < a.y + a.size - eps

    private fun noOverlap(slots: List<TileSlots.Slot>): Boolean {
        for (i in slots.indices) for (j in i + 1 until slots.size) if (overlap(slots[i], slots[j])) return false
        return true
    }

    @Test
    fun theUsualTileHasThreeLargeAndFourSmall() {
        val slots = TileSlots.normal(3)
        assertEquals(3, TileSlots.largeCount(slots))
        assertEquals(4, TileSlots.miniCount(slots))
    }

    @Test
    fun oneLargeTileHasOneLargeAndTwelveSmall() {
        val slots = TileSlots.normal(1)
        assertEquals(1, TileSlots.largeCount(slots))
        assertEquals(12, TileSlots.miniCount(slots))
    }

    @Test
    fun twoLargeTileHasTwoLargeAndEightSmall() {
        val slots = TileSlots.normal(2)
        assertEquals(2, TileSlots.largeCount(slots))
        assertEquals(8, TileSlots.miniCount(slots))
    }

    @Test
    fun aStripIsOneRowOfLargeIcons() {
        listOf(4, 5).forEach { count ->
            val slots = TileSlots.strip(count)
            assertEquals(count, TileSlots.largeCount(slots))
            assertEquals(0, TileSlots.miniCount(slots))
            assertEquals(count.toFloat(), TileSlots.contentWidth(slots), eps)
            assertTrue(slots.all { it.y == 0f && it.size == 1f })
        }
    }

    @Test
    fun aFullStripEndsInACornerOfFourSmallIcons() {
        listOf(4, 5, 6).forEach { count ->
            val slots = TileSlots.strip(count, count + 3)
            assertEquals(count - 1, TileSlots.largeCount(slots))
            assertEquals(4, TileSlots.miniCount(slots))
            assertEquals(count.toFloat(), TileSlots.contentWidth(slots), eps)
            assertTrue(slots.all { it.x + it.size <= count + eps && it.y + it.size <= 1f + eps })
        }
        assertEquals(5, TileSlots.largeCount(TileSlots.strip(5, 5)))
        assertEquals(0, TileSlots.miniCount(TileSlots.strip(5, 5)))
    }

    @Test
    fun aHalfTileIsOneRowOfTwoLargeIcons() {
        val slots = TileSlots.half()
        assertEquals(2, TileSlots.largeCount(slots))
        assertEquals(0, TileSlots.miniCount(slots))
        assertEquals(2f, TileSlots.contentWidth(slots), eps)
        assertTrue(slots.all { it.y == 0f && it.size == 1f })
    }

    @Test
    fun noLargeTileIsThreeByThreeSmall() {
        val slots = TileSlots.normal(0)
        assertEquals(0, TileSlots.largeCount(slots))
        assertEquals(9, TileSlots.miniCount(slots))
    }

    @Test
    fun aSmallTileIsTwoByTwoSmall() {
        val slots = TileSlots.small()
        assertEquals(0, TileSlots.largeCount(slots))
        assertEquals(4, TileSlots.miniCount(slots))
    }

    @Test
    fun everyLayoutStaysInsideTheCard() {
        listOf(TileSlots.normal(3), TileSlots.normal(2), TileSlots.normal(1), TileSlots.normal(0), TileSlots.small())
            .forEach {
            assertTrue(inside(it))
        }
    }

    @Test
    fun noLayoutPutsTwoIconsOnTopOfEachOther() {
        listOf(TileSlots.normal(3), TileSlots.normal(1), TileSlots.normal(0), TileSlots.small()).forEach {
            assertTrue(noOverlap(it))
        }
    }

    @Test
    fun theLargeIconsComeFirstInTheOrderOfTheSlots() {
        assertTrue(TileSlots.normal(3).take(3).all { it.large })
    }

    @Test
    fun appsFillTheLargeSlotsThenTheSmallOnes() {
        val tile = CategoryLayout.tile((1..20).toList(), TileSlots.normal(1))
        assertEquals(listOf(1), tile.large)
        assertEquals((2..13).toList(), tile.mini)
        assertEquals(7, tile.hidden)
    }

    @Test
    fun aNoLargeTileTakesNineAppsAndLeavesTheRest() {
        val tile = CategoryLayout.tile((1..12).toList(), TileSlots.normal(0))
        assertTrue(tile.large.isEmpty())
        assertEquals(9, tile.mini.size)
        assertEquals(3, tile.hidden)
    }

    @Test
    fun aDoubleTileHasSevenLargeAndAFourSmallCorner() {
        val slots = TileSlots.double()
        assertEquals(7, TileSlots.largeCount(slots))
        assertEquals(4, TileSlots.miniCount(slots))
        assertTrue(slots.take(7).all { it.large })
    }

    @Test
    fun aDoubleTileRunsTwoHeightsAcrossAndStaysOneHigh() {
        val slots = TileSlots.double()
        assertEquals(2f, TileSlots.contentWidth(slots), eps)
        assertTrue(slots.all { it.x >= -eps && it.y >= -eps && it.x + it.size <= 2f + eps })
        assertTrue(slots.all { it.y + it.size <= 1f + eps })
        assertTrue(noOverlap(slots))
    }

    @Test
    fun aSquareTileRunsOneHeightAcross() {
        assertEquals(1f, TileSlots.contentWidth(TileSlots.normal(3)), eps)
    }

    @Test
    fun aDoubleTileTakesTheFirstSevenAppsLargeAndTheNextFourSmall() {
        val tile = CategoryLayout.tile((1..20).toList(), TileSlots.double())
        assertEquals((1..7).toList(), tile.large)
        assertEquals((8..11).toList(), tile.mini)
        assertEquals(9, tile.hidden)
    }

    @Test
    fun aBigTileHasFifteenLargeAndAFourSmallCorner() {
        val slots = TileSlots.big()
        assertEquals(15, TileSlots.largeCount(slots))
        assertEquals(4, TileSlots.miniCount(slots))
        assertTrue(slots.take(15).all { it.large })
    }

    @Test
    fun aBigTileIsASquareAndItsIconsStayInsideAndApart() {
        val slots = TileSlots.big()
        assertEquals(1f, TileSlots.contentWidth(slots), eps)
        assertTrue(inside(slots))
        assertTrue(noOverlap(slots))
    }

    @Test
    fun aBigTileTakesTheFirstFifteenAppsLargeAndTheNextFourSmall() {
        val tile = CategoryLayout.tile((1..30).toList(), TileSlots.big())
        assertEquals((1..15).toList(), tile.large)
        assertEquals((16..19).toList(), tile.mini)
        assertEquals(11, tile.hidden)
    }

    @Test
    fun aTallTileHasSevenLargeAndAFourSmallCorner() {
        val slots = TileSlots.tall()
        assertEquals(7, TileSlots.largeCount(slots))
        assertEquals(4, TileSlots.miniCount(slots))
        assertTrue(slots.take(7).all { it.large })
    }

    @Test
    fun aTallTileRunsAHalfHeightAcrossAndStaysInsideAndApart() {
        val slots = TileSlots.tall()
        assertEquals(0.5f, TileSlots.contentWidth(slots), eps)
        assertTrue(inside(slots))
        assertTrue(noOverlap(slots))
    }

    @Test
    fun aSmallTileKeepsAStripOnTopForItsName() {
        val slots = TileSlots.small()
        assertEquals(TileSlots.SMALL_NAME, TileSlots.nameShare(slots), eps)
        assertTrue(slots.all { it.y >= TileSlots.SMALL_NAME - eps })
        assertTrue(inside(slots))
        assertTrue(noOverlap(slots))
    }

    @Test
    fun theOtherTilesKeepNoStripForAName() {
        val layouts = listOf(TileSlots.normal(3), TileSlots.normal(1), TileSlots.normal(0))
        (layouts + listOf(TileSlots.double(), TileSlots.tall(), TileSlots.big()))
            .forEach { assertEquals(0f, TileSlots.nameShare(it), eps) }
    }

    @Test
    fun oneAndFiveHasOneBigIconFourThatLaunchAndACorner() {
        val slots = TileSlots.of(CategoryOptions(large = CategoryOptions.ONE_AND_FIVE))
        assertEquals(5, TileSlots.largeCount(slots))
        assertEquals(4, TileSlots.miniCount(slots))
        assertEquals(2f / 3f, slots.first().size, eps)
        assertTrue(slots.drop(1).take(4).all { it.large && it.size == 1f / 3f })
        assertEquals(1f, TileSlots.contentWidth(slots), eps)
        assertTrue(inside(slots))
        assertTrue(noOverlap(slots))
    }

    @Test
    fun oneAndFiveIsKeptAndAStripReadsItAsFour() {
        val options = mapOf("a" to CategoryOptions(large = CategoryOptions.ONE_AND_FIVE))
        val back = CategoryOptionsStore.decode(CategoryOptionsStore.encode(options))
        assertEquals(CategoryOptions.ONE_AND_FIVE, back.getValue("a").large)
        assertEquals(4, CategoryOptions.stripCount(CategoryOptions.ONE_AND_FIVE))
    }

    @Test
    fun aStripOfSixKeepsItsChoiceAndFitsSixIcons() {
        val options = mapOf("a" to CategoryOptions(large = CategoryOptions.STRIP_SIX))
        val back = CategoryOptionsStore.decode(CategoryOptionsStore.encode(options))
        assertEquals(CategoryOptions.STRIP_SIX, back.getValue("a").large)
        assertEquals(6, CategoryOptions.stripCount(CategoryOptions.STRIP_SIX))
        assertEquals(CategoryOptions.STRIP_SIX, CategoryOptions.stripValue(CategoryOptions.STRIP_SIX))
        assertEquals(4, CategoryOptions.stripValue(3))
        val slots = TileSlots.of(CategoryOptions(size = CategorySize.STRIP, large = CategoryOptions.STRIP_SIX))
        assertEquals(6, TileSlots.largeCount(slots))
        assertTrue(noOverlap(slots))
    }

    @Test
    fun theCornerOfOneAndFiveReachesByItsSmallCells() {
        val slots = TileSlots.normal(CategoryOptions.ONE_AND_FIVE)
        val geometry = CardGeometry({ slots }, { 0 })
        val side = 1000
        val ref = geometry.reference(side, side)
        val corner = geometry.cornerTarget(side, side)!!
        val start = geometry.left(side, side) + (ref * 2f / 3f).toInt()
        assertEquals(start - (ref / 3 * TileGeometry.CORNER_REACH).toInt(), corner.left)
    }

    @Test
    fun oneAndFiveOnATallerHomeCardStaysThreeByThree() {
        val options = CategoryOptions(large = CategoryOptions.ONE_AND_FIVE)
        assertEquals(null, HomeSlots.grid(options, 2, 400, 580))
        assertEquals(4 to 5, HomeSlots.grid(CategoryOptions(), 2, 400, 580))
        assertEquals(4 to 5, HomeSlots.grid(options, 2, 400, 580, own = true))
    }

    @Test
    fun aSmallTileOfOneOrTwoAppsShowsThemLargeUnderItsName() {
        val small = CategoryOptions(size = CategorySize.SMALL)
        for (apps in 1..2) {
            val slots = TileSlots.of(small, apps)
            assertEquals(apps, TileSlots.largeCount(slots))
            assertEquals(0, TileSlots.miniCount(slots))
            assertTrue(inside(slots))
            assertTrue(noOverlap(slots))
            assertEquals(TileSlots.SMALL_NAME, TileSlots.nameShare(slots), eps)
            // Larger than the small icons a small tile has otherwise.
            assertTrue(slots.all { it.size > TileSlots.small().first().size })
        }
    }

    @Test
    fun aSmallTileOfMoreAppsOrNoneKeepsItsCorner() {
        val small = CategoryOptions(size = CategorySize.SMALL)
        for (apps in listOf(0, 3, 9)) {
            val slots = TileSlots.of(small, apps)
            assertEquals(0, TileSlots.largeCount(slots))
            assertEquals(4, TileSlots.miniCount(slots))
        }
        // Other sizes do not change with the count.
        assertEquals(3, TileSlots.largeCount(TileSlots.of(CategoryOptions(), 1)))
    }

    @Test
    fun aBigTileKeepsItsCellsUnlessLargeIconsAreChosen() {
        val usual = CategoryOptions(size = CategorySize.WIDE)
        assertEquals(TileSlots.double().size, TileSlots.of(usual).size)
        val one = TileSlots.of(usual.copy(large = CategoryOptions.BIG_BASE + 1))
        assertEquals("one of two by two, three cells, and the corner", 1 + 3, TileSlots.largeCount(one))
        assertEquals(1f, one.first().size, 0.001f)
        assertEquals(2f, TileSlots.contentWidth(one), 0.001f)
        assertTrue(noOverlap(one))
        val two = TileSlots.of(usual.copy(large = CategoryOptions.BIG_BASE + 2))
        assertEquals(2, two.size)
        assertEquals(TileSlots.tall().size, TileSlots.of(CategoryOptions(size = CategorySize.TALL)).size)
        val tall = TileSlots.of(CategoryOptions(size = CategorySize.TALL, large = CategoryOptions.BIG_BASE + 1))
        assertEquals(0.5f, tall.first().size, 0.001f)
        assertEquals(0.5f, TileSlots.contentWidth(tall), 0.001f)
        assertTrue(noOverlap(tall))
        val four = TileSlots.of(CategoryOptions(size = CategorySize.LARGE, large = CategoryOptions.BIG_BASE + 4))
        assertEquals(4, four.size)
        assertTrue(four.all { it.size == 0.5f } && inside(four) && noOverlap(four))
    }

    @Test
    fun aBigTileOffersNoneOneTwoAndTheLargestFour() {
        assertEquals(listOf(10, 11, 12), CategoryOptions.bigChoices(CategorySize.WIDE))
        assertEquals(listOf(10, 11, 12, 14), CategoryOptions.bigChoices(CategorySize.LARGE))
        assertTrue(CategoryOptions.bigChoices(CategorySize.NORMAL).isEmpty())
        assertEquals("three of a normal tile reads as none", 0, CategoryOptions.bigCount(3))
        assertEquals("four kept from a big tile shows as two on a wide one", 12,
            CategoryOptions.bigShown(CategorySize.WIDE, 14))
    }
}
