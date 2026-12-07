package com.supernova.launcher.fork.drawer

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.SettingItem
import com.supernova.launcher.ui.settings.SettingsSection

// The App drawer page's fork row, put after the sort buttons switch.
object DrawerHeightRows {

    fun addTo(section: SettingsSection, context: Context, viewModel: LauncherViewModel): SettingsSection {
        val at = section.items.indexOfFirst { it is SettingItem.Toggle && it.title == R.string.drawer_sort_buttons }
        if (at < 0) return section
        val items = section.items.toMutableList()
        items.add(at + 1, row(context, viewModel))
        return SettingsSection(section.title, items)
    }

    private fun row(context: Context, viewModel: LauncherViewModel): SettingItem {
        fun nameOf(percent: Int): String = context.getString(
            when (percent) {
                DrawerHeightFit.FULL -> R.string.fork_drawer_height_full
                DrawerHeightFit.THREE_QUARTERS -> R.string.fork_drawer_height_three_quarters
                else -> R.string.fork_drawer_height_half
            }
        )
        return SettingItem.Row(
            R.string.fork_drawer_height,
            subtitle = { nameOf(it.drawerHeight) },
            onClick = {
                val choices = DrawerHeightFit.CHOICES
                MaterialAlertDialogBuilder(context)
                    .setTitle(R.string.fork_drawer_height)
                    .setSingleChoiceItems(
                        choices.map { nameOf(it) }.toTypedArray(),
                        choices.indexOf(viewModel.state.value.prefs.drawerHeight)
                    ) { dialog, which ->
                        dialog.dismiss()
                        viewModel.set(Pref.drawerHeight, choices[which])
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            }
        )
    }
}
