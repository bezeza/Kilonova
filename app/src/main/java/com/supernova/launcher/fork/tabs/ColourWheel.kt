package com.supernova.launcher.fork.tabs

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import android.view.MotionEvent
import android.view.View
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

// The colour wheel: the hue around it, white in the middle. [picked] gets the colour under the finger.
@SuppressLint("ViewConstructor")
internal class ColourWheel(context: Context, private val picked: (Int) -> Unit) : View(context) {

    private val density = resources.displayMetrics.density
    // The wheel itself, drawn once: a graphics chip may leave a line across a sweep gradient.
    private var disc: Bitmap? = null
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val hsv = floatArrayOf(0f, 0f, 1f)

    private val radius get() = min(width, height) / 2f - THUMB_DP * density

    // The thumb goes where [rgb]'s hue and saturation are.
    fun show(rgb: Int) {
        val wanted = FloatArray(hsv.size)
        Color.colorToHSV(rgb, wanted)
        hsv[0] = wanted[0]
        hsv[1] = wanted[1]
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (radius <= 0) return
        val x = w / 2f
        val y = h / 2f
        val colours = IntArray(STOPS + 1) { Color.HSVToColor(floatArrayOf(it * FULL_TURN / STOPS % FULL_TURN, 1f, 1f)) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        disc = createBitmap(w, h).applyCanvas {
            paint.shader = SweepGradient(x, y, colours, null)
            drawCircle(x, y, radius, paint)
            paint.shader = RadialGradient(x, y, radius, Color.WHITE, Color.WHITE and CLEAR, Shader.TileMode.CLAMP)
            drawCircle(x, y, radius, paint)
        }
    }

    override fun onDraw(canvas: Canvas) {
        val x = width / 2f
        val y = height / 2f
        disc?.let { canvas.drawBitmap(it, 0f, 0f, null) }
        val angle = Math.toRadians(hsv[0].toDouble())
        val thumbX = x + (cos(angle) * hsv[1] * radius).toFloat()
        val thumbY = y + (sin(angle) * hsv[1] * radius).toFloat()
        // Dark under light, to be seen on any colour of the wheel.
        ring.color = Color.BLACK
        ring.strokeWidth = OUTER_DP * density
        canvas.drawCircle(thumbX, thumbY, THUMB_DP * density, ring)
        ring.color = Color.WHITE
        ring.strokeWidth = INNER_DP * density
        canvas.drawCircle(thumbX, thumbY, THUMB_DP * density, ring)
    }

    @SuppressLint("ClickableViewAccessibility") // The code under the wheel is the way without a finger.
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (radius <= 0) return false
        // The dialog's scroll must not take the drag.
        parent.requestDisallowInterceptTouchEvent(true)
        val x = event.x - width / 2f
        val y = event.y - height / 2f
        val turn = Math.toDegrees(atan2(y, x).toDouble()).toFloat()
        hsv[0] = (turn + FULL_TURN) % FULL_TURN
        hsv[1] = min(hypot(x, y) / radius, 1f)
        invalidate()
        picked(Color.HSVToColor(hsv) and RGB)
        return true
    }

    private companion object {
        const val FULL_TURN = 360f
        const val STOPS = 6
        const val THUMB_DP = 11
        const val OUTER_DP = 5
        const val INNER_DP = 3
        const val CLEAR = 0x00FFFFFF
        const val RGB = 0xFFFFFF
    }
}
