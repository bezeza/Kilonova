package com.supernova.launcher.fork.categories

// The place of the only app of a tile: large, in the middle of the room the layout's icons take, so one app does not
// sit alone in a corner. The tile keeps its shape, which its slots still give.
internal object LoneSlot {

    // Of the shorter side of that room.
    private const val SHARE = 0.75f

    // No more than twice the layout's own largest icon, or one app on a big tile would be huge.
    private const val GROWTH = 2f

    // Where a card's large icons go, and its small ones.
    fun places(slots: List<TileSlots.Slot>, alone: Boolean): Pair<List<TileSlots.Slot>, List<TileSlots.Slot>> =
        (if (alone) listOf(of(slots)) else slots).partition { it.large }

    fun of(slots: List<TileSlots.Slot>): TileSlots.Slot {
        val width = TileSlots.contentWidth(slots)
        val top = TileSlots.nameShare(slots)
        val height = (slots.maxOfOrNull { it.y + it.size } ?: 1f) - top
        val largest = slots.filter { it.large }.maxOfOrNull { it.size }
        var size = minOf(width, height) * SHARE
        if (largest != null) size = maxOf(largest, minOf(size, largest * GROWTH))
        // A layout with no large place keeps its app in a small one, so a tap does what it did.
        return TileSlots.Slot((width - size) / 2f, top + (height - size) / 2f, size, largest != null)
    }
}
