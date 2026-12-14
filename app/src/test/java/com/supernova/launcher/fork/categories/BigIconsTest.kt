package com.supernova.launcher.fork.categories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// The apps chosen as a category's large icons: they lead it whatever its sort, as many as its tile shows, and they
// come back with a backup.
class BigIconsTest {

    // Strings stand in for apps; "by use" puts the longest name first.
    private val apps = listOf("mail", "calendar", "notes", "drive", "chat")
    private val orderings = Orderings<String>(
        alphabetical = { list -> list.sorted() },
        byUse = { list -> list.sortedByDescending { it.length } },
        keyOf = { it }
    )

    private fun order(sort: CategorySort, big: List<String>) =
        CategoryOrder.apply(apps, sort, emptyList(), orderings, big)

    @Test
    fun theChosenAppsLeadUnderEverySort() {
        val big = listOf("chat", "drive")
        CategorySort.entries.forEach { sort ->
            assertEquals(sort.name, big, order(sort, big).take(2))
        }
    }

    @Test
    fun theRestKeepTheirSort() {
        val byUse = order(CategorySort.FREQUENCY, listOf("chat"))
        assertEquals(listOf("chat", "calendar", "notes", "drive", "mail"), byUse)
        assertEquals(listOf("notes", "calendar", "chat", "drive", "mail"), order(CategorySort.ALPHA, listOf("notes")))
    }

    @Test
    fun anAppNoLongerInTheCategoryIsPassedOver() {
        assertEquals(listOf("drive", "mail"), order(CategorySort.DRAWER, listOf("gone", "drive")).take(2))
    }

    @Test
    fun withNoneChosenTheSortIsAsBefore() {
        assertEquals(apps.sorted(), order(CategorySort.ALPHA, emptyList()))
    }

    @Test
    fun aTileOffersAsManyAsItShows() {
        assertEquals(3, CategoryOptions().bigSlots)
        assertEquals(2, CategoryOptions(large = 2).bigSlots)
        assertEquals(5, CategoryOptions(large = CategoryOptions.ONE_AND_FIVE).bigSlots)
        assertEquals(5, CategoryOptions(size = CategorySize.STRIP, large = 5).bigSlots)
        assertEquals(4, CategoryOptions(size = CategorySize.STRIP).bigSlots)
        assertEquals(2, CategoryOptions(size = CategorySize.HALF).bigSlots)
        assertEquals(7, CategoryOptions(size = CategorySize.WIDE).bigSlots)
        assertEquals(15, CategoryOptions(size = CategorySize.LARGE).bigSlots)
        // All small: the usual three, shown once the tile is made bigger.
        assertEquals(3, CategoryOptions(size = CategorySize.SMALL).bigSlots)
        assertEquals(3, CategoryOptions(large = 0).bigSlots)
    }

    @Test
    fun makingOneLargePutsItFirstAndPushesTheLastOut() {
        val two = CategoryOptions(large = 2, big = listOf("mail", "notes"))
        assertEquals(listOf("chat", "mail"), two.withBig("chat").big)
        // One already large moves to the front, no copy.
        assertEquals(listOf("notes", "mail"), two.withBig("notes").big)
        assertEquals(listOf("mail"), two.withoutBig("notes").big)
    }

    @Test
    fun theChoiceIsStoredAndReadBack() {
        val raw = CategoryOptionsStore.encode(
            mapOf("Робота" to CategoryOptions(CategorySort.FREQUENCY, big = listOf("0/a/A", "0/b/B")))
        )
        val back = CategoryOptionsStore.decode(raw).getValue("Робота")
        assertEquals(listOf("0/a/A", "0/b/B"), back.big)
        assertEquals(CategorySort.FREQUENCY, back.sort)
    }

    @Test
    fun aChoiceAloneIsNotTheDefaultAndIsKept() {
        val options = CategoryOptions(big = listOf("0/a/A"))
        assertFalse(options.isDefault)
        assertTrue(CategoryOptionsStore.encode(mapOf("x" to options)).contains("0/a/A"))
    }

    @Test
    fun aBackupFromBeforeTheChoiceReadsWithNone() {
        val back = CategoryOptionsStore.decode("""{"Музика":{"sort":"MANUAL","size":"STRIP","large":5}}""")
        assertTrue(back.getValue("Музика").big.isEmpty())
        assertEquals(CategorySort.MANUAL, back.getValue("Музика").sort)
    }

    @Test
    fun aChangeOfAnotherOptionKeepsTheChoice() {
        val raw = CategoryOptionsStore.encode(mapOf("Ігри" to CategoryOptions(big = listOf("0/g/G"))))
        val ids = listOf("Ігри")
        val updated = CategoryOptionsStore.update(raw, "Ігри", ids) { it.copy(sort = CategorySort.ALPHA) }
        val moved = CategoryOptionsStore.updateTiles(updated, mapOf("Ігри" to TileChange(null, 0, 2)), ids)
        assertEquals(listOf("0/g/G"), CategoryOptionsStore.decode(moved).getValue("Ігри").big)
    }

    @Test
    fun aRepeatedKeyIsReadOnce() {
        val back = CategoryOptionsStore.decode("""{"x":{"big":["0/a/A","0/a/A","0/b/B"]}}""")
        assertEquals(listOf("0/a/A", "0/b/B"), back.getValue("x").big)
    }
}
