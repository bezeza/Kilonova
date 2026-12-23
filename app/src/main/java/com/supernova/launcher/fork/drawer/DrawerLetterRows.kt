package com.supernova.launcher.fork.drawer

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.Choice
import com.supernova.launcher.ui.settings.SettingItem
import com.supernova.launcher.ui.settings.SettingsSection

// The App menu page's fork rows for the letter strip and its island, put after "Fast scroller".
object DrawerLetterRows {

    // In the order of LettersSide.
    private val SIDES = listOf(
        R.string.fork_letters_right,
        R.string.fork_letters_left,
        R.string.fork_letters_cyrillic_left,
        R.string.fork_letters_cyrillic_right
    )

    fun addTo(
        section: SettingsSection,
        context: Context,
        viewModel: LauncherViewModel,
        pickChoice: (Choice) -> Unit
    ): SettingsSection {
        val at = section.items.indexOfFirst { it is SettingItem.Toggle && it.title == R.string.drawer_fast_scroller }
        if (at < 0) return section
        val shown = { prefs: LauncherPrefs -> prefs.drawerLetters }
        val side = SettingItem.Row(
            R.string.fork_letters_side,
            subtitle = {
                context.getString(SIDES[LetterOptions.of(it).side.ordinal])
            },
            onClick = {
                val picked = LetterOptions.of(viewModel.state.value.prefs).side.ordinal
                val labels = SIDES.map(context::getString)
                val pick = { index: Int ->
                    change(viewModel) { options -> options.copy(side = LettersSide.entries[index]) }
                }
                pickChoice(Choice(R.string.fork_letters_side, labels, picked, pick))
            },
            visibleIf = shown
        )
        val columns = SettingItem.Slider(
            R.string.fork_island_columns,
            min = LetterOptions.COLUMNS.first,
            max = LetterOptions.COLUMNS.last,
            get = { LetterOptions.of(it).columns },
            set = { change(viewModel) { options -> options.copy(columns = it) } },
            display = Int::toString,
            visibleIf = shown
        )
        val opacity = SettingItem.Slider(
            R.string.fork_island_opacity,
            min = LetterOptions.OPACITY.first,
            max = LetterOptions.OPACITY.last,
            step = 5,
            get = { LetterOptions.of(it).opacity },
            set = { change(viewModel) { options -> options.copy(opacity = it) } },
            display = { "$it%" },
            visibleIf = shown
        )
        val dim = SettingItem.Slider(
            R.string.fork_island_dim,
            min = LetterOptions.DIM.first,
            max = LetterOptions.DIM.last,
            step = 5,
            get = { LetterOptions.of(it).dim },
            set = { change(viewModel) { options -> options.copy(dim = it) } },
            display = { "$it%" },
            visibleIf = shown
        )
        val letters = SettingItem.Toggle(
            R.string.fork_letters,
            get = shown,
            set = { viewModel.set(Pref.drawerLetters, it) }
        )
        val items = section.items.toMutableList()
        items.addAll(at, listOf(letters) + listOf(side, columns, opacity, dim).map { it.nested() })
        return SettingsSection(section.title, items)
    }

    private fun change(viewModel: LauncherViewModel, how: (LetterOptions) -> LetterOptions) {
        val now = LetterOptions.of(viewModel.state.value.prefs)
        viewModel.set(Pref.drawerLetterOptions, how(now).encode())
    }
}
