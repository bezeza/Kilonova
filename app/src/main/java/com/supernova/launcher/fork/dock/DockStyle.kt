package com.supernova.launcher.fork.dock

import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.DockBgStyle

// The ready-made looks of the dock's background. Each is only a set of the dock's own settings, so any of them can
// be tuned afterwards. [percent]: the background's opacity.
private const val SOLID = 80
private const val HALF = 50
private const val CLEAR = 10
private const val SOFT = 24

enum class DockStyle(
    @StringRes val label: Int,
    val radius: Int,
    val inset: Boolean,
    val percent: Int
) {
    HOUSING(R.string.fork_dock_style_housing, Pref.DOCK_BG_RADIUS_MAX, true, SOLID),
    GLASS(R.string.fork_dock_style_glass, Pref.DOCK_BG_RADIUS_MAX, true, CLEAR),
    NONE(R.string.dock_bg_none, 0, false, HALF),
    RECTANGLE(R.string.fork_dock_style_rectangle, 0, false, HALF),
    ROUNDED(R.string.fork_dock_style_rounded, SOFT, false, HALF),
    CARD(R.string.fork_dock_style_card, SOFT, true, HALF);

    // What picking it sets, the opacity aside (it has its own way in).
    fun writes(): List<PrefWrite<*>> = if (this == NONE) {
        listOf(PrefWrite(Pref.dockBgStyle, DockBgStyle.NONE))
    } else {
        listOf(
            PrefWrite(Pref.dockBgStyle, DockBgStyle.ROUNDED),
            PrefWrite(Pref.dockBgRadius, radius),
            PrefWrite(Pref.dockBgPadding, inset),
            PrefWrite(Pref.dockBgBehindNav, false),
            PrefWrite(Pref.dockGlass, this == GLASS),
            PrefWrite(Pref.dockHousing, this == HOUSING)
        )
    }

    companion object {
        // The look the settings now make, the nearest one if they were tuned.
        fun of(prefs: LauncherPrefs): DockStyle = when {
            prefs.dockBgStyle == DockBgStyle.NONE -> NONE
            prefs.dockHousing -> HOUSING
            prefs.dockGlass -> GLASS
            prefs.dockBgStyle == DockBgStyle.SQUARE || prefs.dockBgRadius == 0 -> RECTANGLE
            prefs.dockBgPadding -> CARD
            else -> ROUNDED
        }
    }
}
