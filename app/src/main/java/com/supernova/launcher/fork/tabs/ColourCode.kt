package com.supernova.launcher.fork.tabs

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import com.supernova.launcher.fork.dock.DockPattern
import com.supernova.launcher.fork.finish.Finish

// What a stored colour can carry after its "#rrggbb": ":g" a finish, "%60" its opacity, "*waves" a pattern, and
// at the end "^rrggbb" the open category's own colour or TabColour.TILE_ONLY for none.
internal object ColourCode {
    private const val OPACITY = '%'
    private const val PATTERN = '*'
    private const val BACK = '^'
    const val MARKS = ":%*!^"
    const val FULL = 100
    private const val KEPT = 32
    private const val USUAL = 45
    // A pattern at the usual opacity can hardly be seen.
    private const val PATTERNED = 70
    // A few only: every step of a finger over the wheel is a new colour.
    private val tiles = LruCache<Pair<DockPattern, Int>, Bitmap>(KEPT)

    // In percent, null for the usual.
    fun opacity(code: String): Int? =
        code.substringAfter(OPACITY, "").takeWhile { it.isDigit() }.toIntOrNull()?.coerceIn(0, FULL)

    fun pattern(code: String): DockPattern? {
        val key = code.substringAfter(PATTERN, "").takeWhile { it !in MARKS }
        return DockPattern.entries.firstOrNull { it.key == key }
    }

    // A card's opacity in percent while none was picked.
    fun usualPercent(patterned: Boolean): Int = if (patterned) PATTERNED else USUAL

    // The open category's own colour, null while it has none of its own.
    fun back(code: String): Int? = TabColour.parse(code.substringAfter(BACK, ""))

    fun backCode(rgb: Int): String = BACK + TabColour.hex(rgb)

    // One repeating tile of [code]'s pattern, drawn in the colour [rgb].
    fun tile(context: Context, code: String, rgb: Int): Bitmap? = pattern(code)?.let {
        tiles.get(it to rgb) ?: it.tile(context, rgb).also { made -> tiles.put(it to rgb, made) }
    }

    fun write(rgb: Int, finish: Finish?, opacity: Int?, pattern: DockPattern?, behind: String): String = listOf(
        TabColour.hex(rgb),
        finish?.let { "${TabColour.MARK}${it.code}" },
        opacity?.let { "$OPACITY$it" },
        pattern?.let { "$PATTERN${it.key}" },
        behind
    ).filterNotNull().joinToString("")
}
