package com.supernova.launcher.fork.drawer

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.view.children
import com.supernova.launcher.R

// The controls of the island's settings window, added to the column [into].
internal class TuneViews(private val into: LinearLayout, private val accent: Int) {

    private val context: Context = into.context
    private val density = context.resources.displayMetrics.density
    private val text = context.getColor(R.color.textPrimary)

    private fun dp(value: Int) = (value * density).toInt()

    private fun label(value: String) = TextView(context).apply {
        this.text = value
        textSize = LABEL_SP
        setTextColor(this@TuneViews.text)
    }

    private fun chip(value: String, chosen: Boolean, pick: () -> Unit) = label(value).apply {
        setPadding(dp(PAD), dp(GAP), dp(PAD), dp(GAP))
        minHeight = dp(TOUCH)
        gravity = Gravity.CENTER
        background = plate(chosen)
        isSelected = chosen
        setOnClickListener { pick() }
    }

    private fun plate(chosen: Boolean) = GradientDrawable().apply {
        cornerRadius = dp(TOUCH).toFloat()
        setColor(if (chosen) accent and RGB or CHOSEN else 0)
        setStroke(dp(1), text and RGB or if (chosen) SOLID else CHOSEN)
    }

    // A button of its own, in the middle of its line.
    fun button(title: Int, act: () -> Unit) {
        val params = below(dp(GAP), ViewGroup.LayoutParams.WRAP_CONTENT)
        params.gravity = Gravity.CENTER_HORIZONTAL
        into.addView(chip(context.getString(title), false, act), params)
    }

    // One of [names] in a line of chips.
    fun chips(title: Int, names: List<Int>, current: Int, pick: (Int) -> Unit) {
        into.addView(label(context.getString(title)), below(dp(GAP)))
        val row = LinearLayout(context)
        names.forEachIndexed { index, name ->
            val view = chip(context.getString(name), index == current) {
                row.children.forEachIndexed { at, other ->
                    other.isSelected = at == index
                    other.background = plate(at == index)
                }
                pick(index)
            }
            row.addView(view, below(dp(GAP), ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(GAP) })
        }
        into.addView(HorizontalScrollView(context).apply { addView(row) })
    }

    // [unit] stands after the number.
    fun slider(title: Int, range: IntRange, current: Int, unit: String = "", set: (Int) -> Unit) {
        val name = context.getString(title)
        fun said(value: Int) = listOf(name, value.toString() + unit).joinToString(": ")
        val caption = label(said(current))
        into.addView(caption, below(dp(GAP)))
        val bar = SeekBar(context).apply {
            max = range.last - range.first
            progress = current - range.first
            minimumHeight = dp(TOUCH)
            contentDescription = name
        }
        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                caption.text = said(range.first + progress)
                set(range.first + progress)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
        })
        into.addView(bar, below(dp(GAP)))
    }

    // Stacked with [gap] above.
    private fun below(gap: Int, width: Int = ViewGroup.LayoutParams.MATCH_PARENT) =
        LinearLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = gap }

    private companion object {
        const val PAD = 16
        const val GAP = 6
        const val TOUCH = 48
        const val LABEL_SP = 14f
        const val RGB = 0x00FFFFFF
        const val CHOSEN = 0x66000000
        const val SOLID = -0x1000000
    }
}
