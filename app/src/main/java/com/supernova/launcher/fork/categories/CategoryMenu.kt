package com.supernova.launcher.fork.categories

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R

// The id of the tile of the apps no folder took, on the home screen's page of categories.
internal const val OTHER_APPS_ID = "fork:other-apps"

// The columns of an open category, as its screen reads and sets them: one setting for all categories.
class ColumnsSetting(val current: () -> CategoryColumns, val set: (CategoryColumns) -> Unit)

// What the menu of a category's screen does; a null one has no row.
internal class CategoryMenuActions(val onPickLarge: (() -> Unit)?, val onSettings: (() -> Unit)?)

// The "⋮" on a category's screen: what can be changed about it, without a trip to the launcher's settings.
internal object CategoryMenu {

    fun show(context: Context, name: String, columns: ColumnsSetting, actions: CategoryMenuActions) {
        val now = context.getString(columns.current().label)
        val rows = listOfNotNull(
            context.getString(R.string.fork_columns_all_now, now) to { pickColumns(context, columns) },
            actions.onPickLarge?.let { context.getString(R.string.fork_pick_large) to it },
            actions.onSettings?.let { context.getString(R.string.fork_category_settings) to it }
        )
        MaterialAlertDialogBuilder(context)
            .setTitle(name)
            .setItems(rows.map { it.first }.toTypedArray()) { _, which -> rows[which].second() }
            .show()
    }

    private fun pickColumns(context: Context, columns: ColumnsSetting) {
        val values = CategoryColumns.entries
        val labels = values.map { context.getString(it.label) }.toTypedArray()
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.fork_columns_all)
            .setSingleChoiceItems(labels, values.indexOf(columns.current())) { dialog, which ->
                columns.set(values[which])
                dialog.dismiss()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
