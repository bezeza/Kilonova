package com.supernova.launcher.fork.drawer

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

// A column of letters: a tap picks one, a finger slid along it picks each in turn. On top, the switch between the
// two alphabets.
@SuppressLint("ViewConstructor")
internal class LetterStrip(
    context: Context,
    // The letter and the middle of its cell, down the strip.
    private val onLetter: (Char, Float) -> Unit,
    private val onSwitch: () -> Unit
) : LinearLayout(context) {

    private var shown: List<Any>? = null
    private var downOnTop = false

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
    }

    // [other]: the name of the other alphabet's switch, or null with only one alphabet.
    fun show(letters: List<Char>, picked: Char?, other: String?, color: Int) {
        val state = listOf(letters, picked ?: ' ', other.orEmpty(), color)
        if (shown == state) return
        shown = state
        removeAllViews()
        if (other != null) addCell(other, color, false) { onSwitch() }
        letters.forEach { letter ->
            addCell(letter.toString(), color, letter == picked) { onLetter(letter, (it.top + it.bottom) / 2f) }
        }
    }

    private fun addCell(text: String, color: Int, chosen: Boolean, pick: (View) -> Unit) {
        val density = resources.displayMetrics.density
        val cell = TextView(context).apply {
            this.text = text
            textSize = TEXT_SP
            gravity = Gravity.CENTER
            setTextColor(color)
            includeFontPadding = false
            isSelected = chosen
            background = GradientDrawable().apply {
                cornerRadius = CELL_DP * density
                setColor(if (chosen) color and RGB or CHOSEN_ALPHA else 0)
                // The alphabet switch is ringed, so as not to read as one more letter.
                if (text.length > 1) setStroke(density.toInt(), color and RGB or CHOSEN_ALPHA)
            }
            setOnClickListener(pick)
        }
        val width = (WIDTH_DP * density).toInt()
        addView(cell, LayoutParams(width, 0, 1f).apply { gravity = Gravity.CENTER_HORIZONTAL })
    }

    // Cells share the height, none taller than a finger needs: spare room is split above and below. Room is kept
    // under the last one: at the screen's foot "#" lay where the phone's own gesture takes the touch.
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val density = resources.displayMetrics.density
        val tallest = (childCount * CELL_DP * density).toInt()
        val foot = (FOOT_DP * density).toInt()
        val spare = (MeasureSpec.getSize(heightMeasureSpec) - foot - tallest).coerceAtLeast(0) / 2
        if (paddingTop != spare || paddingBottom != spare + foot) setPadding(0, spare, 0, spare + foot)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean = true

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        parent.requestDisallowInterceptTouchEvent(true)
        val cell = cellAt(event.y)
        if (event.actionMasked == MotionEvent.ACTION_DOWN) downOnTop = cell != null && isSwitch(cell)
        // The switch is pressed and let go; the letters answer as the finger passes them.
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> if (!downOnTop) cell?.let(::slideOnto)
            MotionEvent.ACTION_UP -> if (downOnTop && cell != null && isSwitch(cell)) cell.performClick()
        }
        return true
    }

    private fun slideOnto(cell: View) {
        if (!isSwitch(cell) && !cell.isSelected) cell.performClick()
    }

    private fun cellAt(y: Float): View? = (0 until childCount).map(::getChildAt)
        .firstOrNull { y >= it.top && y < it.bottom }

    private fun isSwitch(cell: View) = indexOfChild(cell) == 0 && (shown?.get(2) as? String)?.isNotEmpty() == true

    companion object {
        const val WIDTH_DP = 28
        const val EDGE_DP = 8
        private const val CELL_DP = 30
        private const val FOOT_DP = 40
        private const val TEXT_SP = 13f
        private const val RGB = 0x00FFFFFF
        private const val CHOSEN_ALPHA = 0x40000000
    }
}
