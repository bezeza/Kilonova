package com.supernova.launcher.fork.tabs

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import androidx.core.graphics.ColorUtils

// The bubble behind the picked tab. The bar tints it with the tab's colour; a plain
// tint would flatten a shine, so the tint is taken here as the colour to paint.
internal class TabPill(radius: Float) : GradientDrawable() {
    private var tint = Color.WHITE

    var glossy = false
        set(value) {
            field = value
            repaint()
        }

    init {
        cornerRadius = radius
        repaint()
    }

    override fun setTintList(tint: ColorStateList?) {
        this.tint = tint?.defaultColor ?: return
        repaint()
    }

    private fun repaint() {
        // Matte is a gradient of one colour: setColor would leave a shine's shader painting.
        if (!glossy) {
            colors = intArrayOf(tint, tint)
            return
        }
        val alpha = Color.alpha(tint)
        fun toward(other: Int, share: Float) =
            ColorUtils.setAlphaComponent(ColorUtils.blendARGB(tint, other, share), alpha)
        val top = ColorUtils.setAlphaComponent(ColorUtils.blendARGB(tint, Color.WHITE, TOP), FULL)
        colors = intArrayOf(top, toward(Color.WHITE, MIDDLE), tint, toward(Color.BLACK, BOTTOM))
    }

    private companion object {
        const val TOP = 0.6f
        const val MIDDLE = 0.25f
        const val BOTTOM = 0.2f
        const val FULL = 0xFF
    }
}
