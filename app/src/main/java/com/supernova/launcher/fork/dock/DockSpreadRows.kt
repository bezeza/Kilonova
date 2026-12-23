package com.supernova.launcher.fork.dock

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.SettingItem
import com.supernova.launcher.ui.settings.SettingsSection
import com.supernova.launcher.ui.theme.SurfaceId

// The Dock page's fork rows: the ready-made looks before the background's switch, under it the colour, the glass,
// the shadow and the search bar, and the spread after "Dock labels".
object DockSpreadRows {

    fun addTo(
        section: SettingsSection,
        context: Context,
        viewModel: LauncherViewModel,
        openColour: (SurfaceId) -> Unit
    ): SettingsSection {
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
        if (after >= 0) items.addAll(after + 1, plateRows(viewModel, openColour))
        val switch = items.indexOfFirst { it is SettingItem.Toggle && it.title == R.string.dock_bg_style }
        if (switch >= 0) items.add(switch, lookRow(context, viewModel))
        return SettingsSection(section.title, items)
    }

    private fun lookRow(context: Context, viewModel: LauncherViewModel): SettingItem = SettingItem.Row(
        R.string.fork_dock_look,
        subtitle = { context.getString(DockStyle.of(it).label) },
        onClick = { DockStyleSheet.show(context, viewModel) },
        visibleIf = { it.dockEnabled }
    )

    private fun plateRows(viewModel: LauncherViewModel, openColour: (SurfaceId) -> Unit): List<SettingItem> = listOf(
        SettingItem.Row(
            R.string.fork_dock_color,
            onClick = { openColour(SurfaceId.DOCK) },
            visibleIf = { it.dockEnabled && it.dockBgStyle != DockBgStyle.NONE }
        ).nested(),
        SettingItem.Toggle(
            R.string.fork_dock_shadow,
            get = { it.dockShadow },
            set = { viewModel.set(Pref.dockShadow, it) },
            visibleIf = { it.dockEnabled && it.dockBgStyle != DockBgStyle.NONE }
        ).nested(),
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
