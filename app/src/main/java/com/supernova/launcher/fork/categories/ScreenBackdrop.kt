package com.supernova.launcher.fork.categories

import android.view.View
import com.supernova.launcher.R
import com.supernova.launcher.fork.folders.FullFolder

// What lies behind a category's screen on the Categories page or the home screen's page of categories, made the
// same as behind one opened from its home tile (FullFolder): the screen's own dark backdrop, and the dock, the page
// dots and the dock's swipe hint faded out while it is open, each back to what it was when it closes.
internal class ScreenBackdrop(private val screen: View) {

    private val kept = mutableMapOf<View, Float>()

    init {
        screen.setBackgroundColor(FullFolder.SCRIM_PLAIN)
    }

    fun opened() {
        val root = screen.rootView
        listOf(R.id.dockBar, R.id.pageIndicator, R.id.dockSwipeIndicator).forEach { id ->
            val view = root.findViewById<View>(id) ?: return@forEach
            if (view !in kept) kept[view] = view.alpha
            view.animate().alpha(0f).setDuration(FADE_MS).start()
        }
    }

    fun closed() {
        kept.forEach { (view, alpha) -> view.animate().alpha(alpha).setDuration(FADE_MS).start() }
        kept.clear()
    }

    private companion object {
        const val FADE_MS = 150L
    }
}
