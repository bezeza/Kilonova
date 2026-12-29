package com.supernova.launcher.fork

import android.content.Context
import android.graphics.Typeface
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.AppFormat
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.SettingItem

// The search bars that carry a date button, in the order ForkExtras.dateLooks holds them.
internal enum class DateBar { HOME, DRAWER, FEED }

// How the search bar's date button writes the day. The place in the list is what ForkExtras.dateLook stores, so
// new looks go at the end. The first is the app's own "Dec 27".
internal enum class DateLook(private val skeleton: String) {
    SHORT(AppFormat.MONTH_DAY),
    LONG("dMMMM"),
    WEEKDAY("EEEdMMM"),
    DIGITS("ddMM"),
    FULL("ddMMyyyy");

    private fun today(context: Context): String = AppFormat.date(context, System.currentTimeMillis(), skeleton)

    companion object {
        private fun of(prefs: LauncherPrefs?, bar: DateBar): DateLook =
            prefs?.let { entries.getOrNull(ForkExtras.of(it).dateLooks[bar.ordinal]) } ?: SHORT

        fun text(context: Context, prefs: LauncherPrefs?, bar: DateBar): String = of(prefs, bar).today(context)

        private const val BOLD = 1
        private const val BIG = 2
        private const val SIZE_SP = 14f
        private const val BIG_SP = 18f

        // Bold, big or both, on every bar's date button.
        fun dress(view: TextView, prefs: LauncherPrefs?) {
            val style = prefs?.let { ForkExtras.of(it).dateStyle } ?: 0
            view.textSize = if (style and BIG != 0) BIG_SP else SIZE_SP
            val face = if (style and BOLD != 0) Typeface.BOLD else Typeface.NORMAL
            if ((view.typeface?.style ?: Typeface.NORMAL) != face) view.typeface = Typeface.create(view.typeface, face)
        }

        fun styleRow(context: Context, viewModel: LauncherViewModel): SettingItem.Row {
            val labels = listOf(
                R.string.fork_date_style_normal, R.string.fork_date_style_bold,
                R.string.fork_date_style_big, R.string.fork_date_style_big_bold
            )
            fun stored(prefs: LauncherPrefs) = ForkExtras.of(prefs).dateStyle.coerceIn(labels.indices)
            return SettingItem.Row(
                R.string.fork_date_style,
                subtitle = { context.getString(labels[stored(it)]) },
                onClick = {
                    MaterialAlertDialogBuilder(context)
                        .setTitle(R.string.fork_date_style)
                        .setSingleChoiceItems(
                            labels.map { context.getString(it) }.toTypedArray(), stored(viewModel.state.value.prefs)
                        ) { dialog, which ->
                            val extras = ForkExtras.of(viewModel.state.value.prefs)
                            viewModel.set(Pref.forkExtras, extras.copy(dateStyle = which).encode())
                            dialog.dismiss()
                        }
                        .show()
                }
            )
        }

        // The date's format and its style, one after the other.
        fun rows(context: Context, viewModel: LauncherViewModel, bar: DateBar): List<SettingItem.Row> =
            listOf(row(context, viewModel, bar), styleRow(context, viewModel))

        // Each choice is shown as today's date written that way.
        fun row(context: Context, viewModel: LauncherViewModel, bar: DateBar): SettingItem.Row = SettingItem.Row(
            R.string.fork_date_format,
            subtitle = { text(context, it, bar) },
            onClick = { choose(context, viewModel, bar) }
        )

        // The choice is for this bar, or for all three at once.
        private fun choose(context: Context, viewModel: LauncherViewModel, bar: DateBar) {
            val names = entries.map { it.today(context) }.toTypedArray()
            var picked = of(viewModel.state.value.prefs, bar).ordinal
            fun store(everywhere: Boolean) {
                val extras = ForkExtras.of(viewModel.state.value.prefs)
                val looks = extras.dateLooks.mapIndexed { i, old ->
                    if (everywhere || i == bar.ordinal) picked else old
                }
                viewModel.set(Pref.forkExtras, extras.copy(dateLooks = looks).encode())
            }
            MaterialAlertDialogBuilder(context)
                .setTitle(R.string.fork_date_format)
                .setSingleChoiceItems(names, picked) { _, which -> picked = which }
                .setPositiveButton(R.string.fork_date_here) { _, _ -> store(everywhere = false) }
                .setNeutralButton(R.string.fork_date_everywhere) { _, _ -> store(everywhere = true) }
                .show()
        }
    }
}
