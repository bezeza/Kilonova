package com.supernova.launcher.fork.categories

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.Choice
import com.supernova.launcher.ui.settings.SettingItem
import com.supernova.launcher.ui.settings.SettingsCatalogue

// The settings of how a category looks, beside its columns: the blur and the tone behind it when open, and how its
// home tile shows its name. Everything else of its look follows the home screen's labels, so it adds no more.
internal object CategoryLookSettings {

    fun rows(context: Context, viewModel: LauncherViewModel, actions: SettingsCatalogue.Actions): List<SettingItem> =
        listOf(
            SettingItem.Toggle(
                R.string.fork_category_blur,
                get = { it.categoriesBlur },
                set = { viewModel.set(Pref.categoriesBlur, it) },
                subtitle = R.string.fork_category_blur_summary
            ),
            SettingItem.Toggle(
                R.string.fork_category_light,
                get = { it.categoriesLight },
                set = { viewModel.set(Pref.categoriesLight, it) }
            ),
            namesRow(context, viewModel, actions)
        )

    private fun namesRow(context: Context, viewModel: LauncherViewModel, actions: SettingsCatalogue.Actions) =
        TileNames.entries.let { options ->
            val labels = options.map { context.getString(it.label) }
            SettingItem.Row(
                R.string.fork_tile_names,
                subtitle = { labels[options.indexOf(it.categoriesTileNames)] },
                onClick = {
                    actions.pickChoice(
                        Choice(
                            R.string.fork_tile_names, labels,
                            options.indexOf(viewModel.state.value.prefs.categoriesTileNames),
                            { viewModel.set(Pref.categoriesTileNames, options[it]) }
                        )
                    )
                }
            )
        }
}
