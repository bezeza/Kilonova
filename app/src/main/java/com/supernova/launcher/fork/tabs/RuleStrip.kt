package com.supernova.launcher.fork.tabs

import android.content.Context
import android.widget.FrameLayout

// The strip with the rule under the All tab's top row, at the height [wanted] gives (0: its own). Asked as it is
// measured: the top row above it has its height by then (TabHeader.stripPx).
internal class RuleStrip(context: Context) : FrameLayout(context) {
    var wanted: () -> Int = { 0 }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val height = wanted()
        val spec = if (height > 0) MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY) else heightMeasureSpec
        super.onMeasure(widthMeasureSpec, spec)
    }
}
