package com.supernova.launcher.fork.motion

import android.view.animation.PathInterpolator

/**
 * The numbers behind the Spring launch and the icon press. Measured values, taken over as behavior only.
 *
 * Not yet checked against the phone (Nord 4): which spring set it really plays, and [ICON_OUT_MS],
 * [ICON_RADIUS], which are guesses. To try another set, change [OPEN] or [CLOSE].
 */
object ForkMotion {

    // An icon under the finger.
    const val ICON_PRESSED = 0.85f
    const val ICON_IN_MS = 200L
    const val ICON_OUT_MS = 150L

    /** The Spring launch's corner radius at its start, as a part of the icon's width. */
    const val ICON_RADIUS = 0.25f

    val CURVE by lazy { PathInterpolator(CURVE_X1, 0f, CURVE_X2, 1f) }

    // The sets to choose from.
    val QUICK = SpringSet(geometry = 1000f, alpha = 1000f)
    val MEDIUM = SpringSet(geometry = 750f, alpha = 1000f)
    val CALM = SpringSet(geometry = 600f, alpha = 1000f)
    val CALM_CLOSE = SpringSet(geometry = 550f, alpha = 1000f)
    val SLOW = SpringSet(geometry = 390f, alpha = 650f)

    /** An app opening: [QUICK], [CALM] or [SLOW]. */
    val OPEN = QUICK

    /** An opening called off halfway, going back into its icon: [MEDIUM] or [CALM_CLOSE]. */
    val CLOSE = MEDIUM

    private const val CURVE_X1 = 0.3f
    private const val CURVE_X2 = 0.1f
}

/** What a window is moved by; each has a spring of its own. [RATIO] is height over width. */
enum class WindowPart { CENTER_X, CENTER_Y, WIDTH, RATIO, RADIUS, ALPHA }

/** The stiffness of every part's spring. */
class SpringSet(private val stiffness: Map<WindowPart, Float>) {

    constructor(geometry: Float, alpha: Float) : this(
        WindowPart.entries.associateWith { if (it == WindowPart.ALPHA) alpha else geometry }
    )

    fun of(part: WindowPart): Float = stiffness.getValue(part)
}
