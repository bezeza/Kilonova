package com.supernova.launcher.fork.welcome

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.core.graphics.withTranslation

// An app's icon cut to a shape as it is drawn, with nothing rendered first: what the first run's preview shows the
// moment a shape is tapped, until the icon drawn as the launcher draws it (shadow, glass) is ready.
internal class ShapedStandIn(private val source: Drawable, private val shape: (size: Float) -> Path?) : Drawable() {

    override fun draw(canvas: Canvas) {
        val size = bounds.width()
        val path = shape(size.toFloat())
        canvas.withTranslation(bounds.left.toFloat(), bounds.top.toFloat()) {
            if (path == null) {
                // The system's own shape: the icon as it is.
                drawFull(this, size)
            } else {
                clipPath(path)
                if (source is AdaptiveIconDrawable) {
                    // Its layers reach a quarter past the icon on every side.
                    val extra = size / LAYER_OVERHANG
                    listOfNotNull(source.background, source.foreground).forEach {
                        it.setBounds(-extra, -extra, size + extra, size + extra)
                        it.draw(this)
                    }
                } else {
                    drawFull(this, size)
                }
            }
        }
    }

    private fun drawFull(canvas: Canvas, size: Int) {
        source.setBounds(0, 0, size, size)
        source.draw(canvas)
    }

    override fun setAlpha(alpha: Int) {
        source.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        source.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val LAYER_OVERHANG = 4
    }
}
