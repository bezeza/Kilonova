package com.supernova.launcher.fork.categories

import com.supernova.launcher.fork.menus.setRows
import com.supernova.launcher.fork.menus.DialogRow
import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.fork.tabs.ColourKind
import com.supernova.launcher.fork.tabs.ColourPicker
import com.supernova.launcher.fork.tabs.TabColour

// A category that is off the tiles, to bring back.
class HiddenCategory(val id: String, val name: String)

// What the options sheet does when a row is picked.
internal class OptionsHandlers(
    val onSort: (CategorySort) -> Unit,
    val onSize: (CategorySize) -> Unit,
    val onLarge: (Int) -> Unit,
    val onHide: () -> Unit,
    val onFolderMenu: () -> Unit,
    val onTint: (String) -> Unit = {}
)

// The sheet a long press on a tile opens: the category's own settings, and
// the folder's usual menu one row away.
internal object CategoryOptionsDialog {

    private enum class Row { TINT, SORT, SIZE, LARGE, HIDE, FOLDER }

    // [fromTile]: opened from the tile's menu, which has the sizes, the large icons and the folder itself.
    fun show(
        context: Context,
        name: String,
        options: CategoryOptions,
        handlers: OptionsHandlers,
        fromTile: Boolean = false
    ) {
        // The number of large icons is a normal tile's, a strip's and a big one's: a half tile is a row, a small one
        // all small icons.
        val rows = Row.entries.filter {
            it != Row.LARGE || options.size != CategorySize.HALF && options.size != CategorySize.SMALL
        }.filterNot { fromTile && (it == Row.SIZE || it == Row.LARGE || it == Row.FOLDER) }
        MaterialAlertDialogBuilder(context)
            .setTitle(name)
            .setRows(rows.map { row(context, it, options) }) { open(context, name, options, handlers, rows[it]) }
            .show()
    }

    private fun open(context: Context, name: String, options: CategoryOptions, handlers: OptionsHandlers, row: Row) {
        when (row) {
            Row.SORT -> {
                val choice = Choice(CategorySort.entries, options.sort, ::sortLabel)
                pick(context, name, choice, handlers.onSort)
            }
            Row.SIZE -> {
                val choice = Choice(CategorySize.entries, options.size, ::sizeLabel)
                pick(context, name, choice, handlers.onSize)
            }
            Row.LARGE -> {
                val values = when (options.size) {
                    CategorySize.STRIP -> CategoryOptions.STRIP_CHOICES
                    CategorySize.NORMAL -> CategoryOptions.LARGE_CHOICES
                    else -> CategoryOptions.bigChoices(options.size)
                }
                val choice = Choice(values, shownLarge(options), ::largeLabel)
                pick(context, name, choice, handlers.onLarge)
            }
            Row.TINT -> ColourPicker.show(
                context, context.getString(R.string.fork_tile_tint, name), TileTint.code(options.tint),
                kind = ColourKind.TILE, picked = handlers.onTint
            )
            Row.HIDE -> handlers.onHide()
            Row.FOLDER -> handlers.onFolderMenu()
        }
    }

    private fun row(context: Context, row: Row, options: CategoryOptions): DialogRow {
        fun made(title: Int, icon: Int, value: String? = null, dot: Int? = null) =
            DialogRow(context.getString(title), icon, value, dot)
        return when (row) {
            Row.TINT -> made(
                R.string.fork_opt_colour, R.drawable.ic_style_theme, tintName(context, options.tint),
                TileTint.rgb(options.tint)
            )
            Row.SORT -> made(R.string.fork_opt_sort, R.drawable.ic_menu_sort, sortLabel(context, options.sort))
            Row.SIZE -> made(R.string.fork_opt_size, R.drawable.ic_menu_resize, sizeLabel(context, options.size))
            Row.LARGE -> made(
                R.string.fork_opt_large, R.drawable.ic_fork_large_big_1, largeLabel(context, shownLarge(options))
            )
            Row.HIDE -> made(R.string.fork_hide_category, R.drawable.ic_menu_hide)
            Row.FOLDER -> made(R.string.fork_folder_menu, R.drawable.ic_fork_apps_add)
        }
    }

    private fun tintName(context: Context, key: String): String =
        TileTint.rgb(key)?.let { TileTint.name(context, it) ?: TabColour.hex(it) }
            ?: context.getString(R.string.fork_tint_none)

    fun showHidden(context: Context, hidden: List<HiddenCategory>, onShow: (String) -> Unit) {
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.fork_show_again)
            .setRows(hidden.map { DialogRow(it.name, R.drawable.ic_folder) }) { onShow(hidden[it].id) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    // What a single-choice dialog offers: the values, the one now chosen and their labels.
    private class Choice<T>(val values: List<T>, val current: T, val labelOf: (Context, T) -> CharSequence)

    private fun <T> pick(context: Context, name: String, choice: Choice<T>, onPick: (T) -> Unit) {
        val rows = choice.values.map { DialogRow(choice.labelOf(context, it), picked = it == choice.current) }
        MaterialAlertDialogBuilder(context)
            .setTitle(name)
            .setRows(rows) { onPick(choice.values[it]) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun sizeLabel(context: Context, size: CategorySize): String = context.getString(
        when (size) {
            CategorySize.NORMAL -> R.string.fork_size_normal
            CategorySize.WIDE -> R.string.fork_size_wide
            CategorySize.STRIP -> R.string.fork_size_strip
            CategorySize.SMALL -> R.string.fork_size_small
            CategorySize.LARGE -> R.string.fork_size_large
            CategorySize.TALL -> R.string.fork_size_tall
            CategorySize.HALF -> R.string.fork_size_half
        }
    )

    // The choice a tile shows as set: a strip's own one, or the layout a normal tile reads from the field.
    private fun shownLarge(options: CategoryOptions): Int = when (options.size) {
        CategorySize.STRIP -> CategoryOptions.stripValue(options.large)
        CategorySize.WIDE, CategorySize.TALL, CategorySize.LARGE ->
            CategoryOptions.bigShown(options.size, options.large)
        else -> CategoryOptions.normalLayout(options.large)
    }

    private fun largeLabel(context: Context, count: Int): String = when (count) {
        0, CategoryOptions.BIG_BASE -> context.getString(R.string.fork_large_none)
        in CategoryOptions.BIG_BASE..Int.MAX_VALUE -> CategoryOptions.bigCount(count).toString()
        CategoryOptions.ONE_AND_FIVE -> context.getString(R.string.fork_large_one_five)
        CategoryOptions.STRIP_SIX -> CategoryOptions.stripCount(count).toString()
        else -> count.toString()
    }

    private fun sortLabel(context: Context, sort: CategorySort): String = context.getString(
        when (sort) {
            CategorySort.DRAWER -> R.string.fork_sort_drawer
            CategorySort.MANUAL -> R.string.fork_sort_manual
            CategorySort.ALPHA -> R.string.fork_sort_alpha
            CategorySort.FREQUENCY -> R.string.fork_sort_frequency
        }
    )
}
