package com.supernova.launcher.fork.categories

import android.annotation.SuppressLint
import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.ui.AppUsage
import com.supernova.launcher.ui.DrawerOrder
import com.supernova.launcher.ui.DrawerSort
import com.supernova.launcher.ui.LabelContext
import com.supernova.launcher.ui.LabelStyler
import com.supernova.launcher.ui.LauncherUiState
import com.supernova.launcher.ui.LauncherViewModel

// What a touch on a home tile does: an app's icon launches it, the name, the corner and the card open the category,
// and a hold anywhere is the tile's (its menu and its drag).
internal class HomeTileActions(
    val onApp: (View, LaunchableApp) -> Unit,
    val onOpen: (View, DrawerGroup, List<LaunchableApp>) -> Unit,
    val onHold: () -> Unit
)

// The category a tile shows, with its apps in the order its drawer tile has them; null when there is no such
// category (a backup restored just now, before the next start removes the tile), which then shows as empty.
internal fun homeTileContent(
    viewModel: LauncherViewModel,
    item: LauncherItem
): Pair<DrawerGroup, List<LaunchableApp>>? {
    val group = viewModel.drawerGroups().firstOrNull { it.id == item.categoryId } ?: return null
    val apps = viewModel.drawerFolderApps(group)
    val sort = CategoryOptionsStore.decode(viewModel.state.value.prefs.categoriesOptions)[group.id]?.sort
        ?: CategorySort.DRAWER
    val usage = AppUsage(viewModel.launchCounts(), emptyList(), viewModel::hiddenKey)
    val orderings = Orderings<LaunchableApp>(
        alphabetical = { DrawerOrder.sorted(it, DrawerSort.ALPHA, usage) },
        byUse = { DrawerOrder.sorted(it, DrawerSort.MOST_USED, usage) },
        keyOf = viewModel::hiddenKey
    )
    return group to CategoryOrder.apply(apps, sort, group.members.toList(), orderings)
}

// What a page compares to know that a tile must be drawn again: the category, its apps and its own order.
internal fun homeTileSignature(state: LauncherUiState, item: LauncherItem): String {
    if (!item.isCategoryTile) return ""
    val group = state.prefs.drawerGroups.mapNotNull(DrawerGroup::decode).firstOrNull { it.id == item.categoryId }
    val apps = state.apps.filter { group != null && appKey(it) in group.members }
    return "|tile:${group?.encode()},${apps.joinToString { appKey(it) + it.label }}," +
        "${state.prefs.hiddenApps.hashCode()},${state.prefs.categoriesOptions.hashCode()}"
}

// The card of a drawer tile with the category's name under it, in the 2x2 or 4x2 cells the page gives it.
@SuppressLint("ViewConstructor")
internal class HomeTileView(
    context: Context,
    viewModel: LauncherViewModel,
    item: LauncherItem,
    actions: HomeTileActions
) : ViewGroup(context) {

    private val card = CategoryTileCard(context)
    private val name = TextView(context)

    // How many times wider than high the card is: a 4x2 tile shows the drawer's double one.
    private val wide = item.spanX > HomeTiles.SPAN
    private val ratio = if (wide) 2 else 1

    init {
        val prefs = viewModel.state.value.prefs
        val content = homeTileContent(viewModel, item)
        val group = content?.first
        val apps = content?.second.orEmpty()
        val textColor = LabelStyler.parseColor(prefs.labelColor, context.getColor(R.color.onWallpaper))

        name.text = group?.name ?: item.label
        LabelStyler.apply(name, prefs, onWallpaper = true, context = LabelContext.DESKTOP)
        name.maxLines = 1
        name.gravity = Gravity.CENTER
        card.setColors(CategoryTint.cardColor(textColor, 0f), textColor)
        card.setEmptyText(context.getString(R.string.fork_home_tile_empty))

        val open = { view: View -> if (group != null) actions.onOpen(view, group, apps) }
        val hold = { _: View -> actions.onHold() }
        val taps = CategoriesActions(
            onApp = actions.onApp,
            onAppLongPress = { view, _ -> hold(view) },
            onCategory = { view, _, _ -> open(view) },
            onCategoryLongPress = { view, _, _ -> hold(view) },
            edits = CategoryEdits({ _, _ -> }, { _, _ -> }, {}, {})
        )
        val icons = CategoryIcons(viewModel.appCatalog()) { icon, _ -> icon }
        val slots = if (wide) TileSlots.double() else TileSlots.normal(CategoryLayout.LARGE_SLOTS)
        card.setSlots(slots)
        card.bind(CategoryLayout.tile(apps, slots), icons, taps, open, hold)

        listOf<View>(this, name).forEach { view ->
            view.setOnClickListener(open)
            view.setOnLongClickListener { actions.onHold(); true }
        }
        contentDescription = context.getString(R.string.folder_desc, name.text)
        addView(card)
        addView(name)
    }

    // The page gives the exact size of the cells; the card is as wide as that and the name leave room for.
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(width, height)
        name.measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.AT_MOST)
        )
        val inset = (INSET_DP * resources.displayMetrics.density).toInt()
        val side = minOf(width - 2 * inset, (height - name.measuredHeight - 2 * inset) * ratio).coerceAtLeast(0)
        card.measure(
            MeasureSpec.makeMeasureSpec(side, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        )
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val width = r - l
        val block = card.measuredHeight + name.measuredHeight
        val top = ((b - t - block) / 2).coerceAtLeast(0)
        val left = (width - card.measuredWidth) / 2
        card.layout(left, top, left + card.measuredWidth, top + card.measuredHeight)
        name.layout(0, card.bottom, width, card.bottom + name.measuredHeight)
    }

    private companion object {
        const val INSET_DP = 6f
    }
}
