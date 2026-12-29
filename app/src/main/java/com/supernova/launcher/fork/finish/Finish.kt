package com.supernova.launcher.fork.finish

import android.view.View
import android.view.ViewGroup
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.fork.ForkExtras

private const val SOFT_PART = 0.45f
private const val BRIGHT_PART = 1.5f

// How bright a finish's light and shade are, as a part of the usual.
internal enum class Shine(val label: Int, val part: Float) {
    SOFT(R.string.fork_shine_soft, SOFT_PART),
    NORMAL(R.string.fork_shine_normal, 1f),
    BRIGHT(R.string.fork_shine_bright, BRIGHT_PART);

    companion object {
        // Every FinishShape is drawn with it.
        var current = NORMAL

        fun of(prefs: LauncherPrefs): Shine = entries.getOrElse(ForkExtras.of(prefs).shine) { NORMAL }
    }
}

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
            Shine.current = Shine.of(prefs)
            val drawn = current to Shine.current
            if (root.getTag(R.id.tag_fork_finish) == drawn) return
            root.setTag(R.id.tag_fork_finish, drawn)
            redraw(root)
        }

        private fun redraw(view: View) {
            view.invalidate()
            if (view is ViewGroup) for (i in 0 until view.childCount) redraw(view.getChildAt(i))
        }
    }
}
