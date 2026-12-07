package com.supernova.launcher.fork.categories

import android.animation.ValueAnimator
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.ui.Motion

// How a card looks while the tiles are being arranged, in place of a shake: it steps back a little and gets a fine
// edge in the colour of its text, a firmer one under the finger. With the launcher's animations off it takes the
// look at once.
internal class ArrangeLook(private val card: View) {

    private val density = card.resources.displayMetrics.density
    private val edge = GradientDrawable().apply { cornerRadius = CORNER_DP * density }
    private var level = 0f
    private var stepping: ValueAnimator? = null

    var color = Color.WHITE

    var held = false
        set(value) {
            field = value
            apply()
        }

    fun show(arranging: Boolean) {
        stepping?.cancel()
        val to = if (arranging) 1f else 0f
        val ms = Jelly.landingMs(card.context)
        if (!card.isLaidOut || ms == 0L) {
            level = to
            apply()
            return
        }
        stepping = ValueAnimator.ofFloat(level, to).apply {
            duration = ms
            interpolator = Motion.OUT
            addUpdateListener {
                level = it.animatedValue as Float
                apply()
            }
            start()
        }
    }

    private fun apply() {
        val scale = 1f - (1f - BACK) * level
        card.scaleX = scale
        card.scaleY = scale
        val strength = if (held) HELD else REST * level
        edge.setStroke((STROKE_DP * density).toInt(), ColorUtils.setAlphaComponent(color, (strength * OPAQUE).toInt()))
        card.foreground = if (strength > 0f) edge else null
    }

    private companion object {
        const val CORNER_DP = 24f
        const val STROKE_DP = 1.2f
        const val BACK = 0.95f
        const val REST = 0.22f
        const val HELD = 0.6f
        const val OPAQUE = 255
    }
}
