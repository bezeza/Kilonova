package com.supernova.launcher.fork.categories

// Where the icons of a square tile go, as fractions of the card's inner
// square: a large icon fills its cell, a small one is a quarter of the card
// (or a ninth). Plain data, so each layout can be tested for room and overlap.
// One function for each layout a tile can have, so there are many.
@Suppress("TooManyFunctions")
internal object TileSlots {

    class Slot(val x: Float, val y: Float, val size: Float, val large: Boolean)

    private const val HALF = 0.5f
    private const val QUARTER = 0.25f
    private const val THIRD = 1f / 3f
    private const val CELLS = 4
    private const val LARGE_CELLS = 2
    private const val GRID_THREE = 3
    private const val GRID_TWO = 2
    const val SMALL_NAME = 0.22f
    private const val DOUBLE_COLUMNS = 4
    private const val DOUBLE_LARGE = 7
    private const val CORNER_X = 1.5f
    private const val BIG_LARGE = 15
    private const val BIG_CORNER = 0.75f
    private const val EIGHTH = 0.125f
    private const val TALL_CORNER_X = 0.25f
    private const val FEW_MAX = 2
    private const val FEW_ONE = 0.66f
    private const val HALF_THREE = 3

    // The layout a tile of these options has. A small tile of [apps] one or two apps shows them as large icons
    // under its name (see [smallFew]); the count makes no other size change.
    fun of(options: CategoryOptions, apps: Int = Int.MAX_VALUE): List<Slot> = when (options.size) {
        CategorySize.SMALL -> if (apps in 1..FEW_MAX) smallFew(apps) else small()
        CategorySize.NORMAL -> normal(CategoryOptions.normalLayout(options.large))
        CategorySize.WIDE -> withBig(options, DOUBLE_COLUMNS, GRID_TWO, apps) ?: double()
        // Without a count of apps, a strip's places alone (what its big icons and its shape are reckoned from).
        CategorySize.STRIP -> strip(CategoryOptions.stripCount(options.large), apps.takeIf { it != Int.MAX_VALUE } ?: 0)
        CategorySize.LARGE -> withBig(options, CELLS, CELLS, apps) ?: big()
        CategorySize.TALL -> withBig(options, GRID_TWO, CELLS, apps) ?: tall()
        CategorySize.HALF -> half(apps)
    }

    // A wide, tall or big tile of [cols] by [rows] cells with the icons of two by two cells its options ask for on
    // top, then the other cells, and the last a corner of small icons when the apps need one; null with none asked,
    // and the tile has its usual cells.
    private fun withBig(options: CategoryOptions, cols: Int, rows: Int, apps: Int): List<Slot>? =
        CategoryOptions.bigCount(options.large).takeIf { it > 0 }?.let { HomeSlots.of(cols, rows, it, apps) }

    // [large] 3 / 2 / 1 / 0 large icons, the rest of the card small icons; or one and five.
    fun normal(large: Int): List<Slot> = when (large) {
        0 -> grid(THIRD, GRID_THREE, large = false)
        1 -> listOf(Slot(0f, 0f, HALF, true)) + miniCells(skip = { x, y -> x < LARGE_CELLS && y < LARGE_CELLS })
        2 -> listOf(Slot(0f, 0f, HALF, true), Slot(HALF, 0f, HALF, true)) +
            miniCells(skip = { _, y -> y < LARGE_CELLS })
        CategoryOptions.ONE_AND_FIVE -> oneAndFive()
        else -> listOf(Slot(0f, 0f, HALF, true), Slot(HALF, 0f, HALF, true), Slot(0f, HALF, HALF, true)) +
            miniCells(skip = { x, y -> !(x >= LARGE_CELLS && y >= LARGE_CELLS) })
    }

    // A grid of three by three: one icon of two by two cells, four cells beside and under it that launch too, and
    // the last cell a corner of four small icons.
    private fun oneAndFive(): List<Slot> = buildList {
        add(Slot(0f, 0f, GRID_TWO * THIRD, true))
        for (row in 0 until GRID_TWO) add(Slot(GRID_TWO * THIRD, row * THIRD, THIRD, true))
        for (column in 0 until GRID_TWO) add(Slot(column * THIRD, GRID_TWO * THIRD, THIRD, true))
        val small = THIRD / GRID_TWO
        for (y in 0 until GRID_TWO) {
            for (x in 0 until GRID_TWO) {
                add(Slot(GRID_TWO * THIRD + x * small, GRID_TWO * THIRD + y * small, small, false))
            }
        }
    }

    // A double tile is two tiles' width and one's height, in units of its height: two rows of four cells of a
    // half, the last cell a corner of four small icons, so seven large icons.
    fun double(): List<Slot> = buildList {
        for (cell in 0 until DOUBLE_LARGE) {
            add(Slot((cell % DOUBLE_COLUMNS) * HALF, (cell / DOUBLE_COLUMNS) * HALF, HALF, true))
        }
        for (y in 0 until GRID_TWO) {
            for (x in 0 until GRID_TWO) add(Slot(CORNER_X + x * QUARTER, HALF + y * QUARTER, QUARTER, false))
        }
    }

