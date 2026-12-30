package com.supernova.launcher.fork.wallpaper

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperBlurTest {

    private val black = 0xFF000000.toInt()
    private val white = 0xFFFFFFFF.toInt()

    @Test
    fun theRadiusFollowsTheShorterSide() {
        assertEquals(0, WallpaperBlur.radius(0, 1080, 2400))
        assertEquals(54, WallpaperBlur.radius(100, 1080, 2400))
        assertEquals(54, WallpaperBlur.radius(100, 2400, 1080))
    }

    @Test
    fun aFlatPictureStaysAsItWas() {
        val pixels = IntArray(12) { 0xFF336699.toInt() }
        WallpaperBlur.box(pixels, 4, 3, 2)
        assertArrayEquals(IntArray(12) { 0xFF336699.toInt() }, pixels)
    }

    @Test
    fun anEdgeSoftens() {
        val pixels = intArrayOf(black, black, black, white, white, white)
        WallpaperBlur.box(pixels, 6, 1, 1)
        val red = pixels.map { it shr 16 and 0xFF }
        assertEquals(red.sorted(), red)
        assertTrue(red[2] > 0 && red[3] < 255)
        assertTrue(pixels.all { it ushr 24 == 255 })
    }
}
