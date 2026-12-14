package com.supernova.launcher.fork.categories

import com.supernova.launcher.R

// A category's own colour for its tile, picked by name from a short list, so the stored value stays readable and an
// unknown one (from a newer build) is the usual tint. The card is the colour at [ALPHA], over the drawer or the
// wallpaper; the icons and the text on it keep their own colours.
internal object TileTint {

    class Tint(val key: String, val rgb: Int, val label: Int)

    // The usual tint, the drawer's own (CategoryTint).
    const val NONE = ""

    @Suppress("MagicNumber") // The colours, each beside its name.
    val all: List<Tint> = listOf(
        Tint("red", 0xEF5350, R.string.fork_tint_red),
        Tint("orange", 0xFFA726, R.string.fork_tint_orange),
        Tint("amber", 0xFFCA28, R.string.fork_tint_amber),
        Tint("green", 0x66BB6A, R.string.fork_tint_green),
        Tint("teal", 0x26A69A, R.string.fork_tint_teal),
        Tint("blue", 0x42A5F5, R.string.fork_tint_blue),
        Tint("purple", 0xAB47BC, R.string.fork_tint_purple),
        Tint("pink", 0xEC407A, R.string.fork_tint_pink),
        Tint("gray", 0x9E9E9E, R.string.fork_tint_gray)
    )

    private const val ALPHA = 0x73
    private const val ALPHA_SHIFT = 24

    fun of(key: String): Tint? = all.firstOrNull { it.key == key }

    // The card's colour for [key], or [usual] when the category has none of its own.
    fun cardColor(key: String, usual: Int): Int = of(key)?.let { it.rgb or (ALPHA shl ALPHA_SHIFT) } ?: usual

    // What a stored value reads as: a known colour, or none.
    fun read(value: String): String = of(value)?.key ?: NONE
}
