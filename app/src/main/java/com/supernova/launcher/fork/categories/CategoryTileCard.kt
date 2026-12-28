package com.supernova.launcher.fork.categories

import com.supernova.launcher.fork.tabs.ColourCode
import com.supernova.launcher.fork.tabs.TabColour
import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.data.LaunchableApp
import kotlin.properties.Delegates

// The round, translucent card of one category, square: its large icons (a tap
// launches the app) and small ones, laid out by [TileSlots]. Normally three
// large icons and a corner of four small ones, a tap on the corner opening the
// whole category. The card lays its children out by hand, so a bind touches
// the image views and nothing else.
internal class CategoryTileCard(context: Context) : EditableCard(context) {

    // A press on the corner is a press on the tile.
    private val corner = object : View(context) {
        override fun setPressed(pressed: Boolean) {
            val changed = pressed != isPressed
            super.setPressed(pressed)
            if (changed) Jelly.tile(this@CategoryTileCard, pressed)
        }
    }
    // More are made for a layout that asks for them (a tall home tile's).
    private val large: MutableList<ImageView> = MutableList(CategoryLayout.LARGE_MAX) { JellyIcon(context) }
    private val mini = List(CategoryLayout.MINI_MAX) { ImageView(context) }
    private val shape = com.supernova.launcher.fork.finish.FinishShape()
    private var slots: List<TileSlots.Slot> = TileSlots.normal(CategoryLayout.LARGE_SLOTS)


