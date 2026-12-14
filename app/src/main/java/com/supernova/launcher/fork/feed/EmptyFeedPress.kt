package com.supernova.launcher.fork.feed

import android.view.GestureDetector
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import androidx.recyclerview.widget.RecyclerView

// A long press on an empty spot of the Feed page opened nothing, while the same press on the home screen opens its
// edit mode. Here it opens the Feed's settings. A press on a card is the card's own (drag, then its menu), so only
// a press that lands between or below the cards counts. The listener never takes the touch, so scrolling and the
// swipe to close the page work as before.
internal object EmptyFeedPress {
    fun attach(list: RecyclerView, onPress: () -> Unit) {
        val detector = GestureDetector(
            list.context,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onLongPress(e: MotionEvent) {
                    if (list.findChildViewUnder(e.x, e.y) != null) return
                    list.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onPress()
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
