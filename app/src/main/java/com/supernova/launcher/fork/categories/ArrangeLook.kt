package com.supernova.launcher.fork.categories

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.view.View
import android.view.animation.OvershootInterpolator

// How a card looks while the tiles are being arranged, in place of a shake: it steps back a little and a rim of
// light comes up round it, one tile after another from the top left. A dropped tile's rim flares once. With the
// launcher's animations off the card takes the look at once and nothing moves.
internal class ArrangeLook(private val card: View) {

    private val rim by lazy {
        val density = card.resources.displayMetrics.density
        RimLight(CORNER_DP * density, STROKE_DP * density)
    }
    private var level = 0f
    private var flare = 0f
    private var stepping: ValueAnimator? = null
    private var flaring: ValueAnimator? = null

    fun show(on: Boolean) {
        stepping?.cancel()
        val to = if (on) 1f else 0f
        if (!card.isLaidOut || !Jelly.enabled(card.context)) {
            level = to
            apply()
            return
        }
        stepping = ValueAnimator.ofFloat(level, to).apply {
            duration = STEP_MS
            startDelay = if (on) delay() else 0L
            interpolator = OvershootInterpolator(TENSION)
            addUpdateListener {
                level = it.animatedValue as Float
                apply()
            }
            start()
        }
    }

    fun spark() {
        if (!Jelly.enabled(card.context)) return
        flaring?.cancel()
        flaring = ValueAnimator.ofFloat(1f, 0f).apply {
            duration = FLARE_MS
            addUpdateListener {
                flare = it.animatedValue as Float
                apply()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    flare = 0f
                    apply()
                }
            })
            start()
        }
    }

    // Further down and to the right starts later: a wave across the screen.
    private fun delay(): Long {
        val cell = card.parent as? View ?: return 0L
        val along = (cell.left + cell.top) / card.resources.displayMetrics.density
        return (along * MS_PER_DP).toLong().coerceIn(0L, MOST_DELAY_MS)
    }

    private fun apply() {
        val scale = 1f - (1f - BACK) * level
        card.scaleX = scale
        card.scaleY = scale
        val shine = maxOf(REST_SHINE * level, flare)
        rim.light(shine, flare)
        card.foreground = if (shine > 0f) rim else null
    }

    private companion object {
        const val CORNER_DP = 24f
        const val STROKE_DP = 1.5f
        const val BACK = 0.93f
        const val REST_SHINE = 0.85f
        const val STEP_MS = 320L
        const val FLARE_MS = 650L
        const val TENSION = 2f
        const val MS_PER_DP = 0.4f
        const val MOST_DELAY_MS = 220L
    }
}
