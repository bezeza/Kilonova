package com.supernova.launcher.fork.categories

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// How a category orders its apps, apart from the drawer's own sort: DRAWER
// follows the drawer (and a folder's manual order, as before), MANUAL the
// folder's members as stored, ALPHA by name, FREQUENCY by launches.
enum class CategorySort {
    DRAWER,
    MANUAL,
    ALPHA,
    FREQUENCY;

    companion object {
        fun fromName(name: String): CategorySort =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: DRAWER
    }
}

// The size of a category's tile: NORMAL is a square of two columns, WIDE two such
// tiles side by side, TALL two one over the other, LARGE four of them (two by two),
// SMALL one column, STRIP the whole width and half a normal tile high, HALF a normal tile's width and half its
// height (two columns by one row). New sizes come last, so a backup from
// before them still reads (and an older build reads an unknown one as NORMAL).
enum class CategorySize {
    NORMAL,
    WIDE,
    SMALL,
    LARGE,
    TALL,
    STRIP,
    HALF;

    companion object {
        fun fromName(name: String): CategorySize =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NORMAL
    }
}

// One category's own settings. Anything not stored is the default, so a
// backup from before these existed reads as it always did.
data class CategoryOptions(
    val sort: CategorySort = CategorySort.DRAWER,
    // Off the tiles; the apps stay in search.
    val hidden: Boolean = false,
    val size: CategorySize = CategorySize.NORMAL,
    // How many large icons a normal tile has: 3, 2, 1 or 0 (all small), or [CategoryOptions.ONE_AND_FIVE].
    val large: Int = LARGE_DEFAULT,
    // The cell the tile was put in, the top left one of its footprint; null while it was never put anywhere, and
    // the tile then stands where the order of the folders puts it.
    val col: Int? = null,
    val row: Int? = null,
    // The apps chosen as the large icons, by key, in the order chosen. They lead the category whatever its sort, so
    // a sort by name or by launches keeps them; an app no longer in the category is passed over.
    val big: List<String> = emptyList(),
    // The tile's own colour, by its name in [TileTint]; empty for the usual tint.
    val tint: String = TileTint.NONE
) {
    val isDefault: Boolean
        get() = sort == CategorySort.DRAWER && !hidden && size == CategorySize.NORMAL && large == LARGE_DEFAULT &&
            col == null && row == null && big.isEmpty() && tint == TileTint.NONE

    // How many large icons the tile shows; a tile of small icons alone (SMALL, or a normal one with none) is
    // still given the usual three to choose, which it shows once it is made bigger.
    val bigSlots: Int
        get() = TileSlots.largeCount(TileSlots.of(this)).takeIf { it > 0 } ?: CategoryLayout.LARGE_SLOTS

    // [key] made a large icon: the first, the others moving down and the last of them going small if the tile has
    // no room for one more.
    fun withBig(key: String): CategoryOptions = copy(big = (listOf(key) + (big - key)).take(bigSlots))

    fun withoutBig(key: String): CategoryOptions = copy(big = big - key)

    // As the tile is shown: a category with no app takes one cell, not its own size, so it does not hold a whole
    // square of the page empty; one with a note instead of apps (Frequent while it collects launches) takes one row,
    // which the note fits. Only the showing changes: the stored size comes back with the first app.
    fun shownFor(empty: Boolean, note: Boolean = false): CategoryOptions = when {
        !empty -> this
        note -> copy(size = CategorySize.STRIP)
        else -> copy(size = CategorySize.SMALL)
    }

    companion object {
        const val LARGE_DEFAULT = 3

        // One large icon with five cells round it, in a grid of three by three. Not a count: the next free number
        // of the field, so an older build reads it as the default.
        const val ONE_AND_FIVE = 6

        // What a normal tile has: 3, 2, 1 or no large icons, or one and five. A strip has 4, 5 or 6 (STRIP_CHOICES),
        // kept in the same field: a normal tile reads them as 3, a strip reads anything else as 4.
        val LARGE_CHOICES = listOf(ONE_AND_FIVE, 3, 2, 1, 0)
        val STRIP_CHOICES = listOf(4, 5, STRIP_SIX)

        // A strip of six icons. Not 6, which a normal tile reads as one and five: the next free number, so a normal
        // tile reads it as three large icons and an older build as the default (a strip of four).
        const val STRIP_SIX = 7
        private const val SIX = 6
        private const val MOST = STRIP_SIX

        // The layout a normal tile has for the stored [value].
        fun normalLayout(value: Int): Int =
            if (value == ONE_AND_FIVE) value else minOf(value, CategoryLayout.LARGE_SLOTS)

        // Anything but 0 to 7 (a normal tile's or a strip's) or 10 to 14 (a big tile's) is the default.
        fun largeOrDefault(value: Int): Int =
            if (value in 0..MOST || value in BIG_BASE..BIG_MOST) value else LARGE_DEFAULT

        // A wide, a tall or a big tile's icons of two by two cells, kept in the same field from [BIG_BASE] up: 10 is
        // none chosen, 11 one, 12 two, 14 four. Anything else (a normal tile's 3 by default) reads as none, so a big
        // tile from before stays as it was, and an older build reads these as the default.
        const val BIG_BASE = 10
        private const val BIG_MOST = 14
        private const val BIG_FOUR = 4

        // What a wide, a tall and a big tile offer; nothing for the other sizes.
        fun bigChoices(size: CategorySize): List<Int> = when (size) {
            CategorySize.WIDE, CategorySize.TALL -> listOf(0, 1, 2)
            CategorySize.LARGE -> listOf(0, 1, 2, BIG_FOUR)
            else -> emptyList()
        }.map { BIG_BASE + it }

        // The icons of two by two cells the stored [value] asks for: none unless it is one of a big tile's.
        fun bigCount(value: Int): Int = if (value in BIG_BASE..BIG_MOST) value - BIG_BASE else 0

        // The choice of [size] the stored [value] shows as set: the largest it offers that is no more than asked.
        fun bigShown(size: CategorySize, value: Int): Int =
            bigChoices(size).lastOrNull { it - BIG_BASE <= bigCount(value) } ?: BIG_BASE

        // The stored value of a strip's choice: one of [STRIP_CHOICES], or four.
        fun stripValue(value: Int): Int = if (value in STRIP_CHOICES) value else STRIP_CHOICES.first()

        // The large icons a strip has: six or five if so chosen, else four.
        fun stripCount(value: Int): Int = stripValue(value).let { if (it == STRIP_SIX) SIX else it }
    }
}

