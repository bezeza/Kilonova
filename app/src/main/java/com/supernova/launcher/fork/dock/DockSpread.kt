package com.supernova.launcher.fork.dock

import android.view.View
import android.view.ViewGroup
import androidx.core.view.children
import androidx.core.view.isNotEmpty
import com.supernova.launcher.R

// "Spread dock icons evenly": at rest the dock's empty slots step aside, so the
// icons share the width equally. Nothing stored changes, and each icon keeps its
// own slot and rank, so what is seen is what is tapped. While a drag runs every
// slot is back, so any place can be dropped on. The idea is from toxictrace's
// fork of Supernova (github.com/toxictrace/Supernova); the code is not.
object DockSpread {

    // Which slots show: all of them unless spreading, and an empty dock keeps all
    // so that it still has its height and its places.
    fun visible(filled: List<Boolean>, spread: Boolean): List<Boolean> =
        if (spread && filled.any { it }) filled else filled.map { true }

    // A landscape dock on a row of its own takes the whole row when spreading,
    // on a tablet or TV box too, less the side margin it is laid out with, so a
    // dock with a background does not run past the window. Upstream caps a wide
    // screen's dock near its portrait width, which kept it at about three
    // quarters of a 1080p screen however the switch was set.
    fun rowWidth(window: Int, sideMargin: Int): Int = (window - 2 * sideMargin).coerceAtLeast(1)

    // Keeps [bar] right before every frame, so no drag path has to report itself.
    fun watch(bar: ViewGroup, spread: () -> Boolean) {
        if (bar.getTag(R.id.tag_fork_dock_spread) != null) return
        bar.setTag(R.id.tag_fork_dock_spread, true)
        bar.viewTreeObserver.addOnPreDrawListener { !apply(bar, spread()) }
    }

    // Whether anything changed; a changed frame is skipped and drawn laid out anew.
    private fun apply(bar: ViewGroup, spread: Boolean): Boolean {
        val slots = bar.children.filterIsInstance<ViewGroup>().toList()
        var changed = false
        visible(slots.map { it.isNotEmpty() }, spread).forEachIndexed { index, show ->
            val wanted = if (show) View.VISIBLE else View.GONE
            if (slots[index].visibility != wanted) {
                slots[index].visibility = wanted
                changed = true
            }
        }
        // The islands' cuts follow the slots shown.
        if (changed) bar.background?.invalidateSelf()
        return changed
    }
}
