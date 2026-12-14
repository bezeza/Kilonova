package com.supernova.launcher.fork.feed

import android.view.View

// The page effect "Cube" for the Feed. The categories on the right are a page of the home pager, so the effect chosen
// for the pages turns them like a cube's faces; the Feed is a panel of its own and slid flat. Here the Feed and the
// desktop turn as two faces of the same cube: the Feed on the left, hinged on its right edge, the desktop on the
// right, hinged on its left edge, as the pager's own cube does (PageTransformers.cube). The desktop is the pager with
// the dock, the search bar and the indicator, all turned about the same line through the middle of the screen, so it
// is a face as tall as the Feed's (the pager alone stops above the dock, and the Feed looked the bigger). The panel's
// slide and the desktop's shift are still done by the Feed controller; this only adds the turn.
internal class FeedCube {
    private var turned = false

    // [progress]: 0 = the Feed parked, 1 = open. Off, or at rest parked, it puts back what it turned.
    // [height]: of the screen the views stand in.
    fun set(pane: View?, desk: List<View>, height: Float, progress: Float, on: Boolean) {
        if (!on || progress <= 0f) {
            clear(pane, desk)
            return
        }
        turned = true
        pane?.let {
            it.pivotX = it.width.toFloat()
            it.pivotY = height / 2f
            it.rotationY = QUARTER_TURN * (progress - 1f)
        }
        for (view in desk) {
            view.pivotX = -view.left.toFloat()
            view.pivotY = height / 2f - view.top
            view.rotationY = QUARTER_TURN * progress
        }
    }

    private fun clear(pane: View?, desk: List<View>) {
        if (!turned) return
        turned = false
        for (view in listOfNotNull(pane) + desk) {
            view.rotationY = 0f
            view.resetPivot()
        }
    }

    private companion object {
        const val QUARTER_TURN = 90f
    }
}
