package com.supernova.launcher.fork.folders

import android.util.TypedValue
import android.widget.ImageView
import android.widget.TextView
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

// A folder of two columns cut its name short («Продуктивност»): the card is as wide as the name's row needs.
internal object FolderTitleRoom {

    private const val MOST_DP = 260
    private const val SPARE_DP = 2
    private const val OFF_SCREEN_DP = 48

    // The grid's width: [grid], or the width of the name with [count] (its number, if shown) and [menu] (its
    // button, if any) beside it, up to MOST_DP and clear of the [screen]'s edges.
    fun width(grid: Int, screen: Int, title: TextView, count: Pair<TextView, String>?, menu: ImageView?): Int {
        val density = title.resources.displayMetrics.density
        var row = textWidth(title, title.text.toString()) + (SPARE_DP * density).toInt()
        if (count != null) row += textWidth(count.first, count.second)
        if (menu != null) row += menu.drawable.intrinsicWidth + menu.paddingLeft + menu.paddingRight
        val limit = screen - (OFF_SCREEN_DP * density).toInt()
        return max(grid, min(min(row, (MOST_DP * density).toInt()), limit))
    }

    // Over a full screen the name is large and stands between buttons: a long one is made smaller, not cut.
    fun shrink(title: TextView, leastSp: Float) {
        val room = title.width - title.paddingLeft - title.paddingRight
        val wanted = title.paint.measureText(title.text.toString())
        if (room <= 0 || wanted <= room) return
        val least = leastSp * title.resources.displayMetrics.scaledDensity
        title.setTextSize(TypedValue.COMPLEX_UNIT_PX, max(least, title.textSize * room / wanted * FIT))
    }

    private const val FIT = 0.97f

    private fun textWidth(view: TextView, text: String): Int =
        ceil(view.paint.measureText(text)).toInt() + view.paddingLeft + view.paddingRight
}
