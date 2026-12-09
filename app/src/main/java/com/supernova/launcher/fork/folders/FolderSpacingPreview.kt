package com.supernova.launcher.fork.folders

import android.view.View
import com.supernova.launcher.data.LauncherPrefs

// The settings preview's folder card follows "Folder spacing" the way the
// real window does (FolderPopup, FolderMemberAdapter): the card's padding
// when it shows neither name nor labels, and the padding above and below
// each icon when there are no labels.
object FolderSpacingPreview {

    // popup_folder.xml's space_ms and item_icon's space_xs, the stock values.
    private const val STOCK_CARD_PADDING_DP = 12
    private const val STOCK_TILE_PADDING_DP = 4

    // When the card is built, so its first measure is already the right one.
    fun padCard(card: View, prefs: LauncherPrefs) {
        val density = card.resources.displayMetrics.density
        val bare = !prefs.folderLabels && !prefs.folderShowName
        val dp = if (bare) prefs.folderSpacing.cardPaddingDp else STOCK_CARD_PADDING_DP
        val px = (dp * density).toInt()
        card.setPadding(px, px, px, px)
    }

    // On every tick, for a change made while the preview is open.
    fun apply(card: View?, cells: List<View>, prefs: LauncherPrefs) {
        card ?: return
        padCard(card, prefs)
        val density = card.resources.displayMetrics.density
        val rowDp = if (!prefs.folderLabels) prefs.folderSpacing.rowPaddingDp else STOCK_TILE_PADDING_DP
        val rowPx = (rowDp * density).toInt()
        cells.forEach { it.setPadding(it.paddingLeft, rowPx, it.paddingRight, rowPx) }
    }
}
