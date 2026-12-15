package com.supernova.launcher.fork.categories

import android.content.Context
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R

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

    private enum class Row { SORT, SIZE, LARGE, TINT, HIDE, FOLDER }

    fun show(context: Context, name: String, options: CategoryOptions, handlers: OptionsHandlers) {
        // The number of large icons is a normal tile's, a strip's and a big one's: a half tile is a row, a small one
        // all small icons.
        val rows = Row.entries.filter {
            it != Row.LARGE || options.size != CategorySize.HALF && options.size != CategorySize.SMALL
        }
        val labels = rows.map { label(context, it, options) }.toTypedArray()
        MaterialAlertDialogBuilder(context)
            .setTitle(name)
            .setItems(labels) { _, which ->
                when (rows[which]) {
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
                    Row.TINT -> {
                        val keys = listOf(TileTint.NONE) + TileTint.all.map { it.key }
                        pick(context, name, Choice(keys, options.tint, ::tintLabel), handlers.onTint)
                    }
                    Row.HIDE -> handlers.onHide()
                    Row.FOLDER -> handlers.onFolderMenu()
                }
            }
            .show()
    }

    private fun label(context: Context, row: Row, options: CategoryOptions): String = when (row) {
        Row.SORT -> context.getString(R.string.fork_sort_inside, sortLabel(context, options.sort))
        Row.SIZE -> context.getString(R.string.fork_tile_size, sizeLabel(context, options.size))
        Row.LARGE -> context.getString(R.string.fork_large_icons, largeLabel(context, shownLarge(options)))
        Row.TINT -> context.getString(R.string.fork_tile_tint, tintName(context, options.tint))
        Row.HIDE -> context.getString(R.string.fork_hide_category)
        Row.FOLDER -> context.getString(R.string.fork_folder_menu)
    }

    private fun tintName(context: Context, key: String): String =
        context.getString(TileTint.of(key)?.label ?: R.string.fork_tint_none)

    // The colour's name after a dot of that colour, so the list shows them.
    private fun tintLabel(context: Context, key: String): CharSequence {
        val tint = TileTint.of(key) ?: return context.getString(R.string.fork_tint_none)
        return SpannableString(DOT + context.getString(tint.label)).apply {
            setSpan(ForegroundColorSpan(tint.rgb or OPAQUE), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    private const val DOT = "●  "
    private const val OPAQUE = 0xFF shl 24

    fun showHidden(context: Context, hidden: List<HiddenCategory>, onShow: (String) -> Unit) {
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.fork_show_again)
            .setItems(hidden.map { it.name }.toTypedArray()) { _, which -> onShow(hidden[which].id) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    // What a single-choice dialog offers: the values, the one now chosen and their labels.
    private class Choice<T>(val values: List<T>, val current: T, val labelOf: (Context, T) -> CharSequence)

    private fun <T> pick(context: Context, name: String, choice: Choice<T>, onPick: (T) -> Unit) {
        val labels: Array<CharSequence> = choice.values.map { choice.labelOf(context, it) }.toTypedArray()
        MaterialAlertDialogBuilder(context)
            .setTitle(name)
            .setSingleChoiceItems(labels, choice.values.indexOf(choice.current)) { dialog, which ->
                dialog.dismiss()
                onPick(choice.values[which])
            }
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
