package com.supernova.launcher.fork.categories

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.ui.GroupChecklist
import com.supernova.launcher.ui.ItemIcons
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.TappedPlacement
import com.supernova.launcher.ui.settings.groups.NewGroupSheet

// The "+" on an app of the newest-installs row: it is on an app that is nowhere yet (in no category, not on the home
// screen or the dock), and asks where it goes: the home screen, categories, a new category.
internal object WhereToPut {

    // The app asked about: its key in the folders, and what an icon of it names.
    data class App(val key: String, val packageName: String, val className: String, val userSerial: Long)

    // True for an app that is in none of [folders] and has no icon among [items], wherever those sit. One package
    // can hold several apps, so an icon is the app's by its class too (an icon with none is any of the package's).
    fun isNowhere(app: App, folders: List<DrawerGroup>, items: List<LauncherItem>): Boolean =
        folders.none { it.type == DrawerGroupType.FOLDER && app.key in it.members } && items.none { it.isIconOf(app) }

    private fun LauncherItem.isIconOf(app: App): Boolean = itemType == ItemType.APP &&
        packageName == app.packageName && userSerial == app.userSerial &&
        (className == null || className == app.className)

    // The apps of [recent] to mark, by appKey. Nothing of a private space app goes anywhere.
    fun unplaced(viewModel: LauncherViewModel, recent: List<LaunchableApp>): Set<String> {
        val folders = viewModel.drawerFolderGroups()
        val items = viewModel.state.value.model.items
        return recent.filter {
            val app = App(viewModel.hiddenKey(it), it.packageName, it.className, it.userSerial)
            !it.privateSpace && isNowhere(app, folders, items)
        }.mapTo(mutableSetOf(), ::appKey)
    }

    // Ticks for the home screen (while it is not locked) and the categories; nothing changes until OK.
    fun show(context: Context, viewModel: LauncherViewModel, app: LaunchableApp) {
        val folders = viewModel.drawerFolderGroups()
        val homeRows = if (viewModel.state.value.prefs.desktopLocked) 0 else 1
        val rows = List(homeRows) { context.getString(R.string.add_to_home) } + folders.map { it.name }
        val ticked = BooleanArray(rows.size)
        fun apply() {
            val chosen = folders.filterIndexed { index, _ -> ticked[index + homeRows] }.mapTo(mutableSetOf()) { it.id }
            if (chosen.isNotEmpty()) viewModel.setAppFolders(app, chosen)
            if (homeRows == 1 && ticked[0]) toHome(viewModel, app)
        }
        MaterialAlertDialogBuilder(context, R.style.ThemeOverlay_Fork_CapsuleDialog)
            .setTitle(context.getString(R.string.fork_where_title, app.label))
            .setMultiChoiceItems(rows.toTypedArray(), ticked) { _, which, checked -> ticked[which] = checked }
            .setPositiveButton(android.R.string.ok) { _, _ -> apply() }
            .setNeutralButton(R.string.fork_new_category_dialog_button) { _, _ ->
                apply()
                newCategory(context, viewModel, app)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
            .keepButtonsInView()
    }

    private fun toHome(viewModel: LauncherViewModel, app: LaunchableApp) {
        TappedPlacement.place(viewModel, viewModel.state.value.currentPage) { spot ->
            viewModel.addAppToWorkspace(app, spot.page, spot.cellX, spot.cellY)
        }
    }

    // As "New category" of an app's menu does: the name, then its apps with this one ticked already.
    private fun newCategory(context: Context, viewModel: LauncherViewModel, app: LaunchableApp) {
        NewGroupSheet.show(context, viewModel, DrawerGroupType.FOLDER) { created ->
            viewModel.joinNewGroup(app, created.id)
            GroupChecklist(context, viewModel, ItemIcons(context, viewModel))
                .show(created.copy(members = setOf(viewModel.hiddenKey(app))), viewModel.visibleApps())
        }
    }
}
