package com.supernova.launcher.fork.island

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Paint
import android.view.View
import android.view.ViewOutlineProvider
import android.view.animation.Interpolator
import android.widget.FrameLayout

// The black shape itself: a rounded rectangle hung from the top middle of
// this view, whose size moves while the view's own stays. What is inside is
// cut to it.
class IslandBody(context: Context) : FrameLayout(context) {

    class Step(val width: Int, val height: Int, val ms: Long, val curve: Interpolator)

    private val density = resources.displayMetrics.density
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = IslandMotion.STROKE_DP * density
        color = IslandMotion.STROKE_COLOR
    }
    private var running: Animator? = null

    var shapeWidth = 0f
        private set
    var shapeHeight = 0f
        private set

    // Where the shape is or is going.
    var targetWidth = 0
        private set
    var targetHeight = 0
        private set

    init {
        setBackgroundColor(Color.BLACK)
        clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                val left = ((width - shapeWidth) / 2).toInt()
                outline.setRoundRect(left, 0, left + shapeWidth.toInt(), shapeHeight.toInt(), radius())
            }
        }
    }

    // One size after another; `done` runs at the end unless another run cuts in.
    fun run(steps: List<Step>, done: () -> Unit = {}) {
        running?.let {
            it.removeAllListeners()
            it.cancel()
        }
        val last = steps.last()
        targetWidth = last.width
        targetHeight = last.height
        var fromWidth = shapeWidth
        var fromHeight = shapeHeight
        val parts = steps.map { step ->
            stepAnimator(step, fromWidth, fromHeight).also {
                fromWidth = step.width.toFloat()
                fromHeight = step.height.toFloat()
            }
        }
        running = AnimatorSet().apply {
            playSequentially(parts)
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    running = null
                    done()
                }
            })
            start()
        }
    }

    private fun stepAnimator(step: Step, fromWidth: Float, fromHeight: Float): Animator =
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = step.ms
            interpolator = step.curve
            addUpdateListener {
                val done = it.animatedFraction
                setShape(
                    fromWidth + (step.width - fromWidth) * done,
                    fromHeight + (step.height - fromHeight) * done
                )
            }
        }

    private fun setShape(width: Float, height: Float) {
        shapeWidth = width
        shapeHeight = height
        invalidateOutline()
        invalidate()
    }

    // A capsule while it is low, a card's corners once it is tall.
    private fun radius(): Float = minOf(shapeHeight / 2, IslandMotion.CARD_RADIUS_DP * density)

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        val inset = stroke.strokeWidth / 2
        val left = (width - shapeWidth) / 2 + inset
        canvas.drawRoundRect(
            left, inset, left + shapeWidth - 2 * inset, shapeHeight - inset, radius(), radius(), stroke
        )
    }
}
