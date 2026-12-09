package com.supernova.launcher.fork.folders

import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.SettingEnumSerializer

// How much air a folder without labels leaves around its icons. Tight is
// 8dp everywhere (between rows, between icons, to the card's edge), as in Nova;
// Normal is what a bare folder looked like before the choice existed.
// Labels on: the cell is set by the label, and this has no say.
@Suppress("MagicNumber") // the three presets are the numbers
@kotlinx.serialization.Serializable(with = FolderSpacing.Names::class)
enum class FolderSpacing(
    // Between two icons of a row (the cell is the icon and this).
    val gapDp: Int,
    // The card's padding, when the folder shows neither name nor labels.
    val cardPaddingDp: Int,
    // Above and below each icon; the gap between rows is twice this.
    val rowPaddingDp: Int,
    @StringRes val label: Int
) {
    TIGHT(8, 4, 4, R.string.fork_folder_spacing_tight),
    NORMAL(16, 12, 4, R.string.fork_folder_spacing_normal),
    ROOMY(24, 16, 8, R.string.fork_folder_spacing_roomy);

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<FolderSpacing>("FolderSpacing", entries, NORMAL)
}
