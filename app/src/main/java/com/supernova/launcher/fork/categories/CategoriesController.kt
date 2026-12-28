package com.supernova.launcher.fork.categories

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.fork.tabs.ColourKind
import com.supernova.launcher.fork.tabs.ColourPicker
import com.supernova.launcher.data.AppCatalog
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.fork.frequent.FrequentTile
import com.supernova.launcher.ui.AppDrawerAdapter
import com.supernova.launcher.SettingsActivity

// The Categories drawer: a list of its own that sits over the drawer's usual
// one while the style is on, the All tab is showing and nothing is searched.
// Search results and the group tabs stay the drawer's own lists, so they work
// as they do in every other style. The drawer feeds it through [submit] and
// shows it through [setVisible]; nothing else of the drawer is replaced.
@Suppress("TooManyFunctions") // A controller is many small entry points for the drawer.
class CategoriesController(
    private val container: FrameLayout,
    catalog: AppCatalog,
    decorateIcon: (Drawable?, LaunchableApp) -> Drawable?,
    private val actions: CategoriesActions,
    // The drawer's own kind of adapter, for the apps of a category opened on its own screen.
    screenAdapter: AppDrawerAdapter
) {

    // How far the bottom of this list lies under what the host puts over it (a dock, a page indicator): the tiles
    // and the bar that ends the arranging are kept clear of that much.
    var bottomClearance: () -> Int = { 0 }


    private var options: Map<String, CategoryOptions> = emptyMap()

    // A long press on a tile opens its menu, and a move of the finger from there takes the tile off to be dragged.
    private val rowActions: CategoriesActions = CategoriesActions(
        actions.onApp, actions.onAppLongPress,
        { view, group, apps ->
            tileOrigin = originOf(view)
            actions.onCategory(view, group, apps)
        },
        { view, group, _ -> if (!state.isOpen) holdTile(view, group.id) },
        actions.edits
    )
    private val icons: CategoryIcons = CategoryIcons(catalog, decorateIcon)
    private val rows: CategoriesAdapter = CategoriesAdapter(
        icons, rowActions, ::openMenuAtCentre, ::holdRecent
    ) { context, hidden ->
        CategoryOptionsDialog.showHidden(context, hidden) { id ->
            actions.edits.onOptions(id) { it.copy(hidden = false) }
        }
    }

    private val sidePx = (SIDE_DP * container.resources.displayMetrics.density).toInt()
    private val baseBottomPx = container.resources.getDimensionPixelSize(R.dimen.space_ml)

    private val recycler: RecyclerView = RecyclerView(container.context).apply {
        visibility = View.GONE
        layoutManager = MosaicLayoutManager(rows).apply { spanCount = MIN_TILES * 2 }
        adapter = rows
        itemAnimator = null
        clipToPadding = false
        overScrollMode = View.OVER_SCROLL_NEVER
        setPadding(sidePx, 0, sidePx, baseBottomPx)
        // A wide screen (landscape, a tablet) gets more tiles per row rather than bigger ones.
        addOnLayoutChangeListener { view, left, _, right, _, _, _, _, _ ->
            val tiles = ((right - left) / (TILE_MAX_DP * view.resources.displayMetrics.density))
                .toInt().coerceAtLeast(MIN_TILES)
            (layoutManager as MosaicLayoutManager).spanCount = tiles * 2
            rows.setColumns(tiles * 2)
            keepClear()
        }
    }

    // The bar that ends the arranging: over the bottom of the list, seen however far the list is scrolled.
    private val doneBar: PinnedDoneBar = PinnedDoneBar(container.context) { arranger.stop() }.apply {
        visibility = View.GONE
        addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> keepClear() }
    }

    // Told to hold a tile, the first time the tiles are seen.
    private val hint: TilesHint = TilesHint(container.context) { keepClear() }.also {
        it.view.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> keepClear() }
    }

    // What the dragging of a tile asks of this list and changes in it.
    private val dragHost = object : MosaicDrag.Host {
        override fun placed(): List<Placed> = rows.placed()

        override fun preview(cells: List<Placed>?) = rows.showCells(cells)

        override fun commit(cells: List<Placed>) = commitCells(cells, null)

        override fun idOf(view: View): String? =
            recycler.getChildViewHolder(view)?.bindingAdapterPosition?.let { rows.tileIdAt(it) }

        override fun dragStarted() = menu.dismiss()

        override fun arranging(): Boolean = rows.editing

        override fun menuShowing(): Boolean = menu.isShowing

        override fun dismissMenu() = menu.dismiss()

        override fun resize(id: String, size: CategorySize) = resizeTile(id, size)

        override fun groupOf(id: String): List<String> = DragGroup.of(rows.placed(), id, rows.editing)

        override fun viewsOf(ids: Set<String>): Map<String, View> =
            (0 until recycler.childCount).map { recycler.getChildAt(it) }
                .mapNotNull { child -> idOf(child)?.takeIf { it in ids }?.let { it to child } }.toMap()
    }

    private val drag = MosaicDrag(recycler, dragHost).also { recycler.addOnItemTouchListener(it) }

    // A long press on an empty place: a short menu of what can be done with the board.
    init {
        val hold = EmptyHold(
            recycler,
            { !state.isOpen && !menu.isShowing && !rows.editing && !drag.isDragging && !drag.isResizing }
        ) { x, y -> openBoardMenu(x, y) }
        recycler.addOnItemTouchListener(hold)
    }

    init {
        // A menu does not outlast the list moving under it, or the list going off the screen.
        recycler.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(view: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING && !drag.isDragging && !drag.isResizing) closeMenu()
            }
        })
        recycler.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            // The hint may have been seen meanwhile on another copy of the tiles (the drawer's, the home page's).
            override fun onViewAttachedToWindow(view: View) = updateHint()

            override fun onViewDetachedFromWindow(view: View) {
                closeMenu()
            }
        })
    }

    // The menu of a tile, made again for the colours of the moment.
    private var look = TileLook(textColor = 0)
    private var menuOwner: TileMenu? = null
    private val focus = TileFocus()
    private val menu: TileMenu
        get() = menuOwner ?: TileMenu(recycler.context, look).also {
            it.onDismiss = {
                focus.off()
                if (!drag.isResizing) drag.hideHandle()
            }
            menuOwner = it
        }

    // The finger holds a tile outside the arranging: its menu opens, and a move of the finger takes the tile off.
    private fun holdTile(view: View, id: String) {
        val item = recycler.findContainingItemView(view) ?: return
        if (rows.editing) return
        drag.arm(item, id, drag.lastDownX, drag.lastDownY)
        openMenu(item, id, drag.lastDownX, drag.lastDownY)
    }

    // The finger holds the row of the newest installs: a menu of its sizes (it is no tile: no arc, nothing to drag).
    private var recentHidden = 0

    private fun holdRecent(view: View) {
        if (rows.editing || state.isOpen) return
        val context = recycler.context
        closeMenu()
        menuOwner = null
        val sizes = listOf(
            Triple(CategorySize.STRIP, R.drawable.ic_fork_size_strip, R.string.fork_menu_size_strip),
            Triple(CategorySize.NORMAL, R.drawable.ic_fork_size_normal, R.string.fork_menu_size_normal),
            Triple(CategorySize.WIDE, R.drawable.ic_fork_size_wide, R.string.fork_menu_size_wide)
        ).map { (size, icon, label) -> SizeChoice(size, icon, context.getString(label)) }
        val current = RecentLayout.sizeOf(options[CategoryOptionsStore.RECENT_KEY])
        val extra = if (recentHidden > 0) {
            listOf(MenuRow(context.getString(R.string.fork_frequent_reset), R.drawable.ic_menu_show) {
                confirmReset(view.context, R.string.fork_recent_reset_message, actions.edits.onRecentReset)
            })
        } else {
            emptyList()
        }
        menu.title = null
        menu.show(view, drag.lastDownX, drag.lastDownY, current, sizes, LayoutRow.NONE, extra, null) { size ->
            actions.edits.onOptions(CategoryOptionsStore.RECENT_KEY) { it.copy(size = size) }
        }
    }

    // The menu of an empty place [x], [y] (the list's coordinates). A new category's tile goes to that cell when
    // it fits there.
    private fun openBoardMenu(x: Float, y: Float) {
        val lm = recycler.layoutManager as? MosaicLayoutManager
        val spot = lm?.cellAt(x, y)?.let {
            NewCategorySpot.pick(rows.placed(), it, CellFlow.footprint(CategoryOptions().size))
        }
        val context = recycler.context
        hint.seen()
        closeMenu()
        menuOwner = null
        val rowsOfMenu = listOf(
            MenuRow(context.getString(R.string.fork_new_category), R.drawable.ic_menu_add) {
                actions.edits.onNewCategory(spot)
            },
            MenuRow(context.getString(R.string.fork_menu_arrange), R.drawable.ic_menu_widgets) { arranger.start() },
            alphaRow(context),
            MenuRow(context.getString(R.string.fork_menu_compact), R.drawable.ic_fork_close_gaps) {
                commitCells(CellGrid.compact(rows.placed()), null)
            },
            MenuRow(context.getString(R.string.settings_title), R.drawable.ic_menu_settings) {
                context.startActivity(Intent(context, SettingsActivity::class.java))
            }
        )
        // No sizes and no layouts: the rows alone (the size passed marks nothing).
        menu.title = null
        menu.show(
            recycler, drag.lastDownX, drag.lastDownY, CategorySize.NORMAL, emptyList(), LayoutRow.NONE, rowsOfMenu,
            null
        ) {}
    }

    private fun openMenuAtCentre(view: View, id: String) {
        val at = IntArray(2)
        view.getLocationOnScreen(at)
        openMenu(view, id, at[0] + view.width / 2f, at[1] + view.height / 2f)
    }

    private fun openMenu(view: View, id: String, x: Float, y: Float) {
        val tile = rows.tile(id) ?: return
        hint.seen()
        val context = recycler.context
        closeMenu()
        menuOwner = null
        val frequent = FrequentTile.isFrequent(id)
        // What is about this tile, and the way into arranging them all. A tap opens the category; a new one and
        // "Close gaps" are in the menu of an empty place.
        val rowsOfMenu = buildList {
            if (frequent) {
                // No folder behind this tile: no settings of a category, no folder menu, but a way back for the
                // apps the user took off it.
                add(MenuRow(context.getString(R.string.fork_frequent_reset), R.drawable.ic_menu_show) {
                    confirmReset(view.context, R.string.fork_frequent_reset_message, actions.edits.onFrequentReset)
                })
            } else {
                val apps = context.getString(R.string.fork_quick_apps)
                add(MenuRow(context.getString(R.string.fork_folder_menu), R.drawable.ic_fork_apps_add, apps) {
                    GroupPage.open(context, tile.entry.group.id)
                })
                val colour = context.getString(R.string.fork_quick_colour)
                add(MenuRow(context.getString(R.string.fork_tile_colour), R.drawable.ic_style_theme, colour) {
                    pickColour(context, tile.entry.group)
                })
                val options = context.getString(R.string.fork_quick_options)
                add(MenuRow(context.getString(R.string.fork_menu_options), R.drawable.ic_menu_edit, options) {
                    showOptions(view, tile.entry.group)
                })
            }
            // Not "Other apps": no folder behind it.
            if (frequent || !tile.entry.group.id.startsWith("fork:")) {
                val home = context.getString(R.string.fork_quick_home)
                add(MenuRow(context.getString(R.string.fork_menu_to_home), R.drawable.ic_fork_add, home) {
                    actions.edits.onToHome(tile.entry.group)
                })
            }
            if (!rows.editing) {
                add(MenuRow(context.getString(R.string.fork_menu_arrange), R.drawable.ic_menu_widgets) {
                    arranger.start()
                })
                add(alphaRow(view.context))
            }
            if (!frequent) {
                add(MenuRow(context.getString(R.string.fork_tile_reset), R.drawable.ic_menu_relaunch) {
                    confirmTileReset(view.context, id)
                })
            }
        }
        val layouts = TileChoices.layouts(context, tile.options) { count ->
            actions.edits.onOptions(id) { it.copy(large = count) }
        }
        drag.outlineColor = look.accent
        // The arc first, so the menu can keep clear of it.
        val item = recycler.findContainingItemView(view) ?: view
        drag.showHandle(item, id, look.textColor)
        val sizes = TileChoices.sizes(context)
        menu.title = tile.entry.group.name
        menu.show(view, x, y, tile.options.size, sizes, layouts, rowsOfMenu, drag.handleOnScreen()) { size ->
            resizeTile(id, size)
        }
        focus.on(item)
    }

    // Asked first: it moves every tile the user has placed by hand.
    private fun alphaRow(context: Context) =
        MenuRow(context.getString(R.string.fork_menu_alpha), R.drawable.ic_menu_widgets) {
            MaterialAlertDialogBuilder(context)
                .setTitle(R.string.fork_menu_alpha)
                .setMessage(R.string.fork_menu_alpha_message)
                .setPositiveButton(R.string.fork_menu_alpha_ok) { _, _ -> arrangeByName() }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }

    private fun arrangeByName() {
        val tiles = rows.placed().mapNotNull { cell ->
            rows.tile(cell.id)?.let { AlphaArrange.Named(cell.id, it.entry.group.name, it.options.size) }
        }
        commitCells(AlphaArrange.cells(tiles, rows.columns), null)
    }

    // The apps taken off the Frequent tile or the newest-installs row come back, once the user has said yes.
    private fun confirmReset(context: Context, message: Int, reset: () -> Unit) {
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.fork_frequent_reset)
            .setMessage(message)
            .setPositiveButton(R.string.fork_frequent_reset_ok) { _, _ -> reset() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    // Its colour, finish, size and icon layout as a new category has them; its place and its apps stay.
    private fun confirmTileReset(context: Context, id: String) {
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.fork_tile_reset)
            .setMessage(R.string.fork_tile_reset_message)
            .setPositiveButton(R.string.fork_frequent_reset_ok) { _, _ ->
                resizeTile(id, CategoryOptions().size, plain = true)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    // A tile given another size: the tiles it now covers go down, and everything is kept in one change.
    private fun resizeTile(id: String, size: CategorySize, plain: Boolean = false) {
        val cells = CellGrid.resize(rows.placed(), id, CellFlow.footprint(id, size, rows.columns), rows.columns)
        commitCells(cells, id to size, id.takeIf { plain })
    }

    // The tiles in these cells kept, the order of the folders with them (the other drawer styles read it).
    private fun commitCells(cells: List<Placed>, sized: Pair<String, CategorySize>?, plain: String? = null) {
        val changes = cells.associate { cell ->
            val size = sized?.takeIf { it.first == cell.id }?.second
            cell.id to TileChange(size, cell.col, cell.row, plain = cell.id == plain)
        }
        rows.showCells(cells)
        actions.edits.onTiles(changes)
        actions.edits.onOrder(CellGrid.order(cells))
    }

    private val arranger: TileArranger = TileArranger(recycler, rows) { editing ->
        doneBar.visibility = if (editing) View.VISIBLE else View.GONE
        updateHint()
        keepClear()
    }

    private val state = CategoryScreenState()
    private val screen: CategoryScreen = CategoryScreen(
        container, screenAdapter, { back() },
        { picked -> openGroup?.let { actions.edits.onPlaceLarge(it, picked) } },
        { openGroup?.let { actions.edits.onAddApps(it) } },
        ::showScreenMenu
    )
    // A folder of the drawer opened on a screen in another style: the tiles are not there to close it.
    private var standalone = false
    // Told when a screen opens or closes, so the drawer can hide or show its own list.
    var onScreenChanged: (() -> Unit)? = null
    val isScreenOpen: Boolean get() = state.isOpen

    // The tiles' own view, for the drawer's swipe to draw a picture of (TileSnapshot).
    val tilesView: View get() = recycler

    // The id of the category whose screen is open, null when none is.
    val openId: String? get() = state.openId.takeIf { state.isOpen }
    private var openGroup: DrawerGroup? = null

    init {
        container.addView(
            recycler,
            minOf(1, container.childCount),
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        // Over the tiles, under a category's screen: the bar of the arranging and the hint.
        listOf(doneBar, hint.view).forEach { plate ->
            container.addView(
                plate,
                container.indexOfChild(recycler) + 1,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM
                )
            )
        }
    }

    // The list keeps clear of what is over its bottom, and, while arranging, of the bar over it; the bar keeps clear
    // of what is over the bottom too.
    private fun keepClear() {
        val clearance = bottomClearance() + systemBarsOverCopy()
        val gap = (BAR_GAP_DP * recycler.resources.displayMetrics.density).toInt()
        listOf(doneBar, hint.view).forEach { plate ->
            val params = plate.layoutParams as FrameLayout.LayoutParams
            if (params.bottomMargin != clearance + gap || params.marginStart != sidePx || params.marginEnd != sidePx) {
                params.setMargins(sidePx, 0, sidePx, clearance + gap)
                plate.layoutParams = params
            }
        }
        // One of the two at most: the hint is not told while the tiles are arranged.
        val plate = if (arranger.isOn) doneBar.height else hint.height
        val barSpace = if (plate > 0) plate + gap else 0
        val bottom = baseBottomPx + clearance + barSpace
        if (recycler.paddingBottom != bottom) recycler.setPadding(sidePx, 0, sidePx, bottom)
    }

    // How much of the bottom of this list the system's navigation bar covers: the drawer's list runs under it, the
    // home screen's pages stop above the dock.
    private fun systemBarsOverCopy(): Int {
        val types = WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        val bar = ViewCompat.getRootWindowInsets(recycler)?.getInsets(types)?.bottom
        val host = recycler.parent as? View
        if (bar == null || host == null) return 0
        val at = IntArray(2)
        host.getLocationInWindow(at)
        return BottomClearance.underNavigation(at[1] + host.height, host.rootView.height, bar)
    }

    // The drawer's swipe to the neighbouring tab, on the tiles and on a category's screen. Not while the
    // tiles are arranged: a drag is the tile's then.
    fun addTabSwipe(onTiles: RecyclerView.OnItemTouchListener, onScreen: RecyclerView.OnItemTouchListener) {
        recycler.addOnItemTouchListener(object : RecyclerView.OnItemTouchListener {
            override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean =
                !arranger.isOn && onTiles.onInterceptTouchEvent(rv, e)

            override fun onTouchEvent(rv: RecyclerView, e: MotionEvent) = onTiles.onTouchEvent(rv, e)

            override fun onRequestDisallowInterceptTouchEvent(disallowIntercept: Boolean) =
                onTiles.onRequestDisallowInterceptTouchEvent(disallowIntercept)
        })
        screen.grid.addOnItemTouchListener(onScreen)
    }

    // Whether the drawer wants the tiles on screen, open category or not.
    private var wanted = false

    val isVisible: Boolean get() = wanted

    fun setVisible(show: Boolean) {
        wanted = show
        if (!show) arranger.stop()
        // The tiles going away (search, a tab, another style) takes the screen with them.
        if (!show && !standalone) closeScreen(animate = false)
        showTiles()
    }

    // Hidden, not gone, under a category's screen: the scroll position stays.
    private fun showTiles() {
        recycler.visibility = when {
            state.tilesShown(wanted) -> View.VISIBLE
            wanted -> View.INVISIBLE
            else -> View.GONE
        }
        updateHint()
    }

    private fun updateHint() =
        hint.update(state.tilesShown(wanted), rows.placed().isNotEmpty(), arranger.isOn)

    // The tile just tapped, where its screen grows from and goes back into; null for a screen opened otherwise.
    private var tileOrigin: Rect? = null
    private var screenOrigin: Rect? = null

    // The card of the tile [view] is part of, as a rect in the container (which the screen fills).
    private fun originOf(view: View): Rect? {
        var card: View = view
        while (card !is CategoryTileCard) card = card.parent as? View ?: return null
        val at = IntArray(2)
        val base = IntArray(2)
        card.getLocationInWindow(at)
        container.getLocationInWindow(base)
        val left = at[0] - base[0]
        val top = at[1] - base[1]
        return Rect(left, top, left + card.width, top + card.height)
    }

    // The tiles are scrolled away from the top (a page that fades its top edge does so only then).
    val isScrolledDown: Boolean get() = recycler.isVisible && recycler.canScrollVertically(-1)

    // A tile opened: the category's apps on a screen of their own.
    fun openScreen(group: DrawerGroup, apps: List<LaunchableApp>, look: ScreenLook, standalone: Boolean = false) {
        this.standalone = standalone
        state.open(group.id)
        openGroup = group
        showTiles()
        screenOrigin = tileOrigin.takeUnless { standalone }
        tileOrigin = null
        screen.setTint(options[group.id]?.tint ?: TileTint.NONE)
        screen.show(group, apps, look, screenOrigin)
        onScreenChanged?.invoke()
    }

    // Back closes one of what is open here, in the order of [BackChain]. True when it did, so the Back is spent.
    fun back(): Boolean = BackChain.run(
        menu = { closeMenu() },
        arranging = { arranger.stop() },
        picking = { screen.cancelPicking() },
        screen = { closeScreen() }
    )

    // A tile's menu is up: Back closes it first.
    private fun closeMenu(): Boolean {
        val showing = menuOwner?.isShowing == true
        if (showing) menuOwner?.dismiss()
        return showing
    }

    // A tap on an app of the screen: a choice while choosing, else [launch].
    fun onScreenAppClick(launch: () -> Unit, app: LaunchableApp) {
        if (!screen.handleTap(app)) launch()
    }

    // True when a screen was open and is closed now: the Back that did it is spent.
    fun closeScreen(animate: Boolean = true): Boolean {
        closeMenu()
        arranger.stop()
        val wasOpen = state.close()
        standalone = false
        showTiles()
        if (wasOpen) onScreenChanged?.invoke()
        val tilesBack = animate && wasOpen && state.tilesShown(wanted)
        val into = screenOrigin.takeIf { tilesBack && Jelly.enabled(recycler.context) }
        screenOrigin = null
        if (into != null) {
            // Not seen until the screen is back in its tile, then they come in as they always did.
            recycler.animate().cancel()
            recycler.alpha = 0f
            screen.hide(into) { Jelly.arrive(recycler) }
        } else {
            screen.hide()
            if (tilesBack) Jelly.arrive(recycler) else CategoryMotion.reset(recycler)
        }
        return wasOpen
    }

    // [showRecent] is the settings switch for the row over the tiles.
    fun submit(data: CategoriesData, showRecent: Boolean) {
        rows.setLook(data.look)
        look = data.look
        if (menuOwner?.isShowing != true) menuOwner = null
        doneBar.setLook(data.look.textColor, CategoryTint.cardColor(data.look.textColor, data.look.backdrop))
        options = data.settings.options
        screen.setLook(com.supernova.launcher.fork.folders.FullFolder.tone, data.look.showIcons, data.look.accent)
        if (state.isOpen) {
            screen.setTint(options[state.openId]?.tint ?: TileTint.NONE)
            val open = data.categories.firstOrNull { it.group.id == state.openId }
            if (open != null && state.sync(data.categories.map { it.group.id })) screen.update(open.apps)
            else closeScreen(animate = false)
        }
        val context = recycler.context
        val slots = data.settings.recentCount.coerceIn(CategoryLayout.RECENT_MIN, CategoryLayout.RECENT_MAX)
        val list = ArrayList<CategoryRow>()
        val recentSize = RecentLayout.sizeOf(data.settings.options[CategoryOptionsStore.RECENT_KEY])
        val recent = if (showRecent) {
            CategoryLayout.recentlyInstalled(data.recent, RecentLayout.capacity(recentSize, slots)) { it.installTime }
        } else {
            emptyList()
        }
        if (showRecent) {
            val note = if (recent.isEmpty()) context.getString(R.string.fork_recent_empty) else null
            val unplaced = data.unplaced.intersect(recent.mapTo(mutableSetOf(), ::appKey))
            list.add(CategoryRow.Recent(recent, slots, recentSize, note, unplaced))
        }
        recentHidden = data.settings.recentHidden
        val shrunk = ArrayList<Placed>()
        data.categories.mapTo(list) { entry ->
            val own = data.settings.options[entry.group.id] ?: CategoryOptions()
            val shown = own.shownFor(empty = entry.apps.isEmpty(), note = entry.note != null)
            CellGrid.leftBelow(entry.group.id, own, shown)?.let(shrunk::add)
            CategoryRow.Tile(entry, shown)
        }
        list.add(CategoryRow.NewCategory())
        if (data.loose.isNotEmpty()) {
            if (data.categories.isNotEmpty()) {
                list.add(CategoryRow.Header(context.getString(R.string.fork_other_apps)))
            }
            data.loose.mapTo(list) { CategoryRow.Loose(it) }
        }
        if (data.settings.hidden.isNotEmpty()) list.add(CategoryRow.Hidden(data.settings.hidden))
        rows.submitList(list, data.gone + shrunk)
        hint.setLook(data.look.accent)
        updateHint()
    }

    // The "⋮" of the open screen. A folder opened from another style has no tile to set, nor have the Frequent
    // category and "Other apps", which are no folders.
    private fun showScreenMenu(view: View, apps: List<LaunchableApp>) {
        val group = openGroup ?: return
        val folder = !FrequentTile.isFrequent(group.id) && group.id != OTHER_APPS_ID
        val slots = (options[group.id] ?: CategoryOptions()).bigSlots
        val pick = { screen.startPicking(slots) }.takeIf { folder && apps.size > 1 }
        val settings = { showOptions(view, group) }.takeIf { folder && !standalone }
        val colour = { pickColour(view.context, group) }.takeIf { folder && !standalone }
        closeMenu()
        menuOwner = CategoryMenu.show(view, look, CategoryMenuActions(pick, settings, colour))
    }

    private fun pickColour(context: Context, group: DrawerGroup) {
        val now = TileTint.code((options[group.id] ?: CategoryOptions()).tint)
        val title = context.getString(R.string.fork_tile_tint, group.name)
        ColourPicker.show(context, title, now, ColourKind.TILE) { tint ->
            actions.edits.onOptions(group.id) { it.copy(tint = tint) }
        }
    }

    private fun showOptions(view: View, group: DrawerGroup) {
        val handlers = OptionsHandlers(
            onSort = { sort -> actions.edits.onOptions(group.id) { it.copy(sort = sort) } },
            onSize = { size -> actions.edits.onOptions(group.id) { it.copy(size = size) } },
            onLarge = { count -> actions.edits.onOptions(group.id) { it.copy(large = count) } },
            onHide = { actions.edits.onOptions(group.id) { it.copy(hidden = true) } },
            onFolderMenu = { GroupPage.open(view.context, group.id) },
            onTint = { tint -> actions.edits.onOptions(group.id) { it.copy(tint = tint) } }
        )
        CategoryOptionsDialog.show(view.context, group.name, options[group.id] ?: CategoryOptions(), handlers)
    }

    // A badge or an icon moved: the rows rebind, the list itself is unchanged.
    fun rebind() {
        rows.notifyItemRangeChanged(0, rows.itemCount)
        if (state.isOpen) screen.rebind()
    }

    private companion object {
        // The icon and the name of each layout, by how many icons are large (a strip's 4 and 5 are its icons).
        const val MIN_TILES = 2
        const val TILE_MAX_DP = 200f
        const val SIDE_DP = 6f
        const val BAR_GAP_DP = 8f
    }
}
