package com.supernova.launcher.fork.categories

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.lifecycle.viewModelScope
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.fork.frequent.FrequentClock
import com.supernova.launcher.fork.frequent.FrequentConfig
import com.supernova.launcher.fork.frequent.FrequentEngine
import com.supernova.launcher.fork.frequent.FrequentState
import com.supernova.launcher.fork.frequent.FrequentStore
import com.supernova.launcher.fork.frequent.FrequentTile
import com.supernova.launcher.notification.SupernovaNotificationListener
import com.supernova.launcher.ui.AppUsage
import com.supernova.launcher.ui.DrawerOrder
import com.supernova.launcher.ui.DrawerSort
import com.supernova.launcher.ui.LabelContext
import com.supernova.launcher.ui.LabelStyler
import com.supernova.launcher.ui.LauncherUiState
import com.supernova.launcher.ui.LauncherViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// What a touch on a home tile does: an app's icon launches it, the name, the corner and the card open the category
// (the Frequent one in the drawer), and a hold anywhere is the tile's (its menu and its drag).
internal class HomeTileActions(
    val onApp: (View, LaunchableApp) -> Unit,
    val onOpen: (View, DrawerGroup, List<LaunchableApp>) -> Unit,
    val onFrequent: () -> Unit,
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
    val own = CategoryOptionsStore.decode(viewModel.state.value.prefs.categoriesOptions)[group.id]
        ?: CategoryOptions()
    val usage = AppUsage(viewModel.launchCounts(), emptyList(), viewModel::hiddenKey)
    val orderings = Orderings<LaunchableApp>(
        alphabetical = { DrawerOrder.sorted(it, DrawerSort.ALPHA, usage) },
        byUse = { DrawerOrder.sorted(it, DrawerSort.MOST_USED, usage) },
        keyOf = viewModel::hiddenKey
    )
    return group to CategoryOrder.apply(apps, own.sort, group.members.toList(), orderings, own.big)
}

// What a page compares to know that a tile must be drawn again: the category, its apps and its own order.
internal fun homeTileSignature(state: LauncherUiState, item: LauncherItem): String = when {
    !item.isCategoryTile -> ""
    // Its apps change in a store of their own, which the view follows itself.
    FrequentTile.isFrequent(item.categoryId) ->
        "|tile:${state.prefs.frequentExcluded.hashCode()},${state.apps.size},${state.prefs.hiddenApps.hashCode()}," +
            "${item.tileLarge}"
    else -> folderTileSignature(state, item)
}

private fun folderTileSignature(state: LauncherUiState, item: LauncherItem): String {
    val group = state.prefs.drawerGroups.mapNotNull(DrawerGroup::decode).firstOrNull { it.id == item.categoryId }
    val apps = state.apps.filter { group != null && appKey(it) in group.members }
    return "|tile:${group?.encode()},${apps.joinToString { appKey(it) + it.label }}," +
        "${state.prefs.hiddenApps.hashCode()},${state.prefs.categoriesOptions.hashCode()},${item.tileLarge}"
}

