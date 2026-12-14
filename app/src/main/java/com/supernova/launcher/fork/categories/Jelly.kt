package com.supernova.launcher.fork.categories

import android.animation.Animator
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.animation.PropertyValuesHolder
import android.content.Context
import android.view.View
import android.view.animation.OvershootInterpolator
import com.supernova.launcher.appGraph
import com.supernova.launcher.fork.motion.ForkMotion
import com.supernova.launcher.ui.Animations
import com.supernova.launcher.ui.Motion

// A tile, or an icon on it, gives under the finger and springs back; a dropped tile settles with the same little
// spring. All of it is off with the launcher's animations, and as fast as they are set. The mosaic's other motion
// takes its durations here too ([arrive], [landingMs]), so that holds for it as well.
internal object Jelly {

    private const val TILE_PRESSED = 0.95f
    private const val IN_MS = 90L
    private const val OUT_MS = 260L
    private const val LAND_MS = 260L
    private const val ARRIVE_MS = 180L
    private const val ARRIVE_SCALE = 0.96f

    // How far past the end the spring goes: about a quarter of the way back for a press, a twentieth for a landing
    // (a dropped tile travels much further than a pressed one).
    private const val PRESS_TENSION = 3f
    private const val LAND_TENSION = 1.2f

    fun tile(view: View, pressed: Boolean) = press(view, pressed, TILE_PRESSED)

    fun icon(view: View, pressed: Boolean) = press(view, pressed, ForkMotion.ICON_PRESSED)

    fun landingMs(context: Context): Long = duration(context, LAND_MS)

    fun landing() = OvershootInterpolator(LAND_TENSION)

    // A dropped tile comes down to its own size. Not by view.animate(): the list's item animator (arrange mode)
    // cancels that one, and the tile stayed big.
    fun settle(view: View): Animator = ObjectAnimator.ofPropertyValuesHolder(
        view,
        PropertyValuesHolder.ofFloat(View.SCALE_X, 1f),
        PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f),
        PropertyValuesHolder.ofFloat(View.ALPHA, 1f),
        PropertyValuesHolder.ofFloat(View.TRANSLATION_Z, 0f)
    ).apply {
        duration = landingMs(view.context)
        interpolator = landing()
        start()
    }

    // A screen, or the tiles under it, comes in: from a little smaller and from nothing. Only what comes is moved,
    // what it replaces is gone at once, so the two are never seen through each other. With animations off it is
    // simply there.
    fun arrive(view: View) {
        view.animate().cancel()
        val ms = duration(view.context, ARRIVE_MS)
        val from = ms > 0L
        view.alpha = if (from) 0f else 1f
        view.scaleX = if (from) ARRIVE_SCALE else 1f
        view.scaleY = if (from) ARRIVE_SCALE else 1f
        if (from) {
            view.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(ms).setInterpolator(Motion.OUT).start()
        }
    }

    fun enabled(context: Context): Boolean = landingMs(context) > 0L

    private fun press(view: View, pressed: Boolean, depth: Float) {
        val icon = depth == ForkMotion.ICON_PRESSED
        val inMs = if (icon) ForkMotion.ICON_IN_MS else IN_MS
        val inCurve = if (icon) ForkMotion.CURVE else Motion.OUT
        val ms = duration(view.context, if (pressed) inMs else OUT_MS)
        val scale = if (pressed && ms > 0L) depth else 1f
        view.animate().scaleX(scale).scaleY(scale).setDuration(ms)
            .setInterpolator(if (pressed) inCurve else OvershootInterpolator(PRESS_TENSION))
            .start()
    }

    // As the launcher's setting has it, and none at all while the system's animations are off (Remove animations,
    // or an animator scale of 0 in the developer options).
    fun duration(context: Context, baseMs: Long): Long {
        if (!ValueAnimator.areAnimatorsEnabled()) return 0L
        val prefs = context.appGraph.preferences.latest ?: return 0L
        return Animations.duration(prefs, baseMs)
    }
}
