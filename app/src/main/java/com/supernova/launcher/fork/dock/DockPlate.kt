package com.supernova.launcher.fork.dock

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import androidx.core.graphics.withSave

// What the fork adds to the dock's background: a shadow under it, a pane of glass or a raised rim over it, and room
// for the search bar, the one background then lying behind both.
object DockPlate {

    // [base] with the extras asked for. [radii]: top-left, top-right, bottom-right, bottom-left, as the dock's own
    // background has them. The shadow falls outside the plate, so the view's parent must not clip.
    fun dress(base: Drawable, radii: FloatArray, look: Look, density: Float): Drawable {
        val corners = FloatArray(radii.size * 2) { radii[it / 2] }
        val layers = listOfNotNull(
            if (look.shadow) Shadow(corners, density) else null,
            base,
            if (look.glass) pane(corners, density) else null,
            if (look.housing) Rim(corners, density) else null
        )
        return if (layers.size == 1) base else LayerDrawable(layers.toTypedArray())
    }

    class Look(val glass: Boolean, val housing: Boolean, val shadow: Boolean)

    // [plate] drawn [up] px above and [down] px under the view it backs; its parent must not clip. No padding of
    // its own: a view takes its background's, and the dock's is set already.
    fun stretch(plate: Drawable, up: Int, down: Int): Drawable =
        object : InsetDrawable(plate, 0, -up, 0, -down) {
            override fun getPadding(padding: Rect): Boolean {
                padding.setEmpty()
                return false
            }
        }

    private fun pane(corners: FloatArray, density: Float): Drawable {
        val pane = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(white(SHINE), white(FILL), white(0), white(FILL * 2))
        )
        pane.cornerRadii = corners
        pane.setStroke((density * GLASS_RIM_DP).toInt().coerceAtLeast(1), white(GLASS_RIM))
        return pane
    }

    // A drawable that only paints: nothing of it fades or is tinted.
    private abstract class Painted : Drawable() {
        override fun setAlpha(alpha: Int) = Unit
        override fun setColorFilter(colorFilter: ColorFilter?) = Unit

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    // A thick rim lit from above: the edge of a case the icons sit in.
    private class Rim(private val corners: FloatArray, density: Float) : Painted() {
        private val width = density * HOUSING_RIM_DP
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = width
        }
        private val path = Path()

        override fun onBoundsChange(bounds: Rect) {
            val edge = RectF(bounds).apply { inset(width / 2, width / 2) }
            path.reset()
            path.addRoundRect(edge, corners, Path.Direction.CW)
            paint.shader = LinearGradient(
                0f, edge.top, 0f, edge.bottom,
                intArrayOf(white(HOUSING_LIGHT), white(0), Color.argb(HOUSING_DARK, 0, 0, 0)),
                null, Shader.TileMode.CLAMP
            )
        }

        override fun draw(canvas: Canvas) = canvas.drawPath(path, paint)
    }

    // A soft shadow around the plate and none of it under, where a see-through plate would show it.
    private class Shadow(private val corners: FloatArray, density: Float) : Painted() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            setShadowLayer(density * SHADOW_BLUR_DP, 0f, density * SHADOW_DROP_DP, Color.argb(SHADOW, 0, 0, 0))
        }
        private val path = Path()

        override fun onBoundsChange(bounds: Rect) {
            path.reset()
            path.addRoundRect(RectF(bounds), corners, Path.Direction.CW)
        }

        override fun draw(canvas: Canvas) {
            canvas.withSave {
                clipOutPath(path)
                drawPath(path, paint)
            }
        }
    }

    private fun white(alpha: Int) = Color.argb(alpha, WHITE, WHITE, WHITE)

    private const val SHINE = 64
    private const val FILL = 12
    private const val GLASS_RIM = 96
    private const val GLASS_RIM_DP = 1.25f
    private const val HOUSING_RIM_DP = 3f
    private const val HOUSING_LIGHT = 90
    private const val HOUSING_DARK = 150
    private const val SHADOW = 140
    private const val SHADOW_BLUR_DP = 10f
    private const val SHADOW_DROP_DP = 3f
    private const val WHITE = 255
}
