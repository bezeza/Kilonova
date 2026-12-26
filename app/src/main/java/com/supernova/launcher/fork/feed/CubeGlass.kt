package com.supernova.launcher.fork.feed

import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.View
import androidx.core.graphics.drawable.toDrawable

// A pane of frosted glass behind a face's content, over its own background: a pale fill with a thin light rim,
// there for the middle of the turn and gone at both ends. The same for both faces.
internal class CubeGlass(var roundLeft: Boolean) {
    private var plate: GradientDrawable? = null
    private var layers: LayerDrawable? = null
    private var was: Drawable? = null
    private var rounded = -1f
    private var roundedLeft = roundLeft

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
        if (radius != rounded || roundLeft != roundedLeft) {
            rounded = radius
            roundedLeft = roundLeft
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

    private companion object {
        const val PLATE_FILL = 34
        const val PLATE_FADE = 3
        const val PLATE_RIM = 124
        const val RIM_WIDTH_DP = 1.25f
        const val WHITE = 255
        const val OPAQUE = 255
    }
}
