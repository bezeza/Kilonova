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
    private val gap = density * GAP_DP
    private var drawing = false

    // A picture or pattern runs on across the islands, placed by the whole background.
    private val picture = picture(plate)

    init {
        plate.callback = this
    }

    override fun draw(canvas: Canvas) {
        // From left to right as they stand: right-to-left puts the first child at the right.
        val slots = bar.children.filterNot { it.isGone }.sortedBy { it.left }.toList()
        val spans = spans(slots.map { it.isVisible && (it as? ViewGroup)?.isNotEmpty() == true }, count)
        picture?.frame = bounds
        drawing = true
        if (spans.isEmpty()) piece(canvas, bounds.left.toFloat(), bounds.right.toFloat())
        spans.forEach { span ->
            val left = if (span.first == 0) bounds.left.toFloat() else slots[span.first].left + gap / 2
            val atEnd = span.last == slots.lastIndex
            val right = if (atEnd) bounds.right.toFloat() else slots[span.last].right - gap / 2
            piece(canvas, left, right)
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
        private const val GAP_DP = 8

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
