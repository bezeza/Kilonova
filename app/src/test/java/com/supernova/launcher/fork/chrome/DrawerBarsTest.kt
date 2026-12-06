package com.supernova.launcher.fork.chrome

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerBarsTest {

    @Test
    fun aLightSheetGetsDarkIcons() {
        assertTrue(DrawerBars.lightIcons(0xFFFFFFFF.toInt(), homeChoice = false))
        assertTrue(DrawerBars.lightIcons(0xFFEEEEEE.toInt(), homeChoice = false))
    }

    @Test
    fun aDarkSheetGetsLightIcons() {
        assertFalse(DrawerBars.lightIcons(0xFF1E2633.toInt(), homeChoice = true))
        assertFalse(DrawerBars.lightIcons(0xFF000000.toInt(), homeChoice = true))
    }

    @Test
    fun aSeeThroughSheetKeepsTheHomeScreensChoice() {
        assertTrue(DrawerBars.lightIcons(0x40FFFFFF, homeChoice = true))
        assertFalse(DrawerBars.lightIcons(0x40FFFFFF, homeChoice = false))
    }
}
