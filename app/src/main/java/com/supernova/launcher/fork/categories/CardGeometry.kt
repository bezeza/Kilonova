package com.supernova.launcher.fork.categories

// Where a tile card's parts lie, for the layout its slots ask: a square tile, a
// double one (two tiles wide, one high) or a tall one (one wide, two high).
// Plain arithmetic on the card's size, so the card only has to place what this
// says.
internal class CardGeometry(private val slots: () -> List<TileSlots.Slot>, private val gap: () -> Int) {

    // How many heights of the card the icons run across: 1, 2 for a double tile, a half for a tall one.
    private fun content(): Float = TileSlots.contentWidth(slots())

    // A small tile's icons run a little under one height across (its name takes a strip on top), and it is still
    // square: only a layout that runs about half a height across is a tall tile.
    fun height(width: Int): Int = when {
        content() > STRIP_CONTENT_MIN -> width / content().toInt() - gap()
        content() > 1f -> TileGeometry.doubleHeight(width, gap())
        content() < TALL_CONTENT_MAX -> TileGeometry.tallHeight(width, gap())
        else -> width
    }

    // A share of the shorter side, so a tall tile pads as a normal one does.
    fun padding(width: Int, height: Int): Int = (minOf(width, height) * PADDING_SHARE).toInt()

    // The length the slots' fractions are of: what the card's height leaves, or less if the icons would not
    // fit across.
    fun reference(width: Int, height: Int): Int {
        val pad = padding(width, height)
        return minOf(height - 2 * pad, ((width - 2 * pad) / content()).toInt())
    }

    // Where the icons start across and down: their run is centred in the card.
    fun left(width: Int, height: Int): Int = (width - (content() * reference(width, height)).toInt()) / 2

    fun top(width: Int, height: Int): Int = (height - reference(width, height)) / 2

    // A row of icons (a strip, a half tile) only: the icons, drawn at [fill] of their slots, spread over the whole
    // width with the same room before, between and after them, so the card's ends are not wider than the gaps.
    fun isRow(): Boolean = TileSlots.isRow(slots())

    // Where [slot]'s square starts across. In a row the icons are spread evenly (see [isRow]); anywhere else, and for
    // the lone app of a card, its run of slots is centred as [left] says.
    fun slotLeft(slot: TileSlots.Slot, width: Int, height: Int, fill: Float): Int {
        val ref = reference(width, height)
        val all = slots()
        val index = all.indexOf(slot)
        if (!isRow() || index < 0) return left(width, height) + (slot.x * ref).toInt()
        val icon = ref * fill
        val room = (width - all.size * icon) / (all.size + 1)
        return (room + index * (icon + room) - (ref - icon) / 2).toInt()
    }

    // The corner of small icons has a target of its own where three or more large icons stand beside it
    // (the usual tile, the double, the tall and the big one); in the others a tap off an icon is the card's.
    fun cornerTarget(width: Int, height: Int): TileGeometry.Rect? {
        val corner = slots().filter { !it.large }
        if (TileSlots.largeCount(slots()) < CategoryLayout.LARGE_SLOTS || corner.isEmpty()) return null
        val ref = reference(width, height)
        val left = left(width, height) + (corner.minOf { it.x } * ref).toInt()
        val top = top(width, height) + (corner.minOf { it.y } * ref).toInt()
        // The smallest of the launching cells, so the target does not cover a small one beside a large one.
        val cell = (slots().filter { it.large }.minOf { it.size } * ref).toInt()
        return TileGeometry.cornerTarget(left, top, width, height, cell)
    }

    private companion object {
        const val PADDING_SHARE = 0.07f
        const val TALL_CONTENT_MAX = 0.6f

        // More icons across than a double tile's two heights: a strip, one row as high as an icon is wide.
        const val STRIP_CONTENT_MIN = 2.5f
    }
}
