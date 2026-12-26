package com.supernova.launcher.fork.drawer

import com.supernova.launcher.R

// What a strip tucked away shows: a button, itself small and faint, or nothing until a fast flick through the menu.
// The order is saved.
enum class TuckedLook(val label: Int) {
    BUTTON(R.string.fork_look_button),
    FAINT(R.string.fork_look_faint),
    SCROLL(R.string.fork_look_scroll)
}

// In dp a millisecond.
private const val LIGHT_FLICK = 0.7f
private const val NORMAL_FLICK = 1.8f
private const val HARD_FLICK = 3f

// How fast a flick through the menu has to be to bring a strip out. The order is saved.
enum class FlickSense(val label: Int, val dpPerMs: Float) {
    LIGHT(R.string.fork_flick_light, LIGHT_FLICK),
    NORMAL(R.string.fork_flick_normal, NORMAL_FLICK),
    HARD(R.string.fork_flick_hard, HARD_FLICK)
}
