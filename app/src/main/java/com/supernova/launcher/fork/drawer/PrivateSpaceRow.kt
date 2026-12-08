package com.supernova.launcher.fork.drawer

import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.SettingItem
import com.supernova.launcher.ui.settings.SettingsSection

// Off: the private space is left out of the drawer and of search. Its gesture
// action still opens it, since the user binds that on purpose.
object PrivateSpaceRow {

    fun addTo(section: SettingsSection, viewModel: LauncherViewModel): SettingsSection {
        val at = section.items.indexOfFirst { it is SettingItem.Toggle && it.title == R.string.drawer_work_tab }
        if (at < 0) return section
        val items = section.items.toMutableList()
        items.add(at + 1, row(viewModel))
        return SettingsSection(section.title, items)
    }

    private fun row(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.fork_drawer_private_space,
        get = { it.drawerPrivateSpace },
        set = { viewModel.set(Pref.drawerPrivateSpace, it) },
        // Only the phone decides, so the switch stays once turned off.
        visibleIf = { viewModel.privateSpace() != null }
    )
}
