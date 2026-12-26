package com.supernova.launcher.fork.drawer

import android.content.Context
import android.graphics.drawable.Drawable
import com.supernova.launcher.data.LabelOrder
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DrawerSort
import com.supernova.launcher.ui.ItemIcons
import com.supernova.launcher.ui.LauncherViewModel

// The App menu settings page's picture of the menu starts as the menu does: with the drawer folders among the apps,
// where "Folders first" and the order put them.
object DrawerSample {

    fun of(
        context: Context,
        viewModel: LauncherViewModel,
        prefs: LauncherPrefs,
        sample: List<Pair<LaunchableApp, Drawable>>
    ): List<Pair<String, Drawable>> {
        val apps = sample.map { it.first.label to it.second }
        val icons = ItemIcons(context, viewModel)
        val folders = viewModel.drawerFoldersFor(null).filter(viewModel::drawerFolderHasContent).map {
            it.name to icons.drawerFolderIcon(it, viewModel.drawerFolderApps(it))
        }
        val byName = prefs.drawerSort == DrawerSort.ALPHA || prefs.drawerSort == DrawerSort.ALPHA_REVERSE
        return when {
            folders.isEmpty() -> apps
            prefs.drawerFoldersFirst -> folders + apps
            !byName -> apps + folders
            else -> LabelOrder.sorted(folders + apps, prefs.drawerSort == DrawerSort.ALPHA_REVERSE) { it.first }
        }
    }
}
