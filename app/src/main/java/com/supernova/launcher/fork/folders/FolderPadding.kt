package com.supernova.launcher.fork.folders

import android.view.View
import com.supernova.launcher.databinding.PopupFolderBinding

// The margins inside an open folder's card. popup_folder.xml keeps them round the grid and the name, so nothing is
// added on the card itself; a card with neither name nor labels takes "Folder spacing"'s own round the grid instead.
internal object FolderPadding {

    fun apply(binding: PopupFolderBinding, bare: Boolean, spacing: FolderSpacing) {
        val res = binding.root.resources
        val density = res.displayMetrics.density
        val own = (spacing.cardPaddingDp * density).toInt()
        val side = if (bare) own else res.getDimensionPixelSize(com.supernova.launcher.R.dimen.space_ms)
        val bottom = if (bare) own else res.getDimensionPixelSize(com.supernova.launcher.R.dimen.space_sm)
        val foot = if (bare) 0 else res.getDimensionPixelSize(com.supernova.launcher.R.dimen.space_xs)
        // Cards are pooled, so both are set every time.
        (binding.folderGrid.parent as View).setPadding(side, side, side, bottom)
        binding.folderCard.setPadding(0, 0, 0, foot)
    }
}
