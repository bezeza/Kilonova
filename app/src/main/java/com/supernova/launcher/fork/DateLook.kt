package com.supernova.launcher.fork

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.AppFormat
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.SettingItem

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
        private fun of(prefs: LauncherPrefs?): DateLook =
            prefs?.let { entries.getOrNull(ForkExtras.of(it).dateLook) } ?: SHORT

        fun text(context: Context, prefs: LauncherPrefs?): String = of(prefs).today(context)

        // Each choice is shown as today's date written that way.
        fun row(context: Context, viewModel: LauncherViewModel): SettingItem.Row = SettingItem.Row(
            R.string.fork_date_format,
            subtitle = { text(context, it) },
            onClick = { choose(context, viewModel) }
        )

        private fun choose(context: Context, viewModel: LauncherViewModel) {
            val names = entries.map { it.today(context) }.toTypedArray()
            MaterialAlertDialogBuilder(context)
                .setTitle(R.string.fork_date_format)
                .setSingleChoiceItems(names, of(viewModel.state.value.prefs).ordinal) { dialog, which ->
                    val extras = ForkExtras.of(viewModel.state.value.prefs).copy(dateLook = which)
                    viewModel.set(Pref.forkExtras, extras.encode())
                    dialog.dismiss()
                }
                .show()
        }
    }
}
