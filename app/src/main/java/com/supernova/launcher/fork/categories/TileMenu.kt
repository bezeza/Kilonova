package com.supernova.launcher.fork.categories

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.appcompat.widget.AppCompatImageView
import androidx.appcompat.widget.TooltipCompat
import androidx.core.content.withStyledAttributes
import com.supernova.launcher.R

// One of the sizes a tile can have, as an icon in the row on top of its menu.
internal class SizeChoice(val size: CategorySize, @DrawableRes val icon: Int, val label: String)

// One of the ways a tile can lay out its icons (how many are large), as an icon in the second row of the menu.
internal class LayoutChoice(val count: Int, @DrawableRes val icon: Int, val label: String)

// The layouts a tile offers, the one it has and what picking one does. Empty for a size that has one layout.
internal class LayoutRow(val choices: List<LayoutChoice>, val current: Int, val onPick: (Int) -> Unit) {
    companion object {
        val NONE = LayoutRow(emptyList(), 0) {}
    }
}

// A row of the menu under the sizes.
internal class MenuRow(val label: String, @DrawableRes val icon: Int, val onClick: () -> Unit)

// The side in pixels of a button of the menu's rows of icons: [SIZE_ICON_DP], or less where [count] of them
// would not fit the screen's width.
private const val SIZE_ICON_DP = 48f
private const val ACTIVE_ALPHA = 0x33
private const val ALPHA_SHIFT = 24
private const val COLOR_MASK = 0xFFFFFF
private const val SCREEN_MARGIN_DP = 8f
private const val MENU_PAD_DP = 8f

private fun buttonSide(context: Context, count: Int): Int {
    val density = context.resources.displayMetrics.density
    val room = context.resources.displayMetrics.widthPixels - 2 * ((SCREEN_MARGIN_DP + MENU_PAD_DP) * density).toInt()
    return minOf((SIZE_ICON_DP * density).toInt(), room / maxOf(count, 1))
}

// The menu of a tile: the sizes it can have as a row of icons, the one it has marked in the accent colour, and under
// them the things to do with it. It is a window over the list that does not take the finger: the touch that opened it
// goes on, and a move of it takes the tile off to be dragged ([MosaicDrag]), which closes the menu.
// A menu is many small builders, so the count of functions is not a measure of it.
@Suppress("TooManyFunctions")
internal class TileMenu(private val context: Context, private val look: TileLook) {

    private val density = context.resources.displayMetrics.density
    private var popup: PopupWindow? = null

    val isShowing: Boolean get() = popup?.isShowing == true

    // Told when the menu goes, however it goes.
    var onDismiss: () -> Unit = {}

    private fun dp(value: Float): Int = (value * density).toInt()

