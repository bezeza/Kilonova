package com.supernova.launcher.fork.categories

import android.graphics.Rect
import android.view.View
import android.view.ViewTreeObserver
import android.view.animation.OvershootInterpolator
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.ui.Motion

// How a category's screen comes out of its tile and goes back into it, how its icons come in, and how an icon made
// large grows on its tile. Calm on purpose: a scale and a fade, no turn of a cube, and nothing at all while the
// launcher's or the system's animations are off ([Jelly.duration]).
internal object CategoryMotion {

    private const val OPEN_MS = 240L
    private const val CLOSE_MS = 170L
    private const val WAVE_SPREAD_MS = 150L
    private const val WAVE_ICON_MS = 180L
    private const val WAVE_RISE_DP = 8f
    private const val GROW_MS = 280L
    private const val GROW_FROM = 0.6f
    private const val GROW_TENSION = 1.6f
    private const val MIN_SCALE = 0.2f
    private const val WAIT_FRAMES = 4

    // The scale and the pivot that put a view of [width] by [height], scaled about the pivot, over [rect]: the view's
    // box then starts where the rect does. Null when the rect is the view itself (nothing to grow from).
    class Origin(val scale: Float, val pivotX: Float, val pivotY: Float)

    fun originOf(rect: Rect, width: Int, height: Int): Origin? =
        originOf(rect.left, rect.top, rect.right, rect.bottom, width, height)

    // The same in plain numbers: the rect's edges, and the view's size.
    @Suppress("LongParameterList") // A rect and a size, read together.
    fun originOf(left: Int, top: Int, right: Int, bottom: Int, width: Int, height: Int): Origin? {
        val noView = width <= 0 || height <= 0
        val noRect = right <= left || bottom <= top
        // No view or no rect is a scale of 1, which is no origin.
        val scale = if (noView || noRect) 1f else ((right - left).toFloat() / width).coerceIn(MIN_SCALE, 1f)
        if (scale >= 1f) return null
        val shrink = 1f - scale
        // The rect's middle stays put: a box of the view's shape, of the rect's width, round its centre.
        val boxLeft = (left + right) / 2f - width * scale / 2f
        val boxTop = (top + bottom) / 2f - height * scale / 2f
        return Origin(scale, boxLeft / shrink, boxTop / shrink)
    }

    // [view] grows out of [from] (in its parent's coordinates) to its own place; without a rect it simply arrives.
    fun open(view: View, from: Rect?) {
        val parent = view.parent as? View
        val origin = from?.let { parent?.let { p -> originOf(it, p.width, p.height) } }
        val ms = Jelly.duration(view.context, OPEN_MS)
        if (origin == null || ms <= 0L) {
            Jelly.arrive(view)
            return
        }
        view.animate().cancel()
        view.pivotX = origin.pivotX
        view.pivotY = origin.pivotY
        view.scaleX = origin.scale
        view.scaleY = origin.scale
        view.alpha = 0f
        view.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(ms).setInterpolator(Motion.OUT)
            .withEndAction { resetPivot(view) }.start()
    }

    // [view] goes back into [into] and fades, then [end] runs; without a rect, or with animations off, at once.
    fun close(view: View, into: Rect?, end: () -> Unit) {
        val parent = view.parent as? View
        val origin = into?.let { parent?.let { p -> originOf(it, p.width, p.height) } }
        val ms = Jelly.duration(view.context, CLOSE_MS)
        view.animate().cancel()
        if (origin == null || ms <= 0L) {
            reset(view)
            end()
            return
        }
        view.pivotX = origin.pivotX
        view.pivotY = origin.pivotY
        view.animate().scaleX(origin.scale).scaleY(origin.scale).alpha(0f).setDuration(ms)
            .setInterpolator(Motion.MOVE).withEndAction {
                reset(view)
                end()
            }.start()
    }

    fun reset(view: View) {
        view.scaleX = 1f
        view.scaleY = 1f
        view.alpha = 1f
        resetPivot(view)
    }

    private fun resetPivot(view: View) {
        view.pivotX = view.width / 2f
        view.pivotY = view.height / 2f
    }

    // How long after the first icon the one at [index] of [count] starts: all of them within [WAVE_SPREAD_MS].
    fun waveDelay(index: Int, count: Int, spreadMs: Long): Long =
        if (count <= 1) 0L else spreadMs * index / (count - 1)

    // The icons of [grid] come in one after another, in reading order, rising a little: a wave of about 0.15 s.
    // Waits for the grid's first frame with icons in it, a few frames at most.
    fun wave(grid: RecyclerView) {
        val spread = Jelly.duration(grid.context, WAVE_SPREAD_MS)
        val iconMs = Jelly.duration(grid.context, WAVE_ICON_MS)
        if (iconMs <= 0L) return
        val rise = WAVE_RISE_DP * grid.resources.displayMetrics.density
        var frames = 0
        val observer = grid.viewTreeObserver
        observer.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                frames += 1
                val count = grid.childCount
                if (count == 0 && frames < WAIT_FRAMES) return true
                if (grid.viewTreeObserver.isAlive) grid.viewTreeObserver.removeOnPreDrawListener(this)
                for (index in 0 until count) {
                    val child = grid.getChildAt(index)
                    child.animate().cancel()
                    child.alpha = 0f
                    child.translationY = rise
                    child.animate().alpha(1f).translationY(0f).setDuration(iconMs)
                        .setStartDelay(waveDelay(index, count, spread)).setInterpolator(Motion.OUT)
                        .withEndAction { child.animate().startDelay = 0L }.start()
                }
                return true
            }
        })
    }

    // The apps of [now] that were not large at the last bind, while the card still shows the same category (some of
    // its large apps are the same) in as many large places: a card bound to another category, or for the first time,
    // grows nothing, and neither does one laid out anew with more or fewer places (a home tile measured to its cells
    // as its page is built, again and again while the pages are swiped through).
    fun <T> newlyLarge(before: List<T>, now: List<T>): Set<T> {
        if (before.size != now.size || now.none { it in before }) return emptySet()
        return now.filterNot { it in before }.toSet()
    }

    // An icon that has just become a large one grows into its place, with a small spring.
    fun grow(view: View) {
        val ms = Jelly.duration(view.context, GROW_MS)
        if (ms <= 0L) return
        view.animate().cancel()
        view.scaleX = GROW_FROM
        view.scaleY = GROW_FROM
        view.animate().scaleX(1f).scaleY(1f).setDuration(ms).setInterpolator(OvershootInterpolator(GROW_TENSION))
            .start()
    }
}
