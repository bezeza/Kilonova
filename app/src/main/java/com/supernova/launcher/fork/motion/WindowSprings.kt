package com.supernova.launcher.fork.motion

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sqrt

/**
 * A spring with exactly the damping that keeps it from bouncing (ratio 1): where it is ([at]) some seconds after it
 * was let go at [start], moving at [speed], on its way to [target].
 */
class CalmSpring(start: Float, private val target: Float, stiffness: Float, speed: Float = 0f) {

    private val rate = sqrt(stiffness)
    private val away = start - target
    private val pull = speed + rate * away
    private val reach = max(abs(away), abs(speed) / rate)

    fun at(seconds: Float): Float = target + offset(seconds)

    fun speedAt(seconds: Float): Float = pull * exp(-rate * seconds) - rate * offset(seconds)

    /** Close enough to the end that landing on it doesn't show. */
    fun settled(seconds: Float): Boolean = abs(offset(seconds)) <= reach * REST

    private fun offset(seconds: Float) = (away + pull * seconds) * exp(-rate * seconds)

    private companion object {
        const val REST = 0.005f
    }
}

/** A window at one moment: a value for every [WindowPart]. */
class WindowPose(private val values: Map<WindowPart, Float>) {

    operator fun get(part: WindowPart): Float = values.getValue(part)

    val width get() = this[WindowPart.WIDTH]
    val height get() = width * this[WindowPart.RATIO]
    val left get() = this[WindowPart.CENTER_X] - width / 2f
    val top get() = this[WindowPart.CENTER_Y] - height / 2f
    val radius get() = this[WindowPart.RADIUS].coerceIn(0f, max(0f, minOf(width, height) / 2f))
    val alpha get() = this[WindowPart.ALPHA].coerceIn(0f, 1f)

    companion object {
        /** A window [width] by [height] at [left], [top]. */
        fun at(left: Float, top: Float, width: Float, height: Float, look: Look) = WindowPose(
            mapOf(
                WindowPart.CENTER_X to left + width / 2f,
                WindowPart.CENTER_Y to top + height / 2f,
                WindowPart.WIDTH to width,
                WindowPart.RATIO to height / width,
                WindowPart.RADIUS to look.radius,
                WindowPart.ALPHA to look.alpha
            )
        )
    }

    class Look(val radius: Float, val alpha: Float)
}

/**
 * A window on its way from one pose to another, each part on its own spring. [durationScale] is the animation
 * speed setting's: half of it plays in half the time. [speeds] are the parts' at the start, for a window that
 * was moving already.
 */
class WindowSprings(
    from: WindowPose,
    to: WindowPose,
    set: SpringSet,
    durationScale: Float = 1f,
    speeds: Map<WindowPart, Float> = emptyMap()
) {
    private val springs = WindowPart.entries.associateWith { part ->
        CalmSpring(from[part], to[part], set.of(part) / (durationScale * durationScale), speeds[part] ?: 0f)
    }

    fun pose(seconds: Float) = WindowPose(springs.mapValues { it.value.at(seconds) })

    fun speeds(seconds: Float): Map<WindowPart, Float> = springs.mapValues { it.value.speedAt(seconds) }

    fun settled(seconds: Float): Boolean = springs.values.all { it.settled(seconds) }
}
