package com.supernova.launcher.fork.dock

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DockBgStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class DockStyleTest {

    private fun prefsOf(style: DockStyle) = LauncherPrefs(
        dockBgStyle = if (style == DockStyle.NONE) DockBgStyle.NONE else DockBgStyle.ROUNDED,
        dockBgRadius = style.radius,
        dockBgPadding = style.inset,
        dockGlass = style == DockStyle.GLASS,
        dockHousing = style == DockStyle.HOUSING
    )

    @Test
    fun aPickedLookReadsBackAsItself() {
        DockStyle.entries.forEach { assertEquals(it, DockStyle.of(prefsOf(it))) }
    }

    @Test
    fun aSquareDockFromBeforeIsARectangle() {
        assertEquals(DockStyle.RECTANGLE, DockStyle.of(LauncherPrefs(dockBgStyle = DockBgStyle.SQUARE)))
    }
}
