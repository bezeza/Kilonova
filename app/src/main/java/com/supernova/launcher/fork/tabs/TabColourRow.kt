package com.supernova.launcher.fork.tabs

import android.content.Context
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.DrawerTabBar
import com.supernova.launcher.ui.DrawerTabStyle
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.SettingItem

// The App drawer page's rows for a tab's own colours: first the tab, then its colour.
internal object TabColourRow {
    private const val OPAQUE = 0xFF shl 24

    private class Part(
        val title: Int,
        val colours: (DrawerTabOptions) -> Map<String, String>,
        val set: (DrawerTabOptions, String, String) -> DrawerTabOptions
    )

    private val bubble = Part(R.string.fork_tab_colour, { it.colours }, { o, tab, colour -> o.coloured(tab, colour) })
    private val drawer =
        Part(R.string.fork_tab_background, { it.backgrounds }, { o, tab, colour -> o.backed(tab, colour) })

    // The bubble behind the picked tab; with the other tab type there is none to colour.
    fun bubble(context: Context, viewModel: LauncherViewModel): SettingItem =
        row(context, viewModel, bubble) { it.drawerTabStyle == DrawerTabStyle.BUBBLE }

    // The drawer under the picked tab.
    fun background(context: Context, viewModel: LauncherViewModel): SettingItem =
        row(context, viewModel, drawer) { true }

    private fun row(
        context: Context,
        viewModel: LauncherViewModel,
        part: Part,
        fits: (LauncherPrefs) -> Boolean
    ): SettingItem {
        fun tabs(prefs: LauncherPrefs): List<Pair<String, String>> {
            val all = listOf("" to DrawerTabLabels.all(context, prefs)).filterNot { prefs.drawerHideAllTab }
            return all + viewModel.drawerTabGroups().map { it.id to it.name }
        }
        return SettingItem.Row(
            part.title,
            onClick = {
                val tabs = tabs(viewModel.state.value.prefs)
                val colours = part.colours(options(viewModel))
                MaterialAlertDialogBuilder(context)
                    .setTitle(part.title)
                    .setItems(tabs.map { dotted(it.second, colours[it.first]) }.toTypedArray()) { _, which ->
                        pickColour(context, viewModel, part, tabs[which])
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            },
            // With tabs to tell apart.
            visibleIf = {
                it.drawerTabBar != DrawerTabBar.NONE && fits(it) && viewModel.drawerTabGroups().isNotEmpty()
            }
        )
    }

    private fun pickColour(context: Context, viewModel: LauncherViewModel, part: Part, tab: Pair<String, String>) {
        ColourPicker.show(context, tab.second, part.colours(options(viewModel))[tab.first].orEmpty()) { colour ->
            val next = part.set(options(viewModel), tab.first, colour)
            viewModel.set(Pref.drawerTabOptions, DrawerTabOptions.encode(next))
        }
    }

    private fun options(viewModel: LauncherViewModel) =
        DrawerTabOptions.decode(viewModel.state.value.prefs.drawerTabOptions)

    // [text] after a dot of its [colour], if it has one.
    private fun dotted(text: String, colour: String?): CharSequence {
        val rgb = colour?.let(TabColour::parse) ?: return text
        return SpannableString("\u25CF  $text").apply {
            setSpan(ForegroundColorSpan(rgb or OPAQUE), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }
}
