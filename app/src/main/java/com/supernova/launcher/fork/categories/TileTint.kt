package com.supernova.launcher.fork.categories

import android.content.Context
import android.graphics.drawable.Drawable
import com.supernova.launcher.fork.tabs.ColourCode
import com.supernova.launcher.fork.tabs.TabColour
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

    private const val WHITE = 0xFFFFFF
    private const val BLACK = 0
    private const val BYTE = 0xFF
    private const val SOLID = 60
    private const val DARK_TEXT = 0x1B1B1B
    private const val ALPHA_SHIFT = 24
    private const val OPAQUE = 0xFF shl ALPHA_SHIFT
    private const val BACKDROP_TINT = 0.35f

    fun of(key: String): Tint? = all.firstOrNull { it.key == key }

    // What a colour of the palette is called, null for a shade or a typed one.
    fun name(context: Context, rgb: Int): String? = when (rgb) {
        WHITE -> context.getString(R.string.fork_tint_white)
        BLACK -> context.getString(R.string.fork_tint_black)
        else -> all.firstOrNull { it.rgb == rgb }?.let { context.getString(it.label) }
    }

    // The card's colour for [key], or [usual] when the category has none of its own.
    fun cardColor(key: String, usual: Int): Int = rgb(key)?.let { own ->
        own or (percent(key) * BYTE / ColourCode.FULL shl ALPHA_SHIFT)
    } ?: usual

    // The card's opacity, in percent.
    fun percent(key: String): Int = ColourCode.opacity(key) ?: ColourCode.usualPercent(ColourCode.pattern(key) != null)

    // What is written on a card of [key]: [usual], but on one solid enough to hide what is behind, black or white by
    // how light the colour is, else white names vanish on a white tile.
    fun textOn(key: String, usual: Int): Int {
        val rgb = rgb(key)
        if (rgb == null || percent(key) < SOLID) return usual
        val light = CategoryTint.shadowColor(rgb) and WHITE == BLACK
        return if (light) OPAQUE or DARK_TEXT else OPAQUE or WHITE
    }

    // A stored value is one of the named colours above or a code from the palette ("#rrggbb", maybe with a finish).
    fun rgb(value: String): Int? = of(value)?.rgb ?: TabColour.parse(value)

    // An open category's backdrop [plain] tinted with the category's colour, as see-through as before.
    fun backdrop(plain: Int, value: String): Int {
        val picked = ColourCode.back(value) ?: rgb(value)
        val own = picked.takeUnless { value.endsWith(TabColour.TILE_ONLY) } ?: return plain
        return (plain and OPAQUE) or TabColour.mix(plain and WHITE, own, BACKDROP_TINT)
    }

    // The backdrop with the tile's pattern on it, or null where a plain colour does. [above]: how much of the
    // pattern lies over this piece, so that two pieces one under the other join.
    fun patterned(context: Context, plain: Int, value: String, above: Int = 0): Drawable? {
        val colour = backdrop(plain, value)
        val tile = ColourCode.tile(context, value, colour and WHITE)
            .takeUnless { value.endsWith(TabColour.TILE_ONLY) }
        return tile?.let { TiledBackdrop(it, colour ushr ALPHA_SHIFT, above) }
    }

    // [value] as the palette takes it.
    fun code(value: String): String = of(value)?.let { TabColour.hex(it.rgb) } ?: value

    // What a stored value reads as: a colour, or none.
    fun read(value: String): String = if (rgb(value) == null) NONE else value
}
