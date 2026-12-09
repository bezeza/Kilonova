package com.supernova.launcher.fork.folders

import org.junit.Assert.assertEquals
import org.junit.Test

// The choice behind "Folder spacing": Tight is the same 8dp on all sides,
// Normal is what bare folders had before, and an unknown name reads as Normal.
class FolderSpacingTest {

    // The distance from the card's edge to the first icon.
    private fun sideEdge(s: FolderSpacing) = s.cardPaddingDp + s.gapDp / 2
    private fun topEdge(s: FolderSpacing) = s.cardPaddingDp + s.rowPaddingDp
    private fun rowGap(s: FolderSpacing) = 2 * s.rowPaddingDp

    @Test
    fun tightIsEightDpEverywhere() {
        val s = FolderSpacing.TIGHT
        assertEquals(8, s.gapDp)
        assertEquals(8, rowGap(s))
        assertEquals(8, sideEdge(s))
        assertEquals(8, topEdge(s))
    }

    @Test
    fun normalKeepsTheOldBareFolder() {
        val s = FolderSpacing.NORMAL
        assertEquals(16, s.gapDp)
        assertEquals(8, rowGap(s))
        assertEquals(20, sideEdge(s))
        assertEquals(16, topEdge(s))
    }

    @Test
    fun roomyHasEqualGapsBothWays() {
        val s = FolderSpacing.ROOMY
        assertEquals(s.gapDp - 8, rowGap(s))
    }

    @Test
    fun anUnknownNameReadsAsNormal() {
        assertEquals(FolderSpacing.NORMAL, FolderSpacing.Names.parse("nonsense"))
    }
}
