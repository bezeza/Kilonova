package com.supernova.launcher.fork.categories

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.SupernovaPopupMenu

// The row the menu of an app gets when it was held on the row of the newest installs: take it off that row.
// LauncherActivity.showDrawerItemMenu hands the menu over in one call (marked Fork there).
object RecentMenu {

    fun addRows(
        context: Context,
        menu: SupernovaPopupMenu,
        viewModel: LauncherViewModel,
        app: LaunchableApp,
        onRecentRow: Boolean
    ) {
        if (!onRecentRow) return
        menu.addRow(context.getString(R.string.fork_recent_exclude), R.drawable.ic_menu_hide) {
            val excluded = viewModel.state.value.prefs.recentExcluded
            viewModel.set(Pref.recentExcluded, excluded + viewModel.hiddenKey(app))
        }
    }
}
