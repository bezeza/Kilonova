package com.supernova.launcher.fork.categories

// Where a new category's tile goes when the user held an empty place of the mosaic: in the cell held, when a tile
// of its size fits there (the column pulled left to stay inside the grid); otherwise the first free place. No tile
// of the mosaic is moved.
internal object NewCategorySpot {

    fun pick(
        items: List<Placed>,
        cell: Pair<Int, Int>,
        size: Footprint,
        columns: Int = CellGrid.COLUMNS
    ): Pair<Int, Int> {
        val col = cell.first.coerceIn(0, (columns - size.w).coerceAtLeast(0))
        val probe = Placed("", col, cell.second.coerceAtLeast(0), size.w, size.h)
        val free = items.none { CellGrid.overlaps(probe, it) }
        return if (free) col to probe.row else CellGrid.firstFree(items, size, columns)
    }
}
