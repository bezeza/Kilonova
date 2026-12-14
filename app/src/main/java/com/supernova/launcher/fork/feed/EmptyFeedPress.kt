package com.supernova.launcher.fork.feed

import android.view.GestureDetector
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import androidx.recyclerview.widget.RecyclerView

// A long press on an empty spot of the Feed page opened nothing, while the same press on the home screen opens its
// edit mode. Here it opens a small menu at the finger: add a widget, add apps and shortcuts, the Feed's settings.
// A press on a card is the card's own (drag, then its menu), so only a press that lands between or below the cards
// counts. The listener never takes the touch, so scrolling and the swipe to close the page work as before.
internal object EmptyFeedPress {
    // [onPress] gets a one-pixel view where the finger is, to hang the menu on, and the finger's x.
    fun attach(list: RecyclerView, onPress: (anchor: View, touchX: Float) -> Unit) {
        var anchor: View? = null
        val detector = GestureDetector(
            list.context,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onLongPress(e: MotionEvent) {
                    if (list.findChildViewUnder(e.x, e.y) != null) return
                    val pane = list.parent as? FrameLayout ?: return
                    val spot = anchor ?: View(list.context).also {
                        pane.addView(it, FrameLayout.LayoutParams(1, 1))
                        anchor = it
                    }
                    spot.layout(0, 0, 1, 1)
                    spot.translationX = list.left + e.x
                    spot.translationY = list.top + e.y
                    list.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onPress(spot, e.rawX)
                }
            }
        )
        list.addOnItemTouchListener(object : RecyclerView.SimpleOnItemTouchListener() {
            override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
                detector.onTouchEvent(e)
                return false
            }
        })
    }
}
