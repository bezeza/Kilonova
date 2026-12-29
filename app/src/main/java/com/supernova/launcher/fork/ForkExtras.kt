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
    // DateLook's place in its list, for each DateBar in order.
    val dateLooks: List<Int> = List(BARS) { 0 },
    // DockIslands: how many pieces the dock's background is cut into.
    val dockIslands: Int = 1,
    // DockIslands: the islands' shape, 0 for the plate's own.
    val islandShape: Int = 0,
    // Finish's place in its list.
    val finish: Int = 0,
    // Shine's place in its list: how bright the finishes are.
    val shine: Int = 1,
    // The date button's text: 0 as it was, else DateLook's BOLD and BIG added together.
    val dateStyle: Int = 0,
    // The long-press menu of an icon on the desktop offers no "Large icon".
    val noLargeInMenu: Boolean = false
) {
    // One digit when the bars agree, none for the first look, so older values read as they did.
    fun encode(): String {
        val dates = when {
            dateLooks.distinct().size > 1 -> dateLooks.joinToString("")
            dateLooks.first() > 0 -> "${dateLooks.first()}"
            else -> ""
        }
        val flags = listOf(noPackPlates, compactRecents).joinToString("") { if (it) "1" else "0" }
        val islands = if (dockIslands > 1) "$ISLANDS$dockIslands" else ""
        val shape = if (islandShape > 0) "$SHAPE$islandShape" else ""
        val made = if (finish > 0) "$FINISH$finish" else ""
        val bright = if (shine != 1) "$SHINE$shine" else ""
        val styled = if (dateStyle > 0) "$STYLE$dateStyle" else ""
        val plain = if (noLargeInMenu) "$PLAIN_MENU" else ""
        return flags + islands + shape + made + bright + styled + plain + dates + dockPicture
    }

    companion object {
        private const val FLAGS = 2
        private const val BARS = 3 // DateBar's size
        private const val ISLANDS = '+' // before the islands' count, after the flags
        private const val SHAPE = '^' // before the islands' shape, after their count
        private const val FINISH = '~' // before the finish, after the islands' shape
        private const val SHINE = '*' // before how bright the finishes are, after the finish
        private const val STYLE = '=' // before the date's style, after the finishes' brightness
        private const val PLAIN_MENU = '!' // no "Large icon" in the menu, after the date's style
        private const val MARKED = 2 // a mark and its digit

        fun of(prefs: LauncherPrefs): ForkExtras = decode(prefs.forkExtras)

        fun decode(stored: String): ForkExtras {
            // A dock picture's token starts with a letter, so the digits before it are the date's looks.
            val cut = stored.getOrNull(FLAGS) == ISLANDS
            val counted = stored.drop(if (cut) FLAGS + MARKED else FLAGS)
            val shaped = counted.firstOrNull() == SHAPE
            val after = counted.drop(if (shaped) MARKED else 0)
            val made = after.firstOrNull() == FINISH
            val behind = after.drop(if (made) MARKED else 0)
            val bright = behind.firstOrNull() == SHINE
            val tail = behind.drop(if (bright) MARKED else 0)
            val styled = tail.firstOrNull() == STYLE
            val last = tail.drop(if (styled) MARKED else 0)
            val plain = last.firstOrNull() == PLAIN_MENU
            val rest = last.drop(if (plain) 1 else 0)
            val dates = rest.takeWhile { it.isDigit() }
            return ForkExtras(
                noPackPlates = stored.getOrNull(0) == '1',
                compactRecents = stored.getOrNull(1) == '1',
                dockPicture = rest.drop(dates.length),
                dockIslands = stored.getOrNull(FLAGS + 1).takeIf { cut }?.digitToIntOrNull() ?: 1,
                islandShape = counted.getOrNull(1).takeIf { shaped }?.digitToIntOrNull() ?: 0,
                finish = after.getOrNull(1).takeIf { made }?.digitToIntOrNull() ?: 0,
                shine = behind.getOrNull(1).takeIf { bright }?.digitToIntOrNull() ?: 1,
                dateStyle = tail.getOrNull(1).takeIf { styled }?.digitToIntOrNull() ?: 0,
                noLargeInMenu = plain,
                dateLooks = List(BARS) { (dates.getOrNull(it) ?: dates.firstOrNull())?.digitToInt() ?: 0 }
            )
        }

        fun packRow(viewModel: LauncherViewModel): SettingItem = row(
            viewModel, R.string.fork_no_pack_plates, R.string.fork_no_pack_plates_summary, { it.noPackPlates }
        ) { extras, on -> extras.copy(noPackPlates = on) }

        fun recentsRow(viewModel: LauncherViewModel): SettingItem = row(
            viewModel, R.string.fork_compact_recents, R.string.fork_compact_recents_summary, { it.compactRecents }
        ) { extras, on -> extras.copy(compactRecents = on) }

        fun largeInMenuRow(viewModel: LauncherViewModel): SettingItem = row(
            viewModel, R.string.fork_menu_large_icon, R.string.fork_menu_large_icon_summary, { !it.noLargeInMenu }
        ) { extras, on -> extras.copy(noLargeInMenu = !on) }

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
