package com.supernova.launcher.fork.drawer

import android.view.View
import android.view.ViewGroup
import androidx.core.view.updateLayoutParams

// "Drawer height": a drawer that takes only part of the screen, from the bottom.
object DrawerHeightFit {

    const val FULL = 100
    const val THREE_QUARTERS = 75
    const val HALF = 50
    val CHOICES = listOf(FULL, THREE_QUARTERS, HALF)

    // The sheet's height in px, or null for the whole screen. A keyboard adds
    // its own height, so the chosen part stays in sight above it; a shortened
    // drawer never goes under the status bar.
    fun heightPx(screen: Int, percent: Int, keyboard: Int, statusBar: Int): Int? {
        if (percent >= FULL || screen <= 0) return null
        return (screen * percent / FULL + keyboard).coerceAtMost((screen - statusBar).coerceAtLeast(1))
    }
}

// Puts the chosen height on the sheet. repad asks the drawer to run its padding
// pass again, which calls top() here: the screen's own height has changed.
class DrawerHeight(private val sheet: View, private val repad: Runnable) {

    private val screen: View? get() = sheet.parent as? View

    init {
        screen?.addOnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
            if (bottom - top != oldBottom - oldTop) sheet.post(repad)
        }
    }

    // Sizes the sheet; returns the padding its top needs.
    fun top(percent: Int, keyboard: Int, statusBar: Int): Int {
        val chosen = DrawerHeightFit.heightPx(screen?.height ?: 0, percent, keyboard, statusBar)
        val height = chosen ?: ViewGroup.LayoutParams.MATCH_PARENT
        if (sheet.layoutParams.height != height) sheet.updateLayoutParams { this.height = height }
        return if (chosen == null) statusBar else 0
    }

    // The height the sheet is going to have: a GONE sheet keeps its old measure.
    fun now(): Int = sheet.layoutParams.height.takeIf { it > 0 } ?: screen?.height ?: 0
}