// The card of a drawer tile with the category's name under it, in the cells the page gives it.
@SuppressLint("ViewConstructor")
internal class HomeTileView(
    context: Context,
    private val viewModel: LauncherViewModel,
    item: LauncherItem,
    private val actions: HomeTileActions,
    // An app's icon with its notification badge, as the dock and the drawer's tiles draw it.
    private val decorate: (Drawable?, LaunchableApp) -> Drawable?
) : ViewGroup(context) {

    private val card = CategoryTileCard(context)
    private val name = TextView(context)

    // The drawer's layout for the size the tile's cells make.
    private val options = HomeTiles.optionsOf(item)
    private var slots = TileSlots.of(options)

    // A small tile has its name inside the card, as in the drawer, and none under it.
    private val small = options.size == CategorySize.SMALL

    private val frequent = FrequentTile.isFrequent(item.categoryId)
    private var following: Job? = null
    private var badges: Job? = null

    // Gives the card its icons again, as show() last did.
    private var bindCard: () -> Unit = {}
    private val span = item.spanX

    // Cells of its own, none of the drawer's sizes.
    private val ownCells = HomeTiles.presetOf(item) == null

    // What the card was last given, to give it again to a layout of another shape.
    private var shown: Shown? = null
    private var gridShown: Pair<Int, Int>? = null
    private var frequentState: FrequentState? = null

    private class Shown(val apps: List<LaunchableApp>, val open: (View) -> Unit)

    private val textColor =
        LabelStyler.parseColor(viewModel.state.value.prefs.labelColor, context.getColor(R.color.onWallpaper))

    init {
        LabelStyler.apply(name, viewModel.state.value.prefs, onWallpaper = true, context = LabelContext.DESKTOP)
        name.maxLines = 1
        name.gravity = Gravity.CENTER
        val plate = !viewModel.state.value.prefs.tilesNoPlate
        card.setColors(if (plate) CategoryTint.cardColor(textColor, 0f) else 0, textColor)
        card.setSlots(slots)
        // As large as the cells: a card with its own shape left a strip of them that looked free and was not.
        card.fillHeight = true
        if (small) name.visibility = View.GONE
        addView(card)
        addView(name)
        if (frequent) {
            show(context.getString(R.string.fork_frequent_name), emptyList(), null) { actions.onFrequent() }
        } else {
            val content = homeTileContent(viewModel, item)
            val group = content?.first
            val apps = content?.second.orEmpty()
            show(group?.name ?: item.label, apps, null) { view ->
                if (group != null) actions.onOpen(view, group, apps)
            }
        }
    }

    // The name, the apps and what a tap on the rest of the tile does; again when the Frequent apps change.
    private fun show(title: String, apps: List<LaunchableApp>, empty: String?, open: (View) -> Unit) {
        name.text = title
        card.setName(title)
        card.setEmptyText(empty ?: context.getString(R.string.fork_home_tile_empty))
        val hold = { _: View -> actions.onHold() }
        val taps = CategoriesActions(
            onApp = actions.onApp,
            onAppLongPress = { view, _ -> hold(view) },
            onCategory = { view, _, _ -> open(view) },
            onCategoryLongPress = { view, _, _ -> hold(view) },
            edits = CategoryEdits({ _, _ -> }, { _, _ -> }, {}, {})
        )
        shown = Shown(apps, open)
        gridShown?.let { slots = tall(it, apps.size) }
        // A strip with more apps than places ends in a corner of small icons.
        if (gridShown == null && options.size == CategorySize.STRIP) slots = TileSlots.of(options, apps.size)
        card.setSlots(slots)
        val icons = CategoryIcons(viewModel.appCatalog(), decorate)
        bindCard = { card.bind(CategoryLayout.tile(apps, slots), icons, taps, open, hold) }
        bindCard()
        listOf<View>(this, name).forEach { view ->
            view.setOnClickListener(open)
            view.setOnLongClickListener { actions.onHold(); true }
        }
        contentDescription = context.getString(R.string.fork_category_desc, title)
    }

    // Notification badges are followed while the tile is on the screen; the first value covers what moved while it
    // was off. The Frequent tile also shows what the drawer's does, and follows that.
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        badges = viewModel.viewModelScope.launch {
            SupernovaNotificationListener.badgeState.collect { bindCard() }
        }
        if (!frequent) return
        following = viewModel.viewModelScope.launch {
            FrequentStore.changes(context).collect(::showFrequent)
        }
    }

    override fun onDetachedFromWindow() {
        following?.cancel()
        following = null
        badges?.cancel()
        badges = null
        super.onDetachedFromWindow()
    }

    // The grid shrinks to the apps there are, so few apps on a big tile get big icons rather than its top rows.
    private fun tall(grid: Pair<Int, Int>, apps: Int): List<TileSlots.Slot> {
        val large = HomeSlots.largeAsked(options)
        val (cols, rows) = HomeSlots.fit(grid, span, large, apps)
        return HomeSlots.of(cols, rows, large, apps)
    }

    // The card of [width] by [height]: taller than its size's shape, it takes as many rows as it holds, and what it
    // shows is given again.
    private fun fitSlots(width: Int, height: Int) {
        val padding = CardGeometry({ slots }, { 0 }).padding(width, height)
        if (small) return fitSmall(width - 2 * padding, height - 2 * padding)
        val grid = HomeSlots.grid(options, span, width - 2 * padding, height - 2 * padding, ownCells)
        if (grid == gridShown) return
        gridShown = grid
        if (grid == null) slots = TileSlots.of(options)
        val state = frequentState
        if (frequent && state != null) {
            // As many Frequent apps as the new layout has places.
            grid?.let { slots = tall(it, 0) }
            showFrequent(state)
        } else {
            shown?.let { show(name.text.toString(), it.apps, null, it.open) }
        }
    }

    // A 1x1 tile on a tall cell takes more rows of miniatures.
    private fun fitSmall(width: Int, height: Int) {
        val fitted = HomeSlots.small(width, height) ?: TileSlots.small()
        if (fitted.size == slots.size) return
        slots = fitted
        val state = frequentState
        if (frequent && state != null) {
            showFrequent(state)
        } else {
            shown?.let { show(name.text.toString(), it.apps, null, it.open) }
        }
    }

    private fun showFrequent(state: FrequentState) {
        frequentState = state
        val byKey = viewModel.visibleApps().associateBy(viewModel::hiddenKey)
        val places = slots.size.coerceAtMost(FrequentConfig.MAX_SLOTS)
        val excluded = viewModel.state.value.prefs.frequentExcluded
        val apps = FrequentEngine.visible(state, FrequentClock.now(context), places, byKey.keys, excluded)
            .mapNotNull(byKey::get)
        val collecting = !state.warm || state.pending != null
        val empty = context.getString(R.string.fork_frequent_collecting).takeIf { collecting }
        show(context.getString(R.string.fork_frequent_name), apps, empty) { actions.onFrequent() }
    }

    // The page gives the exact size of the cells; the card takes all of it but what the name needs.
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(width, height)
        name.measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.AT_MOST)
        )
        val inset = (INSET_DP * resources.displayMetrics.density).toInt()
        val across = (width - 2 * inset).coerceAtLeast(0)
        val down = (height - labelHeight() - 2 * inset).coerceAtLeast(0)
        fitSlots(across, down)
        card.measure(
            MeasureSpec.makeMeasureSpec(across, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(down, MeasureSpec.EXACTLY)
        )
    }

    private fun labelHeight(): Int = if (small) 0 else name.measuredHeight

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val width = r - l
        val block = card.measuredHeight + labelHeight()
        val top = ((b - t - block) / 2).coerceAtLeast(0)
        val left = (width - card.measuredWidth) / 2
        card.layout(left, top, left + card.measuredWidth, top + card.measuredHeight)
        name.layout(0, card.bottom, width, card.bottom + name.measuredHeight)
    }

    private companion object {
        const val INSET_DP = 6f
    }
}
