package com.supernova.launcher.fork.categories

import android.content.Context
import com.supernova.launcher.R

// The sizes and the layouts a tile's menu offers, in the drawer and on the home screen alike.
@Suppress("MagicNumber") // The numbers are counts of large icons, each beside its picture and name.
internal object TileChoices {

    private val LARGE_ICONS = mapOf(
        0 to R.drawable.ic_fork_large_0, 1 to R.drawable.ic_fork_large_1, 2 to R.drawable.ic_fork_large_2,
        3 to R.drawable.ic_fork_large_3, 4 to R.drawable.ic_fork_strip_4, 5 to R.drawable.ic_fork_strip_5,
        CategoryOptions.STRIP_SIX to R.drawable.ic_fork_strip_6,
        CategoryOptions.ONE_AND_FIVE to R.drawable.ic_fork_large_one_five
    )
    private val LARGE_LABELS = mapOf(
        0 to R.string.fork_menu_large_0, 1 to R.string.fork_menu_large_1, 2 to R.string.fork_menu_large_2,
        3 to R.string.fork_menu_large_3, 4 to R.string.fork_menu_strip_4, 5 to R.string.fork_menu_strip_5,
        CategoryOptions.STRIP_SIX to R.string.fork_menu_strip_6,
        CategoryOptions.ONE_AND_FIVE to R.string.fork_menu_one_five
    )

    // The pictures of a wide, a tall and a big tile's choices, in the order [CategoryOptions.bigChoices] gives them.
    private val BIG_ICONS = mapOf(
        CategorySize.WIDE to listOf(
            R.drawable.ic_fork_wide_big_0, R.drawable.ic_fork_wide_big_1, R.drawable.ic_fork_wide_big_2
        ),
        CategorySize.TALL to listOf(
            R.drawable.ic_fork_tall_big_0, R.drawable.ic_fork_tall_big_1, R.drawable.ic_fork_tall_big_2
        ),
        CategorySize.LARGE to listOf(
            R.drawable.ic_fork_large_big_0, R.drawable.ic_fork_large_big_1, R.drawable.ic_fork_large_big_2,
            R.drawable.ic_fork_large_big_4
        )
    )
    private val BIG_LABELS = mapOf(
        0 to R.string.fork_menu_large_0, 1 to R.string.fork_menu_large_1, 2 to R.string.fork_menu_large_2,
        4 to R.string.fork_menu_large_4
    )

    // Smallest to largest by area, so the eye can follow the row: 1, 2, 4, 4, 8, 8, 16 cells.
    fun sizes(context: Context): List<SizeChoice> = listOf(
        Triple(CategorySize.SMALL, R.drawable.ic_fork_size_small, R.string.fork_menu_size_small),
        Triple(CategorySize.HALF, R.drawable.ic_fork_size_half, R.string.fork_menu_size_half),
        Triple(CategorySize.NORMAL, R.drawable.ic_fork_size_normal, R.string.fork_menu_size_normal),
        Triple(CategorySize.STRIP, R.drawable.ic_fork_size_strip, R.string.fork_menu_size_strip),
        Triple(CategorySize.TALL, R.drawable.ic_fork_size_tall, R.string.fork_menu_size_tall),
        Triple(CategorySize.WIDE, R.drawable.ic_fork_size_wide, R.string.fork_menu_size_wide),
        Triple(CategorySize.LARGE, R.drawable.ic_fork_size_large, R.string.fork_menu_size_large)
    ).map { (size, icon, label) -> SizeChoice(size, icon, context.getString(label)) }

    // How a tile lays out its icons: how many of them are large. A normal tile (3, 2, 1, none, or one and five), a
    // strip (4, 5 or 6 icons) and a wide, tall or big one (none, 1, 2, or 4 icons of two by two cells) have a choice;
    // the small and the half tile have one layout.
    fun layouts(context: Context, options: CategoryOptions, onPick: (Int) -> Unit): LayoutRow {
        val big = CategoryOptions.bigChoices(options.size)
        if (big.isNotEmpty()) return bigLayouts(context, options, big, onPick)
        val counts = when (options.size) {
            CategorySize.NORMAL -> CategoryOptions.LARGE_CHOICES.reversed()
            CategorySize.STRIP -> CategoryOptions.STRIP_CHOICES
            else -> emptyList()
        }
        val current = if (options.size == CategorySize.STRIP) {
            CategoryOptions.stripValue(options.large)
        } else {
            CategoryOptions.normalLayout(options.large)
        }
        val choices = counts.map { count ->
            LayoutChoice(count, LARGE_ICONS.getValue(count), context.getString(LARGE_LABELS.getValue(count)))
        }
        return if (choices.isEmpty()) LayoutRow.NONE else LayoutRow(choices, current, onPick)
    }

    private fun bigLayouts(context: Context, options: CategoryOptions, values: List<Int>, onPick: (Int) -> Unit) =
        LayoutRow(
            values.mapIndexed { index, value ->
                val label = BIG_LABELS.getValue(CategoryOptions.bigCount(value))
                LayoutChoice(value, BIG_ICONS.getValue(options.size)[index], context.getString(label))
            },
            CategoryOptions.bigShown(options.size, options.large),
            onPick
        )
}
