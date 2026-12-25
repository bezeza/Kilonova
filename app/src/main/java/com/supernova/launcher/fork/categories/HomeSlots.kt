package com.supernova.launcher.fork.categories

// Where the icons of a home tile go when its card is taller than the shape its size has in the drawer (a grid with
// tall cells): half a home cell to a column and as many rows as the height holds, the large icons (two by two) on
// top, every other cell an icon that launches too, and the last cell the corner of small ones when apps are left
// over. Slots are fractions of the grid's height, as TileSlots' are. Plain arithmetic, so it can be tested.
internal object HomeSlots {

    private const val PER_CELL = 2
    private const val BIG = 2
    private const val MINI_ACROSS = 2

    // A card this much taller than its size's own shape is laid out anew; a little more is not worth it.
    private const val TALLER = 1.2f

    // What rounding may lose of a row.
    private const val SLACK = 0.05f
    private const val SEVEN = 7
    private const val FIFTEEN = 15
    private const val SMALL_ROWS = 6
    private const val THREE = 3

    // The columns and rows of the grid for a card of [width] by [height] inside its padding; null where the card is
    // about its own shape (or smaller), which then keeps the drawer's layout. A small tile always does; one of its
    // [own] cells has no shape in the drawer and always takes the grid.
    fun grid(options: CategoryOptions, spanX: Int, width: Int, height: Int, own: Boolean = false): Pair<Int, Int>? {
        if (options.size == CategorySize.SMALL || width <= 0 || keepsPicture(options, spanX, own)) return null
        val taller = own || height.toFloat() / width > ownShape(options) * TALLER
        val cols = spanX * PER_CELL
        val rows = (cols * height.toFloat() / width + SLACK).toInt()
        return (cols to maxOf(rows, if (own) 1 else 0)).takeIf { taller && it.second >= 1 }
    }

    // A tile that keeps the drawer's picture on a taller card. One and five is that picture or nothing: on a taller
    // card of a drawer size it stays three by three, centred. A strip of more icons than the tile has cells across
    // keeps its row too, every icon smaller, as many as were chosen: the grid has room for one icon a cell. A wide,
    // tall or big tile with large icons chosen looks the same on the home screen as in the drawer.
    private fun keepsPicture(options: CategoryOptions, spanX: Int, own: Boolean): Boolean = when (options.size) {
        CategorySize.NORMAL -> !own && options.large == CategoryOptions.ONE_AND_FIVE
        CategorySize.STRIP -> CategoryOptions.stripCount(options.large) > spanX
        CategorySize.WIDE, CategorySize.TALL, CategorySize.LARGE -> CategoryOptions.bigCount(options.large) > 0
        else -> false
    }

    // A 1x1 tile on the home screen, its name under the card as every other tile's. One app stands large, two side
    // by side, three as one large over two, all of them launching; more are miniatures, as many rows of two as the
    // card of [width] by [height] holds.
    fun small(apps: Int, width: Int, height: Int): List<TileSlots.Slot> = when (apps) {
        1 -> listOf(TileSlots.Slot(0f, 0f, 1f, true))
        2 -> TileSlots.half()
        THREE -> of(BIG, THREE, 1, THREE)
        else -> miniatures(width, height)
    }

    private fun miniatures(width: Int, height: Int): List<TileSlots.Slot> {
        val fitting = if (width <= 0) 0 else (height * MINI_ACROSS / width.toFloat() + SLACK).toInt()
        val rows = fitting.coerceIn(MINI_ACROSS, SMALL_ROWS)
        val cell = 1f / rows
        return (0 until rows).flatMap { y ->
            (0 until MINI_ACROSS).map { x -> TileSlots.Slot(x * cell, y * cell, cell, false) }
        }
    }

    // Height over width of the card of this size in the drawer.
    private fun ownShape(options: CategoryOptions): Float {
        val slots = TileSlots.of(options)
        return slots.maxOf { it.y + it.size } / TileSlots.contentWidth(slots)
    }

    // The large icons a size asks for.
    fun largeAsked(options: CategoryOptions): Int = when (options.size) {
        CategorySize.SMALL -> 0
        // A tile of its own cells with one and five: one icon of two by two, and every other cell launches.
        CategorySize.NORMAL ->
            if (options.large == CategoryOptions.ONE_AND_FIVE) 1
            else minOf(options.large, CategoryLayout.LARGE_SLOTS)
        CategorySize.HALF -> BIG
        CategorySize.STRIP -> CategoryOptions.stripCount(options.large)
        CategorySize.WIDE, CategorySize.TALL -> SEVEN
        CategorySize.LARGE -> FIFTEEN
    }

    // The grid a tile of [grid] (half a home cell to a column) gives [apps] apps with up to [large] large ones: the
    // fewest columns, so the biggest icons, whose rows, at the card's own proportion, still hold them all; never
    // fewer than [spanX], so a single icon is at most a home cell across. No apps (the Frequent tile before it
    // counts them) keeps the grid as it is.
    fun fit(grid: Pair<Int, Int>, spanX: Int, large: Int, apps: Int): Pair<Int, Int> {
        val (cols, rows) = grid
        if (apps <= 0 || cols <= 0) return grid
        val shape = rows.toFloat() / cols
        val least = maxOf(BIG, minOf(spanX, cols))
        return (least..cols).asSequence()
            .map { c -> c to maxOf(1, (c * shape + SLACK).toInt()) }
            .firstOrNull { (c, r) -> holds(c, r, large, apps) } ?: grid
    }

    // Whether a [cols] by [rows] grid has a place for each of [apps] apps, its large ones taking four cells.
    private fun holds(cols: Int, rows: Int, large: Int, apps: Int): Boolean {
        val fitting = minOf(large, apps, (cols / BIG) * (rows / BIG))
        return cols * rows - fitting * (BIG * BIG - 1) >= apps
    }

    // The slots of a [cols] by [rows] grid with up to [large] large icons, for [apps] apps: the large ones first,
    // then the other cells row by row, then the small corner's.
    fun of(cols: Int, rows: Int, large: Int, apps: Int): List<TileSlots.Slot> {
        val unit = 1f / rows
        val across = cols / BIG
        val fitting = minOf(large, across * (rows / BIG))
        val big = List(fitting) { (it % across) * BIG to (it / across) * BIG }
        val taken = big.flatMapTo(HashSet()) { (x, y) ->
            (0 until BIG).flatMap { dx -> (0 until BIG).map { dy -> x + dx to y + dy } }
        }
        val cells = (0 until rows).flatMap { y -> (0 until cols).map { x -> x to y } }.filter { it !in taken }
        val corner = cells.lastOrNull()?.takeIf { apps > fitting + cells.size }
        val single = if (corner == null) cells else cells.dropLast(1)
        return big.map { (x, y) -> TileSlots.Slot(x * unit, y * unit, BIG * unit, true) } +
            single.map { (x, y) -> TileSlots.Slot(x * unit, y * unit, unit, true) } +
            corner?.let { mini(it.first, it.second, unit) }.orEmpty()
    }

    private fun mini(x: Int, y: Int, unit: Float): List<TileSlots.Slot> {
        val size = unit / MINI_ACROSS
        return (0 until MINI_ACROSS).flatMap { dy ->
            (0 until MINI_ACROSS).map { dx -> TileSlots.Slot(x * unit + dx * size, y * unit + dy * size, size, false) }
        }
    }
}
