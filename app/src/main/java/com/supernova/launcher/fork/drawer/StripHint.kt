package com.supernova.launcher.fork.drawer

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface

// The button a tucked strip leaves at the edge, saying what it holds: the letters' two first, or the colours' wheel.
internal class StripHint(private val density: Float) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BACK }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = density
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = TEXT_DP * density
        typeface = Typeface.DEFAULT_BOLD
    }
    private val wheel = DotDrawable(null, false, density)

    var radius = RADIUS_DP * density
        private set

    // No wider than its strip: what stuck out of it would not answer a touch.
    fun fit(width: Int) {
        radius = minOf(RADIUS_DP * density, width / 2f)
    }

    fun draw(canvas: Canvas, x: Float, y: Float, cells: List<Char>, accent: Int) {
        ring.color = accent
        canvas.drawCircle(x, y, radius, fill)
        canvas.drawCircle(x, y, radius, ring)
        if (cells.firstOrNull()?.let(Hue::of) != null) {
            val half = (radius * WHEEL).toInt()
            wheel.setBounds(x.toInt() - half, y.toInt() - half, x.toInt() + half, y.toInt() + half)
            wheel.draw(canvas)
        } else {
            val label = if (cells.any { it in CYRILLIC }) "АЯ" else "AZ"
            canvas.drawText(label, x, y - (text.ascent() + text.descent()) / 2, text)
        }
    }

    private companion object {
        const val RADIUS_DP = 18
        const val TEXT_DP = 13
        const val WHEEL = 0.75f
        const val BACK = 0xB0202020.toInt()
        val CYRILLIC = '\u0400'..'\u04FF'
    }
}
