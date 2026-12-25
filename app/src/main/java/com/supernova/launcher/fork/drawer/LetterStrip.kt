package com.supernova.launcher.fork.drawer

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.children
import androidx.core.view.isNotEmpty
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.R
import com.supernova.launcher.ui.LabelFont
import com.supernova.launcher.ui.LabelStyler
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

// A column of letters: a tap picks one, a finger slid along it picks each in turn. On top, the switch between the
// two alphabets.
@SuppressLint("ViewConstructor")
@Suppress("TooManyFunctions") // A view: most are its own overrides.
internal class LetterStrip(
    context: Context,
    // The letter and the middle of its cell, down the strip.
    private val onLetter: (Char, Float) -> Unit,
    // The text of the switch pressed.
    private val onSwitch: (String) -> Unit
) : LinearLayout(context) {

    private var shown: List<Any>? = null
    private var switches: List<String> = emptyList()
    private var cells: List<Char> = emptyList()
    private var downOnTop = false

    // The colour of the letter picked; set before [show].
    var accent = 0

    // Letters with no app under them: faint, and passed over. Set before [show].
    var absent: Set<Char> = emptySet()

    // Set before [show].
    var style = StripStyle.PLAIN

    var haptic = LetterHaptic.NORMAL

    // The letters' size in percent and font; set before [show].
    var size = PERCENT
    var font = LabelFont.DEFAULT

    private val plate = Paint(Paint.ANTI_ALIAS_FLAG)

    // Which way is into the screen: 1 for a strip on the left, -1 on the right.
    var inward = -1

    // At the foot of the screen, under the thumb: the cells then smaller, so that they can stand low.
    var low = false
        set(value) {
            if (field != value) requestLayout()
            field = value
        }

    // False with the launcher's animations off: the letters then stay where they are.
    var waves = true

    // Where the finger is while it is down: the letters around it swell out in a wave.
    private var finger: Float? = null

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        // The wave's letters leave the strip; its padding would cut them off.
        clipToPadding = false
        clipChildren = false
        setWillNotDraw(false)
    }

    // The capsule behind the letters, no longer than they are.
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        plate.color = style.plate ?: return
        val first = getChildAt(0) ?: return
        val last = getChildAt(childCount - 1)
        val half = PLATE_DP * resources.displayMetrics.density / 2
        val middle = width / 2f
        val top = first.top.toFloat()
        canvas.drawRoundRect(middle - half, top, middle + half, last.bottom.toFloat(), half, half, plate)
    }

    // [others]: the switches over the letters, to the other alphabet or to the colours.
    fun show(letters: List<Char>, picked: Char?, others: List<String>, color: Int) {
        val state = listOf(letters, picked ?: ' ', others, color, accent, absent, style, size, font)
        if (shown == state) return
        shown = state
        removeAllViews()
        val own = style.text ?: color
        switches = others
        cells = letters
        others.forEach { other -> addCell(other, own, false) { onSwitch(other) } }
        letters.forEach { letter ->
            addCell(letter.toString(), own, letter == picked) { onLetter(letter, (it.top + it.bottom) / 2f) }
        }
        invalidate()
    }

    private fun addCell(text: String, color: Int, chosen: Boolean, pick: (View) -> Unit) {
        val density = resources.displayMetrics.density
        val cell = TextView(context).apply {
            this.text = text
            textSize = TEXT_SP
            gravity = Gravity.CENTER
            setTextColor(if (chosen) accent else color)
            if (chosen) typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            // Legible on a light wallpaper through a see-through menu too.
            val halo = if (ColorUtils.calculateLuminance(color) > HALF) Color.BLACK else Color.WHITE
            setShadowLayer(SHADOW, 0f, 0f, halo)
            contentDescription = spoken(context, text)
            isSelected = chosen
            background = GradientDrawable().apply {
                cornerRadius = CELL_DP * density
                // The alphabet switch is ringed, so as not to read as one more letter.
                if (text.length > 1) setStroke(density.toInt(), color and RGB or CHOSEN_ALPHA)
            }
            setOnClickListener(pick)
            if (text.length == 1 && text.first() in absent) {
                isEnabled = false
                alpha = ABSENT_ALPHA
            }
            dress(style, text, chosen, accent)
            restyle(font, if (text.length == 1) size else PERCENT)
            paintColour(text, chosen)
            // Its full size, to come back to where the strip has the room again.
            tag = textSize
        }
        val width = (WIDTH_DP * density).toInt()
        addView(cell, LayoutParams(width, 0, 1f).apply { gravity = Gravity.CENTER_HORIZONTAL })
    }

    // Cells share the height, none taller than a finger needs: spare room is split above and below. Room is kept
    // under the last one: at the screen's foot "#" lay where the phone's own gesture takes the touch.
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val density = resources.displayMetrics.density
        val tallest = (childCount * (if (low) LOW_CELL_DP else CELL_DP) * density).toInt()
        val foot = (FOOT_DP * density).toInt()
        val spare = (MeasureSpec.getSize(heightMeasureSpec) - foot - tallest).coerceAtLeast(0)
        val above = if (low) spare else spare / 2
        val under = spare - above + foot
        if (paddingTop != above || paddingBottom != under) setPadding(0, above, 0, under)
        if (isNotEmpty()) fitText((MeasureSpec.getSize(heightMeasureSpec) - above - under) / childCount)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    // The cells are made anew on every pick, so the wave is laid on them as they are placed.
    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        wave()
    }

    private fun wave(ease: Boolean = false) {
        val density = resources.displayMetrics.density
        for (cell in (0 until childCount).map(::getChildAt)) {
            val away = finger?.takeIf { waves }?.let { abs((cell.top + cell.bottom) / 2f - it) / (REACH_DP * density) }
            val swell = if (away == null || away >= 1f) 0f else (cos(away * PI.toFloat()) + 1f) / 2f
            val shift = inward * swell * WAVE_DP * density
            val scale = 1f + swell * GROWTH
            cell.animate().cancel()
            if (ease) {
                cell.animate().translationX(shift).scaleX(scale).scaleY(scale).setDuration(SETTLE_MS).start()
            } else {
                cell.translationX = shift
                cell.scaleX = scale
                cell.scaleY = scale
            }
        }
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
        val lifted = event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL
        finger = if (lifted || downOnTop) null else event.y
        wave(ease = lifted)
        return true
    }

    private fun slideOnto(cell: View) {
        if (isSwitch(cell) || cell.isSelected || !cell.isEnabled) return
        // A tick on each new letter, as the phone's own pickers give.
        haptic.effect?.let(::performHapticFeedback)
        cell.performClick()
    }

    private fun isSwitch(cell: View) = indexOfChild(cell) < switches.size

    // The middle of [letter]'s cell down the strip, or null without one.
    fun middleOf(letter: Char): Float? = cells.indexOf(letter).takeIf { it >= 0 }
        ?.let { getChildAt(it + switches.size) }
        ?.let { (it.top + it.bottom) / 2f }

    companion object {
        const val WIDTH_DP = 42
        const val EDGE_DP = 8

        // How far the letter under the finger stands out, and so how far the island keeps from the strip.
        const val WAVE_DP = 24
        private const val REACH_DP = 110
        private const val GROWTH = 0.4f
        private const val SETTLE_MS = 150L
        private const val CELL_DP = 40
        private const val LOW_CELL_DP = 30
        private const val FOOT_DP = 40
        private const val TEXT_SP = 20f
        const val PERCENT = 100

        // The switch to the colours.
        const val COLOURS = "●●"
        private const val SHADOW = 3f
        private const val ABSENT_ALPHA = 0.35f
        private const val HALF = 0.5
        private const val PLATE_DP = 36
        private const val RGB = 0x00FFFFFF
        private const val CHOSEN_ALPHA = 0x40000000
    }
}