// A tile put in a cell, and given another size if [size] is not null; [plain] takes its colour and icon layout back
// to a new category's.
class TileChange(val size: CategorySize?, val col: Int, val row: Int, val plain: Boolean = false)

@Serializable
@Suppress("LongParameterList") // One field for each option a category stores.
internal class StoredOptions(
    val sort: String = "",
    val hidden: Boolean = false,
    val size: String = "",
    val large: Int = CategoryOptions.LARGE_DEFAULT,
    // -1: no cell. Written only for a tile that has one; an older build leaves these keys alone.
    val col: Int = NO_CELL,
    val row: Int = NO_CELL,
    // Written only when some are chosen; an older build ignores the key.
    val big: List<String> = emptyList(),
    // Written only for a tile with a colour of its own; an older build ignores the key.
    val tint: String = ""
)

private const val NO_CELL = -1

// The options of every category in one preference, a JSON object by the
// folder's id: `{"Ігри":{"sort":"ALPHA","hidden":true}}`. DrawerGroup, and so
// the stored groups, are not touched. A value that cannot be read is no options.
object CategoryOptionsStore {

    // The strip of the newest installs is no folder, but it has a size and a cell of its own.
    const val RECENT_KEY = "fork:recent"
    // The Frequent tile is no folder either: it keeps its size and cell the same way.
    private val KEPT_KEYS = setOf(RECENT_KEY, com.supernova.launcher.fork.frequent.FrequentTile.ID)

    private val json = Json { ignoreUnknownKeys = true }

    fun decode(raw: String): Map<String, CategoryOptions> {
        val stored = if (raw.isBlank()) null else parse(raw)
        return stored?.mapValues { (_, v) ->
            val large = CategoryOptions.largeOrDefault(v.large)
            val placed = v.col >= 0 && v.row >= 0
            CategoryOptions(
                CategorySort.fromName(v.sort), v.hidden, CategorySize.fromName(v.size), large,
                v.col.takeIf { placed }, v.row.takeIf { placed }, v.big.distinct(), TileTint.read(v.tint)
            )
        } ?: emptyMap()
    }

    private fun parse(raw: String): Map<String, StoredOptions>? =
        runCatching { json.decodeFromString<Map<String, StoredOptions>>(raw) }.getOrNull()

    // Defaults are not written, so a category set back to them leaves no trace.
    fun encode(options: Map<String, CategoryOptions>): String {
        // The row of the newest installs and the Frequent tile keep their entries whatever they hold: their default
        // sizes are not a category's.
        val stored = options.filter { (id, v) -> !v.isDefault || id in KEPT_KEYS }
            .mapValues { (_, v) ->
                StoredOptions(
                    v.sort.name, v.hidden, v.size.name, v.large, v.col ?: NO_CELL, v.row ?: NO_CELL, v.big, v.tint
                )
            }
        return if (stored.isEmpty()) "" else json.encodeToString(stored)
    }

    // [raw] with every tile in [changes] given its new cell (and size, where one is given) in one go, and the
    // categories that are gone (not in [existing]) dropped.
    fun updateTiles(raw: String, changes: Map<String, TileChange>, existing: Collection<String>): String {
        val all = decode(raw).toMutableMap()
        changes.forEach { (id, change) ->
            val stored = all[id] ?: CategoryOptions()
            val now = if (change.plain) {
                stored.copy(tint = TileTint.NONE, large = CategoryOptions.LARGE_DEFAULT)
            } else {
                stored
            }
            all[id] = now.copy(size = change.size ?: now.size, col = change.col, row = change.row)
        }
        return encode(all.filterKeys { it in changes || it in existing || it in KEPT_KEYS })
    }

    // [raw] with category [id] changed by [change], and the categories that are
    // gone (not in [existing]) dropped.
    fun update(
        raw: String,
        id: String,
        existing: Collection<String>,
        change: (CategoryOptions) -> CategoryOptions
    ): String {
        val all = decode(raw).toMutableMap()
        all[id] = change(all[id] ?: CategoryOptions())
        return encode(all.filterKeys { it == id || it in existing || it in KEPT_KEYS })
    }
}
