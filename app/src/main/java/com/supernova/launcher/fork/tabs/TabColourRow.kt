package com.supernova.launcher.fork.tabs

import android.content.Context
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.fork.categories.TileTint
import com.supernova.launcher.ui.DrawerTabBar
import com.supernova.launcher.ui.DrawerTabStyle
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.SettingItem

// The App drawer page's row for the bubble behind the picked tab: first the tab, then its colour.
internal object TabColourRow {
    private const val OPAQUE = 0xFF shl 24

    // The bubble behind the picked tab, a colour for each tab: first the tab, then its colour.
    fun of(context: Context, viewModel: LauncherViewModel): SettingItem {
        fun tabs(prefs: LauncherPrefs): List<Pair<String, String>> {
            val all = listOf("" to DrawerTabLabels.all(context, prefs)).filterNot { prefs.drawerHideAllTab }
            return all + viewModel.drawerTabGroups().map { it.id to it.name }
        }
        return SettingItem.Row(
            R.string.fork_tab_colour,
            onClick = {
                val prefs = viewModel.state.value.prefs
                val tabs = tabs(prefs)
                val colours = options(viewModel).colours
                MaterialAlertDialogBuilder(context)
                    .setTitle(R.string.fork_tab_colour)
                    .setItems(tabs.map { dotted(it.second, colours[it.first]) }.toTypedArray()) { _, which ->
                        pickColour(context, viewModel, tabs[which].first, tabs[which].second)
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            },
            // With tabs to tell apart and the bubble to colour.
            visibleIf = {
                it.drawerTabBar != DrawerTabBar.NONE && it.drawerTabStyle == DrawerTabStyle.BUBBLE &&
                    viewModel.drawerTabGroups().isNotEmpty()
            }
        )
    }

    private fun pickColour(context: Context, viewModel: LauncherViewModel, tab: String, name: String) {
        val keys = listOf(TileTint.NONE) + TileTint.all.map { it.key }
        val names = keys.map { key ->
            val tint = TileTint.of(key)
            dotted(context.getString(tint?.label ?: R.string.fork_tint_none), tint?.key)
        }
        val now = options(viewModel).colours[tab] ?: TileTint.NONE
        MaterialAlertDialogBuilder(context)
            .setTitle(name)
            .setSingleChoiceItems(names.toTypedArray(), keys.indexOf(now).coerceAtLeast(0)) { dialog, which ->
                dialog.dismiss()
                val next = options(viewModel).coloured(tab, keys[which])
                viewModel.set(Pref.drawerTabOptions, DrawerTabOptions.encode(next))
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun options(viewModel: LauncherViewModel) =
        DrawerTabOptions.decode(viewModel.state.value.prefs.drawerTabOptions)

    // [text] after a dot of the colour [key], if it is one.
    private fun dotted(text: String, key: String?): CharSequence {
        val tint = TileTint.of(key.orEmpty()) ?: return text
        return SpannableString("\u25CF  $text").apply {
            setSpan(ForegroundColorSpan(tint.rgb or OPAQUE), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }
}
