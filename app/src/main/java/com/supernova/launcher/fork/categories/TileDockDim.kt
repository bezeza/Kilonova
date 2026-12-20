package com.supernova.launcher.fork.categories

import android.view.View
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.Animations

// While a category's tile is carried over the dock the dock dims, before the tile is let go: the dock takes no
// tile, and a tile let go there flies back. It comes back as soon as the tile leaves it or the drag ends.
internal class TileDockDim(private val dock: View) {

    private var dimmed = false

    fun show(on: Boolean, prefs: LauncherPrefs) {
        if (on == dimmed) return
        dimmed = on
        val alpha = if (on) DIM else 1f
        dock.animate().cancel()
        if (Animations.enabled(prefs)) {
            dock.animate().alpha(alpha).setDuration(Animations.duration(prefs, FADE_MS)).start()
        } else {
            dock.alpha = alpha
        }
    }

    private companion object {
        const val DIM = 0.35f
        const val FADE_MS = 120L
    }
}
