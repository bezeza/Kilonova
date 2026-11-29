package com.supernova.launcher.fork.categories

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerGroup

// "Add to category…" in an app's menu: the folders with a tick where the app is already, a tick to put it in
// and an untick to take it out. Nothing changes until OK.
object CategoryPicker {

    fun show(context: Context, folders: List<DrawerGroup>, key: String, onDone: (Set<String>) -> Unit) {
        val ticked = BooleanArray(folders.size) { key in folders[it].members }
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.fork_add_to_category)
            .setMultiChoiceItems(folders.map { it.name }.toTypedArray(), ticked) { _, which, checked ->
                ticked[which] = checked
            }
            .setPositiveButton(android.R.string.ok) { _, _ ->
                onDone(folders.filterIndexed { index, _ -> ticked[index] }.mapTo(mutableSetOf()) { it.id })
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
