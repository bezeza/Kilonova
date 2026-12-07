package com.supernova.launcher.fork.categories

import android.animation.Animator
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.content.Context
import android.view.View
import android.view.animation.OvershootInterpolator
import com.supernova.launcher.appGraph
import com.supernova.launcher.ui.Animations
import com.supernova.launcher.ui.Motion

// A tile, or an icon on it, gives under the finger and springs back; a dropped tile settles with the same little
// spring. All of it is off with the launcher's animations, and as fast as they are set.
internal object Jelly {

    private const val TILE_PRESSED = 0.95f
    private const val ICON_PRESSED = 0.88f
    private const val IN_MS = 90L
    private const val OUT_MS = 260L
    private const val LAND_MS = 260L

    // How far past the end the spring goes: about a quarter of the way back for a press, a twentieth for a landing
    // (a dropped tile travels much further than a pressed one).
    private const val PRESS_TENSION = 3f
    private const val LAND_TENSION = 1.2f

    fun tile(view: View, pressed: Boolean) = press(view, pressed, TILE_PRESSED)

    fun icon(view: View, pressed: Boolean) = press(view, pressed, ICON_PRESSED)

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

    fun enabled(context: Context): Boolean = landingMs(context) > 0L

    private fun press(view: View, pressed: Boolean, depth: Float) {
        val ms = duration(view.context, if (pressed) IN_MS else OUT_MS)
        val scale = if (pressed && ms > 0L) depth else 1f
        view.animate().scaleX(scale).scaleY(scale).setDuration(ms)
            .setInterpolator(if (pressed) Motion.OUT else OvershootInterpolator(PRESS_TENSION))
            .start()
    }

    private fun duration(context: Context, baseMs: Long): Long {
        val prefs = context.appGraph.preferences.latest ?: return 0L
        return Animations.duration(prefs, baseMs)
    }
}
