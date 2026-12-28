package com.supernova.launcher.fork.categories

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.TextUtils
import android.util.TypedValue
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
    return group to categoryAppsInOrder(viewModel, group)
}

// A category's apps as its tile and its screen show them: its own sort, the large icons first.
internal fun categoryAppsInOrder(viewModel: LauncherViewModel, group: DrawerGroup): List<LaunchableApp> {
    val apps = viewModel.drawerFolderApps(group)
    val own = CategoryOptionsStore.decode(viewModel.state.value.prefs.categoriesOptions)[group.id]
        ?: CategoryOptions()
    val usage = AppUsage(viewModel.launchCounts(), emptyList(), viewModel::hiddenKey)
    val orderings = Orderings<LaunchableApp>(
        alphabetical = { DrawerOrder.sorted(it, DrawerSort.ALPHA, usage) },
        byUse = { DrawerOrder.sorted(it, DrawerSort.MOST_USED, usage) },
        keyOf = viewModel::hiddenKey
    )
    return CategoryOrder.apply(apps, own.sort, group.members.toList(), orderings, own.big)
}

// What a page compares to know that a tile must be drawn again: the category, its apps and its own order.
internal fun homeTileSignature(state: LauncherUiState, item: LauncherItem): String = when {
    !item.isCategoryTile -> ""
    // How the name shows is drawn once, when the view is made: another choice makes it again.
    else -> "|names:${state.prefs.categoriesTileNames}" + contentSignature(state, item)
}

