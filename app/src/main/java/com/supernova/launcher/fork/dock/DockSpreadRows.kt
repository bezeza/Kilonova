package com.supernova.launcher.fork.dock

import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.SettingItem
import com.supernova.launcher.ui.settings.SettingsSection

// The Dock page's fork switch, put after "Dock labels".
object DockSpreadRows {

    fun addTo(section: SettingsSection, viewModel: LauncherViewModel): SettingsSection {
        val at = section.items.indexOfFirst { it is SettingItem.Toggle && it.title == R.string.dock_labels }
        if (at < 0) return section
        val items = section.items.toMutableList()
        items.add(
            at + 1,
            SettingItem.Toggle(
                R.string.fork_dock_spread,
                get = { it.dockSpread },
                set = { viewModel.set(Pref.dockSpread, it) },
                visibleIf = { it.dockEnabled }
            )
        )
        return SettingsSection(section.title, items)
    }
}