    // A tall tile is two normal ones one over the other: two columns of four rows of cells of a quarter of its
    // height, the last cell a corner of four small icons, so seven large icons.
    fun tall(): List<Slot> = buildList {
        for (cell in 0 until DOUBLE_LARGE) {
            add(Slot((cell % GRID_TWO) * QUARTER, (cell / GRID_TWO) * QUARTER, QUARTER, true))
        }
        for (y in 0 until GRID_TWO) {
            for (x in 0 until GRID_TWO) add(Slot(TALL_CORNER_X + x * EIGHTH, BIG_CORNER + y * EIGHTH, EIGHTH, false))
        }
    }

    // A big tile is two double ones one over the other: a square of four by four cells of a quarter, the last
    // cell a corner of four small icons, so fifteen large icons.
    fun big(): List<Slot> = buildList {
        for (cell in 0 until BIG_LARGE) add(Slot((cell % CELLS) * QUARTER, (cell / CELLS) * QUARTER, QUARTER, true))
        for (y in 0 until GRID_TWO) {
            for (x in 0 until GRID_TWO) add(Slot(BIG_CORNER + x * EIGHTH, BIG_CORNER + y * EIGHTH, EIGHTH, false))
        }
    }

    // A strip is one row: [count] large icons across its whole width, each as large as the strip is high.
    fun strip(count: Int): List<Slot> = List(count) { Slot(it.toFloat(), 0f, 1f, true) }

    // A strip for [apps] apps: with more than it has places, its last place is a corner of four small icons, as the
    // other tiles have, rather than a "+N" (the audit of the 1.6 test build: the count told little and took an icon).
    fun strip(count: Int, apps: Int): List<Slot> {
        if (apps <= count || count < GRID_TWO) return strip(count)
        val last = (count - 1).toFloat()
        val small = HALF
        val corner = (0 until GRID_TWO).flatMap { y ->
            (0 until GRID_TWO).map { x -> Slot(last + x * small, y * small, small, false) }
        }
        return strip(count - 1) + corner
    }

    // Large icons side by side in one row, as a strip and a half tile have them.
    fun isRow(slots: List<Slot>): Boolean =
        slots.size >= GRID_TWO && slots.all { it.large && it.y == 0f && it.size == 1f }

    // A half tile is a normal one's width and half its height: two large icons in a row, each as large as the tile
    // is high. Of just three, the third is not left out: one large and two of half its size beside it, all launching.
    fun half(apps: Int = 0): List<Slot> = if (apps == HALF_THREE) {
        listOf(Slot(0f, 0f, 1f, true), Slot(1f, QUARTER, HALF, true), Slot(1f + HALF, QUARTER, HALF, true))
    } else {
        strip(GRID_TWO)
    }

    // How many heights of the card the icons run across: 1 for a square tile, 2 for a double one.
    fun contentWidth(slots: List<Slot>): Float = slots.maxOfOrNull { it.x + it.size } ?: 1f

    // A small tile keeps a strip along its top for its name, [SMALL_NAME] of its height, and under it is a 2 by 2 of
    // small icons.
    fun small(): List<Slot> = buildList {
        val cell = (1f - SMALL_NAME) / GRID_TWO
        for (y in 0 until GRID_TWO) {
            for (x in 0 until GRID_TWO) add(Slot(x * cell, SMALL_NAME + y * cell, cell, false))
        }
    }

    // A small tile of one or two apps: under its name, one large icon in the middle, or two side by side, each a
    // half of the card. Large, so a tap launches the app, as on any other tile; a tap beside them opens the category.
    fun smallFew(apps: Int): List<Slot> {
        val room = 1f - SMALL_NAME
        return if (apps == 1) {
            listOf(Slot(0f, SMALL_NAME + (room - FEW_ONE) / 2f, FEW_ONE, true))
        } else {
            val y = SMALL_NAME + (room - HALF) / 2f
            listOf(Slot(0f, y, HALF, true), Slot(HALF, y, HALF, true))
        }
    }

    // The share of the card's height the icons leave free along its top, for the name inside the card: no more than
    // a small tile's strip, as the large icons of a small tile of one or two apps stand a little lower.
    fun nameShare(slots: List<Slot>): Float = minOf(slots.minOfOrNull { it.y } ?: 0f, SMALL_NAME)

    fun largeCount(slots: List<Slot>): Int = slots.count { it.large }

    fun miniCount(slots: List<Slot>): Int = slots.count { !it.large }

    // The quarter cells of the card, row by row, but those [skip] says are taken.
    private fun miniCells(skip: (Int, Int) -> Boolean): List<Slot> = buildList {
        for (y in 0 until CELLS) {
            for (x in 0 until CELLS) {
                if (!skip(x, y)) add(Slot(x * QUARTER, y * QUARTER, QUARTER, false))
            }
        }
    }

    private fun grid(size: Float, count: Int, large: Boolean): List<Slot> = buildList {
        for (y in 0 until count) {
            for (x in 0 until count) add(Slot(x * size, y * size, size, large))
        }
    }
}
