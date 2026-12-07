package com.supernova.launcher.fork.categories

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable

// A thin rim of light round a tile's card, in a kilonova's own colours: blue first, then red, as its light turns.
internal class RimLight(private val corner: Float, private val stroke: Float) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val box = RectF()
    private var strength = 0

    // [shine] from 0 (nothing) to 1; [flare] from 0 to 1 widens the rim for the moment a tile lands.
    fun light(shine: Float, flare: Float) {
        strength = (shine.coerceIn(0f, 1f) * OPAQUE).toInt()
        paint.strokeWidth = stroke * (1f + flare.coerceIn(0f, 1f) * FLARE_WIDTH)
        invalidateSelf()
    }

    override fun onBoundsChange(bounds: Rect) {
        paint.shader = LinearGradient(
            bounds.left.toFloat(), bounds.top.toFloat(), bounds.right.toFloat(), bounds.bottom.toFloat(),
            intArrayOf(BLUE, VIOLET, EMBER), null, Shader.TileMode.CLAMP
        )
    }

    override fun draw(canvas: Canvas) {
        if (strength == 0) return
        paint.alpha = strength
        box.set(bounds)
        val inset = paint.strokeWidth / 2f
        box.inset(inset, inset)
        canvas.drawRoundRect(box, corner - inset, corner - inset, paint)
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val BLUE = 0xFF5B9DFF.toInt()
        const val VIOLET = 0xFFA879F0.toInt()
        const val EMBER = 0xFFFF8A5C.toInt()
        const val OPAQUE = 255
        const val FLARE_WIDTH = 1.5f
    }
}
