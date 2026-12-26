package com.supernova.launcher.fork.dock

import android.content.Context
import android.widget.Toast
import com.supernova.launcher.R
import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.SupernovaPopupMenu

// "Add to dock" in an app's menu: into the first free place, so that no drag from the menu to the home screen is
// needed for it.
object DockAdd {

    // The first rank free among [places], or null with the dock full.
    fun freeRank(taken: Set<Int>, places: Int): Int? = (0 until places).firstOrNull { it !in taken }

    // The menu's row, where there is a dock; [done] closes what the menu was opened from.
    fun addRow(
        context: Context,
        menu: SupernovaPopupMenu,
        viewModel: LauncherViewModel,
        app: LaunchableApp,
        done: () -> Unit
    ) {
        if (!viewModel.state.value.prefs.dockEnabled) return
        menu.addRow(context.getString(R.string.fork_add_to_dock), R.drawable.ic_menu_add) {
            add(context, viewModel, app)
            done()
        }
    }

    private fun add(context: Context, viewModel: LauncherViewModel, app: LaunchableApp) {
        val state = viewModel.state.value
        val prefs = state.prefs
        val taken = state.model.items.filter { it.container == ContainerType.DOCK }.map { it.rank }.toSet()
        val rank = freeRank(taken, prefs.dockCount * prefs.dockPages)
        if (rank == null) {
            Toast.makeText(context, R.string.fork_dock_full, Toast.LENGTH_SHORT).show()
        } else {
            viewModel.addAppToDock(app, rank, rank / prefs.dockCount)
        }
    }
}
