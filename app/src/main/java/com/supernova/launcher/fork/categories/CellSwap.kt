package com.supernova.launcher.fork.categories

// What a single tile dragged in the mosaic does to the others. When it lands on one tile of its own size, covering
// half of it or more, the two change places and nothing else moves; otherwise as CellGrid.drop.
internal object CellSwap {

    fun drop(items: List<Placed>, id: String, col: Int, row: Int, columns: Int = CellGrid.COLUMNS): List<Placed> {
        val tile = items.firstOrNull { it.id == id } ?: return items
        val over = tile.copy(col = col.coerceIn(0, columns - tile.w), row = row.coerceAtLeast(0))
        val at = over.copy(row = level(items, over))
        val other = items.singleOrNull { it.id != id && CellGrid.overlaps(at, it) }
            ?.takeIf { it.w == tile.w && it.h == tile.h && covered(at, it) * 2 >= tile.w * tile.h }
        return if (other == null) {
            CellGrid.drop(items, id, col, at.row, columns)
        } else {
            items.map {
                when (it.id) {
                    id -> tile.copy(col = other.col, row = other.row)
                    other.id -> other.copy(col = tile.col, row = tile.row)
                    else -> it
                }
            }.sortedWith(compareBy({ it.row }, { it.col }))
        }
    }

    // The row for a tile held at [at] across the lower part of one that starts higher: that one's own row while
    // half of it or more is covered, else the row under it. In between, it would be thrown below the held tile and
    // come back on the next step.
    private fun level(items: List<Placed>, at: Placed): Int {
        val above = items.filter { it.id != at.id && it.row < at.row && CellGrid.overlaps(at, it) }
            .minByOrNull { it.row }
        return when {
            above == null -> at.row
            (at.row - above.row) * 2 > above.h -> above.bottom
            else -> above.row
        }
    }

    // The cells two overlapping tiles share.
    private fun covered(a: Placed, b: Placed): Int =
        (minOf(a.right, b.right) - maxOf(a.col, b.col)) * (minOf(a.bottom, b.bottom) - maxOf(a.row, b.row))
}
