package com.supernova.launcher.fork.categories

import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.SettingEnumSerializer

// How a category tile on the home screen shows its name: as the home screen's labels, larger and semi-bold with a
// shadow (the default), or not at all. Hidden, the name still takes its taps: it is what opens the category.
@kotlinx.serialization.Serializable(with = TileNames.Names::class)
enum class TileNames(@StringRes val label: Int) {
    NORMAL(R.string.fork_tile_names_normal),
    LARGE(R.string.fork_tile_names_large),
    HIDDEN(R.string.fork_tile_names_hidden);

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<TileNames>("TileNames", entries, LARGE)
}
