package com.supernova.launcher.fork.drawer

import android.content.Context
import android.os.Build
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LabelFont
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.Choice
import com.supernova.launcher.ui.settings.SettingItem
import com.supernova.launcher.ui.settings.SettingsSection

// The App menu page's fork rows for the letter strip and its island, put after "Fast scroller".
object DrawerLetterRows {

    // In the order of LettersSide.
    val SIDES = listOf(
        R.string.fork_letters_right,
        R.string.fork_letters_left,
        R.string.fork_letters_cyrillic_left,
        R.string.fork_letters_cyrillic_right
    )

    // In the order of LabelFont.
    val FONTS = listOf(R.string.font_default, R.string.font_condensed, R.string.font_serif, R.string.font_monospace)

    // In the order of LetterPlace.
    val PLACES = listOf(
        R.string.fork_island_at_letter,
        R.string.fork_island_bottom,
        R.string.fork_island_top,
        R.string.fork_island_middle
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
        val side = choiceRow(
            context, viewModel, pickChoice, R.string.fork_letters_side, SIDES,
            { it.side.ordinal }, { options, index -> options.copy(side = LettersSide.entries[index]) }
        )
        val place = choiceRow(
            context, viewModel, pickChoice, R.string.fork_island_place, PLACES,
            { it.place.ordinal }, { options, index -> options.copy(place = LetterPlace.entries[index]) }
        )
        val low = SettingItem.Toggle(
            R.string.fork_letters_low,
            get = { LetterOptions.of(it).low },
            set = { change(viewModel) { options -> options.copy(low = it) } },
            visibleIf = shown
        )
        val full = SettingItem.Toggle(
            R.string.fork_letters_full,
            get = { LetterOptions.of(it).full },
            set = { change(viewModel) { options -> options.copy(full = it) } },
            visibleIf = shown
        )
        val motion = choiceRow(
            context, viewModel, pickChoice, R.string.fork_motion, LetterMotion.entries.map { it.label },
            { it.motion.ordinal }, { options, index -> options.copy(motion = LetterMotion.entries[index]) }
        )
        val tint = choiceRow(
            context, viewModel, pickChoice, R.string.fork_tint, IslandTint.entries.map { it.label },
            { it.tint.ordinal }, { options, index -> options.copy(tint = IslandTint.entries[index]) }
        )
        val letterLook = choiceRow(
            context, viewModel, pickChoice, R.string.fork_strip, StripStyle.entries.map { it.label },
            { it.strip.ordinal }, { options, index -> options.copy(strip = StripStyle.entries[index]) }
        )
        val letters = SettingItem.Toggle(
            R.string.fork_letters,
            get = shown,
            set = { viewModel.set(Pref.drawerLetters, it) },
            subtitle = R.string.fork_letters_summary
        )
        val items = section.items.toMutableList()
        // What is changed now and then stays in sight; the rest of the letters and the island folds away.
        val more = SettingItem.Accordion(R.string.fork_letters_more, visibleIf = shown)
        // By colour is a way of searching of its own: not folded away.
        val colours = colours(context, viewModel, pickChoice, shown)
        val own = colours + lettering(context, viewModel, pickChoice, shown) + more +
            listOf(side, letterLook, low, full, place, motion, tint) + looks(viewModel, shown)
        items.addAll(at, listOf(letters) + own.map { it.nested() })
        return SettingsSection(section.title, items)
    }

    // The search by colour, and whether the menu opens with it.
    private fun colours(
        context: Context,
        viewModel: LauncherViewModel,
        pickChoice: (Choice) -> Unit,
        shown: (LauncherPrefs) -> Boolean
    ): List<SettingItem> {
        val on = SettingItem.Toggle(
            R.string.fork_colours,
            get = { LetterOptions.of(it).colours },
            set = { change(viewModel) { options -> options.copy(colours = it) } },
            subtitle = R.string.fork_colours_summary,
            visibleIf = shown
        )
        val first = SettingItem.Toggle(
            R.string.fork_colours_first,
            get = { LetterOptions.of(it).coloursFirst },
            set = { change(viewModel) { options -> options.copy(coloursFirst = it) } },
            subtitle = R.string.fork_colours_first_summary,
            visibleIf = { shown(it) && LetterOptions.of(it).colours }
        )
        val tucked = SettingItem.Toggle(
            R.string.fork_letters_tucked,
            get = { LetterOptions.of(it).tucked },
            set = { change(viewModel) { options -> options.copy(tucked = it) } },
            subtitle = R.string.fork_letters_tucked_summary,
            visibleIf = shown
        )
        val look = SettingItem.Row(
            R.string.fork_letters_look,
            subtitle = { context.getString(LetterOptions.of(it).look.label) },
            onClick = {
                val picked = LetterOptions.of(viewModel.state.value.prefs).look.ordinal
                val names = TuckedLook.entries.map { context.getString(it.label) }
                val pick = { index: Int -> change(viewModel) { it.copy(look = TuckedLook.entries[index]) } }
                pickChoice(Choice(R.string.fork_letters_look, names, picked, pick))
            },
            visibleIf = { shown(it) && LetterOptions.of(it).tucked }
        )
        val flick = SettingItem.Row(
            R.string.fork_flick,
            subtitle = { context.getString(LetterOptions.of(it).flick.label) },
            onClick = {
                val picked = LetterOptions.of(viewModel.state.value.prefs).flick.ordinal
                val names = FlickSense.entries.map { context.getString(it.label) }
                val pick = { index: Int ->
                    change(viewModel) { it.copy(flick = FlickSense.entries[index]) }
                }
                pickChoice(Choice(R.string.fork_flick, names, picked, pick))
            },
            visibleIf = {
                val own = LetterOptions.of(it)
                shown(it) && own.tucked && own.look == TuckedLook.SCROLL
            }
        )
        val compact = SettingItem.Toggle(
            R.string.fork_letters_compact,
            get = { LetterOptions.of(it).compact },
            set = { change(viewModel) { options -> options.copy(compact = it) } },
            subtitle = R.string.fork_letters_compact_summary,
            visibleIf = shown
        )
        return listOf(compact, tucked, look, flick, on, first)
    }

