package com.supernova.launcher.fork.dock

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import android.view.ViewGroup
import androidx.core.view.children
import androidx.core.view.isGone
import androidx.core.view.isNotEmpty
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.fork.ForkExtras
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.Choice
import com.supernova.launcher.ui.settings.SettingItem
import kotlin.math.roundToInt

// The dock's background cut into islands: the one plate, drawn once per group of icons. [bar]'s slots say where the
// islands lie, so a spread dock cuts between the icons it shows, and an empty end slot gets no island of its own.
internal class DockIslands(
    private val plate: Drawable,
    private val bar: ViewGroup,
    private val count: Int,
    private val shape: IslandShape
) : Drawable(), Drawable.Callback {

    private val density = bar.resources.displayMetrics.density
    private val pad = (density * PAD_DP).roundToInt()
    private var drawing = false

    // A picture or pattern runs on across the islands, placed by the whole background.
    private val picture = picture(plate)

    init {
        plate.callback = this
        watch(bar)
    }

    override fun draw(canvas: Canvas) {
        // From left to right as they stand: right-to-left puts the first child at the right.
        val slots = bar.children.filterNot { it.isGone }.sortedBy { it.left }.toList()
        val spans = spans(slots.map { it.isVisible && (it as? ViewGroup)?.isNotEmpty() == true }, count)
        picture?.frame = bounds
        val edge = edge(bar)
        drawing = true
        if (spans.isEmpty()) piece(canvas, (bounds.left + edge).toFloat(), (bounds.right - edge).toFloat())
        spans.forEach { span ->
            val atStart = span.first == 0
            val left = if (atStart) bounds.left + edge else slots[span.first].left - pad
            val atEnd = span.last == slots.lastIndex
            val right = if (atEnd) bounds.right - edge else slots[span.last].right + pad
            piece(canvas, left.toFloat(), right.toFloat())
        }
        drawing = false
    }

    private fun piece(canvas: Canvas, left: Float, right: Float) {
        val area = RectF(left.roundToInt().toFloat(), bounds.top.toFloat(), right.roundToInt().toFloat(),
            bounds.bottom.toFloat())
        // A shelf has a straight front: the plate's lower corners are left below it, outside the layer.
        val below = if (shape == IslandShape.SHELF) bounds.height() else 0
        plate.setBounds(area.left.toInt(), bounds.top, area.right.toInt(), bounds.bottom + below)
        shape.draw(canvas, area, density) { plate.draw(canvas) }
    }

    // The plate is the picture itself, or the layers DockPlate dressed it in.
    private fun picture(drawable: Drawable): DockPicture.Fill? = drawable as? DockPicture.Fill
        ?: (drawable as? LayerDrawable)?.let { layers ->
            (0 until layers.numberOfLayers).firstNotNullOfOrNull { picture(layers.getDrawable(it)) }
        }

    override fun setAlpha(alpha: Int) {
        plate.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        plate.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    // Moving the plate's bounds while drawing asks for no redraw of its own.
    override fun invalidateDrawable(who: Drawable) {
        if (!drawing) invalidateSelf()
    }

    override fun scheduleDrawable(who: Drawable, what: Runnable, `when`: Long) = scheduleSelf(what, `when`)

    override fun unscheduleDrawable(who: Drawable, what: Runnable) = unscheduleSelf(what)

    companion object {
        const val MOST = 3
        private const val GAP_DP = 10 // between two islands
        private const val PAD_DP = 4 // an island's edge to its end slots
        private const val SIDE_DP = 2 // inside every slot, so icons don't touch
        private const val EDGE_DP = 6 // the most an end island is drawn in from the dock's own side

        // How far the end islands stand in, so that they end where the search bar under them does. None for a dock
        // that runs to the screen's sides.
        private fun edge(bar: ViewGroup): Int {
            val margin = (bar.layoutParams as? ViewGroup.MarginLayoutParams)?.leftMargin ?: 0
            if (margin <= 0) return 0
            return (bar.resources.getDimensionPixelSize(R.dimen.space_md) - margin).coerceAtLeast(0)
        }

        // What a slot leaves the icon: the islands' edges and gaps come out of the dock's width first.
        fun slotWidth(prefs: LauncherPrefs, content: Int, count: Int, density: Float): Int {
            val islands = of(prefs)
            val cut = islands > 1 && prefs.dockBgStyle != DockBgStyle.NONE && !prefs.dockJoinSearch
            if (!cut) return content / count
            val reserve = (islands - 1) * (2 * PAD_DP + GAP_DP) + 2 * (PAD_DP + EDGE_DP)
            return ((content - (reserve * density).roundToInt()) / count - (2 * SIDE_DP * density).roundToInt())
                .coerceAtLeast(1)
        }

        // Keeps [bar]'s slots clear of the islands' edges before every frame, as DockSpread does its own work.
        private fun watch(bar: ViewGroup) {
            if (bar.getTag(R.id.tag_fork_dock_islands) != null) return
            bar.setTag(R.id.tag_fork_dock_islands, true)
            bar.viewTreeObserver.addOnPreDrawListener { !space(bar) }
        }

        // Whether anything moved. With the islands off again, every slot goes back.
        private fun space(bar: ViewGroup): Boolean {
            val islands = (bar.background as? DockIslands)?.count
            val slots = bar.children.filterNot { it.isGone }.sortedBy { it.left }.toList()
            val filled = slots.map { it.isVisible && (it as? ViewGroup)?.isNotEmpty() == true }
            val spans = if (islands == null) emptyList() else spans(filled, islands)
            val density = bar.resources.displayMetrics.density
            val pad = (PAD_DP * density).roundToInt()
            val cut = pad + (GAP_DP * density / 2).roundToInt()
            // The dock's own side padding already counts at its two ends.
            val outer = (edge(bar) + pad - bar.paddingLeft).coerceAtLeast(0)
            val side = if (islands == null) 0 else (SIDE_DP * density).roundToInt()
            var changed = false
            slots.forEachIndexed { index, slot ->
                val first = spans.indexOfFirst { it.first == index }
                val last = spans.indexOfFirst { it.last == index }
                val left = if (first < 0) 0 else if (first == 0) outer else cut
                val right = if (last < 0) 0 else if (last == spans.lastIndex) outer else cut
                val params = slot.layoutParams as ViewGroup.MarginLayoutParams
                val same = params.leftMargin == left && params.rightMargin == right && slot.paddingLeft == side
                if (!same) {
                    params.leftMargin = left
                    params.rightMargin = right
                    slot.setPadding(side, slot.paddingTop, side, slot.paddingBottom)
                    slot.layoutParams = params
                    changed = true
                }
            }
            return changed
        }

        // The slots each island runs over, from its first icon to its last; none for a dock with no icons.
        fun spans(filled: List<Boolean>, islands: Int): List<IntRange> {
            val icons = filled.indices.filter { filled[it] }
            if (icons.isEmpty()) return emptyList()
            val edges = listOf(0) + cuts(icons.size, islands) + icons.size
            return edges.zipWithNext { from, to -> icons[from]..icons[to - 1] }
        }

        // Before which of [slots] icons the background is cut: two halves, or the end ones on their own.
        fun cuts(slots: Int, islands: Int): List<Int> = when {
            islands <= 1 || slots < 2 -> emptyList()
            islands == 2 || slots < MOST -> listOf(slots / 2)
            else -> listOf(1, slots - 1)
        }

        fun of(prefs: LauncherPrefs): Int = ForkExtras.of(prefs).dockIslands

        fun shapeOf(prefs: LauncherPrefs): IslandShape =
            IslandShape.entries.getOrElse(ForkExtras.of(prefs).islandShape) { IslandShape.PLAIN }

        fun shapeRow(
            context: Context,
            viewModel: LauncherViewModel,
            pick: (Choice) -> Unit,
            shown: (LauncherPrefs) -> Boolean
        ): SettingItem {
            val names = listOf(R.string.fork_dock_shape_plain, R.string.fork_dock_shape_arch,
                R.string.fork_dock_shape_shelf)
            return SettingItem.Row(
                R.string.fork_dock_shape,
                subtitle = { context.getString(names[shapeOf(it).ordinal]) },
                onClick = {
                    val now = shapeOf(viewModel.state.value.prefs).ordinal
                    pick(Choice(R.string.fork_dock_shape, names.map(context::getString), now, { index ->
                        val extras = ForkExtras.of(viewModel.state.value.prefs).copy(islandShape = index)
                        viewModel.set(Pref.forkExtras, extras.encode())
                    }))
                },
                visibleIf = shown
            )
        }

        fun row(context: Context, viewModel: LauncherViewModel, pick: (Choice) -> Unit): SettingItem {
            val names = listOf(R.string.fork_dock_islands_one, R.string.fork_dock_islands_two,
                R.string.fork_dock_islands_three)
            return SettingItem.Row(
                R.string.fork_dock_islands,
                subtitle = { context.getString(names[of(it) - 1]) },
                onClick = {
                    val prefs = viewModel.state.value.prefs
                    pick(Choice(R.string.fork_dock_islands, names.map(context::getString), of(prefs) - 1, { index ->
                        val extras = ForkExtras.of(viewModel.state.value.prefs).copy(dockIslands = index + 1)
                        viewModel.set(Pref.forkExtras, extras.encode())
                    }))
                },
                // Not with the search bar inside: the cuts would go through it.
                visibleIf = { it.dockEnabled && it.dockBgStyle != DockBgStyle.NONE && !it.dockJoinSearch }
            )
        }
    }
}
