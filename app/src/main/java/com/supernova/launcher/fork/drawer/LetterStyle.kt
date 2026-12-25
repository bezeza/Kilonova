package com.supernova.launcher.fork.drawer

import android.view.HapticFeedbackConstants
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

// How the letters on the strip look. PLAIN: in the menu's own colour, nothing behind them; LIGHT and DARK: on a
// capsule of their own, so that no wallpaper gets through; BOLD: larger and heavier, a dot where there is no app.
enum class StripStyle(@StringRes val label: Int, val plate: Int?, val text: Int?) {
    PLAIN(R.string.fork_strip_plain, null, null),
    LIGHT(R.string.fork_strip_light, 0xD9FFF6EC.toInt(), 0xFF231914.toInt()),
    DARK(R.string.fork_strip_dark, 0xCC1E1816.toInt(), 0xFFFFFFFF.toInt()),
    BOLD(R.string.fork_strip_bold, null, null)
}

// How hard the phone buzzes on each new letter. The phone's own effects, so silent where its touch haptics are off.
enum class LetterHaptic(@StringRes val label: Int, val effect: Int?) {
    OFF(R.string.fork_haptic_off, null),
    WEAK(R.string.fork_haptic_weak, HapticFeedbackConstants.CLOCK_TICK),
    NORMAL(R.string.fork_haptic_normal, HapticFeedbackConstants.VIRTUAL_KEY),
    STRONG(R.string.fork_haptic_strong, HapticFeedbackConstants.LONG_PRESS)
}
