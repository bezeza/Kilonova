package com.supernova.launcher.fork.categories

import android.content.Context
import android.widget.Toast
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.Pref
import com.supernova.launcher.fork.frequent.FrequentTile
import com.supernova.launcher.ui.DesktopLock
import com.supernova.launcher.ui.GroupChecklist
import com.supernova.launcher.ui.ItemIcons
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.groups.NewGroupSheet

// The edits the Categories drawer and the home screen's categories page make to the stored categories: a tile's
// options, its place and size, the order, a new category, a category's tile on the home screen. They need the
// view model and a context and nothing of the drawer, so they live here and not in DrawerController, whose file
// is the original author's (moved out of it, unchanged, to keep the merges from his releases small).
internal class DrawerCategoryEdits(private val context: Context, private val viewModel: LauncherViewModel) {

    // The apps chosen as large icons become the folder's first apps, in the order chosen.
    fun placeCategoryLarge(group: DrawerGroup, picked: List<LaunchableApp>) {
        if (group.id == OTHER_APPS_ID || FrequentTile.isFrequent(group.id)) return
        picked.asReversed().forEach { viewModel.moveAppInFolder(group.id, it, LauncherViewModel.InFolderMove.START) }
        // The choice is a manual order: a sort of its own would undo it.
        changeCategoryOptions(group.id) { it.copy(sort = CategorySort.MANUAL) }
    }

    // The tiles dragged to a new order: the folders' own, the ones without a tile keeping their places.
    fun changeCategoryOrder(shown: List<String>) {
        val all = viewModel.drawerFolderGroups().map { it.id }
        viewModel.setGroupOrder(DrawerGroupType.FOLDER, CategoryReorder.merged(all, shown))
    }

    // Tiles put in cells (and some given another size) in one write, as moving a tile moves others.
    fun changeCategoryTiles(changes: Map<String, TileChange>) {
        val raw = viewModel.state.value.prefs.categoriesOptions
        val existing = viewModel.drawerGroups().map { it.id }
        viewModel.set(Pref.categoriesOptions, CategoryOptionsStore.updateTiles(raw, changes, existing))
    }

    // One category's own options, stored by its folder id; the categories that are gone are dropped.
    fun changeCategoryOptions(id: String, change: (CategoryOptions) -> CategoryOptions) {
        val raw = viewModel.state.value.prefs.categoriesOptions
        val existing = viewModel.drawerGroups().map { it.id }
        val updated = CategoryOptionsStore.update(raw, id, existing, change)
        viewModel.set(Pref.categoriesOptions, updated)
    }

    // The "+" on the screen: the folder's apps to pick, as in the folder's menu.
    fun addAppsToCategory(group: DrawerGroup) {
        if (group.id == OTHER_APPS_ID || FrequentTile.isFrequent(group.id)) return
        GroupChecklist(context, viewModel, ItemIcons(context, viewModel)).show(group, viewModel.visibleApps())
    }

    // The category's tile on the home screen.
    fun addCategoryToHome(group: DrawerGroup) {
        if (DesktopLock.refused(context, viewModel)) return
        val message = if (viewModel.addCategoryTile(group)) R.string.fork_home_tile_added else R.string.no_room_on_page
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    // "New category" in a tile's menu. The folder is made when its name is given and goes again when the
    // checklist closes with nothing ticked, so a category with no apps is never left behind.
    fun newCategory(spot: Pair<Int, Int>?) {
        // One of the standard categories, filled at once, or one of the user's own.
        viewModel.readyCategories { offers ->
            if (offers.isEmpty()) {
                ownCategory(spot)
            } else {
                ReadyCategories.choose(context, offers, { ownCategory(spot) }) { offer ->
                    viewModel.createReadyCategory(offer) { id -> placeNewCategory(id, spot) }
                }
            }
        }
    }

    private fun placeNewCategory(id: String, spot: Pair<Int, Int>?) {
        if (spot != null) changeCategoryTiles(mapOf(id to TileChange(null, spot.first, spot.second)))
    }

    private fun ownCategory(spot: Pair<Int, Int>?) {
        NewGroupSheet.show(context, viewModel, DrawerGroupType.FOLDER) { created ->
            GroupChecklist(context, viewModel, ItemIcons(context, viewModel))
                .show(created, viewModel.visibleApps()) { saved ->
                    if (!saved) {
                        viewModel.removeGroup(created)
                    } else {
                        placeNewCategory(created.id, spot)
                    }
                }
        }
    }

    // The columns setting, for the "⋮" of a category's screen.
    fun categoryColumns() = ColumnsSetting(
        { viewModel.state.value.prefs.categoriesColumns },
        { viewModel.set(Pref.categoriesColumns, it) }
    )

    // The apps taken off the Frequent tile come back.
    val resetFrequentExcluded: () -> Unit = { viewModel.set(Pref.frequentExcluded, emptySet()) }

    // The apps taken off the newest-installs row come back.
    val resetRecentExcluded: () -> Unit = { viewModel.set(Pref.recentExcluded, emptySet()) }
}
