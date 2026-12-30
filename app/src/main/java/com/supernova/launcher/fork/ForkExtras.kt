package com.supernova.launcher.fork

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.WindowBlur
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
    // How much the wallpaper is blurred behind the home screen, in tens of percent, 0 for not at all.
    val deskBlur: Int = 0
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
        val used = if (dockFrequent > 0) "$FREQUENT$dockFrequent" else ""
        val pulled = if (dockSwipeDrawer) "$DOCK_SWIPE" else ""
        val blurred = if (deskBlur > 0) "$DESK_BLUR${Character.forDigit(deskBlur, BLUR_RADIX)}" else ""
        return flags + islands + shape + made + bright + styled + plain + used + pulled + blurred + dates + dockPicture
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
        private const val FREQUENT = '%' // before the dock's count of most used apps, after the menu's mark
        private const val DOCK_SWIPE = '>' // the dock's own swipe up, after the count of most used apps
        private const val DESK_BLUR = '?' // before the desktop's blur, after the dock's swipe
        private const val BLUR_RADIX = 11 // 'a' is ten tens
        const val BLUR_STEP = 10
        private const val MARKED = 2 // a mark and its digit

        fun of(prefs: LauncherPrefs): ForkExtras = decode(prefs.forkExtras)

        fun decode(stored: String): ForkExtras {
            var rest = stored.drop(FLAGS)
            // The digit behind [mark], if the mark is next.
            fun marked(mark: Char, radix: Int = 10): Int? {
                if (rest.firstOrNull() != mark) return null
                return rest.getOrNull(1)?.digitToIntOrNull(radix).also { rest = rest.drop(MARKED) }
            }
            // Whether the lone [mark] is next.
            fun flagged(mark: Char): Boolean = (rest.firstOrNull() == mark).also { if (it) rest = rest.drop(1) }
            val islands = marked(ISLANDS)
            val shape = marked(SHAPE)
            val finish = marked(FINISH)
            val shine = marked(SHINE)
            val style = marked(STYLE)
            val plain = flagged(PLAIN_MENU)
            val used = marked(FREQUENT)
            val pulled = flagged(DOCK_SWIPE)
            val blurred = marked(DESK_BLUR, BLUR_RADIX)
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
                deskBlur = blurred ?: 0,
                dateLooks = looks(dates)
            )
        }

        // A bar's look from its digit, the first one for a bar with none.
        private fun looks(dates: String): List<Int> =
            List(BARS) { (dates.getOrNull(it) ?: dates.firstOrNull())?.digitToInt() ?: 0 }

        // Whether the dock has a swipe up of its own that opens the drawer.
        fun dockOpensDrawer(prefs: LauncherPrefs): Boolean = prefs.dockEnabled && of(prefs).dockSwipeDrawer

        // Left out where the phone can't blur behind a window.
        fun deskBlurRow(context: Context, viewModel: LauncherViewModel) = SettingItem.Slider(
            R.string.fork_desk_blur,
            min = 0, max = Pref.BG_BLUR_MAX,
            step = BLUR_STEP,
            get = { of(it).deskBlur * BLUR_STEP },
            set = { value ->
                val extras = of(viewModel.state.value.prefs).copy(deskBlur = value / BLUR_STEP)
                viewModel.set(Pref.forkExtras, extras.encode())
            },
            display = {
                if (it == 0) context.getString(R.string.mode_off) else context.getString(R.string.opacity_percent, it)
            },
            visibleIf = { WindowBlur.canConfigure(context) }
        )

        fun dockSwipeRow(viewModel: LauncherViewModel): SettingItem = row(
            viewModel, R.string.fork_dock_swipe, R.string.fork_dock_swipe_summary, { it.dockSwipeDrawer }
        ) { extras, on -> extras.copy(dockSwipeDrawer = on) }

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
