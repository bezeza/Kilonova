package com.supernova.launcher.fork.categories

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.appcompat.widget.AppCompatImageView
import androidx.appcompat.widget.TooltipCompat
import androidx.core.content.withStyledAttributes
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.TextViewCompat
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

// A row of the menu under the sizes. One with a [short] name is a button over the sizes instead, where the menu
// has a title and at least two of them.
internal class MenuRow(
    val label: String,
    @DrawableRes val icon: Int,
    val short: String? = null,
    val onClick: () -> Unit
)

// The side in pixels of a button of the menu's rows of icons: [SIZE_ICON_DP], or less where [count] of them
// would not fit the screen's width.
private const val SIZE_ICON_DP = 40f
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
// them the things to do with it, the first few of them and the rest behind "More…", so it stays small beside the
// tile. It is a window over the list that does not take the finger: the touch that opened it goes on, and a move of
// it takes the tile off to be dragged ([MosaicDrag]), which closes the menu.
// A menu is many small builders, so the count of functions is not a measure of it.
@Suppress("TooManyFunctions")
internal class TileMenu(private val context: Context, private val look: TileLook) {

    private val density = context.resources.displayMetrics.density
    private var popup: PopupWindow? = null

    val isShowing: Boolean get() = popup?.isShowing == true

    // Takes the touches and Back to itself: for a menu opened by a tap, not under a finger still down.
    var modal = false

