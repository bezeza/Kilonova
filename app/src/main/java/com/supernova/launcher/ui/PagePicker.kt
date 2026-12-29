package com.supernova.launcher.ui

import com.supernova.launcher.fork.menus.setRows
import com.supernova.launcher.fork.menus.DialogRow
import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R

// Jump to page: one row per home page, 0-based. Shared by the action
// picker (gestures, icon swipes) and the home-screen shortcut list.
object PagePicker {

    fun show(context: Context, pageCount: Int, onPage: (index: Int, label: String) -> Unit) {
        val labels = (1..pageCount.coerceAtLeast(1)).map { context.getString(R.string.page_number, it) }
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.action_jump_to_page)
            .setRows(labels.map { DialogRow(it, R.drawable.ic_settings_home) }) { onPage(it, labels[it]) } // Fork
            .setNegativeButton(R.string.cancel, null)
            .showTracked()
    }
}
