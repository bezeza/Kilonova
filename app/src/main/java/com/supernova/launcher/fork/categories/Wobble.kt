package com.supernova.launcher.fork.categories

import android.animation.ValueAnimator
import android.os.SystemClock
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.sin
import kotlin.random.Random

// The tiles' slow sway while they are being arranged: a smooth wave, each tile in its own time, that fades in and
// settles back. A tile's edges travel as far whatever its size, so a big one turns less than a small one. Skipped
// with the system's or the launcher's animations off.
internal class Wobble(private val view: View) {

    private var sway: ValueAnimator? = null
    private var settle: ValueAnimator? = null

    fun start() {
        if (sway != null || !ValueAnimator.areAnimatorsEnabled() || !Jelly.enabled(view.context)) return
        settle?.cancel()
        val edge = EDGE_DP * view.resources.displayMetrics.density
        val phase = Random.nextFloat() * TURN
        val from = view.rotation
        val since = SystemClock.uptimeMillis()
        sway = ValueAnimator.ofFloat(0f, TURN).apply {
            duration = PERIOD_MS + Random.nextLong(PERIOD_SPREAD_MS)
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                val ramp = ((SystemClock.uptimeMillis() - since) / RAMP_MS).coerceIn(0f, 1f)
                val wave = angle(view.width, edge) * sin(it.animatedValue as Float + phase)
                view.rotation = from + (wave - from) * ramp
            }
            start()
        }
    }

    fun stop() {
        sway?.cancel()
        sway = null
        if (view.rotation == 0f || settle?.isRunning == true) return
        settle = ValueAnimator.ofFloat(view.rotation, 0f).apply {
            duration = SETTLE_MS
            addUpdateListener { view.rotation = it.animatedValue as Float }
            start()
        }
    }

    companion object {
        private const val EDGE_DP = 1.3f
        private const val MOST_DEGREES = 1.3f
        private const val PERIOD_MS = 440L
        private const val PERIOD_SPREAD_MS = 100L
        private const val RAMP_MS = 300f
        private const val SETTLE_MS = 200L
        private const val TURN = (2 * PI).toFloat()
        private const val HALF_TURN_DEGREES = 180f

        // How far a card [width] pixels wide turns for its side to move [edge] pixels.
        fun angle(width: Int, edge: Float): Float =
            if (width <= 0) 0f
            else minOf(MOST_DEGREES, atan(2 * edge / width) * HALF_TURN_DEGREES / PI.toFloat())
    }
}
