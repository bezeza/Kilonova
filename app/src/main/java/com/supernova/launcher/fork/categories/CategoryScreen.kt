package com.supernova.launcher.fork.categories

import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.fork.folders.OpenTone
import com.supernova.launcher.ui.AppDrawerAdapter

// How the drawer's own grid is laid out, which the category's screen copies so
// its apps sit as they do in the drawer: the column count and the grid's padding.
@Suppress("LongParameterList") // Plain numbers of one grid, read together.
class ScreenLook(
    val columns: Int,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    // The columns setting this look was made for.
    val setting: CategoryColumns? = null,
    // The look for another number of apps, asked when the category gains or loses some while it is open (the
    // columns follow the count); null where the look does not depend on it.
    val relook: ((Int) -> ScreenLook)? = null
)

// One category on a screen of its own, over the tiles, like a folder in App
// Library or a category in HyperOS. The content is a [CategoryPage]; this puts
// it over the tiles' list in the drawer's container: it grows out of the tile
// that was tapped and goes back into it ([CategoryMotion]), or comes in by
// [Jelly.arrive] and goes at once where there is no tile. Back, the arrow and a
// swipe to the right all return to the tiles.
internal class CategoryScreen(
    container: FrameLayout,
    private val cells: AppDrawerAdapter,
    onBack: () -> Unit,
    // The apps chosen as large icons, in the order chosen.
    onPicked: (List<LaunchableApp>) -> Unit,
    // The header's "+": add apps to the category.
    onAdd: () -> Unit,
    // The header's "⋮".
    onMore: (View, List<LaunchableApp>) -> Unit
) {

    private val page = CategoryPage(container.context, cells, onBack, onPicked, onAdd, onMore)
    private val root = page.view.apply { visibility = View.GONE }

    // A dark backdrop of its own, the dock faded, the labels as the home screen's: as one opened from its home tile.
    private val backdrop = ScreenBackdrop(root, onBack)

    // The apps' grid; the controller hangs the drawer's tab swipe on it.
    val grid: RecyclerView get() = page.grid

    init {
        cells.desktopLabels = true
        // Above the tiles' list, which sits at index 1.
        container.addView(
            root,
            container.childCount,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
    }

    val isShown: Boolean get() = root.isVisible

    // [from]: the tile it was opened from, in the container's coordinates, if any.
    fun show(group: DrawerGroup, apps: List<LaunchableApp>, look: ScreenLook, from: Rect? = null) {
        page.bind(group, apps, look)
        root.visibility = View.VISIBLE
        backdrop.opened()
        CategoryMotion.open(root, from)
        CategoryMotion.wave(page.grid)
    }

    // New apps for the open category: the grid diffs against what it had.
    fun update(apps: List<LaunchableApp>) = page.update(apps)

    // Back into [into], its tile, and then [end] (the tiles come back only then: the two must not be seen through
    // each other as the backdrop shrinks). Without a tile, gone at once.
    fun hide(into: Rect? = null, end: () -> Unit = {}) {
        page.release()
        backdrop.closed()
        CategoryMotion.close(root, into) {
            root.visibility = View.GONE
            end()
        }
    }

    fun rebind() = page.rebind()

    // The category's own colour behind its apps.
    fun setTint(value: String) {
        backdrop.tint = value
    }

    // The backdrop and, with it, what is written on it; the home screen's label style is made for the dark one.
    fun setLook(tone: OpenTone, showIcon: Boolean, accent: Int) {
        backdrop.tone = tone
        cells.desktopLabels = tone == OpenTone.DARK
        page.setLook(tone.text, showIcon, accent)
    }

    // True while choosing, whatever the tap was: it is the choosing's, not a launch.
    fun handleTap(app: LaunchableApp): Boolean = page.handleTap(app)

    fun startPicking(slots: Int) = page.startPicking(slots)

    // Back while choosing stops the choosing and leaves the screen open.
    fun cancelPicking(): Boolean = page.cancelPicking()
}
