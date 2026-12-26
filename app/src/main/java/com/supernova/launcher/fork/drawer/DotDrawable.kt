package com.supernova.launcher.fork.drawer

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.SweepGradient
import android.graphics.drawable.Drawable

// A colour's dot on the strip, or with no [hue] a wheel of them all. Drawn and not typed: a "●" shrank with the
// letters to a speck. [ringed] marks the one picked.
internal class DotDrawable(
    private val hue: Hue?,
    private val ringed: Boolean,
    private val density: Float
) : Drawable() {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    private val radius: Float
        get() = minOf(minOf(bounds.width(), bounds.height()) * SHARE, LARGEST_DP * density)

    override fun onBoundsChange(bounds: Rect) {
        if (hue == null) {
            val all = intArrayOf(
                Hue.RED.dot, Hue.YELLOW.dot, Hue.GREEN.dot, Hue.BLUE.dot, Hue.PURPLE.dot, Hue.RED.dot
            )
            fill.shader = SweepGradient(bounds.exactCenterX(), bounds.exactCenterY(), all, null)
        }
    }

    override fun draw(canvas: Canvas) {
        val x = bounds.exactCenterX()
        val y = bounds.exactCenterY()
        hue?.let { fill.color = it.dot }
        canvas.drawCircle(x, y, radius, fill)
        // An edge of its own, to show on a wallpaper of its colour.
        edge.color = if (hue == Hue.BLACK) Color.WHITE else Color.BLACK
        edge.alpha = EDGE_ALPHA
        edge.strokeWidth = density
        canvas.drawCircle(x, y, radius, edge)
        if (!ringed) return
        edge.color = hue?.dot ?: Color.WHITE
        edge.strokeWidth = RING_DP * density
        canvas.drawCircle(x, y, radius + RING_GAP_DP * density, edge)
    }

    override fun setAlpha(alpha: Int) {
        fill.alpha = alpha
    }

    override fun setColorFilter(filter: ColorFilter?) {
        fill.colorFilter = filter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val SHARE = 0.42f
        const val LARGEST_DP = 11
        const val EDGE_ALPHA = 0x80
        const val RING_DP = 2
        const val RING_GAP_DP = 3
    }
}
