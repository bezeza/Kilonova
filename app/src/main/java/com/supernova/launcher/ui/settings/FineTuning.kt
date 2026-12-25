package com.supernova.launcher.ui.settings

import com.supernova.launcher.R

// The fork's: the sizes, spacings and see-through of a page are set once and rarely again, so they fold away at
// the foot of their group. A row goes with the rows that unfold under it.
object FineTuning {

    private val ROWS = mapOf(
        R.string.settings_section_home to setOf(R.string.desktop_padding_h, R.string.desktop_padding_v),
        R.string.settings_section_drawer to setOf(
            R.string.dock_match_desktop, R.string.drawer_padding_h, R.string.drawer_padding_v,
            R.string.drawer_bg_opacity, R.string.drawer_bg_blur
        ),
        R.string.settings_section_folders to setOf(
            R.string.dock_match_desktop, R.string.folder_window_radius, R.string.folder_shadow
        )
    )

    fun fold(section: SettingsSection): SettingsSection {
        val wanted = ROWS[section.title] ?: return section
        val kept = mutableListOf<SettingItem>()
        val folded = mutableListOf<SettingItem>()
        // Where the first folded row stood, among those kept.
        var from = -1
        var taking = false
        for (item in section.items) {
            taking = item.title in wanted || taking && item.nestLevel > 0
            if (taking && from < 0) from = kept.size
            if (taking) folded.add(item) else kept.add(item)
        }
        if (folded.isNotEmpty()) {
            var end = from
            while (end < kept.size && !opensGroup(kept[end])) end++
            kept.addAll(end, listOf(SettingItem.Accordion(R.string.fork_fine_tuning)) + folded)
        }
        return SettingsSection(section.title, kept)
    }

    private fun opensGroup(item: SettingItem) =
        item is SettingItem.Header || item is SettingItem.Accordion || item is SettingItem.Preview
}
