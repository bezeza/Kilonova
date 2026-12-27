package com.supernova.launcher.fork.dock

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.view.ViewGroup
import androidx.core.view.children
import androidx.core.view.isGone
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.fork.ForkExtras
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.Choice
import com.supernova.launcher.ui.settings.SettingItem
import kotlin.math.roundToInt

// The dock's background cut into islands: the one plate, drawn once per group of slots. [bar]'s slots say where the
// cuts fall, so a spread dock cuts between the icons it shows.
internal class DockIslands(private val plate: Drawable, private val bar: ViewGroup, private val count: Int) :
    Drawable(), Drawable.Callback {

    private val gap = bar.resources.displayMetrics.density * GAP_DP
    private var drawing = false

    init {
        plate.callback = this
    }

    override fun draw(canvas: Canvas) {
        val slots = bar.children.filterNot { it.isGone }.toList()
        val cuts = cuts(slots.size, count).map { (slots[it - 1].right + slots[it].left) / 2f }
        val lefts = listOf(bounds.left.toFloat()) + cuts.map { it + gap / 2 }
        val rights = cuts.map { it - gap / 2 } + bounds.right.toFloat()
        drawing = true
        lefts.zip(rights).forEach { (left, right) ->
            plate.setBounds(left.roundToInt(), bounds.top, right.roundToInt(), bounds.bottom)
            plate.draw(canvas)
        }
        drawing = false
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

        // Before which of [slots] the background is cut: two halves, or the end ones on their own.
        fun cuts(slots: Int, islands: Int): List<Int> = when {
            islands <= 1 || slots < 2 -> emptyList()
            islands == 2 || slots < MOST -> listOf(slots / 2)
            else -> listOf(1, slots - 1)
        }

        fun of(prefs: LauncherPrefs): Int = ForkExtras.of(prefs).dockIslands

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
