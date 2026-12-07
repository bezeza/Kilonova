package com.supernova.launcher.fork.drawer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DrawerHeightFitTest {

    @Test
    fun `the full drawer is left as it is, keyboard or not`() {
        assertNull(DrawerHeightFit.heightPx(2400, 100, 0, 80))
        assertNull(DrawerHeightFit.heightPx(2400, 100, 900, 80))
    }

    @Test
    fun `before the screen is measured nothing is cut`() {
        assertNull(DrawerHeightFit.heightPx(0, 50, 0, 80))
    }

    @Test
    fun `a part of the screen`() {
        assertEquals(1800, DrawerHeightFit.heightPx(2400, 75, 0, 80))
        assertEquals(1200, DrawerHeightFit.heightPx(2400, 50, 0, 80))
    }

    @Test
    fun `the keyboard is added, and stops under the status bar`() {
        assertEquals(2100, DrawerHeightFit.heightPx(2400, 50, 900, 80))
        assertEquals(2320, DrawerHeightFit.heightPx(2400, 75, 900, 80))
    }
}
