package com.supernova.launcher.fork.categories

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import android.view.View
import android.widget.FrameLayout

// The home screen's categories page: what scrolls in it fades out over its last few dp at the bottom (where the
// page ends above the dock) and, once scrolled, at the top, instead of being cut off on a hard line.
// No fade while a category's own screen is over the tiles: its bar sits on that bottom edge.
@SuppressLint("ViewConstructor") // Built in code only.
internal class SoftEdgeFrame(
    context: Context,
    private val tilesShown: () -> Boolean,
    private val scrolledDown: () -> Boolean
) : FrameLayout(context) {

    private val fade = FADE_DP * resources.displayMetrics.density
    private var fadedTop = false
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
    }

    init {
        setWillNotDraw(false)
    }

    override fun dispatchDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        fadedTop = false
        if (w <= 0f || h <= 2 * fade || !tilesShown()) {
            super.dispatchDraw(canvas)
            return
        }
        val saved = canvas.saveLayer(0f, 0f, w, h, null)
        super.dispatchDraw(canvas)
        // DST_OUT takes away as much of what is drawn as the gradient is opaque.
        paint.shader = LinearGradient(0f, h - fade, 0f, h, CLEAR, SOLID, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, h - fade, w, h, paint)
        fadedTop = scrolledDown()
        if (fadedTop) {
            paint.shader = LinearGradient(0f, 0f, 0f, fade, SOLID, CLEAR, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w, fade, paint)
        }
        canvas.restoreToCount(saved)
    }

    // A scroll redraws only the list, so the page draws again when the top edge has to start or stop fading.
    override fun onDescendantInvalidated(child: View, target: View) {
        super.onDescendantInvalidated(child, target)
        if (tilesShown() && scrolledDown() != fadedTop) invalidate()
    }

    private companion object {
        const val FADE_DP = 28f
        const val SOLID = 0xFF000000.toInt()
        const val CLEAR = 0
    }
}
