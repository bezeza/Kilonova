package com.supernova.launcher.fork.categories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// The categories' options in one preference: read leniently, defaults left out.
class CategoryOptionsStoreTest {

    @Test
    fun nothingStoredIsNoOptions() {
        assertTrue(CategoryOptionsStore.decode("").isEmpty())
    }

    @Test
    fun anUnreadableValueIsNoOptionsNotACrash() {
        assertTrue(CategoryOptionsStore.decode("{not json").isEmpty())
        assertTrue(CategoryOptionsStore.decode("[1,2]").isEmpty())
    }

    @Test
    fun optionsRoundTrip() {
        val games = CategoryOptions(CategorySort.ALPHA, hidden = true)
        val ai = CategoryOptions(CategorySort.FREQUENCY)
        val raw = CategoryOptionsStore.encode(mapOf("Ігри" to games, "ШІ" to ai))
        val back = CategoryOptionsStore.decode(raw)
        assertEquals(CategorySort.ALPHA, back.getValue("Ігри").sort)
        assertTrue(back.getValue("Ігри").hidden)
        assertEquals(CategorySort.FREQUENCY, back.getValue("ШІ").sort)
        assertFalse(back.getValue("ШІ").hidden)
    }

    @Test
    fun anUnknownSortNameReadsAsTheDrawers() {
        val back = CategoryOptionsStore.decode("""{"Ігри":{"sort":"SPIRAL","hidden":true}}""")
        assertEquals(CategorySort.DRAWER, back.getValue("Ігри").sort)
        assertTrue(back.getValue("Ігри").hidden)
    }

    @Test
    fun aFieldAFutureBuildAddsIsIgnored() {
        val back = CategoryOptionsStore.decode("""{"Ігри":{"sort":"ALPHA","hidden":false,"size":"WIDE"}}""")
        assertEquals(CategorySort.ALPHA, back.getValue("Ігри").sort)
    }

    @Test
    fun aCategorySetBackToDefaultsLeavesNoTrace() {
        assertEquals("", CategoryOptionsStore.encode(mapOf("Ігри" to CategoryOptions())))
    }

    @Test
    fun updateChangesOneCategoryAndKeepsTheOthers() {
        val first = CategoryOptionsStore.update("", "Ігри", listOf("Ігри", "ШІ")) { it.copy(hidden = true) }
        val ids = listOf("Ігри", "ШІ")
        val second = CategoryOptionsStore.update(first, "ШІ", ids) { it.copy(sort = CategorySort.MANUAL) }
        val back = CategoryOptionsStore.decode(second)
        assertTrue(back.getValue("Ігри").hidden)
        assertEquals(CategorySort.MANUAL, back.getValue("ШІ").sort)
    }

    @Test
    fun updateDropsCategoriesThatAreGone() {
        val first = CategoryOptionsStore.update("", "Старе", listOf("Старе")) { it.copy(hidden = true) }
        val second = CategoryOptionsStore.update(first, "Ігри", listOf("Ігри")) { it.copy(hidden = true) }
        assertEquals(setOf("Ігри"), CategoryOptionsStore.decode(second).keys)
    }

    @Test
    fun sizeAndLargeCountRoundTrip() {
        val raw = CategoryOptionsStore.encode(
            mapOf("Ігри" to CategoryOptions(size = CategorySize.WIDE), "ШІ" to CategoryOptions(large = 0))
        )
        val back = CategoryOptionsStore.decode(raw)
        assertEquals(CategorySize.WIDE, back.getValue("Ігри").size)
        assertEquals(3, back.getValue("Ігри").large)
        assertEquals(0, back.getValue("ШІ").large)
        assertEquals(CategorySize.NORMAL, back.getValue("ШІ").size)
    }

    @Test
    fun anOldValueWithoutSizeReadsAsNormalWithThreeLarge() {
        val back = CategoryOptionsStore.decode("""{"Ігри":{"sort":"ALPHA","hidden":false}}""")
        assertEquals(CategorySize.NORMAL, back.getValue("Ігри").size)
        assertEquals(3, back.getValue("Ігри").large)
    }

    @Test
    fun aLargeCountThatIsNotThreeOneOrZeroReadsAsThree() {
        val back = CategoryOptionsStore.decode("""{"Ігри":{"large":8,"hidden":true}}""")
        assertEquals(3, back.getValue("Ігри").large)
    }

    @Test
    fun anUnknownSizeReadsAsNormal() {
        val back = CategoryOptionsStore.decode("""{"Ігри":{"size":"HUGE","hidden":true}}""")
        assertEquals(CategorySize.NORMAL, back.getValue("Ігри").size)
    }

    @Test
    fun aTileColourRoundTripsAndAnUnknownOneIsTheUsualTint() {
        val raw = CategoryOptionsStore.encode(mapOf("Робота" to CategoryOptions(tint = "blue")))
        assertEquals("blue", CategoryOptionsStore.decode(raw).getValue("Робота").tint)
        val unknown = CategoryOptionsStore.decode("""{"Робота":{"tint":"ultraviolet","hidden":true}}""")
        assertEquals(TileTint.NONE, unknown.getValue("Робота").tint)
        // The usual tint is a default: nothing is written for it.
        assertEquals("", CategoryOptionsStore.encode(mapOf("Робота" to CategoryOptions(tint = TileTint.NONE))))
    }

    @Test
    fun aTileColourMakesTheCardThatColourAndNoneKeepsTheUsualOne() {
        assertEquals(0x1234, TileTint.cardColor(TileTint.NONE, 0x1234))
        assertEquals(0x42A5F5, TileTint.cardColor("blue", 0) and 0xFFFFFF)
        assertTrue(TileTint.cardColor("blue", 0) ushr 24 > 0)
    }

    @Test
    fun anEmptyCategoryShowsAsOneCellAndKeepsItsOwnSize() {
        val normal = CategoryOptions(size = CategorySize.LARGE, col = 0, row = 2)
        val shown = normal.shownFor(empty = true)
        assertEquals(CategorySize.SMALL, shown.size)
        assertEquals(0, shown.col)
        assertEquals(2, shown.row)
        assertEquals(CategorySize.LARGE, normal.shownFor(empty = false).size)
        assertEquals(CategorySize.STRIP, normal.shownFor(empty = true, note = true).size)
        assertEquals(CategorySize.LARGE, normal.shownFor(empty = false, note = true).size)
    }

    @Test
    fun aBigTilesLargeIconsAreKeptAndNineIsNot() {
        val back = CategoryOptionsStore.decode("""{"Ігри":{"size":"LARGE","large":14},"Ще":{"large":9}}""")
        assertEquals(14, back.getValue("Ігри").large)
        assertEquals(3, back.getValue("Ще").large)
    }

    @Test
    fun aTileKeepsAColourFromThePalette() {
        val stored = mapOf("a" to CategoryOptions(tint = "#1a2b3c:v"))
        assertEquals(stored, CategoryOptionsStore.decode(CategoryOptionsStore.encode(stored)))
        assertEquals(0x1A2B3C, TileTint.cardColor("#1a2b3c:v", 0) and 0xFFFFFF)
        assertEquals("#42a5f5", TileTint.code("blue"))
    }
}
