package com.supernova.launcher.fork.drawer

import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.SettingItem
import com.supernova.launcher.ui.settings.SettingsSection

// The App menu page's fork switches for the letter strip, put after "Fast scroller".
object DrawerLetterRows {

    fun addTo(section: SettingsSection, viewModel: LauncherViewModel): SettingsSection {
        val at = section.items.indexOfFirst { it is SettingItem.Toggle && it.title == R.string.drawer_fast_scroller }
        if (at < 0) return section
        val items = section.items.toMutableList()
        items.addAll(
            at,
            listOf(
                SettingItem.Toggle(
                    R.string.fork_letters,
                    get = { it.drawerLetters },
                    set = { viewModel.set(Pref.drawerLetters, it) }
                ),
                SettingItem.Toggle(
                    R.string.fork_letters_left,
                    get = { it.drawerLettersLeft },
                    set = { viewModel.set(Pref.drawerLettersLeft, it) },
                    visibleIf = { it.drawerLetters }
                ).nested()
            )
        )
        return SettingsSection(section.title, items)
    }
}
