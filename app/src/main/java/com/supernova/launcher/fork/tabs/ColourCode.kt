package com.supernova.launcher.fork.tabs

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import com.supernova.launcher.fork.dock.DockPattern
import com.supernova.launcher.fork.finish.Finish

// What a stored colour can carry after its "#rrggbb": ":g" a finish, "%60" its opacity, "*waves" a pattern, and
// TabColour.TILE_ONLY at the end.
internal object ColourCode {
    private const val OPACITY = '%'
    private const val PATTERN = '*'
    const val MARKS = ":%*!"
    const val FULL = 100
    private const val KEPT = 32
    // A few only: every step of a finger over the wheel is a new colour.
    private val tiles = LruCache<Pair<DockPattern, Int>, Bitmap>(KEPT)

    // In percent, null for the usual.
    fun opacity(code: String): Int? =
        code.substringAfter(OPACITY, "").takeWhile { it.isDigit() }.toIntOrNull()?.coerceIn(0, FULL)

    fun pattern(code: String): DockPattern? {
        val key = code.substringAfter(PATTERN, "").takeWhile { it !in MARKS }
        return DockPattern.entries.firstOrNull { it.key == key }
    }

    // One repeating tile of [code]'s pattern, drawn in the colour [rgb].
    fun tile(context: Context, code: String, rgb: Int): Bitmap? = pattern(code)?.let {
        tiles.get(it to rgb) ?: it.tile(context, rgb).also { made -> tiles.put(it to rgb, made) }
    }

    fun write(rgb: Int, finish: Finish?, opacity: Int?, pattern: DockPattern?, tileOnly: Boolean): String = listOf(
        TabColour.hex(rgb),
        finish?.let { "${TabColour.MARK}${it.code}" },
        opacity?.let { "$OPACITY$it" },
        pattern?.let { "$PATTERN${it.key}" },
        TabColour.TILE_ONLY.takeIf { tileOnly }
    ).filterNotNull().joinToString("")
}