// A whole alphabet leaves each letter little height: the text gives way before the letters run into each other.
private fun ViewGroup.fitText(cell: Int) {
    for (letter in children.filterIsInstance<TextView>()) {
        val size = minOf(letter.tag as Float, cell * TEXT_SHARE)
        if (letter.textSize != size) letter.setTextSize(TypedValue.COMPLEX_UNIT_PX, size)
    }
}

private const val TEXT_SHARE = 0.78f

private fun ViewGroup.cellAt(y: Float): View? = (0 until childCount).map(::getChildAt)
    .firstOrNull { y >= it.top && y < it.bottom }

// The font and size picked for the letters, over what the style gave.
private fun TextView.restyle(font: LabelFont, percent: Int) {
    if (font != LabelFont.DEFAULT) {
        val weight = if (typeface?.isBold == true) Typeface.BOLD else Typeface.NORMAL
        setTypeface(Typeface.create(LabelStyler.typefaceFor(font), weight))
    }
    setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize * percent / LetterStrip.PERCENT)
}

// What a style of its own adds to a plain cell.
private fun TextView.dress(style: StripStyle, text: String, chosen: Boolean, accent: Int) {
    if (style == StripStyle.PLAIN) return
    // The letters of two-alphabet switch keep their size: they have to fit the capsule.
    if (text.length == 1) typeface = Typeface.DEFAULT_BOLD
    if (style == StripStyle.BOLD) {
        if (text.length == 1) textSize = BOLD_SP
        if (!isEnabled) this.text = "·"
    }
    if (chosen) {
        setTextColor(if (ColorUtils.calculateLuminance(accent) > DARK_ON) Color.BLACK else Color.WHITE)
        setShadowLayer(0f, 0f, 0f, 0)
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(accent)
        }
    }
}

