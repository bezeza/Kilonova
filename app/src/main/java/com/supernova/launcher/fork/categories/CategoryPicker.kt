package com.supernova.launcher.fork.categories

import android.content.Context
import androidx.appcompat.app.AlertDialog
import androidx.core.view.updateLayoutParams
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerGroup

// "Add to category…" in an app's menu: the folders with a tick where the app is already, a tick to put it in
// and an untick to take it out. Nothing changes until OK. "New category" keeps the ticks as they are and goes on to
// make one ([onNew]), for the app to join.
object CategoryPicker {

    fun show(
        context: Context,
        folders: List<DrawerGroup>,
        key: String,
        onNew: () -> Unit,
        onDone: (Set<String>) -> Unit
    ) {
        val ticked = BooleanArray(folders.size) { key in folders[it].members }
        fun chosen() = folders.filterIndexed { index, _ -> ticked[index] }.mapTo(mutableSetOf()) { it.id }
        MaterialAlertDialogBuilder(context, R.style.ThemeOverlay_Fork_CapsuleDialog)
            .setTitle(R.string.fork_add_to_category)
            .setMultiChoiceItems(folders.map { it.name }.toTypedArray(), ticked) { _, which, checked ->
                ticked[which] = checked
            }
            .setPositiveButton(android.R.string.ok) { _, _ -> onDone(chosen()) }
            .setNeutralButton(R.string.fork_new_category_dialog_button) { _, _ ->
                onDone(chosen())
                onNew()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
            .keepButtonsInView()
    }
}

// A long list leaves the bar under it room for one button only, and three stacked (a large font) then scroll:
// the list gives up the height instead.
internal fun AlertDialog.keepButtonsInView() {
    val list = listView ?: return
    list.post {
        val tallest = (list.resources.displayMetrics.heightPixels * LIST_SHARE).toInt()
        if (list.height > tallest) list.updateLayoutParams { height = tallest }
    }
}

private const val LIST_SHARE = 0.5f
