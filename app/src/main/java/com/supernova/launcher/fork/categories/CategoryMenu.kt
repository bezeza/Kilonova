package com.supernova.launcher.fork.categories

import android.view.View
import com.supernova.launcher.R

// The id of the tile of the apps no folder took, on the home screen's page of categories.
internal const val OTHER_APPS_ID = "fork:other-apps"

// What the menu of a category's screen does; a null one has no row.
internal class CategoryMenuActions(
    val onPickLarge: (() -> Unit)?,
    val onSettings: (() -> Unit)?,
    val onColour: (() -> Unit)? = null
)

// The "⋮" on a category's screen: what can be changed about this category, in the look of a tile's own menu, under
// the button. The columns of every category are one setting, in the launcher's settings, so they are not here.
internal object CategoryMenu {

    // The menu shown, or null when there is nothing to put in it.
    fun show(anchor: View, look: TileLook, actions: CategoryMenuActions): TileMenu? {
        val context = anchor.context
        val rows = listOf(
            Triple(actions.onPickLarge, R.string.fork_pick_large, R.drawable.ic_menu_select_apps),
            Triple(actions.onColour, R.string.fork_tile_colour, R.drawable.ic_style_theme),
            Triple(actions.onSettings, R.string.fork_category_settings, R.drawable.ic_menu_edit)
        ).mapNotNull { (action, label, icon) -> action?.let { MenuRow(context.getString(label), icon, onClick = it) } }
        if (rows.isEmpty()) return null
        val at = IntArray(2)
        anchor.getLocationOnScreen(at)
        val menu = TileMenu(context, look)
        // No finger holds it, so it takes the touches: one outside it, or Back, closes it.
        menu.modal = true
        menu.show(
            anchor, at[0] + anchor.width.toFloat(), at[1] + anchor.height.toFloat(), CategorySize.NORMAL, emptyList(),
            LayoutRow.NONE, rows.map { row -> MenuRow(row.label, row.icon) { menu.dismiss(); row.onClick() } }, null
        ) {}
        return menu
    }
}
