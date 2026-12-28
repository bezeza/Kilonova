package com.supernova.launcher.fork.finish

import android.view.View
import android.view.ViewGroup
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.fork.ForkExtras

// What the launcher's surfaces look to be made of. [code] is how a tab's colour names it.
internal enum class Finish(val label: Int, val code: Char) {
    MATTE(R.string.fork_colour_matte, 'm'),
    GLOSSY(R.string.fork_colour_glossy, 'g'),
    VINYL(R.string.fork_colour_vinyl, 'v'),
    ACRYLIC(R.string.fork_colour_acrylic, 'a');

    companion object {
        // The launcher's own, which every FinishShape without one of its own is drawn in.
        var current = MATTE
            private set

        fun of(prefs: LauncherPrefs): Finish = entries.getOrElse(ForkExtras.of(prefs).finish) { MATTE }

        // Takes the settings' finish; a change redraws everything under [root]. Each root keeps what it was last
        // drawn in: the settings take a new finish first, and the home screen behind them must still redraw.
        fun apply(root: View, prefs: LauncherPrefs) {
            current = of(prefs)
            if (root.getTag(R.id.tag_fork_finish) == current) return
            root.setTag(R.id.tag_fork_finish, current)
            redraw(root)
        }

        private fun redraw(view: View) {
            view.invalidate()
            if (view is ViewGroup) for (i in 0 until view.childCount) redraw(view.getChildAt(i))
        }
    }
}
