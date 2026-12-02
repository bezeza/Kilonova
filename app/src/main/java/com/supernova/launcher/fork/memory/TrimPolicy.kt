package com.supernova.launcher.fork.memory

/**
 * How much of the icon cache to keep when the system asks apps to give memory back.
 *
 * The levels are those of `ComponentCallbacks2.onTrimMemory`. They are written out
 * here as numbers so the rule can be tested without the Android framework.
 *
 * The launcher is hidden and shown all day, so merely being hidden ([UI_HIDDEN])
 * costs nothing: the icons stay and the next return is instant. Only real pressure
 * trims, harder the worse it gets, and what is dropped renders again on demand.
 */
object TrimPolicy {
    private const val RUNNING_LOW = 10
    private const val RUNNING_CRITICAL = 15
    private const val UI_HIDDEN = 20
    private const val BACKGROUND = 40
    private const val MODERATE = 60
    private const val COMPLETE = 80

    private const val HALF = 0.5f
    private const val QUARTER = 0.25f

    /** 1.0 keeps the whole cache, 0.0 empties it. */
    fun keepFraction(level: Int): Float = when {
        level >= COMPLETE -> 0f
        level >= MODERATE -> QUARTER
        level >= BACKGROUND -> HALF
        level >= UI_HIDDEN -> 1f
        level >= RUNNING_CRITICAL -> QUARTER
        level >= RUNNING_LOW -> HALF
        else -> 1f
    }
}