// A colour's cell is a dot of it, ringed when picked; the switch to the colours is a dot of them all.
private fun TextView.paintColour(text: String, chosen: Boolean) {
    val hue = Hue.of(text.first())
    if (hue == null && text != LetterStrip.COLOURS) return
    this.text = "●"
    // The glyph is small for its size.
    setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize * DOT_GROWTH)
    setShadowLayer(DOT_SHADOW, 0f, 0f, if (hue == Hue.BLACK) Color.WHITE else Color.BLACK)
    if (hue == null) {
        val all = intArrayOf(Hue.RED.dot, Hue.YELLOW.dot, Hue.GREEN.dot, Hue.BLUE.dot, Hue.PURPLE.dot)
        // Across the dot, which stands in the middle of its cell.
        val cell = LetterStrip.WIDTH_DP * resources.displayMetrics.density
        paint.shader = LinearGradient(
            cell * GRADIENT_FROM, 0f, cell * GRADIENT_TO, 0f, all, null, Shader.TileMode.CLAMP
        )
        return
    }
    setTextColor(hue.dot)
    background = if (!chosen) null else GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setStroke((2 * resources.displayMetrics.density).toInt(), hue.dot)
    }
}

private const val DOT_SHADOW = 3f
private const val DOT_GROWTH = 1.6f
private const val GRADIENT_FROM = 0.35f
private const val GRADIENT_TO = 0.65f
private const val BOLD_SP = 23f
private const val DARK_ON = 0.4

// What a screen reader says for a cell: a letter, the "#" of the rest, or the switch to the other alphabet.
private fun spoken(context: Context, text: String): String = when {
    text == LetterStrip.COLOURS -> context.getString(R.string.fork_colours_show)
    Hue.of(text.first()) != null -> context.getString(Hue.of(text.first())!!.label)
    text == "AZ" -> context.getString(R.string.fork_letters_show_latin)
    text.length > 1 -> context.getString(R.string.fork_letters_show_cyrillic)
    text.first() == Letters.OTHER -> context.getString(R.string.fork_letters_other)
    else -> context.getString(R.string.fork_letter_cell, text)
}
