package com.supernova.launcher.fork.dock

import android.util.TypedValue
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.children
import com.supernova.launcher.R

// A crowded dock's labels drawn smaller, all by the same measure, so that more of each name fits its narrow slot.
// The dock with room to spare keeps the size the settings ask for.
internal object DockLabels {

    private const val ROOMY_DP = 68 // a slot this wide or wider takes the full size
    private const val LEAST = 0.75f

    fun scale(slotWidthPx: Int, density: Float): Float =
        if (slotWidthPx <= 0) 1f else (slotWidthPx / (ROOMY_DP * density)).coerceIn(LEAST, 1f)

    // Every label standing in [bar]'s slots.
    fun fitAll(bar: ViewGroup, slotWidthPx: Int) =
        bar.children.forEach { slot -> slot.findViewById<TextView>(R.id.label)?.let { fit(it, slotWidthPx) } }

    // Call right after the label has been styled, which sets its full size anew.
    fun fit(label: TextView, slotWidthPx: Int) {
        val scale = scale(slotWidthPx, label.resources.displayMetrics.density)
        if (scale < 1f) label.setTextSize(TypedValue.COMPLEX_UNIT_PX, label.textSize * scale)
    }
}
