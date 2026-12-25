package com.supernova.launcher.fork.categories

// A big home tile's apps spread over the whole card, as a phone's own folder fills its page: the columns and rows
// that give the biggest icons both across and down, the room left over shared out evenly between the rows and
// the columns rather than left as an empty band at the foot, and the names under the icons where the rows have
// room for them. Measured in pixels of the card's inside, so each layout can be tested; the slots are fractions of
// its height, as TileSlots' are, the card being their reference.
internal object HomeSpread {

    // What the card draws of a slot: as CategoryTileCard's own.
    const val ICON_FILL = 0.8f
    private const val BIG = 2
    private const val MINI_ACROSS = 2

    // The gap between an icon and its name, a share of the name's line.
    private const val LABEL_GAP = 0.15f

    // Icons give up some of their size for names, down to cells this share of the smallest.
    private const val NAMED_LEAST = 0.75f

    // Grids with cells this close to the biggest count as as good: the one with most columns is taken, so that three
    // apps stand two over one rather than in a column with empty sides.
    private const val AS_GOOD = 0.9f

    // What rounding may lose of a row's height.
    private const val SLACK_PX = 0.5f

    private class Grid(val cols: Int, val rows: Int, val cell: Float, val named: Boolean)

    // [slots] for the card; [labelWidth] the width a name has under its icon, as a fraction of the card's height,
    // or null when the rows have no room for names.
    class Layout(val cols: Int, val rows: Int, val slots: List<TileSlots.Slot>, val labelWidth: Float?)

    // [apps] apps, up to [big] of them two by two, on a card [width] by [height] inside. Cells are no smaller than
    // [minCell] (more apps end in a corner of small ones in the last cell), nor bigger than [maxCell]: one icon is
    // never wider than a home cell. [labelPx] is a name's line; 0 shows none. Null for no apps or no room.
    @Suppress("LongParameterList") // The card's measure, its bounds and its apps: each one asked for.
    fun of(apps: Int, big: Int, width: Int, height: Int, minCell: Int, maxCell: Int, labelPx: Int): Layout? {
        if (minOf(apps, width, height, minCell) <= 0) return null
        val maxCols = maxOf(1, width / minCell)
        val maxRows = maxOf(1, height / minCell)
        val grids = (1..maxCols).mapNotNull { cols ->
            val rows = (1..maxRows).firstOrNull { holds(cols, it, big, apps) } ?: return@mapNotNull null
            val plain = cell(width, height, cols, rows, maxCell)
            val withName = (height.toFloat() / rows - labelPx * (1 + LABEL_GAP)) / ICON_FILL
            val named = labelPx > 0 && withName >= minCell * NAMED_LEAST
            Grid(cols, rows, if (named) minOf(plain, withName) else plain, named)
        }
        val named = grids.filter { it.named }.ifEmpty { grids }
        val biggest = named.maxOfOrNull { it.cell } ?: 0f
        val best = named.filter { it.cell >= biggest * AS_GOOD }.maxByOrNull { it.cols }
        // No grid holds them all: as many cells as fit, the last a corner of small ones. Big icons only where they
        // leave a cell over: on a narrow card they took every one, and the other apps were gone from the tile.
        val (cols, rows) = best?.let { it.cols to it.rows } ?: (maxCols to maxRows)
        val kept = if (best != null || cols * rows > minOf(big, apps) * BIG * BIG) big else 0
        val size = best?.cell ?: cell(width, height, cols, rows, maxCell)
        return place(apps, kept, width, height, cols, rows, size, labelPx)
    }

    private fun cell(width: Int, height: Int, cols: Int, rows: Int, maxCell: Int): Float =
        minOf(width.toFloat() / cols, height.toFloat() / rows, maxCell.toFloat().takeIf { it > 0f } ?: Float.MAX_VALUE)

    // Whether a [cols] by [rows] grid has a place for each of [apps] apps, its big ones taking four cells.
    private fun holds(cols: Int, rows: Int, big: Int, apps: Int): Boolean {
        val fitting = minOf(big, apps, (cols / BIG) * (rows / BIG))
        return cols * rows - fitting * (BIG * BIG - 1) >= apps
    }

    @Suppress("LongParameterList") // The grid chosen and what it is laid out on.
    private fun place(
        apps: Int,
        big: Int,
        width: Int,
        height: Int,
        cols: Int,
        rows: Int,
        cellPx: Float,
        labelPx: Int
    ): Layout {
        val h = height.toFloat()
        val pitchX = width / cols.toFloat()
        val pitchY = h / rows
        val icon = cellPx * ICON_FILL
        val block = icon + labelPx * (1 + LABEL_GAP)
        val named = labelPx > 0 && block <= pitchY + SLACK_PX
        // Where a cell's square starts down: the icon and its name, or the icon alone, centred in the row.
        fun top(row: Int): Float {
            val start = row * pitchY
            return if (named) start + (pitchY - block) / 2 - (cellPx - icon) / 2 else start + (pitchY - cellPx) / 2
        }
        val size = cellPx / h
        val across = cols / BIG
        val fitting = minOf(big, apps, across * (rows / BIG))
        val bigCells = List(fitting) { (it % across) * BIG to (it / across) * BIG }
        val taken = bigCells.flatMapTo(HashSet()) { (x, y) ->
            (0 until BIG).flatMap { dx -> (0 until BIG).map { dy -> x + dx to y + dy } }
        }
        val cells = (0 until rows).flatMap { y -> (0 until cols).map { x -> x to y } }.filter { it !in taken }
        val corner = cells.lastOrNull()?.takeIf { apps > fitting + cells.size }
        val single = (if (corner == null) cells else cells.dropLast(1)).take(apps - fitting)
        val bigSize = (minOf(pitchX, pitchY) + cellPx) / h
        // A last row not filled stands in the middle, where every icon is one size. A lone row does already: the
        // card centres what its slots span.
        val rest = if (fitting == 0 && corner == null && apps > cols) apps % cols else 0
        val slots = bigCells.map { (x, y) -> TileSlots.Slot(x * pitchX / h, top(y) / h, bigSize, true) } +
            single.map { (x, y) ->
                val shift = if (rest > 0 && y == (apps - 1) / cols) (cols - rest) * pitchX / 2 else 0f
                TileSlots.Slot((x * pitchX + shift) / h, top(y) / h, size, true)
            } +
            corner?.let { (x, y) -> mini(x * pitchX / h, top(y) / h, size) }.orEmpty()
        return Layout(cols, rows, slots, (pitchX / h).takeIf { named })
    }

    private fun mini(x: Float, y: Float, size: Float): List<TileSlots.Slot> {
        val small = size / MINI_ACROSS
        return (0 until MINI_ACROSS).flatMap { dy ->
            (0 until MINI_ACROSS).map { dx -> TileSlots.Slot(x + dx * small, y + dy * small, small, false) }
        }
    }
}