    // The tile's name on top of its menu, over the buttons of its main actions; null for a menu with neither.
    var title: String? = null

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
            background = com.supernova.launcher.fork.finish.FinishShape().apply {
                setColor(look.menuSurface)
                cornerRadius = dp(CORNER_DP).toFloat()
            }
            setPadding(dp(PAD_DP), dp(PAD_DP), dp(PAD_DP), dp(PAD_DP))
            minimumWidth = dp(MIN_WIDTH_DP)
        }
        val rest = addHeader(content, rows)
        addChoices(content, current, sizes, layouts, rest.isNotEmpty(), { size ->
            dismiss()
            onSize(size)
        }, ::dismiss, layoutNamed = false)
        if (look.actionIcons) addActionIcons(content, rest) else rest.forEach { content.addView(rowView(it)) }
        val window = PopupWindow(content, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        // Not focusable: the touches outside it reach the list, where the corner arc of the tile is.
        window.isFocusable = modal
        window.isOutsideTouchable = modal
        window.setOnDismissListener { onDismiss() }
        window.elevation = dp(ELEVATION_DP).toFloat()
        popup = window
        val screen = context.resources.displayMetrics
        val margin = dp(SCREEN_MARGIN_DP)
        measure(window, content, screen.widthPixels - 2 * margin)
        val x = MenuSpot.leftFor(touchX.toInt(), content.measuredWidth, screen.widthPixels, margin)
        val below = touchY.toInt() + dp(FINGER_GAP_DP)
        val y = if (below + content.measuredHeight > screen.heightPixels - margin) {
            (touchY - dp(FINGER_GAP_DP) - content.measuredHeight).toInt().coerceAtLeast(margin)
        } else {
            below
        }
        val statusBar = ViewCompat.getRootWindowInsets(anchor)?.getInsets(WindowInsetsCompat.Type.statusBars())?.top
        val room = MenuSpot.Room(
            screen.widthPixels, screen.heightPixels, margin, dp(ARC_CLEARANCE_DP), maxOf(margin, statusBar ?: 0)
        )
        val want = MenuSpot.Box(x, y, x + content.measuredWidth, y + content.measuredHeight)
        val avoid = keepClear?.let { offTile(anchor, it, want, room) }
        // Never higher than the screen has, whatever the font.
        val height = minOf(
            MenuSpot.heightFor(want, avoid, room, dp(LEAST_HEIGHT_DP)), screen.heightPixels - room.top - margin
        )
        if (height < content.measuredHeight) scrollable(window, content, height)
        val spot = MenuSpot.place(want.copy(bottom = y + height), avoid, room)
        window.showAtLocation(anchor, Gravity.NO_GRAVITY, spot.first, spot.second)
    }

    // The title and the buttons of the main actions; returns the rows that are still to be listed.
    private fun addHeader(content: LinearLayout, rows: List<MenuRow>): List<MenuRow> {
        val name = title ?: return rows
        content.addView(TextView(context).apply {
            text = name
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTextSize(TypedValue.COMPLEX_UNIT_SP, TITLE_SP)
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(look.menuText)
            setPadding(dp(PAD_DP), 0, dp(PAD_DP), dp(PAD_DP))
            // The name does not widen the menu: a long one is cut.
            maxWidth = dp(MIN_WIDTH_DP)
        })
        // One button alone would be a wide bar: then it stays a row.
        val quick = rows.filter { it.short != null }.takeIf { it.size > 1 }.orEmpty()
        if (quick.isNotEmpty()) addQuickButtons(content, quick)
        return rows - quick.toSet()
    }

    private fun addQuickButtons(content: LinearLayout, quick: List<MenuRow>) {
        val strip = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        quick.forEach { strip.addView(quickButton(it)) }
        content.addView(strip, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        content.addView(divider())
    }

    private fun quickButton(row: MenuRow): View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        background = GradientDrawable().apply {
            cornerRadius = dp(QUICK_CORNER_DP).toFloat()
            setColor((QUICK_ALPHA shl ALPHA_SHIFT) or (look.menuText and COLOR_MASK))
        }
        context.withStyledAttributes(attrs = intArrayOf(android.R.attr.selectableItemBackground)) {
            foreground = getDrawable(0)
        }
        clipToOutline = true
        setPadding(dp(QUICK_GAP_DP), dp(PAD_DP), dp(QUICK_GAP_DP), dp(PAD_DP))
        // The long name, which says more than the word under the icon.
        contentDescription = row.label
        setOnClickListener {
            dismiss()
            row.onClick()
        }
        addView(ImageView(context).apply {
            setImageResource(row.icon)
            imageTintList = ColorStateList.valueOf(look.menuText)
        }, dp(ROW_ICON_DP), dp(ROW_ICON_DP))
        addView(TextView(context).apply {
            text = row.short
            gravity = Gravity.CENTER
            maxLines = 1
            setTextColor(look.menuText)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                this, LABEL_MIN_SP, QUICK_SP, 1, TypedValue.COMPLEX_UNIT_SP
            )
        }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(QUICK_LABEL_DP)))
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = dp(QUICK_GAP_DP)
            marginEnd = dp(QUICK_GAP_DP)
        }
    }

    // The menu's own size, no wider than [widest]: at a large system font a row's name is longer than the screen is
    // wide, so there the card is held to that and the name takes a second line.
    private fun measure(window: PopupWindow, content: View, widest: Int) {
        val free = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        content.measure(free, free)
        if (content.measuredWidth <= widest) return
        window.width = widest
        content.measure(View.MeasureSpec.makeMeasureSpec(widest, View.MeasureSpec.EXACTLY), free)
    }

    // What the menu should not cover: the whole tile, so that it stands beside it, where there is room for that;
    // else only the corner's arc.
    private fun offTile(anchor: View, arc: Rect, want: MenuSpot.Box, room: MenuSpot.Room): MenuSpot.Box {
        val corner = MenuSpot.Box(arc.left, arc.top, arc.right, arc.bottom)
        val at = IntArray(2)
        anchor.getLocationOnScreen(at)
        val whole = MenuSpot.Box(at[0], at[1], at[0] + anchor.width, at[1] + anchor.height).with(corner)
        return if (MenuSpot.clears(want, whole, room)) whole else corner
    }

    // A menu too high to leave the tile's corner free is cut to [height] and scrolls; the card stays where it is.
    private fun scrollable(window: PopupWindow, content: LinearLayout, height: Int) {
        val card = ScrollView(context).apply {
            background = content.background
            clipToOutline = true
            isVerticalFadingEdgeEnabled = true
            setFadingEdgeLength(dp(FADE_DP))
        }
        content.background = null
        window.contentView = card
        card.addView(content)
        window.height = height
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

    // The row of sizes with the one marked named under it, then the row of layouts, named too with [layoutNamed];
    // [more] when rows follow.
    @Suppress("LongParameterList") // What the two rows are made of, each part used once.
    private fun addChoices(
        content: LinearLayout,
        current: CategorySize?,
        sizes: List<SizeChoice>,
        layouts: LayoutRow,
        more: Boolean,
        onSize: (CategorySize) -> Unit,
        onLayoutPicked: () -> Unit,
        own: String? = null,
        layoutNamed: Boolean = true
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
            val layoutCaption =
                layouts.choices.firstOrNull { layoutNamed && it.count == layouts.current }?.let { caption(it.label) }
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
            // Each size icon has its cells ("4×2") under it, so the sizes read apart without pressing each one.
            val cell = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
            }
            cell.addView(iconButton(picture, button, preview(caption, sizeText(choice), own)) { onSize(choice.size) })
            cell.addView(footprintLabel(choice, button, picture.active))
            row.addView(cell)
        }
        return row
    }

    // "4×2" in small type, as wide as the icon over it; the marked size's in the accent colour.
    private fun footprintLabel(choice: SizeChoice, button: Int, active: Boolean): TextView = TextView(context).apply {
        val footprint = CellFlow.footprint(choice.size)
        text = context.getString(R.string.fork_size_cells, footprint.w, footprint.h)
        gravity = Gravity.CENTER
        maxLines = 1
        setTextColor(if (active) look.accent else look.menuText)
        // Read with the icon's own name already, so a screen reader does not say it twice.
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
            this, LABEL_MIN_SP, LABEL_SP, 1, TypedValue.COMPLEX_UNIT_SP
        )
        layoutParams = LinearLayout.LayoutParams(button, dp(LABEL_HEIGHT_DP))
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
            topMargin = dp(DIVIDER_GAP_DP)
            bottomMargin = dp(DIVIDER_GAP_DP)
        }
    }

    // With "Action icons" on, the rows as icons alone, as the home screen's menus show them: a few to a line, each
    // named by its tooltip (held) and to a screen reader.
    private fun addActionIcons(content: LinearLayout, rows: List<MenuRow>) {
        if (rows.isEmpty()) return
        val lines = (rows.size + ACTION_ICONS_PER_ROW - 1) / ACTION_ICONS_PER_ROW
        val perLine = (rows.size + lines - 1) / lines
        val button = buttonSide(context, perLine)
        rows.chunked(perLine).forEach { line ->
            val strip = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            line.forEach { row ->
                strip.addView(iconButton(Pictogram(row.icon, row.label, false), button, {}) {
                    dismiss()
                    row.onClick()
                })
            }
            content.addView(strip)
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
        const val LEAST_HEIGHT_DP = 160f
        const val FADE_DP = 32f
        // A button is a sixth padding on each side, so its icon is two thirds of it: 32 dp in 48.
        const val PAD_DIVISOR = 6
        const val CAPTION_SP = 13f
        const val CAPTION_TOP_DP = 2f
        const val LABEL_SP = 10
        const val TITLE_SP = 17f
        const val QUICK_SP = 12
        const val QUICK_LABEL_DP = 18f
        const val QUICK_CORNER_DP = 14f
        const val QUICK_GAP_DP = 2f
        const val QUICK_ALPHA = 0x18
        const val LABEL_MIN_SP = 7
        const val LABEL_HEIGHT_DP = 14f
        const val ROW_HEIGHT_DP = 44f
        const val ROW_SIDE_DP = 12f
        const val ROW_ICON_DP = 22f
        const val ROW_GAP_DP = 16f
        const val ROW_TEXT_SP = 16f
        const val DIVIDER_ALPHA = 0x33
        const val DIVIDER_GAP_DP = 4f
        // As many as the home screen's menus put in one line of action icons.
        const val ACTION_ICONS_PER_ROW = 5
    }
}

// The round wash of the accent behind the size the tile has.
private fun activeBackground(accent: Int) = GradientDrawable().apply {
    shape = GradientDrawable.OVAL
    setColor((accent and COLOR_MASK) or (ACTIVE_ALPHA shl ALPHA_SHIFT))
}
