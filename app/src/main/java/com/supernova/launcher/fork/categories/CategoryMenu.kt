package com.supernova.launcher.fork.categories

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R

// The id of the tile of the apps no folder took, on the home screen's page of categories.
internal const val OTHER_APPS_ID = "fork:other-apps"

// What the menu of a category's screen does; a null one has no row.
internal class CategoryMenuActions(
    val onPickLarge: (() -> Unit)?,
    val onSettings: (() -> Unit)?,
    val onColour: (() -> Unit)? = null
)

// The "⋮" on a category's screen: what can be changed about this category. The columns of every category are one
// setting, in the launcher's settings, so they are not here.
internal object CategoryMenu {

    fun show(context: Context, name: String, actions: CategoryMenuActions) {
        val rows = listOfNotNull(
            actions.onPickLarge?.let { context.getString(R.string.fork_pick_large) to it },
            actions.onColour?.let { context.getString(R.string.fork_tile_colour) to it },
            actions.onSettings?.let { context.getString(R.string.fork_category_settings) to it }
        )
        if (rows.isEmpty()) return
        MaterialAlertDialogBuilder(context)
            .setTitle(name)
            .setItems(rows.map { it.first }.toTypedArray()) { _, which -> rows[which].second() }
            .show()
    }
}
