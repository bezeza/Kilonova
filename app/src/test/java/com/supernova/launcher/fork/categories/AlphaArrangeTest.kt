package com.supernova.launcher.fork.categories

import com.supernova.launcher.fork.frequent.FrequentTile
import java.text.Collator
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class AlphaArrangeTest {

    private val ru = Collator.getInstance(Locale.forLanguageTag("ru"))

    private fun tile(id: String, name: String, size: CategorySize = CategorySize.NORMAL) =
        AlphaArrange.Named(id, name, size)

    @Test
    fun tilesReadInTheOrderOfTheirNames() {
        val cells = AlphaArrange.cells(
            listOf(tile("g", "Игры"), tile("b", "банк"), tile("s", "Связь"), tile("a", "Авто")), 4, ru
        )
        assertEquals(listOf("a", "b", "g", "s"), CellGrid.order(cells))
    }

    @Test
    fun frequentLeadsAndOtherAppsCloses() {
        val cells = AlphaArrange.cells(
            listOf(tile(OTHER_APPS_ID, "Другое"), tile("a", "Авто"), tile(FrequentTile.ID, "Частые")), 4, ru
        )
        assertEquals(listOf(FrequentTile.ID, "a", OTHER_APPS_ID), CellGrid.order(cells))
    }

    @Test
    fun aTileKeepsItsSize() {
        val cells = AlphaArrange.cells(listOf(tile("a", "A", CategorySize.WIDE), tile("b", "B")), 4, ru)
        assertEquals(listOf(4 to 2, 2 to 2), cells.map { it.w to it.h })
    }
}
