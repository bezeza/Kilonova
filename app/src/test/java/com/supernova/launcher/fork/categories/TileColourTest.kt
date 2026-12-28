package com.supernova.launcher.fork.categories

import com.supernova.launcher.fork.finish.Finish
import com.supernova.launcher.fork.tabs.TabColour
import org.junit.Assert.assertEquals
import org.junit.Test

class TileColourTest {

    private val dark = 0xFF000000.toInt()

    @Test
    fun aTileOnlyColourKeepsItsFinishAndLeavesTheOpenCategoryAsItWas() {
        val code = "#ff0000:v!"
        assertEquals(0xFF0000, TileTint.rgb(code))
        assertEquals(Finish.VINYL, TabColour.finish(code))
        assertEquals(dark, TileTint.backdrop(dark, code))
    }

    @Test
    fun aColourTintsTheOpenCategory() {
        assertEquals(0xFF590000.toInt(), TileTint.backdrop(dark, "#ff0000"))
    }

    @Test
    fun aResetTakesTheColourAndKeepsTheSort() {
        val raw = CategoryOptionsStore.update("", "a", listOf("a")) {
            it.copy(tint = "#ff0000", large = 0, sort = CategorySort.entries.last())
        }
        val reset = CategoryOptionsStore.updateTiles(raw, mapOf("a" to TileChange(null, 0, 0, true)), listOf("a"))
        val now = CategoryOptionsStore.decode(reset).getValue("a")
        assertEquals(TileTint.NONE, now.tint)
        assertEquals(CategoryOptions.LARGE_DEFAULT, now.large)
        assertEquals(CategorySort.entries.last(), now.sort)
    }
}
