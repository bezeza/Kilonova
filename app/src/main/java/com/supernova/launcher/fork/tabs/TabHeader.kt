package com.supernova.launcher.fork.tabs

// The strip over a tab's list. With the sort button it is the button's height;
// without it, under a tab bar, a small gap keeps the icons off the tabs.
internal object TabHeader {
    const val SORT_DP = 48
    const val GAP_DP = 12

    // What a tab's header will measure, for the neighbour drawn during a swipe
    // before that tab was ever shown. Drawn without it, its icons stood higher
    // than where they landed.
    fun expectedDp(sortButtons: Boolean): Int = if (sortButtons) SORT_DP else GAP_DP
}
