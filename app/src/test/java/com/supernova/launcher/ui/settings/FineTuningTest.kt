package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import org.junit.Assert.assertEquals
import org.junit.Test

class FineTuningTest {

    private fun row(title: Int) = SettingItem.Toggle(title, get = { true }, set = {})

    @Test
    fun aRowAndItsOwnFoldAtTheFootOfTheirGroup() {
        val items = listOf(
            SettingItem.Header(R.string.group_layout),
            row(R.string.dock_match_desktop),
            row(R.string.drawer_icon_scale).nested(),
            row(R.string.drawer_labels),
            SettingItem.Header(R.string.group_tabs),
            row(R.string.drawer_pull_to_search)
        )
        val folded = FineTuning.fold(SettingsSection(R.string.settings_section_drawer, items))
        assertEquals(
            listOf(
                R.string.group_layout, R.string.drawer_labels, R.string.fork_fine_tuning, R.string.dock_match_desktop,
                R.string.drawer_icon_scale, R.string.group_tabs, R.string.drawer_pull_to_search
            ),
            folded.items.map { it.title }
        )
    }
}
