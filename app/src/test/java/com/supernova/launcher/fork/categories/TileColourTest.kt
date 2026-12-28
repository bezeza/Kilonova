package com.supernova.launcher.fork.categories

import com.supernova.launcher.fork.dock.DockPattern
import com.supernova.launcher.fork.finish.Finish
import com.supernova.launcher.fork.tabs.ColourCode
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

    @Test
    fun aCodeCarriesItsOpacityAndPattern() {
        val code = ColourCode.write(0xFF0000, Finish.VINYL, 60, DockPattern.WAVES, TabColour.TILE_ONLY)
        assertEquals("#ff0000:v%60*waves!", code)
        assertEquals(0xFF0000, TileTint.rgb(code))
        assertEquals(Finish.VINYL, TabColour.finish(code))
        assertEquals(60, ColourCode.opacity(code))
        assertEquals(DockPattern.WAVES, ColourCode.pattern(code))
        assertEquals(0x99FF0000.toInt(), TileTint.cardColor(code, 0))
    }

    @Test
    fun writingOnASolidTileContrastsWithIt() {
        val white = 0xFFFFFFFF.toInt()
        assertEquals(0xFF1B1B1B.toInt(), TileTint.textOn("#ffffff%100", white))
        assertEquals(white, TileTint.textOn("#000000%100", dark))
        assertEquals(white, TileTint.textOn("#ffffff%40", white))
        assertEquals(white, TileTint.textOn("#ffffff", white))
    }

    @Test
    fun theOpenCategoryCanHaveItsOwnColour() {
        val code = ColourCode.write(0xFF0000, null, null, null, ColourCode.backCode(0x0000FF))
        assertEquals(0xFF0000, TileTint.rgb(code))
        assertEquals(0xFF000059.toInt(), TileTint.backdrop(dark, code))
    }

    @Test
    fun aPatternWithoutAnOpacityIsStrongEnoughToSee() {
        assertEquals(70, TileTint.percent("#ff0000*waves"))
        assertEquals(45, TileTint.percent("#ff0000"))
    }
}
