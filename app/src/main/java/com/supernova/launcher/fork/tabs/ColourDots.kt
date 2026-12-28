package com.supernova.launcher.fork.tabs

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import android.widget.LinearLayout
import com.supernova.launcher.fork.categories.TileTint

// The ready colours above the wheel.
@SuppressLint("ViewConstructor") // Made in code only.
internal class ColourDots(context: Context, picked: (Int) -> Unit) : LinearLayout(context) {
    private val dots = mutableListOf<Swatch>()

    init {
        orientation = VERTICAL
        (TileTint.all.map { it.rgb } + listOf(WHITE, BLACK)).chunked(PER_ROW).forEach { row ->
            val line = LinearLayout(context)
            row.forEach { rgb ->
                val dot = Swatch(context, rgb, TileTint.name(context, rgb) ?: TabColour.hex(rgb)) { picked(rgb) }
                dots.add(dot)
                line.addView(dot)
            }
            // A short last row keeps the others' cell width.
            repeat(PER_ROW - row.size) { line.addView(View(context), LayoutParams(0, 0, 1f)) }
            addView(line)
        }
    }

    fun mark(rgb: Int?) = dots.forEach { it.mark(rgb) }

    private companion object {
        const val PER_ROW = 6
        const val WHITE = 0xFFFFFF
        const val BLACK = 0
    }
}
