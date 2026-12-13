package com.supernova.launcher.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlyphCoverageTest {

    private val opaque = 0xFFFFFFFF.toInt()
    private val clear = 0

    private fun square(side: Int, covered: Int) =
        IntArray(side * side) { if (it < covered) opaque else clear }

    @Test
    fun aShapeOnTransparentCountsAsASilhouette() {
        assertTrue(GlyphCoverage.isSilhouette(square(10, 40)))
    }

    @Test
    fun aFilledSquareIsNotOne() {
        assertFalse(GlyphCoverage.isSilhouette(square(10, 100)))
        assertFalse(GlyphCoverage.isSilhouette(square(10, 90)))
    }

    @Test
    fun anEmptyIconIsNotOne() {
        assertFalse(GlyphCoverage.isSilhouette(square(10, 0)))
        assertFalse(GlyphCoverage.isSilhouette(IntArray(0)))
    }

    @Test
    fun faintPixelsDoNotCount() {
        val faint = IntArray(100) { 0x08FFFFFF }
        assertFalse(GlyphCoverage.isSilhouette(faint))
    }
}
