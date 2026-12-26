package com.supernova.launcher.fork.categories

import com.supernova.launcher.fork.frequent.FrequentTile

// How tiles stand when nobody has put them anywhere: in reading order, row after row, as the lists did before the
// mosaic. Two small tiles in a row stand one over the other, as the pairs did.
internal object CellFlow {

    // The two sizes tiles come in across and down: a normal tile's side, and the whole usual grid's.
    private const val HALF = 2
    private const val FULL = CellGrid.COLUMNS

    fun footprint(size: CategorySize): Footprint = when (size) {
        CategorySize.SMALL -> Footprint(1, 1)
        CategorySize.NORMAL -> Footprint(HALF, HALF)
        CategorySize.WIDE -> Footprint(FULL, HALF)
        CategorySize.TALL -> Footprint(HALF, FULL)
        CategorySize.LARGE -> Footprint(FULL, FULL)
        CategorySize.STRIP -> Footprint(FULL, 1)
        CategorySize.HALF -> Footprint(HALF, 1)
    }

    // On [columns]: the thin wide tile of the apps opened most runs the whole width of a wider screen, as it does
    // of a phone's.
    fun footprint(id: String, size: CategorySize, columns: Int): Footprint {
        val whole = size == CategorySize.STRIP && columns > CellGrid.COLUMNS && FrequentTile.isFrequent(id)
        return if (whole) Footprint(columns, 1) else footprint(size)
    }

    // A unit is what stands in a row as one: a tile, or two small tiles one over the other.
    private class Unit(val parts: List<Entry>, val w: Int, val h: Int)

    private fun units(entries: List<Entry>, columns: Int): List<Unit> {
        val out = ArrayList<Unit>()
        var at = 0
        while (at < entries.size) {
            val first = entries[at]
            val second = entries.getOrNull(at + 1)
            if (first.size == CategorySize.SMALL && second?.size == CategorySize.SMALL) {
                out.add(Unit(listOf(first, second), 1, 2))
                at += 2
            } else {
                val f = footprint(first.id, first.size, columns)
                out.add(Unit(listOf(first), f.w, f.h))
                at += 1
            }
        }
        return out
    }

    // The tiles in [entries] placed across [columns] columns, in their order, each unit in the first free place that
    // fits it, row after row and left to right: a unit too wide for what is left of a row starts the next one, and a
    // later, smaller unit fills the room a tall one left beside it, so the mosaic has no holes.
    fun legacy(entries: List<Entry>, columns: Int): List<Placed> {
        val out = ArrayList<Placed>(entries.size)
        for (unit in units(entries, columns)) {
            val width = minOf(unit.w, columns)
            val (col, row) = CellGrid.firstFree(out, Footprint(width, unit.h), columns)
            unit.parts.forEachIndexed { index, part ->
                val f = footprint(part.id, part.size, columns)
                out.add(Placed(part.id, col, row + index * f.h, minOf(f.w, columns), f.h))
            }
        }
        return out
    }
}