    @Suppress("LongParameterList") // What one menu is made of, each part used once.
    fun show(
        anchor: View,
        touchX: Float,
        touchY: Float,
        current: CategorySize,
        sizes: List<SizeChoice>,
        layouts: LayoutRow,
        rows: List<MenuRow>,
        keepClear: Rect?,
        onSize: (CategorySize) -> Unit
    ) {
        dismiss()
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(look.menuSurface)
                cornerRadius = dp(CORNER_DP).toFloat()
            }
            setPadding(dp(PAD_DP), dp(PAD_DP), dp(PAD_DP), dp(PAD_DP))
            minimumWidth = dp(MIN_WIDTH_DP)
        }
        addChoices(content, current, sizes, layouts, rows.isNotEmpty(), { size ->
            dismiss()
            onSize(size)
        }, ::dismiss)
        rows.forEach { row -> content.addView(rowView(row)) }
        val window = PopupWindow(content, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        // Not focusable: the touches outside it reach the list, where the corner arc of the tile is.
        window.isFocusable = false
        window.isOutsideTouchable = false
        window.setOnDismissListener { onDismiss() }
        window.elevation = dp(ELEVATION_DP).toFloat()
        popup = window
        content.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val screen = context.resources.displayMetrics
        val margin = dp(SCREEN_MARGIN_DP)
        val rightLimit = screen.widthPixels - content.measuredWidth - margin
        val x = (touchX - content.measuredWidth / 2).toInt().coerceIn(margin, rightLimit)
        val below = touchY.toInt() + dp(FINGER_GAP_DP)
        val y = if (below + content.measuredHeight > screen.heightPixels - margin) {
            (touchY - dp(FINGER_GAP_DP) - content.measuredHeight).toInt().coerceAtLeast(margin)
        } else {
            below
        }
        val room = MenuSpot.Room(screen.widthPixels, screen.heightPixels, margin, dp(ARC_CLEARANCE_DP))
        val avoid = keepClear?.let { MenuSpot.Box(it.left, it.top, it.right, it.bottom) }
        val want = MenuSpot.Box(x, y, x + content.measuredWidth, y + content.measuredHeight)
        val spot = MenuSpot.place(want, avoid, room)
        window.showAtLocation(anchor, Gravity.NO_GRAVITY, spot.first, spot.second)
    }

    // The sizes and layouts alone, for a menu that is not this one (the home screen's). [onPicked] closes it.
    // [own] names the cells of a tile that has none of the sizes ([current] null).
    @Suppress("LongParameterList") // What the two rows are made of, each part used once.
    fun choices(
        current: CategorySize?,
        sizes: List<SizeChoice>,
        layouts: LayoutRow,
        onSize: (CategorySize) -> Unit,
        onPicked: () -> Unit,
        own: String? = null
    ): View {
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(PAD_DP), dp(PAD_DP), dp(PAD_DP), dp(PAD_DP))
        }
        addChoices(content, current, sizes, layouts, true, { size ->
            onPicked()
            onSize(size)
        }, onPicked, own)
        return content
    }

    // The row of sizes with the one marked named under it, then the row of layouts; [more] when rows follow.
    @Suppress("LongParameterList") // What the two rows are made of, each part used once.
    private fun addChoices(
        content: LinearLayout,
        current: CategorySize?,
        sizes: List<SizeChoice>,
        layouts: LayoutRow,
        more: Boolean,
        onSize: (CategorySize) -> Unit,
        onLayoutPicked: () -> Unit,
        own: String? = null
    ) {
        if (sizes.isNotEmpty()) {
            // The name of the size the finger is on, for any of the icons, then back to the tile's own.
            val sizeCaption = sizes.firstOrNull { it.size == current }?.let { caption(sizeText(it)) }
            content.addView(sizeRow(sizes, current, onSize, sizeCaption))
            sizeCaption?.let { content.addView(it) }
            own?.let { content.addView(caption(it)) }
            if (layouts.choices.isNotEmpty() || more) content.addView(divider())
        }
        if (layouts.choices.isNotEmpty()) {
            val layoutCaption = layouts.choices.firstOrNull { it.count == layouts.current }?.let { caption(it.label) }
            content.addView(layoutRow(layouts, onLayoutPicked, layoutCaption))
            layoutCaption?.let { content.addView(it) }
            content.addView(divider())
        }
    }

    fun dismiss() {
        popup?.dismiss()
        popup = null
    }

    // "Wide · 4×2": the name and the cells of the board the size covers.
    private fun sizeText(choice: SizeChoice): String {
        val footprint = CellFlow.footprint(choice.size)
        return context.getString(R.string.fork_menu_caption, choice.label, footprint.w, footprint.h)
    }

    private fun sizeRow(
        sizes: List<SizeChoice>,
        current: CategorySize?,
        onSize: (CategorySize) -> Unit,
        caption: TextView?
    ): View {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val button = buttonSide(context, sizes.size)
        val own = caption?.text
        sizes.forEach { choice ->
            val picture = Pictogram(choice.icon, choice.label, choice.size == current)
            row.addView(iconButton(picture, button, preview(caption, sizeText(choice), own)) { onSize(choice.size) })
        }
        return row
    }

    private fun layoutRow(layouts: LayoutRow, onPicked: () -> Unit, caption: TextView?): View {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val button = buttonSide(context, layouts.choices.size)
        val own = caption?.text
        layouts.choices.forEach { choice ->
            val picture = Pictogram(choice.icon, choice.label, choice.count == layouts.current)
            row.addView(
                iconButton(picture, button, preview(caption, choice.label, own)) {
                    onPicked()
                    layouts.onPick(choice.count)
                }
            )
        }
        return row
    }

    // While a finger is on an icon, the caption names that icon; let go, and it names what the tile has again.
    private fun preview(caption: TextView?, text: CharSequence, own: CharSequence?): (Boolean) -> Unit = { down ->
        caption?.text = if (down) text else own
    }

    // The name of what is marked, one line under the icons, as the icons alone are small to tell apart.
    private fun caption(text: String): TextView = TextView(context).apply {
        this.text = text
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, CAPTION_SP)
        setTextColor(look.menuText)
        setPadding(0, dp(CAPTION_TOP_DP), 0, 0)
    }

    // What an icon button shows: its picture, its name (for the tooltip and a screen reader), and whether it is marked.
    private class Pictogram(@DrawableRes val icon: Int, val label: String, val active: Boolean)

    private fun iconButton(
        picture: Pictogram,
        button: Int,
        onHold: (Boolean) -> Unit,
        onClick: () -> Unit
    ): View =
        object : AppCompatImageView(context) {
            // Pressed while a finger is on it: the caption names this icon, and lets go with the finger.
            override fun setPressed(pressed: Boolean) {
                super.setPressed(pressed)
                onHold(pressed)
            }
        }.apply {
            setImageResource(picture.icon)
            imageTintList = ColorStateList.valueOf(if (picture.active) look.accent else look.menuText)
            val pad = button / PAD_DIVISOR
            setPadding(pad, pad, pad, pad)
            if (picture.active) background = activeBackground(look.accent)
            contentDescription = picture.label
            TooltipCompat.setTooltipText(this, picture.label)
            setOnClickListener { onClick() }
            layoutParams = LinearLayout.LayoutParams(button, button)
        }

    private fun divider(): View = View(context).apply {
        setBackgroundColor((DIVIDER_ALPHA shl ALPHA_SHIFT) or (look.menuText and COLOR_MASK))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1f)).apply {
            topMargin = dp(PAD_DP)
            bottomMargin = dp(PAD_DP)
        }
    }

    private fun rowView(row: MenuRow): View {
        val view = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(ROW_SIDE_DP), 0, dp(ROW_SIDE_DP), 0)
            minimumHeight = dp(ROW_HEIGHT_DP)
            context.withStyledAttributes(attrs = intArrayOf(android.R.attr.selectableItemBackground)) {
                foreground = getDrawable(0)
            }
            setOnClickListener {
                dismiss()
                row.onClick()
            }
        }
        view.addView(ImageView(context).apply {
            setImageResource(row.icon)
            imageTintList = ColorStateList.valueOf(look.menuText)
            layoutParams = LinearLayout.LayoutParams(dp(ROW_ICON_DP), dp(ROW_ICON_DP)).apply {
                marginEnd = dp(ROW_GAP_DP)
            }
        })
        view.addView(TextView(context).apply {
            text = row.label
            setTextSize(TypedValue.COMPLEX_UNIT_SP, ROW_TEXT_SP)
            setTextColor(look.menuText)
        })
        return view
    }

    private companion object {
        const val CORNER_DP = 20f
        const val PAD_DP = 8f
        const val MIN_WIDTH_DP = 236f
        const val ELEVATION_DP = 8f
        const val ARC_CLEARANCE_DP = 12f
        const val FINGER_GAP_DP = 28f
        // A button is a sixth padding on each side, so its icon is two thirds of it: 32 dp in 48.
        const val PAD_DIVISOR = 6
        const val CAPTION_SP = 13f
        const val CAPTION_TOP_DP = 2f
        const val ROW_HEIGHT_DP = 48f
        const val ROW_SIDE_DP = 12f
        const val ROW_ICON_DP = 22f
        const val ROW_GAP_DP = 16f
        const val ROW_TEXT_SP = 16f
        const val DIVIDER_ALPHA = 0x33
    }
}

// The round wash of the accent behind the size the tile has.
private fun activeBackground(accent: Int) = GradientDrawable().apply {
    shape = GradientDrawable.OVAL
    setColor((accent and COLOR_MASK) or (ACTIVE_ALPHA shl ALPHA_SHIFT))
}
