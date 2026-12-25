package com.supernova.launcher.fork.drawer

import com.supernova.launcher.R

// What a strip tucked away shows: a button, itself small and faint, or nothing until a fast flick through the menu.
// The order is saved.
enum class TuckedLook(val label: Int) {
    BUTTON(R.string.fork_look_button),
    FAINT(R.string.fork_look_faint),
    SCROLL(R.string.fork_look_scroll)
}
