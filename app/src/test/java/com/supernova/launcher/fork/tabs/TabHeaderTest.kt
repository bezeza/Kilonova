package com.supernova.launcher.fork.tabs

import org.junit.Assert.assertEquals
import org.junit.Test

// The All tab's top row and another tab's first grid row start at one height (December 2026:
// with Rows set the other tabs' first row stood lower).
class TabHeaderTest {

    @Test
    fun autoRowsPutTheIconUnderTheTilePadding() {
        assertEquals(36, TabHeader.gridIconTopPx(rowPx = 0, paddingPx = 36, contentPx = 300, compactPx = 250))
    }

    @Test
    fun aSetRowCentresTheIcon() {
        // A row 100px taller than the tile's content: the icon is half of that down.
        assertEquals(50, TabHeader.gridIconTopPx(rowPx = 400, paddingPx = 36, contentPx = 300, compactPx = 250))
        // A row only one-line labels fit: centred on those.
        assertEquals(10, TabHeader.gridIconTopPx(rowPx = 270, paddingPx = 36, contentPx = 300, compactPx = 250))
        // Shorter still: the icon shrinks into the row, from its top.
        assertEquals(0, TabHeader.gridIconTopPx(rowPx = 200, paddingPx = 36, contentPx = 300, compactPx = 250))
    }

    @Test
    fun theGapTakesUpTheDifference() {
        // Under a top tab bar (36px margin), a top row with its icons 54px down, a grid icon 73px down:
        // the tabs' icons stood 19px lower with the plain 36px gap; now both are 90px down.
        val align = alignTo(gridIconPx = 73)
        assertEquals(TabHeader.Align(gapPx = 17, topRowExtraPx = 0), align)
        assertEquals(36 + 54 + align.topRowExtraPx, align.gapPx + 73)
    }

    @Test
    fun autoRowsGetALargerGap() {
        val align = alignTo(gridIconPx = 36)
        assertEquals(TabHeader.Align(gapPx = 54, topRowExtraPx = 0), align)
    }

    @Test
    fun tallRowsBringTheTopRowDown() {
        val align = alignTo(gridIconPx = 130)
        assertEquals(TabHeader.Align(gapPx = 0, topRowExtraPx = 40), align)
        assertEquals(36 + 54 + align.topRowExtraPx, align.gapPx + 130)
    }

    @Test
    fun withoutATopRowTheGapStaysAsItWas() {
        assertEquals(
            TabHeader.Align(gapPx = 36, topRowExtraPx = 0),
            TabHeader.align(
                topRowShown = false, baseGapPx = 36, defaultGapPx = 36, topRowIconPx = 54, gridIconPx = 130
            )
        )
    }

    // Under a top tab bar (36px margin and gap) over a top row with its icons 54px down.
    private fun alignTo(gridIconPx: Int) = TabHeader.align(
        topRowShown = true, baseGapPx = 36, defaultGapPx = 36, topRowIconPx = 54, gridIconPx = gridIconPx
    )

    @Test
    fun theStripMakesTheTopRowAsTallAsAGridRowUnderTheOtherHeader() {
        assertEquals(50, TabHeader.stripPx(otherPx = 10, rowPx = 360, topRowPx = 320))
        assertEquals(0, TabHeader.stripPx(otherPx = 0, rowPx = 300, topRowPx = 320))
    }
}
