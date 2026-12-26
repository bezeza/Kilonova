package com.supernova.launcher.fork.drawer

import kotlin.math.abs

// When a pull up on the app menu's list opens search: it began with the list already at its end, went further
// than [threshold] px, more up than sideways, and was let go there.
class PullRule(private val threshold: Float) {

    private var fromEnd = false
    private var anchorX = 0f
    private var anchorY: Float? = null
    private var armed = false

    fun down(atEnd: Boolean) {
        cancel()
        fromEnd = atEnd
    }

    fun move(x: Float, y: Float, atEnd: Boolean) {
        val from = anchorY
        when {
            // Still scrollable content below: not an overscroll.
            !fromEnd || !atEnd -> cancel()
            from == null -> {
                anchorX = x
                anchorY = y
            }
            // Up more than sideways: a page swipe that rose on its way turns the page, not search on.
            else -> armed = from - y > threshold && from - y > abs(x - anchorX)
        }
    }

    // True if the finger's lift opens search.
    fun up(): Boolean = armed.also { cancel() }

    fun cancel() {
        anchorY = null
        armed = false
    }
}
