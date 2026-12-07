package com.supernova.launcher.fork.categories

import android.animation.ValueAnimator
import android.view.View
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

// How a card looks while the tiles are being arranged, in place of a shake: it steps back a little and a rim of
// light comes up round it, one tile after another from the top left, and the light keeps running round the rim. The
// tile under the finger shines in full; a dropped one flares once, and the others answer the [Shockwave]. With the
// launcher's animations off the card takes the look at once and nothing moves.
internal class ArrangeLook(private val card: View) : View.OnAttachStateChangeListener {

    private val rim by lazy {
        val density = card.resources.displayMetrics.density
        RimLight(CORNER_DP * density, STROKE_DP * density)
    }
    private var on = false
    private var level = 0f
    private var flare = 0f
    private var bump = 0f
    private var turn = Random.nextFloat() * FULL_TURN
    private var stepping: ValueAnimator? = null
    private var running: ValueAnimator? = null

    var held = false
        set(value) {
            field = value
            apply()
        }

    init {
        card.addOnAttachStateChangeListener(this)
    }

    fun show(arranging: Boolean) {
        on = arranging
        stepping?.cancel()
        run()
        val to = if (arranging) 1f else 0f
        if (!card.isLaidOut || !Jelly.enabled(card.context)) {
            level = to
            apply()
            return
        }
        stepping = animate(level, to, STEP_MS) { level = it }.apply {
            startDelay = if (arranging) delay() else 0L
            interpolator = OvershootInterpolator(TENSION)
            start()
        }
    }

    fun spark() {
        if (Jelly.enabled(card.context)) animate(1f, 0f, FLARE_MS) { flare = it }.start()
    }

    // The ring reaches this tile after [after] ms: it swells and glows for a moment.
    fun ripple(after: Long) {
        animate(0f, PI.toFloat(), RIPPLE_MS) { bump = sin(it).coerceAtLeast(0f) }.apply {
            startDelay = after
            start()
        }
    }

    // A tile off the screen runs nothing, and comes back as it should look.
    override fun onViewAttachedToWindow(v: View) = run()

    override fun onViewDetachedFromWindow(v: View) {
        running?.cancel()
        running = null
        stepping?.cancel()
        level = if (on) 1f else 0f
        apply()
    }

    // The light goes round only while arranging.
    private fun run() {
        running?.cancel()
        running = null
        if (!on || !Jelly.enabled(card.context)) return
        val from = turn
        running = animate(from, from + FULL_TURN, TURN_MS) { turn = it }.apply {
            interpolator = LinearInterpolator()
            repeatCount = ValueAnimator.INFINITE
            start()
        }
    }

    private fun animate(from: Float, to: Float, ms: Long, set: (Float) -> Unit): ValueAnimator =
        ValueAnimator.ofFloat(from, to).apply {
            duration = ms
            addUpdateListener {
                set(it.animatedValue as Float)
                apply()
            }
        }

    // Further down and to the right starts later: a wave across the screen.
    private fun delay(): Long {
        val cell = card.parent as? View ?: return 0L
        val along = (cell.left + cell.top) / card.resources.displayMetrics.density
        return (along * MS_PER_DP).toLong().coerceIn(0L, MOST_DELAY_MS)
    }

    private fun apply() {
        val scale = (1f - (1f - BACK) * level) * (1f + SWELL * bump)
        card.scaleX = scale
        card.scaleY = scale
        val shine = if (held) 1f else maxOf(REST_SHINE * level, flare, bump)
        rim.light(shine, maxOf(flare, bump * HALF, if (held) HALF else 0f), turn)
        card.foreground = if (shine > 0f) rim else null
    }

    private companion object {
        const val CORNER_DP = 24f
        const val STROKE_DP = 2f
        const val BACK = 0.93f
        const val SWELL = 0.05f
        const val HALF = 0.5f
        const val REST_SHINE = 0.9f
        const val STEP_MS = 320L
        const val FLARE_MS = 650L
        const val RIPPLE_MS = 420L
        const val TURN_MS = 3200L
        const val FULL_TURN = 360f
        const val TENSION = 2f
        const val MS_PER_DP = 0.4f
        const val MOST_DELAY_MS = 220L
    }
}
