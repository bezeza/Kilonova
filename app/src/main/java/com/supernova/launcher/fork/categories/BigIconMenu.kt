package com.supernova.launcher.fork.categories

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.fork.frequent.FrequentTile
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.SupernovaPopupMenu

// The row the menu of an app gets while a category's screen is open: make it one of the tile's large icons, or a
// small one again. LauncherActivity.showDrawerItemMenu hands the menu over in one call (marked Fork there).
object BigIconMenu {

    fun addRows(
        context: Context,
        menu: SupernovaPopupMenu,
        viewModel: LauncherViewModel,
        app: LaunchableApp,
        // The category whose screen is open, null while none is.
        categoryId: String?
    ) {
        val key = viewModel.hiddenKey(app)
        val id = categoryId?.takeIf { canBeBig(viewModel, it, key) } ?: return
        val own = CategoryOptionsStore.decode(viewModel.state.value.prefs.categoriesOptions)[id]
            ?: CategoryOptions()
        val edits = DrawerCategoryEdits(context, viewModel)
        if (key in own.big) {
            menu.addRow(context.getString(R.string.fork_make_small), R.drawable.ic_menu_to_back) {
                edits.changeCategoryOptions(id) { it.withoutBig(key) }
            }
        } else {
            menu.addRow(context.getString(R.string.fork_make_big), R.drawable.ic_menu_to_front) {
                edits.changeCategoryOptions(id) { it.withBig(key) }
            }
        }
    }

    // Only a category of the user's own whose apps the app is one of: "Other apps" and "Frequent" pick their apps.
    private fun canBeBig(viewModel: LauncherViewModel, categoryId: String, key: String): Boolean {
        if (categoryId == OTHER_APPS_ID || FrequentTile.isFrequent(categoryId)) return false
        val group = viewModel.drawerGroups().firstOrNull { it.id == categoryId }
        return group != null && key in group.members
    }
}
