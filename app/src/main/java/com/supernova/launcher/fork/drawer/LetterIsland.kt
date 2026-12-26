package com.supernova.launcher.fork.drawer

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.AppDrawerAdapter

// The card that floats beside the strip with the apps of the letter under the finger, over the dimmed menu. A tap
// outside it closes it.
@SuppressLint("ViewConstructor")
internal class LetterIsland(
    context: Context,
    private val cells: AppDrawerAdapter,
    private val onOutside: () -> Unit,
    onGear: () -> Unit
) : FrameLayout(context) {

    private val density = resources.displayMetrics.density

    // The letter and how many apps stand under it, each on a chip.
    private val title = chip(TITLE_SP)
    private val count = chip(COUNT_SP)

    // To the island's own settings.
    private val gear = button(R.drawable.ic_menu_settings, R.string.fork_island_settings, onGear)
    private val close = button(R.drawable.ic_fork_close, R.string.fork_island_close) { onOutside() }
    private val header = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        addView(title, LinearLayout.LayoutParams(dp(CHIP), dp(CHIP)))
        addView(count, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(CHIP)).apply {
            marginStart = dp(PAD)
        })
        addView(View(context), LinearLayout.LayoutParams(0, 0, 1f))
        addView(gear, LinearLayout.LayoutParams(dp(GEAR), dp(GEAR)))
        addView(close, LinearLayout.LayoutParams(dp(GEAR), dp(GEAR)))
    }
    private val columns = GridLayoutManager(context, 1)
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
        addView(header, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        addView(grid, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }
    private var anchor = 0f
    private var shown: Char? = null
    private var spot = LetterPlace.LETTER

    init {
        setOnClickListener { onOutside() }
        addView(card)
    }

    // Where it floats. [y]: the letter's height; [side]: a strip's width; [room]: the width between the strips'
    // places.
    class Place(val y: Float, val side: Int, val left: Boolean, val room: Int, val spot: LetterPlace)

    // Its colours and the user's settings for it; [moves] is false with the launcher's animations off.
    class Look(val plate: Int, val text: Int, val accent: Int, val options: LetterOptions, val moves: Boolean)

    fun show(letter: Char, apps: List<LaunchableApp>, place: Place, look: Look) {
        val fresh = visibility != View.VISIBLE
        val turned = fresh || shown != letter
        shown = letter
        val hue = Hue.of(letter)
        val name = hue?.let { context.getString(it.label) }
        val motion = if (look.moves) look.options.motion else LetterMotion.NONE
        // The card grows from the old letter's place and size into the new one's.
        if (!fresh && motion != LetterMotion.NONE) IslandMotion.morph(this, card, motion)
        visibility = View.VISIBLE
        anchor = place.y
        spot = place.spot
        paint(look)
        title.text = if (hue == null) letter.toString() else "●"
        hue?.let { title.setTextColor(it.dot) }
        title.contentDescription = name
        count.text = context.getString(R.string.fork_island_count, apps.size)
        ViewCompat.setAccessibilityPaneTitle(
            card, name ?: context.getString(R.string.fork_letter_apps, letter.toString())
        )
        stand(apps.size, place, look.options)
        cells.submit(apps, emptyList(), true, AppDrawerAdapter.Order.A_Z, replace = true)
        grid.scrollToPosition(0)
        if (turned && motion == LetterMotion.CASCADE) IslandMotion.cascade(grid, apps.size)
        if (fresh && motion != LetterMotion.NONE) IslandMotion.arrive(card, motion, place)
    }

    private fun paint(look: Look) {
        val options = look.options
        val plate = when (options.tint) {
            IslandTint.MENU -> look.plate
            IslandTint.ACCENT -> ColorUtils.blendARGB(look.accent, Color.BLACK, ACCENT_SHADE)
            else -> options.tint.color ?: look.plate
        }
        // The menu's own text colour may not show on a colour that is not the menu's.
        val text = if (options.tint == IslandTint.MENU) look.text else Color.WHITE
        card.background = GradientDrawable().apply {
            cornerRadius = dp(options.radius).toFloat()
            setColor(plate and RGB or (options.opacity * FULL / PERCENT shl ALPHA))
            setStroke(dp(1), look.accent and RGB or (EDGE shl ALPHA))
        }
        // A see-through card would show its own shadow.
        card.elevation = if (options.opacity < PERCENT) 0f else dp(ELEVATION).toFloat()
        setBackgroundColor(Color.argb(options.dim * FULL / PERCENT, 0, 0, 0))
        title.setTextColor(if (options.tint == IslandTint.ACCENT) Color.WHITE else look.accent)
        title.background = chipPlate(look.accent)
        count.setTextColor(text)
        count.background = chipPlate(text)
        gear.setColorFilter(text)
        close.setColorFilter(text)
        cells.labelTextColor = text
    }

    private fun stand(apps: Int, place: Place, options: LetterOptions) {
        // No wider than its apps need.
        columns.spanCount = apps.coerceIn(1, options.columns)
        val column = COLUMN_WIDTH * options.icon.coerceAtLeast(PERCENT) / PERCENT
        // Never narrower than the header's chips and buttons.
        val wanted = dp(column * columns.spanCount + PAD * 2).coerceAtLeast(dp(HEADER))
        val width = minOf(wanted, place.room - dp(GAP) * 2)
        val params = LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT)
        params.gravity = when (spot) {
            LetterPlace.LETTER -> Gravity.TOP or if (place.left) Gravity.START else Gravity.END
            LetterPlace.BOTTOM -> Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            LetterPlace.TOP -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
            LetterPlace.CENTER -> Gravity.CENTER
        }
        params.topMargin = dp(GAP)
        // Clear of the phone's own gesture at the foot.
        params.bottomMargin = dp(FOOT)
        params.marginStart = place.side + dp(GAP)
        params.marginEnd = place.side + dp(GAP)
        card.layoutParams = params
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
        if (spot != LetterPlace.LETTER) return
        val lowest = (height - card.height - dp(GAP)).coerceAtLeast(dp(GAP))
        val at = (anchor.toInt() - card.height / 2).coerceIn(dp(GAP), lowest)
        card.offsetTopAndBottom(at - card.top)
    }

    private fun dp(value: Int) = (value * density).toInt()

    private fun chip(size: Float) = TextView(context).apply {
        textSize = size
        gravity = Gravity.CENTER
        minWidth = dp(CHIP)
        setPadding(dp(PAD), 0, dp(PAD), 0)
    }

    private fun chipPlate(color: Int) = GradientDrawable().apply {
        cornerRadius = dp(PAD).toFloat()
        setColor(color and RGB or (CHIP_ALPHA shl ALPHA))
    }

    private fun button(icon: Int, label: Int, act: () -> Unit) = ImageButton(context).apply {
        setImageResource(icon)
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        setPadding(dp(PAD), dp(PAD), dp(PAD), dp(PAD))
        val ripple = TypedValue()
        context.theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, ripple, true)
        setBackgroundResource(ripple.resourceId)
        contentDescription = context.getString(label)
        setOnClickListener { act() }
    }

    private companion object {
        const val COLUMN_WIDTH = 96
        const val PAD = 8
        const val GAP = 8
        const val FOOT = 32
        const val ELEVATION = 8
        const val TITLE_SP = 18f
        const val COUNT_SP = 14f
        const val CHIP = 32
        const val CHIP_ALPHA = 0x26
        const val EDGE = 0x66
        const val ACCENT_SHADE = 0.7f
        const val HEADER = 192
        const val GEAR = 44
        const val RGB = 0x00FFFFFF
        const val ALPHA = 24
        const val FULL = 255
        const val PERCENT = 100
    }
}
