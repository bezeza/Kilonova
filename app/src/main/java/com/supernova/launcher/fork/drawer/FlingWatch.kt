package com.supernova.launcher.fork.drawer

import android.os.SystemClock
import android.view.ViewGroup
import androidx.core.view.children
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.abs

// Tells a fast flick through the menu's lists, a search for something far off, from unhurried looking.
internal class FlingWatch(private val onFast: () -> Unit) : RecyclerView.OnScrollListener() {

    private var last = 0L

    // Every list under [group], those of the tabs' pages too; one already watched is not watched twice.
    fun watch(group: ViewGroup) {
        for (child in group.children.filterIsInstance<ViewGroup>()) {
            if (child is RecyclerView) {
                child.removeOnScrollListener(this)
                child.addOnScrollListener(this)
            }
            watch(child)
        }
    }

    override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
        val now = SystemClock.uptimeMillis()
        val gap = now - last
        last = now
        val far = abs(dy) / recyclerView.resources.displayMetrics.density
        // A first step after a pause says nothing of the speed.
        if (gap in 1..LONGEST_GAP_MS && far / gap >= FAST_DP_PER_MS) onFast()
    }

    private companion object {
        const val LONGEST_GAP_MS = 64L
        const val FAST_DP_PER_MS = 1.8f
    }
}
