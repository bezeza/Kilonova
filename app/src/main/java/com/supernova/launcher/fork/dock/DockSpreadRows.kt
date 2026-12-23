package com.supernova.launcher.fork.dock

import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.SettingItem
import com.supernova.launcher.ui.settings.SettingsSection

// The Dock page's fork switches: the spread after "Dock labels", the glass and the search bar after the radius.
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
        val after = items.indexOfFirst { it is SettingItem.Slider && it.title == R.string.dock_bg_radius }
        if (after >= 0) items.addAll(after + 1, plateRows(viewModel))
        return SettingsSection(section.title, items)
    }

    private fun plateRows(viewModel: LauncherViewModel): List<SettingItem> = listOf(
        SettingItem.Toggle(
            R.string.fork_dock_glass,
            get = { it.dockGlass },
            set = { viewModel.set(Pref.dockGlass, it) },
            visibleIf = { it.dockEnabled && it.dockBgStyle != DockBgStyle.NONE }
        ).nested(),
        SettingItem.Toggle(
            R.string.fork_dock_join_search,
            get = { it.dockJoinSearch },
            set = { viewModel.set(Pref.dockJoinSearch, it) },
            visibleIf = { it.dockEnabled && it.dockBgStyle != DockBgStyle.NONE }
        ).nested()
    )
}
