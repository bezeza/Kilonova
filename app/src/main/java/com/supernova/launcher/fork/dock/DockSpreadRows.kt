package com.supernova.launcher.fork.dock

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.fork.frequent.DockFrequent
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.Choice
import com.supernova.launcher.ui.settings.SettingItem
import com.supernova.launcher.ui.settings.SettingsSection
import com.supernova.launcher.ui.theme.SurfaceId

// The Dock page's fork rows: the ready-made looks in place of the background's switch, under them the colour,
// the glass, the shadow and the search bar, and the spread before "Dock labels".
object DockSpreadRows {

    fun addTo(
        section: SettingsSection,
        context: Context,
        viewModel: LauncherViewModel,
        openColour: (SurfaceId) -> Unit,
        pick: (Choice) -> Unit
    ): SettingsSection {
        val at = section.items.indexOfFirst { it is SettingItem.Toggle && it.title == R.string.dock_labels }
        if (at < 0) return section
        val items = section.items.toMutableList()
        // Before "Dock labels", not after: the rows under that switch would fold under this one.
        items.add(at, spreadRow(viewModel) { it.dockEnabled && !islanded(it) })
        items.add(at, DockFrequent.row(context, viewModel))
        val after = items.indexOfFirst { it is SettingItem.Slider && it.title == R.string.dock_bg_radius }
        if (after >= 0) items.addAll(after + 1, plateRows(context, viewModel, openColour))
        val glass = items.indexOfFirst { it is SettingItem.Toggle && it.title == R.string.fork_dock_glass }
        if (glass >= 0) {
            // With islands the spread is what centres them, so it moves up under them.
            val spread = spreadRow(viewModel) { it.dockEnabled && islanded(it) }.nested()
            val shape = DockIslands.shapeRow(context, viewModel, pick) { it.dockEnabled && islanded(it) }.nested()
            items.addAll(glass + 1, listOf(DockIslands.row(context, viewModel, pick).nested(), shape, spread))
        }
        val switch = items.indexOfFirst { it is SettingItem.Toggle && it.title == R.string.dock_bg_style }
        // The looks take the switch's place, "None" being one of them: one way in, the background's rows under it.
        if (switch >= 0) items[switch] = lookRow(context, viewModel)
        return SettingsSection(section.title, items)
    }

    private fun islanded(prefs: LauncherPrefs): Boolean =
        DockIslands.of(prefs) > 1 && prefs.dockBgStyle != DockBgStyle.NONE && !prefs.dockJoinSearch

    private fun spreadRow(viewModel: LauncherViewModel, shown: (LauncherPrefs) -> Boolean): SettingItem =
        SettingItem.Toggle(
            R.string.fork_dock_spread,
            get = { it.dockSpread },
            set = { viewModel.set(Pref.dockSpread, it) },
            visibleIf = shown
        )

    private fun lookRow(context: Context, viewModel: LauncherViewModel): SettingItem = SettingItem.Row(
        R.string.dock_bg_style,
        subtitle = { context.getString(DockStyle.of(it).label) },
        onClick = { DockStyleSheet.show(context, viewModel) }
    ).waitsOn(R.string.dock_enabled) { !it.dockEnabled }

    private fun plateRows(
        context: Context,
        viewModel: LauncherViewModel,
        openColour: (SurfaceId) -> Unit
    ): List<SettingItem> = listOf(
        SettingItem.Row(
            R.string.fork_dock_color,
            onClick = { openColour(SurfaceId.DOCK) },
            visibleIf = { it.dockEnabled && it.dockBgStyle != DockBgStyle.NONE }
        ).nested(),
        // Not hidden with the background off: picking a picture turns it on.
        SettingItem.Row(
            R.string.fork_dock_picture,
            subtitle = { DockPicture.label(context, it) },
            onClick = { DockPictureSheet.show(context, viewModel) },
            visibleIf = { it.dockEnabled }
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
