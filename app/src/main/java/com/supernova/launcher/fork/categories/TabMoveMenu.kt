package com.supernova.launcher.fork.categories

import android.content.Context
import android.widget.Toast
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.LauncherViewModel.InFolderMove
import com.supernova.launcher.ui.SupernovaPopupMenu

// The rows that move an app within a drawer tab of its own (Games and the like): to the start, up, down, to the end,
// and Reset order once the tab was ordered by hand. The tab keeps the order as a folder does (members in order,
// manualOrder), so a smart tab turns into the user's own on the first move. The All tab has no such order.
// LauncherActivity.showDrawerItemMenu hands the menu over in one call (marked Fork there).
object TabMoveMenu {

    // [tab] is the drawer tab selected while no search and no category screen is over its list, else null.
    fun addRows(
        context: Context,
        menu: SupernovaPopupMenu,
        viewModel: LauncherViewModel,
        app: LaunchableApp,
        tab: DrawerGroup?
    ) {
        val group = viewModel.drawerGroups().firstOrNull { it.id == tab?.id }
        val key = viewModel.hiddenKey(app)
        val shown = group?.let { viewModel.appsInGroup(it) }.orEmpty().map(viewModel::hiddenKey)
        val at = shown.indexOf(key)
        val alone = shown.size == 1 && group?.manualOrder != true // Nowhere to move to, nothing to reset
        if (group == null || at < 0 || alone) return
        menu.addDivider() // The moving rows stand apart from the rest of the menu.
        fun row(label: Int, icon: Int, move: InFolderMove) = menu.addRow(context.getString(label), icon) {
            viewModel.moveAppInFolder(group.id, app, move)
            Toast.makeText(context, R.string.folder_order_changed, Toast.LENGTH_SHORT).show()
        }
        if (at > 0) {
            row(R.string.move_to_start, R.drawable.ic_menu_to_front, InFolderMove.START)
            row(R.string.move_up, R.drawable.ic_menu_to_front, InFolderMove.UP)
        }
        if (at < shown.lastIndex) {
            row(R.string.move_down, R.drawable.ic_menu_to_back, InFolderMove.DOWN)
            row(R.string.move_to_end, R.drawable.ic_menu_to_back, InFolderMove.END)
        }
        if (group.manualOrder) {
            menu.addRow(context.getString(R.string.reset_folder_order), R.drawable.ic_menu_edit) {
                viewModel.resetFolderOrder(group.id)
                Toast.makeText(context, R.string.folder_order_changed, Toast.LENGTH_SHORT).show()
            }
        }
        menu.addDivider()
    }
}
