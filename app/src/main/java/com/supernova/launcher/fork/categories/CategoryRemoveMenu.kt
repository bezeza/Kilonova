package com.supernova.launcher.fork.categories

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.SupernovaPopupMenu

// "Remove from category" in an app's menu. Without it the only way was to untick the
// app in the category's settings, and Uninstall was the one removing word in sight.
object CategoryRemoveMenu {

    fun addRow(
        context: Context,
        menu: SupernovaPopupMenu,
        viewModel: LauncherViewModel,
        app: LaunchableApp,
        done: () -> Unit
    ) {
        val key = viewModel.hiddenKey(app)
        if (viewModel.drawerFolderGroups().none { key in it.members }) return
        menu.addRow(context.getString(R.string.fork_remove_from_category), R.drawable.ic_menu_move_to_folder) {
            // A move to no category takes the app out of the one it is in.
            viewModel.moveAppToFolder(app, "")
            done()
        }
    }
}
