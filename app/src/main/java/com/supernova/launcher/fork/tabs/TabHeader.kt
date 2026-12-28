package com.supernova.launcher.fork.tabs

// The strip over a tab's list. With the sort button it is the button's height;
// without it, under a tab bar, a small gap keeps the icons off the tabs.
internal object TabHeader {
    const val SORT_DP = 48
    const val GAP_DP = 12
    // item_drawer_app's minHeight.
    const val TILE_MIN_DP = 98

    // Where the All tab's top row (FrequentAppsRowView.bindLabeled) draws its
    // icons below its own top: the row's padding, then its cell's.
    const val TOP_ROW_PAD_DP = 12
    const val TOP_ROW_CELL_PAD_DP = 6

    // How the first row of a tab lines up with its neighbours'. gapPx: the
    // bare strip over a list with no top row and no sort button (0: none).
    // topRowExtraPx: added to the top row's top margin.
    data class Align(val gapPx: Int, val topRowExtraPx: Int)

    // Where a grid tile's icon starts below the tile's top (AppDrawerAdapter,
    // DrawerTileFit). rowPx 0 (Rows on Auto): the tile's own height, its
    // content from the top under its padding. A row of a set height centres
    // the content, so the icon sits half the room the content leaves down.
    fun gridIconTopPx(rowPx: Int, paddingPx: Int, contentPx: Int, compactPx: Int): Int {
        if (rowPx <= 0 || contentPx <= 0) return paddingPx
        val compact = compactPx.takeIf { it in 1..contentPx } ?: contentPx
        val used = when {
            rowPx >= contentPx -> contentPx
            rowPx >= compact -> compact
            else -> rowPx
        }
        return (rowPx - used) / 2
    }

    // The height of the rule's strip under the top row that puts the All tab's later rows level with the other tabs':
    // the top row and the strip take what another tab's header (otherPx) and one grid row (rowPx) do.
    fun stripPx(otherPx: Int, rowPx: Int, topRowPx: Int): Int = (otherPx + rowPx - topRowPx).coerceAtLeast(0)

    // The All tab's first row is its top row of recent apps, which keeps its
    // own padding; another tab's first row is a grid row, whose icon sits
    // where its tile puts it. With Rows set the tile centres its icon, which
    // put a tab's first row lower than the All tab's (December 2026), and on
    // Auto higher. The gap over the other tabs' lists takes up the
    // difference; where even no gap leaves their icons lower, the top row
    // comes down to them instead.
    //
    // topRowShown: the All tab shows its top row over a grid, with tabs to
    // compare it with. baseGapPx: the top row's top margin, the gap under a
    // top tab bar (0 without one). defaultGapPx: the gap with nothing to
    // line up with. topRowIconPx: where the top row draws its icons below
    // its own top. gridIconPx: gridIconTopPx.
    fun align(
        topRowShown: Boolean,
        baseGapPx: Int,
        defaultGapPx: Int,
        topRowIconPx: Int,
        gridIconPx: Int
    ): Align {
        if (!topRowShown) return Align(defaultGapPx, 0)
        val target = baseGapPx + topRowIconPx
        return Align(
            gapPx = (target - gridIconPx).coerceAtLeast(0),
            topRowExtraPx = (gridIconPx - target).coerceAtLeast(0)
        )
    }
}
