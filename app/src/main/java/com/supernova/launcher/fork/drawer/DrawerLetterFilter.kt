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
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// The app menu's letter strip (setting "Letters at the side"): with a letter picked the menu lists only the apps
// under it, those in folders too. The pick is dropped with the menu, the tab or a search.
class DrawerLetterFilter(
    private val container: ViewGroup,
    search: EditText,
    private val resubmit: () -> Unit
) {

    private var picked: Char? = null
    private var tab: Any? = null
    private var script: Letters.Script? = null
    private var searching = !search.text.isNullOrEmpty()

    private val strip = LetterStrip(container.context, ::pick, ::switch).also { view ->
        view.visibility = View.GONE
        view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                v.viewTreeObserver.addOnGlobalLayoutListener { if (!v.isShown && picked != null) v.post(::drop) }
            }

            override fun onViewDetachedFromWindow(v: View) = Unit
        })
        container.addView(view)
    }

    // A letter is picked: the plain list stands in for whatever the menu's style draws.
    val picking: Boolean get() = picked != null

    init {
        search.doAfterTextChanged {
            searching = !it.isNullOrEmpty()
            if (searching) {
                strip.visibility = View.GONE
                drop()
            }
        }
    }

    // Redraws the strip for [apps], the tab's own, and gives those under the picked letter, or null with none.
    fun update(prefs: LauncherPrefs, selected: Any?, apps: List<LaunchableApp>): List<LaunchableApp>? {
        if (selected !== tab) picked = null
        tab = selected
        val on = prefs.drawerLetters && !searching
        strip.visibility = if (on) View.VISIBLE else View.GONE
        place(prefs, on)
        if (on) redraw(prefs, apps.map { it.label }) else picked = null
        val under = picked?.let { letter -> apps.filter { Letters.of(it.label) == letter } }.orEmpty()
        // The last app under the letter has gone: back to everything.
        if (under.isEmpty()) picked = null
        return under.takeIf { it.isNotEmpty() }
    }

    private fun redraw(prefs: LauncherPrefs, names: List<String>) {
        val scripts = Letters.scripts(names)
        val current = script?.takeIf { it in scripts } ?: scripts.firstOrNull() ?: Letters.Script.LATIN
        script = current
        val other = scripts.firstOrNull { it != current }?.let { if (it == Letters.Script.LATIN) "A" else "Я" }
        val color = Styles.resolve(container.context, prefs).of(SurfaceId.DRAWER).text
        strip.show(Letters.present(names, current), picked, other, color)
    }

    // The strip down one side, and the lists moved clear of it.
    private fun place(prefs: LauncherPrefs, on: Boolean) {
        val width = (LetterStrip.WIDTH_DP * container.resources.displayMetrics.density).toInt()
        val left = prefs.drawerLettersLeft
        val side = if (left) Gravity.START else Gravity.END
        val params = strip.layoutParams as? FrameLayout.LayoutParams
        if (params?.gravity != side || params.width != width) {
            strip.layoutParams = FrameLayout.LayoutParams(width, ViewGroup.LayoutParams.MATCH_PARENT, side)
        }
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

    fun setHidden(hidden: Boolean) {
        if (hidden) strip.visibility = View.GONE
    }

    private fun pick(letter: Char?) {
        if (picked == letter) return
        picked = letter
        resubmit()
    }

    private fun switch() {
        script = if (script == Letters.Script.LATIN) Letters.Script.CYRILLIC else Letters.Script.LATIN
        picked = null
        resubmit()
    }

    private fun drop() = pick(null)
}
