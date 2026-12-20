package com.supernova.launcher.fork.home

import android.content.Context
import android.widget.Toast
import com.supernova.launcher.R
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.SystemApps
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.MenuPlace
import com.supernova.launcher.ui.SupernovaPopupMenu

// "Uninstall from the system" in a home app's long-press menu, beside Remove: Remove takes only the icon off the
// home screen, this asks Android to uninstall the app itself. A system app gets the row greyed, and a tap says why,
// as the drawer's Uninstall row does. LauncherActivity.showWorkspaceItemMenu adds it in one call (marked Fork).
object HomeUninstall {

    fun addRow(context: Context, menu: SupernovaPopupMenu, viewModel: LauncherViewModel, item: LauncherItem) {
        // A shortcut's package is the app that published it; uninstalling that from a shortcut would surprise.
        if (item.itemType != ItemType.APP) return
        // A launcher action or a picked activity has no package to uninstall.
        val pkg = item.packageName ?: return
        val catalog = viewModel.appCatalog()
        val system = SystemApps.isSystem(context, pkg, catalog.userForSerial(item.userSerial)) == true
        menu.addRow(
            context.getString(R.string.fork_uninstall_from_system), R.drawable.ic_menu_uninstall,
            MenuPlace.REMOVE, dimmed = system
        ) {
            if (system) {
                Toast.makeText(context, R.string.uninstall_system_app, Toast.LENGTH_SHORT).show()
            } else {
                context.startActivity(catalog.uninstallIntent(pkg, item.userSerial))
            }
        }
    }
}
