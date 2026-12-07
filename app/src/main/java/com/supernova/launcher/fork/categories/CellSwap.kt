package com.supernova.launcher.fork.categories

// What a single tile dragged in the mosaic does to the others. When it lands on one tile of its own size, covering
// half of it or more, the two change places and nothing else moves; otherwise as CellGrid.drop.
internal object CellSwap {

    fun drop(items: List<Placed>, id: String, col: Int, row: Int, columns: Int = CellGrid.COLUMNS): List<Placed> {
        val tile = items.firstOrNull { it.id == id } ?: return items
        val at = tile.copy(col = col.coerceIn(0, columns - tile.w), row = row.coerceAtLeast(0))
        val other = items.singleOrNull { it.id != id && CellGrid.overlaps(at, it) }
            ?.takeIf { it.w == tile.w && it.h == tile.h && covered(at, it) * 2 >= tile.w * tile.h }
        return if (other == null) {
            CellGrid.drop(items, id, col, row, columns)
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

    // The cells two overlapping tiles share.
    private fun covered(a: Placed, b: Placed): Int =
        (minOf(a.right, b.right) - maxOf(a.col, b.col)) * (minOf(a.bottom, b.bottom) - maxOf(a.row, b.row))
}
