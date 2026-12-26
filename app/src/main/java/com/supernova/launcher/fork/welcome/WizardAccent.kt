package com.supernova.launcher.fork.welcome

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.view.children

// The first run's own controls in the accent chosen. With the icons as they are, the home screen shows nothing of
// it, so the colour step looked as if a tap did nothing; Next and the steps done show it at once.
internal object WizardAccent {
    private const val LIGHT_ACCENT = 0.4

    // [done] is how many of [progress]'s segments are behind.
    fun paint(next: TextView, progress: ViewGroup, accent: Int, done: Int) {
        next.backgroundTintList = ColorStateList.valueOf(accent)
        next.setTextColor(if (ColorUtils.calculateLuminance(accent) > LIGHT_ACCENT) Color.BLACK else Color.WHITE)
        progress.children.take(done).forEach { (it.background as? GradientDrawable)?.setColor(accent) }
    }
}
