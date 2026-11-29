package com.supernova.launcher.fork.categories

import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.hypot

// A long press on a place of the mosaic where no tile stands: [onHold] is told the point, in the list's own
// coordinates. A move of the finger, a lift or a second finger cancels it; the touch itself is never taken.
internal class EmptyHold(
    private val recycler: RecyclerView,
    private val allowed: () -> Boolean,
    private val onHold: (Float, Float) -> Unit
) : RecyclerView.OnItemTouchListener {

    private val handler = Handler(Looper.getMainLooper())
    private val slop = ViewConfiguration.get(recycler.context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var fire: Runnable? = null

    override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> begin(e)
            MotionEvent.ACTION_MOVE -> if (hypot(e.x - downX, e.y - downY) > slop) cancel()
            else -> cancel()
        }
        return false
    }

    private fun begin(e: MotionEvent) {
        cancel()
        if (!allowed() || recycler.findChildViewUnder(e.x, e.y) != null) return
        downX = e.x
        downY = e.y
        val task = Runnable {
            fire = null
            recycler.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            onHold(downX, downY)
        }
        fire = task
        handler.postDelayed(task, ViewConfiguration.getLongPressTimeout().toLong())
    }

    private fun cancel() {
        fire?.let { handler.removeCallbacks(it) }
        fire = null
    }

    override fun onTouchEvent(rv: RecyclerView, e: MotionEvent) {
        if (e.actionMasked != MotionEvent.ACTION_MOVE) cancel()
    }

    override fun onRequestDisallowInterceptTouchEvent(disallowIntercept: Boolean) = Unit
}