private fun contentSignature(state: LauncherUiState, item: LauncherItem): String = when {
    // Its apps change in a store of their own, which the view follows itself.
    FrequentTile.isFrequent(item.categoryId) ->
        "|tile:${state.prefs.frequentExcluded.hashCode()},${state.apps.size},${state.prefs.hiddenApps.hashCode()}," +
            "${state.prefs.categoriesOptions.hashCode()},${item.tileLarge}"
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

    // A small tile is laid out by how many apps it has (HomeSlots.small).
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

    // The card's inside the grid was spread over (HomeSpread), and a name's line under its icons.
    private var insideShown: Pair<Int, Int>? = null
    private val labelPx: Int
    private var frequentState: FrequentState? = null

    private class Shown(val apps: List<LaunchableApp>, val open: (View) -> Unit)

    private val textColor =
        LabelStyler.parseColor(viewModel.state.value.prefs.labelColor, context.getColor(R.color.onWallpaper))

    init {
        LabelStyler.apply(name, viewModel.state.value.prefs, onWallpaper = true, context = LabelContext.DESKTOP)
        // The category's own colour and finish, as its drawer tile has them.
        val tint = CategoryOptionsStore.decode(viewModel.state.value.prefs.categoriesOptions)[item.categoryId]?.tint
            ?: TileTint.NONE
        // The names under a big tile's icons look as the home screen's own.
        val styleLabel = { label: TextView ->
            LabelStyler.apply(label, viewModel.state.value.prefs, onWallpaper = true, context = LabelContext.DESKTOP)
            label.maxLines = 1
            val ink = TileTint.textOn(tint, textColor)
            if (ink != textColor) {
                label.setTextColor(ink)
                label.setShadowLayer(0f, 0f, 0f, 0)
            }
        }
        card.styleLabel = styleLabel
        labelPx = if (viewModel.state.value.prefs.showLabels) {
            // One line of a name, as styled: its height with the view's own padding.
            TextView(context).also(styleLabel).let { probe ->
                probe.lineHeight + probe.paddingTop + probe.paddingBottom
            }
        } else {
            0
        }
        name.maxLines = 1
        name.gravity = Gravity.CENTER
        showName(name, textColor, viewModel.state.value.prefs.categoriesTileNames)
        val plate = !viewModel.state.value.prefs.tilesNoPlate
        // The category's own colour and finish, as its drawer tile has them.
        val usual = if (plate) CategoryTint.cardColor(textColor, 0f) else 0
        card.setColors(TileTint.cardColor(tint, usual), TileTint.textOn(tint, textColor))
        card.dress = tint
        card.setSlots(slots)
        // As large as the cells: a card with its own shape left a strip of them that looked free and was not.
        card.fillHeight = true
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
        if (small) slots = smallSlots(insideShown, apps.size)
        // A strip with more apps than places ends in a corner of small icons.
        // A half tile of three shows all three.
        if (gridShown == null && (options.size == CategorySize.STRIP || options.size == CategorySize.HALF)) {
            slots = TileSlots.of(options, apps.size)
        }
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

    // The apps spread over the whole card, the biggest icons it has room for both across and down, names under
    // them where the rows leave room (HomeSpread). The Frequent tile before it counts its apps fills the grid.
    private fun tall(grid: Pair<Int, Int>, apps: Int): List<TileSlots.Slot> {
        val large = HomeSlots.largeAsked(options)
        val inside = insideShown
        val density = resources.displayMetrics.density
        val spread = inside?.let { (width, height) ->
            val least = maxOf(2, minOf(span, grid.first))
            HomeSpread.of(apps, large, width, height, (MIN_CELL_DP * density).toInt(), width / least, labelPx)
        }
        card.labelWidth = spread?.labelWidth
        if (spread != null) return spread.slots
        val (cols, rows) = HomeSlots.fit(grid, span, large, apps)
        return HomeSlots.of(cols, rows, large, apps)
    }

    // The card of [width] by [height]: taller than its size's shape, it takes as many rows as it holds, and what it
    // shows is given again.
    private fun fitSlots(width: Int, height: Int) {
        val padding = CardGeometry({ slots }, { 0 }).padding(width, height)
        if (small) return fitSmall(width - 2 * padding, height - 2 * padding)
        // Icons of one size are spread over the card whatever its shape, with their names.
        val equal = options.size == CategorySize.NORMAL && options.large == 0
        val grid = HomeSlots.grid(options, span, width - 2 * padding, height - 2 * padding, ownCells || equal)
        val inside = (width - 2 * padding) to (height - 2 * padding)
        if (grid == gridShown && (grid == null || inside == insideShown)) return
        gridShown = grid
        insideShown = inside
        if (grid == null) {
            slots = TileSlots.of(options)
            card.labelWidth = null
        }
        val state = frequentState
        if (frequent && state != null) {
            // As many Frequent apps as the new layout has places.
            grid?.let { slots = tall(it, 0) }
            showFrequent(state)
        } else {
            shown?.let { show(name.text.toString(), it.apps, null, it.open) }
        }
    }

    // The card's size decides how many miniatures a small tile holds: given again when that changes.
    private fun fitSmall(width: Int, height: Int) {
        insideShown = width to height
        val count = shown?.apps?.size ?: 0
        if (smallSlots(insideShown, count).size == slots.size) return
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
        // A small Frequent tile asks for as many apps as it has miniatures, whatever it showed before.
        val places = (if (small) smallSlots(insideShown, 0) else slots).size.coerceAtMost(FrequentConfig.MAX_SLOTS)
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

    private fun labelHeight(): Int = name.measuredHeight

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

        // The smallest cell of a big tile: an icon of about 44 dp, as the folders' smallest.
        const val MIN_CELL_DP = 55f
    }
}

// A small tile's icons for [apps] apps on a card whose inside is [inside], not yet measured when null.
private fun smallSlots(inside: Pair<Int, Int>?, apps: Int): List<TileSlots.Slot> =
    HomeSlots.small(apps, inside?.first ?: 0, inside?.second ?: 0)

// A home tile's name reads as a heading over its icons: a third larger than the home screen's names (at least 14 sp),
// semi-bold, with the soft shadow of the category page's title so it shows on any wallpaper.
// The name as the setting has it: the home screen's label as it is, larger and semi-bold, or out of sight. Hidden it
// keeps its place and its taps (it opens the category), only see-through.
private fun showName(view: TextView, textColor: Int, names: TileNames) {
    when (names) {
        TileNames.NORMAL -> view.ellipsize = TextUtils.TruncateAt.END
        TileNames.LARGE -> emphasiseName(view, textColor)
        TileNames.HIDDEN -> view.alpha = 0f
    }
}

private fun emphasiseName(view: TextView, textColor: Int) {
    val metrics = view.resources.displayMetrics
    val least = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, NAME_MIN_SP, metrics)
    view.setTextSize(TypedValue.COMPLEX_UNIT_PX, maxOf(view.textSize * NAME_SCALE, least))
    view.typeface = Typeface.create(view.typeface, NAME_WEIGHT, false)
    view.ellipsize = TextUtils.TruncateAt.END
    val shadow = CategoryTint.shadowColor(textColor)
    view.setShadowLayer(NAME_SHADOW_RADIUS * metrics.density, 0f, NAME_SHADOW_DY * metrics.density, shadow)
}

private const val NAME_SCALE = 1.35f
private const val NAME_MIN_SP = 14f
private const val NAME_WEIGHT = 600
private const val NAME_SHADOW_RADIUS = 5f
private const val NAME_SHADOW_DY = 1f
