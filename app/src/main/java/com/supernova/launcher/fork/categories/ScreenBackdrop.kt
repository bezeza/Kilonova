package com.supernova.launcher.fork.categories

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.view.doOnPreDraw
import com.supernova.launcher.R
import com.supernova.launcher.fork.folders.OpenTone

// What lies behind a category's screen on the Categories page or the home screen's page of categories, made the
// same as behind one opened from its home tile (FullFolder): the screen's own dark backdrop, carried on down to the
// bottom of the window where the screen stops above the dock, and the dock, the page dots and the dock's swipe hint
// faded out while it is open, and brought back when it closes. A faded view still takes taps, so the strip
// lies over the dock and takes them: an app under a finger must be one that can be seen. A tap there closes the
// screen.
internal class ScreenBackdrop(private val screen: View, private val onTap: () -> Unit) {

    private val faded = mutableSetOf<View>()

    // The backdrop's own strip under the screen, where the dock was: the screen ends above it.
    private var strip: View? = null

    private var open = false

    var tone = OpenTone.DARK
        set(value) {
            field = value
            paint()
        }

    // The open category's stored colour.
    var tint = TileTint.NONE
        set(value) {
            field = value
            paint()
        }

    private val colour get() = TileTint.backdrop(tone.plain, tint)

    private fun paint() {
        fill(screen, 0)
        strip?.let { fill(it, screen.height) }
    }

    private fun fill(view: View, above: Int) {
        val pattern = TileTint.patterned(view.context, tone.plain, tint, above)
        if (pattern == null) view.setBackgroundColor(colour) else view.background = pattern
    }

    init {
        screen.setBackgroundColor(tone.plain)
    }

    fun opened() {
        val root = screen.rootView
        listOf(R.id.dockBar, R.id.pageIndicator, R.id.dockSwipeIndicator).forEach { id ->
            val view = root.findViewById<View>(id) ?: return@forEach
            // Already fading or unseen: the open drawer's or the feed's doing, not ours to put back. Taken for the
            // view's own look, the dock was put back unseen and stayed so after Home.
            if (view !in faded && view.alpha < 1f) return@forEach
            faded.add(view)
            view.animate().alpha(0f).setDuration(FADE_MS).start()
        }
        // Measured once the screen has been laid out: on its first opening it has no place or height yet, and the
        // strip would cover the whole window, the screen included.
        open = true
        screen.doOnPreDraw { if (open) showStrip(root.findViewById(R.id.dockBar)) }
    }

    // Under the screen to the window's bottom, as dark as the screen; nothing where it already reaches there.
    private fun showStrip(dock: View?) {
        val parent = dock?.parent as? CoordinatorLayout ?: return
        val screenAt = IntArray(2)
        val parentAt = IntArray(2)
        // The screen's holder and its layout bottom: the screen itself may be scaled, still growing out of its tile.
        val holder = screen.parent as View
        holder.getLocationInWindow(screenAt)
        parent.getLocationInWindow(parentAt)
        val height = parent.height - (screenAt[1] + screen.bottom - parentAt[1])
        if (height <= 0) return
        val view = strip ?: View(screen.context).also {
            it.setOnClickListener { onTap() }
            it.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            strip = it
        }
        fill(view, screen.height)
        view.animate().cancel()
        val params = CoordinatorLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height).apply {
            gravity = Gravity.BOTTOM
        }
        val over = parent.indexOfChild(dock) + 1
        if (view.parent == null) parent.addView(view, over, params) else view.layoutParams = params
        view.alpha = 0f
        view.animate().alpha(1f).setDuration(FADE_MS).start()
    }

    fun closed() {
        open = false
        faded.forEach { view -> view.animate().alpha(1f).setDuration(FADE_MS).start() }
        faded.clear()
        strip?.let { view ->
            view.animate().alpha(0f).setDuration(FADE_MS)
                .withEndAction { (view.parent as? ViewGroup)?.removeView(view) }
                .start()
        }
    }

    private companion object {
        const val FADE_MS = 150L
    }
}
