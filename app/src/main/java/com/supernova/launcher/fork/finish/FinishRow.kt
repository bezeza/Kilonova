package com.supernova.launcher.fork.finish

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.fork.ForkExtras
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.SettingItem

// The Style tab's row over the surfaces: what every one of them looks to be made of.
internal object FinishRow {
    fun of(context: Context, viewModel: LauncherViewModel): SettingItem = SettingItem.Row(
        R.string.fork_finish,
        subtitle = { context.getString(Finish.of(it).label) },
        onClick = {
            val names = Finish.entries.map { context.getString(it.label) }.toTypedArray()
            MaterialAlertDialogBuilder(context)
                .setTitle(R.string.fork_finish)
                .setSingleChoiceItems(names, Finish.of(viewModel.state.value.prefs).ordinal) { dialog, which ->
                    dialog.dismiss()
                    val extras = ForkExtras.of(viewModel.state.value.prefs)
                    viewModel.set(Pref.forkExtras, extras.copy(finish = which).encode())
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        },
        look = SettingItem.RowLook(R.drawable.ic_fork_finish)
    )

    // Under it: how bright the finishes are, the surfaces' and those picked for a tile or a tab alike.
    fun shine(context: Context, viewModel: LauncherViewModel): SettingItem = SettingItem.Row(
        R.string.fork_shine,
        subtitle = { context.getString(Shine.of(it).label) },
        onClick = {
            val names = Shine.entries.map { context.getString(it.label) }.toTypedArray()
            MaterialAlertDialogBuilder(context)
                .setTitle(R.string.fork_shine)
                .setSingleChoiceItems(names, Shine.of(viewModel.state.value.prefs).ordinal) { dialog, which ->
                    dialog.dismiss()
                    val extras = ForkExtras.of(viewModel.state.value.prefs)
                    viewModel.set(Pref.forkExtras, extras.copy(shine = which).encode())
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        },
        look = SettingItem.RowLook(R.drawable.ic_fork_finish)
    )
}
