package com.supernova.launcher.fork.categories

import android.view.View
import android.view.ViewTreeObserver
import androidx.core.view.children
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.ui.Motion

// The tiles a drag pushes aside travel to their new cells instead of being there at once. Off with the launcher's
// animations; and left alone while the list has an animator of its own (arrange mode), which does the same.
internal object TileGlide {

    // [change] lays the list out anew; what it moved, but for the views in [held], starts where it was seen and
    // glides to where it now stands.
    fun move(recycler: RecyclerView, held: Set<View>, change: () -> Unit) {
        val own = recycler.itemAnimator != null
        val seen = if (own || !Jelly.enabled(recycler.context)) {
            emptyList()
        } else {
            recycler.children.filter { it !in held }.map { Triple(it, it.x, it.y) }.toList()
        }
        change()
        if (seen.isEmpty()) return
        recycler.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                recycler.viewTreeObserver.removeOnPreDrawListener(this)
                seen.forEach { (view, x, y) ->
                    // One laid out off the screen is given back to the list as it should be used again: unmoved.
                    if (view.parent === recycler) glide(view, x - view.left, y - view.top) else settle(view)
                }
                return true
            }
        })
    }

    private fun settle(view: View) {
        view.animate().cancel()
        view.translationX = 0f
        view.translationY = 0f
    }

    private fun glide(view: View, dx: Float, dy: Float) {
        if (dx == view.translationX && dy == view.translationY) return
        view.animate().cancel()
        view.translationX = dx
        view.translationY = dy
        view.animate().translationX(0f).translationY(0f)
            .setDuration(Jelly.landingMs(view.context)).setInterpolator(Motion.OUT).start()
    }
}
