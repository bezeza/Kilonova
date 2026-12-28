package com.supernova.launcher.fork.tabs

import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.fork.categories.TileTint

// The bubble's colour behind the picked tab: the tab's own (DrawerTabOptions), else [usual].
internal object TabColour {
    // [tag] is the tab's: null for All, its group, or what Work and Private carry, which have no colour.
    fun of(prefs: LauncherPrefs, tag: Any?, usual: Int): Int {
        val id = if (tag == null) "" else (tag as? DrawerGroup)?.id
        val key = id?.let { DrawerTabOptions.decode(prefs.drawerTabOptions).colours[it] }.orEmpty()
        return TileTint.cardColor(key, usual)
    }
}
