package com.supernova.launcher.fork.categories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// The arithmetic of a category's screen growing out of its tile, its icons' wave, and a new large icon growing.
class CategoryMotionTest {

    // Where a point of the view lands when it is scaled by [scale] about [pivot].
    private fun scaled(point: Float, pivot: Float, scale: Float) = pivot + (point - pivot) * scale

    @Test
    fun theScreenScaledAboutThePivotSitsOnTheTile() {
        // A tile of 400 by 400 at (40, 600) on a screen of 1080 by 2000.
        val origin = CategoryMotion.originOf(40, 600, 440, 1000, 1080, 2000)!!
        val left = scaled(0f, origin.pivotX, origin.scale)
        val right = scaled(1080f, origin.pivotX, origin.scale)
        val top = scaled(0f, origin.pivotY, origin.scale)
        val bottom = scaled(2000f, origin.pivotY, origin.scale)
        // As wide as the tile, and centred on it.
        assertEquals(400f, right - left, 1f)
        assertEquals(240f, (left + right) / 2f, 1f)
        assertEquals(800f, (top + bottom) / 2f, 1f)
    }

    @Test
    fun aTileAsWideAsTheScreenOrNoTileGivesNoOrigin() {
        assertNull(CategoryMotion.originOf(0, 0, 1080, 300, 1080, 2000))
        assertNull(CategoryMotion.originOf(0, 0, 0, 0, 1080, 2000))
        assertNull(CategoryMotion.originOf(10, 10, 100, 100, 0, 0))
    }

    @Test
    fun aTinyTileStillGrowsFromAFifth() {
        val origin = CategoryMotion.originOf(0, 0, 10, 10, 1080, 2000)!!
        assertEquals(0.2f, origin.scale, 0.001f)
    }

    @Test
    fun theWaveIsOverWithinItsSpread() {
        assertEquals(0L, CategoryMotion.waveDelay(0, 20, 150L))
        assertEquals(150L, CategoryMotion.waveDelay(19, 20, 150L))
        val delays = (0 until 20).map { CategoryMotion.waveDelay(it, 20, 150L) }
        assertTrue(delays.zipWithNext().all { it.first <= it.second })
        assertEquals(0L, CategoryMotion.waveDelay(0, 1, 150L))
    }

    @Test
    fun onlyAnAppNewAmongTheLargeOnesGrows() {
        assertEquals(setOf("c"), CategoryMotion.newlyLarge(listOf("a", "b"), listOf("c", "a")))
        // Reordered by a sort: nothing new.
        assertTrue(CategoryMotion.newlyLarge(listOf("a", "b"), listOf("b", "a")).isEmpty())
        // The first bind, and a card bound to another category, grow nothing.
        assertTrue(CategoryMotion.newlyLarge(emptyList(), listOf("a")).isEmpty())
        assertTrue(CategoryMotion.newlyLarge(listOf("a", "b"), listOf("x", "y")).isEmpty())
        // More places than before (a home tile measured to its cells): nothing grows.
        assertTrue(CategoryMotion.newlyLarge(listOf("a", "b", "c"), listOf("a", "b", "c", "d", "e")).isEmpty())
        assertTrue(CategoryMotion.newlyLarge(listOf("a", "b", "c", "d"), listOf("a", "b")).isEmpty())
    }
}
