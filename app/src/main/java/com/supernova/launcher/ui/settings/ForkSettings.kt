package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.fork.ForkExtras
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.fork.about.ForkAbout
import com.supernova.launcher.fork.backup.ForkBackupRows
import com.supernova.launcher.fork.categories.CategoryColumns
import com.supernova.launcher.fork.categories.CategoryLookSettings
import com.supernova.launcher.fork.frequent.FrequentSettings
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.ui.LauncherViewModel

// The settings rows this fork adds. They are slipped into the catalogue's
// sections here, after the row they belong beside, so the catalogue's own
// lists stay as upstream has them.
object ForkSettings {

    // The catalogue's sections, with this fork's rows in them.
    fun sections(
        context: Context,
        viewModel: LauncherViewModel,
        actions: SettingsCatalogue.Actions
    ): List<SettingsSection> =
        SettingsCatalogue.sections(context, viewModel, actions).map { section ->
            if (section.title == R.string.settings_section_home) {
                SettingsSection(
                    section.title,
                    after(R.string.infinite_scroll, section.items, listOf(homePageRow(viewModel)))
                )
            } else if (section.title == R.string.settings_section_drawer) {
                val extra = autoSortRows(context, viewModel, actions)
                val categories = categoriesRows(viewModel) + columnsRow(context, viewModel, actions) +
                    FrequentSettings.row(viewModel) + CategoryLookSettings.rows(context, viewModel, actions)
                val grouped = withDrawerGroups(section.items, categories)
                SettingsSection(section.title, afterSmartFolders(grouped, extra))
            } else if (section.title == R.string.settings_section_folders) {
                SettingsSection(
                    section.title,
                    after(R.string.group_folder_window, section.items, listOf(folderScreenRow(viewModel)))
                )
            } else if (section.title == R.string.settings_section_backup) {
                SettingsSection(section.title, ForkBackupRows.addTo(context, viewModel, section.items))
            } else if (section.title == R.string.about) {
                SettingsSection(section.title, ForkAbout.addTo(context, section.items))
            } else {
                section
            }
        }.map { section ->
            // Each beside the row it belongs to, on whichever page that is.
            var items = section.items
            if (items.any { it.title == R.string.icon_pack }) {
                items = after(R.string.icon_pack, items, listOf(ForkExtras.packRow(viewModel)))
            }
            if (items.any { it.title == R.string.drawer_frequent_row }) {
                items = after(R.string.drawer_frequent_row, items, listOf(ForkExtras.recentsRow(viewModel)))
            }
            if (items.any { it.title == R.string.fork_popup_shortcuts }) {
                items = after(R.string.fork_popup_shortcuts, items, listOf(ForkExtras.largeInMenuRow(viewModel)))
            }
            SettingsSection(section.title, items)
        }.map(FineTuning::fold)

    private fun after(title: Int, items: List<SettingItem>, extra: List<SettingItem>): List<SettingItem> {
        val at = items.indexOfFirst { it.title == title }
        return if (at < 0) items + extra else items.take(at + 1) + extra + items.drop(at + 1)
    }

    // The last page of the home screen: the category tiles, as in the Categories drawer.
    private fun homePageRow(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.fork_home_page,
        get = { it.categoriesHomePage },
        set = { viewModel.set(Pref.categoriesHomePage, it) },
        subtitle = R.string.fork_home_page_summary
    )

    // Two groups of their own before Layout: the search's rows, gathered from where the catalogue has them, and
    // the categories', which otherwise stood between the drawer's style and its sorting.
    private fun withDrawerGroups(items: List<SettingItem>, categories: List<SettingItem>): List<SettingItem> {
        val search = listOf(
            R.string.drawer_search_bar, R.string.drawer_auto_keyboard, R.string.drawer_pull_to_search,
            // The alphabet search, with the rows that unfold under it.
            R.string.fork_letters, R.string.fork_letters_compact, R.string.fork_letters_tucked,
            R.string.fork_letters_look, R.string.fork_flick,
            R.string.fork_colours, R.string.fork_colours_first,
            R.string.fork_letters_size, R.string.fork_letters_font,
            R.string.fork_haptic,
            R.string.fork_letters_more, R.string.fork_letters_side, R.string.fork_strip, R.string.fork_letters_low,
            R.string.fork_letters_full, R.string.fork_island_place, R.string.fork_motion, R.string.fork_tint,
            R.string.fork_island_columns, R.string.fork_island_icon, R.string.fork_island_radius,
            R.string.fork_island_opacity, R.string.fork_island_dim, R.string.fork_island_blur,
            R.string.fork_island_names
        )
            .mapNotNull { title -> items.firstOrNull { it.title == title } }
        val rest = items - search.toSet()
        val at = rest.indexOfFirst { it is SettingItem.Header && it.title == R.string.group_layout }
            .takeIf { it >= 0 } ?: rest.size
        val groups = listOf(SettingItem.Header(R.string.settings_section_search)) + search +
            SettingItem.Header(R.string.fork_group_categories) + categories
        return rest.take(at) + groups + rest.drop(at)
    }

