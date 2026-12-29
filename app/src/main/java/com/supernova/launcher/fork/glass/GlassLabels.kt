package com.supernova.launcher.fork.glass

import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.R
import com.supernova.launcher.data.PaneGlass

private const val HALF_SOLID = 128
private const val PALE = 0.5
private const val SHADOW_DP = 2f
private const val SHADOW_COLOUR = 0x99000000.toInt()

// Words on a glass pane that lies on the wallpaper. The glass takes the surface's colour away, and the surface's
// dark words with it onto a dark wallpaper: unless a strong pale tint holds them, they are white with a shadow.
internal object GlassLabels {
    fun light(pane: PaneGlass): Boolean =
        Color.alpha(pane.tint) < HALF_SOLID || ColorUtils.calculateLuminance(pane.tint or Color.BLACK) < PALE

    fun shadow(text: TextView, on: Boolean) {
        val radius = if (on) SHADOW_DP * text.resources.displayMetrics.density else 0f
        text.setShadowLayer(radius, 0f, 0f, SHADOW_COLOUR)
    }

    // Every word under [root], white on a glass that wants it, else as it was: for the settings' picture, whose
    // views stay between changes.
    fun paint(root: View?, pane: PaneGlass?) = words(root, pane != null && light(pane))

    private fun words(root: View?, on: Boolean) {
        if (root is TextView) {
            val before = root.getTag(R.id.tag_fork_glass_text) as? Int
            if (on) {
                if (root.currentTextColor != Color.WHITE) root.setTag(R.id.tag_fork_glass_text, root.currentTextColor)
                root.setTextColor(Color.WHITE)
                shadow(root, true)
            } else if (before != null) {
                root.setTextColor(before)
                shadow(root, false)
                root.setTag(R.id.tag_fork_glass_text, null)
            }
        }
        if (root is ViewGroup) for (i in 0 until root.childCount) words(root.getChildAt(i), on)
    }
}
