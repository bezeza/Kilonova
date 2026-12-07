package com.supernova.launcher.fork.categories

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.drawable.Drawable

// The colours of a kilonova's light, blue first and then red, once round and back to the start.
internal object NovaColors {
    private const val BLUE = 0xFF5B9DFF.toInt()
    private const val VIOLET = 0xFFA879F0.toInt()
    private const val EMBER = 0xFFFF8A5C.toInt()
    private const val DIM = 0x33A879F0
    private const val ICE = 0xFFD6E8FF.toInt()

    // A bright head with a tail behind it and a dim stretch, so the turning can be seen.
    fun round(x: Float, y: Float): SweepGradient =
        SweepGradient(x, y, intArrayOf(ICE, BLUE, VIOLET, DIM, DIM, EMBER, ICE), null)

    // The same colours with no dim stretch, for the ring a drop sends out.
    fun full(x: Float, y: Float): SweepGradient =
        SweepGradient(x, y, intArrayOf(BLUE, VIOLET, EMBER, VIOLET, BLUE), null)
}

// A thin rim of light round a tile's card; [turn] moves the light along it.
internal class RimLight(private val corner: Float, private val stroke: Float) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val box = RectF()
    private val spin = Matrix()
    private var sweep: Shader? = null
    private var strength = 0

    // [shine] from 0 (nothing) to 1; [flare] from 0 to 1 widens the rim.
    fun light(shine: Float, flare: Float, turn: Float) {
        strength = (shine.coerceIn(0f, 1f) * OPAQUE).toInt()
        paint.strokeWidth = stroke * (1f + flare.coerceIn(0f, 1f) * FLARE_WIDTH)
        spin.setRotate(turn, bounds.exactCenterX(), bounds.exactCenterY())
        sweep?.setLocalMatrix(spin)
        invalidateSelf()
    }

    override fun onBoundsChange(bounds: Rect) {
        sweep = NovaColors.round(bounds.exactCenterX(), bounds.exactCenterY()).also { paint.shader = it }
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
        const val OPAQUE = 255
        const val FLARE_WIDTH = 1.5f
    }
}
