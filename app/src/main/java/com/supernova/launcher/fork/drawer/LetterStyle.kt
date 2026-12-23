package com.supernova.launcher.fork.drawer

import androidx.annotation.StringRes
import com.supernova.launcher.R

// The island's card: the menu's own colour, or one of these.
enum class IslandTint(@StringRes val label: Int, val color: Int?) {
    MENU(R.string.fork_tint_menu, null),
    BLACK(R.string.fork_tint_black, 0xFF000000.toInt()),
    NAVY(R.string.fork_tint_navy, 0xFF101A33.toInt()),
    GRAPHITE(R.string.fork_tint_graphite, 0xFF2A2D33.toInt()),
    ACCENT(R.string.fork_tint_accent, null)
}

// How the island comes and changes. SMOOTH: it grows into its new place; SPRING: it overshoots a little on the way;
// CASCADE: and its apps arrive one after another.
enum class LetterMotion(@StringRes val label: Int) {
    SMOOTH(R.string.fork_motion_smooth),
    SPRING(R.string.fork_motion_spring),
    CASCADE(R.string.fork_motion_cascade),
    NONE(R.string.fork_motion_none)
}
