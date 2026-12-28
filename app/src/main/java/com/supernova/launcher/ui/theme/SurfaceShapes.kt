package com.supernova.launcher.ui.theme

import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable

object SurfaceShapes {

    // Background for a resolved surface. radiiPx is [TL, TR, BR, BL]; null
    // radii means the surface's built-in shape (uniform defaultRadiusPx).
    fun background(color: Int, radiiPx: FloatArray?, defaultRadiusPx: Float): Drawable =
        com.supernova.launcher.fork.finish.FinishShape().apply { // Fork
            setColor(color)
            if (radiiPx == null) {
                cornerRadius = defaultRadiusPx
            } else {
                // GradientDrawable wants [TL, TL, TR, TR, BR, BR, BL, BL].
                cornerRadii = floatArrayOf(
                    radiiPx[0], radiiPx[0], radiiPx[1], radiiPx[1],
                    radiiPx[2], radiiPx[2], radiiPx[3], radiiPx[3]
                )
            }
        }

    // Re-colors a background made by background() in place, so callers don't
    // need to rebuild on alpha/color changes.
    fun setColor(drawable: Drawable?, color: Int) {
        // Fork: a dressed dock is layered, its own colour the first of the gradient layers
        val layered = drawable as? android.graphics.drawable.LayerDrawable
        val own = layered?.let { all ->
            (0 until all.numberOfLayers).map(all::getDrawable).firstOrNull { it is GradientDrawable }
        } ?: drawable
        (own as? GradientDrawable)?.setColor(color)
    }
}
