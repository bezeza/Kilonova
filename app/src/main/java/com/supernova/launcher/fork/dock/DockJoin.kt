package com.supernova.launcher.fork.dock

import androidx.core.graphics.ColorUtils
import com.supernova.launcher.ui.theme.ResolvedSurface

// What the dock's plate has to mind: the search bar held inside it, and labels lying on it.
object DockJoin {

    // [radii] cut down so that a bar [barRadius] round, [gap] inside the plate, does not stick out of its corners.
    fun radii(radii: FloatArray, joined: Boolean, barRadius: Float, gap: Float): FloatArray =
        if (joined) FloatArray(radii.size) { radii[it].coerceAtMost(barRadius + gap) } else radii

    // A dock label's colour: [wanted] where the user picked it or it lies on the wallpaper.
    fun labelColor(wanted: Int, look: ResolvedSurface?, onDock: Boolean): Int =
        if (onDock && look != null && !look.textPicked) readable(wanted, look.surface) else wanted

    // [wanted], unless it would hardly show on a plate of [surface]: then black or white, whichever does.
    private fun readable(wanted: Int, surface: Int): Int {
        if (surface ushr ALPHA_SHIFT < SEEN) return wanted
        val plate = ColorUtils.compositeColors(surface, WALLPAPER)
        return if (ColorUtils.calculateContrast(wanted or OPAQUE, plate) >= CONTRAST) {
            wanted
        } else {
            listOf(BLACK, WHITE).maxBy { ColorUtils.calculateContrast(it, plate) }
        }
    }

    // A plate fainter than this leaves the labels on the wallpaper.
    private const val SEEN = 100
    private const val ALPHA_SHIFT = 24
    private const val CONTRAST = 3.0

    // A middling wallpaper, for what shows through the plate.
    private const val WALLPAPER = 0xFF404040.toInt()
    private const val OPAQUE = 0xFF000000.toInt()
    private const val BLACK = 0xFF000000.toInt()
    private const val WHITE = -1
}