    // A small tile's name, in a strip along the top of the card: the one name it has, none under the card.
    // It shrinks, down to [NAME_MIN_SP], before it is cut short, so a long name such as «Держава і зв’язок» fits.
    private val name = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, NAME_SP)
        gravity = Gravity.CENTER
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        visibility = GONE
        androidx.core.widget.TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
            this, NAME_MIN_SP, NAME_SP.toInt(), 1, TypedValue.COMPLEX_UNIT_SP
        )
    }

    // A strip with more apps than icons shows "+N" in place of its last icon: the apps it has no room for, and a tap
    // on it opens the category.
    private val moreShape = GradientDrawable().apply { shape = GradientDrawable.OVAL }
    private val more = TextView(context).apply {
        gravity = Gravity.CENTER
        maxLines = 1
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        background = moreShape
        visibility = GONE
        androidx.core.widget.TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
            this, MORE_MIN_SP, MORE_SP, 1, TypedValue.COMPLEX_UNIT_SP
        )
    }

    // A row with room to spare shows this in its last place: a tap on it opens the category, as "+N" does on a
    // full one.
    private val openButton = ImageView(context).apply {
        setImageResource(R.drawable.ic_fork_open_category)
        scaleType = ImageView.ScaleType.FIT_CENTER
        contentDescription = context.getString(R.string.fork_open_category)
        visibility = GONE
    }
    private var openAt = -1

    // Shown in place of the icons while the category holds no app.
    private val empty = TextView(context).apply {
        setText(R.string.fork_empty_category)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, EMPTY_SP)
        gravity = Gravity.CENTER
        maxLines = EMPTY_LINES
        ellipsize = TextUtils.TruncateAt.END
    }

    init {
        // A notification badge sits on its icon's corner and its outline runs past the icon's square (BadgeDrawable);
        // clipped to that square, a corner badge or an avatar lost its edge on every icon of the card.
        clipChildren = false
        addView(name)
        addView(empty)
        addView(more)
        addView(openButton)
        (large + mini).forEach { view ->
            view.scaleType = ImageView.ScaleType.FIT_CENTER
            addView(view)
        }
        // Last, so over the large icons beside it: its target is bigger than its cell.
        addView(corner)
        corner.contentDescription = context.getString(R.string.fork_open_category)
        shape.cornerRadius = resources.displayMetrics.density * CORNER_DP
        background = shape
    }

    // True: the card is as high as it is told to be (a home tile fills its cells), its icons centred in it.
    var fillHeight = false

    // True: a tap on a large icon launches the app, as in iOS. False: every tap opens the category.
    var launchFromIcons = true

    // The names under the large icons of a big home tile (HomeSpread): as wide as this fraction of the card's
    // height, each made to look as the home screen's by [styleLabel]. Null: no names.
    private val labels = mutableListOf<TextView>()
    var styleLabel: (TextView) -> Unit = {}
    var labelWidth: Float? = null
        set(width) {
            if (width == field) return
            field = width
            ensureLabels()
            if (width == null) labels.forEach { it.visibility = GONE }
            requestLayout()
        }

    private fun ensureLabels() {
        while (labelWidth != null && labels.size < large.size) {
            val label = TextView(context).apply {
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER_HORIZONTAL
                importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
                visibility = GONE
            }
            styleLabel(label)
            labels.add(label)
            addView(label)
        }
    }

    // The layout of the icons; a bind follows it.
    fun setSlots(layout: List<TileSlots.Slot>) {
        if (layout === slots) return
        slots = layout
        while (large.size < TileSlots.largeCount(layout)) {
            val view = JellyIcon(context).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
            large.add(view)
            addView(view, indexOfChild(corner))
        }
        ensureLabels()
        val named = TileSlots.nameShare(layout) > 0f
        name.visibility = if (named) VISIBLE else GONE
        requestLayout()
    }

    fun setName(text: String) {
        name.text = text
    }

    // What the card says while it holds no app: [text], or the usual words for an empty category.
    fun setEmptyText(text: String?) {
        empty.text = text ?: context.getString(R.string.fork_empty_category)
    }

    // [onWallpaper]: the card lies on the wallpaper, so its own text gets a shadow to read over a light one.
    // The finish and pattern of the card's own colour [code].
    var dress: String = TileTint.NONE
        set(code) {
            field = code
            shape.own = TabColour.finish(code)
            shape.pattern = TileTint.rgb(code)?.let { ColourCode.tile(context, code, it) }
        }

    fun setColors(card: Int, text: Int, onWallpaper: Boolean = false) {
        shape.setColor(card)
        edgeColor(text)
        val shadow = if (onWallpaper) resources.displayMetrics.density * SHADOW_DP else 0f
        listOf(empty, name, more).forEach {
            it.setTextColor(text)
            it.setShadowLayer(shadow, 0f, 0f, CategoryTint.shadowColor(text))
        }
        // On the wallpaper the "+N" and the open button sit on a disc of the shadow's colour, so a white one still
        // shows on a light wallpaper.
        val disc = if (onWallpaper) {
            (CategoryTint.shadowColor(text) and RGB_MASK) or (WALL_DISC_ALPHA shl ALPHA_SHIFT)
        } else {
            (text and RGB_MASK) or (MORE_ALPHA shl ALPHA_SHIFT)
        }
        moreShape.setColor(disc)
        openButton.imageTintList = android.content.res.ColorStateList.valueOf(text)
        openButton.background = if (onWallpaper) {
            GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(disc)
            }
        } else {
            null
        }
    }


    fun bind(
        tile: CategoryLayout.Tile<LaunchableApp>,
        icons: CategoryIcons,
        actions: CategoriesActions,
        open: (View) -> Unit,
        openLongPress: (View) -> Unit
    ) {
        empty.visibility = if (tile.large.isEmpty() && tile.mini.isEmpty()) VISIBLE else GONE
        alone = tile.large.size + tile.mini.size + tile.hidden == 1
        setOnClickListener(open)
        setOnLongClickListener { openLongPress(it); true }
        corner.setOnClickListener(open)
        corner.setOnLongClickListener { openLongPress(it); true }
        val moreAt = CategoryLayout.moreIndex(slots, tile)
        val grown = CategoryMotion.newlyLarge(shownLarge, tile.large)
        shownLarge = tile.large
        more.isVisible = moreAt >= 0
        openAt = CategoryLayout.openIndex(slots, tile)
        openButton.isVisible = openAt >= 0
        openButton.setOnClickListener(open)
        openButton.setOnLongClickListener { openLongPress(it); true }
        if (moreAt >= 0) {
            val count = tile.hidden + 1
            more.text = context.getString(R.string.fork_more_count, count)
            more.contentDescription = context.getString(R.string.fork_more_apps, count)
            more.setOnClickListener(open)
            more.setOnLongClickListener { openLongPress(it); true }
        }
        large.forEachIndexed { index, view ->
            val app = tile.large.getOrNull(index)?.takeIf { index != moreAt }
            labels.getOrNull(index)?.let { label ->
                label.text = app?.label
                label.visibility = if (app != null && labelWidth != null && !alone) VISIBLE else GONE
            }
            view.visibility = if (app == null) INVISIBLE else VISIBLE
            if (app == null) {
                icons.clear(view)
                view.setOnClickListener(null)
                view.setOnLongClickListener(null)
                view.isClickable = false
            } else {
                icons.bind(view, app)
                if (app in grown) CategoryMotion.grow(view)
                view.contentDescription = app.label
                if (launchFromIcons) {
                    view.setOnClickListener { actions.onApp(it, app) }
                    // A hold on an icon is the app's own menu (notifications, uninstall, ...), as it was; a hold on
                    // the rest of the tile (plate, name, free places) is the tile's menu.
                    view.setOnLongClickListener { actions.onAppLongPress(it, app); true }
                } else {
                    // Not tappable themselves: a tap anywhere on the tile opens
                    // the category, and apps launch from its screen.
                    view.setOnClickListener(null)
                    view.setOnLongClickListener(null)
                    view.isClickable = false
                }
            }
        }
        mini.forEachIndexed { index, view ->
            val app = tile.mini.getOrNull(index)
            view.visibility = if (app == null) INVISIBLE else VISIBLE
            if (app == null) icons.clear(view) else icons.bind(view, app, badge = false)
        }
    }

    // The settings preview: drawables straight in, nothing tappable.
    fun showPreview(largeIcons: List<Drawable>, miniIcons: List<Drawable>) {
        empty.visibility = GONE
        alone = false
        large.forEachIndexed { index, view -> view.setImageDrawable(largeIcons.getOrNull(index)) }
        mini.forEachIndexed { index, view -> view.setImageDrawable(miniIcons.getOrNull(index)) }
    }

    // The apps in the large icons at the last bind: one that is new among them grows into its place.
    private var shownLarge: List<LaunchableApp> = emptyList()

    // The card holds one app only, which then stands large in the middle.
    private var alone by Delegates.observable(false) { _, old, new -> if (old != new) requestLayout() }

    // The margin round a tile in the list: a double tile is as high as the normal one beside it.
    var gapPx = 0

    private val geometry = CardGeometry({ slots }, { gapPx })

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = if (fillHeight) MeasureSpec.getSize(heightMeasureSpec) else geometry.height(width)
        setMeasuredDimension(width, height)
        val ref = geometry.reference(width, height)
        val (largeSlots, miniSlots) = LoneSlot.places(slots, alone)
        fun measureIcon(view: View, slot: TileSlots.Slot?) {
            val size = if (slot == null) 0 else (slot.size * ref * ICON_FILL).toInt()
            val spec = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY)
            view.measure(spec, spec)
        }
        large.forEachIndexed { index, view -> measureIcon(view, largeSlots.getOrNull(index)) }
        val named = labelWidth?.let { (it * ref).toInt() } ?: 0
        labels.forEach {
            it.measure(
                MeasureSpec.makeMeasureSpec(named, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            )
        }
        measureIcon(more, largeSlots.lastOrNull().takeIf { more.isVisible })
        measureIcon(openButton, largeSlots.getOrNull(openAt).takeIf { openButton.isVisible })
        mini.forEachIndexed { index, view -> measureIcon(view, miniSlots.getOrNull(index)) }
        val target = geometry.cornerTarget(width, height).takeUnless { alone }
        corner.measure(
            MeasureSpec.makeMeasureSpec(target?.width ?: 0, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(target?.height ?: 0, MeasureSpec.EXACTLY)
        )
        val strip = (TileSlots.nameShare(slots) * ref).toInt()
        // Under a small card's name, not over it.
        empty.measure(
            MeasureSpec.makeMeasureSpec(width - 2 * geometry.padding(width, height), MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(ref - strip, MeasureSpec.AT_MOST)
        )
        name.measure(
            MeasureSpec.makeMeasureSpec(width - 2 * geometry.padding(width, height), MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(strip, MeasureSpec.EXACTLY)
        )
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val width = r - l
        val height = b - t
        val pad = geometry.padding(width, height)
        val ref = geometry.reference(width, height)
        val y0 = geometry.top(width, height)
        val (largeSlots, miniSlots) = LoneSlot.places(slots, alone)
        // An icon to its slot, or out of sight when it has none.
        fun placeAt(view: View, slot: TileSlots.Slot?) {
            if (slot == null) {
                view.layout(0, 0, 0, 0)
                return
            }
            val size = (slot.size * ref).toInt()
            centre(view, geometry.slotLeft(slot, width, height, ICON_FILL), y0 + (slot.y * ref).toInt(), size, size)
        }
        large.forEachIndexed { index, view -> placeAt(view, largeSlots.getOrNull(index)) }
        // A name right under its icon, centred on it.
        labels.forEachIndexed { index, label ->
            val slot = largeSlots.getOrNull(index)
            val icon = large.getOrNull(index)
            if (slot == null || icon == null || label.visibility != VISIBLE) {
                label.layout(0, 0, 0, 0)
            } else {
                val x = (icon.left + icon.right - label.measuredWidth) / 2
                label.layout(x, icon.bottom, x + label.measuredWidth, icon.bottom + label.measuredHeight)
            }
        }
        mini.forEachIndexed { index, view -> placeAt(view, miniSlots.getOrNull(index)) }
        placeAt(more, largeSlots.lastOrNull().takeIf { more.isVisible })
        placeAt(openButton, largeSlots.getOrNull(openAt).takeIf { openButton.isVisible })
        val target = geometry.cornerTarget(width, height).takeUnless { alone }
        corner.layout(target?.left ?: 0, target?.top ?: 0, target?.right ?: 0, target?.bottom ?: 0)
        val strip = (TileSlots.nameShare(slots) * ref).toInt()
        centre(empty, pad, y0 + strip, width - 2 * pad, ref - strip)
        name.layout(pad, y0, pad + name.measuredWidth, y0 + name.measuredHeight)
    }

    private fun centre(view: View, left: Int, top: Int, width: Int, height: Int) {
        val x = left + (width - view.measuredWidth) / 2
        val y = top + (height - view.measuredHeight) / 2
        view.layout(x, y, x + view.measuredWidth, y + view.measuredHeight)
    }

    companion object {
        private const val CORNER_DP = 24f
        private const val SHADOW_DP = 4f
        private const val WALL_DISC_ALPHA = 0x66
        private const val ICON_FILL = 0.8f
        private const val EMPTY_SP = 11f
        private const val NAME_SP = 10f
        private const val NAME_MIN_SP = 7
        private const val MORE_SP = 18
        private const val MORE_MIN_SP = 9
        private const val MORE_ALPHA = 0x2E
        private const val RGB_MASK = 0xFFFFFF
        private const val ALPHA_SHIFT = 24
        private const val EMPTY_LINES = 4
    }
}
