package com.supernova.launcher.fork

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.StatusBarIcons
import org.junit.Assert.assertEquals
import org.junit.Test

class StatusIconsDefaultTest {

    // A sync from upstream must not bring the theme-following default back.
    @Test
    fun theStatusBarIconsFollowTheWallpaperByDefault() {
        assertEquals(StatusBarIcons.WALLPAPER, LauncherPrefs().darkStatusIcons)
    }
}
