package com.supernova.launcher.fork.tabs

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.widget.LinearLayout
import android.widget.SeekBar
import com.supernova.launcher.R
import kotlin.math.abs

// The wheel with a slider under it from black through the wheel's colour to white.
@SuppressLint("ViewConstructor")
internal class ColourField(context: Context, private val picked: (Int) -> Unit) : LinearLayout(context) {

    private val density = resources.displayMetrics.density

    // The wheel's colour at full brightness; the slider shades it.
    private var base = WHITE

    private val wheel = ColourWheel(context) {
        base = it
        paintTrack()
        send()
    }

    private val track = GradientDrawable().apply {
        orientation = GradientDrawable.Orientation.LEFT_RIGHT
        cornerRadius = TRACK_DP * density
        setSize(0, (TRACK_DP * density).toInt())
    }

    private val shade = SeekBar(context).apply {
        max = HALF * 2
        progress = HALF
        progressDrawable = track
        splitTrack = false
        contentDescription = context.getString(R.string.fork_colour_shade)
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, value: Int, fromUser: Boolean) {
                if (fromUser) send()
            }

            override fun onStartTrackingTouch(bar: SeekBar) = Unit

            override fun onStopTrackingTouch(bar: SeekBar) = Unit
        })
    }

    init {
        orientation = VERTICAL
        wheel.contentDescription = context.getString(R.string.fork_colour_wheel)
        addView(wheel, LayoutParams(LayoutParams.MATCH_PARENT, (WHEEL_DP * density).toInt()))
        addView(shade, LayoutParams(LayoutParams.MATCH_PARENT, (SLIDER_DP * density).toInt()))
        paintTrack()
    }

    // Puts [rgb] on the wheel and the slider: it is its hue at full brightness, darkened.
    fun show(rgb: Int) {
        val hsv = FloatArray(PARTS)
        Color.colorToHSV(rgb, hsv)
        val brightness = hsv[PARTS - 1]
        hsv[PARTS - 1] = 1f
        base = Color.HSVToColor(hsv) and WHITE
        wheel.show(base)
        shade.progress = (brightness * HALF).toInt()
        paintTrack()
    }

    private fun paintTrack() {
        track.colors = intArrayOf(Color.BLACK, base or Color.BLACK, Color.WHITE)
    }

    private fun send() {
        val step = (shade.progress - HALF) / HALF.toFloat()
        picked(TabColour.mix(base, if (step < 0) 0 else WHITE, abs(step)))
    }

    private companion object {
        const val WHITE = 0xFFFFFF
        const val HALF = 100
        const val PARTS = 3
        const val WHEEL_DP = 200
        const val SLIDER_DP = 44
        const val TRACK_DP = 8
    }
}
