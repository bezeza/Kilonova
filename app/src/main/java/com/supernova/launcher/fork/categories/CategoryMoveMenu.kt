package com.supernova.launcher.fork.categories

import android.content.Context
import android.widget.Toast
import com.supernova.launcher.R
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.fork.frequent.FrequentTile
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.SupernovaPopupMenu

// The rows that move an app within a category while its screen is open: to the start, up, down, to the end, and
// Reset order once the category was ordered by hand. LauncherActivity.showDrawerItemMenu hands the menu over in
// one call (marked Fork there), as it does for BigIconMenu.
object CategoryMoveMenu {

    // The app, the category it is in and what its screen shows of it.
    private class Target(val id: String, val key: String, val own: CategoryOptions, val bands: CategoryMove.Bands)

    // Null for a screen that is not a category of the user's own, or an app that is not one of its apps.
    private fun target(viewModel: LauncherViewModel, app: LaunchableApp, categoryId: String?): Target? {
        val id = categoryId?.takeIf { it != OTHER_APPS_ID && !FrequentTile.isFrequent(it) }
        val group = viewModel.drawerGroups().firstOrNull { it.id == id }
        val key = viewModel.hiddenKey(app)
        return group?.takeIf { key in it.members }?.let {
            val own = CategoryOptionsStore.decode(viewModel.state.value.prefs.categoriesOptions)[it.id]
                ?: CategoryOptions()
            val shown = categoryAppsInOrder(viewModel, it).map(viewModel::hiddenKey)
            Target(it.id, key, own, CategoryMove.bands(shown, own.big))
        }
    }

    fun addRows(
        context: Context,
        menu: SupernovaPopupMenu,
        viewModel: LauncherViewModel,
        app: LaunchableApp,
        // The category whose screen is open, null while none is.
        categoryId: String?
    ) {
        val target = target(viewModel, app, categoryId) ?: return
        val band = target.bands.of(target.key).orEmpty()
        val canUp = CategoryMove.canGoUp(band, target.key)
        val canDown = CategoryMove.canGoDown(band, target.key)
        val reset = target.own.sort == CategorySort.MANUAL
        if (!canUp && !canDown && !reset) return
        menu.addDivider() // The moving rows stand apart from the rest of the menu.
        val edits = DrawerCategoryEdits(context, viewModel)
        fun row(label: Int, icon: Int, step: CategoryMove.Step) = menu.addRow(context.getString(label), icon) {
            move(context, viewModel, edits, target, step)
        }
        if (canUp) {
            row(R.string.move_to_start, R.drawable.ic_menu_to_front, CategoryMove.Step.START)
            row(R.string.move_up, R.drawable.ic_menu_to_front, CategoryMove.Step.UP)
        }
        if (canDown) {
            row(R.string.move_down, R.drawable.ic_menu_to_back, CategoryMove.Step.DOWN)
            row(R.string.move_to_end, R.drawable.ic_menu_to_back, CategoryMove.Step.END)
        }
        if (reset) {
            menu.addRow(context.getString(R.string.reset_folder_order), R.drawable.ic_menu_edit) {
                edits.changeCategoryOptions(target.id) { it.copy(sort = CategorySort.DRAWER) }
                viewModel.resetFolderOrder(target.id)
                Toast.makeText(context, R.string.folder_order_changed, Toast.LENGTH_SHORT).show()
            }
        }
        menu.addDivider()
    }

    private fun move(
        context: Context,
        viewModel: LauncherViewModel,
        edits: DrawerCategoryEdits,
        target: Target,
        step: CategoryMove.Step
    ) {
        val bands = target.bands
        if (target.key in bands.big) {
            val after = CategoryMove.moved(bands.big, target.key, step) ?: return
            edits.changeCategoryOptions(target.id) { it.copy(big = CategoryMove.storedBig(it.big, after)) }
        } else {
            val after = CategoryMove.moved(bands.small, target.key, step) ?: return
            // The category takes the small apps' order as its own, and is ordered by hand from here on.
            viewModel.setFolderMemberOrder(target.id, after)
            if (target.own.sort != CategorySort.MANUAL) {
                edits.changeCategoryOptions(target.id) { it.copy(sort = CategorySort.MANUAL) }
            }
        }
        Toast.makeText(context, R.string.folder_order_changed, Toast.LENGTH_SHORT).show()
    }
}
