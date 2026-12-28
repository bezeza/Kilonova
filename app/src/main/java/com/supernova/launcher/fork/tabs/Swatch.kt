package com.supernova.launcher.fork.tabs

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.google.android.material.color.MaterialColors
import com.supernova.launcher.ui.PressScale
import com.supernova.launcher.ui.dp

private const val DOT_DP = 34
private const val CELL_DP = 46
private const val RING_DP = 1
private const val PICKED_DP = 4
private const val OPAQUE = 0xFF shl 24
private const val RING = 0x80808080.toInt()

// One colour of the picker: a dot in a cell big enough for a finger, ringed while it is the picked one.
@SuppressLint("ViewConstructor") // Made in code only.
internal class Swatch(context: Context, private val rgb: Int, name: String, tap: () -> Unit) : FrameLayout(context) {
    private val dot = View(context)

    init {
        contentDescription = name
        addView(dot, LayoutParams(context.dp(DOT_DP), context.dp(DOT_DP), Gravity.CENTER))
        // Cells share their row's width, so seven of them fit where six do.
        layoutParams = LinearLayout.LayoutParams(0, context.dp(CELL_DP), 1f)
        setOnClickListener { tap() }
        PressScale.attach(this)
        mark(null)
    }

    fun mark(picked: Int?) {
        isSelected = picked == rgb
        val ring = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface)
        dot.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(rgb or OPAQUE)
            setStroke(context.dp(if (isSelected) PICKED_DP else RING_DP), if (isSelected) ring else RING)
        }
    }
}
