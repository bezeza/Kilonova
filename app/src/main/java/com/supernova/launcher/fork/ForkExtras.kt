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
    val noLargeInMenu: Boolean = false,
    // How many of the dock's empty places show a most used app, 0 for none.
    val dockFrequent: Int = 0,
    // A swipe up from the dock opens the app drawer, whatever a swipe up does above it.
    val dockSwipeDrawer: Boolean = false,
    // A name too long for its room ends in an ellipsis, not under a fade.
    val labelDots: Boolean = false,
    // A badge for a notification the app marked ongoing, on a channel of its own, as upstream counts it.
    val ongoingBadges: Boolean = false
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
        val plain = lone(noLargeInMenu, PLAIN_MENU)
        val used = if (dockFrequent > 0) "$FREQUENT$dockFrequent" else ""
        val lasts = lone(dockSwipeDrawer, DOCK_SWIPE) + lone(labelDots, LABEL_DOTS) + lone(ongoingBadges, ONGOING)
        return flags + islands + shape + made + bright + styled + plain + used + lasts + dates + dockPicture
    }

    private fun lone(on: Boolean, mark: Char): String = if (on) "$mark" else ""

    companion object {
        private const val FLAGS = 2
        private const val BARS = 3 // DateBar's size
        private const val ISLANDS = '+' // before the islands' count, after the flags
        private const val SHAPE = '^' // before the islands' shape, after their count
        private const val FINISH = '~' // before the finish, after the islands' shape
        private const val SHINE = '*' // before how bright the finishes are, after the finish
        private const val STYLE = '=' // before the date's style, after the finishes' brightness
        private const val PLAIN_MENU = '!' // no "Large icon" in the menu, after the date's style
        private const val FREQUENT = '%' // before the dock's count of most used apps, after the menu's mark
        private const val DOCK_SWIPE = '>' // the dock's own swipe up, after the count of most used apps
        private const val LABEL_DOTS = '.' // ellipsis on long names, after the count of most used apps
        private const val ONGOING = '&' // ongoing notifications badge too, after the ellipsis' mark
        private const val MARKED = 2 // a mark and its digit

        fun of(prefs: LauncherPrefs): ForkExtras = decode(prefs.forkExtras)

        fun decode(stored: String): ForkExtras {
            var rest = stored.drop(FLAGS)
            // The digit behind [mark], if the mark is next.
            fun marked(mark: Char): Int? {
                if (rest.firstOrNull() != mark) return null
                return rest.getOrNull(1)?.digitToIntOrNull().also { rest = rest.drop(MARKED) }
            }
            val islands = marked(ISLANDS)
            val shape = marked(SHAPE)
            val finish = marked(FINISH)
            val shine = marked(SHINE)
            val style = marked(STYLE)
            // Whether the lone [mark] is next.
            fun flagged(mark: Char): Boolean = rest.startsWith(mark).also { rest = rest.removePrefix("$mark") }
            val plain = flagged(PLAIN_MENU)
            val used = marked(FREQUENT)
            val pulled = flagged(DOCK_SWIPE)
            val dotted = flagged(LABEL_DOTS)
            val lasting = flagged(ONGOING)
            // A dock picture's token starts with a letter, so the digits before it are the date's looks.
            val dates = rest.takeWhile { it.isDigit() }
            return ForkExtras(
                noPackPlates = stored.getOrNull(0) == '1',
                compactRecents = stored.getOrNull(1) == '1',
                dockPicture = rest.drop(dates.length),
                dockIslands = islands ?: 1,
                islandShape = shape ?: 0,
                finish = finish ?: 0,
                shine = shine ?: 1,
                dateStyle = style ?: 0,
                noLargeInMenu = plain,
                dockFrequent = used ?: 0,
                dockSwipeDrawer = pulled,
                labelDots = dotted,
                ongoingBadges = lasting,
                dateLooks = List(BARS) { (dates.getOrNull(it) ?: dates.firstOrNull())?.digitToInt() ?: 0 }
            )
        }

        // Whether the dock has a swipe up of its own that opens the drawer.
        fun dockOpensDrawer(prefs: LauncherPrefs): Boolean = prefs.dockEnabled && of(prefs).dockSwipeDrawer

        fun dockSwipeRow(viewModel: LauncherViewModel): SettingItem = row(
            viewModel, R.string.fork_dock_swipe, R.string.fork_dock_swipe_summary, { it.dockSwipeDrawer }
        ) { extras, on -> extras.copy(dockSwipeDrawer = on) }

        fun dotsRow(viewModel: LauncherViewModel): SettingItem = row(
            viewModel, R.string.fork_label_dots, R.string.fork_label_dots_summary, { it.labelDots }
        ) { extras, on -> extras.copy(labelDots = on) }

        fun ongoingRow(viewModel: LauncherViewModel): SettingItem = row(
            viewModel, R.string.fork_ongoing_badges, R.string.fork_ongoing_badges_summary, { it.ongoingBadges }
        ) { extras, on -> extras.copy(ongoingBadges = on) }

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