    // Only while the Categories style is picked.
    private fun categoriesRows(viewModel: LauncherViewModel): List<SettingItem> = listOf(
        categoriesToggle(
            R.string.fork_show_recent_installs, R.string.fork_show_recent_installs_summary,
            { it.categoriesShowRecent }
        ) { viewModel.set(Pref.categoriesShowRecent, it) },
        SettingItem.Slider(
            R.string.fork_recent_count,
            min = 2, max = 8,
            get = { it.categoriesRecentCount },
            set = { viewModel.set(Pref.categoriesRecentCount, it) },
            display = { it.toString() }
        ).hiddenWhen {
            when {
                it.drawerStyle != DrawerStyle.CATEGORIES ->
                    SettingItem.HiddenBy(R.string.drawer_style, SettingItem.HiddenBy.Needs.OTHER)
                !it.categoriesShowRecent ->
                    SettingItem.HiddenBy(R.string.fork_show_recent_installs, SettingItem.HiddenBy.Needs.ON)
                else -> null
            }
        },
        categoriesToggle(
            R.string.fork_show_category_icons, R.string.fork_show_category_icons_summary,
            { it.categoriesShowIcons }
        ) { viewModel.set(Pref.categoriesShowIcons, it) },
        categoriesToggle(
            R.string.fork_tiles_no_plate, R.string.fork_tiles_no_plate_summary,
            { it.tilesNoPlate }
        ) { viewModel.set(Pref.tilesNoPlate, it) },
        categoriesToggle(
            R.string.fork_tap_large_icon, R.string.fork_tap_large_icon_summary,
            { it.categoriesLaunchLarge }
        ) { viewModel.set(Pref.categoriesLaunchLarge, it) },
        categoriesToggle(
            R.string.fork_search_at_bottom, R.string.fork_search_at_bottom_summary,
            { it.categoriesSearchBottom }
        ) { viewModel.set(Pref.categoriesSearchBottom, it) }
    )

    // How many columns an open category has. Shown wherever a category can open: the Categories style, the home
    // screen's page of categories, or folders opened on a screen of their own.
    private fun columnsRow(
        context: Context,
        viewModel: LauncherViewModel,
        actions: SettingsCatalogue.Actions
    ): SettingItem {
        val options = CategoryColumns.entries
        val labels = options.map { context.getString(it.label) }
        return SettingItem.Row(
            R.string.fork_columns,
            subtitle = { labels[options.indexOf(it.categoriesColumns)] },
            onClick = {
                actions.pickChoice(
                    Choice(
                        R.string.fork_columns, labels, options.indexOf(viewModel.state.value.prefs.categoriesColumns),
                        { viewModel.set(Pref.categoriesColumns, options[it]) }
                    )
                )
            },
            visibleIf = { it.drawerStyle == DrawerStyle.CATEGORIES || it.categoriesHomePage || it.folderScreen }
        )
    }

    // Another drawer style: a folder of the drawer opens on a screen like a category's, with its "+".
    private fun folderScreenRow(viewModel: LauncherViewModel): SettingItem = SettingItem.Toggle(
        R.string.fork_folder_screen,
        get = { it.folderScreen },
        set = { viewModel.set(Pref.folderScreen, it) },
        subtitle = R.string.fork_folder_screen_summary
    ).hiddenWhen {
        SettingItem.HiddenBy(R.string.drawer_style, SettingItem.HiddenBy.Needs.OTHER)
            .takeIf { _ -> it.drawerStyle == DrawerStyle.CATEGORIES }
    }

    private fun categoriesToggle(
        title: Int,
        summary: Int,
        get: (LauncherPrefs) -> Boolean,
        set: (Boolean) -> Unit
    ): SettingItem = SettingItem.Toggle(title, get = get, set = set, subtitle = summary).hiddenWhen {
        SettingItem.HiddenBy(R.string.drawer_style, SettingItem.HiddenBy.Needs.OTHER)
            .takeIf { _ -> it.drawerStyle != DrawerStyle.CATEGORIES }
    }

    private fun afterSmartFolders(items: List<SettingItem>, extra: List<SettingItem>): List<SettingItem> {
        val at = items.indexOfFirst { it.title == R.string.smart_folders }
        return if (at < 0) items + extra else items.take(at + 1) + extra + items.drop(at + 1)
    }

    private fun autoSortRows(
        context: Context,
        viewModel: LauncherViewModel,
        actions: SettingsCatalogue.Actions
    ): List<SettingItem> = listOf(
        SettingItem.Toggle(
            R.string.auto_sort_new_apps,
            get = { it.autoSortNewApps },
            set = { viewModel.set(Pref.autoSortNewApps, it) },
            subtitle = R.string.auto_sort_new_apps_summary
        ),
        SettingItem.Row(
            R.string.auto_sort_now,
            subtitle = { context.getString(R.string.auto_sort_now_summary) },
            onClick = actions.autoSortNow
        )
    )
}
