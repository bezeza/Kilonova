package com.supernova.launcher.fork.categories

// Where a tile's menu goes so that it does not lie over the tile's arc. Plain arithmetic, so it can be tested.
internal object MenuSpot {

    // A box on the screen: left, top, right and bottom edges.
    data class Box(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        fun meets(other: Box): Boolean =
            left < other.right && other.left < right && top < other.bottom && other.top < bottom

        // The smallest box that holds this one and [other].
        fun with(other: Box): Box = Box(
            minOf(left, other.left), minOf(top, other.top), maxOf(right, other.right), maxOf(bottom, other.bottom)
        )
    }

    // The screen the menu must stay inside, and how far it keeps from what it avoids. [top] is where the room begins:
    // the system keeps a window below the status bar, so a menu asked higher lands lower than asked, over the corner.
    class Room(val width: Int, val height: Int, val margin: Int, val gap: Int, val top: Int = margin)

    // The left edge of a menu [menu] wide, centred on the finger at [touch] and kept on the screen. One with no room
    // for both margins starts at the left one.
    fun leftFor(touch: Int, menu: Int, screen: Int, margin: Int): Int =
        (touch - menu / 2).coerceIn(margin, maxOf(margin, screen - menu - margin))

    // How high a menu may be so that [place] can keep it off [avoid]: its own height where that already works, else
    // what the roomier side of [avoid] has, for the menu to scroll in. Under [least] it is no menu, so then its own.
    fun heightFor(want: Box, avoid: Box?, room: Room, least: Int): Int {
        val height = want.bottom - want.top
        val covered = avoid?.takeIf { !clears(want, it, room) } ?: return height
        val above = covered.top - room.gap - room.top
        val below = room.height - room.margin - room.gap - covered.bottom
        val side = maxOf(above, below)
        return if (side >= least) minOf(side, height) else height
    }

    // True when [place] has a spot for the menu that leaves [avoid] uncovered.
    fun clears(want: Box, avoid: Box, room: Room): Boolean {
        val (x, y) = place(want, avoid, room)
        return !Box(x, y, x + want.right - want.left, y + want.bottom - want.top).meets(avoid)
    }

    // The corner of the menu that was meant to fill the box [want]: there if it keeps clear of [avoid], else above or
    // below it, else to its left; else where it was meant to go.
    fun place(want: Box, avoid: Box?, room: Room): Pair<Int, Int> {
        val x = want.left
        val y = want.top
        val menuW = want.right - want.left
        val menuH = want.bottom - want.top
        val spot = x to y
        if (avoid == null || !want.meets(avoid)) return spot
        val above = avoid.top - room.gap - menuH
        val below = avoid.bottom + room.gap
        val left = avoid.left - room.gap - menuW
        return when {
            above >= room.top -> x to above
            below + menuH <= room.height - room.margin -> x to below
            left >= room.margin -> left to y
            else -> spot
        }
    }
}
