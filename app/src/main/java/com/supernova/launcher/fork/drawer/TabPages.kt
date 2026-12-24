package com.supernova.launcher.fork.drawer

import android.animation.TimeInterpolator
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import androidx.core.view.children
import androidx.core.view.updateLayoutParams

// What a change of tab moves in the menu: the lists. The letter strips share their frame and stay where they are.

internal fun ViewGroup.tabPages(letters: DrawerLetters, vararg others: View): List<View> =
    children.filterNot { it in letters.views || it in others }.toList()

// Where they stand with nothing moving.
internal fun List<View>.rest() = forEach {
    it.animate().cancel()
    it.translationX = 0f
    it.alpha = 1f
    it.setLayerType(View.LAYER_TYPE_NONE, null)
}

// In from [from] px to the side, fading in; [done] once they are there.
internal fun List<View>.slideIn(from: Float, millis: Long, with: TimeInterpolator, done: () -> Unit) =
    forEachIndexed { index, view ->
        // A layer for the fade: without one, every frame drew the whole list offscreen (about 20ms on the Samsung).
        view.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        view.translationX = from
        view.alpha = 0f
        view.animate().setDuration(millis).setInterpolator(with).translationX(0f).alpha(1f)
            .withEndAction {
                view.setLayerType(View.LAYER_TYPE_NONE, null)
                if (index == 0) done()
            }
            .start()
    }

// The neighbour a swipe brings keeps the same room for the strips, or its apps would jump aside on landing.
internal fun View.clearAs(list: View) {
    val own = list.layoutParams as ViewGroup.MarginLayoutParams
    val mine = layoutParams as ViewGroup.MarginLayoutParams
    if (mine.marginStart == own.marginStart && mine.marginEnd == own.marginEnd) return
    updateLayoutParams<ViewGroup.MarginLayoutParams> {
        marginStart = own.marginStart
        marginEnd = own.marginEnd
    }
}

// The sheet stops clipping its children so the neighbour shows beside the frame: the frame still keeps its own lists
// below the tabs, a screen's width to either side.
internal fun View.clipToSides(on: Boolean) {
    clipBounds = if (on) Rect(-width, 0, width * 2, height) else null
}