    // The letters' size, font and vibration.
    private fun lettering(
        context: Context,
        viewModel: LauncherViewModel,
        pickChoice: (Choice) -> Unit,
        shown: (LauncherPrefs) -> Boolean
    ): List<SettingItem> {
        val size = SettingItem.Slider(
            R.string.fork_letters_size,
            min = LetterOptions.SIZE.first,
            max = LetterOptions.SIZE.last,
            step = 10,
            get = { LetterOptions.of(it).size },
            set = { change(viewModel) { options -> options.copy(size = it) } },
            display = { "$it%" },
            visibleIf = shown
        )
        val font = choiceRow(
            context, viewModel, pickChoice, R.string.fork_letters_font, FONTS,
            { it.font.ordinal }, { options, index -> options.copy(font = LabelFont.entries[index]) }
        )
        val haptic = choiceRow(
            context, viewModel, pickChoice, R.string.fork_haptic, LetterHaptic.entries.map { it.label },
            { it.haptic.ordinal }, { options, index -> options.copy(haptic = LetterHaptic.entries[index]) }
        )
        return listOf(size, font, haptic)
    }

    // How the island itself looks.
    private fun looks(viewModel: LauncherViewModel, shown: (LauncherPrefs) -> Boolean): List<SettingItem> {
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
        val icon = SettingItem.Slider(
            R.string.fork_island_icon,
            min = LetterOptions.ICON.first,
            max = LetterOptions.ICON.last,
            step = 10,
            get = { LetterOptions.of(it).icon },
            set = { change(viewModel) { options -> options.copy(icon = it) } },
            display = Int::toString,
            visibleIf = shown
        )
        val radius = SettingItem.Slider(
            R.string.fork_island_radius,
            min = LetterOptions.RADIUS.first,
            max = LetterOptions.RADIUS.last,
            step = 4,
            get = { LetterOptions.of(it).radius },
            set = { change(viewModel) { options -> options.copy(radius = it) } },
            display = Int::toString,
            visibleIf = shown
        )
        val names = SettingItem.Toggle(
            R.string.fork_island_names,
            get = { LetterOptions.of(it).labels },
            set = { change(viewModel) { options -> options.copy(labels = it) } },
            visibleIf = shown
        )
        return listOf(columns, icon, radius, opacity, dim, blur(viewModel, shown), names)
    }

    // Only where the phone can blur.
    private fun blur(viewModel: LauncherViewModel, shown: (LauncherPrefs) -> Boolean) =
        SettingItem.Slider(
            R.string.fork_island_blur,
            min = LetterOptions.BLUR.first,
            max = LetterOptions.BLUR.last,
            step = 4,
            get = { LetterOptions.of(it).blur },
            set = { change(viewModel) { options -> options.copy(blur = it) } },
            display = Int::toString,
            visibleIf = { shown(it) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }
        )

    // One of a list, its name under the title; shown with the letters on.
    @Suppress("LongParameterList") // What tells the two rows apart, and what both need to open a choice.
    private fun choiceRow(
        context: Context,
        viewModel: LauncherViewModel,
        pickChoice: (Choice) -> Unit,
        title: Int,
        names: List<Int>,
        current: (LetterOptions) -> Int,
        chosen: (LetterOptions, Int) -> LetterOptions
    ) = SettingItem.Row(
        title,
        subtitle = { context.getString(names[current(LetterOptions.of(it))]) },
        onClick = {
            val picked = current(LetterOptions.of(viewModel.state.value.prefs))
            val pick = { index: Int -> change(viewModel) { options -> chosen(options, index) } }
            pickChoice(Choice(title, names.map(context::getString), picked, pick))
        },
        visibleIf = { it.drawerLetters }
    )

    private fun change(viewModel: LauncherViewModel, how: (LetterOptions) -> LetterOptions) {
        val now = LetterOptions.of(viewModel.state.value.prefs)
        viewModel.set(Pref.drawerLetterOptions, how(now).encode())
    }
}
