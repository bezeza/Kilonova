package com.supernova.launcher.fork.categories

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import kotlin.math.hypot

// A tile dropped sends a ring of light out from where it landed, and the other tiles answer as it reaches them.
// Nothing with the launcher's animations off.
internal object Shockwave {

    private const val RUN_MS = 750L
    private const val REACH = 0.8f

    // The card of a tile's cell is the first thing in it; the other rows of the list have none.
    fun cardOf(cell: View): EditableCard? = (cell as? ViewGroup)?.getChildAt(0) as? EditableCard

    // From ([x], [y]) of [list]; the cells in [dropped] are the ones that landed.
    fun burst(list: ViewGroup, x: Float, y: Float, dropped: Collection<View>) {
        if (!Jelly.enabled(list.context)) return
        val reach = maxOf(list.width, list.height) * REACH
        if (reach <= 0f) return
        for (index in 0 until list.childCount) {
            val cell = list.getChildAt(index)
            if (cell in dropped) continue
            val away = hypot(cell.left + cell.width / 2f - x, cell.top + cell.height / 2f - y)
            cardOf(cell)?.ripple((away / reach * RUN_MS / 2).toLong())
        }
        ring(list, Ring(x, y, reach, list.resources.displayMetrics.density))
    }

    private fun ring(list: ViewGroup, ring: Ring) {
        ring.setBounds(0, 0, list.width, list.height)
        list.overlay.add(ring)
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = RUN_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener { ring.spread(it.animatedValue as Float) }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) = list.overlay.remove(ring)
            })
            start()
        }
    }

    private class Ring(
        private val x: Float,
        private val y: Float,
        private val reach: Float,
        private val density: Float
    ) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            shader = NovaColors.full(x, y)
        }
        private var progress = 0f

        fun spread(value: Float) {
            progress = value
            invalidateSelf()
        }

        override fun draw(canvas: Canvas) {
            // It keeps its strength for most of the way.
            val left = 1f - progress * progress
            // A wide soft band under a thin bright edge.
            paint.strokeWidth = WIDE_DP * density * left
            paint.alpha = (SOFT * left).toInt()
            canvas.drawCircle(x, y, reach * progress, paint)
            paint.strokeWidth = THIN_DP * density
            paint.alpha = (BRIGHT * left).toInt()
            canvas.drawCircle(x, y, reach * progress, paint)
        }

        override fun setAlpha(alpha: Int) = Unit

        override fun setColorFilter(colorFilter: ColorFilter?) {
            paint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

        private companion object {
            const val WIDE_DP = 36f
            const val THIN_DP = 4f
            const val SOFT = 120f
            const val BRIGHT = 255f
        }
    }
}
