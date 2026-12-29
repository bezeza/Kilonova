package com.supernova.launcher.fork.categories

import com.supernova.launcher.fork.menus.setRows
import com.supernova.launcher.fork.menus.DialogRow
import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.SmartCategory

// A category of the standard list that could be made now: its name and the apps (their keys) that would be in it.
class ReadyCategory(val category: SmartCategory, val name: String, val members: Set<String>)

// How an app is told apart and sorted, and what a category is called.
internal class CategorySorting<T>(
    val categoryOf: (T) -> SmartCategory?,
    val keyOf: (T) -> String,
    val nameOf: (SmartCategory) -> String
)

// The standard categories "New category" offers beside one of the user's own name. The sorting of apps into them is
// the one Smart Folders use. Plain, so it is testable without a device.
internal object ReadyCategories {

    // Those with an app to hold and no group of the same name yet, in the list's order. An app [claimed] by a folder
    // of the user stays there and is not taken.
    fun <T> offers(
        apps: List<T>,
        claimed: Set<String>,
        taken: Set<String>,
        sorting: CategorySorting<T>
    ): List<ReadyCategory> {
        val sorted = apps.filterNot { sorting.keyOf(it) in claimed }.groupBy(sorting.categoryOf)
        val names = taken.mapTo(HashSet()) { it.lowercase() }
        return SmartCategory.entries.mapNotNull { category ->
            val name = sorting.nameOf(category)
            sorted[category]?.takeIf { name.lowercase() !in names }
                ?.let { ReadyCategory(category, name, it.mapTo(LinkedHashSet(), sorting.keyOf)) }
        }
    }

    // "Own name…" first, then each offer with how many apps it would take.
    fun choose(context: Context, offers: List<ReadyCategory>, onOwn: () -> Unit, onReady: (ReadyCategory) -> Unit) {
        val own = context.getString(R.string.fork_ready_own)
        val rows = offers.map { context.getString(R.string.fork_ready_row, it.name, it.members.size) }
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.fork_new_category)
            .setRows(
                listOf(DialogRow(own, R.drawable.ic_menu_edit)) +
                    rows.map { DialogRow(it, R.drawable.ic_fork_cat_apps) }
            ) { which ->
                if (which == 0) onOwn() else onReady(offers[which - 1])
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
