package com.supernova.launcher.fork.feed

import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.Outline
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import androidx.core.graphics.drawable.toDrawable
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
    private val deskFace = Rect()
    private var radius = 0f

    // Preserve host transforms: the cube is a temporary presentation effect, not layout state.
    private var paneTransform: FloatArray? = null
    private var pagerTransform: FloatArray? = null

    // Both faces wear the same frosted glass while they turn, rounded on their outer corners only: the hinge is a
    // shared edge, square on both, so the faces meet there without a notch at its ends.
    private val feedGlass = Glass(roundLeft = true)
    private val deskGlass = Glass(roundLeft = false)

    // [progress]: 0 = the Feed parked, 1 = open. Off, or at rest parked, it puts back what it turned.
    // [dockStays]: the panel ends above the dock and the dock stays; off, the panel fills the screen, the dock fades.
    fun set(pane: View?, pager: View, progress: Float, on: Boolean, dockStays: Boolean) {
        if (!on || progress <= 0f) {
            clear(pane, pager)
            return
        }
        if (!turned) {
            pane?.let { paneTransform = it.captureTransform() }
            pagerTransform = pager.captureTransform()
        }
        pane?.let { if (dockStays) endAboveDock(it, pager) else backToFullHeight(it) }
        turned = true
        val centre = (pager.top + pager.bottom) / 2f
        val density = pager.resources.displayMetrics.density
        val open = release(progress)
        radius = PLATE_RADIUS_DP * density * (1f - open)
        val shown = sin(Math.PI * progress).toFloat()
        // A synchronized scale pulse adds depth without opening a gap at the shared hinge.
        val faceScale = 1f - DEPTH_SCALE * shown
        val cameraDistance = pager.height * CAMERA_DISTANCE_MULTIPLIER
        // The same see-through on both faces, so neither reads as the nearer or the larger.
        val see = 1f - GLASS * shown
        pane?.let {
            it.pivotX = it.width.toFloat()
            it.pivotY = centre - it.top
            it.cameraDistance = cameraDistance
            it.scaleX = faceScale
            it.scaleY = faceScale
            it.rotationY = QUARTER_TURN * (progress - 1f)
            val top = pager.top + ((it.top - pager.top) * open).toInt()
            val bottom = pager.bottom + ((it.bottom - pager.bottom) * open).toInt()
            cut.set(0, top - it.top, it.width, bottom - it.top)
            clipTo(it, feedOutline)
            feedGlass.show(it, cut, radius, shown, density)
            it.alpha = see
        }
        pager.pivotX = -pager.left.toFloat()
        pager.pivotY = pager.height / 2f
        pager.cameraDistance = cameraDistance
        pager.scaleX = faceScale
        pager.scaleY = faceScale
        pager.rotationY = QUARTER_TURN * progress
        clipTo(pager, deskOutline)
        deskFace.set(0, 0, pager.width, pager.height)
        deskGlass.show(pager, deskFace, radius, shown, density)
        // The Feed controller has just set the pager's own alpha for this frame; the glass's see-through goes on top.
        pager.alpha *= see
    }

    // The dock stays where it is, under the turning faces and under the open Feed too: the panel ends at the pager's
    // bottom edge, above the dock, so the dock shows and takes its taps. Put back when the turn ends.
    private var marginWas = NO_MARGIN

    private fun endAboveDock(pane: View, pager: View) {
        val params = pane.layoutParams as? ViewGroup.MarginLayoutParams
        val parent = pane.parent as? View
        if (params == null || parent == null) return
        val above = (parent.height - pager.bottom).coerceAtLeast(0)
        if (params.bottomMargin != above) {
            if (marginWas == NO_MARGIN) marginWas = params.bottomMargin
            params.bottomMargin = above
            pane.layoutParams = params
        }
    }

    private fun backToFullHeight(pane: View) {
        if (marginWas == NO_MARGIN) return
        val params = pane.layoutParams as? ViewGroup.MarginLayoutParams
        if (params != null) {
            params.bottomMargin = marginWas
            pane.layoutParams = params
        }
        marginWas = NO_MARGIN
    }

    private fun View.captureTransform() = floatArrayOf(scaleX, scaleY, cameraDistance)

    private fun View.restoreTransform(transform: FloatArray?) {
        if (transform == null) return
        scaleX = transform[0]
        scaleY = transform[1]
        cameraDistance = transform[2]
    }

    private fun clipTo(view: View, provider: ViewOutlineProvider) {
        if (view.outlineProvider !== provider) {
            view.outlineProvider = provider
            view.clipToOutline = true
        }
        view.invalidateOutline()
    }

    // The Feed's cut, rounded on its left (outer) corners; the right ones reach past the hinge, so they are square.
    // No shadow: the panel's elevation drew one for the turned outline, a smear of lines beside the Feed's face only.
    private val feedOutline = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            val reach = radius.toInt()
            outline.setRoundRect(cut.left, cut.top, cut.right + reach, cut.bottom, radius)
            outline.alpha = 0f
        }
    }

    // The pager's face, rounded on its right (outer) corners only, as the Feed's.
    private val deskOutline = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            val reach = radius.toInt()
            outline.setRoundRect(-reach, 0, view.width, view.height, radius)
            outline.alpha = 0f
        }
    }

    private fun clear(pane: View?, pager: View) {
        if (!turned) return
        turned = false
        pane?.let {
            it.outlineProvider = ViewOutlineProvider.BACKGROUND
            it.clipToOutline = false
            it.alpha = 1f
            feedGlass.remove(it)
            it.restoreTransform(paneTransform)
            paneTransform = null
            backToFullHeight(it)
        }
        pager.outlineProvider = ViewOutlineProvider.BACKGROUND
        pager.clipToOutline = false
        deskGlass.remove(pager)
        pager.restoreTransform(pagerTransform)
        pagerTransform = null
        for (view in listOfNotNull(pane, pager)) {
            view.rotationY = 0f
            view.resetPivot()
        }
    }

    // A pane of frosted glass behind a face's content, over its own background: a pale fill with a thin light rim,
    // there for the middle of the turn and gone at both ends. The same for both faces.
    private class Glass(private val roundLeft: Boolean) {
        private var plate: GradientDrawable? = null
        private var layers: LayerDrawable? = null
        private var was: Drawable? = null
        private var rounded = -1f

        fun show(view: View, face: Rect, radius: Float, shown: Float, density: Float) {
            val drawable = plate ?: GradientDrawable().also {
                plate = it
                was = view.background
                it.orientation = GradientDrawable.Orientation.LEFT_RIGHT
                it.colors = intArrayOf(
                    Color.argb(PLATE_FILL / 2, WHITE, WHITE, WHITE),
                    Color.argb(PLATE_FILL, WHITE, WHITE, WHITE),
                    Color.argb(PLATE_FILL / PLATE_FADE, WHITE, WHITE, WHITE)
                )
                it.setStroke(density.toInt().coerceAtLeast(1), Color.TRANSPARENT)
                val stack = LayerDrawable(arrayOf(was ?: Color.TRANSPARENT.toDrawable(), it))
                layers = stack
                view.background = stack
            }
            if (radius != rounded) {
                rounded = radius
                val left = if (roundLeft) radius else 0f
                val right = if (roundLeft) 0f else radius
                // Top-left, top-right, bottom-right, bottom-left, an x and a y each.
                drawable.cornerRadii = floatArrayOf(left, left, right, right, right, right, left, left)
            }
            layers?.setLayerInset(1, face.left, face.top, view.width - face.right, view.height - face.bottom)
            drawable.bounds = face
            // The highlight follows the turn: a restrained centre glow and a rim that peaks mid-rotation.
            val glow = shown.coerceIn(0f, 1f)
            drawable.setStroke(
                (density * RIM_WIDTH_DP).toInt().coerceAtLeast(1),
                Color.argb((PLATE_RIM * glow).toInt(), WHITE, WHITE, WHITE)
            )
            drawable.alpha = (OPAQUE * glow).toInt()
        }

        // Puts the view's own background back, unless something has replaced the glass meanwhile.
        fun remove(view: View) {
            if (plate == null) return
            if (view.background === layers) view.background = was
            plate = null
            layers = null
            was = null
            rounded = -1f
        }
    }

    companion object {
        private const val QUARTER_TURN = 90f
        // Higher camera distance keeps the turn legible instead of collapsing into harsh perspective.
        private const val CAMERA_DISTANCE_MULTIPLIER = 2.5f
        // Both faces breathe together around the hinge; scale returns to 1 at either end.
        private const val DEPTH_SCALE = 0.014f
        private const val RELEASE_FROM = 0.85f
        private const val PLATE_RADIUS_DP = 28f
        private const val PLATE_FILL = 34
        private const val PLATE_FADE = 3
        private const val PLATE_RIM = 124
        private const val RIM_WIDTH_DP = 1.25f
        private const val WHITE = 255
        private const val NO_MARGIN = Int.MIN_VALUE
        private const val OPAQUE = 255

        // How see-through both faces get at the middle of the turn, so they read as glass like the category tiles.
        private const val GLASS = 0.4f

        // How far the cut and the dock's stay are let go, over the last of the way in.
        private fun release(progress: Float) = ((progress - RELEASE_FROM) / (1f - RELEASE_FROM)).coerceIn(0f, 1f)

        // The dock, the search bar and the indicators stand still under the cube. The dock stays in the open Feed
        // too; the rest are gone as it comes to rest.
        fun restAlpha(progress: Float, dock: Boolean) = if (dock) 1f else 1f - release(progress)
    }
}
