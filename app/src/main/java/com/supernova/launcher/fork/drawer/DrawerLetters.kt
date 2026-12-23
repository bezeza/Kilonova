package com.supernova.launcher.fork.drawer

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import androidx.core.view.children
import androidx.core.view.updateLayoutParams
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.AppDrawerAdapter
import com.supernova.launcher.ui.theme.ResolvedSurface
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// The app menu's letter strip (setting "Letters at the side"): a letter brings up an island with the apps under it,
// those in folders too. The island goes with the menu, the tab or a search.
// [newCells]: an app grid's adapter as the menu sets one up, calling back after a tap has opened an app.
class DrawerLetters(
    private val container: ViewGroup,
    search: EditText,
    newCells: (opened: () -> Unit) -> AppDrawerAdapter
) {

    private var picked: Char? = null
    private var tab: Any? = null
    private var script: Letters.Script? = null
    private var searching = !search.text.isNullOrEmpty()
    private var prefs: LauncherPrefs? = null
    private var apps: List<LaunchableApp> = emptyList()

    private val island: LetterIsland = LetterIsland(
        container.context, newCells { island.postDelayed(::close, LAUNCH_MS) }
    ) { close() }

    private val strip = LetterStrip(container.context, ::pick, ::switch).also { view ->
        view.visibility = View.GONE
        view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                v.viewTreeObserver.addOnGlobalLayoutListener { if (!v.isShown && picked != null) v.post { close() } }
            }

            override fun onViewDetachedFromWindow(v: View) = Unit
        })
        container.addView(view)
    }

    init {
        island.visibility = View.GONE
        container.addView(island)
        search.doAfterTextChanged {
            searching = !it.isNullOrEmpty()
            if (searching) setHidden(true)
        }
    }

    // Redraws the strip for [own], the apps of the tab [selected].
    fun update(current: LauncherPrefs, selected: Any?, own: List<LaunchableApp>) {
        if (selected !== tab) close()
        tab = selected
        prefs = current
        apps = own
        val on = current.drawerLetters && !searching
        strip.visibility = if (on) View.VISIBLE else View.GONE
        place(current, on)
        if (on) redraw() else close()
    }

    fun setHidden(hidden: Boolean) {
        if (!hidden) return
        strip.visibility = View.GONE
        close()
    }

    // True if there was an island to close.
    fun close(): Boolean {
        if (picked == null) return false
        picked = null
        island.visibility = View.GONE
        redraw()
        return true
    }

    private fun style(): ResolvedSurface? = prefs?.let {
        Styles.resolve(container.context, it).of(SurfaceId.DRAWER)
    }

    private fun redraw() {
        val color = style()?.text ?: return
        val names = apps.map { it.label }
        val scripts = Letters.scripts(names)
        val current = script?.takeIf { it in scripts } ?: scripts.firstOrNull() ?: Letters.Script.LATIN
        script = current
        val other = scripts.firstOrNull { it != current }?.let { if (it == Letters.Script.LATIN) "AZ" else "АЯ" }
        strip.show(Letters.present(names, current), picked, other, color)
    }

    // The strip down one side, over the island's dimming, and the lists moved clear of it.
    private fun place(current: LauncherPrefs, on: Boolean) {
        val width = stripWidth()
        val left = current.drawerLettersLeft
        val side = if (left) Gravity.START else Gravity.END
        val params = strip.layoutParams as? FrameLayout.LayoutParams
        if (params?.gravity != side || params.width != width) {
            strip.layoutParams = FrameLayout.LayoutParams(width, ViewGroup.LayoutParams.MATCH_PARENT, side)
        }
        island.bringToFront()
        strip.bringToFront()
        container.children.filter { it is RecyclerView || it is ViewPager2 }.forEach { list ->
            val start = if (on && left) width else 0
            val end = if (on && !left) width else 0
            val margins = list.layoutParams as ViewGroup.MarginLayoutParams
            if (margins.marginStart != start || margins.marginEnd != end) {
                list.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                    marginStart = start
                    marginEnd = end
                }
            }
        }
    }

    private fun stripWidth() = (LetterStrip.WIDTH_DP * container.resources.displayMetrics.density).toInt()

    private fun pick(letter: Char, y: Float) {
        val current = prefs ?: return
        val look = style() ?: return
        picked = letter
        redraw()
        val under = apps.filter { Letters.of(it.label) == letter }
        island.visibility = View.VISIBLE
        island.bringToFront()
        strip.bringToFront()
        val place = LetterIsland.Place(y, stripWidth(), current.drawerLettersLeft, look.surface, look.text)
        island.show(letter, under, place)
    }

    private fun switch() {
        script = if (script == Letters.Script.LATIN) Letters.Script.CYRILLIC else Letters.Script.LATIN
        if (!close()) redraw()
    }

    private companion object {
        // Long enough for the launch to have taken its start from the icon.
        const val LAUNCH_MS = 300L
    }
}
