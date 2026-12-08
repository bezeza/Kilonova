package com.supernova.launcher.fork.icons

import com.supernova.launcher.data.IconShape

// A chosen shape draws an adaptive icon's layers a little past the icon
// (upstream's 0.12), which makes the logo smaller than the system's own mask
// shows it (AdaptiveIconDrawable's 0.25). For Circle the layers reach as far
// as the system's do, so a round icon looks as it does where the system's
// icons are round. Other shapes cut more of the corners and stay as upstream.
internal object CircleBleed {
    private const val PLATFORM = 0.25f

    fun of(shape: IconShape, upstream: Float): Float = if (shape == IconShape.CIRCLE) PLATFORM else upstream

    // For the disk cache's signature: circles drawn before this are drawn again.
    fun cacheMark(shape: IconShape): String = if (shape == IconShape.CIRCLE) "+full" else ""
}
