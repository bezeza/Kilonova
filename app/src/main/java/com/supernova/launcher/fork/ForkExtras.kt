package com.supernova.launcher.fork

import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.settings.SettingItem

// The fork's small settings in one String, a character each, the dock's picture last: LauncherPrefs is at the
// JVM's limit of arguments.
data class ForkExtras(
    // An app the icon pack has no icon for keeps its own, without the pack's background, mask and overlay.
    val noPackPlates: Boolean = false,
    // The drawer's row of recent apps with smaller gaps over and under it.
    val compactRecents: Boolean = false,
    // DockPicture's token, empty for none.
    val dockPicture: String = "",
    // DateLook's place in its list; written only when it is not the first, so older values read as they did.
    val dateLook: Int = 0
) {
    fun encode(): String = listOf(noPackPlates, compactRecents).joinToString("") { if (it) "1" else "0" } +
        (if (dateLook > 0) "$dateLook" else "") + dockPicture

    companion object {
        private const val FLAGS = 2

        fun of(prefs: LauncherPrefs): ForkExtras = decode(prefs.forkExtras)

        fun decode(stored: String): ForkExtras {
            // A dock picture's token starts with a letter, so a digit here is the date's look.
            val date = stored.getOrNull(FLAGS)?.digitToIntOrNull()
            return ForkExtras(
                noPackPlates = stored.getOrNull(0) == '1',
                compactRecents = stored.getOrNull(1) == '1',
                dockPicture = stored.drop(if (date == null) FLAGS else FLAGS + 1),
                dateLook = date ?: 0
            )
        }

        fun packRow(viewModel: LauncherViewModel): SettingItem = row(
            viewModel, R.string.fork_no_pack_plates, R.string.fork_no_pack_plates_summary, { it.noPackPlates }
        ) { extras, on -> extras.copy(noPackPlates = on) }

        fun recentsRow(viewModel: LauncherViewModel): SettingItem = row(
            viewModel, R.string.fork_compact_recents, R.string.fork_compact_recents_summary, { it.compactRecents }
        ) { extras, on -> extras.copy(compactRecents = on) }

        private fun row(
            viewModel: LauncherViewModel,
            title: Int,
            summary: Int,
            get: (ForkExtras) -> Boolean,
            set: (ForkExtras, Boolean) -> ForkExtras
        ): SettingItem = SettingItem.Toggle(
            title,
            get = { get(of(it)) },
            set = { on -> viewModel.set(Pref.forkExtras, set(of(viewModel.state.value.prefs), on).encode()) },
            subtitle = summary
        )
    }
}
