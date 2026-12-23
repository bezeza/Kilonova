package com.supernova.launcher.fork.drawer

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.AppDrawerAdapter

// The card that floats beside the strip with the apps of the letter under the finger, over the dimmed menu. A tap
// outside it closes it.
@SuppressLint("ViewConstructor")
internal class LetterIsland(context: Context, private val cells: AppDrawerAdapter, onOutside: () -> Unit) :
    FrameLayout(context) {

    private val density = resources.displayMetrics.density
    private val title = TextView(context).apply {
        textSize = TITLE_SP
        gravity = Gravity.CENTER
    }
    private val columns = GridLayoutManager(context, COLUMNS)
    private val grid = RecyclerView(context).apply {
        layoutManager = columns
        adapter = cells
        itemAnimator = null
    }
    private val card = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(PAD), dp(PAD), dp(PAD), dp(PAD))
        // Its own taps stop here, not at the scrim behind.
        isClickable = true
        elevation = dp(ELEVATION).toFloat()
        addView(title, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        addView(grid, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }
    private var anchor = 0f

    init {
        setBackgroundColor(SCRIM)
        setOnClickListener { onOutside() }
        addView(card)
    }

    // [apps] of [letter], level with it as far as the card fits, clear of the strip.
    // Where it floats and in what colours. [y]: the letter's height; [side]: the strip's width, on the [left] or not.
    class Place(val y: Float, val side: Int, val left: Boolean, val plate: Int, val text: Int)

    fun show(letter: Char, apps: List<LaunchableApp>, place: Place) {
        anchor = place.y
        card.background = GradientDrawable().apply {
            cornerRadius = dp(RADIUS).toFloat()
            setColor(place.plate or OPAQUE)
        }
        title.text = letter.toString()
        title.setTextColor(place.text)
        cells.labelTextColor = place.text
        // No wider than its apps need.
        columns.spanCount = apps.size.coerceIn(1, COLUMNS)
        val width = dp(COLUMN_WIDTH * columns.spanCount + PAD * 2)
        val params = LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT)
        params.gravity = Gravity.TOP or if (place.left) Gravity.START else Gravity.END
        params.marginStart = place.side + dp(GAP)
        params.marginEnd = place.side + dp(GAP)
        card.layoutParams = params
        cells.submit(apps, emptyList(), true, AppDrawerAdapter.Order.A_Z, replace = true)
        grid.scrollToPosition(0)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        // A long list scrolls inside the card rather than growing past the menu.
        grid.layoutParams.height = ViewGroup.LayoutParams.WRAP_CONTENT
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val tallest = MeasureSpec.getSize(heightMeasureSpec) - dp(GAP) * 2
        if (card.measuredHeight > tallest) {
            grid.layoutParams.height = tallest - (card.measuredHeight - grid.measuredHeight)
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        val lowest = (height - card.height - dp(GAP)).coerceAtLeast(dp(GAP))
        val at = (anchor.toInt() - card.height / 2).coerceIn(dp(GAP), lowest)
        card.offsetTopAndBottom(at - card.top)
    }

    private fun dp(value: Int) = (value * density).toInt()

    private companion object {
        const val COLUMNS = 3
        const val COLUMN_WIDTH = 86
        const val PAD = 8
        const val GAP = 8
        const val RADIUS = 24
        const val ELEVATION = 8
        const val TITLE_SP = 18f
        const val OPAQUE = -0x1000000
        val SCRIM = Color.argb(150, 0, 0, 0)
    }
}
