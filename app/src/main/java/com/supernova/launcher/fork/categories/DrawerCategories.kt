package com.supernova.launcher.fork.categories

import com.supernova.launcher.fork.folders.FullFolder
import com.supernova.launcher.fork.folders.OpenTone
import android.content.Context
import android.graphics.drawable.Drawable
import android.view.View
import android.widget.FrameLayout
import androidx.lifecycle.viewModelScope
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.fork.ForkHooks
import com.supernova.launcher.fork.frequent.FrequentTile
import com.supernova.launcher.fork.frequent.FrequentTop
import com.supernova.launcher.ui.AppDrawerAdapter
import com.supernova.launcher.ui.DesktopLock
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.DrawerOrder
import com.supernova.launcher.ui.DrawerSort
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.AppUsage
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.ThemeEngine

// The Categories style of the app drawer and the home screen's categories page, moved out of DrawerController
// (the original author's file) so that his releases merge into it without conflicts there. The controller keeps
// one field, a few one-line hooks marked "Fork:" and the [Host] it hands over: what of its own state this needs.
@Suppress("TooManyFunctions", "LongParameterList") // Moved whole out of DrawerController, as it was.
internal class DrawerCategories(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    container: FrameLayout,
    private val decorateIcon: (Drawable?, LaunchableApp) -> Drawable?,
    private val onAppClick: (View?, LaunchableApp) -> Unit,
    private val onAppLongPress: (View, LaunchableApp) -> Unit,
    private val onFolderClick: (View, DrawerGroup, List<LaunchableApp>) -> Unit,
    private val onFolderLongPress: (View, DrawerGroup, List<LaunchableApp>) -> Unit,
    private val host: Host
) {
    // What of the drawer this reads and asks for.
    interface Host {
        val selectedTab: Any?
        val searchingExternally: Boolean
        val searchEmpty: Boolean
        val recycler: RecyclerView
        val adapter: AppDrawerAdapter
        val lastDisplay: Triple<Float, Boolean, LauncherPrefs>?
        fun columnCount(prefs: LauncherPrefs): Int
        fun appsForTab(tab: Any?): List<LaunchableApp>
        fun peekedHiddenKeys(): Set<String>
        fun sameTab(a: Any?, b: Any?): Boolean
        fun newCellAdapter(onCellClick: (View, LaunchableApp) -> Unit): AppDrawerAdapter
        fun resubmit()
        fun listChanged()
    }

    private val edits = DrawerCategoryEdits(context, viewModel)
    private val categoryAdapter: AppDrawerAdapter = host.newCellAdapter { view, app -> onCategoryAppClick(view, app) }
    val list: CategoriesController = ForkHooks.categories(
        container, viewModel.appCatalog(), decorateIcon,
        CategoriesActions(
            onAppClick, onAppLongPress, ::openCategoryScreen, onFolderLongPress,
            CategoryEdits(
                edits::placeCategoryLarge, edits::changeCategoryOptions, edits::addAppsToCategory,
                edits::changeCategoryOrder, edits::changeCategoryTiles, edits.resetFrequentExcluded,
                edits::newCategory, ::holdRecentApp, edits.resetRecentExcluded, edits::addCategoryToHome,
                ::placeRecentApp
            )
        ),
        categoryAdapter
    ).also { it.onScreenChanged = { host.listChanged() } }
    var style = false
    private var screenTab: Any? = null // The tab a folder's screen was opened on

    // Fork: the Categories list, from the same folders and apps as the grid.
    fun submitCategories(
        prefs: LauncherPrefs,
        tab: Any?,
        folders: List<AppDrawerAdapter.FolderEntry>,
        apps: List<LaunchableApp>
    ) {
        if (!style || tab != null) return
        val data = categoriesData(prefs, folders.map { it.group to it.members }, apps, SurfaceId.DRAWER)
        data.gone = emptied(data.settings.options)
        FullFolder.tone = OpenTone.of(prefs.categoriesLight)
        list.submit(data, showRecent = prefs.categoriesShowRecent)
        placeFrequentFirst(prefs, data)
    }

    // Fork: the cells of the menu's categories that are left with no app, and so have no tile.
    private fun emptied(options: Map<String, CategoryOptions>): List<Placed> =
        viewModel.drawerFoldersFor(null).filterNot(viewModel::drawerFolderHasContent).mapNotNull { folder ->
            val own = options[folder.id] ?: return@mapNotNull null
            val col = own.col ?: return@mapNotNull null
            val row = own.row ?: return@mapNotNull null
            val size = CellFlow.footprint(own.size)
            Placed(folder.id, col, row, size.w, size.h)
        }

    // Fork: the categories and the tiles' look, from the folders (with the apps they hold) and the apps outside them.
    // [surface] is the style the tiles take their colours from: the drawer's, or the home screen's.
    private fun categoriesData(
        prefs: LauncherPrefs,
        folders: List<Pair<DrawerGroup, List<LaunchableApp>>>,
        apps: List<LaunchableApp>,
        surface: SurfaceId
    ): CategoriesData {
        val stored = CategoryOptionsStore.decode(prefs.categoriesOptions)
        val frequentTile = frequentTile(prefs, stored) // Fork
        val options = if (frequentTile == null) {
            stored
        } else {
            stored + (FrequentTile.ID to FrequentTile.optionsOf(stored[FrequentTile.ID]))
        }
        val usage = AppUsage(viewModel.launchCounts(), emptyList(), viewModel::hiddenKey)
        val orderings = Orderings<LaunchableApp>(
            alphabetical = { DrawerOrder.sorted(it, DrawerSort.ALPHA, usage) },
            byUse = { DrawerOrder.sorted(it, DrawerSort.MOST_USED, usage) },
            keyOf = viewModel::hiddenKey
        )
        val withFrequent = listOfNotNull(frequentTile?.let { it.group to it.apps }) + folders
        val (hiddenFolders, shownFolders) = withFrequent.partition { options[it.first.id]?.hidden == true }
        val recent = host.appsForTab(null).filterNot { viewModel.hiddenKey(it) in prefs.recentExcluded }
        return CategoriesData(
            unplaced = WhereToPut.unplaced(viewModel, recent),
            categories = shownFolders.map { (group, folderApps) ->
                val own = options[group.id] ?: CategoryOptions()
                val note = frequentTile?.note?.takeIf { FrequentTile.isFrequent(group.id) }
                val ordered = CategoryOrder.apply(folderApps, own.sort, group.members.toList(), orderings, own.big)
                CategoryEntry(group, ordered, note)
            },
            settings = CategorySettings(
                options,
                hiddenFolders.map { HiddenCategory(it.first.id, it.first.name) },
                prefs.categoriesRecentCount,
                prefs.recentExcluded.size
            ),
            loose = apps,
            recent = recent,
            look = TileLook(
                textColor = Styles.resolve(context, prefs).of(surface).text,
                // The home screen's page has no background of its own: the wallpaper is all behind the tiles.
                backdrop = StyleConfig.decode(prefs.styleConfig)
                    .styleFor(surface).alpha ?: if (surface == SurfaceId.HOME) 0f else prefs.drawerBgOpacity,
                showIcons = prefs.categoriesShowIcons,
                plate = !prefs.tilesNoPlate, // Fork
                launchFromIcons = prefs.categoriesLaunchLarge,
                menuSurface = Styles.resolve(context, prefs).of(SurfaceId.POPUP).surface,
                menuText = Styles.resolve(context, prefs).of(SurfaceId.POPUP).text,
                accent = ThemeEngine.accentColor(context, prefs.accentColor),
                onWallpaper = surface == SurfaceId.HOME,
                actionIcons = prefs.popupActionIcons
            )
        )
    }

    // Fork: the Frequent category as a tile: a group of its own with the apps of the top, and what the tile says
    // while it has none. Null while the category is off.
    private class FrequentEntry(val group: DrawerGroup, val apps: List<LaunchableApp>, val note: String?)

    private val frequent = FrequentTop(context, viewModel.viewModelScope) {
        host.resubmit()
    }
    private var frequentPlacing = false

    private fun frequentTile(prefs: LauncherPrefs, stored: Map<String, CategoryOptions>): FrequentEntry? {
        if (!prefs.frequentEnabled) return null
        frequent.load()
        val byKey = viewModel.visibleApps().associateBy(viewModel::hiddenKey)
        val keys = frequent.shown(
            FrequentTile.capacity(FrequentTile.optionsOf(stored[FrequentTile.ID])), byKey.keys, prefs.frequentExcluded
        )
        val apps = keys.mapNotNull(byKey::get)
        val group = DrawerGroup(
            name = context.getString(R.string.fork_frequent_name),
            members = apps.mapTo(mutableSetOf()) { viewModel.hiddenKey(it) },
            id = FrequentTile.ID
        )
        val status = if (frequent.collecting) R.string.fork_frequent_collecting else R.string.fork_frequent_empty
        return FrequentEntry(group, apps, context.getString(status).takeIf { apps.isEmpty() })
    }

    // Fork: the drawer is opening: what the last opening worked out is shown, and a new top is worked out.
    fun openFrequent(prefs: LauncherPrefs) {
        if (!prefs.frequentEnabled) return
        frequent.load()
        val stored = CategoryOptionsStore.decode(prefs.categoriesOptions)
        val places = FrequentTile.capacity(FrequentTile.optionsOf(stored[FrequentTile.ID]))
        val eligible = viewModel.visibleApps().mapTo(HashSet(), viewModel::hiddenKey)
        val installed = viewModel.state.value.apps.mapTo(HashSet(), viewModel::hiddenKey)
        frequent.opened(places, installed, eligible, prefs.frequentExcluded)
    }

    // Fork: the first time the category is on, its tile goes to the top as the largest size, and the others make
    // way. Once its options are stored this is over for good; turning the category off and on again leaves the
    // tile where the user put it.
    private fun placeFrequentFirst(prefs: LauncherPrefs, data: CategoriesData) {
        val stored = CategoryOptionsStore.decode(prefs.categoriesOptions)
        if (!prefs.frequentEnabled || FrequentTile.ID in stored) {
            frequentPlacing = false
            return
        }
        if (frequentPlacing) return
        frequentPlacing = true
        val others = data.categories.filterNot { FrequentTile.isFrequent(it.group.id) }.map {
            val own = stored[it.group.id] ?: CategoryOptions()
            Entry(it.group.id, own.size, own.col, own.row)
        }
        val changes = FrequentTile.firstPlacement(others)
        edits.changeCategoryTiles(changes)
        edits.changeCategoryOrder(FrequentTile.orderAfter(changes))
    }

    // Fork: an app of the newest-installs row held: its menu is the drawer's, with "Do not show here" in it.
    private var recentHeld = false

    private fun holdRecentApp(view: View, app: LaunchableApp) {
        recentHeld = true
        try {
            onAppLongPress(view, app)
        } finally {
            recentHeld = false
        }
    }

    fun isRecentRowHold(): Boolean = recentHeld

    // Fork: the "+" on a newest install: where it goes (fork/categories/WhereToPut).
    private fun placeRecentApp(view: View, app: LaunchableApp) =
        WhereToPut.show(view.context, viewModel, app)

    // Fork: the category whose screen is open, in the drawer or on the home screen's categories page; null if none.
    fun openCategoryId(): String? = list.openId ?: homeCategories.firstNotNullOfOrNull { it.openId }

    // Fork: the screen of the Frequent category is open (the app menu then offers to take an app off it).
    fun isFrequentScreenOpen(): Boolean =
        list.openId == FrequentTile.ID || homeCategories.any { it.openId == FrequentTile.ID }

    // Fork: the categories page of the home screen. The pager has a copy of the page in up to three places, so each
    // copy has a controller of its own, fed while its view is on a window with the folders and apps of the All
    // list, as the Categories drawer is. Tapped, a tile opens the category on a screen of its own over the page.
    val homeCategories = mutableListOf<CategoriesController>()

    fun newHomeCategories(
        context: Context,
        bottomClearance: () -> Int,
        onScreenChanged: (Boolean) -> Unit
    ): View {
        lateinit var controller: CategoriesController
        // The tiles fade out at the page's ends rather than stop on a hard line.
        val page = SoftEdgeFrame(context, { !controller.isScreenOpen }) { controller.isScrolledDown }
        val cells = host.newCellAdapter { view, app -> controller.onScreenAppClick({ onAppClick(view, app) }, app) }
        controller = ForkHooks.categories(
            page, viewModel.appCatalog(), decorateIcon,
            CategoriesActions(
                onAppClick, onAppLongPress,
                { _, group, apps -> showCategoryScreen(group, apps, standalone = false, controller, cells) },
                { view, group, apps -> if (group.id != OTHER_APPS_ID) onFolderLongPress(view, group, apps) },
                CategoryEdits(
                    edits::placeCategoryLarge, edits::changeCategoryOptions, edits::addAppsToCategory,
                    edits::changeCategoryOrder, edits::changeCategoryTiles, edits.resetFrequentExcluded,
                    edits::newCategory, ::holdRecentApp, edits.resetRecentExcluded, edits::addCategoryToHome,
                    ::placeRecentApp // Fork
                )
            ),
            cells
        )
        controller.bottomClearance = bottomClearance
        controller.onScreenChanged = { onScreenChanged(controller.isScreenOpen) }
        controller.setVisible(true)
        page.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) {
                homeCategories.add(controller)
                submitHomeCategories(viewModel.state.value.prefs)
            }

            override fun onViewDetachedFromWindow(view: View) {
                homeCategories.remove(controller)
                // The pager turns again once the page that held a screen is gone.
                controller.closeScreen(animate = false)
            }
        })
        return page
    }

    fun submitHomeCategories(prefs: LauncherPrefs) {
        if (homeCategories.isEmpty() || !prefs.categoriesHomePage) return
        val entries = viewModel.drawerFoldersFor(null)
            .filter { viewModel.drawerFolderHasContent(it) }
            .map { it to viewModel.drawerFolderApps(it) }
        val inFolders = viewModel.drawerFolderGroups()
            .filter { viewModel.leavesMainList(it) }
            .flatMapTo(mutableSetOf()) { it.members } - host.peekedHiddenKeys()
        val apps = host.appsForTab(null).filterNot { viewModel.hiddenKey(it) in inFolders }
        // The apps no folder took are one tile at the end, when there are some.
        val other = DrawerGroup(
            name = context.getString(R.string.fork_other_apps),
            members = apps.mapTo(mutableSetOf()) { viewModel.hiddenKey(it) },
            id = OTHER_APPS_ID
        )
        val tiles = entries + listOfNotNull((other to apps).takeIf { apps.isNotEmpty() })
        val data = categoriesData(prefs, tiles, emptyList(), SurfaceId.HOME)
        homeCategories.forEach { it.submit(data, prefs.categoriesShowRecent) }
        placeFrequentFirst(prefs, data)
    }

    // Fork: Back on the home screen's categories page: a category's screen closes, or the arranging stops.
    fun homeCategoriesBack(): Boolean = homeCategories.any { it.back() }

    // Fork: the pager left the categories page: a category's screen on it goes, with no animation.
    fun closeHomeScreens() = homeCategories.forEach { it.closeScreen(animate = false) }

    // Fork: an app tapped on a category's screen launches, unless its large icons are being chosen.
    private fun onCategoryAppClick(view: View, app: LaunchableApp) {
        list.onScreenAppClick({ onAppClick(view, app) }, app)
    }

    // Fork: a category's own screen, set up as the drawer's grid is.
    @Suppress("UNUSED_PARAMETER")
    private fun openCategoryScreen(view: View, group: DrawerGroup, apps: List<LaunchableApp>) =
        showCategoryScreen(group, apps, standalone = false)

    // Fork: a search or another tab takes a folder's screen off the drawer; true while one is still over the list.
    // The tab the folder was tapped on is not "another": any tab used to count, so a folder in a tab never opened.
    fun screenOverList(): Boolean {
        val searched = host.searchingExternally || !host.searchEmpty
        val leftItsTab = !host.sameTab(screenTab, host.selectedTab)
        if (!style && (searched || leftItsTab)) list.closeScreen(animate = false)
        return list.isScreenOpen
    }

    // Fork: a folder of the drawer tapped in another style opens on the screen, when its setting is on.
    fun onFolderTap(view: View, group: DrawerGroup, apps: List<LaunchableApp>) {
        if (viewModel.state.value.prefs.folderScreen && !style) {
            showCategoryScreen(group, apps, standalone = true)
        } else {
            onFolderClick(view, group, apps)
        }
    }

    // Fork: the Frequent category's screen, asked for by its tile on the home screen.
    fun showFrequentScreen() {
        val prefs = viewModel.state.value.prefs
        val stored = CategoryOptionsStore.decode(prefs.categoriesOptions)
        val entry = frequentTile(prefs, stored) ?: return
        showCategoryScreen(entry.group, entry.apps, standalone = !style)
    }

    private fun showCategoryScreen(
        group: DrawerGroup,
        apps: List<LaunchableApp>,
        standalone: Boolean,
        controller: CategoriesController = list,
        cells: AppDrawerAdapter = categoryAdapter
    ) {
        val prefs = viewModel.state.value.prefs
        val recycler = host.recycler
        cells.displayMode = host.adapter.displayMode
        val look = categoryLook(prefs, apps.size, cells, recycler)
        if (controller === list) screenTab = host.selectedTab // Fork
        controller.openScreen(group, apps, look, standalone)
    }

    // Fork: how an open category's apps stand. "Like the menu" copies the drawer's grid as it always did; the others
    // take the columns the setting gives (CategoryColumnsLayout), so the icons fill them, and a category with fewer
    // apps than columns keeps the column's width and has its block centred.
    private fun categoryLook(
        prefs: LauncherPrefs,
        appCount: Int,
        cells: AppDrawerAdapter,
        recycler: RecyclerView
    ): ScreenLook {
        val menuColumns = host.columnCount(prefs)
        val display = host.lastDisplay
        if (prefs.categoriesColumns == CategoryColumns.MENU || display == null) {
            cells.tileWidthPx = host.adapter.tileWidthPx
            cells.tileHeightPx = host.adapter.tileHeightPx
            cells.tileContentPx = host.adapter.tileContentPx
            cells.tileCompactPx = host.adapter.tileCompactPx
            display?.let { cells.setDisplay(it.first, it.second, it.third) }
            return ScreenLook(
                menuColumns, recycler.paddingLeft, recycler.paddingTop, recycler.paddingRight, recycler.paddingBottom,
                prefs.categoriesColumns
            ) { count -> categoryLook(viewModel.state.value.prefs, count, cells, recycler) }
        }
        val width = (recycler.width.takeIf { it > 0 } ?: context.resources.displayMetrics.widthPixels) -
            recycler.paddingLeft - recycler.paddingRight
        val density = context.resources.displayMetrics.density
        val layout = CategoryColumnsLayout.compute(
            prefs.categoriesColumns, appCount, menuColumns, display.first, width, density
        )
        // The rows are the tiles' own height here, not the drawer's share of its height.
        cells.tileWidthPx = layout.columnPx
        cells.tileHeightPx = 0
        cells.tileContentPx = host.adapter.tileContentPx
        cells.tileCompactPx = host.adapter.tileCompactPx
        cells.setDisplay(layout.iconScale, display.second, display.third)
        return ScreenLook(
            layout.shown, recycler.paddingLeft + layout.sidePx, recycler.paddingTop,
            recycler.paddingRight + layout.sidePx, recycler.paddingBottom, prefs.categoriesColumns
        ) { count -> categoryLook(viewModel.state.value.prefs, count, cells, recycler) }
    }

    // Fork: the Categories list covers the grid on the All tab, unsearched.
    fun shown(): Boolean = style && host.selectedTab == null &&
        !host.searchingExternally && host.searchEmpty
}
