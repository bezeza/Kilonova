package com.supernova.launcher.fork.categories

import android.content.Context
import android.view.View
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.fork.folders.ForkFolders
import com.supernova.launcher.fork.folders.FullFolder
import com.supernova.launcher.fork.frequent.FrequentTile
import com.supernova.launcher.ui.GroupChecklist
import com.supernova.launcher.ui.ItemIcons
import com.supernova.launcher.ui.ItemMoveActions
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.groups.NewGroupSheet

// What the Categories feature does in LauncherActivity, moved out of it (the original author's file) so his
// releases merge there without conflicts. The activity keeps one-line hooks and hands over what these need.
@Suppress("LongParameterList") // What the activity hands over, as it had it.
internal class ActivityCategories(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val itemIcons: ItemIcons,
    private val itemMoves: ItemMoveActions,
    private val launch: (LaunchableApp, View?) -> Unit,
    private val showPopup: (View, DrawerGroup, List<LaunchableApp>) -> Unit,
    private val openFrequent: () -> Unit
) {
    // Ticks, not one choice: an app can sit in several categories.
    fun pickFolderFor(app: LaunchableApp) {
        CategoryPicker.show(
            context, viewModel.drawerFolderGroups(), viewModel.hiddenKey(app),
            onNew = { newCategoryFor(app) }
        ) { viewModel.setAppFolders(app, it) }
    }

    // A category made for this app: the name, then its apps with this one ticked already.
    private fun newCategoryFor(app: LaunchableApp) {
        NewGroupSheet.show(context, viewModel, DrawerGroupType.FOLDER) { created ->
            viewModel.joinNewGroup(app, created.id)
            GroupChecklist(context, viewModel, itemIcons)
                .show(created.copy(members = setOf(viewModel.hiddenKey(app))), viewModel.visibleApps())
        }
    }

    // A category's tile opens its category's card.
    fun openTile(anchor: View, item: LauncherItem) {
        if (FrequentTile.isFrequent(item.categoryId)) return openFrequent()
        homeTileContent(viewModel, item)?.let { (group, apps) -> openFull(anchor, group, apps) }
    }

    // A category opens over the whole screen, its title on top, as the phone's own folders do.
    // Its "+" adds apps to it as the Categories page's does, through the list of apps with ticks.
    private fun openFull(anchor: View, group: DrawerGroup, apps: List<LaunchableApp>) {
        ForkFolders.openingFull()
        FullFolder.blur = viewModel.state.value.prefs.categoriesBlur
        FullFolder.tone = com.supernova.launcher.fork.folders.OpenTone.of(viewModel.state.value.prefs.categoriesLight)
        FullFolder.tint = CategoryOptionsStore.decode(viewModel.state.value.prefs.categoriesOptions)[group.id]?.tint
            ?: TileTint.NONE
        FullFolder.onAdd = { GroupChecklist(context, viewModel, itemIcons).show(group, viewModel.visibleApps()) }
        showPopup(anchor, group, apps)
    }

    // A drawer category's tile (HomeTileView), held and moved like any item; [onHold] is given the tile.
    fun tileView(item: LauncherItem, onHold: (View) -> Unit): View {
        lateinit var tile: View
        val actions = HomeTileActions(
            onApp = { view, app -> launch(app, view) },
            onOpen = { view, group, apps -> openFull(view, group, apps) },
            onFrequent = openFrequent,
            onHold = { onHold(tile) }
        )
        tile = HomeTileView(context, viewModel, item, actions) { icon, app ->
            itemIcons.withBadge(icon, app.packageName, app.className, app.userSerial)
        }
        tile.setTag(R.id.tag_item_id, item.id)
        itemMoves.attach(tile, item.id)
        return tile
    }
}
