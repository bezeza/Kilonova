package com.supernova.launcher.fork.dock

import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable

// What the fork adds to the dock's background: a pane of glass over it, with a light rim and a highlight, and room
// for the search bar, the one background then lying behind both.
object DockPlate {

    // [radii]: top-left, top-right, bottom-right, bottom-left, as the dock's own background has them.
    fun glass(base: Drawable, radii: FloatArray, density: Float): Drawable {
        val pane = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(white(SHINE), white(FILL), white(0), white(FILL * 2))
        )
        pane.cornerRadii = FloatArray(radii.size * 2) { radii[it / 2] }
        pane.setStroke((density * RIM_WIDTH_DP).toInt().coerceAtLeast(1), white(RIM))
        return LayerDrawable(arrayOf(base, pane))
    }

    // [plate] drawn [up] px above and [down] px under the view it backs; its parent must not clip. No padding of
    // its own: a view takes its background's, and the dock's is set already.
    fun stretch(plate: Drawable, up: Int, down: Int): Drawable =
        object : InsetDrawable(plate, 0, -up, 0, -down) {
            override fun getPadding(padding: Rect): Boolean {
                padding.setEmpty()
                return false
            }
        }

    private fun white(alpha: Int) = Color.argb(alpha, WHITE, WHITE, WHITE)

    private const val SHINE = 64
    private const val FILL = 12
    private const val RIM = 96
    private const val RIM_WIDTH_DP = 1.25f
    private const val WHITE = 255
}
