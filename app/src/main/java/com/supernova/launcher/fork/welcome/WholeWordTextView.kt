package com.supernova.launcher.fork.welcome

import android.content.Context
import android.util.TypedValue
import android.view.View
import androidx.appcompat.widget.AppCompatTextView

// A choice's name on a narrow card. A word wider than the card was broken in the middle ("Моношир / инный"), so the
// text gets smaller until the longest word fits.
internal class WholeWordTextView(context: Context) : AppCompatTextView(context) {
    private var wanted = 0f

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val room = View.MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        if (wanted == 0f) wanted = textSize
        if (room > 0 && View.MeasureSpec.getMode(widthMeasureSpec) != View.MeasureSpec.UNSPECIFIED) {
            paint.textSize = wanted
            val longest = text.split(' ').maxOf { paint.measureText(it) }
            val size = if (longest > room) wanted * room / longest * SLACK else wanted
            paint.textSize = textSize
            if (size != textSize) setTextSize(TypedValue.COMPLEX_UNIT_PX, size)
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private companion object {
        const val SLACK = 0.97f
    }
}
