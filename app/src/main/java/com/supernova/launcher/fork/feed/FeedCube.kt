package com.supernova.launcher.fork.feed

import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.graphics.Outline
import android.view.View
import android.view.ViewOutlineProvider
import kotlin.math.sin

// The page effect "Cube" for the Feed. The categories on the right are a page of the home pager, so the effect chosen
// for the pages turns them like a cube's faces, above the dock, which stands still; the Feed is a panel of its own and
// slid flat. Here the Feed and the pager turn as two faces of the same cube: the Feed on the left, hinged on its right
// edge, the pager on the right, hinged on its left edge, as the pager's own cube does (PageTransformers.cube). The
// Feed is cut to the pager's top and bottom edges while it turns, so its face is as tall as the pager's and the dock
// stands still under both; as the page comes to rest the cut opens and the dock fades (restAlpha). The panel's slide
// and the pager's shift are still done by the Feed controller; this only adds the turn.
internal class FeedCube {
    private var turned = false
    private val cut = Rect()
    private var radius = 0f
    private var plate: GradientDrawable? = null
    private var plateWas: android.graphics.drawable.Drawable? = null

    // [progress]: 0 = the Feed parked, 1 = open. Off, or at rest parked, it puts back what it turned.
    fun set(pane: View?, pager: View, progress: Float, on: Boolean) {
        if (!on || progress <= 0f) {
            clear(pane, pager)
            return
        }
        turned = true
        val centre = (pager.top + pager.bottom) / 2f
        pane?.let {
            it.pivotX = it.width.toFloat()
            it.pivotY = centre - it.top
            it.rotationY = QUARTER_TURN * (progress - 1f)
            val open = release(progress)
            val top = pager.top + ((it.top - pager.top) * open).toInt()
            val bottom = pager.bottom + ((it.bottom - pager.bottom) * open).toInt()
            cut.set(0, top - it.top, it.width, bottom - it.top)
            radius = PLATE_RADIUS_DP * it.resources.displayMetrics.density * (1f - open)
            if (it.outlineProvider !== rounded) {
                it.outlineProvider = rounded
                it.clipToOutline = true
            }
            it.invalidateOutline()
            it.alpha = 1f - GLASS * sin(Math.PI * progress).toFloat()
        }
        pager.pivotX = -pager.left.toFloat()
        pager.pivotY = pager.height / 2f
        pager.rotationY = QUARTER_TURN * progress
        glass(pager, progress)
    }

    // The pager has no edge of its own, so while it turns it gets a pane of frosted glass behind its pages: a pale
    // fill with a thin light rim, there for the middle of the turn and gone at both ends.
    private fun glass(pager: View, progress: Float) {
        val density = pager.resources.displayMetrics.density
        val drawable = plate ?: GradientDrawable().also {
            plate = it
            plateWas = pager.background
            it.cornerRadius = PLATE_RADIUS_DP * density
            it.setColor(Color.argb(PLATE_FILL, WHITE, WHITE, WHITE))
            it.setStroke(density.toInt().coerceAtLeast(1), Color.argb(PLATE_RIM, WHITE, WHITE, WHITE))
            pager.background = it
        }
        drawable.alpha = (OPAQUE * sin(Math.PI * progress).toFloat()).toInt()
    }

    // The Feed's cut has the same rounded corners as the glass pane of the desktop beside it.
    private val rounded = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            outline.setRoundRect(cut, radius)
        }
    }

    private fun clear(pane: View?, pager: View) {
        if (!turned) return
        turned = false
        pane?.outlineProvider = ViewOutlineProvider.BACKGROUND
        pane?.clipToOutline = false
        pane?.alpha = 1f
        if (plate != null) {
            pager.background = plateWas
            plate = null
            plateWas = null
        }
        for (view in listOfNotNull(pane, pager)) {
            view.rotationY = 0f
            view.resetPivot()
        }
    }

    companion object {
        private const val QUARTER_TURN = 90f
        private const val RELEASE_FROM = 0.85f
        private const val PLATE_RADIUS_DP = 28f
        private const val PLATE_FILL = 36
        private const val PLATE_RIM = 90
        private const val WHITE = 255
        private const val OPAQUE = 255

        // How see-through the Feed gets at the middle of the turn, so it reads as glass like the category tiles.
        private const val GLASS = 0.4f

        // How far the cut and the dock's stay are let go, over the last of the way in.
        private fun release(progress: Float) = ((progress - RELEASE_FROM) / (1f - RELEASE_FROM)).coerceIn(0f, 1f)

        // The dock, the search bar and the indicator stand still under the cube, and are gone as it comes to rest.
        fun restAlpha(progress: Float) = 1f - release(progress)
    }
}
